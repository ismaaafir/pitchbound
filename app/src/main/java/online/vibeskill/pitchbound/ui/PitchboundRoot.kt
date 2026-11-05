package online.vibeskill.pitchbound.ui

import android.app.Activity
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.vibeskill.pitchbound.ads.AdGateway
import online.vibeskill.pitchbound.analytics.Analytics
import online.vibeskill.pitchbound.core.model.GameState
import online.vibeskill.pitchbound.core.model.Phase
import online.vibeskill.pitchbound.ui.screens.*
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb

private enum class Tab(val label: String, val glyph: String) { WEEK("Week", "⚽"), UPGRADES("Upgrades", "▲"), CAREER("Career", "★"), LEAGUE("League", "≡") }

@Composable
fun PitchboundRoot(vm: GameViewModel, ads: AdGateway) {
    val ui by vm.ui.collectAsStateWithLifecycle()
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

    Surface(Modifier.fillMaxSize(), color = Pb.Night) {
        when {
            ui.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            ui.creating || ui.game == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 640.dp)) { NewCareerScreen(
                engine = vm.engine,
                hasPrevious = ui.game != null,
                damagedSave = ui.damagedSave,
                onCreate = vm::createCareer,
                onCancel = if (ui.game != null && ui.game!!.phase != Phase.RETIRED) vm::cancelNewCareer else null,
            ) } }
            else -> Game(vm, ui.game!!, ui.rev, rewardedReady, privacyRequired, ads, activity, snackbar)
        }
    }
}

@Composable
private fun Game(
    vm: GameViewModel, s: GameState, rev: Int, rewardedReady: Boolean, privacyRequired: Boolean,
    ads: AdGateway, activity: Activity, snackbar: SnackbarHostState,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.WEEK) }
    // list positions live outside key(rev) so scrolling survives each game update
    val weekList = rememberLazyListState(); val upList = rememberLazyListState()
    val careerList = rememberLazyListState(); val leagueList = rememberLazyListState()
    LaunchedEffect(s.phase, s.week) { weekList.scrollToItem(0) }
    // big moments always bring you back to the week view
    LaunchedEffect(s.phase) { if (s.phase in setOf(Phase.KEY_MOMENT, Phase.EVENT, Phase.SEASON_END, Phase.RETIRED)) tab = Tab.WEEK }
    val cb = WeekCallbacks(
        act = vm::act,
        rewardedReady = rewardedReady,
        watchRewarded = { token ->
            Analytics.log(Analytics.REWARDED_STARTED)
            ads.showRewarded(activity, onEarned = { vm.grantReward(token) }) { shown ->
                if (shown) vm.onRewardedShown() else Analytics.log(Analytics.REWARDED_UNAVAILABLE)
            }
        },
        newCareer = vm::beginNewCareer,
    )
    key(rev) {
        Scaffold(
            containerColor = Pb.Night,
            topBar = { StatusBar(vm, s) },
            bottomBar = {
                NavigationBar(containerColor = Pb.Turf) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t, onClick = { tab = t }, modifier = Modifier.testTag("tab_${t.name}"),
                            icon = { Text(t.glyph, style = MaterialTheme.typography.titleLarge) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(selectedTextColor = Pb.Amber, indicatorColor = Pb.TurfHigh, unselectedTextColor = Pb.ChalkDim),
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { cp ->
            // phones use the full width; tablets get a centred readable column
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            when (tab) {
                Tab.WEEK -> WeekScreen(vm.engine, s, cb, cp, weekList)
                Tab.UPGRADES -> UpgradesScreen(vm.engine, s, vm::act, cp, upList)
                Tab.CAREER -> CareerScreen(vm.engine, s, cp, if (privacyRequired) ({ ads.showPrivacyOptions(activity) }) else null, careerList)
                Tab.LEAGUE -> LeagueScreen(vm.engine, s, cp, leagueList)
            }
            } }
        }
    }
}

@Composable
private fun StatusBar(vm: GameViewModel, s: GameState) {
    val e = vm.engine
    val p = s.player
    Column(Modifier.fillMaxWidth().background(Pb.Night).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(e.rules.clubName(p.clubId), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${e.rules.tierName(e.playerTier(s))} · ${s.season.year} · age ${p.age}", style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${e.rules.overall(p)}", fontFamily = Numbers, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall, color = Pb.Amber)
                Text("OVERALL", style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Meter("Fitness", p.fitness, Modifier.weight(1f))
            Meter("Morale", p.morale, Modifier.weight(1f))
            Column(Modifier.weight(1f)) {
                Text("COINS", style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
                Text("${p.coins}", fontFamily = Numbers, fontWeight = FontWeight.Bold, color = Pb.Amber)
            }
        }
    }
}

@Composable
private fun Meter(label: String, v: Int, modifier: Modifier) {
    Column(modifier) {
        Row { Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim, modifier = Modifier.weight(1f)); Text("$v", fontFamily = Numbers, style = MaterialTheme.typography.labelSmall) }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { v / 100f }, modifier = Modifier.fillMaxWidth().height(5.dp),
            color = if (v < 40) Pb.Loss else if (v < 60) Pb.Amber else Pb.Win, trackColor = Pb.Turf,
        )
    }
}
