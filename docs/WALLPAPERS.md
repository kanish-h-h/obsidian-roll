# Ironlands Region Wallpapers

Nine portrait wallpaper designs for the Obsidian Roll app, one for each region of
the Ironlands. The SVG source artwork lives in `art/ironlands/`; it is kept outside
Android's `res/` directory because these are source SVGs, not Android drawables.

Convert them to PNG at **1080×1920 (9:16)** or generate higher-resolution versions
using the prompts below. The dark palettes and subtle vignettes are designed to stay
readable when the app applies its theme scrim.

## Wallpapers

| File | Ironlands region | Scene | Palette |
| --- | --- | --- | --- |
| `wallpaper_barrier_islands.svg` | Barrier Islands | Moonlit archipelago, sandy islands, sea stacks, and a beacon | Deep blue, teal, pale sand |
| `wallpaper_ragged_coast.svg` | Ragged Coast | Jagged cliffs, heavy surf, rain, and a broken ship | Charcoal, slate, sea foam |
| `wallpaper_deep_wilds.svg` | Deep Wilds | Ancient forest, mist, a rune stone, and fireflies | Forest green, moss, rune gold |
| `wallpaper_flooded_lands.svg` | Flooded Lands | Drowned houses, dead trees, reflections, and low mist | Blue-green, grey, muted teal |
| `wallpaper_havens.svg` | Havens | Lantern-lit harbour village, docks, and a small boat | Navy, warm amber, wood brown |
| `wallpaper_hinterlands.svg` | Hinterlands | Rolling fields, stone walls, a farmstead, and a country road | Olive, dusk purple, warm gold |
| `wallpaper_tempest_hills.svg` | Tempest Hills | Storm clouds, lightning, rain, and wind-bent trees | Indigo, violet, electric blue |
| `wallpaper_veiled_mountains.svg` | Veiled Mountains | Snow peaks, moonlight, layered mist, and pine silhouettes | Slate blue, ice white, shadow navy |
| `wallpaper_shattered_wastes.svg` | Shattered Wastes | Broken spires, fractured ground, glowing cracks, and dust | Burnt orange, charcoal, plum |

## AI Image Generation Prompts

Use these prompts with any image generator (Midjourney, DALL-E, Stable Diffusion,
etc.). Each prompt specifies **portrait orientation (9:16)**, a **dark, moody
palette**, and **no text or UI**, so the result works behind the app's interface.

### 1. Barrier Islands

```
The Ironlands Barrier Islands at night, a chain of low sandy islands and sea stacks
in calm dark water, a small beacon glowing on one island, full moon and sparse stars,
deep blue and teal palette, cinematic Nordic dark fantasy, portrait orientation,
highly detailed, no text or UI --ar 9:16
```

### 2. Ragged Coast

```
The Ironlands Ragged Coast in a storm, jagged black cliffs, heavy waves, rain, and
a broken shipwreck in the surf, cold charcoal and slate palette, cinematic Nordic
dark fantasy, portrait orientation, highly detailed, no text or UI --ar 9:16
```

### 3. Deep Wilds

```
The Ironlands Deep Wilds, an ancient primeval forest at night with towering trees,
low mist, a mossy standing stone carved with a glowing rune, and tiny fireflies,
forest green and moss gold palette, mysterious cinematic dark fantasy, portrait
orientation, highly detailed, no text or UI --ar 9:16
```

### 4. Flooded Lands

```
The Ironlands Flooded Lands, a drowned village with half-submerged houses and dead
trees in still black water, faint reflections, low mist, and a pale moon, blue-green
and grey palette, haunting cinematic dark fantasy, portrait orientation, highly
detailed, no text or UI --ar 9:16
```

### 5. Havens

```
The Ironlands Havens, a safe harbour village at night with warm lanterns, wooden
docks, small longhouses, a palisade, and a boat on calm water, navy and amber palette,
welcoming but cinematic Nordic dark fantasy, portrait orientation, highly detailed,
no text or UI --ar 9:16
```

### 6. Hinterlands

```
The Ironlands Hinterlands at dusk, rolling farmland and moorland, old stone walls,
a winding country road, a small farmstead with one warm lit window, distant forest,
olive and dusk purple palette with warm gold accents, cinematic dark fantasy,
portrait orientation, highly detailed, no text or UI --ar 9:16
```

### 7. Tempest Hills

```
The Ironlands Tempest Hills during a violent storm, dark rolling hills, lightning,
heavy rain, low clouds, and wind-bent trees, indigo violet and electric blue palette,
dramatic cinematic dark fantasy, portrait orientation, highly detailed, no text or UI
--ar 9:16
```

### 8. Veiled Mountains

```
The Ironlands Veiled Mountains at night, towering snow-covered peaks disappearing
into layered mist, a bright moon behind clouds, and dark pine silhouettes in the
foreground, slate blue and ice white palette, majestic cinematic dark fantasy,
portrait orientation, highly detailed, no text or UI --ar 9:16
```

### 9. Shattered Wastes

```
The Ironlands Shattered Wastes, a fractured desert of broken stone spires and jagged
rock formations with faintly glowing cracks in the ground, blowing dust, burnt orange
charcoal and plum palette, apocalyptic cinematic dark fantasy, portrait orientation,
highly detailed, no text or UI --ar 9:16
```

## Converting the SVGs

With [`rsvg-convert`](https://gnome.org/projects/librsvg/) installed, convert all
nine files from the repository root:

```bash
mkdir -p /tmp/ironlands-png
for svg in art/ironlands/*.svg; do
  name=$(basename "$svg" .svg)
  rsvg-convert -w 1080 -h 1920 "$svg" -o "/tmp/ironlands-png/$name.png"
done
```

You can also upload an SVG to an online converter such as
[svgtopng.com](https://svgtopng.com), or use the AI prompts above for a more
painterly result.

## Using the Wallpapers in the App

1. Convert or generate a portrait PNG.
2. Transfer it to your phone.
3. In Obsidian Roll, open **More ▸ Background Picture** and choose the PNG.
4. The app crops it full-screen and dims it with the active theme's `scrimAlpha`
   so text remains readable.

For busier images such as **Tempest Hills** or **Shattered Wastes**, consider
raising `scrimAlpha` to `0.8` or higher in the theme definition.

### Option B: Add a wallpaper as a built-in background

To ship a region image with the app, add its PNG to `app/src/main/res/drawable/`
and wire it into the background selection code. The procedural `BackgroundStyle`
approach is documented in [THEMING.md](THEMING.md).

## Design Notes

- All wallpapers use **portrait 9:16** dimensions because the app is portrait-only.
- All scenes are intentionally dark; the app's default `scrimAlpha` is `0.72`.
- The SVGs are editable vector source artwork. Keep them in `art/ironlands/`, not
  in Android resource directories, unless you convert them to PNG or Android
  VectorDrawable XML.
- Region names and palettes can be changed independently of the dice engine.
