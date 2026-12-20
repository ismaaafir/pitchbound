package online.vibeskill.pitchbound.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.GameState
import online.vibeskill.pitchbound.core.scene.ShotInput
import online.vibeskill.pitchbound.core.scene.ShotModel
import online.vibeskill.pitchbound.ui.PbCard
import online.vibeskill.pitchbound.ui.SectionLabel
import online.vibeskill.pitchbound.ui.pct
import online.vibeskill.pitchbound.ui.scene.MomentAim
import online.vibeskill.pitchbound.ui.scene.MomentFilm
import online.vibeskill.pitchbound.ui.scene.Shot
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb
import java.util.Calendar

/** One seeded moment per calendar day: the same situation for everyone on that day, a streak for coming back. */
object Daily {
    private val SHOOTING = listOf("free_kick", "penalty", "edge_of_box", "one_on_one", "long_shot", "volley", "corner_header")
    // java.time needs API 26; the game runs from API 24, so plain Calendar maths on the local date
    private fun key(c: Calendar) = "%04d%02d%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    fun today(): String = key(Calendar.getInstance())
    private fun yesterday(): String = key(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) })
    private fun epochDay(day: String): Long {
        val c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { clear(); set(day.substring(0, 4).toInt(), day.substring(4, 6).toInt() - 1, day.substring(6, 8).toInt()) }
        return c.timeInMillis / 86_400_000L
    }
    fun scenarioFor(day: String) = SHOOTING[(day.hashCode() and 0x7fffffff) % SHOOTING.size]
    /** Days since the game's first daily shot: "Daily shot #N". */
    fun number(day: String) = (epochDay(day) - epochDay("20261201")).toInt()

    private fun prefs(c: Context) = c.getSharedPreferences("daily", Context.MODE_PRIVATE)
    fun playedToday(c: Context) = prefs(c).getString("last", "") == today()
    fun lastResult(c: Context) = prefs(c).getBoolean("scored", false)
    fun streak(c: Context): Int {
        val p = prefs(c); val last = p.getString("last", "") ?: ""
        if (last.isEmpty()) return 0
        return if (last == today() || last == yesterday()) p.getInt("streak", 0) else 0
    }
    fun record(c: Context, scored: Boolean): Int {
        val s = streak(c) + if (playedToday(c)) 0 else 1
        prefs(c).edit().putString("last", today()).putInt("streak", s).putBoolean("scored", scored).apply()
        return s
    }
}

/** The card on the week screen. */
@Composable
fun DailyCard(engine: CareerEngine, s: GameState, onPlay: () -> Unit) {
    val ctx = LocalContext.current
    val day = Daily.today()
    val sc = engine.data.keyMoments.byId[Daily.scenarioFor(day)] ?: return
    val done = Daily.playedToday(ctx)
    val streak = Daily.streak(ctx)
    PbCard(highlight = !done) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(Tr.f("Daily shot #{0}", Daily.number(day)), color = Pb.Amber)
                Text(if (done) (if (Daily.lastResult(ctx)) Tr.t("Scored today. Back tomorrow for a new one.") else Tr.t("Missed today. Back tomorrow for a new one."))
                    else sc.options.first().label + " · " + pct(engine.dailyOdds(s, sc)), color = Pb.Chalk, fontWeight = FontWeight.Bold)
                Text(if (streak == 0) Tr.t("Shoot today to start a streak") else Tr.f("Streak: {0} days", streak), color = Pb.ChalkDim, fontSize = 13.sp)
                // 7-day ladder: the reward grows each day you come back (x1 … x7)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                    for (d in 1..7) {
                        val lit = d <= streak.coerceAtMost(7)
                        Box(Modifier.size(width = 26.dp, height = 18.dp).clip(RoundedCornerShape(5.dp)).background(if (lit) Pb.Amber else Pb.Night), contentAlignment = Alignment.Center) {
                            Text("×$d", fontSize = 9.sp, color = if (lit) Color(0xFF10200F) else Pb.ChalkDim, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (!done) Text(Tr.t("SHOOT"), color = Color(0xFF10200F), fontWeight = FontWeight.Black,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Pb.Amber).clickable(onClick = onPlay).padding(horizontal = 16.dp, vertical = 12.dp).testTag("daily_play"))
        }
    }
}

