package com.obsidianroll.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obsidianroll.core.ironsworn.ChallengeRoll
import com.obsidianroll.core.ironsworn.OracleOdds
import com.obsidianroll.core.ironsworn.OracleResult
import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.data.Move
import com.obsidianroll.data.MoveMode
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.SectionHeader
import com.obsidianroll.ui.components.VerdictCard

/**
 * The move book: built-in IronSworn moves plus anything the user adds. Every move
 * is editable — the rules text lives in data, not code (docs/CUSTOMIZING.md).
 */
@Composable
fun MovesScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    var expandedMoveId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingMove by remember { mutableStateOf<Move?>(null) }
    var addingMove by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OracleCard(vm)

        val moves = state.value.moves
        val categories = moves.map { it.category }.distinct()
        categories.forEach { category ->
            SectionHeader(category)
            moves.filter { it.category == category }.forEach { move ->
                MoveCard(
                    vm = vm,
                    move = move,
                    expanded = expandedMoveId == move.id,
                    onToggle = { expandedMoveId = if (expandedMoveId == move.id) null else move.id },
                    onEdit = { editingMove = move },
                )
            }
        }

        Button(
            onClick = { addingMove = true },
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Add your own move")
        }
    }

    if (editingMove != null) {
        MoveEditorDialog(
            initial = editingMove!!,
            onDismiss = { editingMove = null },
            onSave = {
                vm.upsertMove(it)
                editingMove = null
            },
            onDelete = {
                vm.deleteMove(editingMove!!.id)
                editingMove = null
            },
        )
    }
    if (addingMove) {
        MoveEditorDialog(
            initial = null,
            onDismiss = { addingMove = false },
            onSave = {
                vm.upsertMove(it)
                addingMove = false
            },
            onDelete = null,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OracleCard(vm: AppViewModel) {
    var question by rememberSaveable { mutableStateOf("") }
    var oddsIndex by rememberSaveable { mutableStateOf(2) }
    var result by remember { mutableStateOf<OracleResult?>(null) }
    val odds = OracleOdds.entries

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ask the Oracle", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Your question (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                odds.forEach { o ->
                    FilterChip(
                        selected = odds[oddsIndex] == o,
                        onClick = { oddsIndex = odds.indexOf(o) },
                        label = { Text(o.label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }
            Button(onClick = { result = vm.rollOracle(odds[oddsIndex], question) }, modifier = Modifier.fillMaxWidth()) {
                Text("Ask")
            }
            result?.let { r ->
                Text(
                    if (r.isYes) "YES" else "NO",
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (r.isYes) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                )
                if (r.isMatch) {
                    Text(
                        "Match on ${r.tens}|${r.units} — and yet… an extreme result or twist.",
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoveCard(
    vm: AppViewModel,
    move: Move,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    var roll by remember(move.id) { mutableStateOf<ChallengeRoll?>(null) }
    var selectedStat by remember(move.id) { mutableStateOf((move.mode as? MoveMode.Action)?.stat ?: Stat.EDGE) }
    var addMomentum by remember(move.id) { mutableStateOf(false) }
    var selectedTrackId by rememberSaveable(move.id) { mutableStateOf("") }

    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    move.name,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit ${move.name}") }
            }
            Text(
                move.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )

            when (val mode = move.mode) {
                is MoveMode.Action -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Stat.entries.forEach { stat ->
                            FilterChip(
                                selected = selectedStat == stat,
                                onClick = { selectedStat = stat },
                                label = {
                                    Text(
                                        "${stat.label} ${vm.state.value.character.stats[stat] ?: 0}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = addMomentum, onCheckedChange = { addMomentum = it })
                        Text("Add momentum (+${vm.state.value.momentum})")
                    }
                    Button(onClick = { roll = vm.rollMove(move, selectedStat, addMomentum) }) {
                        Text("Roll ${selectedStat.label}")
                    }
                }
                is MoveMode.Progress -> {
                    val tracks = vm.state.value.tracks
                    if (selectedTrackId.isEmpty() && tracks.isNotEmpty()) selectedTrackId = tracks.first().id
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tracks.forEach { track ->
                            FilterChip(
                                selected = selectedTrackId == track.id,
                                onClick = { selectedTrackId = track.id },
                                label = { Text("${track.name} (${track.score})") },
                            )
                        }
                    }
                    val track = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.firstOrNull()
                    Button(
                        onClick = { track?.let { roll = vm.rollProgress(it, move.name) } },
                        enabled = track != null,
                    ) {
                        Text("Roll vs ${track?.name ?: "progress"} (${track?.score ?: 0})")
                    }
                    Text(
                        "Mark progress on the Tracks tab, then resolve here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                is MoveMode.Free -> {
                    Button(onClick = {
                        val groups = com.obsidianroll.core.dice.DiceEngine.parseFormula(mode.formula)
                        if (groups != null) {
                            vm.rollFree(groups, label = move.name)
                        }
                    }) { Text("Roll ${mode.formula}") }
                }
            }

            roll?.let { r ->
                VerdictCard(
                    roll = r,
                    onBurn = if (move.mode is MoveMode.Action && vm.state.value.momentum > 0) {
                        { roll = vm.burnMomentum(r, move.name, vm.state.value.character.stats[selectedStat] ?: 0) }
                    } else null,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoveEditorDialog(
    initial: Move?,
    onDismiss: () -> Unit,
    onSave: (Move) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Custom") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var modeKind by remember { mutableStateOf(
        when (initial?.mode) {
            is MoveMode.Action -> 0
            is MoveMode.Progress -> 1
            is MoveMode.Free -> 2
            null -> 0
        }
    ) }
    var stat by remember { mutableStateOf((initial?.mode as? MoveMode.Action)?.stat) }
    var formula by remember { mutableStateOf((initial?.mode as? MoveMode.Free)?.formula ?: "1d6") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Move" else "Edit Move") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description / rules text") })
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Action", "Progress", "Dice").forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = modeKind == i,
                            onClick = { modeKind = i },
                            shape = SegmentedButtonDefaults.itemShape(i, 3),
                        ) { Text(label) }
                    }
                }
                when (modeKind) {
                    0 -> {
                        Text("Default stat (choose “Any” to pick at roll time)")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = stat == null, onClick = { stat = null }, label = { Text("Any") })
                            Stat.entries.forEach { s ->
                                FilterChip(selected = stat == s, onClick = { stat = s }, label = { Text(s.label) })
                            }
                        }
                    }
                    1 -> Text("Rolls 2d10 against the progress score of the track you pick on the card.")
                    else -> {
                        OutlinedTextField(value = formula, onValueChange = { formula = it }, label = { Text("Formula, e.g. 2d10+1d6") }, singleLine = true)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) return@Button
                val mode = when (modeKind) {
                    0 -> MoveMode.Action(stat)
                    1 -> MoveMode.Progress("")
                    else -> MoveMode.Free(formula)
                }
                onSave(
                    (initial ?: Move(id = java.util.UUID.randomUUID().toString(), name = "")).copy(
                        name = name.trim(), category = category.trim().ifBlank { "Custom" },
                        description = description.trim(), mode = mode,
                    )
                )
            }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                        Text(" Delete")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
