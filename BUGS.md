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
| 14 | full careers (tools/sim) | Defenders scored ~100 career goals with 5 assists: too many shooting moments for the position | FIXED: defender moments 7 tackle / 2 header / 1 long shot / 1 long pass (now ~75 goals, ~18 assists) |
| 15 | full careers (tools/sim) | Trophy cabinet listed 40–60 single awards by retirement (every Player of the Month on its own line) | FIXED: titles listed one by one, awards grouped with count and years |
| 16 | store screenshot run, 10 languages | "7th in …" and "N sessions" / "levels up this session" were never translated; translated table lines got "7thº" (English suffix inside the pt/es/tr marks) | FIXED: ordinals are bare numbers outside English, patterns translated per language |
| 17 | store screenshot run (ru, de) | Long league names ran right up to the OVERALL label in the top bar | FIXED: gap + two-line ellipsis |
| 18 | store screenshot run | An emulator "Pixel Launcher isn't responding" box covered the tablet screenshots | FIXED in scripts: error dialogs hidden, system dialogs closed before each capture |
| 19 | stability gate (kill mid-match) | Reported "restored=no" on 4 of 4 finished emulators, yet screenshots show the key moment restored exactly. The script looked for the option rows, which sit below the fold under the larger 1.0 moment picture | FIXED in script: also accepts the moment picture tag. App behaviour was correct |
| 11 | ads | UMP consent form not shown in tests | OPEN until the new AdMob app exists (Google test ids show no form) |
| 12 | ads, RU | Unity waterfall for Russia has no real fill expected (Google paused ads in Russia in 2022; Unity stopped business there) | WONTFIX: game is fully playable without ads |

## Full careers (engine, every position, 3 countries each) — `tools/sim/FullCareers.kt`
12 careers from 17 to retirement (34) with save round-trip every season and invariant checks (coins, fitness,
morale, contract years, offers at every season end, no stuck phases): **no crashes, no invariant failures**.
Every career reached the top division, was captain, played cup and national-team games; 10 of 12 won a league or cup.
Strikers score ~1.2 goals per appearance (arcade pace, by design for a moments game); midfielders ~0.45 + ~0.5 assists.

## Still to run (quality gate)
- A first season per position through the real UI on a phone emulator (device test covers the striker).
- Second clipped/untranslated text pass on the next screenshot run (first pass found #16 and #17).
- Stability gate repeated on the final commit.
