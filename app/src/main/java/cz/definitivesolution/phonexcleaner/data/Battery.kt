package cz.definitivesolution.phonexcleaner.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class BatteryInfo(
    val level: Int,
    val charging: Boolean,
    val temperatureC: Float?,
    val voltageMv: Int?,
    val health: String,
    val cycles: Int?,
) {
    companion object {
        fun read(context: Context): BatteryInfo {
            val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val bm = context.getSystemService(BatteryManager::class.java)
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val temp = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
            val volt = i?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
            val health = when (i?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Dobrý"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Přehřátá"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Opotřebovaná"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Přepětí"
                BatteryManager.BATTERY_HEALTH_COLD -> "Studená"
                else -> "Neznámý"
            }
            val cycles = if (Build.VERSION.SDK_INT >= 34) {
                i?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it >= 0 }
            } else null
            return BatteryInfo(
                level = level,
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
                temperatureC = if (temp != Int.MIN_VALUE) temp / 10f else null,
                voltageMv = volt.takeIf { it > 0 },
                health = health,
                cycles = cycles,
            )
        }
    }
}

enum class TipState { OK, WARN, INFO }

data class Tip(
    val title: String,
    val status: String,
    val advice: String,
    val state: TipState,
    val action: String,
    /** Kam vede tlačítko. Zkouší se postupně, první dostupné se otevře. */
    val intents: List<Intent>,
)

/** Doporučení pro výdrž a svižnost, vyladěná na Samsung One UI. Čte jen veřejná nastavení. */
object Tips {
    fun build(context: Context): List<Tip> {
        val cr = context.contentResolver
        val pm = context.getSystemService(PowerManager::class.java)
        val tips = ArrayList<Tip>()

        val battery = listOf(
            Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")),
            Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
        )
        val display = listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS))

        tips += Tip(
            "Ochrana baterie (nabíjení do 85 %)",
            "Zkontroluj v nastavení baterie",
            "Baterie, která se nedobíjí na 100 %, stárne výrazně pomaleji. V One UI: Baterie › Další nastavení baterie › Ochrana baterie.",
            TipState.INFO, "Otevřít baterii", battery,
        )

        val timeout = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 30_000)
        tips += Tip(
            "Vypnutí displeje",
            "Po ${formatTimeout(timeout)}",
            "Displej je největší žrout baterie. Doporučuju 30 sekund až 1 minutu.",
            if (timeout > 60_000) TipState.WARN else TipState.OK, "Nastavení displeje", display,
        )

        val autoBrightness = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        tips += Tip(
            "Automatický jas",
            if (autoBrightness) "Zapnutý" else "Vypnutý",
            "Adaptivní jas šetří baterii a telefon se naučí, jak jas nastavuješ.",
            if (autoBrightness) TipState.OK else TipState.WARN, "Nastavení displeje", display,
        )

        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        tips += Tip(
            "Tmavý režim",
            if (night) "Zapnutý" else "Vypnutý",
            "Z Flip 3 má AMOLED displej: černé pixely nesvítí, takže tmavý režim šetří baterii.",
            if (night) TipState.OK else TipState.WARN, "Nastavení displeje", display,
        )

        tips += Tip(
            "Obnovovací frekvence 120 Hz",
            "Plynulost proti výdrži",
            "„Adaptivní“ (120 Hz) je plynulejší, „Standardní“ (60 Hz) znatelně prodlouží výdrž. Displej › Plynulost pohybu.",
            TipState.INFO, "Nastavení displeje", display,
        )

        tips += Tip(
            "Always On Display",
            "Zkontroluj v nastavení",
            "Stálé zobrazení hodin ubírá baterii celý den. Zvaž režim „Zobrazit při klepnutí“. Zamykací obrazovka › Always On Display.",
            TipState.INFO, "Otevřít nastavení",
            listOf(Intent(Settings.ACTION_SETTINGS)),
        )

        val saver = pm.isPowerSaveMode
        tips += Tip(
            "Úspora energie",
            if (saver) "Zapnutá" else "Vypnutá",
            "Když potřebuješ vydržet do večera, úspora energie omezí aplikace na pozadí a výkon.",
            TipState.INFO, "Úspora energie",
            listOf(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)),
        )

        tips += Tip(
            "Uspávání aplikací na pozadí",
            "Doporučeno zapnout",
            "V One UI: Baterie › Omezení využití na pozadí › Uspávat nepoužívané aplikace. Aplikace, které nepotřebují běžet, přidej mezi „Hluboce uspávané“.",
            TipState.INFO, "Otevřít baterii", battery,
        )

        val location = context.getSystemService(LocationManager::class.java).isLocationEnabled
        tips += Tip(
            "Poloha",
            if (location) "Zapnutá" else "Vypnutá",
            "Zkontroluj, které aplikace mají polohu „Vždy“. Většině stačí „Jen při používání“.",
            TipState.INFO, "Nastavení polohy",
            listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)),
        )

        val anim = Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        tips += Tip(
            "Rychlost animací",
            if (anim == 1f) "Výchozí (1×)" else "${anim}×",
            "Telefon působí svižněji s animacemi na 0,5×. Nastavuje se v Možnostech vývojáře (Měřítko animace okna, přechodu a trvání animace).",
            if (anim <= 0.5f) TipState.OK else TipState.INFO, "Možnosti vývojáře",
            listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)),
        )

        tips += Tip(
            "Restart jednou týdně",
            "Samsung to umí sám",
            "Pravidelný restart uvolní paměť a ukončí zaseknuté procesy. Péče o zařízení › Automatická optimalizace › Automaticky restartovat.",
            TipState.INFO, "Péče o zařízení",
            listOf(
                Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.dashboard.SmartManagerDashBoardActivity")),
                Intent(Settings.ACTION_SETTINGS),
            ),
        )
        return tips
    }

    private fun formatTimeout(ms: Int): String = when {
        ms < 60_000 -> "${ms / 1000} s"
        ms < 3_600_000 -> "${ms / 60_000} min"
        else -> "dlouhé době"
    }
}
