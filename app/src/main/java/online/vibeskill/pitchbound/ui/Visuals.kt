package online.vibeskill.pitchbound.ui

import online.vibeskill.pitchbound.core.i18n.Tr

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.R
import online.vibeskill.pitchbound.core.data.ClubDef
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.roundToInt

fun clubColor(def: ClubDef?): Color = runCatching { Color(android.graphics.Color.parseColor(def?.color ?: "#2B5C43")) }.getOrDefault(Pb.Line)

/** Original shield crest drawn in the club's colours with its three-letter code. */
@Composable
fun ClubCrest(engine: CareerEngine, clubId: String, size: Dp = 40.dp) {
    if (clubId.startsWith("nat:")) { // national team: a round badge in the team's colour with its code (drawn, no emoji)
        val code = clubId.removePrefix("nat:")
        val c = runCatching { Color(android.graphics.Color.parseColor(online.vibeskill.pitchbound.ui.screens.nationKit(code))) }.getOrDefault(Pb.Line)
        val light = (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) > 0.62f
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2
                drawCircle(Brush.verticalGradient(listOf(lerp(c, Color.White, 0.15f), lerp(c, Color.Black, 0.35f))), r)
                drawRect(Color.White.copy(alpha = 0.16f), topLeft = Offset(0f, this.size.height * 0.58f), size = Size(this.size.width, this.size.height * 0.1f))
                drawCircle(Color.White.copy(alpha = 0.85f), r - r * 0.06f, style = Stroke(width = r * 0.1f))
            }
            Text(code.take(3), color = if (light) Color(0xFF1D2733) else Color.White, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = (size.value * 0.27f).sp)
        }
        return
    }
    val def = engine.data.clubById[clubId]
    val c = clubColor(def)
    val dark = lerp(c, Color.Black, 0.45f)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height
            val shield = Path().apply {
                moveTo(w * 0.5f, 0f); lineTo(w, h * 0.12f); lineTo(w * 0.94f, h * 0.62f)
                quadraticTo(w * 0.82f, h * 0.88f, w * 0.5f, h); quadraticTo(w * 0.18f, h * 0.88f, w * 0.06f, h * 0.62f)
                lineTo(0f, h * 0.12f); close()
            }
            drawPath(shield, Brush.verticalGradient(listOf(lerp(c, Color.White, 0.12f), dark)))
            // each club's own pattern, from its id: sash, halves, hoops, chevron or a star
            val pat = ((def?.id ?: "").hashCode() and 0x7fffffff) % 5
            val light = Color.White.copy(alpha = 0.22f)
            clipPath(shield) {
                when (pat) {
                    0 -> drawPath(Path().apply { moveTo(w * 0.35f, 0f); lineTo(w * 0.6f, 0f); lineTo(w * 0.65f, h); lineTo(w * 0.4f, h); close() }, light)
                    1 -> drawRect(dark, topLeft = Offset(w * 0.5f, 0f), size = Size(w * 0.5f, h))
                    2 -> for (k in 0..2) drawRect(light, topLeft = Offset(0f, h * (0.22f + k * 0.24f)), size = Size(w, h * 0.1f))
                    3 -> drawPath(Path().apply { moveTo(0f, h * 0.45f); lineTo(w * 0.5f, h * 0.72f); lineTo(w, h * 0.45f); lineTo(w, h * 0.6f); lineTo(w * 0.5f, h * 0.87f); lineTo(0f, h * 0.6f); close() }, light)
                    else -> drawCircle(light, w * 0.2f, Offset(w * 0.5f, h * 0.78f))
                }
            }
            drawPath(shield, Color.White.copy(alpha = 0.85f), style = Stroke(width = w * 0.05f))
        }
        Text(def?.short ?: "?", color = Color.White, fontFamily = Numbers, fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.27f).sp, modifier = Modifier.offset(y = (-size.value * 0.04f).dp))
    }
}

/** A number that counts to its new value. */
@Composable
fun CountingNumber(value: Long, style: androidx.compose.ui.text.TextStyle, color: Color, modifier: Modifier = Modifier, prefix: String = "") {
    val anim by animateIntAsState(value.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), tween(700, easing = FastOutSlowInEasing), label = "count")
    Text(prefix + "%,d".format(anim), style = style, color = color, modifier = modifier)
}

