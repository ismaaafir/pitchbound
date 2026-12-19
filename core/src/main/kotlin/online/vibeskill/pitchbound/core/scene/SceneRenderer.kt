package online.vibeskill.pitchbound.core.scene

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The few drawing calls the scene needs. Implemented over Compose (app), android.graphics (clip export) and Java2D (previews). */
interface Canvas2D {
    val width: Double
    val height: Double
    fun fillPoly(xs: DoubleArray, ys: DoubleArray, n: Int, argb: Int)
    fun fillEllipse(cx: Double, cy: Double, rx: Double, ry: Double, argb: Int)
    fun line(x1: Double, y1: Double, x2: Double, y2: Double, w: Double, argb: Int)
    fun fillRect(x: Double, y: Double, w: Double, h: Double, argb: Int)
    /** Centred text, [size] in pixels. */
    fun text(s: String, cx: Double, cy: Double, size: Double, argb: Int, bold: Boolean = true)
}

/** Colours for one moment. Kits come from the clubs' colours. */
class SceneColors(val ours: Int, val theirs: Int, val keeper: Int = 0xFFF2D43B.toInt(), val oursShorts: Int = 0xFFF5F5F5.toInt(), val theirsShorts: Int = 0xFF222222.toInt())

/** Text shown on the pitch, already translated by the app. */
class SceneLabels(val verdicts: Map<Verdict, String>, val replay: String = "REPLAY")

/**
 * Draws a [MomentScene] frame: stands, an angled pitch with stripes and markings, the goal and net, the players
 * as animated figures, the ball and its trail, the aim marker and the verdict.
 */
class SceneRenderer(private val scene: MomentScene, private val colors: SceneColors, private val labels: SceneLabels) {
    private val crowdSeed = scene.ballStart.x.toBits() xor 0x5EED

