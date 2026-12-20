package online.vibeskill.pitchbound

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import online.vibeskill.pitchbound.core.engine.Action
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.ui.GameViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Plays the real UI on a device/emulator: new career → training → match → (key moment) → event →
 * a full first season → transfer → upgrade. Writes the reached week to a file so [ResumeTest],
 * run in a fresh process afterwards, can prove the career was restored after process termination.
 *
 * Instrumentation args:
 *   shots=<set>  also capture store screenshots into files/shots/<set>/ (phone, tab7, tab10)
 */
@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val args = InstrumentationRegistry.getArguments()
    private val shotSet: String? = args.getString("shots")
    private val log = StringBuilder()

    private fun exists(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun vm() = ViewModelProvider(rule.activity)[GameViewModel::class.java]
    private fun game(): GameState = vm().ui.value.game!!
    private fun phase(): Phase? = vm().ui.value.game?.phase

    /** Clicks a tagged node, scrolling a lazy list or a scroll column to it first. */
    /** Store screenshots: a rested, happy player, as after a week off (the header shows fitness and morale). */
    private fun polish() {
        rule.runOnUiThread { game().player.fitness = 94; game().player.morale = 90; vm().setDifficulty(game().difficulty) }
        rule.waitForIdle()
    }

    private fun takeKm(id: String) {
        click("km_$id"); rule.waitForIdle()
        if (phase() == Phase.KEY_MOMENT && exists("km_shoot")) click("km_shoot")
    }

    /** Waits for the match result, skipping a moment film that is still showing. */
    private fun waitResult() {
        // the film plays first (a goal waits for a tap); then the result list, whose Continue may be below the fold
        rule.waitUntil(20_000) { phase() == Phase.POST_MATCH && (exists("moment_replay") || !exists("moment_replay")) }
        repeat(6) { if (exists("moment_replay")) { rule.onNodeWithTag("moment_replay").performClick(); rule.waitForIdle() } }
        rule.waitUntil(15_000) {
            if (!exists("continue")) runCatching { rule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasTestTag("continue")) }
            exists("continue")
        }
    }

    /** Plays every moment of the current match (3 or 5), skipping the replay between them. */
    private fun playMoments(onFirst: (() -> Unit)? = null, best: Boolean = true) {
        var g = 0; var first = true
        while (phase() == Phase.KEY_MOMENT && g++ < 8) {
            val km = game().lastReport!!.keyMoment!!
            val id = (if (best) km.options.maxByOrNull { it.odds }!! else km.options.first()).id
            rule.waitUntil(20_000) { exists("km_$id") || exists("moment_replay") }
            if (!exists("km_$id")) { rule.onNodeWithTag("moment_replay").performClick(); rule.waitUntil(15_000) { exists("km_$id") } }
            if (first) { onFirst?.invoke(); first = false }
            takeKm(id)
            rule.waitForIdle()
        }
    }

    private fun click(tag: String) {
        rule.waitForIdle()
        if (tag.startsWith("train_")) { clickRaw(tag); rule.waitForIdle(); if (exists("drill_skip")) rule.onNodeWithTag("drill_skip").performClick(); return }
        clickRaw(tag)
    }

    private fun clickRaw(tag: String) {
        rule.waitForIdle()
        if (!exists(tag)) {
            val lists = rule.onAllNodes(hasScrollToNodeAction())
            if (lists.fetchSemanticsNodes().isNotEmpty()) lists[0].performScrollToNode(hasTestTag(tag))
        }
        rule.waitUntil(5_000) { exists(tag) }
        val node = rule.onNodeWithTag(tag)
        try { node.performScrollTo() } catch (_: AssertionError) { /* not inside a scroll container */ }
        // Trigger the element's own click action: a simulated touch can land on the nav bar on short screens.
        node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    /** Waits for the start screen (or a loaded career); rides out a short "No connection" gate. */
    private fun passAgeGate() {
        rule.waitUntil(60_000) { (exists("name") || vm().ui.value.game != null) && !exists("offline_gate") }
    }

    private fun waitPhase(vararg ps: Phase) = rule.waitUntil(10_000) { phase() in ps }

    private fun closeSystemDialogs() {
        runCatching { InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS").close() }
        Thread.sleep(200)
    }

    private fun shot(name: String) {
        val set = shotSet ?: return
        closeSystemDialogs()
        // let step animations finish and any snackbar disappear before capturing
        rule.mainClock.advanceTimeBy(6_000)
        rule.waitForIdle()
        Thread.sleep(900)
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(rule.activity.filesDir, "shots/$set").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // the club kit at this moment, so the slide's drawn player wears the same shirt as the screen
        runCatching { vm().ui.value.game?.let { g -> vm().engine.data.clubById[g.player.clubId]?.color?.let { File(dir, "$name.kit").writeText(it) } } }
    }

    /** Plays one week through the UI. Returns the phase reached afterwards. */
    private fun playWeek(takeShots: Boolean): Phase {
        val week0 = game().totalWeeks
        waitPhase(Phase.TRAINING, Phase.PRE_MATCH)
        if (phase() == Phase.TRAINING) {
            val p = game().player
            click(if (p.fitness < 50) "rest" else "train_" + (if (p.position == Position.DEFENDER) "DEFENDING" else "SHOOTING"))
            waitPhase(Phase.PRE_MATCH)
        }
        val firstMatch = game().totalWeeks == 0 && game().season.number == 1
        var first = true
        // the league match, then a cup or national-team match when one falls in this week
        while (phase() == Phase.PRE_MATCH) {
            click("kickoff")
            waitPhase(Phase.KEY_MOMENT, Phase.POST_MATCH)
            if (firstMatch && first) assertEquals("the first match always has a key moment", Phase.KEY_MOMENT, phase())
            if (phase() == Phase.KEY_MOMENT) playMoments(onFirst = { if (takeShots && first) shot("x02-key-moment-season1") }, best = false)
            waitPhase(Phase.POST_MATCH)
            waitResult() // the moment film plays first
            if (takeShots && first) shot("x03-match-result-season1")
            click("continue")
            waitPhase(Phase.EVENT, Phase.TRAINING, Phase.SEASON_END, Phase.RETIRED, Phase.PRE_MATCH)
            first = false
        }
        if (phase() == Phase.EVENT) {
            if (takeShots) shot("01-career-choice")
            click("event_0")
            waitPhase(Phase.EVENT_OUTCOME); click("next_week")
        }
        rule.waitUntil(10_000) { game().totalWeeks > week0 }
        log.append("week ${game().totalWeeks} phase ${game().phase} ovr ${vm().engine.rules.overall(game().player)} coins ${game().player.coins}\n")
        return game().phase
    }

    @Test
    fun fullFirstSeasonThroughTheUi() {
        val ctx = rule.activity
        // fresh start expected (the workflow clears app data before this test)
        rule.waitUntil(15_000) { !vm().ui.value.loading }
        if (vm().ui.value.game != null) fail("Expected a fresh install, found an existing career. Clear app data first.")
        passAgeGate()
        if (shotSet != null) { rule.waitUntil(10_000) { exists("name") }; Thread.sleep(800); rule.waitForIdle(); shot("10-welcome") }

        // 1.0.0 quick start: name (pre-filled, replaced here), position, one tap -> straight to matchday
        rule.onNodeWithTag("name").performScrollTo().performTextReplacement("Sam Okafor")
        click("pos_STRIKER")
        click("start_career")
        waitPhase(Phase.PRE_MATCH)
        assertTrue("first match guarantees a key moment", game().firstMomentPending)

        // first week: must reach a match result and the forced onboarding event
        var phase = playWeek(takeShots = true)
        assertEquals(1, game().totalWeeks)
        assertEquals(1, game().eventCount["first_day"])

        // rest of the season
        var guard = 0
        while (phase == Phase.TRAINING && guard++ < 20) phase = playWeek(takeShots = false)
        assertEquals("season should end after ${vm().engine.weeksPerSeason} weeks", Phase.SEASON_END, phase)
        assertEquals(vm().engine.weeksPerSeason, game().totalWeeks)
        assertEquals(1, game().history.size)
        // every fixture of the season has a result
        assertTrue(game().season.fixtures.values.flatten().all { it.played })
        shot("04-season-end-offers")

        // transfer / renewal
        val offers = game().offers.size
        assertTrue("at least one offer", offers > 0)
        click("offer_0")
        waitPhase(Phase.TRAINING)
        assertEquals(2, game().season.number)
        assertTrue(game().player.clubId in game().season.divisions.getValue(vm().engine.playerTier(game())))

        // upgrade: buy the cheapest affordable attribute if any
        click("tab_UPGRADES")
        val coinsBefore = game().player.coins
        val affordable = Attr.entries.firstOrNull { game().player.coins >= vm().engine.rules.attrCost(game().player[it]) }
        if (affordable != null) {
            val before = game().player[affordable]
            click("buy_${affordable.name}")
            assertEquals(before + 1, game().player[affordable])
            assertTrue(game().player.coins < coinsBefore)
        }
        click("tab_WEEK")

        // record where we are for the resume test (run in a new process)
        File(ctx.filesDir, "expect.txt").writeText("${game().careerId};${game().totalWeeks};${game().player.coins};${game().season.number}")
        File(ctx.filesDir, "flow-log.txt").writeText(log.toString())
        Thread.sleep(800) // let the async save finish
    }

    /** Applies sensible player actions straight to the engine until [until] holds (no UI, published once). */
    private fun advanceUntil(maxSteps: Int = 20_000, until: (online.vibeskill.pitchbound.core.engine.CareerEngine, GameState) -> Boolean) {
        rule.runOnUiThread {
            vm().applySilentlyForTest { e, s ->
                var g = 0
                while (!until(e, s) && g++ < maxSteps && s.phase != Phase.RETIRED) {
                    val p = s.player
                    val w = e.data.tuning.overallWeights.getValue(p.position)
                    val buy = e.availableActions(s).filterIsInstance<Action.BuyFacility>().firstOrNull()
                        ?: e.availableActions(s).filterIsInstance<Action.BuyAttr>().filter { (w[it.attr] ?: 0.0) >= 0.15 }.minByOrNull { e.rules.attrCost(p[it.attr]) }
                    val a: Action = buy ?: when (s.phase) {
                        Phase.TRAINING -> if (p.fitness < 55) Action.Train(TrainingChoice.REST) else Action.Train(TrainingChoice.train(w.maxByOrNull { it.value * (100 - p[it.key]) }!!.key))
                        Phase.PRE_MATCH -> Action.PlayMatch
                        Phase.KEY_MOMENT -> Action.KeyMomentChoice(s.lastReport!!.keyMoment!!.options.maxByOrNull { it.odds }!!.id)
                        Phase.POST_MATCH -> Action.ContinueAfterMatch
                        Phase.EVENT -> Action.EventChoice(s.activeEvent!!.choices.first().id)
                        Phase.EVENT_OUTCOME -> Action.ContinueAfterEvent
                        // the strongest club that will have him: titles for the trophy cabinet
                        Phase.SEASON_END -> Action.AcceptOffer(s.offers.maxBy { (s.clubStrength[it.clubId] ?: 0) + (if (vm().engine.rules.countryOf(it.clubId) == s.nation) 30 else 0) }.id) // home clubs first, so each language shows its own league
                        Phase.RETIRED -> break
                    }
                    e.apply(s, a)
                }
            }
        }
        rule.waitForIdle()
    }

    private fun scrollTo(tag: String) {
        runCatching { rule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasTestTag(tag)) }
        rule.waitForIdle()
    }

    /**
     * Store screenshots (raw, captions are added afterwards by tools/store/compose_shots.py). The career is
     * advanced with real game actions (the rules a player uses), so every screen shows a genuine state.
     *   m1..m3       three different key moments, aiming with live odds
     *   goal-<ms>    frames of the first goal film (the compositor picks one)
     *   04-offer     transfer offers at the end of a season
     *   05-national  a national-team match
     *   06-trophies  trophy cabinet
     *   07-league    league table
     *   08-week      the week screen (background of the "free career, offline" slide)
     */
    @Test
    fun storeScreenshotsMidCareer() {
        if (shotSet == null) return
        online.vibeskill.pitchbound.ui.Marketing.captures = true
        rule.waitUntil(15_000) { !vm().ui.value.loading }
        passAgeGate()
        if (vm().ui.value.game == null || vm().ui.value.creating) {
            rule.onNodeWithTag("name").performScrollTo().performTextReplacement(args.getString("player")?.replace('_', ' ') ?: "Sam Okafor")
            // the same hero as the icon, recording and trailer
            if (exists("skin_3")) clickRaw("skin_3"); if (exists("hair_0")) clickRaw("hair_0")
            click("pos_STRIKER"); click("start_career"); waitPhase(Phase.PRE_MATCH)
        }
        advanceUntil { _, s -> s.player.age >= 21 && s.phase == Phase.TRAINING }

        // key moments through the UI: aim screens of three kinds, and one goal film frame by frame
        val kinds = mutableSetOf<String>(); var goalFilm = false; var weeks = 0
        val filmKinds = mutableListOf<String>()
        while ((kinds.size < 3 || filmKinds.size < 2) && weeks++ < 24) {
            if (phase() == Phase.TRAINING) { click(if (game().player.fitness < 70) "rest" else "train_SHOOTING"); waitPhase(Phase.PRE_MATCH) }
            if (phase() != Phase.PRE_MATCH) { advanceUntil { _, s -> s.phase == Phase.PRE_MATCH }; continue }
            click("kickoff")
            waitPhase(Phase.KEY_MOMENT, Phase.POST_MATCH)
            var g = 0
            while (phase() == Phase.KEY_MOMENT && g++ < 8) {
                val km = game().lastReport!!.keyMoment!!
                val sc = vm().engine.data.keyMoments.byId.getValue(km.scenarioId)
                val best = km.options.maxByOrNull { it.odds }!!
                rule.waitUntil(20_000) { exists("km_${best.id}") || exists("moment_replay") }
                if (!exists("km_${best.id}")) { rule.onNodeWithTag("moment_replay").performClick(); rule.waitUntil(15_000) { exists("km_${best.id}") }; continue }
                click("km_${best.id}")
                if (exists("km_shoot") && sc.kind !in kinds && kinds.size < 3) { kinds += sc.kind; shot("m${kinds.size}-${sc.id}") }
                val before = game().lastReport!!.moments.size
                if (filmKinds.size < 2 && sc.kind !in filmKinds && exists("km_shoot")) {
                    rule.mainClock.autoAdvance = false
                    rule.onNodeWithTag("km_shoot").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                    val scored = game().lastReport!!.moments.size > before && game().lastReport!!.moments.last().scored
                    if (scored && km.minute <= 120 && (filmKinds.isNotEmpty() || !km.options.first { it.id == best.id }.assist)) {
                        val tagFilm = if (filmKinds.isEmpty()) "goal" else "goalb"
                        filmKinds += sc.kind
                        var t = 0L
                        for (ms in listOf(1600L, 2200L, 2800L, 3400L, 3800L, 4100L, 4400L, 4700L)) {
                            rule.mainClock.advanceTimeBy(ms - t); t = ms
                            Thread.sleep(400)
                            raw("$tagFilm-$ms")
                        }
                        goalFilm = true
                    }
                    rule.mainClock.autoAdvance = true
                    rule.waitForIdle()
                } else if (exists("km_shoot")) click("km_shoot")
                rule.waitForIdle()
            }
            waitPhase(Phase.POST_MATCH); waitResult(); click("continue")
            waitPhase(Phase.EVENT, Phase.TRAINING, Phase.SEASON_END, Phase.PRE_MATCH)
            if (phase() == Phase.EVENT) { click("event_0"); waitPhase(Phase.EVENT_OUTCOME); click("next_week") }
            if (phase() == Phase.SEASON_END) click("offer_0")
        }

        // national team: the next match for your country (called up once good enough)
        // a national-team match where the player starts (not on the bench)
        advanceUntil { e, s -> s.phase == Phase.PRE_MATCH && e.matchContext(s)?.us?.startsWith("nat") == true &&
            (e.rules.overall(s.player) >= e.comps.strengthOf(s, "nat:" + s.nation) - 2 || s.player.age >= 27) || s.player.age >= 33 }
        if (phase() == Phase.PRE_MATCH) { polish(); click("tab_WEEK"); shot("05-national") }

        // transfer offers at the end of the season
        advanceUntil { _, s -> s.phase == Phase.SEASON_END }
        polish()
        click("tab_WEEK")
        val shown = game().offers.withIndex().sortedWith(compareBy({ it.value.stay }, { it.value.tier })).map { it.index }   // the order the window lists them
        scrollTo("offer_${shown.last()}"); scrollTo("offer_${shown.first()}"); shot("04-offer")   // from below: the offers start at the top
        click("offer_0"); waitPhase(Phase.TRAINING)

        // a few trophies in the cabinet, then the tables
        advanceUntil { e, s -> (s.trophies.count { it.onShelf } >= 4 && s.trophies.size >= 6 || s.player.age >= 32) && s.phase == Phase.TRAINING && s.week in 5..9 &&
            (e.table(s).indexOfFirst { it.clubId == s.player.clubId } in 0..1 || s.player.age >= 31) }
        polish()
        click("tab_CAREER"); scrollTo("trophy_list"); scrollTo("trophy_shelves")   // coming back up puts the shelves at the top
        rule.waitForIdle(); shot("06-trophies")
        click("tab_LEAGUE"); shot("09-league")
        // life off the pitch: spend what the career earned on what it can afford, then show the gallery
        click("tab_UPGRADES")
        for (id in listOf("hatch", "flat", "cafe", "house", "sports", "gym", "villa", "school")) {
            scrollTo("life_gallery")
            runCatching { rule.onNodeWithTag("life_$id").assertIsEnabled().performClick(); rule.waitForIdle() }
        }
        runCatching { rule.onAllNodes(hasScrollToNodeAction())[0].performTouchInput { swipeUp(startY = height * 0.9f, endY = height * 0.1f, durationMillis = 300) } }
        rule.waitForIdle(); scrollTo("life_gallery")   // from below, so the gallery lands at the top
        rule.waitForIdle(); shot("07-life")
        click("tab_WEEK"); shot("08-week")

        // what searchers asked for: relationships, bigger clubs, save slots, the drill, difficulty and the odds breakdown
        click("tab_CAREER"); scrollTo("slot_2"); scrollTo("relations"); rule.waitForIdle(); shot("11-relationships")
        scrollTo("slot_0"); rule.waitForIdle(); shot("15-slots")
        click("tab_WEEK")
        if (phase() == Phase.TRAINING) {
            clickRaw("train_SHOOTING"); rule.waitForIdle(); Thread.sleep(1200)
            if (exists("drill_pitch")) { shot("12-drill"); rule.onNodeWithTag("drill_skip").performClick() }
            waitPhase(Phase.PRE_MATCH)
        }
        if (phase() == Phase.PRE_MATCH) {
            scrollTo("kickoff"); rule.waitForIdle(); shot("14-prematch")
            click("kickoff"); waitPhase(Phase.KEY_MOMENT, Phase.POST_MATCH)
            if (phase() == Phase.KEY_MOMENT && exists("why_odds")) { rule.onNodeWithTag("why_odds").performClick(); rule.waitForIdle(); Thread.sleep(600); shot("13-why-odds") }
        }
    }

    /** Screenshot without waiting for animations (the clock is paused by the caller). */
    private fun raw(name: String) {
        val set = shotSet ?: return
        closeSystemDialogs()
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(rule.activity.filesDir, "shots/$set").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
