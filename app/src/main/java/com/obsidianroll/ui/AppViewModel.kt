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
import com.obsidianroll.data.AppState
import com.obsidianroll.data.AppStore
import com.obsidianroll.data.AllData
import com.obsidianroll.data.Character
import com.obsidianroll.data.Counter
import com.obsidianroll.data.Move
import com.obsidianroll.data.MoveMode
import com.obsidianroll.data.ProgressTrack
import com.obsidianroll.data.RollLogEntry
import com.obsidianroll.data.Settings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AppStore(app)
    private val feedback = FeedbackManager(app)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val state: StateFlow<AppState> = store.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppState())

    private fun now() = System.currentTimeMillis()
    private fun feedback() = state.value.settings

    // ── Free rolling ──────────────────────────────────────────────

    fun rollFree(groups: List<DiceGroup>, label: String = "Free roll"): RollResult {
        val result = DiceEngine.roll(groups)
        feedback().let {
            feedback.play(GameSound.ROLL, it.sound)
            feedback.vibrate(it.vibrate)
        }
        viewModelScope.launch {
            store.log(
                RollLogEntry(
                    id = UUID.randomUUID().toString(), atEpochMillis = now(),
                    kind = RollLogEntry.KIND_FREE, label = label,
                    detail = describeFree(result),
                )
            )
        }
        return result
    }

    private fun describeFree(result: RollResult): String =
        result.groups.joinToString(" · ") { g ->
            "${g.group.label()}: ${g.rolls.joinToString(",") { r -> r.value.toString() }}" +
                (if (g.group.modifier != 0) " (mod ${g.group.modifier})" else "") +
                " = ${g.typeTotal}"
        }

    // ── IronSworn moves ───────────────────────────────────────────

    fun rollMove(move: Move, stat: Stat?, useMomentum: Boolean): ChallengeRoll {
        val s = state.value
        val bonus = if (move.mode is MoveMode.Action) stat?.let { state.value.character.stats[it] ?: 0 } ?: 0 else 0
        val roll = IronSworn.actionRoll(statBonus = bonus, momentum = s.momentum, addMomentum = useMomentum && s.momentum > 0)
        announce(roll)
        logMove(move.name, roll, statBonus = bonus)
        return roll
    }

    fun burnMomentum(previous: ChallengeRoll, moveLabel: String, statBonus: Int): ChallengeRoll? {
        val momentum = state.value.momentum
        if (momentum <= 0) return null
        val burned = IronSworn.burnMomentum(previous, momentum)
        viewModelScope.launch { store.setMomentum(state.value.settings.momentumReset) }
        announce(burned)
        logMove("$moveLabel (burned momentum)", burned, statBonus = statBonus)
        return burned
    }

    fun rollProgress(track: ProgressTrack, moveLabel: String): ChallengeRoll {
        val roll = IronSworn.progressRoll(track.score)
        announce(roll)
        logMove("$moveLabel — ${track.name} (${track.score})", roll, statBonus = 0)
        return roll
    }

    private fun announce(roll: ChallengeRoll) {
        val s = feedback()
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
        viewModelScope.launch {
            val parts = buildList {
                roll.actionDie?.let { add("d6=$it") }
                if (statBonus != 0) add("stat=$statBonus")
                if (roll.momentumAdd != 0) add("mom=${roll.momentumAdd}")
                add("challenge=[${roll.die1},${roll.die2}]")
                add("score=${roll.actionScore}")
            }
            store.log(
                RollLogEntry(
                    id = UUID.randomUUID().toString(), atEpochMillis = now(),
                    kind = RollLogEntry.KIND_MOVE, label = label,
                    detail = parts.joinToString(" "),
                    verdict = roll.verdict.label, isMatch = roll.isMatch,
                )
            )
        }
    }

    // ── Oracle ────────────────────────────────────────────────────

    fun rollOracle(odds: OracleOdds, question: String): OracleResult {
        val result = Oracle.roll(odds)
        feedback().let {
            feedback.play(GameSound.IMPACT, it.sound)
            feedback.vibrate(it.vibrate)
        }
        viewModelScope.launch {
            store.log(
                RollLogEntry(
                    id = UUID.randomUUID().toString(), atEpochMillis = now(),
                    kind = RollLogEntry.KIND_ORACLE,
                    label = question.ifBlank { "Ask the Oracle (${odds.label})" },
                    detail = "d100=${result.value} (${result.tens}|${result.units})${if (result.isMatch) " MATCH" else ""}",
                    verdict = if (result.isYes) "Yes" else "No", isMatch = result.isMatch,
                )
            )
        }
        return result
    }

    // ── Momentum / character / tracks / counters / presets / moves ──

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
            // invalid file: ignore; nothing changes
        }
    }
}
