package online.vibeskill.pitchbound.ui

import online.vibeskill.pitchbound.core.i18n.Tr

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.abs

/** Goal mouth in pitch-width fractions, and the aim zone for the 1st/2nd/3rd option (left, centre, right). */
private const val GOAL_L = 0.43f
private const val GOAL_R = 0.57f
private const val GOAL_Y = 0.04f
private val ZONES = listOf(0.455f, 0.5f, 0.545f)

/** Aim quality from where the shot crosses the goal line: wide = -1, dead on the zone = +1. */
internal fun aimQuality(xOnGoalLine: Float, zoneX: Float): Double {
    if (xOnGoalLine < GOAL_L + 0.004f || xOnGoalLine > GOAL_R - 0.004f) return -1.0
    return (1.0 - abs(xOnGoalLine - zoneX) / 0.045).coerceIn(-1.0, 1.0)
}

private fun ballFor(scenarioId: String) = when (scenarioId) {
    "one_on_one" -> Offset(0.5f, 0.55f)
    "edge_of_box" -> Offset(0.46f, 0.52f)
    "free_kick" -> Offset(0.5f, 0.72f)
    "corner_header" -> Offset(0.68f, 0.20f)
    else -> Offset(0.5f, 0.62f)
}

private fun DrawScope.pitchBackground(scenarioId: String) {
    val w = size.width; val h = size.height
    for (i in 0 until 8) drawRect(if (i % 2 == 0) Pb.GrassA else Pb.GrassB, Offset(0f, h * i / 8), Size(w, h / 8))
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), center = Offset(w / 2, h * 0.45f), radius = w * 0.8f))
    val line = Color.White.copy(alpha = 0.75f); val sw = w * 0.006f
    drawRect(line, Offset(w * 0.18f, h * GOAL_Y), Size(w * 0.64f, h * 0.42f), style = Stroke(sw))
    drawRect(line, Offset(w * 0.36f, h * GOAL_Y), Size(w * 0.28f, h * 0.15f), style = Stroke(sw))
    drawLine(line, Offset(0f, h * GOAL_Y), Offset(w, h * GOAL_Y), sw)
    // goal net
    drawRect(Color.White.copy(alpha = 0.12f), Offset(w * GOAL_L, 0f), Size(w * (GOAL_R - GOAL_L), h * GOAL_Y))
    drawRect(Color.White, Offset(w * GOAL_L, 0f), Size(w * (GOAL_R - GOAL_L), h * GOAL_Y), style = Stroke(sw * 1.6f))
    val opp = Color(0xFFFF6B5B)
    drawCircle(opp, w * 0.022f, Offset(w * 0.5f, h * (if (scenarioId == "one_on_one") 0.38f else 0.10f)))
    if (scenarioId == "free_kick") for (i in 0..3) drawCircle(opp, w * 0.02f, Offset(w * (0.41f + i * 0.06f), h * 0.52f))
    if (scenarioId == "edge_of_box") { drawCircle(opp, w * 0.02f, Offset(w * 0.38f, h * 0.44f)); drawCircle(opp, w * 0.02f, Offset(w * 0.56f, h * 0.46f)) }
}

/**
 * Drag-to-aim: swipe from the ball toward the goal. The live chance updates while dragging; on release
 * the ball flies and [onShot] gets the aim quality (-1..1). [chanceFor] maps aim quality to the shown chance.
 */
@Composable
fun AimPitch(scenarioId: String, optionIndex: Int, chanceFor: (Double) -> Double, onShot: (Double) -> Unit) {
    val zone = ZONES[optionIndex.coerceIn(0, 2)]
    val ball0 = ballFor(scenarioId)
    var drag by remember { mutableStateOf<Offset?>(null) }   // aim point in fractions, on the goal line
    var quality by remember { mutableStateOf(0.0) }
    var fired by remember { mutableStateOf(false) }
    val flight = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val chance = chanceFor(if (drag == null) 0.0 else quality)
        Text(
            if (drag == null) Tr.t("Swipe from the ball to aim") else if (quality <= -1.0) Tr.f("WIDE!  {0}", pct(chance)) else Tr.f("CHANCE  {0}", pct(chance)),
            fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 22.sp,
            color = if (drag == null) Pb.ChalkDim else oddsColor(chance), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("aim_chance"),
        )
        Spacer(Modifier.height(8.dp))
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(20.dp)).testTag("aim_pitch")
                .pointerInput(fired) {
                    if (fired) return@pointerInput
                    var start = Offset.Zero; var acc = Offset.Zero
                    detectDragGestures(
                        onDragStart = { start = it; acc = Offset.Zero },
                        onDrag = { ch, d ->
                            ch.consume(); acc += d
                            val w = size.width.toFloat(); val h = size.height.toFloat()
                            if (acc.y < -h * 0.03f) {
                                val bx = ball0.x * w; val by = ball0.y * h
                                val t = (by - GOAL_Y * h) / -acc.y
                                val x = (bx + acc.x * t) / w
                                drag = Offset(x, GOAL_Y); quality = aimQuality(x, zone)
                            } else drag = null
                        },
                        onDragEnd = {
                            if (drag == null) return@detectDragGestures
                            fired = true
                            val q = quality
                            scope.launch {
                                flight.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                onShot(q)
                            }
                        },
                        onDragCancel = { drag = null },
                    )
                },
        ) {
            val w = size.width; val h = size.height
            pitchBackground(scenarioId)
            // target zone
            drawCircle(Pb.Amber.copy(alpha = 0.35f), w * 0.03f, Offset(w * zone, h * GOAL_Y * 0.5f))
            drawCircle(Pb.Amber, w * 0.03f, Offset(w * zone, h * GOAL_Y * 0.5f), style = Stroke(w * 0.006f))
            val b = Offset(ball0.x * w, ball0.y * h)
            val aim = drag?.let { Offset(it.x * w, it.y * h * 0.5f) }
            if (aim != null && !fired) {
                val col = if (quality <= -1.0) Pb.Loss else oddsColor(chanceFor(quality))
                drawLine(col, b, aim, w * 0.01f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(w * 0.03f, w * 0.02f)))
                drawCircle(col, w * 0.016f, aim)
            }
            val pos = if (aim != null) b + (aim - b) * flight.value else b
            val r = w * 0.026f * (1f - 0.35f * flight.value)
            drawCircle(Color.Black.copy(alpha = 0.35f), r, pos + Offset(w * 0.006f, w * 0.01f))
            drawCircle(Color.White, r, pos)
            drawCircle(Color.Black, r * 0.35f, pos)
        }
    }
}
