package online.vibeskill.pitchbound.core

import online.vibeskill.pitchbound.core.ads.InterstitialPolicy
import online.vibeskill.pitchbound.core.data.GameData
import online.vibeskill.pitchbound.core.engine.*
import online.vibeskill.pitchbound.core.json.Json
import online.vibeskill.pitchbound.core.model.*
import online.vibeskill.pitchbound.core.save.SaveCodec
import online.vibeskill.pitchbound.core.save.SaveException
import kotlin.test.*

/**
 * All core tests as plain functions, so they run under JUnit (Gradle) and under a bare
 * JVM runner ([main]) when no test framework can be downloaded.
 */
object CoreTests {
    val data: GameData by lazy { GameData.loadDefault() }
    val engine by lazy { CareerEngine(data) }

    val all: List<Pair<String, () -> Unit>> = listOf(
        "json round trip and escapes" to ::jsonRoundTrip,
        "rng is deterministic and saveable" to ::rngDeterministic,
        "fixtures: each club once per week, each pairing home and away" to ::fixturesValid,
        "bundled data is consistent" to ::dataConsistent,
        "new career is valid and reproducible" to ::newCareerReproducible,
        "training applies once; repeated call rejected" to ::trainingOnce,
        "event choice applies effects exactly once" to ::eventOnce,
        "rewarded bonus is exactly-once and never blocks progress" to ::rewardIdempotent,
        "save round trip is lossless at every step of a career" to ::saveRoundTripWholeCareer,
        "resume after process death continues identically" to ::processDeathResume,
        "v1 save migrates to v2" to ::migrationV1,
        "corrupt and future saves are refused" to ::badSavesRefused,
        "season rollover keeps fixtures and divisions consistent" to ::seasonRollover,
        "interstitial policy respects natural breaks and caps" to ::interstitialPolicy,
        "200 simulated careers: no dead ends, no impossible progression" to ::simulatedCareers,
        "choices matter: a focused player out-performs an idle one" to ::choicesMatter,
        "balance: the climb takes years, not weeks" to ::balanceCurve,
        "rewarded retake / fitness / extra offer are exactly-once and consistent" to ::extraRewards,
        "no interstitial in the first 2 minutes of the first session" to ::firstSessionGrace,
        "1.0 quick start: matchday first, a guaranteed key moment, saved across process death" to ::quickStartFirstMoment,
        "1.0 ad pacing: interstitial >= 100 s apart, max 5 a session, none preloaded in the first-session grace" to ::adPacing10,
        "no real league names in the bundled data" to ::inventedNamesOnly,
        "all 9 languages translate every string with the same placeholders" to ::languagesComplete,
        "12 countries: a career can start in any of them; renamed clubs survive a save" to ::countriesAndRename,
        "12 moment types; shown odds match outcomes within 2 points for every type" to ::oddsMatchOutcomes,
        "quick match has 3 moments, full match 5, with assists counted" to ::matchLengths,
        "moment scenes: every type, option and outcome animates sanely and ends where the result says" to ::scenesSane,
        "shot input: aim, power and curve move the odds the right way" to ::shotInput,
        "cups and national team: ties are played, winners crowned, shoot-outs decided, summer tournaments every 2 years" to ::competitions,
        "contracts: years run down, talks improve or end an offer, loans return, captaincy, awards, sponsors and boots" to ::contractsAndExtras,
    )

    fun contractsAndExtras() {
        var talksYes = 0; var talksNo = 0; var loans = 0; var captains = 0; var awards = 0; var stays = 0
        for (i in 0 until 40) {
            val s = engine.newCareer("C", Position.entries[i % 4], engine.quickStartClub(i.toLong(), data.countries[i % 12].id), 900L + i)
            val bot = RandomBot(i.toLong())
            var guard = 0
            while (s.season.number <= 4 && s.phase != Phase.RETIRED && guard++ < 8000) {
                if (s.phase == Phase.SEASON_END) {
                    assertTrue(s.offers.isNotEmpty())
                    if (s.offers.any { it.stay }) stays++
                    if (s.offers.any { it.loan }) loans++
                    val o = s.offers.firstOrNull { !it.negotiated && !it.stay }
                    if (o != null) {
                        val before = s.offers.size; val w = o.wage
                        assertTrue(engine.negotiate(s, o.id).ok)
                        val after = s.offers.firstOrNull { it.id == o.id }
                        if (after != null && after.wage > w) talksYes++ else talksNo++
                        assertTrue(s.offers.isNotEmpty())
                        assertTrue(engine.negotiate(s, o.id).ok.not() || s.offers.size < before, "second talks are refused")
                    }
                    val years0 = s.contractYears
                    val pick = s.offers.first()
                    assertTrue(engine.acceptOffer(s, pick.id).ok)
                    if (pick.stay) assertEquals(years0, s.contractYears) else if (!pick.loan) assertEquals(pick.years, s.contractYears)
                    if (pick.loan) assertNotNull(s.loanFrom)
                    if (s.captain) captains++
                    continue
                }
                engine.apply(s, bot.pick(engine, s))
                // give the bot some money to spend in the shop
                if (s.phase == Phase.TRAINING && s.player.coins > 3000 && s.boots.isEmpty()) assertTrue(engine.buyBoots(s, "strike").ok)
                engine.availableSponsors(s).firstOrNull()?.let { assertTrue(engine.signSponsor(s, it.id).ok) }
            }
            awards += s.trophies.count { !it.isTitle }
            assertTrue(engine.marketValue(s) > 0)
            assertEquals(SaveCodec.encode(s), SaveCodec.encode(SaveCodec.decode(SaveCodec.encode(s))))
        }
        println("    talks yes $talksYes / no $talksNo, loans offered $loans, stay offers $stays, captain seasons $captains, awards $awards")
        assertTrue(talksYes > 0 && talksNo > 0)
        assertTrue(stays > 0)
        assertTrue(awards > 0)
    }

