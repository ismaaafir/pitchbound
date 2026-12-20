package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.*
import kotlin.math.roundToInt

/** A coach's target for this season. [kind]: goals, assists, wins, rating (x10), apps. */
class Objective(val kind: String, val target: Int, val reward: Int, var done: Boolean = false) {
    val label: String get() = when (kind) {
        "goals" -> Tr.f("Score {0} league goals", target)
        "assists" -> Tr.f("Make {0} assists", target)
        "wins" -> Tr.f("Win {0} matches", target)
        "rating" -> Tr.f("Average a {0} rating", "%.1f".format(target / 10.0))
        else -> Tr.f("Play {0} matches", target)
    }
}

/** Something you own off the pitch. [weeklyMorale] keeps you happy; [weeklyIncome] is a business paying out. */
class LifeItem(val id: String, private val enName: String, val kind: String, val price: Long, val weeklyMorale: Int, val weeklyIncome: Int, val rep: Int, val glyph: String) {
    val name: String get() = Tr.t(enName)
}

/** A player of the past, invented, for the all-time ranking. */
class Legend(val name: String, val country: String, val goals: Int, val apps: Int, val titles: Int, val galas: Int) {
    val score: Int get() = goals + apps / 4 + titles * 12 + galas * 40
}

class Achievement(val id: String, private val enName: String, private val enDesc: String, val test: (GameState) -> Boolean) {
    val name: String get() = Tr.t(enName)
    val desc: String get() = Tr.t(enDesc)
}

/**
 * The layer that gives every session a reason: season objectives from the coach, achievements, the all-time
 * ranking against invented legends, and life off the pitch (homes, cars, businesses).
 */
object Extras {
    val LIFE = listOf(
        LifeItem("flat", "City flat", "home", 1_500, 1, 0, 0, "🏢"),
        LifeItem("house", "Family house", "home", 9_000, 2, 0, 1, "🏡"),
        LifeItem("villa", "Villa by the sea", "home", 30_000, 3, 0, 3, "🏝"),
        LifeItem("hatch", "First car", "car", 1_200, 1, 0, 0, "🚗"),
        LifeItem("sports", "Sports car", "car", 9_000, 1, 0, 2, "🏎"),
        LifeItem("cafe", "Corner café", "business", 6_000, 0, 90, 0, "☕"),
        LifeItem("gym", "Fitness club", "business", 15_000, 0, 320, 1, "🏋"),
        LifeItem("school", "Football school", "business", 40_000, 1, 700, 4, "⚽"),
    )

    val LEGENDS = listOf(
        Legend("Ravel Okonta", "NGA", 512, 690, 14, 3),
        Legend("Tomás Viera", "ARG", 468, 712, 17, 4),
        Legend("Henrik Aalto", "SWE", 401, 655, 11, 1),
        Legend("Kenji Morimoto", "JPN", 298, 640, 9, 1),
        Legend("Luca Brandini", "ITA", 352, 701, 19, 2),
        Legend("Davi Monteiro", "BRA", 433, 598, 12, 3),
        Legend("Marcel Duvant", "FRA", 276, 742, 21, 1),
        Legend("Selim Arslanlı", "TUR", 260, 610, 10, 0),
        Legend("Owen Hartley", "ENG", 318, 677, 13, 1),
        Legend("Bui Quang Huy", "VNM", 205, 560, 8, 0),
        Legend("Andrés Calvo", "ESP", 241, 720, 18, 2),
        Legend("Jonas Brück", "GER", 189, 705, 22, 1),
    )

