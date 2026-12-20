package online.vibeskill.pitchbound.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Training drill that uses the same drag-to-aim as a match moment: five balls in 20 seconds.
 * Shooting: beat the keeper into the gold ring. Passing: play the ball into the runner's path.
 * Hits turn into the session's bonus (0..3, each +20% progress). Skippable.
 */
@Composable
fun ShotDrill(skill: String, passing: Boolean, onDone: (level: Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val rnd = remember { Random(System.nanoTime()) }
    fun newTarget() = Offset(0.24f + rnd.nextFloat() * 0.52f, if (passing) 0.25f + rnd.nextFloat() * 0.3f else 0.22f + rnd.nextFloat() * 0.26f)
    var target by remember { mutableStateOf(newTarget()) }
    var aim by remember { mutableStateOf<Offset?>(null) }
    var shots by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf<String?>(null) }
    var t by remember { mutableFloatStateOf(0f) }          // seconds since start
    var busy by remember { mutableStateOf(false) }
    val ball = remember { Animatable(0f) }
    var shotTo by remember { mutableStateOf(Offset(0.5f, 0.88f)) }
    val total = 5
    val limit = 20f
    var ended by remember { mutableStateOf(false) }
    fun finish() {
        if (ended) return
        ended = true
        val level = when { hits >= 5 -> 3; hits >= 3 -> 2; hits >= 2 -> 1; else -> 0 }
        onDone(level)
    }
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) {
            withInfiniteAnimationFrameMillis { t = (it - start) / 1000f }
            if (t >= limit && !busy) { finish(); break }
        }
    }
    // the keeper shuffles across the line; the runner (passing) drifts across the pitch
    val keeperX = 0.5f + 0.2f * sin(t * 2.1f).toFloat()
    val runner = if (passing) Offset((target.x + 0.12f * sin(t * 1.6f)).coerceIn(0.12f, 0.88f), target.y) else target

    fun shoot(to: Offset) {
        if (busy || shots >= total) return
        busy = true
        shotTo = to
        scope.launch {
            ball.snapTo(0f)
            ball.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            val r = 0.075f
            val near = hypot((to.x - runner.x).toDouble(), (to.y - runner.y).toDouble() * 1.4) < r
            val saved = !passing && kotlin.math.abs(to.x - keeperX) < 0.085f && to.y > 0.3f
            val inGoal = passing || (to.x in 0.16f..0.84f && to.y in 0.16f..0.52f)
            val hit = near && !saved && inGoal
            last = when {
                hit -> if (passing) Tr.t("Perfect pass!") else Tr.t("Top bins!")
                saved -> Tr.t("Saved")
                !inGoal -> Tr.t("Off target")
                else -> if (passing) Tr.t("Behind him") else Tr.t("Missed the ring")
            }
            if (hit) { hits++; haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
            shots++
            delay(450)
            target = newTarget()
            aim = null
            busy = false
            if (shots >= total) { delay(250); finish() }
        }
    }

    Dialog(onDismissRequest = { onDone(0) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Pb.Night).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Tr.f("{0} drill", skill), color = Pb.Chalk, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(if (passing) Tr.t("Drag to aim, let go to pass. Hit the runner's path.") else Tr.t("Drag to aim, let go to shoot. Beat the keeper into the gold ring."),
                color = Pb.ChalkDim, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Tr.f("Hits {0} of {1}", hits, shots), color = Pb.Win, fontWeight = FontWeight.Bold)
                Text("${(limit - t).coerceAtLeast(0f).toInt()} s", color = Pb.Amber, fontWeight = FontWeight.Bold)
                Text(Tr.f("Ball {0}/{1}", (shots + 1).coerceAtMost(total), total), color = Pb.Chalk)
            }
            Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp)) {
                Canvas(Modifier.fillMaxSize().testTag("drill_pitch").pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { if (!busy) aim = Offset(it.x / size.width, it.y / size.height) },
                        onDrag = { c, _ -> if (!busy) aim = Offset((c.position.x / size.width).coerceIn(0f, 1f), (c.position.y / size.height).coerceIn(0.05f, 0.8f)) },
                        onDragEnd = { aim?.let { shoot(it) } },
                    )
                }) {
                    val w = size.width; val h = size.height
                    // grass stripes
                    for (i in 0 until 10) drawRect(if (i % 2 == 0) Pb.GrassA else Pb.GrassB, Offset(0f, h * i / 10f), androidx.compose.ui.geometry.Size(w, h / 10f + 1))
                    val line = Color.White.copy(alpha = 0.55f)
                    if (!passing) {
                        // goal frame and net
                        val l = w * 0.16f; val r = w * 0.84f; val top = h * 0.16f; val bot = h * 0.52f
                        for (k in 1 until 12) drawLine(Color.White.copy(alpha = 0.18f), Offset(l + (r - l) * k / 12f, top), Offset(l + (r - l) * k / 12f, bot), 2f)
                        for (k in 1 until 6) drawLine(Color.White.copy(alpha = 0.18f), Offset(l, top + (bot - top) * k / 6f), Offset(r, top + (bot - top) * k / 6f), 2f)
                        drawLine(Color.White, Offset(l, bot), Offset(l, top), 10f); drawLine(Color.White, Offset(r, bot), Offset(r, top), 10f); drawLine(Color.White, Offset(l, top), Offset(r, top), 10f)
                        drawLine(line, Offset(0f, bot), Offset(w, bot), 4f)
                        drawLine(line, Offset(w * 0.08f, h * 0.72f), Offset(w * 0.92f, h * 0.72f), 4f)
                    } else {
                        drawLine(line, Offset(0f, h * 0.15f), Offset(w, h * 0.15f), 4f)
                        drawCircle(line, w * 0.14f, Offset(w * 0.5f, h * 0.8f), style = Stroke(4f))
                    }
                    // gold ring: the target
                    val tc = Offset(runner.x * w, runner.y * h)
                    drawCircle(Pb.Amber.copy(alpha = 0.25f), w * 0.075f, tc)
                    drawCircle(Pb.Amber, w * 0.075f, tc, style = Stroke(6f))
                    if (passing) { // the runner
                        drawCircle(Color(0xFF1565C0), w * 0.035f, tc + Offset(0f, -w * 0.02f)); drawCircle(Color(0xFFE8B48A), w * 0.022f, tc + Offset(0f, -w * 0.07f))
                    } else { // the keeper
                        val kx = keeperX * w; val ky = h * 0.44f
                        drawRect(Color(0xFFE53935), Offset(kx - w * 0.04f, ky - h * 0.09f), androidx.compose.ui.geometry.Size(w * 0.08f, h * 0.1f))
                        drawLine(Color(0xFFE53935), Offset(kx - w * 0.04f, ky - h * 0.08f), Offset(kx - w * 0.085f, ky - h * 0.13f), 14f)
                        drawLine(Color(0xFFE53935), Offset(kx + w * 0.04f, ky - h * 0.08f), Offset(kx + w * 0.085f, ky - h * 0.13f), 14f)
                        drawCircle(Color(0xFFE8B48A), w * 0.025f, Offset(kx, ky - h * 0.12f))
                        drawLine(Color(0xFF212121), Offset(kx - w * 0.02f, ky), Offset(kx - w * 0.025f, ky + h * 0.06f), 12f)
                        drawLine(Color(0xFF212121), Offset(kx + w * 0.02f, ky), Offset(kx + w * 0.025f, ky + h * 0.06f), 12f)
                    }
                    // aim marker
                    aim?.let { a ->
                        val p = Offset(a.x * w, a.y * h)
                        drawLine(Color.White.copy(alpha = 0.5f), Offset(w * 0.5f, h * 0.88f), p, 3f)
                        drawCircle(Color.White, 18f, p, style = Stroke(4f)); drawCircle(Color.White, 4f, p)
                    }
                    // the ball: from the spot to where it was aimed, getting smaller as it travels
                    val f = ball.value
                    val from = Offset(w * 0.5f, h * 0.88f)
                    val to = Offset(shotTo.x * w, shotTo.y * h)
                    val bp = if (busy) from + (to - from) * f else from
                    drawCircle(Color.Black.copy(alpha = 0.3f), w * 0.03f * (1 - 0.45f * if (busy) f else 0f), bp + Offset(6f, 8f))
                    drawCircle(Color.White, w * 0.03f * (1 - 0.45f * if (busy) f else 0f), bp)
                }
                last?.let { Text(it, color = Pb.Chalk, fontSize = 26.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center).background(Color(0xCC07160F)).padding(horizontal = 14.dp, vertical = 6.dp)) }
            }
            Text(Tr.t("2 hits: +20% · 3 hits: +40% · 5 hits: +60% to this session"), color = Pb.ChalkDim, fontSize = 12.sp)
            TextButton(onClick = { onDone(0) }, modifier = Modifier.testTag("drill_skip")) { Text(Tr.t("Skip drill"), color = Pb.Chalk) }
        }
    }
}
