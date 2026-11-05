package online.vibeskill.pitchbound.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** "Floodlit pitch at night": deep turf greens, chalk-line white, one amber spotlight colour. */
object Pb {
    val Night = Color(0xFF0B1F17)
    val Turf = Color(0xFF12301F)
    val TurfHigh = Color(0xFF1A4430)
    val Line = Color(0xFF2B5C43)
    val Chalk = Color(0xFFF2F0E6)
    val ChalkDim = Color(0xFFB9C4B8)
    val Amber = Color(0xFFF5B841)
    val Win = Color(0xFF4CC38A)
    val Loss = Color(0xFFFF6B5B)
    val Draw = Color(0xFF9FB3C8)
}

private val colors = darkColorScheme(
    primary = Pb.Amber, onPrimary = Color(0xFF1C1300),
    secondary = Pb.Win, onSecondary = Color(0xFF00210F),
    background = Pb.Night, onBackground = Pb.Chalk,
    surface = Pb.Turf, onSurface = Pb.Chalk,
    surfaceVariant = Pb.TurfHigh, onSurfaceVariant = Pb.ChalkDim,
    surfaceContainer = Pb.Turf, surfaceContainerHigh = Pb.TurfHigh,
    outline = Pb.Line, error = Pb.Loss,
)

private val display = FontFamily.SansSerif
val Numbers = FontFamily.Monospace

private val type = Typography(
    displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontFamily = display, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = display, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = display, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.8.sp),
    labelSmall = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.8.sp),
)

@Composable
fun PitchboundTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, typography = type, content = content)
