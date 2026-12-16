package online.vibeskill.pitchbound.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random
import online.vibeskill.pitchbound.audio.Sfx
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.*

/**
 * What the player chose in a key moment, kept by the view model until the replay has been shown.
 * [scored] = the engine's result (for a defensive moment: the tackle was won).
 */
data class Shot(
    val key: String,
    val scenarioId: String,
    val optionIndex: Int,
    val aim: Double,
    val scored: Boolean,
    val defensive: Boolean,
)

private const val GOAL_L = 0.43f
private const val GOAL_R = 0.57f
private const val GOAL_Y = 0.045f
private val ZONE_X = floatArrayOf(0.455f, 0.5f, 0.545f)
private const val DURATION_MS = 2400
private const val CELEBRATE_MS = 1300
private const val KICK_T = 0.40f
private const val ARRIVE_T = 0.74f

private val KeeperOpp = Color(0xFFF2D43B)
private val KeeperOwn = Color(0xFF7CE0A0)
private val Skin = Color(0xFF8D5B3F)

/** How the ball ends when it does not go in. */
private enum class MissKind { SAVE, WIDE, OVER, WALL }

/** One sprite's path: positions at the start, at the kick and at the end of the shot (pitch fractions). */
private class Track(val a: Offset, val b: Offset, val c: Offset = b) {
    fun at(t: Float): Offset = if (t <= KICK_T) lerp(a, b, ease(t / KICK_T)) else lerp(b, c, ease(((t - KICK_T) / (1f - KICK_T)).coerceIn(0f, 1f)))
}

private class Plan(
    val ball0: Offset,          // where the ball sits (or the cross starts)
    val strike: Offset,         // where the player strikes it
    val end: Offset,            // where the ball ends
    val curve: Float,           // sideways bend of the flight, in width fractions
    val loft: Float,            // max height of the flight (0 = along the grass)
    val shooter: Track,
    val defenders: List<Track>,
    val keeper: Track,
    val keeperDive: Float,      // -1 left .. +1 right, 0 = stays
    val wall: List<Offset>,
    val miss: MissKind?,
    val rebound: Offset?,       // after a save / the wall
    val defensive: Boolean,
    val attacker: Track?,       // defensive moments: their striker
)