    val ACHIEVEMENTS = listOf(
        Achievement("first_goal", "Off the mark", "Score your first goal", { it.history.sumOf { h -> h.goals } + it.season.stats.goals >= 1 }),
        Achievement("hat_trick", "Hat-trick hero", "Score three in one match", { it.lastReport?.let { r -> r.goals >= 3 } == true }),
        Achievement("goals50", "Fifty", "Score 50 career goals", { careerGoals(it) >= 50 }),
        Achievement("goals100", "Centurion", "Score 100 career goals", { careerGoals(it) >= 100 }),
        Achievement("goals250", "Goal machine", "Score 250 career goals", { careerGoals(it) >= 250 }),
        Achievement("assists50", "Playmaker", "Make 50 career assists", { it.history.sumOf { h -> h.assists } + it.season.stats.assists >= 50 }),
        Achievement("starter", "First name on the sheet", "Become a regular starter", { it.history.any { h -> h.role == SquadRole.STARTER } }),
        Achievement("captain", "Armband", "Captain your club", { it.captain }),
        Achievement("top_flight", "The big time", "Reach a top division", { it.clubTier[it.player.clubId] == 1 }),
        Achievement("abroad", "Passport stamped", "Play for a club abroad", { it.history.map { h -> h.clubId.substringBefore('_') }.distinct().size > 1 }),
        Achievement("league", "Champion", "Win a league title", { it.trophies.any { t -> t.kind == "league" } }),
        Achievement("cup", "Cup run", "Lift a cup", { it.trophies.any { t -> t.kind == "cup" } }),
        Achievement("caps", "Called up", "Play for your country", { it.natCaps >= 1 }),
        Achievement("caps25", "Veteran of your country", "Win 25 caps", { it.natCaps >= 25 }),
        Achievement("nations", "Nation's hero", "Win a nations tournament", { it.trophies.any { t -> t.kind == "nations" } }),
        Achievement("gala3", "On the podium", "Finish top three at the Golden Pitch", { it.lastGalaRank in 1..3 }),
        Achievement("gala1", "Best in the world", "Win the Golden Pitch", { it.trophies.any { t -> t.name.startsWith(Tr.t("Golden Pitch")) } }),
        Achievement("sponsor", "Brand deal", "Sign a sponsor", { it.sponsor != null }),
        Achievement("villa", "Sea view", "Buy the villa", { "villa" in it.owned }),
        Achievement("business", "Investor", "Own a business", { it.owned.any { id -> LIFE.firstOrNull { l -> l.id == id }?.kind == "business" } }),
        Achievement("legend10", "Top ten all time", "Enter the top 10 of the all-time ranking", { legendRank(it) <= 10 }),
        Achievement("legend1", "The greatest", "Top the all-time ranking", { legendRank(it) == 1 }),
    )

    fun careerGoals(s: GameState) = s.history.sumOf { it.goals } + s.season.stats.goals

    /** Your all-time score on the same scale as the legends. */
    fun myScore(s: GameState): Int {
        val goals = careerGoals(s); val apps = s.history.sumOf { it.apps } + s.season.stats.apps
        val titles = s.trophies.count { it.isTitle }
        val galas = s.trophies.count { it.kind == "gala" || it.kind == "award" && it.name.startsWith(Tr.t("Golden Pitch")) }
        return goals + apps / 4 + titles * 12 + galas * 40
    }

    /** 1-based rank among the legends plus you. */
    fun legendRank(s: GameState): Int { val me = myScore(s); return LEGENDS.count { it.score > me } + 1 }

    /** Three targets for the season, fitting the position and the squad role. */
    fun ensureObjectives(engine: CareerEngine, s: GameState) {
        if (s.objectivesSeason == s.season.number && s.objectives.isNotEmpty()) return
        s.objectives.clear(); s.objectivesSeason = s.season.number
        val weeks = engine.weeksPerSeason
        val role = engine.rules.role(s)
        val k = when (role) { SquadRole.STARTER -> 1.0; SquadRole.ROTATION -> 0.65; SquadRole.BENCH -> 0.35 }
        val level = engine.levelOf(s, s.player.clubId)
        val reward = (when (level) { 1 -> 1800; 2 -> 1000; 3 -> 600; 4 -> 350; else -> 200 }).toInt()
        val apps = (weeks * k * 0.8).roundToInt().coerceAtLeast(3)
        // a starter is never asked just to play; a name is asked for a higher rating
        val third = if (role == SquadRole.STARTER) Objective("wins", (weeks * 0.5).roundToInt(), reward / 2) else Objective("apps", apps, reward / 2)
        val ratingTarget = if (s.player.reputation >= 80) 74 else 70
        s.objectives += when (s.player.position) {
            Position.STRIKER -> listOf(Objective("goals", (weeks * k * 0.75).roundToInt().coerceAtLeast(2), reward), Objective("rating", ratingTarget, reward / 2), third)
            Position.WINGER -> listOf(Objective("goals", (weeks * k * 0.45).roundToInt().coerceAtLeast(2), reward), Objective("assists", (weeks * k * 0.35).roundToInt().coerceAtLeast(2), reward), third)
            Position.MIDFIELDER -> listOf(Objective("assists", (weeks * k * 0.45).roundToInt().coerceAtLeast(2), reward), Objective("rating", ratingTarget, reward / 2), Objective("wins", (weeks * 0.45).roundToInt(), reward))
            Position.DEFENDER -> listOf(Objective("wins", (weeks * 0.45).roundToInt(), reward), Objective("rating", ratingTarget, reward / 2), if (role == SquadRole.STARTER) Objective("apps", weeks - 1, reward / 2) else Objective("apps", apps, reward / 2))
        }
    }

