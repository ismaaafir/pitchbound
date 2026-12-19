import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// Firebase is wired only when the new app's google-services.json is present (CI writes it from the
// GOOGLE_SERVICES_JSON secret). Without it the app still builds and runs; the crash log stays local.
val hasFirebase = file("google-services.json").exists()
if (hasFirebase) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// AdMob ids of the NEW app (Football Career: Pitchbound) come from repo variables PITCHBOUND_ADMOB_*.
// Until the owner creates that AdMob app, release builds fall back to Google's test ids and say so
// (BuildConfig.ADS_IDS_PENDING); the release workflow refuses to publish a production AAB in that state.
// The old app's ids (~4889793113) must not be reused: they belong to online.vibeskill.footballcareer.
// Test ids are Google's public AdMob test ids (https://developers.google.com/admob/android/test-ads).
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testRewarded = "ca-app-pub-3940256099942544/5224354917"
val testInterstitial = "ca-app-pub-3940256099942544/1033173712"
val testBanner = "ca-app-pub-3940256099942544/9214589741"
fun prop(name: String): String? = (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }

// Signing comes from CI (env vars set by the workflow) or a local, git-ignored signing.properties.
val signing = Properties().apply {
    val f = rootProject.file("signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
    System.getenv("PITCHBOUND_KEYSTORE")?.let { setProperty("storeFile", it) }
    System.getenv("ANDROID_KEYSTORE_PASS")?.let { setProperty("storePassword", it) }
    System.getenv("ANDROID_KEYALIAS_NAME")?.let { setProperty("keyAlias", it) }
    System.getenv("ANDROID_KEYALIAS_PASS")?.let { setProperty("keyPassword", it) }
}

android {
    namespace = "online.vibeskill.pitchbound"
    compileSdk = 37

    defaultConfig {
        applicationId = "online.vibeskill.football.career"
        minSdk = 24
        targetSdk = 36
        versionCode = prop("PITCHBOUND_VERSION_CODE")?.toInt() ?: 1
        versionName = prop("PITCHBOUND_VERSION_NAME") ?: "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signing.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testRewarded\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitial\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$testBanner\"")
            buildConfigField("boolean", "ADS_TEST_MODE", "true")
            buildConfigField("boolean", "ADS_IDS_PENDING", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Release = real ads. Debug builds (and the emulator tests) never request real ads.
            val realApp = prop("PITCHBOUND_ADMOB_APP_ID")
            val idsPending = realApp == null
            manifestPlaceholders["admobAppId"] = realApp ?: testAppId
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"${prop("PITCHBOUND_ADMOB_REWARDED_ID") ?: testRewarded}\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"${prop("PITCHBOUND_ADMOB_INTERSTITIAL_ID") ?: testInterstitial}\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"${prop("PITCHBOUND_ADMOB_BANNER_ID") ?: testBanner}\"")
            buildConfigField("boolean", "ADS_TEST_MODE", "$idsPending")
            buildConfigField("boolean", "ADS_IDS_PENDING", "$idsPending")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig { buildConfigField("boolean", "HAS_FIREBASE", "$hasFirebase") }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.billing)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.unity.ads)
    implementation(libs.unity.mediation.adapter)
    implementation(libs.liftoff.adapter)
    implementation(libs.mintegral.adapter)
    implementation(libs.inmobi.adapter)
    implementation(libs.play.review)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.config)
    // Override the old versions the ads SDK brings in (see libs.versions.toml).
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.fragment)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
