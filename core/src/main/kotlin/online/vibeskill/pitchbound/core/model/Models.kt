package online.vibeskill.pitchbound.core.model

import online.vibeskill.pitchbound.core.i18n.Tr

enum class Attr(private val en: String) {
    PACE("Pace"), SHOOTING("Shooting"), PASSING("Passing"),
    DRIBBLING("Dribbling"), DEFENDING("Defending"), PHYSICAL("Physical");
    val label: String get() = Tr.t(en)
}

enum class Position(private val en: String, val short: String) {
    STRIKER("Striker", "ST"), WINGER("Winger", "W"), MIDFIELDER("Midfielder", "MID"), DEFENDER("Defender", "DEF");
    val label: String get() = Tr.t(en)
}

enum class SquadRole(private val en: String) { STARTER("Starter"), ROTATION("Rotation"), BENCH("Bench");
    val label: String get() = Tr.t(en)
}

enum class Facility(private val en: String, private val enBlurb: String) {
    PERSONAL_TRAINER("Personal trainer", "Training sessions give 30% more progress."),
    PHYSIO("Physio", "Recover 6 extra fitness every week."),
    AGENT("Agent", "One extra transfer offer each summer and 10% better wages.");
    val label: String get() = Tr.t(en)
    val blurb: String get() = Tr.t(enBlurb)
}

enum class Phase { TRAINING, PRE_MATCH, KEY_MOMENT, POST_MATCH, EVENT, EVENT_OUTCOME, SEASON_END, RETIRED }

enum class TrainingKind { TRAIN, REST, SPONSOR }

/** [drill] 0..3 = taps landed in the timing drill (more progress from the session). */
data class TrainingChoice(val kind: TrainingKind, val attr: Attr? = null, val drill: Int = 0) {
    companion object {
        fun train(a: Attr) = TrainingChoice(TrainingKind.TRAIN, a)
        val REST = TrainingChoice(TrainingKind.REST)
        val SPONSOR = TrainingChoice(TrainingKind.SPONSOR)
    }
}

class Player(
    var name: String,
    var position: Position,
    var age: Int,
    val attrs: IntArray = IntArray(Attr.entries.size),
    val trainingProgress: DoubleArray = DoubleArray(Attr.entries.size),
    var morale: Int = 60,
    var fitness: Int = 100,
    var reputation: Int = 5,
    var interest: Int = 10,
    var coins: Long = 0,
    var clubId: String = "",
    var wage: Int = 0,
    val facilities: MutableSet<Facility> = mutableSetOf(),
    /** How the player looks on the pitch (skin 0..5, hair style 0..5); -1 = not chosen yet. */
    var look: Look = Look(),
) {
    operator fun get(a: Attr) = attrs[a.ordinal]
    operator fun set(a: Attr, v: Int) { attrs[a.ordinal] = v }
}

data class Look(val skin: Int = -1, val hair: Int = -1, val style: Int = 0)

/** How the player plays, picked at creation: a small head start in one skill paid for by another. */
enum class Playstyle(private val en: String, private val enBlurb: String, val plus: Attr?, val minus: Attr?) {
    BALANCED("Balanced", "Even skills. Grow in any direction.", null, null),
    FINISHER("Finisher", "+4 shooting, −2 passing. Lives in the box.", Attr.SHOOTING, Attr.PASSING),
    PLAYMAKER("Playmaker", "+4 passing, −2 shooting. Sees the pass first.", Attr.PASSING, Attr.SHOOTING),
    SPEEDSTER("Speedster", "+4 pace, −2 physical. Runs in behind.", Attr.PACE, Attr.PHYSICAL),
    POWERHOUSE("Powerhouse", "+4 physical, −2 pace. Wins every duel.", Attr.PHYSICAL, Attr.PACE);
    val label: String get() = Tr.t(en)
    val blurb: String get() = Tr.t(enBlurb)
}

class Fixture(
    val week: Int,
    val homeId: String,
    val awayId: String,
    var homeGoals: Int? = null,
    var awayGoals: Int? = null,
) {
    val played get() = homeGoals != null
    fun involves(id: String) = homeId == id || awayId == id
}

class TableRow(val clubId: String) {
    var played = 0; var won = 0; var drawn = 0; var lost = 0; var gf = 0; var ga = 0
    val points get() = won * 3 + drawn
    val gd get() = gf - ga
}

class SeasonStats {
    var apps = 0; var goals = 0; var assists = 0; var ratingSum = 0.0; var keyMomentsWon = 0; var keyMomentsTried = 0
    var wins = 0; var draws = 0; var losses = 0
    /** League ratings in order (Player of the Month). */
    val ratings: MutableList<Double> = mutableListOf()
    var leagueGoals = 0
    val avgRating get() = if (apps == 0) 0.0 else ratingSum / apps
}

class Season(
    val number: Int,          // 1-based season of this career
    val year: Int,
    /** tier -> club ids in that division this season */
    val divisions: Map<Int, List<String>>,
    /** tier -> fixtures */
    val fixtures: Map<Int, List<Fixture>>,
    val stats: SeasonStats = SeasonStats(),
)

