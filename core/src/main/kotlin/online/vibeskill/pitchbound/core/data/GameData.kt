package online.vibeskill.pitchbound.core.data

import online.vibeskill.pitchbound.core.i18n.Tr

import online.vibeskill.pitchbound.core.json.*
import online.vibeskill.pitchbound.core.model.Attr
import online.vibeskill.pitchbound.core.model.Position
import online.vibeskill.pitchbound.core.model.SquadRole

/** [tier] is the club's starting division (1..3) inside its [country]. */
class ClubDef(val id: String, val name: String, val short: String, val tier: Int, val strength: Int, val color: String, val country: String)

/** A national team (real country). Playable countries reuse their CountryDef name. */
class NationDef(val id: String, val continent: String, val strength: Int, private val enName: String?) {
    fun name(countries: Map<String, CountryDef>): String = countries[id]?.name ?: Tr.t(enName ?: id)
}

/** A real country with invented clubs and leagues. [offset] shifts its divisions onto the world level scale (0 = strongest). */
class CountryDef(val id: String, private val enName: String, val offset: Int) {
    val name: String get() = Tr.t(enName)
}

class EventWhen(
    val minAge: Int?, val maxAge: Int?, val minRep: Int?, val maxRep: Int?,
    val minMorale: Int?, val maxMorale: Int?, val maxFitness: Int?,
    val roles: List<SquadRole>, val lastRatingAbove: Double?, val lastRatingBelow: Double?,
    val playedLastMatch: Boolean?, val minTotalWeeks: Int?, val maxTotalWeeks: Int?,
)

class EventEffects(
    val morale: Int, val reputation: Int, val interest: Int, val fitness: Int, val coins: Int,
    val attrs: Map<Attr, Int>,
    val coach: Int = 0, val squad: Int = 0, val fans: Int = 0,
)

class EventChoiceDef(val id: String, val label: String, val effects: EventEffects, val result: String)

class EventDef(
    val id: String, val weight: Double, val cooldown: Int, val maxPerCareer: Int,
    val whenCond: EventWhen, val speaker: String, val text: String, val choices: List<EventChoiceDef>,
    /** The speaker in English, for picking a portrait whatever the language. */
    val speakerKey: String = "",
)

/** [assist]: the player passes and a teammate shoots; success counts as an assist, not a goal. */
class KeyOptionDef(val id: String, val label: String, val attrs: List<Attr>, val bias: Double, val assist: Boolean = false)

/** [kind] tells the pitch view how to stage the moment (shot, free_kick, header, penalty, tackle, volley, rebound, two_v_one, pass, dribble). */
class KeyScenarioDef(
    val id: String, val positions: List<Position>, val text: String, val defensive: Boolean,
    val options: List<KeyOptionDef>, val goalText: String, val missText: String,
    val kind: String = "shot", val weights: Map<Position, Double> = positions.associateWith { 1.0 },
)

class KeyMomentConfig(val base: Double, val slope: Double, val min: Double, val max: Double, val scenarios: List<KeyScenarioDef>) {
    val byId: Map<String, KeyScenarioDef> = scenarios.associateBy { it.id }
}

/** Tuning values. Kept in data so balance changes need no code change. */
class Tuning(val raw: Map<String, Any?>) {
    val startYear = raw.int("startYear")
    val startAge = raw.int("startAge")
    val retireAge = raw.int("retireAge")
    val declineAge = raw.int("declineAge")
    val tierNames: Map<Int, String> = raw.obj("tierNames").mapKeys { it.key.toInt() }.mapValues { Tr.t(it.value as String) }

