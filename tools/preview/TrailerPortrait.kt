// Store trailer (25 s, 1920x1080, 30 fps) as raw RGB frames on stdout for ffmpeg. Local tool, not in the app.
// A goal lands inside the first 3 seconds (brief). Args: <dir with raw en-GB screens> <icon.png>
import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.io.BufferedOutputStream
import java.io.File
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    val W = 1080; val H = 1920; val FPS = 30
    val shots = File(args.getOrElse(0) { "/tmp/raw/en-GB" })
    val icon = ImageIO.read(File(args.getOrElse(1) { "/tmp/icons/icon-blue.png" }))
    val display = Font.createFont(Font.TRUETYPE_FONT, File("app/src/main/res/font/display_black.otf"))
    val body = Font.createFont(Font.TRUETYPE_FONT, File("app/src/main/res/font/body_semibold.otf"))
    val out = BufferedOutputStream(System.out, 1 shl 22)
    val img = BufferedImage(W, H, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
    val bytes = ByteArray(W * H * 3)
    var frames = 0
    fun emit() {
        val px = (img.raster.dataBuffer as DataBufferInt).data
        var j = 0
        for (p in px) { bytes[j++] = (p shr 16).toByte(); bytes[j++] = (p shr 8).toByte(); bytes[j++] = p.toByte() }
        out.write(bytes); frames++
    }
    val NIGHT = Color(0x0B, 0x14, 0x10); val AMBER = Color(0xF2, 0xD4, 0x3B)
    fun bg() { g.color = NIGHT; g.fillRect(0, 0, W, H) }
    fun text(s: String, x: Double, y: Double, size: Float, c: Color, font: Font = display, alpha: Double = 1.0, center: Boolean = false) {
        g.font = font.deriveFont(size); g.color = Color(c.red, c.green, c.blue, (alpha.coerceIn(0.0, 1.0) * 255).toInt())
        val w = g.fontMetrics.stringWidth(s)
        g.drawString(s, (if (center) x - w / 2 else x).toFloat(), y.toFloat())
    }
    /** Caption block on the left: big line + small line, fading in. */
    fun caption(big: String, small: String, i: Int) {
        val a = 0.55 + 0.45 * (i / 6.0).coerceAtMost(1.0)   // never a blank band at a cut
        val lines = big.split("\n")
        val bandH = 230.0 + lines.size * 96
        g.color = Color(13, 92, 232, (a * 240).toInt()); g.fill(Polygon(intArrayOf(0, W, W, 0), intArrayOf(0, 0, (bandH - 60).toInt(), bandH.toInt()), 4))
        lines.forEachIndexed { k, l -> text(l, W / 2.0, 150.0 + k * 96, 88f, Color.WHITE, alpha = a, center = true) }
        text(small, W / 2.0, 150.0 + lines.size * 96 + 6, 44f, AMBER, body, a, center = true)
    }
    val colors = SceneColors.forMatch(0xFF1E4FD8.toInt(), 0xFFC62828.toInt(), 77, heroSkin = 3, heroHair = 0)
    val sceneH = H; val sceneW = W; val sx = 0; val sy = 0
    fun sceneFrame(r: SceneRenderer, t: Double, zoom: Double, replay: Boolean) {
        r.draw(J2D(g, sceneW.toDouble(), sceneH.toDouble()), t, zoom, 0.0, replay)
    }
    fun finger(x: Double, y: Double, press: Double) {
        val r = 54.0
        g.color = Color(255, 255, 255, (90 + 80 * press).toInt()); g.fill(Ellipse2D.Double(x - r, y - r, r * 2, r * 2))
        g.color = Color(255, 255, 255, 230); g.stroke = BasicStroke(6f); g.draw(Ellipse2D.Double(x - r, y - r, r * 2, r * 2))
        if (press > 0) { val rr = r * (1.3 + 0.5 * press); g.color = Color(255, 213, 74, (200 * (1 - press * 0.6)).toInt()); g.stroke = BasicStroke(8f); g.draw(Ellipse2D.Double(x - rr, y - rr, rr * 2, rr * 2)) }
    }
    fun moment(id: String, opt: Int, ok: Boolean, input: ShotInput, seed: Long, seconds: Double, startBefore: Double, big: String, small: String, slow: Boolean = false, score: String? = null, showFinger: Boolean = false) {
        val kind = MomentScene.kindOf(id)
        val assist = id == "two_v_one" && opt == 1 || id == "through_ball"
        val scene = MomentScene(id, kind, opt, assist, id == "last_ditch", ok, input, seed)
        val r = SceneRenderer(scene, colors, labels.withScorer("Sam Okafor · ${(seed * 7 + 11) % 80 + 9}'")).apply { bannerAt = 0.42 }   // under the caption band
        val n = (seconds * FPS).toInt()
        val from = (scene.tStrike - startBefore).coerceAtLeast(0.0)
        val to = if (slow) minOf(1.0, scene.tArrive + 0.14) else 1.0
        for (i in 0 until n) {
            val u = i / (n - 1.0)
            val t = from + (to - from) * u
            bg()
            sceneFrame(r, t, 1.0 + 0.14 * easeInOut(seg(t, scene.tStrike - 0.05, scene.tArrive)), slow)
            if (showFinger && t < scene.tStrike) {
                val u0 = seg(t, from, scene.tStrike)
                val cam = Camera.forBallDistance(scene.ballStart.y, W.toDouble() / H, ballX = scene.ballStart.x)
                val (tx, ty, _) = cam.project(V3(input.targetX * GOAL_HALF, 0.0, input.targetY * GOAL_H))
                val k = easeInOut((u0 / 0.55).coerceAtMost(1.0))
                finger(W * 0.5 + (tx * W - W * 0.5) * k, H * 0.8 + (ty * H - H * 0.8) * k, ((u0 - 0.55) / 0.45).coerceIn(0.0, 1.0))
            }
            caption(big, small, i)
            score?.let { text(it, W / 2.0, H - 120.0, 44f, Color(255, 255, 255, 220), body, center = true) }
            emit()
        }
    }
    fun phone(file: String, seconds: Double, big: String, small: String) {
        val f = (if (file.contains('*')) shots.listFiles()?.filter { it.name.matches(Regex(file.replace("*", ".*"))) }?.minByOrNull { it.name } else File(shots, file))
        if (f == null || !f.exists()) return
        val full = ImageIO.read(f)
        val cut = (full.height * 0.042).toInt()           // no status bar in the trailer
        val shot = full.getSubimage(0, cut, full.width, full.height - cut)
        val pw = W - 120; val ph = shot.height * pw / shot.width; val px = 60; val py = 420
        val n = (seconds * FPS).toInt()
        for (i in 0 until n) {
            bg()
            val lift = (1 - easeInOut((i / 10.0).coerceAtMost(1.0))) * 60
            g.color = Color(18, 18, 22); g.fill(RoundRectangle2D.Double(px - 14.0, py - 14.0 + lift, pw + 28.0, ph + 28.0, 70.0, 70.0))
            g.clip = RoundRectangle2D.Double(px.toDouble(), py + lift, pw.toDouble(), ph.toDouble(), 56.0, 56.0)
            g.drawImage(shot, px, (py + lift).toInt(), pw, ph, null); g.clip = null
            caption(big, small, i)
            emit()
        }
    }
    // 0–3 s: the goal first
    moment("one_on_one", 1, true, ShotInput(0.72, 0.15, 0.62, 0.1), 11L, 2.4, 0.08, "Your shot.\nYour goal.", "12 kinds of match moment")
    // then how it plays: your finger sets the aim
    moment("free_kick", 0, true, ShotInput(0.7, 0.8, 0.66, 0.65), 7L, 2.8, 0.55, "Drag to aim.\nBend it in.", "You take every shot", showFinger = true)
    // the career straight away: a contract, then the cabinet
    phone("m1-*.png", 1.3, "True odds,\nfrom your skills", "Aim well and they climb")
    phone("04-offer.png", 1.3, "Sign your\nnext contract", "Wage, length, role, bonus")
    phone("06-trophies.png", 1.2, "Fill the\ntrophy cabinet", "Leagues, cups, awards")
    moment("corner_header", 0, true, ShotInput(-0.6, 0.5, 0.6, 0.0), 21L, 1.6, 0.16, "Rise for\nthe header", "12 kinds of moment")
    moment("two_v_one", 1, true, ShotInput(0.0, 0.3, 0.5, 0.0), 31L, 1.4, 0.14, "Pick\nthe pass", "Assists count")
    moment("last_ditch", 0, true, ShotInput.NONE, 41L, 1.6, 0.12, "Stop their\nstriker", "Last-ditch tackles")
    moment("volley", 0, true, ShotInput(-0.7, 0.3, 0.6, 0.0), 51L, 1.4, 0.25, "Hit it\nfirst time", "Volleys")
    moment("long_shot", 0, true, ShotInput(0.8, 0.85, 0.75, 0.0), 61L, 2.8, 0.12, "Every goal\nin slow motion", "Share it as a clip", slow = true)
    phone("05-national.png", 1.2, "Play for\nyour country", "Groups, knockouts, penalties")
    phone("11-relationships.png", 1.1, "Win over\nthe dressing room", "Coach, teammates, fans")
    phone("07-life.png", 1.2, "Live the life", "Homes, cars, businesses")
    phone("09-league.png", 1.1, "12 countries,\n288 clubs", "Three divisions each")
    // end card to 25 s
    val left = 25 * FPS - frames
    for (i in 0 until left) {
        bg()
        val a = (i / 10.0).coerceAtMost(1.0)
        val s = 360
        val ix = W / 2 - s / 2; val iy = 520
        val comp = g.composite
        g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a.toFloat())
        g.clip = RoundRectangle2D.Double(ix.toDouble(), iy.toDouble(), s.toDouble(), s.toDouble(), 66.0, 66.0)
        g.drawImage(icon, ix, iy, s, s, null); g.clip = null
        g.composite = comp
        text(System.getenv("TRAILER_TITLE") ?: "Football Career:", W / 2.0, 1030.0, 84f, Color.WHITE, alpha = a, center = true)
        text("Pitchbound", W / 2.0, 1130.0, 96f, Color.WHITE, alpha = a, center = true)
        text("Full career free. Plays offline.", W / 2.0, 1240.0, 46f, AMBER, body, a, center = true)
        // three reasons, under the name
        listOf("Start at 17. Retire a legend.", "12 countries, 288 clubs", "No energy, no timers").forEachIndexed { k, l ->
            val ak = ((i - 8 - k * 6) / 8.0).coerceIn(0.0, 1.0) * a
            text(l, W / 2.0, 1420.0 + k * 92, 50f, Color.WHITE, body, ak, center = true)
        }
        emit()
    }
    out.flush()
    System.err.println("frames=$frames seconds=${frames / FPS.toDouble()}")
}
