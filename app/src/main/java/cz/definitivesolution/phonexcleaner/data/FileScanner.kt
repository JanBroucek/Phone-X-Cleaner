package cz.definitivesolution.phonexcleaner.data

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/**
 * Projde celé sdílené úložiště telefonu a roztřídí soubory.
 * Nic nemaže, jen čte.
 */
class FileScanner(
    private val root: File = Environment.getExternalStorageDirectory(),
    extraExcluded: Set<String> = emptySet(),
) {
    // Android/data a Android/obb jsou od Androidu 11 nepřístupné a patří aplikacím.
    private val excluded: Set<String> = setOf(
        File(root, "Android/data").path,
        File(root, "Android/obb").path,
    ) + extraExcluded

    suspend fun scan(onProgress: (ScanProgress) -> Unit): ScanResult = withContext(Dispatchers.IO) {
        val files = ArrayList<FileItem>(20_000)
        val emptyDirs = ArrayList<FileItem>()
        val thumbnails = HashSet<String>()
        val stack = ArrayDeque<Pair<File, Int>>()
        stack.addLast(root to 0)
        var count = 0

        while (stack.isNotEmpty()) {
            coroutineContext.ensureActive()
            val (dir, depth) = stack.removeLast()
            val children = dir.listFiles() ?: continue
            if (children.isEmpty()) {
                // Hlavní složky (DCIM, Download…) necháváme být, i když jsou prázdné.
                if (depth >= 2) {
                    emptyDirs += FileItem(dir.path, 0, dir.lastModified(), Category.OTHER, isDirectory = true)
                }
                continue
            }
            val inThumbs = dir.path.contains("/.thumbnails")
            for (child in children) {
                if (child.isDirectory) {
                    if (child.path in excluded) continue
                    if (Files.isSymbolicLink(child.toPath())) continue
                    stack.addLast(child to depth + 1)
                } else {
                    files += FileItem(child.path, child.length(), child.lastModified(), categorize(child.name))
                    if (inThumbs) thumbnails += child.path
                    count++
                    if (count % 200 == 0) {
                        onProgress(ScanProgress(Phase.FILES, count, 0, child.parent.orEmpty()))
                    }
                }
            }
        }
        onProgress(ScanProgress(Phase.FILES, count, 0, ""))

        val now = System.currentTimeMillis()
        val large = files.filter { it.size >= LARGE_BYTES }.sortedByDescending { it.size }
        val old = files
            .filter { it.modified in 1 until now - OLD_MILLIS && it.size >= OLD_MIN_BYTES }
            .sortedByDescending { it.size }

        val junk = ArrayList<JunkItem>()
        for (f in files) {
            val kind = when {
                f.path in thumbnails -> JunkKind.THUMBNAILS
                else -> junkKindOf(f.name)
            }
            if (kind != null) junk += JunkItem(f, kind)
        }
        emptyDirs.forEach { junk += JunkItem(it, JunkKind.EMPTY_DIR) }

        val duplicates = findDuplicates(files.filter { it.path !in thumbnails }, onProgress)

        ScanResult(
            files = files,
            categoryBytes = ScanResult.categoryTotals(files),
            duplicates = duplicates,
            large = large,
            old = old,
            junk = junk,
            scannedAt = now,
        )
    }

    private suspend fun findDuplicates(
        files: List<FileItem>,
        onProgress: (ScanProgress) -> Unit,
    ): List<DuplicateGroup> {
        // 1) stejná velikost, 2) stejný začátek a konec souboru, 3) stejný celý obsah
        val sameSize = files.asSequence()
            .filter { it.size >= DUP_MIN_BYTES }
            .groupBy { it.size }
            .values
            .filter { it.size > 1 }
        val total = sameSize.sumOf { it.size }
        var done = 0
        val groups = ArrayList<DuplicateGroup>()

        for (candidates in sameSize) {
            coroutineContext.ensureActive()
            val size = candidates.first().size
            val byQuick = candidates.groupBy { quickHash(it) }
            for ((quick, list) in byQuick) {
                if (quick == null || list.size < 2) continue
                val exact = if (size <= 2L * CHUNK) {
                    listOf(list) // rychlý otisk už pokryl celý soubor
                } else {
                    list.groupBy { fullHash(it) }.filterKeys { it != null }.values.toList()
                }
                for (g in exact) {
                    if (g.size > 1) groups += DuplicateGroup(size, g.sortedWith(keepFirst))
                }
            }
            done += candidates.size
            onProgress(ScanProgress(Phase.DUPLICATES, done, total, candidates.first().name))
        }
        return groups.sortedByDescending { it.reclaimable }
    }

    private fun quickHash(f: FileItem): String? = try {
        RandomAccessFile(f.path, "r").use { raf ->
            val md = MessageDigest.getInstance("SHA-1")
            val buf = ByteArray(CHUNK)
            if (f.size <= 2L * CHUNK) {
                var n: Int
                while (raf.read(buf).also { n = it } > 0) md.update(buf, 0, n)
            } else {
                val a = raf.read(buf); if (a > 0) md.update(buf, 0, a)
                raf.seek(f.size - CHUNK)
                val b = raf.read(buf); if (b > 0) md.update(buf, 0, b)
            }
            md.digest().toHex()
        }
    } catch (e: Exception) {
        null
    }

    private suspend fun fullHash(f: FileItem): String? = try {
        FileInputStream(f.path).use { input ->
            val md = MessageDigest.getInstance("SHA-1")
            val buf = ByteArray(1 shl 20)
            var n: Int
            while (input.read(buf).also { n = it } > 0) {
                coroutineContext.ensureActive()
                md.update(buf, 0, n)
            }
            md.digest().toHex()
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    companion object {
        const val LARGE_BYTES = 50L * 1000 * 1000
        const val OLD_MIN_BYTES = 1L * 1000 * 1000
        const val OLD_MILLIS = 365L * 24 * 60 * 60 * 1000
        const val DUP_MIN_BYTES = 4L * 1024
        private const val CHUNK = 64 * 1024

        /** Která kopie se má ponechat: z fotoaparátu, mimo WhatsApp a stažené, nejstarší. */
        private val keepFirst = compareBy<FileItem>(
            { if (it.path.contains("/DCIM/")) 0 else 1 },
            { if (it.path.contains("WhatsApp", true) || it.path.contains("/Download/")) 1 else 0 },
            { it.modified },
            { it.path.length },
        )

        private val ext = mapOf(
            Category.IMAGE to setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "dng", "raw", "svg"),
            Category.VIDEO to setOf("mp4", "mkv", "mov", "avi", "3gp", "webm", "m4v", "wmv", "ts"),
            Category.AUDIO to setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "amr", "wma", "mid"),
            Category.DOCUMENT to setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "txt", "rtf", "csv", "epub", "pages"),
            Category.APK to setOf("apk", "apks", "xapk", "apkm"),
            Category.ARCHIVE to setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso"),
        )
        private val byExt: Map<String, Category> =
            ext.flatMap { (c, set) -> set.map { it to c } }.toMap()

        fun categorize(name: String): Category =
            byExt[name.substringAfterLast('.', "").lowercase()] ?: Category.OTHER

        fun junkKindOf(name: String): JunkKind? {
            val e = name.substringAfterLast('.', "").lowercase()
            return when {
                e in ext.getValue(Category.APK) -> JunkKind.APK
                e in setOf("tmp", "temp", "crdownload", "part", "partial", "download") -> JunkKind.TEMP
                name.startsWith("~$") -> JunkKind.TEMP
                e == "log" -> JunkKind.LOG
                else -> null
            }
        }
    }
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