    val startAttrs: Map<Position, Map<Attr, Int>> = posAttrMap(raw.obj("startAttrs")) { (it as Number).toInt() }
    val overallWeights: Map<Position, Map<Attr, Double>> = posAttrMap(raw.obj("overallWeights")) { (it as Number).toDouble() }
    val goalShare = posMap(raw.obj("goalShare"))
    val assistShare = posMap(raw.obj("assistShare"))
    val keyMomentChance = posMap(raw.obj("keyMomentChance"))
    private val mpm = raw.obj("moments")
    /** Moments per match by length and squad role. */
    fun momentsPerMatch(full: Boolean, role: SquadRole): Int = mpm.obj(if (full) "full" else "quick").int(role.name)
    /** Each of the player's moments removes this share of the team's other goals (they are part of the same chances). */
    val momentThinning = mpm.dbl("thinning")
    /** Share of the old per-goal scoring chance kept for goals outside the player's moments. */
    val baseGoalShareFactor = mpm.dbl("baseGoalShareFactor")

    private val role = raw.obj("role")
    val starterMargin = role.int("starterMargin")
    val rotationMargin = role.int("rotationMargin")
    val rotationPlayChance = role.dbl("rotationPlayChance")
    val benchPlayChance = role.dbl("benchPlayChance")

    private val tr = raw.obj("training")
    val baseProgress = tr.dbl("baseProgress")
    val trainerBonus = tr.dbl("trainerBonus")
    val trainingFitnessCost = tr.int("fitnessCost")
    val matchProgress = tr.dbl("matchProgress")
    private val ageFactors = tr.objList("ageFactor").map { it.int("maxAge") to it.dbl("factor") }
    fun ageFactor(age: Int) = ageFactors.first { age <= it.first }.second
    val restFitness = tr.int("restFitness")
    val restMorale = tr.int("restMorale")
    val sponsorFitnessCost = tr.int("sponsorFitnessCost")
    val sponsorBase = tr.int("sponsorBase")
    val sponsorPerReputation = tr.int("sponsorPerReputation")

    private val fit = raw.obj("fitness")
    val weeklyRecovery = fit.int("weeklyRecovery")
    val physioBonus = fit.int("physioBonus")
    val matchFitnessCost = fit.int("matchCost")
    val lowFitnessPenalty = fit.int("lowFitnessPenalty")

    private val eco = raw.obj("economy")
    private val wageByTier = eco.obj("wageByTier").mapKeys { it.key.toInt() }.mapValues { (it.value as Number).toInt() }
    fun wageForTier(t: Int) = wageByTier.getValue(t)
    val roleWage: Map<SquadRole, Double> = eco.obj("roleWage").mapKeys { SquadRole.valueOf(it.key) }.mapValues { (it.value as Number).toDouble() }
    private val bonusTierMult = eco.obj("bonusTierMult").mapKeys { it.key.toInt() }.mapValues { (it.value as Number).toDouble() }
    fun bonusMult(t: Int) = bonusTierMult.getValue(t)
    val bonusPerRatingPoint = eco.dbl("bonusPerRatingPoint")
    val bonusRatingFloor = eco.dbl("bonusRatingFloor")
    val bonusPerGoal = eco.dbl("bonusPerGoal")
    val bonusPerAssist = eco.dbl("bonusPerAssist")
    val attrCostBase = eco.dbl("attrCostBase")
    val attrCostGrowth = eco.dbl("attrCostGrowth")
    val attrCostPivot = eco.int("attrCostPivot")
    val attrMax = eco.int("attrMax")
    val facilityCost: Map<String, Int> = eco.obj("facilityCost").mapValues { (it.value as Number).toInt() }
    val agentWageBonus = eco.dbl("agentWageBonus")
    val signingBonusWeeks = eco.int("signingBonusWeeks")

    private val rep = raw.obj("reputation")
    val repPerRatingPoint = rep.dbl("perRatingPointAboveSix")
    val repPerGoal = rep.dbl("perGoal")
    val repPerAssist = rep.dbl("perAssist")
    val repTitleBonus = rep.int("titleBonus")
    val repPromotionBonus = rep.int("promotionBonus")
    private val repTier = rep.obj("tierBonus").mapKeys { it.key.toInt() }.mapValues { (it.value as Number).toInt() }
    fun repTierBonus(t: Int) = repTier.getValue(t)

