# Theming

The whole look of the app is driven by one data class:

```kotlin
// app/src/main/java/com/obsidianroll/data/Models.kt
@Serializable
data class ThemeDef(
    val id: String,
    val name: String,
    val background: Long,       // page background (ARGB hex)
    val surface: Long,          // cards
    val surfaceVariant: Long,   // chips, dice tokens
    val primary: Long,          // buttons, sums
    val secondary: Long,        // section headers, labels
    val accent: Long,           // die values, strong hits
    val onSurface: Long,        // main text
    val onSurfaceDim: Long,     // secondary text
    val scrimAlpha: Float = 0.72f,  // dimming over a custom background picture
    val backgroundStyle: BackgroundStyle = BackgroundStyle.STONE, // STONE/FOREST/SWAMP/ICE/EMBER
)
```

## Add a theme

The built-ins are the nine Ironlands regions (rulebook p. 112) plus the classic
Iron & Ember look. To add another — for a new region or a whole new game:

1. Open `app/src/main/java/com/obsidianroll/data/Builtin.kt`.
2. Add a `ThemeDef` and append it to `all`:

```kotlin
val STARFORGED = ThemeDef(
    id = "starforged", name = "Starforged",
    background = 0xFF0A0E1A, surface = 0xFF121A2E, surfaceVariant = 0xFF1B2743,
    primary = 0xFF4C6FC8, secondary = 0xFF7C8FA8, accent = 0xFF8FD3FF,
    onSurface = 0xFFE2EAF5, onSurfaceDim = 0xFF8FA0B8,
    backgroundStyle = BackgroundStyle.ICE,
)
```

3. Rebuild. It appears in **More ▸ Theme** automatically.

## Background styles

`BackgroundStyle` (STONE, FOREST, ICE, EMBER) picks the procedural gradient drawn
behind the UI when the user has not chosen their own picture. To add a scene, add an
enum value and a branch in `ThemeBackground` (`ui/components/Widgets.kt`) — the
gradient is just two colors plus a soft radial glow of the theme's primary.

## Custom pictures

Users pick any image in **More ▸ Background Picture**. It is copied into the app's
private storage and drawn full-bleed with `Crop`, dimmed by `scrimAlpha` of the theme
background so text stays readable on any photo. Raise `scrimAlpha` (→1.0) for busy
images, lower it (→0.5) for dark ones.

## Typography

Titles use `FontFamily.Serif` (defined in `ui/theme/Theme.kt`) for an iron-age feel.
To ship a real font, drop a `.ttf` into `app/src/main/res/font/` and swap
`FontFamily.Serif` for `FontFamily(R.font.your_font)`.

## Design notes

- Themes are always dark on purpose: dice apps get used in dim rooms, and the ember
  palette is the IronSworn mood. If you want light themes, add an `isDark: Boolean`
  to `ThemeDef` and branch in `toColorScheme()`.
- Every color a screen uses comes from `MaterialTheme.colorScheme` — never hard-code
  colors in screens, or a new theme will look broken.
