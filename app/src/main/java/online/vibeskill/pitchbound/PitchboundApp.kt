package online.vibeskill.pitchbound

import android.app.Application
import online.vibeskill.pitchbound.ads.AdGateway
import online.vibeskill.pitchbound.ads.AdMobGateway
import online.vibeskill.pitchbound.ads.NoAdsGateway
import online.vibeskill.pitchbound.data.AgePrefs
import online.vibeskill.pitchbound.data.Connectivity

class PitchboundApp : Application() {
    /** Internet is required to play (owner decision); one watcher for the whole process. */
    val connectivity: Connectivity by lazy { Connectivity(this) }
    val agePrefs: AgePrefs by lazy { AgePrefs(this) }

    /** One ad adapter for the whole process, so preloaded ads survive activity recreation. */
    val ads: AdGateway by lazy {
        if (BuildConfig.DEBUG && underInstrumentation()) NoAdsGateway(showOffers = true) // UI tests: no ads are ever shown; offers keep their normal look for store screenshots
        else AdMobGateway(this, BuildConfig.ADMOB_REWARDED_ID, BuildConfig.ADMOB_INTERSTITIAL_ID)
    }

    private fun underInstrumentation(): Boolean =
        runCatching { Class.forName("androidx.test.platform.app.InstrumentationRegistry"); true }.getOrDefault(false)
}
