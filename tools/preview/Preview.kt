// Local preview of the moment scenes (not part of the app build).
// kotlinc core sources + this file; run: java ... PreviewKt <outDir> [video]
import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class J2D(val g: Graphics2D, override val width: Double, override val height: Double) : Canvas2D {
    private fun col(c: Int) = Color(c, true)
    override fun fillPoly(xs: DoubleArray, ys: DoubleArray, n: Int, argb: Int) { val p = Path2D.Double(); p.moveTo(xs[0], ys[0]); for (i in 1 until n) p.lineTo(xs[i], ys[i]); p.closePath(); g.color = col(argb); g.fill(p) }
    override fun fillEllipse(cx: Double, cy: Double, rx: Double, ry: Double, argb: Int) { g.color = col(argb); g.fill(Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2)) }
    override fun line(x1: Double, y1: Double, x2: Double, y2: Double, w: Double, argb: Int) { g.color = col(argb); g.stroke = BasicStroke(w.toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(x1, y1, x2, y2)) }
    override fun fillRect(x: Double, y: Double, w: Double, h: Double, argb: Int) { g.color = col(argb); g.fill(Rectangle2D.Double(x, y, w, h)) }
    override fun text(s: String, cx: Double, cy: Double, size: Double, argb: Int, bold: Boolean) {
        g.font = Font("DejaVu Sans", if (bold) Font.BOLD else Font.PLAIN, size.toInt().coerceAtLeast(6)); g.color = col(argb)
        val m = g.fontMetrics; g.drawString(s, (cx - m.stringWidth(s) / 2.0).toFloat(), (cy + m.ascent / 2.0 - m.descent / 2.0).toFloat())
    }
    override fun backdrop(key: String, x: Double, y: Double, w: Double, h: Double): Boolean = drawBackdrop(key, x, y, w, h)
    override fun sprite(key: String, cx: Double, bottom: Double, height: Double, flip: Boolean, kit: Int, skin: Int, hair: Int): Boolean {
        val img = SpriteCache.get(key, kit, skin, hair) ?: return false
        val w = height * img.width / img.height
        val x0 = if (flip) cx + w / 2 else cx - w / 2
        g.drawImage(img, x0.toInt(), (bottom - height).toInt(), (if (flip) -w else w).toInt(), height.toInt(), null)
        return true
    }
}

private val backdrops = HashMap<String, BufferedImage?>()
fun J2D.drawBackdrop(key: String, x: Double, y: Double, w: Double, h: Double): Boolean {
    val img = backdrops.getOrPut(key) { java.io.File(SpriteCache.dir.parentFile, "bg/$key.png").takeIf { it.exists() }?.let { ImageIO.read(it) } } ?: return false
    g.drawImage(img, x.toInt(), y.toInt(), w.toInt(), h.toInt(), null); return true
}

/** The hero's illustrated poses for the tools (tools/store/art/spr), repainted per kit/skin/hair and cached. */
object SpriteCache {
    var dir = java.io.File(System.getenv("SPRITES") ?: "tools/store/art/spr")
    private val cache = HashMap<String, BufferedImage?>()
    fun get(key: String, kit: Int, skin: Int, hair: Int): BufferedImage? = cache.getOrPut("$key/$kit/$skin/$hair") {
        val f = java.io.File(dir, "$key.png"); if (!f.exists()) return@getOrPut null
        val src = javax.imageio.ImageIO.read(f)
        val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
        val px = src.getRGB(0, 0, src.width, src.height, null, 0, src.width)
        Sprites.recolor(px, kit, skin, hair)
        out.setRGB(0, 0, src.width, src.height, px, 0, src.width); out
    }
}

val labels = SceneLabels(mapOf(Verdict.GOAL to "GOAL!", Verdict.SAVED to "SAVED!", Verdict.WIDE to "WIDE!", Verdict.OVER to "OVER THE BAR", Verdict.WALL to "OFF THE WALL",
    Verdict.BLOCKED to "BLOCKED!", Verdict.ASSIST to "ASSIST!", Verdict.TACKLE_WON to "TACKLE WON!", Verdict.THEY_SCORE to "THEY SCORE", Verdict.LOST_BALL to "LOST IT!", Verdict.INTERCEPTED to "INTERCEPTED!"))

fun render(scene: MomentScene, t: Double, w: Int, h: Int, zoom: Double = 1.0, replay: Boolean = false): BufferedImage {
    val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    SceneRenderer(scene, SceneColors.forMatch(0xFF1E4FD8.toInt(), 0xFFC62828.toInt(), 77), labels).draw(J2D(g, w.toDouble(), h.toDouble()), t, zoom, 0.0, replay)
    g.dispose(); return img
}

val KINDS = mapOf("one_on_one" to "shot", "edge_of_box" to "shot", "free_kick" to "free_kick", "corner_header" to "header", "penalty" to "penalty", "last_ditch" to "tackle",
    "long_shot" to "shot", "volley" to "volley", "rebound" to "rebound", "two_v_one" to "two_v_one", "through_ball" to "pass", "dribble" to "dribble")

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "/tmp/preview" }); out.mkdirs()
    val ids = args.getOrNull(1)?.split(",") ?: KINDS.keys.toList()
    for (id in ids) for (ok in listOf(true, false)) {
        val kind = KINDS.getValue(id)
        val assist = (id == "through_ball") || (id == "two_v_one")
        val def = id == "last_ditch"
        val scene = MomentScene(id, kind, if (assist && id == "two_v_one") 1 else 0, assist, def, ok, ShotInput(0.7, 0.2, 0.65, if (kind == "free_kick") 0.6 else 0.0), id.hashCode().toLong() + (if (ok) 1 else 2))
        val ts = listOf(0.05, 0.3, scene.tStrike, (scene.tStrike + scene.tArrive) / 2, scene.tArrive + 0.02, 0.97)
        val W = 300; val H = 400
        val sheet = BufferedImage(W * ts.size, H, BufferedImage.TYPE_INT_RGB)
        val g = sheet.createGraphics()
        ts.forEachIndexed { i, t -> g.drawImage(render(scene, t, W, H), i * W, 0, null) }
        g.dispose()
        ImageIO.write(sheet, "png", File(out, "$id-${if (ok) "ok" else "miss"}.png"))
    }
}