    fun competitions() {
        var sawCupNight = 0; var sawShootout = 0; var sawSummer = 0; var cupWinners = 0; var trophies = 0
        for (i in 0 until 12) {
            val c = data.countries[i]
            val s = engine.newCareer("K", Position.STRIKER, engine.quickStartClub(i.toLong(), c.id), 500L + i)
            for (a in Attr.entries) s.player[a] = 75 + i // a good player, so he is picked and called up
            s.player.reputation = 60
            val bot = RandomBot(i.toLong())
            var guard = 0
            while (s.season.number <= 3 && s.phase != Phase.RETIRED && guard++ < 6000) {
                if (s.phase == Phase.PRE_MATCH && s.cupTie != null) { if (s.cupTie!!.startsWith("nations")) sawSummer++ else sawCupNight++ }
                if (s.phase == Phase.KEY_MOMENT && s.lastReport!!.keyMoment!!.minute > 120) sawShootout++
                assertTrue(engine.apply(s, bot.pick(engine, s)).ok, "phase ${s.phase}")
                if (s.phase == Phase.SEASON_END) {
                    // every cup of the season was finished
                    for (cup in s.cups) assertNotNull(cup.winner, "${cup.id} has a winner")
                    assertTrue(s.cups.filter { it.kind == "national" }.all { cup -> cup.rounds.size == 5 && cup.rounds[1].size == 8 })
                    assertTrue(s.cups.filter { it.kind == "club" }.all { cup -> cup.rounds.size == 4 && cup.rounds[0].size == 8 })
                    cupWinners++
                    assertEquals(SaveCodec.encode(s), SaveCodec.encode(SaveCodec.decode(SaveCodec.encode(s))))
                }
            }
            trophies += s.trophies.size
            // tournaments only in the right summers
            assertTrue(s.cups.filter { it.kind == "nations" }.all { it.year % 2 == 0 })
        }
        println("    cup nights $sawCupNight, shoot-outs $sawShootout, summer matches $sawSummer, seasons with all cups done $cupWinners, trophies $trophies")
        assertTrue(sawCupNight > 20, "cup nights $sawCupNight")
        assertTrue(sawShootout > 0, "no shoot-out seen")
        assertTrue(sawSummer > 0, "no national-team match seen")
        assertTrue(cupWinners >= 30)
    }

    fun scenesSane() {
        val rnd = java.util.Random(3)
        for (sc in data.keyMoments.scenarios) for (opt in sc.options.indices) for (ok in listOf(true, false)) repeat(12) {
            val o = sc.options[opt]
            val input = online.vibeskill.pitchbound.core.scene.ShotInput(rnd.nextDouble() * 2.4 - 1.2, rnd.nextDouble() * 1.2, rnd.nextDouble(), rnd.nextDouble() * 2 - 1)
            val scene = online.vibeskill.pitchbound.core.scene.MomentScene(sc.id, sc.kind, opt, o.assist, sc.defensive, ok, input, rnd.nextLong())
            for (i in 0..60) {
                val f = scene.frame(i / 60.0)
                val all = f.actors.flatMap { listOf(it.pos.x, it.pos.y, it.pos.z, it.phase) } + listOf(f.ball.x, f.ball.y, f.ball.z)
                assertTrue(all.all { it.isFinite() }, "${sc.id} $opt $ok t=$i")
                assertTrue(f.actors.count { it.hero } == 1)
                assertTrue(f.ball.y > -2 && f.ball.y < 45 && f.ball.z > -0.5 && f.ball.z < 12, "${sc.id} ball ${f.ball}")
            }
            val v = scene.verdict()
            val end = scene.frame(1.0).ball
            if (sc.defensive) assertEquals(if (ok) online.vibeskill.pitchbound.core.scene.Verdict.TACKLE_WON else online.vibeskill.pitchbound.core.scene.Verdict.THEY_SCORE, v)
            else if (ok) {
                assertTrue(v == online.vibeskill.pitchbound.core.scene.Verdict.GOAL || v == online.vibeskill.pitchbound.core.scene.Verdict.ASSIST, "${sc.id} success -> $v")
                assertTrue(kotlin.math.abs(end.x) < online.vibeskill.pitchbound.core.scene.GOAL_HALF && end.y < 0 && end.z < online.vibeskill.pitchbound.core.scene.GOAL_H, "${sc.id} goal ends in the net: $end")
            } else assertTrue(v != online.vibeskill.pitchbound.core.scene.Verdict.GOAL && v != online.vibeskill.pitchbound.core.scene.Verdict.ASSIST, "${sc.id} miss -> $v")
            // camera keeps the goal and the ball on screen at the start
            val cam = online.vibeskill.pitchbound.core.scene.Camera.forBallDistance(scene.ballStart.y, 0.75, ballX = scene.ballStart.x)
            val (gx, gy, _) = cam.project(online.vibeskill.pitchbound.core.scene.V3(0.0, 0.0, 0.0))
            val (bx, by, _) = cam.project(scene.ballStart)
            val corner = cam.project(online.vibeskill.pitchbound.core.scene.V3(online.vibeskill.pitchbound.core.scene.GOAL_HALF * 0.5, 0.0, online.vibeskill.pitchbound.core.scene.GOAL_H * 0.25))
            val back = cam.unprojectGoal(corner.first, corner.second)
            assertEquals(0.5, back.first, 1e-9); assertEquals(0.25, back.second, 1e-9)
            assertTrue(gy in 0.1..0.5 && by in 0.6..0.95 && bx in 0.0..1.0 && gx in 0.2..0.8, "${sc.id} framing $gy $by $bx")
        }
    }

    fun shotInput() {
        val q = online.vibeskill.pitchbound.core.scene.ShotModel
        val corner = online.vibeskill.pitchbound.core.scene.ShotInput(0.75, 0.15, 0.65, 0.0)
        val middle = online.vibeskill.pitchbound.core.scene.ShotInput(0.0, 0.4, 0.65, 0.0)
        val wide = online.vibeskill.pitchbound.core.scene.ShotInput(1.3, 0.2, 0.65, 0.0)
        val tooHard = online.vibeskill.pitchbound.core.scene.ShotInput(0.75, 0.15, 1.0, 0.0)
        assertTrue(q.quality("shot", false, false, corner) > q.quality("shot", false, false, middle))
        assertTrue(q.quality("shot", false, false, middle) > q.quality("shot", false, false, wide))
        assertTrue(q.quality("shot", false, false, corner) > q.quality("shot", false, false, tooHard))
        // free kicks need curve
        val bent = online.vibeskill.pitchbound.core.scene.ShotInput(0.7, 0.7, 0.65, 0.6)
        assertTrue(q.quality("free_kick", false, false, bent) > q.quality("free_kick", false, false, bent.copy(curve = 0.0)))
        // passes ignore aim, use weight; tackles ignore input
        assertEquals(q.quality("pass", true, false, corner), q.quality("pass", true, false, middle))
        assertEquals(0.0, q.quality("tackle", false, true, corner.copy(power = 0.5)))   // defending: timing 0.5 is neutral
        assertTrue(q.quality("tackle", false, true, corner.copy(power = 1.0)) > 0.5 && q.quality("tackle", false, true, corner.copy(power = 0.0)) < -0.5)
        for (i in 0..2000) {
            val r = java.util.Random(i.toLong())
            val inp = online.vibeskill.pitchbound.core.scene.ShotInput(r.nextDouble() * 3 - 1.5, r.nextDouble() * 1.5, r.nextDouble(), r.nextDouble() * 2 - 1)
            for (k in listOf("shot", "free_kick", "penalty", "header", "volley", "pass")) assertTrue(q.quality(k, false, false, inp) in -1.0..1.0)
        }
    }

