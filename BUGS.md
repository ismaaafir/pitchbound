# Football Career: Pitchbound 1.0.0 — bug log

Found while building and testing the new app. Status: FIXED (commit on `newapp/1.0.0`), OPEN, or WONTFIX with reason.

| # | Found by | Bug | Status |
|---|----------|-----|--------|
| 1 | core tests | Nations matches crashed on `Key nat:BEL missing` (nation ids looked up as clubs) | FIXED: strength/name via `comps.strengthOf` / `comps.teamName` |
| 2 | core tests | Nations tournament never got a winner if the player went out before the final | FIXED: `playNationsRound` advances when no unplayed ties remain |
| 3 | balance test | Income ran away by mid-career (bonuses + sponsors), every upgrade bought by age 22 | FIXED: tuned bonuses, sponsor pay, attribute cost growth 1.09 |
| 4 | core tests | Renewal offer counted as a duplicate club offer | FIXED: test excludes renewals |
| 5 | stability gate API 33 | Monkey run failed on a crash of a system app (`com.google.android.as`) | FIXED in script: only our package's crashes count |
| 6 | device test | "Continue" below the fold after the longer 3–5 moment result list | FIXED: test scrolls; button reachable by scrolling in the app |
| 7 | preview renders | Moment camera cut the crossbar; tackle started inside the attacker; verdict text overflowed | FIXED: camera framed on the bar, pan, start positions, verdict sized to width |
| 8 | language check | Bundled Inter fonts were subset to basic Latin: Turkish ğ ı ş İ, all Vietnamese tone marks and all Cyrillic fell back to the system font mid-word | FIXED: Inter 4.0 subset now covers Latin Extended, Vietnamese and Cyrillic |
| 9 | CI R8 | Release build failed on OkHttp optional TLS providers pulled in by mediation adapters | FIXED: `-dontwarn` rules |
| 10 | club data | A Mexican town name read "Real de Plata" (banned word) | FIXED: "Valle de Plata" |
| 13 | device test (phone 1080x2400) | Tapping a training row low on the screen opened nothing: the timing-drill dialog was an item of the lazy list and was never composed when off-screen (tablets passed) | FIXED: drill dialog moved outside the list |
| 11 | ads | UMP consent form not shown in tests | OPEN until the new AdMob app exists (Google test ids show no form) |
| 12 | ads, RU | Unity waterfall for Russia has no real fill expected (Google paused ads in Russia in 2022; Unity stopped business there) | WONTFIX: game is fully playable without ads |

## Still to run (quality gate)
- Full career per position (striker, winger, midfielder, defender) through the UI, bugs added here.
- Clipped/untranslated text pass on the store screenshot run for all 10 languages.
- Stability gate repeated on the final commit.
