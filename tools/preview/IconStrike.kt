// App icon: the moment of the strike, close up. A boot meets the ball under floodlights, the net behind.
// One strong colour (deep blue), no text. Local tool: writes /tmp/icon-strike-*.png
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*

private fun g2(img: BufferedImage) = img.createGraphics().apply {
    setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
}

fun drawIcon(g: Graphics2D, S: Double, bgTop: Color, bgBottom: Color, kit: Color, boot: Color) {
    val ink = Color(14, 18, 24)
    // night sky to pitch: one strong colour
    g.paint = GradientPaint(0f, 0f, bgTop, 0f, S.toFloat(), bgBottom); g.fill(Rectangle2D.Double(0.0, 0.0, S, S))
    // floodlight glow top right
    g.paint = RadialGradientPaint(Point2D.Double(S * 0.82, S * 0.08), (S * 0.55).toFloat(), floatArrayOf(0f, 1f), arrayOf(Color(255, 255, 255, 150), Color(255, 255, 255, 0)))
    g.fill(Rectangle2D.Double(0.0, 0.0, S, S))
    // the net behind the ball: a grid that bulges away from us around the ball
    val bx = S * 0.64; val by = S * 0.4; val br = S * 0.19
    g.stroke = BasicStroke((S * 0.006).toFloat())
    g.color = Color(255, 255, 255, 70)
    val step = S * 0.07
    fun bulge(x: Double, y: Double): Point2D.Double {
        val dx = x - bx; val dy = y - by; val d = hypot(dx, dy); val k = exp(-(d * d) / (2 * (S * 0.3).pow(2))) * 0.22
        return Point2D.Double(bx + dx * (1 - k), by + dy * (1 - k))
    }
    var x = -step
    while (x < S + step) { val p = Path2D.Double(); var y = 0.0; var first = true; while (y <= S * 0.78) { val q = bulge(x, y); if (first) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y); first = false; y += S * 0.02 }; g.draw(p); x += step }
    var y = 0.0
    while (y < S * 0.78) { val p = Path2D.Double(); var xx = 0.0; var first = true; while (xx <= S) { val q = bulge(xx, y); if (first) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y); first = false; xx += S * 0.02 }; g.draw(p); y += step }
    // grass at the bottom
    g.paint = GradientPaint(0f, (S * 0.74).toFloat(), Color(0x1F, 0x8F, 0x3E), 0f, S.toFloat(), Color(0x13, 0x5E, 0x28))
    g.fill(Rectangle2D.Double(0.0, S * 0.76, S, S * 0.24))
    // speed streaks from the boot to the ball
    g.stroke = BasicStroke((S * 0.022).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    for ((k, a) in listOf(0.0 to 140, 0.06 to 100, -0.06 to 90)) {
        g.color = Color(255, 255, 255, a)
        g.draw(Line2D.Double(S * (0.18 + k), S * (0.7 - k * 0.6), S * (0.42 + k * 0.4), S * (0.5 - k * 0.4)))
    }
    // the ball, a touch squashed where the boot meets it, with a contact flash
    g.color = Color(255, 255, 255, 120); g.fill(Ellipse2D.Double(S * 0.42, S * 0.4, S * 0.12, S * 0.12))
    val ball = Ellipse2D.Double(bx - br * 1.04, by - br * 0.97, br * 2.08, br * 1.94)
    g.color = ink; g.stroke = BasicStroke((S * 0.03).toFloat()); g.draw(ball)
    g.paint = RadialGradientPaint(Point2D.Double(bx - br * 0.4, by - br * 0.45), (br * 1.9).toFloat(), floatArrayOf(0f, 0.7f, 1f), arrayOf(Color.WHITE, Color(236, 240, 244), Color(170, 180, 190)))
    g.fill(ball)
    // panels: a centre pentagon and five spokes to edge patches
    g.color = ink
    val pent = Path2D.Double(); for (k in 0 until 5) { val a = 2 * PI * k / 5 - PI / 2 + 0.3; val px = bx + br * 0.36 * cos(a); val py = by + br * 0.36 * sin(a); if (k == 0) pent.moveTo(px, py) else pent.lineTo(px, py) }; pent.closePath(); g.fill(pent)
    g.stroke = BasicStroke((br * 0.07).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    for (k in 0 until 5) {
        val a = 2 * PI * k / 5 - PI / 2 + 0.3
        g.draw(Line2D.Double(bx + br * 0.36 * cos(a), by + br * 0.36 * sin(a), bx + br * 0.78 * cos(a), by + br * 0.78 * sin(a)))
        val ex = bx + br * 0.97 * cos(a); val ey = by + br * 0.92 * sin(a)
        val patch = Path2D.Double(); for (j in 0 until 5) { val b = 2 * PI * j / 5 + a; val qx = ex + br * 0.17 * cos(b); val qy = ey + br * 0.17 * sin(b); if (j == 0) patch.moveTo(qx, qy) else patch.lineTo(qx, qy) }; patch.closePath()
        val old = g.clip; g.clip = ball; g.fill(patch); g.clip = old
    }
    // the leg: sock in the kit colour with two stripes, from the bottom left up to the boot
    val legW = S * 0.17
    val leg = Path2D.Double().apply {
        moveTo(-S * 0.12, S * 1.0); lineTo(S * 0.08, S * 1.08); lineTo(S * 0.33, S * 0.69); lineTo(S * 0.22, S * 0.57); closePath()
    }
    g.color = ink; g.stroke = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(leg)
    g.color = kit; g.fill(leg)
    g.color = Color(255, 255, 255, 235)
    for (t in listOf(0.55, 0.68)) {
        val ax = -S * 0.12 + (S * 0.22 + S * 0.12) * t; val ay = S * 1.0 + (S * 0.57 - S * 1.0) * t
        val bx2 = S * 0.08 + (S * 0.33 - S * 0.08) * t; val by2 = S * 1.08 + (S * 0.69 - S * 1.08) * t
        g.stroke = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(ax, ay, bx2, by2))
    }
    // the boot in profile: instep, toe on the ball, a dark sole with studs, heel (drawn big, scaled about the toe)
    val savedT = g.transform; g.translate(S * 0.49, S * 0.55); g.scale(1.35, 1.35); g.translate(-S * 0.49, -S * 0.55)
    val P = { x: Double, y: Double -> Point2D.Double(S * x, S * y) }
    val bootP = Path2D.Double().apply {
        moveTo(S * 0.29, S * 0.56)
        curveTo(S * 0.36, S * 0.52, S * 0.42, S * 0.5, S * 0.47, S * 0.515)
        curveTo(S * 0.505, S * 0.53, S * 0.505, S * 0.575, S * 0.475, S * 0.592)
        lineTo(S * 0.38, S * 0.668)
        curveTo(S * 0.35, S * 0.69, S * 0.32, S * 0.685, S * 0.305, S * 0.662); closePath()
    }
    g.color = ink; g.stroke = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(bootP)
    g.paint = GradientPaint((S * 0.3).toFloat(), (S * 0.66).toFloat(), boot.darker(), (S * 0.47).toFloat(), (S * 0.51).toFloat(), boot.brighter()); g.fill(bootP)
    // sole and studs
    g.color = ink; g.stroke = BasicStroke((S * 0.028).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(Line2D.Double(S * 0.47, S * 0.6, S * 0.35, S * 0.69))
    for (t in listOf(0.2, 0.55, 0.9)) { val sx = S * (0.47 - 0.12 * t); val sy = S * (0.6 + 0.09 * t); g.fill(Ellipse2D.Double(sx - S * 0.012 + S * 0.012, sy - S * 0.012 + S * 0.016, S * 0.026, S * 0.026)) }
    // laces and a swoosh-free side stripe (plain)
    g.color = Color(255, 255, 255, 220); g.stroke = BasicStroke((S * 0.011).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    for (k in 0..2) { val x0 = 0.36 + k * 0.03; g.draw(Line2D.Double(S * x0, S * (0.535 - k * 0.008), S * (x0 + 0.012), S * (0.565 - k * 0.008))) }
    g.color = Color(0, 0, 0, 60); g.stroke = BasicStroke((S * 0.018).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(S * 0.33, S * 0.625, S * 0.44, S * 0.57))
    g.transform = savedT
}

fun main() {
    val S = 1024
    val sets = listOf(
        Triple("blue", Color(0x0D, 0x3B, 0xB8) to Color(0x06, 0x1E, 0x66), Color(0xF2, 0xC2, 0x30)),
        Triple("amber", Color(0xF5, 0xB0, 0x10) to Color(0xC2, 0x6A, 0x00), Color(0xF4, 0xF6, 0xF8)),
    )
    for ((name, bg, boot) in sets) {
        for (inset in listOf(false, true)) {
            val img = BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB); val g = g2(img)
            if (inset) { // adaptive icon: same art, kept inside the 66% safe zone over a full-bleed background
                g.paint = GradientPaint(0f, 0f, bg.first, 0f, S.toFloat(), bg.second); g.fillRect(0, 0, S, S)
                g.translate(S * 0.16, S * 0.16); g.scale(0.68, 0.68)
            }
            val kit = if (name == "blue") Color(0xF5, 0xF5, 0xF5) else Color(0x1E, 0x4F, 0xD8)
            drawIcon(g, S.toDouble(), bg.first, bg.second, kit, boot)
            g.dispose(); ImageIO.write(img, "png", File("/tmp/icon-strike-$name${if (inset) "-adaptive" else ""}.png"))
        }
    }
}
