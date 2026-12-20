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
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.ui.unit.dp
import online.vibeskill.pitchbound.audio.Sfx
import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.scene.ShotInput
import online.vibeskill.pitchbound.ui.PbCard
import online.vibeskill.pitchbound.ui.SectionLabel
import online.vibeskill.pitchbound.ui.scene.MomentFilm
import online.vibeskill.pitchbound.ui.scene.Shot
import online.vibeskill.pitchbound.ui.scene.matchColors
import online.vibeskill.pitchbound.ui.theme.Pb
import online.vibeskill.pitchbound.ui.theme.PitchboundTheme

/**
 * Debug-only: plays the moment films one after another, the same composable the game uses (for the
 * store trailer and the 45-second recording).
 *   adb shell am start -n online.vibeskill.football.career.debug/online.vibeskill.pitchbound.MomentDemoActivity [--es only goal|penalty|two|reel]
 */
class MomentDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Sfx.init(this)
        val data = GameData.loadDefault()
        val only = intent?.getStringExtra("only")
        // scenario, option, success, input
        val reel = listOf(
            Triple("one_on_one", 1, true) to ShotInput(0.72, 0.15, 0.62, 0.1),
            Triple("free_kick", 0, true) to ShotInput(0.7, 0.8, 0.66, 0.65),
            Triple("corner_header", 0, true) to ShotInput(-0.6, 0.5, 0.6, 0.0),
            Triple("two_v_one", 1, true) to ShotInput(0.0, 0.3, 0.5, 0.0),
            Triple("penalty", 0, false) to ShotInput(-0.8, 0.2, 0.7, 0.0),
            Triple("long_shot", 0, true) to ShotInput(0.8, 0.85, 0.75, 0.0),
            Triple("last_ditch", 0, true) to ShotInput.NONE,
            Triple("volley", 0, true) to ShotInput(-0.7, 0.3, 0.6, 0.0),
            Triple("dribble", 2, true) to ShotInput(0.6, 0.2, 0.6, 0.0),
            Triple("rebound", 0, true) to ShotInput(0.3, 0.1, 0.5, 0.0),
            Triple("through_ball", 0, true) to ShotInput(0.0, 0.3, 0.6, 0.0),
            Triple("edge_of_box", 0, false) to ShotInput(0.9, 0.9, 0.95, 0.0),
        )
        val list = when (only) { "goal" -> reel.take(1); "penalty" -> reel.drop(4).take(1); "two" -> reel.take(2); "reel" -> reel.take(6); else -> reel }
        val colors = matchColors("#1565C0", "#C62828", 77, heroSkin = 3, heroHair = 0)
        // a recording of match moments: full screen, no status bar (as in the game's match screen)
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        setContent {
            PitchboundTheme {
                var i by remember { mutableIntStateOf(0) }
                val (spec, input) = list[i % list.size]
                val sc = data.keyMoments.byId.getValue(spec.first)
                val o = sc.options[spec.second]
                // the same full-screen picture as the game
                Box(Modifier.fillMaxSize()) {
                    key(i) {
                        MomentFilm(
                            Shot("demo:$i", sc.id, sc.kind, spec.second, o.assist, sc.defensive, spec.third, input, "${12 + (i * 17) % 78}' · Kingsport 1–0 Valemont", "Sam Okafor · ${12 + (i * 17) % 78}'"),
                            colors, onDone = { i++ }, showSkipHint = false, shareable = false, fullScreen = true,
                        )
                    }
                    // the score band, as in the game
                    val minute = 12 + (i * 17) % 78
                    androidx.compose.foundation.layout.Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()
                        .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.9f), androidx.compose.ui.graphics.Color.Transparent)))
                        .padding(top = 10.dp, bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Kingsport  ${i % 2}–${(i + 1) % 2}  Valemont", color = online.vibeskill.pitchbound.ui.theme.Pb.Amber, style = MaterialTheme.typography.titleMedium)
                        Text("$minute'  ·  " + (if (i % 2 == 0) Tr.t("Score to level it") else Tr.t("Score to stretch the lead")), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    // the situation is read before the strike and gone once the ball is struck, as in the game
                    var showText by remember(i) { mutableStateOf(true) }
                    LaunchedEffect(i) { kotlinx.coroutines.delay(1100); showText = false }
                    if (showText) Text(Tr.t(sc.text).replace("{opponent}", "Valemont"), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 70.dp, start = 16.dp, end = 16.dp)
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(12.dp))
                }
            }
        }
    }
}
