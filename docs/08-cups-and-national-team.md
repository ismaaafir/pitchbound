# 0.4.0 plan: Cup competition and national team (next update, not in 0.3.0)

Owner decision, Dec 12 2026: ship 0.3.0 first; cups and national team come as real game systems in 0.4.0.
(0.3.0 only has story events for them: `cup_night`, `national_callup`.)

## 1. Cup (one knockout cup per season, all four divisions)
- 16 clubs: every club in the data enters. Draw at season start (seeded RNG, saved).
- Rounds on fixed league weeks: R16 week 3, QF week 5, SF week 7, Final week 10 (after the last league match).
- On a cup week the week has two matches: league (existing flow) then cup tie. The cup tie reuses PlayMatch/KeyMoment/POST_MATCH with `MatchKind.CUP`.
- Draws go to penalties: new key-moment scenario `penalty` (all positions), odds from SHOOTING + composure (morale).
- Lower-division club vs higher: strength gap matters (giant-killing chance), bonus x2 for an upset win.
- Rewards: coins per round (tuning.json `cup.roundBonus`), reputation +3 per round, +10 and honour "Cup winners {year}" for the final.
- UI: "Cup" badge on the fixture card; a Cup bracket card on the League tab; season-end summary shows the cup run.
- Analytics: `cup_tie {round, won, upset}`.

## 2. National team
- Call-up check at season end and mid-season (week 6): overall >= tuning `national.minOverall` (start 70) and reputation >= 55, or a top-3 league finish with 8+ goals.
- When called up: an international break event (2 matches vs fictional nations, no real country or federation names or crests), each with one key moment.
- Caps and international goals tracked in the Player; shown on the Career tab and Hall of fame.
- Effects: reputation +4 per cap, fitness -6 per match, morale +5; transfer interest +10 after a good tournament.
- Optional summer tournament every 2 seasons (4 matches, group + final) if capped 3+ times.

## 3. Save and tests
- SAVE_VERSION 3: new fields (cup bracket, cup round reached, caps, intlGoals) with defaults so v2 saves load.
- Core tests: bracket is deterministic; each club plays at most one tie per round; v2 save loads into v3; cup rewards once only.
- Device test: GameFlowTest plays one cup tie and one international (tags `cup_*`, `intl_*`), new store screenshot "WIN THE CUP."

## 4. Localisation
- All new strings go through `Tr.t` / `Tr.f` and the 4 i18n tables (tr, pt, es, id).

## 5. Store
- New caption + screenshot: "WIN THE CUP. PLAY FOR YOUR COUNTRY." Release notes in 9 languages.
