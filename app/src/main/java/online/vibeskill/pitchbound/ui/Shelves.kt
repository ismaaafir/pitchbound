package online.vibeskill.pitchbound.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.engine.Extras
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.GameState
import online.vibeskill.pitchbound.core.model.Trophy
import online.vibeskill.pitchbound.core.scene.SceneRenderer
import online.vibeskill.pitchbound.ui.scene.AndroidCanvas2D
import online.vibeskill.pitchbound.ui.scene.argbOf
import online.vibeskill.pitchbound.ui.theme.Pb
import java.io.File

/** Titles drawn as trophies on wooden shelves: league shields, cup trophies, nations globes. Four per shelf. */
@Composable
fun TrophyShelves(trophies: List<Trophy>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // the same honour won again stacks: one piece with "×N" and the years
        val stacked = trophies.reversed().groupBy { it.kind to it.name }.values.map { g -> g.first() to g }
        for (row in stacked.chunked(4)) {
            Row(Modifier.fillMaxWidth().height(118.dp)) {
                for ((t, all) in row) Column(Modifier.weight(1f), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    // titles stand tall; individual honours are smaller pieces on the same shelf
                    val art = TROPHY_ART[t.kind]
                    Box(Modifier.size(64.dp, 76.dp), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
                        val sz = if (t.isTitle) Modifier.size(64.dp, 76.dp) else Modifier.size(46.dp, 56.dp)
                        if (art != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(art), contentDescription = t.name, modifier = sz)
                        else Canvas(sz) { trophy(t.kind) }
                    }
                    Text(t.name.replace(" · ", "\n"), color = Pb.Chalk, fontSize = 10.sp, lineHeight = 11.sp, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 2.dp))   // award on one line, league under it: never a dangling "·"
                    Text(if (all.size > 1) "×${all.size} · ${all.minOf { it.year }}–${all.maxOf { it.year }}" else "${t.year}", color = Pb.Amber, fontSize = 10.sp, fontWeight = if (all.size > 1) FontWeight.Bold else FontWeight.Normal)
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF8B5A2B), Color(0xFF5C3A1E))), cornerRadius = CornerRadius(4f))
            }
        }
    }
}

/** Illustrated trophies; any other kind is drawn. */
private val TROPHY_ART = mapOf(
    "league" to online.vibeskill.pitchbound.R.drawable.trophy_league, "cup" to online.vibeskill.pitchbound.R.drawable.trophy_cup,
    "continental" to online.vibeskill.pitchbound.R.drawable.trophy_continental, "nations" to online.vibeskill.pitchbound.R.drawable.trophy_nations,
    "boot" to online.vibeskill.pitchbound.R.drawable.trophy_boot, "gala" to online.vibeskill.pitchbound.R.drawable.trophy_gala,
    "star" to online.vibeskill.pitchbound.R.drawable.trophy_star,
)

private val GOLD = Color(0xFFF2C230); private val GOLD_DARK = Color(0xFFB8860B); private val SILVER = Color(0xFFCFD8DC)

