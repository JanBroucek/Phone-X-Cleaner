package cz.definitivesolution.phonexcleaner.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUsageTest {
    private val now = 1_800_000_000_000L
    private val day = AppUsage.DAY

    private fun app(pkg: String, installedDaysAgo: Long, usedDaysAgo: Long?, system: Boolean = false, size: Long = 1) = AppInfo(
        pkg = pkg, label = pkg, isSystem = system,
        installedAt = now - installedDaysAgo * day,
        lastUsed = usedDaysAgo?.let { now - it * day } ?: 0L,
        appBytes = size, dataBytes = 0, cacheBytes = 0, foreground7d = 0,
    )

    @Test
    fun unusedSkipsFreshInstallsAndRecentlyUsed() {
        val list = listOf(
            app("stara.nepouzivana", 400, 200, size = 10),
            app("bez.zaznamu", 400, null, size = 50),
            app("nova", 10, null),
            app("denni", 400, 1),
            app("samsung.bixby", 900, null, system = true),
        )
        assertEquals(listOf("bez.zaznamu", "stara.nepouzivana"), AppUsage.filter(list, AppFilter.UNUSED, now).map { it.pkg })
        assertEquals(listOf("samsung.bixby"), AppUsage.filter(list, AppFilter.PREINSTALLED, now).map { it.pkg })
        assertEquals(5, AppUsage.filter(list, AppFilter.ALL, now).size)
    }
}
