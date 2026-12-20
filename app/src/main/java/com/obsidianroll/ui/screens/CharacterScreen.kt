package com.obsidianroll.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.core.ironsworn.TrackRank
import com.obsidianroll.data.Character
import com.obsidianroll.data.Counter
import com.obsidianroll.data.ProgressTrack
import com.obsidianroll.data.TrackKind
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import com.obsidianroll.ui.components.ProgressBoxes
import com.obsidianroll.ui.components.SectionHeader

/**
 * The Character tab: who you are (name, alias, description, the five stats),
 * momentum, resource counters, and IronSworn progress tracks — main vows first,
 * everything else below.
 */
@Composable
fun CharacterScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    var editIdentity by remember { mutableStateOf(false) }
    var newTrack by remember { mutableStateOf(false) }
    var newCounter by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IdentityCard(vm, onEdit = { editIdentity = true })

        SectionHeader("Stats")
        StatsCard(vm)

        SectionHeader("Momentum")
        MomentumCard(vm)

        SectionHeader("Counters")
        state.value.counters.forEach { counter -> CounterRow(vm, counter) }
        OutlinedButton(onClick = { newCounter = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New counter")
        }

        val tracks = state.value.tracks
        val vows = tracks.filter { it.kind == TrackKind.VOW }
        val others = tracks.filter { it.kind != TrackKind.VOW }

        SectionHeader("Vows")
        vows.forEach { track -> TrackCard(vm, track) }
        if (vows.isEmpty()) {
            Text(
                "No vows yet. Swear an Iron Vow, then add its track here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = { newTrack = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New track")
        }

        if (others.isNotEmpty()) {
            SectionHeader("Other Progress Tracks")
            others.forEach { track -> TrackCard(vm, track) }
        }
    }

    if (editIdentity) {
        IdentityDialog(
            initial = state.value.character,
            onDismiss = { editIdentity = false },
            onSave = {
                vm.setCharacter(it)
                editIdentity = false
            },
        )
    }
    if (newTrack) {
        TrackDialog(
            onDismiss = { newTrack = false },
            onSave = {
                vm.upsertTrack(it)
                newTrack = false
            },
        )
    }
    if (newCounter) {
        NameDialog(title = "New counter", confirmLabel = "Create",
            onDismiss = { newCounter = false },
            onConfirm = { name ->
                vm.upsertCounter(Counter(id = java.util.UUID.randomUUID().toString(), name = name))
                newCounter = false
            })
    }
}

