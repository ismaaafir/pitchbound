package online.vibeskill.pitchbound.ui.screens

import online.vibeskill.pitchbound.core.i18n.Tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.engine.Action
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.ui.*
import online.vibeskill.pitchbound.ui.scene.*
import online.vibeskill.pitchbound.core.scene.ShotInput
import online.vibeskill.pitchbound.core.scene.ShotModel
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import kotlin.math.roundToInt

/** Callbacks the week flow needs from outside: actions, and the optional rewarded video. */
class WeekCallbacks(
    val act: (Action) -> Unit,
    val rewardedReady: Boolean,
    val watchRewarded: (token: String) -> Unit,
    val newCareer: () -> Unit,
    /** Takes key-moment option (index) with the shot input (null = no aiming); the view model queues the film. */
    val takeKeyMoment: (Int, ShotInput?) -> Unit = { _, _ -> },
    /** The replay waiting to be shown before this match's result, if any. */
    val replay: Shot? = null,
    val replayShown: () -> Unit = {},
    val setFullMatch: (Boolean) -> Unit = {},
    val setDifficulty: (Int) -> Unit = {},
    /** The skill whose timing drill is open, if any. */
    val drilling: Attr? = null,
    val drill: (Attr) -> Unit = {},
    val drillDone: () -> Unit = {},
    /** Opens today's daily shot. */
    val openDaily: () -> Unit = {},
)

private val attrGlyph = mapOf(
    Attr.PACE to "»", Attr.SHOOTING to "◎", Attr.PASSING to "⇄", Attr.DRIBBLING to "∿", Attr.DEFENDING to "◈", Attr.PHYSICAL to "▲",
)

@Composable
private fun Glyph(text: String, highlight: Boolean = false) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (highlight) Pb.Amber.copy(alpha = 0.18f) else Pb.Night),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Black, color = if (highlight) Pb.Amber else Pb.Chalk) }
}

/** Opt-in rewarded button: states the action and the exact reward; disabled (never blocking) when no ad is ready. */
@Composable
internal fun RewardButton(label: String, ready: Boolean, tag: String, onClick: () -> Unit) {
    if (online.vibeskill.pitchbound.ui.Marketing.captures) return
    // Offline or no fill: the offer is simply not shown (0.2.0), so offline play never shows a dead button.
    if (!ready) return
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag(tag),
        border = androidx.compose.foundation.BorderStroke(2.dp, Pb.Amber), shape = RoundedCornerShape(16.dp)) {
        Text("▶  $label", style = MaterialTheme.typography.labelLarge, color = Pb.Amber, textAlign = TextAlign.Center)
    }
}

@Composable
fun WeekScreen(engine: CareerEngine, s: GameState, cb: WeekCallbacks, contentPadding: PaddingValues, listState: LazyListState) {
    // The drill is a dialog: kept outside the list so it opens wherever the tapped row was scrolled to.
    // after the goal film the result appears: always from the top (score first)
    if (s.phase == Phase.POST_MATCH) LaunchedEffect(cb.replay == null) { listState.scrollToItem(0) }
    if (s.phase == Phase.TRAINING) cb.drilling?.let { a ->
        val done: (Int) -> Unit = { hits -> cb.drillDone(); cb.act(Action.Train(TrainingChoice(TrainingKind.TRAIN, a, hits))) }
        if (a == Attr.SHOOTING || a == Attr.PASSING) online.vibeskill.pitchbound.ui.ShotDrill(a.label, a == Attr.PASSING, sceneColorsFor(engine, s, engine.matchContext(s)?.let { c -> if (c.home == c.us) c.away else c.home } ?: engine.data.clubs.first { it.id != s.player.clubId }.id), done) else TimingDrill(a.label, done)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = contentPadding.calculateTopPadding() + 12.dp, bottom = contentPadding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (s.phase) {
            Phase.TRAINING -> training(engine, s, cb)
            Phase.PRE_MATCH -> preMatch(engine, s, cb)
            Phase.KEY_MOMENT -> keyMoment(engine, s, cb)
            Phase.POST_MATCH -> postMatch(engine, s, cb)
            Phase.EVENT, Phase.EVENT_OUTCOME -> event(engine, s, cb)
            Phase.SEASON_END -> seasonEnd(engine, s, cb)
            Phase.RETIRED -> retired(engine, s, cb)
        }
    }
}

