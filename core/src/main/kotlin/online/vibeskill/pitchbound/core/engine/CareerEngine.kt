package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.i18n.Tr

import online.vibeskill.pitchbound.core.Rng
import online.vibeskill.pitchbound.core.data.EventDef
import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.model.*
import kotlin.math.roundToInt

class ActionResult private constructor(val ok: Boolean, val message: String) {
    companion object {
        fun ok(msg: String = "") = ActionResult(true, msg)
        fun rejected(msg: String) = ActionResult(false, msg)
    }
}

sealed class RewardResult {
    data class Granted(val coins: Int) : RewardResult()
    object AlreadyClaimed : RewardResult()
    object NotAvailable : RewardResult()
}

/** Every action a player can take, used by the UI and by the simulation tests. */
sealed class Action {
    data class Train(val choice: TrainingChoice) : Action()
    object PlayMatch : Action()
    /** [aim] is the player's aim quality from the drag-to-aim view: -1 (way off) .. 0 (no aim) .. 1 (perfect corner). */
    data class KeyMomentChoice(val optionId: String, val aim: Double = 0.0) : Action()
    object ContinueAfterMatch : Action()
    data class EventChoice(val choiceId: String) : Action()
    object ContinueAfterEvent : Action()
    data class AcceptOffer(val offerId: String) : Action()
    data class BuyAttr(val attr: Attr) : Action()
    data class BuyFacility(val facility: Facility) : Action()
    /** Push for better terms on a contract offer (once per offer; the club may walk away). */
    data class Negotiate(val offerId: String) : Action()
    data class BuyBoots(val id: String) : Action()
    data class WearBoots(val id: String) : Action()
    data class SignSponsor(val id: String) : Action()
    /** Buy a home, a car or a business (Extras.LIFE). */
    data class BuyLife(val id: String) : Action()
}

/**
 * Deterministic career rules. All randomness comes from the Rng whose state is stored in
 * [GameState.rngState], so a saved game resumes exactly and tests are reproducible.
 * The engine knows nothing about UI, ads or storage.
 */
class CareerEngine(val data: GameData) {
    val rules = Rules(data)
    val comps = Competitions(data, rules)
    private val t = data.tuning
    val weeksPerSeason = rules.weeksPerSeason()

    private inline fun <T> withRng(s: GameState, block: (Rng) -> T): T {
        val rng = Rng(s.rngState)
        val out = block(rng)
        s.rngState = rng.state
        return out
    }

    // ---- setup --------------------------------------------------------------------------

    /** Clubs a new player can join: the bottom division of [countryId] (first country when not given). */
    fun startingClubs(seed: Long, count: Int = 3, countryId: String = data.countries.first().id): List<String> {
        val rng = Rng(seed xor 0x5EED)
        return data.clubs.filter { it.country == countryId && it.tier == data.bottomTier }.map { it.id }.shuffledWith(rng).take(count)
    }

    /** Points the shared name lookup at this career's renamed clubs. Call after loading a save. */
    fun attach(s: GameState) { rules.renamed = s.clubNames }

    /** Renames a club for this career (blank = back to the original name). */
    fun renameClub(s: GameState, clubId: String, name: String): ActionResult {
        if (clubId !in data.clubById) return ActionResult.rejected(Tr.t("Unknown club"))
        val clean = name.trim().replace(Regex("\\s+"), " ").take(28)
        if (clean.isEmpty()) s.clubNames.remove(clubId) else s.clubNames[clubId] = clean
        attach(s)
        return ActionResult.ok(Tr.f("Renamed to {0}", rules.clubName(clubId)))
    }

    /**
     * [quickStart] (1.0.0 onboarding): skip the first training week and go straight to matchday, where the
     * first match always gives the player a key moment. Old saves and tests use the classic start.
     */
    fun newCareer(name: String, position: Position, clubId: String, seed: Long, hall: List<CareerSummary> = emptyList(), quickStart: Boolean = false): GameState {
        require(data.clubById.containsKey(clubId)) { Tr.f("Unknown club {0}", clubId) }
        val rng = Rng(seed)
        val p = Player(name.trim().ifEmpty { Tr.t("Rookie") }.take(24), position, t.startAge)
        val base = t.startAttrs.getValue(position)
        for (a in Attr.entries) p[a] = (base.getValue(a) + rng.nextInt(5) - 2).coerceIn(1, t.attrMax)
        p.clubId = clubId
        val clubTier = data.clubs.associate { it.id to it.tier }.toMutableMap()
        val clubStrength = data.clubs.associate { it.id to it.strength }.toMutableMap()
        val season = buildSeason(1, t.startYear, clubTier, rules.countryOf(clubId), rng)
        val s = GameState(
            version = SAVE_VERSION, careerId = "c" + java.lang.Long.toHexString(seed), seed = seed, rngState = rng.state,
            player = p, season = season, phase = Phase.TRAINING, week = 0,
            clubTier = clubTier, clubStrength = clubStrength,
        )
        s.hall.addAll(hall)
        s.nation = rules.countryOf(clubId)
        attach(s)
        withRng(s) { r -> comps.newSeasonCups(s, r) }
        p.wage = rules.baseWage(playerLevel(s), rules.role(s), false)
        s.peakOverall = rules.overall(p)
        if (quickStart) {
            s.phase = Phase.PRE_MATCH
            s.tutorialStep = 1
            s.firstMomentPending = true
        }
        return s
    }

    fun newCareerAfterRetirement(old: GameState, name: String, position: Position, clubId: String, seed: Long, quickStart: Boolean = false): GameState {
        val s = newCareer(name, position, clubId, seed, old.hall, quickStart)
        // legacy: the next player arrives with a known name. Scouts and coaches give a head start that grows with past careers.
        val l = legacy(old.hall)
        if (l > 0) {
            s.player.reputation = (s.player.reputation + l).coerceAtMost(100)
            for (a in Attr.entries) s.player[a] = (s.player[a] + l / 4).coerceIn(1, t.attrMax)
            s.peakOverall = rules.overall(s.player)
        }
        return s
    }

    /** Applies the playstyle picked at creation: +4 to one skill, −2 to another. */
    fun applyPlaystyle(s: GameState, style: Playstyle) {
        val p = s.player
        style.plus?.let { p[it] = (p[it] + 4).coerceIn(1, t.attrMax) }
        style.minus?.let { p[it] = (p[it] - 2).coerceIn(1, t.attrMax) }
        p.look = p.look.copy(style = style.ordinal)
        s.peakOverall = maxOf(s.peakOverall, rules.overall(p))
    }

    /** Teammates who like you make the run you asked for: a pass option gains or loses up to 5. */
    fun bondBias(s: GameState, assist: Boolean): Double = if (assist) (s.squadBond - 50) / 1000.0 else 0.0

    /** Legacy points from retired careers: 2 per honour, 1 per 40 goals, 3 for a peak of 85+, capped at 12. */
    fun legacy(hall: List<CareerSummary>): Int =
        hall.sumOf { it.honours.size * 2 + it.goals / 40 + if (it.peakOverall >= 85) 3 else 0 }.coerceAtMost(12)

    /** The starting club that gives a new player the most minutes (weakest squad), for the one-tap start. */
    fun quickStartClub(seed: Long, countryId: String = data.countries.first().id): String =
        startingClubs(seed, countryId = countryId).minBy { data.clubById.getValue(it).strength }

    /** The season's league programme is the player's country: its divisions, with promotion and relegation between them. */
    private fun buildSeason(number: Int, year: Int, clubTier: Map<String, Int>, countryId: String, rng: Rng): Season {
        val inCountry = data.clubsOf(countryId).map { it.id }.toSet()
        val divisions = data.tiers.associateWith { tier -> clubTier.filter { it.value == tier && it.key in inCountry }.keys.sorted() }
        val fixtures = divisions.mapValues { (_, ids) -> League.fixtures(ids, rng) }
        return Season(number, year, divisions, fixtures)
    }

    // ---- queries -----------------------------------------------------------------------

    /** The player's division (1..3) inside the current country. */
    fun playerTier(s: GameState) = s.clubTier.getValue(s.player.clubId)

    /** World level of the player's league (economy and reputation scale). */
    fun playerLevel(s: GameState) = levelOf(s, s.player.clubId)

    fun levelOf(s: GameState, clubId: String) = rules.level(clubId, s.clubTier.getValue(clubId))

    fun playerCountry(s: GameState) = rules.countryOf(s.player.clubId)

    fun playerLeagueName(s: GameState) = rules.leagueName(playerCountry(s), playerTier(s))

    /** What the player's next match is: the league fixture, a cup tie or a national-team match. */
    class MatchCtx(val comp: String, val home: String, val away: String, val us: String, val knockout: Boolean, val title: String)

    fun matchContext(s: GameState): MatchCtx? {
        s.cupTie?.let { ref ->
            val (cup, tie) = comps.tieOf(s, ref) ?: return null
            val round = ref.split(':')[1].toInt()
            val us = if (cup.kind == Competitions.NATIONS) Competitions.natId(s.nation) else s.player.clubId
            return MatchCtx(cup.id, tie.home, tie.away, us, round >= cup.groupStageRounds(), cup.name + " · " + comps.roundName(cup, round))
        }
        val fx = currentFixture(s) ?: return null
        return MatchCtx("league", fx.homeId, fx.awayId, s.player.clubId, false, playerLeagueName(s))
    }

    fun currentFixture(s: GameState): Fixture? =
        s.season.fixtures.getValue(playerTier(s)).firstOrNull { it.week == s.week && it.involves(s.player.clubId) }

    fun table(s: GameState, tier: Int = playerTier(s)) = League.table(s.season.divisions.getValue(tier), s.season.fixtures.getValue(tier))

