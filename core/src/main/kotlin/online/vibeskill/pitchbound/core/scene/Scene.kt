package online.vibeskill.pitchbound.core.scene

import kotlin.math.sign
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The match moment as a small 3D scene in metres: X across the pitch (0 = centre of the goal), Y out from the
 * goal line, Z up. A camera behind the play looks at the goal from a slight height, so the pitch is drawn at an
 * angle. Everything here is pure Kotlin: the app only draws what a Frame says.
 */

const val GOAL_HALF = 3.66
/** Actor.style of the hero reacting to a miss or a save. */
const val MISS_REACTION = 9
const val GOAL_H = 2.44

enum class Team { US, THEM, KEEPER }

/** What an actor's body is doing. [Anim.phase] 0..1 runs through the animation. */
enum class Anim { IDLE, RUN, STRIKE, HEADER, DIVE, TACKLE, FALL, CELEBRATE, JUMP }

data class V3(val x: Double, val y: Double, val z: Double = 0.0) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = V3(x * k, y * k, z * k)
    fun len() = sqrt(x * x + y * y + z * z)
}

fun lerp(a: V3, b: V3, t: Double) = a + (b - a) * t
fun lerp(a: Double, b: Double, t: Double) = a + (b - a) * t
fun seg(t: Double, a: Double, b: Double) = ((t - a) / (b - a)).coerceIn(0.0, 1.0)
fun easeOut(t: Double) = 1 - (1 - t) * (1 - t)
fun easeInOut(t: Double) = if (t < 0.5) 2 * t * t else 1 - (-2 * t + 2).let { it * it } / 2

/**
 * One body in a frame. [dir] is where it faces on the ground (radians, 0 = towards the goal, +right).
 * [lean] tilts the body (dive, slide, fall), [mirror] flips a one-sided animation (left/right foot, dive side).
 */
data class Actor(
    val id: String, val team: Team, val pos: V3, val anim: Anim, val phase: Double,
    val dir: Double = 0.0, val lean: Double = 0.0, val mirror: Boolean = false, val hero: Boolean = false,
    /** Variant of the animation (celebrations: 0 arms up, 1 aeroplane, 2 knee slide, 3 fist pump). */
    val style: Int = 0,
)

enum class Verdict { NONE, GOAL, SAVED, WIDE, OVER, WALL, BLOCKED, ASSIST, TACKLE_WON, THEY_SCORE, LOST_BALL, INTERCEPTED, POST, BAR }

class Frame(
    val actors: List<Actor>,
    val ball: V3,
    val ballSpin: Double,
    /** 0..1 net bulge where the ball hit, or 0. */
    val net: Double,
    val netAt: V3?,
    val verdict: Verdict,
    /** 0..1 how far the verdict banner has come in. */
    val verdictIn: Double,
    /** Ball trail points (most recent last) for the motion streak. */
    val trail: List<V3>,
    /** Where the player aimed (shown as a fading crosshair in the replay). */
    val aim: V3?,
)

/** Perspective camera: projects metres to 0..1 screen units (x right, y down) for a frame of aspect w/h. */
class Camera(val camY: Double, val camH: Double, private val f: Double, private val h0: Double, val aspect: Double, val camX: Double = 0.0) {
    /** Screen x, screen y and the pixel scale per metre (as a share of screen height) at that depth. */
    fun project(p: V3): Triple<Double, Double, Double> {
        val d = max(0.6, camY - p.y)
        val sx = 0.5 + (p.x - camX) * f / (d * aspect)
        val sy = h0 + (camH - p.z) * f / d
        return Triple(sx, sy, f / d)
    }

    /** Inverse of [project] on the goal mouth (y = 0): screen point -> (targetX -1..1 across the goal, targetY 0..1 up to the bar). */
    fun unprojectGoal(sx: Double, sy: Double): Pair<Double, Double> {
        val x = (sx - 0.5) * camY * aspect / f + camX
        val z = camH - (sy - h0) * camY / f
        return (x / GOAL_HALF) to (z / GOAL_H)
    }

    companion object {
        /** Frames the goal near the top (goalTop) and the ball spot near the bottom (ballAt). */
        fun forBallDistance(ballY: Double, aspect: Double, barAt0: Double = 0.2, ballAt0: Double = 0.78, ballX: Double = 0.0): Camera {
            // taller than the card shape (a full phone screen): keep the same horizontal framing and centre the
            // bar-to-ball band, so the extra height shows more crowd above and more grass below
            val k = kotlin.math.sqrt((aspect / 0.78).coerceAtMost(1.0))   // tall screens: closer, fills the lower grass
            val mid = (barAt0 + ballAt0) / 2 + (1 - k) * 0.04
            val barAt = mid - (mid - barAt0) * k
            val ballAt = mid + (ballAt0 - mid) * k
            val back = 7.5
            val camH = 5.0
            val camY = ballY + back
            // crossbar (z = 2.44 at y = 0) -> barAt; ball (z = 0 at y = ballY) -> ballAt
            val f = (ballAt - barAt) / (camH / back - (camH - GOAL_H) / camY)
            val h0 = barAt - (camH - GOAL_H) * f / camY
            // stand behind the ball, but keep the goal in the picture
            return Camera(camY, camH, f, h0, aspect, ballX * 0.8)
        }
    }
}

/**
 * Builds the frames of one moment from what happened. [kind]/[scenarioId] decide the staging, [option] the
 * technique (0..2), [success] the result, [input] where the player aimed. Seeded, so the same moment always
 * replays the same way.
 */