private fun LazyListScope.fixtureCard(engine: CareerEngine, s: GameState) {
    val ctx = engine.matchContext(s) ?: return
    val home = ctx.home == ctx.us
    val opp = if (home) ctx.away else ctx.home
    val own = engine.comps.strengthOf(s, ctx.us)
    val oppStr = engine.comps.strengthOf(s, opp)
    val role = engine.rules.roleFor(engine.rules.overall(s.player) + engine.rules.repEdge(s.player.reputation) + (if (ctx.us.startsWith("nat:")) 0 else engine.rules.trustEdge(s.coachTrust)), own)
    val tablePos = if (ctx.comp == "league") engine.table(s).indexOfFirst { it.clubId == opp } + 1 else 0
    item {
        PbCard(highlight = ctx.comp != "league") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(if (ctx.comp == "league") Tr.f("Matchday {0} / {1}", s.week + 1, engine.weeksPerSeason) else ctx.title, Modifier.weight(1f), color = Pb.Amber)
                if (!ctx.us.startsWith("nat:")) Pill(if (home) Tr.t("Home") else Tr.t("Away"), Pb.ChalkDim)
            }
            Spacer(Modifier.height(14.dp))
            Scoreboard(engine, ctx.home, ctx.away, null, null)
            Spacer(Modifier.height(10.dp))
            val usName = engine.comps.teamName(ctx.us)
            Text((if (tablePos > 0) Tr.f("{0}: {1} in the table", engine.comps.teamName(opp), ordinal(tablePos)) + "\n" else "") +
                (if (home) Tr.f("Strength: {0} {1} · {2} {3} · you {4}", usName, own, engine.comps.teamName(opp), oppStr, engine.rules.overall(s.player))
                else Tr.f("Strength: {0} {1} · {2} {3} · you {4}", engine.comps.teamName(opp), oppStr, usName, own, engine.rules.overall(s.player))).let { t -> t.substringBeforeLast(" · ") + "\n" + t.substringAfterLast(" · ") },
                style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (ctx.knockout) Text(Tr.t("Knockout: a draw goes to penalties."), style = MaterialTheme.typography.bodyMedium, color = Pb.Amber, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(role.label, roleColor(role), filled = true)
                Spacer(Modifier.width(10.dp))
                Text(when (role) {
                    SquadRole.STARTER -> Tr.t("You start every match.")
                    SquadRole.ROTATION -> Tr.f("You play some matches. Reach {0} overall to start.", own + engine.data.tuning.starterMargin - engine.rules.repEdge(s.player.reputation) - (if (ctx.us.startsWith("nat:")) 0 else engine.rules.trustEdge(s.coachTrust)))
                    SquadRole.BENCH -> Tr.f("Mostly on the bench. Reach {0} overall for more minutes.", own + engine.data.tuning.rotationMargin - engine.rules.repEdge(s.player.reputation) - (if (ctx.us.startsWith("nat:")) 0 else engine.rules.trustEdge(s.coachTrust)))
                }, style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
            }
        }
    }
}

private fun LazyListScope.training(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val p = s.player
    val rules = engine.rules
    val w = engine.data.tuning.overallWeights.getValue(p.position)
    if (s.tutorialStep == 0) item { Tip(Tr.f("First, choose how to spend the week. Training raises the skill you pick; the gold ones matter most for a {0}.", p.position.label.lowercase())) }
    fixtureCard(engine, s)
    if (s.tutorialStep >= 3) item { DailyCard(engine, s, cb.openDaily) }
    if (s.tutorialStep >= 3) online.vibeskill.pitchbound.core.engine.Career.rival(engine, s)?.let { (name, _, goals) ->
        item { RivalRace(s.player.name, s.season.stats.leagueGoals, name, goals) }
    }
    item { SectionLabel(Tr.t("Choose this week's training"), Modifier.padding(top = 6.dp)) }
    val gain = rules.trainingGain(p)
    items(Attr.entries.sortedByDescending { w[it] ?: 0.0 }) { a ->
        val key = (w[a] ?: 0.0) >= 0.15
        val prog = p.trainingProgress[a.ordinal]
        val toNext = ((1.0 - prog) / gain).let { kotlin.math.ceil(it).toInt().coerceAtLeast(1) }
        ChoiceRow(
            title = a.label,
            detail = Tr.f("Next point ({0}): {1} · −{2} fitness", p[a] + 1, if (toNext == 1) Tr.t("levels up this session") else Tr.f("about {0} sessions", toNext), engine.data.tuning.trainingFitnessCost),
            badge = "${p[a]}",
            badgeColor = if (key) Pb.Amber else Pb.Chalk,
            highlight = key,
            tag = "train_${a.name}",
            leading = { Glyph(attrGlyph.getValue(a), key) },
        ) { cb.drill(a) }
    }
    item { SectionLabel(Tr.t("Or"), Modifier.padding(top = 4.dp)) }
    item {
        ChoiceRow(Tr.t("Rest"), tag = "rest", detail = Tr.f("+{0} fitness, +{1} morale (fitness now {2})", engine.data.tuning.restFitness, engine.data.tuning.restMorale, p.fitness),
            leading = { Glyph("♥") }) { cb.act(Action.Train(TrainingChoice.REST)) }
    }
    item {
        ChoiceRow(Tr.t("Sponsor work"), Tr.f("Earn {0} coins. Pays more as your reputation grows.", rules.sponsorIncome(p)), badge = "+${rules.sponsorIncome(p)}",
            leading = { Glyph("¤") }) { cb.act(Action.Train(TrainingChoice.SPONSOR)) }
    }
    if (p.fitness < engine.data.tuning.lowFitnessPenalty) item { Tip(Tr.f("Fitness {0}: below {1} you play worse and train slower. Rest, or watch a video for full fitness.", p.fitness, engine.data.tuning.lowFitnessPenalty)) }
    engine.fitnessBoostAvailable(s)?.let { tok ->
        item { RewardButton(Tr.f("WATCH A VIDEO: FULL FITNESS ({0} → 100)", p.fitness), cb.rewardedReady, "rw_fitness") { cb.watchRewarded(tok) } }
    }
    if (s.tutorialStep >= 3) item { ObjectivesCard(engine, s) }
}