    /** Quality gate: over a large automated sample the odds shown before each moment equal how often it succeeds. */
    fun oddsMatchOutcomes() {
        assertEquals(12, data.keyMoments.scenarios.size)
        val shown = HashMap<String, Double>(); val won = HashMap<String, Int>(); val n = HashMap<String, Int>()
        var seed = 1L
        val rnd = java.util.Random(5)
        while (data.keyMoments.scenarios.any { (n[it.id] ?: 0) < 4000 } && seed < 400_000) {
            val pos = Position.entries[(seed % 4).toInt()]
            val s = engine.newCareer("O", pos, engine.quickStartClub(seed, data.countries[(seed % 12).toInt()].id), seed++, quickStart = true)
            s.fullMatch = true
            for (a in Attr.entries) s.player[a] = 30 + rnd.nextInt(60)
            engine.playMatch(s)
            while (s.phase == Phase.KEY_MOMENT) {
                val km = s.lastReport!!.keyMoment!!
                val o = km.options[rnd.nextInt(km.options.size)]
                val aim = rnd.nextDouble() * 2 - 1
                val odds = engine.aimedOdds(o.odds, aim)
                engine.resolveKeyMoment(s, o.id, aim)
                val res = s.lastReport!!.moments.last()
                assertEquals(odds, res.odds, 1e-9, "stored odds are the shown odds")
                shown.merge(km.scenarioId, odds, Double::plus); n.merge(km.scenarioId, 1, Int::plus)
                if (res.scored) won.merge(km.scenarioId, 1, Int::plus)
            }
        }
        val report = StringBuilder("    moment          n   shown  actual\n")
        for (sc in data.keyMoments.scenarios) {
            val k = n[sc.id] ?: 0
            assertTrue(k >= 2000, "${sc.id}: only $k samples")
            val exp = shown.getValue(sc.id) / k; val act = (won[sc.id] ?: 0).toDouble() / k
            report.append("    %-14s %5d  %5.1f%%  %5.1f%%\n".format(sc.id, k, exp * 100, act * 100))
            assertTrue(kotlin.math.abs(exp - act) <= 0.02, "${sc.id}: shown ${"%.3f".format(exp)} vs actual ${"%.3f".format(act)}")
        }
        print(report)
    }

    fun matchLengths() {
        for ((full, want) in listOf(false to 3, true to 5)) {
            var seen = 0
            for (seed in 1L..60L) {
                val s = engine.newCareer("L", Position.MIDFIELDER, engine.quickStartClub(seed), seed)
                s.fullMatch = full
                for (a in Attr.entries) s.player[a] = 90 // a clear starter
                engine.train(s, TrainingChoice.REST); engine.playMatch(s)
                var k = 0
                while (s.phase == Phase.KEY_MOMENT) { engine.resolveKeyMoment(s, s.lastReport!!.keyMoment!!.options.first().id); k++ }
                if (s.lastReport!!.minutes == 90) { assertEquals(want, k, "full=$full"); seen++ }
                val r = s.lastReport!!
                assertEquals(r.moments.count { it.assist && it.scored }, r.assists - (r.assists - r.moments.count { it.assist && it.scored }))
                // the ticker plus the moments add up to the final score
                val (f, a) = r.scoreBefore(91)
                assertEquals(r.goalsFor, f); assertEquals(r.goalsAgainst, a)
            }
            assertTrue(seen > 30)
        }
    }

    fun countriesAndRename() {
        for (c in data.countries) {
            val club = engine.quickStartClub(7, c.id)
            assertEquals(c.id, data.clubById.getValue(club).country)
            val s = engine.newCareer("C", Position.WINGER, club, 70L + c.offset, quickStart = true)
            assertEquals(c.id, engine.playerCountry(s))
            assertEquals(data.bottomTier, engine.playerTier(s))
            assertTrue(engine.playerLeagueName(s).isNotBlank())
            var guard = 0
            while (s.phase != Phase.SEASON_END && s.phase != Phase.RETIRED && guard++ < 400) engine.apply(s, RandomBot(3).pick(engine, s))
            assertEquals(Phase.SEASON_END, s.phase, "season ends in ${c.id}")
        }
        val s = engine.newCareer("R", Position.STRIKER, "eng_stonebay", 9)
        assertTrue(engine.renameClub(s, "eng_stonebay", "  My  Hometown FC ").ok)
        assertEquals("My Hometown FC", engine.rules.clubName("eng_stonebay"))
        val back = SaveCodec.decode(SaveCodec.encode(s)); engine.attach(back)
        assertEquals("My Hometown FC", engine.rules.clubName("eng_stonebay"))
        engine.renameClub(back, "eng_stonebay", "")
        assertEquals(data.clubById.getValue("eng_stonebay").name, engine.rules.clubName("eng_stonebay"))
    }

    fun languagesComplete() {
        val langs = listOf("pt", "es", "tr", "id", "fr", "it", "de", "vi", "ru")
        val tables = langs.associateWith { l ->
            val text = CoreTests::class.java.getResourceAsStream("/pitchbound/i18n/$l.json")!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
            Json.parseObject(text).filterKeys { !it.startsWith("_") }.mapValues { it.value as String }
        }
        val all = tables.values.flatMap { it.keys }.toSet()
        val ph = Regex("\\{[a-z0-9]+\\}")
        for ((l, t) in tables) {
            val missing = all - t.keys
            assertTrue(missing.isEmpty(), "$l is missing ${missing.take(5)}")
            for ((k, v) in t) assertEquals(ph.findAll(k).map { it.value }.sorted().toList(), ph.findAll(v).map { it.value }.sorted().toList(), "$l placeholders: $k")
        }
        // the new 1.0 strings are present
        for (k in listOf("GOAL!", "SAVED!", "Start my career", "Elite League", "Penalty! You pick up the ball. Their keeper bounces on the line.")) assertTrue(k in all, k)
    }

