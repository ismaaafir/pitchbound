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
                    Canvas(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(12.dp))) {
                        lifeScene(l.id, mine)
                        // what you own, you stand in front of: the player, in your kit, arms up
                        if (mine && hero != null) {
                            val r = online.vibeskill.pitchbound.core.scene.SceneRenderer(HERO_SCENE, hero, online.vibeskill.pitchbound.core.scene.SceneLabels(emptyMap()))
                            r.drawFigure(online.vibeskill.pitchbound.ui.scene.ComposeCanvas2D(this),
                                online.vibeskill.pitchbound.core.scene.Actor("hero", online.vibeskill.pitchbound.core.scene.Team.US, online.vibeskill.pitchbound.core.scene.V3(0.0, 0.0),
                                    online.vibeskill.pitchbound.core.scene.Anim.CELEBRATE, 0.3, hero = true, style = 0),
                                size.width * 0.16, size.height * 0.98, size.height * 0.4, 1.3)
                        }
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

private val HERO_SCENE = online.vibeskill.pitchbound.core.scene.MomentScene("one_on_one", "one_on_one", 0, false, false, true, online.vibeskill.pitchbound.core.scene.ShotInput.NONE, 1L)
private val SKY = Color(0xFF6FB7F2); private val SUN = Color(0xFFFFD54A); private val GRASS = Color(0xFF3FA65A)
private val INK = Color(0xFF14202A)

/** A tiny flat scene for each item: sky, ground and the thing itself. */
fun DrawScope.lifeScene(id: String, owned: Boolean) {
    val w = size.width; val h = size.height
    val sea = id == "villa"
    drawRect(Brush.verticalGradient(listOf(if (owned) Color(0xFF8FD0FF) else SKY, Color(0xFFD7EEFF))))
    drawCircle(SUN, h * 0.13f, Offset(w * 0.85f, h * 0.22f))
    if (sea) drawRect(Color(0xFF2F8FD8), Offset(0f, h * 0.62f), Size(w, h * 0.38f))
    else drawRect(if (id in setOf("hatch", "sports")) Color(0xFF59646E) else GRASS, Offset(0f, h * 0.74f), Size(w, h * 0.26f))
    val o = Stroke(h * 0.025f)
    fun box(x: Float, y: Float, bw: Float, bh: Float, c: Color) { drawRect(c, Offset(x, y), Size(bw, bh)); drawRect(INK, Offset(x, y), Size(bw, bh), style = o) }
    fun roof(x: Float, y: Float, bw: Float, rh: Float, c: Color) {
        val p = Path().apply { moveTo(x - bw * 0.06f, y); lineTo(x + bw / 2, y - rh); lineTo(x + bw * 1.06f, y); close() }
        drawPath(p, c); drawPath(p, INK, style = o)
    }
    fun windows(x: Float, y: Float, n: Int, rows: Int, cw: Float, ch: Float) {
        for (r in 0 until rows) for (k in 0 until n) drawRect(Color(0xFFFFF3B0), Offset(x + k * cw * 1.6f, y + r * ch * 1.6f), Size(cw, ch))
    }
    when (id) {
        "flat" -> { box(w * 0.3f, h * 0.18f, w * 0.4f, h * 0.56f, Color(0xFFB0BEC5)); windows(w * 0.34f, h * 0.24f, 3, 4, w * 0.07f, h * 0.07f) }
        "house" -> { box(w * 0.28f, h * 0.42f, w * 0.44f, h * 0.32f, Color(0xFFFFE0B2)); roof(w * 0.28f, h * 0.42f, w * 0.44f, h * 0.22f, Color(0xFFD84315))
            drawRect(Color(0xFF6D4C41), Offset(w * 0.46f, h * 0.56f), Size(w * 0.08f, h * 0.18f)); windows(w * 0.33f, h * 0.5f, 1, 1, w * 0.07f, h * 0.08f); windows(w * 0.6f, h * 0.5f, 1, 1, w * 0.07f, h * 0.08f) }
        "villa" -> { box(w * 0.2f, h * 0.36f, w * 0.6f, h * 0.28f, Color.White); box(w * 0.32f, h * 0.2f, w * 0.36f, h * 0.16f, Color.White)
            windows(w * 0.25f, h * 0.44f, 4, 1, w * 0.08f, h * 0.1f); drawLine(Color(0xFF2E7D32), Offset(w * 0.12f, h * 0.64f), Offset(w * 0.14f, h * 0.28f), h * 0.04f)
            drawCircle(Color(0xFF43A047), h * 0.1f, Offset(w * 0.14f, h * 0.26f)) }
        "hatch", "sports" -> {
            val c = if (id == "sports") Color(0xFFE53935) else Color(0xFF42A5F5)
            val body = Path().apply {
                if (id == "sports") { moveTo(w * 0.12f, h * 0.7f); lineTo(w * 0.14f, h * 0.56f); lineTo(w * 0.42f, h * 0.48f); lineTo(w * 0.62f, h * 0.48f); lineTo(w * 0.86f, h * 0.58f); lineTo(w * 0.88f, h * 0.7f); close() }
                else { moveTo(w * 0.2f, h * 0.7f); lineTo(w * 0.22f, h * 0.5f); lineTo(w * 0.36f, h * 0.36f); lineTo(w * 0.66f, h * 0.36f); lineTo(w * 0.8f, h * 0.52f); lineTo(w * 0.82f, h * 0.7f); close() }
            }
            drawPath(body, c); drawPath(body, INK, style = o)
            drawRect(Color(0xFFBFE3FF), Offset(w * (if (id == "sports") 0.44f else 0.38f), h * (if (id == "sports") 0.5f else 0.4f)), Size(w * 0.16f, h * 0.1f))
            for (x in listOf(0.3f, 0.7f)) { drawCircle(INK, h * 0.1f, Offset(w * x, h * 0.72f)); drawCircle(Color(0xFFB0BEC5), h * 0.05f, Offset(w * x, h * 0.72f)) }
        }
        "cafe" -> { box(w * 0.26f, h * 0.38f, w * 0.48f, h * 0.36f, Color(0xFFFFF8E1))
            for (k in 0 until 6) drawRect(if (k % 2 == 0) Color(0xFFE53935) else Color.White, Offset(w * 0.24f + k * w * 0.087f, h * 0.3f), Size(w * 0.087f, h * 0.1f))
            drawRect(INK, Offset(w * 0.24f, h * 0.3f), Size(w * 0.52f, h * 0.1f), style = o); windows(w * 0.31f, h * 0.48f, 2, 1, w * 0.12f, h * 0.12f) }
        "gym" -> { box(w * 0.22f, h * 0.34f, w * 0.56f, h * 0.4f, Color(0xFFFF8A3D)); box(w * 0.3f, h * 0.26f, w * 0.4f, h * 0.1f, Color(0xFF263238))
            drawRect(Color(0xFFFFF3B0), Offset(w * 0.27f, h * 0.44f), Size(w * 0.46f, h * 0.2f))
            drawLine(INK, Offset(w * 0.36f, h * 0.52f), Offset(w * 0.64f, h * 0.52f), h * 0.04f)
            for (x in listOf(0.36f, 0.64f)) drawRoundRect(INK, Offset(w * x - w * 0.03f, h * 0.43f), Size(w * 0.06f, h * 0.18f), CornerRadius(4f)) }
        "school" -> { box(w * 0.18f, h * 0.4f, w * 0.64f, h * 0.34f, Color(0xFFFFFFFF)); roof(w * 0.18f, h * 0.4f, w * 0.64f, h * 0.14f, Color(0xFF1E4FD8))
            drawCircle(Color.White, h * 0.09f, Offset(w * 0.5f, h * 0.55f)); drawCircle(INK, h * 0.09f, Offset(w * 0.5f, h * 0.55f), style = o)
            drawCircle(INK, h * 0.03f, Offset(w * 0.5f, h * 0.55f)) }
    }
    if (!owned) drawRect(Color.Black.copy(alpha = 0.18f))
}
