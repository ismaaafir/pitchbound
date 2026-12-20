package online.vibeskill.pitchbound.ui.screens

import online.vibeskill.pitchbound.core.i18n.Tr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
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
                        SectionLabel(Tr.t("Coins"))
                        CountingNumber(p.coins, MaterialTheme.typography.displaySmall, Pb.Amber)
                    }
                    BigStat("${rules.overall(p)}", Tr.t("Overall"))
                }
                if (!canShop) Text(Tr.t("Finish this match or decision to shop."), color = Pb.ChalkDim, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item { SectionLabel(Tr.t("Attributes · +1 each")) }
        items(Attr.entries.sortedByDescending { w[it] ?: 0.0 }) { a ->
            val cost = rules.attrCost(p[a])
            val maxed = p[a] >= engine.data.tuning.attrMax
            val newOvr = rules.overallIf(p, a, 1)
            val delta = newOvr - rules.overall(p)
            ChoiceRow(
                title = "${a.label} ${p[a]} → ${p[a] + 1}",
                highlight = (w[a] ?: 0.0) >= 0.15 && canShop && !maxed && p.coins >= cost,
                detail = if (maxed) Tr.t("Maxed") else (when {
                    delta > 0 -> Tr.f("Overall → {0}", newOvr)
                    (w[a] ?: 0.0) >= 0.15 -> Tr.f("Key skill for a {0}: better odds and ratings", p.position.label.lowercase())
                    else -> Tr.f("Minor skill for a {0}", p.position.label.lowercase())
                }) + if (p.coins < cost) Tr.f(" · need {0} more", cost - p.coins) else "",
                badge = if (maxed) Tr.t("MAX") else "$cost",
                enabled = canShop && !maxed && p.coins >= cost,
                tag = "buy_${a.name}",
            ) { act(Action.BuyAttr(a)) }
        }
        item { SectionLabel(Tr.t("Boots · they add to your skills in match moments"), Modifier.padding(top = 6.dp)) }
        items(online.vibeskill.pitchbound.core.engine.Career.BOOTS) { b ->
            val owned = b.id in s.boots
            val on = s.bootsOn == b.id
            ChoiceRow(
                title = b.name + if (on) "  ✓" else "",
                detail = if (b.attr == null) (if (b.bonus == 0) Tr.t("Classic studs") else Tr.f("+{0} to every skill", b.bonus)) else Tr.f("+{0} {1}", b.bonus, b.attr!!.label),
                badge = if (on) Tr.t("ON") else if (owned) Tr.t("WEAR") else "${b.price}",
                enabled = canShop && (owned && !on || !owned && p.coins >= b.price),
                tag = "boots_${b.id}",
                leading = { Box(Modifier.size(28.dp).background(androidx.compose.ui.graphics.Color(b.color), CardShape)) },
            ) { act(if (owned) Action.WearBoots(b.id) else Action.BuyBoots(b.id)) }
        }
        item { SectionLabel(Tr.t("Sponsors"), Modifier.padding(top = 6.dp)) }
        items(online.vibeskill.pitchbound.core.engine.Career.SPONSORS) { d ->
            val mine = s.sponsor == d.id
            val open = engine.availableSponsors(s).any { it.id == d.id }
            ChoiceRow(
                title = d.name + if (mine) "  ✓" else "",
                detail = Tr.f("{0} a week · {1} per goal · needs reputation {2}", d.weekly, d.perGoal, d.minRep),
                badge = if (mine) Tr.t("SIGNED") else if (open) Tr.t("SIGN") else "🔒",
                enabled = open, tag = "sponsor_${d.id}",
            ) { act(Action.SignSponsor(d.id)) }
        }
        item { SectionLabel(Tr.t("Life off the pitch · homes, cars, businesses"), Modifier.padding(top = 6.dp)) }
        item(key = "life_gallery") {
            Box(Modifier.testTag("life_gallery")) {
                LifeGallery(online.vibeskill.pitchbound.core.engine.Extras.LIFE, s.owned, p.coins, canShop, hero = sceneColorsFor(engine, s, s.player.clubId)) { id -> act(Action.BuyLife(id)) }
            }
        }
        item { SectionLabel(Tr.t("Staff · one-time hire"), Modifier.padding(top = 6.dp)) }
        items(Facility.entries) { f ->
            val owned = f in p.facilities
            val cost = rules.facilityCost(f)
            ChoiceRow(
                title = f.label + if (owned) "  ✓" else "",
                detail = f.blurb,
                badge = if (owned) Tr.t("HIRED") else "$cost",
                enabled = canShop && !owned && p.coins >= cost,
            ) { act(Action.BuyFacility(f)) }
        }
    }
}

