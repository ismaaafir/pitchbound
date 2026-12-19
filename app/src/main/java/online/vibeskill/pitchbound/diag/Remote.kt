package online.vibeskill.pitchbound.diag

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Remote settings without any SDK: a small JSON file in the public repo (config/remote.json on main),
 * fetched over HTTPS at start and used from the NEXT launch, so caps never change in the middle of a
 * session. Offline or on any error the last good copy (or the built-in defaults) is used. Nothing here may
 * throw into the game. Crashes: Google Play's Android vitals records them; CrashLog keeps a local copy.
 */
object Remote {
    private const val TAG = "PitchboundRemote"
    private const val URL_CONFIG = "https://raw.githubusercontent.com/ismaaafir/pitchbound/main/config/remote.json"
    private const val PREFS = "remote"
    @Volatile private var values: JSONObject = JSONObject()

    fun start(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        values = runCatching { JSONObject(prefs.getString("json", "{}") ?: "{}") }.getOrDefault(JSONObject())
        CrashLog.drain(context) { text -> Log.w(TAG, "crash from an earlier run:\n" + text.take(2000)) }
        thread(name = "remote-config", isDaemon = true) {
            runCatching {
                val c = URL(URL_CONFIG).openConnection() as HttpURLConnection
                c.connectTimeout = 5000; c.readTimeout = 5000; c.useCaches = false
                try {
                    if (c.responseCode == 200) {
                        val text = c.inputStream.bufferedReader().use { it.readText().take(16_000) }
                        JSONObject(text) // must parse before it is kept
                        prefs.edit().putString("json", text).apply()
                    }
                } finally { c.disconnect() }
            }.onFailure { Log.i(TAG, "remote config not fetched: ${it.javaClass.simpleName}") }
        }
    }

    fun log(message: String) { Log.i(TAG, message) }

    fun long(key: String): Long? =
        (runCatching { if (values.has(key)) values.getLong(key) else null }.getOrNull()) ?: (RemoteKeys.DEFAULTS[key] as? Long)

    fun bool(key: String): Boolean? =
        (runCatching { if (values.has(key)) values.getBoolean(key) else null }.getOrNull()) ?: (RemoteKeys.DEFAULTS[key] as? Boolean)
}

/** Keys of config/remote.json (the owner can change the file on GitHub without an app update). */
object RemoteKeys {
    const val INTERSTITIAL_MIN_SECONDS = "interstitial_min_seconds"
    const val INTERSTITIAL_MAX_PER_SESSION = "interstitial_max_per_session"
    const val INTERSTITIAL_FIRST_SESSION_GRACE = "interstitial_first_session_grace_seconds"
    const val INTERSTITIAL_AFTER_REWARDED = "interstitial_after_rewarded_seconds"
    const val INTERSTITIAL_EVERY_WEEKS = "interstitial_every_weeks"
    const val REMOVE_ADS_IAP = "remove_interstitials_iap_enabled"
    const val BANNER_ENABLED = "banner_enabled"

    // Same values as tuning.json, so the game behaves identically with or without the file.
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