private fun DrawScope.trophy(kind: String) {
    val w = size.width; val h = size.height
    // plinth
    drawRoundRect(Color(0xFF2B2B2B), Offset(w * 0.25f, h * 0.84f), Size(w * 0.5f, h * 0.16f), CornerRadius(4f))
    when (kind) {
        "league" -> { // the champions' cup: big, gold, two tall handles and a lid
            val body = Path().apply { moveTo(w * 0.22f, h * 0.16f); lineTo(w * 0.78f, h * 0.16f); quadraticTo(w * 0.78f, h * 0.56f, w * 0.5f, h * 0.62f); quadraticTo(w * 0.22f, h * 0.56f, w * 0.22f, h * 0.16f); close() }
            drawPath(body, Brush.linearGradient(listOf(GOLD_DARK, GOLD, Color(0xFFFFF1B8), GOLD, GOLD_DARK)))
            val st = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.07f)
            drawArc(GOLD_DARK, 70f, 220f, false, Offset(w * 0.02f, h * 0.14f), Size(w * 0.32f, h * 0.36f), style = st)
            drawArc(GOLD_DARK, -110f, 220f, false, Offset(w * 0.66f, h * 0.14f), Size(w * 0.32f, h * 0.36f), style = st)
            drawRoundRect(GOLD, Offset(w * 0.3f, h * 0.06f), Size(w * 0.4f, h * 0.1f), CornerRadius(6f))
            drawCircle(GOLD, w * 0.06f, Offset(w * 0.5f, h * 0.05f))
            drawLine(GOLD_DARK, Offset(w * 0.5f, h * 0.6f), Offset(w * 0.5f, h * 0.76f), w * 0.12f)
            drawRoundRect(GOLD, Offset(w * 0.28f, h * 0.74f), Size(w * 0.44f, h * 0.1f), CornerRadius(3f))
        }
        "cup" -> { // the cup: a silver goblet
            val cup = Path().apply { moveTo(w * 0.26f, h * 0.1f); lineTo(w * 0.74f, h * 0.1f); lineTo(w * 0.66f, h * 0.44f); quadraticTo(w * 0.5f, h * 0.6f, w * 0.34f, h * 0.44f); close() }
            drawPath(cup, Brush.linearGradient(listOf(Color(0xFF8E989C), Color.White, SILVER, Color(0xFF8E989C))))
            val st = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.05f)
            drawArc(SILVER, 90f, 180f, false, Offset(w * 0.12f, h * 0.14f), Size(w * 0.22f, h * 0.22f), style = st)
            drawArc(SILVER, -90f, 180f, false, Offset(w * 0.66f, h * 0.14f), Size(w * 0.22f, h * 0.22f), style = st)
            drawLine(Color(0xFF8E989C), Offset(w * 0.5f, h * 0.56f), Offset(w * 0.5f, h * 0.78f), w * 0.08f)
            drawRoundRect(SILVER, Offset(w * 0.34f, h * 0.76f), Size(w * 0.32f, h * 0.08f), CornerRadius(3f))
        }
        "boot" -> { // the golden boot, side on: toe to the right, laces, a dark sole with studs
            val boot = Path().apply {
                moveTo(w * 0.16f, h * 0.18f); lineTo(w * 0.42f, h * 0.18f)          // collar
                lineTo(w * 0.46f, h * 0.38f)                                     // ankle
                quadraticTo(w * 0.62f, h * 0.42f, w * 0.82f, h * 0.48f)          // instep
                quadraticTo(w * 0.98f, h * 0.53f, w * 0.94f, h * 0.64f)          // toe
                lineTo(w * 0.12f, h * 0.64f); quadraticTo(w * 0.08f, h * 0.4f, w * 0.16f, h * 0.18f); close()
            }
            drawPath(boot, Brush.linearGradient(listOf(GOLD_DARK, GOLD, Color(0xFFFFF1B8), GOLD), Offset(0f, 0f), Offset(w, h)))
            drawRoundRect(Color(0xFF3A2A06), Offset(w * 0.1f, h * 0.63f), Size(w * 0.86f, h * 0.06f), CornerRadius(4f))  // sole
            for (x in listOf(0.2f, 0.36f, 0.66f, 0.84f)) drawRect(Color(0xFF3A2A06), Offset(w * x, h * 0.68f), Size(w * 0.05f, h * 0.05f))  // studs
            for (k in 0..2) drawLine(Color.White.copy(alpha = 0.8f), Offset(w * (0.5f + k * 0.08f), h * (0.42f + k * 0.015f)), Offset(w * (0.54f + k * 0.08f), h * (0.5f + k * 0.015f)), w * 0.025f)
        }
        "gala" -> { // the golden ball on a column
            drawRoundRect(GOLD_DARK, Offset(w * 0.42f, h * 0.55f), Size(w * 0.16f, h * 0.3f), CornerRadius(3f))
            val c = Offset(w * 0.5f, h * 0.32f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6CF), GOLD, GOLD_DARK), Offset(w * 0.42f, h * 0.24f), w * 0.36f), w * 0.28f, c)
            val st = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.025f)
            drawArc(GOLD_DARK, 200f, 140f, false, Offset(w * 0.26f, h * 0.12f), Size(w * 0.48f, h * 0.4f), style = st)
            drawArc(GOLD_DARK, 20f, 140f, false, Offset(w * 0.26f, h * 0.12f), Size(w * 0.48f, h * 0.4f), style = st)
        }
        "star" -> { // a silver star on a stand
            drawLine(Color(0xFF7D868A), Offset(w * 0.5f, h * 0.6f), Offset(w * 0.5f, h * 0.86f), w * 0.09f)
            val star = Path(); val cx = w * 0.5f; val cy = h * 0.34f
            for (k in 0 until 10) {
                val r = if (k % 2 == 0) w * 0.36f else w * 0.15f
                val a = Math.PI * (k / 5.0) - Math.PI / 2
                val x = cx + r * kotlin.math.cos(a).toFloat(); val y = cy + r * kotlin.math.sin(a).toFloat()
                if (k == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            drawPath(star, Brush.linearGradient(listOf(Color(0xFF9EA7AB), Color.White, Color(0xFF9EA7AB))))
        }
        "nations" -> { // the nations trophy: a gold bowl on a twisted stem, a small globe on top
            val bowl = Path().apply { moveTo(w * 0.2f, h * 0.3f); lineTo(w * 0.8f, h * 0.3f); quadraticTo(w * 0.78f, h * 0.56f, w * 0.5f, h * 0.6f); quadraticTo(w * 0.22f, h * 0.56f, w * 0.2f, h * 0.3f); close() }
            drawPath(bowl, Brush.linearGradient(listOf(GOLD_DARK, GOLD, Color(0xFFFFF1B8), GOLD)))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFB3E5FC), Color(0xFF1E88E5)), Offset(w * 0.46f, h * 0.14f), w * 0.16f), w * 0.13f, Offset(w * 0.5f, h * 0.17f))
            drawArc(Color.White.copy(alpha = 0.7f), 200f, 140f, false, Offset(w * 0.38f, h * 0.06f), Size(w * 0.24f, h * 0.2f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.02f))
            for (k in 0..2) drawLine(GOLD_DARK, Offset(w * (0.44f + k * 0.06f), h * 0.6f), Offset(w * (0.56f - k * 0.06f), h * 0.78f), w * 0.04f)
            drawRoundRect(GOLD, Offset(w * 0.3f, h * 0.76f), Size(w * 0.4f, h * 0.09f), CornerRadius(3f))
        }
        else -> { // a cup with handles
            val cup = Path().apply { moveTo(w * 0.24f, h * 0.08f); lineTo(w * 0.76f, h * 0.08f); lineTo(w * 0.7f, h * 0.42f); quadraticTo(w * 0.5f, h * 0.62f, w * 0.3f, h * 0.42f); close() }
            drawPath(cup, Brush.linearGradient(listOf(GOLD_DARK, GOLD, Color(0xFFFFF1B8), GOLD)))
            val st = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.06f)
            drawArc(GOLD, 90f, 180f, false, Offset(w * 0.08f, h * 0.12f), Size(w * 0.24f, h * 0.24f), style = st)
            drawArc(GOLD, -90f, 180f, false, Offset(w * 0.68f, h * 0.12f), Size(w * 0.24f, h * 0.24f), style = st)
            drawLine(GOLD_DARK, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.5f, h * 0.78f), w * 0.09f)
            drawRoundRect(GOLD, Offset(w * 0.32f, h * 0.76f), Size(w * 0.36f, h * 0.09f), CornerRadius(3f))
        }
    }
}