    fun quickStartFirstMoment() {
        for (pos in Position.entries) for (i in 0 until 25) {
            val seed = 7000L + i * 13 + pos.ordinal
            val s = engine.newCareer("Q", pos, engine.quickStartClub(seed), seed, quickStart = true)
            assertEquals(Phase.PRE_MATCH, s.phase)
            assertTrue(s.firstMomentPending)
            val back = SaveCodec.decode(SaveCodec.encode(s))
            assertTrue(back.firstMomentPending, "pending flag survives a save")
            assertTrue(engine.playMatch(back).ok)
            assertEquals(Phase.KEY_MOMENT, back.phase, "first match of a quick start always has a key moment ($pos)")
            assertFalse(back.firstMomentPending)
            assertEquals(CareerEngine.FIRST_MOMENT[pos], back.lastReport!!.keyMoment!!.scenarioId)
            assertTrue(back.lastReport!!.queue.size >= 2, "a quick match has at least 3 moments for a new starter")
            var n = 0
            while (back.phase == Phase.KEY_MOMENT) {
                val o = back.lastReport!!.keyMoment!!.options.first()
                assertTrue(engine.resolveKeyMoment(back, o.id, 0.5).ok); n++
                if (back.phase == Phase.KEY_MOMENT) assertEquals(SaveCodec.encode(back), SaveCodec.encode(SaveCodec.decode(SaveCodec.encode(back))), "mid-match state survives a save")
            }
            assertTrue(n >= 3, "moments played: $n")
            assertEquals(Phase.POST_MATCH, back.phase)
            val minutes = back.lastReport!!.moments.map { it.minute }
            assertEquals(minutes.sorted(), minutes, "moments in time order")
            assertEquals(SaveCodec.encode(back), SaveCodec.encode(SaveCodec.decode(SaveCodec.encode(back))))
        }
        // classic start (old saves, tests) is unchanged
        assertEquals(Phase.TRAINING, engine.newCareer("C", Position.STRIKER, "eng_stonebay", 1).phase)
        // the quick-start club is the weakest of the three offered
        val c = engine.quickStartClub(5)
        assertEquals(engine.startingClubs(5).minOf { data.clubById.getValue(it).strength }, data.clubById.getValue(c).strength)
        // penalties exist and can be taken
        assertTrue(data.keyMoments.scenarios.any { it.id == "penalty" && Position.STRIKER in it.positions })
    }

    fun adPacing10() {
        val p = InterstitialPolicy(data.tuning)
        assertEquals(100, data.tuning.interstitialMinSeconds)
        assertEquals(5, data.tuning.interstitialMaxPerSession)
        p.onSessionStart(0, firstEverSession = true)
        assertFalse(p.mayLoad(10_000), "nothing preloaded in a new player's first minute")
        assertTrue(p.mayLoad(280_000))  // the first-session grace is 300 s; loading starts shortly before it ends
        var now = 320_000L; var shown = 0
        for (w in 1..200) {
            now += 30_000
            if (p.onWeekCompleted(w, now, adsRemoved = false)) { p.onInterstitialShown(now); shown++ }
        }
        assertEquals(5, shown)
        assertFalse(p.mayLoad(now), "cap reached: stop loading")
    }

    fun inventedNamesOnly() {
        val banned = listOf("Premier League", "Premier Division", "Championship", "League One", "League Two", "La Liga", "Serie A", "Bundesliga", "Ligue 1", "Champions League", "Eredivisie", "Süper Lig")
        val texts = data.tuning.tierNames.values + data.clubs.map { it.name }
        for (b in banned) assertTrue(texts.none { it.contains(b, ignoreCase = true) }, "real competition name: $b")
    }

    fun extraRewards() {
        // retake: find a missed attacking key moment
        var seed = 300L
        var s: GameState
        var guard = 0
        while (true) {
            s = engine.newCareer("X", Position.STRIKER, "eng_stonebay", seed++)
            engine.train(s, TrainingChoice.REST); engine.playMatch(s)
            while (s.phase == Phase.KEY_MOMENT) {
                val worst = s.lastReport!!.keyMoment!!.options.minByOrNull { it.odds }!!
                engine.resolveKeyMoment(s, worst.id)
            }
            if (s.phase == Phase.POST_MATCH && engine.retakeAvailable(s) != null) break
            assertTrue(guard++ < 500, "no missed key moment found")
        }
        val tok = engine.retakeAvailable(s)!!
        val goals0 = s.lastReport!!.goalsFor; val stats0 = s.season.stats.goals; val coins0 = s.player.coins
        assertTrue(engine.claimRetake(s, tok) is RewardResult.Granted)
        assertEquals(RewardResult.AlreadyClaimed, engine.claimRetake(s, tok))
        assertNull(engine.retakeAvailable(s))
        val r = s.lastReport!!
        val fx = engine.currentFixture(s)!!
        val fxFor = if (r.home) fx.homeGoals else fx.awayGoals
        assertEquals(r.goalsFor, fxFor, "fixture matches report after retake")
        if (r.keyMomentResult!!.scored) {
            assertEquals(goals0 + 1, r.goalsFor)
            if (r.moments.last().assist) assertEquals(stats0, s.season.stats.goals) else assertEquals(stats0 + 1, s.season.stats.goals)
            assertTrue(s.player.coins >= coins0)
        }
        else { assertEquals(goals0, r.goalsFor); assertEquals(coins0, s.player.coins) }
        assertTrue(engine.continueAfterMatch(s).ok)
        // fitness boost
        val f = engine.newCareer("F", Position.WINGER, "eng_zennor", 77)
        f.player.fitness = 40
        val ft = engine.fitnessBoostAvailable(f)!!
        assertEquals(RewardResult.Granted(60), engine.claimFitnessBoost(f, ft))
        assertEquals(100, f.player.fitness)
        assertEquals(RewardResult.AlreadyClaimed, engine.claimFitnessBoost(f, ft))
        assertNull(engine.fitnessBoostAvailable(f))
        // extra offer: reach a season end
        val e = engine.newCareer("O", Position.MIDFIELDER, "eng_uptonmills", 88)
        val bot = FocusedBot(1)
        var g = 0
        while (e.phase != Phase.SEASON_END && g++ < 2000) engine.apply(e, bot.pick(engine, e))
        val n0 = e.offers.size
        val xt = engine.extraOfferAvailable(e)
        if (xt != null) {
            assertEquals(RewardResult.Granted(1), engine.claimExtraOffer(e, xt))
            assertEquals(n0 + 1, e.offers.size)
            assertEquals(e.offers.filter { !it.isRenewal }.size, e.offers.filter { !it.isRenewal }.map { it.clubId }.toSet().size, "no duplicate clubs")
            assertEquals(RewardResult.AlreadyClaimed, engine.claimExtraOffer(e, xt))
            assertEquals(n0 + 1, e.offers.size)
            // survives save/load and the new offer can be accepted
            val re = SaveCodec.decode(SaveCodec.encode(e))
            assertEquals(RewardResult.AlreadyClaimed, engine.claimExtraOffer(re, xt))
            assertTrue(engine.acceptOffer(re, re.offers.last().id).ok)
        }
    }

