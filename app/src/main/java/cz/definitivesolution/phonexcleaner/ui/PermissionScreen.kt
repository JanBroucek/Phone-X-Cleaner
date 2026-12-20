package cz.definitivesolution.phonexcleaner.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.definitivesolution.phonexcleaner.data.StorageAccess

@Composable
fun PermissionScreen() {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        BrandHeader()
        Spacer(Modifier.height(16.dp))
        BrandCard(glow = true) {
            IconTile(Icons.Outlined.Shield, size = 60.dp)
            Spacer(Modifier.height(14.dp))
            Text("Potřebuju přístup k souborům", fontFamily = Exo2, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 33.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Abych našel duplicity, velké a staré soubory, musím projít celé úložiště telefonu.",
                color = Brand.Mute,
            )
            Spacer(Modifier.height(14.dp))
            Promise("Všechno běží jen v telefonu, nic se nikam neodesílá.")
            Promise("Nic nesmažu bez tvého potvrzení.")
            Promise("Smazané soubory jsou 30 dní v koši aplikace a jde je obnovit.")
            Spacer(Modifier.height(18.dp))
            GoButton("Povolit přístup", onClick = { StorageAccess.request(context) })
            Spacer(Modifier.height(10.dp))
            Text(
                "V dalším okně zapni přepínač „Povolit přístup ke správě všech souborů“ a vrať se zpět.",
                fontSize = 13.sp, color = Brand.Mute,
            )
        }
    }
}

@Composable
private fun Promise(text: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Icon(Icons.Outlined.CheckCircle, null, tint = Brand.Blue, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 15.sp)
    }
}
