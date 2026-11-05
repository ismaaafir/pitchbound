# QA report — Pitchbound 0.1.0 (versionCode 1)

Date: 5 Nov 2026 · Commit tested on device: `6476777` (game code unchanged since; later commits only touch tests and screenshots)

## What was executed

| Check | Where / how | Result |
|---|---|---|
| Core rules: 19 tests incl. 200 complete simulated careers, save round-trip at every step, process-death resume, v1→v2 migration, corrupt/future save refusal, season rollover, reward exactly-once (bonus, retake, fitness, extra offer), interstitial caps incl. first-session grace | Kotlin 2.2.21 JVM in the cloud workspace, and JUnit 6 in GitHub Actions (`:core:test`) | **19/19 pass** |
| Balance | Same suite: focused player reaches the top division at a median age of 24, peaks around 84 overall; random play 34/60 careers, median age 31; idle player stays ~div 2.8, peak 50 | As designed |
| Clean install → age screen → new career → training → match → event → full 10-week season → transfer → upgrade, through the real UI | GitHub Actions emulator: sdk_gphone64_x86_64, Android 15 (API 35), 1080×2400, run 42119050879 | **Pass** (64 s) |
| Process termination: force-stop, relaunch in a new process | Same emulator, `ResumeTest` | **Pass**: career id, weeks, coins, season identical |
| Internet required: airplane mode on → "No connection" screen; off → gate clears; career unchanged | Same emulator, `ConnectionGateTest` + `ResumeTest` | **Pass** |
| Monkey: 4,000 random events | `adb shell monkey` | **Pass**: no crash, no ANR |
| Screen sizes: 1080×1920 @420 (phone), 1080×1920 @240 (7" tablet), 1440×2560 @280 (10" tablet) | Same emulator with `wm size/density`; store screenshots captured from the real UI | **Pass**: renders, no errors; tablets use a centred 640 dp column |
| Ad unavailable never blocks progress | All emulator runs use the no-ads adapter: reward buttons show "Video not available right now"; the full season still completes | **Pass** |
| Release build | GitHub Actions run 42119078456: signed AAB 8.7 MB, phone APK 4.5 MB, SHA-256 sums; manifest checked: package `online.vibeskill.footballcareer`, AdMob app id `~4889793113`; signer SHA-256 `DA:45:13:CD:…:AE:CB:AF:F8` (Vibeskill LLC upload key) | **Pass** |

## Not tested yet (and how to close it)

1. **Real AdMob ads on a device** (test units in debug, real units in release): rewarded and interstitial show/close, interrupted rewarded callback, consent form in the EEA. Needs a phone: install `pitchbound-0.1.0-1-debug-testads.apk` from the GitHub release, play to week 4+, and tap a reward button. Real units serve only after the AdMob app review, which happens once the Play listing is linked.
2. **Physical devices**, low-end hardware, Android 7–9 (minSdk 24). Only API 35 was emulated.
3. **Player comprehension** without explanation (first-session onboarding) has not been tested with real people; the coach tips cover week 1.
4. **No hands-on review of competitor games**: the evidence log is based on store listings and reviews only (see `01-evidence-log.md`).

## Known limitations
- The splash screen uses a simple vector mark, not the Leonardo art.
- Translations (pt-BR, es-419, tr-TR) are store-listing only; the game UI is English.
- Leonardo free-plan licence terms for commercial use must be confirmed by the owner before shipping the icon.
