package online.vibeskill.pitchbound.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.model.SquadRole
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb

val CardShape = RoundedCornerShape(18.dp)

@Composable
fun PbCard(modifier: Modifier = Modifier, highlight: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Pb.Turf)
            .border(BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) Pb.Amber else Pb.Line), CardShape)
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = Pb.ChalkDim, modifier = modifier)

@Composable
fun Tip(text: String) {
    Row(
        Modifier.fillMaxWidth().clip(CardShape).background(Pb.Amber.copy(alpha = 0.14f))
            .border(1.dp, Pb.Amber.copy(alpha = 0.6f), CardShape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("COACH", style = MaterialTheme.typography.labelSmall, color = Pb.Amber, modifier = Modifier.padding(end = 10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Pb.Chalk)
    }
}

@Composable
fun Pill(text: String, color: Color = Pb.ChalkDim, filled: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = if (filled) Pb.Night else color,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (filled) color else Color.Transparent)
            .border(1.dp, color, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

fun roleColor(r: SquadRole) = when (r) { SquadRole.STARTER -> Pb.Win; SquadRole.ROTATION -> Pb.Amber; SquadRole.BENCH -> Pb.Loss }

@Composable
fun StatBar(label: String, value: Int, progress: Float = 0f, emphasis: Boolean = false, trailing: String? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (emphasis) FontWeight.Bold else FontWeight.Normal,
                color = if (emphasis) Pb.Chalk else Pb.ChalkDim, modifier = Modifier.weight(1f))
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim, modifier = Modifier.padding(end = 8.dp))
            Text("$value", fontFamily = Numbers, fontWeight = FontWeight.Bold, color = Pb.Chalk)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Pb.Night)) {
            Box(Modifier.fillMaxWidth(value / 99f).fillMaxHeight().background(if (emphasis) Pb.Amber else Pb.Win.copy(alpha = 0.8f)))
        }
        if (progress > 0f) {
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(Pb.Night)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Pb.Chalk.copy(alpha = 0.6f)))
            }
        }
    }
}

@Composable
fun BigStat(value: String, label: String, color: Color = Pb.Chalk, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 28.sp, color = color)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim, textAlign = TextAlign.Center)
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, tag: String = "", onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp).testTag(tag), shape = RoundedCornerShape(14.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ChoiceRow(title: String, detail: String, modifier: Modifier = Modifier, badge: String? = null, enabled: Boolean = true, highlight: Boolean = false, tag: String = "", onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(CardShape)
            .background(if (highlight) Pb.TurfHigh else Pb.Turf)
            .border(1.dp, if (highlight) Pb.Amber else Pb.Line, CardShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) Pb.Chalk else Pb.ChalkDim)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
        }
        if (badge != null) Text(badge, fontFamily = Numbers, fontWeight = FontWeight.Bold, color = Pb.Amber, modifier = Modifier.padding(start = 12.dp))
    }
}

fun signed(v: Int) = if (v >= 0) "+$v" else "−${-v}"
