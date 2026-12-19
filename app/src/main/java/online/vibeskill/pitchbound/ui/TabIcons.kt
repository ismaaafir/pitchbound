package online.vibeskill.pitchbound.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Drawn tab icons (ball, bag, trophy, table, phone): crisp at any density, tinted like text. */
enum class TabIconKind { BALL, BAG, TROPHY, TABLE, PHONE }

@Composable
fun TabIcon(kind: TabIconKind, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(26.dp)) {
        val w = size.width; val s = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            TabIconKind.BALL -> ball(tint, s)
            TabIconKind.BAG -> {
                drawRoundRect(tint, Offset(w * 0.18f, w * 0.34f), Size(w * 0.64f, w * 0.56f), CornerRadius(w * 0.08f), style = s)
                val handle = Path().apply { moveTo(w * 0.36f, w * 0.42f); lineTo(w * 0.36f, w * 0.26f); cubicTo(w * 0.36f, w * 0.08f, w * 0.64f, w * 0.08f, w * 0.64f, w * 0.26f); lineTo(w * 0.64f, w * 0.42f) }
                drawPath(handle, tint, style = s)
            }
            TabIconKind.TROPHY -> {
                val cup = Path().apply { moveTo(w * 0.28f, w * 0.14f); lineTo(w * 0.72f, w * 0.14f); lineTo(w * 0.70f, w * 0.38f); cubicTo(w * 0.68f, w * 0.56f, w * 0.32f, w * 0.56f, w * 0.30f, w * 0.38f); close() }
                drawPath(cup, tint)
                drawArc(tint, 90f, 180f, false, Offset(w * 0.12f, w * 0.18f), Size(w * 0.22f, w * 0.22f), style = s)
                drawArc(tint, -90f, 180f, false, Offset(w * 0.66f, w * 0.18f), Size(w * 0.22f, w * 0.22f), style = s)
                drawLine(tint, Offset(w * 0.5f, w * 0.56f), Offset(w * 0.5f, w * 0.74f), s.width)
                drawRoundRect(tint, Offset(w * 0.30f, w * 0.74f), Size(w * 0.40f, w * 0.12f), CornerRadius(w * 0.03f))
            }
            TabIconKind.TABLE -> for (i in 0..3) {
                val y = w * (0.2f + i * 0.2f)
                drawCircle(tint, w * 0.055f, Offset(w * 0.18f, y))
                drawLine(tint, Offset(w * 0.32f, y), Offset(w * (if (i == 0) 0.86f else 0.86f - i * 0.08f), y), s.width, StrokeCap.Round)
            }
            TabIconKind.PHONE -> {
                drawRoundRect(tint, Offset(w * 0.28f, w * 0.08f), Size(w * 0.44f, w * 0.84f), CornerRadius(w * 0.1f), style = s)
                drawLine(tint, Offset(w * 0.44f, w * 0.80f), Offset(w * 0.56f, w * 0.80f), s.width, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.ball(tint: Color, s: Stroke) {
    val w = size.width; val c = Offset(w / 2, w / 2); val r = w * 0.40f
    drawCircle(tint, r, c, style = s)
    val pent = Path()
    for (k in 0 until 5) {
        val a = -Math.PI / 2 + k * 2 * Math.PI / 5
        val p = Offset(c.x + (cos(a) * r * 0.36).toFloat(), c.y + (sin(a) * r * 0.36).toFloat())
        if (k == 0) pent.moveTo(p.x, p.y) else pent.lineTo(p.x, p.y)
        drawLine(tint, p, Offset(c.x + (cos(a) * r).toFloat(), c.y + (sin(a) * r).toFloat()), s.width * 0.8f)
    }
    pent.close(); drawPath(pent, tint)
}
