package online.vibeskill.pitchbound.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import online.vibeskill.pitchbound.audio.Sfx
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.scene.*
import online.vibeskill.pitchbound.share.ClipExporter
import online.vibeskill.pitchbound.ui.theme.Pb

/**
 * A moment the player has just played, kept by the view model until its film has been shown.
 * [scored] is the engine's result (for a defensive moment: the tackle was won).
 */
data class Shot(
    val key: String,
    val scenarioId: String,
    val kind: String,
    val optionIndex: Int,
    val assist: Boolean,
    val defensive: Boolean,
    val scored: Boolean,
    val input: ShotInput,
    /** Text for the clip's caption, e.g. "73' · Kingsport 2–1 Valemont". */
    val caption: String = "",
    /** The scorer's card under GOAL, e.g. "Sam Okafor · 73'". */
    val scorer: String = "",
) {
    val seed: Long get() = key.hashCode().toLong() * 31 + scenarioId.hashCode()
    fun scene() = MomentScene(scenarioId, kind, optionIndex, assist, defensive, scored, input, seed, ShotModel.keeperLean(key))
}

private const val PLAY_MS = 3200
private const val SLOW = 0.33

/**
 * The film of a moment: run-up, strike, flight, the keeper's dive and the verdict. A goal is shown again in
 * slow motion with the crowd, and can be saved and shared as a vertical clip. Tap to skip.
 * Follows the system animation scale (instant when animations are off).
 */
@Composable
fun MomentFilm(shot: Shot, colors: SceneColors, onDone: () -> Unit, modifier: Modifier = Modifier, showSkipHint: Boolean = true, shareable: Boolean = true, fullScreen: Boolean = false) {
    val scene = remember(shot) { shot.scene() }
    val renderer = remember(scene, colors) { SceneRenderer(scene, colors, sceneLabels().withScorer(shot.scorer)) }
    val t = remember(shot) { Animatable(0f) }
    var replay by remember(shot) { mutableStateOf(false) }
    var finished by remember(shot) { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    val done by rememberUpdatedState(onDone)
    val good = scene.verdict() == Verdict.GOAL || scene.verdict() == Verdict.ASSIST

    LaunchedEffect(shot) {
        Sfx.whistle()
        t.animateTo(scene.tStrike.toFloat(), tween((PLAY_MS * scene.tStrike).toInt(), easing = LinearEasing))
        Sfx.kick()
        t.animateTo(scene.tArrive.toFloat(), tween((PLAY_MS * (scene.tArrive - scene.tStrike)).toInt(), easing = LinearEasing))
        when (scene.verdict()) {
            Verdict.GOAL, Verdict.ASSIST -> {
                Sfx.net()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                kotlinx.coroutines.delay(90)                 // hit-stop: the net holds the ball for a beat
                Sfx.goal()
            }
            Verdict.TACKLE_WON -> Sfx.cheer()
            Verdict.POST, Verdict.BAR -> { Sfx.post(); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); Sfx.groan() }
            else -> Sfx.groan()
        }
        // a goal gets time to sink in: the celebration runs slower and the GOAL word stays up
        t.animateTo(1f, tween((PLAY_MS * (1 - scene.tArrive) * (if (good) 2.4 else 1.0)).toInt(), easing = LinearEasing))
        if (good) kotlinx.coroutines.delay(500)
        if (good) {
            // slow-motion replay of the strike and the finish, with the crowd
            replay = true
            Sfx.cheer()
            val from = (scene.tStrike - 0.12).toFloat().coerceAtLeast(0f)
            t.snapTo(from)
            t.animateTo((scene.tArrive + 0.12).toFloat().coerceAtMost(1f), tween((PLAY_MS * (scene.tArrive + 0.12 - from) / SLOW).toInt(), easing = LinearEasing))
            replay = false
            t.snapTo(1f)
        }
        finished = true
        if (!good || !shareable) done()
    }

    Box(sceneBox(modifier, fullScreen).testTag("moment_replay")
        .clickable(remember { MutableInteractionSource() }, indication = null) { done() }) {
        Canvas(Modifier.fillMaxSize()) {
            val tv = t.value.toDouble()
            // camera pushes in while the ball flies and shakes on a goal
            val push = seg(tv, scene.tStrike - 0.05, scene.tArrive)
            // a tall full screen is already close to the goal: push in less so the posts stay in the picture
            val zoom = 1.0 + (if (replay) 0.55 else 0.35) * easeInOut(push) * (if (fullScreen) 0.4 else 1.0)
            val shake = if (good && tv > scene.tArrive) (1 - seg(tv, scene.tArrive, scene.tArrive + 0.2)) * 1.6 else 0.0
            renderer.draw(ComposeCanvas2D(this), tv, zoom, shake, replay)
        }
        if (finished && good && shareable) {
            Row(Modifier.align(Alignment.BottomCenter).then(if (fullScreen) Modifier.navigationBarsPadding().padding(bottom = 24.dp) else Modifier.padding(12.dp)), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilmButton(if (sharing) Tr.t("Saving…") else Tr.t("Share clip"), "share_clip", Pb.Amber, Color(0xFF10200F)) {
                    if (sharing) return@FilmButton
                    sharing = true
                    scope.launch {
                        ClipExporter.saveAndShare(context, shot, colors)
                        sharing = false
                    }
                }
                FilmButton(Tr.t("Continue"), "film_continue", Color.Black.copy(alpha = 0.55f), Color.White) { done() }
            }
        } else if (showSkipHint) {
            Text(Tr.t("Tap to skip"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).testTag("replay_skip"))
        }
    }
}

@Composable
private fun FilmButton(label: String, tag: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp,
        modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp).testTag(tag))
}

/** Club colour from a "#RRGGBB" string. */
fun argbOf(hex: String?, fallback: Int): Int = runCatching { android.graphics.Color.parseColor(hex) }.getOrDefault(fallback)

/** Kits for a match: readable on the grass and against each other; club patterns from the club id. */
fun matchColors(ourHex: String?, theirHex: String?, patternSeed: Int = 0, heroBoots: Int = 0xFF111111.toInt(), heroSkin: Int = -1, heroHair: Int = -1): SceneColors =
    SceneColors.forMatch(argbOf(ourHex, 0xFFF2D43B.toInt()), argbOf(theirHex, 0xFFC62828.toInt()), patternSeed, heroSkin, heroHair, heroBoots)