class MomentScene(
    val scenarioId: String,
    val kind: String,
    val option: Int,
    val assist: Boolean,
    val defensive: Boolean,
    val success: Boolean,
    val input: ShotInput,
    seed: Long,
    /** Where the keeper leans before the strike (see ShotModel.keeperLean). */
    val keeperLean: Double = 0.0,
) {
    private val rnd = java.util.Random(seed)
    /** Which celebration the hero does after a goal (seeded, so a replay matches). */
    val celebStyle = ((seed ushr 7) % 4).toInt().let { if (it < 0) -it else it }
    private fun r() = rnd.nextDouble()

    /** Where the ball starts (the player is next to it). */
    val ballStart: V3
    private val shooterStart: V3
    private val keeperStart: V3
    private val target: V3          // where the ball ends
    private val verdict: Verdict
    private val keeperDiveTo: Double // keeper X at the end of the dive
    private val keeperReach: Boolean
    private val curve: Double
    private val loft: Double
    private val extras = ArrayList<Pair<String, (Double) -> Actor>>()
    private var striker: V3? = null   // a teammate who finishes (assist moments)
    private val preBall: ((Double) -> V3)?   // the ball before the strike (crosses, rebounds, volleys)
    private val wall: List<V3>

    /** Animation key times (share of the whole moment). */
    val tStrike: Double
    val tArrive: Double

    init {
        val side = if (r() < 0.5) -1.0 else 1.0
        val land = ShotModel.landing(input, kind, assist, r() * 2 - 1)
        var lx = land.first; var ly = land.second
        val startY: Double = when (kind) {
            "penalty" -> 11.0
            "free_kick" -> 22.0 + r() * 4
            "header" -> 6.5
            "rebound" -> 5.5
            "volley" -> 13.0
            "pass" -> 27.0
            "two_v_one" -> 17.0
            "dribble" -> 19.0
            "tackle" -> 16.0
            else -> if (scenarioId == "long_shot") 27.0 else if (scenarioId == "one_on_one") 13.0 else 19.0
        }
        val startX = when (kind) {
            "penalty" -> 0.0
            "header" -> side * 1.2
            "rebound" -> side * 1.5
            else -> (r() * 2 - 1) * (if (startY > 20) 6.0 else 3.5)
        }
        ballStart = V3(startX, startY)
        shooterStart = V3(startX - 0.6 * side, startY + 1.8)
        keeperStart = if (scenarioId == "one_on_one") V3(keeperLean * 0.6, 4.0) else V3(keeperLean * 0.9, 0.6)
        tStrike = when (kind) { "pass", "two_v_one", "dribble", "rebound" -> 0.42; "header" -> 0.5; "tackle" -> 0.55; else -> 0.36 }
        tArrive = min(0.9, tStrike + if (kind == "pass") 0.38 else 0.26)

        // --- outcome of the ball ------------------------------------------------------------
        var missKind: Verdict
        if (defensive) {
            missKind = if (success) Verdict.TACKLE_WON else Verdict.THEY_SCORE
        } else if (success) {
            // a goal goes in: keep the aim, but inside the frame
            lx = lx.coerceIn(-0.9, 0.9); ly = ly.coerceIn(0.05, 0.92)
            missKind = if (assist) Verdict.ASSIST else Verdict.GOAL
        } else {
            var missKind0 = when {
                assist -> Verdict.INTERCEPTED
                kind == "dribble" && option != 2 -> Verdict.LOST_BALL
                abs(lx) > 1.0 -> Verdict.WIDE
                ly > 1.0 -> Verdict.OVER
                kind == "free_kick" && abs(input.curve) < 0.25 -> Verdict.WALL
                kind == "two_v_one" && r() < 0.4 -> Verdict.BLOCKED
                else -> if (r() < 0.72) Verdict.SAVED else if (r() < 0.5) Verdict.WIDE else Verdict.OVER
            }
            missKind = missKind0
            // near misses hit the frame: so close it rings
            if (missKind0 == Verdict.WIDE && abs(lx) < 1.14 && r() < 0.6) missKind0 = Verdict.POST
            if (missKind0 == Verdict.OVER && ly < 1.16 && abs(lx) < 0.95 && r() < 0.6) missKind0 = Verdict.BAR
            missKind = missKind0
            when (missKind) {
                Verdict.POST -> { lx = if (lx >= 0) 1.0 else -1.0; ly = ly.coerceIn(0.15, 0.9) }
                Verdict.BAR -> { ly = 1.0; lx = lx.coerceIn(-0.85, 0.85) }
                Verdict.WIDE -> lx = if (abs(lx) > 1.0) lx.coerceIn(-1.5, 1.5) else (if (lx >= 0) 1.18 else -1.18)
                Verdict.OVER -> { ly = max(ly, 1.2); lx = lx.coerceIn(-0.95, 0.95) }
                Verdict.SAVED -> { lx = lx.coerceIn(-0.85, 0.85); ly = ly.coerceIn(0.05, 0.85) }
                else -> {}
            }
        }
        verdict = missKind
        target = when (missKind) {
            Verdict.WALL -> V3(startX * 0.6, startY - 9.15, 1.6)
            Verdict.BLOCKED -> V3(startX * 0.7, startY - 3.0, 0.6)
            Verdict.INTERCEPTED, Verdict.LOST_BALL -> V3(startX + side * 1.5, startY - 6.0, 0.0)
            Verdict.TACKLE_WON -> V3(startX + side * 4, startY - 2, 0.0)
            Verdict.THEY_SCORE -> V3(-side * 2.0, -0.4, 0.5)
            else -> V3(lx * GOAL_HALF, -0.3, ly * GOAL_H)
        }
        keeperReach = missKind == Verdict.SAVED
        keeperDiveTo = when {
            missKind == Verdict.SAVED -> (target.x * 0.95).coerceIn(-(GOAL_HALF - 1.1), GOAL_HALF - 1.1)  // the body stays between the posts
            missKind == Verdict.GOAL || missKind == Verdict.ASSIST -> -target.x.let { if (it == 0.0) side else it }.let { it / abs(it) } * 1.8   // a goal reads as a goal: he goes the wrong way
            missKind == Verdict.THEY_SCORE -> side * 2.4
            else -> target.x * 0.4
        }
        curve = if (kind == "free_kick") input.curve.coerceIn(-1.0, 1.0) * 2.2 else input.curve * 0.8
        loft = when {
            missKind == Verdict.OVER -> 1.2
            kind == "free_kick" -> 2.6
            scenarioId == "long_shot" && option == 1 -> 2.2
            kind == "pass" && option == 1 -> 2.5
            else -> 0.25 + target.z * 0.25
        }
        wall = if (kind == "free_kick") (0 until 4).map { V3(startX * 0.6 + (it - 1.5) * 0.55, startY - 9.15) } else emptyList()

        // --- the ball before the strike -------------------------------------------------------
        preBall = when (kind) {
            "header" -> { t -> // a cross from the wing, dropping onto the player's head
                // from the edge of the picture, a lower arc, so the ball is seen all the way onto the head
                val from = V3(side * 11.0, 4.0, 0.6); val to = V3(ballStart.x, ballStart.y, 2.1)
                val u = seg(t, 0.08, tStrike)
                lerp(from, to, u).let { it.copy(z = it.z + sin(PI * u) * 2.6) }
            }
            "volley" -> { t -> V3(ballStart.x + 0.3, ballStart.y - 0.5, 0.0).let { lerp(V3(ballStart.x + 3, ballStart.y - 6, 7.0), it.copy(z = 0.9), easeInOut(seg(t, 0.0, tStrike))) } }
            "rebound" -> { t -> // a teammate's shot, parried by the keeper into the player's path
                val shotFrom = V3(-side * 6.0, 15.0, 0.2); val parry = V3(0.0, 0.9, 0.8)
                if (t < 0.2) lerp(shotFrom, parry, seg(t, 0.0, 0.2)) else lerp(parry, V3(ballStart.x, ballStart.y, 0.1), easeOut(seg(t, 0.2, tStrike))).let { it.copy(z = it.z + sin(PI * seg(t, 0.2, tStrike)) * 1.2) }
            }
            "tackle" -> { t -> lerp(V3(startX, startY + 5.5, 0.0), V3(startX * 0.8, startY - 1.0, 0.0), seg(t, 0.0, tStrike)) }
            else -> null
        }

        // --- the cast -------------------------------------------------------------------------
        val def1 = V3(startX + side * 2.5, startY - 3.5)
        when (kind) {
            "penalty" -> listOf(V3(-9.0, 17.0), V3(-5.0, 18.5), V3(5.5, 18.0), V3(9.5, 17.5)).forEachIndexed { i, p ->
                extras += "box$i" to { t -> Actor("box$i", if (i % 2 == 0) Team.US else Team.THEM, p + V3(0.0, -2.0 * seg(t, tStrike, 1.0)), if (t > tStrike) Anim.RUN else Anim.IDLE, (t * 3) % 1.0, dir = 0.0) }
            }
            "free_kick" -> wall.forEachIndexed { i, p ->
                extras += "wall$i" to { t -> Actor("wall$i", Team.THEM, p, if (t in (tStrike - 0.04)..(tStrike + 0.3)) Anim.JUMP else Anim.IDLE, seg(t, tStrike - 0.04, tStrike + 0.3), dir = PI) }
            }
            "header" -> extras += "marker" to { t -> Actor("marker", Team.THEM, lerp(ballStart + V3(-side * 1.4, 1.4), ballStart + V3(-side * 0.8, 0.6), seg(t, 0.2, tStrike)), if (t in (tStrike - 0.08)..(tStrike + 0.06)) Anim.JUMP else Anim.RUN, if (t > tStrike - 0.08) seg(t, tStrike - 0.08, tStrike + 0.06) else (t * 4) % 1.0, dir = PI) }
            "dribble" -> extras += "defender" to { t ->
                val lost = verdict == Verdict.LOST_BALL
                val p0 = ballStart + V3(0.0, -2.2)
                if (lost) Actor("defender", Team.THEM, lerp(p0, ballStart + V3(0.0, -0.4), seg(t, tStrike - 0.15, tStrike)), if (t > tStrike - 0.1 && t < tStrike + 0.2) Anim.TACKLE else Anim.IDLE, seg(t, tStrike - 0.1, tStrike + 0.2), dir = PI)
                else Actor("defender", Team.THEM, p0 + V3(side * 0.8 * seg(t, tStrike - 0.25, tStrike - 0.1), 0.0), if (t > tStrike - 0.1) Anim.FALL else Anim.IDLE, seg(t, tStrike - 0.1, tStrike + 0.25), dir = PI, mirror = side > 0)
            }
            "two_v_one", "pass" -> {
                val runFrom = if (kind == "pass") V3(ballStart.x - side * 6, 18.0) else V3(ballStart.x - side * 5, ballStart.y + 0.5)
                val runTo = V3(-side * 1.0, 8.5)
                striker = runTo
                extras += "mate" to { t ->
                    val u = seg(t, 0.0, tArrive)
                    val shoot = t > tArrive
                    Actor("mate", Team.US, lerp(runFrom, runTo, easeOut(u)), if (shoot && t < tArrive + 0.08) Anim.STRIKE else if (shoot && verdict == Verdict.ASSIST) Anim.CELEBRATE else Anim.RUN,
                        if (shoot) seg(t, tArrive, tArrive + 0.08) else (t * 5) % 1.0, dir = 0.0)
                }
                extras += "defender" to { t ->
                    val p = def1 + V3(0.0, 0.0)
                    val intercept = verdict == Verdict.INTERCEPTED || verdict == Verdict.BLOCKED
                    Actor("defender", Team.THEM, if (intercept) lerp(p, lerp(ballStart, target, 0.5).copy(z = 0.0), seg(t, tStrike, tStrike + 0.15)) else p,
                        if (intercept && t > tStrike) Anim.TACKLE else Anim.RUN, if (intercept) seg(t, tStrike, tStrike + 0.2) else (t * 4) % 1.0, dir = PI)
                }
            }
            "tackle" -> extras += "attacker" to { t ->
                val p = preBall!!(min(t, tStrike))
                val beaten = verdict == Verdict.TACKLE_WON
                when {
                    t < tStrike -> Actor("attacker", Team.THEM, p + V3(0.0, 0.5), Anim.RUN, (t * 5) % 1.0, dir = 0.0)
                    beaten -> Actor("attacker", Team.THEM, p + V3(0.0, 0.3), Anim.FALL, seg(t, tStrike, tStrike + 0.2), dir = 0.0, mirror = side < 0)
                    t < tStrike + 0.15 -> Actor("attacker", Team.THEM, lerp(p, V3(p.x * 0.5, 9.0), seg(t, tStrike, tStrike + 0.15)), Anim.RUN, (t * 5) % 1.0)
                    t < tStrike + 0.22 -> Actor("attacker", Team.THEM, V3(p.x * 0.5, 9.0), Anim.STRIKE, seg(t, tStrike + 0.15, tStrike + 0.22))
                    else -> Actor("attacker", Team.THEM, V3(p.x * 0.5, 9.0), Anim.CELEBRATE, seg(t, tStrike + 0.22, 1.0))
                }
            }
            else -> if (kind != "rebound" && kind != "volley") extras += "chaser" to { t ->
                val p = lerp(shooterStart + V3(side * 3.0, 3.0), ballStart + V3(side * 1.5, 0.8), seg(t, 0.0, tStrike + 0.1))
                val scored = (verdict == Verdict.GOAL || verdict == Verdict.ASSIST) && t > tArrive
                if (scored) Actor("chaser", Team.THEM, p + V3(side * 2.4, -2.5) * easeOut(seg(t, tArrive, tArrive + 0.35)), Anim.IDLE, 0.0, dir = PI, style = if (t > tArrive + 0.08) 1 else 0)
                else Actor("chaser", Team.THEM, p, Anim.RUN, (t * 4.5) % 1.0, dir = 0.0)
            }
        }
        // the rest of the picture: support runners wide of the play, never in the ball's path
        if (kind != "tackle" && kind != "penalty") {
            val far = startY + 4.0
            val clear = scenarioId == "one_on_one"   // "only the keeper to beat": everyone else is behind, chasing
            val supports = if (clear) listOf(
                Triple("sup1", Team.US, V3(startX - side * (3.0 + r() * 0.8), startY + 3.0 + r())),
                Triple("cov1", Team.THEM, V3(startX + side * (2.0 + r() * 0.6), startY + 2.2 + r())),
                Triple("cov2", Team.THEM, V3(startX - side * (1.6 + r() * 0.6), startY + 4.0 + r())),
            ) else listOf(
                // close enough to be in a phone-shaped picture, wide enough to stay out of the ball's path
                Triple("sup1", Team.US, V3(startX - side * (2.8 + r() * 0.8), startY - 2.5 - r() * 1.5)),
                Triple("sup2", Team.US, V3(startX + side * (3.4 + r() * 0.8), startY + 0.5 + r())),
                Triple("cov1", Team.THEM, V3(-side * (4.2 + r()), (startY * 0.55).coerceAtLeast(6.5))),
                Triple("cov2", Team.THEM, V3(startX + side * (2.2 + r() * 0.6), startY - 1.2)),
            )
            for ((id, team, p0) in supports) extras += id to { t ->
                val drift = V3(-p0.x * 0.25, -2.5) * seg(t, 0.0, tArrive)
                val p = p0 + drift
                val celebrate = (verdict == Verdict.GOAL || verdict == Verdict.ASSIST) && t > tArrive + 0.08
                when {
                    team == Team.US && celebrate -> {
                        // teammates run to the scorer
                        val u = easeOut(seg(t, tArrive + 0.08, tArrive + 0.45))
                        val to = shooterStart.copy(x = shooterStart.x + (if (p0.x > 0) 1.1 else -1.1), y = ballStart.y + 0.6)
                        Actor(id, team, lerp(p, to, u), if (u < 1) Anim.RUN else Anim.CELEBRATE, if (u < 1) (t * 6) % 1.0 else seg(t, tArrive + 0.45, 1.0), dir = PI)
                    }
                    team == Team.THEM && (celebrate || verdict == Verdict.THEY_SCORE) && t > tArrive -> Actor(id, team, p + V3((if (p0.x >= shooterStart.x) 1.8 else -1.8), -3.0) * easeOut(seg(t, tArrive, tArrive + 0.35)), Anim.IDLE, 0.0, dir = PI, lean = if (celebrate) 0.08 else 0.0, style = if (celebrate && t > tArrive + 0.08) 1 else 0)
                    else -> Actor(id, team, p, Anim.RUN, (t * 4.2 + p0.x * 0.1) % 1.0, dir = if (team == Team.THEM) PI else 0.0)
                }
            }
        }
    }

    /** Why a chance did not go in, as a label key and a number (metres), so a miss reads as a cause, not a dice roll. */
    fun missCause(): Pair<String, Double>? = when (verdict()) {
        Verdict.SAVED -> (if (keeperLean != 0.0 && sign(target.x) == sign(keeperLean)) "saved_read" else "saved_good") to 0.0
        Verdict.WIDE -> "wide_by" to (abs(target.x) - GOAL_HALF).coerceIn(0.1, 9.9)
        Verdict.OVER -> "over_by" to (target.z - GOAL_H).coerceIn(0.1, 9.9)
        Verdict.WALL -> "wall" to 0.0
        Verdict.BLOCKED -> "blocked" to 0.0
        Verdict.INTERCEPTED -> "intercepted" to 0.0
        Verdict.LOST_BALL -> "lost" to 0.0
        else -> null
    }

    /** The ball's position at time t (0..1). */
    fun ballAt(t: Double): V3 {
        if (kind == "tackle") {
            val p = preBall!!(min(t, tStrike))
            return when {
                t < tStrike -> p.copy(x = p.x + 0.4, y = p.y - 0.6)
                verdict == Verdict.TACKLE_WON -> lerp(p, target, easeOut(seg(t, tStrike, tStrike + 0.25)))
                t < tStrike + 0.15 -> lerp(p, V3(p.x * 0.5, 8.4), seg(t, tStrike, tStrike + 0.15))
                else -> {
                    val from = V3(p.x * 0.5, 8.4); val u = seg(t, tStrike + 0.18, tStrike + 0.32)
                    lerp(from, target, u).let { it.copy(z = it.z + sin(PI * u) * 0.6) }
                }
            }
        }
        if (t < tStrike) {
            preBall?.let { return it(t) }
            // dribbling: the ball rolls a little ahead of the player
            val run = easeInOut(seg(t, 0.05, tStrike))
            return lerp(ballStart + V3(0.0, if (kind == "penalty" || kind == "free_kick") 0.0 else 1.5), ballStart, run)
        }
        val from = if (kind == "dribble" && verdict != Verdict.LOST_BALL) ballStart + V3(if (option == 2) -1.5 else 1.2, -2.6) else (preBall?.invoke(tStrike) ?: ballStart)
        // assist moments: the pass to the teammate, then his shot
        val mate = striker
        if (mate != null && (assist || kind == "pass") && verdict != Verdict.INTERCEPTED && verdict != Verdict.BLOCKED) {
            if (t < tArrive) {
                val u = seg(t, tStrike, tArrive)
                return lerp(from, mate, u).let { it.copy(z = if (option == 1 && kind == "pass") sin(PI * u) * 2.5 else 0.05) }
            }
            return flight(mate, target, seg(t, tArrive + 0.04, min(0.98, tArrive + 0.2)), 0.0, 0.3 + target.z * 0.2)
        }
        val u = seg(t, if (kind == "dribble") tStrike + 0.12 else tStrike, tArrive)
        val ball = flight(from, target, u, curve, loft)
        // after a save the ball is parried away
        if (keeperReach && t > tArrive) {
            val away = V3(target.x * 1.6 + (if (target.x >= 0) 2.0 else -2.0), 2.5, 0.0)
            val v = easeOut(seg(t, tArrive, tArrive + 0.2))
            return lerp(target.copy(y = 0.7), away, v).let { it.copy(z = target.z * (1 - v) + sin(PI * v) * 1.0) }
        }
        if ((verdict == Verdict.POST || verdict == Verdict.BAR) && t > tArrive) {
            // off the woodwork and back out into play
            val out = if (verdict == Verdict.POST) V3(target.x * 1.9 + (if (target.x >= 0) 1.5 else -1.5), 6.0, 0.0) else V3(target.x * 0.6, 7.5, 0.0)
            val v = easeOut(seg(t, tArrive, tArrive + 0.25))
            return lerp(target.copy(y = 0.05), out, v).let { it.copy(z = target.z * (1 - v) + sin(PI * v) * 1.4) }
        }
        if (verdict == Verdict.WALL && t > tArrive) return lerp(target, target + V3(1.5, 4.0, -1.6), easeOut(seg(t, tArrive, tArrive + 0.2)))
        if ((verdict == Verdict.GOAL || verdict == Verdict.ASSIST || verdict == Verdict.THEY_SCORE) && t > tArrive) {
            // in the net: drop to the ground inside the goal
            val v = seg(t, tArrive, tArrive + 0.12)
            return V3(target.x, -0.6 - 0.4 * v, target.z * (1 - v))
        }
        return ball
    }

    private fun flight(a: V3, b: V3, u: Double, curve: Double, loft: Double): V3 {
        val p = lerp(a, b, u)
        val bend = sin(PI * u) * curve
        return V3(p.x + bend, p.y, p.z + sin(PI * u) * loft)
    }

    /** Goals and assists hold the word back a beat, so the ball can be seen hitting the net first. */
    val verdictAt: Double get() = if (verdict == Verdict.GOAL || verdict == Verdict.ASSIST) tArrive + (if (verdict == Verdict.ASSIST) 0.2 else 0.1) else tArrive

    /** The full frame at time t (0..1). */
    fun frame(t: Double): Frame {
        val actors = ArrayList<Actor>()
        val ball = ballAt(t)
        // the player
        val heroPos: V3
        val heroAnim: Anim
        val heroPhase: Double
        var heroLean = 0.0
        var heroDir = 0.0
        when (kind) {
            "header" -> {
                val runTo = ballStart + V3(0.0, 0.3)
                heroPos = lerp(shooterStart.copy(x = ballStart.x + (shooterStart.x - ballStart.x) * 3), runTo, easeOut(seg(t, 0.15, tStrike - 0.06)))
                val landAt = maxOf(tStrike + 0.15, tArrive)   // the celebration starts when the ball is in, not before
                heroAnim = if (t > tStrike - 0.1 && t < landAt) Anim.HEADER else if (t >= landAt) (if (success) Anim.CELEBRATE else Anim.IDLE) else Anim.RUN
                heroPhase = if (heroAnim == Anim.HEADER) seg(t, tStrike - 0.1, tStrike + 0.15) else if (heroAnim == Anim.CELEBRATE) seg(t, landAt, 1.0) else (t * 5) % 1.0
            }
            "tackle" -> {
                val att = preBall!!(min(t, tStrike))
                val startP = att + V3(3.5, 1.5)
                val slideTo = att + V3(0.8, 0.0)
                heroPos = if (t < tStrike) lerp(startP, slideTo, easeInOut(seg(t, 0.1, tStrike))) else lerp(slideTo, slideTo + V3(-1.5, -1.0), easeOut(seg(t, tStrike, tStrike + 0.2)))
                heroAnim = if (t < tStrike - 0.08) Anim.RUN else if (t < tStrike + 0.25) Anim.TACKLE else if (success) Anim.CELEBRATE else Anim.FALL
                heroPhase = when (heroAnim) { Anim.RUN -> (t * 5) % 1.0; Anim.TACKLE -> seg(t, tStrike - 0.08, tStrike + 0.25); else -> seg(t, tStrike + 0.25, 1.0) }
                heroDir = -0.6
            }
            else -> {
                val strikeSpot = ballStart + V3(-0.35, 0.45)
                val runFrom = if (kind == "penalty" || kind == "free_kick") strikeSpot + V3(-1.0, 1.7) else shooterStart
                val follow = if (kind == "dribble" && verdict != Verdict.LOST_BALL) ballStart + V3(if (option == 2) -1.5 else 1.2, -2.2) else strikeSpot
                heroPos = when {
                    kind == "dribble" -> if (t < tStrike) lerp(runFrom, strikeSpot, easeInOut(seg(t, 0.0, tStrike))) else lerp(strikeSpot, follow, easeOut(seg(t, tStrike, tStrike + 0.12)))
                    kind == "rebound" -> lerp(V3(ballStart.x - 2.0, ballStart.y + 4.5), strikeSpot, easeOut(seg(t, 0.18, tStrike)))
                    else -> lerp(runFrom, strikeSpot, easeInOut(seg(t, 0.0, tStrike - 0.04)))
                }
                val strikeAt = if (kind == "dribble") tStrike + 0.12 else tStrike
                val endAt = strikeAt + 0.1
                val lost = verdict == Verdict.LOST_BALL
                heroAnim = when {
                    lost && t > tStrike -> Anim.FALL
                    t < strikeAt - 0.07 -> Anim.RUN
                    t < endAt -> Anim.STRIKE
                    t <= tArrive && kind != "dribble" -> Anim.STRIKE   // hold the follow-through while the ball travels
                    (verdict == Verdict.GOAL || verdict == Verdict.ASSIST) && t > tArrive -> Anim.CELEBRATE
                    else -> Anim.IDLE
                }
                heroPhase = when (heroAnim) {
                    Anim.RUN -> (t * 5) % 1.0
                    Anim.STRIKE -> seg(t, strikeAt - 0.07, endAt)
                    Anim.CELEBRATE -> seg(t, tArrive, 1.0)
                    Anim.FALL -> seg(t, tStrike, tStrike + 0.25)
                    else -> 0.0
                }
                heroLean = if (heroAnim == Anim.STRIKE) -0.15 else 0.0
            }
        }
        // celebrations move: the aeroplane banks from side to side and runs off towards the flag, the knee slide slides
        val cu = if (heroAnim == Anim.CELEBRATE) easeOut(seg(t, tArrive, 1.0)) else 0.0
        val celebPos = when {
            heroAnim != Anim.CELEBRATE -> heroPos
            celebStyle == 1 || celebStyle == 0 -> heroPos + V3((if (heroPos.x >= 0) 1.0 else -1.0) * 0.8 * cu, -0.3 * cu)
            celebStyle == 2 -> heroPos + V3((if (heroPos.x >= 0) 1.0 else -1.0) * 0.3 * cu, -1.0 * cu)
            else -> heroPos
        }
        val celebLean = when {
            heroAnim != Anim.CELEBRATE -> heroLean
            celebStyle == 1 -> sin(t * 38) * 0.22
            celebStyle == 2 -> -0.25
            else -> heroLean
        }
        // after a miss or a save the player reacts (hands on head) instead of standing idle
        val reacts = heroAnim == Anim.IDLE && !success && t > tArrive + 0.05 && kind != "tackle"
        actors += Actor("hero", Team.US, celebPos, heroAnim, heroPhase, dir = heroDir, lean = celebLean, hero = true, style = if (reacts) MISS_REACTION else celebStyle)
        for ((_, f) in extras) actors += f(t)

        // the keeper
        val ka = keeperFrame(t, ball)
        actors += ka
        actors.sortByDescending { it.pos.y } // far ones first

        val net = if (verdict == Verdict.GOAL || verdict == Verdict.ASSIST || verdict == Verdict.THEY_SCORE) seg(t, tArrive, tArrive + 0.1).let { if (it > 0) sin(PI * it) * (1 - seg(t, tArrive + 0.1, 1.0) * 0.6) else 0.0 } else 0.0
        val trail = if (t > tStrike && t < tArrive + 0.05) (1..5).map { ballAt(t - it * 0.012) }.reversed() else emptyList()
        val aimMark = if (!defensive && !assist && kind != "dribble") V3(input.targetX.coerceIn(-1.3, 1.3) * GOAL_HALF, -0.05, input.targetY.coerceIn(0.0, 1.2) * GOAL_H) else null
        return Frame(actors, ball, t * 14, net, if (net > 0) target else null,
            if (t > verdictAt) verdict else Verdict.NONE, seg(t, verdictAt, verdictAt + 0.08), trail, aimMark)
    }

    private fun keeperFrame(t: Double, ball: V3): Actor {
        val diveStart = tArrive - 0.14
        if (kind == "tackle") {
            val scored = verdict == Verdict.THEY_SCORE
            return if (scored && t > tStrike + 0.2) Actor("keeper", Team.KEEPER, lerp(keeperStart, V3(keeperDiveTo, 0.8), seg(t, tStrike + 0.2, tStrike + 0.32)), Anim.DIVE, seg(t, tStrike + 0.2, tStrike + 0.34), dir = PI, mirror = keeperDiveTo < 0)
            else Actor("keeper", Team.KEEPER, keeperStart.copy(x = ball.x * 0.25), Anim.IDLE, (t * 2) % 1.0, dir = PI)
        }
        val ready = keeperStart.copy(x = (keeperStart.x + ball.x * 0.3).coerceIn(-1.5, 1.5))
        if (t < diveStart || verdict == Verdict.WALL || verdict == Verdict.BLOCKED || verdict == Verdict.INTERCEPTED || verdict == Verdict.LOST_BALL) {
            val rush = if (scenarioId == "one_on_one") keeperStart else ready
            return Actor("keeper", Team.KEEPER, rush, Anim.IDLE, (t * 2) % 1.0, dir = PI, lean = keeperLean * 0.22)
        }
        if (verdict == Verdict.WIDE || verdict == Verdict.OVER) {
            // a half-dive and a look over the shoulder
            return Actor("keeper", Team.KEEPER, lerp(ready, ready.copy(x = keeperDiveTo * 0.6), seg(t, diveStart, tArrive)), if (abs(keeperDiveTo) > 1) Anim.DIVE else Anim.JUMP, seg(t, diveStart, tArrive + 0.1) * 0.7, dir = PI, mirror = keeperDiveTo < 0)
        }
        val u = seg(t, diveStart, tArrive + 0.04)
        val to = V3(keeperDiveTo, ready.y, if (keeperReach) min(target.z, 1.6) * easeOut(min(1.0, u * 1.3)) * (1 - seg(t, tArrive + 0.1, tArrive + 0.3)) else 0.3 * sin(PI * u))
        return Actor("keeper", Team.KEEPER, lerp(ready, to, easeOut(u)), Anim.DIVE, seg(t, diveStart, tArrive + 0.25), dir = PI, mirror = keeperDiveTo < ready.x)
    }

    fun verdict(): Verdict = verdict

    companion object {
        /** Kind of a scenario (keymoments.json "kind"), used when only the id is known. */
        fun kindOf(scenarioId: String) = when (scenarioId) {
            "free_kick" -> "free_kick"; "corner_header" -> "header"; "penalty" -> "penalty"; "last_ditch" -> "tackle"
            "volley" -> "volley"; "rebound" -> "rebound"; "two_v_one" -> "two_v_one"; "through_ball" -> "pass"; "dribble" -> "dribble"
            else -> "shot"
        }
    }
}