/** The daily shot itself, full screen: aim, film, result and a shareable line. */
@Composable
fun DailyShotScreen(engine: CareerEngine, s: GameState, claim: (String, Boolean, Int) -> Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val day = remember { Daily.today() }
    val sc = engine.data.keyMoments.byId.getValue(Daily.scenarioFor(day))
    val o = sc.options.first()
    val key = "daily:$day"
    val lean = ShotModel.keeperLean(key)
    val base = engine.dailyOdds(s, sc)
    val colors = sceneColorsFor(engine, s, s.clubStrength.keys.first { it != s.player.clubId })
    var shot by remember { mutableStateOf<Shot?>(null) }
    var result by remember { mutableStateOf<Triple<Boolean, Double, Long>?>(null) }
    var filmDone by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Pb.Night)) {
        val sh = shot
        if (sh == null) {
            MomentAim(sc.id, sc.kind, 0, o.assist, base,
                oddsFor = { inp -> engine.aimedOdds(base, ShotModel.quality(sc.kind, o.assist, false, inp, lean)) },
                colors = colors, seed = key.hashCode().toLong(), lean = lean, fullScreen = true) { inp ->
                val odds = engine.aimedOdds(base, ShotModel.quality(sc.kind, o.assist, false, inp, lean))
                // the result of the day is fixed by the day and how well you aimed
                val scored = java.util.Random((key + s.careerId).hashCode().toLong()).nextDouble() < odds
                val streak = Daily.record(ctx, scored)
                val coins = claim(day, scored, streak)
                result = Triple(scored, odds, coins)
                shot = Shot(key, sc.id, sc.kind, 0, o.assist, false, scored, inp)
            }
        } else if (!filmDone) {
            MomentFilm(sh, colors, onDone = { filmDone = true }, fullScreen = true, shareable = true)
        }
        // header
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
            .statusBarsPadding().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Tr.f("Daily shot #{0}", Daily.number(day)), color = Pb.Amber, fontWeight = FontWeight.Black, fontSize = 18.sp)
            Text(sc.text, color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 2)
        }
        val r = result
        if (r != null && filmDone) {
            Column(Modifier.align(Alignment.Center).padding(24.dp).clip(RoundedCornerShape(24.dp)).background(Pb.Turf).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (r.first) Tr.t("GOAL!") else Tr.t("MISSED"), color = if (r.first) Pb.Amber else Pb.Loss, fontWeight = FontWeight.Black, fontSize = 40.sp)
                Text(Tr.f("Your chance: {0}", pct(r.second)), color = Pb.Chalk)
                Text(Tr.f("Streak: {0} days", Daily.streak(ctx)), color = Pb.ChalkDim)
                if (r.third > 0) Text("+${r.third} " + Tr.t("coins"), color = Pb.Amber, fontFamily = Numbers, fontWeight = FontWeight.Black, fontSize = 24.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(Tr.t("Share"), color = Color(0xFF10200F), fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Pb.Amber).clickable {
                            val text = Tr.f("Pitchbound daily shot #{0}: {1} ({2}). Streak {3}.", Daily.number(day), if (r.first) "⚽ " + Tr.t("GOAL!") else "❌ " + Tr.t("MISSED"), pct(r.second), Daily.streak(ctx))
                            runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), Tr.t("Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }.padding(horizontal = 18.dp, vertical = 12.dp).testTag("daily_share"))
                    Text(Tr.t("Done"), color = Color.White, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.4f)).clickable(onClick = onClose)
                            .padding(horizontal = 18.dp, vertical = 12.dp).testTag("daily_done"))
                }
            }
        }
        if (shot == null) Text("✕", color = Color.White, fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(10.dp)
            .clip(RoundedCornerShape(20.dp)).clickable(onClick = onClose).padding(10.dp).testTag("daily_close"))
    }
}
