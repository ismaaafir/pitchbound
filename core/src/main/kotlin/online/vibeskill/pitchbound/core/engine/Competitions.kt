package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.Rng
import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.*

/**
 * Cups and national-team tournaments. All names are invented (no real competitions); countries are real.
 *  - Founders Cup: each country's knockout cup. 24 clubs: a first round for the 16 clubs below the top
 *    division, then the 8 top-division clubs join (last 16), quarter-finals, semis, final.
 *  - Golden Club Cup: the 16 best clubs of the 12 countries (each country's champion plus the next four
 *    strongest top-division clubs), straight knockout.
 *  - Nations Crown (continental, years divisible by 4) and Global Nations Trophy (years = 2 mod 4): played in
 *    the summer after the season, groups of four then knockouts, with penalty shoot-outs.
 */
class Competitions(private val data: GameData, private val rules: Rules) {
    companion object {
        const val NATIONAL = "national"
        const val CLUB = "club"
        const val NATIONS = "nations"
        val NATIONAL_WEEKS = listOf(1, 4, 7, 10, 13)
        val CLUB_WEEKS = listOf(2, 5, 8, 11)
        fun natId(country: String) = "nat:$country"
        fun isNat(id: String) = id.startsWith("nat:")
    }

    fun teamName(id: String): String = if (isNat(id)) data.nationById[id.removePrefix("nat:")]?.name(data.countryById) ?: id.removePrefix("nat:") else rules.clubName(id)

    fun strengthOf(s: GameState, id: String): Int = if (isNat(id)) data.nationById[id.removePrefix("nat:")]?.strength ?: 60 else s.clubStrength.getValue(id)

    // ---- season cups -----------------------------------------------------------------------

    /** Draws this season's Founders Cup (player's country) and Golden Club Cup. [lastTables] = last season's final order per division, if any. */
    fun newSeasonCups(s: GameState, rng: Rng) {
        s.cups.removeAll { it.kind != NATIONS }
        val country = rules.countryOf(s.player.clubId)
        val year = s.season.year
        val clubs = data.clubsOf(country).map { it.id }
        val top = clubs.filter { s.clubTier[it] == 1 }.sorted()
        val lower = clubs.filter { s.clubTier[it] != 1 }.sorted()
        val nat = Cup("$NATIONAL-$year", NATIONAL, Tr.f("{0} Founders Cup", rules.countryName(country)), year)
        nat.weeks += NATIONAL_WEEKS
        nat.rounds += pairUp(lower.shuffledBy(rng))
        s.cups += nat
        // champions (strongest top-division club where no table exists yet) of every country, then the 4 strongest others
        val champions = data.countries.map { c ->
            data.clubsOf(c.id).map { it.id }.filter { s.clubTier[it] == 1 }.maxBy { s.clubStrength.getValue(it) * 10 + (if (s.lastChampions.contains(it)) 1000 else 0) }
        }
        val others = data.clubs.map { it.id }.filter { s.clubTier[it] == 1 && it !in champions }.sortedByDescending { s.clubStrength.getValue(it) }.take(4)
        val club = Cup("$CLUB-$year", CLUB, Tr.t("Golden Club Cup"), year)
        club.weeks += CLUB_WEEKS
        club.rounds += pairUp((champions + others).shuffledBy(rng))
        s.cups += club
    }

    /** The player's unplayed tie this league week, as "cupId:round:index". */
    fun playerTieThisWeek(s: GameState): String? {
        if (s.phase == Phase.SEASON_END || s.phase == Phase.RETIRED) return null
        for (c in s.cups) {
            if (c.kind == NATIONS) continue
            val r = c.weeks.indexOf(s.week)
            if (r < 0 || r >= c.rounds.size) continue
            val i = c.rounds[r].indexOfFirst { it.involves(s.player.clubId) && !it.played }
            if (i >= 0) return "${c.id}:$r:$i"
        }
        return null
    }

    fun tieOf(s: GameState, ref: String): Pair<Cup, Tie>? {
        val parts = ref.split(':')
        if (parts.size < 3) return null
        val cup = s.cups.firstOrNull { it.id == parts[0] } ?: return null
        val tie = cup.rounds.getOrNull(parts[1].toInt())?.getOrNull(parts[2].toInt()) ?: return null
        return cup to tie
    }

