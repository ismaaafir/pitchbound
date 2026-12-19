// Store icon v2: the player's face close up with the ball, one strong colour, no text (local tool).
import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun icon2(bg: Color, kit: Int, skin: Int, hair: Int, out: File, size: Int = 512) {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.color = bg; g.fillRect(0, 0, size, size)
    g.paint = RadialGradientPaint(Point2D.Float(size * 0.35f, size * 0.3f), size * 0.8f, floatArrayOf(0f, 1f), arrayOf(Color(255, 255, 255, 70), Color(255, 255, 255, 0)))
    g.fillRect(0, 0, size, size)
    // speed lines behind
    g.color = Color(255, 255, 255, 40)
    for (i in 0 until 6) { val y = size * (0.62 + i * 0.05); g.fill(RoundRectangle2D.Double(size * (0.5 + i * 0.03), y, size * 0.5, size * 0.018, 10.0, 10.0)) }
    // a bright ring behind the head so the face pops at 48 dp
    g.color = Color(255, 255, 255, 235); g.fill(Ellipse2D.Double(size * 0.08, size * 0.08, size * 0.68, size * 0.68))
    g.color = bg.darker(); g.fill(Ellipse2D.Double(size * 0.12, size * 0.12, size * 0.60, size * 0.60))
    // the face, big and a little to the left
    val p = g.create(-(size * 0.08).toInt(), (size * 0.02).toInt(), (size * 1.0).toInt(), (size * 1.0).toInt()) as Graphics2D
    p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    SceneRenderer.drawPortrait(J2D(p, size * 1.0, size * 1.0), skin, hair, kit, -1, smile = true)
    // the ball, coming at you
    val bx = size * 0.72; val by = size * 0.70; val br = size * 0.2
    g.color = Color(0, 0, 0, 70); g.fill(Ellipse2D.Double(bx - br + 8, by - br + 12, br * 2, br * 2))
    g.color = Color(11, 20, 15); g.fill(Ellipse2D.Double(bx - br - 6, by - br - 6, br * 2 + 12, br * 2 + 12))
    g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
    g.color = Color(0x22, 0x22, 0x22)
    val pent = Path2D.Double(); for (k in 0 until 5) { val a = -Math.PI / 2 + k * 2 * Math.PI / 5; val x = bx + Math.cos(a) * br * 0.36; val y = by + Math.sin(a) * br * 0.36; if (k == 0) pent.moveTo(x, y) else pent.lineTo(x, y) }; pent.closePath(); g.fill(pent)
    g.stroke = BasicStroke((br * 0.07).toFloat())
    for (k in 0 until 5) { val a = -Math.PI / 2 + k * 2 * Math.PI / 5; g.draw(Line2D.Double(bx + Math.cos(a) * br * 0.36, by + Math.sin(a) * br * 0.36, bx + Math.cos(a) * br * 0.95, by + Math.sin(a) * br * 0.95)) }
    g.color = Color(255, 255, 255, 120); g.fill(Ellipse2D.Double(bx - br * 0.6, by - br * 0.75, br * 0.5, br * 0.3))
    g.dispose(); ImageIO.write(img, "png", out)
}

fun main(args: Array<String>) {
    val dir = File(args.getOrElse(0) { "/tmp/icons2" }); dir.mkdirs()
    icon2(Color(0x0D, 0x5C, 0xE8), 0xFFF2D43B.toInt(), 3, 0, File(dir, "a-blue.png"))
    icon2(Color(0xF2, 0xB7, 0x05), 0xFF123CB8.toInt(), 1, 0, File(dir, "b-amber.png"))
    icon2(Color(0x0E, 0x9F, 0x4E), 0xFFF5F5F5.toInt(), 4, 3, File(dir, "c-green.png"))
    icon2(Color(0xD3, 0x2F, 0x2F), 0xFFF5F5F5.toInt(), 2, 5, File(dir, "d-red.png"))
}
