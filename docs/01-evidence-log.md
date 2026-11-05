# Evidence log — Pitchbound (football career simulator)

Captured 5 November 2026, 20:44–21:10 UTC. Tags: **OBSERVED** (seen directly on a live page), **INFERRED** (reasoned from observed facts), **PROPOSED** (a decision for our game). Confidence: H / M / L.

**What was NOT done:** no competitor app was installed or played. No Android device or emulator was operated in this session. Every gameplay statement below comes from store listings, their descriptions and user reviews — descriptions and screenshots are not proof of actual gameplay. No ad trigger was observed in a running app; ad placements listed are the developers' own claims.

## 1. Benchmark identity (verified on live Google Play listings)

| App | Developer (listing) | Package ID | Version | Updated | Downloads | Rating | Flags | Conf. |
|---|---|---|---|---|---|---|---|---|
| Football Career - Boot Room | Jaarlo (Kaarlo Esko Emil Jännäri, Helsinki) | `com.bootroom.career` | 2.5 (AppStoreSpy), not shown on Play | 2026-11-04 | 10K+ | 4.1 (~80 reviews) | Ads, IAP, 3+ | H |
| Starkick: Football Career | Bam Vortex Games (Muhammet Mustafa Balcı) | `com.footballcareerrise.game` | not shown | 2026-11-05 | 10K+ | 4.6–4.7 (~1K reviews) | Ads, IAP, 3+, users interact | H |
| Phenom Soccer: Football Career | mrsponkie (Buccianttini Saverio, Livorno) | `it.phenomsoccer.app` | 1.19.0 | 2026-11-05 | 50K+ | 4.9 (~2.3K) | Ads, paid unlock, 3+ | H |

All three listings exist and match the brief. Package IDs were read from the Play search result links (OBSERVED, H).

## 2. Market estimates (AppStoreSpy classic, Play, sorted by installs/day)

Raw capture: `research/appstorespy_2026-11-05.txt`. AppStoreSpy figures are third-party estimates, not audited installs and not organic share.

| ID | Claim | Tag | Conf. |
|---|---|---|---|
| M1 | "football career" returns 44 listings; top est. installs/day: Starkick 7K (23 d old), Phenom 7K (22 d), **Striker Saga 5K (8 months old)**, Boot Room 3K (1 month), Babuyo 2K (2 y). | OBSERVED | M |
| M2 | Only 5 of 44 listings show ≥1K/day; ~30 show ≤200/day. The niche has a long tail of near-zero titles. | OBSERVED | M |
| M3 | Boot Room: 22K total installs est., 3K/day, released 2026-10-04 — total and daily still don't reconcile as a simple average (brief's warning stands). | OBSERVED | M |
| M4 | Football Career: Striker Saga (`com.kagan.strikersaga`, 100K+, 4.5★, 2.8K reviews) is the one competitor sustaining ~5K/day after 8 months, with $20K est. monthly revenue. It is the strongest "durable" comparator, not just a launch spike. | INFERRED | M |
| M5 | "soccer career" returns only 14 listings vs 44 for "football career": less crowded wording, but much lower search interest (see K-table). | OBSERVED | M |

## 3. Keyword evidence

Raw capture: `research/keywords_2026-11-05.txt`. Both Trends and Keyword Planner measure **Google web search, not Play Store search**; Planner volumes are bucketed ranges.

| ID | Finding | Tag | Conf. |
|---|---|---|---|
| K1 | Keyword Planner (English, all locations): "football career simulator" 10K–100K/mo, YoY +900%, competition Low — the highest-volume exact niche phrase found. | OBSERVED | M |
| K2 | "football career game", "career mode football", "my football career", "football player career simulator": 1K–10K/mo each. | OBSERVED | M |
| K3 | "offline football game" and variants ("best offline football game for android") 1K–10K each; 3-month change −90% on several (seasonal dip). | OBSERVED | M |
| K4 | Trends 12-mo average: football career 45 vs soccer career 11 vs football career game 3. "Football" wording beats "soccer" ~4×. | OBSERVED | M |
| K5 | Seasonality: interest peaks Feb 2026 and Jun–Jul 2026 (World Cup); 1 Nov 2026 index is 18 — the low point of the year. A November launch meets a low-demand window. | INFERRED | M |
| K6 | Top regions for "football career": Uganda, Nigeria, Ghana, Serbia. English-speaking Africa matters for English metadata; these are typically low-eCPM markets. | INFERRED | M |
| K7 | Rising breakout terms: "copero football career" (a competing title name), "new star soccer" (+40%). Brand searches for competitors are rising — the niche is active. | OBSERVED | L |

**PROPOSED keyword plan:** title "Pitchbound: Football Career"; short description leads with "football career simulator" and "offline"; long description uses "football career simulator", "soccer career", "career mode", "offline football game" naturally (not stuffed). Unvalidated for Play search volume.

## 4. Gameplay claims from listings (not hands-on)

