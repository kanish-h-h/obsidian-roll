package com.obsidianroll.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidianroll.data.JournalItem
import com.obsidianroll.data.RollLogEntry
import com.obsidianroll.data.Session
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import com.obsidianroll.ui.components.SectionHeader
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val stampFormat = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")
private val dayFormat = DateTimeFormatter.ofPattern("d MMM yyyy")

/**
 * The Chronicle: session story journals with auto-captured rolls, plus the
 * classic "all rolls" history view.
 */
@Composable
fun ChronicleScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState().value
    var view by rememberSaveable { mutableStateOf("sessions") }

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Chronicle", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            FilterChip(
                selected = view == "sessions",
                onClick = { view = "sessions" },
                label = { Text("Story") },
            )
            Spacer(Modifier.padding(start = 6.dp))
            FilterChip(
                selected = view == "rolls",
                onClick = { view = "rolls" },
                label = { Text("All Rolls") },
            )
        }
        if (view == "sessions") {
            SessionsView(vm, state.sessions, state.activeSessionId)
        } else {
            AllRollsView(vm)
        }
    }
}

// ───────────────────────────────────────────────────────────── sessions

@Composable
private fun SessionsView(vm: AppViewModel, sessions: List<Session>, activeId: String?) {
    var openSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewDialog by remember { mutableStateOf(false) }

    val openSession = sessions.firstOrNull { it.id == openSessionId }
    if (openSession != null) {
        SessionDetail(vm, openSession, isActive = openSession.id == activeId, onBack = { openSessionId = null })
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { showNewDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New session")
        }
        if (sessions.isEmpty()) {
            Text(
                "Start a session, then play and write. Every roll is captured into the story as it happens — export it as Markdown when you're done.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        sessions.forEach { session ->
            Card(onClick = { openSessionId = session.id }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            session.title,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (session.id == activeId) {
                            Text(
                                "LIVE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                    Text(
                        dayFormat.format(Instant.ofEpochMilli(session.startedAt).atZone(ZoneId.systemDefault())) +
                            " · ${session.rollCount} rolls · ${session.storyCount} paragraphs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        NameDialog(
            title = "New session",
            confirmLabel = "Begin",
            onDismiss = { showNewDialog = false },
        ) { name ->
            vm.newSession(name)
            showNewDialog = false
        }
    }
}

@Composable
private fun SessionDetail(
    vm: AppViewModel,
    session: Session,
    isActive: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var hideRolls by rememberSaveable(session.id) { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(setOf<String>()) }
    var storyDraft by remember { mutableStateOf("") }
    var showRename by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri: Uri? ->
        if (uri != null) {
            vm.exportSessionMarkdown(session.id) { markdown ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(markdown.toByteArray()) }
                }
            }
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Sessions") }
            Spacer(Modifier.weight(1f))
            if (isActive) {
                Text("LIVE", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.padding(start = 6.dp))
            }
            FilledIconButton(onClick = { showRename = true }) {
                Icon(Icons.Filled.Edit, contentDescription = "Rename session")
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    session.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    dayFormat.format(Instant.ofEpochMilli(session.startedAt).atZone(ZoneId.systemDefault())) +
                        " · ${session.rollCount} rolls · ${session.storyCount} paragraphs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = session.autoCapture, onCheckedChange = { vm.setAutoCapture(session.id, it) })
                    Text("Auto-capture rolls", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = hideRolls,
                        onCheckedChange = { hideRolls = it; revealed = emptySet() },
                    )
                    Text("Hide rolls while reading", style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isActive) {
                        OutlinedButton(onClick = { vm.endSession(session.id) }) { Text("End") }
                    } else {
                        OutlinedButton(onClick = { vm.reopenSession(session.id) }) { Text("Resume") }
                    }
                    OutlinedButton(onClick = { exportLauncher.launch("${session.title}.md") }) {
                        Text("Export MD")
                    }
                    TextButton(
                        onClick = {
                            vm.deleteSession(session.id)
                            onBack()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                }
            }
        }

        SectionHeader("The Story")

        session.items.forEach { item ->
            when (item) {
                is JournalItem.Story -> StoryParagraph(item.text)
                is JournalItem.Roll -> RollStoryCard(
                    entry = item.entry,
                    hidden = hideRolls && item.id !in revealed,
                    onToggle = {
                        revealed = if (item.id in revealed) revealed - item.id else revealed + item.id
                    },
                )
            }
        }
        if (session.items.isEmpty()) {
            Text(
                "Nothing here yet. Roll from any tab, and write below.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionHeader("Write")

        OutlinedTextField(
            value = storyDraft,
            onValueChange = { storyDraft = it },
            label = { Text("What happens next…") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = {
                    vm.addStory(session.id, storyDraft)
                    storyDraft = ""
                },
                enabled = storyDraft.isNotBlank(),
            ) {
                Text("Add to story")
            }
        }
        Spacer(Modifier.padding(bottom = 24.dp))
    }

    if (showRename) {
        NameDialog(
            title = "Rename session",
            confirmLabel = "Save",
            onDismiss = { showRename = false },
        ) { name ->
            vm.renameSession(session.id, name)
            showRename = false
        }
    }
}

@Composable
private fun StoryParagraph(text: String) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text,
            Modifier.fillMaxWidth().padding(14.dp),
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 16.sp,
            lineHeight = 25.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RollStoryCard(entry: RollLogEntry, hidden: Boolean, onToggle: () -> Unit) {
    if (hidden) {
        Card(onClick = onToggle, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.padding(start = 8.dp))
                Text(
                    "a roll happened here — tap to reveal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val verdictColor = when (entry.verdict) {
        "Strong Hit", "Yes" -> MaterialTheme.colorScheme.tertiary
        "Weak Hit" -> MaterialTheme.colorScheme.secondary
        "Miss" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                entry.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.verdict?.let {
                Text(it, color = verdictColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/* ─────────────────────────────── all rolls ─────────────────────────── */

private enum class RollFilter(val display: String, val kind: String?) {
    ALL("All rolls", null),
    MOVES("Moves", RollLogEntry.KIND_MOVE),
    DICE("Dice", RollLogEntry.KIND_FREE),
    ORACLE("Oracle", RollLogEntry.KIND_ORACLE),
}

@Composable
private fun AllRollsView(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    var filter by rememberSaveable { mutableStateOf(RollFilter.ALL) }
    val history = state.history.filter { filter.kind == null || it.kind == filter.kind }

    Row(verticalAlignment = Alignment.CenterVertically) {
        DropdownField(
            label = "Show",
            options = RollFilter.entries.toList(),
            selected = filter,
            optionLabel = { it.display },
            onSelect = { filter = it },
            modifier = Modifier.weight(1f),
        )
        if (state.history.isNotEmpty()) {
            TextButton(
                onClick = { vm.clearHistory() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                Text("Clear")
            }
        }
    }
    Spacer(Modifier.padding(vertical = 4.dp))
    if (history.isEmpty()) {
        Text(
            "Nothing here yet. Every roll you make lands in this list.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(history, key = { it.id }) { entry ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            entry.label,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        entry.verdict?.let {
                            Text(
                                it,
                                color = when (it) {
                                    "Strong Hit", "Yes" -> MaterialTheme.colorScheme.tertiary
                                    "Weak Hit" -> MaterialTheme.colorScheme.secondary
                                    "Miss" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stampFormat.format(Instant.ofEpochMilli(entry.atEpochMillis).atZone(ZoneId.systemDefault())),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
