package cz.definitivesolution.phonexcleaner.ui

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
import cz.definitivesolution.phonexcleaner.data.FileScanner

@Composable
fun TrashScreen(vm: MainViewModel) {
    val entries = vm.trashEntries
    val chosen = entries.filter { vm.isSelected(it.id) }
    val total = entries.sumOf { it.size }
    var confirmIds by remember { mutableStateOf<Set<String>?>(null) }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            TopBar("Koš", onBack = vm::back)
            Text(
                "Soubory se po 30 dnech smažou natrvalo. Místo v telefonu se uvolní, až koš vysypeš.",
                fontSize = 14.sp, color = Brand.Mute, modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("${countItems(entries.size)} · ${formatSize(total)}", highlight = true)
                Spacer(Modifier.weight(1f))
                if (entries.isNotEmpty()) {
                    val allOn = chosen.size == entries.size
                    TextButton(onClick = { vm.setAll(entries.map { it.id }, !allOn) }) {
                        Text(if (allOn) "Zrušit výběr" else "Vybrat vše", color = Brand.Blue)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.weight(1f)) {
            if (entries.isEmpty()) {
                Text(
                    "Koš je prázdný.", Modifier.align(Alignment.Center),
                    fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Brand.Mute,
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    items(entries, key = { it.id }) { e ->
                        val asFile = FileItem(e.trashedPath, e.size, e.deletedAt, FileScanner.categorize(e.name), displayName = e.name)
                        FileRow(
                            asFile, vm.isSelected(e.id), { vm.toggle(e.id) },
                            caption = "${prettyFolder(e.originalPath.substringBeforeLast('/'))} · zbývá ${e.daysLeft} dní",
                            onPreview = { vm.showPreview(asFile, e.id) },
                        )
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (chosen.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(
                        "Obnovit (${chosen.size})", onClick = { vm.restore(chosen.map { it.id }.toSet()) },
                        modifier = Modifier.weight(1f), color = Brand.Blue, enabled = !vm.working,
                    )
                    GhostButton(
                        "Smazat natrvalo", onClick = { confirmIds = chosen.map { it.id }.toSet() },
                        modifier = Modifier.weight(1f), color = Brand.Danger, enabled = !vm.working,
                    )
                }
            }
            GoButton(
                "Vysypat koš · ${formatSize(total)}",
                onClick = { confirmIds = entries.map { it.id }.toSet() },
                enabled = entries.isNotEmpty() && !vm.working,
            )
        }
    }

    val ids = confirmIds
    if (ids != null) {
        val bytes = entries.filter { it.id in ids }.sumOf { it.size }
        AlertDialog(
            onDismissRequest = { confirmIds = null },
            containerColor = Brand.Card2,
            title = { Text("Smazat natrvalo?", fontFamily = Exo2, fontWeight = FontWeight.ExtraBold) },
            text = { Text("${countItems(ids.size)} (${formatSize(bytes)}) se smaže a už nepůjde obnovit.", color = Brand.Ink) },
            confirmButton = {
                TextButton(onClick = { confirmIds = null; vm.purge(ids) }) {
                    Text("Smazat", color = Brand.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmIds = null }) { Text("Zrušit", color = Brand.Mute) } },
        )
    }
}
