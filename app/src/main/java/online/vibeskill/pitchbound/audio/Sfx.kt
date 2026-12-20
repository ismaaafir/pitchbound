package online.vibeskill.pitchbound.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import online.vibeskill.pitchbound.R

/**
 * Short match sounds for the animated key moment (whistle, kick, crowd). The clips are synthesised
 * for Pitchbound (no third-party audio). Plays on the media stream, so the phone's media volume and
 * the in-game sound switch decide; it never throws if the sound system is unavailable.
 */
object Sfx {
    private var pool: SoundPool? = null
    private val ids = IntArray(8)
    private var ambienceStream = 0
    private var prefs: android.content.SharedPreferences? = null

    var enabled: Boolean
        get() = prefs?.getBoolean("sound", true) ?: true
        set(v) { prefs?.edit()?.putBoolean("sound", v)?.apply() }

    fun init(context: Context) {
        if (pool != null) return
        prefs = context.getSharedPreferences("pb_settings", Context.MODE_PRIVATE)
        runCatching {
            val p = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            ).build()
            ids[0] = p.load(context, R.raw.pb_whistle, 1)
            ids[1] = p.load(context, R.raw.pb_kick, 1)
            ids[2] = p.load(context, R.raw.pb_goal, 1)
            ids[3] = p.load(context, R.raw.pb_cheer, 1)
            ids[4] = p.load(context, R.raw.pb_groan, 1)
            ids[5] = p.load(context, R.raw.pb_crowd, 1)
            ids[6] = p.load(context, R.raw.pb_net, 1)
            ids[7] = p.load(context, R.raw.pb_post, 1)
            pool = p
        }
    }

    private fun play(i: Int, volume: Float) {
        if (!enabled) return
        runCatching { pool?.play(ids[i], volume, volume, 1, 0, 1f) }
    }

    fun whistle() = play(0, 0.5f)
    fun kick() = play(1, 0.9f)
    fun goal() = play(2, 0.9f)
    fun cheer() = play(3, 0.7f)
    fun groan() = play(4, 0.7f)
    fun net() = play(6, 0.9f)
    fun post() = play(7, 0.8f)

    /** The crowd murmur under a moment, looping until [stopAmbience]. */
    fun ambience() {
        if (!enabled || ambienceStream != 0) return
        runCatching { ambienceStream = pool?.play(ids[5], 0.35f, 0.35f, 0, -1, 1f) ?: 0 }
    }
    fun stopAmbience() { runCatching { if (ambienceStream != 0) pool?.stop(ambienceStream) }; ambienceStream = 0 }
}
