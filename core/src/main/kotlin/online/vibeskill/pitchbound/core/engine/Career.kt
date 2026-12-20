package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.Rng
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.*
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** An invented sponsor (no real brands). Pays every week and per goal while the deal runs. */
class SponsorDef(val id: String, private val enName: String, val minRep: Int, val weekly: Int, val perGoal: Int) {
    val name: String get() = Tr.t(enName)
}

/** Boots from the in-game shop (invented models). [bonus] adds to the attribute in match moments. */
class BootDef(val id: String, private val enName: String, val price: Long, val attr: Attr?, val bonus: Int, val color: Int) {
    val name: String get() = Tr.t(enName)
}

/** A line in a league's top-scorer table. [player] true for the career's player. */
class ScorerRow(val name: String, val clubId: String, val goals: Int, val player: Boolean)

/** The world's-best-player gala: the top three of the year. */
class GalaResult(val year: Int, val top3: List<Pair<String, Int>>, val playerRank: Int)

object Career {
    val SPONSORS = listOf(
        SponsorDef("street", "Local sports shop", 20, 25, 10),
        SponsorDef("energy", "Sparkline energy drink", 40, 80, 30),
        SponsorDef("boots", "Fleetstep boots", 60, 180, 80),
        SponsorDef("global", "Orbit Mobile", 80, 450, 200),
    )

    val BOOTS = listOf(
        BootDef("rookie", "Rookie studs", 600, null, 0, 0xFFE0E0E0.toInt()),
        BootDef("strike", "Striker Pro", 2500, Attr.SHOOTING, 3, 0xFFE53935.toInt()),
        BootDef("speed", "Lightning", 2500, Attr.PACE, 3, 0xFF2196F3.toInt()),
        BootDef("touch", "Silk Touch", 2500, Attr.DRIBBLING, 3, 0xFF8E24AA.toInt()),
        BootDef("vision", "Playmaker", 2500, Attr.PASSING, 3, 0xFF43A047.toInt()),
        BootDef("wall", "Iron Wall", 2500, Attr.DEFENDING, 3, 0xFF6D4C41.toInt()),
        BootDef("legend", "Golden Legend", 12000, null, 2, 0xFFF2D43B.toInt()),
    )

    /** Attribute value used in match moments: boots add to it (Golden Legend adds to every attribute). */
    fun matchAttr(s: GameState, a: Attr): Int {
        val b = BOOTS.firstOrNull { it.id == s.bootsOn } ?: return s.player[a]
        return s.player[a] + if (b.attr == null || b.attr == a) b.bonus else 0
    }

    /** Market value in coins from overall, age, reputation and league level. */
    fun marketValue(overall: Int, age: Int, reputation: Int, level: Int): Long {
        val base = (overall - 35).coerceAtLeast(1).toDouble().pow(2.3) * 40
        val ageF = when { age <= 21 -> 1.5; age <= 25 -> 1.25; age <= 28 -> 1.0; age <= 31 -> 0.65; else -> 0.35 }
        val levelF = when (level) { 1 -> 1.6; 2 -> 1.2; 3 -> 0.9; 4 -> 0.7; else -> 0.55 }
        val v = base * ageF * levelF * (0.7 + reputation / 100.0)
        return (v / 500).roundToLong() * 500
    }

    /** Short money text: 950, 12.5K, 1.2M. */
    fun money(v: Long): String = when {
        v >= 1_000_000 -> "%.1fM".format(v / 1_000_000.0)
        v >= 10_000 -> "${v / 1000}K"
        v >= 1_000 -> "%.1fK".format(v / 1000.0)
        else -> "$v"
    }