    fun firstSessionGrace() {
        val p = InterstitialPolicy(everyWeeks = 1, minSeconds = 0, graceWeeks = 0, maxPerSession = 9, firstSessionGraceSeconds = 120, afterRewardedSeconds = 30)
        p.onSessionStart(0, firstEverSession = true)
        assertFalse(p.onWeekCompleted(5, 60_000, false))
        assertTrue(p.onWeekCompleted(6, 121_000, false))
        val q = InterstitialPolicy(1, 0, 0, 9, 120, 30)
        q.onSessionStart(0, firstEverSession = false)
        assertTrue(q.onWeekCompleted(5, 10_000, false), "returning players have no first-session grace")
    }

    /** Prints the career curve and checks the climb is paced: the top division arrives in the early-to-mid twenties. */
    fun balanceCurve() {
        for ((label, mk) in listOf<Pair<String, (Long) -> Bot>>("focused" to { FocusedBot(it) }, "random" to { RandomBot(it) })) {
            val ageTop = mutableListOf<Int>(); val ovrAt = HashMap<Int, MutableList<Int>>(); val tierAt = HashMap<Int, MutableList<Int>>()
            val n = 60
            for (i in 0 until n) {
                val s = engine.newCareer("B", Position.entries[i % 4], engine.startingClubs(i.toLong())[0], 9000L + i)
                val bot = mk(i.toLong())
                var g = 0
                while (s.phase != Phase.RETIRED && g++ < 20_000) {
                    if (s.phase == Phase.SEASON_END || s.phase == Phase.RETIRED) ovrAt.getOrPut(s.player.age) { mutableListOf() } += engine.rules.overall(s.player)
                    engine.apply(s, bot.pick(engine, s))
                }
                s.history.forEach { tierAt.getOrPut(it.age) { mutableListOf() } += it.tier }
                s.history.firstOrNull { it.tier == 1 }?.let { ageTop += it.age }
            }
            val ages = listOf(17, 19, 21, 23, 25, 27, 29, 31, 33)
            println("    $label: reached top tier ${ageTop.size}/$n, median age ${ageTop.sorted().getOrNull(ageTop.size / 2)}")
            println("      age  " + ages.joinToString("  ") { "%3d".format(it) })
            println("      ovr  " + ages.joinToString("  ") { a -> "%3d".format(ovrAt[a]?.average()?.toInt() ?: 0) })
            println("      tier " + ages.joinToString("  ") { a -> "%3.1f".format(tierAt[a]?.average() ?: 0.0) })
            if (label == "focused") {
                val median = ageTop.sorted()[ageTop.size / 2]
                assertTrue(median in 21..26, "focused median age at top tier $median")
                val peak = ovrAt.values.flatten().max()
                assertTrue(peak <= 95, "peak overall $peak")
            }
        }
    }

    // ---------------------------------------------------------------------------------

    fun jsonRoundTrip() {
        val src = linkedMapOf("a" to 1L, "b" to "quote \" slash \\ newline \n tab \t é ⚽", "c" to listOf(1.5, true, null), "d" to linkedMapOf("x" to -3L))
        val text = Json.write(src)
        assertEquals(src, Json.parse(text))
        assertEquals(text, Json.write(Json.parse(text)))
        assertFails { Json.parse("{\"a\":1,}") }
        assertFails { Json.parse("[1 2]") }
    }

    fun rngDeterministic() {
        val a = Rng(42); val b = Rng(42)
        repeat(1000) { assertEquals(a.nextLong(), b.nextLong()) }
        val c = Rng(a.state)
        assertEquals(a.nextDouble(), c.nextDouble())
        val r = Rng(7)
        repeat(10_000) { val d = r.nextDouble(); assertTrue(d >= 0.0 && d < 1.0); val i = r.nextInt(6); assertTrue(i in 0..5) }
    }

    fun fixturesValid() {
        val ids = (1..6).map { "c$it" }
        val fx = League.fixtures(ids, Rng(3))
        val weeks = fx.map { it.week }.distinct().sorted()
        assertEquals((0 until 10).toList(), weeks)
        for (w in weeks) {
            val inWeek = fx.filter { it.week == w }.flatMap { listOf(it.homeId, it.awayId) }
            assertEquals(ids.sorted(), inWeek.sorted(), "week $w")
        }
        for (a in ids) for (b in ids) if (a != b) assertEquals(1, fx.count { it.homeId == a && it.awayId == b }, "$a v $b")
    }

    fun dataConsistent() {
        assertEquals(14, engine.weeksPerSeason)
        assertEquals(12, data.countries.size)
        for (c in data.countries) for (d in data.tiers) assertEquals(8, data.clubs.count { it.country == c.id && it.tier == d }, "${c.id} division $d")
        assertEquals(data.clubs.size, data.clubs.map { it.name }.toSet().size, "club names are unique")
        assertEquals(data.clubs.size, data.clubs.map { it.short }.toSet().size, "short names are unique")
        for (pos in Position.entries) assertTrue(data.keyMoments.scenarios.any { pos in it.positions }, "key moment for $pos")
        for (pos in Position.entries) assertEquals(1.0, data.tuning.overallWeights.getValue(pos).values.sum(), 1e-9, "weights $pos")
        assertTrue(data.events.size >= 15)
        assertEquals(1, data.events.count { it.weight >= 1000 })
        assertTrue(data.clubs.all { it.name.isNotBlank() && it.strength in 30..95 })
    }

