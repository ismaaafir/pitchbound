package online.vibeskill.pitchbound.core.engine

import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.model.Attr

/**
 * Signature techniques: a fourth option on a moment, unlocked when one skill reaches a threshold.
 * Something to chase late in a career, when the main skills are already high.
 */
object Signatures {
    class Sig(val scenarioId: String, private val en: String, val attr: Attr, val threshold: Int, val bias: Double, val assist: Boolean = false) {
        val label: String get() = Tr.t(en)
    }

    const val ID = "sig"

    private val ALL = listOf(
        Sig("one_on_one", "Rabona finish", Attr.DRIBBLING, 80, 0.05),
        Sig("edge_of_box", "Trivela", Attr.SHOOTING, 78, 0.05),
        Sig("long_shot", "Knuckleball", Attr.SHOOTING, 82, 0.06),
        Sig("free_kick", "Knuckleball free kick", Attr.SHOOTING, 80, 0.06),
        Sig("corner_header", "Diving header", Attr.PHYSICAL, 78, 0.05),
        Sig("penalty", "Panenka", Attr.SHOOTING, 76, 0.04),
        Sig("volley", "Scissor kick", Attr.SHOOTING, 82, 0.06),
        Sig("rebound", "Backheel flick", Attr.DRIBBLING, 76, 0.05),
        Sig("two_v_one", "No-look pass", Attr.PASSING, 78, 0.05, assist = true),
        Sig("through_ball", "Outside-foot through ball", Attr.PASSING, 80, 0.05, assist = true),
        Sig("dribble", "Elastico", Attr.DRIBBLING, 80, 0.06),
        Sig("last_ditch", "Perfect slide", Attr.DEFENDING, 80, 0.06),
    ).associateBy { it.scenarioId }

    fun of(scenarioId: String): Sig? = ALL[scenarioId]
}
