package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.i18n.Tr

import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.model.*
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Pure formulas shared by the engine and the UI. No state changes here. */
class Rules(val data: GameData) {
    private val t = data.tuning

    fun overall(p: Player): Int {
        val w = t.overallWeights.getValue(p.position)
        return Attr.entries.sumOf { p[it] * (w[it] ?: 0.0) }.roundToInt()
    }

    fun overallIf(p: Player, attr: Attr, delta: Int): Int {
        val w = t.overallWeights.getValue(p.position)
        return Attr.entries.sumOf { (p[it] + if (it == attr) delta else 0) * (w[it] ?: 0.0) }.roundToInt()
    }

    fun roleFor(overall: Int, clubStrength: Int): SquadRole = when {
        overall >= clubStrength + t.starterMargin -> SquadRole.STARTER
        overall >= clubStrength + t.rotationMargin -> SquadRole.ROTATION
        else -> SquadRole.BENCH
    }

    /** A name earns minutes: from reputation 50 up, a coach picks you as if you were up to 4 points better. */
    fun repEdge(reputation: Int): Int = ((reputation - 50) / 12).coerceIn(0, 4)

    fun role(s: GameState): SquadRole = roleFor(overall(s.player) + repEdge(s.player.reputation) + trustEdge(s.coachTrust), s.clubStrength.getValue(s.player.clubId))

    /** A coach who trusts you picks you as if you were up to 2 points better; one who doesn't, up to 2 worse. */
    fun trustEdge(trust: Int): Int = ((trust - 50) / 15).coerceIn(-2, 2)

    fun baseWage(tier: Int, role: SquadRole, hasAgent: Boolean): Int {
        val w = t.wageForTier(tier) * t.roleWage.getValue(role) * (if (hasAgent) 1 + t.agentWageBonus else 1.0)
        return (w / 5).roundToInt() * 5
    }

    fun attrCost(current: Int): Long =
        ((t.attrCostBase * t.attrCostGrowth.pow((current - t.attrCostPivot).toDouble())) / 10).roundToLong() * 10

    fun facilityCost(f: Facility): Long = t.facilityCost.getValue(f.name).toLong()

    fun matchBonus(tier: Int, rating: Double, goals: Int, assists: Int): Int {
        val m = t.bonusMult(tier)
        val r = ((rating - t.bonusRatingFloor).coerceAtLeast(0.0)) * t.bonusPerRatingPoint
        return ((r + goals * t.bonusPerGoal + assists * t.bonusPerAssist) * m / 5).roundToInt() * 5
    }

    fun sponsorIncome(p: Player): Int = t.sponsorBase + t.sponsorPerReputation * p.reputation / 5

    fun trainingGain(p: Player): Double {
        val trainer = if (Facility.PERSONAL_TRAINER in p.facilities) 1 + t.trainerBonus else 1.0
        val fit = if (p.fitness < t.lowFitnessPenalty) 0.6 else 1.0
        return t.baseProgress * trainer * fit * t.ageFactor(p.age)
    }

    /** Name of a division without country ("Elite League"). */
    fun tierName(tier: Int) = t.tierNames[tier] ?: Tr.f("Division {0}", tier)

    fun countryOf(clubId: String): String = data.clubById.getValue(clubId).country
    fun countryName(countryId: String): String = data.countryById[countryId]?.name ?: countryId

    /** Full league name, e.g. "Brazil Elite League". Leagues are invented; the country is real. */
    fun leagueName(countryId: String, division: Int) = Tr.f("{0} {1}", countryName(countryId), tierName(division))

    /** World level of [clubId] when it plays in [division] (1 = strongest leagues on the planet). */
    fun level(clubId: String, division: Int) = data.level(countryOf(clubId), division)

    /** League name for a stored level (season records and offers keep the level, not the division). */
    fun leagueNameAtLevel(clubId: String, level: Int): String {
        val c = countryOf(clubId)
        val div = (level - data.countryById.getValue(c).offset).coerceIn(data.tiers.first(), data.bottomTier)
        return leagueName(c, div)
    }

    fun levelName(level: Int) = Tr.f("Level {0}", level)

    fun clubName(id: String) = renamed[id] ?: data.clubById[id]?.name ?: id

    /** Player renames (set by the app from the save). Names are the player's own text. */
    var renamed: MutableMap<String, String> = mutableMapOf()

    fun weeksPerSeason(): Int = (data.clubsPerDivision - 1) * 2

    /** Short human-readable effect preview, e.g. "+5 morale · −3 reputation". */
    fun describeEffects(e: online.vibeskill.pitchbound.core.data.EventEffects): String {
        val parts = mutableListOf<String>()
        fun add(v: Int, label: String) { if (v != 0) parts += (if (v > 0) "+$v" else "−${-v}") + " " + label }
        add(e.morale, Tr.t("morale")); add(e.reputation, Tr.t("reputation")); add(e.interest, Tr.t("club interest"))
        add(e.fitness, Tr.t("fitness")); add(e.coins, Tr.t("coins"))
        add(e.coach, Tr.t("coach trust")); add(e.squad, Tr.t("squad bond")); add(e.fans, Tr.t("fans"))
        e.attrs.forEach { (a, v) -> add(v, a.label.lowercase(java.util.Locale.ROOT)) }
        return if (parts.isEmpty()) Tr.t("No change") else parts.joinToString(" · ")
    }
}
