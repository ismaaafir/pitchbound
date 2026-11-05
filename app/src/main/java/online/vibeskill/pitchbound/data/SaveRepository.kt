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
    private val main = File(dir, "career.json")
    private val prev = File(dir, "career.prev.json")
    private val tmp = File(dir, "career.json.tmp")
    private val lock = Any()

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
        if (main.exists()) main.copyTo(File(dir, "career.archived.json"), overwrite = true)
        main.delete(); prev.delete(); tmp.delete()
    }

    private companion object { const val TAG = "SaveRepository" }
}
