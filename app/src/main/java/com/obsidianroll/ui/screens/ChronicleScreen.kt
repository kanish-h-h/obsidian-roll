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
import androidx.compose.material3.Surface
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
    var openLoreTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingLink by rememberSaveable { mutableStateOf<String?>(null) }

    // a [[wiki link]] was tapped: open the entry if it exists, else offer to create it
    pendingLink?.let { title ->
        if (vm.loreByTitle(title) != null) {
            LaunchedEffect(title) {
                openLoreTitle = title
                pendingLink = null
            }
        } else {
            CreateLoreDialog(
                initialTitle = title,
                onDismiss = { pendingLink = null },
                onCreate = { created, type ->
                    vm.createLore(created, type)
                    openLoreTitle = created
                    pendingLink = null
                },
            )
        }
    }

    LaunchedEffect(state.activeSessionId) {
        if (state.activeSessionId != null) {
            openSessionId = state.activeSessionId
            view = "story"
        }
    }

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        val loreEntry = openLoreTitle?.let { title -> vm.loreByTitle(title) }
        if (loreEntry != null) {
            LoreDetail(
                vm = vm,
                entry = loreEntry,
                onBack = { openLoreTitle = null },
                onLink = { openLoreTitle = it },
            )
            return@Column
        }

        if (openSessionId != null) {
            val session = state.sessions.firstOrNull { it.id == openSessionId }
            if (session != null) {
                SessionDetail(
                    vm = vm,
                    session = session,
                    isActive = session.id == state.activeSessionId,
                    onBack = { openSessionId = null },
                    onOpenLore = { pendingLink = it },
                )
                return@Column
            }
            openSessionId = null
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Chronicle", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            FilterChipSmall("Story", view == "story") { view = "story" }
            Spacer(Modifier.padding(start = 4.dp))
            FilterChipSmall("Lore", view == "lore") { view = "lore" }
            Spacer(Modifier.padding(start = 4.dp))
            FilterChipSmall("Rolls", view == "rolls") { view = "rolls" }
        }
        when (view) {
            "story" -> SessionsView(vm, state.sessions, state.activeSessionId) { openSessionId = it }
            "lore" -> LoreView(vm, activeExists = state.activeSession != null, onOpen = { openLoreTitle = it })
            else -> AllRollsView(vm)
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
private fun SessionDetail(
    vm: AppViewModel,
    session: Session,
    isActive: Boolean,
    onBack: () -> Unit,
    onOpenLore: (String) -> Unit,
) {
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

        // story: line-wise, callouts and lore interleaved
        session.items.forEach { item ->
            when (item) {
                is JournalItem.Story -> StoryLine(vm, session.id, item, editable = editMode, onOpenLore = onOpenLore)
                is JournalItem.Roll -> RollCallout(
                    entry = item.entry,
                    onDelete = { vm.deleteSessionItem(session.id, item.id) },
                )
                is JournalItem.Lore -> LoreStoryCard(
                    title = item.title,
                    onDelete = { vm.deleteSessionItem(session.id, item.id) },
                    onOpen = { onOpenLore(item.title) },
                )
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
private fun StoryLine(
    vm: AppViewModel,
    sessionId: String,
    item: JournalItem.Story,
    editable: Boolean,
    onOpenLore: (String) -> Unit,
) {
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
        com.obsidianroll.ui.components.LinkedText(
            text = item.text,
            onLink = onOpenLore,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp, lineHeight = 27.sp),
        )
        if (editable) {
            FilledIconButton(
                onClick = { vm.deleteSessionItem(sessionId, item.id) },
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
private fun RollCallout(entry: RollLogEntry, onDelete: (() -> Unit)? = null) {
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
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stampFormat.format(Instant.ofEpochMilli(entry.atEpochMillis).atZone(ZoneId.systemDefault())),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 0.dp).weight(1f),
                            )
                            if (onDelete != null) {
                                FilledIconButton(
                                    onClick = onDelete,
                                    modifier = Modifier.padding(start = 8.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete this roll")
                                }
                            }
                        }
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
        items(history, key = { it.id }) { entry ->
            RollCallout(entry = entry, onDelete = { vm.deleteHistoryEntry(entry.id) })
        }
    }
}

/* ───────────────────────────────── lore ─────────────────────────── */

@Composable
private fun LoreView(vm: AppViewModel, activeExists: Boolean, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    var typeFilter by rememberSaveable { mutableStateOf("all") }
    var showNew by remember { mutableStateOf(false) }

    val matchesType: (com.obsidianroll.data.LoreEntry) -> Boolean =
        { typeFilter == "all" || it.type.name.lowercase() == typeFilter }
    val sessionsById = state.sessions.associateBy { it.id }
    val grouped = state.lore.filter { it.sessionId != null && matchesType(it) }
        .groupBy { it.sessionId!! }
        .toList()
        .sortedBy { (sid, _) -> sessionsById[sid]?.startedAt ?: 0L }
        .reversed()
    val general = state.lore.filter { it.sessionId == null && matchesType(it) }
        .sortedBy { it.title.lowercase() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DropdownField(
                label = "Kind",
                options = listOf("all") + com.obsidianroll.data.LoreType.entries.map { it.name.lowercase() },
                selected = typeFilter,
                optionLabel = { t ->
                    if (t == "all") "All lore" else com.obsidianroll.data.LoreType.entries.first { it.name.lowercase() == t }.label
                },
                onSelect = { typeFilter = it },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { showNew = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("New")
            }
        }
        Text(
            "Lore is filed under the session it surfaced in — or kept general. " +
                "Write [[Title]] anywhere to link entries; tapping a link opens or creates them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.lore.isEmpty()) {
            Text(
                "No lore yet. Add the people, places and powers of your Ironlands.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        grouped.forEach { (sid, entries) ->
            val session = sessionsById[sid]
            val live = state.activeSession?.id == sid
            Text(
                (if (live) "● " else "") + (session?.title ?: "A lost session") +
                    "  ·  " + entries.size + " entries",
                style = MaterialTheme.typography.titleSmall,
                color = if (live) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 6.dp),
            )
            entries.sortedBy { it.title.lowercase() }.forEach { entry ->
                LoreCard(entry, sessionTitle = null, activeExists = activeExists, vm = vm, onOpen = onOpen)
            }
        }
        if (general.isNotEmpty()) {
            Text(
                "General lore — usable in any session",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 6.dp),
            )
            general.forEach { entry ->
                val home = entry.sessionId?.let { sid -> sessionsById[sid]?.title }
                LoreCard(entry, sessionTitle = home, activeExists = activeExists, vm = vm, onOpen = onOpen)
            }
        }
    }

    if (showNew) {
        CreateLoreDialog(
            initialTitle = "",
            onDismiss = { showNew = false },
            onCreate = { title, type ->
                vm.createLore(title, type, state.activeSession?.id)
                showNew = false
            },
        )
    }
}

@Composable
private fun LoreCard(
    entry: com.obsidianroll.data.LoreEntry,
    sessionTitle: String?,
    activeExists: Boolean,
    vm: AppViewModel,
    onOpen: (String) -> Unit,
) {
    Card(onClick = { onOpen(entry.title) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (entry.type) {
                        com.obsidianroll.data.LoreType.CHARACTER -> "✦"
                        com.obsidianroll.data.LoreType.LOCATION -> "⌖"
                        com.obsidianroll.data.LoreType.WORLD -> "◍"
                        com.obsidianroll.data.LoreType.ITEM -> "⋄"
                        com.obsidianroll.data.LoreType.OTHER -> "◇"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    entry.title,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    entry.type.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (entry.text.isNotBlank()) {
                Text(
                    entry.text.replace(Regex("\\[\\[([^\\]]+)\\]\\]"), "$1"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sessionTitle != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ) {
                        Text(
                            "⏳ " + sessionTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (activeExists) {
                    TextButton(onClick = { vm.attachLoreToActiveSession(entry.id) }) {
                        Text("Add to live session", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoreDetail(vm: AppViewModel, entry: com.obsidianroll.data.LoreEntry, onBack: () -> Unit, onLink: (String) -> Unit) {
    var editing by remember(entry.id) { mutableStateOf(false) }
    var titleDraft by remember(entry.id) { mutableStateOf(entry.title) }
    var textDraft by remember(entry.id) { mutableStateOf(entry.text) }

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Lore") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { editing = !editing }) {
                Icon(if (editing) Icons.Filled.Visibility else Icons.Filled.Edit, contentDescription = null)
                Text(if (editing) "Read" else "Edit")
            }
        }
        if (editing) {
            OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = textDraft,
                onValueChange = { textDraft = it },
                label = { Text("What is known… (link with [[Title]])") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                minLines = 4,
            )
            val state by vm.state.collectAsState()
            val sessionOptions = listOf<String?>(null) + state.sessions.map { it.id }
            DropdownField(
                label = "Belongs to session",
                options = sessionOptions,
                selected = sessionOptions.firstOrNull { it == entry.sessionId },
                optionLabel = { id ->
                    if (id == null) "General — any session" else state.sessions.firstOrNull { it.id == id }?.title ?: "A lost session"
                },
                onSelect = { vm.setLoreSession(entry.id, it) },
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(
                    onClick = { vm.deleteLore(entry.id); onBack() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
                Button(
                    onClick = { vm.upsertLore(entry.copy(title = titleDraft.trim(), text = textDraft.trim())); editing = false },
                    enabled = titleDraft.isNotBlank(),
                ) { Text("Save") }
            }
        } else {
            Text(
                entry.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                entry.type.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 2.dp),
            )
            val state by vm.state.collectAsState()
            entry.sessionId?.let { sid ->
                state.sessions.firstOrNull { it.id == sid }?.let { session ->
                    Text(
                        "⏳ " + session.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            if (entry.text.isBlank()) {
                Text(
                    "Nothing recorded yet — switch to Edit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            } else {
                com.obsidianroll.ui.components.LinkedText(
                    text = entry.text,
                    onLink = onLink,
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp, lineHeight = 27.sp),
                )
            }
        }
    }
}

@Composable
private fun LoreStoryCard(title: String, onDelete: () -> Unit, onOpen: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("📖", fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            FilledIconButton(
                onClick = onDelete,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove lore from story")
            }
        }
    }
}

@Composable
private fun CreateLoreDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onCreate: (String, com.obsidianroll.data.LoreType) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var type by remember { mutableStateOf(com.obsidianroll.data.LoreType.LOCATION) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("New lore entry", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                DropdownField(
                    label = "Kind",
                    options = com.obsidianroll.data.LoreType.entries.toList(),
                    selected = type,
                    optionLabel = { it.label },
                    onSelect = { type = it },
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onCreate(title.trim(), type) }, enabled = title.isNotBlank()) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
