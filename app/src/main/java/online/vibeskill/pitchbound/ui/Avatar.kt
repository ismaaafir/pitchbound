package online.vibeskill.pitchbound.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import online.vibeskill.pitchbound.core.model.Look
import online.vibeskill.pitchbound.core.scene.SceneRenderer
import online.vibeskill.pitchbound.ui.scene.ComposeCanvas2D
import online.vibeskill.pitchbound.ui.theme.Pb

/** The player's face in the same drawn style as the pitch (head and shoulders, shirt in the club colour). */
@Composable
fun PlayerPortrait(look: Look, kit: Int, modifier: Modifier = Modifier, size: Dp = 120.dp, smile: Boolean = true) {
    // the illustrated head and shoulders (same art as the pitch and the store), repainted in your kit, skin and hair
    val skinI = look.skin.coerceAtLeast(0); val hairI = look.hair.coerceAtLeast(0) % SceneRenderer.HAIR_COUNT
    val bmp = androidx.compose.runtime.remember(skinI, hairI, kit, size) {
        online.vibeskill.pitchbound.ui.scene.SpriteBank.get("bust_$hairI", kit, SceneRenderer.skinColor(skinI), SceneRenderer.heroHairColor(skinI, hairI), small = size < 90.dp)
    }
    if (bmp != null) {
        androidx.compose.foundation.Image(bmp.asImageBitmap(), contentDescription = null, modifier = modifier.size(size))
        return
    }
    val trim = if (SceneColorsLuma.luma(kit) > 170) 0xFF1D2733.toInt() else 0xFFFFFFFF.toInt()
    Canvas(modifier.size(size)) {
        SceneRenderer.drawPortrait(ComposeCanvas2D(this), look.skin.coerceAtLeast(0), look.hair.coerceAtLeast(0), kit, trim, smile = smile)
    }
}

private object SceneColorsLuma {
    fun luma(c: Int) = (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
}

/** Header of the new-career screen: a floodlit backdrop, your player, and the skin/hair pickers. */
@Composable
fun LookPicker(look: Look, kit: Int, onChange: (Look) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF1B3A2A), Color(0xFF0E1A13), Pb.Night)))
                .statusBarsPadding().height(184.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // floodlight glow
            Box(Modifier.align(Alignment.TopCenter).size(260.dp, 120.dp).background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent))))
            PlayerPortrait(look, kit, Modifier, size = 170.dp)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until SceneRenderer.SKIN_COUNT) {
                val sel = i == look.skin
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color(SKIN_SWATCH[i]))
                    .border(if (sel) 3.dp else 1.dp, if (sel) Pb.Amber else Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable { onChange(look.copy(skin = i)) }.testTag("skin_$i"))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (h in 0 until SceneRenderer.HAIR_COUNT) {
                val sel = h == look.hair
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) Pb.Amber.copy(alpha = 0.2f) else Pb.Turf)
                    .border(if (sel) 2.dp else 0.dp, if (sel) Pb.Amber else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable { onChange(look.copy(hair = h)) }.testTag("hair_$h"), contentAlignment = Alignment.Center) {
                    PlayerPortrait(look.copy(hair = h), kit, size = 44.dp, smile = false)
                }
            }
        }
    }
}

private val SKIN_SWATCH = longArrayOf(0xFFF3D2B3, 0xFFE0AC85, 0xFFC68642, 0xFFA86B3C, 0xFF8D5524, 0xFF5C3A1E)
