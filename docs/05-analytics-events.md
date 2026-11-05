# Analytics events

Defined in `app/.../analytics/Analytics.kt`. Default sink writes to Logcat (`PitchboundEvent` tag) so events can be checked on device. Wire a real provider (e.g. Firebase Analytics) by implementing `AnalyticsSink`. **No player-typed name, no device IDs, no free text** is ever logged.

| Event | Params | Answers |
|---|---|---|
| `first_launch` | — | Installs that opened |
| `session_start` | season, week | Return sessions / cohorts |
| `career_start` | position, club, previous_careers | Setup completion, replay rate |
| `training_choice` | kind, attr | Which choices players value |
| `match_played` | played, rating, goals, tier | Core-loop completion, difficulty |
| `key_moment` | option, odds, scored | Is the decisive moment balanced? |
| `event_choice` | event, choice | Event engagement, dull events |
| `week_complete` | total_weeks | Progression depth per user |
| `tutorial_complete` | — | Onboarding funnel (fires after week 1) |
| `upgrade_bought` | type, id | Economy sink use |
| `season_end` | season, tier, pos, apps, goals | Milestone progression |
| `transfer_accepted` | renewal, tier, season | Transfer system use |
| `career_retired` | seasons, peak | Full-arc completion |
| `rewarded_started` / `rewarded_earned` / `rewarded_unavailable` | coins | Rewarded opt-in and fill |
| `interstitial_shown` | — | Shown impressions per DAU |
| `ad_revenue` | format, micros, currency, precision | Paid event from the AdMob SDK |
| `save_recovered` / `save_damaged` | — | Save reliability |

**Decision gates (from the brief):** tutorial completion < 60% → onboarding work; week 10 (season 1 end) reached by < 30% of starters → core-loop work; rewarded opt-in < 15% of offers → reward value too low; impressions/DAU well below 4 → check fill and the session length before adding placements.
