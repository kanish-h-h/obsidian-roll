package com.obsidianroll.data

import com.obsidianroll.core.dice.DiceGroup
import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.core.ironsworn.TrackRank
import kotlinx.serialization.Serializable

/** How a move is rolled. */
@Serializable
sealed interface MoveMode {
    /** Classic action roll: 1d6 + chosen stat vs 2d10. [stat] null = player picks at roll time. */
    @Serializable
    data class Action(val stat: Stat? = null) : MoveMode

    /** Progress move: 2d10 vs the score of a named track. */
    @Serializable
    data class Progress(val trackName: String = "") : MoveMode

    /** Free-form dice formula, e.g. "2d10+1d6". */
    @Serializable
    data class Free(val formula: String) : MoveMode

    /** A rules-reference move with no roll (Pay the Price, Advance, ...). */
    @Serializable
    data object Reference : MoveMode
}

@Serializable
data class Move(
    val id: String,
    val name: String,
    val category: String = "Custom",
    val description: String = "",
    val mode: MoveMode = MoveMode.Action(),
    val builtin: Boolean = false,
)

@Serializable
data class Preset(
    val id: String,
    val name: String,
    val groups: List<DiceGroup> = emptyList(),
)

/** One aligned row of a dice roll callout, e.g. action ▣4 +2 = 6. */
@Serializable
data class DiceRow(
    val label: String,
    val dice: List<Int> = emptyList(),
    val bonus: Int? = null,
    val total: Int? = null,
)

@Serializable
data class RollLogEntry(
    val id: String,
    val atEpochMillis: Long,
    val kind: String,
    val label: String,
    val detail: String,
    val verdict: String? = null,
    val isMatch: Boolean = false,
    val rows: List<DiceRow> = emptyList(),
) {
    companion object {
        const val KIND_FREE = "free"
        const val KIND_MOVE = "move"
        const val KIND_PROGRESS = "progress"
        const val KIND_ORACLE = "oracle"
    }
}

/** Whether a progress track is a main vow (shown first) or another kind of track. */
@Serializable
enum class TrackKind(val label: String) { VOW("Vow"), OTHER("Other") }

/** A quest/journey/fight style progress track: 10 boxes of 4 ticks. */
@Serializable
data class ProgressTrack(
    val id: String,
    val name: String,
    val rank: TrackRank = TrackRank.DANGEROUS,
    val kind: TrackKind = TrackKind.OTHER,
    val ticks: Int = 0,
) {
    val clampedTicks: Int get() = ticks.coerceIn(0, 40)
    val score: Int get() = clampedTicks / 4
    val boxes: List<Int> get() = List(10) { clampedTicks.coerceAtMost((it + 1) * 4) - it * 4 }
}

@Serializable
data class Counter(val id: String, val name: String, val value: Int = 0, val min: Int = 0, val max: Int = 20)

/** Character sheet: name + alias + description + the five stats. */
@Serializable
data class Character(
    val name: String = "Ironsworn",
    val alias: String = "",
    val description: String = "",
    val stats: Map<Stat, Int> = mapOf(
        Stat.EDGE to 2, Stat.HEART to 2, Stat.IRON to 1, Stat.WITS to 3, Stat.SHADOW to 1,
    ),
)

@Serializable
enum class BackgroundStyle { STONE, FOREST, SWAMP, ICE, EMBER }

/** A region wallpaper bundled with the app (drawable resource name). */
@Serializable
data class Wallpaper(val id: String, val label: String, val drawable: String)

/** A theme is data plus an optional bundled wallpaper — see docs/THEMING.md. */
@Serializable
data class ThemeDef(
    val id: String,
    val name: String,
    val background: Long,
    val surface: Long,
    val surfaceVariant: Long,
    val primary: Long,
    val secondary: Long,
    val accent: Long,
    val onSurface: Long,
    val onSurfaceDim: Long,
    val scrimAlpha: Float = 0.72f,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.STONE,
    val wallpaper: String? = null,
)

/** A written story paragraph or an auto-captured roll inside a session chronicle. */
@Serializable
sealed interface JournalItem {
    val id: String
    val at: Long

    @Serializable
    data class Story(
        override val id: String,
        override val at: Long,
        val text: String,
    ) : JournalItem

    @Serializable
    data class Roll(
        override val id: String,
        val entry: RollLogEntry,
    ) : JournalItem {
        override val at: Long get() = entry.atEpochMillis
    }

