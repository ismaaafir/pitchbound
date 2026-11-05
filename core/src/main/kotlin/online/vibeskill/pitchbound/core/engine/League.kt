package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.Rng
import online.vibeskill.pitchbound.core.model.Fixture
import online.vibeskill.pitchbound.core.model.TableRow
import kotlin.math.exp

object League {
    /** Double round robin (circle method). Every club plays exactly once per week. */
    fun fixtures(clubIds: List<String>, rng: Rng): List<Fixture> {
        val ids = clubIds.toMutableList()
        // shuffle deterministically so seasons differ
        for (i in ids.indices.reversed()) { val j = rng.nextInt(i + 1); val tmp = ids[i]; ids[i] = ids[j]; ids[j] = tmp }
        require(ids.size % 2 == 0)
        val n = ids.size
        val rounds = n - 1
        val out = ArrayList<Fixture>()
        val rot = ids.toMutableList()
        for (r in 0 until rounds) {
            for (i in 0 until n / 2) {
                val a = rot[i]; val b = rot[n - 1 - i]
                val (h, aw) = if ((r + i) % 2 == 0) a to b else b to a
                out += Fixture(r, h, aw)
                out += Fixture(r + rounds, aw, h)
            }
            // rotate all but the first
            val last = rot.removeAt(n - 1)
            rot.add(1, last)
        }
        return out.sortedWith(compareBy({ it.week }, { it.homeId }))
    }

    /** Team-level score simulation. Strengths are roughly 40..90. */
    fun simulateScore(homeStrength: Double, awayStrength: Double, rng: Rng): Pair<Int, Int> {
        val diff = homeStrength - awayStrength
        val lh = 1.30 * exp((diff + 3) / 22.0)
        val la = 1.05 * exp(-(diff) / 22.0)
        return rng.poisson(lh.coerceIn(0.2, 4.5)) to rng.poisson(la.coerceIn(0.2, 4.5))
    }

    fun table(clubIds: List<String>, fixtures: List<Fixture>): List<TableRow> {
        val rows = clubIds.associateWith { TableRow(it) }
        for (f in fixtures) {
            val hg = f.homeGoals ?: continue
            val ag = f.awayGoals ?: continue
            val h = rows.getValue(f.homeId); val a = rows.getValue(f.awayId)
            h.played++; a.played++; h.gf += hg; h.ga += ag; a.gf += ag; a.ga += hg
            when {
                hg > ag -> { h.won++; a.lost++ }
                hg < ag -> { a.won++; h.lost++ }
                else -> { h.drawn++; a.drawn++ }
            }
        }
        return rows.values.sortedWith(compareByDescending<TableRow> { it.points }.thenByDescending { it.gd }.thenByDescending { it.gf }.thenBy { it.clubId })
    }
}