    private fun progress(s: GameState, o: Objective): Int {
        val st = s.season.stats
        return when (o.kind) {
            "goals" -> st.leagueGoals
            "assists" -> st.assists
            "wins" -> st.wins
            "rating" -> if (st.apps >= 5) (st.avgRating * 10).roundToInt() else 0
            else -> st.apps
        }
    }

    fun progressText(s: GameState, o: Objective): String =
        if (o.kind == "rating") (if (s.season.stats.apps >= 5) "%.1f".format(s.season.stats.avgRating) else "–") + " / " + "%.1f".format(o.target / 10.0)
        else "${progress(s, o).coerceAtMost(o.target)} / ${o.target}"

    fun progressFraction(s: GameState, o: Objective): Float = (progress(s, o).toFloat() / o.target).coerceIn(0f, 1f)

    /** After every match: objectives met pay out at once; new achievements are announced on the phone. */
    fun afterMatch(engine: CareerEngine, s: GameState) {
        ensureObjectives(engine, s)
        for (o in s.objectives) if (!o.done && progress(s, o) >= o.target) {
            o.done = true
            engine.credit(s, TxKind.MATCH_BONUS, o.reward.toLong(), Tr.t("Season objective"))
            engine.phone(s, Tr.t("Coach"), Tr.f("Objective done: {0}. +{1} coins.", o.label, o.reward))
        }
        checkAchievements(engine, s)
    }

    fun checkAchievements(engine: CareerEngine, s: GameState) {
        val before = legendRankCache[s.careerId]
        for (a in ACHIEVEMENTS) if (a.id !in s.achievements && runCatching { a.test(s) }.getOrDefault(false)) {
            s.achievements += a.id
            engine.phone(s, Tr.t("Achievement"), a.name + " · " + a.desc)
        }
        val now = legendRank(s)
        if (before != null && now < before && now <= LEGENDS.size) {
            val passed = LEGENDS.sortedByDescending { it.score }.getOrNull(now - 1)
            if (passed != null) engine.phone(s, Tr.t("Fans"), Tr.f("You just passed {0} in the all-time ranking. Now number {1}.", passed.name, now))
        }
        legendRankCache[s.careerId] = now
    }
    private val legendRankCache = mutableMapOf<String, Int>()

    fun buyLife(engine: CareerEngine, s: GameState, id: String): ActionResult {
        if (!engine.canShop(s)) return ActionResult.rejected(Tr.t("Finish the current decision first"))
        val item = LIFE.firstOrNull { it.id == id } ?: return ActionResult.rejected(Tr.t("Unknown item"))
        if (id in s.owned) return ActionResult.rejected(Tr.t("Already yours"))
        if (s.player.coins < item.price) return ActionResult.rejected(Tr.f("Need {0} more coins", item.price - s.player.coins))
        engine.debit(s, TxKind.UPGRADE, item.price, item.name)
        s.owned += id
        s.player.reputation = engine.cappedRep(s, s.player.reputation, item.rep)
        s.player.morale = (s.player.morale + 6).coerceAtMost(100)
        checkAchievements(engine, s)
        return ActionResult.ok(Tr.f("{0} is yours", item.name))
    }

    /** Weekly: homes and cars lift morale a little, businesses pay out. */
    fun weekly(engine: CareerEngine, s: GameState) {
        var morale = 0; var income = 0
        for (id in s.owned) LIFE.firstOrNull { it.id == id }?.let { morale += it.weeklyMorale; income += it.weeklyIncome }
        // only the best home and car count
        morale = minOf(morale, 4)
        if (morale > 0 && s.player.morale < 85) s.player.morale = (s.player.morale + morale).coerceAtMost(85)
        if (income > 0) engine.credit(s, TxKind.SPONSOR, income.toLong(), Tr.t("Business income"))
    }
}
