package online.vibeskill.pitchbound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import online.vibeskill.pitchbound.audio.Sfx
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.ui.MomentReplay
import online.vibeskill.pitchbound.ui.PbCard
import online.vibeskill.pitchbound.ui.SectionLabel
import online.vibeskill.pitchbound.ui.Shot
import online.vibeskill.pitchbound.ui.theme.Pb
import online.vibeskill.pitchbound.ui.theme.PitchboundTheme

/**
 * Debug-only: plays the animated key moments one after another, the same composable the game uses.
 *   adb shell am start -n online.vibeskill.football.career.debug/online.vibeskill.pitchbound.MomentDemoActivity [--es only goal|penalty]
 */
class MomentDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Sfx.init(this)
        val only = intent?.getStringExtra("only")
        val all = listOf(
            Triple("one_on_one", 1, true) to Tr.t("Through on goal against {opponent}. The keeper rushes out.").replace("{opponent}", "Valemont"),
            Triple("penalty", 0, true) to Tr.t("Penalty! You pick up the ball. Their keeper bounces on the line."),
            Triple("free_kick", 0, true) to Tr.t("Free kick, twenty-five metres out. The captain hands you the ball."),
            Triple("edge_of_box", 1, false) to Tr.t("The ball drops to you on the edge of the box. Defenders are closing."),
            Triple("corner_header", 0, true) to Tr.t("Corner kick. You lose your marker at the back post."),
            Triple("last_ditch", 0, true) to Tr.t("Last minute. Their striker breaks clear. Only you can stop this."),
        )
        val list = when (only) { "goal" -> all.take(1); "penalty" -> all.drop(1).take(1); "two" -> all.take(2); else -> all }
        setContent {
            PitchboundTheme {
                var i by remember { mutableIntStateOf(0) }
                val (spec, text) = list[i % list.size]
                Surface(Modifier.fillMaxSize(), color = Pb.Night) {
                    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        PbCard(highlight = true) {
                            SectionLabel(Tr.t("Key moment"), color = Pb.Amber)
                            Spacer(Modifier.height(6.dp))
                            Text(text, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(10.dp))
                            key(i) {
                                MomentReplay(
                                    Shot("demo:$i", spec.first, spec.second, 0.8, spec.third, spec.first == "last_ditch"),
                                    ourColor = Color(0xFF1565C0), theirColor = Color(0xFFC62828),
                                    onDone = { i++ }, showSkipHint = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
