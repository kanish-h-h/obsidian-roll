package com.obsidianroll.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.data.BuiltinThemes
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.SectionHeader
import java.io.File

/** Themes, custom background, sound/vibration, character stats, momentum limits, backup. */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val state = vm.state.collectAsState()
    val settings = state.value.settings
    val context = LocalContext.current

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
        BuiltinThemes.all.forEach { theme ->
            ThemeRow(
                name = theme.name,
                selected = settings.themeId == theme.id,
                colors = listOf(theme.primary, theme.secondary, theme.accent, theme.surface),
                onClick = { vm.updateSettings { it.copy(themeId = theme.id) } },
            )
        }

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

        SectionHeader("Character")
        val charName = state.value.character.name
        var nameDraft by remember { mutableStateOf(charName) }
        OutlinedTextField(
            value = nameDraft,
            onValueChange = { nameDraft = it },
            label = { Text("Character name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = { vm.setCharacter(state.value.character.copy(name = nameDraft)) }) { Text("Save name") }
        Stat.entries.forEach { stat ->
            val value = state.value.character.stats[stat] ?: 0
            StatRow(label = stat.label, value = value,
                onMinus = {
                    val c = state.value.character
                    vm.setCharacter(c.copy(stats = c.stats + (stat to (value - 1).coerceIn(0, 5))))
                },
                onPlus = {
                    val c = state.value.character
                    vm.setCharacter(c.copy(stats = c.stats + (stat to (value + 1).coerceIn(0, 5))))
                })
        }

        SectionHeader("Momentum")
        var maxDraft by remember(settings.momentumMax) { mutableStateOf(settings.momentumMax.toFloat()) }
        Text("Maximum: ${maxDraft.toInt()}", color = MaterialTheme.colorScheme.onSurface)
        Slider(
            value = maxDraft,
            onValueChange = { maxDraft = it },
            onValueChangeFinished = {
                vm.updateSettings { s -> s.copy(momentumMax = maxDraft.toInt().coerceIn(5, 10)) }
            },
            valueRange = 5f..10f,
            steps = 4,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Reset value after burn: ", Modifier.weight(1f))
            FilledIconButton(onClick = { vm.updateSettings { it.copy(momentumReset = (it.momentumReset - 1).coerceIn(-2, 8)) } }) {
                Icon(Icons.Filled.Remove, contentDescription = "Lower reset value")
            }
            Text("+${settings.momentumReset}", Modifier.padding(horizontal = 14.dp), style = MaterialTheme.typography.titleMedium)
            FilledIconButton(onClick = { vm.updateSettings { it.copy(momentumReset = (it.momentumReset + 1).coerceIn(-2, 8)) } }) {
                Icon(Icons.Filled.Add, contentDescription = "Raise reset value")
            }
        }

        SectionHeader("Moves")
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
            "Obsidian Roll — a dice companion for solo IronSworn. Rules text is CC-BY Shawn Tomkin's Ironsworn; this app is an unofficial tool.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

@Composable
private fun ThemeRow(name: String, selected: Boolean, colors: List<Long>, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(
                2.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(12.dp),
            ),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                colors.forEach { c ->
                    Box(Modifier.size(22.dp).background(Color(c), RoundedCornerShape(6.dp)))
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
private fun StatRow(label: String, value: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FilledIconButton(onClick = onMinus, enabled = value > 0) {
            Icon(Icons.Filled.Remove, contentDescription = "Lower $label")
        }
        Text("$value", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.headlineSmall)
        FilledIconButton(onClick = onPlus, enabled = value < 5) {
            Icon(Icons.Filled.Add, contentDescription = "Raise $label")
        }
    }
}
