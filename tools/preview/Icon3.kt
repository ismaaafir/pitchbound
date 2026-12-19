import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun bgFill(g: Graphics2D, size: Int, bg: Color) {
    g.color = bg; g.fillRect(0, 0, size, size)
    g.paint = RadialGradientPaint(Point2D.Float(size * 0.5f, size * 0.35f), size * 0.75f, floatArrayOf(0f, 1f), arrayOf(Color(255, 255, 255, 80), Color(255, 255, 255, 0)))
    g.fillRect(0, 0, size, size)
}

fun ball(g: Graphics2D, bx: Double, by: Double, br: Double) {
    g.color = Color(11, 20, 15); g.fill(Ellipse2D.Double(bx - br - br * 0.08, by - br - br * 0.08, br * 2.16, br * 2.16))
    g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
    g.color = Color(0x22, 0x22, 0x22)
    val pent = Path2D.Double(); for (k in 0 until 5) { val a = -Math.PI / 2 + k * 2 * Math.PI / 5; val x = bx + Math.cos(a) * br * 0.36; val y = by + Math.sin(a) * br * 0.36; if (k == 0) pent.moveTo(x, y) else pent.lineTo(x, y) }; pent.closePath(); g.fill(pent)
    g.stroke = BasicStroke((br * 0.08).toFloat())
    for (k in 0 until 5) { val a = -Math.PI / 2 + k * 2 * Math.PI / 5; g.draw(Line2D.Double(bx + Math.cos(a) * br * 0.36, by + Math.sin(a) * br * 0.36, bx + Math.cos(a) * br * 0.96, by + Math.sin(a) * br * 0.96)) }
}

fun render(name: String, bg: Color, kit: Int, anim: Anim, phase: Double, style: Int, skin: Int, hair: Int, withBall: Boolean, figX: Double, figY: Double, px: Double) {
    val size = 512
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    bgFill(g, size, bg)
    val colors = SceneColors.forMatch(kit, 0xFFC62828.toInt(), 0, skin, hair)
    val sc = MomentScene("one_on_one", "one_on_one", 0, false, false, true, ShotInput.NONE, 1L)
    val r = SceneRenderer(sc, colors, SceneLabels(emptyMap()))
    if (withBall) {
        // motion streak and the ball flying off the boot
        g.color = Color(255, 255, 255, 70)
        for (i in 0 until 4) g.fill(RoundRectangle2D.Double(size * 0.05, size * (0.42 + i * 0.045), size * 0.42, size * 0.022, 12.0, 12.0))
        ball(g, size * 0.24, size * 0.5, size * 0.11)
    }
    r.drawFigure(J2D(g, size.toDouble(), size.toDouble()), Actor("icon", Team.US, V3(0.0, 0.0), anim, phase, hero = true, style = style, mirror = withBall), size * figX, size * figY, px, 1.55)
    g.dispose()
    ImageIO.write(img, "png", File("/tmp/icons3/$name.png"))
}

fun main() {
    File("/tmp/icons3").mkdirs()
    render("slide-blue", Color(0x0D, 0x5C, 0xE8), 0xFFF2D43B.toInt(), Anim.CELEBRATE, 0.3, 2, 3, 2, false, 0.5, 0.97, 270.0)
    render("slide-red", Color(0xD3, 0x2F, 0x2F), 0xFFF5F5F5.toInt(), Anim.CELEBRATE, 0.3, 2, 4, 3, false, 0.5, 0.97, 270.0)
    render("slide-amber", Color(0xF2, 0xB7, 0x05), 0xFF123CB8.toInt(), Anim.CELEBRATE, 0.3, 2, 1, 0, false, 0.5, 0.97, 270.0)
    render("slide-green", Color(0x0E, 0x9F, 0x4E), 0xFFF5F5F5.toInt(), Anim.CELEBRATE, 0.3, 2, 2, 5, false, 0.5, 0.97, 270.0)
}
