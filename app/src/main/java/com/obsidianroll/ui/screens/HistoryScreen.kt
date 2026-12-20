package com.obsidianroll.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obsidianroll.data.RollLogEntry
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("dd MMM · HH:mm")

private enum class HistoryFilter(val label: String, val kind: String?) {
    ALL("All rolls", null),
    MOVES("Moves", RollLogEntry.KIND_MOVE),
    DICE("Dice", RollLogEntry.KIND_FREE),
    ORACLE("Oracle", RollLogEntry.KIND_ORACLE),
}

/** Every roll made in the session, newest first, filterable by kind. */
@Composable
fun HistoryScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    val history = state.value.history.filter { filter.kind == null || it.kind == filter.kind }

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Roll History", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            if (state.value.history.isNotEmpty()) {
                TextButton(
                    onClick = { vm.clearHistory() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                    Text(" Clear all")
                }
            }
        }
        DropdownField(
            label = "Show",
            options = HistoryFilter.entries.toList(),
            selected = filter,
            optionLabel = { it.label },
            onSelect = { filter = it },
            modifier = Modifier.padding(vertical = 4.dp),
        )
        if (history.isEmpty()) {
            Text(
                "Nothing here yet. Every dice roll, move and oracle ask lands in this chronicle.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp),
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history, key = { it.id }) { entry -> HistoryCard(entry) }
            }
        }
    }
}

@Composable
private fun HistoryCard(entry: RollLogEntry) {
    val verdictColor = when {
        entry.verdict == "Strong Hit" || entry.verdict == "Yes" -> MaterialTheme.colorScheme.tertiary
        entry.verdict == "Weak Hit" -> MaterialTheme.colorScheme.secondary
        entry.verdict == "Miss" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(entry.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            entry.verdict?.let {
                Text(it, color = verdictColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                entry.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                timeFormat.format(Instant.ofEpochMilli(entry.atEpochMillis).atZone(ZoneId.systemDefault())),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