    fun canShop(s: GameState) = s.phase in setOf(Phase.TRAINING, Phase.PRE_MATCH, Phase.POST_MATCH, Phase.SEASON_END)

    /** Quick match (3 moments) or full match (5 moments); takes effect from the next match. */
    fun setFullMatch(s: GameState, full: Boolean) { s.fullMatch = full }
    fun setDifficulty(s: GameState, level: Int) { s.difficulty = level.coerceIn(0, 2) }
    private fun difficultyBias(s: GameState) = when (s.difficulty) { 0 -> 0.08; 2 -> -0.08; else -> 0.0 }

    fun availableActions(s: GameState): List<Action> {
        val out = mutableListOf<Action>()
        when (s.phase) {
            Phase.TRAINING -> {
                Attr.entries.forEach { out += Action.Train(TrainingChoice.train(it)) }
                out += Action.Train(TrainingChoice.REST); out += Action.Train(TrainingChoice.SPONSOR)
            }
            Phase.PRE_MATCH -> out += Action.PlayMatch
            Phase.KEY_MOMENT -> s.lastReport?.keyMoment?.options?.forEach { out += Action.KeyMomentChoice(it.id) }
            Phase.POST_MATCH -> out += Action.ContinueAfterMatch
            Phase.EVENT -> s.activeEvent?.choices?.forEach { out += Action.EventChoice(it.id) }
            Phase.EVENT_OUTCOME -> out += Action.ContinueAfterEvent
            Phase.SEASON_END -> {
                s.offers.forEach { out += Action.AcceptOffer(it.id) }
                s.offers.filter { !it.negotiated && !it.stay }.forEach { out += Action.Negotiate(it.id) }
            }
            Phase.RETIRED -> {}
        }
        if (canShop(s)) {
            Attr.entries.filter { s.player[it] < t.attrMax && s.player.coins >= rules.attrCost(s.player[it]) }.forEach { out += Action.BuyAttr(it) }
            Facility.entries.filter { it !in s.player.facilities && s.player.coins >= rules.facilityCost(it) }.forEach { out += Action.BuyFacility(it) }
            Career.BOOTS.filter { it.id !in s.boots && s.player.coins >= it.price }.forEach { out += Action.BuyBoots(it.id) }
            s.boots.filter { it != s.bootsOn }.forEach { out += Action.WearBoots(it) }
            availableSponsors(s).forEach { out += Action.SignSponsor(it.id) }
        }
        return out
    }

    fun apply(s: GameState, a: Action): ActionResult = when (a) {
        is Action.Train -> train(s, a.choice)
        Action.PlayMatch -> playMatch(s)
        is Action.KeyMomentChoice -> resolveKeyMoment(s, a.optionId, a.aim)
        Action.ContinueAfterMatch -> continueAfterMatch(s)
        is Action.EventChoice -> chooseEventOption(s, a.choiceId)
        Action.ContinueAfterEvent -> continueAfterEvent(s)
        is Action.AcceptOffer -> acceptOffer(s, a.offerId)
        is Action.BuyAttr -> buyAttribute(s, a.attr)
        is Action.BuyFacility -> buyFacility(s, a.facility)
        is Action.Negotiate -> negotiate(s, a.offerId)
        is Action.BuyBoots -> buyBoots(s, a.id)
        is Action.BuyLife -> Extras.buyLife(this, s, a.id)
        is Action.WearBoots -> wearBoots(s, a.id)
        is Action.SignSponsor -> signSponsor(s, a.id)
    }

    // ---- weekly actions ----------------------------------------------------------------

    fun train(s: GameState, choice: TrainingChoice): ActionResult {
        if (s.phase != Phase.TRAINING) return ActionResult.rejected(Tr.t("Not training time"))
        val p = s.player
        val note: String = when (choice.kind) {
            TrainingKind.TRAIN -> {
                val a = choice.attr ?: return ActionResult.rejected(Tr.t("Pick an attribute"))
                val gain = rules.trainingGain(p) * (1 + 0.2 * choice.drill.coerceIn(0, 3))
                val before = p[a]
                addProgress(p, a, gain)
                p.fitness = (p.fitness - t.trainingFitnessCost).coerceIn(0, 100)
                val gained = p[a] - before
                if (gained > 0) Tr.f("{0} improved to {1}!", a.label, p[a]) else Tr.f("{0} training: {1}% to the next point.", a.label, (p.trainingProgress[a.ordinal] * 100).roundToInt())
            }
            TrainingKind.REST -> {
                p.fitness = (p.fitness + t.restFitness).coerceIn(0, 100)
                p.morale = (p.morale + t.restMorale).coerceIn(0, 100)
                Tr.f("Rested. Fitness {0}, morale {1}.", p.fitness, p.morale)
            }
            TrainingKind.SPONSOR -> {
                val c = rules.sponsorIncome(p)
                credit(s, TxKind.SPONSOR, c.toLong(), Tr.t("Sponsor appearance"))
                p.fitness = (p.fitness - t.sponsorFitnessCost).coerceIn(0, 100)
                Tr.f("Sponsor work paid {0} coins.", c)
            }
        }
        s.pendingTraining = choice
        s.lastTrainingNote = note
        if (s.tutorialStep == 0) s.tutorialStep = 1
        s.phase = Phase.PRE_MATCH
        return ActionResult.ok(note)
    }

    private fun addProgress(p: Player, a: Attr, gain: Double) {
        if (p[a] >= t.attrMax) { p.trainingProgress[a.ordinal] = 0.0; return }
        p.trainingProgress[a.ordinal] += gain
        while (p.trainingProgress[a.ordinal] >= 1.0 && p[a] < t.attrMax) {
            p.trainingProgress[a.ordinal] -= 1.0
            p[a] = p[a] + 1
        }
        if (p[a] >= t.attrMax) p.trainingProgress[a.ordinal] = 0.0
    }

    fun playMatch(s: GameState): ActionResult {
        if (s.phase != Phase.PRE_MATCH) return ActionResult.rejected(Tr.t("No match to play now"))
        val ctx = matchContext(s) ?: return ActionResult.rejected(Tr.t("No fixture this week"))
        val fx = currentFixture(s)
        val p = s.player
        val tier = playerTier(s)
        val home = ctx.home == ctx.us
        val oppId = if (home) ctx.away else ctx.home
        val own = comps.strengthOf(s, ctx.us)
        val opp = comps.strengthOf(s, oppId)
        val ovr = rules.overall(p)
        val role = if (ctx.comp.startsWith(Competitions.NATIONS)) rules.roleFor(ovr + rules.repEdge(p.reputation), own) else rules.roleFor(ovr + rules.repEdge(p.reputation) + rules.trustEdge(s.coachTrust), own)

        val firstMoment = s.firstMomentPending
        s.firstMomentPending = false
        val keyMoment = withRng(s) { rng ->
            // other league matches this week, every division (once, with the league match)
            if (ctx.comp == "league") for (tr in s.season.fixtures.keys) for (f in s.season.fixtures.getValue(tr)) {
                if (f.week != s.week || f.played || (tr == tier && f === fx)) continue
                val (h, a) = League.simulateScore(s.clubStrength.getValue(f.homeId).toDouble(), s.clubStrength.getValue(f.awayId).toDouble(), rng)
                f.homeGoals = h; f.awayGoals = a
            }
            val played = firstMoment || p.fitness >= 20 && when (role) {
                SquadRole.STARTER -> true
                SquadRole.ROTATION -> rng.chance(t.rotationPlayChance)
                SquadRole.BENCH -> rng.chance(t.benchPlayChance)
            }
            val minutes = if (!played) 0 else if (firstMoment) 90 else when (role) {
                SquadRole.STARTER -> if (p.fitness < 45) 70 else 90
                SquadRole.ROTATION -> 60 + rng.nextInt(31)
                SquadRole.BENCH -> 15 + rng.nextInt(20)
            }
            val share = minutes / 90.0
            val influence = if (played) (ovr - own) * 0.25 * share + (p.morale - 50) / 25.0 * share else 0.0
            val ownEff = own + influence
            val (hs, aw) = if (home) League.simulateScore(ownEff, opp.toDouble(), rng) else League.simulateScore(opp.toDouble(), ownEff, rng).let { it.first to it.second }
            var gf = if (home) hs else aw
            var ga = if (home) aw else hs

            // The player's moments for this match. They are part of the team's chances, so goals the simulation
            // already gave the team are thinned to keep scores realistic.
            val queue = if (!played) emptyList() else planMoments(s, role, minutes, firstMoment, rng)
            val attacking = queue.count { !data.keyMoments.byId.getValue(it.first).defensive }
            val defensive = queue.size - attacking
            val keepFor = (1.0 - t.momentThinning * attacking).coerceAtLeast(0.25)
            val keepAgainst = (1.0 - t.momentThinning * defensive).coerceAtLeast(0.35)
            gf = (0 until gf).count { rng.chance(keepFor) }
            ga = (0 until ga).count { rng.chance(keepAgainst) }
            // the debut is a tight game: they score once, the team scores none without you, so your moments decide it
            if (firstMoment) { gf = 0; ga = 1 }

            var goals = 0; var assists = 0
            if (played) repeat(gf) {
                val gp = (t.goalShare.getValue(p.position) * t.baseGoalShareFactor * p[Attr.SHOOTING] / 55.0 * share).coerceAtMost(0.4)
                val ap = (t.assistShare.getValue(p.position) * t.baseGoalShareFactor * p[Attr.PASSING] / 55.0 * share).coerceAtMost(0.4)
                val r = rng.nextDouble()
                if (r < gp) goals++ else if (r < gp + ap) assists++
            }
            var rating = 0.0
            if (played) {
                rating = 6.2 + (ovr - opp) / 14.0 + 0.9 * goals + 0.5 * assists + (p.morale - 50) / 60.0 + rng.noise() * 0.6
                rating += when { gf > ga -> 0.3; gf < ga -> -0.3; else -> 0.0 }
                if (p.position == Position.DEFENDER) rating += if (ga == 0) 0.6 else -0.15 * ga
                if (p.fitness < t.lowFitnessPenalty) rating -= 0.5
                if (home && !ctx.comp.startsWith(Competitions.NATIONS)) rating += (s.fans - 50) / 200.0
                p.fitness = (p.fitness - (t.matchFitnessCost * share).roundToInt()).coerceIn(0, 100)
            }
            val report = MatchReport(s.season.number, s.week, oppId, home, gf, ga, played, minutes, rating, goals, assists, comp = ctx.comp)
            repeat(gf) { report.ticker += TickerEvent(1 + rng.nextInt(90), true) }
            repeat(ga) { report.ticker += TickerEvent(1 + rng.nextInt(90), false) }
            report.ticker.sortBy { it.minute }
            report.queue += queue
            s.lastReport = report
            nextMoment(s, rng, firstMoment)
        }
        if (keyMoment != null) {
            s.phase = Phase.KEY_MOMENT
            return ActionResult.ok(Tr.t("Key moment!"))
        }
        finalizeMatch(s)
        return ActionResult.ok()
    }

