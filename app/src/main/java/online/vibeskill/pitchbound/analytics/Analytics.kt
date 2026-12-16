package online.vibeskill.pitchbound.analytics

import android.util.Log

/**
 * Analytics adapter. Events carry game facts only — never the player's typed name or any
 * device identifier. The default sink writes to Logcat; swap in Firebase Analytics or another
 * provider by implementing [AnalyticsSink] once a google-services.json exists.
 */
interface AnalyticsSink { fun log(event: String, params: Map<String, Any>) }

object LogcatSink : AnalyticsSink {
    override fun log(event: String, params: Map<String, Any>) { Log.i("PitchboundEvent", "$event $params") }
}

object Analytics {
    @Volatile var sink: AnalyticsSink = LogcatSink

    fun log(event: String, vararg params: Pair<String, Any>) = sink.log(event, params.toMap())

    // Event names, kept in one place (see docs/05-analytics-events.md).
    const val FIRST_LAUNCH = "first_launch"
    const val CAREER_START = "career_start"
    const val TUTORIAL_COMPLETE = "tutorial_complete"
    const val TRAINING = "training_choice"
    const val MATCH_PLAYED = "match_played"
    const val KEY_MOMENT = "key_moment"
    const val KEY_MOMENT_REPLAY = "key_moment_replay"
    const val REVIEW_SKIPPED = "review_prompt_skipped"
    const val EVENT_CHOICE = "event_choice"
    const val WEEK_COMPLETE = "week_complete"
    const val UPGRADE = "upgrade_bought"
    const val SEASON_END = "season_end"
    const val TRANSFER = "transfer_accepted"
    const val RETIRED = "career_retired"
    const val SESSION_START = "session_start"
    const val REWARDED_OFFERED = "rewarded_offered"
    const val REWARDED_STARTED = "rewarded_started"
    const val REWARDED_EARNED = "rewarded_earned"
    const val REWARDED_UNAVAILABLE = "rewarded_unavailable"
    const val REWARDED_DISMISSED = "rewarded_dismissed"
    const val INTERSTITIAL_SHOWN = "interstitial_shown"
    const val AD_REVENUE = "ad_revenue"
    const val SAVE_RECOVERED = "save_recovered"
    const val SAVE_DAMAGED = "save_damaged"
    const val CONNECTION_GATE = "offline_play"
    const val REVIEW_PROMPT = "review_prompt"
    const val AGE_SCREEN = "age_screen_answered"
}
