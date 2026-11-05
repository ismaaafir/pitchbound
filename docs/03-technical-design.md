# Technical design

## Stack choice and why

No existing Android game project was available in the session (the provided folder `D:\MyProjects\rea` is the REA reverse-engineering tool, not an app). A new project was created:

- **Native Kotlin + Jetpack Compose**, one activity, Material 3. The game is menus, text and stats; native keeps the APK small and fast on low-end phones, which matter for the high-interest regions in the keyword research (Nigeria, Uganda, Ghana).
- **`:core` — pure Kotlin/JVM module** with every rule: models, engine, data loading, JSON, save codec, ad *policy*. No Android, no ad SDK. Tested on any JVM.
- **`:app` — Android module**: Compose UI, ViewModel, save repository, AdMob/UMP adapter, analytics adapter.

## Versions (checked on official pages, 5 Nov 2026)

| Item | Version | Source |
|---|---|---|
| Target SDK | 36 (Android 16), required for new apps/updates since 31 Aug 2026 | developer.android.com/google/play/requirements/target-sdk |
| compileSdk | 37 | Compose 1.12 needs compileSdk 37 + AGP 9 (developer.android.com/develop/ui/compose/compiler) |
| minSdk | 24 | Google Mobile Ads SDK minimum (developers.google.com/admob/android/quick-start) |
| Android Gradle Plugin | 9.5.0 (built-in Kotlin, no `kotlin-android` plugin) | developer.android.com/build/releases/gradle-plugin |
| Gradle | 9.8.2 (AGP 9.5 needs ≥ 9.6.0) | docs.gradle.org compatibility page |
| Kotlin / Compose compiler plugin | 2.4.10 | developer.android.com/develop/ui/compose/compiler |
| Compose BOM | 2026.09.00 (material3 1.4.0) | Compose BOM mapping page |
| activity-compose 1.13.0 · lifecycle 2.11.0 · core-ktx 1.19.1 · core-splashscreen 1.2.0 | stable | AndroidX release pages |
| play-services-ads | 25.5.0 | AdMob quick start |
| user-messaging-platform | 4.0.0 | AdMob privacy (UMP) page |
| JUnit | 6.1.3 | docs.junit.org release notes |
| JDK | 17+ (AGP 9.5 minimum 17) | AGP release page |

> Not compiled in this session: the cloud workspace cannot reach Google's Maven repository, so the Android module has **not been built yet**. The core module was compiled and tested with Kotlin 2.2.21. If AGP 9.5 rejects a version pairing at first build, adjust only `gradle/libs.versions.toml`.

## Data model (core/model/Models.kt)

`Player` (attributes, training progress, morale, fitness, reputation, club interest, coins, wage, staff) · `ClubDef` (data) + live `clubTier`/`clubStrength` maps · `Season` (divisions, `Fixture`s, stats) · `SeasonRecord` · `CareerSummary` (hall of fame) · `EventDef` / `ActiveEvent` · `EconomyTransaction` (ledger, last 200 kept) · `TransferOffer` · `MatchReport` with `KeyMoment` · `GameState` (+ `version`, `seed`, `rngState`).

## Determinism

`Rng` is SplitMix64 with its whole state in one `Long`, saved in `GameState.rngState`. Every random draw goes through `withRng`, and the engine iterates data in **data-file order, never map order**. A test found and fixed a divergence caused by map iteration order after reload. Same seed + same choices = identical career, including after a save/load at any step.

## Save format

- JSON, `version` field, current **v2**. `SaveCodec.migrateV1toV2` upgrades older saves (renames `money`→`coins`, adds staff, interest and reward claims).
- Newer-version saves are refused, not guessed. Structural validation after decode (club present, phase-specific state present, no negative coins).
- `SaveRepository`: write to `career.json.tmp` → copy current to `career.prev.json` → rename. On load, falls back to the backup and tells the player. Saves happen on every action, off the main thread, with a conflated channel (latest state wins).

## Ads

- `AdGateway` interface; `AdMobGateway` (real SDK) and `NoAdsGateway` (tests/screenshots).
- UMP flow per Google docs: `requestConsentInfoUpdate` every launch → `loadAndShowConsentFormIfRequired` → `canRequestAds()` → `MobileAds.initialize`. Privacy-options entry point appears in the Career tab when UMP says it's required.
- Debug builds always use Google's public **test** IDs. Release builds use real IDs only if `PITCHBOUND_ADMOB_*` Gradle properties are set; otherwise they also fall back to test IDs.
- **Exactly-once reward:** the engine issues a token per match (`rw:<career>:<season>:<week>`). `claimRewardedBonus` grants once and records the token in the save. Duplicate callbacks, stale tokens and reloads cannot grant twice. The adapter also guards `onEarned`/`onFinished` with atomic flags.
- Interstitial gating is the pure, tested `InterstitialPolicy` (core), asked only after a completed week.

## Build and test commands

```bash
# Core rules + 200-career simulation, no Android SDK needed
./gradlew :core:test                    # JUnit 6
# or, with only a Kotlin compiler (how it was run in this session):
KOTLINC=/path/to/kotlinc ./core/run-core-tests.sh

# Android (needs Android SDK with platform 37 and build-tools 36)
./gradlew :app:assembleDebug            # test ads, .debug suffix
./gradlew :app:assembleRelease          # needs signing.properties
./gradlew :app:bundleRelease            # AAB for Play
```

On Windows use `gradlew.bat`. Set `sdk.dir` in `local.properties` or `ANDROID_HOME`.
