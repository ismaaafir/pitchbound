package online.vibeskill.pitchbound.ui.scene

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.scene.Canvas2D
import online.vibeskill.pitchbound.core.scene.SceneLabels
import online.vibeskill.pitchbound.core.scene.Verdict

/** [Canvas2D] over a Compose DrawScope (on-screen moments). */
class ComposeCanvas2D(private val ds: DrawScope) : Canvas2D {
    private val path = Path()
    override val width: Double get() = ds.size.width.toDouble()
    override val height: Double get() = ds.size.height.toDouble()

    override fun fillPoly(xs: DoubleArray, ys: DoubleArray, n: Int, argb: Int) {
        path.reset(); path.moveTo(xs[0].toFloat(), ys[0].toFloat())
        for (i in 1 until n) path.lineTo(xs[i].toFloat(), ys[i].toFloat())
        path.close(); ds.drawPath(path, Color(argb))
    }

    override fun fillEllipse(cx: Double, cy: Double, rx: Double, ry: Double, argb: Int) =
        ds.drawOval(Color(argb), Offset((cx - rx).toFloat(), (cy - ry).toFloat()), Size((rx * 2).toFloat(), (ry * 2).toFloat()))

    override fun line(x1: Double, y1: Double, x2: Double, y2: Double, w: Double, argb: Int) =
        ds.drawLine(Color(argb), Offset(x1.toFloat(), y1.toFloat()), Offset(x2.toFloat(), y2.toFloat()), w.toFloat(), StrokeCap.Round)

    override fun fillRect(x: Double, y: Double, w: Double, h: Double, argb: Int) =
        ds.drawRect(Color(argb), Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))

    override fun text(s: String, cx: Double, cy: Double, size: Double, argb: Int, bold: Boolean) {
        val p = textPaint(size, argb, bold)
        ds.drawContext.canvas.nativeCanvas.drawText(s, cx.toFloat(), (cy - (p.descent() + p.ascent()) / 2).toFloat(), p)
    }

    override fun sprite(key: String, cx: Double, bottom: Double, height: Double, flip: Boolean, kit: Int, skin: Int, hair: Int): Boolean =
        drawSprite(ds.drawContext.canvas.nativeCanvas, key, cx, bottom, height, flip, kit, skin, hair)
    override fun backdrop(key: String, x: Double, y: Double, w: Double, h: Double): Boolean =
        drawBackdrop(ds.drawContext.canvas.nativeCanvas, key, x, y, w, h)
}

private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

/** Draws one of the hero's illustrated poses; false when it is not available (the figure is then drawn in code). */
internal fun drawBackdrop(c: android.graphics.Canvas, key: String, x: Double, y: Double, w: Double, h: Double): Boolean {
    val bmp = SpriteBank.backdrop(key) ?: return false
    c.drawBitmap(bmp, null, android.graphics.RectF(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()), spritePaint)
    return true
}

internal fun drawSprite(c: android.graphics.Canvas, key: String, cx: Double, bottom: Double, height: Double, flip: Boolean, kit: Int, skin: Int, hair: Int): Boolean {
    val bmp = SpriteBank.get(key, kit, skin, hair, small = height < 300) ?: return false
    val w = height * bmp.width / bmp.height
    val dst = android.graphics.RectF((cx - w / 2).toFloat(), (bottom - height).toFloat(), (cx + w / 2).toFloat(), bottom.toFloat())
    if (flip) { c.save(); c.scale(-1f, 1f, cx.toFloat(), 0f) }
    c.drawBitmap(bmp, null, dst, spritePaint)
    if (flip) c.restore()
    return true
}

/** [Canvas2D] over an android.graphics.Canvas (the shared vertical clip). */
class AndroidCanvas2D(private val c: android.graphics.Canvas, override val width: Double, override val height: Double) : Canvas2D {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = android.graphics.Path()

    override fun fillPoly(xs: DoubleArray, ys: DoubleArray, n: Int, argb: Int) {
        path.reset(); path.moveTo(xs[0].toFloat(), ys[0].toFloat())
        for (i in 1 until n) path.lineTo(xs[i].toFloat(), ys[i].toFloat())
        path.close(); fill.color = argb; c.drawPath(path, fill)
    }

    override fun fillEllipse(cx: Double, cy: Double, rx: Double, ry: Double, argb: Int) {
        fill.color = argb; c.drawOval((cx - rx).toFloat(), (cy - ry).toFloat(), (cx + rx).toFloat(), (cy + ry).toFloat(), fill)
    }

    override fun line(x1: Double, y1: Double, x2: Double, y2: Double, w: Double, argb: Int) {
        stroke.color = argb; stroke.strokeWidth = w.toFloat(); c.drawLine(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), stroke)
    }

    override fun fillRect(x: Double, y: Double, w: Double, h: Double, argb: Int) {
        fill.color = argb; c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), fill)
    }

    override fun text(s: String, cx: Double, cy: Double, size: Double, argb: Int, bold: Boolean) {
        val p = textPaint(size, argb, bold)
        c.drawText(s, cx.toFloat(), (cy - (p.descent() + p.ascent()) / 2).toFloat(), p)
    }

    override fun sprite(key: String, cx: Double, bottom: Double, height: Double, flip: Boolean, kit: Int, skin: Int, hair: Int): Boolean =
        drawSprite(c, key, cx, bottom, height, flip, kit, skin, hair)
    override fun backdrop(key: String, x: Double, y: Double, w: Double, h: Double): Boolean = drawBackdrop(c, key, x, y, w, h)
}

private val paints = HashMap<Long, Paint>()

private fun textPaint(size: Double, argb: Int, bold: Boolean): Paint {
    val key = (size.toLong() shl 33) or (argb.toLong() and 0xFFFFFFFFL) or (if (bold) 1L shl 32 else 0L)
    return paints.getOrPut(key) {
        if (paints.size > 64) paints.clear()
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = size.toFloat(); color = argb
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }
}

/** Verdict words in the player's language. */
fun sceneLabels() = SceneLabels(
    mapOf(
        Verdict.GOAL to Tr.t("GOAL!"), Verdict.SAVED to Tr.t("SAVED!"), Verdict.WIDE to Tr.t("WIDE!"), Verdict.OVER to Tr.t("OVER THE BAR"),
        Verdict.WALL to Tr.t("OFF THE WALL"), Verdict.BLOCKED to Tr.t("BLOCKED!"), Verdict.ASSIST to Tr.t("ASSIST!"), Verdict.TACKLE_WON to Tr.t("TACKLE WON!"),
        Verdict.THEY_SCORE to Tr.t("THEY SCORE"), Verdict.LOST_BALL to Tr.t("LOST IT!"), Verdict.INTERCEPTED to Tr.t("INTERCEPTED!"),
        Verdict.POST to Tr.t("OFF THE POST!"), Verdict.BAR to Tr.t("OFF THE BAR!"),
    ),
    replay = Tr.t("REPLAY"),
    causes = mapOf(
        "saved_read" to Tr.t("He read it: you went his way"), "saved_good" to Tr.t("Good shot, better save"),
        "wide_by" to Tr.t("Wide by {0} m"), "over_by" to Tr.t("Over by {0} m"), "wall" to Tr.t("Into the wall: it needed more height"),
        "blocked" to Tr.t("A defender got a foot to it"), "intercepted" to Tr.t("The pass was cut out"), "lost" to Tr.t("Tackled before you could shoot"),
    ),
)