    /** How many moments the player gets and which: by squad role, match length and position. */
    private fun planMoments(s: GameState, role: SquadRole, minutes: Int, first: Boolean, rng: Rng): List<Pair<String, Int>> {
        val p = s.player
        val pool = data.keyMoments.scenarios.filter { (it.weights[p.position] ?: 0.0) > 0.0 }
        if (pool.isEmpty()) return emptyList()
        var n = t.momentsPerMatch(s.fullMatch, role)
        if (minutes < 45) n = minOf(n, 2)
        if (first) n = maxOf(n, 3)
        val from = 91 - minutes
        // spread over the player's minutes: one moment per slice, so two never come a minute apart
        val slot = (minutes.coerceAtLeast(n) / n.coerceAtLeast(1))
        val mins = (0 until n).map { i -> from + i * slot + rng.nextInt((slot * 0.7).toInt().coerceAtLeast(1)) }.toMutableList()
        for (i in 1 until mins.size) if (mins[i] <= mins[i - 1]) mins[i] = mins[i - 1] + 1
        val out = ArrayList<Pair<String, Int>>()
        for ((i, m) in mins.withIndex()) {
            val firstPick = if (first && i == 0) FIRST_MOMENT[p.position]?.takeIf { id -> pool.any { it.id == id } } else null
            // the same kind of moment twice in a row feels repetitive
            val options = pool.filter { sc -> out.lastOrNull()?.first != sc.id }.ifEmpty { pool }
            val id = firstPick ?: rng.weighted(options) { it.weights.getValue(p.position) }!!.id
            out += id to m.coerceIn(1, 90)
        }
        // a penalty is rare: at most one a match
        val pens = out.withIndex().filter { it.value.first == "penalty" }.drop(1)
        for (pi in pens) out[pi.index] = (pool.firstOrNull { it.id != "penalty" }?.id ?: "penalty") to pi.value.second
        return out
    }

    /** Pops the next queued moment into [MatchReport.keyMoment], or returns null when the player's match is over. */
    private fun nextMoment(s: GameState, rng: Rng, first: Boolean = false): KeyMoment? {
        val r = s.lastReport ?: return null
        if (r.queue.isEmpty()) { r.keyMoment = null; return null }
        val (id, minute) = r.queue.removeAt(0)
        val km = buildKeyMoment(s, r.opponentId, id, minute, first && r.moments.isEmpty())
        r.keyMoment = km
        return km
    }

    private fun buildKeyMoment(s: GameState, oppId: String, scenarioId: String, minute: Int, first: Boolean): KeyMoment {
        val p = s.player
        val cfg = data.keyMoments
        val sc = cfg.byId.getValue(scenarioId)
        // The very first moment of a career gets a small rookie boost.
        val boost = if (first) FIRST_MOMENT_BOOST else 0.0
        val keeper = comps.strengthOf(s, oppId)
        // the whole debut is a little kinder, and the first chance of a career is a real chance (best option 72%+)
        val debut = s.totalWeeks == 0 && s.season.number == 1
        var options = sc.options.map { o ->
            KeyMomentOption(o.id, o.label, o.attrs, oddsFrom(o.attrs.map { Career.matchAttr(s, it) }.average(), p.fitness, o.bias + boost + (if (debut) DEBUT_BOOST else 0.0) + difficultyBias(s) + bondBias(s, o.assist), keeper), o.assist)
        }
        // a signature technique joins as a fourth option once its skill is high enough
        Signatures.of(sc.id)?.takeIf { p[it.attr] >= it.threshold }?.let { g ->
            options = options + KeyMomentOption(Signatures.ID, g.label, listOf(g.attr), oddsFrom(Career.matchAttr(s, g.attr).toDouble(), p.fitness, g.bias + difficultyBias(s) + bondBias(s, g.assist), keeper), g.assist)
        }
        if (first || debut) {
            val lift = ((if (first) FIRST_MOMENT_FLOOR else DEBUT_FLOOR) - options.maxOf { it.odds }).coerceAtLeast(0.0)
            val best = options.maxBy { it.odds }.id   // only the best option is lifted: the choice still matters
            if (lift > 0) options = options.map { if (it.id != best) it else KeyMomentOption(it.id, it.label, it.attrs, ((it.odds + lift).coerceAtMost(0.9) * 100).roundToInt() / 100.0, it.assist) }
        }
        return KeyMoment(sc.id, fill(s, sc.text, oppId), options, minute)
    }

    /**
     * Why an option has its odds, in points that add up to the odds shown: your skills against the opponent,
     * the technique, fitness, the difficulty, and any debut help or limit. Labels are translated.
     */
    fun explainOdds(s: GameState, km: KeyMoment, optionId: String): List<Pair<String, Int>> {
        val o = km.options.firstOrNull { it.id == optionId } ?: return emptyList()
        val sc = data.keyMoments.byId[km.scenarioId] ?: return emptyList()
        val sig = if (optionId == Signatures.ID) Signatures.of(sc.id) else null
        val bias = sig?.bias ?: sc.options.firstOrNull { it.id == optionId }?.bias ?: return emptyList()
        val opp = s.lastReport?.opponentId ?: return emptyList()
        val cfg = data.keyMoments
        val keeper = comps.strengthOf(s, opp)
        val avg = o.attrs.map { Career.matchAttr(s, it) }.average()
        val skill = ((cfg.base + (avg - keeper) * cfg.slope) * 100).roundToInt()
        val tech = (bias * 100).roundToInt()
        val fit = if (s.player.fitness < t.lowFitnessPenalty) -((t.lowFitnessPenalty - s.player.fitness) / 2.0).roundToInt() else 0
        val diff = (difficultyBias(s) * 100).roundToInt()
        val bond = (bondBias(s, o.assist) * 100).roundToInt()
        val total = (o.odds * 100).roundToInt()
        val rest = total - skill - tech - fit - diff - bond
        return buildList {
            add(Tr.f("Your {0} {1} against their side ({2})", o.attrs.joinToString(" + ") { it.label }, avg.roundToInt(), keeper) to skill)
            if (tech != 0) add(Tr.t("This technique") to tech)
            if (fit != 0) add(Tr.f("Fitness {0}", s.player.fitness) to fit)
            if (diff != 0) add(Tr.t("Difficulty") to diff)
            if (bond != 0) add(Tr.t("Squad bond") to bond)
            if (rest != 0) add((if (rest > 0) Tr.t("Debut help") else Tr.t("Limit")) to rest)
        }
    }

    /** Odds before the shot input: attributes against the opponent, capped by the data's min and max. */
    fun baseOdds(p: Player, attrs: List<Attr>, bias: Double, opponentStrength: Int): Double =
        oddsFrom(attrs.map { p[it] }.average(), p.fitness, bias, opponentStrength)

    private fun oddsFrom(avg: Double, fitness: Int, bias: Double, opponentStrength: Int): Double {
        val cfg = data.keyMoments
        var odds = cfg.base + bias + (avg - opponentStrength) * cfg.slope
        if (fitness < t.lowFitnessPenalty) odds -= (t.lowFitnessPenalty - fitness) / 200.0
        return (odds.coerceIn(cfg.min, cfg.max) * 100).roundToInt() / 100.0
    }

    /** Extra rating and reputation for scoring with a hard option (shown on the option cards). */
    fun riskBonus(odds: Double): Pair<Double, Int> = when {
        odds < 0.3 -> 0.6 to 2
        odds < 0.45 -> 0.3 to 1
        else -> 0.0 to 0
    }

    /** Odds after aiming: a good aim adds up to +40 points, a bad one costs up to 40. */
    fun aimedOdds(base: Double, aim: Double): Double =
        ((base + aim.coerceIn(-1.0, 1.0) * AIM_WEIGHT).coerceIn(0.03, 0.95) * 100).roundToInt() / 100.0

