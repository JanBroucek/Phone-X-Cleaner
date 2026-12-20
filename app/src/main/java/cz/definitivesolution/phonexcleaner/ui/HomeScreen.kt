package cz.definitivesolution.phonexcleaner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.definitivesolution.phonexcleaner.data.AppFilter
import cz.definitivesolution.phonexcleaner.data.AppUsage
import cz.definitivesolution.phonexcleaner.data.FileScanner
import cz.definitivesolution.phonexcleaner.data.TipState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: MainViewModel) {
    val st = vm.storage
    val r = vm.result
    val scan = vm.scan
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
        item { BrandHeader() }

        item {
            Spacer(Modifier.height(8.dp))
            BrandCard(glow = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StorageRing(st.usedFraction)
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("ÚLOŽIŠTĚ", fontFamily = Orbitron, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Brand.Blue)
                        Text(formatSize(st.used), fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
                        Text("obsazeno z ${formatSize(st.total)}", fontSize = 14.sp, color = Brand.Mute)
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("Volné ${formatSize(st.free)}", highlight = true)
                    if (r != null) {
                        val reclaim = r.duplicates.sumOf { it.reclaimable } + r.junk.sumOf { it.file.size }
                        Pill("Lze uvolnit hned ${formatSize(reclaim)}")
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (scan != null) {
                    Text(scan.title, fontWeight = FontWeight.SemiBold)
                    Text(scan.detail, fontSize = 13.sp, color = Brand.Mute)
                    Spacer(Modifier.height(10.dp))
                    val p = scan.progress
                    if (p != null) {
                        LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth(), color = Brand.Blue, trackColor = Brand.Card2)
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Brand.Blue, trackColor = Brand.Card2)
                    }
                    Spacer(Modifier.height(12.dp))
                    GhostButton("Zastavit", onClick = vm::cancelScan, modifier = Modifier.fillMaxWidth())
                } else {
                    GoButton(if (r == null) "Skenovat telefon" else "Skenovat znovu", onClick = vm::startScan)
                    if (r == null) {
                        Spacer(Modifier.height(8.dp))
                        Text("Projdu celé úložiště. Nic nemažu bez tvého potvrzení.", fontSize = 13.sp, color = Brand.Mute)
                    }
                }
            }
        }

        if (r != null) {
            item { SectionLabel("CO JSEM NAŠEL") }
            item {
                val dupFiles = r.duplicates.sumOf { it.files.size - 1 }
                NavRow(
                    Icons.Outlined.FileCopy, "Duplicitní soubory",
                    if (dupFiles == 0) "Žádné duplicity" else "${files(dupFiles)} navíc v ${r.duplicates.size} skupinách",
                    formatSize(r.duplicates.sumOf { it.reclaimable }),
                ) { vm.open(Screen.DUPLICATES) }
                NavRow(
                    Icons.Outlined.PhotoSizeSelectLarge, "Velké soubory",
                    "${files(r.large.size)} nad ${formatSize(FileScanner.LARGE_BYTES)}",
                    formatSize(r.large.sumOf { it.size }),
                ) { vm.open(Screen.LARGE) }
                NavRow(
                    Icons.Outlined.History, "Staré soubory",
                    "${files(r.old.size)} neupravených přes rok",
                    formatSize(r.old.sumOf { it.size }),
                ) { vm.open(Screen.OLD) }
                NavRow(
                    Icons.Outlined.CleaningServices, "Odpad",
                    "APK, dočasné soubory, náhledy, prázdné složky",
                    formatSize(r.junk.sumOf { it.file.size }),
                ) { vm.open(Screen.JUNK) }
            }

            item { SectionLabel("CO ZABÍRÁ MÍSTO") }
            item {
                BrandCard {
                    val cats = r.categoryBytes.entries.filter { it.value > 0 }.sortedByDescending { it.value }
                    val system = (st.used - r.scannedBytes - vm.trashEntries.sumOf { it.size }).coerceAtLeast(0)
                    val max = maxOf(cats.maxOfOrNull { it.value } ?: 0L, system).coerceAtLeast(1L)
                    cats.forEach { (cat, bytes) ->
                        UsageLine(cat.label, bytes, bytes.toFloat() / max, muted = false)
                    }
                    UsageLine("Systém a aplikace", system, system.toFloat() / max, muted = true)
                }
            }
        }

        item { SectionLabel("KOŠ") }
        item {
            val t = vm.trashEntries
            NavRow(
                Icons.Outlined.Delete, "Koš aplikace",
                if (t.isEmpty()) "Prázdný · smazané soubory tu zůstanou 30 dní" else "${countItems(t.size)} · místo se uvolní po vysypání",
                formatSize(t.sumOf { it.size }),
            ) { vm.open(Screen.TRASH) }
        }

        item { SectionLabel("TELEFON") }
        item {
            val list = vm.apps
            val cache = list?.sumOf { it.cacheBytes }
            NavRow(
                Icons.Outlined.Cached, "Mezipaměť aplikací",
                "Vymazání jedním klepnutím, bezpečně",
                if (vm.usageGranted && cache != null) formatSize(cache) else "vymazat",
            ) { vm.open(Screen.CACHE) }
            val unused = list?.let { AppUsage.filter(it, AppFilter.UNUSED) }
            NavRow(
                Icons.Outlined.Apps, "Nepoužívané aplikace",
                if (unused != null) "${apps(unused.size)} nespuštěných ${AppUsage.UNUSED_DAYS}+ dní" else "Najdi aplikace, které nepoužíváš",
                if (unused != null) formatSize(unused.sumOf { it.totalBytes }) else "",
            ) { vm.open(Screen.APPS) }
            val warn = vm.tips.count { it.state == TipState.WARN }
            NavRow(
                Icons.Outlined.BatteryChargingFull, "Baterie a rychlost",
                "Baterie ${vm.battery.level} % · stav ${vm.battery.health.lowercase()}",
                if (warn > 0) "$warn ${if (warn in 2..4) "rady" else if (warn == 1) "rada" else "rad"}" else "OK",
            ) { vm.open(Screen.BATTERY) }
        }
    }
}

@Composable
private fun UsageLine(label: String, bytes: Long, fraction: Float, muted: Boolean) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), fontSize = 14.sp, color = if (muted) Brand.Mute else Brand.Ink)
            Text(formatSize(bytes), fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (muted) Brand.Mute else Brand.Blue)
        }
        Spacer(Modifier.height(6.dp))
        Bar(fraction, muted = muted)
    }
}
