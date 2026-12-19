package online.vibeskill.pitchbound.ads

import android.app.Activity
import android.content.Context
import android.os.Bundle
import com.google.ads.mediation.admob.AdMobAdapter
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import online.vibeskill.pitchbound.analytics.Analytics
import online.vibeskill.pitchbound.data.AgePrefs
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google Mobile Ads + UMP consent, following the call order in Google's docs:
 * requestConsentInfoUpdate on every launch -> loadAndShowConsentFormIfRequired -> canRequestAds -> initialize.
 */
class AdMobGateway(
    context: Context,
    private val rewardedUnitId: String,
    private val interstitialUnitId: String,
    private val bannerUnitId: String = "",
) : AdGateway {
    override val bannerReady = MutableStateFlow(false)

    override fun bannerView(context: Context, widthDp: Int): android.view.View? {
        if (!sdkReady || bannerUnitId.isBlank() || lastAge == AgePrefs.Group.CHILD) return null
        return runCatching {
            com.google.android.gms.ads.AdView(context).apply {
                adUnitId = bannerUnitId
                setAdSize(com.google.android.gms.ads.AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
                loadAd(request())
            }
        }.getOrNull()
    }
    private val appContext = context.applicationContext
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val initStarted = AtomicBoolean(false)
    private var sdkReady = false

    override val rewardedReady = MutableStateFlow(false)
    override val privacyOptionsRequired = MutableStateFlow(false)

    private var rewarded: RewardedAd? = null
    private var interstitial: InterstitialAd? = null
    private var rewardedLoading = false
    private var interstitialLoading = false
    private var rewardedRetryAt = 0L
    private var interstitialRetryAt = 0L
    private var interstitialLoadedAt = 0L

    private var nonPersonalized = true

    private var lastAge = AgePrefs.Group.ADULT
    private var interstitialWanted = false
    override var consentTestEea = false

    override fun setInterstitialWanted(wanted: Boolean) {
        interstitialWanted = wanted
        if (wanted) loadInterstitial()
    }

    override fun start(activity: Activity, ageGroup: AgePrefs.Group) {
        lastAge = ageGroup
        // Set before any request. The game targets 13+, so ADULT is used: not child-directed, max rating T,
        // personalised only with consent. CHILD/TEEN handling is kept for a future mixed-audience build.
        val childDirected = ageGroup == AgePrefs.Group.CHILD
        nonPersonalized = ageGroup != AgePrefs.Group.ADULT
        val conf = MobileAds.getRequestConfiguration().toBuilder()
        if (childDirected) {
            conf.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
        } else {
            conf.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
        }
        MobileAds.setRequestConfiguration(conf.build())
        val pb = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(childDirected)
        if (consentTestEea) pb.setConsentDebugSettings(
            ConsentDebugSettings.Builder(appContext).setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA).build(),
        )
        val params = pb.build()
        consent.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { err ->
                if (err != null) Log.w(TAG, "Consent form: ${err.errorCode} ${err.message}")
                updatePrivacyFlag()
                initIfAllowed()
            }
        }, { err ->
            Log.w(TAG, "Consent info update failed: ${err.errorCode} ${err.message}")
            initIfAllowed() // SDK falls back to the previous session's consent status
        })
        // a previous session may already allow ads: start in parallel
        initIfAllowed()
    }

    override fun onNetworkAvailable(activity: Activity) {
        if (!initStarted.get()) { start(activity, lastAge); return }
        rewardedRetryAt = 0L; interstitialRetryAt = 0L
        loadRewarded(); loadInterstitial()
    }

    private fun updatePrivacyFlag() {
        privacyOptionsRequired.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun initIfAllowed() {
        if (!consent.canRequestAds()) return
        if (!initStarted.compareAndSet(false, true)) return
        MobileAds.initialize(appContext) {
            sdkReady = true
            bannerReady.value = bannerUnitId.isNotBlank()
            loadRewarded(); loadInterstitial()
        }
    }

    private fun request(): AdRequest {
        val b = AdRequest.Builder()
        if (nonPersonalized) b.addNetworkExtrasBundle(AdMobAdapter::class.java, Bundle().apply { putString("npa", "1") })
        return b.build()
    }

    private fun loadRewarded() {
        if (!sdkReady || rewarded != null || rewardedLoading || SystemClock.elapsedRealtime() < rewardedRetryAt) return
        rewardedLoading = true
        RewardedAd.load(appContext, rewardedUnitId, request(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewardedLoading = false
                ad.setOnPaidEventListener { v -> Analytics.log(Analytics.AD_REVENUE, "format" to "rewarded", "micros" to v.valueMicros, "currency" to v.currencyCode, "precision" to v.precisionType) }
                rewarded = ad; rewardedReady.value = true
            }
            override fun onAdFailedToLoad(e: LoadAdError) {
                rewardedLoading = false; rewardedReady.value = false
                rewardedRetryAt = SystemClock.elapsedRealtime() + 30_000
                Log.i(TAG, "Rewarded load failed: ${e.code} ${e.message}")
            }
        })
    }

    private fun loadInterstitial() {
        if (!interstitialWanted) return
        if (!sdkReady || interstitialLoading || SystemClock.elapsedRealtime() < interstitialRetryAt) return
        if (interstitial != null && SystemClock.elapsedRealtime() - interstitialLoadedAt < 55 * 60_000) return
        interstitial = null
        interstitialLoading = true
        InterstitialAd.load(appContext, interstitialUnitId, request(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitialLoading = false
                ad.setOnPaidEventListener { v -> Analytics.log(Analytics.AD_REVENUE, "format" to "interstitial", "micros" to v.valueMicros, "currency" to v.currencyCode, "precision" to v.precisionType) }
                interstitial = ad; interstitialLoadedAt = SystemClock.elapsedRealtime()
            }
            override fun onAdFailedToLoad(e: LoadAdError) {
                interstitialLoading = false
                interstitialRetryAt = SystemClock.elapsedRealtime() + 60_000
                Log.i(TAG, "Interstitial load failed: ${e.code} ${e.message}")
            }
        })
    }

    override fun showRewarded(activity: Activity, onEarned: () -> Unit, onFinished: (Boolean) -> Unit) {
        val ad = rewarded
        if (ad == null) { loadRewarded(); onFinished(false); return }
        rewarded = null; rewardedReady.value = false
        val finished = AtomicBoolean(false)
        val earned = AtomicBoolean(false)
        fun finish(shown: Boolean) { if (finished.compareAndSet(false, true)) { onFinished(shown); loadRewarded() } }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish(true)
            override fun onAdFailedToShowFullScreenContent(e: AdError) { Log.i(TAG, "Rewarded show failed: ${e.code}"); finish(false) }
        }
        ad.show(activity) { if (earned.compareAndSet(false, true)) onEarned() }
    }

    override fun showInterstitial(activity: Activity, onFinished: (Boolean) -> Unit) {
        val ad = interstitial
        if (ad == null || SystemClock.elapsedRealtime() - interstitialLoadedAt > 55 * 60_000) { interstitial = null; loadInterstitial(); onFinished(false); return }
        interstitial = null
        val finished = AtomicBoolean(false)
        fun finish(shown: Boolean) { if (finished.compareAndSet(false, true)) { onFinished(shown); loadInterstitial() } }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish(true)
            override fun onAdFailedToShowFullScreenContent(e: AdError) = finish(false)
        }
        ad.show(activity)
    }

    override fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { err ->
            if (err != null) Log.w(TAG, "Privacy options: ${err.message}")
            updatePrivacyFlag()
            initIfAllowed()
        }
    }

    private companion object { const val TAG = "AdMobGateway" }
}
