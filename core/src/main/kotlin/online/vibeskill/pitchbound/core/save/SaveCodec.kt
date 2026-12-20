package online.vibeskill.pitchbound.core.save

import online.vibeskill.pitchbound.core.engine.CareerEngine
import online.vibeskill.pitchbound.core.json.*
import online.vibeskill.pitchbound.core.model.*

/**
 * Versioned save format.
 *  v1: first prototype format: "money" instead of "coins", no facilities, no reward claims, no interest.
 *  v2: current.
 * Older saves are migrated step by step on load; saves from a newer version are refused rather than guessed.
 */
object SaveCodec {
    const val CURRENT = CareerEngine.SAVE_VERSION

    fun encode(s: GameState): String = Json.write(toMap(s))

    fun decode(text: String): GameState {
        var m = Json.parseObject(text)
        val v = m.intOr("version", 1)
        if (v > CURRENT) throw SaveException("Save is from a newer version ($v) of the game")
        if (v < 1) throw SaveException("Unknown save version $v")
        if (v == 1) m = migrateV1toV2(m)
        return try { fromMap(m) } catch (e: JsonException) { throw SaveException("Corrupt save: ${e.message}") }
            catch (e: IllegalArgumentException) { throw SaveException("Corrupt save: ${e.message}") }
            catch (e: NoSuchElementException) { throw SaveException("Corrupt save: ${e.message}") }
    }

    @Suppress("UNCHECKED_CAST")
    fun migrateV1toV2(old: Map<String, Any?>): Map<String, Any?> {
        val m = LinkedHashMap(old)
        val p = LinkedHashMap(old.obj("player"))
        p["coins"] = p.remove("money") ?: 0L
        p.putIfAbsent("facilities", emptyList<String>())
        p.putIfAbsent("interest", 10L)
        m["player"] = p
        m.putIfAbsent("rewardClaims", emptyList<String>())
        m.putIfAbsent("hall", emptyList<Any?>())
        m["version"] = 2L
        return m
    }

    // ---- encode ------------------------------------------------------------------------

    private fun toMap(s: GameState): Map<String, Any?> = linkedMapOf(
        "version" to CURRENT,
        "careerId" to s.careerId,
        "seed" to s.seed,
        "rngState" to s.rngState,
        "phase" to s.phase.name,
        "week" to s.week,
        "totalWeeks" to s.totalWeeks,
        "player" to player(s.player),
        "season" to season(s.season),
        "clubTier" to s.clubTier.toSortedMap(),
        "clubStrength" to s.clubStrength.toSortedMap(),
        "history" to s.history.map(::record),
        "hall" to s.hall.map(::summary),
        "transactions" to s.transactions.map { linkedMapOf("seq" to it.seq, "season" to it.season, "week" to it.week, "kind" to it.kind.name, "amount" to it.amount, "note" to it.note) },
        "txSeq" to s.txSeq,
        "rewardClaims" to s.rewardClaims.sorted(),
        "pendingTraining" to s.pendingTraining?.let { linkedMapOf("kind" to it.kind.name, "attr" to it.attr?.name, "drill" to it.drill) },
        "lastTrainingNote" to s.lastTrainingNote,
        "lastReport" to s.lastReport?.let(::report),
        "activeEvent" to s.activeEvent?.let { e ->
            linkedMapOf("eventId" to e.eventId, "speaker" to e.speaker, "text" to e.text,
                "choices" to e.choices.map { linkedMapOf("id" to it.id, "label" to it.label, "preview" to it.preview) },
                "chosenId" to e.chosenId, "outcome" to e.outcome)
        },
        "eventLastWeek" to s.eventLastWeek.toSortedMap(),
        "eventCount" to s.eventCount.toSortedMap(),
        "offers" to s.offers.map { linkedMapOf("id" to it.id, "clubId" to it.clubId, "tier" to it.tier, "wage" to it.wage, "signingBonus" to it.signingBonus, "role" to it.role.name, "isRenewal" to it.isRenewal, "note" to it.note,
            "years" to it.years, "goalBonus" to it.goalBonus, "fee" to it.fee, "loan" to it.loan, "negotiated" to it.negotiated, "stay" to it.stay) },
        "contractYears" to s.contractYears, "goalBonus" to s.goalBonus, "loanFrom" to s.loanFrom, "seasonsAtClub" to s.seasonsAtClub, "captain" to s.captain,
        "inbox" to s.inbox.map { listOf(it.season, it.week, it.from, it.text) },
        "sponsor" to s.sponsor, "boots" to s.boots.sorted(), "bootsOn" to s.bootsOn, "lastGalaRank" to s.lastGalaRank,
        "objectives" to s.objectives.map { listOf(it.kind, it.target, it.reward, it.done) }, "objectivesSeason" to s.objectivesSeason,
        "achievements" to s.achievements.sorted(), "owned" to s.owned.sorted(),
        "seasonEnd" to s.seasonEnd?.let { se ->
            linkedMapOf("record" to record(se.record), "tables" to se.tables.mapKeys { it.key.toString() }, "promoted" to se.promoted, "relegated" to se.relegated, "reputationChange" to se.reputationChange)
        },
        "peakOverall" to s.peakOverall,
        "tutorialStep" to s.tutorialStep,
        "firstMomentPending" to s.firstMomentPending,
        "clubNames" to s.clubNames.toSortedMap(),
        "fullMatch" to s.fullMatch,
        "difficulty" to s.difficulty,
        "coachTrust" to s.coachTrust, "squadBond" to s.squadBond, "fans" to s.fans,
        "nation" to s.nation,
        "cupTie" to s.cupTie,
        "natCaps" to s.natCaps, "natGoals" to s.natGoals,
        "lastChampions" to s.lastChampions.sorted(),
        "trophies" to s.trophies.map { linkedMapOf("name" to it.name, "year" to it.year, "team" to it.team, "kind" to it.kind) },
        "cups" to s.cups.map { c -> linkedMapOf("id" to c.id, "kind" to c.kind, "name" to c.name, "year" to c.year, "weeks" to c.weeks, "winner" to c.winner, "playerApps" to c.playerApps,
            "groups" to c.groups, "rounds" to c.rounds.map { r -> r.map { listOf(it.home, it.away, it.hg, it.ag, it.winner, it.pens) } }) },
    )