@Composable
private fun IdentityCard(vm: AppViewModel, onEdit: () -> Unit) {
    val character = vm.state.collectAsState().value.character
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Your Character", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                FilledIconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit character")
                }
            }
            Text(
                character.name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
            )
            if (character.alias.isNotBlank()) {
                Text("“${character.alias}”", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            }
            if (character.description.isNotBlank()) {
                Text(
                    character.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IdentityDialog(initial: Character, onDismiss: () -> Unit, onSave: (Character) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var alias by remember { mutableStateOf(initial.alias) }
    var description by remember { mutableStateOf(initial.description) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Your Character", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = alias, onValueChange = { alias = it }, label = { Text("Alias / title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
            }
        },
        confirmButton = { Button(onClick = { onSave(initial.copy(name = name.trim(), alias = alias.trim(), description = description.trim())) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun StatsCard(vm: AppViewModel) {
    val character = vm.state.collectAsState().value.character
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Stat.entries.forEach { stat ->
                val value = character.stats[stat] ?: 0
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(stat.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    FilledIconButton(onClick = {
                        vm.setCharacter(character.copy(stats = character.stats + (stat to (value - 1).coerceIn(0, 5))))
                    }, enabled = value > 0) {
                        Icon(Icons.Filled.Remove, contentDescription = "Lower ${stat.label}")
                    }
                    Text(
                        "$value",
                        Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    FilledIconButton(onClick = {
                        vm.setCharacter(character.copy(stats = character.stats + (stat to (value + 1).coerceIn(0, 5))))
                    }, enabled = value < 5) {
                        Icon(Icons.Filled.Add, contentDescription = "Raise ${stat.label}")
                    }
                }
            }
        }
    }
}

@Composable
private fun MomentumCard(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    val momentum = state.value.momentum
    val max = state.value.settings.momentumMax
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FilledIconButton(onClick = { vm.setMomentum(momentum - 1) }, enabled = momentum > -10) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease momentum")
                }
                Text(
                    momentum.toString(),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (momentum >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                )
                FilledIconButton(onClick = { vm.setMomentum(momentum + 1) }, enabled = momentum < max) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase momentum")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { vm.setMomentum(0) }) { Text("Reset to 0") }
                TextButton(onClick = { vm.setMomentum(state.value.settings.momentumReset) }) {
                    Text("Reset to +${state.value.settings.momentumReset}")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Max", color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledIconButton(onClick = { vm.updateSettings { it.copy(momentumMax = (it.momentumMax - 1).coerceIn(5, 10)) } }, enabled = max > 5) {
                    Icon(Icons.Filled.Remove, contentDescription = "Lower max momentum")
                }
                Text("$max", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                FilledIconButton(onClick = { vm.updateSettings { it.copy(momentumMax = (it.momentumMax + 1).coerceIn(5, 10)) } }, enabled = max < 10) {
                    Icon(Icons.Filled.Add, contentDescription = "Raise max momentum")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Burn reset", color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledIconButton(onClick = { vm.updateSettings { it.copy(momentumReset = (it.momentumReset - 1).coerceIn(-2, 8)) } }) {
                    Icon(Icons.Filled.Remove, contentDescription = "Lower burn reset")
                }
                Text("+${state.value.settings.momentumReset}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                FilledIconButton(onClick = { vm.updateSettings { it.copy(momentumReset = (it.momentumReset + 1).coerceIn(-2, 8)) } }) {
                    Icon(Icons.Filled.Add, contentDescription = "Raise burn reset")
                }
            }
        }
    }
}

@Composable
private fun CounterRow(vm: AppViewModel, counter: Counter) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(counter.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(onClick = { vm.upsertCounter(counter.copy(value = (counter.value - 1).coerceAtLeast(counter.min))) }, enabled = counter.value > counter.min) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease ${counter.name}")
                }
                Text(
                    "${counter.value}/${counter.max}",
                    Modifier.padding(horizontal = 14.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FilledIconButton(onClick = { vm.upsertCounter(counter.copy(value = (counter.value + 1).coerceAtMost(counter.max))) }, enabled = counter.value < counter.max) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase ${counter.name}")
                }
                FilledIconButton(onClick = { vm.deleteCounter(counter.id) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Delete ${counter.name}")
                }
            }
        }
    }
}

@Composable
private fun TrackCard(vm: AppViewModel, track: ProgressTrack) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(track.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${track.rank.label} · score ${track.score} · ${track.clampedTicks}/40 ticks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledIconButton(onClick = { vm.deleteTrack(track.id) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Delete ${track.name}")
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ProgressBoxes(track)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                // ± steps by the rank's full mark (3 boxes / 2 boxes / 1 box / 2 ticks / 1 tick)
                FilledIconButton(
                    onClick = { vm.upsertTrack(track.copy(ticks = track.clampedTicks - track.rank.markTicks)) },
                    enabled = track.clampedTicks >= track.rank.markTicks,
                ) { Icon(Icons.Filled.Remove, contentDescription = "Mark down ${track.rank.label}") }

                TextButton(onClick = { vm.upsertTrack(track.copy(ticks = track.clampedTicks + track.rank.markTicks)) }) {
                    Text("Mark ${track.rank.markLabel}")
                }

                FilledIconButton(
                    onClick = { vm.upsertTrack(track.copy(ticks = track.clampedTicks + track.rank.markTicks)) },
                    enabled = track.clampedTicks + track.rank.markTicks <= 40,
                ) { Icon(Icons.Filled.Add, contentDescription = "Mark up ${track.rank.label}") }

                TextButton(onClick = { vm.upsertTrack(track.copy(ticks = (track.clampedTicks + 1).coerceAtMost(40))) }) {
                    Text("+1 tick", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = { vm.upsertTrack(track.copy(ticks = (track.clampedTicks - 1).coerceAtLeast(0))) }) {
                    Text("−1 tick", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = { vm.upsertTrack(track.copy(ticks = 0)) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Text("Clear")
                }
            }
            DropdownField(
                label = "Rank",
                options = TrackRank.entries.toList(),
                selected = track.rank,
                optionLabel = { r -> "${r.label} — mark ${r.markLabel}" },
                onSelect = { vm.upsertTrack(track.copy(rank = it)) },
            )
        }
    }
}

@Composable
private fun TrackDialog(onDismiss: () -> Unit, onSave: (ProgressTrack) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(TrackKind.OTHER) }
    var rank by remember { mutableStateOf(TrackRank.DANGEROUS) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("New progress track", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                DropdownField("Kind", TrackKind.entries.toList(), kind, { it.label }, { kind = it })
                DropdownField("Rank", TrackRank.entries.toList(), rank, { it.label }, { rank = it })
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(ProgressTrack(id = java.util.UUID.randomUUID().toString(), name = name.trim(), kind = kind, rank = rank))
                }
            }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
