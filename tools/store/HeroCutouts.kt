import online.vibeskill.pitchbound.core.scene.*
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
// Store slide mascots: the hero in a given kit, four celebrations. Args: <kit #RRGGBB> <out dir>
fun main(args: Array<String>) {
    val kit = (0xFF000000.toInt() or args.getOrElse(0) { "#1E4FD8" }.removePrefix("#").toInt(16))
    val outDir = File(args.getOrElse(1) { "/tmp/cut" }).apply { mkdirs() }
    val colors = SceneColors.forMatch(kit, 0xFF222222.toInt(), 77, heroSkin = 3, heroHair = 0)
    val sc = MomentScene("one_on_one", "one_on_one", 0, false, false, true, ShotInput.NONE, 1L)
    val r = SceneRenderer(sc, colors, SceneLabels(emptyMap()))
    for ((name, anim, style, ph) in listOf(Quad("pump", Anim.CELEBRATE, 3, 0.15), Quad("arms", Anim.CELEBRATE, 0, 0.3), Quad("plane", Anim.CELEBRATE, 1, 0.3), Quad("slide", Anim.CELEBRATE, 2, 0.3))) {
        val img = BufferedImage(560, 780, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        r.drawFigure(J2D(g, 560.0, 780.0), Actor("hero", Team.US, V3(0.0, 0.0), anim, ph, hero = true, style = style), 280.0, 760.0, 300.0, 1.35)
        g.dispose(); ImageIO.write(img.getSubimage(0, 0, img.width, img.height), "png", File(outDir, "$name.png"))
    }
}
data class Quad(val a: String, val b: Anim, val c: Int, val d: Double)