    private fun player(p: Player) = linkedMapOf(
        "name" to p.name, "position" to p.position.name, "age" to p.age,
        "attrs" to Attr.entries.associate { it.name to p[it] },
        "progress" to Attr.entries.associate { it.name to p.trainingProgress[it.ordinal] },
        "morale" to p.morale, "fitness" to p.fitness, "reputation" to p.reputation, "interest" to p.interest,
        "coins" to p.coins, "clubId" to p.clubId, "wage" to p.wage, "facilities" to p.facilities.map { it.name }.sorted(),
        "skin" to p.look.skin, "hair" to p.look.hair, "style" to p.look.style,
    )

    private fun season(se: Season) = linkedMapOf(
        "number" to se.number, "year" to se.year,
        "divisions" to se.divisions.mapKeys { it.key.toString() },
        "fixtures" to se.fixtures.mapKeys { it.key.toString() }.mapValues { (_, l) -> l.map { listOf(it.week, it.homeId, it.awayId, it.homeGoals, it.awayGoals) } },
        "stats" to linkedMapOf("apps" to se.stats.apps, "goals" to se.stats.goals, "assists" to se.stats.assists, "ratingSum" to se.stats.ratingSum, "kmWon" to se.stats.keyMomentsWon, "kmTried" to se.stats.keyMomentsTried,
            "w" to se.stats.wins, "d" to se.stats.draws, "l" to se.stats.losses, "ratings" to se.stats.ratings, "leagueGoals" to se.stats.leagueGoals),
    )

    private fun record(r: SeasonRecord) = linkedMapOf(
        "number" to r.number, "year" to r.year, "age" to r.age, "clubId" to r.clubId, "clubName" to r.clubName, "tier" to r.tier,
        "role" to r.role.name, "apps" to r.apps, "goals" to r.goals, "assists" to r.assists, "avgRating" to r.avgRating, "leaguePos" to r.leaguePos, "honours" to r.honours,
    )

    private fun summary(c: CareerSummary) = linkedMapOf(
        "careerId" to c.careerId, "name" to c.name, "position" to c.position.name, "seasons" to c.seasons, "apps" to c.apps, "goals" to c.goals,
        "assists" to c.assists, "peakOverall" to c.peakOverall, "bestTier" to c.bestTier, "honours" to c.honours, "clubs" to c.clubs,
    )

