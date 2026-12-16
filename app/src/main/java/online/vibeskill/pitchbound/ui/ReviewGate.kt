package online.vibeskill.pitchbound.ui

import android.content.Context
import java.util.concurrent.TimeUnit

/**
 * When the Play in-app review sheet may appear (owner rules, relaunch brief):
 *  - only after a positive beat (the view model decides what counts: first goal of a session, a promotion, an award);
 *  - never on the first day after install, never within 2 minutes of an ad, never offline;
 *  - at most once every 30 days and 3 times in total (Play also applies its own quota).
 * No pre-prompt and no reward: the system sheet is shown directly.
 */
class ReviewGate(context: Context) {
    private val prefs = context.getSharedPreferences("pb_review", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains("first_seen")) prefs.edit().putLong("first_seen", System.currentTimeMillis()).apply()
    }

    /** Null = may ask now; otherwise a short reason for analytics. */
    fun blockReason(nowWallMs: Long, nowElapsedMs: Long, lastAdElapsedMs: Long, online: Boolean): String? {
        val firstSeen = prefs.getLong("first_seen", nowWallMs)
        val asked = prefs.getInt("count", 0)
        val last = prefs.getLong("last_asked", 0L)
        // 0.3.0 asked once with the old rule; count that ask too
        val legacy = if (prefs.getBoolean("asked", false) && asked == 0) 1 else 0
        return when {
            !online -> "offline"
            nowWallMs - firstSeen < TimeUnit.HOURS.toMillis(20) -> "day1"
            lastAdElapsedMs > 0 && nowElapsedMs - lastAdElapsedMs < 120_000 -> "after_ad"
            asked + legacy >= 3 -> "max"
            last > 0 && nowWallMs - last < TimeUnit.DAYS.toMillis(30) -> "recent"
            else -> null
        }
    }

    fun markAsked(nowWallMs: Long) {
        prefs.edit().putInt("count", prefs.getInt("count", 0) + 1).putLong("last_asked", nowWallMs).apply()
    }
}