@Composable
fun CareerScreen(
    engine: CareerEngine, s: GameState, cp: PaddingValues, onPrivacy: (() -> Unit)?, listState: LazyListState,
    removeAds: Pair<String, () -> Unit>? = null, adsRemoved: Boolean = false,
    slots: SlotsUi? = null,
) {
    val p = s.player
    val rules = engine.rules
    val w = engine.data.tuning.overallWeights.getValue(p.position)
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = pad(cp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PlayerCard(engine, s) }
        // the cabinet on show near the top: the shelves are what a career is for
        item {
            PbCard {
                SectionLabel(Tr.t("Relationships"), Modifier.testTag("relations"))
                for ((label, v) in listOf(Tr.t("Coach trust") to s.coachTrust, Tr.t("Squad bond") to s.squadBond, Tr.t("Fans") to s.fans)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.width(130.dp), color = Pb.Chalk)
                        LinearProgressIndicator(progress = { v / 100f }, modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = when { v >= 65 -> Pb.Win; v < 35 -> Pb.Loss; else -> Pb.Amber }, trackColor = Pb.Night, gapSize = 0.dp, drawStopIndicator = {})
                        Text("$v", Modifier.width(36.dp), fontFamily = Numbers, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                }
                Text(Tr.t("Trust gets you picked. Bond makes your passes land. Fans lift you at home."), color = Pb.ChalkDim, style = MaterialTheme.typography.bodyMedium)
            }
        }
        // the squad: named teammates and the one you compete with for a shirt
        item {
            var open by remember { mutableStateOf(false) }
            val squad = remember(s.season.number, s.player.clubId, s.week) { online.vibeskill.pitchbound.core.engine.Career.squad(engine, s) }
            val rival = squad.filter { !it.you && it.pos == p.position.short }.maxByOrNull { it.overall }
            val me = squad.first { it.you }
            PbCard(Modifier.testTag("squad")) {
                SectionLabel(Tr.f("{0} squad", rules.clubName(p.clubId)))
                if (rival != null) Text(Tr.f("Rival for your shirt: {0}, {1}, overall {2} (you {3})", rival.name, rival.age, rival.overall, me.overall),
                    style = MaterialTheme.typography.titleMedium, color = if (me.overall >= rival.overall) Pb.Win else Pb.Chalk)
                if (open) squad.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(m.pos, Modifier.width(44.dp), color = Pb.ChalkDim, fontFamily = Numbers)
                        Text(m.name, Modifier.weight(1f), color = if (m.you) Pb.Amber else Pb.Chalk, fontWeight = if (m.you) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${m.age}", Modifier.width(36.dp), color = Pb.ChalkDim, fontFamily = Numbers)
                        Text("${m.overall}", Modifier.width(36.dp), color = if (m.you) Pb.Amber else Pb.Chalk, fontFamily = Numbers, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                }
                Text(if (open) Tr.t("Hide squad") else Tr.t("Show the whole squad"), color = Pb.Amber, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().clickable { open = !open }.padding(top = 6.dp).testTag("squad_toggle"))
            }
        }
        // what the next level of clubs wants, so a move up is something to chase, not luck
        item {
            val lvl = engine.playerLevel(s)
            val rep = s.player.reputation
            PbCard {
                SectionLabel(Tr.t("What bigger clubs want"))
                if (lvl > 1) {
                    val need = engine.data.tuning.minRepFor(lvl - 1)
                    Text(Tr.f("Reputation {0} for offers from a level up. You have {1}.", need, rep), style = MaterialTheme.typography.titleMedium, color = if (rep >= need) Pb.Win else Pb.Chalk)
                    LinearProgressIndicator(progress = { (rep / need.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Pb.Amber, trackColor = Pb.Night, gapSize = 0.dp, drawStopIndicator = {})
                } else Text(Tr.t("You play at the top level. The best clubs abroad call when your reputation is high."), style = MaterialTheme.typography.titleMedium)
                Text(Tr.t("Reputation grows with goals, ratings above 7, awards and titles. Scouts watch every match."), color = Pb.ChalkDim, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (s.trophies.any { it.onShelf }) item { Box(Modifier.testTag("trophy_shelves").padding(top = 14.dp)) { online.vibeskill.pitchbound.ui.TrophyShelves(s.trophies.filter { it.onShelf }) } }
        item { online.vibeskill.pitchbound.ui.ShareCardButton(engine, s) }
        item { ObjectivesCard(engine, s) }
        item {
            PbCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BigStat("${s.peakOverall}", Tr.t("Peak")); BigStat("${p.reputation}", Tr.t("Reputation"), Pb.Amber); BigStat("${p.interest}", Tr.t("Club interest"))
                }
                Spacer(Modifier.height(10.dp))
                Attr.entries.sortedByDescending { w[it] ?: 0.0 }.forEach { a ->
                    StatBar(a.label, p[a], p.trainingProgress[a.ordinal].toFloat(), emphasis = (w[a] ?: 0.0) >= 0.15)
                }
                if (p.facilities.isNotEmpty()) Text(Tr.t("Staff: ") + p.facilities.joinToString { it.label }, color = Pb.ChalkDim, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item {
            val st = s.season.stats
            PbCard {
                SectionLabel(Tr.t("Contract"), color = Pb.Amber)
                Spacer(Modifier.height(6.dp))
                val status = if (s.captain) Tr.t("Captain") else rules.role(s).label
                Text(if (s.contractYears == 1) Tr.f("{0} · {1} a week · last season", status, p.wage) else Tr.f("{0} · {1} a week · {2} seasons left", status, p.wage, s.contractYears), style = MaterialTheme.typography.titleMedium)
                if (s.goalBonus > 0) Text(Tr.f("Goal bonus: {0} coins", s.goalBonus), color = Pb.ChalkDim)
                s.loanFrom?.let { Text(Tr.f("On loan from {0}", rules.clubName(it)), color = Pb.Amber) }
                Text(Tr.f("Market value: {0}", online.vibeskill.pitchbound.core.engine.Career.money(engine.marketValue(s))), color = Pb.Amber, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BigStat("${st.wins}", Tr.t("Won"), Pb.Win); BigStat("${st.draws}", Tr.t("Drawn")); BigStat("${st.losses}", Tr.t("Lost"), Pb.Loss)
                    BigStat("${s.natCaps}", Tr.t("Caps"), Pb.Amber)
                }
            }
        }
        item { SectionLabel(Tr.t("Trophy cabinet")) }
        if (s.trophies.isEmpty()) item { Text(Tr.t("Win a league, a cup or an award and it goes here."), color = Pb.ChalkDim) }
        else item {
            PbCard(Modifier.testTag("trophy_list")) {
                // titles one by one (newest first); awards grouped, so a long career's monthly awards stay readable
                s.trophies.filter { it.isTitle }.reversed().forEach { tr ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                        online.vibeskill.pitchbound.ui.MiniTrophy(tr.kind); Spacer(Modifier.width(8.dp))
                        Text("${tr.name} · ${tr.year}", color = Pb.Amber, fontWeight = FontWeight.Bold)
                    }
                }
                s.trophies.filter { !it.isTitle }.groupBy { it.name }.entries
                    .sortedWith(compareByDescending<Map.Entry<String, List<Trophy>>> { it.value.size }.thenByDescending { e -> e.value.maxOf { it.year } })
                    .forEach { (name, list) ->
                        val y0 = list.minOf { it.year }; val y1 = list.maxOf { it.year }
                        val years = if (list.size == 1) "$y0" else "×${list.size} · " + (if (y0 == y1) "$y0" else "$y0–$y1")
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            online.vibeskill.pitchbound.ui.MiniTrophy("award"); Spacer(Modifier.width(8.dp))
                            Text("$name · $years", color = Pb.Chalk)
                        }
                    }
            }
        }
        item { SectionLabel(Tr.f("Achievements · {0} of {1}", s.achievements.size, online.vibeskill.pitchbound.core.engine.Extras.ACHIEVEMENTS.size)) }
        item { AchievementsGrid(s) }
        item { SectionLabel(Tr.t("All-time greats")) }
        item { LegendsTable(s) }
        item { SectionLabel(Tr.t("Records")) }
        item {
            PbCard {
                online.vibeskill.pitchbound.core.engine.Career.records(s).forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) { Text(k, Modifier.weight(1f), color = Pb.ChalkDim); Text(v, fontFamily = Numbers) }
                }
            }
        }
        item { SectionLabel(Tr.t("Career history")) }
        if (s.history.isEmpty()) item { Text(Tr.t("Your first season is under way."), color = Pb.ChalkDim) }
        items(s.history.reversed()) { r ->
            PbCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClubCrest(engine, r.clubId, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${r.year} · ${r.clubName}", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(Tr.f("{0} in {1}", ordinal(r.leaguePos), rules.leagueNameAtLevel(r.clubId, r.tier)) + " · ${r.role.label}", color = Pb.ChalkDim)
                        Text(Tr.f("{0} apps  {1} g  {2} a  {3}", r.apps, r.goals, r.assists, "%.2f".format(r.avgRating)), fontFamily = Numbers, color = Pb.Chalk)
                    }
                }
                r.honours.forEach { Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) { online.vibeskill.pitchbound.ui.MiniTrophy("cup"); Spacer(Modifier.width(8.dp)); Text(it, color = Pb.Amber) } }
            }
        }
        if (s.hall.isNotEmpty()) {
            item { SectionLabel(Tr.t("Hall of fame"), Modifier.padding(top = 6.dp)) }
            items(s.hall.reversed()) { c ->
                PbCard {
                    Text("${c.name} · ${c.position.label}", style = MaterialTheme.typography.titleMedium)
                    Text(Tr.f("{0} seasons · {1} apps · {2} goals · peak {3} · best {4}", c.seasons, c.apps, c.goals, c.peakOverall, rules.levelName(c.bestTier)), color = Pb.ChalkDim)
                    if (c.honours.isNotEmpty()) Text("${c.honours.size} honours", color = Pb.Amber)
                }
            }
        }
        if (slots != null) item {
            // three careers side by side: try a winger in Brazil and a defender in Japan without losing either
            PbCard {
                SectionLabel(Tr.t("Career slots"))
                slots.infos.forEachIndexed { k, info ->
                    val cur = k == slots.current
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(10.dp)).background(if (cur) Pb.Amber.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable(enabled = !cur) { slots.open(k) }.padding(horizontal = 10.dp, vertical = 6.dp).testTag("slot_$k"), verticalAlignment = Alignment.CenterVertically) {
                        Text("${k + 1}", fontFamily = Numbers, color = Pb.Amber, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(28.dp))
                        Column(Modifier.weight(1f)) {
                            if (info == null) Text(Tr.t("Empty: start a new career"), color = Pb.ChalkDim)
                            else {
                                Text(info.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(Tr.f("Age {0} · season {1} · {2} · OVR {3}", info.age, info.season, engine.rules.clubName(info.clubId), info.overall), color = Pb.ChalkDim, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Text(if (cur) Tr.t("Playing") else Tr.t("Open"), color = if (cur) Pb.Amber else Pb.Chalk, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (removeAds != null) item {
            OutlinedButton(onClick = removeAds.second, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("remove_ads")) {
                Text(Tr.f("Remove interstitial ads · {0}", removeAds.first))
            }
        }
        if (adsRemoved) item { Text(Tr.t("Interstitial ads removed. Thank you!"), color = Pb.ChalkDim, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        if (onPrivacy != null) item { TextButton(onClick = onPrivacy, modifier = Modifier.fillMaxWidth()) { Text(Tr.t("Privacy & ad choices")) } }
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
            Text(engine.rules.leagueName(engine.playerCountry(s), showTier), style = MaterialTheme.typography.headlineSmall)
            Text(when (showTier) {
                1 -> Tr.f("Season {0} · top club wins the title, bottom club goes down", s.season.year)
                3 -> Tr.f("Season {0} · top club goes up", s.season.year)
                else -> Tr.f("Season {0} · top club goes up, bottom club goes down", s.season.year)
            }, color = Pb.ChalkDim)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text("#", Modifier.width(28.dp), color = Pb.ChalkDim)
                Text(Tr.t("Club"), Modifier.weight(1f), color = Pb.ChalkDim)
                listOf("P" to 22, "W" to 20, "D" to 20, "L" to 20, "GD" to 32, Tr.t("Pts") to 30).forEach { (h, wd) -> Text(h, Modifier.width(wd.dp), color = Pb.ChalkDim, fontFamily = Numbers, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Visible, fontSize = 12.sp) }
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
                Text(engine.rules.clubName(r.clubId), Modifier.weight(1f), fontWeight = if (me) FontWeight.Bold else FontWeight.Normal, color = if (me) Pb.Amber else Pb.Chalk, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                Text("${r.played}", Modifier.width(22.dp), fontFamily = Numbers, fontSize = 13.sp)
                Text("${r.won}", Modifier.width(20.dp), fontFamily = Numbers, color = Pb.ChalkDim, fontSize = 13.sp)
                Text("${r.drawn}", Modifier.width(20.dp), fontFamily = Numbers, color = Pb.ChalkDim, fontSize = 13.sp)
                Text("${r.lost}", Modifier.width(20.dp), fontFamily = Numbers, color = Pb.ChalkDim, fontSize = 13.sp)
                Text(signed(r.gd), Modifier.width(32.dp), fontFamily = Numbers, fontSize = 13.sp)
                Text("${r.points}", Modifier.width(30.dp), fontFamily = Numbers, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        item { SectionLabel(Tr.t("Top scorers"), Modifier.padding(top = 10.dp)) }
        itemsIndexed(online.vibeskill.pitchbound.core.engine.Career.topScorers(engine, s, showTier)) { i, r ->
            Row(Modifier.fillMaxWidth().background(if (r.player) Pb.TurfHigh else Pb.Turf, CardShape).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", Modifier.width(28.dp), fontFamily = Numbers)
                Column(Modifier.weight(1f)) {
                    Text(r.name, fontWeight = if (r.player) FontWeight.Bold else FontWeight.Normal, color = if (r.player) Pb.Amber else Pb.Chalk)
                    Text(engine.rules.clubName(r.clubId), style = MaterialTheme.typography.labelMedium, color = Pb.ChalkDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${r.goals}", fontFamily = Numbers, fontWeight = FontWeight.Bold)
            }
        }
        for (cup in s.cups) {
            item { SectionLabel(cup.name + (cup.winner?.let { " · " + Tr.f("won by {0}", engine.comps.teamName(it)) } ?: ""), Modifier.padding(top = 10.dp), color = Pb.Amber) }
            if (cup.groups.isNotEmpty()) itemsIndexed(cup.groups) { gi, g ->
                PbCard {
                    Text(Tr.f("Group {0}", ('A' + gi).toString()), style = MaterialTheme.typography.titleSmall)
                    engine.comps.groupTable(cup, g).forEach { (team, pts, _) ->
                        Row(Modifier.fillMaxWidth()) { Text(engine.comps.teamName(team), Modifier.weight(1f), color = if (team == "nat:" + s.nation) Pb.Amber else Pb.Chalk); Text("$pts", fontFamily = Numbers) }
                    }
                }
            }
            val firstKo = cup.groupStageRounds()
            items(cup.rounds.indices.filter { it >= firstKo }.reversed()) { r ->
                PbCard {
                    Text(engine.comps.roundName(cup, r), style = MaterialTheme.typography.titleSmall, color = Pb.ChalkDim)
                    cup.rounds[r].forEach { t ->
                        val mine = t.involves(s.player.clubId) || t.involves("nat:" + s.nation)
                        val score = if (t.played) "${t.hg}–${t.ag}" + (if (t.pens) " " + Tr.t("(pens)") else "") else "vs"
                        Text("${engine.comps.teamName(t.home)}  $score  ${engine.comps.teamName(t.away)}", color = if (mine) Pb.Amber else Pb.Chalk,
                            fontWeight = if (t.winner != null && mine) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(vertical = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** The in-game phone: every message from the agent, coach, sponsors, family, fans and the gala. */
@Composable
fun PhoneScreen(engine: CareerEngine, s: GameState, cp: PaddingValues, listState: LazyListState) {
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = pad(cp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text(Tr.t("Phone"), style = MaterialTheme.typography.headlineSmall) }
        if (s.inbox.isEmpty()) item { Text(Tr.t("No messages yet. Your agent, coach and fans will write here."), color = Pb.ChalkDim) }
        items(s.inbox.reversed()) { m ->
            PbCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💬", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.from, style = MaterialTheme.typography.titleMedium, color = Pb.Amber)
                        Text(Tr.f("Season {0} · week {1}", m.season, m.week + 1), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(m.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}


/** The coach's three targets for the season, with progress bars. */
@Composable
fun ObjectivesCard(engine: CareerEngine, s: GameState) {
    online.vibeskill.pitchbound.core.engine.Extras.ensureObjectives(engine, s)
    PbCard {
        SectionLabel(Tr.t("Season objectives"), color = Pb.Amber)
        for (o in s.objectives) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text((if (o.done) "✓ " else "") + o.label, Modifier.weight(1f), color = if (o.done) Pb.Win else Pb.Chalk, fontWeight = FontWeight.Bold)
                Text(online.vibeskill.pitchbound.core.engine.Extras.progressText(s, o), color = Pb.ChalkDim, fontFamily = online.vibeskill.pitchbound.ui.theme.Numbers)
            }
            Spacer(Modifier.height(4.dp))
            androidx.compose.material3.LinearProgressIndicator(
                progress = { online.vibeskill.pitchbound.core.engine.Extras.progressFraction(s, o) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CardShape), color = if (o.done) Pb.Win else Pb.Amber, trackColor = Pb.Night,
                gapSize = 0.dp, drawStopIndicator = {},
            )
            Text(Tr.f("Reward {0} coins", o.reward), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
        }
    }
}

@Composable
private fun AchievementsGrid(s: GameState) {
    val all = online.vibeskill.pitchbound.core.engine.Extras.ACHIEVEMENTS
    PbCard {
        for (row in all.chunked(2)) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (a in row) {
                val got = a.id in s.achievements
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (got) online.vibeskill.pitchbound.ui.MiniTrophy("award") else Text("○", fontSize = 18.sp, color = Pb.ChalkDim.copy(alpha = 0.5f))
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(a.name, color = if (got) Pb.Chalk else Pb.ChalkDim, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        Text(a.desc, color = Pb.ChalkDim, fontSize = 11.sp, maxLines = 2, lineHeight = 13.sp)
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun LegendsTable(s: GameState) {
    val ex = online.vibeskill.pitchbound.core.engine.Extras
    val me = ex.myScore(s)
    val rows = (ex.LEGENDS.map { Triple(it.name, it.score, false) } + Triple(s.player.name, me, true)).sortedByDescending { it.second }
    val myIdx = rows.indexOfFirst { it.third }
    val show = rows.indices.filter { it < 5 || kotlin.math.abs(it - myIdx) <= 1 }
    PbCard {
        var last = -1
        for (i in show) {
            if (last >= 0 && i > last + 1) Text("…", color = Pb.ChalkDim)
            val (name, score, mine) = rows[i]
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", Modifier.width(28.dp), color = if (mine) Pb.Amber else Pb.ChalkDim, fontFamily = online.vibeskill.pitchbound.ui.theme.Numbers)
                Text(name, Modifier.weight(1f), color = if (mine) Pb.Amber else Pb.Chalk, fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal)
                Text("$score", color = if (mine) Pb.Amber else Pb.ChalkDim, fontFamily = online.vibeskill.pitchbound.ui.theme.Numbers)
            }
            last = i
        }
        Text(Tr.t("Score: goals + matches ÷ 4 + titles × 12 + Golden Pitch × 40"), style = MaterialTheme.typography.labelSmall, color = Pb.ChalkDim)
    }
}

/** The career slots shown on the Career tab. */
class SlotsUi(val current: Int, val infos: List<online.vibeskill.pitchbound.data.SaveRepository.SlotInfo?>, val open: (Int) -> Unit)