    private fun report(r: MatchReport) = linkedMapOf(
        "season" to r.season, "week" to r.week, "comp" to r.comp, "opponentId" to r.opponentId, "home" to r.home, "goalsFor" to r.goalsFor, "goalsAgainst" to r.goalsAgainst,
        "played" to r.played, "minutes" to r.minutes, "rating" to r.rating, "goals" to r.goals, "assists" to r.assists,
        "keyMoment" to r.keyMoment?.let { k -> linkedMapOf("scenarioId" to k.scenarioId, "text" to k.text, "minute" to k.minute, "options" to k.options.map { linkedMapOf("id" to it.id, "label" to it.label, "attrs" to it.attrs.map { a -> a.name }, "odds" to it.odds, "assist" to it.assist) }) },
        "moments" to r.moments.map { linkedMapOf("minute" to it.minute, "scenarioId" to it.scenarioId, "optionId" to it.optionId, "optionLabel" to it.optionLabel, "odds" to it.odds, "scored" to it.scored, "text" to it.text, "assist" to it.assist, "defensive" to it.defensive, "retaken" to it.retaken) },
        "queue" to r.queue.map { listOf(it.first, it.second) },
        "ticker" to r.ticker.map { listOf(it.minute, it.forUs) },
        "keyMomentResult" to r.keyMomentResult?.let { linkedMapOf("optionId" to it.optionId, "optionLabel" to it.optionLabel, "odds" to it.odds, "scored" to it.scored, "text" to it.text) },
        "wage" to r.wage, "bonus" to r.bonus, "rewardToken" to r.rewardToken, "rewardClaimed" to r.rewardClaimed, "headline" to r.headline,
    )

    // ---- decode ------------------------------------------------------------------------

