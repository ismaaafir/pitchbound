// App icon option: the player face-on, shouting, both fists up, ball behind, floodlights. Flat in-game style,
// thick outlines, one strong background colour, no text. Local tool: writes /tmp/icon-face-*.png
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*

fun drawFace(g: Graphics2D, S: Double, bg1: Color, bg2: Color, kit: Color, trim: Color) {
    val ink = Color(12, 16, 22)
    val o = BasicStroke((S * 0.028).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.paint = RadialGradientPaint(Point2D.Double(S * 0.5, S * 0.35), (S * 0.8).toFloat(), floatArrayOf(0f, 1f), arrayOf(bg1, bg2)); g.fill(Rectangle2D.Double(0.0, 0.0, S, S))
    // light rays from behind the player
    for (k in 0 until 12) {
        val a = k * PI / 6
        val p = Path2D.Double().apply { moveTo(S * 0.5, S * 0.45); lineTo(S * 0.5 + cos(a) * S, S * 0.45 + sin(a) * S); lineTo(S * 0.5 + cos(a + 0.18) * S, S * 0.45 + sin(a + 0.18) * S); closePath() }
        g.color = Color(255, 255, 255, 26); g.fill(p)
    }
    // the ball up behind his head
    val bx = S * 0.78; val by = S * 0.2; val br = S * 0.12
    g.color = ink; g.fill(Ellipse2D.Double(bx - br - S * 0.014, by - br - S * 0.014, (br + S * 0.014) * 2, (br + S * 0.014) * 2))
    g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
    g.color = ink; val pent = Path2D.Double(); for (k in 0 until 5) { val a = 2 * PI * k / 5 - PI / 2; val px = bx + br * 0.42 * cos(a); val py = by + br * 0.42 * sin(a); if (k == 0) pent.moveTo(px, py) else pent.lineTo(px, py) }; pent.closePath(); g.fill(pent)
    val skin = Color(0xB0, 0x76, 0x4A); val hair = Color(0x2A, 0x1C, 0x12)
    // arms up, fists clenched (drawn first, behind the shirt)
    fun arm(sx: Double, sy: Double, ex: Double, ey: Double, hx: Double, hy: Double) {
        g.color = ink; g.stroke = BasicStroke((S * 0.13).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Path2D.Double().apply { moveTo(sx, sy); lineTo(ex, ey); lineTo(hx, hy) })
        g.color = kit; g.stroke = BasicStroke((S * 0.1).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(sx, sy, ex, ey))
        g.color = skin; g.stroke = BasicStroke((S * 0.085).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(ex, ey, hx, hy))
        g.color = ink; g.fill(Ellipse2D.Double(hx - S * 0.075, hy - S * 0.075, S * 0.15, S * 0.15)); g.color = skin; g.fill(Ellipse2D.Double(hx - S * 0.06, hy - S * 0.06, S * 0.12, S * 0.12))
    }
    arm(S * 0.26, S * 0.78, S * 0.12, S * 0.55, S * 0.16, S * 0.3)
    arm(S * 0.74, S * 0.78, S * 0.88, S * 0.55, S * 0.84, S * 0.3)
    // shirt
    val body = Path2D.Double().apply { moveTo(S * 0.12, S * 1.05); lineTo(S * 0.18, S * 0.8); curveTo(S * 0.24, S * 0.72, S * 0.36, S * 0.7, S * 0.42, S * 0.7); lineTo(S * 0.58, S * 0.7); curveTo(S * 0.64, S * 0.7, S * 0.76, S * 0.72, S * 0.82, S * 0.8); lineTo(S * 0.88, S * 1.05); closePath() }
    g.color = ink; g.stroke = o; g.draw(body); g.color = kit; g.fill(body)
    g.color = Color(0, 0, 0, 40); g.fill(Path2D.Double().apply { moveTo(S * 0.62, S * 0.7); curveTo(S * 0.7, S * 0.71, S * 0.78, S * 0.74, S * 0.82, S * 0.8); lineTo(S * 0.88, S * 1.05); lineTo(S * 0.66, S * 1.05); closePath() })
    // collar
    g.color = trim; g.fill(Path2D.Double().apply { moveTo(S * 0.42, S * 0.7); lineTo(S * 0.58, S * 0.7); lineTo(S * 0.5, S * 0.8); closePath() })
    // neck and head
    g.color = ink; g.fill(RoundRectangle2D.Double(S * 0.425, S * 0.58, S * 0.15, S * 0.16, S * 0.04, S * 0.04)); g.color = skin.darker(); g.fill(RoundRectangle2D.Double(S * 0.44, S * 0.59, S * 0.12, S * 0.14, S * 0.04, S * 0.04))
    val head = Ellipse2D.Double(S * 0.33, S * 0.27, S * 0.34, S * 0.38)
    g.color = ink; g.stroke = o; g.draw(head)
    g.color = skin; g.fill(Ellipse2D.Double(S * 0.305, S * 0.42, S * 0.06, S * 0.09)); g.fill(Ellipse2D.Double(S * 0.635, S * 0.42, S * 0.06, S * 0.09))
    g.fill(head)
    // short hair
    g.color = hair; g.fill(Path2D.Double().apply { moveTo(S * 0.33, S * 0.42); curveTo(S * 0.31, S * 0.24, S * 0.69, S * 0.24, S * 0.67, S * 0.42); curveTo(S * 0.62, S * 0.34, S * 0.38, S * 0.34, S * 0.33, S * 0.42); closePath() })
    // eyes squeezed with joy, brows up, mouth wide open shouting
    g.color = ink; g.stroke = BasicStroke((S * 0.018).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(Arc2D.Double(S * 0.385, S * 0.43, S * 0.08, S * 0.05, 0.0, 180.0, Arc2D.OPEN)); g.draw(Arc2D.Double(S * 0.535, S * 0.43, S * 0.08, S * 0.05, 0.0, 180.0, Arc2D.OPEN))
    g.draw(Line2D.Double(S * 0.38, S * 0.4, S * 0.46, S * 0.38)); g.draw(Line2D.Double(S * 0.54, S * 0.38, S * 0.62, S * 0.4))
    val mouth = Path2D.Double().apply { moveTo(S * 0.43, S * 0.52); curveTo(S * 0.44, S * 0.62, S * 0.56, S * 0.62, S * 0.57, S * 0.52); closePath() }
    g.color = Color(0x5A, 0x1A, 0x1A); g.fill(mouth); g.color = ink; g.draw(mouth)
    g.color = Color.WHITE; g.fill(Rectangle2D.Double(S * 0.445, S * 0.52, S * 0.11, S * 0.02))
}

fun main() {
    val S = 1024
    for ((name, set) in mapOf(
        "blue" to listOf(Color(0x3D, 0x7B, 0xFF), Color(0x0A, 0x24, 0x78), Color(0xF2, 0xC2, 0x30), Color(0x14, 0x14, 0x18)),
        "orange" to listOf(Color(0xFF, 0xA0, 0x30), Color(0xC0, 0x40, 0x00), Color(0x1E, 0x4F, 0xD8), Color.WHITE),
        "green" to listOf(Color(0x2E, 0xC4, 0x6A), Color(0x06, 0x4A, 0x22), Color(0x1E, 0x4F, 0xD8), Color.WHITE),
    )) for (inset in listOf(false, true)) {
        val img = BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB); val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        if (inset) { g.paint = RadialGradientPaint(Point2D.Double(S * 0.5, S * 0.35), (S * 0.8).toFloat(), floatArrayOf(0f, 1f), arrayOf(set[0], set[1])); g.fillRect(0, 0, S, S); g.translate(S * 0.16, S * 0.16); g.scale(0.68, 0.68) }
        drawFace(g, S.toDouble(), set[0], set[1], set[2], set[3])
        g.dispose(); ImageIO.write(img, "png", File("/tmp/icon-face-$name${if (inset) "-adaptive" else ""}.png"))
    }
}
