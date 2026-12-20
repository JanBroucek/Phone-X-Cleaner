package cz.definitivesolution.phonexcleaner.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import cz.definitivesolution.phonexcleaner.data.AppFilter
import cz.definitivesolution.phonexcleaner.data.AppInfo
import cz.definitivesolution.phonexcleaner.data.AppIntents
import cz.definitivesolution.phonexcleaner.data.AppUsage
import cz.definitivesolution.phonexcleaner.data.Tip
import cz.definitivesolution.phonexcleaner.data.TipState
import cz.definitivesolution.phonexcleaner.data.UsageAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Amber = Color(0xFFFFB547)

/** Otevře první cíl, který v telefonu existuje (Samsung má vlastní obrazovky, jinde obecné). */
fun openFirst(context: Context, intents: List<Intent>) {
    for (i in intents) {
        try {
            context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
        } catch (e: Exception) {
            // zkusíme další
        }
    }
    android.widget.Toast.makeText(context, "Toto nastavení se nepodařilo otevřít.", android.widget.Toast.LENGTH_SHORT).show()
}

@Composable
private fun AppIcon(pkg: String) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) {
            try {
                context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Brand.Card2), contentAlignment = Alignment.Center) {
        icon?.let { Image(it, null, Modifier.size(40.dp)) }
    }
}

@Composable
private fun AppRow(app: AppInfo, caption: String, value: String, action: String?, onAction: () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(shape).background(Brand.Card)
            .border(1.dp, Brand.Line, shape).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.pkg)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(caption, fontSize = 12.sp, color = Brand.Mute, maxLines = 2)
            Text(value, fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, color = Brand.Blue, fontSize = 14.sp)
        }
        if (action != null) {
            Spacer(Modifier.width(8.dp))
            GhostButton(action, onClick = onAction, color = Brand.Danger)
        }
    }
}