    private val FIRST = listOf("Leo", "Kai", "Mateo", "Ari", "Noah", "Rafa", "Emre", "Dani", "Luca", "Theo", "Yusuf", "Bruno", "Iker", "Sami", "Adi", "Nico", "Tomas", "Elias", "Joel", "Malik",
        "Hugo", "Omar", "Felix", "Jonas", "Caio", "Davi", "Eren", "Bayu", "Minh", "Lucas", "Enzo", "Marco", "Pablo", "Diego", "Arda", "Rizky", "Khoa", "Milan", "Sven", "Iván")
    private val LAST = listOf("Marin", "Okoro", "Vale", "Kaya", "Duarte", "Brandt", "Mensah", "Novak", "Arden", "Quinto", "Halden", "Torvik", "Sauro", "Bekele", "Lindqvist", "Carvel", "Ostrom", "Pereda",
        "Wolde", "Rocha", "Ferro", "Yilmazer", "Santika", "Thanh", "Moreau", "Ricci", "Keller", "Alvar", "Dorne", "Castell", "Brenner", "Lasso", "Oyelaran", "Varga", "Sorel", "Pradana")

    /** An invented player name, stable for a seed. */
    /** Your career-long rival's name. */
    fun rivalOf(s: GameState): String = rivalName(s.careerId.hashCode().toLong() * 7919 + 17)

    /**
     * The rival this season: at the strongest other club of your division, scoring at about your rate
     * (a little ahead some seasons, a little behind in others). Null when you are not in a league table.
     */
    fun rival(engine: CareerEngine, s: GameState): Triple<String, String, Int>? {
        val tier = engine.playerTier(s)
        val ids = s.season.divisions[tier] ?: return null
        if (s.player.clubId !in ids) return null
        val club = ids.filter { it != s.player.clubId }.maxByOrNull { s.clubStrength.getValue(it) } ?: return null
        val r = java.util.Random((s.careerId + s.season.number).hashCode().toLong())
        val pace = 0.8 + r.nextDouble() * 0.45
        val played = s.week.coerceAtLeast(0)
        val goals = maxOf((s.season.stats.leagueGoals * pace).roundToInt(), (played * (0.5 + r.nextDouble() * 0.3)).roundToInt())
        return Triple(rivalOf(s), club, goals)
    }

    /** One teammate: invented, stable for this club and season. [pos] is "GK" or a Position.short. */
    class Mate(val name: String, val pos: String, val overall: Int, val age: Int, val you: Boolean = false)

    /**
     * The player's club squad (16): two keepers and a spread of outfield players around the squad level, the
     * player among them. Names stay the same all season; overalls move a little each season.
     */
    fun squad(engine: CareerEngine, s: GameState): List<Mate> {
        val club = s.player.clubId
        val str = s.clubStrength[club] ?: 60
        val r = java.util.Random((s.careerId + club).hashCode().toLong() * 31 + s.season.number)
        val names = java.util.Random((s.careerId + club).hashCode().toLong())   // names stable across seasons
        val slots = listOf("GK", "GK", "DEF", "DEF", "DEF", "DEF", "DEF", "MID", "MID", "MID", "MID", "W", "W", "ST", "ST")
        val mates = slots.map { pos ->
            Mate(FIRST[names.nextInt(FIRST.size)] + " " + LAST[names.nextInt(LAST.size)], pos, (str + r.nextInt(11) - 6).coerceIn(30, 95), 18 + r.nextInt(17))
        }.toMutableList()
        mates += Mate(s.player.name, s.player.position.short, engine.rules.overall(s.player), s.player.age, you = true)
        val order = listOf("GK", "DEF", "MID", "W", "ST")
        return mates.sortedWith(compareBy<Mate> { order.indexOf(it.pos) }.thenByDescending { it.overall })
    }

    /** The teammate the player competes with for a starting place: the best other player in his position. */
    fun shirtRival(engine: CareerEngine, s: GameState): Mate? =
        squad(engine, s).filter { !it.you && it.pos == s.player.position.short }.maxByOrNull { it.overall }

    fun rivalName(seed: Long): String {
        val r = java.util.Random(seed)
        return FIRST[r.nextInt(FIRST.size)] + " " + LAST[r.nextInt(LAST.size)]
    }

