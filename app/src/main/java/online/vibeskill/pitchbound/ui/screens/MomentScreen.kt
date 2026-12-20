package online.vibeskill.pitchbound.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.core.scene.ShotModel
import online.vibeskill.pitchbound.ui.GameViewModel
import online.vibeskill.pitchbound.ui.oddsColor
import online.vibeskill.pitchbound.ui.pct
import online.vibeskill.pitchbound.ui.scene.MomentAim
import online.vibeskill.pitchbound.ui.scene.MomentFilm
import online.vibeskill.pitchbound.ui.scene.MomentStill
import online.vibeskill.pitchbound.ui.scene.TackleTiming
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb

/** True while the match is on a moment or its film: the whole screen belongs to the pitch. */
fun momentFullScreen(s: GameState, cb: WeekCallbacks): Boolean {
    if (s.phase == Phase.KEY_MOMENT) return true
    val shot = cb.replay ?: return false
    return s.phase == Phase.POST_MATCH && shot.key.startsWith(GameViewModel.matchKey(s) + ":")
}

/**
 * A key moment, edge to edge: the pitch fills the phone, the score and minute sit on top, the situation in two
 * lines under them (fading once you act), the choices along the bottom. Picking an attacking option turns the
 * same picture into the aiming view; the film of the moment plays on the same picture too.
 */
