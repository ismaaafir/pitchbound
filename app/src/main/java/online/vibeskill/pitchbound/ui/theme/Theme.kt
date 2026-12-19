package online.vibeskill.pitchbound.ui.theme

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
import online.vibeskill.pitchbound.R

/** "Floodlit pitch at night": deep turf greens, chalk-line white, one amber spotlight colour. */
object Pb {
    val Night = Color(0xFF07160F)
    val Turf = Color(0xFF0F2A1D)
    val TurfHigh = Color(0xFF173A28)
    val Line = Color(0xFF24503A)
    val Chalk = Color(0xFFF4F1E6)
    val ChalkDim = Color(0xFFAFC0B2)
    val Amber = Color(0xFFFFBE3D)
    val AmberDeep = Color(0xFFE08A00)
    val Win = Color(0xFF3DDC84)
    val Loss = Color(0xFFFF5F52)
    val Draw = Color(0xFF9FB3C8)
    val GrassA = Color(0xFF1E6B3A)
    val GrassB = Color(0xFF1A5F33)

    val amberGlow = Brush.verticalGradient(listOf(Amber, AmberDeep))
    val cardGlow = Brush.verticalGradient(listOf(TurfHigh, Turf))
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

/** Inter 4.0 (SIL OFL 1.1, licenses/Inter-OFL.txt), subset to Latin incl. Turkish, Vietnamese and Cyrillic, bundled in res/font. */
val Display = FontFamily(Font(R.font.display_black, FontWeight.Black))
val Body = FontFamily(
    Font(R.font.body_regular, FontWeight.Normal),
    Font(R.font.body_semibold, FontWeight.SemiBold),
    Font(R.font.body_bold, FontWeight.Bold),
)
/** Numbers use Inter's display cut too: tall, tight, scoreboard-like. */
val Numbers = Display

private val type = Typography(
    displayMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = (-1).sp),
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 24.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.4.sp),
    labelMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp),
    labelSmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.8.sp),
)

@Composable
fun PitchboundTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, typography = type, content = content)
