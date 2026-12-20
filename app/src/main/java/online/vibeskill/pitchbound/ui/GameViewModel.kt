package online.vibeskill.pitchbound.ui

import online.vibeskill.pitchbound.core.i18n.Tr

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import online.vibeskill.pitchbound.analytics.Analytics
import online.vibeskill.pitchbound.core.ads.InterstitialPolicy
import online.vibeskill.pitchbound.core.scene.ShotInput
import online.vibeskill.pitchbound.core.scene.ShotModel
import online.vibeskill.pitchbound.ui.scene.Shot
import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.engine.Action
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.engine.RewardResult
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.core.save.SaveCodec
import online.vibeskill.pitchbound.data.SaveRepository

data class UiState(
    val rev: Int = 0,
    val loading: Boolean = true,
    val game: GameState? = null,
    /** true while the player is creating a new career (first launch, or after retiring) */
    val creating: Boolean = false,
    val damagedSave: String? = null,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    val engine = CareerEngine(GameData.loadDefault())
    private val repo = SaveRepository(app)
    // Caps come from config/remote.json (defaults = tuning.json), so they can be tuned without an update.
    private val policy = engine.data.tuning.let { t ->
        fun rc(key: String, fallback: Int) = online.vibeskill.pitchbound.diag.Remote.long(key)?.toInt()?.takeIf { it >= 0 } ?: fallback
        InterstitialPolicy(
            everyWeeks = rc(online.vibeskill.pitchbound.diag.RemoteKeys.INTERSTITIAL_EVERY_WEEKS, t.interstitialEveryWeeks),
            minSeconds = rc(online.vibeskill.pitchbound.diag.RemoteKeys.INTERSTITIAL_MIN_SECONDS, t.interstitialMinSeconds).coerceAtLeast(100),
            graceWeeks = t.interstitialGraceWeeks,
            maxPerSession = rc(online.vibeskill.pitchbound.diag.RemoteKeys.INTERSTITIAL_MAX_PER_SESSION, t.interstitialMaxPerSession).coerceAtMost(5),
            firstSessionGraceSeconds = rc(online.vibeskill.pitchbound.diag.RemoteKeys.INTERSTITIAL_FIRST_SESSION_GRACE, t.interstitialFirstSessionGraceSeconds).coerceAtLeast(120),
            afterRewardedSeconds = rc(online.vibeskill.pitchbound.diag.RemoteKeys.INTERSTITIAL_AFTER_REWARDED, t.interstitialAfterRewardedSeconds).coerceAtLeast(30),
        )
    }
    private val saveChannel = Channel<String>(Channel.CONFLATED)

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui

    /** One-shot messages for the snackbar. */
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** Emitted at a natural break when the policy allows an interstitial. */
    val interstitialRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Emitted after a positive beat (first goal of the session, a promotion, a season award). Root applies the ReviewGate. */
    val reviewRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** The key moment the player just took, shown as an animated replay before the match result. */
    val replay = MutableStateFlow<Shot?>(null)
    /** Whether the ad adapter should keep an interstitial loaded (pacing rules: not in the first-session grace, not past the session cap). */
    val interstitialWanted = MutableStateFlow(false)
    /** Elapsed-realtime of the last ad shown (rewarded or interstitial); the review prompt never follows an ad. */
    var lastAdAtMs = 0L; private set
    private var goalThisSession = false

    private var game: GameState? = null

    init {
        viewModelScope.launch(Dispatchers.IO) { for (enc in saveChannel) runCatching { repo.write(enc) } }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.load()
            launch(Dispatchers.Main) {
                when (result) {
                    SaveRepository.LoadResult.Empty -> {
                        Analytics.log(Analytics.FIRST_LAUNCH)
                        policy.onSessionStart(SystemClock.elapsedRealtime(), firstEverSession = true)
                        _ui.value = UiState(loading = false, creating = true)
                    }
                    is SaveRepository.LoadResult.Loaded -> {
                        game = result.state
                        engine.attach(result.state)
                        policy.onSessionStart(SystemClock.elapsedRealtime(), firstEverSession = false)
                        if (result.recoveredFromBackup) { Analytics.log(Analytics.SAVE_RECOVERED); messages.tryEmit(Tr.t("Your last move couldn't be read, so we restored the save before it.")) }
                        Analytics.log(Analytics.SESSION_START, "season" to result.state.season.number, "week" to result.state.week)
                        _ui.value = UiState(loading = false, game = game, creating = false)
                        refreshInterstitialWanted()
                    }
                    is SaveRepository.LoadResult.Damaged -> {
                        Analytics.log(Analytics.SAVE_DAMAGED)
                        policy.onSessionStart(SystemClock.elapsedRealtime(), firstEverSession = true)
                        _ui.value = UiState(loading = false, creating = true, damagedSave = result.reason)
                    }
                }
            }
        }
    }

    private fun publish() {
        val g = game ?: return
        saveChannel.trySend(SaveCodec.encode(g))
        _ui.value = _ui.value.copy(rev = _ui.value.rev + 1, game = g, creating = false, loading = false)
    }

    fun startingClubs(seed: Long, countryId: String) = engine.startingClubs(seed, countryId = countryId)

    // --- career slots ---
    val currentSlot: Int get() = repo.slot
    fun slotInfos() = (0 until SaveRepository.SLOTS).map { k -> repo.slotInfo(k) { engine.rules.overall(it.player) } }

    /** Switch to another career slot: the current one is already saved; an empty slot opens the new-career screen. */
    fun switchSlot(k: Int) {
        game?.let { repo.write(SaveCodec.encode(it)) }
        prevSlot = repo.slot
        repo.slot = k
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.load()
            launch(Dispatchers.Main) {
                when (result) {
                    is SaveRepository.LoadResult.Loaded -> { game = result.state; engine.attach(result.state); _ui.value = UiState(loading = false, game = game, creating = false) }
                    else -> { game = null; _ui.value = UiState(loading = false, creating = true) }
                }
            }
        }
    }

    /** Renames a club for this career (blank restores the original name). */
    fun renameClub(clubId: String, name: String) {
        val g = game ?: return
        val r = engine.renameClub(g, clubId, name)
        if (r.message.isNotEmpty()) messages.tryEmit(r.message)
        if (r.ok) publish()
    }

    fun beginNewCareer() { _ui.value = _ui.value.copy(creating = true) }

    fun cancelNewCareer() {
        if (game != null) _ui.value = _ui.value.copy(creating = false)
        else if (prevSlot != null && prevSlot != repo.slot) switchSlot(prevSlot!!)
    }
    private var prevSlot: Int? = null
    /** Whether the new-career screen can go back: to the career in progress, or to the slot we came from. */
    val canCancelNewCareer: Boolean get() = game != null || (prevSlot != null && prevSlot != repo.slot)

    fun createCareer(name: String, position: Position, clubId: String, seed: Long, look: Look = Look()) {
        val old = game
        game = if (old != null) engine.newCareerAfterRetirement(old, name, position, clubId, seed, quickStart = true)
        else engine.newCareer(name, position, clubId, seed, quickStart = true)
        game?.player?.look = look
        game?.let { engine.applyPlaystyle(it, online.vibeskill.pitchbound.core.model.Playstyle.entries.getOrElse(look.style) { online.vibeskill.pitchbound.core.model.Playstyle.BALANCED }) }
        Analytics.log(Analytics.CAREER_START, "position" to position.name, "club" to clubId, "previous_careers" to (old?.hall?.size ?: 0))
        _ui.value = _ui.value.copy(damagedSave = null)
        publish()
    }

    fun act(action: Action) {
        val g = game ?: return
        val weeksBefore = g.totalWeeks
        val tutorialBefore = g.tutorialStep
        val phaseBefore = g.phase
        val res = engine.apply(g, action)
        if (!res.ok) { messages.tryEmit(res.message); return }
        logAction(g, action, phaseBefore)
        if (res.message.isNotBlank() && (action is Action.BuyAttr || action is Action.BuyFacility || action is Action.AcceptOffer)) messages.tryEmit(res.message)
        if (tutorialBefore < 3 && g.tutorialStep >= 3) Analytics.log(Analytics.TUTORIAL_COMPLETE)
        publish()
        val firstGoal = !goalThisSession && phaseBefore != Phase.POST_MATCH && g.phase == Phase.POST_MATCH && (g.lastReport?.goals ?: 0) > 0
        if (firstGoal) goalThisSession = true
        val seasonEnded = phaseBefore != Phase.SEASON_END && g.phase == Phase.SEASON_END
        val promoted = seasonEnded && g.seasonEnd?.let { g.player.clubId in it.promoted } == true
        val award = seasonEnded && g.seasonEnd?.record?.honours?.isNotEmpty() == true
        if (firstGoal || promoted || award) reviewRequests.tryEmit(Unit)
        if (g.totalWeeks > weeksBefore) {
            Analytics.log(Analytics.WEEK_COMPLETE, "total_weeks" to g.totalWeeks)
            if (policy.onWeekCompleted(g.totalWeeks, SystemClock.elapsedRealtime(), adsRemoved = noInterstitials())) interstitialRequests.tryEmit(Unit)
        }
        refreshInterstitialWanted()
    }

    /**
     * Takes the key moment with option [index] and the player's shot [input] (null = no aiming: the base odds),
     * then queues the film of it.
     */
    fun takeKeyMoment(index: Int, input: ShotInput?) {
        val g = game ?: return
        val r0 = g.lastReport ?: return
        val km = r0.keyMoment ?: return
        val o = km.options.getOrNull(index) ?: return
        val sc = engine.data.keyMoments.byId[km.scenarioId] ?: return
        val n = r0.moments.size
        val lean = if (sc.defensive) 0.0 else ShotModel.keeperLean(matchKey(g) + ":$n")
        val quality = if (input == null) 0.0 else ShotModel.quality(sc.kind, o.assist, sc.defensive, input, lean)
        act(Action.KeyMomentChoice(o.id, quality))
        val r = g.lastReport ?: return
        val done = r.moments.getOrNull(n) ?: return
        val (f, a) = r.scoreBefore(done.minute + 1)
        val ctx = engine.matchContext(g)
        val us = engine.comps.teamName(ctx?.us ?: g.player.clubId); val them = engine.comps.teamName(r.opponentId)
        val caption = minuteLabel(done.minute) + " · " + if (r.home) "$us $f–$a $them" else "$them $a–$f $us"
        // every moment gets its film, between moments too
        replay.value = Shot(matchKey(g) + ":$n", km.scenarioId, sc.kind, index, o.assist, sc.defensive, done.scored, input ?: ShotInput.NONE, caption, "${g.player.name} · ${minuteLabel(done.minute)}")
        Analytics.log(Analytics.KEY_MOMENT_REPLAY, "scenario" to km.scenarioId)
    }

    /** Quick match (3 moments) or full match (5 moments), from the next kick-off. */
    fun setFullMatch(full: Boolean) {
        val g = game ?: return
        engine.setFullMatch(g, full)
        publish()
    }
    fun setDifficulty(level: Int) {
        val g = game ?: return
        engine.setDifficulty(g, level)
        publish()
    }

    fun replayShown() { replay.value = null }

    /** Pays the daily shot (once a day) and returns the coins. */
    fun claimDaily(day: String, scored: Boolean, streak: Int): Long {
        val g = game ?: return 0
        val c = engine.claimDaily(g, day, scored, streak)
        if (c > 0) publish()
        return c
    }

    companion object {
        fun matchKey(g: GameState) = "${g.careerId}:${g.season.number}:${g.week}:${g.lastReport?.comp ?: "league"}"
    }

    private fun noInterstitials(): Boolean =
        (getApplication<Application>() as? online.vibeskill.pitchbound.PitchboundApp)?.removeInterstitials?.owned?.value == true

    private fun refreshInterstitialWanted() {
        interstitialWanted.value = !noInterstitials() && policy.mayLoad(SystemClock.elapsedRealtime())
    }

    private fun logAction(g: GameState, a: Action, phaseBefore: Phase) {
        when (a) {
            is Action.Train -> Analytics.log(Analytics.TRAINING, "kind" to a.choice.kind.name, "attr" to (a.choice.attr?.name ?: "-"))
            Action.PlayMatch, is Action.KeyMomentChoice -> if (g.phase == Phase.POST_MATCH) g.lastReport?.let { r ->
                Analytics.log(Analytics.MATCH_PLAYED, "played" to r.played, "rating" to r.rating, "goals" to r.goals, "tier" to engine.playerTier(g))
                r.keyMomentResult?.let { Analytics.log(Analytics.KEY_MOMENT, "option" to it.optionId, "odds" to it.odds, "scored" to it.scored) }
            }
            is Action.EventChoice -> Analytics.log(Analytics.EVENT_CHOICE, "event" to (g.activeEvent?.eventId ?: "?"), "choice" to a.choiceId)
            is Action.BuyAttr -> Analytics.log(Analytics.UPGRADE, "type" to "attr", "id" to a.attr.name)
            is Action.BuyFacility -> Analytics.log(Analytics.UPGRADE, "type" to "facility", "id" to a.facility.name)
            is Action.AcceptOffer -> Analytics.log(Analytics.TRANSFER, "renewal" to (a.offerId == "renew"), "tier" to engine.playerTier(g), "season" to g.season.number)
            else -> {}
        }
        if (phaseBefore != Phase.SEASON_END && g.phase == Phase.SEASON_END) g.seasonEnd?.record?.let {
            Analytics.log(Analytics.SEASON_END, "season" to it.number, "tier" to it.tier, "pos" to it.leaguePos, "apps" to it.apps, "goals" to it.goals)
        }
        if (g.phase == Phase.RETIRED && phaseBefore != Phase.RETIRED) Analytics.log(Analytics.RETIRED, "seasons" to g.history.size, "peak" to g.peakOverall)
    }

    /**
     * Called from the rewarded-ad earned callback. Safe to call twice: the engine grants each token once.
     * Token prefixes: rw = double bonus, rt = retake the missed shot, fit = full fitness, xo = extra transfer offer.
     */
    fun grantReward(token: String) {
        val g = game ?: return
        val kind = token.substringBefore(':')
        val r = when (kind) {
            "rw" -> engine.claimRewardedBonus(g, token)
            "rt" -> engine.claimRetake(g, token)
            "fit" -> engine.claimFitnessBoost(g, token)
            "xo" -> engine.claimExtraOffer(g, token)
            else -> RewardResult.NotAvailable
        }
        when (r) {
            is RewardResult.Granted -> {
                Analytics.log(Analytics.REWARDED_EARNED, "kind" to kind, "value" to r.coins)
                messages.tryEmit(when (kind) {
                    "rw" -> Tr.f("Bonus doubled: +{0} coins", r.coins)
                    "rt" -> g.lastReport?.keyMomentResult?.text ?: Tr.t("Retake taken")
                    "fit" -> Tr.f("Fully fit: +{0} fitness", r.coins)
                    else -> Tr.t("A new club has made an offer!")
                })
                publish()
            }
            RewardResult.AlreadyClaimed -> {}
            RewardResult.NotAvailable -> messages.tryEmit(Tr.t("That reward is no longer available."))
        }
    }

    /** Tests only: apply engine actions directly (no snackbars), then publish once. */
    internal fun applySilentlyForTest(block: (CareerEngine, GameState) -> Unit) {
        val g = game ?: return
        block(engine, g)
        publish()
    }

    fun onRewardedShown() { lastAdAtMs = SystemClock.elapsedRealtime(); policy.onRewardedShown(lastAdAtMs) }
    fun onInterstitialShown() {
        lastAdAtMs = SystemClock.elapsedRealtime()
        policy.onInterstitialShown(lastAdAtMs); Analytics.log(Analytics.INTERSTITIAL_SHOWN)
        refreshInterstitialWanted()
    }
}

/** "67'" during play; the shoot-out (after 120 minutes) has no clock. */
fun minuteLabel(minute: Int): String = if (minute > 120) Tr.t("Shoot-out") else "$minute'"
