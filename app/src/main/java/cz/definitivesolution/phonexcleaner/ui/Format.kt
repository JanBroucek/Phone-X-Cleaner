package cz.definitivesolution.phonexcleaner.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val cs: Locale = Locale.forLanguageTag("cs-CZ")
private val dateFmt = SimpleDateFormat("d. M. yyyy", cs)

/** Velikost jako v Nastavení telefonu (1 GB = 1000 MB). */
fun formatSize(bytes: Long): String {
    if (bytes < 1000) return "$bytes B"
    val units = listOf("kB", "MB", "GB", "TB")
    var v = bytes / 1000.0
    var i = 0
    while (v >= 1000 && i < units.lastIndex) { v /= 1000; i++ }
    val pattern = if (v < 100) "%.1f" else "%.0f"
    return String.format(cs, pattern, v) + " " + units[i]
}

fun formatDate(millis: Long): String = dateFmt.format(Date(millis))

fun formatCount(n: Int): String = String.format(cs, "%,d", n)

/** 1 soubor, 2–4 soubory, 5+ souborů */
fun files(n: Int): String = "${formatCount(n)} " + when {
    n == 1 -> "soubor"
    n in 2..4 -> "soubory"
    else -> "souborů"
}

fun copies(n: Int): String = "$n " + when (n) {
    1 -> "kopie"
    in 2..4 -> "kopie"
    else -> "kopií"
}

fun countItems(n: Int): String = "${formatCount(n)} " + when {
    n == 1 -> "položka"
    n in 2..4 -> "položky"
    else -> "položek"
}

private const val ROOT = "/storage/emulated/0"

/** Zkrácená cesta pro zobrazení: „Telefon › DCIM › Camera“. */
fun prettyFolder(path: String): String =
    path.removePrefix(ROOT).split('/').filter { it.isNotEmpty() }
        .let { (listOf("Telefon") + it).joinToString(" › ") }

private const val DAY_MS = 24L * 60 * 60 * 1000

/** „dnes“, „včera“, „před 5 dny“, „před 2 měsíci“, „před více než rokem“ */
fun ago(millis: Long, now: Long = System.currentTimeMillis()): String {
    val days = ((now - millis) / DAY_MS).toInt()
    return when {
        days < 1 -> "dnes"
        days < 2 -> "včera"
        days < 30 -> "před $days dny"
        days < 365 -> (days / 30).let { m -> if (m == 1) "před měsícem" else "před $m měsíci" }
        else -> "před více než rokem"
    }
}

/** Délka používání: „3 h 12 min“, „45 min“, „méně než minutu“. */
fun formatDuration(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> "méně než minutu"
        min < 60 -> "$min min"
        else -> "${min / 60} h ${min % 60} min"
    }
}

fun apps(n: Int): String = "${formatCount(n)} " + when {
    n == 1 -> "aplikace"
    n in 2..4 -> "aplikace"
    else -> "aplikací"
}
