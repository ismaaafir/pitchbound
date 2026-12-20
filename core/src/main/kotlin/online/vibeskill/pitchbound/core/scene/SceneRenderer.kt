package online.vibeskill.pitchbound.core.scene

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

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
    /**
     * Draws an illustrated pose of the hero standing on (cx, bottom), [height] pixels tall, repainted in the given
     * kit, skin and hair. Returns false when this canvas has no pictures; the figure is then drawn in code.
     */
    fun sprite(key: String, cx: Double, bottom: Double, height: Double, flip: Boolean, kit: Int, skin: Int, hair: Int): Boolean = false
    /** Draws a painted background picture into the rectangle; false when this canvas has none. */
    fun backdrop(key: String, x: Double, y: Double, w: Double, h: Double): Boolean = false
}

/**
 * Colours for one moment. Kits come from the clubs' colours; [forMatch] makes sure kits stand out from the
 * grass and from each other. Patterns: 0 plain, 1 vertical stripes, 2 hoops, 3 sash.
 */
class SceneColors(
    val ours: Int, val theirs: Int, val keeper: Int = 0xFFF2D43B.toInt(),
    val oursShorts: Int = 0xFFF5F5F5.toInt(), val theirsShorts: Int = 0xFF222222.toInt(),
    val oursTrim: Int = 0xFFFFFFFF.toInt(), val theirsTrim: Int = 0xFFFFFFFF.toInt(),
    val oursPattern: Int = 0, val theirsPattern: Int = 0,
    /** The player's own look: skin 0..5, hair style 0..5 (-1 = from the seed), and his boots. */
    val heroSkin: Int = -1, val heroHair: Int = -1, val heroBoots: Int = 0xFF111111.toInt(),
) {
    /** Whose stadium it is: the home side fills the stands, the away fans are the few in the other colour. */
    var homeCrowd: Boolean = true
    /** The ground: 1 = big bowl (top division), 2 = two stands at dusk, 3 = one small stand in daylight. */
    var stadium: Int = 1
    /** Printed on the hero's back over the number; empty = number only. */
    var heroName: String = ""
    var heroCaptain: Boolean = false
    val crowdMain: Int get() = if (homeCrowd) ours else theirs
    val crowdTrim: Int get() = if (homeCrowd) oursTrim else theirsTrim
    val crowdAway: Int get() = if (homeCrowd) theirs else ours

    companion object {
        private const val GRASS = 0xFF2E7D3F.toInt()
        private fun ch(c: Int, sh: Int) = (c shr sh) and 0xFF
        fun dist(a: Int, b: Int) = abs(ch(a, 16) - ch(b, 16)) + abs(ch(a, 8) - ch(b, 8)) + abs(ch(a, 0) - ch(b, 0))
        fun luma(c: Int) = (ch(c, 16) * 299 + ch(c, 8) * 587 + ch(c, 0) * 114) / 1000
        private fun shorts(kit: Int) = if (luma(kit) > 150) 0xFF1D2733.toInt() else 0xFFF5F5F5.toInt()
        private fun trim(kit: Int) = if (luma(kit) > 170) 0xFF1D2733.toInt() else 0xFFFFFFFF.toInt()

        /** Kits that read on the pitch: no green-on-grass, no look-alike teams, a keeper unlike both. */
        fun forMatch(oursIn: Int, theirsIn: Int, patternSeed: Int = 0, heroSkin: Int = -1, heroHair: Int = -1, heroBoots: Int = 0xFF111111.toInt()): SceneColors {
            var ours = oursIn; var theirs = theirsIn
            if (dist(ours, GRASS) < 150) ours = 0xFFF2F2F2.toInt()
            if (dist(theirs, GRASS) < 150) theirs = 0xFF1D2733.toInt()
            if (dist(ours, theirs) < 160) theirs = if (luma(ours) > 140) 0xFF1D2733.toInt() else 0xFFF2F2F2.toInt()
            val keeper = listOf(0xFFF2D43B.toInt(), 0xFFFF7A1A.toInt(), 0xFF8E44AD.toInt(), 0xFF00B3B3.toInt())
                .maxByOrNull { minOf(dist(it, ours), dist(it, theirs), dist(it, GRASS)) }!!
            val pa = (patternSeed ushr 3) % 5; val pb = (patternSeed ushr 9) % 5
            return SceneColors(ours, theirs, keeper, shorts(ours), shorts(theirs), trim(ours), trim(theirs),
                if (pa < 3) pa else 0, if (pb < 3) pb else 0, heroSkin, heroHair, heroBoots)
        }
    }
}