    fun draw(c: Canvas2D, t: Double, zoom: Double = 1.0, shake: Double = 0.0, replay: Boolean = false) {
        val w = c.width; val h = c.height
        val cam = Camera.forBallDistance(scene.ballStart.y, w / h, ballX = scene.ballStart.x)
        val f = scene.frame(t)
        // camera push towards the goal (2D zoom around the goal mouth) and a little shake on goals
        val (gx, gy, _) = cam.project(V3(0.0, 0.0, GOAL_H / 2))
        val zx = gx * w + shake * sin(t * 90) * 0.012 * w
        val zy = gy * h + shake * cos(t * 77) * 0.01 * h
        fun P(p: V3): Triple<Double, Double, Double> {
            val (sx, sy, sc) = cam.project(p)
            val x = zx + (sx * w - zx) * zoom; val y = zy + (sy * h - zy) * zoom
            return Triple(x, y, sc * h * zoom)
        }

        // --- stands and crowd
        c.fillRect(0.0, 0.0, w, h, 0xFF0E1A13.toInt())
        val (_, horizonY, _) = P(V3(0.0, -6.0, 0.0))
        val standTop = horizonY - h * 0.22 * zoom
        c.fillRect(0.0, standTop, w, horizonY - standTop + 2, 0xFF1B2A22.toInt())
        val rnd = java.util.Random(crowdSeed)
        val rows = 7
        for (row in 0 until rows) {
            val y = standTop + (row + 0.6) * (horizonY - standTop) / rows
            var x = -10.0
            while (x < w + 10) {
                val col = when (rnd.nextInt(5)) { 0, 1 -> colors.ours; 2 -> 0xFFDDDDDD.toInt(); 3 -> 0xFF4A5A50.toInt(); else -> colors.ours and 0x7FFFFFFF }
                val bounce = if (f.verdict == Verdict.GOAL || f.verdict == Verdict.ASSIST) abs(sin(t * 40 + x * 0.3)) * 4 * f.verdictIn else 0.0
                c.fillEllipse(x, y - bounce, 3.2 * zoom, 3.6 * zoom, col)
                x += 7.5 * zoom + rnd.nextInt(3)
            }
        }
        // ad boards (plain colours, no brands)
        c.fillRect(0.0, horizonY - 6 * zoom, w, 6 * zoom, 0xFF13241B.toInt())

        // --- pitch: stripes every 4 m, drawn as perspective quads
        val left = -26.0; val right = 26.0
        var y0 = -6.0
        var k = 0
        while (y0 < scene.ballStart.y + 9) {
            val y1 = y0 + 4.0
            val a = P(V3(left, y0)); val b = P(V3(right, y0)); val cc = P(V3(right, y1)); val d = P(V3(left, y1))
            c.fillPoly(doubleArrayOf(a.first, b.first, cc.first, d.first), doubleArrayOf(a.second, b.second, cc.second, d.second), 4,
                if (k % 2 == 0) 0xFF2E7D3F.toInt() else 0xFF2A7339.toInt())
            y0 = y1; k++
        }
        val line = 0xE6FFFFFF.toInt()
        fun ln(a: V3, b: V3, wm: Double = 0.12) { val p = P(a); val q = P(b); c.line(p.first, p.second, q.first, q.second, max(1.2, wm * (p.third + q.third) / 2), line) }
        ln(V3(left, 0.0), V3(right, 0.0))                                   // goal line
        ln(V3(-20.16, 0.0), V3(-20.16, 16.5)); ln(V3(20.16, 0.0), V3(20.16, 16.5)); ln(V3(-20.16, 16.5), V3(20.16, 16.5)) // box
        ln(V3(-9.16, 0.0), V3(-9.16, 5.5)); ln(V3(9.16, 0.0), V3(9.16, 5.5)); ln(V3(-9.16, 5.5), V3(9.16, 5.5))          // six-yard box
        val spot = P(V3(0.0, 11.0)); c.fillEllipse(spot.first, spot.second, 0.18 * spot.third, 0.09 * spot.third, line)
        var prev: Triple<Double, Double, Double>? = null
        for (i in 0..24) { // the D
            val a = PI * (0.2 + 0.6 * i / 24.0)
            val p = P(V3(9.15 * cos(a), 11.0 + 9.15 * sin(a)))
            if (p.second >= P(V3(0.0, 16.5)).second - 0.5) { prev?.let { c.line(it.first, it.second, p.first, p.second, max(1.2, 0.12 * p.third), line) } }
            prev = p
        }

        // --- shadows first, then the goal frame behind the players, then players far to near
        for (a in f.actors) { val p = P(a.pos.copy(z = 0.0)); c.fillEllipse(p.first, p.second, 0.42 * p.third, 0.12 * p.third, 0x55000000) }
        val bp = P(f.ball.copy(z = 0.0)); c.fillEllipse(bp.first, bp.second, 0.16 * bp.third, 0.05 * bp.third, 0x66000000)
        drawGoal(c, ::P, f)

        val ballDrawn = BooleanArray(1)
        for (a in f.actors) {
            if (!ballDrawn[0] && f.ball.y > a.pos.y) { drawBall(c, ::P, f); ballDrawn[0] = true }
            drawActor(c, ::P, a)
        }
        if (!ballDrawn[0]) drawBall(c, ::P, f)

        // --- aim marker (fades as the ball arrives)
        f.aim?.let { aim ->
            val fade = 1.0 - seg(t, scene.tArrive - 0.05, scene.tArrive + 0.1)
            if (fade > 0) {
                val p = P(aim); val r = 0.35 * p.third
                val col = ((fade * 200).toInt() shl 24) or 0xF2D43B
                c.line(p.first - r, p.second, p.first + r, p.second, 2.5, col); c.line(p.first, p.second - r, p.first, p.second + r, 2.5, col)
                ring(c, p.first, p.second, r * 0.7, 2.5, col)
            }
        }

        // --- verdict
        if (f.verdict != Verdict.NONE) {
            val text = labels.verdicts[f.verdict] ?: f.verdict.name
            val good = f.verdict == Verdict.GOAL || f.verdict == Verdict.ASSIST || f.verdict == Verdict.TACKLE_WON
            val s = easeOut(f.verdictIn)
            val size = min(h * 0.11, w * 0.92 / (text.length * 0.66)) * (0.6 + 0.4 * s)
            val bandH = size * 1.5
            val cy = h * 0.6
            c.fillRect(0.0, cy - bandH / 2, w * s, bandH, if (good) 0xD9F2D43B.toInt() else 0xD9B3261E.toInt())
            c.text(text, w / 2, cy, size, if (good) 0xFF10200F.toInt() else 0xFFFFFFFF.toInt())
        }
        if (replay) {
            c.fillRect(w * 0.04, h * 0.04, w * 0.27, h * 0.06, 0xCCB3261E.toInt())
            c.text("● " + labels.replay, w * 0.175, h * 0.07, h * 0.035, 0xFFFFFFFF.toInt())
        }
    }

