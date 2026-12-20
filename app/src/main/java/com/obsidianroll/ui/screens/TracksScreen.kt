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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.obsidianroll.core.ironsworn.TrackRank
import com.obsidianroll.data.Counter
import com.obsidianroll.data.ProgressTrack
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.ProgressBoxes
import com.obsidianroll.ui.components.SectionHeader

/** Momentum, progress tracks (vows, journeys, fights) and free counters. */
@Composable
fun TracksScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    var newTrack by remember { mutableStateOf(false) }
    var newCounter by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MomentumPanel(vm)

        SectionHeader("Progress Tracks")
        state.value.tracks.forEach { track ->
            TrackCard(vm, track)
        }
        OutlinedButton(onClick = { newTrack = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New track")
        }

        SectionHeader("Counters")
        state.value.counters.forEach { counter ->
            CounterRow(vm, counter)
        }
        OutlinedButton(onClick = { newCounter = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New counter")
        }
    }

    if (newTrack) {
        NameDialog(title = "New progress track", confirmLabel = "Create",
            onDismiss = { newTrack = false },
            onConfirm = { name ->
                vm.upsertTrack(ProgressTrack(id = java.util.UUID.randomUUID().toString(), name = name))
                newTrack = false
            })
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
private fun MomentumPanel(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    val momentum = state.value.momentum
    val max = state.value.settings.momentumMax
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Momentum", style = MaterialTheme.typography.titleLarge)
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
                    Text("Reset to +${state.value.settings.momentumReset} (burn)")
                }
            }
            Text(
                "Max momentum: $max (change in Settings). Add momentum to action rolls from a move card; burning replaces your action score with the momentum value.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrackCard(vm: AppViewModel, track: ProgressTrack) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(track.name, style = MaterialTheme.typography.titleMedium)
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
            ProgressBoxes(track)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledIconButton(onClick = { vm.upsertTrack(track.copy(ticks = track.clampedTicks - 1)) }, enabled = track.clampedTicks > 0) {
                    Icon(Icons.Filled.Remove, contentDescription = "Remove tick")
                }
                FilledIconButton(onClick = { vm.upsertTrack(track.copy(ticks = track.clampedTicks + 1)) }, enabled = track.clampedTicks < 40) {
                    Icon(Icons.Filled.Add, contentDescription = "Add tick")
                }
                TextButton(onClick = { vm.upsertTrack(track.copy(ticks = track.clampedTicks + track.rank.ticksPerRoll)) }) {
                    Text("+${track.rank.ticksPerRoll} (${track.rank.label} roll)")
                }
                TextButton(onClick = { vm.upsertTrack(track.copy(ticks = 0)) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Text(" Clear")
                }
            }
        }
    }
}

@Composable
private fun CounterRow(vm: AppViewModel, counter: Counter) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(counter.name, style = MaterialTheme.typography.titleMedium)
            }
            FilledIconButton(onClick = { vm.upsertCounter(counter.copy(value = (counter.value - 1).coerceAtLeast(counter.min))) }, enabled = counter.value > counter.min) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease ${counter.name}")
            }
            Text(
                "${counter.value}/${counter.max}",
                Modifier.padding(horizontal = 14.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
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