    private val tf = raw.obj("transfers")
    private val minRepForTier = tf.obj("minRepForTier").mapKeys { it.key.toInt() }.mapValues { (it.value as Number).toInt() }
    fun minRepFor(t: Int) = minRepForTier.getValue(t)
    val strengthWindowBelow = tf.int("strengthWindowBelow")
    val strengthWindowAbove = tf.int("strengthWindowAbove")
    val baseOffers = tf.int("baseOffers")
    val releaseMargin = tf.int("releaseMargin")

    val eventChancePerWeek = raw.obj("events").dbl("chancePerWeek")

    private val ads = raw.obj("ads")
    val interstitialEveryWeeks = ads.int("interstitialEveryWeeks")
    val interstitialMinSeconds = ads.int("interstitialMinSeconds")
    val interstitialGraceWeeks = ads.int("interstitialGraceWeeks")
    val interstitialMaxPerSession = ads.int("interstitialMaxPerSession")
    val interstitialFirstSessionGraceSeconds = ads.intOr("interstitialFirstSessionGraceSeconds", 120)
    val interstitialAfterRewardedSeconds = ads.intOr("interstitialAfterRewardedSeconds", 30)
    val rewardedMaxBonus = ads.int("rewardedMaxBonus")

    private fun posMap(m: Map<String, Any?>): Map<Position, Double> =
        m.mapKeys { Position.valueOf(it.key) }.mapValues { (it.value as Number).toDouble() }

    @Suppress("UNCHECKED_CAST")
    private fun <T> posAttrMap(m: Map<String, Any?>, conv: (Any?) -> T): Map<Position, Map<Attr, T>> =
        m.mapKeys { Position.valueOf(it.key) }.mapValues { (_, v) ->
            (v as Map<String, Any?>).mapKeys { Attr.valueOf(it.key) }.mapValues { conv(it.value) }
        }
}

