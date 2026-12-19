// Store icon options (local tool): a player striking a ball on one strong colour, no text.
import online.vibeskill.pitchbound.core.scene.*
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun icon(bg: Color, kit: Color, shorts: Color, out: File, size: Int = 512) {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
    // background: one strong colour with a soft radial light
    g.color = bg; g.fillRect(0, 0, size, size)
    val light = RadialGradientPaint(Point2D.Float(size * 0.42f, size * 0.38f), size * 0.7f, floatArrayOf(0f, 1f),
        arrayOf(Color(255, 255, 255, 60), Color(255, 255, 255, 0)))
    g.paint = light; g.fillRect(0, 0, size, size)
    val pose = Poses.of(Actor("hero", Team.US, V3(0.0, 0.0), Anim.STRIKE, 0.66))
    val s = size * 0.36            // metres -> pixels
    val ox = size * 0.43; val oy = size * 0.86
    fun pt(j: Pair<Double, Double>) = Point2D.Double(ox + j.first * s, oy - j.second * s)
    fun limb(a: Point2D, b: Point2D, w: Double, c: Color) { g.color = c; g.stroke = BasicStroke(w.toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Double(a, b)) }
    val dark = Color(0, 0, 0, 70)
    // shadow
    g.color = Color(0, 0, 0, 50); g.fill(Ellipse2D.Double(ox - s * 0.5, oy - s * 0.05, s * 1.1, s * 0.12))
    val skin = Color(0xC6, 0x86, 0x42); val boot = Color(0x14, 0x14, 0x14)
    val lw = s * 0.15
    fun leg(k: Pair<Double, Double>, f: Pair<Double, Double>) {
        val h = pt(pose.hip); val kn = pt(k); val ft = pt(f)
        limb(h, kn, lw * 1.2, shorts); limb(kn, ft, lw, kit)
        g.color = boot; g.fill(Ellipse2D.Double(ft.x - lw * 0.8, ft.y - lw * 0.45, lw * 1.6, lw * 0.9))
    }
    fun arm(e: Pair<Double, Double>, hand: Pair<Double, Double>) {
        val sh = pt(pose.neck.first to pose.neck.second - 0.08); val el = pt(e); val hd = pt(hand)
        limb(sh, el, lw, kit); limb(el, hd, lw * 0.82, skin)
    }
    leg(pose.kneeL, pose.footL); arm(pose.elbowL, pose.handL)
    val n = pt(pose.neck); val hp = pt(pose.hip); val tw = s * 0.23
    val torso = Path2D.Double(); torso.moveTo(n.x - tw, n.y); torso.lineTo(n.x + tw, n.y); torso.lineTo(hp.x + tw * 0.8, hp.y); torso.lineTo(hp.x - tw * 0.8, hp.y); torso.closePath()
    g.color = kit; g.fill(torso)
    g.color = Color(255, 255, 255, 40); g.fill(Rectangle2D.Double(n.x - tw * 0.2, n.y, tw * 0.25, hp.y - n.y))
    leg(pose.kneeR, pose.footR); arm(pose.elbowR, pose.handR)
    val hd = pt(pose.head); val hr = s * 0.13
    g.color = skin; g.fill(Ellipse2D.Double(hd.x - hr, hd.y - hr * 1.1, hr * 2, hr * 2.2))
    g.color = Color(0x1E, 0x1A, 0x16); g.fill(Ellipse2D.Double(hd.x - hr * 1.02, hd.y - hr * 1.15, hr * 2.04, hr * 1.3))
    // ball leaving the foot with a streak
    val foot = pt(pose.footR)
    val bx = foot.x + s * 0.42; val by = foot.y - s * 0.32; val br = s * 0.17
    for (i in 1..5) { g.color = Color(255, 255, 255, 90 - i * 15); g.fill(Ellipse2D.Double(bx - br - i * br * 0.55, by - br + i * br * 0.18, br * 2, br * 2)) }
    g.color = Color.WHITE; g.fill(Ellipse2D.Double(bx - br, by - br, br * 2, br * 2))
    g.color = Color(0x22, 0x22, 0x22)
    val pent = Path2D.Double(); for (k in 0 until 5) { val a = -Math.PI / 2 + k * 2 * Math.PI / 5; val px = bx + Math.cos(a) * br * 0.38; val py = by + Math.sin(a) * br * 0.38; if (k == 0) pent.moveTo(px, py) else pent.lineTo(px, py) }; pent.closePath(); g.fill(pent)
    for (k in 0 until 5) { val a = -Math.PI / 2 + k * 2 * Math.PI / 5 + Math.PI / 5; g.fill(Ellipse2D.Double(bx + Math.cos(a) * br * 0.82 - br * 0.16, by + Math.sin(a) * br * 0.82 - br * 0.16, br * 0.32, br * 0.32)) }
    g.dispose()
    ImageIO.write(img, "png", out)
}

fun main(args: Array<String>) {
    val dir = File(args.getOrElse(0) { "/tmp/icons" }); dir.mkdirs()
    icon(Color(0x0D, 0x5C, 0xE8), Color(0xF2, 0xD4, 0x3B), Color(0x10, 0x10, 0x10), File(dir, "icon-blue.png"))
    icon(Color(0xF2, 0xB7, 0x05), Color(0x12, 0x3C, 0xB8), Color(0xF5, 0xF5, 0xF5), File(dir, "icon-amber.png"))
    icon(Color(0x0E, 0x9F, 0x4E), Color(0xF5, 0xF5, 0xF5), Color(0x12, 0x1A, 0x40), File(dir, "icon-green.png"))
    icon(Color(0xD3, 0x2F, 0x2F), Color(0xF5, 0xF5, 0xF5), Color(0x11, 0x11, 0x11), File(dir, "icon-red.png"))
}