class SeasonRecord(
    val number: Int,
    val year: Int,
    val age: Int,
    val clubId: String,
    val clubName: String,
    val tier: Int,
    val role: SquadRole,
    val apps: Int,
    val goals: Int,
    val assists: Int,
    val avgRating: Double,
    val leaguePos: Int,
    val honours: List<String>,
)

class CareerSummary(
    val careerId: String,
    val name: String,
    val position: Position,
    val seasons: Int,
    val apps: Int,
    val goals: Int,
    val assists: Int,
    val peakOverall: Int,
    val bestTier: Int,
    val honours: List<String>,
    val clubs: List<String>,
)

enum class TxKind { WAGE, MATCH_BONUS, REWARDED_BONUS, SPONSOR, EVENT, SIGNING_BONUS, UPGRADE, FACILITY }

class EconomyTransaction(val seq: Long, val season: Int, val week: Int, val kind: TxKind, val amount: Long, val note: String)

class KeyMomentOption(val id: String, val label: String, val attrs: List<Attr>, val odds: Double, val assist: Boolean = false)

/** One decision inside a match, at [minute]. */
class KeyMoment(val scenarioId: String, val text: String, val options: List<KeyMomentOption>, val minute: Int = 0)

/** A moment the player has played: what was chosen, the true odds, and what happened. */
class MomentPlay(
    val minute: Int, val scenarioId: String, val optionId: String, val optionLabel: String, val odds: Double,
    var scored: Boolean, var text: String, val assist: Boolean, val defensive: Boolean, var retaken: Boolean = false,
)

/** A goal in the match that did not come from one of the player's moments (for the score ticker). */
class TickerEvent(val minute: Int, val forUs: Boolean)

class KeyMomentResult(val optionId: String, val optionLabel: String, val odds: Double, val scored: Boolean, val text: String)

/** Match state held between "kick off" and the key moment, and the final report afterwards. */
class MatchReport(
    val season: Int,
    val week: Int,
    val opponentId: String,
    val home: Boolean,
    var goalsFor: Int,
    var goalsAgainst: Int,
    val played: Boolean,
    val minutes: Int,
    var rating: Double,
    var goals: Int,
    var assists: Int,
    var keyMoment: KeyMoment? = null,
    var keyMomentResult: KeyMomentResult? = null,
    var wage: Int = 0,
    var bonus: Int = 0,
    var rewardToken: String? = null,
    var rewardClaimed: Boolean = false,
    var headline: String = "",
    /** Moments already played this match, in order. */
    val moments: MutableList<MomentPlay> = mutableListOf(),
    /** Moments still to come: scenario id and minute. */
    val queue: MutableList<Pair<String, Int>> = mutableListOf(),
    /** Goals that were not the player's moments, with their minute. */
    val ticker: MutableList<TickerEvent> = mutableListOf(),
    /** "league" or the cup id. */
    val comp: String = "league",
) {
    /** Score just before [minute] (ticker goals plus the player's moments). */
    fun scoreBefore(minute: Int): Pair<Int, Int> {
        var f = ticker.count { it.forUs && it.minute < minute }
        var a = ticker.count { !it.forUs && it.minute < minute }
        for (m in moments) if (m.minute < minute) { if (!m.defensive && m.scored) f++; if (m.defensive && !m.scored) a++ }
        return f to a
    }
}

/** One knockout tie or group match. [winner] is set once played (a draw in a group leaves it "draw"). */
class Tie(val home: String, val away: String, var hg: Int? = null, var ag: Int? = null, var winner: String? = null, var pens: Boolean = false) {
    val played get() = winner != null
    fun involves(id: String) = home == id || away == id
}

/**
 * A cup: knockout rounds (national cup, club cup) or groups then knockouts (nations tournaments).
 * [weeks] = league week of each round (summer tournaments use their own counter). [groups] only for nations.
 */
class Cup(
    val id: String,
    val kind: String,
    val name: String,
    val year: Int,
    val rounds: MutableList<MutableList<Tie>> = mutableListOf(),
    val weeks: MutableList<Int> = mutableListOf(),
    val groups: MutableList<List<String>> = mutableListOf(),
    var winner: String? = null,
    /** Matches the player actually played in this competition (a winners' medal needs at least one). */
    var playerApps: Int = 0,
) {
    fun groupStageRounds() = if (groups.isEmpty()) 0 else 3
}

/** A trophy or award in the cabinet. */
/** [kind]: team titles "league", "cup", "nations"; individual honours "boot" (top scorer), "star" (best young
 *  player), "gala" (Golden Pitch) and "award" (the rest: monthly awards, team of the season). */
class Trophy(val name: String, val year: Int, val team: String, val kind: String) {
    val isTitle: Boolean get() = kind == "league" || kind == "cup" || kind == "continental" || kind == "nations"
    /** Big enough to stand on the shelves: titles and the major individual honours. */
    val onShelf: Boolean get() = kind != "award"
}

class EventChoiceView(val id: String, val label: String, val preview: String)

