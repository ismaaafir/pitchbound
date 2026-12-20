package online.vibeskill.pitchbound.core.scene

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * What the player did with their finger on the pitch.
 * [targetX] across the goal mouth: -1 = left post, 0 = centre, 1 = right post (beyond ±1 = wide).
 * [targetY] height: 0 = on the ground, 1 = under the bar (above 1 = over).
 * [power] 0..1 from holding; [curve] -1..1 from the sideways flick at release.
 */
data class ShotInput(val targetX: Double, val targetY: Double, val power: Double, val curve: Double,
    /** 0..1: how far the defenders have closed in while the player aimed (open play only). */
    val pressure: Double = 0.0) {
    companion object {
        /** No input at all (the player tapped "shoot without aiming"). */
        val NONE = ShotInput(0.0, 0.35, 0.6, 0.0)
    }
}

/**
 * Turns the player's input into a quality score -1..1, which moves the moment's odds by up to
 * ±30 points (see CareerEngine.aimedOdds). Pure and deterministic, so the live odds on screen,
 * the resolved odds and the tests all use the same numbers.
 */
object ShotModel {
    /** Ideal power band for each kind of moment. */
    fun powerBand(kind: String, assist: Boolean): ClosedFloatingPointRange<Double> = when {
        assist -> 0.35..0.65
        kind == "penalty" -> 0.55..0.82
        kind == "free_kick" -> 0.55..0.8
        kind == "shot" -> 0.5..0.85
        kind == "volley" -> 0.45..0.75
        kind == "rebound" -> 0.3..0.7
        kind == "header" -> 0.4..0.8
        kind == "dribble" -> 0.45..0.8
        kind == "two_v_one" -> 0.45..0.8
        kind == "pass" -> 0.5..0.85
        else -> 0.4..0.8
    }

    /** Whether the moment uses aiming at the goal (passes and tackles don't). */
    fun aims(kind: String, assist: Boolean, defensive: Boolean): Boolean = !assist && !defensive

    /** Whether the moment wants curve (free kicks must bend round the wall). */
    fun wantsCurve(kind: String) = kind == "free_kick"

    /**
     * Where the keeper is leaning before this moment (-1 left .. 1 right), from the moment's key, so the picture,
     * the live odds and the result agree. Beating him to the other corner is worth a lot; shooting where he
     * already stands is not.
     */
    fun keeperLean(key: String): Double = doubleArrayOf(-0.8, -0.5, 0.0, 0.5, 0.8, -0.65, 0.65)[(key.hashCode() and 0x7fffffff) % 7]

    fun aimScore(x: Double, y: Double, lean: Double = 0.0): Double {
        val ax = abs(x)
        if (ax > 1.0 || y > 1.0) return -1.0                 // wide or over
        val beat = if (ax > 0.3 && lean != 0.0) (if (x * lean < 0) 0.35 else -0.35) * abs(lean) else 0.0
        // the keeper covers the middle; the best spots are inside the posts, low or high
        val side = when {
            ax < 0.25 -> -0.6 + ax * 1.6                     // straight at the keeper
            ax < 0.88 -> -0.2 + (ax - 0.25) / 0.63 * 1.2     // the further from him, the better
            else -> 1.0 - (ax - 0.88) / 0.12 * 0.9           // too close to the post is risky
        }
        val height = when {
            y < 0.25 -> 0.25                                  // low is good
            y > 0.8 -> 0.3 - (y - 0.8) / 0.2 * 0.6            // top corner, with a risk of going over
            else -> 0.0
        }
        return (side + height + beat).coerceIn(-1.0, 1.0)
    }

    fun powerScore(power: Double, band: ClosedFloatingPointRange<Double>): Double = when {
        power < band.start -> -min(1.0, (band.start - power) / 0.3)
        power > band.endInclusive -> -min(1.0, (power - band.endInclusive) / 0.15)
        else -> 1.0 - abs(power - (band.start + band.endInclusive) / 2) / ((band.endInclusive - band.start) / 2) * 0.4
    }

    fun curveScore(curve: Double, kind: String): Double {
        val c = abs(curve)
        return if (wantsCurve(kind)) when {
            c < 0.25 -> -0.6 + c * 2                          // straight into the wall
            c <= 0.85 -> 1.0
            else -> 1.0 - (c - 0.85) * 6
        } else -c * 0.4                                       // a little swerve costs a little
    }

    /** Quality -1..1 for the input. Defensive moments are decided by the call alone (0). */
    /** Set pieces give you time; everything else is closed down if you wait. */
    fun pressured(kind: String) = kind != "penalty" && kind != "free_kick"

    /** Pressure after [ms] of aiming: none for the first 3 s, full at 7 s. */
    fun pressureAt(kind: String, ms: Long): Double = if (!pressured(kind)) 0.0 else ((ms - 3000) / 4000.0).coerceIn(0.0, 1.0)

    fun quality(kind: String, assist: Boolean, defensive: Boolean, input: ShotInput, lean: Double = 0.0): Double =
        (rawQuality(kind, assist, defensive, input, lean) - 0.4 * input.pressure).coerceIn(-1.0, 1.0)

    private fun rawQuality(kind: String, assist: Boolean, defensive: Boolean, input: ShotInput, lean: Double): Double {
        // defending: the timing score (0..1) rides in power; a clean tap is worth +0.75, a lunge −0.75
        if (defensive) return ((input.power - 0.5) * 1.5).coerceIn(-0.75, 0.75)
        val band = powerBand(kind, assist)
        val p = powerScore(input.power, band)
        if (!aims(kind, assist, defensive)) return (p * 0.8).coerceIn(-1.0, 1.0)
        val a = aimScore(input.targetX, input.targetY, if (kind == "header" || kind == "volley") lean * 0.5 else lean)
        val c = curveScore(input.curve, kind)
        val q = if (wantsCurve(kind)) 0.45 * a + 0.25 * p + 0.30 * c else 0.6 * a + 0.3 * p + 0.1 * c
        // aiming off target is a miss in the making whatever the power
        return (if (a <= -1.0) min(q, -0.8) else q).coerceIn(-1.0, 1.0)
    }

    /** Where the ball really goes: a small error that grows with power outside the band. */
    fun landing(input: ShotInput, kind: String, assist: Boolean, jitter: Double): Pair<Double, Double> {
        val band = powerBand(kind, assist)
        val over = max(0.0, input.power - band.endInclusive)
        return (input.targetX + input.curve * 0.15 + jitter * 0.05) to (input.targetY + over * 1.5)
    }
}
