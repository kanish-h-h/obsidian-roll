package com.obsidianroll.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.obsidianroll.audio.FeedbackManager
import com.obsidianroll.audio.GameSound
import com.obsidianroll.core.dice.DiceEngine
import com.obsidianroll.core.dice.DiceGroup
import com.obsidianroll.core.dice.RollResult
import com.obsidianroll.core.ironsworn.ChallengeRoll
import com.obsidianroll.core.ironsworn.IronSworn
import com.obsidianroll.core.ironsworn.Oracle
import com.obsidianroll.core.ironsworn.OracleOdds
import com.obsidianroll.core.ironsworn.OracleResult
import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.core.ironsworn.Verdict
import com.obsidianroll.data.AllData
import com.obsidianroll.data.AppState
import com.obsidianroll.data.AppStore
import com.obsidianroll.data.Character
import com.obsidianroll.data.Counter
import com.obsidianroll.data.DiceRow
import com.obsidianroll.data.LoreEntry
import com.obsidianroll.data.MapMarker
import com.obsidianroll.data.MapRoute
import com.obsidianroll.data.WorldTruth
import com.obsidianroll.data.JournalItem
import com.obsidianroll.data.Move
import com.obsidianroll.data.MoveMode
import com.obsidianroll.data.ProgressTrack
import com.obsidianroll.data.RollLogEntry
import com.obsidianroll.data.Session
import com.obsidianroll.data.Settings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AppStore(app)
    private val feedback = FeedbackManager(app)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

    val state: StateFlow<AppState> = store.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppState())

    private fun now() = System.currentTimeMillis()

    private fun feedbackSettings() = state.value.settings

    /**
     * Persist a roll to history and, when a session chronicle is active with
     * auto-capture on, append it to that session's story timeline.
     */
    private fun logAndCapture(entry: RollLogEntry) {
        viewModelScope.launch {
            store.log(entry)
            val active = state.value.activeSession ?: return@launch
            if (!active.autoCapture) return@launch
            store.upsertSession(active.copy(items = active.items + JournalItem.Roll(entry = entry, id = entry.id)))
        }
    }

    // ── Free dice ─────────────────────────────────────────────────

    fun rollFree(groups: List<DiceGroup>, label: String = "Dice"): RollResult {
        val result = DiceEngine.roll(groups)
        feedbackSettings().let {
            feedback.play(GameSound.ROLL, it.sound)
            feedback.vibrate(it.vibrate)
        }
        logAndCapture(
            RollLogEntry(
                id = UUID.randomUUID().toString(),
                atEpochMillis = now(),
                kind = RollLogEntry.KIND_FREE,
                label = label,
                detail = describeFree(result),
                rows = result.groups.map { g ->
                    DiceRow(
                        label = g.group.label(),
                        dice = g.rolls.map { it.value },
                        bonus = g.group.modifier.takeIf { m -> m != 0 },
                        total = g.typeTotal,
                    )
                },
            )
        )
        return result
    }

    private fun describeFree(result: RollResult): String =
        result.groups.joinToString(" · ") { g ->
            "${g.group.label()}: ${g.rolls.joinToString(",") { it.value.toString() }}" +
                (if (g.group.modifier != 0) " (mod ${g.group.modifier})" else "") +
                " = ${g.typeTotal}"
        }

    // ── Ironsworn moves ───────────────────────────────────────────

    fun rollMove(move: Move, stat: Stat?): ChallengeRoll {
        val s = state.value
        val bonus = if (move.mode is MoveMode.Action) stat?.let { s.character.stats[it] ?: 0 } ?: 0 else 0
        val roll = IronSworn.actionRoll(bonus)
        announce(roll)
        logMove(move.name, roll, bonus)
        return roll
    }

    fun burnMomentum(previous: ChallengeRoll, moveLabel: String, statBonus: Int): ChallengeRoll? {
        val momentum = state.value.momentum
        if (momentum <= 0) return null
        val burned = IronSworn.burnMomentum(previous, momentum)
        viewModelScope.launch { store.setMomentum(state.value.settings.momentumReset) }
        announce(burned)
        logMove("$moveLabel (momentum burned)", burned, statBonus)
        return burned
    }

    fun rollProgress(track: ProgressTrack, moveLabel: String): ChallengeRoll {
        val roll = IronSworn.progressRoll(track.score)
        announce(roll)
        logMove("$moveLabel — ${track.name} (${track.score})", roll, 0)
        return roll
    }

    private fun announce(roll: ChallengeRoll) {
        val s = feedbackSettings()
        feedback.vibrate(s.vibrate, strong = true)
        feedback.play(
            when (roll.verdict) {
                Verdict.STRONG_HIT -> GameSound.STRONG
                Verdict.WEAK_HIT -> GameSound.WEAK
                Verdict.MISS -> GameSound.MISS
            },
            s.sound,
        )
    }

    private fun logMove(label: String, roll: ChallengeRoll, statBonus: Int) {
        val parts = buildList {
            roll.actionDie?.let { add("d6=$it") }
            if (statBonus != 0) add("stat=+$statBonus")
            if (roll.momentumAdd != 0) add("momentum+${roll.momentumAdd}")
            add("challenge=[${roll.die1},${roll.die2}]")
            add("score=${roll.actionScore}")
        }
        val bonus = statBonus + roll.momentumAdd
        logAndCapture(
            RollLogEntry(
                id = UUID.randomUUID().toString(),
                atEpochMillis = now(),
                kind = RollLogEntry.KIND_MOVE,
                label = label,
                detail = parts.joinToString(" "),
                verdict = roll.verdict.label,
                isMatch = roll.isMatch,
                rows = buildList {
                    if (roll.actionDie != null) {
                        add(DiceRow("action", listOf(roll.actionDie), bonus.takeIf { b -> b != 0 }, roll.actionScore))
                    } else {
                        add(DiceRow("progress", total = roll.actionScore))
                    }
                    add(DiceRow("challenge", listOf(roll.die1, roll.die2)))
                },
            )
        )
    }

    // ── Oracle ─────────────────────────────────────────────────────

    fun rollOracle(odds: OracleOdds, question: String): OracleResult {
        val result = Oracle.roll(odds)
        feedbackSettings().let {
            feedback.play(GameSound.IMPACT, it.sound)
            feedback.vibrate(it.vibrate)
        }
        logAndCapture(
            RollLogEntry(
                id = UUID.randomUUID().toString(),
                atEpochMillis = now(),
                kind = RollLogEntry.KIND_ORACLE,
                label = question.ifBlank { "Ask the Oracle (${odds.label})" },
                detail = "d100=${result.value} (${result.tens}|${result.units})${if (result.isMatch) " · match" else ""}",
                verdict = if (result.isYes) "Yes" else "No",
                isMatch = result.isMatch,
                rows = listOf(DiceRow("d100", listOf(result.value))),
            )
        )
        return result
    }

    // ── Chronicle sessions ─────────────────────────────────────────

    fun newSession(title: String?) {
        val n = state.value.sessions.size + 1
        val session = Session(
            id = UUID.randomUUID().toString(),
            title = title?.trim()?.ifBlank { null } ?: "Session $n",
            startedAt = now(),
        )
        viewModelScope.launch {
            store.upsertSession(session)
            store.setActiveSession(session.id)
        }
    }

    fun renameSession(id: String, title: String) = mutateSession(id) { it.copy(title = title.trim()) }

    fun addStory(sessionId: String, text: String) {
        if (text.isBlank()) return
        mutateSession(sessionId) {
            it.copy(items = it.items + JournalItem.Story(UUID.randomUUID().toString(), now(), text.trim()))
        }
    }

    fun setAutoCapture(sessionId: String, enabled: Boolean) =
        mutateSession(sessionId) { it.copy(autoCapture = enabled) }

    fun endSession(sessionId: String) {
        mutateSession(sessionId) { it.copy(endedAt = now()) }
        viewModelScope.launch { store.setActiveSession(null) }
    }

    fun reopenSession(sessionId: String) {
        mutateSession(sessionId) { it.copy(endedAt = null) }
        viewModelScope.launch { store.setActiveSession(sessionId) }
    }

    fun deleteSession(id: String) = viewModelScope.launch { store.deleteSession(id) }

    fun attachLoreToActiveSession(loreId: String) {
        val active = state.value.activeSession ?: return
        val lore = state.value.lore.firstOrNull { it.id == loreId } ?: return
        mutateSession(active.id) { session ->
            session.copy(items = session.items + JournalItem.Lore(UUID.randomUUID().toString(), lore.id, lore.title, now()))
        }
    }

    fun deleteSessionItem(sessionId: String, itemId: String) = mutateSession(sessionId) { session ->
        session.copy(items = session.items.filterNot { item -> item.id == itemId })
    }

    fun updateStory(sessionId: String, itemId: String, text: String) = mutateSession(sessionId) { session ->
        session.copy(items = session.items.map { item ->
            if (item is JournalItem.Story && item.id == itemId) item.copy(text = text.trim()) else item
        })
    }

    fun deleteHistoryEntry(id: String) = viewModelScope.launch { store.deleteHistoryEntry(id) }

    // ── Lore ─────────────────────────────────────────────────────

    fun upsertLore(entry: LoreEntry) = viewModelScope.launch { store.upsertLore(entry) }
    fun deleteLore(id: String) = viewModelScope.launch { store.deleteLore(id) }

    fun loreByTitle(title: String): com.obsidianroll.data.LoreEntry? =
        state.value.lore.firstOrNull { it.title.equals(title, ignoreCase = true) }

    fun createLore(title: String, type: com.obsidianroll.data.LoreType, sessionId: String? = null): String {
        val id = UUID.randomUUID().toString()
        viewModelScope.launch { store.upsertLore(LoreEntry(id = id, type = type, title = title.trim(), sessionId = sessionId)) }
        return id
    }

    /** Moves a lore entry between sessions (or to general lore with null). */
    fun setLoreSession(loreId: String, sessionId: String?) {
        val lore = state.value.lore.firstOrNull { it.id == loreId } ?: return
        viewModelScope.launch { store.upsertLore(lore.copy(sessionId = sessionId)) }
    }

    // ── World truths ─────────────────────────────────────────────

    fun saveTruth(truth: WorldTruth) = viewModelScope.launch { store.saveTruth(truth) }

    // ── Map ──────────────────────────────────────────────────────

    fun addMarker(name: String, type: com.obsidianroll.data.MarkerType, x: Float, y: Float) =
        viewModelScope.launch {
            store.upsertMarker(MapMarker(UUID.randomUUID().toString(), name.trim(), type, x, y))
        }

    fun updateMarker(marker: MapMarker) = viewModelScope.launch { store.upsertMarker(marker) }
    fun deleteMarker(id: String) = viewModelScope.launch { store.deleteMarker(id) }

    fun createRoute(name: String, onCreated: (String) -> Unit) = viewModelScope.launch {
        val id = UUID.randomUUID().toString()
        store.upsertRoute(MapRoute(id, name.trim()))
        onCreated(id)
    }

    fun addToRoute(routeId: String, markerId: String) {
        val route = state.value.routes.firstOrNull { it.id == routeId } ?: return
        if (markerId in route.markerIds) return
        viewModelScope.launch { store.upsertRoute(route.copy(markerIds = route.markerIds + markerId)) }
    }

    fun removeFromRoute(routeId: String, markerId: String) {
        val route = state.value.routes.firstOrNull { it.id == routeId } ?: return
        viewModelScope.launch { store.upsertRoute(route.copy(markerIds = route.markerIds - markerId)) }
    }

    fun deleteRoute(id: String) = viewModelScope.launch { store.deleteRoute(id) }

    fun setMapImage(path: String?) = updateSettings { it.copy(mapImagePath = path) }


    private fun mutateSession(id: String, transform: (Session) -> Session) {
        viewModelScope.launch {
            val session = state.value.sessions.firstOrNull { it.id == id } ?: return@launch
            store.upsertSession(transform(session))
        }
    }

    /** Clean Markdown export: story paragraphs with rolls as styled quotes. */
    fun exportSessionMarkdown(sessionId: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val s = state.value
            val session = s.sessions.firstOrNull { it.id == sessionId } ?: return@launch
            val md = buildString {
                appendLine("# ${session.title}")
                val date = dateFormat.format(Date(session.startedAt))
                val status = if (session.endedAt == null) "open" else "ended"
                appendLine("*$date · ${session.rollCount} rolls · $status*")
                appendLine()
                for (item in session.items) {
                    when (item) {
                        is JournalItem.Story -> {
                            appendLine(item.text)
                            appendLine()
                        }
                        is JournalItem.Roll -> {
                            val e = item.entry
                            val icon = when (e.kind) {
                                RollLogEntry.KIND_ORACLE -> "🔮"
                                RollLogEntry.KIND_FREE -> "🎲"
                                else -> "⚔️"
                            }
                            appendLine("> $icon **${e.label}**")
                            appendLine(">")
                            appendLine("> ${e.detail}")
                            if (e.verdict != null) appendLine("> **${e.verdict}${if (e.isMatch) " · match" else ""}**")
                            appendLine()
                        }
                        is JournalItem.Lore -> {
                            val lore = state.value.lore.firstOrNull { it.id == item.loreId }
                            appendLine("### 📜 ${lore?.title ?: item.title}")
                            appendLine()
                            appendLine(lore?.text ?: "")
                            appendLine()
                        }
                    }
                }
            }
            onReady(md.toString())
        }
    }

    // ── everything else ─────────────────────────────────────────────

    fun setMomentum(value: Int) = viewModelScope.launch { store.setMomentum(value.coerceIn(-10, state.value.settings.momentumMax)) }
    fun setCharacter(character: Character) = viewModelScope.launch { store.setCharacter(character) }
    fun upsertMove(move: Move) = viewModelScope.launch { store.upsertMove(move) }
    fun deleteMove(id: String) = viewModelScope.launch { store.deleteMove(id) }
    fun restoreBuiltinMoves() = viewModelScope.launch { store.restoreBuiltinMoves() }
    fun savePreset(name: String, groups: List<DiceGroup>) = viewModelScope.launch { store.addPreset(name, groups) }
    fun deletePreset(id: String) = viewModelScope.launch { store.deletePreset(id) }
    fun upsertTrack(track: ProgressTrack) = viewModelScope.launch { store.upsertTrack(track) }
    fun deleteTrack(id: String) = viewModelScope.launch { store.deleteTrack(id) }
    fun upsertCounter(counter: Counter) = viewModelScope.launch { store.upsertCounter(counter) }
    fun deleteCounter(id: String) = viewModelScope.launch { store.deleteCounter(id) }
    fun clearHistory() = viewModelScope.launch { store.clearHistory() }

    fun updateSettings(transform: (Settings) -> Settings) = viewModelScope.launch {
        store.setSettings(transform(state.value.settings))
    }

    fun setCustomBackground(path: String?) = updateSettings { it.copy(customBackgroundPath = path) }

    fun exportJson(onReady: (String) -> Unit) = viewModelScope.launch {
        onReady(json.encodeToString(store.export()))
    }

    fun importJson(raw: String) = viewModelScope.launch {
        try {
            store.import(json.decodeFromString<AllData>(raw))
        } catch (_: Exception) {
            // invalid file: nothing changes
        }
    }
}