private fun lerp(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
private fun ease(t: Float) = t * t * (3 - 2 * t)
private fun seg(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)

private fun planFor(s: Shot): Plan {
    val rnd = Random(s.key.hashCode().toLong() xor s.scenarioId.hashCode().toLong())
    val zone = ZONE_X[s.optionIndex.coerceIn(0, 2)]
    val wide = s.aim <= -0.99
    val dev = (1.0 - s.aim.coerceIn(0.0, 1.0)).toFloat() * 0.018f * (if (rnd.nextBoolean()) 1 else -1)
    val inGoalX = (zone + dev).coerceIn(GOAL_L + 0.012f, GOAL_R - 0.012f)
    val diveSideToBall = if (inGoalX < 0.5f) -1f else 1f
    val k0 = Offset(0.5f, GOAL_Y + 0.025f)

    if (s.defensive) {
        // Their striker runs at our goal; we come across to stop him.
        val att = Track(Offset(0.52f, 0.80f), Offset(0.50f, 0.46f), if (s.scored) Offset(0.56f, 0.40f) else Offset(0.60f, 0.22f))
        val me = Track(Offset(0.26f, 0.38f), Offset(0.45f, 0.47f), if (s.scored) Offset(0.50f, 0.50f) else Offset(0.44f, 0.50f))
        val end = if (s.scored) Offset(0.08f, 0.62f) else Offset(0.465f, -0.012f)
        return Plan(
            ball0 = Offset(0.52f, 0.77f), strike = if (s.scored) Offset(0.48f, 0.47f) else Offset(0.60f, 0.24f), end = end,
            curve = 0f, loft = 0f, shooter = me,
            defenders = listOf(Track(Offset(0.70f, 0.36f), Offset(0.62f, 0.34f), Offset(0.60f, 0.28f))),
            keeper = Track(k0, k0, Offset(if (s.scored) 0.5f else 0.56f, GOAL_Y + 0.02f)),
            keeperDive = if (s.scored) 0f else 1f, wall = emptyList(), miss = null, rebound = null,
            defensive = true, attacker = att,
        )
    }

    val miss = when {
        s.scored -> null
        wide -> MissKind.WIDE
        s.scenarioId == "free_kick" && s.optionIndex != 0 && rnd.nextFloat() < 0.6f -> MissKind.WALL
        s.scenarioId == "edge_of_box" && rnd.nextFloat() < 0.5f -> MissKind.OVER
        s.scenarioId == "corner_header" && rnd.nextFloat() < 0.6f -> MissKind.WIDE
        else -> MissKind.SAVE
    }
    val wideX = if (zone <= 0.5f) GOAL_L - 0.05f else GOAL_R + 0.05f
    val endInGoal = Offset(inGoalX, -0.012f)
    val keeperDive = when (miss) {
        null -> -diveSideToBall * (if (rnd.nextFloat() < 0.75f) 1f else 0.4f)  // wrong way, or too late
        MissKind.SAVE -> diveSideToBall
        else -> if (rnd.nextBoolean()) 1f else -1f
    }
    return when (s.scenarioId) {
        "one_on_one" -> {
            val ball = Offset(0.5f, 0.55f)
            Plan(ball, Offset(0.5f, 0.36f), if (miss == MissKind.WIDE) Offset(wideX, -0.05f) else if (miss == MissKind.SAVE) Offset(inGoalX + 0.01f * keeperDive, 0.20f) else endInGoal,
                curve = if (s.optionIndex == 2) 0.06f else 0f, loft = if (s.optionIndex == 0) 0.25f else 0.08f,
                shooter = Track(Offset(0.5f, 0.70f), Offset(0.5f, 0.38f), Offset(0.52f, 0.30f)),
                defenders = listOf(Track(Offset(0.36f, 0.80f), Offset(0.42f, 0.48f), Offset(0.45f, 0.40f)), Track(Offset(0.66f, 0.84f), Offset(0.60f, 0.50f), Offset(0.57f, 0.42f))),
                keeper = Track(k0, Offset(0.5f, 0.24f), Offset(0.5f + 0.05f * keeperDive, 0.22f)), keeperDive = keeperDive,
                wall = emptyList(), miss = miss, rebound = if (miss == MissKind.SAVE) Offset(0.5f + 0.25f * keeperDive, 0.34f) else null, defensive = false, attacker = null)
        }
        "edge_of_box" -> {
            val ball = Offset(0.46f, 0.52f)
            Plan(ball, ball, when (miss) { MissKind.WIDE -> Offset(wideX, -0.05f); MissKind.OVER -> Offset(inGoalX, -0.12f); MissKind.SAVE -> Offset(inGoalX, GOAL_Y + 0.02f); else -> endInGoal },
                curve = when (s.optionIndex) { 0 -> 0.09f; 2 -> -0.03f; else -> 0.01f }, loft = when (s.optionIndex) { 0 -> 0.35f; 1 -> 0.05f; else -> 0.18f } + if (miss == MissKind.OVER) 0.5f else 0f,
                shooter = Track(Offset(0.38f, 0.68f), Offset(0.45f, 0.545f), Offset(0.47f, 0.50f)),
                defenders = listOf(Track(Offset(0.34f, 0.42f), Offset(0.41f, 0.47f), Offset(0.42f, 0.46f)), Track(Offset(0.62f, 0.44f), Offset(0.53f, 0.49f), Offset(0.52f, 0.47f))),
                keeper = Track(k0, k0, Offset(0.5f + 0.06f * keeperDive, GOAL_Y + 0.02f)), keeperDive = keeperDive,
                wall = emptyList(), miss = miss, rebound = if (miss == MissKind.SAVE) Offset(0.5f + 0.3f * keeperDive, 0.16f) else null, defensive = false, attacker = null)
        }
        "free_kick" -> {
            val ball = Offset(0.5f, 0.72f)
            val wall = List(4) { Offset(0.44f + it * 0.04f, 0.52f) }
            Plan(ball, ball, when (miss) { MissKind.WIDE -> Offset(wideX, -0.05f); MissKind.WALL -> Offset(0.5f, 0.53f); MissKind.SAVE -> Offset(inGoalX, GOAL_Y + 0.02f); else -> endInGoal },
                curve = when (s.optionIndex) { 0 -> 0.12f; 2 -> 0f; else -> 0.02f }, loft = when (s.optionIndex) { 0 -> 0.45f; 1 -> 0.25f; else -> 0.0f },
                shooter = Track(Offset(0.40f, 0.84f), Offset(0.49f, 0.745f), Offset(0.50f, 0.70f)),
                defenders = emptyList(),
                keeper = Track(k0, Offset(0.48f, GOAL_Y + 0.025f), Offset(0.5f + 0.06f * keeperDive, GOAL_Y + 0.02f)), keeperDive = keeperDive,
                wall = wall, miss = miss, rebound = when (miss) { MissKind.SAVE -> Offset(0.5f + 0.32f * keeperDive, 0.12f); MissKind.WALL -> Offset(0.62f, 0.80f); else -> null }, defensive = false, attacker = null)
        }
        "corner_header" -> {
            val head = Offset(0.58f, 0.15f)
            Plan(Offset(0.99f, 0.012f), head, when (miss) { MissKind.WIDE -> Offset(if (inGoalX < 0.5f) GOAL_L - 0.03f else GOAL_R + 0.03f, -0.03f); MissKind.SAVE -> Offset(inGoalX, GOAL_Y + 0.02f); else -> endInGoal },
                curve = 0.04f, loft = 0.12f,
                shooter = Track(Offset(0.70f, 0.34f), head, Offset(0.57f, 0.13f)),
                defenders = listOf(Track(Offset(0.52f, 0.18f), Offset(0.55f, 0.17f), Offset(0.55f, 0.16f)), Track(Offset(0.64f, 0.26f), Offset(0.61f, 0.19f), Offset(0.61f, 0.18f))),
                keeper = Track(k0, Offset(0.53f, GOAL_Y + 0.03f), Offset(0.5f + 0.05f * keeperDive, GOAL_Y + 0.02f)), keeperDive = keeperDive,
                wall = emptyList(), miss = miss, rebound = if (miss == MissKind.SAVE) Offset(0.78f, 0.10f) else null, defensive = false, attacker = null)
        }
        else -> { // penalty
            val spot = Offset(0.5f, 0.30f)
            Plan(spot, spot, when (miss) { MissKind.WIDE -> Offset(wideX, -0.04f); MissKind.SAVE -> Offset(inGoalX, GOAL_Y + 0.02f); else -> endInGoal },
                curve = 0f, loft = if (s.optionIndex == 2) 0.3f else 0.05f,
                shooter = Track(Offset(0.44f, 0.42f), Offset(0.495f, 0.32f), Offset(0.50f, 0.28f)),
                defenders = emptyList(),
                keeper = Track(k0, k0, Offset(0.5f + 0.065f * keeperDive, GOAL_Y + 0.02f)), keeperDive = keeperDive,
                wall = emptyList(), miss = miss, rebound = if (miss == MissKind.SAVE) Offset(0.5f + 0.3f * keeperDive, 0.22f) else null, defensive = false, attacker = null)
        }
    }
}

/** The headline shown over the pitch once the ball has arrived. */
private fun verdict(s: Shot, p: Plan): Pair<String, Color> = when {
    s.defensive && s.scored -> Tr.t("TACKLE WON!") to Pb.Win
    s.defensive -> Tr.t("THEY SCORE") to Pb.Loss
    s.scored -> Tr.t("GOAL!") to Pb.Amber
    p.miss == MissKind.SAVE -> Tr.t("SAVED!") to Pb.Loss
    p.miss == MissKind.OVER -> Tr.t("OVER THE BAR") to Pb.Loss
    p.miss == MissKind.WALL -> Tr.t("OFF THE WALL") to Pb.Loss
    else -> Tr.t("WIDE!") to Pb.Loss
}

/**
 * The animated deciding moment, shown once right after the player's choice: run-up, strike, ball flight
 * along the aimed line, the keeper's dive, then the net rippling (with a crowd roar and a short camera
 * shake) or the save. Tap to skip. Follows the system animation scale (instant when animations are off).
 */
@Composable
fun MomentReplay(shot: Shot, ourColor: Color, theirColor: Color, onDone: () -> Unit, modifier: Modifier = Modifier, showSkipHint: Boolean = true) {
    val plan = remember(shot) { planFor(shot) }
    val t = remember(shot.key) { Animatable(0f) }
    val party = remember(shot.key) { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    var finished by remember(shot.key) { mutableStateOf(false) }
    val done by rememberUpdatedState(onDone)
    fun finish() { if (!finished) { finished = true; done() } }

    LaunchedEffect(shot.key) {
        Sfx.whistle()
        t.animateTo(KICK_T, tween((DURATION_MS * KICK_T).toInt(), easing = LinearEasing))
        Sfx.kick()
        t.animateTo(ARRIVE_T, tween((DURATION_MS * (ARRIVE_T - KICK_T)).toInt(), easing = LinearEasing))
        val good = shot.scored
        val conceded = shot.defensive && !shot.scored
        if (good && !shot.defensive) { Sfx.goal(); haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        else if (good) Sfx.cheer() else Sfx.groan()
        if (conceded) Sfx.groan()
        t.animateTo(1f, tween((DURATION_MS * (1f - ARRIVE_T)).toInt(), easing = LinearEasing))
        party.animateTo(1f, tween(CELEBRATE_MS, easing = LinearEasing))
        finish()
    }

    val (label, labelColor) = remember(shot) { verdict(shot, plan) }
    Box(
        modifier.fillMaxWidth().aspectRatio(0.86f).clip(RoundedCornerShape(20.dp)).testTag("moment_replay")
            .clickable(remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val tv = t.value
            val pv = party.value
            // camera: push in toward the goal while the ball flies, shake on a goal
            val zoom = 1f + 0.55f * ease(seg(tv, 0.25f, 0.72f))
            val focus = Offset(size.width * 0.5f, size.height * (SHIFT + if (plan.defensive) 0.28f else 0.06f))
            val shake = if (shot.scored && !shot.defensive && pv > 0f && pv < 0.35f) (1f - pv / 0.35f) * size.width * 0.012f else 0f
            val sx = shake * sin(pv * 90f); val sy = shake * cos(pv * 70f)
            translate(sx, sy) {
                scale(zoom, focus) { drawScene(shot, plan, tv, pv, ourColor, theirColor) }
            }
            // goal flash
            if (shot.scored && !shot.defensive && pv in 0f..0.25f && tv >= 1f) drawRect(Color.White.copy(alpha = 0.35f * (1f - pv / 0.25f)))
        }
        val showLabel = t.value >= ARRIVE_T + 0.02f
        if (showLabel) {
            val pop = 0.8f + 0.2f * ease(seg(t.value, ARRIVE_T, 0.9f))
            Text(
                label, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = (44 * pop).sp, color = labelColor,
                textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).fillMaxWidth().testTag("replay_verdict"),
            )
        }
        if (showSkipHint) Text(
            Tr.t("Tap to skip"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).testTag("replay_skip"),
        )
    }
}

private const val SHIFT = 0.12f   // scene offset (height fraction) so the net and the crowd stay in frame

private fun DrawScope.drawScene(s: Shot, p: Plan, t: Float, party: Float, ours: Color, theirs: Color) {
    translate(0f, size.height * SHIFT) { drawSceneShifted(s, p, t, party, ours, theirs) }
}

private fun DrawScope.drawSceneShifted(s: Shot, p: Plan, t: Float, party: Float, ours: Color, theirs: Color) {
    val w = size.width; val h = size.height
    fun px(o: Offset) = Offset(o.x * w, o.y * h)

    // crowd behind the goal, then grass and markings (goal at the top)
    drawRect(Color(0xFF0B1410), Offset(0f, -h * SHIFT), Size(w, h * SHIFT))
    val crowd = Random(7)
    val cheer = if (s.scored && !s.defensive && t >= ARRIVE_T) sin(party * 40f) * h * 0.004f else 0f
    for (i in 0 until 260) {
        val cx = crowd.nextFloat() * w; val cy = -h * SHIFT + crowd.nextFloat() * h * (SHIFT - 0.035f)
        val col = when (crowd.nextInt(4)) { 0 -> ours; 1 -> Color(0xFFDDDDDD); 2 -> Color(0xFF3A4A40); else -> ours.copy(alpha = 0.6f) }
        drawCircle(col.copy(alpha = 0.75f), w * 0.0065f, Offset(cx, cy + if (i % 2 == 0) cheer else -cheer))
    }
    for (i in 0 until 10) drawRect(if (i % 2 == 0) Pb.GrassA else Pb.GrassB, Offset(0f, h * i / 10), Size(w, h / 10 + 1))
    drawRect(Pb.GrassB, Offset(0f, -h * 0.035f), Size(w, h * 0.035f))
    val line = Color.White.copy(alpha = 0.8f); val sw = w * 0.005f
    drawLine(line, Offset(0f, h * GOAL_Y), Offset(w, h * GOAL_Y), sw)
    drawRect(line, Offset(w * 0.2f, h * GOAL_Y), Size(w * 0.6f, h * 0.36f), style = Stroke(sw))
    drawRect(line, Offset(w * 0.37f, h * GOAL_Y), Size(w * 0.26f, h * 0.12f), style = Stroke(sw))
    drawCircle(line, w * 0.007f, Offset(w * 0.5f, h * 0.30f))
    drawArc(line, 25f, 130f, false, Offset(w * 0.40f, h * 0.27f), Size(w * 0.20f, h * 0.17f), style = Stroke(sw))
    drawCircle(line.copy(alpha = 0.5f), w * 0.04f, Offset(w, 0f), style = Stroke(sw)) // corner arc

    // net with a ripple where the ball hits it
    val netTop = -h * 0.03f; val netBottom = h * GOAL_Y
    val hit = if (s.scored && !s.defensive) px(p.end) else if (s.defensive && !s.scored) px(p.end) else null
    val rippleAge = if (hit != null && t >= ARRIVE_T) ((t - ARRIVE_T) / (1f - ARRIVE_T) * 0.5f + party * 0.5f) else -1f
    drawRect(Color.White.copy(alpha = 0.10f), Offset(w * GOAL_L, netTop), Size(w * (GOAL_R - GOAL_L), netBottom - netTop))
    val cols = 10
    for (i in 0..cols) {
        val x0 = w * (GOAL_L + (GOAL_R - GOAL_L) * i / cols)
        val path = Path()
        for (j in 0..8) {
            val y = netTop + (netBottom - netTop) * j / 8
            var dy = 0f; var dx = 0f
            if (hit != null && rippleAge >= 0f) {
                val d = hypot(x0 - hit.x, y - hit.y) / w
                val amp = w * 0.02f * exp(-d * 35f) * (1f - rippleAge).coerceAtLeast(0f)
                dy = -amp * abs(sin(rippleAge * 18f)); dx = (x0 - hit.x) / w * amp * 3f
            }
            if (j == 0) path.moveTo(x0 + dx, y + dy) else path.lineTo(x0 + dx, y + dy)
        }
        drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(w * 0.0025f))
    }
    for (j in 0..4) {
        val y = netTop + (netBottom - netTop) * j / 4
        drawLine(Color.White.copy(alpha = 0.35f), Offset(w * GOAL_L, y), Offset(w * GOAL_R, y), w * 0.0025f)
    }
    drawLine(Color.White, Offset(w * GOAL_L, netTop), Offset(w * GOAL_L, netBottom), w * 0.008f)
    drawLine(Color.White, Offset(w * GOAL_R, netTop), Offset(w * GOAL_R, netBottom), w * 0.008f)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(w * GOAL_L, netTop), Offset(w * GOAL_R, netTop), w * 0.004f)

    // the ball's flight
    val flightT = seg(t, KICK_T, ARRIVE_T)
    val ballPos: Offset
    var height = 0f
    if (t < KICK_T) {
        ballPos = if (s.defensive) p.attacker!!.at(t) + Offset(0f, -0.02f)
        else if (s.scenarioId == "corner_header") lerp(p.ball0, p.strike, ease(t / KICK_T)).also { height = 0.5f * sin(PI.toFloat() * t / KICK_T) }
        else p.ball0
    } else if (t < ARRIVE_T) {
        val a = p.strike; val b = p.end
        val mid = Offset((a.x + b.x) / 2 + p.curve, (a.y + b.y) / 2)
        val u = flightT
        ballPos = Offset((1 - u) * (1 - u) * a.x + 2 * (1 - u) * u * mid.x + u * u * b.x, (1 - u) * (1 - u) * a.y + 2 * (1 - u) * u * mid.y + u * u * b.y)
        height = p.loft * sin(PI.toFloat() * u) + (if (p.miss == MissKind.OVER) 0.6f * u else 0f)
    } else {
        val r = p.rebound
        val u = seg(t, ARRIVE_T, 1f)
        ballPos = if (r != null) lerp(p.end, r, ease(u)) else if (p.miss == MissKind.WIDE || p.miss == MissKind.OVER) p.end + Offset((p.end.x - 0.5f) * 0.3f * u, -0.1f * u) else p.end
        height = if (p.miss == MissKind.OVER) 0.6f else if (r != null) 0.2f * sin(PI.toFloat() * u) else 0f
    }

    // wall (free kicks): jumps as the ball is struck
    val wallJump = if (s.scenarioId == "free_kick") sin(PI.toFloat() * seg(t, KICK_T - 0.05f, ARRIVE_T)) else 0f
    for (o in p.wall) player(px(o), theirs, 180f, 0f, 1f + 0.25f * wallJump)

    // defenders and keeper
    for (d in p.defenders) {
        val pos = d.at(t); val prev = d.at((t - 0.02f).coerceAtLeast(0f))
        player(px(pos), if (s.defensive) ours.copy(alpha = 0.85f) else theirs, facing(prev, pos, if (s.defensive) 0f else 180f), t * 40f)
    }
    val kp = p.keeper.at(t)
    val dive = if (s.defensive && s.scored) 0f else p.keeperDive * ease(seg(t, 0.46f, 0.70f))
    keeper(px(kp), if (s.defensive) KeeperOwn else KeeperOpp, dive)

    // attacker (defensive moments)
    p.attacker?.let { a ->
        val pos = a.at(t); val prev = a.at((t - 0.02f).coerceAtLeast(0f))
        player(px(pos), theirs, facing(prev, pos, 0f), t * 46f)
    }

    // our player
    val sp = p.shooter.at(t); val prevSp = p.shooter.at((t - 0.02f).coerceAtLeast(0f))
    val jump = if (s.scenarioId == "corner_header") sin(PI.toFloat() * seg(t, KICK_T - 0.08f, KICK_T + 0.08f)) else 0f
    val slide = if (s.defensive) seg(t, KICK_T - 0.06f, KICK_T + 0.04f) * (1f - seg(t, 0.85f, 1f)) else 0f
    player(px(sp), ours, facing(prevSp, sp, 0f), if (t < KICK_T) t * 46f else 0f, 1f + 0.3f * jump, slide, highlight = true)

    // ball last, with a shadow that drifts away as it rises
    val bp = px(ballPos)
    val r = w * 0.019f * (1f + 0.7f * height)
    drawCircle(Color.Black.copy(alpha = 0.3f * (1f - height * 0.5f)), w * 0.019f, bp + Offset(w * 0.02f * height + w * 0.004f, h * 0.03f * height + w * 0.006f))
    drawCircle(Color.White, r, bp)
    drawCircle(Color.Black, r * 0.38f, bp)

    // celebration: our team's colour floods the stands edge
    if (s.scored && !s.defensive && party > 0f) {
        drawRect(Brush.verticalGradient(listOf(ours.copy(alpha = 0.45f * (1f - party)), Color.Transparent), 0f, h * 0.25f), size = Size(w, h * 0.25f))
    }
}

