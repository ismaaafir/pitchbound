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

    fun role(s: GameState): SquadRole = roleFor(overall(s.player), s.clubStrength.getValue(s.player.clubId))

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

    fun tierName(tier: Int) = t.tierNames[tier] ?: Tr.f("Division {0}", tier)

    fun clubName(id: String) = data.clubById[id]?.name ?: id

    fun weeksPerSeason(): Int = (data.clubs.count { it.tier == data.tiers.first() } - 1) * 2

    /** Short human-readable effect preview, e.g. "+5 morale · −3 reputation". */
    fun describeEffects(e: online.vibeskill.pitchbound.core.data.EventEffects): String {
        val parts = mutableListOf<String>()
        fun add(v: Int, label: String) { if (v != 0) parts += (if (v > 0) "+$v" else "−${-v}") + " " + label }
        add(e.morale, Tr.t("morale")); add(e.reputation, Tr.t("reputation")); add(e.interest, Tr.t("club interest"))
        add(e.fitness, Tr.t("fitness")); add(e.coins, Tr.t("coins"))
        e.attrs.forEach { (a, v) -> add(v, a.label.lowercase(java.util.Locale.ROOT)) }
        return if (parts.isEmpty()) Tr.t("No change") else parts.joinToString(" · ")
    }
}
