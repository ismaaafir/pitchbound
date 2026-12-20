package online.vibeskill.pitchbound.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.scene.GOAL_H
import online.vibeskill.pitchbound.core.scene.GOAL_HALF
import online.vibeskill.pitchbound.core.scene.SceneColors
import online.vibeskill.pitchbound.core.scene.ShotModel
import online.vibeskill.pitchbound.ui.scene.MomentAim
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Training drill in the match scene itself: five balls with the same drag-to-aim, hold-for-power input.
 * Shooting: five different set-ups (edge of the box, penalty, free kick, one-on-one, long range), each with a
 * gold ring in the goal to hit. Passing: weight the pass into the green. Hits give the session's bonus. Skippable.
 */
@Composable
fun ShotDrill(skill: String, passing: Boolean, colors: SceneColors, onDone: (level: Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val seed0 = remember { System.nanoTime() }
    val total = 5
    var ball by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf<String?>(null) }
    var ended by remember { mutableStateOf(false) }
    fun finish() {
        if (ended) return
        ended = true
        onDone(when { hits >= 5 -> 3; hits >= 3 -> 2; hits >= 2 -> 1; else -> 0 })
    }
    // the set-up for this ball
    val shots = listOf("edge_of_box" to "shot", "penalty" to "penalty", "free_kick" to "free_kick", "one_on_one" to "shot", "long_shot" to "shot")
    val passes = listOf(Triple("through_ball", "pass", 0), Triple("two_v_one", "two_v_one", 1))
    val (scenario, kind, option) = if (passing) passes[ball % passes.size] else shots[ball % shots.size].let { Triple(it.first, it.second, 0) }
    val ring = remember(ball) {
        val rnd = Random(seed0 + ball)
        if (passing) null else Offset((if (rnd.nextBoolean()) 1 else -1) * (0.45f + rnd.nextFloat() * 0.4f), 0.2f + rnd.nextFloat() * 0.6f)
    }
    val lean = remember(ball) { ShotModel.keeperLean("drill$seed0$ball") }

    LaunchedEffect(last) {
        if (last == null) return@LaunchedEffect
        delay(900)
        last = null
        if (ball + 1 >= total) finish() else ball++
    }

    Dialog(onDismissRequest = { onDone(0) }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Pb.Night)) {
            key(ball) {
                MomentAim(scenario, kind, option, passing, 0.5, oddsFor = { 0.5 }, colors = colors, seed = seed0 + ball * 7919, lean = lean,
                    modifier = Modifier.fillMaxSize(), fullScreen = true, ring = ring) { inp ->
                    val band = ShotModel.powerBand(kind, passing)
                    val hit = if (passing) inp.power in band
                    else ring != null && hypot((inp.targetX - ring.x) * GOAL_HALF, (inp.targetY - ring.y) * GOAL_H) < 0.95 &&
                        inp.power in (band.start - 0.05)..(band.endInclusive + 0.05)
                    last = when {
                        hit -> if (passing) Tr.t("Perfect pass!") else Tr.t("Top bins!")
                        passing -> if (inp.power > band.endInclusive) Tr.t("Too heavy") else Tr.t("Too soft")
                        abs(inp.targetX) > 1 || inp.targetY > 1 -> Tr.t("Off target")
                        else -> Tr.t("Missed the ring")
                    }
                    if (hit) { hits++; haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                }
            }
            // header: what the drill is and how it is going
            Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 16.dp, end = 16.dp).fillMaxWidth()
                .background(Color(0xE607160F), androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Tr.f("{0} drill", skill), color = Pb.Chalk, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(if (passing) Tr.t("Hold to weight the pass. Let go in the green.") else Tr.t("Hit the gold ring: drag to aim, hold for power."),
                    color = Pb.ChalkDim, fontSize = 13.sp, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Tr.f("Hits {0} of {1}", hits, total), color = Pb.Win, fontWeight = FontWeight.Bold)
                    Text(Tr.f("Ball {0}/{1}", (ball + 1).coerceAtMost(total), total), color = Pb.Chalk, fontWeight = FontWeight.Bold)
                }
            }
            last?.let { Text(it, color = Pb.Chalk, fontSize = 28.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.Center).background(Color(0xCC07160F)).padding(horizontal = 16.dp, vertical = 8.dp)) }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Tr.t("2 hits: +20% · 3 hits: +40% · 5 hits: +60% to this session"), color = Pb.Chalk, fontSize = 12.sp,
                    modifier = Modifier.background(Color(0xB307160F)).padding(horizontal = 8.dp, vertical = 2.dp))
                TextButton(onClick = { onDone(0) }, modifier = Modifier.testTag("drill_skip")) { Text(Tr.t("Skip drill"), color = Pb.Chalk, fontWeight = FontWeight.Bold) }
            }
            // a tag the device test can wait for
            Box(Modifier.size(1.dp).testTag("drill_pitch"))
        }
    }
}
