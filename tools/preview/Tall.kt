import online.vibeskill.pitchbound.core.scene.*
import java.io.File
import javax.imageio.ImageIO
import java.awt.image.BufferedImage
fun main(args: Array<String>) {
    val ids = listOf("one_on_one", "free_kick", "corner_header", "last_ditch", "penalty", "two_v_one")
    val W = 360; val H = 800
    val sheet = BufferedImage(W * ids.size, H * 2, BufferedImage.TYPE_INT_RGB)
    val g = sheet.createGraphics()
    ids.forEachIndexed { i, id ->
        val sc = MomentScene(id, MomentScene.kindOf(id), if (id == "two_v_one") 1 else 0, id == "two_v_one", id == "last_ditch", true, ShotInput(0.6, 0.6, 0.6, 0.0), 5L + i * 977)
        g.drawImage(render(sc, (sc.tStrike - 0.1).coerceAtLeast(0.05), W, H), i * W, 0, null)
        g.drawImage(render(sc, minOf(1.0, sc.tArrive + 0.25), W, H), i * W, H, null)
    }
    ImageIO.write(sheet, "png", File(args.getOrElse(0) { "/tmp/tall.png" }))
    // a close look at the hero after the goal
    val sc = MomentScene("one_on_one", "one_on_one", 0, false, false, true, ShotInput(0.6, 0.6, 0.6, 0.0), 11L)
    ImageIO.write(render(sc, 0.97, 1080, 2400), "png", File("/tmp/tall-big.png"))
}