/**
 * The body of a player as 2D joints in metres around his feet, for the renderer. x across (screen right),
 * y up. Simple, readable silhouettes: the point is to read the action from a phone held at arm's length.
 */
class Pose(
    val hip: Pair<Double, Double>, val neck: Pair<Double, Double>, val head: Pair<Double, Double>,
    val kneeL: Pair<Double, Double>, val footL: Pair<Double, Double>, val kneeR: Pair<Double, Double>, val footR: Pair<Double, Double>,
    val elbowL: Pair<Double, Double>, val handL: Pair<Double, Double>, val elbowR: Pair<Double, Double>, val handR: Pair<Double, Double>,
)

object Poses {
    private fun rot(x: Double, y: Double, a: Double) = (x * cos(a) - y * sin(a)) to (x * sin(a) + y * cos(a))

    /** Pose for an actor. Heights in metres (a 1.8 m player). */
    fun of(a: Actor): Pose {
        val ph = a.phase
        val m = if (a.mirror) -1.0 else 1.0
        val raw = when (a.anim) {
            Anim.IDLE -> if ((a.style == 1 && a.team == Team.THEM) || a.style == MISS_REACTION) handsOnHead() else if (a.team == Team.KEEPER) keeperReady(0.02 * sin(ph * 2 * PI)) else stand(0.04 * sin(ph * 2 * PI), 0.0)
            Anim.RUN -> run(ph)
            Anim.STRIKE -> strike(ph)
            Anim.HEADER -> header(ph)
            Anim.JUMP -> jump(ph)
            Anim.DIVE -> dive(ph)
            Anim.TACKLE -> tackle(ph)
            Anim.FALL -> fall(ph)
            Anim.CELEBRATE -> celebrate(ph, a.style)
        }
        // mirror and lean the whole body about the feet
        fun tr(p: Pair<Double, Double>) = rot(p.first * m, p.second, a.lean * m).let { it.first to it.second }
        return Pose(tr(raw.hip), tr(raw.neck), tr(raw.head), tr(raw.kneeL), tr(raw.footL), tr(raw.kneeR), tr(raw.footR), tr(raw.elbowL), tr(raw.handL), tr(raw.elbowR), tr(raw.handR))
    }