    fun roundName(cup: Cup, round: Int): String {
        val g = cup.groupStageRounds()
        if (round < g) return Tr.f("Group stage, matchday {0}", round + 1)
        val ties = cup.rounds.getOrNull(round)?.size ?: 0
        return when (ties) { 1 -> Tr.t("Final"); 2 -> Tr.t("Semi-final"); 4 -> Tr.t("Quarter-final"); 8 -> Tr.t("Round of 16"); else -> Tr.t("First round") }
    }

    /** Plays every unplayed tie of this league week's rounds (not the player's, which is played on the pitch) and draws the next rounds. */
    fun playWeek(s: GameState, rng: Rng) {
        for (c in s.cups) {
            if (c.kind == NATIONS) continue
            val r = c.weeks.indexOf(s.week)
            if (r < 0 || r >= c.rounds.size) continue
            for (t in c.rounds[r]) if (!t.played && !(t.involves(s.player.clubId) && s.cupTie != null)) simulate(s, c, t, rng, knockout = true)
            advance(s, c, rng)
        }
    }

    /** Simulates one tie with team strengths only. */
    fun simulate(s: GameState, cup: Cup, t: Tie, rng: Rng, knockout: Boolean) {
        val (h, a) = League.simulateScore(strengthOf(s, t.home).toDouble(), strengthOf(s, t.away).toDouble(), rng)
        record(s, cup, t, h, a, rng, knockout, shootoutEdge = 0.5)
    }

    /** Stores a result; a knockout draw goes to penalties ([shootoutEdge] = home side's chance). */
    fun record(s: GameState, cup: Cup, t: Tie, hg: Int, ag: Int, rng: Rng, knockout: Boolean, shootoutEdge: Double) {
        t.hg = hg; t.ag = ag
        t.winner = when {
            hg > ag -> t.home
            ag > hg -> t.away
            !knockout -> "draw"
            else -> { t.pens = true; if (rng.nextDouble() < shootoutEdge) t.home else t.away }
        }
    }

    /** When a round is complete, draws the next one (or crowns the winner). */
    fun advance(s: GameState, c: Cup, rng: Rng) {
        while (true) {
            val last = c.rounds.lastOrNull() ?: return
            if (last.any { !it.played } || c.winner != null) return
            val g = c.groupStageRounds()
            val next: List<String> = when {
                g > 0 && c.rounds.size == g -> groupQualifiers(s, c)
                c.rounds.size > g && last.size == 1 -> { c.winner = last[0].winner; onCupWon(s, c); return }
                c.kind == NATIONAL && c.rounds.size == 1 -> last.map { it.winner!! } + data.clubsOf(rules.countryOf(last[0].home)).map { it.id }.filter { s.clubTier[it] == 1 }
                else -> last.map { it.winner!! }
            }
            c.rounds += pairUp(next.shuffledBy(rng))
            if (c.kind == NATIONS) return
        }
    }

    private fun onCupWon(s: GameState, c: Cup) {
        val mine = if (c.kind == NATIONS) natId(s.nation) else s.player.clubId
        if (c.winner == mine && c.playerApps > 0) {
            s.trophies += Trophy(c.name, c.year, teamName(mine), when (c.kind) { NATIONS -> "nations"; CLUB -> "continental"; else -> "cup" })
        }
    }

    // ---- nations tournaments -----------------------------------------------------------

    fun tournamentThisSummer(year: Int): String? = when (year % 4) { 0 -> "continental"; 2 -> "world"; else -> null }

    /** Builds the summer tournament. Returns null when there is none this year. */
    fun startNations(s: GameState, rng: Rng): Cup? {
        val type = tournamentThisSummer(s.season.year) ?: return null
        val home = data.nationById[s.nation]
        val pool: List<String> = if (type == "world") {
            val quota = mapOf("EUR" to 7, "AME" to 4, "ASI" to 3, "AFR" to 2)
            quota.flatMap { (cont, n) -> data.nations.filter { it.continent == cont }.map { it.id to it.strength + rng.nextInt(12) }.sortedByDescending { it.second }.take(n).map { it.first } }
        } else {
            val cont = home?.continent ?: "EUR"
            val size = if (cont == "EUR") 12 else 8
            data.nations.filter { it.continent == cont }.map { it.id to it.strength + rng.nextInt(8) }.sortedByDescending { it.second }.take(size).map { it.first }
        }
        val name = if (type == "world") Tr.t("Global Nations Trophy") else Tr.f("Nations Crown · {0}", continentName(home?.continent ?: "EUR"))
        val cup = Cup("$NATIONS-${s.season.year}", NATIONS, name, s.season.year)
        val teams = pool.map { natId(it) }.shuffledBy(rng)
        teams.chunked(4).forEach { cup.groups += it }
        // three group matchdays: 1v2 3v4, 1v3 2v4, 1v4 2v3
        val order = listOf(listOf(0 to 1, 2 to 3), listOf(0 to 2, 1 to 3), listOf(0 to 3, 1 to 2))
        for (md in order) cup.rounds += cup.groups.flatMap { g -> md.map { (a, b) -> Tie(g[a], g[b]) } }.toMutableList()
        cup.weeks += listOf(0, 1, 2, 3, 4, 5)
        s.cups.removeAll { it.kind == NATIONS }
        s.cups += cup
        return cup
    }

