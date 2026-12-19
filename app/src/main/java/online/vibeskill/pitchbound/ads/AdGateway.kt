package online.vibeskill.pitchbound.ads

import android.app.Activity
import online.vibeskill.pitchbound.data.AgePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Everything the game knows about ads. The career rules never call an ad SDK; the UI asks this
 * adapter and the engine grants rewards through an idempotent token. Swap implementations for
 * tests, an ad-free build, or a different network.
 */
interface AdGateway {
    val rewardedReady: StateFlow<Boolean>
    val privacyOptionsRequired: StateFlow<Boolean>

    /**
     * Runs consent first (UMP), then initialises the SDK and preloads. Never blocks the game.
     * [ageGroup] comes from the neutral age screen and must be known before any ad request.
     */
    fun start(activity: Activity, ageGroup: AgePrefs.Group)

    /**
     * Shows a rewarded ad. [onEarned] may be called at most once per show; [onFinished] is always
     * called exactly once (shown and closed, failed to show, or not loaded).
     */
    fun showRewarded(activity: Activity, onEarned: () -> Unit, onFinished: (shown: Boolean) -> Unit)

    /** Shows an interstitial if one is loaded; otherwise calls [onFinished] (false) straight away. */
    fun showInterstitial(activity: Activity, onFinished: (shown: Boolean) -> Unit)

    fun showPrivacyOptions(activity: Activity)

    /** Called when a validated connection appears (game start included). Retries consent/init and preloads. */
    fun onNetworkAvailable(activity: Activity) {}

    /** Pacing hint from the game: keep an interstitial loaded only while one could still be shown this session. */
    fun setInterstitialWanted(wanted: Boolean) {}

    /** True once a banner may be shown (SDK ready, consent allows ads). Banners go only on table and stats screens. */
    val bannerReady: StateFlow<Boolean> get() = MutableStateFlow(false)

    /** A loaded adaptive banner view for [widthDp], or null. */
    fun bannerView(context: android.content.Context, widthDp: Int): android.view.View? = null

    /** Store/CI testing only: ask UMP for the EEA consent form (honoured on test devices such as emulators). */
    var consentTestEea: Boolean
        get() = false
        set(_) {}
}

/** For tests and screenshot builds: no ads, nothing ever blocks. */
/** No ads at all. [showOffers] = true keeps the reward buttons in their normal "watch a video" look (UI tests and
 *  store screenshots); pressing one still delivers nothing, so the game is proven to run without ads. */
class NoAdsGateway(showOffers: Boolean = false) : AdGateway {
    override val rewardedReady = MutableStateFlow(showOffers)
    override val privacyOptionsRequired = MutableStateFlow(false)
    override fun start(activity: Activity, ageGroup: AgePrefs.Group) {}
    override fun showRewarded(activity: Activity, onEarned: () -> Unit, onFinished: (Boolean) -> Unit) = onFinished(false)
    override fun showInterstitial(activity: Activity, onFinished: (Boolean) -> Unit) = onFinished(false)
    override fun showPrivacyOptions(activity: Activity) {}
}
