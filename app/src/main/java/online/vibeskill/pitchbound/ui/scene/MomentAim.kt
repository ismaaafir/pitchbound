package online.vibeskill.pitchbound.ui.scene

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.scene.*
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.roundToInt

/** Shape of the pitch view on every screen (portrait phones). */
const val SCENE_ASPECT = 0.78f

/**
 * The moment before the strike, on the angled pitch. One gesture does it all:
 * put your finger where you want the ball (drag to aim), keep it down to build power (the bar fills and
 * drains, so timing matters), and let go with a sideways flick to bend it. The odds update live.
 * Passing moments use power only; defensive moments don't come here (the call alone decides).
 */
@Composable
fun MomentAim(
    scenarioId: String,
    kind: String,
    optionIndex: Int,
    assist: Boolean,
    baseOdds: Double,
    oddsFor: (ShotInput) -> Double,
    colors: SceneColors,
    seed: Long,
    lean: Double = 0.0,
    modifier: Modifier = Modifier,
    /** Edge to edge (the full-screen moment) instead of the card shape. */
    fullScreen: Boolean = false,
    /** Training: a gold ring to hit, in goal-mouth coordinates (x -1..1, y 0..1), and no odds pill. */
    ring: Offset? = null,
    onShot: (ShotInput) -> Unit,
) {
    val scene = remember(scenarioId, optionIndex, seed) { MomentScene(scenarioId, kind, optionIndex, assist, false, true, ShotInput.NONE, seed, lean) }
    val renderer = remember(scene, colors) { SceneRenderer(scene, colors, sceneLabels()) }
    val haptics = LocalHapticFeedback.current
    val aims = ShotModel.aims(kind, assist, false)
    var target by remember(scene) { mutableStateOf(Offset(if (lean > 0.3) -0.55f else 0.55f, 0.3f)) }   // goal-mouth coords (x -1..1, y 0..1)
    var holding by remember { mutableStateOf(false) }
    var holdMs by remember { mutableLongStateOf(0L) }
    var curve by remember { mutableFloatStateOf(0f) }
    var fired by remember { mutableStateOf(false) }
    val power = powerAt(holdMs)
    // the clock runs while you aim: after 3 s the defenders close in and the chance drains away
    var aimMs by remember(scene) { mutableLongStateOf(0L) }
    var firedPressure by remember(scene) { mutableDoubleStateOf(0.0) }
    LaunchedEffect(scene) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (!fired) withInfiniteAnimationFrameMillis { aimMs = it - start }
    }
    val pressure = if (fired) firedPressure else ShotModel.pressureAt(kind, aimMs)
    val input = ShotInput(target.x.toDouble(), target.y.toDouble(), if (holding || fired) power else 0.62, curve.toDouble(), pressure)
    val odds = oddsFor(input)

    // the power bar fills while the finger is down
    LaunchedEffect(holding) {
        if (!holding) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        while (holding) { withInfiniteAnimationFrameMillis { holdMs = it - start } }
    }
    // idle breathing of the scene before the strike
    var idle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(scene) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { idle = ((it - start) % 4000) / 4000f }
    }

    Box(sceneBox(modifier, fullScreen).testTag("moment_play")) {
        Canvas(Modifier.fillMaxSize().pointerInput(scene) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (fired) return@awaitEachGesture
                val cam = Camera.forBallDistance(scene.ballStart.y, size.width.toDouble() / size.height, ballX = scene.ballStart.x)
                fun aimAt(p: Offset) {
                    if (!aims) return
                    val (x, y) = cam.unprojectGoal(p.x.toDouble() / size.width, p.y.toDouble() / size.height)
                    target = Offset(x.toFloat().coerceIn(-1.6f, 1.6f), y.toFloat().coerceIn(-0.1f, 1.5f))
                }
                aimAt(down.position)
                holdMs = 0; curve = 0f; holding = true
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val recent = ArrayDeque<Pair<Long, Float>>()
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) {
                        // sideways speed over the last 120 ms = curve
                        val now = ch.uptimeMillis
                        val old = recent.firstOrNull { now - it.first <= 120 }
                        val vx = if (old != null && now > old.first) (ch.position.x - old.second) / (now - old.first) else 0f
                        curve = (vx / (size.width / 900f)).coerceIn(-1f, 1f)
                        firedPressure = ShotModel.pressureAt(kind, aimMs)
                        holding = false; fired = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onShot(ShotInput(target.x.toDouble(), target.y.toDouble(), powerAt(holdMs), curve.toDouble(), firedPressure))
                        break
                    }
                    recent.addLast(ch.uptimeMillis to ch.position.x)
                    while (recent.size > 12) recent.removeFirst()
                    // big moves aim; small wobbles while holding do not
                    if (ch.positionChange().getDistance() > 1.5f) aimAt(ch.position)
                    ch.consume()
                }
            }
        }) {
            val tStill = (scene.tStrike - 0.12).coerceAtLeast(0.05) + 0.02 * sin(idle * 2 * PI)
            renderer.draw(ComposeCanvas2D(this), tStill)
            val w = size.width; val h = size.height
            val cam = Camera.forBallDistance(scene.ballStart.y, (w / h).toDouble(), ballX = scene.ballStart.x)
            if (ring != null) {
                val (rx, ry, rs) = cam.project(V3(ring.x.toDouble() * GOAL_HALF, 0.0, ring.y.toDouble() * GOAL_H))
                val rc = Offset((rx * w).toFloat(), (ry * h).toFloat()); val rr = (0.95 * rs * h).toFloat().coerceAtLeast(22f)
                drawCircle(Pb.Amber.copy(alpha = 0.28f), rr, rc); drawCircle(Pb.Amber, rr, rc, style = Stroke(6f))
            }
            if (aims) {
                // crosshair on the goal mouth
                val (sx, sy, sc) = cam.project(V3(target.x.toDouble() * GOAL_HALF, 0.0, target.y.toDouble() * GOAL_H))
                val c = Offset((sx * w).toFloat(), (sy * h).toFloat())
                val r = (0.45 * sc * h).toFloat().coerceAtLeast(14f)
                val col = if (abs(target.x) > 1f || target.y > 1f) Pb.Loss else Pb.Amber
                drawCircle(col, r, c, style = Stroke(4f))
                drawLine(col, c - Offset(r * 1.4f, 0f), c + Offset(r * 1.4f, 0f), 3f)
                drawLine(col, c - Offset(0f, r * 1.4f), c + Offset(0f, r * 1.4f), 3f)
                // the line of the shot, bending with the curve
                val (bx, by, _) = cam.project(scene.ballStart)
                val b = Offset((bx * w).toFloat(), (by * h).toFloat())
                val steps = 16
                var prev = b
                for (i in 1..steps) {
                    val u = i / steps.toFloat()
                    val p = Offset(b.x + (c.x - b.x) * u + sin(PI * u).toFloat() * curve * w * 0.08f, b.y + (c.y - b.y) * u - sin(PI * u).toFloat() * h * 0.04f)
                    if (i % 2 == 0) drawLine(col.copy(alpha = 0.7f), prev, p, 4f, StrokeCap.Round)
                    prev = p
                }
            }
            // pressure: red closing in from the edges
            if (pressure > 0) {
                val a = (0.55 * pressure).toFloat()
                val ew = w * (0.06f + 0.14f * pressure.toFloat())
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFFFF3B30).copy(alpha = a), Color.Transparent), 0f, ew), Offset.Zero, Size(ew, h))
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFFF3B30).copy(alpha = a)), w - ew, w), Offset(w - ew, 0f), Size(ew, h))
            }
            // power bar on the right
            val bw = w * 0.035f; val bh = h * 0.26f; val bxp = w * 0.95f; val byp = h * (if (fullScreen) 0.6f else 0.5f)
            drawRoundRect(Color.Black.copy(alpha = 0.45f), Offset(bxp, byp), Size(bw, bh), androidx.compose.ui.geometry.CornerRadius(bw / 2))
            val band = ShotModel.powerBand(kind, assist)
            val by0 = byp + bh * (1 - band.endInclusive.toFloat()); val by1 = byp + bh * (1 - band.start.toFloat())
            drawRect(Pb.Win.copy(alpha = 0.45f), Offset(bxp, by0), Size(bw, by1 - by0))
            val pv = input.power.toFloat()
            drawRoundRect(if (input.power in band) Pb.Amber else Pb.Loss, Offset(bxp, byp + bh * (1 - pv)), Size(bw, bh * pv), androidx.compose.ui.geometry.CornerRadius(bw / 2))
        }
        // live odds
        if (ring == null) Column(Modifier.align(Alignment.TopCenter).then(if (fullScreen) Modifier.statusBarsPadding().padding(top = 96.dp) else Modifier.padding(top = 10.dp))
            .clip(RoundedCornerShape(16.dp)).background(Color(0xF00B140F)).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(odds * 100).toInt()}%", fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 34.sp,
                color = if (odds >= baseOdds) Pb.Win else Pb.Loss, modifier = Modifier.testTag("live_odds"))
            // what the aim itself adds or costs, so skill is visible
            val delta = ((odds - baseOdds) * 100).roundToInt()
            Text(if (delta == 0) Tr.t("chance") else Tr.f("{0} from your aim", (if (delta > 0) "+" else "−") + kotlin.math.abs(delta) + "%"),
                color = if (delta > 0) Color(0xFF7CFF9E) else if (delta < 0) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
        Text(
            when {
                fired -> ""
                pressure > 0.05 -> Tr.t("Closing down! Shoot now")
                !aims -> Tr.t("Hold to weight the pass. Let go in the green.")
                kind == "dribble" -> Tr.t("Drag to pick your gap, hold to burst past")
                kind == "header" -> Tr.t("Drag to aim the header, hold for power")
                holding -> Tr.t("Let go in the green. Flick sideways to bend it.")
                lean > 0.3 -> Tr.t("The keeper leans right. Beat him to the left.")
                lean < -0.3 -> Tr.t("The keeper leans left. Beat him to the right.")
                else -> Tr.t("Drag to aim, hold for power")
            },
            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            // full screen: the hint sits under the odds, never over the player
            modifier = Modifier.align(if (fullScreen) Alignment.TopCenter else Alignment.BottomCenter).then(if (fullScreen) Modifier.statusBarsPadding().padding(top = 172.dp) else Modifier.padding(12.dp)).clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.66f)).padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** The card shape on lists, or the whole screen. */