    /**
     * The division's top scorers so far: one invented forward per club (goal rate from the club's strength) plus
     * the player with his real league goals. Stable through a season.
     */
    fun topScorers(engine: CareerEngine, s: GameState, tier: Int, limit: Int = 10): List<ScorerRow> {
        val ids = s.season.divisions[tier] ?: return emptyList()
        val fixtures = s.season.fixtures[tier] ?: return emptyList()
        val played = fixtures.filter { it.played }
        val rows = ids.map { id ->
            val seed = (s.careerId + s.season.number + id).hashCode().toLong()
            val r = java.util.Random(seed)
            val clubGoals = played.sumOf { f -> if (f.homeId == id) f.homeGoals!! else if (f.awayId == id) f.awayGoals!! else 0 }
            val share = 0.22 + r.nextDouble() * 0.18
            ScorerRow(rivalName(seed), id, (clubGoals * share).roundToInt(), false)
        }.toMutableList()
        if (s.player.clubId in ids) {
            rows += ScorerRow(s.player.name, s.player.clubId, s.season.stats.leagueGoals, true)
            // your rival: the same named forward follows you up the leagues and keeps the scoring race close
            rival(engine, s)?.let { (name, club, goals) ->
                val i = rows.indexOfFirst { it.clubId == club && !it.player }
                if (i >= 0) rows[i] = ScorerRow(name, club, goals, false)
            }
        }
        return rows.sortedWith(compareByDescending<ScorerRow> { it.goals }.thenByDescending { it.player }).take(limit)
    }

    /** Career records from the season history. */
    fun records(s: GameState): List<Pair<String, String>> {
        val h = s.history
        val out = mutableListOf<Pair<String, String>>()
        h.maxByOrNull { it.goals }?.let { out += Tr.t("Most goals in a season") to "${it.goals} (${it.year})" }
        h.maxByOrNull { it.assists }?.let { out += Tr.t("Most assists in a season") to "${it.assists} (${it.year})" }
        h.filter { it.apps >= 5 }.maxByOrNull { it.avgRating }?.let { out += Tr.t("Best average rating") to "%.2f (%d)".format(it.avgRating, it.year) }
        out += Tr.t("Career goals") to "${h.sumOf { it.goals } + s.season.stats.goals}"
        out += Tr.t("Career assists") to "${h.sumOf { it.assists } + s.season.stats.assists}"
        out += Tr.t("International caps") to "${s.natCaps} (${s.natGoals} " + Tr.t("goals") + ")"
        out += Tr.t("Trophies") to "${s.trophies.count { it.isTitle }}"
        out += Tr.t("Awards") to "${s.trophies.count { !it.isTitle }}"
        return out
    }

    /** Year-end gala: score from the season (rating, goals, trophies, reputation, league level). Rivals are invented. */
    fun gala(engine: CareerEngine, s: GameState, rec: SeasonRecord, rng: Rng): GalaResult {
        val trophiesThisYear = s.trophies.count { it.year == rec.year && it.isTitle }
        // the world's best is a great player on the biggest stage, not just a prolific one in a small league
        val ovr = engine.rules.overall(s.player)
        val level = engine.levelOf(s, s.player.clubId)
        val mine = (ovr * 1.6 + rec.avgRating * 4 + rec.goals * 0.6 + rec.assists * 0.3 + trophiesThisYear * 6 + s.player.reputation * 0.2 - (level - 1) * 18).roundToInt()
        val rivals = (0 until 6).map { i -> (if (i == 0) rivalOf(s) else rivalName(s.seed + rec.year * 31L + i)) to (185 + rng.nextInt(25) - i * 4) }
        val all = (rivals + (s.player.name to mine)).sortedByDescending { it.second }
        return GalaResult(rec.year, all.take(3), all.indexOfFirst { it.first == s.player.name && it.second == mine } + 1)
    }
}