/** Text shown on the pitch, already translated by the app. */
class SceneLabels(val verdicts: Map<Verdict, String>, val replay: String = "REPLAY", val scorer: String = "", val causes: Map<String, String> = emptyMap()) {
    fun withScorer(line: String) = SceneLabels(verdicts, replay, line, causes)
}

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
        // --- the stadium: three tiers of fans under a roof with floodlights, darker the higher they sit;
        // ad boards with invented sponsors at pitch level. Sizes follow the canvas, not the camera.
        val px = w / 400.0
        val cheering = f.verdict == Verdict.GOAL || f.verdict == Verdict.ASSIST
        val gloom = f.verdict == Verdict.THEY_SCORE
        c.fillRect(0.0, 0.0, w, horizonY + 2, 0xFF0C1510.toInt())
        // an illustrated ground behind the pitch when the canvas has pictures; the drawn crowd otherwise
        val bh = max(w * 9.0 / 21.0, horizonY + 2); val bw2 = bh * 21.0 / 9.0
        val painted = c.backdrop("stand_" + when (colors.stadium) { 3 -> "small"; 2 -> "mid"; else -> "big" }, (w - bw2) / 2, horizonY + 2 - bh, bw2, bh)
        if (!painted) {
            val rnd = java.util.Random(crowdSeed)
            val tierH = 0.36 * horizonY.coerceAtLeast(h * 0.2)
            val maxTiers = when (colors.stadium) { 3 -> 1; 2 -> 2; else -> 99 }
            if (colors.stadium >= 2) { // open sky above the stands: daylight in the lower leagues, dusk in the middle
                val top = if (colors.stadium == 3) 0xFF5E9BD6.toInt() else 0xFF1F2B4A.toInt()
                val low = if (colors.stadium == 3) 0xFFB9DAF2.toInt() else 0xFF8A5A6A.toInt()
                val bands = 24
                for (i in 0 until bands) {
                    val u = i / (bands - 1.0)
                    c.fillRect(0.0, horizonY * i / bands, w, horizonY / bands + 1, mix(top, low, u))
                }
                val standTop = horizonY - 16 * px * zoom - tierH * maxTiers
                if (colors.stadium == 3) { // trees and a few houses behind a small ground
                    val tr = java.util.Random(crowdSeed * 7)
                    var tx = -20.0
                    while (tx < w + 20) { val r0 = (14 + tr.nextInt(16)) * px; c.fillEllipse(tx, standTop + 2 * px, r0, r0 * 0.9, if (tr.nextBoolean()) 0xFF2F5D3A.toInt() else 0xFF3B6E44.toInt()); tx += r0 * 1.3 }
                    c.fillEllipse(w * 0.2, horizonY * 0.22, 34 * px, 9 * px, 0xCCFFFFFF.toInt()); c.fillEllipse(w * 0.72, horizonY * 0.14, 46 * px, 11 * px, 0xB3FFFFFF.toInt())
                }
                c.fillRect(0.0, standTop - 4 * px, w, 5 * px, 0xFF1C2620.toInt())   // the back wall of the stand
            }
            val fanR = 3.6 * px * zoom.coerceAtMost(1.3) / detail.coerceIn(0.5, 1.0)       // small heads: the crowd is a backdrop, not the subject
            var y = horizonY - 16 * px * zoom - fanR
            var row = 0
            val swayT = t * 30
            val waveAt = ((t * 1.4 + (crowdSeed and 0xFF) / 255.0) % 1.6) - 0.3
            while (y > -fanR * 2) {
                val tier = ((horizonY - y) / tierH).toInt()
                if (tier >= maxTiers) break
                if (horizonY - y > h * 0.24) break                       // the stands stop at about a quarter of the screen: roof and lights above
                if (row > 0 && ((horizonY - y) % tierH) < fanR * 2.6 && tier >= 1) {
                    // concrete band between tiers
                    c.fillRect(0.0, y - fanR * 0.4, w, fanR * 1.6, 0xFF1C2620.toInt()); y -= fanR * 2.0; row++; continue
                }
                val dim = (0.82 - tier * 0.2 - row * 0.008).coerceAtLeast(0.3)
                var x = -fanR + (row % 2) * fanR * 1.1
                while (x < w + fanR) {
                    val pick = rnd.nextInt(10); val away = pick == 7
                    if (colors.stadium == 3 && rnd.nextInt(10) < 4) { // a small crowd: empty seats between the fans
                        c.fillRect(x - fanR * 0.7, y + fanR * 0.6, fanR * 1.4, fanR * 0.5, shade(0xFF7A8A80.toInt(), dim)); x += fanR * 2.1; continue
                    }
                    val oursFan = if (colors.homeCrowd) !away else away   // the fans in our colours
                    val shirt = shade(when (pick) { 0, 1, 2, 3 -> colors.crowdMain; 4 -> colors.crowdTrim; 5 -> shade(colors.crowdMain, 0.7); 6 -> 0xFF39443E.toInt(); 7 -> colors.crowdAway; else -> shade(colors.crowdMain, 0.85) }, dim)
                    val skin = shade(CROWD_SKIN[rnd.nextInt(4)], dim)
                    val jump = when {
                        cheering && oursFan -> abs(sin(swayT + x * 0.05 + row)) * 7 * px
                        gloom && !oursFan -> abs(sin(swayT + x * 0.05)) * 6 * px
                        else -> abs(sin(t * 6 + x * 0.3 + row)) * 0.8 * px      // a crowd is never perfectly still
                    } * (if (cheering || gloom) f.verdictIn else 1.0)
                    // a Mexican wave rolls along the stands while the play builds
                    val inWave = !cheering && !gloom && abs(x / w - waveAt) < 0.05
                    val fy = y - jump - (if (inWave) fanR * 1.1 * (1 - abs(x / w - waveAt) / 0.05) else 0.0)
                    c.fillEllipse(x, fy + fanR * 1.05, fanR * 1.05, fanR * 0.95, shirt)
                    c.fillEllipse(x, fy - fanR * 0.2, fanR * 0.62, fanR * 0.7, skin)
                    val roll = rnd.nextInt(9)
                    if ((cheering && oursFan && roll < 3) || inWave) { // arms up
                        c.line(x - fanR * 0.7, fy + fanR * 0.5, x - fanR * 1.0, fy - fanR * 1.2, fanR * 0.35, skin)
                        c.line(x + fanR * 0.7, fy + fanR * 0.5, x + fanR * 1.0, fy - fanR * 1.2, fanR * 0.35, skin)
                    } else if (cheering && oursFan && roll == 3) { // scarf held high over the head
                        c.line(x - fanR * 0.6, fy + fanR * 0.5, x - fanR * 1.1, fy - fanR * 1.1, fanR * 0.32, skin)
                        c.line(x + fanR * 0.6, fy + fanR * 0.5, x + fanR * 1.1, fy - fanR * 1.1, fanR * 0.32, skin)
                        c.fillRect(x - fanR * 1.5, fy - fanR * 1.45, fanR * 3.0, fanR * 0.45, shade(colors.crowdTrim, dim))
                    } else if (roll == 4) c.fillRect(x - fanR * 0.9, fy + fanR * 0.6, fanR * 1.8, fanR * 0.35, shade(colors.crowdTrim, dim)) // scarf
                    x += fanR * 2.1 + rnd.nextInt(3) * px
                }
                y -= fanR * 2.05; row++
            }
            // roof edge and floodlight glow at the very top (the big grounds only)
            if (colors.stadium == 1) c.fillRect(0.0, 0.0, w, 10 * px, 0xFF050807.toInt())
            if (colors.stadium <= 2) for (k in 0..3) {
                val lx = w * (0.12 + k * 0.25)
                for (g in 4 downTo 1) c.fillEllipse(lx, 6 * px, g * 16 * px, g * 9 * px, ((14 + (4 - g) * 10) shl 24) or 0xFFF6D8)
                c.fillEllipse(lx, 6 * px, 7 * px, 4 * px, 0xFFFFFDF0.toInt())
            }
        }
        // camera flashes after a goal
        if (cheering) {
            val fr = java.util.Random((t * 30).toLong() xor crowdSeed.toLong())
            repeat(14) { c.fillEllipse(fr.nextDouble() * w, fr.nextDouble() * horizonY, 3 * px, 3 * px, 0xEEFFFFFF.toInt()) }
        }
        // ad boards: invented sponsors on alternating panels
        val boardTop = horizonY - 15 * px * zoom
        c.fillRect(0.0, boardTop, w, 15 * px * zoom, 0xFF0F1A14.toInt())
        val panels = listOf("VOLTA COLA" to 0xFF1E4FD8.toInt(), "KESTREL AIR" to 0xFFC62828.toInt(), "HALDEN BANK" to 0xFF00897B.toInt(), "PITCHBOUND" to 0xFF1D2733.toInt(), "BRISKA" to 0xFFF2A900.toInt())
        val pw = w / 2.6
        var bx = -((t * 0.0) % 1.0) * pw - (crowdSeed and 0xFF) / 255.0 * pw
        var bi = (crowdSeed and 7).toInt()
        while (bx < w) {
            val (txt, col) = panels[bi % panels.size]
            c.fillRect(bx + px, boardTop + px, pw - 2 * px, 13 * px * zoom, col)
            c.text(txt, bx + pw / 2, boardTop + 7.5 * px * zoom, 8.5 * px * zoom, 0xF2FFFFFF.toInt())
            bx += pw; bi++
        }

        // --- pitch: stripes every 4 m, drawn as perspective quads
        val left = -26.0; val right = 26.0
        var y0 = -6.0
        var k = 0
        while (y0 < scene.ballStart.y + 40) {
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
        val spot = P(V3(0.0, 11.0)); c.fillEllipse(spot.first, spot.second, 0.08 * spot.third, 0.03 * spot.third, 0x99FFFFFF.toInt())
        var prev: Triple<Double, Double, Double>? = null
        for (i in 0..24) { // the D
            val a = PI * (0.2 + 0.6 * i / 24.0)
            val p = P(V3(9.15 * cos(a), 11.0 + 9.15 * sin(a)))
            if (p.second >= P(V3(0.0, 16.5)).second - 0.5) { prev?.let { c.line(it.first, it.second, p.first, p.second, max(1.2, 0.12 * p.third), line) } }
            prev = p
        }

        // --- shadows first, then the goal frame behind the players, then players far to near
        for (a in f.actors) { val p = P(a.pos.copy(z = 0.0)); c.fillEllipse(p.first, p.second, 0.42 * p.third, 0.12 * p.third, 0x55000000) }
        val bp = P(f.ball.copy(z = 0.0)); val hk = (1.0 - f.ball.z / 4.0).coerceIn(0.35, 1.0)
        c.fillEllipse(bp.first, bp.second, 0.16 * bp.third * (1.4 - hk * 0.4), 0.05 * bp.third, (((0x66 * hk).toInt()) shl 24))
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
            if (fade > 0 && t >= scene.tStrike - 0.02) {   // only once the ball is struck: while aiming the screen's own reticle is the only one
                val p = P(aim); val r = 0.35 * p.third
                val col = ((fade * 200).toInt() shl 24) or 0xF2D43B
                c.line(p.first - r, p.second, p.first + r, p.second, 2.5, col); c.line(p.first, p.second - r, p.first, p.second + r, 2.5, col)
                ring(c, p.first, p.second, r * 0.7, 2.5, col)
            }
        }

        // --- verdict: a word that pops in above the action (never over the player), confetti and a flash on goals
        if (f.verdict != Verdict.NONE) {
            val text = labels.verdicts[f.verdict] ?: f.verdict.name
            val good = f.verdict == Verdict.GOAL || f.verdict == Verdict.ASSIST || f.verdict == Verdict.TACKLE_WON
            val big = f.verdict == Verdict.GOAL || f.verdict == Verdict.ASSIST
            val k = f.verdictIn
            if (big) {
                // white flash at the moment it hits the net
                val flash = (1 - seg(t, scene.verdictAt, scene.verdictAt + 0.06))
                if (flash > 0) c.fillRect(0.0, 0.0, w, h, ((flash * 110).toInt() shl 24) or 0xFFFFFF)
                confetti(c, t, w, h)
            }
            val pop = if (k < 0.7) easeOut(k / 0.7) * 1.18 else 1.18 - 0.18 * seg(k, 0.7, 1.0)
            val tall = h / w > 1.6
            val size = min(if (tall) h * 0.072 else h * 0.095, w * 0.86 / (text.length * 0.62)) * pop
            // full screen: pinned high, over the stand, so the scorer and his celebration are never covered
            val cy = if (tall && bannerAt != null) h * bannerAt!! else if (tall) {
                val goalTop = P(V3(0.0, 0.0, GOAL_H)).second
                min(h * 0.21, goalTop - size * 0.9).coerceAtLeast(h * 0.17)
            } else h * 0.30
            if (big || f.verdict == Verdict.TACKLE_WON) {
                // a ribbon in the club colour sweeps across, slanted, with a light edge
                val sweep = easeOut(seg(k, 0.0, 0.6))
                val bh = size * (if (big && labels.scorer.isNotEmpty()) 1.95 else 1.45); val sl = size * 1.45 * 0.35
                val cy = cy + (if (big && labels.scorer.isNotEmpty()) size * 0.22 else 0.0)
                val x1 = -w * 0.1 + (w * 1.2) * sweep
                c.fillPoly(doubleArrayOf(-w * 0.1, x1 + sl, x1 - sl, -w * 0.1), doubleArrayOf(cy - bh / 2 - sl * 0.3, cy - bh / 2 - sl * 0.3, cy + bh / 2 + sl * 0.3, cy + bh / 2 + sl * 0.3), 4, 0x66000000)
                val ribbon = if (SceneColors.luma(colors.ours) > 150) (if (SceneColors.luma(colors.oursTrim) < 120 && SceneColors.luma(colors.oursTrim) > 30) colors.oursTrim else 0xFF1E4FD8.toInt()) else colors.ours  // light kits: a strong blue, never a grey slab
                c.fillPoly(doubleArrayOf(-w * 0.1, x1, x1 - sl * 2, -w * 0.1), doubleArrayOf(cy - bh / 2, cy - bh / 2, cy + bh / 2, cy + bh / 2), 4, (ribbon and 0x00FFFFFF) or 0xEE000000.toInt())
                c.fillPoly(doubleArrayOf(-w * 0.1, x1, x1 - sl * 0.15, -w * 0.1), doubleArrayOf(cy - bh / 2, cy - bh / 2, cy - bh / 2 + bh * 0.07, cy - bh / 2 + bh * 0.07), 4, 0x55FFFFFF)
            }
            val fill = if (good) 0xFFFFD54A.toInt() else 0xFFFFFFFF.toInt()
            val edge = if (good) 0xFF12210F.toInt() else 0xFFB3261E.toInt()
            val o = max(2.0, size * 0.06)
            for ((dx, dy) in listOf(-o to 0.0, o to 0.0, 0.0 to -o, 0.0 to o, -o to -o, o to o, -o to o, o to -o)) c.text(text, w / 2 + dx, cy + dy, size, edge)
            c.text(text, w / 2, cy + o * 0.9, size, 0x66000000)
            c.text(text, w / 2, cy, size, fill)
            // a miss says why, under the word
            if (!good && f.verdict != Verdict.THEY_SCORE) scene.missCause()?.let { (key, m) ->
                labels.causes[key]?.let { line ->
                    val ck = seg(k, 0.4, 1.0)
                    if (ck > 0) {
                        val txt = line.replace("{0}", "%.1f".format(m))
                        val ts = size * 0.34
                        val tw = txt.length * ts * 0.58 + ts * 1.2
                        c.fillRect(w / 2 - tw / 2, cy + size * 0.62, tw, ts * 1.5, (((ck * 200).toInt()) shl 24) or 0x0B140F)
                        c.text(txt, w / 2, cy + size * 0.62 + ts * 0.75, ts, (((ck * 255).toInt().coerceAtMost(255)) shl 24) or 0xFFFFFF)
                    }
                }
            }
            // the scorer's line inside the ribbon, under the word (nothing hangs over the players)
            if (big && labels.scorer.isNotEmpty()) {
                val ck = seg(k, 0.5, 1.0)
                if (ck > 0.1) c.text(labels.scorer, w / 2, cy + size * 0.78, size * 0.3, (((ck * 255).toInt().coerceAtMost(255)) shl 24) or 0xFFFFFF)
            }
        }
        // soft vignette towards the edges of the screen
        for (k in 0 until 24) {                                   // many faint steps: a smooth falloff, no visible bands
            val a = 3 shl 24; val x = w * 0.006 * k
            c.fillRect(0.0, 0.0, w * 0.15 - x, h, a); c.fillRect(w - (w * 0.15 - x), 0.0, w * 0.15 - x, h, a)
        }
        if (replay) {
            val ry = if (h / w > 1.6) h * 0.135 else h * 0.04          // full screen: below the score band
            c.fillRect(w * 0.04, ry, w * 0.27, h * 0.045, 0xCCB3261E.toInt())
            c.text("● " + labels.replay, w * 0.175, ry + h * 0.0225, h * 0.028, 0xFFFFFFFF.toInt())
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
            val push = f.net * 1.5 * max(0.0, 1 - d / 2.4)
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
        val ink = 0xFF0B1A12.toInt()
        if (r > 5) c.fillEllipse(p.first, p.second, r + max(1.0, r * 0.12), r + max(1.0, r * 0.12), ink)
        c.fillEllipse(p.first, p.second, r, r, 0xFFFFFFFF.toInt())
        c.fillEllipse(p.first + r * 0.18, p.second + r * 0.22, r * 0.78, r * 0.74, 0xFFDCE3E0.toInt())   // shadow side
        c.fillEllipse(p.first - r * 0.08, p.second - r * 0.1, r * 0.8, r * 0.78, 0xFFFFFFFF.toInt())
        // a pentagon in the middle and patches round it, turning with the spin
        fun pent(cx: Double, cy: Double, pr: Double, rot: Double) {
            val xs = DoubleArray(5) { cx + cos(rot + it * 2 * PI / 5) * pr }; val ys = DoubleArray(5) { cy + sin(rot + it * 2 * PI / 5) * pr }
            c.fillPoly(xs, ys, 5, 0xFF1B2420.toInt())
        }
        val sp = f.ballSpin
        pent(p.first + cos(sp) * r * 0.12, p.second + sin(sp) * r * 0.12, r * 0.3, sp)
        if (r > 4) for (k in 0 until 5) { val a = sp + k * 2 * PI / 5 + 0.3; pent(p.first + cos(a) * r * 0.78, p.second + sin(a) * r * 0.78, r * 0.2, sp + k) }
        if (r > 5) c.fillEllipse(p.first - r * 0.35, p.second - r * 0.4, r * 0.18, r * 0.12, 0xCCFFFFFF.toInt())   // highlight
    }

    /** One figure at a screen spot, [px] pixels per metre (icon, store art); [head] enlarges the head for art. */
    fun drawFigure(c: Canvas2D, a: Actor, x: Double, y: Double, px: Double, head: Double = 1.0) {
        headScale = head; showMarker = false
        try { drawActor(c, { _ -> Triple(x, y, px) }, a) } finally { headScale = 1.0; showMarker = true }
    }
    /** Where the GOAL ribbon sits on a tall screen, as a fraction of the height (null: over the stand). */
    var bannerAt: Double? = null
    private var headScale = 1.0
    private var showMarker = true

    private fun drawActor(c: Canvas2D, P: (V3) -> Triple<Double, Double, Double>, a: Actor) {
        val base = P(a.pos)
        val s = base.third
        val pose = Poses.of(a)
        fun pt(j: Pair<Double, Double>) = (base.first + j.first * s) to (base.second - j.second * s)
        val kit = when (a.team) { Team.US -> colors.ours; Team.THEM -> colors.theirs; Team.KEEPER -> colors.keeper }
        val shorts = when (a.team) { Team.US -> colors.oursShorts; Team.THEM -> colors.theirsShorts; Team.KEEPER -> 0xFF222222.toInt() }
        val trim = when (a.team) { Team.US -> colors.oursTrim; Team.THEM -> colors.theirsTrim; Team.KEEPER -> 0xFF222222.toInt() }
        val pattern = when (a.team) { Team.US -> colors.oursPattern; Team.THEM -> colors.theirsPattern; Team.KEEPER -> 0 }
        val hash = a.id.hashCode() xor crowdSeed.toInt()
        val skinIdx = if (a.hero && colors.heroSkin >= 0) colors.heroSkin else (hash and 0x7fffffff) % SKINS.size
        val skin = SKINS[skinIdx % SKINS.size]
        val hairStyle = if (a.hero && colors.heroHair >= 0) colors.heroHair else ((hash ushr 4) and 0x7fffffff) % 6
        val hair = (if (a.hero && colors.heroHair >= 0) HAIRS[(skinIdx * 7 + hairStyle) % HAIRS.size] else HAIRS[((hash ushr 8) and 0x7fffffff) % HAIRS.size])
            .let { if (skinIdx >= 4 && it == 0xFFD9B26A.toInt()) 0xFF1E1A16.toInt() else it }
        val boots = if (a.hero) colors.heroBoots else 0xFF111111.toInt()
        val detail = s > 34                           // faces, outlines and patterns only when big enough to see
        val ol = if (detail) max(1.2, s * 0.022) else 0.0
        val ink = 0xFF0B140F.toInt()
        val limb = 0.13 * s
        // facing the camera: opponents, the keeper and anyone celebrating
        val facing = a.team != Team.US || a.anim == Anim.CELEBRATE

        // everyone is drawn from illustrated poses when the canvas can show pictures; the code figure is the fallback
        val key: String? = when {
            a.hero -> when (a.anim) {
                Anim.STRIKE -> if (a.phase < 0.32) "b_stance" else if (a.phase < 0.62) "b_strike" else "b_follow"
                Anim.HEADER, Anim.JUMP -> "b_header"
                Anim.TACKLE -> "b_slide"
                Anim.CELEBRATE -> when (a.style) { 1 -> "f_armswide"; 2 -> "f_kneeslide"; 3 -> "f_fistpump"; else -> "f_sky" }
                Anim.FALL -> null
                else -> if (a.style == MISS_REACTION) "f_despair" else if (facing) "f_stand" else "b_stance"
            }
            a.team == Team.KEEPER -> when (a.anim) {
                Anim.DIVE -> if (a.phase < 0.22) "k_ready" else "k_dive"
                Anim.FALL -> null
                else -> "k_ready"
            }
            // only the hero wears 10: everyone else is drawn from number-free poses
            facing -> when (a.anim) {
                Anim.IDLE -> when {
                    a.style == 1 && a.team == Team.THEM -> "f_despair2"
                    a.id.startsWith("wall") -> "f_wall"
                    a.id == "defender" || a.id == "marker" -> "f_jockey"
                    else -> "f_stand2"
                }
                // a wall is three kinds of jump: arms up, braced, turned away
                Anim.JUMP -> if (a.id.startsWith("wall") && a.id.hashCode() % 3 == 1) "f_wall" else "f_jump"
                Anim.RUN -> "f_run"; Anim.HEADER -> "f_header"; Anim.TACKLE -> "b_slide2"
                Anim.CELEBRATE -> "f_cheer2"; Anim.FALL -> "f_fall"
                else -> null
            }
            else -> when (a.anim) {
                Anim.RUN -> "b_run"; Anim.IDLE -> "b_idle2"; Anim.FALL -> "f_fall"; Anim.HEADER, Anim.JUMP -> "b_header2"; Anim.TACKLE -> "b_slide2"
                Anim.STRIKE -> if (a.phase < 0.32) "b_stance" else if (a.phase < 0.62) "b_strike" else "b_follow"
                else -> null
            }
        }
        if (key != null && s > 5) {
            val h = Sprites.HEIGHT.getValue(key) * s
            val airborne = key == "b_header" || key == "b_header2" || key == "f_jump" || key == "f_header" || (key == "f_wall" && a.anim == Anim.JUMP)
            val lift = if (airborne) (pose.hip.second - 0.95).coerceAtLeast(0.0) * s else 0.0
            val bob = if (a.anim == Anim.RUN) 0.03 * s * kotlin.math.abs(sin(a.phase * 2 * PI)) else 0.0
            var cx = if (key == "k_dive") pt(pose.hip).first else base.first + pose.hip.first * s * 0.4
            val bottom = if (key == "k_dive") pt(pose.hip).second + h * 0.55 else base.second - lift - bob
            // framing: the hero and the keeper are always wholly in the picture; anyone else is mostly in or out
            val half = h * (Sprites.ASPECT[key] ?: 0.5) / 2; val margin = c.width * 0.02
            if (a.hero || a.team == Team.KEEPER) cx = cx.coerceIn(half + margin, max(half + margin, c.width - half - margin))
            else {
                val visible = (min(cx + half, c.width) - max(cx - half, 0.0)) / (2 * half)
                if (visible <= 0.45) return
                if (visible < 0.85) cx = cx.coerceIn(half, max(half, c.width - half))
            }
            if (c.sprite(key, cx, bottom, h, a.mirror, kit, skin, hair)) return
        }

        fun seg2(x1: Double, y1: Double, x2: Double, y2: Double, wd: Double, col: Int) {
            if (ol > 0) c.line(x1, y1, x2, y2, wd + ol * 2, ink)
            c.line(x1, y1, x2, y2, wd, col)
        }
        val tw = 0.22 * s; val bw = tw * 0.82
        // legs: skin thighs under the shorts, socks from below the knee, boots
        fun leg(knee: Pair<Double, Double>, foot: Pair<Double, Double>, near: Boolean, side: Double) {
            val h0 = pt(pose.hip); val h = (h0.first + side * bw * 0.5) to h0.second
            val k = pt(knee); val ft = pt(foot)
            val sk = if (near) skin else shade(skin, 0.88)
            val sx = k.first + (ft.first - k.first) * 0.12; val sy = k.second + (ft.second - k.second) * 0.12
            val hmx = (h.first + k.first) / 2; val hmy = (h.second + k.second) / 2
            // outlines of thigh, knee and shin first, then the fills: one smooth leg, no joint disc at the knee
            if (ol > 0) {
                c.line(h.first, h.second, hmx, hmy, limb * 1.25 + ol * 2, ink)
                c.line(h.first, h.second, k.first, k.second, limb * 1.0 + ol * 2, ink)
                c.line(k.first, k.second, ft.first, ft.second, limb * 0.95 + ol * 2, ink)
            }
            c.line(h.first, h.second, hmx, hmy, limb * 1.25, sk)                                       // thigh wider than the knee
            c.line(h.first, h.second, k.first, k.second, limb * 1.0, sk)
            c.line(k.first, k.second, sx, sy, limb * 0.95, sk)
            c.line(sx, sy, ft.first, ft.second, limb * 0.95, if (near) kit else shade(kit, 0.85))
            if (detail && a.hero) for (f0 in doubleArrayOf(0.06, 0.2)) { // two trim stripes at the top of the sock
                val tx = sx + (ft.first - sx) * f0; val ty = sy + (ft.second - sy) * f0
                val ux = sx + (ft.first - sx) * (f0 + 0.07); val uy = sy + (ft.second - sy) * (f0 + 0.07)
                c.line(tx, ty, ux, uy, limb * 0.95, if (near) trim else shade(trim, 0.85))
            }
            if (ol > 0) c.fillEllipse(ft.first, ft.second, limb * 0.78 + ol, limb * 0.5 + ol, ink)
            c.fillEllipse(ft.first, ft.second, limb * 0.78, limb * 0.5, boots)
            if (detail) {
                c.line(ft.first - limb * 0.62, ft.second + limb * 0.36, ft.first + limb * 0.66, ft.second + limb * 0.36, limb * 0.16, 0xFFEDEDED.toInt())   // sole
                c.fillEllipse(ft.first + limb * 0.18, ft.second - limb * 0.12, limb * 0.32, limb * 0.14, 0x40FFFFFF)                                      // shine
            }
            // shorts leg over the top of the thigh: a flat-ended block, not a rounded pill
            val mx = h.first + (k.first - h.first) * 0.45; val my = h.second + (k.second - h.second) * 0.45
            val dx = mx - h.first; val dy = my - h.second; val dl = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.001)
            val nx = -dy / dl * limb * 0.78; val ny = dx / dl * limb * 0.78
            val sxs = doubleArrayOf(h.first + nx, h.first - nx, mx - nx, mx + nx); val sys = doubleArrayOf(h.second + ny - limb * 0.2, h.second - ny - limb * 0.2, my - ny, my + ny)
            if (ol > 0) c.fillPoly(doubleArrayOf(sxs[0] + nx * 0.15, sxs[1] - nx * 0.15, sxs[2] - nx * 0.15, sxs[3] + nx * 0.15), doubleArrayOf(sys[0], sys[1], sys[2] + ol, sys[3] + ol), 4, ink)
            c.fillPoly(sxs, sys, 4, if (near) shorts else shade(shorts, 0.88))
        }
        fun arm(e: Pair<Double, Double>, hand: Pair<Double, Double>, near: Boolean, side: Double) {
            val n0 = pt(pose.neck.first to pose.neck.second - 0.06)
            val sh = (n0.first + side * tw * 0.78) to n0.second
            val el = pt(e); val hd = pt(hand)
            val sleeve = if (near) kit else shade(kit, 0.82)
            val mx = sh.first + (el.first - sh.first) * 0.55; val my = sh.second + (el.second - sh.second) * 0.55
            if (a.team == Team.KEEPER) {
                seg2(sh.first, sh.second, el.first, el.second, limb * 0.95, sleeve)
                seg2(el.first, el.second, hd.first, hd.second, limb * 0.85, sleeve)
                if (ol > 0) c.fillEllipse(hd.first, hd.second, limb * 0.62 + ol, limb * 0.62 + ol, ink)
                c.fillEllipse(hd.first, hd.second, limb * 0.62, limb * 0.62, 0xFF2F8F4F.toInt())
            } else {
                val sk = if (near) skin else shade(skin, 0.88)
                // a mitten hand pointing along the forearm, with a thumb
                val fdx = hd.first - el.first; val fdy = hd.second - el.second; val fl = sqrt(fdx * fdx + fdy * fdy).coerceAtLeast(0.001)
                val ux = fdx / fl; val uy = fdy / fl
                val hcx = hd.first + ux * limb * 0.2; val hcy = hd.second + uy * limb * 0.2
                fun mitten(grow: Double): Pair<DoubleArray, DoubleArray> {
                    val n = 12; val ra = limb * 0.56 + grow; val rb = limb * 0.42 + grow
                    return DoubleArray(n) { i -> val t = 2 * PI * i / n; hcx + ux * cos(t) * ra - uy * sin(t) * rb } to
                        DoubleArray(n) { i -> val t = 2 * PI * i / n; hcy + uy * cos(t) * ra + ux * sin(t) * rb }
                }
                // outlines of both arm segments and the hand first, then the fills: no joint discs at the elbow
                if (ol > 0) {
                    c.line(sh.first, sh.second, el.first, el.second, limb * 0.8 + ol * 2, ink)
                    c.line(el.first, el.second, hd.first, hd.second, limb * 0.68 + ol * 2, ink)
                    val (mx0, my0) = mitten(ol); c.fillPoly(mx0, my0, 12, ink)
                    c.fillEllipse(hcx - uy * limb * 0.42, hcy + ux * limb * 0.42, limb * 0.2 + ol, limb * 0.2 + ol, ink)
                }
                c.line(sh.first, sh.second, el.first, el.second, limb * 0.8, sk)
                c.line(el.first, el.second, hd.first, hd.second, limb * 0.68, sk)
                if (detail) c.line(el.first + uy * limb * 0.2, el.second - ux * limb * 0.2, hd.first + uy * limb * 0.16, hd.second - ux * limb * 0.16, limb * 0.22, shade(sk, 0.86))   // shadow side
                val (mx1, my1) = mitten(0.0); c.fillPoly(mx1, my1, 12, sk)
                c.fillEllipse(hcx - uy * limb * 0.42, hcy + ux * limb * 0.42, limb * 0.2, limb * 0.2, sk)                   // thumb
                seg2(sh.first, sh.second, mx, my, limb * 1.08, sleeve)
                if (detail && a.hero && colors.heroCaptain && side < 0) { // captain's armband on the left arm
                    val ax = sh.first + (el.first - sh.first) * 0.3; val ay = sh.second + (el.second - sh.second) * 0.3
                    c.line(ax, ay, mx, my, limb * 1.14, 0xFFFFC107.toInt())
                }
                if (detail) { // cuff in the trim colour
                    val cx = sh.first + (el.first - sh.first) * 0.47; val cy = sh.second + (el.second - sh.second) * 0.47
                    c.line(cx, cy, mx, my, limb * 1.08, if (near) trim else shade(trim, 0.85))
                }
            }
        }
        // far side first
        leg(pose.kneeL, pose.footL, false, -1.0)
        arm(pose.elbowL, pose.handL, false, -1.0)
        // torso: outlined, shaded on one side, with the club pattern and a collar
        val n = pt(pose.neck); val hp = pt(pose.hip)
        val xs = doubleArrayOf(n.first - tw, n.first + tw, hp.first + bw, hp.first - bw)
        val ys = doubleArrayOf(n.second, n.second, hp.second, hp.second)
        if (ol > 0) c.fillPoly(doubleArrayOf(xs[0] - ol, xs[1] + ol, xs[2] + ol, xs[3] - ol), doubleArrayOf(ys[0] - ol, ys[1] - ol, ys[2] + ol, ys[3] + ol), 4, ink)
        c.fillPoly(xs, ys, 4, kit)
        fun at(u: Double, v: Double): Pair<Double, Double> { // u across 0..1, v down 0..1 inside the torso quad
            val tx = xs[0] + (xs[1] - xs[0]) * u; val bx = xs[3] + (xs[2] - xs[3]) * u
            return (tx + (bx - tx) * v) to (ys[0] + (ys[3] - ys[0]) * v)
        }
        fun quad(u0: Double, u1: Double, v0: Double, v1: Double, col: Int) {
            val a1 = at(u0, v0); val b1 = at(u1, v0); val c1 = at(u1, v1); val d1 = at(u0, v1)
            c.fillPoly(doubleArrayOf(a1.first, b1.first, c1.first, d1.first), doubleArrayOf(a1.second, b1.second, c1.second, d1.second), 4, col)
        }
        if (detail) when (pattern) {
            1 -> for (i in 0 until 3) quad(0.12 + i * 0.3, 0.27 + i * 0.3, 0.0, 1.0, trim and 0xCCFFFFFF.toInt())
            2 -> for (i in 0 until 2) quad(0.0, 1.0, 0.25 + i * 0.4, 0.42 + i * 0.4, trim and 0xCCFFFFFF.toInt())
        }
        quad(0.68, 1.0, 0.0, 1.0, 0x33000000)                       // shade
        quad(0.0, 0.16, 0.0, 1.0, 0x22FFFFFF)                       // light edge
        if (detail) quad(0.34, 0.66, 0.0, 0.08, trim)                // collar
        // shorts as a block over the hips
        val sw = bw * 1.05
        c.fillPoly(doubleArrayOf(hp.first - sw, hp.first + sw, hp.first + sw * 0.95, hp.first - sw * 0.95),
            doubleArrayOf(hp.second - s * 0.02, hp.second - s * 0.02, hp.second + s * 0.12, hp.second + s * 0.12), 4, shorts)
        if (detail && facing && a.team != Team.KEEPER) { // crest on the left chest, number in the middle
            val cr = at(0.7, 0.2)
            c.fillEllipse(cr.first, cr.second, tw * 0.13, tw * 0.15, trim)
            if (a.hero) { val m = at(0.5, 0.5); c.text("10", m.first, m.second + s * 0.04, 0.16 * s, trim) }
        }
        if (a.hero && !facing) { // number on the back
            val nx = (n.first + hp.first) / 2; val ny = (n.second + hp.second) / 2 + s * 0.02
            if (detail) for ((dx, dy) in listOf(-1.0 to 0.0, 1.0 to 0.0, 0.0 to -1.0, 0.0 to 1.0)) c.text("10", nx + dx * ol * 0.9, ny + dy * ol * 0.9, 0.24 * s, if (SceneColors.luma(trim) > 140) shade(kit, 0.55) else 0xFFFFFFFF.toInt())
            c.text("10", nx, ny, 0.24 * s, trim)
            if (detail && colors.heroName.isNotEmpty()) c.text(colors.heroName.take(9), nx, ny - 0.165 * s, (0.062 * s * (6.0 / colors.heroName.take(9).length.coerceAtLeast(6))), trim)
        }
        leg(pose.kneeR, pose.footR, true, 1.0)
        arm(pose.elbowR, pose.handR, true, 1.0)

        // head: outline, ears, face (when facing us) and hair
        val hd0 = pt(pose.head); val hr = 0.112 * s * headScale
        run { // neck
            val nk = pt(pose.neck)
            seg2(nk.first, nk.second, hd0.first, hd0.second + 0.08 * s, limb * 0.85, shade(skin, 0.9))
        }
        val hd = hd0.first to (hd0.second - (headScale - 1) * 0.125 * s * 0.8)
        if (hairStyle == 3) { // the afro sits behind the head
            if (ol > 0) c.fillEllipse(hd.first, hd.second - hr * 0.3, hr * 1.42 + ol, hr * 1.3 + ol, ink)
            c.fillEllipse(hd.first, hd.second - hr * 0.3, hr * 1.42, hr * 1.3, hair)
        }
        if (ol > 0) c.fillEllipse(hd.first, hd.second, hr + ol, hr * 1.1 + ol, ink)
        c.fillEllipse(hd.first, hd.second, hr, hr * 1.1, skin)
        if (detail) c.fillEllipse(hd.first + hr * 0.42, hd.second + hr * 0.08, hr * 0.56, hr * 0.98, (shade(skin, 0.86) and 0x00FFFFFF) or 0x99000000.toInt())   // shadow side
        if (detail) {
            c.fillEllipse(hd.first - hr * 0.98, hd.second + hr * 0.05, hr * 0.2, hr * 0.28, shade(skin, 0.85))
            c.fillEllipse(hd.first + hr * 0.98, hd.second + hr * 0.05, hr * 0.2, hr * 0.28, shade(skin, 0.85))
        }
        drawHair(c, hd.first, hd.second, hr, hairStyle, hair, facing)
        if (facing && detail) {
            val eyeY = hd.second + hr * 0.05
            c.fillEllipse(hd.first - hr * 0.36, eyeY, hr * 0.12, hr * 0.15, ink)
            c.fillEllipse(hd.first + hr * 0.36, eyeY, hr * 0.12, hr * 0.15, ink)
            c.line(hd.first - hr * 0.55, eyeY - hr * 0.28, hd.first - hr * 0.18, eyeY - hr * 0.32, hr * 0.1, shade(hair, 0.9))
            c.line(hd.first + hr * 0.18, eyeY - hr * 0.32, hd.first + hr * 0.55, eyeY - hr * 0.28, hr * 0.1, shade(hair, 0.9))
            if (a.anim == Anim.CELEBRATE) { // shouting: a wide open mouth with teeth
                c.fillEllipse(hd.first, hd.second + hr * 0.56, hr * 0.36, hr * 0.24, 0xFF4A1414.toInt())
                c.fillRect(hd.first - hr * 0.28, hd.second + hr * 0.36, hr * 0.56, hr * 0.1, 0xFFFFFFFF.toInt())
            }
            else c.line(hd.first - hr * 0.22, hd.second + hr * 0.55, hd.first + hr * 0.22, hd.second + hr * 0.55, hr * 0.08, shade(skin, 0.6))
            if ((hash ushr 12) % 4 == 0) c.fillEllipse(hd.first, hd.second + hr * 0.75, hr * 0.62, hr * 0.32, (hair and 0x00FFFFFF) or 0x99000000.toInt()) // beard
        }
        if (a.anim == Anim.IDLE && a.style == 1 && a.team == Team.THEM) { arm(pose.elbowL, pose.handL, false, -1.0); arm(pose.elbowR, pose.handR, true, 1.0) } // hands on the head
        if (a.hero && showMarker) { // a small marker over the player so he is easy to find
            val my = hd.second - hr * 3.2
            c.fillPoly(doubleArrayOf(hd.first - hr * 0.7, hd.first + hr * 0.7, hd.first), doubleArrayOf(my, my, my + hr * 0.9), 3, 0xFFF2D43B.toInt())
        }
    }

    private fun confetti(c: Canvas2D, t: Double, w: Double, h: Double) {
        val u = seg(t, scene.verdictAt, 1.0)
        if (u <= 0) return
        val rnd = java.util.Random(crowdSeed.toLong() * 31)
        val cols = intArrayOf(colors.ours, colors.oursTrim, 0xFFFFD54A.toInt(), 0xFFFFFFFF.toInt(), shade(colors.ours, 0.7))
        val secs = u * 2.4                                           // the rest of the film is about 2.4 s
        repeat((160 * detail).toInt()) { i ->
            // fired up from both lower corners, then falling and fluttering
            val left = i % 2 == 0
            val x0 = if (left) -w * 0.02 else w * 1.02
            val vx = (if (left) 1 else -1) * (0.25 + rnd.nextDouble() * 0.55) * w
            val vy = -(0.9 + rnd.nextDouble() * 0.7) * h
            val g = 1.25 * h
            val tt = (secs - rnd.nextDouble() * 0.25).coerceAtLeast(0.0)
            val drag = 1 - min(0.75, tt * 0.35)
            val x = x0 + vx * tt * drag + sin(tt * 6 + i) * w * 0.02
            val y = h * 0.95 + vy * tt + 0.5 * g * tt * tt
            if (tt <= 0 || y > h || y < -h * 0.1) return@repeat
            val sz = (5 + rnd.nextInt(6)) * (w / 400)
            val ang = tt * (6 + rnd.nextDouble() * 10) + i
            val ca = cos(ang); val sa = sin(ang); val hw = sz / 2; val hh = sz * (0.25 + 0.3 * abs(sin(ang * 1.7)))
            c.fillPoly(doubleArrayOf(x - hw * ca + hh * sa, x + hw * ca + hh * sa, x + hw * ca - hh * sa, x - hw * ca - hh * sa),
                doubleArrayOf(y - hw * sa - hh * ca, y + hw * sa - hh * ca, y + hw * sa + hh * ca, y - hw * sa + hh * ca), 4, cols[i % cols.size])
        }
    }

    companion object {
        /** 1.0 full detail; lower on weak phones (bigger, fewer fans; less confetti). Set once by the app. */
        @Volatile var detail: Double = 1.0
        val SKIN_COUNT get() = SKINS.size
        const val HAIR_COUNT = 6

        /** Head and shoulders facing us: the player's look on the new-career screen, the player card and the icon. */
        /** The hero's hair colour, the same in the match scenes and in every portrait. */
        fun skinColor(skinIdx: Int): Int = SKINS[((skinIdx % SKINS.size) + SKINS.size) % SKINS.size]
        fun heroHairColor(skinIdx: Int, hairStyle: Int): Int = HAIRS[((skinIdx * 7 + hairStyle) % HAIRS.size + HAIRS.size) % HAIRS.size]

        fun drawPortrait(c: Canvas2D, skinIdx: Int, hairStyle: Int, kit: Int, trim: Int, hairCol: Int = heroHairColor(skinIdx, hairStyle), smile: Boolean = true) {
            val w = c.width; val h = c.height
            val ink = 0xFF0B140F.toInt()
            val skin = SKINS[((skinIdx % SKINS.size) + SKINS.size) % SKINS.size]
            val ol = w * 0.02
            // shoulders and shirt
            val sy = h * 0.78
            // a shirt with real shoulders: sloped, a collar band, sleeve seams and shading
            val xs = doubleArrayOf(0.04, 0.08, 0.2, 0.36, 0.64, 0.8, 0.92, 0.96).map { it * w }.toDoubleArray()
            val ys = doubleArrayOf(1.02, 0.88, 0.8, 0.76, 0.76, 0.8, 0.88, 1.02).map { it * h }.toDoubleArray()
            val xo = doubleArrayOf(0.02, 0.06, 0.19, 0.35, 0.65, 0.81, 0.94, 0.98).map { it * w }.toDoubleArray()
            val yo = doubleArrayOf(1.02, 0.865, 0.785, 0.745, 0.745, 0.785, 0.865, 1.02).map { it * h }.toDoubleArray()
            c.fillPoly(xo, yo, 8, ink)
            c.fillPoly(xs, ys, 8, kit)
            c.fillPoly(doubleArrayOf(w * 0.64, w * 0.8, w * 0.92, w * 0.96, w * 0.6), doubleArrayOf(h * 0.76, h * 0.8, h * 0.88, h * 1.02, h * 1.02), 5, 0x2A000000)  // shade
            c.line(w * 0.2, h * 0.8, w * 0.17, h * 1.02, w * 0.012, shade(kit, 0.75)); c.line(w * 0.8, h * 0.8, w * 0.83, h * 1.02, w * 0.012, shade(kit, 0.75))  // seams
            c.fillEllipse(w / 2, sy - h * 0.005, w * 0.13, h * 0.04, if (trim == -1) 0xFFFFFFFF.toInt() else trim)                                     // collar band
            c.fillPoly(doubleArrayOf(w * 0.43, w * 0.57, w * 0.5), doubleArrayOf(sy - h * 0.01, sy - h * 0.01, sy + h * 0.08), 3, if (trim == -1) 0xFFFFFFFF.toInt() else trim)
            // neck
            c.line(w / 2, h * 0.6, w / 2, sy, w * 0.16 + ol * 2, ink); c.line(w / 2, h * 0.6, w / 2, sy, w * 0.16, shade(skin, 0.9))
            val r = w * 0.25; val cx = w / 2; val cy = h * 0.46
            if (hairStyle == 3) { c.fillEllipse(cx, cy - r * 0.3, r * 1.42 + ol, r * 1.3 + ol, ink); c.fillEllipse(cx, cy - r * 0.3, r * 1.42, r * 1.3, hairCol) }
            c.fillEllipse(cx - r * 0.98, cy + r * 0.05, r * 0.22 + ol, r * 0.3 + ol, ink); c.fillEllipse(cx + r * 0.98, cy + r * 0.05, r * 0.22 + ol, r * 0.3 + ol, ink)
            c.fillEllipse(cx - r * 0.98, cy + r * 0.05, r * 0.22, r * 0.3, shade(skin, 0.85)); c.fillEllipse(cx + r * 0.98, cy + r * 0.05, r * 0.22, r * 0.3, shade(skin, 0.85))
            c.fillEllipse(cx, cy, r + ol, r * 1.1 + ol, ink)
            c.fillEllipse(cx, cy, r, r * 1.1, skin)
            drawHair(c, cx, cy, r, hairStyle, hairCol, true)
            val eyeY = cy + r * 0.05
            c.fillEllipse(cx - r * 0.36, eyeY, r * 0.1, r * 0.13, ink); c.fillEllipse(cx + r * 0.36, eyeY, r * 0.1, r * 0.13, ink)
            c.line(cx - r * 0.55, eyeY - r * 0.28, cx - r * 0.18, eyeY - r * 0.32, r * 0.09, shade(hairCol, 0.9))
            c.line(cx + r * 0.18, eyeY - r * 0.32, cx + r * 0.55, eyeY - r * 0.28, r * 0.09, shade(hairCol, 0.9))
            c.fillEllipse(cx, cy + r * 0.3, r * 0.09, r * 0.06, shade(skin, 0.7))
            if (smile) { c.line(cx - r * 0.26, cy + r * 0.55, cx, cy + r * 0.64, r * 0.08, shade(skin, 0.55)); c.line(cx, cy + r * 0.64, cx + r * 0.26, cy + r * 0.55, r * 0.08, shade(skin, 0.55)) }
            else c.line(cx - r * 0.22, cy + r * 0.58, cx + r * 0.22, cy + r * 0.58, r * 0.08, shade(skin, 0.55))
        }

        /** Six hair styles: crop, buzz, curls, afro, swept top, man bun. Back of the head when facing away. */
        fun drawHair(c: Canvas2D, x: Double, y0: Double, r: Double, style: Int, col: Int, facing: Boolean) {
            val back = !facing
            val y = if (facing) y0 - r * 0.2 else y0            // a face needs its forehead and brows clear
            when (style) {
                0 -> c.fillEllipse(x, y - r * 0.45, r * 1.04, r * (if (back) 0.85 else 0.55), col)
                1 -> c.fillEllipse(x, y - r * 0.55, r * 0.98, r * (if (back) 0.7 else 0.42), (col and 0x00FFFFFF) or 0xCC000000.toInt())
                2 -> for (i in -2..2) for (j in 0..1) c.fillEllipse(x + i * r * 0.38, y - r * (0.75 - j * 0.28) + abs(i) * r * 0.1, r * 0.32, r * 0.32, col)
                3 -> c.fillEllipse(x, y - r * 0.55, r * 1.05, r * (if (back) 0.95 else 0.5), col)
                4 -> { c.fillEllipse(x, y - r * 0.45, r * 1.04, r * 0.55, col); c.fillPoly(doubleArrayOf(x - r * 0.6, x + r * 0.9, x + r * 0.2), doubleArrayOf(y - r * 0.8, y - r * 1.25, y - r * 0.55), 3, col) }
                else -> { c.fillEllipse(x, y - r * 0.45, r * 1.04, r * (if (back) 0.85 else 0.55), col); c.fillEllipse(x, y - r * 1.12, r * 0.38, r * 0.34, col) }
            }
        }


        private val CROWD_SKIN = intArrayOf(0xFFE0AC85.toInt(), 0xFFC68642.toInt(), 0xFF8D5524.toInt(), 0xFFF1C27D.toInt())
        private val SKINS = intArrayOf(0xFFF3D2B3.toInt(), 0xFFE0AC85.toInt(), 0xFFC68642.toInt(), 0xFFA86B3C.toInt(), 0xFF8D5524.toInt(), 0xFF5C3A1E.toInt())
        private val HAIRS = intArrayOf(0xFF1E1A16.toInt(), 0xFF3B2A1E.toInt(), 0xFF5A3A1E.toInt(), 0xFFD9B26A.toInt(), 0xFF1E1A16.toInt(), 0xFF7A3B1E.toInt())
        fun mix(a: Int, b: Int, u: Double): Int {
            fun ch(c: Int, sh: Int) = (c shr sh) and 0xFF
            fun m(sh: Int) = (ch(a, sh) + (ch(b, sh) - ch(a, sh)) * u).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
        }
        fun shade(c: Int, k: Double): Int {
            val r = (((c shr 16) and 0xFF) * k).toInt().coerceIn(0, 255); val g = (((c shr 8) and 0xFF) * k).toInt().coerceIn(0, 255); val b = ((c and 0xFF) * k).toInt().coerceIn(0, 255)
            return (c and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
        }
    }
}
