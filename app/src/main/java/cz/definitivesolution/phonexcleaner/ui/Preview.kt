package cz.definitivesolution.phonexcleaner.ui

import android.content.Context
import android.content.Intent
import android.graphics.ImageDecoder
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import cz.definitivesolution.phonexcleaner.data.Category
import cz.definitivesolution.phonexcleaner.data.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Co se má zobrazit v náhledu a jak přepnout označení ke smazání. */
data class PreviewRequest(
    val item: FileItem,
    val key: String,
    /** Přepne označení; může ho odmítnout (např. poslední kopie duplicity). */
    val onToggle: () -> Unit,
)

/** Otevře soubor v jiné aplikaci (galerie, přehrávač, prohlížeč PDF…). */
fun openExternally(context: Context, path: String) {
    try {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", File(path))
        val type = context.contentResolver.getType(uri) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Otevřít v aplikaci"))
    } catch (e: Exception) {
        android.widget.Toast.makeText(context, "Soubor nejde otevřít.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun PreviewDialog(req: PreviewRequest, selected: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val item = req.item
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Zavřít", tint = Brand.Ink) }
                Column(Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${formatSize(item.size)} · ${formatDate(item.modified)} · ${prettyFolder(item.folder)}",
                        fontSize = 12.sp, color = Brand.Mute, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (item.category) {
                    Category.IMAGE -> ZoomableImage(item.path)
                    Category.VIDEO -> VideoPlayer(item.path)
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FileThumb(item.path, item.category, item.isDirectory)
                        Spacer(Modifier.height(12.dp))
                        Text("Náhled není k dispozici.", color = Brand.Mute)
                        Text("Otevři soubor v aplikaci níže.", color = Brand.Mute, fontSize = 13.sp)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(Brand.Bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(if (selected) "Označeno ke smazání" else "Ponechat", highlight = selected)
                    Spacer(Modifier.weight(1f))
                    if (!item.isDirectory) {
                        GhostButton("Otevřít v aplikaci", onClick = { openExternally(context, item.path) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selected) {
                        GhostButton("Ponechat", onClick = req.onToggle, modifier = Modifier.weight(1f), color = Brand.Blue)
                    } else {
                        GoButton("Označit ke smazání", onClick = req.onToggle, modifier = Modifier.weight(1f))
                    }
                    GhostButton("Hotovo", onClick = onClose, modifier = Modifier.width(110.dp))
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(path: String) {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            try {
                // ImageDecoder sám otočí fotku podle EXIF a zmenší ji na rozumnou velikost.
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path))) { decoder, info, _ ->
                    val longest = maxOf(info.size.width, info.size.height)
                    var sample = 1
                    while (longest / sample > 2400) sample *= 2
                    decoder.setTargetSampleSize(sample)
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val b = bmp
    if (b == null) {
        CircularProgressIndicator(color = Brand.Blue, modifier = Modifier.size(36.dp))
        return
    }
    Image(
        b, contentDescription = null, contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 6f)
                    offset = if (scale == 1f) Offset.Zero else offset + pan
                }
            }
            .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
    )
}

@Composable
private fun VideoPlayer(path: String) {
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { ctx ->
            VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoPath(path)
                setOnPreparedListener { start(); controller.show(3000) }
            }
        },
        onRelease = { it.stopPlayback() },
    )
}