/** "Share my card": a 1080 x 1350 image of the player card with portrait, overall and career numbers. */
@Composable
fun ShareCardButton(engine: CareerEngine, s: GameState) {
    val context = LocalContext.current
    OutlinedButton(onClick = { runCatching { shareCard(context, engine, s) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("share_card")) {
        Text(Tr.t("Share my player card"), color = Pb.Amber)
    }
}

fun shareCard(context: Context, engine: CareerEngine, s: GameState) {
    val W = 1080; val H = 1350
    val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val p = s.player
    val ovr = engine.rules.overall(p)
    val kit = argbOf(engine.data.clubById[p.clubId]?.color, 0xFF1E4FD8.toInt())
    val tier = when { ovr >= 80 -> 0xFFF2C230.toInt(); ovr >= 65 -> 0xFFCFD8DC.toInt(); else -> 0xFFD7A26C.toInt() }
    val bg = Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), intArrayOf(tier, 0xFF16301F.toInt(), 0xFF0B140F.toInt()), floatArrayOf(0f, 0.45f, 1f), android.graphics.Shader.TileMode.CLAMP) }
    c.drawRoundRect(0f, 0f, W.toFloat(), H.toFloat(), 64f, 64f, bg)
    val portrait = Bitmap.createBitmap(620, 620, Bitmap.Config.ARGB_8888)
    SceneRenderer.drawPortrait(AndroidCanvas2D(android.graphics.Canvas(portrait), 620.0, 620.0), p.look.skin.coerceAtLeast(0), p.look.hair.coerceAtLeast(0), kit, -1)
    c.drawBitmap(portrait, 400f, 120f, null)
    val font = runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, online.vibeskill.pitchbound.R.font.display_black) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; color = tier; textSize = 230f }
    c.drawText("$ovr", 70f, 330f, t)
    t.textSize = 70f; t.color = 0xFFFFFFFF.toInt(); c.drawText(p.position.short, 80f, 420f, t)
    t.textSize = 84f; c.drawText(p.name.uppercase().take(18), 70f, 860f, t)
    t.textSize = 44f; t.color = 0xFFCFD8DC.toInt(); c.drawText(Tr.f("Age {0} · {1}", p.age, engine.rules.clubName(p.clubId)).take(40), 72f, 930f, t)
    val goals = Extras.careerGoals(s); val apps = s.history.sumOf { it.apps } + s.season.stats.apps
    val titles = s.trophies.count { it.isTitle }
    val stats = listOf(Tr.t("Matches") to apps, Tr.t("Goals") to goals, Tr.t("Titles") to titles, Tr.t("Caps") to s.natCaps)
    stats.forEachIndexed { i, (label, v) ->
        val x = 72f + i * 250f
        t.textSize = 96f; t.color = 0xFFFFFFFF.toInt(); c.drawText("$v", x, 1110f, t)
        t.textSize = 36f; t.color = 0xFFCFD8DC.toInt(); c.drawText(label.uppercase(), x, 1160f, t)
    }
    t.textSize = 36f; t.color = 0xFFF2C230.toInt(); c.drawText("Football Career: Pitchbound", 72f, 1280f, t)
    val dir = File(context.cacheDir, "clips").apply { mkdirs() }
    val file = File(dir, "player-card.png")
    file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".clips", file)
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, Tr.t("My player in Football Career: Pitchbound")).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, Tr.t("Share my player card")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}


/** A small drawn trophy or medal for lists (no emoji). */
@Composable
fun MiniTrophy(kind: String) {
    if (kind == "award") Canvas(Modifier.size(18.dp)) {
        val w = size.width
        drawLine(Color(0xFF1E4FD8), Offset(w * 0.35f, 0f), Offset(w * 0.5f, w * 0.45f), w * 0.18f)
        drawLine(Color(0xFFC62828), Offset(w * 0.65f, 0f), Offset(w * 0.5f, w * 0.45f), w * 0.18f)
        drawCircle(GOLD_DARK, w * 0.3f, Offset(w * 0.5f, w * 0.66f)); drawCircle(GOLD, w * 0.23f, Offset(w * 0.5f, w * 0.66f))
    } else Canvas(Modifier.size(18.dp, 20.dp)) { trophy(kind) }
}
