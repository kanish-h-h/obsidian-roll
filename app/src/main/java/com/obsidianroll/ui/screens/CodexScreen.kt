package com.obsidianroll.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.obsidianroll.data.BuiltinThemes
import com.obsidianroll.data.Move
import com.obsidianroll.data.Settings
import com.obsidianroll.data.WALLPAPERS
import com.obsidianroll.data.WorldTruth
import com.obsidianroll.data.worldTruths
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import com.obsidianroll.ui.components.SectionHeader
import java.io.File

/**
 * The Codex: theme + background scenes, feedback, the move editor (organized by
 * category), backups, and the colophon.
 */
@Composable
fun CodexScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState().value
    val settings = state.settings
    val context = LocalContext.current
    var editingMove by remember { mutableStateOf<Move?>(null) }
    var showNewMove by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
                val dest = File(dir, "custom_background.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                vm.setCustomBackground(dest.absolutePath)
            }
        }
    }

    val exportDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            vm.exportJson { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }
            }
        }
    }

    val importDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()?.let { vm.importJson(it) }
        }
    }
    val importMimes = arrayOf("application/json", "text/plain", "application/octet-stream")

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader("Theme")
        DropdownField(
            label = "Region of the Ironlands",
            options = BuiltinThemes.all,
            selected = BuiltinThemes.byId(settings.themeId) ?: BuiltinThemes.IRONSWORN,
            optionLabel = { it.name },
            onSelect = { theme -> vm.updateSettings { it.copy(themeId = theme.id) } },
        )

        SectionHeader("Background")
        DropdownField(
            label = "Wallpaper scene",
            options = listOf(Settings.AUTO_BACKGROUND, Settings.PROCEDURAL_BACKGROUND) + WALLPAPERS.map { it.id },
            selected = settings.backgroundScene,
            optionLabel = { scene ->
                when (scene) {
                    Settings.AUTO_BACKGROUND -> "Auto — follow the region theme"
                    Settings.PROCEDURAL_BACKGROUND -> "None — procedural art only"
                    else -> WALLPAPERS.firstOrNull { it.id == scene }?.label ?: scene
                }
            },
            onSelect = { scene -> vm.updateSettings { it.copy(backgroundScene = scene) } },
        )
        Text(
            "Every region theme carries its own wallpaper. Force a specific one here — " +
                "or pick your own picture below, which always wins.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Text("  Your own picture")
            }
            if (settings.customBackgroundPath != null) {
                TextButton(onClick = { vm.setCustomBackground(null) }) { Text("Remove") }
            }
        }

        SectionHeader("Feedback")
        ToggleRow("Sound effects", settings.sound) { v -> vm.updateSettings { it.copy(sound = v) } }
        ToggleRow("Vibration", settings.vibrate) { v -> vm.updateSettings { it.copy(vibrate = v) } }

        SectionHeader("Moves")
        val categories = state.moves.map { it.category }.distinct()
        categories.forEach { category ->
            Text(
                category,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
            state.moves.filter { it.category == category }.forEach { move ->
                Card(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            move.name,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FilledIconButton(onClick = { editingMove = move }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit ${move.name}")
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = { showNewMove = true }, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New move")
        }
        OutlinedButton(onClick = { vm.restoreBuiltinMoves() }) {
            Text("Restore built-in Ironsworn moves")
        }

        SectionHeader("World Truths")
        Text(
            "Answer the questions that shaped your Ironlands. Tap a truth to write it — " +
                "these truths become the backdrop of your saga.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val truthsById = state.truths.associateBy { it.id }
        worldTruths().forEach { seed ->
            val truth = truthsById[seed.id] ?: seed
            TruthRow(truth, onEdit = { vm.saveTruth(it) })
        }

        SectionHeader("Backups")
        OutlinedButton(onClick = { exportDoc.launch("obsidian-roll-backup.json") }, modifier = Modifier.fillMaxWidth()) {
            Text("Export everything as JSON")
        }
        OutlinedButton(onClick = { importDoc.launch(importMimes) }, modifier = Modifier.fillMaxWidth()) {
            Text("Import from JSON backup")
        }

        Colophon()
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
    if (showNewMove) {
        MoveEditorDialog(
            initial = null,
            onDismiss = { showNewMove = false },
            onSave = {
                vm.upsertMove(it)
                showNewMove = false
            },
            onDelete = null,
        )
    }
}

@Composable
private fun Colophon() {
    Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Obsidian Roll",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(
            "v0.3.1 · a solo companion for the Ironlands",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Unofficial fan tool. Ironsworn is created by Shawn Tomkin\nand licensed Creative Commons BY 4.0 — ironswornrpg.com",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun TruthRow(truth: WorldTruth, onEdit: (WorldTruth) -> Unit) {
    var editing by remember(truth.id) { mutableStateOf(false) }
    var draft by remember(truth.id) { mutableStateOf(truth.text) }
    Card(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    truth.title,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = {
                    if (editing) {
                        onEdit(truth.copy(text = draft.trim()))
                    }
                    editing = !editing
                }) { Text(if (editing) "Done" else "Write") }
            }
            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Untouched by the default assumption — write your truth") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            } else if (truth.text.isNotBlank()) {
                Text(
                    truth.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = value, onCheckedChange = onChange)
    }
}
