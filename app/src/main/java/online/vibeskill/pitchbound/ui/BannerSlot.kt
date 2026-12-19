package online.vibeskill.pitchbound.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.vibeskill.pitchbound.ads.AdGateway

/** Adaptive banner for table and stats screens only (never during a match, a moment or a replay). Empty when offline. */
@Composable
fun BannerSlot(ads: AdGateway, online: Boolean) {
    val ready by ads.bannerReady.collectAsStateWithLifecycle()
    if (!ready || !online) return
    val context = LocalContext.current
    val width = LocalConfiguration.current.screenWidthDp
    val view = remember(width) { ads.bannerView(context, width) } ?: return
    AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().testTag("banner"))
}