    private fun ring(c: Canvas2D, x: Double, y: Double, r: Double, w: Double, col: Int) {
        var px = x + r; var py = y
        for (i in 1..20) { val a = 2 * PI * i / 20; val nx = x + r * cos(a); val ny = y + r * sin(a); c.line(px, py, nx, ny, w, col); px = nx; py = ny }
    }

    private fun drawGoal(c: Canvas2D, P: (V3) -> Triple<Double, Double, Double>, f: Frame) {
        val depth = 1.6
        val netCol = 0x99FFFFFF.toInt()
        fun bulge(p: V3): V3 {
            val at = f.netAt ?: return p
            val d = (p - at.copy(y = p.y)).len()
            val push = f.net * 0.9 * max(0.0, 1 - d / 1.8)
            return p.copy(y = p.y - push)
        }
        // net: back panel, roof and sides as a mesh
        val nx = 14; val nz = 6
        for (i in 0..nx) { val x = -GOAL_HALF + 2 * GOAL_HALF * i / nx; val a = P(bulge(V3(x, -depth, 0.0))); val b = P(bulge(V3(x, -depth, GOAL_H * 0.9))); c.line(a.first, a.second, b.first, b.second, 1.0, netCol) }
        for (j in 0..nz) { val z = GOAL_H * 0.9 * j / nz; var prev: Triple<Double, Double, Double>? = null
            for (i in 0..nx) { val x = -GOAL_HALF + 2 * GOAL_HALF * i / nx; val p = P(bulge(V3(x, -depth, z))); prev?.let { c.line(it.first, it.second, p.first, p.second, 1.0, netCol) }; prev = p } }
        for (i in 0..nx) { val x = -GOAL_HALF + 2 * GOAL_HALF * i / nx; val a = P(V3(x, 0.0, GOAL_H)); val b = P(bulge(V3(x, -depth, GOAL_H * 0.9))); c.line(a.first, a.second, b.first, b.second, 1.0, netCol) }
        for (sx in listOf(-GOAL_HALF, GOAL_HALF)) for (j in 0..nz) { val z = GOAL_H * j / nz; val a = P(V3(sx, 0.0, z)); val b = P(bulge(V3(sx, -depth, z * 0.9))); c.line(a.first, a.second, b.first, b.second, 1.0, netCol) }
        // posts and bar
        val post = 0xFFF8F8F8.toInt()
        val lb = P(V3(-GOAL_HALF, 0.0, 0.0)); val lt = P(V3(-GOAL_HALF, 0.0, GOAL_H)); val rb = P(V3(GOAL_HALF, 0.0, 0.0)); val rt = P(V3(GOAL_HALF, 0.0, GOAL_H))
        val pw = max(2.5, 0.12 * lb.third)
        c.line(lb.first, lb.second, lt.first, lt.second, pw, post); c.line(rb.first, rb.second, rt.first, rt.second, pw, post); c.line(lt.first, lt.second, rt.first, rt.second, pw, post)
    }