    fun continentName(c: String) = when (c) { "EUR" -> Tr.t("Europe"); "AME" -> Tr.t("Americas"); "ASI" -> Tr.t("Asia"); else -> Tr.t("Africa") }

    /** Group table: (team, points, goal difference, goals). */
    fun groupTable(c: Cup, group: List<String>): List<Triple<String, Int, Int>> {
        val pts = HashMap<String, IntArray>()
        group.forEach { pts[it] = IntArray(3) }
        for (r in 0 until minOf(3, c.rounds.size)) for (t in c.rounds[r]) {
            if (!t.played || t.home !in group) continue
            val h = pts.getValue(t.home); val a = pts.getValue(t.away)
            val hg = t.hg!!; val ag = t.ag!!
            h[1] += hg - ag; a[1] += ag - hg; h[2] += hg; a[2] += ag
            when { hg > ag -> h[0] += 3; ag > hg -> a[0] += 3; else -> { h[0]++; a[0]++ } }
        }
        return group.map { Triple(it, pts.getValue(it)[0], pts.getValue(it)[1] * 100 + pts.getValue(it)[2]) }
            .sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third }.thenBy { it.first })
    }

    private fun groupQualifiers(s: GameState, c: Cup): List<String> {
        val tables = c.groups.map { groupTable(c, it) }
        val firstTwo = tables.flatMap { it.take(2).map { r -> r.first } }
        if (firstTwo.size and (firstTwo.size - 1) == 0) return firstTwo
        // 3 groups: the two best third-placed teams join to make 8
        val thirds = tables.map { it[2] }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third }).take(8 - firstTwo.size).map { it.first }
        return firstTwo + thirds
    }

    /** The player's next unplayed tie in the summer tournament, or null. */
    fun playerNationsTie(s: GameState): String? {
        val c = s.cups.firstOrNull { it.kind == NATIONS } ?: return null
        val me = natId(s.nation)
        val r = c.rounds.indexOfFirst { round -> round.any { !it.played } }
        if (r < 0) return null
        val i = c.rounds[r].indexOfFirst { it.involves(me) && !it.played }
        return if (i >= 0) "${c.id}:$r:$i" else null
    }

    /** Plays every other tie of the current summer round, then draws the next round. */
    fun playNationsRound(s: GameState, rng: Rng) {
        val c = s.cups.firstOrNull { it.kind == NATIONS } ?: return
        val r = c.rounds.indexOfFirst { round -> round.any { !it.played } }
        if (r < 0) { advance(s, c, rng); return }
        val knockout = r >= c.groupStageRounds()
        for (t in c.rounds[r]) if (!t.played) simulate(s, c, t, rng, knockout)
        advance(s, c, rng)
    }

    /** Plays the whole tournament without the player (not called up, or knocked out). */
    fun finishNations(s: GameState, rng: Rng) {
        val c = s.cups.firstOrNull { it.kind == NATIONS } ?: return
        var guard = 0
        while (c.winner == null && guard++ < 20) playNationsRound(s, rng)
    }

    /** Called up when good enough for the country: overall near the team's level and a known name. */
    fun calledUp(s: GameState): Boolean {
        val n = data.nationById[s.nation] ?: return false
        return rules.overall(s.player) >= n.strength - 12 && s.player.reputation >= 30
    }

    private fun <T> List<T>.shuffledBy(rng: Rng): List<T> {
        val l = toMutableList()
        for (i in l.indices.reversed()) { val j = rng.nextInt(i + 1); val t = l[i]; l[i] = l[j]; l[j] = t }
        return l
    }

    private fun pairUp(ids: List<String>): MutableList<Tie> = ids.chunked(2).filter { it.size == 2 }.map { Tie(it[0], it[1]) }.toMutableList()
}