    fun resolveKeyMoment(s: GameState, optionId: String, aim: Double = 0.0): ActionResult {
        if (s.phase != Phase.KEY_MOMENT) return ActionResult.rejected(Tr.t("No key moment now"))
        val r = s.lastReport ?: return ActionResult.rejected(Tr.t("No match"))
        val km = r.keyMoment ?: return ActionResult.rejected(Tr.t("No key moment"))
        val opt = km.options.firstOrNull { it.id == optionId } ?: return ActionResult.rejected(Tr.t("Unknown option"))
        val sc = data.keyMoments.byId.getValue(km.scenarioId)
        val odds = aimedOdds(opt.odds, aim)
        val success = withRng(s) { it.nextDouble() < odds }
        s.season.stats.keyMomentsTried++
        if (success) s.season.stats.keyMomentsWon++
        if (km.minute > 120) r.rating += if (success) 0.3 else -0.3 // shoot-out penalty: decides the tie, not the score
        else applyMoment(r, sc.defensive, opt.assist, success, +1)
        // the brave option pays: a goal from a hard technique is worth more rating and a little reputation
        if (success && km.minute <= 120 && !sc.defensive) { val b = riskBonus(opt.odds); r.rating += b.first; s.player.reputation = cappedRep(s, s.player.reputation, b.second) }
        val text = fill(s, if (success) sc.goalText else sc.missText, r.opponentId)
        r.moments += MomentPlay(km.minute, sc.id, opt.id, opt.label, odds, success, text, opt.assist, sc.defensive)
        r.keyMomentResult = KeyMomentResult(opt.id, opt.label, odds, success, text)
        val next = withRng(s) { rng -> nextMoment(s, rng) }
        if (next == null) finalizeMatch(s)
        return ActionResult.ok(text)
    }

    /** Score, goal/assist and rating effect of one moment ([sign] -1 undoes it, used by the retake). */
    private fun applyMoment(r: MatchReport, defensive: Boolean, assist: Boolean, success: Boolean, sign: Int) {
        if (!defensive) {
            if (success) {
                r.goalsFor += sign
                if (assist) { r.assists += sign; r.rating += 0.45 * sign } else { r.goals += sign; r.rating += 0.7 * sign }
            } else r.rating -= 0.1 * sign
        } else {
            if (success) r.rating += 0.5 * sign else { r.goalsAgainst += sign; r.rating -= 0.5 * sign }
        }
    }

    private fun finalizeMatch(s: GameState) {
        val r = s.lastReport!!
        val p = s.player
        val ctx = matchContext(s)!!
        val nations = r.comp.startsWith(Competitions.NATIONS)
        // a debut you score in is never a defeat: their late goals that would have beaten you are taken back
        if (s.totalWeeks == 0 && s.season.number == 1 && r.goals > 0 && r.goalsAgainst >= r.goalsFor) {
            val drop = r.goalsAgainst - (r.goalsFor - 1).coerceAtLeast(0)
            repeat(drop) { r.ticker.lastOrNull { !it.forUs }?.let { r.ticker.remove(it) }; r.goalsAgainst-- }
        }
        if (s.totalWeeks == 0 && s.season.number == 1 && r.goals > 0) r.rating = maxOf(r.rating, 7.5)   // a scoring debut is a good day
        // a knockout draw goes to penalties: the player takes one (if on the pitch)
        val shootout = r.moments.firstOrNull { it.minute > 120 }
        if (ctx.knockout && r.goalsFor == r.goalsAgainst && r.played && shootout == null) {
            val pen = data.keyMoments.byId["penalty"]
            if (pen != null) {
                r.keyMoment = buildKeyMoment(s, r.opponentId, pen.id, 121, false).let { KeyMoment(it.scenarioId, Tr.t("Penalties! You step up to take yours."), it.options, 121) }
                s.phase = Phase.KEY_MOMENT
                return
            }
        }
        val hg = if (r.home) r.goalsFor else r.goalsAgainst
        val ag = if (r.home) r.goalsAgainst else r.goalsFor
        if (r.comp == "league") {
            val fx = currentFixture(s)!!
            fx.homeGoals = hg; fx.awayGoals = ag
        } else {
            val (cup, tie) = comps.tieOf(s, s.cupTie!!)!!
            // our side's chance in a shoot-out: better when the player scored his penalty
            val ours = if (shootout == null) 0.5 else if (shootout.scored) 0.72 else 0.28
            if (r.played) cup.playerApps++
            withRng(s) { rng -> comps.record(s, cup, tie, hg, ag, rng, ctx.knockout, if (r.home) ours else 1 - ours) }
        }
        if (r.played) {
            r.rating = ((r.rating.coerceIn(3.5, 10.0)) * 10).roundToInt() / 10.0
            if (nations) { s.natCaps++; s.natGoals += r.goals } else {
                val st = s.season.stats
                st.apps++; st.goals += r.goals; st.assists += r.assists; st.ratingSum += r.rating
                when { r.goalsFor > r.goalsAgainst -> st.wins++; r.goalsFor < r.goalsAgainst -> st.losses++; else -> st.draws++ }
                if (r.comp == "league") { st.ratings += r.rating; st.leagueGoals += r.goals }
                val perGoal = s.goalBonus + (Career.SPONSORS.firstOrNull { it.id == s.sponsor }?.perGoal ?: 0)
                if (r.goals > 0 && perGoal > 0) credit(s, TxKind.SPONSOR, (perGoal * r.goals).toLong(), Tr.t("Goal bonuses"))
            }
            val main = t.overallWeights.getValue(p.position).maxByOrNull { it.value }!!.key
            addProgress(p, main, t.matchProgress)
            // fame grows with the stage: a star of a lower league is only known so far
            val gain = (when { r.rating >= 8.5 -> 2; r.rating >= 7.3 -> 1; r.rating < 5.5 -> -1; else -> 0 }) + (if ((nations || r.comp != "league") && r.rating >= 7.0) 1 else 0)
            val cap = ((if (nations) maxOf(repCapFor(levelOf(s, p.clubId)), 60) else repCapFor(levelOf(s, p.clubId))) * ageRepFactor(p.age)).roundToInt()
            p.reputation = if (gain > 0 && p.reputation >= cap) p.reputation else (p.reputation + gain).coerceIn(0, maxOf(cap, p.reputation))
            if (!nations) {
                val won = r.goalsFor > r.goalsAgainst; val lost = r.goalsFor < r.goalsAgainst
                // each match pulls a tenth of the way back to 50, so a bar stays earned: a steady 7.5+ settles the coach near 80
                fun drift(v: Int, d: Int) = (v + d - (v - 50) / 10).coerceIn(0, 100)
                s.coachTrust = drift(s.coachTrust, when { r.rating >= 7.5 -> 3; r.rating >= 6.5 -> 1; r.rating < 5.5 -> -3; else -> 0 })
                s.fans = drift(s.fans, 2 * r.goals.coerceAtMost(3) + (if (won) 1 else 0) - (if (lost) 1 else 0))
                s.squadBond = drift(s.squadBond, 2 * r.assists.coerceAtMost(3) + (if (won) 1 else 0))
            }
        }
        p.morale = (p.morale + when {
            !r.played -> -2
            r.goalsFor > r.goalsAgainst -> 3
            r.goalsFor < r.goalsAgainst -> -2
            else -> 0
        }).coerceIn(0, 100)
        if (r.comp == "league") {
            r.wage = p.wage
            credit(s, TxKind.WAGE, p.wage.toLong(), Tr.t("Weekly wage"))
        }
        if (r.played) {
            r.bonus = rules.matchBonus(playerLevel(s), r.rating, r.goals, r.assists) * (if (r.comp == "league") 1 else 2)
            if (r.bonus > 0) {
                credit(s, TxKind.MATCH_BONUS, r.bonus.toLong(), Tr.t("Match bonus"))
                r.rewardToken = "rw:${s.careerId}:${s.season.number}:${s.week}:${r.comp}"
            }
        }
        val opp = comps.teamName(r.opponentId)
        val us = comps.teamName(ctx.us)
        val pens = if (r.comp != "league") comps.tieOf(s, s.cupTie!!)?.second?.takeIf { it.pens } else null
        r.headline = when {
            pens != null -> if (pens.winner == ctx.us) Tr.f("{0} win on penalties against {1}!", us, opp) else Tr.f("Out on penalties against {0}.", opp)
            !r.played -> Tr.f("Unused this week. {0} {1} {2}.", us, score(r), opp)
            r.goals >= 2 -> Tr.f("{0} scores {1} against {2}!", p.name, r.goals, opp)
            r.goals == 1 -> Tr.f("{0} on the scoresheet against {1}.", p.name, opp)
            r.goalsFor > r.goalsAgainst -> Tr.f("Win against {0}.", opp)
            r.goalsFor < r.goalsAgainst -> Tr.f("Defeat against {0}.", opp)
            else -> Tr.f("Draw with {0}.", opp)
        }
        s.peakOverall = maxOf(s.peakOverall, rules.overall(p))
        if (s.tutorialStep == 1) s.tutorialStep = 2
        s.phase = Phase.POST_MATCH
    }

    private fun score(r: MatchReport) = "${r.goalsFor}–${r.goalsAgainst}"

    /** Optional rewarded bonus: doubles this match's bonus exactly once per token. */
    /**
     * The daily shot: one seeded moment a day outside the career. Pays once per day (more for a goal and for a
     * longer streak). [day] is yyyymmdd from the device clock.
     */
    fun claimDaily(s: GameState, day: String, scored: Boolean, streak: Int): Long {
        val token = "daily:$day"
        if (token in s.rewardClaims) return 0
        s.rewardClaims += token
        val amount = ((if (scored) 150L else 50L) * streak.coerceIn(1, 7)) * levelOf(s, s.player.clubId).let { 6 - it.coerceIn(1, 5) }.toLong()
        credit(s, TxKind.REWARDED_BONUS, amount, Tr.t("Daily shot"))
        return amount
    }

    /** Odds of the daily shot: your skills against a keeper of your own league. */
    fun dailyOdds(s: GameState, sc: online.vibeskill.pitchbound.core.data.KeyScenarioDef): Double {
        val o = sc.options.first()
        // a daily invitation to score, not to fail: never below 50%
        return (baseOdds(s.player, o.attrs, o.bias, s.clubStrength.getValue(s.player.clubId)) + 0.15).coerceIn(0.5, 0.9)
    }

