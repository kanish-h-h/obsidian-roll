# IronSworn Location Wallpapers

Four themed wallpaper designs for the Obsidian Roll app, each depicting a location
central to IronSworn's Nordic/viking fantasy setting. SVG source files are in
`app/src/main/res/drawable/` — convert them to PNG (1080×1920) or generate
high-resolution versions using the prompts below.

## Wallpapers

| File | Location | Theme Colors |
| --- | --- | --- |
| `wallpaper_mead_hall.svg` | The Mead Hall | Ember orange, dark stone, firelight |
| `wallpaper_fjord.svg` | The Frozen Fjord | Ice blue, moonlight, aurora |
| `wallpaper_rune_circle.svg` | The Rune Circle | Forest green, standing stones, mystic glow |
| `wallpaper_emberforge.svg` | The Emberforge | Lava orange, volcano, blacksmith sparks |

## AI Image Generation Prompts

Use these prompts with any image generator (Midjourney, DALL-E, Stable Diffusion,
etc.) to create production-quality wallpapers. All prompts specify **portrait
orientation (1080×1920 or 9:16)** and a **dark, moody palette** so UI text stays
readable when the app's scrim is applied.

### 1. The Mead Hall

```
Interior of a Viking mead hall at night, firelight glowing from the central hearth,
wooden pillars and beams, drinking horns on tables, warm ember orange and dark brown
tones, cinematic lighting, dark fantasy atmosphere, portrait orientation, highly
detailed, moody, iron sworn style --ar 9:16
```

### 2. The Frozen Fjord

```
A Nordic fjord at night under aurora borealis, a Viking longship silhouette on
still black water, snow-capped mountains, full moon, ice blue and deep navy palette,
misty atmosphere, cinematic, portrait orientation, highly detailed, dark fantasy
--ar 9:16
```

### 3. The Rune Circle

```
Ancient standing stones arranged in a circle in a misty forest clearing at night,
glowing runes carved into weathered rock, ethereal green and gold light, moss-covered
ground, mysterious Nordic fantasy atmosphere, soft mist, portrait orientation,
highly detailed, dark fantasy --ar 9:16
```

### 4. The Emberforge

```
A volcanic forge where a blacksmith works, lava rivers glowing orange and red,
dark jagged mountains, sparks flying from an anvil, volcano erupting in the background,
 ember orange and charcoal palette, intense heat glow, cinematic dark fantasy,
portrait orientation, highly detailed --ar 9:16
```

## Using the Wallpapers in the App

### Option A: Convert SVG to PNG and use as custom background

1. Convert each SVG to PNG at 1080×1920 (or any portrait resolution).
   - Online: upload the SVG to [svgtopng.com](https://svgtopng.com) or similar
   - CLI: `rsvg-convert -w 1080 -h 1920 wallpaper_mead_hall.svg -o mead_hall.png`
   - Or use the AI prompts above for higher-quality results.
2. In the app, go to **More ▸ Background Picture** and pick your PNG.
3. The app's scrim (dimming overlay) keeps text readable automatically.

### Option B: Add as a built-in background style

To ship a wallpaper with the app, add a new `BackgroundStyle` enum value and draw
the scene in `ThemeBackground()` (`ui/components/Widgets.kt`). See
[docs/THEMING.md](THEMING.md) for details.

## Design Notes

- All wallpapers use a **dark palette** matching the IronSworn "iron & ember" mood.
- The app automatically dims custom backgrounds with the theme's `scrimAlpha`
  (default 0.72), so bright images still keep text readable.
- For busier images (like the Emberforge), consider raising `scrimAlpha` to 0.8+.
- Portrait orientation (9:16) is required — the app is portrait-only.
