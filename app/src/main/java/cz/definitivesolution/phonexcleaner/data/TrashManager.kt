package cz.definitivesolution.phonexcleaner.data

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Koš aplikace: soubory se nejdřív přesunou do skryté složky .PhoneXCleaner/trash
 * a po 30 dnech se smažou natrvalo. Do té doby je jde obnovit na původní místo.
 */
class TrashManager(private val context: Context) {

    data class Entry(
        val id: String,
        val originalPath: String,
        val trashedPath: String,
        val size: Long,
        val deletedAt: Long,
    ) {
        val name: String get() = originalPath.substringAfterLast('/')
        val daysLeft: Int
            get() = (KEEP_DAYS - (System.currentTimeMillis() - deletedAt) / DAY).toInt().coerceAtLeast(0)
    }

    data class Outcome(val removedPaths: Set<String>, val bytes: Long, val failed: Int) {
        val count: Int get() = removedPaths.size
    }

    val root = File(Environment.getExternalStorageDirectory(), ".PhoneXCleaner")
    private val dir = File(root, "trash")
    private val index = File(root, "trash.json")
    private val lock = Any()

    fun list(): List<Entry> = synchronized(lock) { read() }.sortedByDescending { it.deletedAt }

    fun moveToTrash(items: List<FileItem>): Outcome = synchronized(lock) {
        ensureDirs()
        val entries = read().toMutableList()
        val removed = HashSet<String>()
        var bytes = 0L
        var failed = 0
        var n = 0
        for (item in items) {
            val src = File(item.path)
            if (!src.exists()) { removed += item.path; continue }
            if (src.isDirectory) {
                // Prázdnou složku není co schovávat, rovnou ji smažeme.
                if (src.list().isNullOrEmpty() && src.delete()) removed += item.path else failed++
                continue
            }
            val id = "${System.currentTimeMillis()}_${n++}"
            val dest = File(dir, "${id}__${src.name}")
            if (move(src, dest)) {
                entries += Entry(id, item.path, dest.path, item.size, System.currentTimeMillis())
                removed += item.path
                bytes += item.size
            } else {
                failed++
            }
        }
        write(entries)
        rescan(removed)
        Outcome(removed, bytes, failed)
    }

    fun deletePermanently(items: List<FileItem>): Outcome {
        val removed = HashSet<String>()
        var bytes = 0L
        var failed = 0
        for (item in items) {
            val f = File(item.path)
            if (!f.exists() || f.delete()) {
                removed += item.path
                bytes += item.size
            } else {
                failed++
            }
        }
        rescan(removed)
        return Outcome(removed, bytes, failed)
    }

    /** Vrátí soubory na původní místo. Vrací počet obnovených. */
    fun restore(ids: Set<String>): Int = synchronized(lock) {
        val entries = read().toMutableList()
        var ok = 0
        val restored = ArrayList<String>()
        val it = entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.id !in ids) continue
            var target = File(e.originalPath)
            if (target.exists()) {
                val base = target.nameWithoutExtension
                val ext = target.extension.let { x -> if (x.isEmpty()) "" else ".$x" }
                target = File(target.parentFile, "$base (obnoveno)$ext")
            }
            target.parentFile?.mkdirs()
            if (move(File(e.trashedPath), target)) {
                it.remove(); ok++; restored += target.path
            }
        }
        write(entries)
        rescan(restored)
        ok
    }

    /** Smaže vybrané položky koše natrvalo. Vrací uvolněné bajty. */
    fun purge(ids: Set<String>): Long = synchronized(lock) {
        val entries = read().toMutableList()
        var bytes = 0L
        val it = entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.id !in ids) continue
            val f = File(e.trashedPath)
            if (!f.exists() || f.delete()) { it.remove(); bytes += e.size }
        }
        write(entries)
        bytes
    }

    fun purgeExpired(): Long {
        val limit = System.currentTimeMillis() - KEEP_DAYS * DAY
        val expired = list().filter { it.deletedAt < limit }.map { it.id }.toSet()
        return if (expired.isEmpty()) 0 else purge(expired)
    }

    private fun move(src: File, dest: File): Boolean {
        if (src.renameTo(dest)) return true
        return try {
            src.copyTo(dest, overwrite = false)
            if (src.delete()) true else { dest.delete(); false }
        } catch (e: Exception) {
            dest.delete(); false
        }
    }

    private fun ensureDirs() {
        dir.mkdirs()
        // .nomedia: Galerie ani přehrávač nebudou soubory v koši zobrazovat.
        File(root, ".nomedia").let { if (!it.exists()) it.createNewFile() }
    }

    private fun rescan(paths: Collection<String>) {
        if (paths.isEmpty()) return
        MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
    }

    private fun read(): List<Entry> {
        if (!index.exists()) return emptyList()
        return try {
            val arr = JSONArray(index.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Entry(
                    o.getString("id"), o.getString("orig"), o.getString("trash"),
                    o.getLong("size"), o.getLong("at"),
                )
            }.filter { File(it.trashedPath).exists() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun write(entries: List<Entry>) {
        root.mkdirs()
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id).put("orig", e.originalPath).put("trash", e.trashedPath)
                    .put("size", e.size).put("at", e.deletedAt),
            )
        }
        val tmp = File(root, "trash.json.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(index)) { index.delete(); tmp.renameTo(index) }
    }

    companion object {
        const val KEEP_DAYS = 30L
        private const val DAY = 24L * 60 * 60 * 1000
    }
}
