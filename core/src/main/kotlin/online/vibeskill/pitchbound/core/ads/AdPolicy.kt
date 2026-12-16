package online.vibeskill.pitchbound.core.ads

import online.vibeskill.pitchbound.core.data.Tuning

/**
 * Decides when a capped interstitial may be shown (AdMob policy + the owner's ad-placement-ux rules).
 * It is only ever asked at a natural break: after a week is fully completed — never on launch or exit,
 * never during training choice, a match, a key moment, an event decision or the transfer window.
 * Pure logic so it can be unit tested; the app supplies the clock.
 */
class InterstitialPolicy(
    private val everyWeeks: Int,
    private val minSeconds: Int,
    private val graceWeeks: Int,
    private val maxPerSession: Int,
    private val firstSessionGraceSeconds: Int = 120,
    private val afterRewardedSeconds: Int = 30,
) {
    constructor(t: Tuning) : this(
        t.interstitialEveryWeeks, t.interstitialMinSeconds, t.interstitialGraceWeeks, t.interstitialMaxPerSession,
        t.interstitialFirstSessionGraceSeconds, t.interstitialAfterRewardedSeconds,
    )

    private var weeksSinceLast = 0
    private var lastShownAtMs: Long? = null
    private var shownThisSession = 0
    private var lastRewardedAtMs: Long? = null
    private var firstSessionStartMs: Long? = null

    /** Call once per app session. [firstEverSession] = no career existed before this launch. */
    fun onSessionStart(nowMs: Long, firstEverSession: Boolean) {
        shownThisSession = 0
        firstSessionStartMs = if (firstEverSession) nowMs else null
    }

    /** Call once per completed week. Returns true when an interstitial may be requested now. */
    fun onWeekCompleted(totalWeeksPlayed: Int, nowMs: Long, adsRemoved: Boolean): Boolean {
        weeksSinceLast++
        if (adsRemoved) return false
        if (totalWeeksPlayed < graceWeeks) return false
        firstSessionStartMs?.let { if (nowMs - it < firstSessionGraceSeconds * 1000L) return false }
        if (shownThisSession >= maxPerSession) return false
        if (weeksSinceLast < everyWeeks) return false
        lastShownAtMs?.let { if (nowMs - it < minSeconds * 1000L) return false }
        lastRewardedAtMs?.let { if (nowMs - it < afterRewardedSeconds * 1000L) return false }
        return true
    }

    /**
     * Whether an interstitial is worth keeping loaded right now. Loading one that can never be shown in
     * this session (cap reached, or a new player's first minutes) only lowers the show rate.
     */
    fun mayLoad(nowMs: Long): Boolean {
        if (shownThisSession >= maxPerSession) return false
        firstSessionStartMs?.let { if (nowMs - it < (firstSessionGraceSeconds - 30).coerceAtLeast(0) * 1000L) return false }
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
