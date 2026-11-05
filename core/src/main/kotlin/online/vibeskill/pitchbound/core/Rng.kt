package online.vibeskill.pitchbound.core

import kotlin.math.exp

/**
 * Seeded SplitMix64 generator. Its whole state is one Long so it can be saved and
 * restored exactly: the same seed and the same choices always give the same career.
 */
class Rng(var state: Long) {
    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** Uniform in [0, 1). */
    fun nextDouble(): Double = (nextLong() ushr 11) * (1.0 / (1L shl 53))

    /** Uniform in [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0)
        return ((nextLong() ushr 1) % bound).toInt()
    }

    fun chance(p: Double): Boolean = nextDouble() < p

    /** Normal-ish noise in roughly [-1.5, 1.5], mean 0 (sum of uniforms). */
    fun noise(): Double = (nextDouble() + nextDouble() + nextDouble() - 1.5)

    fun poisson(lambda: Double): Int {
        val l = exp(-lambda)
        var k = 0
        var p = 1.0
        do { k++; p *= nextDouble() } while (p > l && k < 12)
        return k - 1
    }

    fun <T> pick(items: List<T>): T = items[nextInt(items.size)]

    fun <T> weighted(items: List<T>, weight: (T) -> Double): T? {
        val total = items.sumOf { weight(it).coerceAtLeast(0.0) }
        if (total <= 0.0) return null
        var r = nextDouble() * total
        for (it in items) {
            r -= weight(it).coerceAtLeast(0.0)
            if (r < 0) return it
        }
        return items.last()
    }
}
