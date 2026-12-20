package online.vibeskill.pitchbound.ui

import online.vibeskill.pitchbound.core.i18n.Tr

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.vibeskill.pitchbound.ads.AdGateway
import online.vibeskill.pitchbound.analytics.Analytics
import online.vibeskill.pitchbound.core.model.GameState
import online.vibeskill.pitchbound.core.model.Phase
import online.vibeskill.pitchbound.core.model.Attr
import online.vibeskill.pitchbound.data.AgePrefs
import online.vibeskill.pitchbound.data.Connectivity
import online.vibeskill.pitchbound.ui.screens.*
import online.vibeskill.pitchbound.ui.theme.Pb

private enum class Tab(val label: String, val icon: TabIconKind) { WEEK(Tr.t("Week"), TabIconKind.BALL), UPGRADES(Tr.t("Shop"), TabIconKind.BAG), CAREER(Tr.t("Career"), TabIconKind.TROPHY), LEAGUE(Tr.t("League"), TabIconKind.TABLE), PHONE(Tr.t("Phone"), TabIconKind.PHONE) }

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun PitchboundRoot(vm: GameViewModel, ads: AdGateway, connectivity: Connectivity, agePrefs: AgePrefs) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val online by connectivity.online.collectAsStateWithLifecycle()
    val rewardedReady by ads.rewardedReady.collectAsStateWithLifecycle()
    val privacyRequired by ads.privacyOptionsRequired.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val activity = LocalContext.current as Activity

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) {
        vm.interstitialRequests.collect {
            ads.showInterstitial(activity) { shown -> if (shown) vm.onInterstitialShown() }
        }
    }
    val onlineNow by rememberUpdatedState(online)
    // In-app review (Play API): only after a positive beat, from day 2 on, never right after an ad, no pre-prompt, no reward.
    val reviewGate = remember { ReviewGate(activity) }
    LaunchedEffect(Unit) {
        vm.reviewRequests.collect {
            val now = android.os.SystemClock.elapsedRealtime()
            val why = reviewGate.blockReason(System.currentTimeMillis(), now, vm.lastAdAtMs, onlineNow)
            if (why != null) { Analytics.log(Analytics.REVIEW_SKIPPED, "why" to why); return@collect }
            kotlinx.coroutines.delay(1_500) // let the goal / promotion screen land first
            reviewGate.markAsked(System.currentTimeMillis())
            Analytics.log(Analytics.REVIEW_PROMPT)
            runCatching {
                val mgr = com.google.android.play.core.review.ReviewManagerFactory.create(activity)
                mgr.requestReviewFlow().addOnCompleteListener { t -> if (t.isSuccessful) mgr.launchReviewFlow(activity, t.result) }
            }
        }
    }
    val wantInterstitial by vm.interstitialWanted.collectAsStateWithLifecycle()
    LaunchedEffect(wantInterstitial) { ads.setInterstitialWanted(wantInterstitial) }
    // Offline play (0.2.0): the game never blocks on the network. Ads simply aren't offered while offline,
    // and the ad SDK is (re)started as soon as a connection is back.
    LaunchedEffect(online) {
        if (!online) Analytics.log(Analytics.CONNECTION_GATE) else ads.onNetworkAvailable(activity)
    }
    // Audience is 13+ (owner decision, 5 Nov 2026): no age screen. Ads start at once with teen-safe content
    // (max rating T, not child-directed); personalised ads only with consent (UMP).
    LaunchedEffect(Unit) { ads.start(activity, AgePrefs.Group.ADULT) }

    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = Pb.Night) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                when {
                    ui.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    ui.creating || ui.game == null -> NewCareerScreen(
                        engine = vm.engine,
                        hasPrevious = ui.game != null,
                        damagedSave = ui.damagedSave,
                        onCreate = vm::createCareer,
                        onCancel = if ((ui.game != null && ui.game!!.phase != Phase.RETIRED) || (ui.game == null && vm.canCancelNewCareer)) vm::cancelNewCareer else null,
                    )
                    else -> Game(vm, ui.game!!, ui.rev, rewardedReady, privacyRequired, ads, activity, snackbar, online)
                }
            }
        }
    }
}

