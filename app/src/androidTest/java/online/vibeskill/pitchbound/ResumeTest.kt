package online.vibeskill.pitchbound

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import online.vibeskill.pitchbound.ui.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Run in a NEW process after [GameFlowTest] (the workflow force-stops the app in between).
 * Proves the career saved before process termination is restored exactly.
 */
@RunWith(AndroidJUnit4::class)
class ResumeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun careerIsRestoredAfterProcessDeath() {
        val expect = File(rule.activity.filesDir, "expect.txt")
        assumeTrue("GameFlowTest must run first", expect.exists())
        val (id, weeks, coins, season) = expect.readText().split(";")
        val vm = ViewModelProvider(rule.activity)[GameViewModel::class.java]
        rule.waitUntil(10_000) { vm.ui.value.game != null }
        val g = vm.ui.value.game!!
        assertEquals(id, g.careerId)
        assertEquals(weeks.toInt(), g.totalWeeks)
        assertEquals(coins.toLong(), g.player.coins)
        assertEquals(season.toInt(), g.season.number)
        // the restored career is playable: the week screen is showing
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("tab_WEEK").fetchSemanticsNodes().isNotEmpty() }
    }
}