    @Suppress("UNCHECKED_CAST")
    private fun fromMap(m: Map<String, Any?>): GameState {
        val p = m.obj("player").let { pm ->
            val pl = Player(pm.str("name"), Position.valueOf(pm.str("position")), pm.int("age"))
            val attrs = pm.obj("attrs"); val prog = pm.objOrNull("progress") ?: emptyMap()
            Attr.entries.forEach { pl[it] = attrs.int(it.name); pl.trainingProgress[it.ordinal] = prog.dblOr(it.name, 0.0) }
            pl.look = Look(pm.intOr("skin", -1), pm.intOr("hair", -1), pm.intOr("style", 0))
            pl.morale = pm.int("morale"); pl.fitness = pm.int("fitness"); pl.reputation = pm.int("reputation"); pl.interest = pm.intOr("interest", 10)
            pl.coins = pm.long("coins"); pl.clubId = pm.str("clubId"); pl.wage = pm.int("wage")
            pl.facilities += pm.strList("facilities").map { Facility.valueOf(it) }
            pl
        }
        val se = m.obj("season").let { sm ->
            val st = SeasonStats()
            sm.objOrNull("stats")?.let { x ->
                st.apps = x.int("apps"); st.goals = x.int("goals"); st.assists = x.int("assists"); st.ratingSum = x.dbl("ratingSum")
                st.keyMomentsWon = x.intOr("kmWon", 0); st.keyMomentsTried = x.intOr("kmTried", 0)
                st.wins = x.intOr("w", 0); st.draws = x.intOr("d", 0); st.losses = x.intOr("l", 0); st.leagueGoals = x.intOr("leagueGoals", 0)
                (x["ratings"] as? List<*>)?.forEach { st.ratings += (it as Number).toDouble() }
            }
            Season(
                sm.int("number"), sm.int("year"),
                sm.obj("divisions").mapKeys { it.key.toInt() }.mapValues { (_, v) -> (v as List<*>).map { it as String } },
                sm.obj("fixtures").mapKeys { it.key.toInt() }.mapValues { (_, v) ->
                    (v as List<*>).map { f -> val l = f as List<*>; Fixture((l[0] as Number).toInt(), l[1] as String, l[2] as String, (l[3] as Number?)?.toInt(), (l[4] as Number?)?.toInt()) }
                },
                st,
            )
        }
        val s = GameState(
            version = CURRENT, careerId = m.str("careerId"), seed = m.long("seed"), rngState = m.long("rngState"),
            player = p, season = se, phase = Phase.valueOf(m.str("phase")), week = m.int("week"), totalWeeks = m.int("totalWeeks"),
            clubTier = m.obj("clubTier").mapValues { (it.value as Number).toInt() }.toMutableMap(),
            clubStrength = m.obj("clubStrength").mapValues { (it.value as Number).toInt() }.toMutableMap(),
        )
        s.history += m.objList("history").map(::recordFrom)
        s.hall += m.objList("hall").map { c ->
            CareerSummary(c.str("careerId"), c.str("name"), Position.valueOf(c.str("position")), c.int("seasons"), c.int("apps"), c.int("goals"),
                c.int("assists"), c.int("peakOverall"), c.int("bestTier"), c.strList("honours"), c.strList("clubs"))
        }
        s.transactions += m.objList("transactions").map { EconomyTransaction(it.long("seq"), it.int("season"), it.int("week"), TxKind.valueOf(it.str("kind")), it.long("amount"), it.str("note")) }
        s.txSeq = m.long("txSeq")
        s.rewardClaims += m.strList("rewardClaims")
        s.pendingTraining = m.objOrNull("pendingTraining")?.let { TrainingChoice(TrainingKind.valueOf(it.str("kind")), it.strOrNull("attr")?.let { a -> Attr.valueOf(a) }, it.intOr("drill", 0)) }
        s.lastTrainingNote = m.strOrNull("lastTrainingNote") ?: ""
        s.lastReport = m.objOrNull("lastReport")?.let(::reportFrom)
        s.activeEvent = m.objOrNull("activeEvent")?.let { e ->
            ActiveEvent(e.str("eventId"), e.str("speaker"), e.str("text"), e.objList("choices").map { EventChoiceView(it.str("id"), it.str("label"), it.str("preview")) }, e.strOrNull("chosenId"), e.strOrNull("outcome"))
        }
        m.objOrNull("eventLastWeek")?.forEach { (k, v) -> s.eventLastWeek[k] = (v as Number).toInt() }
        m.objOrNull("eventCount")?.forEach { (k, v) -> s.eventCount[k] = (v as Number).toInt() }
        s.offers = m.objList("offers").map { TransferOffer(it.str("id"), it.str("clubId"), it.int("tier"), it.int("wage"), it.int("signingBonus"), SquadRole.valueOf(it.str("role")), it.bool("isRenewal"), it.str("note"),
            it.intOr("years", 2), it.intOr("goalBonus", 0), (it["fee"] as? Number)?.toLong() ?: 0L, it.boolOr("loan", false), it.boolOr("negotiated", false), it.boolOr("stay", false)) }
        s.contractYears = m.intOr("contractYears", 2); s.goalBonus = m.intOr("goalBonus", 0); s.loanFrom = m.strOrNull("loanFrom")
        s.seasonsAtClub = m.intOr("seasonsAtClub", 0); s.captain = m.boolOr("captain", false)
        (m["inbox"] as? List<*>)?.forEach { x -> val l = x as List<*>; s.inbox += PhoneMsg((l[0] as Number).toInt(), (l[1] as Number).toInt(), l[2] as String, l[3] as String) }
        s.sponsor = m.strOrNull("sponsor"); s.boots += m.strList("boots"); s.bootsOn = m.strOrNull("bootsOn"); s.lastGalaRank = m.intOr("lastGalaRank", 0)
        (m["objectives"] as? List<*>)?.forEach { o -> val l = o as List<*>
            s.objectives += online.vibeskill.pitchbound.core.engine.Objective(l[0] as String, (l[1] as Number).toInt(), (l[2] as Number).toInt(), l[3] as Boolean) }
        s.objectivesSeason = m.intOr("objectivesSeason", 0)
        s.achievements += m.strList("achievements"); s.owned += m.strList("owned")
        s.seasonEnd = m.objOrNull("seasonEnd")?.let { x ->
            SeasonEndSummary(recordFrom(x.obj("record")), x.obj("tables").mapKeys { it.key.toInt() }.mapValues { (_, v) -> (v as List<*>).map { it as String } },
                x.strList("promoted"), x.strList("relegated"), x.int("reputationChange"))
        }
        s.peakOverall = m.intOr("peakOverall", 0)
        s.tutorialStep = m.intOr("tutorialStep", 3)
        s.firstMomentPending = m.boolOr("firstMomentPending", false)
        m.objOrNull("clubNames")?.forEach { (k, v) -> s.clubNames[k] = v as String }
        s.fullMatch = m.boolOr("fullMatch", false)
        s.difficulty = (m["difficulty"] as? Number)?.toInt() ?: 1
        s.coachTrust = (m["coachTrust"] as? Number)?.toInt() ?: 50
        s.squadBond = (m["squadBond"] as? Number)?.toInt() ?: 50
        s.fans = (m["fans"] as? Number)?.toInt() ?: 50
        s.nation = m.strOrNull("nation") ?: ""
        s.cupTie = m.strOrNull("cupTie")
        s.natCaps = m.intOr("natCaps", 0); s.natGoals = m.intOr("natGoals", 0)
        s.lastChampions += m.strList("lastChampions")
        s.trophies += m.objList("trophies").map { Trophy(it.str("name"), it.int("year"), it.str("team"), it.str("kind")) }
        s.cups += m.objList("cups").map { c ->
            Cup(c.str("id"), c.str("kind"), c.str("name"), c.int("year"),
                (c["rounds"] as List<*>).map { r -> (r as List<*>).map { x -> val l = x as List<*>
                    Tie(l[0] as String, l[1] as String, (l[2] as Number?)?.toInt(), (l[3] as Number?)?.toInt(), l[4] as String?, l[5] as Boolean) }.toMutableList() }.toMutableList(),
                (c["weeks"] as List<*>).map { (it as Number).toInt() }.toMutableList(),
                (c["groups"] as List<*>).map { g -> (g as List<*>).map { it as String } }.toMutableList(),
                c.strOrNull("winner"), c.intOr("playerApps", 1))
        }
        validate(s)
        return s
    }

