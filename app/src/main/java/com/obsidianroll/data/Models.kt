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

@Serializable
data class RollLogEntry(
    val id: String,
    val atEpochMillis: Long,
    val kind: String,
    val label: String,
    val detail: String,
    val verdict: String? = null,
    val isMatch: Boolean = false,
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

/** A theme is pure data — add one for another TTRPG without touching UI code. */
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
)

@Serializable
data class Settings(
    val themeId: String = IRONSWORN_THEME,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val customBackgroundPath: String? = null,
    val momentumMax: Int = 10,
    val momentumReset: Int = 2,
) {
    companion object {
        const val IRONSWORN_THEME = "ironsworn"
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
    val momentum: Int = 0,
    val settings: Settings = Settings(),
) {
    val theme: ThemeDef
        get() = BuiltinThemes.byId(settings.themeId) ?: BuiltinThemes.IRONSWORN
}
