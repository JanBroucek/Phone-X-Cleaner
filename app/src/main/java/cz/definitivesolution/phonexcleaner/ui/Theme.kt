package cz.definitivesolution.phonexcleaner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cz.definitivesolution.phonexcleaner.R

/** Barvy Definitive Solution (stejné jako One-X-Day). */
object Brand {
    val Bg = Color(0xFF0B0B0D)
    val Ink = Color(0xFFF3F4F7)
    val Mute = Color(0xFF8D909C)
    val Line = Color(0xFF26272E)
    val Card = Color(0xFF141519)
    val Card2 = Color(0xFF1B1C22)
    val Blue = Color(0xFF2491FF)
    val Danger = Color(0xFFFF6B6B)
    val Grad = Brush.linearGradient(listOf(Color(0xFF55B4FF), Color(0xFF1E7BFF), Color(0xFF0A55F0)))
    val TileGrad = Brush.linearGradient(listOf(Color(0xFF103A6B), Color(0xFF0A1C33)))
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
val Exo2 = FontFamily(
    Font(R.font.exo2_semibold, FontWeight.SemiBold),
    Font(R.font.exo2_extrabold, FontWeight.ExtraBold),
)
val Orbitron = FontFamily(Font(R.font.orbitron_extrabold, FontWeight.ExtraBold))

private val base = TextStyle(fontFamily = Inter, color = Brand.Ink)

private val typography = Typography(
    bodyLarge = base.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = base.copy(fontSize = 13.sp, lineHeight = 18.sp, color = Brand.Mute),
    labelLarge = base.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = base.copy(fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
    titleMedium = base.copy(fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
    headlineSmall = base.copy(fontFamily = Exo2, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
)

@Composable
fun PhoneXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Brand.Blue,
            onPrimary = Color.White,
            background = Brand.Bg,
            onBackground = Brand.Ink,
            surface = Brand.Card,
            onSurface = Brand.Ink,
            surfaceVariant = Brand.Card2,
            onSurfaceVariant = Brand.Mute,
            surfaceContainerHigh = Brand.Card2,
            outline = Brand.Line,
            error = Brand.Danger,
        ),
        typography = typography,
        content = content,
    )
}