    /** A beaten defender after a goal: hands on the head, shoulders down. */
    private fun handsOnHead(): Pose {
        val hy = 0.93
        return Pose(0.0 to hy, 0.0 to hy + 0.53, 0.02 to hy + 0.7, -0.1 to hy * 0.5, -0.13 to 0.0, 0.1 to hy * 0.5, 0.13 to 0.0,
            -0.3 to hy + 0.68, -0.07 to hy + 0.8, 0.3 to hy + 0.68, 0.09 to hy + 0.8)
    }

    /** The keeper set on his line: knees bent wide, weight forward, hands out and open at hip height. */
    private fun keeperReady(bob: Double): Pose {
        val hy = 0.78 + bob
        return Pose(0.0 to hy, 0.04 to hy + 0.52, 0.06 to hy + 0.69, -0.26 to hy * 0.55, -0.3 to 0.0, 0.26 to hy * 0.55, 0.3 to 0.0,
            -0.34 to hy + 0.26, -0.42 to hy + 0.02, 0.34 to hy + 0.26, 0.42 to hy + 0.02)
    }

    private fun stand(bob: Double, crouch: Double): Pose {
        val hy = 0.95 - crouch + bob
        return Pose(0.0 to hy, 0.0 to hy + 0.55, 0.0 to hy + 0.73, -0.1 to hy * 0.5, -0.13 to 0.0, 0.1 to hy * 0.5, 0.13 to 0.0,
            -0.22 to hy + 0.3, -0.24 to hy + 0.05, 0.22 to hy + 0.3, 0.24 to hy + 0.05)
    }

