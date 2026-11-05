package online.vibeskill.pitchbound.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.model.Position
import online.vibeskill.pitchbound.ui.*
import online.vibeskill.pitchbound.ui.theme.Pb

private val positionBlurb = mapOf(
    Position.STRIKER to "Goals are your currency. Shooting and physical win you the shirt.",
    Position.WINGER to "Pace and dribbling. You create chaos and the odd screamer.",
    Position.MIDFIELDER to "Passing runs the game. Assists, free kicks, control.",
    Position.DEFENDER to "Defending and physical. Clean sheets and last-ditch tackles.",
)

@Composable
fun NewCareerScreen(
    engine: CareerEngine,
    hasPrevious: Boolean,
    damagedSave: String?,
    onCreate: (String, Position, String, Long) -> Unit,
    onCancel: (() -> Unit)?,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var position by rememberSaveable { mutableStateOf(Position.STRIKER) }
    val seed = rememberSaveable { System.nanoTime() xor 0x9E3779B97F4A7C15uL.toLong() }
    val clubs = remember(seed) { engine.startingClubs(seed) }
    var club by rememberSaveable { mutableStateOf(clubs.first()) }
    val rules = engine.rules
    val t = engine.data.tuning

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("PITCHBOUND", style = MaterialTheme.typography.labelMedium, color = Pb.Amber)
        if (step == 0) {
            Text(if (hasPrevious) "A new kid, a new dream." else "You are ${t.startAge}. A club in the bottom division wants you.", style = MaterialTheme.typography.displaySmall)
            Text("Every week you choose how to train, then play. Every choice shows its price before you commit.", color = Pb.ChalkDim)
            if (damagedSave != null) Tip("Your previous save could not be read ($damagedSave). A copy was kept; starting fresh.")
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(24) }, singleLine = true,
                label = { Text("Player name") }, modifier = Modifier.fillMaxWidth().testTag("name"),
            )
            SectionLabel("Position")
            for (p in Position.entries) {
                ChoiceRow(p.label, positionBlurb.getValue(p), highlight = p == position, tag = "pos_${p.name}") { position = p }
            }
            PrimaryButton("Choose your first club", enabled = name.isNotBlank(), tag = "to_clubs") { step = 1 }
            if (onCancel != null) TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Back to my career") }
        } else {
            Text("Three clubs from ${rules.tierName(engine.data.bottomTier)} have called.", style = MaterialTheme.typography.headlineSmall)
            Text("Pick the one you want to start at. A weaker squad means more minutes; a stronger one pushes you harder.", color = Pb.ChalkDim)
            for (id in clubs) {
                val def = engine.data.clubById.getValue(id)
                val start = t.startAttrs.getValue(position)
                val estOverall = t.overallWeights.getValue(position).entries.sumOf { (a, w) -> start.getValue(a) * w }.toInt()
                val role = rules.roleFor(estOverall, def.strength)
                ChoiceRow(
                    def.name,
                    "Squad strength ${def.strength} · you'd start as ${role.label.lowercase()} · ${rules.baseWage(def.tier, role, false)} coins/week",
                    highlight = id == club,
                    badge = def.short,
                ) { club = id }
            }
            PrimaryButton("Sign the contract", tag = "sign") { onCreate(name.trim(), position, club, seed) }
            TextButton(onClick = { step = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Back", fontWeight = FontWeight.Bold) }
        }
    }
}