/** Original "player card": big overall, position, club crest and six attributes. */
@Composable
fun PlayerCard(engine: CareerEngine, s: GameState, modifier: Modifier = Modifier) {
    val p = s.player
    val ovr = engine.rules.overall(p)
    val w = engine.data.tuning.overallWeights.getValue(p.position)
    val tierColor = when { ovr >= 80 -> Pb.Amber; ovr >= 65 -> Color(0xFFCFD8DC); else -> Color(0xFFD7A26C) }
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(lerp(tierColor, Pb.Turf, 0.55f), Pb.Turf, Pb.Night)))
            .border(2.dp, tierColor.copy(alpha = 0.9f), shape).padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("$ovr", fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 56.sp, lineHeight = 56.sp, color = tierColor)
                Text(p.position.short, style = MaterialTheme.typography.titleMedium, color = Pb.Chalk)
            }
            Box(contentAlignment = Alignment.BottomEnd) {
                PlayerPortrait(p.look, online.vibeskill.pitchbound.ui.scene.argbOf(engine.data.clubById[p.clubId]?.color, 0xFF1E4FD8.toInt()), size = 104.dp)
                ClubCrest(engine, p.clubId, 34.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(p.name.uppercase(), style = MaterialTheme.typography.headlineSmall, color = Pb.Chalk)
        Text(Tr.f("Age {0} · {1}", p.age, engine.rules.clubName(p.clubId)), style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
        Spacer(Modifier.height(12.dp))
        val attrs = Attr.entries.sortedByDescending { w[it] ?: 0.0 }
        for (row in attrs.chunked(2)) {
            Row(Modifier.fillMaxWidth()) {
                for (a in row) Row(Modifier.weight(1f).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${p[a]}", fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 20.sp, color = if ((w[a] ?: 0.0) >= 0.15) Pb.Amber else Pb.Chalk, modifier = Modifier.width(40.dp))
                    Text(a.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = Pb.ChalkDim)
                }
            }
        }
    }
}

/**
 * The key-moment pitch: half a pitch from behind the play, the goal at the top, the ball, and
 * one arrow per option. Defensive moments flip so you're protecting your own goal.
 */
@Composable
fun KeyMomentPitch(scenarioId: String, options: List<KeyMomentOption>, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Canvas(modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(20.dp))) {
        val w = size.width; val h = size.height
        val stripes = 8
        for (i in 0 until stripes) drawRect(if (i % 2 == 0) Pb.GrassA else Pb.GrassB, Offset(0f, h * i / stripes), Size(w, h / stripes))
        // vignette
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), center = Offset(w / 2, h * 0.45f), radius = w * 0.8f))
        val line = Color.White.copy(alpha = 0.75f)
        val sw = w * 0.006f
        // penalty area, six-yard box, goal
        drawRect(line, Offset(w * 0.18f, h * 0.04f), Size(w * 0.64f, h * 0.42f), style = Stroke(sw))
        drawRect(line, Offset(w * 0.36f, h * 0.04f), Size(w * 0.28f, h * 0.15f), style = Stroke(sw))
        drawArc(line, 20f, 140f, false, Offset(w * 0.39f, h * 0.30f), Size(w * 0.22f, h * 0.26f), style = Stroke(sw))
        drawLine(line, Offset(0f, h * 0.04f), Offset(w, h * 0.04f), sw)
        drawRect(Color.White, Offset(w * 0.43f, 0f), Size(w * 0.14f, h * 0.04f), style = Stroke(sw * 1.6f))
        drawCircle(line, w * 0.008f, Offset(w * 0.5f, h * 0.30f))
        val ball = when (scenarioId) {
            "one_on_one" -> Offset(w * 0.5f, h * 0.55f)
            "edge_of_box" -> Offset(w * 0.46f, h * 0.52f)
            "free_kick" -> Offset(w * 0.5f, h * 0.72f)
            "corner_header" -> Offset(w * 0.68f, h * 0.20f)
            "penalty" -> Offset(w * 0.5f, h * 0.30f)
            else -> Offset(w * 0.5f, h * 0.62f)
        }
        // defenders / keeper as simple dots
        val opp = Color(0xFFFF6B5B)
        drawCircle(Color(0xFFF2D43B), w * 0.022f, Offset(w * 0.5f, h * (if (scenarioId == "one_on_one") 0.38f else 0.08f)))
        if (scenarioId == "free_kick") for (i in 0..3) drawCircle(opp, w * 0.02f, Offset(w * (0.41f + i * 0.06f), h * 0.52f))
        if (scenarioId == "edge_of_box") { drawCircle(opp, w * 0.02f, Offset(w * 0.38f, h * 0.44f)); drawCircle(opp, w * 0.02f, Offset(w * 0.56f, h * 0.46f)) }
        if (scenarioId == "last_ditch") drawCircle(opp, w * 0.022f, Offset(w * 0.5f, h * 0.46f))
        // option arrows: left, centre, right targets in the goal mouth
        val targets = listOf(Offset(w * 0.45f, h * 0.06f), Offset(w * 0.5f, h * 0.06f), Offset(w * 0.55f, h * 0.06f))
        val curves = listOf(-0.22f, 0f, 0.22f)
        options.take(3).forEachIndexed { i, o ->
            val t = targets[i]
            val ctrl = Offset((ball.x + t.x) / 2 + w * curves[i], (ball.y + t.y) / 2)
            val path = Path().apply { moveTo(ball.x, ball.y); quadraticTo(ctrl.x, ctrl.y, t.x, t.y) }
            val col = when { o.odds >= 0.5 -> Pb.Win; o.odds >= 0.3 -> Pb.Amber; else -> Pb.Loss }
            drawPath(path, col.copy(alpha = pulse.value), style = Stroke(w * 0.012f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.03f, w * 0.02f))))
        }
        // ball
        drawCircle(Color.Black.copy(alpha = 0.35f), w * 0.026f, ball + Offset(w * 0.006f, w * 0.01f))
        drawCircle(Color.White, w * 0.026f, ball)
        drawCircle(Color.Black, w * 0.009f, ball)
    }
}

/** Scoreboard with both crests. */
@Composable
fun Scoreboard(engine: CareerEngine, homeId: String, awayId: String, homeGoals: Int?, awayGoals: Int?, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            ClubCrest(engine, homeId, 64.dp)
            Text(engine.comps.teamName(homeId), style = MaterialTheme.typography.labelMedium, color = Pb.ChalkDim, textAlign = TextAlign.Center, maxLines = 2)
        }
        Text(
            if (homeGoals == null) "VS" else "$homeGoals – $awayGoals",
            fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = if (homeGoals == null) 30.sp else 52.sp, color = Pb.Chalk,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            ClubCrest(engine, awayId, 64.dp)
            Text(engine.comps.teamName(awayId), style = MaterialTheme.typography.labelMedium, color = Pb.ChalkDim, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

fun oddsColor(o: Double) = when { o >= 0.5 -> Pb.Win; o >= 0.3 -> Pb.Amber; else -> Pb.Loss }
fun pct(o: Double) = "${(o * 100).roundToInt()}%"