    private fun run(ph: Double): Pose {
        val s = sin(ph * 2 * PI)
        val hy = 0.93 + 0.05 * abs(cos(ph * 2 * PI))
        return Pose(0.0 to hy, 0.05 to hy + 0.55, 0.07 to hy + 0.73,
            -0.08 + 0.18 * s to hy * 0.52, -0.1 + 0.36 * s to 0.05 + 0.12 * max(0.0, -s),
            0.08 - 0.18 * s to hy * 0.52, 0.1 - 0.36 * s to 0.05 + 0.12 * max(0.0, s),
            -0.2 - 0.12 * s to hy + 0.32, -0.18 - 0.25 * s to hy + 0.12, 0.2 + 0.12 * s to hy + 0.32, 0.18 + 0.25 * s to hy + 0.12)
    }

    private fun strike(ph: Double): Pose {
        // plant left, swing right leg: back (0..0.45), through (0.45..0.7), follow (0.7..1)
        val back = seg(ph, 0.0, 0.45); val through = seg(ph, 0.45, 0.75)
        val swing = -1.2 * back + 2.4 * through   // radians of the kicking leg about the hip
        val hy = 0.9
        val knee = rot(0.0, -0.45, swing * 0.8); val foot = rot(0.0, -0.9, swing)
        return Pose(0.0 to hy, -0.05 to hy + 0.53, -0.04 to hy + 0.71,
            -0.12 to hy * 0.5, -0.18 to 0.0, knee.first + 0.05 to hy + knee.second, foot.first + 0.05 to hy + foot.second,
            -0.4 to hy + 0.4, -0.55 to hy + 0.45, 0.3 to hy + 0.25, 0.45 to hy + 0.05)
    }