    fun claimRewardedBonus(s: GameState, token: String): RewardResult {
        if (token in s.rewardClaims) return RewardResult.AlreadyClaimed
        val r = s.lastReport
        if (s.phase != Phase.POST_MATCH || r == null || r.rewardToken != token) return RewardResult.NotAvailable
        val amount = minOf(r.bonus, t.rewardedMaxBonus)
        if (amount <= 0) return RewardResult.NotAvailable
        s.rewardClaims += token
        r.rewardClaimed = true
        credit(s, TxKind.REWARDED_BONUS, amount.toLong(), Tr.t("Rewarded bonus"))
        return RewardResult.Granted(amount)
    }

    // ---- more opt-in rewarded moments (each token grants exactly once) -------------------

    /**
     * Token to retake the player's last missed chance (a shot or a pass), once per match. Offered right after the
     * miss, between moments or on the result screen.
     */
    fun retakeAvailable(s: GameState): String? {
        val r = s.lastReport ?: return null
        val last = r.moments.lastOrNull() ?: return null
        val tok = "rt:${s.careerId}:${s.season.number}:${s.week}:${r.comp}"
        // after full time only league results can still change (a cup tie is already decided)
        val phaseOk = (s.phase == Phase.POST_MATCH && r.comp == "league") || s.phase == Phase.KEY_MOMENT
        return if (phaseOk && !last.scored && !last.defensive && !last.retaken && last.minute <= 120 && tok !in s.rewardClaims) tok else null
    }

    /** Re-rolls the missed chance at the same odds. A goal updates score, stats, rating and bonus. */
    fun claimRetake(s: GameState, token: String): RewardResult {
        if (token in s.rewardClaims) return RewardResult.AlreadyClaimed
        if (retakeAvailable(s) != token) return RewardResult.NotAvailable
        s.rewardClaims += token
        val r = s.lastReport!!
        val m = r.moments.last()
        val sc = data.keyMoments.byId.getValue(m.scenarioId)
        val success = withRng(s) { it.nextDouble() < m.odds }
        m.retaken = true
        s.season.stats.keyMomentsTried++
        if (!success) {
            m.text = Tr.t("Retake: ") + fill(s, sc.missText, r.opponentId)
            r.keyMomentResult = KeyMomentResult(m.optionId, m.optionLabel, m.odds, false, m.text)
            return RewardResult.Granted(0)
        }
        s.season.stats.keyMomentsWon++
        val oldRating = r.rating; val oldGoals = r.goals; val oldAssists = r.assists
        applyMoment(r, false, m.assist, false, -1)
        applyMoment(r, false, m.assist, true, +1)
        m.scored = true
        m.text = Tr.t("Retake: ") + fill(s, sc.goalText, r.opponentId)
        r.keyMomentResult = KeyMomentResult(m.optionId, m.optionLabel, m.odds, true, m.text)
        if (s.phase != Phase.POST_MATCH) return RewardResult.Granted(0) // mid-match: the result is counted at full time
        // after full time: the match is already in the table and the season stats
        r.rating = ((r.rating.coerceIn(3.5, 10.0)) * 10).roundToInt() / 10.0
        val st = s.season.stats
        st.goals += r.goals - oldGoals; st.assists += r.assists - oldAssists; st.ratingSum += r.rating - oldRating
        val fx = currentFixture(s)!!
        if (r.home) fx.homeGoals = r.goalsFor else fx.awayGoals = r.goalsFor
        val newBonus = rules.matchBonus(playerLevel(s), r.rating, r.goals, r.assists)
        val extra = newBonus - r.bonus
        if (extra > 0) credit(s, TxKind.REWARDED_BONUS, extra.toLong(), Tr.t("Retake goal bonus"))
        r.bonus = maxOf(r.bonus, newBonus)
        if (r.bonus > 0 && r.rewardToken == null) r.rewardToken = "rw:${s.careerId}:${s.season.number}:${s.week}:${r.comp}"
        r.headline = if (m.assist) Tr.f("{0} sets up the winner on the retake against {1}!", s.player.name, comps.teamName(r.opponentId))
            else Tr.f("{0} scores on the retake against {1}!", s.player.name, comps.teamName(r.opponentId))
        s.peakOverall = maxOf(s.peakOverall, rules.overall(s.player))
        return RewardResult.Granted(maxOf(extra, 0))
    }

    /** Token for a full fitness recovery on a tired training week. */
    /** Full fitness by video: up to twice per in-game week. */
    fun fitnessBoostAvailable(s: GameState): String? {
        if (s.player.fitness >= 70 || (s.phase != Phase.TRAINING && s.phase != Phase.PRE_MATCH)) return null
        return (1..2).map { "fit:${s.careerId}:${s.totalWeeks}:$it" }.firstOrNull { it !in s.rewardClaims }
    }

    fun claimFitnessBoost(s: GameState, token: String): RewardResult {
        if (token in s.rewardClaims) return RewardResult.AlreadyClaimed
        if (fitnessBoostAvailable(s) != token) return RewardResult.NotAvailable
        s.rewardClaims += token
        val gained = 100 - s.player.fitness
        s.player.fitness = 100
        return RewardResult.Granted(gained)
    }

    /** Token for one extra transfer offer during the summer window (only when a club would really offer). */
    fun extraOfferAvailable(s: GameState): String? {
        val tok = "xo:${s.careerId}:${s.season.number}"
        return if (s.phase == Phase.SEASON_END && tok !in s.rewardClaims && extraOfferClub(s) != null) tok else null
    }

    /** The best club that would consider you and hasn't offered yet (a slightly wider search than usual). */
    private fun extraOfferClub(s: GameState): String? {
        val p = s.player
        val ovr = rules.overall(p)
        val offered = s.offers.map { it.clubId }.toSet() + p.clubId
        return data.clubs.map { it.id }.filter { id ->
            val str = s.clubStrength.getValue(id); val tr = levelOf(s, id)
            id !in offered && str >= ovr - t.strengthWindowBelow - 4 && str <= ovr + t.strengthWindowAbove + 3 &&
                p.reputation + p.interest / 5 + 6 >= t.minRepFor(tr)
        }.maxByOrNull { s.clubStrength.getValue(it) }
    }

    fun claimExtraOffer(s: GameState, token: String): RewardResult {
        if (token in s.rewardClaims) return RewardResult.AlreadyClaimed
        if (extraOfferAvailable(s) != token) return RewardResult.NotAvailable
        val pick = extraOfferClub(s)!!
        s.rewardClaims += token
        s.offers = s.offers + offerFrom(s, pick, rules.overall(s.player), Facility.AGENT in s.player.facilities)
        return RewardResult.Granted(1)
    }

    fun rewardAvailable(s: GameState): String? {
        val r = s.lastReport ?: return null
        val tok = r.rewardToken ?: return null
        return if (s.phase == Phase.POST_MATCH && tok !in s.rewardClaims && r.bonus > 0) tok else null
    }

    fun continueAfterMatch(s: GameState): ActionResult {
        if (s.phase != Phase.POST_MATCH) return ActionResult.rejected(Tr.t("Nothing to continue"))
        Extras.afterMatch(this, s)
        val r = s.lastReport
        // summer: the national team's tournament
        if (r != null && r.comp.startsWith(Competitions.NATIONS)) {
            s.cupTie = null
            withRng(s) { rng -> comps.playNationsRound(s, rng) }
            return nextSummerStep(s)
        }
        // a cup tie this week comes straight after the league match
        if (r == null || r.comp == "league") {
            comps.playerTieThisWeek(s)?.let { tie ->
                s.cupTie = tie
                s.phase = Phase.PRE_MATCH
                return ActionResult.ok(Tr.t("Cup night!"))
            }
        }
        s.cupTie = null
        withRng(s) { rng -> comps.playWeek(s, rng) }
        val picked = withRng(s) { rng -> pickEvent(s, rng) }
        if (picked != null) {
            s.activeEvent = ActiveEvent(
                picked.id, fill(s, picked.speaker, s.lastReport?.opponentId), fill(s, picked.text, s.lastReport?.opponentId),
                picked.choices.map { EventChoiceView(it.id, it.label, rules.describeEffects(it.effects)) },
            )
            s.eventLastWeek[picked.id] = s.totalWeeks
            s.eventCount[picked.id] = (s.eventCount[picked.id] ?: 0) + 1
            s.phase = Phase.EVENT
            return ActionResult.ok()
        }
        advanceWeek(s)
        return ActionResult.ok()
    }

    private fun pickEvent(s: GameState, rng: Rng): EventDef? {
        val eligible = data.events.filter { eligible(s, it) }
        if (eligible.isEmpty()) return null
        val forced = eligible.filter { it.weight >= 1000 }
        if (forced.isNotEmpty()) return forced.first()
        if (!rng.chance(t.eventChancePerWeek)) return null
        return rng.weighted(eligible) { it.weight }
    }

    fun eligible(s: GameState, e: EventDef): Boolean {
        val w = e.whenCond
        val p = s.player
        val r = s.lastReport
        if ((s.eventCount[e.id] ?: 0) >= e.maxPerCareer) return false
        val last = s.eventLastWeek[e.id]
        if (last != null && s.totalWeeks - last < e.cooldown) return false
        if (w.minAge != null && p.age < w.minAge) return false
        if (w.maxAge != null && p.age > w.maxAge) return false
        if (w.minRep != null && p.reputation < w.minRep) return false
        if (w.maxRep != null && p.reputation > w.maxRep) return false
        if (w.minMorale != null && p.morale < w.minMorale) return false
        if (w.maxMorale != null && p.morale > w.maxMorale) return false
        if (w.maxFitness != null && p.fitness > w.maxFitness) return false
        if (w.minTotalWeeks != null && s.totalWeeks < w.minTotalWeeks) return false
        if (w.maxTotalWeeks != null && s.totalWeeks > w.maxTotalWeeks) return false
        if (w.roles.isNotEmpty() && rules.role(s) !in w.roles) return false
        if (w.playedLastMatch != null && (r?.played ?: false) != w.playedLastMatch) return false
        if (w.lastRatingAbove != null && !(r != null && r.played && r.rating > w.lastRatingAbove)) return false
        if (w.lastRatingBelow != null && !(r != null && r.played && r.rating < w.lastRatingBelow)) return false
        return true
    }

