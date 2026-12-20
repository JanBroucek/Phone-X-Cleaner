package cz.definitivesolution.phonexcleaner.ui

import android.media.ThumbnailUtils
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.definitivesolution.phonexcleaner.R
import cz.definitivesolution.phonexcleaner.data.Category
import cz.definitivesolution.phonexcleaner.data.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Hlavička: logo P·X·C + PHONE-X-CLEANER by Definitive Solution */
@Composable
fun BrandHeader(modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.logo_pxc), contentDescription = "Logo Phone-X-Cleaner", modifier = Modifier.width(66.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                buildAnnotatedString {
                    append("PHONE-")
                    withStyle(SpanStyle(color = Brand.Blue, fontSize = 22.sp)) { append("X") }
                    append("-CLEANER")
                },
                fontFamily = Orbitron, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                color = Brand.Ink, maxLines = 1, letterSpacing = 0.3.sp,
            )
            Text("by Definitive Solution", fontSize = 12.sp, color = Brand.Mute)
        }
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zpět", tint = Brand.Ink)
        }
        Text(title, fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = Brand.Ink)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier.padding(top = 26.dp, bottom = 10.dp),
        fontFamily = Exo2, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Brand.Mute,
    )
}

@Composable
fun BrandCard(modifier: Modifier = Modifier, glow: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brand.Card)
            .then(
                if (glow) Modifier.background(
                    Brush.radialGradient(listOf(Brand.Blue.copy(alpha = 0.26f), Color.Transparent), center = Offset(700f, 150f), radius = 700f),
                ) else Modifier,
            )
            .border(1.dp, Brand.Line, shape)
            .padding(20.dp),
        content = content,
    )
}

/** Hlavní tlačítko s modrým přechodem (jako „Začít trénink“ v One-X-Day). */
@Composable
fun GoButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(if (enabled) Brand.Grad else SolidColor(Brand.Card2), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) Color.White else Brand.Mute, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Brand.Ink, enabled: Boolean = true) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(Brand.Card, shape)
            .border(1.dp, Brand.Line, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) color else Brand.Mute, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    val shape = RoundedCornerShape(999.dp)
    Text(
        text,
        modifier
            .clip(shape)
            .background(if (highlight) Brand.Blue.copy(alpha = 0.15f) else Brand.Card2)
            .border(1.dp, if (highlight) Brand.Blue else Brand.Line, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        fontSize = 13.sp, color = if (highlight) Color(0xFFCFE6FF) else Brand.Ink,
    )
}

/** Ikona na tmavomodré dlaždici, jako u řádků v One-X-Day. */
@Composable
fun IconTile(icon: ImageVector, size: Dp = 52.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(Brand.TileGrad),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(26.dp)) }
}

/** Řádek v přehledu: ikona, název, popis a modrá hodnota vpravo. */
@Composable
fun NavRow(icon: ImageVector, title: String, subtitle: String, value: String, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape)
            .background(Brand.Card)
            .border(1.dp, Brand.Line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, fontSize = 13.sp, color = Brand.Mute)
        }
        Text(value, fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, color = Brand.Blue, fontSize = 16.sp, maxLines = 1)
    }
}

/** Kruh obsazenosti úložiště. */
@Composable
fun StorageRing(fraction: Float, modifier: Modifier = Modifier, label: String = "obsazeno") {
    Box(modifier.size(124.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2
            val arcSize = GSize(size.width - stroke, size.height - stroke)
            drawArc(Brand.Line, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(Brand.Grad, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(fraction * 100).toInt()} %", fontFamily = Orbitron, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Text(label, fontSize = 12.sp, color = Brand.Mute)
        }
    }
}

/** Tenký pruh s modrým přechodem. */
@Composable
fun Bar(fraction: Float, modifier: Modifier = Modifier, muted: Boolean = false) {
    Box(modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Brand.Card2)) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0.005f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp))
                .background(if (muted) SolidColor(Brand.Mute) else Brand.Grad),
        )
    }
}

val Category.icon: ImageVector
    get() = when (this) {
        Category.IMAGE -> Icons.Outlined.Image
        Category.VIDEO -> Icons.Outlined.Movie
        Category.AUDIO -> Icons.Outlined.MusicNote
        Category.DOCUMENT -> Icons.Outlined.Description
        Category.APK -> Icons.Outlined.Android
        Category.ARCHIVE -> Icons.Outlined.Archive
        Category.OTHER -> Icons.Outlined.InsertDriveFile
    }

private object Thumbs {
    private val cache = LruCache<String, ImageBitmap>(200)

    fun load(path: String, category: Category): ImageBitmap? {
        cache.get(path)?.let { return it }
        if (category != Category.IMAGE && category != Category.VIDEO) return null
        return try {
            val f = File(path)
            val s = Size(192, 192)
            val bmp = if (category == Category.IMAGE) ThumbnailUtils.createImageThumbnail(f, s, null)
            else ThumbnailUtils.createVideoThumbnail(f, s, null)
            bmp.asImageBitmap().also { cache.put(path, it) }
        } catch (e: Exception) {
            null
        }
    }
}

/** Náhled fotky/videa, u ostatních souborů ikona typu. */
@Composable
fun FileThumb(path: String, category: Category, isDirectory: Boolean = false, onClick: (() -> Unit)? = null) {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { Thumbs.load(path, category) }
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(52.dp).clip(shape).background(Brand.TileGrad)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Zobrazit náhled", onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) {
            Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(if (isDirectory) Icons.Outlined.Folder else category.icon, null, tint = Brand.Blue, modifier = Modifier.size(24.dp))
        }
        if (category == Category.VIDEO && b != null) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Řádek souboru se zaškrtávátkem. */
@Composable
fun FileRow(
    item: FileItem,
    checked: Boolean,
    onToggle: () -> Unit,
    caption: String = "${prettyFolder(item.folder)} · ${formatDate(item.modified)}",
    badge: String? = null,
    onPreview: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape)
            .background(Brand.Card)
            .border(1.dp, if (checked) Brand.Blue.copy(alpha = 0.6f) else Brand.Line, shape)
            .clickable(onClick = onToggle)
            .padding(start = 2.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked, onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = Brand.Blue, uncheckedColor = Brand.Mute, checkmarkColor = Color.White),
        )
        FileThumb(item.path, item.category, item.isDirectory, onClick = onPreview)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(caption, fontSize = 12.sp, color = Brand.Mute, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (badge != null) {
                Spacer(Modifier.height(4.dp))
                Pill(badge, highlight = true)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (item.isDirectory) "—" else formatSize(item.size),
            fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, color = Brand.Blue, fontSize = 15.sp, maxLines = 1,
        )
    }
}
