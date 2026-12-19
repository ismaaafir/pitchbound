// Quality gate: a full career (17 to retirement) for each position and country, with the actions a sensible
// player takes, through the same engine the app uses. Prints a career summary and every invariant failure.
// Local tool: kotlinc core sources + this file.
import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.engine.*
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.core.save.SaveCodec

fun main() {
    val data = GameData.loadDefault()
    val e = CareerEngine(data)
    val problems = mutableListOf<String>()
    for ((pi, pos) in Position.entries.withIndex()) for (ci in listOf(pi, pi + 4, pi + 8)) {
        val country = data.countries[ci % data.countries.size]
        val s = e.newCareer("Gate ${pos.short}", pos, e.quickStartClub(ci.toLong(), country.id), 7000L + pi * 31 + ci)
        val tag = "${pos.short}/${country.id}"
        var steps = 0; var maxCoins = 0L; var natMatches = 0; var cupMatches = 0; var clubs = mutableSetOf(s.player.clubId)
        var captain = false; var loans = 0; var negotiated = 0; var lastSeason = s.season.number
        var ageTop: Int? = null; var ageLevel1: Int? = null; var ageRep80: Int? = null; var ageGala: Int? = null; var ovrAtTop = 0
        try {
            while (s.phase != Phase.RETIRED && steps++ < 200_000) {
                val p = s.player
                val w = data.tuning.overallWeights.getValue(p.position)
                val buy = e.availableActions(s).filterIsInstance<Action.BuyAttr>().filter { (w[it.attr] ?: 0.0) >= 0.15 }.minByOrNull { e.rules.attrCost(p[it.attr]) }
                    ?: e.availableActions(s).filterIsInstance<Action.BuyFacility>().firstOrNull()
                val a: Action = buy ?: when (s.phase) {
                    Phase.TRAINING -> if (p.fitness < 55) Action.Train(TrainingChoice.REST) else Action.Train(TrainingChoice(TrainingKind.TRAIN, w.maxByOrNull { it.value * (100 - p[it.key]) }!!.key, steps % 4))
                    Phase.PRE_MATCH -> { e.matchContext(s)?.let { if (it.us.startsWith("nat")) natMatches++ else if (it.comp != "league") cupMatches++ }; Action.PlayMatch }
                    Phase.KEY_MOMENT -> Action.KeyMomentChoice(s.lastReport!!.keyMoment!!.options.maxByOrNull { it.odds }!!.id, (steps % 10) / 10.0)
                    Phase.POST_MATCH -> Action.ContinueAfterMatch
                    Phase.EVENT -> Action.EventChoice(s.activeEvent!!.choices[steps % s.activeEvent!!.choices.size].id)
                    Phase.EVENT_OUTCOME -> Action.ContinueAfterEvent
                    Phase.SEASON_END -> {
                        val talk = s.offers.firstOrNull { !it.negotiated && !it.stay }
                        if (talk != null && steps % 3 == 0) { negotiated++; Action.Negotiate(talk.id) }
                        else Action.AcceptOffer(s.offers.minWith(compareBy<TransferOffer>({ it.tier }, { -it.wage })).id)
                    }
                    Phase.RETIRED -> break
                }
                if (e.canShop(s)) Extras.LIFE.firstOrNull { it.id !in s.owned && s.player.coins > it.price * 3 }?.let { Extras.buyLife(e, s, it.id) }
                val before = s.phase
                e.apply(s, a)
                if (a is Action.AcceptOffer) { clubs += s.player.clubId; if (s.loanFrom != null) loans++ }
                if (s.captain) captain = true
                if (ageTop == null && s.clubTier.getValue(s.player.clubId) == 1) { ageTop = s.player.age; ovrAtTop = e.rules.overall(s.player) }
                if (ageLevel1 == null && e.levelOf(s, s.player.clubId) == 1) ageLevel1 = s.player.age
                if (ageRep80 == null && s.player.reputation >= 80) ageRep80 = s.player.age
                if (ageGala == null && s.trophies.any { it.name.startsWith("Golden Pitch") }) ageGala = s.player.age
                maxCoins = maxOf(maxCoins, s.player.coins)
                // invariants
                if (s.player.coins < 0) problems += "$tag negative coins ${s.player.coins} after $a"
                if (s.player.fitness !in 0..100 || s.player.morale !in 0..100) problems += "$tag fitness/morale out of range"
                if (s.contractYears < 0) problems += "$tag contract years ${s.contractYears}"
                if (s.phase == Phase.KEY_MOMENT && s.lastReport?.keyMoment == null) problems += "$tag key moment phase without a moment"
                if (s.phase == Phase.SEASON_END && s.offers.isEmpty()) problems += "$tag season end without offers (age ${s.player.age})"
                if (s.season.number != lastSeason) {
                    lastSeason = s.season.number
                    // the save round-trips every season
                    val back = SaveCodec.decode(SaveCodec.encode(s))
                    if (SaveCodec.encode(back) != SaveCodec.encode(s)) problems += "$tag save does not round-trip in season ${s.season.number}"
                }
                if (before == s.phase && a is Action.ContinueAfterMatch) problems += "$tag stuck after match"
            }
            if (s.phase != Phase.RETIRED) problems += "$tag did not retire in $steps steps (age ${s.player.age})"
            val h = s.history
            val goals = h.sumOf { it.goals }; val apps = h.sumOf { it.apps }
            val best = h.minOf { it.tier }
            println("   achievements %d/%d · all-time rank %d · objectives done this season %d/%d · owned %s".format(s.achievements.size, Extras.ACHIEVEMENTS.size, Extras.legendRank(s), s.objectives.count { it.done }, s.objectives.size, s.owned))
            println("   first top division at %s (ovr %d) · first level-1 league at %s · rep 80 at %s · world's best at %s".format(ageTop, ovrAtTop, ageLevel1, ageRep80, ageGala))
            println("%-9s retired %d after %2d seasons | apps %3d goals %3d assists %3d | best tier %d | clubs %d loans %d | caps %d (nat goals %d) nat games %d cup games %d | trophies %d (%s) | captain %s | talks %d | max coins %,d".format(
                tag, s.player.age, h.size, apps, goals, h.sumOf { it.assists }, best, clubs.size, loans, s.natCaps, s.natGoals, natMatches, cupMatches,
                s.trophies.size, s.trophies.groupingBy { it.kind }.eachCount(), captain, negotiated, maxCoins))
        } catch (t: Throwable) {
            problems += "$tag CRASH at age ${s.player.age} phase ${s.phase}: $t\n" + t.stackTrace.take(6).joinToString("\n") { "    $it" }
        }
    }
    println(if (problems.isEmpty()) "NO PROBLEMS" else "PROBLEMS (${problems.size}):\n" + problems.distinct().take(40).joinToString("\n"))
}