    private fun header(ph: Double): Pose {
        val up = sin(PI * ph) * 0.65
        val p = stand(0.0, 0.0)
        val nod = if (ph > 0.45 && ph < 0.6) 0.12 else 0.0
        return Pose(p.hip.first to p.hip.second + up, 0.02 to p.neck.second + up, 0.06 + nod to p.head.second + up - nod * 0.3,
            -0.1 to 0.6 + up, -0.12 to 0.25 + up, 0.12 to 0.55 + up, 0.15 to 0.2 + up,
            -0.35 to p.neck.second + up - 0.1, -0.45 to p.neck.second + up + 0.1, 0.35 to p.neck.second + up - 0.1, 0.45 to p.neck.second + up + 0.1)
    }

    private fun jump(ph: Double): Pose {
        val up = sin(PI * ph) * 0.45
        val p = stand(0.0, 0.0)
        return Pose(p.hip.first to p.hip.second + up, p.neck.first to p.neck.second + up, p.head.first to p.head.second + up,
            -0.1 to 0.5 + up, -0.12 to 0.08 + up, 0.1 to 0.5 + up, 0.12 to 0.08 + up,
            -0.25 to p.neck.second + up + 0.15, -0.28 to p.neck.second + up + 0.45, 0.25 to p.neck.second + up + 0.15, 0.28 to p.neck.second + up + 0.45)
    }

