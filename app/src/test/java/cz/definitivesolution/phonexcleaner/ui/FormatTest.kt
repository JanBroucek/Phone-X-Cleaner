package cz.definitivesolution.phonexcleaner.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Test
    fun czechTexts() {
        assertEquals("včera", ago(now - day, now))
        assertEquals("před 5 dny", ago(now - 5 * day, now))
        assertEquals("před měsícem", ago(now - 40 * day, now))
        assertEquals("před 4 měsíci", ago(now - 125 * day, now))
        assertEquals("před více než rokem", ago(now - 400 * day, now))
        assertEquals("3 h 12 min", formatDuration((3 * 60 + 12) * 60_000L))
        assertEquals("1,5 GB", formatSize(1_500_000_000))
        assertEquals("1 soubor", files(1))
        assertEquals("3 soubory", files(3))
        assertEquals("7 souborů", files(7))
    }
}
