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

    private fun shot(name: String) {
        val set = shotSet ?: return
        // let step animations finish and any snackbar disappear before capturing
        rule.mainClock.advanceTimeBy(6_000)
        rule.waitForIdle()
        Thread.sleep(900)
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(rule.activity.filesDir, "shots/$set").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
        click("kickoff")
        waitPhase(Phase.KEY_MOMENT, Phase.POST_MATCH)
        if (firstMatch) assertEquals("the first match always has a key moment", Phase.KEY_MOMENT, phase())
        if (phase() == Phase.KEY_MOMENT) playMoments(onFirst = { if (takeShots) shot("x02-key-moment-season1") }, best = false)
        waitPhase(Phase.POST_MATCH)
        waitResult() // the moment film plays first
        if (takeShots) shot("x03-match-result-season1")
        click("continue")
        waitPhase(Phase.EVENT, Phase.TRAINING, Phase.SEASON_END, Phase.RETIRED)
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
        if (shotSet != null) shot("10-welcome")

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

    /**
     * Store screenshots of a later career moment. The career is advanced with real game actions
     * (same rules a player uses), so the screens show genuine states.
     */
    @Test
    fun storeScreenshotsMidCareer() {
        if (shotSet == null) return
        rule.waitUntil(15_000) { !vm().ui.value.loading }
        passAgeGate()
        if (vm().ui.value.game == null || vm().ui.value.creating) {
            rule.onNodeWithTag("name").performScrollTo().performTextReplacement("Sam Okafor")
            click("pos_STRIKER"); click("to_clubs"); click("sign"); waitPhase(Phase.PRE_MATCH)
        }
        // advance with a sensible player strategy until age 23 (about 6 seasons): real game actions, applied
        // straight to the engine so no snackbars pile up, then published once
        rule.runOnUiThread {
            vm().applySilentlyForTest { e, s ->
                var g = 0
                while (s.player.age < 23 && g++ < 6000 && s.phase != Phase.RETIRED) {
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
                        Phase.SEASON_END -> Action.AcceptOffer(s.offers.minWith(compareBy<TransferOffer>({ it.tier }, { -it.wage })).id)
                        Phase.RETIRED -> break
                    }
                    e.apply(s, a)
                }
            }
        }
        rule.waitForIdle()
        // get to a fresh training week through the UI
        var g = 0
        while (phase() != Phase.TRAINING && g++ < 10) {
            when (phase()) {
                Phase.PRE_MATCH -> click("kickoff")
                Phase.KEY_MOMENT -> playMoments()
                Phase.POST_MATCH -> { waitResult(); click("continue") }
                Phase.EVENT -> click("event_0")
                Phase.EVENT_OUTCOME -> click("next_week")
                Phase.SEASON_END -> click("offer_0")
                else -> break
            }
        }
        // play weeks through the UI until we have captured a key moment and a win (mid-career, as a starter)
        var gotKm = false; var gotWin = false; var gotAim = false; var gotEvent = false; var weeks = 0
        while ((!gotKm || !gotWin || !gotAim || !gotEvent) && weeks++ < 14 && phase() == Phase.TRAINING) {
            val p = game().player
            click(if (p.fitness < 50) "rest" else "train_SHOOTING")
            waitPhase(Phase.PRE_MATCH); click("kickoff")
            waitPhase(Phase.KEY_MOMENT, Phase.POST_MATCH)
            if (phase() == Phase.KEY_MOMENT) {
                val best = "km_" + game().lastReport!!.keyMoment!!.options.maxByOrNull { it.odds }!!.id
                rule.waitUntil(10_000) { exists(best) } // the key-moment screen is really on screen, not the old frame
                if (!gotKm) { shot("02-key-moment"); gotKm = true }
                click(best); rule.waitForIdle()
                if (exists("km_shoot")) { if (!gotAim) { shot("02b-aim"); gotAim = true }; click("km_shoot") }
                playMoments()
            }
            waitPhase(Phase.POST_MATCH)
            waitResult()
            val r = game().lastReport!!
            if (!gotWin && r.played && r.goalsFor > r.goalsAgainst && r.goals > 0) { shot("03-match-result"); gotWin = true }
            click("continue")
            waitPhase(Phase.EVENT, Phase.TRAINING, Phase.SEASON_END)
            if (phase() == Phase.EVENT) { if (!gotEvent) { shot("05b-event"); gotEvent = true }; click("event_0"); waitPhase(Phase.EVENT_OUTCOME); click("next_week") }
            if (phase() == Phase.SEASON_END) click("offer_0")
            waitPhase(Phase.TRAINING)
        }
        shot("05-training-week")
        click("tab_CAREER"); shot("06-career-history")
        click("tab_LEAGUE"); shot("07-league-table")
        click("tab_UPGRADES"); shot("08-upgrades")
        click("tab_WEEK")
    }
}
