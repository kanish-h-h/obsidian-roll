# Obsidian Roll — an IronSworn dice companion

A portrait-only Android app for solo TTRPG sessions, built for **IronSworn** first.
It is a dice roller *and* a game companion: IronSworn move resolution (action die vs.
challenge dice → Strong Hit / Weak Hit / Miss), a Momentum track, progress tracks,
saved roll presets, roll history, themes, custom backgrounds, sound and vibration.

Designed so the rules/theme are **data, not code**: when you want to play a different
TTRPG later, you add a new theme and a new move set — no engine changes required.

## Features

- **Free dice roller** — d4 / d6 / d8 / d10 / d20 / d100 as compact cards with −/+
  counters, any combination (`2d10 + 1d6`). Results are **summed per die type**, never
  lumped into one total, and each individual die is shown. Optional per-group modifiers.
- **IronSworn moves** — the full core move set built in (including reference moves
  like *Pay the Price*, *Face Death*, *Turn the Tide*). One tap rolls `1d6 + stat`
  against `2d10` challenge dice and scores the verdict (Strong Hit / Weak Hit / Miss)
  with match detection, exactly like [IronVault](https://ironvault.quest/index.html).
  Momentum is live: the verdict card reads your current momentum, burning is disabled
  when there is nothing to burn, and a burn updates the character sheet instantly.
- **Custom moves** — searchable move book with expandable category folders; add and
  edit moves (name, description, stat, dice formula) from the Codex.
- **Character tab** — identity (name, alias, description), the five stats, momentum
  (−10…+10, burn reset config), counters, and IronSworn progress tracks (10 boxes ×
  4 ticks) with main vows first and other tracks below. Track marking follows the
  rulebook: Troublesome +3 boxes, Dangerous +2, Formidable +1, Extreme +2 ticks,
  Epic +1 tick.
- **Chronicle** — named play sessions that interleave your story text with
  auto-captured rolls shown as Obsidian-style callouts (folded by default, expandable,
  deletable). Obsidian-style Read/Edit toggling, resume-where-you-left-off, markdown
  export, and lore cards (`[[wiki-links]]`) for characters, locations, world facts and
  items — each filed under the session it surfaced in, or kept general.
- **True momentum rule** — momentum is never added to a roll; *Burn Momentum* replaces
  the action score with your momentum (button disabled at ≤ 0) and resets the track.
- **World Truths** — the eleven *Your Truths* questions from the rulebook in the
  Codex; write your own answers to shape your Ironlands.
- **Journey map** — the grayscale *Regions of the Ironlands* map (or your own
  picture): tap to pin places (⌂ home, ⌘ town, ⚔ enemy, ✦ vow site, ⌇ ruin, △ camp),
  link them into named travel routes drawn as dashed lines — the memory of where your
  character has walked.
- **Roll history** — every roll recorded with dice, values and verdict (entries can
  be deleted if you misclick).
- **Saved presets** — store any recipe (`2d10 + 1d6 + 2`) as a one-tap button.
- **Themes** — the nine regions of the Ironlands (Hinterlands, Deep Wilds, Flooded
  Lands, Tempest Hills, …) as dark, high-contrast themes, picked from a dropdown.
  Themes are data definitions so new TTRPG themes plug in without code changes.
- **Custom background** — pick any picture from your device; the UI adapts a
  readable scrim over it automatically.
- **Sound & vibration** — dice rattle, verdict chimes; vibration is on by default and
  both are toggleable.
- **Fullscreen** — the app runs immersive (system bars hidden, swipe to reveal), portrait-locked.
- **Dropdowns everywhere** — any choice with more than two options (theme, odds, stat,
  track, rank, history filter) is a dropdown.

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