    private fun dive(ph: Double): Pose {
        // keeper dives to the right (mirror for left): body rotates towards horizontal and lifts
        val a = -1.25 * easeOut(min(1.0, ph * 1.6))
        val lift = sin(PI * min(1.0, ph * 1.3)) * 0.35
        val p = stand(0.0, 0.15)
        fun r(q: Pair<Double, Double>) = rot(q.first, q.second, a).let { it.first to it.second + lift }
        return Pose(r(p.hip), r(p.neck), r(p.head), r(-0.12 to 0.42), r(-0.2 to 0.0), r(0.12 to 0.42), r(0.18 to 0.02),
            r(0.18 to 1.6), r(0.22 to 2.0), r(-0.12 to 1.62), r(-0.1 to 2.02))
    }

    private fun tackle(ph: Double): Pose {
        // slide: drop low, lead leg forward
        val d = easeOut(min(1.0, ph * 2))
        val hy = 0.9 - 0.65 * d
        return Pose(0.0 to hy, -0.25 * d to hy + 0.5 - 0.1 * d, -0.32 * d to hy + 0.68 - 0.12 * d,
            0.35 * d to hy * 0.6 + 0.05, 0.75 * d + 0.1 to 0.05, -0.1 to hy * 0.5, -0.25 * d - 0.1 to 0.05,
            -0.4 * d - 0.2 to hy + 0.3, -0.55 * d - 0.25 to 0.1 + hy * 0.3, 0.2 to hy + 0.35, 0.3 to hy + 0.2)
    }