fun sceneBox(modifier: Modifier, fullScreen: Boolean): Modifier =
    if (fullScreen) modifier.fillMaxSize() else modifier.fillMaxWidth().aspectRatio(SCENE_ASPECT).clip(RoundedCornerShape(20.dp))

/** Power 0..1 from how long the finger has been down: fills in 1.1 s, then drains, then fills again. */
fun powerAt(ms: Long): Double {
    val period = 2200.0
    val x = (ms % period.toLong()) / period
    return if (x < 0.5) x * 2 else 2 - x * 2
}

/** The moment frozen just before the strike, while the player picks a technique. */
@Composable
fun MomentStill(scenarioId: String, kind: String, defensive: Boolean, colors: SceneColors, seed: Long, modifier: Modifier = Modifier, fullScreen: Boolean = false, lean: Double = 0.0, zoom: Double = 1.0, heightFraction: Float = 1f) {
    val scene = remember(scenarioId, seed) { MomentScene(scenarioId, kind, 0, false, defensive, true, ShotInput.NONE, seed, lean) }
    val renderer = remember(scene, colors) { SceneRenderer(scene, colors, sceneLabels()) }
    var idle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(scene) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { idle = ((it - start) % 3000) / 3000f }
    }
    Canvas((if (fullScreen && heightFraction < 1f) modifier.fillMaxWidth().fillMaxHeight(heightFraction) else sceneBox(modifier, fullScreen)).testTag("moment_still")) {
        // a short loop of the build-up
        val t = (scene.tStrike - 0.2).coerceAtLeast(0.02) + 0.12 * idle
        renderer.draw(ComposeCanvas2D(this), t, zoom)
    }
}

