package com.obsidianroll.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obsidianroll.core.dice.DiceEngine
import com.obsidianroll.core.dice.DiceGroup
import com.obsidianroll.core.dice.DieType
import com.obsidianroll.core.dice.RollResult
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.RollResultCard
import com.obsidianroll.ui.components.SectionHeader

/**
 * Free dice table: each die is a card with its own −/+ counter, arranged in a grid
 * so the screen stays short. Results are summed per die type, never into one total.
 */
@Composable
fun RollScreen(vm: AppViewModel) {
    val counts = remember {
        mutableStateMapOf<DieType, Int>().apply { DieType.entries.forEach { put(it, 0) } }
    }
    var modifier by rememberSaveable { mutableStateOf("") }
    var recentRolls by remember { mutableStateOf(listOf<RollResult>()) }
    var saveDialog by remember { mutableStateOf(false) }
    val groups = buildGroups(counts, modifier.toIntOrNull() ?: 0)
    val presets = vm.state.collectAsState().value.presets

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader("The Dice")
        DieType.entries.chunked(2).forEach { rowDice ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowDice.forEach { die ->
                    DieCard(
                        die = die,
                        count = counts[die] ?: 0,
                        onMinus = { counts[die] = ((counts[die] ?: 0) - 1).coerceAtLeast(0) },
                        onPlus = { counts[die] = ((counts[die] ?: 0) + 1).coerceAtMost(20) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowDice.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }

        OutlinedTextField(
            value = modifier,
            onValueChange = { modifier = it.filter { c -> c.isDigit() || c == '+' || c == '-' } },
            label = { Text("Modifier (optional, e.g. +2)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        val preview = if (groups.isEmpty()) "—" else DiceEngine.format(groups)
        Button(
            onClick = {
                if (groups.isNotEmpty()) {
                    val rolled = vm.rollFree(groups)
                    recentRolls = (listOf(rolled) + recentRolls).take(12)
                }
            },
            enabled = groups.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Text("ROLL  ·  $preview", style = MaterialTheme.typography.titleMedium)
        }

        recentRolls.firstOrNull()?.let { RollResultCard(it, Modifier.fillMaxWidth()) }

        if (recentRolls.size > 1) {
            SectionHeader("Earlier Throws")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(recentRolls.drop(1).take(8)) { past ->
                    PastRollCard(past)
                }
            }
        }

        if (presets.isNotEmpty()) {
            SectionHeader("Saved Presets")
            presets.forEach { preset ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AssistChip(
                            onClick = {
                        val rolled = vm.rollFree(preset.groups, label = preset.name)
                            recentRolls = (listOf(rolled) + recentRolls).take(12)
                        },
                        label = { Text(preset.name, color = MaterialTheme.colorScheme.onSurface) },
                        )
                        Text(
                            DiceEngine.format(preset.groups),
                            Modifier.weight(1f).padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledIconButton(onClick = { vm.deletePreset(preset.id) }, colors = IconButtonDefaults.filledIconButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Icon(Icons.Filled.Close, contentDescription = "Delete preset")
                        }
                    }
                }
            }
        }

        if (groups.isNotEmpty()) {
            AssistChip(
                onClick = { saveDialog = true },
                label = { Text("Save recipe as preset", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Filled.BookmarkAdd, null) },
            )
        }
    }

    if (saveDialog) {
        NameDialog(
            title = "Save preset",
            confirmLabel = "Save",
            onDismiss = { saveDialog = false },
            onConfirm = { name ->
                vm.savePreset(name, groups)
                saveDialog = false
            },
        )
    }
}

private fun buildGroups(counts: Map<DieType, Int>, globalModifier: Int): List<DiceGroup> {
    val list = DieType.entries.filter { (counts[it] ?: 0) > 0 }
        .map { DiceGroup(it, counts[it] ?: 0) }
    if (list.isEmpty() || globalModifier == 0) return list
    return list.dropLast(1) + list.last().copy(modifier = globalModifier)
}

@Composable
private fun DieCard(die: DieType, count: Int, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onPlus, modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                die.label,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(onClick = onMinus, enabled = count > 0) {
                    Icon(Icons.Filled.Remove, contentDescription = "Remove ${die.label}")
                }
                Text(
                    count.toString(),
                    Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FilledIconButton(onClick = onPlus) {
                    Icon(Icons.Filled.Add, contentDescription = "Add ${die.label}")
                }
            }
        }
    }
}

@Composable
fun NameDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Name") })
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }, enabled = name.isNotBlank()) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PastRollCard(result: RollResult) {
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = Modifier
            .width(106.dp)
            .padding(vertical = 2.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val multi = result.groups.size > 1
            if (multi) {
                Text(
                    result.formulaLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                )
            }
            result.groups.forEach { g ->
                if (multi) {
                    Text(
                        g.group.label(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "${g.typeTotal}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!multi) {
                Text(
                    result.groups.first().group.label(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