    fun newCareerReproducible() {
        val a = runBot(seed = 99, steps = 300, bot = RandomBot(1))
        val b = runBot(seed = 99, steps = 300, bot = RandomBot(1))
        assertEquals(SaveCodec.encode(a), SaveCodec.encode(b))
        val s = engine.newCareer("Test", Position.STRIKER, engine.startingClubs(1).first(), 1)
        assertEquals(Phase.TRAINING, s.phase)
        assertEquals(data.tuning.startAge, s.player.age)
        assertTrue(engine.currentFixture(s) != null)
        assertEquals(3, engine.startingClubs(1).toSet().size)
        assertTrue(engine.startingClubs(1).all { data.clubById.getValue(it).tier == data.bottomTier })
    }

    fun trainingOnce() {
        val s = engine.newCareer("T", Position.WINGER, "eng_stonebay", 5)
        val before = s.player.trainingProgress[Attr.PACE.ordinal] + s.player[Attr.PACE]
        assertTrue(engine.train(s, TrainingChoice.train(Attr.PACE)).ok)
        val after = s.player.trainingProgress[Attr.PACE.ordinal] + s.player[Attr.PACE]
        assertEquals(engine.rules.trainingGain(engine.newCareer("T", Position.WINGER, "eng_stonebay", 5).player), after - before, 1e-9)
        assertFalse(engine.train(s, TrainingChoice.train(Attr.PACE)).ok)
        assertEquals(after, s.player.trainingProgress[Attr.PACE.ordinal] + s.player[Attr.PACE], 1e-12)
        assertEquals(Phase.PRE_MATCH, s.phase)
    }

    fun eventOnce() {
        // first match always triggers the forced onboarding event
        val s = engine.newCareer("E", Position.MIDFIELDER, "eng_thornwick", 11)
        engine.train(s, TrainingChoice.REST)
        engine.playMatch(s)
        while (s.phase == Phase.KEY_MOMENT) engine.resolveKeyMoment(s, s.lastReport!!.keyMoment!!.options.first().id)
        engine.continueAfterMatch(s)
        assertEquals(Phase.EVENT, s.phase)
        assertEquals("first_day", s.activeEvent!!.eventId)
        val m0 = s.player.morale
        assertTrue(engine.chooseEventOption(s, "mix").ok)
        assertEquals((m0 + 8).coerceAtMost(100), s.player.morale)
        assertFalse(engine.chooseEventOption(s, "mix").ok)
        assertEquals((m0 + 8).coerceAtMost(100), s.player.morale)
        assertTrue(engine.continueAfterEvent(s).ok)
        assertEquals(Phase.TRAINING, s.phase)
        assertEquals(1, s.week)
        assertFalse(engine.continueAfterEvent(s).ok)
    }

    fun rewardIdempotent() {
        var seed = 100L
        var s: GameState
        // find a match where a bonus was earned
        while (true) {
            s = engine.newCareer("R", Position.STRIKER, "eng_stonebay", seed++)
            s.player[Attr.SHOOTING] = 70 // make a bonus likely
            engine.train(s, TrainingChoice.REST); engine.playMatch(s)
            while (s.phase == Phase.KEY_MOMENT) engine.resolveKeyMoment(s, s.lastReport!!.keyMoment!!.options.first().id)
            if (engine.rewardAvailable(s) != null) break
        }
        val token = engine.rewardAvailable(s)!!
        val bonus = s.lastReport!!.bonus
        val coins0 = s.player.coins
        assertEquals(RewardResult.NotAvailable, engine.claimRewardedBonus(s, token + "x"))
        assertEquals(RewardResult.Granted(bonus), engine.claimRewardedBonus(s, token))
        assertEquals(coins0 + bonus, s.player.coins)
        assertEquals(RewardResult.AlreadyClaimed, engine.claimRewardedBonus(s, token))   // duplicate callback
        assertEquals(coins0 + bonus, s.player.coins)
        assertNull(engine.rewardAvailable(s))
        // survives a save/load: still claimed
        val reloaded = SaveCodec.decode(SaveCodec.encode(s))
        assertEquals(RewardResult.AlreadyClaimed, engine.claimRewardedBonus(reloaded, token))
        // a dismissed ad simply means no claim; progress continues and the token expires
        val s2 = SaveCodec.decode(SaveCodec.encode(s))
        assertTrue(engine.continueAfterMatch(s2).ok)
        val stale = "rw:${s2.careerId}:${s2.season.number}:0x"
        assertEquals(RewardResult.NotAvailable, engine.claimRewardedBonus(s2, stale))
    }

    fun saveRoundTripWholeCareer() {
        val s = engine.newCareer("S", Position.DEFENDER, "eng_zennor", 2024)
        val bot = RandomBot(9)
        var steps = 0
        while (s.phase != Phase.RETIRED && steps < 5000) {
            val enc = SaveCodec.encode(s)
            assertEquals(enc, SaveCodec.encode(SaveCodec.decode(enc)), "round trip at step $steps phase ${s.phase}")
            assertTrue(engine.apply(s, bot.pick(engine, s)).ok)
            steps++
        }
        assertEquals(Phase.RETIRED, s.phase)
        val enc = SaveCodec.encode(s)
        assertEquals(enc, SaveCodec.encode(SaveCodec.decode(enc)))
        assertTrue(enc.length < 200_000, "save size ${enc.length}")
    }

    fun processDeathResume() {
        // play until a key moment, "kill" the process by serialising, then continue both copies
        val s = engine.newCareer("P", Position.STRIKER, "eng_westmarsh", 77)
        val bot = RandomBot(3)
        var guard = 0
        while (s.phase != Phase.KEY_MOMENT && guard++ < 2000) engine.apply(s, bot.pick(engine, s))
        assertEquals(Phase.KEY_MOMENT, s.phase)
        val restored = SaveCodec.decode(SaveCodec.encode(s))
        val opt = s.lastReport!!.keyMoment!!.options[1].id
        engine.resolveKeyMoment(s, opt); engine.resolveKeyMoment(restored, opt)
        val b1 = RandomBot(4); val b2 = RandomBot(4)
        repeat(150) {
            if (s.phase != Phase.RETIRED) { engine.apply(s, b1.pick(engine, s)); engine.apply(restored, b2.pick(engine, restored)) }
        }
        assertEquals(SaveCodec.encode(s), SaveCodec.encode(restored))
    }