/** Karta s žádostí o přístup k údajům o využití. */
@Composable
private fun UsageAccessCard(why: String) {
    val context = LocalContext.current
    BrandCard(glow = true) {
        IconTile(Icons.Outlined.QueryStats, size = 56.dp)
        Spacer(Modifier.height(12.dp))
        Text("Povol přístup k údajům o využití", fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        Spacer(Modifier.height(6.dp))
        Text(why, color = Brand.Mute, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        GoButton("Povolit přístup", onClick = { UsageAccess.request(context) })
        Spacer(Modifier.height(8.dp))
        Text("V seznamu najdi Phone-X-Cleaner a zapni „Povolit přístup k využití“.", fontSize = 13.sp, color = Brand.Mute)
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Brand.Blue)
    }
}

@Composable
fun CacheScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.afterCacheClear(it.resultCode == Activity.RESULT_OK)
    }
    val list = vm.apps.orEmpty().filter { it.cacheBytes > 0 }.sortedByDescending { it.cacheBytes }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
        item {
            TopBar("Mezipaměť", onBack = vm::back)
            Text(
                "Dočasná data aplikací (náhledy, stažené obrázky). Vymazání je bezpečné: zůstaneš přihlášený a nic nezmizí, " +
                    "aplikace si jen při dalším spuštění část dat stáhnou znovu.",
                fontSize = 14.sp, color = Brand.Mute, modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 14.dp),
            )
        }
        item {
            BrandCard(glow = true) {
                Text("MEZIPAMĚŤ APLIKACÍ", fontFamily = Orbitron, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Brand.Blue)
                if (vm.usageGranted && vm.apps != null) {
                    Text(formatSize(list.sumOf { it.cacheBytes }), fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp)
                    Text("v ${apps(list.size)}", color = Brand.Mute)
                } else {
                    Text("Velikost uvidíš po povolení přístupu níže.", color = Brand.Mute, fontSize = 14.sp)
                }
                Spacer(Modifier.height(14.dp))
                GoButton("Vymazat mezipaměť všech aplikací", onClick = {
                    try {
                        launcher.launch(AppIntents.clearAllCaches())
                    } catch (e: Exception) {
                        openFirst(context, listOf(AppIntents.storageSettings()))
                    }
                })
                Spacer(Modifier.height(8.dp))
                Text("Telefon se ještě zeptá na potvrzení.", fontSize = 13.sp, color = Brand.Mute)
            }
        }
        if (!vm.usageGranted) {
            item { Spacer(Modifier.height(16.dp)); UsageAccessCard("Bez něj nevidím, kolik mezipaměti má která aplikace. Vymazat ji jde i bez toho.") }
        } else if (vm.apps == null) {
            item { Loading() }
        } else if (list.isNotEmpty()) {
            item { SectionLabel("NEJVĚTŠÍ MEZIPAMĚŤ · KLEPNUTÍM VYMAŽEŠ JEN JEDNU APLIKACI") }
            items(list.take(40), key = { it.pkg }) { a ->
                AppRow(
                    a, "Aplikace a data ${formatSize(a.totalBytes)}", formatSize(a.cacheBytes), null, {},
                ) { openFirst(context, listOf(AppIntents.details(a.pkg))) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val uninstall = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.loadApps() }
    val all = vm.apps
    val list = all?.let { AppUsage.filter(it, vm.appFilter) }.orEmpty()
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
        item {
            TopBar("Aplikace", onBack = vm::back)
            Text(
                "Aplikace, které jsi nespustil aspoň ${AppUsage.UNUSED_DAYS} dní. Odinstalace vždy potvrzuješ v okně telefonu. " +
                    "Předinstalované aplikace Samsungu nejdou odinstalovat, ale jdou vypnout.",
                fontSize = 14.sp, color = Brand.Mute, modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 12.dp),
            )
        }
        if (!vm.usageGranted) {
            item { UsageAccessCard("Bez něj nevím, kdy jsi kterou aplikaci naposledy použil a kolik zabírá.") }
            return@LazyColumn
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppFilter.entries.forEach { f ->
                    val n = all?.let { AppUsage.filter(it, f).size }
                    Box(Modifier.clip(RoundedCornerShape(999.dp)).clickable { vm.appFilter = f }) {
                        Pill(if (n != null) "${f.label} ($n)" else f.label, highlight = vm.appFilter == f)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (all == null) {
            item { Loading() }
        } else if (list.isEmpty()) {
            item {
                Text(
                    "Nic tu není. 🎉", Modifier.fillMaxWidth().padding(32.dp),
                    fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Brand.Mute,
                )
            }
        } else {
            item {
                Pill("${apps(list.size)} · ${formatSize(list.sumOf { it.totalBytes })}", highlight = true)
                Spacer(Modifier.height(10.dp))
            }
            items(list, key = { it.pkg }) { a ->
                val used = if (a.lastUsed == 0L) "Žádné použití za poslední rok" else "Naposledy ${ago(a.lastUsed)}"
                AppRow(
                    a, "$used · nainstalováno ${formatDate(a.installedAt)}", formatSize(a.totalBytes),
                    action = if (a.isSystem) "Vypnout" else "Odinstalovat",
                    onAction = {
                        if (a.isSystem) openFirst(context, listOf(AppIntents.details(a.pkg)))
                        else try {
                            uninstall.launch(AppIntents.uninstall(a.pkg))
                        } catch (e: Exception) {
                            openFirst(context, listOf(AppIntents.details(a.pkg)))
                        }
                    },
                ) { openFirst(context, listOf(AppIntents.details(a.pkg))) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val b = vm.battery
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
        item { TopBar("Baterie a rychlost", onBack = vm::back) }
        item {
            Spacer(Modifier.height(8.dp))
            BrandCard(glow = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StorageRing(b.level / 100f, label = if (b.charging) "nabíjí se" else "baterie")
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("BATERIE", fontFamily = Orbitron, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Brand.Blue)
                        Text("Stav: ${b.health}", fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        Text(if (b.charging) "Připojeno k nabíječce" else "Na baterii", color = Brand.Mute, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    b.temperatureC?.let { Pill("Teplota ${String.format(java.util.Locale.forLanguageTag("cs-CZ"), "%.1f", it)} °C", highlight = it < 40f) }
                    b.cycles?.let { Pill("Nabíjecí cykly $it") }
                    b.voltageMv?.let { Pill("Napětí ${String.format(java.util.Locale.forLanguageTag("cs-CZ"), "%.2f", it / 1000f)} V") }
                }
            }
        }
        val top = vm.apps.orEmpty().filter { it.foreground7d > 0 }.sortedByDescending { it.foreground7d }.take(5)
        if (top.isNotEmpty()) {
            item {
                SectionLabel("NEJVÍC NA OBRAZOVCE ZA 7 DNÍ")
                Text(
                    "Nejvíc baterie spotřebuje svítící displej, takže tyhle aplikace ji berou nejvíc.",
                    fontSize = 13.sp, color = Brand.Mute, modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            items(top, key = { "top_" + it.pkg }) { a ->
                AppRow(a, "Denně průměrně ${formatDuration(a.foreground7d / 7)}", formatDuration(a.foreground7d), null, {}) {
                    openFirst(context, listOf(AppIntents.details(a.pkg)))
                }
            }
        } else if (!vm.usageGranted) {
            item {
                Spacer(Modifier.height(16.dp))
                UsageAccessCard("Pak ti ukážu, které aplikace máš nejvíc na obrazovce a berou nejvíc baterie.")
            }
        }
        item { SectionLabel("DOPORUČENÍ PRO SAMSUNG Z FLIP 3") }
        items(vm.tips, key = { it.title }) { t -> TipCard(t) { openFirst(context, t.intents) } }
        item {
            SectionLabel("PROČ TU NENÍ TLAČÍTKO „ZRYCHLIT“")
            BrandCard {
                Text(
                    "Ukončování aplikací v paměti telefon nezrychlí. Android je hned spustí znovu a spotřebuje tím víc baterie. " +
                        "Skutečně pomáhá dost volného místa v úložišti, méně aplikací běžících na pozadí, aktuální systém a občasný restart.",
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun TipCard(t: Tip, onAction: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val color = when (t.state) {
        TipState.OK -> Brand.Blue
        TipState.WARN -> Amber
        TipState.INFO -> Brand.Mute
    }
    Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(shape).background(Brand.Card)
            .border(1.dp, if (t.state == TipState.WARN) Amber.copy(alpha = 0.5f) else Brand.Line, shape).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(t.status, color = color, fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(t.advice, fontSize = 13.sp, color = Brand.Mute)
        Spacer(Modifier.height(10.dp))
        GhostButton(t.action, onClick = onAction, color = Brand.Blue)
    }
}
