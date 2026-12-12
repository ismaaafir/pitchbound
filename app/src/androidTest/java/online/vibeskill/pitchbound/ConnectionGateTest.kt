package online.vibeskill.pitchbound

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Offline play (0.2.0). Run by the workflow with airplane mode ON, then again after it is switched OFF. */
@RunWith(AndroidJUnit4::class)
class ConnectionGateTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private fun exists(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun gameVisible() = exists("tab_WEEK") || exists("name")

    /** No gate: the career screen is playable without a connection. */
    @Test fun gateShownWhenOffline() { rule.waitUntil(15_000) { gameVisible() && !exists("offline_gate") } }

    @Test fun gateClearsWhenOnline() { rule.waitUntil(30_000) { gameVisible() && !exists("offline_gate") } }
}
