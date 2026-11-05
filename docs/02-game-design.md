# Pitchbound — game design (MVP)

**Name:** Pitchbound: Football Career · **Package:** `online.vibeskill.footballcareer` · **Status:** first playable slice, PROPOSED design validated by simulation only (no player tests yet).

## Positioning against the field

The research (see `01-evidence-log.md`) shows that the strongest titles share a decisive moment inside each match, and that player complaints cluster on three things: shallow transfers, stalled progression and ads or paywalls that block progress. Pitchbound competes on clarity and fairness rather than on 3D content:

| Lever | What Pitchbound does | Why |
|---|---|---|
| Every choice shows its price | Event choices, training rows, key-moment options and transfer offers all show the exact effect or odds *before* you commit | Targets weakness #1 and the brief's "clear consequence" rule |
| Transfers you can plan | Season-end screen states the reputation and squad level the next division needs; at least one offer is always present | 5 of 15 sampled reviews asked for better transfers/contracts |
| No stall | Simulations show a focused player reaches the top division at a median age of 24 and keeps improving to ~84 overall; an idle player stays in the lower divisions | 4 of 15 reviews complained of stalled progression |
| Ads never gate progress | Four opt-in reward videos, one capped interstitial only after a completed week | 3 of 15 reviews complained about ads/paywalls |
| Small and fast | Native Kotlin/Compose, no account; 4.5 MB APK. Internet required (owner decision: every session can show ads) | High search interest from low-end-device markets |

## Screen / state map

```
First launch ──► New career: name + position ──► pick 1 of 3 bottom-division clubs (strength, role, wage shown)
                                                   │
                         ┌─────────────────────────┘
                         ▼
   ┌──────────── WEEK tab (state machine in core) ─────────────────────────────────┐
   │ TRAINING ─(train attr / rest / sponsor)─► PRE_MATCH ─(Kick off)─► [KEY_MOMENT]│
   │    ▲                                                     │ (pick 1 of 3,     │
   │    │                                                     │  odds shown)      │
   │    │                                                     ▼                   │
   │    │                                              POST_MATCH (score, rating, │
   │    │                                              wage+bonus, optional       │
   │    │                                              rewarded "double bonus")   │
   │    │                                                     │ Continue          │
   │    │                         ┌───────────────────────────┤                   │
   │    │                         ▼ (60% of weeks)            ▼ (otherwise)       │
   │    │                   EVENT (2–3 choices,          advance week ──► natural │
   │    │                   effects previewed)           break: capped            │
   │    │                         │                      interstitial check      │
   │    │                         ▼                           │                   │
   │    │                   EVENT_OUTCOME ─ Next week ────────┘                   │
   │    └──────────────── week < 10 ◄─────────────────────────┘                   │
   │                         week = 10 ──► SEASON_END (table, honours, offers)    │
   │                                         │ accept offer → age+1, new season   │
   │                                         └──► age > 34 ──► RETIRED (summary,  │
   │                                                            hall of fame, new │
   │                                                            career)           │
   └──────────────────────────────────────────────────────────────────────────────┘
 Other tabs (available any time except mid-match/mid-decision for buying):
   UPGRADES  – buy +1 attribute (price grows with level) · hire Trainer / Physio / Agent
   CAREER    – profile, attribute bars with training progress, season history, hall of fame, privacy options
   LEAGUE    – current division table with promotion/relegation markers
```

## Core loop specification

1. **Train** (one choice per week): +progress on one attribute (gain = 0.6 × trainer 1.3 × age factor × low-fitness 0.6; −14 fitness), or **Rest** (+28 fitness, +4 morale), or **Sponsor work** (coins = 40 + 6·reputation/5, −5 fitness).
2. **Play** the fixture. Squad role comes from overall vs club strength: starter (≥ strength + 2), rotation (≥ strength − 7, plays 60% of weeks), bench (plays 25%). Team scores are Poisson draws from both strengths, nudged by your overall and morale.
3. **Key moment** (35–75% of played matches by position): one of five scenarios; three options, each uses two attributes; odds = 0.42 + bias + (avg attrs − opponent strength) × 0.012, clamped 6–88%. Success = goal (or tackle) and a rating boost.
4. **Collect**: weekly wage; match bonus scales with rating, goals, assists and division; reputation moves with rating.
5. **Career event**: data-driven (18 events in `events.json`), conditions on age, reputation, morale, fitness, role, last rating; cooldowns and per-career caps prevent repetition.
6. **Upgrade** with coins at any calm moment.
7. **Advance**: weekly fitness recovery; after 10 weeks, season end → promotion/relegation (1 up, 1 down per division), reputation update, honours, transfer offers → next season. Retire after age 34 (18 seasons, 180 weeks).

