// App icon option: the player mid-strike, side on, ball leaving the boot towards the net. Flat in-game style,
// thick outlines, one strong background colour, no text. Local tool: writes /tmp/icon-kick-*.png
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*

fun drawKick(g: Graphics2D, S: Double, bg1: Color, bg2: Color, kit: Color, shorts: Color, sock: Color) {
    val ink = Color(12, 16, 22)
    val skin = Color(0xB0, 0x76, 0x4A); val hair = Color(0x2A, 0x1C, 0x12)
    g.paint = RadialGradientPaint(Point2D.Double(S * 0.45, S * 0.4), (S * 0.85).toFloat(), floatArrayOf(0f, 1f), arrayOf(bg1, bg2)); g.fill(Rectangle2D.Double(0.0, 0.0, S, S))
    // the net on the right, bulging where the ball is going
    g.color = Color(255, 255, 255, 110); g.stroke = BasicStroke((S * 0.008).toFloat())
    var y = S * 0.08; while (y < S * 0.92) { g.draw(Line2D.Double(S * 0.74, y, S * 1.0, y)); y += S * 0.05 }
    var x = S * 0.74; while (x <= S) { g.draw(Line2D.Double(x, S * 0.08, x, S * 0.92)); x += S * 0.05 }
    g.color = Color.WHITE; g.stroke = BasicStroke((S * 0.03).toFloat()); g.draw(Line2D.Double(S * 0.74, S * 0.06, S * 0.74, S * 0.94))
    // speed lines behind the ball
    g.stroke = BasicStroke((S * 0.024).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    for ((k, a) in listOf(0.0 to 150, 0.05 to 110, -0.05 to 110)) { g.color = Color(255, 255, 255, a); g.draw(Line2D.Double(S * 0.48, S * (0.62 + k), S * 0.6, S * (0.56 + k))) }
    val o = BasicStroke((S * 0.028).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    fun limb(x0: Double, y0: Double, x1: Double, y1: Double, x2: Double, y2: Double, wd: Double, c1: Color, c2: Color) {
        g.color = ink; g.stroke = BasicStroke((wd + S * 0.03).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Path2D.Double().apply { moveTo(x0, y0); lineTo(x1, y1); lineTo(x2, y2) })
        g.color = c1; g.stroke = BasicStroke(wd.toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(x0, y0, x1, y1))
        g.color = c2; g.draw(Line2D.Double(x1, y1, x2, y2))
    }
    // standing leg (behind), back arm out for balance
    limb(S * 0.34, S * 0.6, S * 0.3, S * 0.76, S * 0.27, S * 0.92, S * 0.085, skin, sock)
    g.color = ink; g.fill(Ellipse2D.Double(S * 0.19, S * 0.885, S * 0.15, S * 0.07))
    limb(S * 0.3, S * 0.36, S * 0.16, S * 0.42, S * 0.08, S * 0.36, S * 0.07, kit, skin)
    // torso leaning back, shirt
    val torso = Path2D.Double().apply { moveTo(S * 0.26, S * 0.34); lineTo(S * 0.44, S * 0.3); lineTo(S * 0.47, S * 0.58); lineTo(S * 0.3, S * 0.62); closePath() }
    g.color = ink; g.stroke = o; g.draw(torso); g.color = kit; g.fill(torso)
    g.color = Color(0, 0, 0, 45); g.fill(Path2D.Double().apply { moveTo(S * 0.38, S * 0.32); lineTo(S * 0.44, S * 0.3); lineTo(S * 0.47, S * 0.58); lineTo(S * 0.4, S * 0.6); closePath() })
    // shorts
    val sh = Path2D.Double().apply { moveTo(S * 0.29, S * 0.58); lineTo(S * 0.48, S * 0.55); lineTo(S * 0.52, S * 0.66); lineTo(S * 0.3, S * 0.68); closePath() }
    g.color = ink; g.draw(sh); g.color = shorts; g.fill(sh)
    // kicking leg swinging through, boot on the ball
    limb(S * 0.44, S * 0.62, S * 0.56, S * 0.7, S * 0.62, S * 0.62, S * 0.09, skin, sock)
    val boot = Path2D.Double().apply { moveTo(S * 0.585, S * 0.6); lineTo(S * 0.68, S * 0.575); quadTo(S * 0.72, S * 0.6, S * 0.69, S * 0.64); lineTo(S * 0.6, S * 0.66); closePath() }
    g.color = ink; g.stroke = o; g.draw(boot); g.color = Color(0xF2, 0xC2, 0x30); g.fill(boot)
    // front arm swinging back
    limb(S * 0.42, S * 0.36, S * 0.52, S * 0.44, S * 0.58, S * 0.38, S * 0.07, kit, skin)
    // head: side on, eyes on the ball
    val head = Ellipse2D.Double(S * 0.28, S * 0.12, S * 0.2, S * 0.22)
    g.color = ink; g.stroke = o; g.draw(head); g.color = skin; g.fill(head)
    g.color = hair; g.fill(Path2D.Double().apply { moveTo(S * 0.28, S * 0.22); curveTo(S * 0.27, S * 0.08, S * 0.5, S * 0.07, S * 0.48, S * 0.19); curveTo(S * 0.42, S * 0.16, S * 0.36, S * 0.17, S * 0.33, S * 0.24); closePath() })
    g.color = ink; g.fill(Ellipse2D.Double(S * 0.425, S * 0.215, S * 0.03, S * 0.035))
    g.stroke = BasicStroke((S * 0.012).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(S * 0.41, S * 0.19, S * 0.465, S * 0.2))
    g.draw(Line2D.Double(S * 0.42, S * 0.29, S * 0.46, S * 0.285))
    // the ball, just struck, flying right towards the net
    val bx = S * 0.77; val by = S * 0.5; val br = S * 0.12
    g.color = ink; g.fill(Ellipse2D.Double(bx - br - S * 0.015, by - br - S * 0.015, (br + S * 0.015) * 2, (br + S * 0.015) * 2))
    g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
    g.color = ink; val p = Path2D.Double(); for (k in 0 until 5) { val a = 2 * PI * k / 5 - PI / 2 + 0.4; val px = bx + br * 0.42 * cos(a); val py = by + br * 0.42 * sin(a); if (k == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.closePath(); g.fill(p)
}

fun main() {
    val S = 1024
    for ((name, set) in mapOf(
        "orange" to listOf(Color(0xFF, 0xA0, 0x30), Color(0xC0, 0x40, 0x00), Color(0x1E, 0x4F, 0xD8), Color.WHITE, Color(0x1E, 0x4F, 0xD8)),
        "blue" to listOf(Color(0x3D, 0x7B, 0xFF), Color(0x0A, 0x24, 0x78), Color(0xF2, 0xC2, 0x30), Color(0x14, 0x14, 0x18), Color(0xF2, 0xC2, 0x30)),
    )) for (inset in listOf(false, true)) {
        val img = BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB); val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        if (inset) { g.paint = RadialGradientPaint(Point2D.Double(S * 0.45, S * 0.4), (S * 0.85).toFloat(), floatArrayOf(0f, 1f), arrayOf(set[0], set[1])); g.fillRect(0, 0, S, S); g.translate(S * 0.16, S * 0.16); g.scale(0.68, 0.68) }
        drawKick(g, S.toDouble(), set[0], set[1], set[2], set[3], set[4])
        g.dispose(); ImageIO.write(img, "png", File("/tmp/icon-kick-$name${if (inset) "-adaptive" else ""}.png"))
    }
}
