package cz.definitivesolution.phonexcleaner.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.Settings

data class StorageInfo(val total: Long, val free: Long) {
    val used: Long get() = total - free
    val usedFraction: Float get() = if (total > 0) used.toFloat() / total else 0f

    companion object {
        fun read(): StorageInfo = try {
            val st = StatFs(Environment.getExternalStorageDirectory().path)
            StorageInfo(st.totalBytes, st.availableBytes)
        } catch (e: Exception) {
            StorageInfo(0, 0)
        }
    }
}

object StorageAccess {
    fun granted(): Boolean = Environment.isExternalStorageManager()

    /** Otevře systémové nastavení „Přístup ke správě všech souborů“ pro tuto aplikaci. */
    fun request(context: Context) {
        val direct = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        try {
            context.startActivity(direct)
        } catch (e: Exception) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }
}