    @Suppress("UNCHECKED_CAST")
    fun migrationV1() {
        val s = runBot(seed = 5, steps = 120, bot = RandomBot(5))
        s.player.facilities.clear()
        val v2 = Json.parseObject(SaveCodec.encode(s)).toMutableMap()
        // build what a v1 save looked like
        val p = (v2["player"] as Map<String, Any?>).toMutableMap()
        p["money"] = p.remove("coins"); p.remove("facilities"); p.remove("interest")
        v2["player"] = p; v2.remove("rewardClaims"); v2.remove("hall"); v2["version"] = 1L
        val migrated = SaveCodec.decode(Json.write(v2))
        assertEquals(s.player.coins, migrated.player.coins)
        assertEquals(10, migrated.player.interest)
        assertTrue(migrated.player.facilities.isEmpty())
        assertEquals(s.history.size, migrated.history.size)
        assertEquals(s.phase, migrated.phase)
        // the migrated career keeps playing
        val bot = RandomBot(6)
        repeat(50) { if (migrated.phase != Phase.RETIRED) assertTrue(engine.apply(migrated, bot.pick(engine, migrated)).ok) }
    }

    fun badSavesRefused() {
        assertFailsWith<SaveException> { SaveCodec.decode("{\"version\": 99}") }
        val s = engine.newCareer("B", Position.WINGER, "eng_yarrowby", 1)
        val m = Json.parseObject(SaveCodec.encode(s)).toMutableMap()
        m.remove("season")
        assertFailsWith<SaveException> { SaveCodec.decode(Json.write(m)) }
        assertFails { SaveCodec.decode("not json") }
    }

    fun seasonRollover() {
        val s = engine.newCareer("O", Position.MIDFIELDER, "eng_uptonmills", 404)
        val bot = RandomBot(8)
        var seasonsSeen = 0
        var guard = 0
        while (seasonsSeen < 4 && guard++ < 3000) {
            if (s.phase == Phase.SEASON_END) {
                val histBefore = s.history.size
                assertTrue(s.offers.isNotEmpty(), "at least one offer")
                assertTrue(engine.apply(s, bot.pick(engine, s)).ok)
                if (s.phase != Phase.TRAINING) continue
                seasonsSeen++
                assertEquals(histBefore, s.history.size)
                assertEquals(0, s.week)
                val tier = engine.playerTier(s)
                assertTrue(s.player.clubId in s.season.divisions.getValue(tier))
                for ((tr, ids) in s.season.divisions) {
                    assertEquals(8, ids.size, "division $tr")
                    assertTrue(ids.all { s.clubTier[it] == tr })
                    assertTrue(ids.all { data.clubById.getValue(it).country == engine.playerCountry(s) }, "one country per season")
                    assertTrue(s.season.fixtures.getValue(tr).none { it.played })
                    assertEquals(56, s.season.fixtures.getValue(tr).size)
                }
                assertEquals(24, s.season.divisions.values.sumOf { it.size })
                // every country still has 8 clubs in each division after off-screen promotion and relegation
                for (c in data.countries) for (d in data.tiers) assertEquals(8, data.clubs.count { it.country == c.id && s.clubTier[it.id] == d }, "${c.id} $d")
            } else engine.apply(s, bot.pick(engine, s))
        }
        assertEquals(4, seasonsSeen)
    }

    fun interstitialPolicy() {
        val p = InterstitialPolicy(everyWeeks = 3, minSeconds = 150, graceWeeks = 4, maxPerSession = 2)
        var now = 0L
        // grace period
        assertFalse(p.onWeekCompleted(1, now, false)); assertFalse(p.onWeekCompleted(2, now, false)); assertFalse(p.onWeekCompleted(3, now, false))
        now += 200_000
        assertTrue(p.onWeekCompleted(4, now, false))
        p.onInterstitialShown(now)
        assertFalse(p.onWeekCompleted(5, now + 1000, false))
        assertFalse(p.onWeekCompleted(6, now + 2000, false))
        assertFalse(p.onWeekCompleted(7, now + 3000, false), "too soon in seconds")
        now += 400_000
        p.onRewardedShown(now)
        assertFalse(p.onWeekCompleted(8, now + 10_000, false), "just watched a rewarded ad")
        assertTrue(p.onWeekCompleted(9, now + 90_000, false))
        p.onInterstitialShown(now + 90_000)
        now += 1_000_000
        repeat(5) { assertFalse(p.onWeekCompleted(20 + it, now + it * 1_000_000L, false), "session cap") }
        assertFalse(InterstitialPolicy(1, 0, 0, 9).onWeekCompleted(10, 0, adsRemoved = true))
    }

    fun simulatedCareers() {
        val report = StringBuilder()
        val bestTiers = IntArray(6)
        var maxSeasonIncome = 0L
        val t = data.tuning
        for (i in 0 until 200) {
            val bot: Bot = if (i % 2 == 0) RandomBot(i.toLong()) else FocusedBot(i.toLong())
            val pos = Position.entries[i % 4]
            val club = engine.startingClubs(i.toLong())[i % 3]
            val s = engine.newCareer("Sim$i", pos, club, 1000L + i)
            var steps = 0
            var lastSeason = 1
            var seasonIncome = 0L
            var txSeen = 0L
            while (s.phase != Phase.RETIRED) {
                val actions = engine.availableActions(s)
                assertTrue(actions.isNotEmpty(), "dead end in phase ${s.phase} career $i")
                val r = engine.apply(s, bot.pick(engine, s))
                assertTrue(r.ok, "rejected ${r.message} in ${s.phase}")
                // invariants
                val p = s.player
                assertTrue(p.coins >= 0)
                assertTrue(Attr.entries.all { p[it] in 1..t.attrMax })
                assertTrue(p.morale in 0..100 && p.fitness in 0..100 && p.reputation in 0..100 && p.interest in 0..100)
                assertTrue(s.week in 0 until engine.weeksPerSeason || (s.phase in setOf(Phase.SEASON_END, Phase.RETIRED) && s.week == engine.weeksPerSeason) ||
                    (s.cupTie?.startsWith("nations") == true && s.week == engine.weeksPerSeason), "week ${s.week} in ${s.phase}")
                s.transactions.filter { it.seq > txSeen }.forEach { if (it.amount > 0) seasonIncome += it.amount }
                txSeen = s.txSeq
                if (s.season.number != lastSeason) {
                    maxSeasonIncome = maxOf(maxSeasonIncome, seasonIncome); seasonIncome = 0; lastSeason = s.season.number
                }
                if (s.phase in setOf(Phase.TRAINING, Phase.PRE_MATCH) && s.cupTie == null) {
                    val fx = engine.currentFixture(s)
                    assertNotNull(fx, "no fixture for player's club")
                    assertFalse(fx.played)
                }
                steps++
                assertTrue(steps < 20_000, "career $i did not finish")
            }
            val seasons = t.retireAge - t.startAge + 1
            assertEquals(seasons, s.history.size, "career $i seasons")
            assertEquals(seasons * engine.weeksPerSeason, s.totalWeeks)
            val best = s.history.minOf { it.tier }
            bestTiers[best]++
            assertEquals(1, s.hall.size)
            // all played fixtures of the final season have results
            s.season.fixtures.values.flatten().forEach { assertTrue(it.played) }
        }
        report.append("best level reached: ").append((1..5).joinToString { "L$it=${bestTiers[it]}" })
        report.append("; max season income ").append(maxSeasonIncome)
        println("    " + report)
        // runaway income guard: a top-tier star should not earn more than ~4 seasons of top wages in one season
        assertTrue(maxSeasonIncome < data.tuning.wageForTier(1) * engine.weeksPerSeason * 4L, "runaway income $maxSeasonIncome")
        // the top division must be reachable but not automatic
        assertTrue(bestTiers[1] in 5..195, "top tier reached by ${bestTiers[1]} of 200")
    }

