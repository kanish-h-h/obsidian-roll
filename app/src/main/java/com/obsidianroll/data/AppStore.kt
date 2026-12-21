package com.obsidianroll.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.obsidianroll.core.dice.DiceGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "obsidian_roll")

/**
 * Single persistence point. Everything is stored as JSON strings in DataStore and
 * round-trips through [AllData], which is also the export/import format.
 */
class AppStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val character = stringPreferencesKey("character")
        val moves = stringPreferencesKey("moves")
        val presets = stringPreferencesKey("presets")
        val history = stringPreferencesKey("history")
        val tracks = stringPreferencesKey("tracks")
        val counters = stringPreferencesKey("counters")
        val sessions = stringPreferencesKey("sessions")
        val activeSession = stringPreferencesKey("active_session_id")
        val lore = stringPreferencesKey("lore")
        val truths = stringPreferencesKey("truths")
        val markers = stringPreferencesKey("markers")
        val routes = stringPreferencesKey("routes")
        val momentum = intPreferencesKey("momentum")
        val settings = stringPreferencesKey("settings")
    }

    val state: Flow<AppState> = context.dataStore.data.map { prefs ->
        AppState(
            character = prefs[Keys.character]?.let { decode<Character>(it) } ?: Character(),
            moves = prefs[Keys.moves]?.let { decode<List<Move>>(it) } ?: Builtins.moves(),
            presets = prefs[Keys.presets]?.let { decode<List<Preset>>(it) } ?: emptyList(),
            history = prefs[Keys.history]?.let { decode<List<RollLogEntry>>(it) } ?: emptyList(),
            tracks = prefs[Keys.tracks]?.let { decode<List<ProgressTrack>>(it) } ?: Builtins.defaultTracks(),
            counters = prefs[Keys.counters] ?.let { decode<List<Counter>>(it) } ?: Builtins.defaultCounters(),
            sessions = prefs[Keys.sessions]?.let { decode<List<Session>>(it) } ?: emptyList(),
            activeSessionId = prefs[Keys.activeSession],
            lore = prefs[Keys.lore]?.let { decode<List<LoreEntry>>(it) } ?: emptyList(),
            truths = prefs[Keys.truths]?.let { decode<List<WorldTruth>>(it) } ?: worldTruths(),
            markers = prefs[Keys.markers]?.let { decode<List<MapMarker>>(it) } ?: emptyList(),
            routes = prefs[Keys.routes]?.let { decode<List<MapRoute>>(it) } ?: emptyList(),
            momentum = prefs[Keys.momentum] ?: 0,
            settings = prefs[Keys.settings]?.let { decode<Settings>(it) } ?: Settings(),
        )
    }

    private inline fun <reified T> decode(raw: String): T? = try {
        json.decodeFromString<T>(raw)
    } catch (_: Exception) {
        null
    }

    suspend fun setCharacter(character: Character) =
        context.dataStore.edit { it[Keys.character] = json.encodeToString(character) }

    suspend fun setMoves(moves: List<Move>) =
        context.dataStore.edit { it[Keys.moves] = json.encodeToString(moves) }

    suspend fun upsertMove(move: Move) {
        setMoves(state.first().moves.replaced(move) { it.id })
    }

    suspend fun deleteMove(id: String) {
        val current = state.first().moves
        setMoves(current.filterNot { it.id == id })
    }

    suspend fun restoreBuiltinMoves() {
        val custom = state.first().moves.filterNot { it.builtin }
        setMoves(Builtins.moves() + custom)
    }

    suspend fun addPreset(name: String, groups: List<DiceGroup>) {
        val current = state.first().presets
        context.dataStore.edit {
            it[Keys.presets] = json.encodeToString(current + Preset(UUID.randomUUID().toString(), name, groups))
        }
    }

    suspend fun deletePreset(id: String) {
        val current = state.first().presets
        context.dataStore.edit { it[Keys.presets] = json.encodeToString(current.filterNot { p -> p.id == id }) }
    }

    suspend fun log(entry: RollLogEntry) {
        val current = state.first().history
        val trimmed = (listOf(entry) + current).take(HISTORY_CAP)
        context.dataStore.edit { it[Keys.history] = json.encodeToString(trimmed) }
    }

    suspend fun clearHistory() = context.dataStore.edit { it[Keys.history] = "[]" }

    suspend fun upsertTrack(track: ProgressTrack) {
        val updated = state.first().tracks.replaced(track) { it.id }
        context.dataStore.edit { it[Keys.tracks] = json.encodeToString(updated) }
    }

    suspend fun deleteTrack(id: String) {
        val current = state.first().tracks
        context.dataStore.edit { it[Keys.tracks] = json.encodeToString(current.filterNot { t -> t.id == id }) }
    }

    suspend fun upsertCounter(counter: Counter) {
        val updated = state.first().counters.replaced(counter) { it.id }
        context.dataStore.edit { it[Keys.counters] = json.encodeToString(updated) }
    }

    suspend fun deleteCounter(id: String) {
        val current = state.first().counters
        context.dataStore.edit { it[Keys.counters] = json.encodeToString(current.filterNot { c -> c.id == id }) }
    }

    suspend fun upsertSession(session: Session) {
        val updated = state.first().sessions.replaced(session) { it.id }
        context.dataStore.edit { it[Keys.sessions] = json.encodeToString(updated) }
    }

    suspend fun deleteSession(id: String) {
        val current = state.first()
        context.dataStore.edit {
            it[Keys.sessions] = json.encodeToString(current.sessions.filterNot { s -> s.id == id })
            if (current.activeSessionId == id) it.remove(Keys.activeSession)
        }
    }

    suspend fun setActiveSession(id: String?) =
        context.dataStore.edit { if (id == null) it.remove(Keys.activeSession) else it[Keys.activeSession] = id }

    suspend fun upsertLore(entry: LoreEntry) {
        val updated = state.first().lore.replaced(entry) { it.id }
        context.dataStore.edit { it[Keys.lore] = json.encodeToString(updated) }
    }

    suspend fun deleteLore(id: String) {
        val updated = state.first().lore.filterNot { it.id == id }
        context.dataStore.edit { it[Keys.lore] = json.encodeToString(updated) }
    }

    suspend fun saveTruth(truth: WorldTruth) {
        val updated = state.first().truths.replaced(truth) { it.id }
        context.dataStore.edit { it[Keys.truths] = json.encodeToString(updated) }
    }

    suspend fun upsertMarker(marker: MapMarker) {
        val updated = state.first().markers.replaced(marker) { it.id }
        context.dataStore.edit { it[Keys.markers] = json.encodeToString(updated) }
    }

    suspend fun deleteMarker(id: String) {
        val s = state.first()
        val markers = s.markers.filterNot { it.id == id }
        val routes = s.routes.map { r -> r.copy(markerIds = r.markerIds - id) }.filter { it.markerIds.size >= 2 }
        context.dataStore.edit {
            it[Keys.markers] = json.encodeToString(markers)
            it[Keys.routes] = json.encodeToString(routes)
        }
    }

    suspend fun upsertRoute(route: MapRoute) {
        val updated = state.first().routes.replaced(route) { it.id }
        context.dataStore.edit { it[Keys.routes] = json.encodeToString(updated) }
    }

    suspend fun deleteRoute(id: String) {
        val updated = state.first().routes.filterNot { it.id == id }
        context.dataStore.edit { it[Keys.routes] = json.encodeToString(updated) }
    }

    suspend fun deleteHistoryEntry(id: String) {
        val updated = state.first().history.filterNot { it.id == id }
        context.dataStore.edit { it[Keys.history] = json.encodeToString(updated) }
    }

    suspend fun setMomentum(value: Int) =
        context.dataStore.edit { it[Keys.momentum] = value }

    suspend fun setSettings(settings: Settings) =
        context.dataStore.edit { it[Keys.settings] = json.encodeToString(settings) }

    suspend fun export(): AllData {
        val s = state.first()
        return AllData(
            character = s.character,
            moves = s.moves,
            presets = s.presets,
            history = s.history,
            tracks = s.tracks,
            counters = s.counters,
            sessions = s.sessions,
            activeSessionId = s.activeSessionId,
            lore = s.lore,
            truths = s.truths,
            markers = s.markers,
            routes = s.routes,
            momentum = s.momentum,
            settings = s.settings,
        )
    }

    suspend fun import(data: AllData) {
        context.dataStore.edit {
            it[Keys.sessions] = json.encodeToString(data.sessions)
            data.activeSessionId?.let { id -> it[Keys.activeSession] = id }
            it[Keys.lore] = json.encodeToString(data.lore)
            it[Keys.truths] = json.encodeToString(data.truths)
            it[Keys.markers] = json.encodeToString(data.markers)
            it[Keys.routes] = json.encodeToString(data.routes)
            it[Keys.character] = json.encodeToString(data.character)
            it[Keys.moves] = json.encodeToString(data.moves)
            it[Keys.presets] = json.encodeToString(data.presets)
            it[Keys.history] = json.encodeToString(data.history)
            it[Keys.tracks] = json.encodeToString(data.tracks)
            it[Keys.counters] = json.encodeToString(data.counters)
            it[Keys.momentum] = data.momentum
            it[Keys.settings] = json.encodeToString(data.settings)
        }
    }


    /** Replaces an item at its original position (appends only when new) — keeps list order stable. */
    private fun <T> List<T>.replaced(item: T, idOf: (T) -> String): List<T> {
        val idx = indexOfFirst { idOf(it) == idOf(item) }
        return if (idx >= 0) toMutableList().apply { this[idx] = item } else listOf(item) + this
    }

    companion object {
        const val HISTORY_CAP = 200
    }
}
