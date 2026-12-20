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
import androidx.compose.ui.unit.dp
import com.obsidianroll.data.BuiltinThemes
import com.obsidianroll.data.Move
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import com.obsidianroll.ui.components.SectionHeader
import java.io.File

/**
 * More: theme picker (dropdown), background picture, sound/vibration, the move
 * editor (moved here so the Moves tab stays a clean reference), and backups.
 */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    val settings = state.value.settings
    val context = LocalContext.current
    var editingMove by remember { mutableStateOf<Move?>(null) }
    var addingMove by remember { mutableStateOf(false) }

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
    val importMime = arrayOf("application/json", "text/plain", "application/octet-stream")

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
            onSelect = { vm.updateSettings { s -> s.copy(themeId = it.id) } },
        )

        SectionHeader("Background Picture")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Text("  Choose picture")
            }
            if (settings.customBackgroundPath != null) {
                TextButton(onClick = { vm.setCustomBackground(null) }) { Text("Remove") }
            }
        }
        Text(
            if (settings.customBackgroundPath == null) "Using the themed scene. Pick any picture from your device and the UI adjusts its scrim to stay readable."
            else "Custom picture applied.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionHeader("Feedback")
        ToggleRow("Sound effects", settings.sound) { v -> vm.updateSettings { it.copy(sound = v) } }
        ToggleRow("Vibration", settings.vibrate) { v -> vm.updateSettings { it.copy(vibrate = v) } }

        SectionHeader("Edit Moves")
        state.value.moves.forEach { move ->
            Card(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(move.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(move.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledIconButton(onClick = { editingMove = move }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${move.name}")
                    }
                }
            }
        }
        OutlinedButton(onClick = { addingMove = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  New move")
        }
        OutlinedButton(onClick = { vm.restoreBuiltinMoves() }, modifier = Modifier.fillMaxWidth()) {
            Text("Restore built-in IronSworn moves")
        }

        SectionHeader("Backup & Portability")
        OutlinedButton(onClick = { exportDoc.launch("obsidian-roll-backup.json") }, modifier = Modifier.fillMaxWidth()) {
            Text("Export everything as JSON")
        }
        OutlinedButton(onClick = { importDoc.launch(importMime) }, modifier = Modifier.fillMaxWidth()) {
            Text("Import from JSON backup")
        }

        Text(
            "Obsidian Roll v0.1.1 — a dice companion for solo IronSworn. Rules text is CC-BY Shawn Tomkin's Ironsworn; this app is an unofficial tool.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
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
    if (addingMove) {
        MoveEditorDialog(
            initial = null,
            onDismiss = { addingMove = false },
            onSave = {
                vm.upsertMove(it)
                addingMove = false
            },
            onDelete = null,
        )
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = value, onCheckedChange = onChange)
    }
}
