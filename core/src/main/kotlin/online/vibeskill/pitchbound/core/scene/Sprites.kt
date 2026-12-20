package online.vibeskill.pitchbound.core.scene

/**
 * The hero is drawn from illustrated poses (same style as the icon and the store art) when the canvas can draw
 * images. The poses are painted in a royal-blue kit, brown skin and blond hair; [recolor] repaints those three
 * areas in the club's kit and the player's chosen skin and hair, keeping the shading.
 */
object Sprites {
    /** Pose key → height of the drawn figure in metres (boots to the top of the highest hand or hair). */
    val HEIGHT = mapOf(
        "b_stance" to 1.86, "b_strike" to 1.72, "b_follow" to 1.78, "b_header" to 2.05, "b_slide" to 1.0,
        "f_stand" to 1.86, "f_armswide" to 1.86, "f_kneeslide" to 1.42, "f_fistpump" to 2.15, "f_sky" to 2.05, "f_despair" to 1.86,
        // the other players and the keeper
        "f_stand2" to 1.86, "f_run" to 1.8, "f_jump" to 2.3, "f_header" to 1.72, "b_run" to 1.8, "k_ready" to 1.64, "k_dive" to 1.1, "f_fall" to 1.3,
        "f_despair2" to 1.86, "f_cheer2" to 2.15, "b_idle2" to 1.84, "b_header2" to 1.75, "f_wall" to 1.82, "f_jockey" to 1.62, "b_slide2" to 1.05,
    )

    /** Pose key → width / height of the picture (for keeping figures inside the frame). */
    val ASPECT = mapOf(
        "b_follow" to 0.84, "b_header" to 0.73, "b_header2" to 0.77, "b_idle2" to 0.35, "b_run" to 0.47, "b_slide" to 1.43, "b_slide2" to 1.40, "b_stance" to 0.51, "b_strike" to 0.86, "f_armswide" to 0.80, "f_cheer2" to 0.62, "f_despair" to 0.45, "f_despair2" to 0.46, "f_fall" to 1.34, "f_fistpump" to 0.54, "f_header" to 0.76, "f_jockey" to 0.60, "f_jump" to 0.31, "f_kneeslide" to 0.69, "f_run" to 0.46, "f_sky" to 0.53, "f_stand" to 0.35, "f_stand2" to 0.35, "f_wall" to 0.31, "k_dive" to 2.12, "k_ready" to 0.54,
    )

    /** Repaint the kit, skin and hair areas of ARGB pixels in place. */
    fun recolor(px: IntArray, kit: Int, skin: Int, hair: Int) {
        val luma = (((kit shr 16) and 255) * 299 + ((kit shr 8) and 255) * 587 + (kit and 255) * 114) / 1000
        val number = if (luma > 165) 0xFF1D2733.toInt() else 0xFFFFFFFF.toInt()
        for (i in px.indices) {
            val p = px[i]
            val a = p ushr 24
            if (a == 0) continue
            val r = (p shr 16 and 255) / 255.0; val g = (p shr 8 and 255) / 255.0; val b = (p and 255) / 255.0
            val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
            if (d < 1e-6) continue
            val s = d / mx; val v = mx
            var h = when (mx) { r -> ((g - b) / d).mod(6.0); g -> (b - r) / d + 2; else -> (r - g) / d + 4 } * 60
            if (h < 0) h += 360
            val (col, ref) = when {
                // the shirt number (marked pale magenta in the art): white on a dark kit, dark on a light one
                h > 286 && h < 330 && s > 0.1 -> number to 1.0
                h in 200.0..286.0 && s > 0.35 && v > 0.15 -> kit to 0.82
                h >= 5 && h < 32 && s > 0.3 && s < 0.9 && v > 0.2 && v < 0.93 -> skin to 0.72
                h in 32.0..60.0 && s > 0.18 && s < 0.8 && v > 0.55 -> hair to 0.85
                else -> continue
            }
            val k = v / ref
            fun ch(sh: Int) = (((col shr sh) and 255) * k).toInt().coerceIn(0, 255)
            px[i] = (a shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }
}