class GameData(
    val countries: List<CountryDef>,
    val clubs: List<ClubDef>,
    val tuning: Tuning,
    val events: List<EventDef>,
    val keyMoments: KeyMomentConfig,
    val nations: List<NationDef> = emptyList(),
) {
    val nationById: Map<String, NationDef> = nations.associateBy { it.id }
    val clubById: Map<String, ClubDef> = clubs.associateBy { it.id }
    val countryById: Map<String, CountryDef> = countries.associateBy { it.id }
    /** Divisions inside every country (1 = top). */
    val tiers: List<Int> = clubs.map { it.tier }.distinct().sorted()
    val bottomTier: Int get() = tiers.last()
    /** World level of a country's division: 1 (best) .. [maxLevel]. Economy and reputation tables are keyed by level. */
    fun level(countryId: String, division: Int) = division + countryById.getValue(countryId).offset
    val maxLevel: Int get() = countries.maxOf { it.offset } + bottomTier
    fun clubsOf(countryId: String) = clubs.filter { it.country == countryId }
    val clubsPerDivision: Int get() = clubs.count { it.country == countries.first().id && it.tier == tiers.first() }

    init {
        val perDiv = clubs.groupBy { it.country to it.tier }
        require(perDiv.values.all { it.size == perDiv.values.first().size && it.size % 2 == 0 }) { "Each division needs the same even number of clubs" }
        require(clubs.all { it.country in countryById }) { "Club with an unknown country" }
        require(countries.all { c -> tiers.all { (c.id to it) in perDiv } }) { "Every country needs every division" }
        require(events.map { it.id }.toSet().size == events.size) { "Duplicate event id" }
        events.forEach { e -> require(e.choices.isNotEmpty()) { "Event ${e.id} has no choices" } }
    }

    companion object {
        fun fromJson(clubs: String, tuning: String, events: String, keyMoments: String) = GameData(
            parseCountries(clubs), parseClubs(clubs), Tuning(Json.parseObject(tuning)), parseEvents(events), parseKeyMoments(keyMoments),
        )

        fun fromJson(clubs: String, tuning: String, events: String, keyMoments: String, nations: String) = GameData(
            parseCountries(clubs), parseClubs(clubs), Tuning(Json.parseObject(tuning)), parseEvents(events), parseKeyMoments(keyMoments),
            Json.parseObject(nations).objList("nations").map { NationDef(it.str("id"), it.str("continent"), it.int("strength"), it.strOrNull("name")) },
        )

        /** Loads the bundled data files from the classpath (works on JVM and Android). */
        fun loadDefault(): GameData {
            fun res(n: String) = GameData::class.java.getResourceAsStream("/pitchbound/$n")
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("Missing bundled data file $n")
            return fromJson(res("clubs.json"), res("tuning.json"), res("events.json"), res("keymoments.json"), res("nations.json"))
        }

        private fun parseClubs(text: String) = Json.parseObject(text).objList("clubs").map {
            ClubDef(it.str("id"), it.str("name"), it.str("short"), it.int("tier"), it.int("strength"), it.str("color"), it.str("country"))
        }

        private fun parseCountries(text: String) = Json.parseObject(text).objList("countries").map {
            CountryDef(it.str("id"), it.str("name"), it.int("offset"))
        }

        private fun parseEvents(text: String) = Json.parseObject(text).objList("events").map { e ->
            val w = e.objOrNull("when") ?: emptyMap()
            EventDef(
                id = e.str("id"), weight = e.dbl("weight"), cooldown = e.int("cooldown"), maxPerCareer = e.int("maxPerCareer"),
                whenCond = EventWhen(
                    w.intOrNull("minAge"), w.intOrNull("maxAge"), w.intOrNull("minRep"), w.intOrNull("maxRep"),
                    w.intOrNull("minMorale"), w.intOrNull("maxMorale"), w.intOrNull("maxFitness"),
                    w.strList("roles").map { SquadRole.valueOf(it) }, w.dblOrNull("lastRatingAbove"), w.dblOrNull("lastRatingBelow"),
                    w["playedLastMatch"] as? Boolean, w.intOrNull("minTotalWeeks"), w.intOrNull("maxTotalWeeks"),
                ),
                speaker = Tr.t(e.str("speaker")), text = Tr.t(e.str("text")),
                choices = e.objList("choices").map { c ->
                    val f = c.objOrNull("effects") ?: emptyMap()
                    EventChoiceDef(
                        c.str("id"), Tr.t(c.str("label")),
                        EventEffects(
                            f.intOr("morale", 0), f.intOr("reputation", 0), f.intOr("interest", 0), f.intOr("fitness", 0), f.intOr("coins", 0),
                            (f.objOrNull("attr") ?: emptyMap()).mapKeys { Attr.valueOf(it.key) }.mapValues { (it.value as Number).toInt() },
                            f.intOr("coach", 0), f.intOr("squad", 0), f.intOr("fans", 0),
                        ),
                        Tr.t(c.str("result")),
                    )
                },
                speakerKey = e.str("speaker"),
            )
        }

        private fun parseKeyMoments(text: String): KeyMomentConfig {
            val o = Json.parseObject(text)
            return KeyMomentConfig(o.dbl("base"), o.dbl("slope"), o.dbl("min"), o.dbl("max"), o.objList("scenarios").map { s ->
                KeyScenarioDef(
                    s.str("id"), s.strList("positions").map { Position.valueOf(it) }, Tr.t(s.str("text")), s.boolOr("defensive", false),
                    s.objList("options").map { KeyOptionDef(it.str("id"), Tr.t(it.str("label")), it.strList("attrs").map { a -> Attr.valueOf(a) }, it.dblOr("bias", 0.0), it.boolOr("assist", false)) },
                    Tr.t(s.str("goal")), Tr.t(s.str("miss")),
                    s.strOrNull("kind") ?: "shot",
                    s.objOrNull("weights")?.let { w -> w.mapKeys { Position.valueOf(it.key) }.mapValues { (it.value as Number).toDouble() } }
                        ?: s.strList("positions").associate { Position.valueOf(it) to 1.0 },
                )
            })
        }
    }
}
