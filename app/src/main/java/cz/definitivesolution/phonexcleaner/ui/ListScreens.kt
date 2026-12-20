package cz.definitivesolution.phonexcleaner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.definitivesolution.phonexcleaner.data.FileItem
import cz.definitivesolution.phonexcleaner.data.JunkKind

/** Kostra obrazovky: nadpis, úvod, souhrn výběru, seznam a spodní tlačítko. */
@Composable
private fun SelectionScaffold(
    vm: MainViewModel,
    title: String,
    intro: String,
    all: List<FileItem>,
    onSelectAll: ((Boolean) -> Unit)?,
    content: LazyListScope.() -> Unit,
) {
    val chosen = vm.selectedOf(all)
    val bytes = chosen.sumOf { it.size }
    var confirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            TopBar(title, onBack = vm::back)
            Text(intro, fontSize = 14.sp, color = Brand.Mute, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("Vybráno ${files(chosen.size)} · ${formatSize(bytes)}", highlight = chosen.isNotEmpty())
                Spacer(Modifier.weight(1f))
                if (onSelectAll != null && all.isNotEmpty()) {
                    val allOn = chosen.size == all.size
                    TextButton(onClick = { onSelectAll(!allOn) }) {
                        Text(if (allOn) "Zrušit výběr" else "Vybrat vše", color = Brand.Blue)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.weight(1f)) {
            if (all.isEmpty()) {
                Text(
                    "Nic tu není. 🎉", Modifier.align(Alignment.Center),
                    fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Brand.Mute,
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), content = content)
            }
        }
        Box(Modifier.fillMaxWidth().background(Brand.Bg).padding(16.dp)) {
            GoButton(
                if (vm.working) "Pracuju…" else "Smazat vybrané · ${formatSize(bytes)}",
                onClick = { confirm = true },
                enabled = chosen.isNotEmpty() && !vm.working,
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = Brand.Card2,
            title = { Text("Smazat ${files(chosen.size)}?", fontFamily = Exo2, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "Do koše: soubory zůstanou 30 dní v koši aplikace a půjdou obnovit. Místo se uvolní, až koš vysypeš.\n\n" +
                        "Natrvalo: ${formatSize(bytes)} se uvolní hned, ale soubory už nepůjde vrátit.",
                    color = Brand.Ink,
                )
            },
            confirmButton = {
                TextButton(onClick = { confirm = false; vm.removeFiles(chosen, permanently = false) }) {
                    Text("Do koše", color = Brand.Blue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { confirm = false }) { Text("Zrušit", color = Brand.Mute) }
                    TextButton(onClick = { confirm = false; vm.removeFiles(chosen, permanently = true) }) {
                        Text("Natrvalo", color = Brand.Danger)
                    }
                }
            },
        )
    }
}

@Composable
fun LargeFilesScreen(vm: MainViewModel) {
    val list = vm.result?.large.orEmpty()
    SelectionScaffold(
        vm, "Velké soubory",
        "Soubory nad 50 MB, od největšího. Klepnutím na náhled si soubor prohlédneš.",
        list, onSelectAll = { on -> vm.setAll(list.map { it.path }, on) },
    ) {
        items(list, key = { it.path }) { f -> FileRow(f, vm.isSelected(f.path), { vm.toggle(f.path) }, onPreview = { vm.showPreview(f) }) }
    }
}

@Composable
fun OldFilesScreen(vm: MainViewModel) {
    val list = vm.result?.old.orEmpty()
    SelectionScaffold(
        vm, "Staré soubory",
        "Soubory nad 1 MB, které nikdo neupravil déle než rok. Nic není předvybrané, klepnutím na náhled si soubor prohlédneš.",
        list, onSelectAll = { on -> vm.setAll(list.map { it.path }, on) },
    ) {
        items(list, key = { it.path }) { f -> FileRow(f, vm.isSelected(f.path), { vm.toggle(f.path) }, onPreview = { vm.showPreview(f) }) }
    }
}

@Composable
fun JunkScreen(vm: MainViewModel) {
    val junk = vm.result?.junk.orEmpty()
    val all = junk.map { it.file }
    val byKind = junk.groupBy { it.kind }
    SelectionScaffold(
        vm, "Odpad",
        "Soubory, bez kterých se telefon obejde. Všechno je předvybrané, můžeš cokoliv odškrtnout.",
        all, onSelectAll = { on -> vm.setAll(all.map { it.path }, on) },
    ) {
        JunkKind.entries.forEach { kind ->
            val group = byKind[kind].orEmpty().map { it.file }
            if (group.isEmpty()) return@forEach
            item(key = "h_" + kind.name) {
                Column(Modifier.padding(top = 14.dp, bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(kind.label, fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Text(formatSize(group.sumOf { it.size }), fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, color = Brand.Blue)
                    }
                    Text(kind.hint, fontSize = 13.sp, color = Brand.Mute)
                }
            }
            items(group, key = { it.path }) { f -> FileRow(f, vm.isSelected(f.path), { vm.toggle(f.path) }, onPreview = { vm.showPreview(f) }) }
        }
    }
}

@Composable
fun DuplicatesScreen(vm: MainViewModel) {
    val groups = vm.result?.duplicates.orEmpty()
    val all = groups.flatMap { it.files }
    SelectionScaffold(
        vm, "Duplicity",
        "Stejný obsah, i když se soubory jmenují jinak. V každé skupině nechávám jednu kopii, přednostně tu z fotoaparátu. Klepnutím na náhled si soubor prohlédneš.",
        all, onSelectAll = null,
    ) {
        groups.forEachIndexed { i, g ->
            item(key = "g_$i") {
                Row(Modifier.padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${copies(g.files.size)} · ${formatSize(g.size)} každá", fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("−${formatSize(g.reclaimable)}", fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, color = Brand.Blue)
                }
            }
            items(g.files, key = { "g_${i}_" + it.path }) { f ->
                val sel = vm.isSelected(f.path)
                FileRow(
                    f, sel, { vm.toggleDuplicate(g, f.path) },
                    caption = "${prettyFolder(f.folder)} · ${formatDate(f.modified)}",
                    badge = if (!sel) "Ponechat" else null,
                    onPreview = { vm.showPreview(f) { vm.toggleDuplicate(g, f.path) } },
                )
            }
        }
    }
}
