# Architecture

Single-module Android app, Kotlin + Jetpack Compose, portrait-locked. No database, no
networking, no DI framework — deliberately small and hackable.

```
app/src/main/java/com/obsidianroll/
├── MainActivity.kt              Compose shell: fullscreen immersive, background, bottom
│                                navigation (Dice / Moves / Character / Map / Chronicle / Codex)
├── core/                        Pure Kotlin, no Android imports — unit-testable logic
│   ├── dice/Dice.kt             DieType, DiceGroup, formula parser, roller (per-type sums)
│   └── ironsworn/Resolve.kt     Stats, action/progress rolls, verdicts, momentum burn, Oracle
├── data/
│   ├── Models.kt                @Serializable data types + AllData (export format)
│   ├── Builtin.kt               Built-in IronSworn moves, world truths, default tracks,
│   │                            counters, themes
│   └── AppStore.kt              DataStore persistence, one JSON blob per collection
├── audio/
│   └── FeedbackManager.kt       SoundPool (res/raw WAVs) + Vibrator
└── ui/
    ├── AppViewModel.kt          All state + all actions; the only class screens talk to
    ├── theme/Theme.kt           ThemeDef → Material3 ColorScheme, serif display type
    ├── components/Widgets.kt    ThemeBackground, DieFace, RollResultCard, VerdictCard,
    │                            ProgressBoxes, SectionHeader
    └── screens/                 RollScreen, MovesScreen (+oracle+editor), CharacterScreen,
                                 MapScreen, ChronicleScreen (+lore), CodexScreen
```

## Data flow

1. Every screen calls methods on `AppViewModel` (one shared instance).
2. The view model computes results with the pure functions in `core/`, triggers
   sound/vibration through `FeedbackManager`, and persists changes through `AppStore`.
3. `AppStore.state` is a single `Flow<AppState>`; the view model exposes it as a
   `StateFlow`, and every screen collects it — UI is a pure function of `AppState`.

## Persistence

Everything lives in one Jetpack DataStore file (`obsidian_roll`), stored as JSON
strings: character, moves, presets, history (capped at 200), tracks, counters,
momentum, sessions (chronicle), lore, world truths, map markers and routes, settings.
`AllData` mirrors all of it and is the export/import format, so a backup restores
*everything* — that is what makes your content portable.

Missing keys fall back to defaults (built-in moves, default tracks), so deleting app
data is always safe.

## Screens

- **Dice** — free roller with presets and history; results are summed per die type.
- **Moves** — IronSworn move book with search/categories, oracle, and live momentum
  burn (verdict card disables burning when momentum ≤ 0 and writes the burn back to
  the character sheet).
- **Character** — identity, stats, momentum, counters, progress tracks
  (rulebook rank marking: Troublesome +3 boxes … Epic +1 tick).
- **Map** — the journey map (bundled Ironlands art or your own picture), tap-to-place
  markers with types, named routes drawn as dashed lines.
- **Chronicle** — sessions (story + auto-captured rolls as callouts), lore with
  `[[wiki-links]]`, and the all-rolls history; the active session auto-opens.
- **Codex** — theme/wallpaper pickers, feedback toggles, move editor, World Truths,
  JSON backup/export, colophon.

## IronSworn resolution (core/ironsworn/Resolve.kt)

- **Action roll**: `1d6 + stat (+ momentum)` vs two `d10` challenge dice.
  Score beats both → **Strong Hit**; beats one → **Weak Hit**; none → **Miss**.
  Equal challenge dice are a **match** (extreme result / "and yet…").
- **Burn momentum**: replaces the action score with the momentum value, then momentum
  resets to the configured reset value (default +2).
- **Progress roll**: two challenge dice vs the track score (ticks ÷ 4), no action die.
- **Ask the Oracle**: two d10 read as a percentile (00 = 100). Yes on ≥ threshold:
  Almost Certain 11, Likely 26, 50/50 51, Unlikely 76, Small Chance 91. A match on the
  two dice adds "and yet…" (extreme result).

Verdict and oracle logic are pure functions — if you add unit tests, put them in
`app/src/test` against `DiceEngine`, `IronSworn`, and `Oracle` (see docs/CUSTOMIZING.md).

## Extending to another TTRPG

Nothing in `core/` knows about IronSworn beyond the five stats and the oracle table,
and both are data: stats live in `Character.stats`, the oracle thresholds in
`OracleOdds`. A new game = a new theme (docs/THEMING.md) + a new move list
(docs/CUSTOMIZING.md). The dice engine already supports arbitrary mixes of
d4–d100 with per-type sums, which covers most systems.