class ActiveEvent(
    val eventId: String,
    val speaker: String,
    val text: String,
    val choices: List<EventChoiceView>,
    var chosenId: String? = null,
    var outcome: String? = null,
)

/**
 * A contract on the table. [tier] is the world level of the club's league. [years] contract length,
 * [goalBonus] coins per goal, [fee] the transfer fee the buying club pays (0 = free agent or renewal),
 * [loan] a one-season loan (wage paid by the loan club, back to the parent club after).
 * [negotiated] = the player already pushed for better terms once.
 */
class TransferOffer(
    val id: String,
    val clubId: String,
    val tier: Int,
    val wage: Int,
    val signingBonus: Int,
    val role: SquadRole,
    val isRenewal: Boolean,
    val note: String,
    val years: Int = 2,
    val goalBonus: Int = 0,
    val fee: Long = 0,
    val loan: Boolean = false,
    val negotiated: Boolean = false,
    /** Contract continues unchanged (no new signature). */
    val stay: Boolean = false,
)

class SeasonEndSummary(val record: SeasonRecord, val tables: Map<Int, List<String>>, val promoted: List<String>, val relegated: List<String>, val reputationChange: Int)

class GameState(
    val version: Int,
    val careerId: String,
    val seed: Long,
    var rngState: Long,
    val player: Player,
    var season: Season,
    var phase: Phase,
    var week: Int,                  // 0-based week within the season
    var totalWeeks: Int = 0,
    /** club id -> current tier */
    val clubTier: MutableMap<String, Int>,
    /** club id -> current strength */
    val clubStrength: MutableMap<String, Int>,
    val history: MutableList<SeasonRecord> = mutableListOf(),
    val hall: MutableList<CareerSummary> = mutableListOf(),
    val transactions: MutableList<EconomyTransaction> = mutableListOf(),
    var txSeq: Long = 0,
    val rewardClaims: MutableSet<String> = mutableSetOf(),
    var pendingTraining: TrainingChoice? = null,
    var lastTrainingNote: String = "",
    var lastReport: MatchReport? = null,
    var activeEvent: ActiveEvent? = null,
    val eventLastWeek: MutableMap<String, Int> = mutableMapOf(),
    val eventCount: MutableMap<String, Int> = mutableMapOf(),
    var offers: List<TransferOffer> = emptyList(),
    var seasonEnd: SeasonEndSummary? = null,
    var peakOverall: Int = 0,
    var tutorialStep: Int = 0,
    /** 1.0.0 quick start: the very first match always gives the player a key moment. */
    var firstMomentPending: Boolean = false,
    /** Clubs the player renamed (club id -> name). */
    val clubNames: MutableMap<String, String> = mutableMapOf(),
    /** Full match (5 moments) instead of a quick match (3 moments). */
    var fullMatch: Boolean = false,
    /** 0 easy (+8 points on every chance), 1 normal, 2 hard (−8). */
    var difficulty: Int = 1,
    /** Relationships, 0..100: the coach picks players he trusts, teammates pass to friends, the crowd lifts its own. */
    var coachTrust: Int = 50,
    var squadBond: Int = 50,
    var fans: Int = 50,
    /** The player's nationality (country id); the national team he can be called up for. */
    var nation: String = "",
    /** This season's cups (national cup, club cup) and, in summer, a nations tournament. */
    val cups: MutableList<Cup> = mutableListOf(),
    /** The cup tie the player is about to play this week: "cupId:round:index", or null for the league match. */
    var cupTie: String? = null,
    var natCaps: Int = 0,
    var natGoals: Int = 0,
    val trophies: MutableList<Trophy> = mutableListOf(),
    /** Last season's league champions (top division, every country): they enter the Golden Club Cup. */
    val lastChampions: MutableSet<String> = mutableSetOf(),
    /** Seasons left on the contract, including this one. */
    var contractYears: Int = 2,
    /** Coins per goal in the current contract. */
    var goalBonus: Int = 0,
    /** Parent club while on loan. */
    var loanFrom: String? = null,
    var seasonsAtClub: Int = 0,
    var captain: Boolean = false,
    /** Messages on the in-game phone, newest last. */
    val inbox: MutableList<PhoneMsg> = mutableListOf(),
    /** Sponsor deal id, boots owned and worn. */
    var sponsor: String? = null,
    val boots: MutableSet<String> = mutableSetOf(),
    var bootsOn: String? = null,
    /** Where the player finished at last year's Golden Pitch gala (0 = none yet). */
    var lastGalaRank: Int = 0,
    /** Coach's targets for the season (see Extras). */
    val objectives: MutableList<online.vibeskill.pitchbound.core.engine.Objective> = mutableListOf(),
    var objectivesSeason: Int = 0,
    val achievements: MutableSet<String> = mutableSetOf(),
    /** Homes, cars and businesses bought (Extras.LIFE ids). */
    val owned: MutableSet<String> = mutableSetOf(),
)

/** A message on the in-game phone. [from] is a role (agent, coach, sponsor, fans, national team, gala, family). */
class PhoneMsg(val season: Int, val week: Int, val from: String, val text: String)
