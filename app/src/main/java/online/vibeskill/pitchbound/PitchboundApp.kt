package online.vibeskill.pitchbound

import android.app.Application
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.ads.AdGateway
import online.vibeskill.pitchbound.ads.AdMobGateway
import online.vibeskill.pitchbound.ads.NoAdsGateway
import online.vibeskill.pitchbound.data.AgePrefs
import online.vibeskill.pitchbound.data.Connectivity

class PitchboundApp : Application() {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        // First line of our code in the process: from here on every crash is written down.
        online.vibeskill.pitchbound.diag.CrashLog.install(base, BuildConfig.VERSION_NAME)
    }

    override fun onCreate() {
        super.onCreate()
        online.vibeskill.pitchbound.ui.scene.SpriteBank.init(this)
        // weak phones get a lighter crowd so the moment stays smooth
        runCatching {
            val am = getSystemService(android.app.ActivityManager::class.java)
            val mem = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            online.vibeskill.pitchbound.core.scene.SceneRenderer.detail = when {
                am.isLowRamDevice || mem.totalMem < 2_200_000_000L -> 0.6
                mem.totalMem < 3_300_000_000L -> 0.8
                else -> 1.0
            }
        }
        online.vibeskill.pitchbound.diag.Remote.start(this)
        // In-game language: Turkish, Portuguese, Spanish, Indonesian (0.3.0); French, Italian, German, Vietnamese (1.0.0). Others: English.
        Tr.load(resources.configuration.locales[0].language)
        online.vibeskill.pitchbound.audio.Sfx.init(this)
    }

    /** One connectivity watcher for the whole process (the game plays offline; ads only show online). */
    val connectivity: Connectivity by lazy { Connectivity(this) }
    val agePrefs: AgePrefs by lazy { AgePrefs(this) }
    /** "Remove interstitials" purchase; dormant unless the remote flag turns it on. */
    val removeInterstitials by lazy { online.vibeskill.pitchbound.billing.RemoveInterstitials(this) }

    /** One ad adapter for the whole process, so preloaded ads survive activity recreation. */
    val ads: AdGateway by lazy {
        if (BuildConfig.DEBUG && underInstrumentation()) NoAdsGateway(showOffers = true) // UI tests: no ads are ever shown; offers keep their normal look for store screenshots
        else AdMobGateway(this, BuildConfig.ADMOB_REWARDED_ID, BuildConfig.ADMOB_INTERSTITIAL_ID,
            if (online.vibeskill.pitchbound.diag.Remote.bool(online.vibeskill.pitchbound.diag.RemoteKeys.BANNER_ENABLED) == false) "" else BuildConfig.ADMOB_BANNER_ID)
    }

    private fun underInstrumentation(): Boolean =
        runCatching { Class.forName("androidx.test.platform.app.InstrumentationRegistry"); true }.getOrDefault(false)
}
