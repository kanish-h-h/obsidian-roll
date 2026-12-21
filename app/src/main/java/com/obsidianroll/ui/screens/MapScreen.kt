package com.obsidianroll.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidianroll.R
import com.obsidianroll.data.MapMarker
import com.obsidianroll.data.MarkerType
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.DropdownField
import com.obsidianroll.ui.components.SectionHeader
import java.io.File

private val MAP_ASPECT = 3f / 4f

private fun markerColor(type: MarkerType, scheme: androidx.compose.material3.ColorScheme): Color = when (type) {
    MarkerType.HOME -> scheme.primary
    MarkerType.TOWN -> scheme.secondary
    MarkerType.ENEMY -> scheme.error
    MarkerType.VOW -> scheme.tertiary
    MarkerType.RUIN, MarkerType.CAMP, MarkerType.CUSTOM -> scheme.onSurfaceVariant
}

/**
 * The Ironlands journey map: a bundled stylized map (or your own picture), pins for
 * places — home, towns, enemy camps, vow sites — and dashed routes linking them in
 * travel order. The memory of where your character has walked.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MapScreen(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    var placeMode by remember { mutableStateOf(false) }
    var pendingPoint by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var editingMarker by remember { mutableStateOf<MapMarker?>(null) }
    var pickingRoute by remember { mutableStateOf<String?>(null) }
    var showRouteDialog by remember { mutableStateOf(false) }
    var routeNameDraft by remember { mutableStateOf("") }

    val mapBitmap = remember(state.settings.mapImagePath) {
        state.settings.mapImagePath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }?.getOrNull()?.asImageBitmap()
        }
    }
    val textMeasurer = rememberTextMeasurer()
    val scheme = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Ironlands Map", style = MaterialTheme.typography.headlineSmall)

        val status = when {
            pickingRoute != null -> {
                val route = state.routes.firstOrNull { it.id == pickingRoute }
                "Route \"${route?.name ?: ""}\" — tap markers in travel order (${route?.markerIds?.size ?: 0} linked)"
            }
            placeMode -> "Tap the map to place a marker"
            else -> "Tap a marker to edit it · use the buttons below to add places and journeys"
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(MAP_ASPECT)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.surface)
                .pointerInput(placeMode, pickingRoute, state.markers) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val fx = (offset.x / w).coerceIn(0f, 1f)
                        val fy = (offset.y / h).coerceIn(0f, 1f)
                        val hitRadius = 22.dp.toPx()
                        val hit = state.markers.firstOrNull { m ->
                            val dx = offset.x - m.x * size.width
                            val dy = offset.y - m.y * size.height
                            dx * dx + dy * dy <= hitRadius * hitRadius
                        }
                        when {
                            pickingRoute != null && hit != null -> vm.addToRoute(pickingRoute!!, hit.id)
                            hit != null -> editingMarker = hit
                            placeMode -> { pendingPoint = fx to fy; placeMode = false }
                        }
                    }
                },
        ) {
            if (mapBitmap != null) {
                Image(mapBitmap, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } else {
                Image(
                    painterResourceCompat(),
                    null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                state.routes.forEach { route ->
                    val points = route.markerIds
                        .mapNotNull { id -> state.markers.firstOrNull { it.id == id } }
                        .map { Offset(it.x * w, it.y * h) }
                    if (points.size >= 2) {
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path,
                            color = scheme.tertiary.copy(alpha = 0.85f),
                            style = Stroke(width = 5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))),
                        )
                    }
                }
                state.markers.forEach { m ->
                    val center = Offset(m.x * w, m.y * h)
                    drawCircle(Color.Black.copy(alpha = 0.45f), radius = 17f, center = center)
                    drawCircle(markerColor(m.type, scheme), radius = 14f, center = center)
                    drawCircle(Color(0xF0000000), radius = 14f, center = center, style = Stroke(2f))
                    val glyphLayout = textMeasurer.measure(
                        m.type.glyph,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = markerColor(m.type, scheme),
                        ),
                        maxLines = 1,
                    )
                    drawText(
                        glyphLayout,
                        topLeft = Offset(center.x - glyphLayout.size.width / 2f, center.y - 20f - glyphLayout.size.height),
                    )
                    val layout = textMeasurer.measure(
                        m.name,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF0E8D8),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    drawText(
                        layout,
                        topLeft = Offset(center.x - layout.size.width / 2f, center.y + 18f),
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { placeMode = !placeMode }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(if (placeMode) "  Placing…" else "  Place marker")
            }
            OutlinedButton(onClick = { showRouteDialog = true }) {
                Icon(Icons.Filled.Route, contentDescription = null)
                Text("  New route")
            }
        }

        if (pickingRoute != null) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Linking…",
                    Modifier.weight(1f),
                    color = scheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
                Button(onClick = { pickingRoute = null }) { Text("Done") }
                TextButton(
                    onClick = { vm.deleteRoute(pickingRoute!!); pickingRoute = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                ) { Text("Discard") }
            }
        }

        SectionHeader("Markers")
        if (state.markers.isEmpty()) {
            Text(
                "No places pinned yet. Mark your home, the towns you visit, enemy camps, vow sites…",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.markers.forEach { marker ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.8f),
                    onClick = { editingMarker = marker },
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            marker.type.glyph,
                            color = markerColor(marker.type, scheme),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            marker.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        SectionHeader("Routes")
        if (state.routes.isEmpty()) {
            Text(
                "No journeys drawn yet. Create a route, then tap markers in the order you traveled.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        state.routes.forEach { route ->
            val names = route.markerIds.mapNotNull { id -> state.markers.firstOrNull { it.id == id }?.name }
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(route.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Text(
                            names.ifEmpty { listOf("(empty)") }.joinToString(" → "),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = { pickingRoute = route.id }) { Text("Link") }
                    FilledIconButton(onClick = { vm.deleteRoute(route.id) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete ${route.name}")
                    }
                }
            }
        }

        SectionHeader("Map Picture")
        val pickMap = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) runCatching {
                val dir = File(context.filesDir, "maps").apply { mkdirs() }
                val dest = File(dir, "my_map.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                vm.setMapImage(dest.absolutePath)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                pickMap.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Text("  Your own map")
            }
            if (state.settings.mapImagePath != null) {
                TextButton(onClick = { vm.setMapImage(null) }) { Text("Use default") }
            }
        }
        Text(
            "Your picture replaces the bundled map; pins and routes are kept.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
    }

    // ── dialogs ──
    pendingPoint?.let { (fx, fy) ->
        var name by remember { mutableStateOf("") }
            var type by remember { mutableStateOf(MarkerType.TOWN) }
            AlertDialog(
                onDismissRequest = { pendingPoint = null },
                containerColor = scheme.surfaceContainerHigh,
                title = { Text("New place", color = scheme.onSurface) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                        DropdownField("Type", MarkerType.entries.toList(), type, { it.label }, { type = it })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        vm.addMarker(name, type, fx, fy)
                        pendingPoint = null
                    }, enabled = name.isNotBlank()) { Text("Place") }
                },
                dismissButton = { TextButton(onClick = { pendingPoint = null }) { Text("Cancel") } },
            )
    }

    editingMarker?.let { marker ->
        var name by remember(marker.id) { mutableStateOf(marker.name) }
        var type by remember(marker.id) { mutableStateOf(marker.type) }
        AlertDialog(
            onDismissRequest = { editingMarker = null },
            containerColor = scheme.surfaceContainerHigh,
            title = { Text("Edit place", color = scheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    DropdownField("Type", MarkerType.entries.toList(), type, { it.label }, { type = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateMarker(marker.copy(name = name.trim(), type = type))
                    editingMarker = null
                }, enabled = name.isNotBlank()) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = { vm.deleteMarker(marker.id); editingMarker = null },
                        colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                    ) { Text("Delete") }
                    TextButton(onClick = { editingMarker = null }) { Text("Cancel") }
                }
            },
        )
    }

    if (showRouteDialog) {
        AlertDialog(
            onDismissRequest = { showRouteDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            title = { Text("New route", color = scheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = routeNameDraft,
                    onValueChange = { routeNameDraft = it },
                    label = { Text("Journey name, e.g. To Everwood") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.createRoute(routeNameDraft) { id -> pickingRoute = id }
                    showRouteDialog = false
                    routeNameDraft = ""
                }, enabled = routeNameDraft.isNotBlank()) { Text("Begin linking") }
            },
            dismissButton = { TextButton(onClick = { showRouteDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun painterResourceCompat() = androidx.compose.ui.res.painterResource(R.drawable.map_ironlands)
