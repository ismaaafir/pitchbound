package online.vibeskill.pitchbound.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import online.vibeskill.pitchbound.core.engine.Action
import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.ui.*
import online.vibeskill.pitchbound.ui.theme.Numbers
import online.vibeskill.pitchbound.ui.theme.Pb

private fun pad(cp: PaddingValues) = PaddingValues(start = 16.dp, end = 16.dp, top = cp.calculateTopPadding() + 12.dp, bottom = cp.calculateBottomPadding() + 24.dp)

@Composable
fun UpgradesScreen(engine: CareerEngine, s: GameState, act: (Action) -> Unit, cp: PaddingValues, listState: LazyListState) {
    val p = s.player
    val rules = engine.rules
    val w = engine.data.tuning.overallWeights.getValue(p.position)
    val canShop = engine.canShop(s)
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = pad(cp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            PbCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Coins")
                        CountingNumber(p.coins, MaterialTheme.typography.displaySmall, Pb.Amber)
                    }
                    BigStat("${rules.overall(p)}", "Overall")
                }
                if (!canShop) Text("Finish this match or decision to shop.", color = Pb.ChalkDim, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item { SectionLabel("Attributes · +1 each") }
        items(Attr.entries.sortedByDescending { w[it] ?: 0.0 }) { a ->
            val cost = rules.attrCost(p[a])
            val maxed = p[a] >= engine.data.tuning.attrMax
            val newOvr = rules.overallIf(p, a, 1)
            val delta = newOvr - rules.overall(p)
            ChoiceRow(
                title = "${a.label} ${p[a]} → ${p[a] + 1}",
                highlight = (w[a] ?: 0.0) >= 0.15 && canShop && !maxed && p.coins >= cost,
                detail = if (maxed) "Maxed" else (when {
                    delta > 0 -> "Overall → $newOvr"
                    (w[a] ?: 0.0) >= 0.15 -> "Key skill for a ${p.position.label.lowercase()}: better odds and ratings"
                    else -> "Minor skill for a ${p.position.label.lowercase()}"
                }) + if (p.coins < cost) " · need ${cost - p.coins} more" else "",
                badge = if (maxed) "MAX" else "$cost",
                enabled = canShop && !maxed && p.coins >= cost,
                tag = "buy_${a.name}",
            ) { act(Action.BuyAttr(a)) }
        }
        item { SectionLabel("Staff · one-time hire", Modifier.padding(top = 6.dp)) }
        items(Facility.entries) { f ->
            val owned = f in p.facilities
            val cost = rules.facilityCost(f)
            ChoiceRow(
                title = f.label + if (owned) "  ✓" else "",
                detail = f.blurb,
                badge = if (owned) "HIRED" else "$cost",
                enabled = canShop && !owned && p.coins >= cost,
            ) { act(Action.BuyFacility(f)) }
        }
    }
}

@Composable
fun CareerScreen(engine: CareerEngine, s: GameState, cp: PaddingValues, onPrivacy: (() -> Unit)?, listState: LazyListState) {
    val p = s.player
    val rules = engine.rules
    val w = engine.data.tuning.overallWeights.getValue(p.position)
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = pad(cp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PlayerCard(engine, s) }
        item {
            PbCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BigStat("${s.peakOverall}", "Peak"); BigStat("${p.reputation}", "Reputation", Pb.Amber); BigStat("${p.interest}", "Club interest")
                }
                Spacer(Modifier.height(10.dp))
                Attr.entries.sortedByDescending { w[it] ?: 0.0 }.forEach { a ->
                    StatBar(a.label, p[a], p.trainingProgress[a.ordinal].toFloat(), emphasis = (w[a] ?: 0.0) >= 0.15)
                }
                if (p.facilities.isNotEmpty()) Text("Staff: " + p.facilities.joinToString { it.label }, color = Pb.ChalkDim, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item { SectionLabel("Career history") }
        if (s.history.isEmpty()) item { Text("Your first season is under way.", color = Pb.ChalkDim) }
        items(s.history.reversed()) { r ->
            PbCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClubCrest(engine, r.clubId, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${r.year} · ${r.clubName}", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${rules.tierName(r.tier)} · ${ordinal(r.leaguePos)} · ${r.role.label}", color = Pb.ChalkDim)
                    }
                    Text("${r.apps} apps  ${r.goals} g  ${r.assists} a  ${"%.2f".format(r.avgRating)}", fontFamily = Numbers, color = Pb.Chalk)
                }
                r.honours.forEach { Text("🏆 $it", color = Pb.Amber, modifier = Modifier.padding(top = 4.dp)) }
            }
        }
        if (s.hall.isNotEmpty()) {
            item { SectionLabel("Hall of fame", Modifier.padding(top = 6.dp)) }
            items(s.hall.reversed()) { c ->
                PbCard {
                    Text("${c.name} · ${c.position.label}", style = MaterialTheme.typography.titleMedium)
                    Text("${c.seasons} seasons · ${c.apps} apps · ${c.goals} goals · peak ${c.peakOverall} · best ${rules.tierName(c.bestTier)}", color = Pb.ChalkDim)
                    if (c.honours.isNotEmpty()) Text("${c.honours.size} honours", color = Pb.Amber)
                }
            }
        }
        if (onPrivacy != null) item { TextButton(onClick = onPrivacy, modifier = Modifier.fillMaxWidth()) { Text("Privacy & ad choices") } }
    }
}

@Composable
fun LeagueScreen(engine: CareerEngine, s: GameState, cp: PaddingValues, listState: LazyListState) {
    val tier = engine.playerTier(s)
    val inDivision = s.player.clubId in s.season.divisions.getValue(tier)
    val showTier = if (inDivision) tier else s.season.divisions.entries.first { s.player.clubId in it.value }.key
    val rows = engine.table(s, showTier)
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = pad(cp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text(engine.rules.tierName(showTier), style = MaterialTheme.typography.headlineSmall)
            Text("Season ${s.season.year} · top club goes up, bottom club goes down", color = Pb.ChalkDim)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text("#", Modifier.width(28.dp), color = Pb.ChalkDim)
                Text("Club", Modifier.weight(1f), color = Pb.ChalkDim)
                listOf("P", "GD", "Pts").forEach { Text(it, Modifier.width(40.dp), color = Pb.ChalkDim, fontFamily = Numbers) }
            }
        }
        itemsIndexed(rows) { i, r ->
            val me = r.clubId == s.player.clubId
            val edge = when {
                i == 0 && showTier > engine.data.tiers.first() -> Pb.Win
                i == rows.lastIndex && showTier < engine.data.bottomTier -> Pb.Loss
                else -> Pb.Line
            }
            Row(
                Modifier.fillMaxWidth().background(if (me) Pb.TurfHigh else Pb.Turf, CardShape).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(4.dp).height(20.dp).background(edge))
                Text("${i + 1}", Modifier.width(28.dp).padding(start = 6.dp), fontFamily = Numbers)
                ClubCrest(engine, r.clubId, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(engine.rules.clubName(r.clubId), Modifier.weight(1f), fontWeight = if (me) FontWeight.Bold else FontWeight.Normal, color = if (me) Pb.Amber else Pb.Chalk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${r.played}", Modifier.width(40.dp), fontFamily = Numbers)
                Text(signed(r.gd), Modifier.width(40.dp), fontFamily = Numbers)
                Text("${r.points}", Modifier.width(40.dp), fontFamily = Numbers, fontWeight = FontWeight.Bold)
            }
        }
    }
}