private fun facing(prev: Offset, now: Offset, default: Float): Float {
    val dx = now.x - prev.x; val dy = now.y - prev.y
    if (abs(dx) + abs(dy) < 1e-4f) return default
    return Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble())).toFloat()
}

/** A top-down player: shoulders, head, legs moving with [run]. Facing 0 = toward the top goal. */
private fun DrawScope.player(c: Offset, color: Color, facingDeg: Float, run: Float, scale: Float = 1f, slide: Float = 0f, highlight: Boolean = false) {
    val u = size.width * 0.015f * scale
    drawOval(Color.Black.copy(alpha = 0.28f), c + Offset(-2.4f * u + u * 0.6f, -1.3f * u + u * 0.9f), Size(4.8f * u, 2.8f * u))
    if (highlight) drawCircle(Pb.Amber.copy(alpha = 0.35f), 4.2f * u, c, style = Stroke(u * 0.5f))
    rotate(facingDeg, c) {
        val stride = sin(run) * 1.3f * u
        val legLen = if (slide > 0f) 3.2f * u * slide else 0f
        drawOval(Color(0xFF1B1B1B), c + Offset(-1.5f * u, -0.6f * u + stride - legLen), Size(1.1f * u, 1.6f * u + legLen))
        drawOval(Color(0xFF1B1B1B), c + Offset(0.4f * u, -0.6f * u - stride - legLen), Size(1.1f * u, 1.6f * u + legLen))
        drawOval(color, c + Offset(-2.2f * u, -1.2f * u), Size(4.4f * u, 2.4f * u))
        drawOval(Color.Black.copy(alpha = 0.18f), c + Offset(-2.2f * u, -1.2f * u), Size(4.4f * u, 2.4f * u), style = Stroke(u * 0.25f))
        drawCircle(Skin, 1.05f * u, c + Offset(0f, 0.15f * u))
    }
}

/** The keeper: arms out, stretched sideways while diving ([dive] -1..1). */
private fun DrawScope.keeper(c: Offset, color: Color, dive: Float) {
    val u = size.width * 0.015f
    val shift = Offset(dive * 2.2f * u, 0f)
    drawOval(Color.Black.copy(alpha = 0.25f), c + Offset(-2.6f * u, -1f * u + u), Size(5.2f * u, 2.6f * u))
    rotate(dive * 70f, c + shift) {
        val cc = c + shift
        drawLine(color, cc + Offset(-3.6f * u, -0.4f * u), cc + Offset(3.6f * u, -0.4f * u), 1.1f * u, StrokeCap.Round)
        drawCircle(Color.White, 0.8f * u, cc + Offset(-3.9f * u, -0.5f * u))
        drawCircle(Color.White, 0.8f * u, cc + Offset(3.9f * u, -0.5f * u))
        drawOval(color, cc + Offset(-2.1f * u, -1.2f * u), Size(4.2f * u, 2.4f * u))
        drawCircle(Skin, 1.0f * u, cc + Offset(0f, 0.1f * u))
    }
}

/** Club colour as a Compose colour (club data uses #RRGGBB). */
fun clubColor(hex: String?, fallback: Color): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
