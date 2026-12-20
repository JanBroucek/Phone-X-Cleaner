package cz.definitivesolution.phonexcleaner.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cz.definitivesolution.phonexcleaner.data.AppFilter
import cz.definitivesolution.phonexcleaner.data.AppInfo
import cz.definitivesolution.phonexcleaner.data.AppsRepository
import cz.definitivesolution.phonexcleaner.data.BatteryInfo
import cz.definitivesolution.phonexcleaner.data.DuplicateGroup
import cz.definitivesolution.phonexcleaner.data.Tip
import cz.definitivesolution.phonexcleaner.data.Tips
import cz.definitivesolution.phonexcleaner.data.UsageAccess
import cz.definitivesolution.phonexcleaner.data.FileItem
import cz.definitivesolution.phonexcleaner.data.FileScanner
import cz.definitivesolution.phonexcleaner.data.Phase
import cz.definitivesolution.phonexcleaner.data.ScanResult
import cz.definitivesolution.phonexcleaner.data.StorageAccess
import cz.definitivesolution.phonexcleaner.data.StorageInfo
import cz.definitivesolution.phonexcleaner.data.TrashManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, DUPLICATES, LARGE, OLD, JUNK, TRASH, CACHE, APPS, BATTERY }

data class ScanUi(val title: String, val detail: String, val progress: Float?)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val trash = TrashManager(app)
    private val appsRepo = AppsRepository(app)

    var usageGranted by mutableStateOf(UsageAccess.granted(app)); private set
    var apps by mutableStateOf<List<AppInfo>?>(null); private set
    var appsLoading by mutableStateOf(false); private set
    var appFilter by mutableStateOf(AppFilter.UNUSED)
    var battery by mutableStateOf(BatteryInfo.read(app)); private set
    var tips by mutableStateOf<List<Tip>>(emptyList()); private set

    var hasPermission by mutableStateOf(StorageAccess.granted()); private set
    var screen by mutableStateOf(Screen.HOME); private set
    var storage by mutableStateOf(StorageInfo.read()); private set
    var scan by mutableStateOf<ScanUi?>(null); private set
    var result by mutableStateOf<ScanResult?>(null); private set
    var trashEntries by mutableStateOf<List<TrashManager.Entry>>(emptyList()); private set
    var working by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)

    /** Otevřený náhled souboru (fotka, video…) s možností označit ho ke smazání. */
    var preview by mutableStateOf<PreviewRequest?>(null)

    fun showPreview(item: FileItem, key: String = item.path, onToggle: () -> Unit = { toggle(key) }) {
        preview = PreviewRequest(item, key, onToggle)
    }

    /** Výběr na aktuální obrazovce: cesta souboru (nebo id v koši) → vybráno. */
    val selection = mutableStateMapOf<String, Boolean>()

    private var scanJob: Job? = null

    fun refreshPermission() {
        val ctx = getApplication<Application>()
        hasPermission = StorageAccess.granted()
        usageGranted = UsageAccess.granted(ctx)
        battery = BatteryInfo.read(ctx)
        tips = Tips.build(ctx)
        if (usageGranted) loadApps()
        if (!hasPermission) return
        storage = StorageInfo.read()
        viewModelScope.launch(Dispatchers.IO) {
            trash.purgeExpired()
            trashEntries = trash.list()
        }
    }

    fun loadApps() {
        if (appsLoading) return
        appsLoading = true
        viewModelScope.launch {
            try {
                apps = withContext(Dispatchers.IO) { appsRepo.load() }
            } catch (e: Exception) {
                message = "Nepodařilo se načíst aplikace: ${e.message}"
            } finally {
                appsLoading = false
            }
        }
    }

    /** Po návratu ze systémového okna „Vymazat mezipaměť“. */
    fun afterCacheClear(cleared: Boolean) {
        val before = apps?.sumOf { it.cacheBytes } ?: 0L
        message = if (cleared) "Mezipaměť vymazána." else "Mezipaměť nebyla vymazána."
        storage = StorageInfo.read()
        if (!usageGranted) return
        appsLoading = false
        viewModelScope.launch {
            val fresh = withContext(Dispatchers.IO) { appsRepo.load() }
            apps = fresh
            val freed = before - fresh.sumOf { it.cacheBytes }
            if (cleared && freed > 0) message = "Mezipaměť vymazána, uvolněno ${formatSize(freed)}."
        }
    }

    fun startScan() {
        if (scan != null) return
        scan = ScanUi("Procházím soubory…", "", null)
        scanJob = viewModelScope.launch {
            try {
                val r = FileScanner(extraExcluded = setOf(trash.root.path)).scan { p ->
                    scan = when (p.phase) {
                        Phase.FILES -> ScanUi("Procházím soubory…", "Nalezeno ${files(p.done)}", null)
                        Phase.DUPLICATES -> ScanUi(
                            "Porovnávám obsah souborů…",
                            "Hledám duplicity · ${formatCount(p.done)} z ${formatCount(p.total)}",
                            if (p.total > 0) p.done.toFloat() / p.total else null,
                        )
                    }
                }
                result = r
                storage = StorageInfo.read()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Skenování selhalo: ${e.message}"
            } finally {
                scan = null
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        scan = null
    }

    fun open(target: Screen) {
        selection.clear()
        val r = result
        when (target) {
            Screen.DUPLICATES -> r?.duplicates?.forEach { g -> g.files.drop(1).forEach { selection[it.path] = true } }
            Screen.JUNK -> r?.junk?.forEach { selection[it.file.path] = true }
            Screen.TRASH -> viewModelScope.launch(Dispatchers.IO) { trashEntries = trash.list() }
            Screen.CACHE, Screen.APPS, Screen.BATTERY -> {
                val ctx = getApplication<Application>()
                battery = BatteryInfo.read(ctx)
                tips = Tips.build(ctx)
                if (usageGranted) loadApps()
            }
            else -> Unit
        }
        screen = target
    }

    fun back() = open(Screen.HOME)

    fun isSelected(key: String) = selection[key] == true

    fun toggle(key: String) {
        selection[key] = !isSelected(key)
    }

    fun setAll(keys: Collection<String>, value: Boolean) {
        keys.forEach { selection[it] = value }
    }

    /** U duplicit musí v každé skupině zůstat aspoň jedna kopie. */
    fun toggleDuplicate(group: DuplicateGroup, path: String) {
        val selecting = !isSelected(path)
        if (selecting && group.files.count { isSelected(it.path) } == group.files.size - 1) {
            message = "V každé skupině musí zůstat aspoň jedna kopie."
            return
        }
        toggle(path)
    }

    fun selectedOf(list: List<FileItem>): List<FileItem> = list.filter { isSelected(it.path) }

    fun removeFiles(chosen: List<FileItem>, permanently: Boolean) {
        if (chosen.isEmpty() || working) return
        viewModelScope.launch {
            working = true
            val out = withContext(Dispatchers.IO) {
                if (permanently) trash.deletePermanently(chosen) else trash.moveToTrash(chosen)
            }
            result = result?.without(out.removedPaths)
            out.removedPaths.forEach { selection.remove(it) }
            storage = StorageInfo.read()
            trashEntries = withContext(Dispatchers.IO) { trash.list() }
            val n = out.count
            message = buildString {
                if (permanently) append("Smazáno natrvalo: ${files(n)}, uvolněno ${formatSize(out.bytes)}.")
                else append("V koši: ${files(n)} (${formatSize(out.bytes)}). Místo se uvolní po vysypání koše.")
                if (out.failed > 0) append(" ${files(out.failed)} se nepodařilo.")
            }
            working = false
        }
    }

    fun restore(ids: Set<String>) = trashOp {
        val n = trash.restore(ids)
        "Obnoveno: ${files(n)}. Pro aktuální přehled spusť skenování znovu."
    }

    fun purge(ids: Set<String>) = trashOp {
        val bytes = trash.purge(ids)
        "Koš vysypán, uvolněno ${formatSize(bytes)}."
    }

    private fun trashOp(block: () -> String) {
        if (working) return
        viewModelScope.launch {
            working = true
            message = withContext(Dispatchers.IO) { block() }
            trashEntries = withContext(Dispatchers.IO) { trash.list() }
            storage = StorageInfo.read()
            selection.clear()
            working = false
        }
    }
}
