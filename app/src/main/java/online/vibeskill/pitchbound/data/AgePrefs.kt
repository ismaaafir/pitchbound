package online.vibeskill.pitchbound.data

import android.content.Context
import java.util.Calendar

/**
 * Neutral age screen result (Google Play Families policy for a mixed audience).
 * Under-13 players get child-directed, G-rated ads; nobody is blocked from playing.
 */
class AgePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("pitchbound_age", Context.MODE_PRIVATE)

    val birthYear: Int? get() = prefs.getInt(KEY, 0).takeIf { it > 0 }

    fun set(year: Int) { prefs.edit().putInt(KEY, year).apply() }

    /** Treat as a child when under 13 this year, or when the age isn't known yet. */
    val isChild: Boolean get() = birthYear?.let { currentYear() - it < 13 } ?: true

    companion object {
        private const val KEY = "birth_year"
        fun currentYear() = Calendar.getInstance().get(Calendar.YEAR)
    }
}
