# Pitchbound: Football Career

Football career simulator for Android (internet required to play). Package `online.vibeskill.footballcareer` (Vibeskill LLC).

- `core/`: all game rules in plain Kotlin (no Android), with data files in `core/src/main/resources/pitchbound/`. Balance changes go in `tuning.json` and `events.json`.
- `app/`: Jetpack Compose UI, save system, AdMob + consent adapter, analytics adapter.
- `docs/`: evidence log, game design, technical design, store listing, analytics events, asset manifest, QA report.
- `.github/workflows/`: `android-build.yml` builds the signed AAB/APK and publishes a GitHub Release. `device-test.yml` plays the game on an emulator and captures store screenshots.

Builds run in GitHub Actions only (no local Android builds).

## One-time setup in GitHub (repo Settings → Secrets and variables → Actions)
Secrets (same upload key as your other Vibeskill games): `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASS`, `ANDROID_KEYALIAS_NAME`, `ANDROID_KEYALIAS_PASS`.
Variables (after creating the AdMob app; until then builds use Google's test ads): `PITCHBOUND_ADMOB_APP_ID`, `PITCHBOUND_ADMOB_REWARDED_ID`, `PITCHBOUND_ADMOB_INTERSTITIAL_ID`.

## Run the core tests without Android
`./gradlew :core:test`, or with only a Kotlin compiler: `KOTLINC=/path/to/kotlinc core/run-core-tests.sh`
