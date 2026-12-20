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
        // the app is dark: light status-bar icons, so the clock and battery stay readable
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val app = application as PitchboundApp
        // CI/store testing: `am start --es pb_consent_test eea` asks UMP for the EEA form (only honoured on test devices).
        if (intent?.getStringExtra("pb_consent_test") == "eea") app.ads.consentTestEea = true
        // Ads start from the UI once the neutral age screen has been answered (child-directed settings first).
        setContent { PitchboundTheme { PitchboundRoot(vm, app.ads, app.connectivity, app.agePrefs) } }
    }
}