@Composable
fun MomentScreen(engine: CareerEngine, s: GameState, cb: WeekCallbacks) {
    val r = s.lastReport ?: return
    val colors = sceneColorsFor(engine, s, r.opponentId)
    val shot = cb.replay?.takeIf { it.key.startsWith(GameViewModel.matchKey(s) + ":") }
    DisposableEffect(Unit) { online.vibeskill.pitchbound.audio.Sfx.ambience(); onDispose { online.vibeskill.pitchbound.audio.Sfx.stopAmbience() } }
    // the moment owns the whole screen: the status bar (clock, icons) hides until the match screen is left
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val ctl = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        ctl?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctl?.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        onDispose { ctl?.show(androidx.core.view.WindowInsetsCompat.Type.statusBars()) }
    }
    Box(Modifier.fillMaxSize().background(Pb.Night)) {
        if (shot != null) {
            val idx = shot.key.substringAfterLast(':').toIntOrNull() ?: 0
            val minute = r.moments.getOrNull(idx)?.minute ?: 0
            MomentFilm(shot, colors, onDone = cb.replayShown, fullScreen = true)
            TopBand(engine, s, r, minute, after = true)
            return@Box
        }
        val km = r.keyMoment ?: return@Box
        val sc = engine.data.keyMoments.byId.getValue(km.scenarioId)
        val key = GameViewModel.matchKey(s) + ":" + r.moments.size
        val seed = key.hashCode().toLong()
        val lean = if (sc.defensive) 0.0 else ShotModel.keeperLean(key)
        var picked by remember(km.scenarioId, km.minute) { mutableStateOf<Int?>(null) }
        // the match runs on between moments: a clock that ticks up to this minute, with the goals that fell meanwhile
        val fromMinute = r.moments.lastOrNull()?.minute ?: 0
        var clockDone by remember(km.minute) { mutableStateOf(km.minute > 120 || km.minute - fromMinute < 4) }
        if (!clockDone) {
            MatchClock(engine, s, r, fromMinute, km.minute) { clockDone = true }
            return@Box
        }
        val i = picked
        // while choosing, the picture fills the space above the option sheet, so the player is seen whole with the ball
        if (i == null) {
            Box(Modifier.fillMaxSize().background(Color(0xFF256B33)))
            MomentStill(sc.id, sc.kind, sc.defensive, colors, seed, fullScreen = true, lean = lean, zoom = 0.94, heightFraction = 0.6f)
        }
        else {
            val o = km.options[i]
            if (sc.defensive) TackleTiming(sc.id, sc.kind, i, colors, seed) { inp -> cb.takeKeyMoment(i, inp) }
            else MomentAim(sc.id, sc.kind, i, o.assist, o.odds,
                oddsFor = { inp -> engine.aimedOdds(o.odds, ShotModel.quality(sc.kind, o.assist, false, inp, lean)) },
                colors = colors, seed = seed, lean = lean, fullScreen = true) { inp -> cb.takeKeyMoment(i, inp) }
        }
        TopBand(engine, s, r, km.minute, after = false, defensive = sc.defensive, pass = if (i != null) km.options[i].assist else sc.kind == "pass")
        // choices along the bottom
        // choices on a solid sheet along the bottom: nothing is drawn over the player or the goal
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .then(if (i == null) Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(Pb.Night)
                      else Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))))
                .navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = if (i == null) 14.dp else 28.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (i == null) engine.retakeAvailable(s)?.let { tok ->
                val odds = r.moments.lastOrNull()?.odds
                if (odds != null) RewardButton(Tr.f("WATCH A VIDEO: RETAKE THE MISSED SHOT ({0})", pct(odds)), cb.rewardedReady, "rw_retake") { cb.watchRewarded(tok) }
            }
            if (i == null) {
                // the situation, then the call
                Text(km.text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 20.sp,
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().testTag("moment_text"))
                // why the odds are what they are: tap to see the sum
                var why by remember(km.scenarioId, km.minute) { mutableStateOf(false) }
                Text(if (why) Tr.t("Hide") else Tr.t("Why these odds?"), color = Pb.Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable { why = !why }.padding(vertical = 4.dp).testTag("why_odds"))
                if (why) {
                    val best = km.options.maxBy { it.odds }
                    Text(best.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    engine.explainOdds(s, km, best.id).forEachIndexed { k, (label, pts) -> Row(Modifier.fillMaxWidth()) {
                        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(if (k == 0) "$pts%" else if (pts > 0) "+$pts" else "−${-pts}", color = Color.White, fontSize = 12.sp, fontFamily = Numbers)
                    } }
                    Text(Tr.t("Then your aim adds or takes away up to 40."), color = Pb.Amber, fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    km.options.forEachIndexed { idx, o -> if (o.id != online.vibeskill.pitchbound.core.engine.Signatures.ID)
                        OptionCard(o.label, o.attrs.joinToString(" + ") { "${it.label} ${s.player[it]}" }, o.odds, "km_${o.id}", Modifier.weight(1f).fillMaxHeight(),
                            bonus = if (sc.defensive) null else engine.riskBonus(o.odds).let { (rt, rp) -> if (rp > 0) Tr.f("Goal: +{0} rating, +{1} rep", "%.1f".format(rt), rp) else null }) {
                            picked = idx
                        }
                    }
                }
                // the signature technique: a fourth, full-width card once unlocked; otherwise what unlocks it
                val sigIdx = km.options.indexOfFirst { it.id == online.vibeskill.pitchbound.core.engine.Signatures.ID }
                val sigDef = online.vibeskill.pitchbound.core.engine.Signatures.of(sc.id)
                if (sigIdx >= 0) {
                    val o = km.options[sigIdx]
                    OptionCard("★ " + o.label, Tr.f("Signature · {0}", o.attrs.joinToString(" + ") { "${it.label} ${s.player[it]}" }), o.odds, "km_${o.id}", Modifier.fillMaxWidth(),
                        bonus = if (sc.defensive) null else engine.riskBonus(o.odds).let { (rt, rp) -> if (rp > 0) Tr.f("Goal: +{0} rating, +{1} rep", "%.1f".format(rt), rp) else null }) { picked = sigIdx }
                } else if (sigDef != null) Text(Tr.f("🔒 {0} unlocks at {1} {2} (you {3})", sigDef.label, sigDef.attr.label, sigDef.threshold, s.player[sigDef.attr]),
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("sig_locked"))
            } else {
                val o = km.options[i]
                // small text links: the gesture on the pitch is the main control
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    LinkText("‹ " + (if (sc.defensive) Tr.t("Change call") else Tr.t("Change shot")), "km_back") { picked = null }
                    LinkText(if (sc.defensive) Tr.f("Go in without timing ({0})", pct(o.odds)) else if (o.assist) Tr.f("Play it without timing ({0})", pct(o.odds)) else Tr.f("Shoot without aiming ({0})", pct(o.odds)), "km_shoot") { cb.takeKeyMoment(i, null) }
                }
            }
        }
    }
}