@Composable
private fun Game(
    vm: GameViewModel, s: GameState, rev: Int, rewardedReady: Boolean, privacyRequired: Boolean,
    ads: AdGateway, activity: Activity, snackbar: SnackbarHostState, online: Boolean = true,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.WEEK) }
    val iap = (activity.application as online.vibeskill.pitchbound.PitchboundApp).removeInterstitials
    LaunchedEffect(Unit) { iap.start() }
    val iapPrice by iap.price.collectAsState()
    val iapOwned by iap.owned.collectAsState()
    val weekList = rememberLazyListState(); val upList = rememberLazyListState()
    val careerList = rememberLazyListState(); val leagueList = rememberLazyListState(); val phoneList = rememberLazyListState()
    LaunchedEffect(s.phase, s.week) { weekList.scrollToItem(0) }
    // big moments always bring you back to the week view
    LaunchedEffect(s.phase) { if (s.phase in setOf(Phase.KEY_MOMENT, Phase.EVENT, Phase.SEASON_END, Phase.RETIRED)) tab = Tab.WEEK }
    val replay by vm.replay.collectAsStateWithLifecycle()
    var drilling by rememberSaveable { mutableStateOf<Attr?>(null) }
    var daily by rememberSaveable { mutableStateOf(false) }
    val cb = WeekCallbacks(
        drilling = drilling, drill = { drilling = it }, drillDone = { drilling = null },
        openDaily = { daily = true },
        act = vm::act,
        takeKeyMoment = vm::takeKeyMoment,
        replay = replay,
        replayShown = vm::replayShown,
        setFullMatch = vm::setFullMatch,
        setDifficulty = vm::setDifficulty,
        rewardedReady = rewardedReady,
        watchRewarded = { token ->
            Analytics.log(Analytics.REWARDED_STARTED)
            ads.showRewarded(activity, onEarned = { vm.grantReward(token) }) { shown ->
                if (shown) vm.onRewardedShown() else Analytics.log(Analytics.REWARDED_UNAVAILABLE)
            }
        },
        newCareer = vm::beginNewCareer,
    )
    // a moment or its film owns the whole screen: no header, no tabs
    if (momentFullScreen(s, cb)) { MomentScreen(vm.engine, s, cb); return }
    if (daily && s.phase == Phase.TRAINING) { DailyShotScreen(vm.engine, s, vm::claimDaily) { daily = false }; return }
    // Read here (outside key(rev)) so the counters animate between game updates.
    val coins = s.player.coins
    val overall = vm.engine.rules.overall(s.player)

    Scaffold(
        containerColor = Pb.Night,
        topBar = { StatusBar(vm, s, rev, coins, overall) },
        bottomBar = {
            NavigationBar(containerColor = Pb.Turf) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t, onClick = { tab = t }, modifier = Modifier.testTag("tab_${t.name}"),
                        icon = { TabIcon(t.icon, if (tab == t) Pb.Amber else Pb.ChalkDim) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(selectedTextColor = Pb.Amber, selectedIconColor = Pb.Amber, indicatorColor = Pb.TurfHigh, unselectedTextColor = Pb.ChalkDim),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { cp ->
        // The engine mutates one GameState object, so each screen is re-created per update with key(rev);
        // the step-to-step animation sits outside that key.
        when (tab) {
            Tab.WEEK -> AnimatedContent(
                targetState = s.phase to s.week,
                transitionSpec = { (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 12 }) togetherWith fadeOut(tween(160)) },
                label = "week",
            ) { _ -> key(rev) { WeekScreen(vm.engine, s, cb, cp, weekList) } }
            Tab.UPGRADES -> key(rev) { UpgradesScreen(vm.engine, s, vm::act, cp, upList) }
            Tab.CAREER -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { key(rev) { CareerScreen(vm.engine, s, cp, if (privacyRequired) ({ ads.showPrivacyOptions(activity) }) else null, careerList,
                    removeAds = iapPrice?.takeIf { iap.enabled && !iapOwned }?.let { price -> price to { iap.buy(activity) } }, adsRemoved = iapOwned,
                    slots = online.vibeskill.pitchbound.ui.screens.SlotsUi(vm.currentSlot, remember(rev) { vm.slotInfos() }, vm::switchSlot)) } }
                Box(Modifier.padding(bottom = cp.calculateBottomPadding())) { BannerSlot(ads, online) }
            }
            Tab.LEAGUE -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { key(rev) { LeagueScreen(vm.engine, s, cp, leagueList) } }
                Box(Modifier.padding(bottom = cp.calculateBottomPadding())) { BannerSlot(ads, online) }
            }
            Tab.PHONE -> key(rev) { PhoneScreen(vm.engine, s, cp, phoneList) }
        }
    }
}

@Composable
private fun StatusBar(vm: GameViewModel, s: GameState, rev: Int, coins: Long, overall: Int) {
    val e = vm.engine
    val p = s.player
    Column(Modifier.fillMaxWidth().background(Pb.Night).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            key(rev) {
                ClubCrest(e, p.clubId, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.rules.clubName(p.clubId), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(e.playerLeagueName(s), style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Tr.f("{0} · age {1}", s.season.year, p.age), style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim, maxLines = 1)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                CountingNumber(overall.toLong(), MaterialTheme.typography.headlineSmall, Pb.Amber)
                Text(Tr.t("OVERALL"), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Meter(Tr.t("Fitness"), p.fitness, Modifier.weight(1f))
            Meter(Tr.t("Morale"), p.morale, Modifier.weight(1f))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(Tr.t("COINS"), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
                CountingNumber(coins, MaterialTheme.typography.titleMedium, Pb.Amber)
            }
        }
    }
}

@Composable
private fun Meter(label: String, v: Int, modifier: Modifier) {
    val anim by animateFloatAsState(v / 100f, label = "meter")
    Column(modifier) {
        Row { Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim, modifier = Modifier.weight(1f)); Text("$v", style = MaterialTheme.typography.labelSmall) }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { anim }, modifier = Modifier.fillMaxWidth().height(6.dp),
            color = if (v < 40) Pb.Loss else if (v < 60) Pb.Amber else Pb.Win, trackColor = Pb.Turf,
            gapSize = 0.dp, drawStopIndicator = {},
        )
    }
}
