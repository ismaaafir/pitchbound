package online.vibeskill.pitchbound.data

import android.content.Context
import java.util.Calendar

/**
 * Neutral age screen result (Google Play Families policy, mixed audience). Only the age GROUP is
 * stored, never the birth year. Ads: under 13 = child-directed + G; 13–17 = non-personalized;
 * 18+ = personalized only with consent (UMP). Nobody is blocked from playing.
 */
class AgePrefs(context: Context) {
    enum class Group { CHILD, TEEN, ADULT }

    private val prefs = context.getSharedPreferences("pitchbound_age", Context.MODE_PRIVATE)

    val group: Group? get() = prefs.getString(KEY, null)?.let { runCatching { Group.valueOf(it) }.getOrNull() }

    fun setFromBirthYear(year: Int) {
        val age = currentYear() - year
        val g = when { age < 13 -> Group.CHILD; age < 18 -> Group.TEEN; else -> Group.ADULT }
        prefs.edit().putString(KEY, g.name).apply()
    }

    companion object {
        private const val KEY = "age_group"
        fun currentYear() = Calendar.getInstance().get(Calendar.YEAR)
    }
}