| ID | Source | Claim | Tag | Conf. |
|---|---|---|---|---|
| G1 | Boot Room listing | Start at 16 in bottom division; play ages 16–36; one week at a time. | OBSERVED (description) | M |
| G2 | Boot Room | Match modes: Play (swipe to shoot, free kicks), Watch, Instant. | OBSERVED (description) | M |
| G3 | Boot Room | XP from every match is spent on six attributes (pace, shooting, passing, dribbling, defending, physical). | OBSERVED (description) | M |
| G4 | Boot Room | Weekly break activity choice: rest, training camp, squad time, media/sponsor work; post-match visits from reporter, manager, agent or teammate. | OBSERVED (description) | M |
| G5 | Boot Room | Contract extensions, holding out for bigger clubs, offers from abroad; 200–320 clubs (listing and AppStoreSpy text disagree). | OBSERVED (description) | M |
| G6 | Boot Room | Ads only on: recovering fitness, replaying a lost match, retaking a missed shot. No banners, nothing auto-plays during matches. Paid "No Ads". | OBSERVED (developer claim) | M |
| G7 | Boot Room | Offline, no account, saved on phone; 7 MB. | OBSERVED (description) | M |
| G8 | Starkick listing | 3D key moments (penalty, free kick, 1v1, header, bicycle kick); swipe-to-shoot with curve. | OBSERVED (description) | M |
| G9 | Starkick | Weekly in-game phone with messages from family, agent, captain, press; past words resurface seasons later. | OBSERVED (description) | M |
| G10 | Starkick | Contract negotiation with length, wage, squad role. Cloud saves; online career needs a connection; live multiplayer penalty duels. | OBSERVED (description) | M |
| G11 | Starkick "What's new" | Recent ad option to boost season bonus and transfer offers. | OBSERVED (changelog) | M |
| G12 | Phenom listing | Match auto-runs; time stops when the ball reaches you, then aim, power, strike. | OBSERVED (description) | M |
| G13 | Phenom | First season free; full career is a one-time purchase; manager mode unlocks at retirement. | OBSERVED (description) | H |
| G14 | Striker Saga listing | XP and levels unlock skill points in Attack, Technique, Physical, Mental; contracts, pay, lifestyle, fame. | OBSERVED (description) | M |
| G15 | Across Boot Room / Starkick / Phenom / Striker Saga | The decisive-moment interaction (time stops → you take the shot) is the shared mechanic; the career wrapper is text and stats. | INFERRED | M |

## 5. Review sample

Sample: **15 reviews** (3 most-visible per listing, 5 listings: Boot Room, Starkick, Phenom, Striker Saga, Babuyo, My Legacy partial), dated 17 Jul – 4 Nov 2026, read from listing pages on 5 Nov 2026. Star ratings were not visible for most. This is small and selected by Play's ordering — treat as directional only. No retention, revenue or paid/organic share is inferred from reviews.

| Theme | Count / 15 | Examples (paraphrased) | Tag |
|---|---|---|---|
| Wants deeper contracts / transfers / big-club offers | 5 | Phenom (contract length, loans, captaincy); Babuyo ×2 (no offers from big clubs); My Legacy (approach top clubs); Striker Saga (progress slows) | OBSERVED, repeated |
| Slow or stalled progression | 4 | Babuyo ×2, Striker Saga, My Legacy (stall after tournament) | OBSERVED, repeated |
| Ads too heavy / premium paywalls | 3 | Striker Saga (locked premium, heavy ads), Babuyo (heavy ads), My Legacy (ads freeze progress) | OBSERVED, repeated |
| Match control / shooting changes disliked | 3 | Boot Room (new penalty system), Boot Room (timing too fast), Starkick (aim lines don't draw) | OBSERVED, repeated |
| Repetition of events / news | 2 | Starkick (post-match Q&A repeats), Starkick changelog (fewer repeated moments) | OBSERVED |
| Onboarding confusion | 1 | Boot Room (how do I score?) | OBSERVED, isolated |
| Praise for responsive dev | 3 | Phenom, Boot Room replies within a day | OBSERVED |

## 6. Strengths, weaknesses, one improvement

**Observed strengths**
1. Weekly decision rhythm with a named person asking something after the match (Boot Room G4, Starkick G9) — gives each week a story beat.
2. Small, offline, no account (Boot Room G7) — matches low-end devices and the high-interest African markets (K6).
3. Ads tied to optional recovery/retry moments, not forced (Boot Room G6).

**Observed weaknesses**
1. Transfers and contracts feel shallow or blocked (5/15 reviews).
2. Progression stalls mid-career (4/15).
3. Ads and paywalls interrupt progress in some titles (3/15).

**One specific improvement for Pitchbound (PROPOSED):** every career event and every transfer offer shows its consequence *before* you commit (e.g. "+6 reputation, −8 morale, club interest ↑"), and the season-end screen always presents at least one realistic transfer path with the rating you need to reach the next tier. This directly targets weaknesses 1 and 2 and the brief's "a clear consequence should follow each important decision."

## 7. Not tested / requested evidence

- No hands-on playthrough of any competitor (first session, milestone, failed attempt, return session) — **requires a device recording**. The single material gap: a 10-minute screen recording of Boot Room's first session, showing the first match and the first ad offer, would let us calibrate our first-session length and reward pacing. Not blocking for the MVP.
- Upgrade prices, reward amounts and actions-to-transfer for competitors: unknown (listings don't state them).
