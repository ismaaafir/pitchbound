package online.vibeskill.pitchbound.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
    Position.STRIKER to "Goals are your currency. Shooting and power win you the shirt.",
    Position.WINGER to "Pace and dribbling. You create chaos and the odd screamer.",
    Position.MIDFIELDER to "Passing runs the game. Assists, free kicks, control.",
    Position.DEFENDER to "Tackles and strength. Clean sheets and last-ditch heroics.",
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

    AnimatedContent(step, transitionSpec = {
        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
    }, label = "step") { st ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (st == 0) {
                HeroArt(height = 320.dp)
                Column(Modifier.padding(horizontal = 20.dp).offset(y = (-56).dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionLabel("Pitchbound · Football career", color = Pb.Amber)
                    Text(if (hasPrevious) "A new kid.\nA new dream." else "You're ${t.startAge}.\nThe dream starts now.", style = MaterialTheme.typography.displayMedium)
                    Text("Train every week, take the decisive shot, win promotions and earn your big transfer. Every choice shows its price before you commit.",
                        style = MaterialTheme.typography.bodyLarge, color = Pb.ChalkDim)
                    if (damagedSave != null) Tip("Your previous save could not be read ($damagedSave). A copy was kept; starting fresh.")
                    OutlinedTextField(
                        value = name, onValueChange = { name = it.take(24) }, singleLine = true,
                        label = { Text("Your player's name") }, modifier = Modifier.fillMaxWidth().testTag("name"),
                    )
                    SectionLabel("Position")
                    for (p in Position.entries) {
                        ChoiceRow(p.label, positionBlurb.getValue(p), highlight = p == position, tag = "pos_${p.name}", badge = p.short,
                            badgeColor = if (p == position) Pb.Amber else Pb.ChalkDim) { position = p }
                    }
                    PrimaryButton("Choose your first club", enabled = name.isNotBlank(), tag = "to_clubs") { step = 1 }
                    if (onCancel != null) TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Back to my career") }
                }
            } else {
                Column(Modifier.safeDrawingPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionLabel("Step 2 of 2", color = Pb.Amber)
                    Text("Three clubs want you.", style = MaterialTheme.typography.displaySmall)
                    Text("All play in ${rules.tierName(engine.data.bottomTier)}. A weaker squad means more minutes; a stronger one pushes you harder.",
                        style = MaterialTheme.typography.bodyLarge, color = Pb.ChalkDim)
                    for (id in clubs) {
                        val def = engine.data.clubById.getValue(id)
                        val start = t.startAttrs.getValue(position)
                        val estOverall = t.overallWeights.getValue(position).entries.sumOf { (a, w) -> start.getValue(a) * w }.toInt()
                        val role = rules.roleFor(estOverall, def.strength)
                        ChoiceRow(
                            def.name,
                            "Squad ${def.strength} · ${role.label.lowercase()} · ${rules.baseWage(def.tier, role, false)} coins a week",
                            highlight = id == club,
                            leading = { ClubCrest(engine, id, 48.dp) },
                        ) { club = id }
                    }
                    PrimaryButton("Sign the contract", tag = "sign") { onCreate(name.trim(), position, club, seed) }
                    TextButton(onClick = { step = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Back", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** Shown whenever there's no internet. The career is safe on the phone. */
@Composable
fun ConnectionGate(onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().testTag("offline_gate")) {
        HeroArt(height = 300.dp)
        Column(Modifier.padding(horizontal = 24.dp).offset(y = (-40).dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("No connection", style = MaterialTheme.typography.displaySmall)
            Text("Pitchbound needs the internet to play. Your career is saved on this phone; connect to Wi-Fi or mobile data and carry on where you left off.",
                style = MaterialTheme.typography.bodyLarge, color = Pb.ChalkDim)
            PrimaryButton("Try again", tag = "retry") { onRetry() }
        }
    }
}

/** Neutral age screen (Families policy): no default answer and no hint about what an answer changes. */
@Composable
fun AgeScreen(onConfirm: (Int) -> Unit) {
    val now = online.vibeskill.pitchbound.data.AgePrefs.currentYear()
    var year by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionLabel("Pitchbound", color = Pb.Amber)
        Text("What year were you born?", style = MaterialTheme.typography.displaySmall)
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("year_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items((now downTo now - 90).toList().size) { i ->
                val y = now - i
                ChoiceRow("$y", "", highlight = year == y, tag = "year_$y") { year = y }
            }
        }
        PrimaryButton("Continue", enabled = year != null, tag = "age_continue") { year?.let(onConfirm) }
    }
}
