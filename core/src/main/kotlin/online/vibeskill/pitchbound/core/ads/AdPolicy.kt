package online.vibeskill.pitchbound.core.ads

import online.vibeskill.pitchbound.core.data.Tuning

/**
 * Decides when a capped interstitial may be shown. It is only ever asked at a natural break:
 * after a week is fully completed (never during training choice, a match, a key moment or an event).
 * Pure logic so it can be unit tested; the app supplies the clock.
 */
class InterstitialPolicy(
    private val everyWeeks: Int,
    private val minSeconds: Int,
    private val graceWeeks: Int,
    private val maxPerSession: Int,
) {
    constructor(t: Tuning) : this(t.interstitialEveryWeeks, t.interstitialMinSeconds, t.interstitialGraceWeeks, t.interstitialMaxPerSession)

    private var weeksSinceLast = 0
    private var lastShownAtMs: Long? = null
    private var shownThisSession = 0
    private var lastRewardedAtMs: Long? = null

    /** Call once per completed week. Returns true when an interstitial may be requested now. */
    fun onWeekCompleted(totalWeeksPlayed: Int, nowMs: Long, adsRemoved: Boolean): Boolean {
        weeksSinceLast++
        if (adsRemoved) return false
        if (totalWeeksPlayed < graceWeeks) return false
        if (shownThisSession >= maxPerSession) return false
        if (weeksSinceLast < everyWeeks) return false
        lastShownAtMs?.let { if (nowMs - it < minSeconds * 1000L) return false }
        lastRewardedAtMs?.let { if (nowMs - it < 60_000L) return false }
        return true
    }

    /** The app reports that an interstitial actually appeared. */
    fun onInterstitialShown(nowMs: Long) {
        weeksSinceLast = 0
        lastShownAtMs = nowMs
        shownThisSession++
    }

    fun onRewardedShown(nowMs: Long) { lastRewardedAtMs = nowMs }
}
