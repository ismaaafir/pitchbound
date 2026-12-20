package online.vibeskill.pitchbound.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.engine.LifeItem
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb

/**
 * Life off the pitch as picture cards: homes, cars and businesses drawn in the game's flat style (no emoji),
 * two to a row. Owned ones glow; the rest show their price.
 */
@Composable
fun LifeGallery(items: List<LifeItem>, owned: Set<String>, coins: Long, canShop: Boolean, hero: online.vibeskill.pitchbound.core.scene.SceneColors? = null, onBuy: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in items.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (l in row) {
                val mine = l.id in owned
                val can = canShop && !mine && coins >= l.price
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(if (mine) Pb.Turf else Pb.Night)
                        .border(2.dp, if (mine) Pb.Amber else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                        .clickable(enabled = can) { onBuy(l.id) }.padding(10.dp).testTag("life_${l.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // illustrated items; anything without a picture falls back to the drawn scene
                    val art = LIFE_ART[l.id]
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
                        if (art != null) androidx.compose.foundation.Image(
                            androidx.compose.ui.res.painterResource(art), contentDescription = l.name,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                            // what you don't own yet is shown a little muted
                            colorFilter = if (mine) null else androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0.55f) }),
                        )
                        else Canvas(Modifier.fillMaxSize()) { lifeScene(l.id, mine) }
                        if (mine) Text("✓", color = Pb.Night, fontWeight = FontWeight.Black, fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(50)).background(Pb.Amber).padding(horizontal = 7.dp, vertical = 1.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(l.name, color = Pb.Chalk, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(
                            if (l.weeklyIncome > 0) Tr.f("+{0} coins a week", l.weeklyIncome) else null,
                            if (l.weeklyMorale > 0) Tr.f("+{0} morale a week", l.weeklyMorale) else null,
                            if (l.rep > 0) Tr.f("+{0} reputation", l.rep) else null,
                        ).joinToString(" · ").ifEmpty { " " },
                        color = Pb.ChalkDim, fontSize = 11.sp, maxLines = 2, lineHeight = 13.sp, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(if (mine) "✓" else "%,d".format(l.price), fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 16.sp,
                        color = if (mine) Pb.Win else if (can) Pb.Amber else Pb.ChalkDim)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

private val LIFE_ART = mapOf(
    "flat" to online.vibeskill.pitchbound.R.drawable.life_flat, "house" to online.vibeskill.pitchbound.R.drawable.life_house,
    "villa" to online.vibeskill.pitchbound.R.drawable.life_villa, "hatch" to online.vibeskill.pitchbound.R.drawable.life_hatch,
    "sports" to online.vibeskill.pitchbound.R.drawable.life_sports, "cafe" to online.vibeskill.pitchbound.R.drawable.life_cafe,
    "gym" to online.vibeskill.pitchbound.R.drawable.life_gym, "school" to online.vibeskill.pitchbound.R.drawable.life_school,
)
private val HERO_SCENE = online.vibeskill.pitchbound.core.scene.MomentScene("one_on_one", "one_on_one", 0, false, false, true, online.vibeskill.pitchbound.core.scene.ShotInput.NONE, 1L)
private val SKY = Color(0xFF6FB7F2); private val SUN = Color(0xFFFFD54A); private val GRASS = Color(0xFF3FA65A)
private val INK = Color(0xFF14202A)

/** A small illustrated scene for each item: sky, a background, the ground and the thing itself, outlined and two-tone. */
fun DrawScope.lifeScene(id: String, owned: Boolean) {
    val w = size.width; val h = size.height
    val sea = id == "villa"
    val o = Stroke(h * 0.022f)
    val thin = Stroke(h * 0.012f)
    fun dark(c: Color, k: Float = 0.78f) = Color(c.red * k, c.green * k, c.blue * k, c.alpha)
    // sky, sun and clouds
    drawRect(Brush.verticalGradient(listOf(if (owned) Color(0xFF7CC4FA) else SKY, Color(0xFFE3F3FF))))
    drawCircle(SUN.copy(alpha = 0.35f), h * 0.2f, Offset(w * 0.86f, h * 0.18f)); drawCircle(SUN, h * 0.11f, Offset(w * 0.86f, h * 0.18f))
    for ((cx, cy, r) in listOf(Triple(0.18f, 0.16f, 0.07f), Triple(0.52f, 0.1f, 0.05f))) {
        drawCircle(Color.White.copy(alpha = 0.9f), h * r, Offset(w * cx, h * cy)); drawCircle(Color.White.copy(alpha = 0.9f), h * r * 0.8f, Offset(w * cx + h * r, h * cy + h * r * 0.2f))
        drawCircle(Color.White.copy(alpha = 0.9f), h * r * 0.7f, Offset(w * cx - h * r * 0.9f, h * cy + h * r * 0.25f))
    }
    // background: hills, or the city skyline for the flat and the gym
    if (id in setOf("flat", "gym", "cafe")) for (k in 0 until 7) {
        val bw = w * 0.13f; val bh = h * (0.18f + ((k * 37) % 5) * 0.04f)
        drawRect(Color(0xFF9FB8CC), Offset(k * bw * 1.05f - w * 0.02f, h * 0.74f - bh), Size(bw, bh))
    } else if (!sea) {
        drawOval(Color(0xFF7CC08A), Offset(-w * 0.2f, h * 0.56f), Size(w * 0.8f, h * 0.36f)); drawOval(Color(0xFF6BB37B), Offset(w * 0.4f, h * 0.6f), Size(w * 0.9f, h * 0.32f))
    }
    // ground
    if (sea) {
        drawRect(Color(0xFF2F8FD8), Offset(0f, h * 0.6f), Size(w, h * 0.4f))
        for (k in 0 until 4) drawLine(Color.White.copy(alpha = 0.5f), Offset(w * (0.05f + k * 0.26f), h * (0.7f + (k % 2) * 0.1f)), Offset(w * (0.15f + k * 0.26f), h * (0.7f + (k % 2) * 0.1f)), h * 0.012f)
        drawRect(Color(0xFFF2DDA4), Offset(0f, h * 0.62f), Size(w, h * 0.06f))
    } else if (id in setOf("hatch", "sports")) {
        drawRect(Color(0xFF4F5A63), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
        for (k in 0 until 5) drawRect(Color(0xFFF2F2F2), Offset(w * (0.04f + k * 0.22f), h * 0.86f), Size(w * 0.1f, h * 0.025f))
        drawRect(Color(0xFF8C969E), Offset(0f, h * 0.72f), Size(w, h * 0.03f))
    } else {
        drawRect(GRASS, Offset(0f, h * 0.74f), Size(w, h * 0.26f))
        drawRect(Color(0xFFCFC6B4), Offset(w * 0.44f, h * 0.74f), Size(w * 0.12f, h * 0.26f))   // path to the door
    }
    fun tree(x: Float, y: Float, r: Float) {
        drawLine(Color(0xFF6D4C41), Offset(x, y), Offset(x, y - r * 1.2f), r * 0.28f)
        drawCircle(INK, r + h * 0.011f, Offset(x, y - r * 1.5f)); drawCircle(Color(0xFF43A047), r, Offset(x, y - r * 1.5f))
        drawCircle(Color(0xFF66BB6A), r * 0.5f, Offset(x - r * 0.3f, y - r * 1.75f))
    }
    // a building with a lit front face and a darker side face (three-quarter view)
    fun block(x: Float, y: Float, bw: Float, bh: Float, c: Color, depth: Float = bw * 0.16f) {
        val side = Path().apply { moveTo(x + bw, y); lineTo(x + bw + depth, y - depth * 0.6f); lineTo(x + bw + depth, y + bh - depth * 0.6f); lineTo(x + bw, y + bh); close() }
        drawPath(side, dark(c)); drawPath(side, INK, style = o)
        val top = Path().apply { moveTo(x, y); lineTo(x + depth, y - depth * 0.6f); lineTo(x + bw + depth, y - depth * 0.6f); lineTo(x + bw, y); close() }
        drawPath(top, dark(c, 0.9f)); drawPath(top, INK, style = o)
        drawRect(c, Offset(x, y), Size(bw, bh)); drawRect(INK, Offset(x, y), Size(bw, bh), style = o)
    }
    fun roof(x: Float, y: Float, bw: Float, rh: Float, c: Color) {
        val p = Path().apply { moveTo(x - bw * 0.06f, y); lineTo(x + bw / 2, y - rh); lineTo(x + bw * 1.06f, y); close() }
        drawPath(p, c); drawPath(p, INK, style = o)
        for (k in 1..3) drawLine(dark(c), Offset(x + bw * 0.06f * k, y - rh * 0.25f * k), Offset(x + bw * (1 - 0.06f * k), y - rh * 0.25f * k), h * 0.008f)
    }
    fun window(x: Float, y: Float, ww: Float, wh: Float, lit: Boolean = true) {
        drawRect(if (lit) Color(0xFFFFF3B0) else Color(0xFFBFE3FF), Offset(x, y), Size(ww, wh))
        drawLine(Color.White.copy(alpha = 0.8f), Offset(x + ww * 0.15f, y + wh * 0.75f), Offset(x + ww * 0.55f, y + wh * 0.2f), h * 0.01f)
        drawRect(INK, Offset(x, y), Size(ww, wh), style = thin)
        drawLine(INK, Offset(x + ww / 2, y), Offset(x + ww / 2, y + wh), h * 0.008f)
    }
    fun door(x: Float, y: Float, dw: Float, dh: Float, c: Color) {
        drawRect(c, Offset(x, y), Size(dw, dh)); drawRect(INK, Offset(x, y), Size(dw, dh), style = thin)
        drawCircle(Color(0xFFFFD54A), dw * 0.09f, Offset(x + dw * 0.78f, y + dh * 0.55f))
    }
    fun car(c: Color, sport: Boolean) {
        val body = Path().apply {
            if (sport) { moveTo(w * 0.1f, h * 0.76f); lineTo(w * 0.11f, h * 0.64f); lineTo(w * 0.36f, h * 0.58f); lineTo(w * 0.46f, h * 0.48f); lineTo(w * 0.64f, h * 0.48f); lineTo(w * 0.8f, h * 0.58f); lineTo(w * 0.9f, h * 0.62f); lineTo(w * 0.9f, h * 0.76f); close() }
            else { moveTo(w * 0.16f, h * 0.78f); lineTo(w * 0.17f, h * 0.6f); lineTo(w * 0.3f, h * 0.56f); lineTo(w * 0.38f, h * 0.4f); lineTo(w * 0.66f, h * 0.4f); lineTo(w * 0.76f, h * 0.56f); lineTo(w * 0.84f, h * 0.6f); lineTo(w * 0.84f, h * 0.78f); close() }
        }
        drawOval(Color.Black.copy(alpha = 0.25f), Offset(w * 0.12f, h * 0.76f), Size(w * 0.76f, h * 0.06f))
        drawPath(body, c); drawPath(body, INK, style = o)
        drawRect(dark(c), Offset(w * (if (sport) 0.11f else 0.17f), h * 0.69f), Size(w * (if (sport) 0.79f else 0.67f), h * 0.04f))   // sill shading
        // cabin windows, split by a pillar
        val win = Path().apply {
            if (sport) { moveTo(w * 0.4f, h * 0.575f); lineTo(w * 0.48f, h * 0.505f); lineTo(w * 0.62f, h * 0.505f); lineTo(w * 0.74f, h * 0.575f); close() }
            else { moveTo(w * 0.34f, h * 0.56f); lineTo(w * 0.4f, h * 0.43f); lineTo(w * 0.64f, h * 0.43f); lineTo(w * 0.72f, h * 0.56f); close() }
        }
        drawPath(win, Color(0xFFBFE3FF)); drawPath(win, INK, style = thin)
        drawLine(INK, Offset(w * (if (sport) 0.55f else 0.52f), h * (if (sport) 0.505f else 0.43f)), Offset(w * (if (sport) 0.55f else 0.52f), h * (if (sport) 0.575f else 0.56f)), h * 0.014f)
        drawCircle(Color(0xFFFFF59D), h * 0.025f, Offset(w * (if (sport) 0.87f else 0.81f), h * 0.64f))                                     // headlight
        drawRect(Color(0xFFE53935), Offset(w * (if (sport) 0.105f else 0.165f), h * 0.62f), Size(w * 0.02f, h * 0.04f))                  // rear light
        for (x in if (sport) listOf(0.26f, 0.74f) else listOf(0.31f, 0.7f)) {
            drawCircle(dark(c, 0.55f), h * 0.12f, Offset(w * x, h * 0.77f))                                                               // wheel arch
            drawCircle(INK, h * 0.095f, Offset(w * x, h * 0.78f)); drawCircle(Color(0xFFCFD8DC), h * 0.05f, Offset(w * x, h * 0.78f))
            drawCircle(INK, h * 0.016f, Offset(w * x, h * 0.78f))
        }
    }
    when (id) {
        "flat" -> { block(w * 0.28f, h * 0.16f, w * 0.38f, h * 0.58f, Color(0xFFB0BEC5))
            for (r in 0 until 4) for (k in 0 until 3) window(w * (0.31f + k * 0.115f), h * (0.21f + r * 0.12f), w * 0.07f, h * 0.075f, (r + k) % 3 != 0)
            door(w * 0.43f, h * 0.64f, w * 0.08f, h * 0.1f, Color(0xFF455A64)); tree(w * 0.14f, h * 0.76f, h * 0.07f) }
        "house" -> { block(w * 0.26f, h * 0.44f, w * 0.44f, h * 0.3f, Color(0xFFFFE0B2)); roof(w * 0.26f, h * 0.44f, w * 0.44f, h * 0.22f, Color(0xFFD84315))
            drawRect(Color(0xFF8D6E63), Offset(w * 0.58f, h * 0.26f), Size(w * 0.05f, h * 0.1f)); drawRect(INK, Offset(w * 0.58f, h * 0.26f), Size(w * 0.05f, h * 0.1f), style = thin)   // chimney
            door(w * 0.44f, h * 0.56f, w * 0.08f, h * 0.18f, Color(0xFF6D4C41)); window(w * 0.3f, h * 0.5f, w * 0.09f, h * 0.09f); window(w * 0.57f, h * 0.5f, w * 0.09f, h * 0.09f)
            tree(w * 0.12f, h * 0.78f, h * 0.08f); tree(w * 0.88f, h * 0.8f, h * 0.06f)
            for (k in 0 until 6) drawLine(Color(0xFFEFEBE9), Offset(w * (0.02f + k * 0.04f), h * 0.74f), Offset(w * (0.02f + k * 0.04f), h * 0.84f), h * 0.012f) }   // fence
        "villa" -> { block(w * 0.18f, h * 0.36f, w * 0.6f, h * 0.26f, Color.White); block(w * 0.32f, h * 0.2f, w * 0.34f, h * 0.16f, Color(0xFFF5F5F5))
            for (k in 0 until 4) window(w * (0.22f + k * 0.14f), h * 0.42f, w * 0.1f, h * 0.12f, false)
            window(w * 0.37f, h * 0.24f, w * 0.24f, h * 0.08f, false)
            drawRect(Color(0xFF4FC3F7), Offset(w * 0.2f, h * 0.62f), Size(w * 0.4f, h * 0.05f)); drawRect(INK, Offset(w * 0.2f, h * 0.62f), Size(w * 0.4f, h * 0.05f), style = thin)  // pool
            drawLine(Color(0xFF795548), Offset(w * 0.88f, h * 0.66f), Offset(w * 0.86f, h * 0.3f), h * 0.03f)                                        // palm
            for (a in listOf(-0.9f, -0.3f, 0.3f, 0.9f)) drawLine(Color(0xFF2E7D32), Offset(w * 0.86f, h * 0.3f), Offset(w * 0.86f + kotlin.math.sin(a) * w * 0.12f, h * 0.3f + kotlin.math.cos(a) * h * 0.08f - h * 0.02f), h * 0.03f) }
        "hatch" -> car(Color(0xFF42A5F5), false)
        "sports" -> car(Color(0xFFE53935), true)
        "cafe" -> { block(w * 0.24f, h * 0.38f, w * 0.5f, h * 0.36f, Color(0xFFFFF8E1))
            for (k in 0 until 6) drawRect(if (k % 2 == 0) Color(0xFFE53935) else Color.White, Offset(w * 0.22f + k * w * 0.09f, h * 0.3f), Size(w * 0.09f, h * 0.1f))
            drawRect(INK, Offset(w * 0.22f, h * 0.3f), Size(w * 0.54f, h * 0.1f), style = o)
            window(w * 0.28f, h * 0.46f, w * 0.18f, h * 0.14f); door(w * 0.55f, h * 0.5f, w * 0.1f, h * 0.24f, Color(0xFF8D6E63))
            for (x in listOf(0.12f, 0.86f)) { drawCircle(Color(0xFFE53935), h * 0.05f, Offset(w * x, h * 0.66f)); drawLine(INK, Offset(w * x, h * 0.66f), Offset(w * x, h * 0.8f), h * 0.012f) }  // parasols
            drawCircle(Color(0xFF6D4C41), h * 0.035f, Offset(w * 0.37f, h * 0.53f)) }                                                            // a cup in the window
        "gym" -> { block(w * 0.2f, h * 0.34f, w * 0.56f, h * 0.4f, Color(0xFFFF8A3D)); drawRect(Color(0xFF263238), Offset(w * 0.28f, h * 0.26f), Size(w * 0.4f, h * 0.08f))
            drawRect(INK, Offset(w * 0.28f, h * 0.26f), Size(w * 0.4f, h * 0.08f), style = thin)
            window(w * 0.25f, h * 0.42f, w * 0.46f, h * 0.2f)
            drawLine(INK, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.62f, h * 0.52f), h * 0.03f)
            for (x in listOf(0.34f, 0.62f)) drawRoundRect(INK, Offset(w * x - w * 0.025f, h * 0.45f), Size(w * 0.05f, h * 0.14f), CornerRadius(4f)) }
        "school" -> { block(w * 0.16f, h * 0.42f, w * 0.62f, h * 0.32f, Color.White); roof(w * 0.16f, h * 0.42f, w * 0.62f, h * 0.14f, Color(0xFF1E4FD8))
            drawCircle(Color.White, h * 0.08f, Offset(w * 0.47f, h * 0.55f)); drawCircle(INK, h * 0.08f, Offset(w * 0.47f, h * 0.55f), style = o)
            for (a in 0 until 5) { val an = a * 1.2566f; drawCircle(INK, h * 0.018f, Offset(w * 0.47f + kotlin.math.cos(an) * h * 0.045f, h * 0.55f + kotlin.math.sin(an) * h * 0.045f)) }
            // a small pitch with goals beside it
            drawRect(Color(0xFF2E7D32), Offset(w * 0.02f, h * 0.8f), Size(w * 0.96f, h * 0.14f)); drawRect(Color.White, Offset(w * 0.02f, h * 0.8f), Size(w * 0.96f, h * 0.14f), style = thin)
            drawLine(Color.White, Offset(w * 0.5f, h * 0.8f), Offset(w * 0.5f, h * 0.94f), h * 0.01f) }
    }
    if (!owned) drawRect(Color.Black.copy(alpha = 0.14f))
}