/** Score, minute and moment count over the top of the pitch. */
@Composable
private fun BoxScope.TopBand(engine: CareerEngine, s: GameState, r: MatchReport, minute: Int, after: Boolean, defensive: Boolean = false, pass: Boolean = false) {
    val (f, a) = r.scoreBefore(if (after) minute + 1 else minute)
    val us = engine.comps.teamName(engine.matchContext(s)?.us ?: s.player.clubId); val them = engine.comps.teamName(r.opponentId)
    Column(
        Modifier.align(Alignment.TopCenter).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.9f), Color.Black.copy(alpha = 0.7f), Color.Transparent)))
            .statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (r.home) us else them, color = if (r.home) Pb.Amber else Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text(if (r.home) "$f – $a" else "$a – $f", color = Color.White, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 26.sp,
                modifier = Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 2.dp).testTag("ticker"))
            Text(if (r.home) them else us, color = if (r.home) Color.White else Pb.Amber, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
        val total = r.moments.size + r.queue.size + if (after) 0 else 1
        Text(online.vibeskill.pitchbound.ui.minuteLabel(minute) + "  ·  " + Tr.f("Your moment {0} of {1}", (r.moments.size + if (after) 0 else 1).coerceAtLeast(1), total.coerceAtLeast(1)),
            color = Pb.Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        // what this moment is worth, from the score and the clock
        if (!after) {
            val diff = f - a
            val stakes = when {
                defensive -> if (diff > 0) Tr.t("Stop this to keep the lead") else Tr.t("Stop this one")
                minute > 120 -> Tr.t("Score and you keep the shoot-out alive")
                pass -> if (diff < 0) Tr.t("Set up the equaliser") else Tr.t("Make the chance for a goal")
                diff == 0 && minute >= 75 -> Tr.t("Score now to win it")
                diff == 0 -> Tr.t("Score to take the lead")
                diff == -1 -> Tr.t("Score to level it")
                diff < -1 -> Tr.t("Score to get back in it")
                diff == 1 && minute >= 75 -> Tr.t("Score to make it safe")
                else -> Tr.t("Score to stretch the lead")
            }
            Text(stakes, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 2.dp).testTag("stakes"))
        }
    }
}

@Composable
private fun OptionCard(label: String, uses: String, odds: Double, tag: String, modifier: Modifier, bonus: String? = null, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Pb.Turf.copy(alpha = 0.94f)).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(pct(odds), color = oddsColor(odds), fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 24.sp)
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
        Spacer(Modifier.weight(1f, fill = false))
        Text(uses, color = Pb.ChalkDim, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
        if (bonus != null) Text(bonus, color = Pb.Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
    }
}

@Composable
private fun SmallButton(label: String, tag: String, modifier: Modifier, onClick: () -> Unit) {
    Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 2,
        modifier = modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp).testTag(tag))
}

@Composable
private fun LinkText(label: String, tag: String, onClick: () -> Unit) {
    Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1,
        modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp).testTag(tag))
}

/** Between two moments: the clock runs from the last moment to the next, the score band updates as goals fall. */
@Composable
private fun BoxScope.MatchClock(engine: CareerEngine, s: GameState, r: MatchReport, from: Int, to: Int, onDone: () -> Unit) {
    val m = remember { androidx.compose.animation.core.Animatable(from.toFloat()) }
    LaunchedEffect(to) { m.animateTo(to.toFloat(), androidx.compose.animation.core.tween(1400 + (to - from) * 12, easing = androidx.compose.animation.core.LinearEasing)); kotlinx.coroutines.delay(250); onDone() }
    val now = m.value.toInt()
    MomentStill("one_on_one", "one_on_one", false, sceneColorsFor(engine, s, r.opponentId), (r.opponentId + from).hashCode().toLong(), fullScreen = true, zoom = 0.68)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable { onDone() })
    TopBand(engine, s, r, now, after = false)
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$now'", color = Color.White, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 64.sp)
        val goals = r.ticker.filter { it.minute in (from + 1)..now }
        for (g in goals) Text(Tr.f("{0}' Goal for {1}", g.minute, if (g.forUs) engine.comps.teamName(engine.matchContext(s)?.us ?: s.player.clubId) else engine.comps.teamName(r.opponentId)),
            color = if (g.forUs) Pb.Win else Pb.Loss, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(Tr.t("Tap to skip"), color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
    }
}