**Meaningful-choice check (simulated, 40 paired careers):** a focused player peaks at overall ~88 and always reaches the top division; an idle player peaks at ~50 and averages division 2.8 as best. Training and spending clearly matter.

## Economy model (tuning in `core/src/main/resources/pitchbound/tuning.json`)

| Source / sink | Amount | Notes |
|---|---|---|
| Weekly wage | Tier 4: 120 · T3: 280 · T2: 650 · T1: 1,500 coins × role (starter 1.0, rotation 0.8, bench 0.6) × Agent 1.1 | Paid every week, played or not |
| Match bonus | (rating − 5.5) × 60 + 50/goal + 25/assist, × division multiplier (T4 1.0 … T1 4.0) | Only if you played |
| Rewarded bonus | = match bonus again, cap 6,000 | Optional, once per match (token) |
| Signing bonus | 3 × new weekly wage | On every transfer or renewal |
| Sponsor work | 40 + 6 × reputation / 5 | Instead of training |
| Events | 300–400 coins (two events) | Rare |
| Attribute +1 | 300 × 1.08^(level − 40), rounded to 10: lvl 40 → 300, 50 → 650, 60 → 1,400, 70 → 3,020, 80 → 6,520, 90 → 14,070 | Steep late curve prevents runaway stats |
| Personal trainer | 2,200 one-time | +30% training progress |
| Physio | 1,600 one-time | +6 weekly fitness recovery |
| Agent | 3,200 one-time | +1 summer offer, +10% wages |

Simulation (200 careers): maximum single-season income 32,720 coins against a guard of 60,000; no negative balances; no dead ends.

**Progression curve (60 simulated "focused" careers):** overall 48 → 61 (age 21) → 72 (25) → 80 (29) → 84 (33); division 4 → 1 by about age 25 (median first top-division season at 24). Random play reaches the top division in 34/60 careers, median age 31.

## Ad placement map (owner's `ad-placement-ux` skill + AdMob policy)

| Placement | Type | Trigger | Cap / rule |
|---|---|---|---|
| Post-match "double your bonus" | Rewarded (opt-in) | Button after a match with a bonus | Once per match (token `rw:`) |
| Post-match "retake the missed shot" | Rewarded (opt-in) | Button after a missed attacking key moment | Once per match (token `rt:`); re-roll at the shown odds; a goal updates score, stats, rating, bonus |
| Training "full fitness" | Rewarded (opt-in) | Button on a training week when fitness < 70 | Once per week (token `fit:`) |
| Summer window "one more offer" | Rewarded (opt-in) | Button at season end, only when a club would really offer | Once per season (token `xo:`) |
| Week break | Interstitial | After a fully completed week | ≥ 3 weeks apart, ≥ 90 s apart, none in the first 2 min of the first session, none within 30 s of a rewarded ad, max 8 per session |

Never: on launch or exit, during training choice, a match, a key moment, an event decision or the transfer choice; no banners; no app-open ads. If an ad is not loaded the button shows "Video not available right now" and the game continues. Every token is stored in the save, so a duplicate callback, a reload or process death can never grant twice. Audience: 13+ only (owner decision): no age screen; ads not child-directed, max rating T, personalised only with consent. The game needs an internet connection; without one it shows a "No connection" screen and keeps the career saved.

## Prioritized backlog

**P0 — first playable (done in code, simulation-tested; device test pending)**
1. Create player, pick fictional club, 18-season career, retire, hall of fame.
2. Six attributes, weekly training/rest/sponsor, match model, key moment with visible odds.
3. 18 data-driven events with previewed effects.
4. Upgrades (attributes + 3 staff), transfers/renewals, promotion/relegation across 4 divisions.
5. Versioned local save on the phone (atomic write + backup), migration v1→v2, corruption handling.
6. Onboarding coach tips for the first week.
7. AdMob through an adapter, UMP consent, test ads, rewarded + capped interstitial.
8. Analytics events (no personal data).

**P1 — before store release**
1. Device QA on 2+ screen sizes, airplane mode, process-death test (needs the build on a device).
2. Final launcher icon + feature graphic + screenshots (Leonardo, then cleaned up).
3. Privacy policy page, app-ads.txt on the developer site, Data safety form.
4. Short in-match commentary lines (3–5 per result) to make results feel less like numbers.
5. Simple sound: whistle and goal sting (original or CC0, logged in the asset manifest).

**P2 — after first measurement (7–14 days)**
1. Contract length & squad-role negotiation (top review request).
2. Cup competition and a national-team call-up event chain.
3. Localization tests: Portuguese, Spanish, Turkish.
4. More events (target 40) and position-specific key moments.

**Explicitly deferred:** 3D match simulation, multiplayer, licensed clubs/players, manager mode, many leagues, social feed, cloud accounts.
