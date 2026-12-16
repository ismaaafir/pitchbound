# Pitchbound 1.0.0 relaunch (owner brief, 16 Dec 2026)

Goal: 100+ installs a day within 21 days of the relaunch. Stop rule: under 50/day on day 21.

## Phase 0: numbers (Play Console, read 16 Dec 2026)

| Metric | Value |
|---|---|
| Live version | 0.3.0 (versionCode 5), published 12 Dec |
| Crashes / ANRs, 60 days | 1 issue: `androidx.startup.StartupException` in 0.1.1 only (8 users, 18 events, 16–25 Nov). 0.1.2 and 0.3.0: 0 crashes, 0 ANRs |
| Last 28 days | 6.22K impressions → 646 listing visitors → 65 installs (≈10% of visitors; default listing 7.6% over 90 days) |
| Lifetime device acquisitions | ≈71 (Nov 28, Dec 1–15 43) |
| First opens | 24 of 65 acquisitions (37%) |
| Device loss (uninstall or 30 days inactive) | Nov 24, Dec 39: ≈90% of acquisitions |
| Countries (Dec) | BR 5, ES 4, US 4, ZA 4, IR 3, RU 3, IT 2, NG 2, ~30 countries with 1 |
| Search terms | all 570 search visitors bucketed "Other" by Play (privacy threshold) |
| D1/D7 retention, session length | "Data unavailable" (below threshold); no analytics SDK in the app |
| Ratings | 1 rating, 1★ (French review, answered) |

## ASO research (16 Dec 2026)

- AppsXray: "soccer career" is the #1 keyword opportunity on the whole store (opportunity 82, demand 58, difficulty 27). "career sim" 50/29 (opp 76). "football career" 58/43 (opp 59). Gaps used by competitors and not by us: "career simulator", "play soccer", "soccer players", "football career simulator".
- Pitchbound ranks for no tracked keyword.
- AppstoreSpy Classic, Play titles: "football career" 76 apps; "soccer career" 48; "soccer career sim" 8; "football career sim" 12. Localized title phrases are nearly empty: carreira futebol 1 app, futbol kariyeri 1, carrera de fútbol 0, karier sepak bola 0, carrière football 0, carriera calcio 0, fußball karriere 0. Vietnamese "bóng đá" is a big market (24 titles, 29M installs).
- Leaders: Phenom Soccer 10.9K/day (BR 19%, ID 13%, TR 10%, VN 9%, MX 7%; est. ad spend ≈$1.6K/day, updates almost daily; a promo-video change was followed by +286% installs/day). Copero 437/day at 11 days, #1 Brazil top new sports at 133 charted countries.

## What 1.0.0 changes

- Animated deciding moment (`MomentReplay.kt`): top-down pitch, our player, defenders, keeper, ball; run-up, flight along the aimed line, keeper dive, net ripple or save/wide/over/wall; crowd roar, kick, whistle (synthesised, no third-party audio); haptic + camera shake on a goal; tap to skip. Covers one-on-one, edge of the box, free kick, header, penalty (new), tackle.
- First moment in under 60 s: invented name pre-filled, 2×2 position picker, "Start my career" → straight to matchday; the first match always has a key moment (position's signature chance, +10 points of odds). Club choice is still one tap away.
- Rating prompt: Play in-app review after a positive beat (first goal of a session, a promotion, a season award), from day 2, never within 2 minutes of an ad, never offline, max once per 30 days and 3 times total, no pre-prompt, no reward.
- Languages: fr, it, de, vi added; pt/es/tr/id completed and reviewed; per-app language setting (Android 13+).
- Ads: interstitials only after a completed week, never in a new player's first 2 minutes, ≥100 s apart, max 5 a session, never in a key moment; an interstitial is only kept loaded while one could still be shown (fixes loaded-but-never-shown); rewarded preloaded at start and right after each show. Unity Ads bidding adapter added (AdMob mediation group still to be set up in the console).
- Invented league names (Elite / Challenge / Rising / Grassroots League); no real competition names anywhere (unit test).
- Phase 1 tooling: `stability.yml` (API 26/30/33/35 × 2 GB / normal RAM: 50 cold starts, offline, DNS ad-block, consent declined, kill mid-match, monkey) and an R8 regression check that proves it flags the shipped 0.1.1.

## Phase 4: release options

| | Option A: update in place | Option B: fresh release `online.vibeskill.football.career` |
|---|---|---|
| Keeps | 71 installs, 1★ rating, listing history | nothing; a clean listing |
| Charts | not eligible for "Top new" (released Nov) | eligible for "Top new free" for its first weeks (how Copero and StarFoot grew) |
| Listing signals | 10% visitor conversion, ≈90% device loss, crash weeks on record | none yet |
| Work | upload 1.0.0, swap listing | owner unpublishes the old app first; new Play app, new AdMob app + ad units, new Unity Ads project, store listing, content rating, data safety, IARC |
| Risk | slow climb from a weak history | repetitive-content rule if both listings are live: never keep both |
| Saves | kept (same app) | players of the old app start over (different app); there are ~20 monthly users |

Recommendation: **B**. Phase 0 shows no healthy conversion or retention to protect (10% of visitors install, ≈90% of installs are lost, 1★), and the "Top new" charts are the cheapest launch lever in this niche.
Release: all countries at once, on a Tuesday–Thursday (proposed **Tue 22 Dec** or **Wed 23 Dec**: the holiday week has the year's highest install traffic).
