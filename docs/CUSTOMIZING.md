# Customizing

Everything below can be done from inside the running app *or* in code — pick whichever
suits you.

## In the app (no rebuild needed)

- **Add / edit moves** — *Codex ▸ Moves* (new move, or ✏️ on any move).
  Pick how it rolls: **Action** (1d6 + a stat vs 2d10; set a default stat or "Any" to
  choose at roll time), **Progress** (2d10 vs a track score), **Dice** (a free
  formula like `2d10+1d6`), or **Reference** (text-only, no roll — for moves like
  *Pay the Price* where you roll separately).
- **Save a dice recipe** — set up dice on the Dice tab, then *Save recipe as preset*.
  Tap the preset to reroll it any time.
- **Tracks & counters** — *Character ▸ New track / New counter*. Tracks are IronSworn
  progress tracks (10 boxes × 4 ticks = score 0–10); counters are free number gauges
  (health, spirit, supply…).
- **Momentum** — *Character ▸ Momentum*: −10…+max, with max and burn-reset values. Per the
  Ironsworn rule momentum is **never added** to a roll: on any action roll, **Burn
  Momentum** on the verdict card **replaces** your action score with the momentum value
  (the action die is discarded), then the track resets to the burn-reset value. The
  burn button is disabled when momentum is 0 or lower.
- **Ask the Oracle** — the card at the top of *Moves*. Type the question, pick the
  odds, ask. A match on the two dice flags "and yet…" (extreme result).
- **Character identity** — *Character ▸ ✏️*: name, alias, description, and the five stats (Edge, Heart, Iron,
  Wits, Shadow). Move cards show your stat value on each chip.
- **Theme & background** — *Codex ▸ Region of the Ironlands* (dropdown) and
  *Wallpaper scene* (dropdown); or pick any picture as the background.
- **Chronicle** — name a session on the Chronicle tab, then just play: rolls are
  auto-captured (toggle it per session) as folded callouts. Write story lines between
  rolls — each line supports Obsidian-style `[[wiki-links]]`. Roll callouts fold open
  with a tap and can be deleted individually (misclick protection). Export a session
  as Markdown when the saga is told. The live session re-opens automatically; when
  none is live you land on the session list.
- **Lore** — *Chronicle ▸ Lore*: cards for Characters / Locations / World / Items /
  Other, filed under the session they surfaced in (new lore from a live session joins
  it; a dropdown in the editor moves it between sessions or to *General*). Cards show
  a type glyph, a two-line excerpt and their session; link entries with `[[Title]]`;
  tapping a link opens the entry (or offers to create it). Attach lore into the live
  session's story.
- **World Truths** — *Codex ▸ World Truths*: the eleven rulebook questions
  (The Old World, Iron, Legacies, …). Tap *Write* on a truth to record your answer.
- **Journey map** — *Map*: the bundled grayscale *Regions of the Ironlands* map (or
  your own picture). Place markers (home ⌂, town ⌘, enemy ⚔, vow site ✦, ruin ⌇,
  camp △, custom ◈) by tapping the map in *Place marker* mode — each pin shows its
  line-art glyph and name; markers sit as compact chips below. Create a *route* and
  tap markers in travel order to draw a dashed journey line. Use your own picture as
  the map — pins and routes are kept.
- **Backup** — *Codex ▸ Export everything as JSON* writes one file with moves,
  presets, history, sessions, lore, world truths, map markers/routes, tracks,
  counters, momentum and settings. Import restores it. This is how you move a
  campaign between phones or share a move set with a friend.

## In code

### Add a die type (e.g. d12)

`app/src/main/java/com/obsidianroll/core/dice/Dice.kt` → add `D12(12, "d12")` to
`DieType`. The Dice tab, formula parser and presets all pick it up automatically.

### Ship extra moves by default

`app/src/main/java/com/obsidianroll/data/Builtin.kt` → add entries to `Builtins.moves()`
(they get the `builtin = true` flag so *Restore built-in moves* knows them). Users who
already have data keep their own list; new installs get the new moves.

### Add an Oracle-style table (e.g. Action/Theme prompts)

The engine rolls `random.nextInt(100) + 1`-style values in `Oracle`. Add a table as a
`List<String>` in `Builtins` and index it with `random.nextInt(list.size)` from a small
composable next to the oracle card (see `OracleCard` in `MovesScreen.kt`).

### Change sounds

Replace the WAVs in `app/src/main/res/raw/` (`dice_rattle`, `dice_impact`,
`verdict_strong`, `verdict_weak`, `verdict_miss`, `click`). Keep them short and mono;
SoundPool plays them as-is. They are synthesized — regenerate variants by editing
`/tmp/gen_sounds.py`-style scripts (plain Python, `wave` module).

### Add unit tests for the rules

`core/` has no Android imports, so plain JUnit tests work:

```kotlin
// app/src/test/java/com/obsidianroll/DiceTest.kt
class DiceTest {
    @Test fun `parses 2d10+1d6`() {
        val groups = DiceEngine.parseFormula("2d10+1d6")!!
        assertEquals(listOf(DieType.D10 to 2, DieType.D6 to 1), groups.map { it.die to it.count })
    }
    @Test fun `strong hit needs to beat both`() {
        assertEquals(Verdict.STRONG_HIT, Verdict.of(8, 7, 3))
        assertEquals(Verdict.WEAK_HIT, Verdict.of(7, 7, 3))
        assertEquals(Verdict.MISS, Verdict.of(3, 7, 7))
    }
}
```

(Add `testImplementation("junit:junit:4.13.2")` to `app/build.gradle.kts` — the project
doesn't ship test dependencies yet.)

## Where the numbers come from

- Move stats and the oracle thresholds follow Shawn Tomkin's **Ironsworn** (free
  rulebook, CC-BY) — the same semantics the [IronVault](https://ironvault.quest/index.html)
  plugin implements. This app is an unofficial companion tool.
