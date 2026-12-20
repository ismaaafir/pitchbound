import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
fun main() {
    val colors = SceneColors.forMatch(0xFFC62828.toInt(), 0xFF1E4FD8.toInt(), 77, heroSkin = 3, heroHair = 0)
    val sc = MomentScene("one_on_one", "one_on_one", 0, false, false, true, ShotInput.NONE, 1L)
    val r = SceneRenderer(sc, colors, SceneLabels(emptyMap()))
    val S = 1024
    for ((name, bg) in listOf("amber" to Color(0xF2, 0xA9, 0x00))) for (ph in listOf(0.75)) for (mir in listOf(false, true)) { val inset = mir
        val img = BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.paint = RadialGradientPaint(S * 0.42f, S * 0.38f, S * 0.8f, floatArrayOf(0f, 1f), arrayOf(bg.brighter(), bg.darker()))
        g.fillRect(0, 0, S, S)
        if (inset) { g.translate(S / 2.0, S / 2.0); g.scale(0.7, 0.7); g.translate(-S / 2.0, -S / 2.0) } // adaptive icon: keep inside the safe zone
        // speed lines behind the ball
        g.color = Color(255, 255, 255, 70); g.stroke = BasicStroke(S * 0.018f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        for (k in 0..2) g.draw(Line2D.Double(S * (0.56 + k * 0.03), S * (0.66 - k * 0.07), S * (0.7 + k * 0.03), S * (0.56 - k * 0.07)))
        r.drawFigure(J2D(g, S.toDouble(), S.toDouble()), Actor("hero", Team.THEM, V3(0.0, 0.0), Anim.STRIKE, ph, hero = true, mirror = false), S * 0.44, S * 0.9, S * 0.47, 1.55)
        // the ball, flying up to the right
        val bx = S * 0.8; val by = S * 0.4; val br = S * 0.115
        g.color = Color(20, 20, 20); g.fill(Ellipse2D.Double(bx - br - 8, by - br - 8, (br + 8) * 2, (br + 8) * 2))
        g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
        g.color = Color(20, 20, 20)
        val pent = Path2D.Double(); for (k in 0 until 5) { val a = Math.PI * 2 * k / 5 - Math.PI / 2; val x = bx + br * 0.38 * Math.cos(a); val y = by + br * 0.38 * Math.sin(a); if (k == 0) pent.moveTo(x, y) else pent.lineTo(x, y) }; pent.closePath(); g.fill(pent)
        g.stroke = BasicStroke((br * 0.08).toFloat()); for (k in 0 until 5) { val a = Math.PI * 2 * k / 5 - Math.PI / 2; g.draw(Line2D.Double(bx + br * 0.38 * Math.cos(a), by + br * 0.38 * Math.sin(a), bx + br * 0.95 * Math.cos(a), by + br * 0.95 * Math.sin(a))) }
        g.dispose(); ImageIO.write(img, "png", File("/tmp/icon6-$name-$ph-$mir.png"))
    }
}
