// Four different match moments drawn by the game's own renderer, for store slide 3. Writes <out>/<id>.png (1080x1920).
import online.vibeskill.pitchbound.core.scene.*
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "/tmp/grid" }).apply { mkdirs() }
    val colors = SceneColors.forMatch(0xFF1E4FD8.toInt(), 0xFFC62828.toInt(), 77, heroSkin = 3, heroHair = 0)
    val labels = SceneLabels(mapOf(Verdict.GOAL to "", Verdict.TACKLE_WON to ""))
    // id, option, success, aim, seed, when (relative to strike/arrival)
    val picks = listOf(
        Triple("free_kick", ShotInput(0.75, 0.8, 0.66, 0.7), { s: MomentScene -> s.tStrike + (s.tArrive - s.tStrike) * 0.45 }),
        Triple("corner_header", ShotInput(-0.6, 0.5, 0.6, 0.0), { s: MomentScene -> s.tStrike + 0.01 }),
        Triple("penalty", ShotInput(-0.8, 0.25, 0.7, 0.0), { s: MomentScene -> s.tArrive - 0.01 }),
        Triple("last_ditch", ShotInput.NONE, { s: MomentScene -> s.tStrike + 0.06 }),
    )
    for ((id, input, at) in picks) {
        val sc = MomentScene(id, MomentScene.kindOf(id), 0, false, id == "last_ditch", true, input, 21L)
        val r = SceneRenderer(sc, colors, labels)
        val img = BufferedImage(1080, 1920, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        r.draw(J2D(g, 1080.0, 1920.0), at(sc), 1.12)
        g.dispose(); ImageIO.write(img, "png", File(out, "$id.png"))
    }
}

/** Preview of the three grounds: writes /tmp/stadium-<n>.png. */
object StadiumPreview {
    @JvmStatic fun main(args: Array<String>) {
        for (st in 1..3) {
            val colors = SceneColors.forMatch(0xFF1E4FD8.toInt(), 0xFFC62828.toInt(), 77, heroSkin = 3, heroHair = 0).apply { stadium = st; heroName = "OKAFOR"; heroCaptain = true }
            val sc = MomentScene("edge_of_box", "shot", 0, false, false, true, ShotInput.NONE, 5L)
            val r = SceneRenderer(sc, colors, SceneLabels(emptyMap()))
            val img = java.awt.image.BufferedImage(540, 960, java.awt.image.BufferedImage.TYPE_INT_RGB)
            val g = img.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
            r.draw(J2D(g, 540.0, 960.0), sc.tStrike - 0.15)
            javax.imageio.ImageIO.write(img, "png", java.io.File("/tmp/stadium-$st.png"))
        }
    }
}
