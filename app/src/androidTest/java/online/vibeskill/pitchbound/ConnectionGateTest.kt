package online.vibeskill.pitchbound

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run by the workflow with airplane mode ON, then again after it is switched OFF. */
@RunWith(AndroidJUnit4::class)
class ConnectionGateTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private fun gateVisible() = rule.onAllNodesWithTag("offline_gate").fetchSemanticsNodes().isNotEmpty()

    @Test fun gateShownWhenOffline() { rule.waitUntil(15_000) { gateVisible() } }

    @Test fun gateClearsWhenOnline() { rule.waitUntil(30_000) { !gateVisible() } }
}