    fun chooseEventOption(s: GameState, choiceId: String): ActionResult {
        if (s.phase != Phase.EVENT) return ActionResult.rejected(Tr.t("No decision pending"))
        val ev = s.activeEvent ?: return ActionResult.rejected(Tr.t("No event"))
        val def = data.events.firstOrNull { it.id == ev.eventId } ?: return ActionResult.rejected(Tr.t("Unknown event"))
        val c = def.choices.firstOrNull { it.id == choiceId } ?: return ActionResult.rejected(Tr.t("Unknown choice"))
        val p = s.player
        val e = c.effects
        p.morale = (p.morale + e.morale).coerceIn(0, 100)
        p.reputation = cappedRep(s, p.reputation, e.reputation)
        p.interest = (p.interest + e.interest).coerceIn(0, 100)
        p.fitness = (p.fitness + e.fitness).coerceIn(0, 100)
        s.coachTrust = (s.coachTrust + e.coach).coerceIn(0, 100)
        s.squadBond = (s.squadBond + e.squad).coerceIn(0, 100)
        s.fans = (s.fans + e.fans).coerceIn(0, 100)
        if (e.coins > 0) credit(s, TxKind.EVENT, e.coins.toLong(), Tr.f("Event: {0}", def.id))
        if (e.coins < 0) debitClamped(s, TxKind.EVENT, (-e.coins).toLong(), Tr.f("Event: {0}", def.id))
        e.attrs.forEach { (a, v) -> p[a] = (p[a] + v).coerceIn(1, t.attrMax) }
        ev.chosenId = c.id
        ev.outcome = fill(s, c.result, s.lastReport?.opponentId)
        phone(s, ev.speaker, ev.text + "\n→ " + c.label + "\n" + ev.outcome)
        s.peakOverall = maxOf(s.peakOverall, rules.overall(p))
        s.phase = Phase.EVENT_OUTCOME
        return ActionResult.ok(ev.outcome!!)
    }

    fun continueAfterEvent(s: GameState): ActionResult {
        if (s.phase != Phase.EVENT_OUTCOME) return ActionResult.rejected(Tr.t("Nothing to continue"))
        s.activeEvent = null
        advanceWeek(s)
        return ActionResult.ok()
    }

    private fun advanceWeek(s: GameState) {
        val p = s.player
        p.fitness = (p.fitness + t.weeklyRecovery + if (Facility.PHYSIO in p.facilities) t.physioBonus else 0).coerceIn(0, 100)
        Career.SPONSORS.firstOrNull { it.id == s.sponsor }?.let { credit(s, TxKind.SPONSOR, it.weekly.toLong(), it.name) }
        Extras.weekly(this, s)
        s.totalWeeks++
        s.week++
        s.pendingTraining = null
        // the scoring race: a word from your agent twice a season
        if (s.week == 5 || s.week == 10) Career.rival(this, s)?.let { (name, _, goals) ->
            val mine = s.season.stats.leagueGoals
            phone(s, Tr.t("Agent"), when {
                goals > mine -> Tr.f("{0} leads the scoring race: {1} goals to your {2}. Time to answer.", name, goals, mine)
                goals < mine -> Tr.f("You lead {0} in the scoring race, {1} goals to {2}. Keep it up.", name, mine, goals)
                else -> Tr.f("Level with {0} on {1} goals. The race is on.", name, mine)
            })
        }
        if (s.tutorialStep == 2) s.tutorialStep = 3
        if (s.week >= weeksPerSeason) endSeason(s) else s.phase = Phase.TRAINING
    }

    // ---- season end, transfers, retirement ---------------------------------------------

    private fun endSeason(s: GameState) {
        val p = s.player
        val tier = playerTier(s)
        val level = playerLevel(s)
        val country = playerCountry(s)
        val tables = s.season.divisions.keys.associateWith { tr -> table(s, tr).map { it.clubId } }
        val pos = tables.getValue(tier).indexOf(p.clubId) + 1
        val st = s.season.stats
        val honours = mutableListOf<String>()
        if (pos == 1) honours += Tr.f("{0} champions {1}", rules.leagueName(country, tier), s.season.year)
        if (st.apps >= 4 && st.avgRating >= 7.5) honours += Tr.f("Player of the season {0}", s.season.year)
        if (st.goals >= 12) honours += Tr.f("{0}-goal season {1}", st.goals, s.season.year)
        for (c in s.cups) if (c.kind != Competitions.NATIONS && c.winner == p.clubId) honours += Tr.f("{0} winners {1}", c.name, s.season.year)
        if (pos == 1) s.trophies += Trophy(rules.leagueName(country, tier), s.season.year, rules.clubName(p.clubId), "league")
        // promotion / relegation in the player's country: one up, one down between neighbouring divisions
        val promoted = mutableListOf<String>(); val relegated = mutableListOf<String>()
        for (tr in data.tiers.drop(1)) {
            val up = tables.getValue(tr).first()
            val down = tables.getValue(tr - 1).last()
            s.clubTier[up] = tr - 1; s.clubTier[down] = tr
            promoted += up; relegated += down
        }
        val champions = mutableListOf(tables.getValue(1).first())
        // the other countries play their seasons off-screen: strength plus luck decides who goes up and down
        withRng(s) { rng ->
            for (c in data.countries) {
                if (c.id == country) continue
                val ids = data.clubsOf(c.id).map { it.id }
                val ranked = data.tiers.associateWith { tr ->
                    ids.filter { s.clubTier[it] == tr }.sorted().map { it to s.clubStrength.getValue(it) + rng.nextInt(12) }.sortedByDescending { it.second }.map { it.first }
                }
                champions += ranked.getValue(1).first()
                for (tr in data.tiers.drop(1)) {
                    val up = ranked.getValue(tr).first(); val down = ranked.getValue(tr - 1).last()
                    s.clubTier[up] = tr - 1; s.clubTier[down] = tr
                }
            }
        }
        if (p.clubId in promoted && pos == 1) honours += Tr.f("Promoted with {0}", rules.clubName(p.clubId))
        // awards (all invented): player of the month, top scorer, best young player, team of the season
        val league = rules.leagueName(country, tier)
        val months = st.ratings.chunked(4).count { it.size >= 3 && it.average() >= 7.4 }
        repeat(months) { award(s, Tr.f("Player of the Month · {0}", league), honours) }
        val top = Career.topScorers(this, s, tier, 1).firstOrNull()
        if (top != null && top.player && st.leagueGoals >= 5) award(s, Tr.f("Top scorer · {0}", league), honours, "boot")
        if (p.age <= 21 && st.apps >= 8 && st.avgRating >= 7.0) award(s, Tr.f("Best young player · {0}", league), honours, "star")
        if (st.apps >= 10 && st.avgRating >= 7.2) award(s, Tr.f("Team of the season · {0}", league), honours)
        val role = rules.role(s)
        val repDelta = ((st.avgRating - 6.0).coerceAtLeast(-1.0) * t.repPerRatingPoint * (if (st.apps > 0) 1 else 0) +
            st.goals * t.repPerGoal + st.assists * t.repPerAssist + t.repTierBonus(level) +
            (if (pos == 1) t.repTitleBonus else 0) + (if (p.clubId in promoted) t.repPromotionBonus else 0) -
            (if (st.apps == 0) 3 else 0)).roundToInt()
        p.reputation = cappedRep(s, p.reputation, repDelta)
        val record = SeasonRecord(
            s.season.number, s.season.year, p.age, p.clubId, rules.clubName(p.clubId), level, role,
            st.apps, st.goals, st.assists, (st.avgRating * 100).roundToInt() / 100.0, pos, honours,
        )
        s.history += record
        s.peakOverall = maxOf(s.peakOverall, rules.overall(p))
        // the year-end gala for the world's best player (invented)
        val gala = withRng(s) { rng -> Career.gala(this, s, record, rng) }
        phone(s, Tr.t("Golden Pitch Gala"), Tr.f("The Golden Pitch {0}: 1. {1}  2. {2}  3. {3}. You finished {4}.", gala.year,
            gala.top3[0].first, gala.top3[1].first, gala.top3[2].first, if (gala.playerRank <= 50) ordinalOf(gala.playerRank) else "—"))
        if (gala.playerRank == 1) award(s, Tr.t("Golden Pitch"), null, "gala")
        s.lastGalaRank = gala.playerRank
        // contract and squad status
        s.contractYears = (s.contractYears - 1).coerceAtLeast(0)
        s.seasonsAtClub++
        s.seasonEnd = SeasonEndSummary(record, tables, promoted, relegated, repDelta)
        s.lastChampions.clear(); s.lastChampions += champions
        if (p.age + 1 > t.retireAge) {
            retire(s)
            return
        }
        // summer tournament for the national team (every two years)
        val cup = withRng(s) { rng -> comps.startNations(s, rng) }
        if (cup != null) {
            if (comps.calledUp(s)) comps.playerNationsTie(s)?.let { tie ->
                s.cupTie = tie
                s.phase = Phase.PRE_MATCH
                return
            }
            withRng(s) { rng -> comps.finishNations(s, rng) }
        }
        s.offers = withRng(s) { rng -> generateOffers(s, rng) }
        s.phase = Phase.SEASON_END
    }

