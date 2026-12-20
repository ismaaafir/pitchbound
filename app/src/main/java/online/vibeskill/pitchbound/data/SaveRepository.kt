package online.vibeskill.pitchbound.data

import android.content.Context
import android.util.Log
import online.vibeskill.pitchbound.core.model.GameState
import online.vibeskill.pitchbound.core.save.SaveCodec
import java.io.File

/**
 * Offline save on the device. Writes go to a temp file that is then renamed over the
 * real one, so a crash or process kill mid-write never leaves a half-written career.
 * The previous good save is kept as a fallback.
 */
class SaveRepository(context: Context) {
    private val dir = context.filesDir
    private val prefs = context.getSharedPreferences("slots", Context.MODE_PRIVATE)
    /** Three careers side by side. Slot 0 keeps the original file names, so older saves carry on. */
    var slot: Int = prefs.getInt("slot", 0).coerceIn(0, SLOTS - 1)
        set(v) { field = v.coerceIn(0, SLOTS - 1); prefs.edit().putInt("slot", field).apply() }
    private fun base(k: Int) = if (k == 0) "career" else "career-${k + 1}"
    private val main get() = File(dir, "${base(slot)}.json")
    private val prev get() = File(dir, "${base(slot)}.prev.json")
    private val tmp get() = File(dir, "${base(slot)}.json.tmp")
    private val lock = Any()

    /** A short line for each slot: null when the slot is empty. */
    class SlotInfo(val name: String, val age: Int, val season: Int, val clubId: String, val overall: Int)

    fun slotInfo(k: Int, overallOf: (GameState) -> Int): SlotInfo? = synchronized(lock) {
        val f = File(dir, "${base(k)}.json").takeIf { it.exists() } ?: File(dir, "${base(k)}.prev.json").takeIf { it.exists() } ?: return null
        runCatching { SaveCodec.decode(f.readText()) }.getOrNull()?.let { SlotInfo(it.player.name, it.player.age, it.season.number, it.player.clubId, overallOf(it)) }
    }

    sealed class LoadResult {
        object Empty : LoadResult()
        data class Loaded(val state: GameState, val recoveredFromBackup: Boolean) : LoadResult()
        data class Damaged(val reason: String) : LoadResult()
    }

    fun load(): LoadResult = synchronized(lock) {
        if (!main.exists() && !prev.exists()) return LoadResult.Empty
        val first = runCatching { SaveCodec.decode(main.readText()) }
        first.getOrNull()?.let { return LoadResult.Loaded(it, false) }
        val second = runCatching { SaveCodec.decode(prev.readText()) }
        second.getOrNull()?.let {
            Log.w(TAG, "Main save unreadable, using backup", first.exceptionOrNull())
            return LoadResult.Loaded(it, true)
        }
        LoadResult.Damaged(first.exceptionOrNull()?.message ?: "Unreadable save")
    }

    /** [encoded] is produced on the caller's thread so the snapshot is consistent. */
    fun write(encoded: String) = synchronized(lock) {
        tmp.writeText(encoded)
        if (main.exists()) main.copyTo(prev, overwrite = true)
        if (!tmp.renameTo(main)) {
            main.delete()
            tmp.renameTo(main)
        }
    }

    fun clear() = synchronized(lock) {
        if (main.exists()) main.copyTo(File(dir, "${base(slot)}.archived.json"), overwrite = true)
        main.delete(); prev.delete(); tmp.delete()
    }

    companion object { private const val TAG = "SaveRepository"; const val SLOTS = 3 }
}
