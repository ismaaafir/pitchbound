package online.vibeskill.pitchbound.ui.scene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import online.vibeskill.pitchbound.R
import online.vibeskill.pitchbound.core.scene.Sprites

/**
 * The hero's illustrated poses, decoded once and repainted per kit, skin and hair. Few combinations are live at a
 * time (your club, your country), so a small cache is enough.
 */
object SpriteBank {
    private val RES = mapOf(
        "b_stance" to R.drawable.spr_b_stance, "b_strike" to R.drawable.spr_b_strike, "b_follow" to R.drawable.spr_b_follow,
        "b_header" to R.drawable.spr_b_header, "b_slide" to R.drawable.spr_b_slide, "f_stand" to R.drawable.spr_f_stand,
        "f_armswide" to R.drawable.spr_f_armswide, "f_kneeslide" to R.drawable.spr_f_kneeslide, "f_fistpump" to R.drawable.spr_f_fistpump,
        "f_sky" to R.drawable.spr_f_sky, "f_despair" to R.drawable.spr_f_despair,
        "f_stand2" to R.drawable.spr_f_stand2, "f_run" to R.drawable.spr_f_run, "f_jump" to R.drawable.spr_f_jump, "f_header" to R.drawable.spr_f_header,
        "bust_0" to R.drawable.bust_0, "bust_1" to R.drawable.bust_1, "bust_2" to R.drawable.bust_2,
        "bust_3" to R.drawable.bust_3, "bust_4" to R.drawable.bust_4, "bust_5" to R.drawable.bust_5,
        "b_run" to R.drawable.spr_b_run, "k_ready" to R.drawable.spr_k_ready, "k_dive" to R.drawable.spr_k_dive, "f_fall" to R.drawable.spr_f_fall,
        "f_despair2" to R.drawable.spr_f_despair2, "f_cheer2" to R.drawable.spr_f_cheer2, "b_idle2" to R.drawable.spr_b_idle2,
        "b_header2" to R.drawable.spr_b_header2, "f_wall" to R.drawable.spr_f_wall, "f_jockey" to R.drawable.spr_f_jockey, "b_slide2" to R.drawable.spr_b_slide2,
    )
    private val BG = mapOf("stand_big" to R.drawable.bg_stand_big, "stand_mid" to R.drawable.bg_stand_mid, "stand_small" to R.drawable.bg_stand_small)
    private val backdrops = HashMap<String, Bitmap>()
    private var app: Context? = null
    private val base = HashMap<String, Bitmap>()
    private val cache = object : LinkedHashMap<String, Bitmap>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?) = size > 72
    }

    fun init(context: Context) {
        app = context.applicationContext
        // decode the poses off the main thread so the first moment does not stutter
        Thread { for (k in BG.keys) backdrop(k); for (k in RES.keys) runCatching { synchronized(this) { base.getOrPut(k) { BitmapFactory.decodeResource(context.resources, RES.getValue(k), BitmapFactory.Options().apply { inScaled = false }) } } } }
            .apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    /** A painted stadium behind the pitch, decoded once. */
    @Synchronized
    fun backdrop(key: String): Bitmap? {
        val ctx = app ?: return null
        val id = BG[key] ?: return null
        backdrops[key]?.let { return it }
        return runCatching { BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false }) }.getOrNull()?.also { backdrops[key] = it }
    }

    @Synchronized
    fun get(key: String, kit: Int, skin: Int, hair: Int, small: Boolean = false): Bitmap? {
        val ctx = app ?: return null
        val id = RES[key] ?: return null
        val ck = "$key/$kit/$skin/$hair/$small"
        cache[ck]?.let { return it }
        return runCatching {
            val full = base.getOrPut(key) { BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false }) }
            // players further up the pitch are small on screen: a half-size copy is sharp enough and a quarter of the memory
            val src = if (small) base.getOrPut("$key@h") { Bitmap.createScaledBitmap(full, full.width / 2, full.height / 2, true) } else full
            val px = IntArray(src.width * src.height)
            src.getPixels(px, 0, src.width, 0, 0, src.width, src.height)
            Sprites.recolor(px, kit, skin, hair)
            Bitmap.createBitmap(px, src.width, src.height, Bitmap.Config.ARGB_8888).also { cache[ck] = it }
        }.getOrNull()
    }
}