private fun LazyListScope.preMatch(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    if (s.tutorialStep == 1) item { Tip(Tr.t("Matchday! Kick off. If the ball falls to you, you make the call that decides the moment.")) }
    if (s.cupTie?.startsWith("nations") == true) item { Tip(Tr.f("Called up by {0}! You play for your country this summer.", engine.comps.teamName("nat:" + s.nation))) }
    else if (s.cupTie != null) item { Tip(Tr.t("Cup night! A second match this week.")) }
    fixtureCard(engine, s)
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (full in listOf(false, true)) {
                val sel = s.fullMatch == full
                OutlinedButton(onClick = { cb.setFullMatch(full) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(if (full) "len_full" else "len_quick"),
                    border = androidx.compose.foundation.BorderStroke(if (sel) 2.dp else 1.dp, if (sel) Pb.Amber else Pb.ChalkDim.copy(alpha = 0.4f))) {
                    Text(if (full) Tr.t("Full match · 5 moments") else Tr.t("Quick match · 3 moments"), color = if (sel) Pb.Amber else Pb.Chalk,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center)
                }
            }
        }
    }
    // difficulty: every chance moves by 8 points, nothing else changes
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Tr.t("Difficulty"), color = Pb.ChalkDim, style = MaterialTheme.typography.labelLarge)
            for ((lvl, name) in listOf(0 to Tr.t("Easy"), 1 to Tr.t("Normal"), 2 to Tr.t("Hard"))) {
                val sel = s.difficulty == lvl
                OutlinedButton(onClick = { cb.setDifficulty(lvl) }, modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("diff_$lvl"),
                    border = androidx.compose.foundation.BorderStroke(if (sel) 2.dp else 1.dp, if (sel) Pb.Amber else Pb.ChalkDim.copy(alpha = 0.4f)),
                    contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(name, color = if (sel) Pb.Amber else Pb.Chalk, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
    item { PrimaryButton(Tr.t("Kick off"), tag = "kickoff") { cb.act(Action.PlayMatch) } }
    // what the week's training did, under the kick-off so match length and difficulty stay on screen
    if (s.lastTrainingNote.isNotBlank() && s.cupTie == null) item {
        PbCard { SectionLabel(Tr.t("This week"), color = Pb.Amber); Spacer(Modifier.height(4.dp)); Text(s.lastTrainingNote, style = MaterialTheme.typography.titleLarge) }
    }
}

private fun LazyListScope.keyMoment(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val r = s.lastReport ?: return
    val km = r.keyMoment ?: return
    if (replayCard(engine, s, cb)) return
    val defensive = engine.data.keyMoments.scenarios.firstOrNull { it.id == km.scenarioId }?.defensive == true
    item { MatchTicker(engine, s, r, km.minute) }
    retakeButton(engine, s, cb)
    item { KeyMomentBlock(engine, s, km, defensive, cb) }
}

/** Shows the replay of the moment just played (between moments and before the result). True when shown. */
private fun LazyListScope.replayCard(engine: CareerEngine, s: GameState, cb: WeekCallbacks): Boolean {
    val r = s.lastReport ?: return false
    val shot = cb.replay ?: return false
    if (!shot.key.startsWith(GameViewModel.matchKey(s) + ":")) return false
    val colors = sceneColorsFor(engine, s, r.opponentId)
    val idx = shot.key.substringAfterLast(':').toIntOrNull() ?: 0
    val minute = r.moments.getOrNull(idx)?.minute ?: 0
    item {
        PbCard(highlight = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(Tr.f("Key moment · {0}'", minute), Modifier.weight(1f), color = Pb.Amber)
                val (f, a) = r.scoreBefore(minute + 1)
                Text("$f – $a", fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
            Spacer(Modifier.height(8.dp))
            MomentFilm(shot, colors, onDone = cb.replayShown)
        }
    }
    return true
}

private fun LazyListScope.retakeButton(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    engine.retakeAvailable(s)?.let { tok ->
        val odds = s.lastReport?.moments?.lastOrNull()?.odds ?: return
        item { RewardButton(Tr.f("WATCH A VIDEO: RETAKE THE MISSED SHOT ({0})", pct(odds)), cb.rewardedReady, "rw_retake") { cb.watchRewarded(tok) } }
    }
}

/** Score ticker: the minute, the score at that minute and every goal so far. */
@Composable
private fun MatchTicker(engine: CareerEngine, s: GameState, r: MatchReport, minute: Int) {
    val (f, a) = r.scoreBefore(minute)
    val us = engine.comps.teamName(engine.matchContext(s)?.us ?: s.player.clubId); val them = engine.comps.teamName(r.opponentId)
    PbCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill(online.vibeskill.pitchbound.ui.minuteLabel(minute), Pb.Amber, filled = true)
            Spacer(Modifier.width(10.dp))
            Text(if (r.home) "$us  $f – $a  $them" else "$them  $a – $f  $us", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                maxLines = 2, modifier = Modifier.weight(1f).testTag("ticker"))
        }
        val goals = (r.ticker.filter { it.minute < minute }.map { it.minute to it.forUs } +
            r.moments.filter { (!it.defensive && it.scored) || (it.defensive && !it.scored) }.map { it.minute to !it.defensive }).sortedBy { it.first }
        if (goals.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(goals.joinToString("   ") { (m, ours) -> "⚽ $m' " + (if (ours) us else them) }, style = MaterialTheme.typography.bodySmall, color = Pb.ChalkDim, maxLines = 2)
        }
        val left = r.queue.size + 1
        Spacer(Modifier.height(4.dp))
        Text(Tr.f("Your moment {0} of {1}", r.moments.size + 1, r.moments.size + left), style = MaterialTheme.typography.labelMedium, color = Pb.ChalkDim)
    }
}

@Composable
private fun KeyMomentBlock(engine: CareerEngine, s: GameState, km: KeyMoment, defensive: Boolean, cb: WeekCallbacks) {
    var picked by remember(km.scenarioId, km.minute) { mutableStateOf<Int?>(null) }
    val r = s.lastReport!!
    val sc = engine.data.keyMoments.byId.getValue(km.scenarioId)
    val colors = sceneColorsFor(engine, s, r.opponentId)
    val seed = (GameViewModel.matchKey(s) + ":" + r.moments.size).hashCode().toLong()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PbCard(highlight = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(Tr.f("Key moment · {0}'", km.minute), Modifier.weight(1f), color = Pb.Amber)
            }
            Spacer(Modifier.height(8.dp))
            Text(km.text, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            val i = picked
            if (i == null) {
                MomentStill(sc.id, sc.kind, sc.defensive, colors, seed)
                Spacer(Modifier.height(8.dp))
                Text(if (defensive) Tr.t("Your odds come from your skills. Make your call.") else Tr.t("Your odds come from your skills. Pick your shot, then aim it."),
                    style = MaterialTheme.typography.bodyMedium, color = Pb.ChalkDim)
            } else {
                val o = km.options[i]
                MomentAim(sc.id, sc.kind, i, o.assist, o.odds,
                    oddsFor = { inp -> engine.aimedOdds(o.odds, ShotModel.quality(sc.kind, o.assist, false, inp)) },
                    colors = colors, seed = seed) { inp -> cb.takeKeyMoment(i, inp) }
            }
        }
        val i = picked
        if (i == null) km.options.forEachIndexed { idx, o ->
            ChoiceRow(o.label, Tr.t("Uses ") + o.attrs.joinToString(" + ") { "${it.label} ${s.player[it]}" },
                badge = pct(o.odds), badgeColor = oddsColor(o.odds), tag = "km_${o.id}") {
                if (defensive) cb.takeKeyMoment(idx, null) else picked = idx
            }
        } else {
            val o = km.options[i]
            OutlinedButton(onClick = { cb.takeKeyMoment(i, null) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("km_shoot")) {
                Text(if (o.assist) Tr.f("Play it without timing ({0})", pct(o.odds)) else Tr.f("Shoot without aiming ({0})", pct(o.odds)), color = Pb.ChalkDim)
            }
            TextButton(onClick = { picked = null }, modifier = Modifier.fillMaxWidth().testTag("km_back")) { Text(Tr.t("Change shot"), color = Pb.ChalkDim) }
        }
    }
}

private fun LazyListScope.postMatch(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val r = s.lastReport ?: return
    if (replayCard(engine, s, cb)) return
    val result = when { r.goalsFor > r.goalsAgainst -> Tr.t("Win") to Pb.Win; r.goalsFor < r.goalsAgainst -> Tr.t("Loss") to Pb.Loss; else -> Tr.t("Draw") to Pb.Draw }
    val home = if (r.home) s.player.clubId else r.opponentId
    val away = if (r.home) r.opponentId else s.player.clubId
    item {
        PbCard(highlight = r.goals > 0) {
            // the result is the headline; your goals are in the numbers below
            Text(result.first.uppercase(), color = result.second, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 34.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("result_head"))
            Spacer(Modifier.height(8.dp))
            Scoreboard(engine, home, away, if (r.home) r.goalsFor else r.goalsAgainst, if (r.home) r.goalsAgainst else r.goalsFor)
            Spacer(Modifier.height(4.dp))
            for (m in r.moments) { // one short line per moment, so the whole result and Continue fit on one screen
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${m.minute}'", color = Pb.ChalkDim, fontFamily = Numbers, modifier = Modifier.width(36.dp))
                    Text(m.optionLabel, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(pct(m.odds), color = Pb.ChalkDim, fontFamily = Numbers, modifier = Modifier.padding(horizontal = 8.dp))
                    Text(if (m.scored) "✓" else "✗", color = if (m.scored) Pb.Win else Pb.Loss, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(12.dp))
            // your match in one row: rating, goals, assists, minutes; then what it paid
            if (r.played) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("%.1f".format(r.rating), Tr.t("Rating"), if (r.rating >= 7) Pb.Win else if (r.rating < 6) Pb.Loss else Pb.Chalk)
                BigStat("${r.goals}", Tr.t("Goals")); BigStat("${r.assists}", Tr.t("Assists")); BigStat("${r.minutes}'", Tr.t("Minutes"))
            } else Text(Tr.t("You didn't get on the pitch. Raise your overall to earn minutes."), color = Pb.ChalkDim)
            Spacer(Modifier.height(8.dp))
            Text("+${r.wage} " + Tr.t("Wage") + (if (r.bonus > 0) "   ·   +${r.bonus} " + Tr.t("Match bonus") else ""), color = Pb.Amber, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            // what to chase next week
            s.objectives.firstOrNull { !it.done }?.let { o ->
                Text(Tr.f("Season goal: {0}", o.label) + " · " + online.vibeskill.pitchbound.core.engine.Extras.progressText(s, o),
                    color = Pb.Chalk, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
    }
    // the way on comes first; the tip and the optional videos sit quietly below it
    item { PrimaryButton(Tr.t("Continue"), tag = "continue") { cb.act(Action.ContinueAfterMatch) } }
    if (s.tutorialStep == 2) item { Tip(Tr.t("Wages and bonuses buy permanent upgrades in the Shop. Continue to see who wants a word.")) }
    engine.rewardAvailable(s)?.let { tok ->
        item { RewardButton(Tr.f("WATCH A VIDEO: DOUBLE YOUR BONUS (+{0})", r.bonus), cb.rewardedReady, "rw_bonus") { cb.watchRewarded(tok) } }
    }
    if (r.rewardClaimed) item { Text(Tr.t("Bonus doubled ✓"), color = Pb.Win, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
}

private fun LazyListScope.event(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val e = s.activeEvent ?: return
    item {
        PbCard(highlight = s.phase == Phase.EVENT) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val face = speakerPortrait(engine.data.events.firstOrNull { it.id == e.eventId }?.speakerKey ?: e.speaker)
                if (face != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(face), contentDescription = e.speaker,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(50)).border(2.dp, Pb.Amber, RoundedCornerShape(50)))
                else Box(Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(Pb.Amber), contentAlignment = Alignment.Center) {
                    Text(e.speaker.take(1).uppercase(), fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Pb.Night)
                }
                Spacer(Modifier.width(12.dp))
                SectionLabel(e.speaker, color = Pb.Amber)
            }
            Spacer(Modifier.height(12.dp))
            Text("“${e.text}”", style = MaterialTheme.typography.titleLarge)
        }
    }
    if (s.phase == Phase.EVENT) {
        item { SectionLabel(Tr.t("Your answer: see what it changes before you choose")) }
        itemsIndexed(e.choices) { i, c -> ChoiceRow(c.label, c.preview, tag = "event_$i") { cb.act(Action.EventChoice(c.id)) } }
    } else {
        val chosen = e.choices.firstOrNull { it.id == e.chosenId }
        item {
            PbCard {
                SectionLabel(Tr.f("You chose: {0}", chosen?.label ?: ""))
                Spacer(Modifier.height(6.dp))
                Text(e.outcome ?: "", style = MaterialTheme.typography.bodyLarge)
                chosen?.let { Text(it.preview, color = Pb.Amber, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp)) }
            }
        }
        item { PrimaryButton(Tr.t("Next week"), tag = "next_week") { cb.act(Action.ContinueAfterEvent) } }
    }
}

private fun LazyListScope.seasonEnd(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val se = s.seasonEnd ?: return
    val r = se.record
    item {
        PbCard(highlight = true) {
            SectionLabel(Tr.f("Season {0} · final whistle", r.year), color = Pb.Amber)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClubCrest(engine, r.clubId, 52.dp)
                Spacer(Modifier.width(12.dp))
                Text(Tr.f("{0} in {1}", ordinal(r.leaguePos), engine.rules.leagueNameAtLevel(r.clubId, r.tier)), style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("${r.apps}", Tr.t("Apps")); BigStat("${r.goals}", Tr.t("Goals")); BigStat("${r.assists}", Tr.t("Assists")); BigStat("%.2f".format(r.avgRating), Tr.t("Avg"))
            }
            Spacer(Modifier.height(12.dp))
            Text(Tr.f("Reputation {0} → {1}", signed(se.reputationChange), s.player.reputation), color = Pb.Amber, style = MaterialTheme.typography.titleMedium)
            run { // the chase that never ends: the all-time list of legends
                val rank = online.vibeskill.pitchbound.core.engine.Extras.legendRank(s)
                val me = online.vibeskill.pitchbound.core.engine.Extras.myScore(s)
                val next = online.vibeskill.pitchbound.core.engine.Extras.LEGENDS.filter { it.score > me }.minByOrNull { it.score }
                Text(if (next == null) Tr.t("All-time list: number 1. Nobody has done more.")
                     else Tr.f("All-time list: #{0} · {1} more points to pass {2}", rank, next.score - me, next.name),
                    color = Pb.Chalk, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
            }
            r.honours.forEach { Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) { online.vibeskill.pitchbound.ui.MiniTrophy("cup"); Spacer(Modifier.width(8.dp)); Text(it, style = MaterialTheme.typography.titleMedium) } }
            if (s.player.clubId in se.promoted) Text(Tr.f("{0} are promoted!", engine.rules.clubName(s.player.clubId)), color = Pb.Win, style = MaterialTheme.typography.titleMedium)
            if (s.player.clubId in se.relegated) Text(Tr.f("{0} are relegated.", engine.rules.clubName(s.player.clubId)), color = Pb.Loss, style = MaterialTheme.typography.titleMedium)
        }
    }
    item { SectionLabel(Tr.f("Transfer window · your overall {0}", engine.rules.overall(s.player))) }
    // new clubs first (a level up at the top), staying where you are last
    items(s.offers.withIndex().sortedWith(compareBy({ it.value.stay }, { it.value.tier })).toList()) { (i, o) ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val terms = buildString {
                append(engine.rules.leagueName(engine.rules.countryOf(o.clubId), s.clubTier.getValue(o.clubId)))
                append(" · ").append(o.role.label).append("\n").append((if (o.wage == s.player.wage) Tr.f("{0}/wk", "%,d".format(o.wage)) else Tr.f("{0}/wk ({1})", "%,d".format(o.wage), signed(o.wage - s.player.wage))).replace("/", "/\u2060").replace(" (", "\u00A0("))
                if (!o.stay) append(" · ").append(if (o.years == 1) Tr.t("1 season") else Tr.f("{0} seasons", o.years))
                if (o.goalBonus > 0 && !o.stay) append(" · ").append(Tr.f("{0} a goal", "%,d".format(o.goalBonus)))
                if (o.signingBonus > 0) append(" · ").append(Tr.f("+{0} to sign", "%,d".format(o.signingBonus)))
                if (o.fee > 0) append(" · ").append(Tr.f("fee {0}", online.vibeskill.pitchbound.core.engine.Career.money(o.fee)))
            }
            ChoiceRow(
                tag = "offer_$i",
                title = when { o.loan -> Tr.t("Loan: "); o.stay -> ""; o.isRenewal -> Tr.t("Stay at "); else -> "" } + (if (o.stay) o.note else engine.rules.clubName(o.clubId)),
                detail = terms.replace(" · ", "\u00A0· "),
                badge = if (o.tier < engine.playerLevel(s)) "↑" else null,
                badgeColor = Pb.Win,
                highlight = o.tier < engine.playerLevel(s),
                leading = { ClubCrest(engine, o.clubId, 44.dp) },
            ) { cb.act(Action.AcceptOffer(o.id)) }
            // the two answers to an offer, on the offer itself
            Row(Modifier.fillMaxWidth().padding(start = 56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (!o.negotiated && !o.stay) OutlinedButton(onClick = { cb.act(Action.Negotiate(o.id)) }, modifier = Modifier.heightIn(min = 40.dp).testTag("talk_$i")) {
                    Text(Tr.t("Ask for more"), color = Pb.Amber, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { cb.act(Action.AcceptOffer(o.id)) }, colors = ButtonDefaults.buttonColors(containerColor = Pb.Amber, contentColor = Pb.Night),
                    modifier = Modifier.heightIn(min = 40.dp).testTag("sign_$i")) {
                    Text(if (o.stay) Tr.t("Stay") else Tr.t("Sign"), fontWeight = FontWeight.Black)
                }
            }
        }
    }
    engine.extraOfferAvailable(s)?.let { tok ->
        item { RewardButton(Tr.t("WATCH A VIDEO: GET ONE MORE TRANSFER OFFER"), cb.rewardedReady, "rw_offer") { cb.watchRewarded(tok) } }
    }
    if (s.offers.none { it.isRenewal }) item { Tip(Tr.t("Your club won't renew because you weren't getting games. A fresh start can be the best move.")) }
    item {
        val next = engine.data.tiers.filter { it < engine.playerTier(s) }.maxOrNull()
        if (next != null) {
            val need = engine.data.tuning.minRepFor(engine.data.level(engine.playerCountry(s), next))
            Text(Tr.f("{0} clubs look for reputation {1}+ and a squad level near your overall.", engine.rules.leagueName(engine.playerCountry(s), next), need), color = Pb.ChalkDim, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun LazyListScope.retired(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val c = s.hall.lastOrNull() ?: return
    item { PlayerCard(engine, s) }
    item {
        PbCard(highlight = true) {
            SectionLabel(Tr.t("Final whistle"), color = Pb.Amber)
            Text(Tr.f("{0} retires at {1}.", c.name, s.player.age), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("${c.apps}", Tr.t("Apps")); BigStat("${c.goals}", Tr.t("Goals")); BigStat("${c.peakOverall}", Tr.t("Peak")); BigStat("L${c.bestTier}", Tr.t("Best"))
            }
            Spacer(Modifier.height(8.dp))
            Text(Tr.t("Clubs: ") + c.clubs.joinToString(" → "), color = Pb.ChalkDim)
            c.honours.forEach { Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) { online.vibeskill.pitchbound.ui.MiniTrophy("cup"); Spacer(Modifier.width(8.dp)); Text(it) } }
        }
    }
    item {
        val l = engine.legacy(s.hall)
        PbCard {
            SectionLabel(Tr.t("Your legacy"), color = Pb.Amber)
            if (l > 0) {
                Text(Tr.f("Legacy {0}: your next player starts with +{0} reputation and +{1} to every skill.", l, l / 4), style = MaterialTheme.typography.titleMedium)
                Text(Tr.t("Win more honours and score more goals to pass on more."), color = Pb.ChalkDim)
            } else Text(Tr.t("Win honours, score 40+ goals or reach 85 overall to give your next player a head start."), color = Pb.ChalkDim)
        }
    }
    item { PrimaryButton(Tr.t("Start a new career"), tag = "new_career") { cb.newCareer() } }
}

/** English ordinal ("7th"); other languages get the bare number and put their own ordinal marks in the translated pattern. */
fun ordinal(n: Int): String = if (Tr.lang != "en") n.toString() else n.toString() + when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }

@Composable
private fun GoalBanner() {
    val scale = remember { androidx.compose.animation.core.Animatable(0.4f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 380f)) }
    Text(Tr.t("GOAL!"), fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 56.sp, color = Pb.Amber, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("goal_banner").graphicsLayer { scaleX = scale.value; scaleY = scale.value })
}

/** Two club colours too alike to tell the teams apart on the pitch. */
private fun closeColors(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Boolean =
    kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue) < 0.35f


/** Kits: club colours, or for the national team a fixed home/away pair. */
fun sceneColorsFor(engine: CareerEngine, s: GameState, opponentId: String): online.vibeskill.pitchbound.core.scene.SceneColors {
    val boots = online.vibeskill.pitchbound.core.engine.Career.BOOTS.firstOrNull { it.id == s.bootsOn }?.color ?: 0xFF111111.toInt()
    val look = s.player.look
    val c = if (opponentId.startsWith("nat:")) matchColors(nationKit(s.nation), nationKit(opponentId.removePrefix("nat:")), (s.nation + opponentId).hashCode(), boots, look.skin, look.hair)
    else matchColors(engine.data.clubById[s.player.clubId]?.color, engine.data.clubById[opponentId]?.color, (s.player.clubId + opponentId).hashCode(), boots, look.skin, look.hair)
    val home = s.lastReport?.home ?: true
    return c.apply {
        homeCrowd = home
        // the ground grows with the league: the home side's division picks the stadium; national teams play in the big bowls
        stadium = if (opponentId.startsWith("nat:")) 1 else (s.clubTier[if (home) s.player.clubId else opponentId] ?: 1).coerceIn(1, 3)
        heroName = s.player.name.trim().substringAfterLast(' ').uppercase(java.util.Locale.ROOT)
        heroCaptain = s.captain
    }
}

/** A kit colour per nation (invented, from a fixed palette). */
fun nationKit(id: String): String = NATION_KITS[id] ?: listOf("#F2F2F2", "#1F3A93", "#C62828", "#F2C230", "#1B8A3A", "#FF7A1A", "#0D0D0D", "#6CB4EE", "#7B1FA2")[(id.hashCode() and 0x7fffffff) % 9]

/** Plain shirt colours per nation (colours only, no crests), spread so two sides rarely look alike. */
private val NATION_KITS = mapOf(
    "ENG" to "#F2F2F2", "ESP" to "#C62828", "ITA" to "#1F5FBF", "GER" to "#1A1A1A", "FRA" to "#1F3A93", "BRA" to "#F2C230",
    "ARG" to "#6CB4EE", "TUR" to "#E53935", "MEX" to "#1B8A3A", "USA" to "#0B2A5B", "IDN" to "#B71C1C", "VNM" to "#D84315",
    "NED" to "#FF7A1A", "POR" to "#7A0A1A", "BEL" to "#8E1B1B", "CRO" to "#D32F2F", "SUI" to "#D50000", "DEN" to "#AD1457",
    "POL" to "#FAFAFA", "SRB" to "#9E1B32", "URU" to "#7FB7E8", "COL" to "#FFD600", "ECU" to "#F9A825", "CHI" to "#C2185B",
    "JPN" to "#1A237E", "KOR" to "#D32F2F", "AUS" to "#FBC02D", "KSA" to "#2E7D32", "THA" to "#283593", "MAS" to "#FFEB3B",
    "MAR" to "#B71C1C", "SEN" to "#00897B", "NGA" to "#43A047", "EGY" to "#C62828",
)

/** The scoring race with the career-long rival: two bars side by side. */
@Composable
private fun RivalRace(me: String, mine: Int, rival: String, theirs: Int) {
    val top = maxOf(mine, theirs, 1).toFloat()
    PbCard {
        SectionLabel(Tr.t("Scoring race"), color = Pb.Amber)
        for ((n, g, you) in listOf(Triple(me, mine, true), Triple(rival, theirs, false))) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(n, Modifier.width(120.dp), color = if (you) Pb.Amber else Pb.Chalk, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 13.sp)
                Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Pb.Night)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(g / top).background(if (you) Pb.Amber else Pb.Loss))
                }
                Text("$g", Modifier.width(34.dp), textAlign = TextAlign.End, fontFamily = Numbers, fontWeight = FontWeight.Black)
            }
        }
    }
}

/** A face for the people who talk to you: coach, agent, captain and rival. Matched on the event's English speaker key. */
private fun speakerPortrait(speakerKey: String): Int? {
    val k = speakerKey.lowercase(java.util.Locale.ROOT)
    return when {
        "coach" in k || "manager" in k -> online.vibeskill.pitchbound.R.drawable.portrait_coach
        "agent" in k -> online.vibeskill.pitchbound.R.drawable.portrait_agent
        "captain" in k -> online.vibeskill.pitchbound.R.drawable.portrait_captain
        "rival" in k || "defender" in k -> online.vibeskill.pitchbound.R.drawable.portrait_rival
        else -> null
    }
}
