// App icon option: the number 10 from behind, facing the goal under the floodlights, ball on its way in.
// Thick outlines and one strong colour so it reads at 48 px. Local tool: writes /tmp/icon-ten*.png
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*

fun drawTen(g: Graphics2D, S: Double, bg1: Color, bg2: Color, shirt: Color, trim: Color, number: Boolean = true) {
    val ink = Color(12, 16, 22)
    g.paint = GradientPaint(0f, 0f, bg1, 0f, S.toFloat(), bg2); g.fill(Rectangle2D.Double(0.0, 0.0, S, S))
    // floodlights
    for (x in listOf(0.18, 0.82)) {
        g.paint = RadialGradientPaint(Point2D.Double(S * x, S * 0.06), (S * 0.32).toFloat(), floatArrayOf(0f, 1f), arrayOf(Color(255, 255, 240, 170), Color(255, 255, 255, 0)))
        g.fill(Rectangle2D.Double(0.0, 0.0, S, S))
    }
    // the goal: posts, bar, net
    val gx0 = S * 0.12; val gx1 = S * 0.88; val gy0 = S * 0.1; val gy1 = S * 0.46
    g.color = Color(255, 255, 255, 95); g.stroke = BasicStroke((S * 0.008).toFloat())
    var x = gx0; while (x <= gx1) { g.draw(Line2D.Double(x, gy0, x, gy1)); x += S * 0.04 }
    var y = gy0; while (y <= gy1) { g.draw(Line2D.Double(gx0, y, gx1, y)); y += S * 0.04 }
    g.color = Color.WHITE; g.stroke = BasicStroke((S * 0.022).toFloat(), BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER)
    g.draw(Line2D.Double(gx0, gy1, gx0, gy0)); g.draw(Line2D.Double(gx0, gy0, gx1, gy0)); g.draw(Line2D.Double(gx1, gy0, gx1, gy1))
    // the ball flying into the top corner, with a trail
    val bx = S * 0.66; val by = S * 0.24; val br = S * 0.1
    g.stroke = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    for (k in 1..4) { g.color = Color(255, 255, 255, 40 * (5 - k)); g.fill(Ellipse2D.Double(bx - br - k * S * 0.05, by - br + k * S * 0.045, br * 2 * (1 - k * 0.12), br * 2 * (1 - k * 0.12))) }
    g.color = ink; g.fill(Ellipse2D.Double(bx - br - S * 0.012, by - br - S * 0.012, (br + S * 0.012) * 2, (br + S * 0.012) * 2))
    g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
    g.color = ink; val p = Path2D.Double(); for (k in 0 until 5) { val a = 2 * PI * k / 5 - PI / 2; val px = bx + br * 0.42 * cos(a); val py = by + br * 0.42 * sin(a); if (k == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.closePath(); g.fill(p)
    // the player from behind, a little smaller so the goal and the ball carry the icon
    val saveT = g.transform; g.translate(S * 0.5, S * 1.0); g.scale(0.82, 0.82); g.translate(-S * 0.5, -S * 1.0)
    val o = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    val body = Path2D.Double().apply {
        moveTo(S * 0.06, S * 1.02); lineTo(S * 0.1, S * 0.72)
        curveTo(S * 0.12, S * 0.6, S * 0.26, S * 0.56, S * 0.38, S * 0.55)
        lineTo(S * 0.62, S * 0.55)
        curveTo(S * 0.74, S * 0.56, S * 0.88, S * 0.6, S * 0.9, S * 0.72)
        lineTo(S * 0.94, S * 1.02); closePath()
    }
    // neck and head (short fair hair), drawn first so the collar sits over the neck
    val skin = Color(0xB0, 0x76, 0x4A); val hair = Color(0x2E, 0x1F, 0x16)
    g.color = ink; g.stroke = o
    val neck = RoundRectangle2D.Double(S * 0.43, S * 0.44, S * 0.14, S * 0.14, S * 0.04, S * 0.04)
    g.draw(neck); g.color = skin.darker(); g.fill(neck)
    val head = Ellipse2D.Double(S * 0.385, S * 0.27, S * 0.23, S * 0.25)
    g.color = ink; g.draw(head); g.color = skin; g.fill(head)
    // seen from behind, the hair covers the head down to the nape
    val hairP = Path2D.Double().apply {
        moveTo(S * 0.388, S * 0.42); curveTo(S * 0.37, S * 0.25, S * 0.63, S * 0.25, S * 0.612, S * 0.42)
        curveTo(S * 0.6, S * 0.47, S * 0.55, S * 0.475, S * 0.5, S * 0.47); curveTo(S * 0.45, S * 0.475, S * 0.4, S * 0.47, S * 0.388, S * 0.42); closePath()
    }
    g.color = hair; g.fill(hairP); g.color = Color(255, 255, 255, 50); g.fill(Ellipse2D.Double(S * 0.43, S * 0.29, S * 0.08, S * 0.05))
    // ears
    g.color = skin; g.fill(Ellipse2D.Double(S * 0.37, S * 0.38, S * 0.04, S * 0.06)); g.fill(Ellipse2D.Double(S * 0.59, S * 0.38, S * 0.04, S * 0.06))
    // shirt
    g.color = ink; g.stroke = o; g.draw(body)
    g.paint = GradientPaint((S * 0.1).toFloat(), 0f, shirt.brighter(), (S * 0.9).toFloat(), 0f, shirt.darker()); g.fill(body)
    // collar
    g.color = trim; g.stroke = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(Arc2D.Double(S * 0.4, S * 0.5, S * 0.2, S * 0.1, 200.0, 140.0, Arc2D.OPEN))
    if (!number) { // no digits: two kit stripes down the back instead
        val old = g.clip; g.clip = body
        g.color = trim; for (sx in listOf(0.34, 0.6)) g.fill(Rectangle2D.Double(S * sx, S * 0.5, S * 0.06, S * 0.6))
        g.clip = old; g.color = ink; g.stroke = o; g.draw(body); g.transform = saveT; return
    }
    // the number 10, white with a dark edge
    val f = Font("SansSerif", Font.BOLD, (S * 0.34).toInt())
    val gv = f.createGlyphVector(g.fontRenderContext, "10")
    val b = gv.visualBounds
    val shape = gv.getOutline((S * 0.5 - b.width / 2 - b.x).toFloat(), (S * 0.92 - (b.y + b.height)).toFloat())
    g.color = ink; g.stroke = BasicStroke((S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(shape)
    g.color = trim; g.fill(shape)
    g.transform = saveT
}

fun main() {
    val S = 1024
    for ((name, set) in mapOf(
        "blue" to listOf(Color(0x1E, 0x5B, 0xF0), Color(0x08, 0x24, 0x7A), Color(0xF2, 0xC2, 0x30), Color(0x14, 0x14, 0x18)),
        "green" to listOf(Color(0x1A, 0xA3, 0x55), Color(0x06, 0x4A, 0x22), Color(0x1E, 0x4F, 0xD8), Color.WHITE),
        "red" to listOf(Color(0xE5, 0x39, 0x35), Color(0x7A, 0x10, 0x10), Color(0xF5, 0xF5, 0xF5), Color(0xC6, 0x28, 0x28)),
    )) {
        for (inset in listOf(false, true)) for (num in listOf(true, false)) {
            val img = BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB)
            val g = img.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            if (inset) { g.paint = GradientPaint(0f, 0f, set[0], 0f, S.toFloat(), set[1]); g.fillRect(0, 0, S, S); g.translate(S * 0.16, S * 0.16); g.scale(0.68, 0.68) }
            drawTen(g, S.toDouble(), set[0], set[1], set[2], set[3], num)
            g.dispose(); ImageIO.write(img, "png", File("/tmp/icon-ten-$name${if (num) "" else "-plain"}${if (inset) "-adaptive" else ""}.png"))
        }
    }
}
