package cz.definitivesolution.phonexcleaner.data

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings

data class AppInfo(
    val pkg: String,
    val label: String,
    val isSystem: Boolean,
    val installedAt: Long,
    /** Poslední použití podle záznamů telefonu, 0 = žádný záznam za sledované období. */
    val lastUsed: Long,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    /** Čas na obrazovce za posledních 7 dní. */
    val foreground7d: Long,
) {
    val totalBytes: Long get() = appBytes + dataBytes
}

enum class AppFilter(val label: String) {
    UNUSED("Nepoužívané"),
    PREINSTALLED("Předinstalované"),
    ALL("Všechny podle velikosti"),
}

object AppUsage {
    const val UNUSED_DAYS = 60L
    const val HISTORY_DAYS = 365L
    const val DAY = 24L * 60 * 60 * 1000

    /** Aplikace, kterou uživatel nespustil aspoň [UNUSED_DAYS] dní a nemá ji čerstvě nainstalovanou. */
    fun isUnused(app: AppInfo, now: Long = System.currentTimeMillis()): Boolean {
        val limit = now - UNUSED_DAYS * DAY
        return app.installedAt < limit && app.lastUsed < limit
    }

    fun filter(apps: List<AppInfo>, filter: AppFilter, now: Long = System.currentTimeMillis()): List<AppInfo> =
        when (filter) {
            AppFilter.UNUSED -> apps.filter { !it.isSystem && isUnused(it, now) }.sortedByDescending { it.totalBytes }
            AppFilter.PREINSTALLED -> apps.filter { it.isSystem && isUnused(it, now) }.sortedByDescending { it.totalBytes }
            AppFilter.ALL -> apps.sortedByDescending { it.totalBytes }
        }
}

/** Přístup k údajům o využití: bez něj nejde zjistit velikost mezipaměti ani poslední použití aplikací. */
object UsageAccess {
    fun granted(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun request(context: Context) {
        val direct = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${context.packageName}"))
        try {
            context.startActivity(direct)
        } catch (e: Exception) {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }
}

class AppsRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    /** Načte aplikace, které jdou spustit z plochy, s velikostí a posledním použitím. */
    fun load(): List<AppInfo> {
        val now = System.currentTimeMillis()
        val usage = context.getSystemService(UsageStatsManager::class.java)
        val lastUsed = usage.queryAndAggregateUsageStats(now - AppUsage.HISTORY_DAYS * AppUsage.DAY, now)
            .mapValues { it.value.lastTimeUsed }
        val week = usage.queryAndAggregateUsageStats(now - 7 * AppUsage.DAY, now)
            .mapValues { it.value.totalTimeInForeground }
        val stats = context.getSystemService(StorageStatsManager::class.java)
        val user = Process.myUserHandle()

        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val packages = pm.queryIntentActivities(launcher, 0).map { it.activityInfo.packageName }.toSet()

        return packages.filter { it != context.packageName }.mapNotNull { pkg ->
            try {
                val ai = pm.getApplicationInfo(pkg, 0)
                val pi = pm.getPackageInfo(pkg, 0)
                val st = try {
                    stats.queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, user)
                } catch (e: Exception) {
                    null
                }
                AppInfo(
                    pkg = pkg,
                    label = ai.loadLabel(pm).toString(),
                    isSystem = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    installedAt = pi.firstInstallTime,
                    lastUsed = lastUsed[pkg] ?: 0L,
                    appBytes = st?.appBytes ?: 0L,
                    dataBytes = st?.dataBytes ?: 0L,
                    cacheBytes = st?.cacheBytes ?: 0L,
                    foreground7d = week[pkg] ?: 0L,
                )
            } catch (e: Exception) {
                null
            }
        }.sortedBy { it.label.lowercase() }
    }
}

object AppIntents {
    fun details(pkg: String) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))

    fun uninstall(pkg: String) = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))

    /** Systémové okno „Vymazat mezipaměť všech aplikací“ (Android 11+, vyžaduje přístup ke všem souborům). */
    fun clearAllCaches() = Intent(StorageManager.ACTION_CLEAR_APP_CACHE)

    fun storageSettings() = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
}
