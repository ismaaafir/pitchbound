package online.vibeskill.pitchbound.ui.screens

import online.vibeskill.pitchbound.core.i18n.Tr

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
    Position.STRIKER to Tr.t("Goals are your currency. Shooting and power win you the shirt."),
    Position.WINGER to Tr.t("Pace and dribbling. You create chaos and the odd screamer."),
    Position.MIDFIELDER to Tr.t("Passing runs the game. Assists, free kicks, control."),
    Position.DEFENDER to Tr.t("Tackles and strength. Clean sheets and last-ditch heroics."),
)

@Composable
fun NewCareerScreen(
    engine: CareerEngine,
    hasPrevious: Boolean,
    damagedSave: String?,
    onCreate: (String, Position, String, Long, online.vibeskill.pitchbound.core.model.Look) -> Unit,
    onCancel: (() -> Unit)?,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val seed = rememberSaveable { System.nanoTime() xor 0x9E3779B97F4A7C15uL.toLong() }
    // Pre-filled with an invented name so the career starts in one tap; the player can type their own.
    var name by rememberSaveable { mutableStateOf(suggestedName(seed)) }
    var position by rememberSaveable { mutableStateOf(Position.STRIKER) }
    var country by rememberSaveable { mutableStateOf(defaultCountry(engine)) }
    val clubs = remember(seed, country) { engine.startingClubs(seed, countryId = country) }
    var club by rememberSaveable(country) { mutableStateOf(clubs.first()) }
    var skin by rememberSaveable { mutableIntStateOf(((seed ushr 5) % 6).toInt().let { if (it < 0) -it else it }) }
    var hair by rememberSaveable { mutableIntStateOf(((seed ushr 11) % 6).toInt().let { if (it < 0) -it else it }) }
    var style by rememberSaveable { mutableIntStateOf(0) }
    val look = online.vibeskill.pitchbound.core.model.Look(skin, hair, style)
    val kit = online.vibeskill.pitchbound.ui.scene.argbOf(engine.data.clubById[engine.quickStartClub(seed, country)]?.color, 0xFF1E4FD8.toInt())
    val rules = engine.rules
    val t = engine.data.tuning

    AnimatedContent(step, transitionSpec = {
        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
    }, label = "step") { st ->
      Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = if (st == 0) 96.dp else 12.dp)) {
            if (st == 0) {
                online.vibeskill.pitchbound.ui.LookPicker(look, kit) { skin = it.skin; hair = it.hair }
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel(Tr.t("Pitchbound · Football career"), color = Pb.Amber)
                    Text(if (hasPrevious) Tr.t("A new kid.\nA new dream.") else Tr.f("You're {0}.\nThe dream starts now.", t.startAge), style = MaterialTheme.typography.headlineLarge)
                    Text(Tr.t("Your first match in 30 seconds. The whole career is free."), style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
                    if (damagedSave != null) Tip(Tr.f("Your previous save could not be read ({0}). A copy was kept; starting fresh.", damagedSave))
                    OutlinedTextField(
                        value = name, onValueChange = { name = it.take(24) }, singleLine = true,
                        label = { Text(Tr.t("Your player's name")) }, modifier = Modifier.fillMaxWidth().testTag("name"),
                    )
                    CountryPicker(engine, country) { country = it }
                    // compact 2 x 2 position picker, so the start button stays on screen
                    for (row in Position.entries.chunked(2)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (p in row) {
                            val sel = p == position
                            OutlinedButton(
                                onClick = { position = p },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pos_${p.name}"),
                                border = androidx.compose.foundation.BorderStroke(if (sel) 2.dp else 1.dp, if (sel) Pb.Amber else Pb.ChalkDim.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (sel) Pb.Amber.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent),
                            ) { Text(p.label, color = if (sel) Pb.Amber else Pb.Chalk, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Text(positionBlurb.getValue(position), style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
                    // playstyle: a small head start in one skill, paid for by another
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (ps in online.vibeskill.pitchbound.core.model.Playstyle.entries) {
                            val sel = ps.ordinal == style
                            OutlinedButton(onClick = { style = ps.ordinal }, modifier = Modifier.heightIn(min = 44.dp).testTag("style_${ps.name}"),
                                border = androidx.compose.foundation.BorderStroke(if (sel) 2.dp else 1.dp, if (sel) Pb.Amber else Pb.ChalkDim.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(horizontal = 12.dp)) { Text(ps.label, color = if (sel) Pb.Amber else Pb.Chalk, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Text(online.vibeskill.pitchbound.core.model.Playstyle.entries[style].blurb, style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
                    TextButton(onClick = { step = 1 }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().testTag("to_clubs")) {
                        Text(Tr.t("Or choose your first club"), color = Pb.ChalkDim)
                    }
                    if (onCancel != null) TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(Tr.t("Back to my career")) }
                }
            } else {
                Column(Modifier.safeDrawingPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionLabel(Tr.t("Your first club"), color = Pb.Amber)
                    Text(Tr.t("Three clubs want you."), style = MaterialTheme.typography.displaySmall)
                    Text(Tr.f("All play in {0}. A weaker squad means more minutes; a stronger one pushes you harder.", rules.leagueName(country, engine.data.bottomTier)),
                        style = MaterialTheme.typography.bodyLarge, color = Pb.ChalkDim)
                    for (id in clubs) {
                        val def = engine.data.clubById.getValue(id)
                        val start = t.startAttrs.getValue(position)
                        val estOverall = t.overallWeights.getValue(position).entries.sumOf { (a, w) -> start.getValue(a) * w }.toInt()
                        val role = rules.roleFor(estOverall, def.strength)
                        ChoiceRow(
                            def.name,
                            Tr.f("Squad {0} · {1} · {2} coins a week", def.strength, role.label.lowercase(), rules.baseWage(engine.data.level(def.country, def.tier), role, false)),
                            highlight = id == club,
                            leading = { ClubCrest(engine, id, 48.dp) },
                        ) { club = id }
                    }
                    PrimaryButton(Tr.t("Sign the contract"), tag = "sign") { onCreate(name.trim(), position, club, seed, look) }
                    TextButton(onClick = { step = 0 }, modifier = Modifier.fillMaxWidth()) { Text(Tr.t("Back"), fontWeight = FontWeight.Bold) }
                }
            }
        }
        // the start button stays on screen whatever the phone's height
        if (st == 0) Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to androidx.compose.ui.graphics.Color.Transparent, 0.22f to Pb.Night, 1f to Pb.Night))
                .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
        ) {
            PrimaryButton(Tr.t("Start my career"), enabled = name.isNotBlank(), tag = "start_career") {
                onCreate(name.trim(), position, engine.quickStartClub(seed, country), seed, look)
            }
        }
      }
    }
}


/** Flag emoji from a two-letter region code (the game uses real countries, never real clubs). */
fun flagOf(countryId: String): String {
    val iso = COUNTRY_ISO[countryId] ?: return ""
    if (iso == "GB-ENG") return "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC65\uDB40\uDC6E\uDB40\uDC67\uDB40\uDC7F"
    return iso.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

private val COUNTRY_ISO = mapOf(
    "ENG" to "GB-ENG", "ESP" to "ES", "ITA" to "IT", "GER" to "DE", "FRA" to "FR", "BRA" to "BR",
    "ARG" to "AR", "TUR" to "TR", "MEX" to "MX", "USA" to "US", "IDN" to "ID", "VNM" to "VN",
    "NED" to "NL", "POR" to "PT", "BEL" to "BE", "CRO" to "HR", "SUI" to "CH", "DEN" to "DK", "POL" to "PL", "SRB" to "RS",
    "URU" to "UY", "COL" to "CO", "ECU" to "EC", "CHI" to "CL", "JPN" to "JP", "KOR" to "KR", "AUS" to "AU", "KSA" to "SA",
    "THA" to "TH", "MAS" to "MY", "MAR" to "MA", "SEN" to "SN", "NGA" to "NG", "EGY" to "EG",
)

/** Home country from the phone's language and region, so most players never need to change it. */
fun defaultCountry(engine: CareerEngine): String {
    val loc = java.util.Locale.getDefault()
    val byRegion = mapOf("BR" to "BRA", "PT" to "BRA", "TR" to "TUR", "ID" to "IDN", "MX" to "MEX", "AR" to "ARG", "ES" to "ESP",
        "VN" to "VNM", "IT" to "ITA", "FR" to "FRA", "DE" to "GER", "AT" to "GER", "US" to "USA", "GB" to "ENG")
    val byLang = mapOf("pt" to "BRA", "tr" to "TUR", "id" to "IDN", "in" to "IDN", "es" to "ESP", "vi" to "VNM", "it" to "ITA", "fr" to "FRA", "de" to "GER")
    val id = byRegion[loc.country] ?: byLang[loc.language] ?: "ENG"
    return if (id in engine.data.countryById) id else engine.data.countries.first().id
}

@Composable
private fun CountryPicker(engine: CareerEngine, selected: String, onPick: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(
        Modifier.fillMaxWidth().testTag("country_picker"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        state = androidx.compose.foundation.lazy.rememberLazyListState(engine.data.countries.indexOfFirst { it.id == selected }.coerceAtLeast(0)),
    ) {
        items(engine.data.countries.size) { i ->
            val c = engine.data.countries[i]
            FilterChip(
                selected = c.id == selected, onClick = { onPick(c.id) },
                leadingIcon = { online.vibeskill.pitchbound.ui.ClubCrest(engine, "nat:${c.id}", 22.dp) },
                label = { Text(c.name, fontWeight = if (c.id == selected) FontWeight.Bold else FontWeight.Normal) },
                modifier = Modifier.heightIn(min = 44.dp).testTag("country_${c.id}"),
            )
        }
    }
}

/** Neutral age screen (Families policy): no default answer and no hint about what an answer changes. */
@Composable
fun AgeScreen(onConfirm: (Int) -> Unit) {
    val now = online.vibeskill.pitchbound.data.AgePrefs.currentYear()
    var year by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionLabel(Tr.t("Pitchbound"), color = Pb.Amber)
        Text(Tr.t("What year were you born?"), style = MaterialTheme.typography.displaySmall)
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("year_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items((now downTo now - 90).toList().size) { i ->
                val y = now - i
                ChoiceRow("$y", "", highlight = year == y, tag = "year_$y") { year = y }
            }
        }
        PrimaryButton(Tr.t("Continue"), enabled = year != null, tag = "age_continue") { year?.let(onConfirm) }
    }
}

private val FIRST = listOf("Leo", "Kai", "Mateo", "Ari", "Noah", "Rafa", "Emre", "Dani", "Luca", "Theo", "Yusuf", "Bruno", "Iker", "Sami", "Adi", "Nico", "Tomas", "Elias", "Joel", "Malik")
private val LAST = listOf("Marin", "Okoro", "Vale", "Kaya", "Duarte", "Brandt", "Mensah", "Novak", "Arden", "Quinto", "Halden", "Torvik", "Sauro", "Bekele", "Lindqvist", "Carvel", "Ostrom", "Pereda", "Tanaka", "Wolde")

/** An invented player name (no real footballer), different for each new career. */
private fun suggestedName(seed: Long): String {
    val r = java.util.Random(seed)
    return FIRST[r.nextInt(FIRST.size)] + " " + LAST[r.nextInt(LAST.size)]
}
