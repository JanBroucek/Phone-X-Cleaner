package cz.definitivesolution.phonexcleaner.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

class FileScannerTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun write(path: String, bytes: ByteArray, ageDays: Int = 0): File =
        File(tmp.root, path).apply {
            parentFile!!.mkdirs()
            writeBytes(bytes)
            if (ageDays > 0) setLastModified(System.currentTimeMillis() - ageDays * 86_400_000L)
        }

    @Test
    fun findsDuplicatesJunkAndKeepsCameraCopy() = runBlocking {
        val photo = Random(1).nextBytes(1_200_000)
        val samePrefixDifferentEnd = photo.copyOf().also { it[it.size - 1] = (it.last() + 1).toByte() }
        val sameMiddleDiffers = photo.copyOf().also { it[600_000] = (it[600_000] + 1).toByte() }

        write("DCIM/Camera/IMG_1.jpg", photo, ageDays = 400)
        write("WhatsApp/Media/IMG-WA0001.jpg", photo)
        write("Download/kopie.jpg", photo)
        write("Download/podobna.jpg", samePrefixDifferentEnd)
        write("Download/jen_stred_jiny.jpg", sameMiddleDiffers)
        write("Download/hra.apk", ByteArray(10_000))
        write("Download/film.mp4.crdownload", ByteArray(5_000))
        write("DCIM/.thumbnails/123.jpg", photo)
        File(tmp.root, "Pictures/Prazdna").mkdirs()
        File(tmp.root, "Android/data/cizi.app").mkdirs()

        val r = FileScanner(root = tmp.root).scan { }

        assertEquals(1, r.duplicates.size)
        val g = r.duplicates.single()
        assertEquals(3, g.files.size)
        assertTrue("ponechat kopii z fotoaparátu", g.files.first().path.endsWith("DCIM/Camera/IMG_1.jpg"))
        assertEquals(2L * photo.size, g.reclaimable)

        val junk = r.junk.groupBy({ it.kind }, { it.file.name })
        assertEquals(listOf("hra.apk"), junk[JunkKind.APK])
        assertEquals(listOf("film.mp4.crdownload"), junk[JunkKind.TEMP])
        assertEquals(listOf("123.jpg"), junk[JunkKind.THUMBNAILS])
        assertEquals(listOf("Prazdna"), junk[JunkKind.EMPTY_DIR])

        assertEquals(listOf("IMG_1.jpg"), r.old.map { it.name })
        assertEquals(Category.IMAGE, FileScanner.categorize("A.HEIC"))

        val after = r.without(setOf(g.files[1].path, g.files[2].path))
        assertTrue(after.duplicates.isEmpty())
    }
}
