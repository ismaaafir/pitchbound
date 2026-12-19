package online.vibeskill.pitchbound.diag

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import online.vibeskill.pitchbound.BuildConfig

/**
 * Thin, failure-proof wrapper. Builds without google-services.json (tests, local) never touch Firebase.
 * Nothing here may throw into the game: every call is guarded.
 */
object Fb {
    private const val TAG = "PitchboundFb"
    private val enabled: Boolean get() = BuildConfig.HAS_FIREBASE

    private fun ready(context: Context): Boolean =
        enabled && runCatching { FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null }.getOrDefault(false)

    fun start(context: Context) {
        if (!ready(context)) return
        runCatching {
            val c = FirebaseCrashlytics.getInstance()
            c.isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
            CrashLog.drain(context) { text -> c.recordException(EarlierCrash(text)) }
        }.onFailure { Log.w(TAG, "crashlytics", it) }
        runCatching {
            val rc = FirebaseRemoteConfig.getInstance()
            rc.setConfigSettingsAsync(FirebaseRemoteConfigSettings.Builder().setMinimumFetchIntervalInSeconds(if (BuildConfig.DEBUG) 0 else 3600).build())
            rc.setDefaultsAsync(RemoteKeys.DEFAULTS)
            // Values fetched now are activated on the NEXT launch, so caps never change in the middle of a session.
            rc.fetch().addOnCompleteListener { /* activated at next start */ }
            rc.activate()
        }.onFailure { Log.w(TAG, "remote config", it) }
    }

    fun log(message: String) { if (enabled) runCatching { FirebaseCrashlytics.getInstance().log(message) } }

    fun long(key: String): Long? =
        if (!enabled) null else runCatching { FirebaseRemoteConfig.getInstance().getLong(key) }.getOrNull()

    fun bool(key: String): Boolean? =
        if (!enabled) null else runCatching { FirebaseRemoteConfig.getInstance().getBoolean(key) }.getOrNull()

    private class EarlierCrash(text: String) : RuntimeException("Crash saved by CrashLog before Crashlytics started:\n" + text.take(8000))
}

/** Remote-config keys (owner can change them in the Firebase console without an update). */
object RemoteKeys {
    const val INTERSTITIAL_MIN_SECONDS = "interstitial_min_seconds"
    const val INTERSTITIAL_MAX_PER_SESSION = "interstitial_max_per_session"
    const val INTERSTITIAL_FIRST_SESSION_GRACE = "interstitial_first_session_grace_seconds"
    const val INTERSTITIAL_AFTER_REWARDED = "interstitial_after_rewarded_seconds"
    const val INTERSTITIAL_EVERY_WEEKS = "interstitial_every_weeks"
    const val REMOVE_ADS_IAP = "remove_interstitials_iap_enabled"
    const val BANNER_ENABLED = "banner_enabled"

    // Same values as tuning.json, so the game behaves identically with or without Firebase.
    val DEFAULTS: Map<String, Any> = mapOf(
        INTERSTITIAL_MIN_SECONDS to 100L,
        INTERSTITIAL_MAX_PER_SESSION to 5L,
        INTERSTITIAL_FIRST_SESSION_GRACE to 120L,
        INTERSTITIAL_AFTER_REWARDED to 30L,
        INTERSTITIAL_EVERY_WEEKS to 3L,
        REMOVE_ADS_IAP to false,
        BANNER_ENABLED to true,
    )
}