    fun choicesMatter() {
        var focusedTier = 0.0; var idleTier = 0.0; var focusedOvr = 0.0; var idleOvr = 0.0
        val n = 40
        for (i in 0 until n) {
            val a = engine.newCareer("F", Position.STRIKER, "eng_stonebay", 5000L + i)
            val b = engine.newCareer("I", Position.STRIKER, "eng_stonebay", 5000L + i)
            play(a, FocusedBot(i.toLong())); play(b, IdleBot)
            focusedTier += a.history.minOf { it.tier }; idleTier += b.history.minOf { it.tier }
            focusedOvr += a.peakOverall; idleOvr += b.peakOverall
        }
        println("    focused: best tier ${"%.2f".format(focusedTier / n)}, peak ovr ${"%.1f".format(focusedOvr / n)} | idle: best tier ${"%.2f".format(idleTier / n)}, peak ovr ${"%.1f".format(idleOvr / n)}")
        assertTrue(focusedOvr / n > idleOvr / n + 15, "training and upgrades should clearly matter")
        assertTrue(focusedTier / n < idleTier / n, "focused players should reach higher divisions")
    }

    // ---- helpers -----------------------------------------------------------------------

    private fun play(s: GameState, bot: Bot) { var g = 0; while (s.phase != Phase.RETIRED && g++ < 20_000) assertTrue(engine.apply(s, bot.pick(engine, s)).ok) }

    fun runBot(seed: Long, steps: Int, bot: Bot): GameState {
        val s = engine.newCareer("Bot", Position.STRIKER, engine.startingClubs(seed).first(), seed)
        repeat(steps) { if (s.phase != Phase.RETIRED) engine.apply(s, bot.pick(engine, s)) }
        return s
    }
}

interface Bot { fun pick(e: CareerEngine, s: GameState): Action }

/** Picks any valid action; occasionally shops. */
class RandomBot(seed: Long) : Bot {
    private val r = Rng(seed)
    override fun pick(e: CareerEngine, s: GameState): Action {
        val all = e.availableActions(s)
        val core = all.filter { it !is Action.BuyAttr && it !is Action.BuyFacility }
        val shop = all - core.toSet()
        return if (shop.isNotEmpty() && r.chance(0.3)) r.pick(shop) else r.pick(core)
    }
}

/** A sensible player: trains key attributes, rests when tired, buys upgrades, takes the best odds and the best offer. */
class FocusedBot(seed: Long) : Bot {
    private val r = Rng(seed)
    override fun pick(e: CareerEngine, s: GameState): Action {
        val all = e.availableActions(s)
        val p = s.player
        val w = e.data.tuning.overallWeights.getValue(p.position)
        val facility = all.filterIsInstance<Action.BuyFacility>().firstOrNull()
        if (facility != null) return facility
        val buy = all.filterIsInstance<Action.BuyAttr>().maxByOrNull { (w[it.attr] ?: 0.0) / e.rules.attrCost(p[it.attr]) }
        if (buy != null && (w[buy.attr] ?: 0.0) > 0.09) return buy
        return when (s.phase) {
            Phase.TRAINING -> if (p.fitness < 55) Action.Train(TrainingChoice.REST)
                else Action.Train(TrainingChoice.train(w.entries.maxByOrNull { it.value * (100 - p[it.key]) }!!.key))
            Phase.KEY_MOMENT -> Action.KeyMomentChoice(s.lastReport!!.keyMoment!!.options.maxByOrNull { it.odds }!!.id)
            Phase.SEASON_END -> Action.AcceptOffer(s.offers.minWithOrNull(compareBy<TransferOffer>({ it.tier }, { -it.wage }))!!.id)
            else -> all.filter { it !is Action.BuyAttr && it !is Action.BuyFacility }.let { r.pick(it) }
        }
    }
}

/** Never trains or upgrades: the control group. */
object IdleBot : Bot {
    override fun pick(e: CareerEngine, s: GameState): Action = when (s.phase) {
        Phase.TRAINING -> Action.Train(TrainingChoice.REST)
        Phase.SEASON_END -> Action.AcceptOffer(s.offers.first().id)
        else -> e.availableActions(s).first { it !is Action.BuyAttr && it !is Action.BuyFacility }
    }
}

fun main() {
    var failed = 0
    val start = System.currentTimeMillis()
    for ((name, test) in CoreTests.all) {
        val t0 = System.currentTimeMillis()
        try {
            test()
            println("PASS  $name (${System.currentTimeMillis() - t0} ms)")
        } catch (e: Throwable) {
            failed++
            println("FAIL  $name: ${e::class.simpleName}: ${e.message}")
            e.stackTrace.take(6).forEach { println("        at $it") }
        }
    }
    println("\n${CoreTests.all.size - failed}/${CoreTests.all.size} passed in ${System.currentTimeMillis() - start} ms")
    if (failed > 0) kotlin.system.exitProcess(1)
}
