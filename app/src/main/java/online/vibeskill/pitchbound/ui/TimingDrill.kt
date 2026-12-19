package online.vibeskill.pitchbound.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Timing drill for a training session: a marker sweeps across a bar; tap when it is in the gold zone.
 * Three tries; each hit adds 20% to the session's progress. Skippable.
 */
@Composable
fun TimingDrill(skill: String, onDone: (hits: Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    var pos by remember { mutableFloatStateOf(0f) }
    var tries by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf<Boolean?>(null) }
    val zone = 0.42f..0.58f
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { pos = (0.5 + 0.5 * sin((it - start) / 1000.0 * PI * (1.1 + tries * 0.25))).toFloat() }
    }
    AlertDialog(
        onDismissRequest = { onDone(hits) },
        confirmButton = {
            Button(onClick = {
                val hit = pos in zone
                if (hit) { hits++; haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                last = hit
                tries++
                if (tries >= 3) onDone(hits)
            }, modifier = Modifier.heightIn(min = 52.dp).testTag("drill_hit")) { Text(Tr.t("TAP!"), fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = { onDone(0) }, modifier = Modifier.testTag("drill_skip")) { Text(Tr.t("Skip drill")) } },
        title = { Text(Tr.f("{0} drill", skill)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(Tr.t("Tap when the marker is in the gold zone. Each hit adds 20% to this session."))
                Canvas(Modifier.fillMaxWidth().height(36.dp)) {
                    val w = size.width; val h = size.height
                    drawRoundRect(Pb.Turf, size = size, cornerRadius = CornerRadius(h / 2))
                    drawRoundRect(Pb.Amber, Offset(w * zone.start, 0f), Size(w * (zone.endInclusive - zone.start), h), CornerRadius(h / 4))
                    drawCircle(Pb.Chalk, h * 0.42f, Offset(w * pos, h / 2))
                }
                Text(Tr.f("Hits {0} of {1}", hits, tries) + when (last) { true -> "  ✓"; false -> "  ✗"; null -> "" },
                    color = if (last == false) Pb.Loss else Pb.Win, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Pb.Night,
    )
}