    /** A lore entry referenced/attached into the session story. */
    @Serializable
    data class Lore(
        override val id: String,
        val loreId: String,
        val title: String,
        override val at: Long,
    ) : JournalItem
}

/** A play session chronicle: your story interleaved with auto-captured rolls. */
@Serializable
data class Session(
    val id: String,
    val title: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val autoCapture: Boolean = true,
    val items: List<JournalItem> = emptyList(),
) {
    val rollCount: Int get() = items.count { it is JournalItem.Roll }
    val storyCount: Int get() = items.count { it is JournalItem.Story }
}

/** A piece of world lore: character, location, world fact, item. Wiki-link with [[Title]]. */
@Serializable
enum class LoreType(val label: String) {
    CHARACTER("Characters"), LOCATION("Locations"), WORLD("World"), ITEM("Items"), OTHER("Other")
}

@Serializable
data class LoreEntry(
    val id: String,
    val type: LoreType = LoreType.OTHER,
    val title: String,
    val text: String = "",
    /** The session this lore belongs to; null = general lore usable everywhere. */
    val sessionId: String? = null,
)

/** One line of the world's truths (Your Truths chapter): category + what you decided. */
@Serializable
data class WorldTruth(val id: String, val title: String, val text: String = "")

@Serializable
enum class MarkerType(val label: String, val glyph: String) {
    HOME("Home", "⌂"), TOWN("Town / steading", "⌘"), ENEMY("Enemy", "⚔"), VOW("Vow site", "✦"),
    RUIN("Ruin", "⌇"), CAMP("Camp", "△"), CUSTOM("Custom", "◈")
}

/** A pin on the journey map. x/y are fractions of the map size (0..1). */
@Serializable
data class MapMarker(
    val id: String,
    val name: String,
    val type: MarkerType = MarkerType.CUSTOM,
    val x: Float,
    val y: Float,
)

/** A journey: an ordered set of markers the character traveled between. */
@Serializable
data class MapRoute(
    val id: String,
    val name: String,
    val markerIds: List<String> = emptyList(),
)

@Serializable
data class Settings(
    val themeId: String = IRONSWORN_THEME,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val customBackgroundPath: String? = null,
    val momentumMax: Int = 10,
    val momentumReset: Int = 2,
    /** "auto" follows the theme wallpaper; "" is procedural; else a wallpaper id. */
    val backgroundScene: String = AUTO_BACKGROUND,
    val mapImagePath: String? = null,
) {
    companion object {
        const val IRONSWORN_THEME = "ironsworn"
        const val AUTO_BACKGROUND = "auto"
        const val PROCEDURAL_BACKGROUND = "procedural"
    }
}

/** Everything the app persists, used for export/import. */
@Serializable
data class AllData(
    val version: Int = 1,
    val character: Character = Character(),
    val moves: List<Move> = emptyList(),
    val presets: List<Preset> = emptyList(),
    val history: List<RollLogEntry> = emptyList(),
    val tracks: List<ProgressTrack> = emptyList(),
    val counters: List<Counter> = emptyList(),
    val sessions: List<Session> = emptyList(),
    val activeSessionId: String? = null,
    val lore: List<LoreEntry> = emptyList(),
    val truths: List<WorldTruth> = emptyList(),
    val markers: List<MapMarker> = emptyList(),
    val routes: List<MapRoute> = emptyList(),
    val momentum: Int = 0,
    val settings: Settings = Settings(),
)

/** Convenient bundle the UI observes. */
data class AppState(
    val character: Character = Character(),
    val moves: List<Move> = emptyList(),
    val presets: List<Preset> = emptyList(),
    val history: List<RollLogEntry> = emptyList(),
    val tracks: List<ProgressTrack> = emptyList(),
    val counters: List<Counter> = emptyList(),
    val sessions: List<Session> = emptyList(),
    val activeSessionId: String? = null,
    val lore: List<LoreEntry> = emptyList(),
    val truths: List<WorldTruth> = emptyList(),
    val markers: List<MapMarker> = emptyList(),
    val routes: List<MapRoute> = emptyList(),
    val momentum: Int = 0,
    val settings: Settings = Settings(),
) {
    val activeSession: Session? get() = sessions.firstOrNull { it.id == activeSessionId }
    val theme: ThemeDef
        get() = BuiltinThemes.byId(settings.themeId) ?: BuiltinThemes.IRONSWORN
}