/**
 * Defending: a ring closes on the attacker; tap as it crosses the green band. A clean tap is worth up to
 * +30 points, a lunge early or late costs as much. The timing score travels as ShotInput.power.
 */
@Composable
fun TackleTiming(scenarioId: String, kind: String, optionIndex: Int, colors: SceneColors, seed: Long, modifier: Modifier = Modifier, onTap: (ShotInput) -> Unit) {
    val scene = remember(scenarioId, optionIndex, seed) { MomentScene(scenarioId, kind, optionIndex, false, true, true, ShotInput.NONE, seed, 0.0) }
    val renderer = remember(scene, colors) { SceneRenderer(scene, colors, sceneLabels()) }
    val haptics = LocalHapticFeedback.current
    var ms by remember(scene) { mutableLongStateOf(0L) }
    var done by remember(scene) { mutableStateOf<Double?>(null) }
    LaunchedEffect(scene) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (done == null) withInfiniteAnimationFrameMillis { ms = it - start }
    }
    val period = 1500L
    val u = ((ms % period) / period.toFloat())             // 0 → 1: the ring closes in
    val ringFrac = 1f - u                                    // 1 → 0 of the start radius
    val target = 0.3f; val band = 0.12f
    fun scoreNow() = (1.0 - abs(ringFrac - target) / (band * 2)).coerceIn(0.0, 1.0)
    Box(sceneBox(modifier, true).testTag("tackle_timing").pointerInput(scene) {
        awaitEachGesture {
            awaitFirstDown()
            if (done != null) return@awaitEachGesture
            val sc = scoreNow()
            done = sc
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onTap(ShotInput(0.0, 0.0, sc, 0.0))
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            val t = (scene.tStrike - 0.2).coerceAtLeast(0.02) + 0.1 * u
            renderer.draw(ComposeCanvas2D(this), t)
            val w = size.width; val h = size.height
            val cam = Camera.forBallDistance(scene.ballStart.y, (w / h).toDouble(), ballX = scene.ballStart.x)
            val (bx, by, _) = cam.project(scene.ballStart)
            val c = Offset((bx * w).toFloat(), (by * h).toFloat() - h * 0.04f)
            val r0 = h * 0.28f
            // the green band to hit, then the closing ring
            drawCircle(Pb.Win.copy(alpha = 0.22f), r0 * (target + band), c)
            drawCircle(Color.Black.copy(alpha = 0.25f), r0 * (target - band), c)
            drawCircle(Pb.Win, r0 * (target + band), c, style = Stroke(3f))
            drawCircle(Pb.Win, r0 * (target - band), c, style = Stroke(3f))
            val fr = done?.let { target.toDouble() } ?: ringFrac.toDouble()
            val col = if (scoreNow() > 0.5 || done != null) Pb.Amber else Color.White
            drawCircle(col, (r0 * fr).toFloat().coerceAtLeast(6f), c, style = Stroke(8f))
        }
        Text(
            done?.let { if (it >= 0.75) Tr.t("Perfect timing!") else if (it >= 0.35) Tr.t("Good timing") else Tr.t("Mistimed") } ?: Tr.t("Tap as the ring hits the green"),
            color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 172.dp).clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.7f)).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
