package online.vibeskill.pitchbound.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.model.SquadRole
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb

val CardShape = RoundedCornerShape(20.dp)

@Composable
fun PbCard(modifier: Modifier = Modifier, highlight: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Pb.cardGlow)
            .border(BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) Pb.Amber else Pb.Line), CardShape)
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = Pb.ChalkDim) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)

@Composable
fun Tip(text: String) {
    Row(
        Modifier.fillMaxWidth().clip(CardShape).background(Pb.Amber.copy(alpha = 0.12f))
            .border(1.dp, Pb.Amber.copy(alpha = 0.55f), CardShape).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(50)).background(Pb.Amber), contentAlignment = Alignment.Center) {
            Text("!", fontFamily = Numbers, fontWeight = FontWeight.Black, color = Pb.Night)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Pb.Chalk)
    }
}

@Composable
fun Pill(text: String, color: Color = Pb.ChalkDim, filled: Boolean = false) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (filled) Pb.Night else color,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (filled) color else Color.Transparent)
            .border(1.dp, color, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

fun roleColor(r: SquadRole) = when (r) { SquadRole.STARTER -> Pb.Win; SquadRole.ROTATION -> Pb.Amber; SquadRole.BENCH -> Pb.Loss }

@Composable
fun StatBar(label: String, value: Int, progress: Float = 0f, emphasis: Boolean = false, trailing: String? = null) {
    val fill by animateFloatAsState(value / 99f, label = "bar")
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (emphasis) FontWeight.Bold else FontWeight.Normal,
                color = if (emphasis) Pb.Chalk else Pb.ChalkDim, modifier = Modifier.weight(1f))
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim, modifier = Modifier.padding(end = 8.dp))
            Text("$value", fontFamily = Numbers, fontWeight = FontWeight.Black, color = if (emphasis) Pb.Amber else Pb.Chalk)
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Pb.Night)) {
            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                .background(if (emphasis) Pb.amberGlow else Brush.horizontalGradient(listOf(Pb.Win.copy(alpha = 0.6f), Pb.Win))))
        }
        if (progress > 0f) {
            Spacer(Modifier.height(3.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(Pb.Night)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Pb.Chalk.copy(alpha = 0.55f)))
            }
        }
    }
}

@Composable
fun BigStat(value: String, label: String, color: Color = Pb.Chalk, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 30.sp, color = color)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim, textAlign = TextAlign.Center)
    }
}

/** Main call to action: amber gradient, presses down slightly. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, tag: String = "", onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().heightIn(min = 58.dp).testTag(tag).scale(s).clip(shape)
            .background(if (enabled) Pb.amberGlow else Brush.verticalGradient(listOf(Pb.Line, Pb.Line)))
            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (enabled) Pb.Night else Pb.ChalkDim)
    }
}

/** Tappable choice. [leading] holds a crest or icon; [badge] shows a price, odds or level. */
@Composable
fun ChoiceRow(
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    badgeColor: Color = Pb.Amber,
    enabled: Boolean = true,
    highlight: Boolean = false,
    tag: String = "",
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val border by animateColorAsState(if (highlight) Pb.Amber else Pb.Line, label = "b")
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(CardShape)
            .background(if (highlight) Brush.horizontalGradient(listOf(Pb.TurfHigh, Pb.Turf)) else Pb.cardGlow)
            .border(if (highlight) 2.dp else 1.dp, border, CardShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) Pb.Chalk else Pb.ChalkDim)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
        }
        if (badge != null) {
            Spacer(Modifier.width(12.dp))
            Text(badge, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 20.sp, color = if (enabled) badgeColor else Pb.ChalkDim)
        }
    }
}

fun signed(v: Int) = if (v > 0) "+" + "%,d".format(v) else if (v == 0) "0" else "−" + "%,d".format(-v)