    private fun drawBall(c: Canvas2D, P: (V3) -> Triple<Double, Double, Double>, f: Frame) {
        for ((i, p) in f.trail.withIndex()) { val q = P(p); c.fillEllipse(q.first, q.second, 0.1 * q.third, 0.1 * q.third, (((i + 1) * 25) shl 24) or 0xFFFFFF) }
        val p = P(f.ball)
        val r = max(3.0, 0.13 * p.third)
        c.fillEllipse(p.first, p.second, r, r, 0xFFFFFFFF.toInt())
        for (k in 0 until 3) { val a = f.ballSpin + k * 2.1; c.fillEllipse(p.first + cos(a) * r * 0.5, p.second + sin(a) * r * 0.5, r * 0.28, r * 0.28, 0xFF2B2B2B.toInt()) }
    }

    private fun drawActor(c: Canvas2D, P: (V3) -> Triple<Double, Double, Double>, a: Actor) {
        val base = P(a.pos)
        val s = base.third
        val pose = Poses.of(a)
        fun pt(j: Pair<Double, Double>) = (base.first + j.first * s) to (base.second - j.second * s)
        val kit = when (a.team) { Team.US -> colors.ours; Team.THEM -> colors.theirs; Team.KEEPER -> colors.keeper }
        val shorts = when (a.team) { Team.US -> colors.oursShorts; Team.THEM -> colors.theirsShorts; Team.KEEPER -> 0xFF222222.toInt() }
        val skin = when ((a.id.hashCode() and 3)) { 0 -> 0xFFE0AC85.toInt(); 1 -> 0xFF8D5524.toInt(); 2 -> 0xFFC68642.toInt(); else -> 0xFFF1C27D.toInt() }
        val hair = if (a.id.hashCode() and 4 == 0) 0xFF1E1A16.toInt() else 0xFF5A3A1E.toInt()
        val limb = 0.13 * s
        // legs: socks in kit colour, boots dark
        fun leg(knee: Pair<Double, Double>, foot: Pair<Double, Double>) {
            val h = pt(pose.hip); val k = pt(knee); val ft = pt(foot)
            c.line(h.first, h.second, k.first, k.second, limb * 1.15, shorts)
            c.line(k.first, k.second, ft.first, ft.second, limb, kit)
            c.fillEllipse(ft.first, ft.second, limb * 0.7, limb * 0.45, 0xFF111111.toInt())
        }
        // the far leg and arm first
        leg(pose.kneeL, pose.footL)
        val n = pt(pose.neck); val hp = pt(pose.hip)
        fun arm(e: Pair<Double, Double>, hand: Pair<Double, Double>, sleeve: Int) {
            val sh = pt(pose.neck.first to pose.neck.second - 0.08); val el = pt(e); val hd = pt(hand)
            c.line(sh.first, sh.second, el.first, el.second, limb * 0.95, sleeve)
            c.line(el.first, el.second, hd.first, hd.second, limb * 0.8, if (a.team == Team.KEEPER) 0xFF2F8F4F.toInt() else skin)
        }
        arm(pose.elbowL, pose.handL, kit)
        // torso
        val tw = 0.21 * s
        c.fillPoly(doubleArrayOf(n.first - tw, n.first + tw, hp.first + tw * 0.8, hp.first - tw * 0.8), doubleArrayOf(n.second, n.second, hp.second, hp.second), 4, kit)
        if (a.hero) { // number on the back
            c.text("10", (n.first + hp.first) / 2, (n.second + hp.second) / 2, 0.22 * s, 0xEEFFFFFF.toInt())
        }
        leg(pose.kneeR, pose.footR)
        arm(pose.elbowR, pose.handR, kit)
        // head
        val hd = pt(pose.head); val hr = 0.12 * s
        c.fillEllipse(hd.first, hd.second, hr, hr * 1.1, skin)
        c.fillEllipse(hd.first, hd.second - hr * 0.45, hr * 1.02, hr * 0.62, hair)
        if (a.hero) { // a small marker over the player so he is easy to find
            val my = hd.second - hr * 3.2
            c.fillPoly(doubleArrayOf(hd.first - hr * 0.7, hd.first + hr * 0.7, hd.first), doubleArrayOf(my, my, my + hr * 0.9), 3, 0xFFF2D43B.toInt())
        }
    }
}
