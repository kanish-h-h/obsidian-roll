package com.obsidianroll.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * The Chronicle: session story journals (Obsidian-style read/edit, foldable roll
 * callouts) plus the full "all rolls" view. Re-opens the live session.
 */
@Composable
fun ChronicleScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState().value
    var view by rememberSaveable { mutableStateOf("story") }
    var openSessionId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.activeSessionId) {
        if (state.activeSessionId != null) {
            openSessionId = state.activeSessionId
            view = "story"
        }
    }

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        if (openSessionId != null) {
            val session = state.sessions.firstOrNull { it.id == openSessionId }
            if (session != null) {
                SessionDetail(vm, session, isActive = session.id == state.activeSessionId) { openSessionId = null }
                return@Column
            }
            openSessionId = null
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Chronicle", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            FilterChipSmall("Story", view == "story") { view = "story" }
            Spacer(Modifier.padding(start = 6.dp))
            FilterChipSmall("All Rolls", view == "rolls") { view = "rolls" }
        }
        if (view == "story") {
            SessionsView(vm, state.sessions, state.activeSessionId) { openSessionId = it }
        } else {
            AllRollsView(vm)
        }
    }
}

@Composable
private fun FilterChipSmall(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(selected = selected, onClick = onClick, label = {
        Text(label, style = MaterialTheme.typography.labelMedium)
    })
}

/* ────────────────────────────── sessions ────────────────────────── */