    /** After a summer match: the next one, or the transfer window once the tournament is over for us. */
    private fun nextSummerStep(s: GameState): ActionResult {
        comps.playerNationsTie(s)?.let { tie ->
            s.cupTie = tie
            s.phase = Phase.PRE_MATCH
            return ActionResult.ok()
        }
        withRng(s) { rng -> comps.finishNations(s, rng) }
        s.cupTie = null
        s.offers = withRng(s) { rng -> generateOffers(s, rng) }
        s.phase = Phase.SEASON_END
        return ActionResult.ok()
    }

    private fun award(s: GameState, name: String, honours: MutableList<String>?, kind: String = "award") {
        s.trophies += Trophy(name, s.season.year, rules.clubName(s.player.clubId), kind)
        honours?.add(name)
        phone(s, Tr.t("Awards"), Tr.f("You won: {0}", name))
    }

    private fun ordinalOf(n: Int) = Tr.f("#{0}", n)

    /** Adds a message to the in-game phone (last 40 kept). */
    fun phone(s: GameState, from: String, text: String) {
        s.inbox += PhoneMsg(s.season.number, s.week, from, text)
        while (s.inbox.size > 40) s.inbox.removeAt(0)
    }

    private fun retire(s: GameState) {
        val p = s.player
        s.hall += CareerSummary(
            s.careerId, p.name, p.position, s.history.size, s.history.sumOf { it.apps }, s.history.sumOf { it.goals },
            s.history.sumOf { it.assists }, s.peakOverall, s.history.minOf { it.tier }, s.history.flatMap { it.honours },
            s.history.map { it.clubName }.distinct(),
        )
        s.offers = emptyList()
        s.phase = Phase.RETIRED
    }

    fun generateOffers(s: GameState, rng: Rng): List<TransferOffer> {
        val p = s.player
        val ovr = rules.overall(p)
        val agent = Facility.AGENT in p.facilities
        val out = mutableListOf<TransferOffer>()
        val curStrength = s.clubStrength.getValue(p.clubId)
        val curLevel = levelOf(s, p.clubId)
        val parent = s.loanFrom
        if (parent != null) {
            // end of a loan: back to the parent club, on the old contract
            val role = rules.roleFor(ovr + rules.repEdge(p.reputation), s.clubStrength.getValue(parent))
            out += TransferOffer("parent", parent, levelOf(s, parent), p.wage, 0, role, true, Tr.f("Back to {0}", rules.clubName(parent)), years = s.contractYears.coerceAtLeast(1), goalBonus = s.goalBonus, stay = true)
        } else if (s.contractYears > 0) {
            // still under contract: stay as you are, or take an improved deal if you have earned it
            val role = rules.roleFor(ovr + rules.repEdge(p.reputation), curStrength)
            out += TransferOffer("stay", p.clubId, curLevel, p.wage, 0, role, true, if (s.contractYears == 1) Tr.f("Stay at {0} (1 more season)", rules.clubName(p.clubId)) else Tr.f("Stay at {0} ({1} more seasons)", rules.clubName(p.clubId), s.contractYears), years = s.contractYears, goalBonus = s.goalBonus, stay = true)
            val better = rules.baseWage(curLevel, role, agent)
            if (better > p.wage * 1.1) out += TransferOffer("renew", p.clubId, curLevel, better, better * 2, role, true, Tr.f("New deal at {0}", rules.clubName(p.clubId)), years = 3 + rng.nextInt(2), goalBonus = goalBonusFor(curLevel))
        } else if (ovr >= curStrength + t.releaseMargin) {
            val role = rules.roleFor(ovr + rules.repEdge(p.reputation), curStrength)
            val wage = maxOf(p.wage, rules.baseWage(curLevel, role, agent))
            out += TransferOffer("renew", p.clubId, curLevel, wage, wage, role, true, Tr.f("Stay at {0}", rules.clubName(p.clubId)), years = 2 + rng.nextInt(3), goalBonus = goalBonusFor(curLevel))
        }
        val interestBoost = p.interest / 5
        val home = rules.countryOf(parent ?: p.clubId)
        val candidates = data.clubs.map { it.id }.filter { id ->
            val str = s.clubStrength.getValue(id); val tr = levelOf(s, id)
            // clubs abroad want a slightly bigger name
            val abroad = if (rules.countryOf(id) != home) 6 else 0
            id != p.clubId && id != parent && str >= ovr - t.strengthWindowBelow && str <= ovr + t.strengthWindowAbove &&
                p.reputation + interestBoost >= t.minRepFor(tr) + abroad
        }
        val n = t.baseOffers + (if (agent) 1 else 0) + (if (p.interest >= 50) 1 else 0)
        // prefer stronger clubs, with some luck
        val ranked = candidates.map { it to s.clubStrength.getValue(it) + rng.nextInt(10) }.sortedByDescending { it.second }.map { it.first }
        // a player who starts or leads at his club is not offered a smaller league for less money
        val established = rules.roleFor(ovr + rules.repEdge(p.reputation), curStrength) != SquadRole.BENCH
        val worthIt = ranked.filter { id ->
            val lv = levelOf(s, id)
            !established || lv < curLevel || (lv == curLevel && rules.baseWage(lv, rules.roleFor(ovr + rules.repEdge(p.reputation), s.clubStrength.getValue(id)), agent) >= p.wage)
        }
        for (id in (worthIt.ifEmpty { if (established) emptyList() else ranked }).take(n)) out += offerFrom(s, id, ovr, agent, rng)
        // a loan when you are stuck on the bench at a strong club
        if (parent == null && rules.roleFor(ovr + rules.repEdge(p.reputation), curStrength) == SquadRole.BENCH && p.age <= 24) {
            data.clubs.map { it.id }.filter { it != p.clubId && rules.roleFor(ovr + rules.repEdge(p.reputation), s.clubStrength.getValue(it)) == SquadRole.STARTER && s.clubStrength.getValue(it) >= ovr - 8 }
                .maxByOrNull { s.clubStrength.getValue(it) }?.let { id ->
                    val tr = levelOf(s, id)
                    out += TransferOffer("loan:$id", id, tr, rules.baseWage(tr, SquadRole.STARTER, agent), 0, SquadRole.STARTER, false,
                        Tr.f("One-season loan to {0} · {1}", rules.clubName(id), rules.leagueName(rules.countryOf(id), s.clubTier.getValue(id))), years = 1, loan = true)
                }
        }
        if (out.isEmpty()) {
            // never a dead end: a club from the bottom division always wants a free player
            val fallback = data.clubs.filter { it.country == home }.map { it.id }.filter { it != p.clubId && s.clubTier.getValue(it) == data.bottomTier }
                .minByOrNull { s.clubStrength.getValue(it) } ?: data.clubs.first { it.id != p.clubId }.id
            out += offerFrom(s, fallback, ovr, agent, rng)
        }
        return out
    }

    /** Adds [delta] to a reputation without lifting it past what the player's league can give (losses always count). */
    fun cappedRep(s: GameState, rep: Int, delta: Int): Int {
        if (delta <= 0) return (rep + delta).coerceIn(0, 100)
        val cap = (maxOf(repCapFor(levelOf(s, s.player.clubId)), if (s.natCaps >= 10) 60 else 0) * ageRepFactor(s.player.age)).roundToInt()
        return if (rep >= cap) rep else minOf(cap, rep + delta)
    }

    /** Highest reputation a player can reach from league games at this level (1 = top of the strongest leagues). */
    fun repCapFor(level: Int) = when (level) { 1 -> 100; 2 -> 76; 3 -> 58; 4 -> 42; else -> 30 }

    /** Fame takes years: a teenager can be known, a household name comes in the late twenties. */
    fun ageRepFactor(age: Int) = (0.72 + (age - 17) * 0.04).coerceIn(0.72, 1.0)

    private fun goalBonusFor(level: Int) = when (level) { 1 -> 100; 2 -> 45; 3 -> 20; 4 -> 10; else -> 5 }

    private fun offerFrom(s: GameState, id: String, ovr: Int, agent: Boolean, rng: Rng? = null): TransferOffer {
        val tr = levelOf(s, id)
        val role = rules.roleFor(ovr + rules.repEdge(s.player.reputation), s.clubStrength.getValue(id))
        // clubs pay differently: richer (stronger) clubs more, and every offer has its own figure
        val str = s.clubStrength.getValue(id)
        val spread = 0.82 + (str % 7) * 0.035 + (rng?.nextDouble() ?: 0.5) * 0.25
        val wage = (rules.baseWage(tr, role, agent) * spread / 10).roundToInt() * 10
        val diff = wage - s.player.wage
        val sign = if (diff >= 0) "+$diff" else "−${-diff}"
        val years = 1 + (rng?.nextInt(4) ?: 1)
        val fee = if (s.contractYears > 0 && s.loanFrom == null) Career.marketValue(ovr, s.player.age, s.player.reputation, levelOf(s, s.player.clubId)) else 0L
        return TransferOffer("o:$id", id, tr, wage, wage * t.signingBonusWeeks, role, false,
            Tr.f("{0} at {1} · {2} · {3}/wk ({4})", role.label, rules.clubName(id), rules.leagueName(rules.countryOf(id), s.clubTier.getValue(id)), wage, sign),
            years = years, goalBonus = goalBonusFor(tr), fee = fee)
    }

