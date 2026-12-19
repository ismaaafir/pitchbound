// Renders the moment reel as raw RGB frames to stdout (720x1280, 30 fps) for ffmpeg. Local tool, not in the app.
import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.io.BufferedOutputStream

fun main(args: Array<String>) {
    val W = 720; val H = 1280; val FPS = 30
    val out = BufferedOutputStream(System.out, 1 shl 20)
    val img = BufferedImage(W, H, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    val bytes = ByteArray(W * H * 3)
    fun emit() {
        val px = (img.raster.dataBuffer as DataBufferInt).data
        var j = 0
        for (p in px) { bytes[j++] = (p shr 16).toByte(); bytes[j++] = (p shr 8).toByte(); bytes[j++] = p.toByte() }
        out.write(bytes)
    }
    val c = J2D(g, W.toDouble(), H.toDouble())
    val colors = SceneColors.forMatch(0xFF1E4FD8.toInt(), 0xFFC62828.toInt(), 77)
    data class M(val id: String, val opt: Int, val ok: Boolean, val input: ShotInput, val minute: Int, val score: String, val text: String, val slow: Boolean)
    val reel = listOf(
        M("one_on_one", 1, true, ShotInput(0.72, 0.15, 0.62, 0.1), 12, "1–0", "One-on-one", true),
        M("free_kick", 0, true, ShotInput(0.7, 0.8, 0.66, 0.65), 27, "2–0", "Curled free kick over the wall", false),
        M("corner_header", 0, true, ShotInput(-0.6, 0.5, 0.6, 0.0), 38, "3–0", "Header from a cross", false),
        M("two_v_one", 1, true, ShotInput(0.0, 0.3, 0.5, 0.0), 51, "4–0", "2 v 1: square it — assist", false),
        M("penalty", 0, false, ShotInput(-0.8, 0.2, 0.7, 0.0), 63, "4–0", "Penalty", false),
        M("last_ditch", 0, true, ShotInput.NONE, 77, "4–0", "Last-ditch tackle", false),
        M("dribble", 2, true, ShotInput(0.6, 0.2, 0.6, 0.0), 81, "5–0", "Beat your man, then shoot", false),
        M("volley", 1, true, ShotInput(-0.7, 0.3, 0.6, 0.0), 84, "6–0", "Volley", false),
        M("long_shot", 0, true, ShotInput(0.8, 0.85, 0.75, 0.0), 88, "7–0", "Long shot", true),
    )
    fun card(title: String, sub: String, frames: Int) {
        repeat(frames) { i ->
            c.fillRect(0.0, 0.0, W.toDouble(), H.toDouble(), 0xFF0B1410.toInt())
            val a = (minOf(i, frames - i).coerceAtMost(10) / 10.0 * 255).toInt()
            c.text(title, W / 2.0, H * 0.45, 64.0, (a shl 24) or 0xF2D43B)
            c.text(sub, W / 2.0, H * 0.53, 34.0, (a shl 24) or 0xFFFFFF, bold = false)
            emit()
        }
    }
    card("Football Career: Pitchbound", "12 match moments · you take the shot", FPS * 3)
    for ((k, m) in reel.withIndex()) {
        val kind = MomentScene.kindOf(m.id)
        val assist = m.id == "two_v_one" && m.opt == 1
        val scene = MomentScene(m.id, kind, m.opt, assist, m.id == "last_ditch", m.ok, m.input, 1000L + k)
        val r = SceneRenderer(scene, colors, labels)
        val sceneH = (W / 0.78).toInt(); val top = (H - sceneH) / 2
        fun frame(t: Double, zoom: Double, replay: Boolean) {
            c.fillRect(0.0, 0.0, W.toDouble(), H.toDouble(), 0xFF0B1410.toInt())
            g.translate(0, top); g.clipRect(0, 0, W, sceneH)
            r.draw(J2D(g, W.toDouble(), sceneH.toDouble()), t, zoom, 0.0, replay)
            g.clip = null; g.translate(0, -top)
            c.text("${m.minute}'  Kingsport ${m.score} Valemont", W / 2.0, top / 2.0, 34.0, 0xFFFFFFFF.toInt(), bold = false)
            c.text(m.text, W / 2.0, top + sceneH + (H - top - sceneH) / 2.0, 36.0, 0xFFF2D43B.toInt())
            emit()
        }
        val n = (3.2 * FPS).toInt()
        for (i in 0..n) { val t = i / n.toDouble(); frame(t, 1.0 + 0.35 * easeInOut(seg(t, scene.tStrike - 0.05, scene.tArrive)), false) }
        if (m.slow) {
            val from = scene.tStrike - 0.12; val to = minOf(1.0, scene.tArrive + 0.12)
            val ms = ((to - from) * 3.2 / 0.33 * FPS).toInt()
            for (i in 0..ms) { val t = from + (to - from) * i / ms; frame(t, 1.0 + 0.55 * easeInOut(seg(t, scene.tStrike - 0.05, scene.tArrive)), true) }
        }
        repeat(FPS / 3) { frame(1.0, 1.35, false) }
    }
    card("Full career free. Plays offline.", "Football Career: Pitchbound", FPS * 3)
    out.flush()
}