@Composable
private fun SessionsView(vm: AppViewModel, sessions: List<Session>, activeId: String?, onOpen: (String) -> Unit) {
    var showNewDialog by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var renameId by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (activeId == null) {
            OutlinedButton(onClick = { showNewDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("  New session")
            }
        }
        if (sessions.isEmpty()) {
            Text(
                "Start a session, then play and write — every roll is woven into the story as it happens.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        sessions.sortedByDescending { it.startedAt }.forEach { session ->
            val menuOpen = menuFor == session.id
            Card(onClick = { onOpen(session.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(session.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            dayFormat.format(Instant.ofEpochMilli(session.startedAt).atZone(ZoneId.systemDefault())) +
                                " · ${session.rollCount} rolls · ${session.storyCount} paragraphs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (session.id == activeId) {
                        Text("LIVE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.padding(start = 6.dp))
                    }
                    Box {
                        FilledIconButton(onClick = { menuFor = if (menuOpen) null else session.id }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Session options")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuFor = null }) {
                            DropdownMenuItem(
                                text = { Text("Rename", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = { renameId = session.id; menuFor = null },
                                leadingIcon = { Icon(Icons.Filled.Edit, null) },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Auto-capture: ${if (session.autoCapture) "on" else "off"}",
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = { vm.setAutoCapture(session.id, !session.autoCapture); menuFor = null },
                                leadingIcon = {
                                    Icon(if (session.autoCapture) Icons.Filled.Check else Icons.Filled.Close, null)
                                },
                            )
                            if (session.id == activeId) {
                                DropdownMenuItem(
                                    text = { Text("End session", color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = { vm.endSession(session.id); menuFor = null },
                                    leadingIcon = { Icon(Icons.Filled.Stop, null) },
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Resume (make live)", color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = { vm.reopenSession(session.id); menuFor = null },
                                    leadingIcon = { Icon(Icons.Filled.PlayArrow, null) },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = { vm.deleteSession(session.id); menuFor = null },
                                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            )
                        }
                    }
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
    renameId?.let { id ->
        NameDialog(
            title = "Rename session",
            confirmLabel = "Save",
            onDismiss = { renameId = null },
        ) { name ->
            vm.renameSession(id, name)
            renameId = null
        }
    }
}

/* ─────────────────────────── session detail ─────────────────────── */

@Composable
private fun SessionDetail(vm: AppViewModel, session: Session, isActive: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var editMode by rememberSaveable("edit_${session.id}") { mutableStateOf(false) }
    var storyDraft by remember { mutableStateOf("") }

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
        // minimal header: back · title · live badge · read/edit toggle
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Column(Modifier.weight(1f)) {
                Text(session.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "${session.rollCount} rolls · ${session.storyCount} lines" +
                        if (isActive) " · LIVE" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                )
            }
            TextButton(onClick = { editMode = !editMode }) {
                Icon(
                    if (editMode) Icons.Filled.Visibility else Icons.Filled.Edit,
                    contentDescription = if (editMode) "Switch to reading" else "Switch to editing",
                )
                Text(if (editMode) "Read" else "Edit")
            }
        }

        // story: line-wise, callouts interleaved
        session.items.forEach { item ->
            when (item) {
                is JournalItem.Story -> StoryLine(vm, session.id, item, editable = editMode)
                is JournalItem.Roll -> RollCallout(item.entry)
            }
        }
        if (session.items.isEmpty()) {
            Text(
                if (editMode) "Write the first line below, or roll from any tab."
                else "Your tale begins here. Switch to Edit to write.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        // editor only in edit mode (Obsidian style)
        if (editMode) {
            OutlinedTextField(
                value = storyDraft,
                onValueChange = { storyDraft = it },
                label = { Text("What happens next…") },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                minLines = 2,
            )
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isActive) {
                    OutlinedButton(onClick = { vm.endSession(session.id) }) { Text("End session") }
                } else {
                    OutlinedButton(onClick = { vm.reopenSession(session.id) }) { Text("Resume") }
                }
                OutlinedButton(onClick = { exportLauncher.launch("${session.title}.md") }) {
                    Text("Export MD")
                }
                Button(
                    onClick = {
                        vm.addStory(session.id, storyDraft)
                        storyDraft = ""
                    },
                    enabled = storyDraft.isNotBlank(),
                ) { Text("Add to story") }
            }
        }
    }
}

/* ─────────────────────────── story + callouts ───────────────────── */

/**
 * A story line: plain reading text in read mode; in edit mode tap to edit inline
 * and delete. No boxes — it reads like a page, not a form.
 */
@Composable
private fun StoryLine(vm: AppViewModel, sessionId: String, item: JournalItem.Story, editable: Boolean) {
    var editing by remember(item.id) { mutableStateOf(false) }
    var draft by remember(item.id) { mutableStateOf(item.text) }

    if (editable && editing) {
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                minLines = 1,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 25.sp),
            )
            FilledIconButton(onClick = {
                vm.updateStory(sessionId, item.id, draft)
                editing = false
            }) { Icon(Icons.Filled.Check, contentDescription = "Save line") }
            FilledIconButton(onClick = {
                editing = false
                draft = item.text
            }) { Icon(Icons.Filled.Close, contentDescription = "Cancel") }
        }
        return
    }

    Row(
        Modifier
            .fillMaxWidth()
            .then(if (editable) Modifier.clickable { editing = true; draft = item.text } else Modifier)
            .padding(vertical = 4.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            item.text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp, lineHeight = 27.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (editable) {
            FilledIconButton(
                onClick = { vm.deleteStory(sessionId, item.id) },
                modifier = Modifier.padding(start = 8.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete line")
            }
        }
    }
}

/**
 * Roll callout (Obsidian style): verdict-colored accent bar; header = icon · label ·
 * chevron (no verdict while folded, so re-reading stays spoiler-free); unfolded body
 * shows aligned dice rows and a timestamp.
 */
@Composable
private fun RollCallout(entry: RollLogEntry) {
    var unfolded by rememberSaveable(entry.id) { mutableStateOf(false) }
    val verdictColor = when (entry.verdict) {
        "Strong Hit", "Yes" -> MaterialTheme.colorScheme.tertiary
        "Weak Hit" -> MaterialTheme.colorScheme.secondary
        "Miss" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when (entry.kind) {
        RollLogEntry.KIND_ORACLE -> "🔮"
        RollLogEntry.KIND_FREE -> "🎲"
        else -> "⚔"
    }

    Card(
        onClick = { unfolded = !unfolded },
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(10.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        ),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(verdictColor)
            )
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(icon, fontSize = 14.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        entry.label,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (unfolded && entry.verdict != null) {
                        Text(
                            entry.verdict + if (entry.isMatch) " · match" else "",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = verdictColor,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(
                        if (unfolded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (unfolded) "Fold" else "Unfold",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (unfolded) {
                    Spacer(Modifier.height(6.dp))
                    val rows = entry.rows
                    if (rows.isEmpty()) {
                        Text(
                            entry.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        rows.forEach { row -> CalloutRow(row) }
                        Text(
                            stampFormat.format(Instant.ofEpochMilli(entry.atEpochMillis).atZone(ZoneId.systemDefault())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One aligned dice row: label · dice tokens · bonus · total, evenly spaced. */
@Composable
private fun CalloutRow(row: com.obsidianroll.data.DiceRow) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, bottom = 4.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            row.label,
            Modifier.width(88.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (row.dice.isEmpty()) {
                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                row.dice.forEach { d ->
                    Text(
                        "▣ $d",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            if (row.bonus != null && row.bonus != 0) {
                Text(
                    if (row.bonus > 0) "+${row.bonus}" else "${row.bonus}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
            if (row.total != null) {
                Text(
                    "= ${row.total}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/* ─────────────────────────────── all rolls ──────────────────────── */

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
        items(history, key = { it.id }) { entry -> RollCallout(entry) }
    }
}
