package online.vibeskill.pitchbound.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.engine.Action
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.ui.*
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.roundToInt

/** Callbacks the week flow needs from outside: actions, and the optional rewarded video. */
class WeekCallbacks(
    val act: (Action) -> Unit,
    val rewardedReady: Boolean,
    val watchRewarded: (token: String) -> Unit,
    val newCareer: () -> Unit,
)

@Composable
fun WeekScreen(engine: CareerEngine, s: GameState, cb: WeekCallbacks, contentPadding: PaddingValues, listState: LazyListState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = contentPadding.calculateTopPadding() + 12.dp, bottom = contentPadding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (s.phase) {
            Phase.TRAINING -> training(engine, s, cb)
            Phase.PRE_MATCH -> preMatch(engine, s, cb)
            Phase.KEY_MOMENT -> keyMoment(engine, s, cb)
            Phase.POST_MATCH -> postMatch(engine, s, cb)
            Phase.EVENT, Phase.EVENT_OUTCOME -> event(s, cb)
            Phase.SEASON_END -> seasonEnd(engine, s, cb)
            Phase.RETIRED -> retired(engine, s, cb)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.fixtureCard(engine: CareerEngine, s: GameState) {
    val fx = engine.currentFixture(s) ?: return
    val home = fx.homeId == s.player.clubId
    val opp = if (home) fx.awayId else fx.homeId
    val own = s.clubStrength.getValue(s.player.clubId)
    val oppStr = s.clubStrength.getValue(opp)
    val role = engine.rules.role(s)
    val tablePos = engine.table(s).indexOfFirst { it.clubId == opp } + 1
    item {
        PbCard {
            SectionLabel("Week ${s.week + 1} of ${engine.weeksPerSeason} · ${if (home) "Home" else "Away"}")
            Spacer(Modifier.height(6.dp))
            Text("vs ${engine.rules.clubName(opp)}", style = MaterialTheme.typography.headlineSmall)
            Text("${ordinal(tablePos)} in the table · strength $oppStr (yours $own)", color = Pb.ChalkDim)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(role.label, roleColor(role), filled = true)
                Spacer(Modifier.width(8.dp))
                Text(when (role) {
                    SquadRole.STARTER -> "You start every match."
                    SquadRole.ROTATION -> "You play some matches. Reach ${own + engine.data.tuning.starterMargin} overall to start."
                    SquadRole.BENCH -> "Mostly on the bench. Reach ${own + engine.data.tuning.rotationMargin} overall for more minutes."
                }, style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.training(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val p = s.player
    val rules = engine.rules
    val w = engine.data.tuning.overallWeights.getValue(p.position)
    if (s.tutorialStep == 0) item { Tip("First, decide how to spend the week. Training raises the attribute you pick; the gold ones matter most for a ${p.position.label.lowercase()}.") }
    fixtureCard(engine, s)
    item { SectionLabel("Train", Modifier.padding(top = 4.dp)) }
    val gain = rules.trainingGain(p)
    items(Attr.entries.sortedByDescending { w[it] ?: 0.0 }) { a ->
        val key = (w[a] ?: 0.0) >= 0.15
        val prog = p.trainingProgress[a.ordinal]
        val toNext = ((1.0 - prog) / gain).let { kotlin.math.ceil(it).toInt().coerceAtLeast(1) }
        ChoiceRow(
            title = a.label + if (key) "  ★" else "",
            detail = "Now ${p[a]} · ${(prog * 100).roundToInt()}% to next point · ${if (toNext == 1) "this session" else "$toNext sessions"} · −${engine.data.tuning.trainingFitnessCost} fitness",
            badge = "${p[a]}",
            highlight = key,
            tag = "train_${a.name}",
        ) { cb.act(Action.Train(TrainingChoice.train(a))) }
    }
    item { SectionLabel("Or", Modifier.padding(top = 4.dp)) }
    item { ChoiceRow("Rest", tag = "rest", detail = "+${engine.data.tuning.restFitness} fitness, +${engine.data.tuning.restMorale} morale. Fitness ${p.fitness} now.", badge = "♥") { cb.act(Action.Train(TrainingChoice.REST)) } }
    item { ChoiceRow("Sponsor work", "Earn ${rules.sponsorIncome(p)} coins. Grows with reputation.", badge = "◎") { cb.act(Action.Train(TrainingChoice.SPONSOR)) } }
    if (p.fitness < engine.data.tuning.lowFitnessPenalty) item { Tip("Fitness ${p.fitness}: below ${engine.data.tuning.lowFitnessPenalty} you play worse and train slower. Consider resting.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.preMatch(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    if (s.tutorialStep == 1) item { Tip("Matchday. Kick off: if the ball falls to you, you'll make the call that decides the moment.") }
    if (s.lastTrainingNote.isNotBlank()) item { PbCard { SectionLabel("This week"); Text(s.lastTrainingNote, style = MaterialTheme.typography.titleMedium) } }
    fixtureCard(engine, s)
    item { PrimaryButton("Kick off", tag = "kickoff") { cb.act(Action.PlayMatch) } }
}

private fun androidx.compose.foundation.lazy.LazyListScope.keyMoment(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val km = s.lastReport?.keyMoment ?: return
    item {
        PbCard(highlight = true) {
            SectionLabel("Key moment · ${engine.rules.clubName(s.lastReport!!.opponentId)}")
            Spacer(Modifier.height(8.dp))
            Text(km.text, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text("Score so far ${s.lastReport!!.goalsFor}–${s.lastReport!!.goalsAgainst}. Your odds come from your attributes.", color = Pb.ChalkDim)
        }
    }
    items(km.options) { o ->
        ChoiceRow(o.label, "Uses " + o.attrs.joinToString(" + ") { "${it.label} ${s.player[it]}" }, badge = "${(o.odds * 100).roundToInt()}%", tag = "km_${o.id}") {
            cb.act(Action.KeyMomentChoice(o.id))
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.postMatch(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val r = s.lastReport ?: return
    val result = when { r.goalsFor > r.goalsAgainst -> "WIN" to Pb.Win; r.goalsFor < r.goalsAgainst -> "LOSS" to Pb.Loss; else -> "DRAW" to Pb.Draw }
    item {
        PbCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(result.first, result.second, filled = true)
                Spacer(Modifier.width(10.dp))
                Text(engine.rules.clubName(s.player.clubId) + " vs " + engine.rules.clubName(r.opponentId), color = Pb.ChalkDim, style = MaterialTheme.typography.bodyMedium)
            }
            Text("${r.goalsFor} – ${r.goalsAgainst}", fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 52.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(r.headline, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            r.keyMomentResult?.let {
                Spacer(Modifier.height(10.dp))
                Text("${it.optionLabel} (${(it.odds * 100).roundToInt()}%): ${it.text}", color = if (it.scored) Pb.Win else Pb.Loss, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    item {
        PbCard {
            if (r.played) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("%.1f".format(r.rating), "Rating", if (r.rating >= 7) Pb.Win else if (r.rating < 6) Pb.Loss else Pb.Chalk)
                BigStat("${r.goals}", "Goals"); BigStat("${r.assists}", "Assists"); BigStat("${r.minutes}'", "Minutes")
            } else Text("You didn't get on the pitch. Improve your overall to earn minutes.", color = Pb.ChalkDim)
            Spacer(Modifier.height(12.dp))
            Text("Wage +${r.wage}" + if (r.bonus > 0) "   ·   Match bonus +${r.bonus}" else "", fontFamily = Numbers, color = Pb.Amber)
        }
    }
    val token = engine.rewardAvailable(s)
    if (token != null) item {
        OutlinedButton(onClick = { cb.watchRewarded(token) }, enabled = cb.rewardedReady, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(if (cb.rewardedReady) "▶  Watch a video: double your bonus (+${r.bonus})" else "Bonus video not available right now")
        }
    }
    if (r.rewardClaimed) item { Text("Bonus doubled ✓", color = Pb.Win, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
    if (s.tutorialStep == 2) item { Tip("Wages and bonuses buy permanent upgrades in the Upgrades tab. Continue to see who wants a word.") }
    item { PrimaryButton("Continue", tag = "continue") { cb.act(Action.ContinueAfterMatch) } }
}

private fun androidx.compose.foundation.lazy.LazyListScope.event(s: GameState, cb: WeekCallbacks) {
    val e = s.activeEvent ?: return
    item {
        PbCard(highlight = s.phase == Phase.EVENT) {
            SectionLabel(e.speaker)
            Spacer(Modifier.height(6.dp))
            Text(e.text, style = MaterialTheme.typography.titleLarge)
        }
    }
    if (s.phase == Phase.EVENT) {
        itemsIndexed(e.choices) { i, c -> ChoiceRow(c.label, c.preview, tag = "event_$i") { cb.act(Action.EventChoice(c.id)) } }
    } else {
        val chosen = e.choices.firstOrNull { it.id == e.chosenId }
        item {
            PbCard {
                SectionLabel("You chose: ${chosen?.label ?: ""}")
                Spacer(Modifier.height(6.dp))
                Text(e.outcome ?: "", style = MaterialTheme.typography.bodyLarge)
                chosen?.let { Text(it.preview, color = Pb.Amber, modifier = Modifier.padding(top = 8.dp)) }
            }
        }
        item { PrimaryButton("Next week", tag = "next_week") { cb.act(Action.ContinueAfterEvent) } }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.seasonEnd(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val se = s.seasonEnd ?: return
    val r = se.record
    item {
        PbCard(highlight = true) {
            SectionLabel("Season ${r.year} is over")
            Text("${ordinal(r.leaguePos)} in ${engine.rules.tierName(r.tier)}", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("${r.apps}", "Apps"); BigStat("${r.goals}", "Goals"); BigStat("${r.assists}", "Assists"); BigStat("%.2f".format(r.avgRating), "Avg")
            }
            Spacer(Modifier.height(10.dp))
            Text("Reputation ${signed(se.reputationChange)} → ${s.player.reputation}", color = Pb.Amber)
            r.honours.forEach { Text("🏆 $it", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp)) }
            if (s.player.clubId in se.promoted) Text("${engine.rules.clubName(s.player.clubId)} are promoted!", color = Pb.Win)
            if (s.player.clubId in se.relegated) Text("${engine.rules.clubName(s.player.clubId)} are relegated.", color = Pb.Loss)
        }
    }
    item { SectionLabel("Your offers for next season · overall ${engine.rules.overall(s.player)}") }
    itemsIndexed(s.offers) { i, o ->
        ChoiceRow(
            tag = "offer_$i",
            title = (if (o.isRenewal) "Stay: " else "") + engine.rules.clubName(o.clubId),
            detail = "${engine.rules.tierName(o.tier)} · ${o.role.label} · ${o.wage}/wk (${signed(o.wage - s.player.wage)}) · bonus ${o.signingBonus}",
            badge = "T${o.tier}",
            highlight = o.tier < engine.playerTier(s),
        ) { cb.act(Action.AcceptOffer(o.id)) }
    }
    if (s.offers.none { it.isRenewal }) item { Tip("Your club won't renew: you weren't getting games. A fresh start can be the best move.") }
    item {
        val next = engine.data.tiers.filter { it < engine.playerTier(s) }.maxOrNull()
        if (next != null) {
            val need = engine.data.tuning.minRepFor(next)
            Text("Clubs in ${engine.rules.tierName(next)} look for reputation $need+ and a squad level near your overall.", color = Pb.ChalkDim, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.retired(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val c = s.hall.lastOrNull() ?: return
    item {
        PbCard(highlight = true) {
            SectionLabel("Final whistle")
            Text("${c.name} retires at ${s.player.age}.", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("${c.apps}", "Apps"); BigStat("${c.goals}", "Goals"); BigStat("${c.peakOverall}", "Peak"); BigStat("T${c.bestTier}", "Best")
            }
            Spacer(Modifier.height(8.dp))
            Text("Clubs: " + c.clubs.joinToString(" → "), color = Pb.ChalkDim)
            c.honours.forEach { Text("🏆 $it", modifier = Modifier.padding(top = 4.dp)) }
        }
    }
    item { PrimaryButton("Start a new career", tag = "new_career") { cb.newCareer() } }
}

fun ordinal(n: Int): String = n.toString() + when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