    /** Ask for more: the club improves wage, bonus and signing fee, or walks away. Once per offer. */
    fun negotiate(s: GameState, offerId: String): ActionResult {
        if (s.phase != Phase.SEASON_END) return ActionResult.rejected(Tr.t("Transfer window is closed"))
        val i = s.offers.indexOfFirst { it.id == offerId }
        if (i < 0) return ActionResult.rejected(Tr.t("Unknown offer"))
        val o = s.offers[i]
        if (o.negotiated || o.stay) return ActionResult.rejected(Tr.t("They won't move on these terms"))
        val p = s.player
        val leverage = 0.4 + (rules.overall(p) - s.clubStrength.getValue(o.clubId)) * 0.03 + p.reputation / 250.0 + (if (Facility.AGENT in p.facilities) 0.15 else 0.0)
        val yes = withRng(s) { it.nextDouble() < leverage.coerceIn(0.15, 0.9) }
        val list = s.offers.toMutableList()
        return if (yes) {
            val wage = ((o.wage * 1.15) / 5).roundToInt() * 5
            list[i] = TransferOffer(o.id, o.clubId, o.tier, wage, (o.signingBonus * 1.25).roundToInt(), o.role, o.isRenewal, o.note.substringBefore(" · ") + " · " + Tr.f("{0}/wk after talks", wage),
                o.years, (o.goalBonus * 1.3).roundToInt() + 10, o.fee, o.loan, negotiated = true)
            s.offers = list
            ActionResult.ok(Tr.f("{0} agree: {1} a week.", rules.clubName(o.clubId), wage))
        } else if (list.size > 1) {
            list.removeAt(i); s.offers = list
            ActionResult.ok(Tr.f("{0} walk away from the talks.", rules.clubName(o.clubId)))
        } else {
            list[i] = TransferOffer(o.id, o.clubId, o.tier, o.wage, o.signingBonus, o.role, o.isRenewal, o.note, o.years, o.goalBonus, o.fee, o.loan, negotiated = true)
            s.offers = list
            ActionResult.ok(Tr.f("{0} won't improve the offer.", rules.clubName(o.clubId)))
        }
    }

    fun acceptOffer(s: GameState, offerId: String): ActionResult {
        if (s.phase != Phase.SEASON_END) return ActionResult.rejected(Tr.t("Transfer window is closed"))
        val o = s.offers.firstOrNull { it.id == offerId } ?: return ActionResult.rejected(Tr.t("Unknown offer"))
        val p = s.player
        val oldClub = p.clubId
        p.clubId = o.clubId
        p.wage = o.wage
        if (o.signingBonus > 0) credit(s, TxKind.SIGNING_BONUS, o.signingBonus.toLong(), if (o.isRenewal) Tr.t("Renewal bonus") else Tr.t("Signing bonus"))
        when {
            o.loan -> { s.loanFrom = s.loanFrom ?: oldClub; s.contractYears = s.contractYears.coerceAtLeast(1) }
            o.stay -> { if (o.id == "parent") s.loanFrom = null }
            else -> { s.contractYears = o.years; s.goalBonus = o.goalBonus; s.loanFrom = null }
        }
        if (oldClub != o.clubId) { s.seasonsAtClub = 0; s.coachTrust = 45; s.squadBond = 40; s.fans = 40 }
        if (o.fee > 0) phone(s, Tr.t("Agent"), Tr.f("Done deal! {0} paid a {1} fee for you.", rules.clubName(o.clubId), Career.money(o.fee)))
        if (!o.isRenewal) p.interest = maxOf(5, p.interest / 2)
        p.age++
        withRng(s) { rng ->
            if (p.age >= t.declineAge) {
                p[Attr.PACE] = (p[Attr.PACE] - 1 - rng.nextInt(2)).coerceAtLeast(1)
                p[Attr.PHYSICAL] = (p[Attr.PHYSICAL] - rng.nextInt(2)).coerceAtLeast(1)
            }
            // iterate in data order, never map order: a reloaded save must draw the same numbers
            for (club in data.clubs) {
                val id = club.id
                val base = club.strength
                s.clubStrength[id] = (s.clubStrength.getValue(id) + rng.nextInt(5) - 2).coerceIn(base - 6, base + 6)
            }
            s.season = buildSeason(s.season.number + 1, s.season.year + 1, s.clubTier, rules.countryOf(p.clubId), rng)
            comps.newSeasonCups(s, rng)
        }
        s.cupTie = null
        p.morale = (p.morale + 5).coerceIn(0, 100)
        p.fitness = 100
        // captain: a regular starter who has been at the club two seasons and is well known
        val wasCaptain = s.captain
        s.captain = rules.role(s) == SquadRole.STARTER && s.seasonsAtClub >= 2 && p.reputation >= 40 && s.loanFrom == null
        if (s.captain && !wasCaptain) phone(s, Tr.t("Coach"), Tr.f("You are the new captain of {0}.", rules.clubName(p.clubId)))
        s.week = 0
        s.offers = emptyList()
        s.seasonEnd = null
        s.lastReport = null
        s.phase = Phase.TRAINING
        return ActionResult.ok(Tr.f("Signed for {0}", rules.clubName(o.clubId)))
    }

    // ---- shop --------------------------------------------------------------------------

    fun buyAttribute(s: GameState, a: Attr): ActionResult {
        if (!canShop(s)) return ActionResult.rejected(Tr.t("Finish the current decision first"))
        val p = s.player
        if (p[a] >= t.attrMax) return ActionResult.rejected(Tr.f("{0} is maxed", a.label))
        val cost = rules.attrCost(p[a])
        if (p.coins < cost) return ActionResult.rejected(Tr.f("Need {0} more coins", cost - p.coins))
        debit(s, TxKind.UPGRADE, cost, "${a.label} +1")
        p[a] = p[a] + 1
        s.peakOverall = maxOf(s.peakOverall, rules.overall(p))
        return ActionResult.ok(Tr.f("{0} is now {1}", a.label, p[a]))
    }

    fun buyFacility(s: GameState, f: Facility): ActionResult {
        if (!canShop(s)) return ActionResult.rejected(Tr.t("Finish the current decision first"))
        val p = s.player
        if (f in p.facilities) return ActionResult.rejected(Tr.t("Already hired"))
        val cost = rules.facilityCost(f)
        if (p.coins < cost) return ActionResult.rejected(Tr.f("Need {0} more coins", cost - p.coins))
        debit(s, TxKind.FACILITY, cost, f.label)
        p.facilities += f
        return ActionResult.ok("${f.label} hired")
    }

    fun buyBoots(s: GameState, id: String): ActionResult {
        if (!canShop(s)) return ActionResult.rejected(Tr.t("Finish the current decision first"))
        val b = Career.BOOTS.firstOrNull { it.id == id } ?: return ActionResult.rejected(Tr.t("Unknown boots"))
        if (id in s.boots) return ActionResult.rejected(Tr.t("Already yours"))
        if (s.player.coins < b.price) return ActionResult.rejected(Tr.f("Need {0} more coins", b.price - s.player.coins))
        debit(s, TxKind.UPGRADE, b.price, b.name)
        s.boots += id; s.bootsOn = id
        return ActionResult.ok(Tr.f("{0}: on your feet", b.name))
    }

    fun wearBoots(s: GameState, id: String): ActionResult {
        if (id !in s.boots) return ActionResult.rejected(Tr.t("Not yours yet"))
        s.bootsOn = id
        return ActionResult.ok()
    }

    /** Sponsors that would sign you now (better than your current deal). */
    fun availableSponsors(s: GameState): List<SponsorDef> {
        val cur = Career.SPONSORS.indexOfFirst { it.id == s.sponsor }
        return Career.SPONSORS.withIndex().filter { (i, d) -> i > cur && s.player.reputation >= d.minRep }.map { it.value }
    }

    fun signSponsor(s: GameState, id: String): ActionResult {
        val d = availableSponsors(s).firstOrNull { it.id == id } ?: return ActionResult.rejected(Tr.t("Not available"))
        s.sponsor = d.id
        phone(s, d.name, Tr.f("Welcome aboard! {0} a week and {1} per goal.", d.weekly, d.perGoal))
        return ActionResult.ok(Tr.f("Signed with {0}", d.name))
    }

    /** Market value now. */
    fun marketValue(s: GameState) = Career.marketValue(rules.overall(s.player), s.player.age, s.player.reputation, playerLevel(s))

    // ---- economy ledger ----------------------------------------------------------------

    internal fun credit(s: GameState, kind: TxKind, amount: Long, note: String) {
        require(amount >= 0)
        s.player.coins += amount
        s.transactions += EconomyTransaction(++s.txSeq, s.season.number, s.week, kind, amount, note)
        trimLedger(s)
    }

    internal fun debit(s: GameState, kind: TxKind, amount: Long, note: String) {
        require(amount >= 0 && s.player.coins >= amount)
        s.player.coins -= amount
        s.transactions += EconomyTransaction(++s.txSeq, s.season.number, s.week, kind, -amount, note)
        trimLedger(s)
    }

    private fun debitClamped(s: GameState, kind: TxKind, amount: Long, note: String) = debit(s, kind, minOf(amount, s.player.coins), note)

    /** Keep the save small: only the last 200 transactions are stored. */
    private fun trimLedger(s: GameState) { while (s.transactions.size > 200) s.transactions.removeAt(0) }

    private fun fill(s: GameState, text: String, oppId: String?): String = text
        .replace("{club}", rules.clubName(s.player.clubId))
        .replace("{name}", s.player.name)
        .replace("{opponent}", oppId?.let { comps.teamName(it) } ?: Tr.t("the opposition"))

    companion object {
        const val SAVE_VERSION = 3
        /** First key moment of a career, by position (1.0.0 onboarding). */
        val FIRST_MOMENT = mapOf(Position.STRIKER to "one_on_one", Position.WINGER to "edge_of_box", Position.MIDFIELDER to "free_kick", Position.DEFENDER to "corner_header")
        const val FIRST_MOMENT_BOOST = 0.10
        const val FIRST_MOMENT_FLOOR = 0.85
        const val DEBUT_BOOST = 0.08
        const val DEBUT_FLOOR = 0.6
        const val AIM_WEIGHT = 0.40
    }
}

private fun <T> List<T>.shuffledWith(rng: Rng): List<T> {
    val l = toMutableList()
    for (i in l.indices.reversed()) { val j = rng.nextInt(i + 1); val tmp = l[i]; l[i] = l[j]; l[j] = tmp }
    return l
}
