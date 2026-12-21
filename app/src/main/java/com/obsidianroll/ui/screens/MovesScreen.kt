package com.obsidianroll.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obsidianroll.core.dice.DiceEngine
import com.obsidianroll.core.ironsworn.ChallengeRoll
import com.obsidianroll.core.ironsworn.OracleOdds
import com.obsidianroll.core.ironsworn.OracleResult
import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.data.Move
import com.obsidianroll.data.MoveMode
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import com.obsidianroll.ui.components.SectionHeader
import com.obsidianroll.ui.components.VerdictCard

/**
 * The move book: search box, categories as expandable folders, roll controls with
 * dropdowns. Editing lives in Settings (More ▸ Edit Moves) to keep this tab clean.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovesScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var openCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var rollMoveId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OracleCard(vm)

        SectionHeader("Move Book")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search moves") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )

        val q = query.trim().lowercase()
        val moves = state.value.moves.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
        val categories = moves.map { it.category }.distinct()
        categories.forEach { category ->
            val open = q.isNotEmpty() || openCategory == category
            CategoryHeader(
                title = category,
                count = moves.count { it.category == category },
                open = open,
                onToggle = { openCategory = if (openCategory == category) null else category },
            )
            AnimatedVisibility(visible = open) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    moves.filter { it.category == category }.forEach { move ->
                        MoveCard(
                            vm = vm,
                            move = move,
                            expanded = rollMoveId == move.id,
                            onToggle = { rollMoveId = if (rollMoveId == move.id) null else move.id },
                        )
                    }
                }
            }
        }
        if (moves.isEmpty()) {
            Text(
                "No moves match your search.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "Add or edit moves in More ▸ Edit Moves.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun CategoryHeader(title: String, count: Int, open: Boolean, onToggle: () -> Unit) {
    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
            Text(
                title,
                Modifier.weight(1f).padding(start = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text("$count", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MoveCard(
    vm: AppViewModel,
    move: Move,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    var roll by remember(move.id) { mutableStateOf<ChallengeRoll?>(null) }
    val defaultStat = (move.mode as? MoveMode.Action)?.stat
    var selectedStat by remember(move.id) { mutableStateOf(defaultStat ?: Stat.EDGE) }
    var addMomentum by remember(move.id) { mutableStateOf(false) }
    var selectedTrackId by rememberSaveable(move.id) { mutableStateOf("") }
    val character = vm.state.collectAsState().value.character

    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(move.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                move.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )

            if (expanded) {
                when (val mode = move.mode) {
                    is MoveMode.Action -> {
                        DropdownField(
                            label = "Stat",
                            options = Stat.entries.toList(),
                            selected = selectedStat,
                            optionLabel = { s -> "${s.label} (${character.stats[s] ?: 0})" },
                            onSelect = { selectedStat = it },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = addMomentum, onCheckedChange = { addMomentum = it })
                            Text("Add momentum (+${vm.state.value.momentum})")
                        }
                        Button(onClick = { roll = vm.rollMove(move, selectedStat, addMomentum) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Roll +${selectedStat.label}")
                        }
                    }
                    is MoveMode.Progress -> {
                        val tracks = vm.state.value.tracks
                        if (selectedTrackId.isEmpty() && tracks.isNotEmpty()) selectedTrackId = tracks.first().id
                        DropdownField(
                            label = "Progress track",
                            options = tracks,
                            selected = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.firstOrNull(),
                            optionLabel = { t -> "${t.name} (score ${t.score})" },
                            onSelect = { selectedTrackId = it.id },
                        )
                        val track = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.firstOrNull()
                        Button(
                            onClick = { track?.let { roll = vm.rollProgress(it, move.name) } },
                            enabled = track != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Roll vs ${track?.name ?: "progress"}")
                        }
                        Text(
                            "Mark progress on the Character tab, then resolve here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is MoveMode.Free -> {
                        Button(onClick = {
                            DiceEngine.parseFormula(mode.formula)?.let { vm.rollFree(it, label = move.name) }
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("Roll ${mode.formula}")
                        }
                    }
                    is MoveMode.Reference -> {
                        Text(
                            "Reference move — no roll. Follow the rules text when its trigger occurs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val momentum = vm.state.collectAsState().value.momentum
            roll?.let { r ->
                VerdictCard(
                    roll = r,
                    onBurn = if (move.mode is MoveMode.Action) {
                        { roll = vm.burnMomentum(r, move.name, character.stats[selectedStat] ?: 0) }
                    } else null,
                    momentumValue = momentum,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OracleCard(vm: AppViewModel) {
    var question by rememberSaveable { mutableStateOf("") }
    var selectedOdds by rememberSaveable { mutableStateOf(OracleOdds.FIFTY_FIFTY) }
    var result by remember { mutableStateOf<OracleResult?>(null) }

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
            DropdownField(
                label = "Odds",
                options = OracleOdds.entries.toList(),
                selected = selectedOdds,
                optionLabel = { it.label },
                onSelect = { selectedOdds = it },
            )
            Button(onClick = { result = vm.rollOracle(selectedOdds, question) }, modifier = Modifier.fillMaxWidth()) {
                Text("Ask")
            }
            result?.let { r ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (r.isYes) "YES" else "NO",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (r.isYes) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    )
                    Text(
                        "d100 = ${r.value} (${r.tens}|${r.units})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (r.isMatch) {
                        Text(
                            "Match — and yet… an extreme result or twist.",
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}

/** Move add/edit dialog — used from Settings (More ▸ Edit Moves). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoveEditorDialog(
    initial: Move?,
    onDismiss: () -> Unit,
    onSave: (Move) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Custom") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var modeKind by remember {
        mutableStateOf(
            when (initial?.mode) {
                is MoveMode.Action -> 0
                is MoveMode.Progress -> 1
                is MoveMode.Free -> 2
                is MoveMode.Reference -> 3
                null -> 0
            }
        )
    }
    var stat by remember { mutableStateOf((initial?.mode as? MoveMode.Action)?.stat) }
    var formula by remember { mutableStateOf((initial?.mode as? MoveMode.Free)?.formula ?: "1d6") }
    var statChosen by remember { mutableStateOf((initial?.mode as? MoveMode.Action)?.stat != null) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(if (initial == null) "New Move" else "Edit Move", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (folder)") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description / rules text") })
                val rollModes = listOf("Action (1d6 + stat)", "Progress (2d10 vs track)", "Dice (free formula)", "Reference (no roll)")
                DropdownField(
                    label = "How it rolls",
                    options = rollModes,
                    selected = rollModes[modeKind],
                    optionLabel = { it },
                    onSelect = { modeKind = rollModes.indexOf(it) },
                )
                when (modeKind) {
                    0 -> {
                        DropdownField(
                            label = "Default stat (Any = choose at roll time)",
                            options = listOf<Any?>(null) + Stat.entries.toList(),
                            selected = if (statChosen) stat else null,
                            optionLabel = { (it as? Stat)?.label ?: "Any (pick at roll time)" },
                            onSelect = {
                                stat = it as? Stat
                                statChosen = true
                            },
                        )
                    }
                    1 -> Text(
                        "Rolls 2d10 against the progress score of the track you pick on the move card.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    2 -> OutlinedTextField(value = formula, onValueChange = { formula = it }, label = { Text("Formula, e.g. 2d10+1d6") }, singleLine = true)
                    else -> Text(
                        "A rules card with no roll — Pay the Price, Advance, and other triggered moves.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) return@Button
                val mode = when (modeKind) {
                    0 -> MoveMode.Action(if (statChosen) stat else null)
                    1 -> MoveMode.Progress("")
                    2 -> MoveMode.Free(formula)
                    else -> MoveMode.Reference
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
                    androidx.compose.material3.TextButton(
                        onClick = onDelete,
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        androidx.compose.material3.Text("Delete")
                    }
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) { androidx.compose.material3.Text("Cancel") }
            }
        },
    )
}
