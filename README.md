# Obsidian Roll — an IronSworn dice companion

A portrait-only Android app for solo TTRPG sessions, built for **IronSworn** first.
It is a dice roller *and* a game companion: IronSworn move resolution (action die vs.
challenge dice → Strong Hit / Weak Hit / Miss), a Momentum track, progress tracks,
saved roll presets, roll history, themes, custom backgrounds, sound and vibration.

Designed so the rules/theme are **data, not code**: when you want to play a different
TTRPG later, you add a new theme and a new move set — no engine changes required.

## Features

- **Free dice roller** — d4 / d6 / d8 / d10 / d20 / d100, any combination (`2d10 + 1d6`).
  Results are **summed per die type**, never lumped into one total, and each individual
  die is shown. Optional per-group modifiers.
- **IronSworn moves** — the core move set built in. One tap rolls `1d6 + stat` against
  `2d10` challenge dice and scores the verdict (Strong Hit / Weak Hit / Miss) with
  match detection, exactly like [IronVault](https://ironvault.quest/index.html).
- **Custom moves** — add or edit moves (name, description, stat, dice formula) so you
  can extend the game with your own content.
- **Momentum** — the full −10…+10 track, add-to-roll and burn mechanics.
- **Progress & counters** — IronSworn-style progress tracks (10 boxes × 4 ticks) and
  free counters for anything else.
- **Roll history** — every roll recorded with dice, values and verdict.
- **Saved presets** — store any recipe (`2d10 + 1d6 + 2`) as a one-tap button.
- **Themes** — IronSworn's dark "iron & ember" look by default; themes are JSON
  definitions (colors + imagery) so new TTRPG themes plug in without code changes.
- **Custom background** — pick any picture from your device; the UI adapts a
  readable scrim over it automatically.
- **Sound & vibration** — dice rattle, verdict chimes; vibration is on by default and
  both are toggleable.

## Getting started (build it yourself)

You need [Android Studio](https://developer.android.com/studio) (Koala or newer).

1. Clone this repository.
2. Open it in Android Studio and let Gradle sync (it downloads everything else).
3. Plug in your phone with USB debugging enabled, press **Run ▶** — or
   `Build > Build App Bundle(s)/APK(s) > Build APK(s)` and install the APK.

Command line alternative: `./gradlew :app:assembleDebug` (needs a JDK 17).

See [docs/BUILDING.md](docs/BUILDING.md) for details and troubleshooting.

## Documentation

| Document | What it covers |
| --- | --- |
| [docs/BUILDING.md](docs/BUILDING.md) | Building, installing, signing a release APK |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Code layout, data flow, where everything lives |
| [docs/THEMING.md](docs/THEMING.md) | How themes work, how to add a theme for another TTRPG |
| [docs/CUSTOMIZING.md](docs/CUSTOMIZING.md) | Adding moves, presets, images, sounds — step by step |
| [docs/WALLPAPERS.md](docs/WALLPAPERS.md) | Nine Ironlands region wallpapers, source art, and conversion prompts |

## Roadmap ideas

- More theme packs (e.g. Starforged-style sci-fi)
- Oracle tables / random prompts
- Character sheet slots (stats editable per campaign)

## License

Personal project — do what you like with it.
