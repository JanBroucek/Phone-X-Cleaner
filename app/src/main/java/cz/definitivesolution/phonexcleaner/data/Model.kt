package cz.definitivesolution.phonexcleaner.data

enum class Category(val label: String) {
    IMAGE("Fotky a obrázky"),
    VIDEO("Videa"),
    AUDIO("Hudba a zvuk"),
    DOCUMENT("Dokumenty"),
    APK("Instalační soubory APK"),
    ARCHIVE("Archivy"),
    OTHER("Ostatní soubory"),
}

data class FileItem(
    val path: String,
    val size: Long,
    val modified: Long,
    val category: Category,
    val isDirectory: Boolean = false,
    /** Jméno k zobrazení, pokud se liší od jména na disku (soubory v koši). */
    val displayName: String? = null,
) {
    val name: String get() = displayName ?: path.substringAfterLast('/')
    val folder: String get() = path.substringBeforeLast('/')
}

enum class JunkKind(val label: String, val hint: String) {
    APK("Instalační soubory APK", "Aplikace už je nainstalovaná, instalačku nepotřebuješ."),
    TEMP("Dočasné a nedokončené soubory", "Zbytky po přerušeném stahování a dočasné soubory."),
    LOG("Logy", "Záznamy aplikací pro ladění chyb."),
    THUMBNAILS("Mezipaměť náhledů", "Galerie si náhledy vytvoří znovu, když je bude potřebovat."),
    EMPTY_DIR("Prázdné složky", "Složky, ve kterých nic není."),
}

data class JunkItem(val file: FileItem, val kind: JunkKind)

data class DuplicateGroup(val size: Long, val files: List<FileItem>) {
    /** Kolik místa se uvolní, když zůstane jen jedna kopie. */
    val reclaimable: Long get() = size * (files.size - 1)
}

data class ScanResult(
    val files: List<FileItem>,
    val categoryBytes: Map<Category, Long>,
    val duplicates: List<DuplicateGroup>,
    val large: List<FileItem>,
    val old: List<FileItem>,
    val junk: List<JunkItem>,
    val scannedAt: Long,
) {
    val scannedBytes: Long get() = categoryBytes.values.sum()

    fun without(removed: Set<String>): ScanResult {
        if (removed.isEmpty()) return this
        val keep = files.filter { it.path !in removed }
        return copy(
            files = keep,
            categoryBytes = categoryTotals(keep),
            duplicates = duplicates
                .map { g -> g.copy(files = g.files.filter { it.path !in removed }) }
                .filter { it.files.size > 1 },
            large = large.filter { it.path !in removed },
            old = old.filter { it.path !in removed },
            junk = junk.filter { it.file.path !in removed },
        )
    }

    companion object {
        fun categoryTotals(files: List<FileItem>): Map<Category, Long> {
            val map = Category.entries.associateWith { 0L }.toMutableMap()
            for (f in files) map[f.category] = map.getValue(f.category) + f.size
            return map
        }
    }
}

enum class Phase { FILES, DUPLICATES }

data class ScanProgress(val phase: Phase, val done: Int, val total: Int, val detail: String)
