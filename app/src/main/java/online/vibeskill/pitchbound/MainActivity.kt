package online.vibeskill.pitchbound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import online.vibeskill.pitchbound.ui.GameViewModel
import online.vibeskill.pitchbound.ui.PitchboundRoot
import online.vibeskill.pitchbound.ui.theme.PitchboundTheme

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ads = (application as PitchboundApp).ads
        // Consent and ad loading run in the background; the career is playable immediately and offline.
        ads.start(this)
        setContent { PitchboundTheme { PitchboundRoot(vm, ads) } }
    }
}