    private fun recordFrom(r: Map<String, Any?>) = SeasonRecord(
        r.int("number"), r.int("year"), r.int("age"), r.str("clubId"), r.str("clubName"), r.int("tier"), SquadRole.valueOf(r.str("role")),
        r.int("apps"), r.int("goals"), r.int("assists"), r.dbl("avgRating"), r.int("leaguePos"), r.strList("honours"),
    )

    @Suppress("UNCHECKED_CAST")
    private fun reportFrom(r: Map<String, Any?>) = MatchReport(
        r.int("season"), r.int("week"), r.str("opponentId"), r.bool("home"), r.int("goalsFor"), r.int("goalsAgainst"), r.bool("played"),
        r.int("minutes"), r.dbl("rating"), r.int("goals"), r.int("assists"), comp = r.strOrNull("comp") ?: "league",
        keyMoment = r.objOrNull("keyMoment")?.let { k -> KeyMoment(k.str("scenarioId"), k.str("text"), k.objList("options").map { KeyMomentOption(it.str("id"), it.str("label"), it.strList("attrs").map { a -> Attr.valueOf(a) }, it.dbl("odds"), it.boolOr("assist", false)) }, k.intOr("minute", 0)) },
        keyMomentResult = r.objOrNull("keyMomentResult")?.let { KeyMomentResult(it.str("optionId"), it.str("optionLabel"), it.dbl("odds"), it.bool("scored"), it.str("text")) },
        wage = r.intOr("wage", 0), bonus = r.intOr("bonus", 0), rewardToken = r.strOrNull("rewardToken"), rewardClaimed = r.boolOr("rewardClaimed", false), headline = r.strOrNull("headline") ?: "",
    ).also { rep ->
        (r["moments"] as? List<*>)?.forEach { x -> val m = x as Map<String, Any?>
            rep.moments += MomentPlay(m.int("minute"), m.str("scenarioId"), m.str("optionId"), m.str("optionLabel"), m.dbl("odds"), m.bool("scored"), m.str("text"), m.bool("assist"), m.bool("defensive"), m.boolOr("retaken", false)) }
        (r["queue"] as? List<*>)?.forEach { x -> val l = x as List<*>; rep.queue += (l[0] as String) to (l[1] as Number).toInt() }
        (r["ticker"] as? List<*>)?.forEach { x -> val l = x as List<*>; rep.ticker += TickerEvent((l[0] as Number).toInt(), l[1] as Boolean) }
    }

    /** Structural checks so a damaged save fails loudly instead of producing a broken career. */
    private fun validate(s: GameState) {
        if (s.player.clubId !in s.clubTier) throw SaveException("Player's club is missing")
        val tier = s.clubTier.getValue(s.player.clubId)
        val div = s.season.divisions[tier] ?: throw SaveException("Division $tier missing")
        val summer = s.cupTie?.startsWith("nations") == true
        if (s.player.clubId !in div && s.phase != Phase.SEASON_END && s.phase != Phase.RETIRED && !summer) throw SaveException("Player's club not in its division")
        if (s.phase == Phase.KEY_MOMENT && s.lastReport?.keyMoment == null) throw SaveException("Key moment state missing")
        if ((s.phase == Phase.EVENT || s.phase == Phase.EVENT_OUTCOME) && s.activeEvent == null) throw SaveException("Event state missing")
        if (s.phase == Phase.SEASON_END && s.offers.isEmpty()) throw SaveException("Transfer offers missing")
        if (s.player.coins < 0) throw SaveException("Negative coins")
    }
}

class SaveException(msg: String) : RuntimeException(msg)
