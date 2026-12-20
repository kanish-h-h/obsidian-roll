package com.obsidianroll.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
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
 * The Chronicle: session story journals with auto-captured rolls (foldable
 * callouts), plus the full "all rolls" view. Re-opens the live session.
 */
@Composable
fun ChronicleScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState().value
    var view by rememberSaveable { mutableStateOf("story") }
    var openSessionId by rememberSaveable { mutableStateOf<String?>(null) }

    // always land inside the live session; otherwise stay on the list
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
        if (view == "story") SessionsView(vm, state.sessions, state.activeSessionId) { openSessionId = it }
        else AllRollsView(vm)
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
            Card(onClick = { onOpen(session.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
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
}

/* ─────────────────────────── session detail ─────────────────────── */

@Composable
private fun SessionDetail(vm: AppViewModel, session: Session, isActive: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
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
        // compact header: back + title + live, one row of small actions
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
                Text("←")
            }
            Column(Modifier.weight(1f)) {
                Text(session.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "${session.rollCount} rolls · ${session.storyCount} paragraphs" +
                        if (isActive) " · LIVE" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                )
            }
            IconAction(if (session.autoCapture) Icons.Filled.Check else Icons.Filled.Close, "Auto-capture") {
                vm.setAutoCapture(session.id, !session.autoCapture)
            }
            IconAction(Icons.Filled.Edit, "Rename") { showRename = true }
        }
        Text(
            "Auto-capture ${if (session.autoCapture) "on — rolls weave into the story" else "off — attach nothing"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 40.dp, bottom = 6.dp),
        )

        // the story: line-wise, no boxed paragraphs
        session.items.forEach { item ->
            when (item) {
                is JournalItem.Story -> StoryLine(vm, session.id, item)
                is JournalItem.Roll -> RollCallout(item.entry)
            }
        }
        if (session.items.isEmpty()) {
            Text(
                "Your tale begins here. Roll from any tab, write below.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        // write field
        OutlinedTextField(
            value = storyDraft,
            onValueChange = { storyDraft = it },
            label = { Text("What happens next…") },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            minLines = 2,
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { vm.deleteSession(session.id); onBack() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete session") }
            if (isActive) OutlinedButton(onClick = { vm.endSession(session.id) }) { Text("End") }
            else OutlinedButton(onClick = { vm.reopenSession(session.id) }) { Text("Resume") }
            Button(
                onClick = {
                    vm.addStory(session.id, storyDraft)
                    storyDraft = ""
                },
                enabled = storyDraft.isNotBlank(),
            ) { Text("Add to story") }
        }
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
private fun IconAction(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    FilledIconButton(onClick = onClick, modifier = Modifier.padding(start = 4.dp)) {
        Icon(icon, contentDescription = description)
    }
}

/* ─────────────────────────── story + callouts ───────────────────── */

/** A story line: plain reading text; tap to edit inline; small delete at the end. */
@Composable
private fun StoryLine(vm: AppViewModel, sessionId: String, item: JournalItem.Story) {
    var editing by remember(item.id) { mutableStateOf(false) }
    var draft by remember(item.id) { mutableStateOf(item.text) }

    if (editing) {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                minLines = 1,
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
            .clickable { editing = true }
            .padding(vertical = 5.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "   ",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            item.text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp, lineHeight = 26.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        FilledIconButton(
            onClick = { vm.deleteStory(sessionId, item.id) },
            modifier = Modifier.padding(start = 6.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete line", modifier = Modifier.padding(0.dp))
        }
    }
}

/**
 * Roll callout, Obsidian-style (Option A): verdict-colored accent bar, compact
 * header (icon · label · fold chevron — no verdict while folded), and aligned
 * dice rows when unfolded. Rolls start folded: re-reading stays spoiler-free.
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(10.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        ),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(verdictColor)
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(icon, fontSize = 14.sp)
                    Spacer(Modifier.padding(start = 6.dp))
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
                        Spacer(Modifier.padding(start = 8.dp))
                    }
                    Icon(
                        if (unfolded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (unfolded) "Fold" else "Unfold",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (unfolded) {
                    Spacer(Modifier.padding(2.dp))
                    val rows = entry.rows
                    if (rows.isEmpty()) {
                        Text(
                            entry.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        rows.forEach { row ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    row.label,
                                    Modifier.width(78.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    row.dice.joinToString(" ") { d -> "▣$d" }.ifEmpty { "—" },
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    buildString {
                                        if (row.bonus != null && row.bonus != 0) append(if (row.bonus > 0) "+" else "").append(row.bonus)
                                        if (row.total != null) {
                                            append("  =  ").append(row.total)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            stampFormat.format(Instant.ofEpochMilli(entry.atEpochMillis).atZone(ZoneId.systemDefault())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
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
