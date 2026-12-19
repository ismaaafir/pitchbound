package online.vibeskill.pitchbound.diag

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Crash reporter that is live from the first line of app code (installed in Application.attachBaseContext,
 * before onCreate, before any provider of ours runs). It writes the stack trace to a private file and then
 * hands the crash on to the previous handler, so Google Play's Android vitals still receives it. On the next
 * launch the saved crash is written to the log once and the file removed.
 */
object CrashLog {
    private const val DIR = "crashes"
    private const val KEEP = 5

    fun install(context: Context, versionName: String) {
        val dir = File(context.filesDir, DIR)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                dir.mkdirs()
                val text = buildString {
                    append("version=").append(versionName).append('\n')
                    append("sdk=").append(Build.VERSION.SDK_INT).append(" device=").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
                    append("thread=").append(thread.name).append('\n')
                    append(error.stackTraceToString())
                }
                File(dir, "crash-${System.currentTimeMillis()}.txt").writeText(text)
                dir.listFiles()?.sortedByDescending { it.name }?.drop(KEEP)?.forEach { it.delete() }
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Crash files from earlier runs, oldest first. Each is passed to [forward] once and then deleted. */
    fun drain(context: Context, forward: (String) -> Unit) {
        val files = File(context.filesDir, DIR).listFiles()?.sortedBy { it.name } ?: return
        for (f in files) {
            runCatching { forward(f.readText()) }
            f.delete()
        }
    }
}