    private fun fall(ph: Double): Pose {
        val a = 1.4 * easeInOut(min(1.0, ph * 1.4))
        val drop = 0.2 * easeInOut(min(1.0, ph * 1.4))
        val p = stand(0.0, 0.0)
        fun r(q: Pair<Double, Double>) = rot(q.first, q.second - drop, a).let { it.first to max(0.0, it.second) }
        return Pose(r(p.hip), r(p.neck), r(p.head), r(p.kneeL), r(p.footL), r(p.kneeR), r(p.footR), r(-0.35 to 1.4), r(-0.5 to 1.6), r(0.35 to 1.3), r(0.5 to 1.5))
    }

    private fun celebrate(ph: Double, style: Int): Pose {
        val p = run(ph * 3 % 1.0)
        val wave = sin(ph * 12) * 0.08
        return when (style) {
            1 -> { // aeroplane: arms out wide, still running
                val tilt = sin(ph * 6) * 0.06
                Pose(p.hip, p.neck, p.head, p.kneeL, p.footL, p.kneeR, p.footR,
                    -0.42 to p.neck.second - 0.02 + tilt, -0.82 to p.neck.second + 0.02 + tilt, 0.42 to p.neck.second - 0.02 - tilt, 0.82 to p.neck.second + 0.02 - tilt)
            }
            2 -> { // knee slide: kneeling, leaning back, arms up and out
                val hy = 0.55
                Pose(0.0 to hy, 0.0 to hy + 0.55, 0.0 to hy + 0.73, -0.18 to 0.12, -0.55 to 0.06, 0.18 to 0.12, 0.55 to 0.06,
                    -0.32 to hy + 0.78, -0.48 + wave to hy + 1.15, 0.32 to hy + 0.78, 0.48 - wave to hy + 1.15)
            }
            3 -> { // fist pump: feet planted, one arm punching the air
                val s = stand(0.0, 0.05)
                val pump = abs(sin(ph * 10)) * 0.25
                Pose(s.hip, s.neck, s.head, s.kneeL, s.footL, s.kneeR, s.footR,
                    -0.22 to s.neck.second - 0.25, -0.12 to s.neck.second - 0.05, 0.25 to s.neck.second + 0.1 + pump * 0.5, 0.22 to s.neck.second + 0.4 + pump)
            }
            else -> Pose(p.hip, p.neck, p.head, p.kneeL, p.footL, p.kneeR, p.footR,
                -0.3 to p.neck.second + 0.25, -0.38 + wave to p.neck.second + 0.6, 0.3 to p.neck.second + 0.25, 0.38 - wave to p.neck.second + 0.6)
        }
    }
}
