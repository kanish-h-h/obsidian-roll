package com.obsidianroll.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidianroll.core.dice.DieType
import com.obsidianroll.core.dice.GroupRoll
import com.obsidianroll.core.dice.RollResult
import com.obsidianroll.core.ironsworn.ChallengeRoll
import com.obsidianroll.core.ironsworn.Verdict
import com.obsidianroll.data.BackgroundStyle
import com.obsidianroll.data.ProgressTrack
import com.obsidianroll.data.ThemeDef

/**
 * Full-screen backdrop. Priority: user photo -> chosen scene -> the theme's bundled
 * region wallpaper -> procedural gradient. A theme-tinted scrim plus a bottom
 * gradient keep every text readable on any of them.
 */
@Composable
fun ThemeBackground(
    theme: ThemeDef,
    customImagePath: String?,
    backgroundScene: String,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val photo = remember(customImagePath) {
        customImagePath?.let { path ->
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                val sample = maxOf(1, bounds.outWidth / 1080)
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()?.asImageBitmap()
        }
    }

    val wallpaperName = when {
        backgroundScene == com.obsidianroll.data.Settings.PROCEDURAL_BACKGROUND -> null
        backgroundScene != com.obsidianroll.data.Settings.AUTO_BACKGROUND -> backgroundScene
        else -> theme.wallpaper
    }
    val wallpaper = remember(wallpaperName) {
        wallpaperName?.let { name ->
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (id != 0) id else null
        }
    }

    val bg = Color(theme.background)
    Box(modifier) {
        if (photo != null) {
            Image(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else if (wallpaper != null) {
            Image(
                painterResource(wallpaper),
                null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val (top, mid) = when (theme.backgroundStyle) {
                    BackgroundStyle.STONE -> bg.shift(0.05f) to bg
                    BackgroundStyle.FOREST -> Color(0xFF16241B) to bg
                    BackgroundStyle.SWAMP -> Color(0xFF12251F) to Color(0xFF0E1A16)
                    BackgroundStyle.ICE -> Color(0xFF182636) to bg
                    BackgroundStyle.EMBER -> Color(0xFF2A150F) to bg
                }
                drawRect(Brush.verticalGradient(listOf(top, mid, bg)))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(theme.primary).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.9f,
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                )
            }
        }
        val scrimAlpha = when {
            photo != null -> theme.scrimAlpha
            wallpaper != null -> 0.58f
            else -> 0.35f
        }
        Box(Modifier.fillMaxSize().background(bg.copy(alpha = scrimAlpha)))
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.72f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.5f),
                    )
                )
        )
    }
}

private fun Color.shift(f: Float): Color =
    Color((red + f).coerceIn(0f, 1f), (green + f).coerceIn(0f, 1f), (blue + f).coerceIn(0f, 1f), alpha)

/** A single rolled die, rendered as a rune-carved token. */
@Composable
fun DieFace(die: DieType, value: Int?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(die.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text(
                value?.toString() ?: "–",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

/** Result of a fresh roll: centered, refined; each die type keeps its own sum. */
@Composable
fun RollResultCard(result: RollResult, modifier: Modifier = Modifier) {
    val multi = result.groups.size > 1
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (multi) {
                Text(
                    result.formulaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            result.groups.forEach { group -> GroupRow(group, showLabel = multi) }
        }
    }
}

@Composable
private fun GroupRow(group: GroupRoll, showLabel: Boolean) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showLabel) {
            Text(group.group.label(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.rolls.take(12).forEach { rolled -> DieFace(rolled.die, rolled.value) }
            if (group.rolls.size > 12) {
                Text("…", modifier = Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "sum",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp),
            )
            Text(
                "${group.typeTotal}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Strong/Weak/Miss verdict for an action or progress roll. */
@Composable
fun VerdictCard(
    roll: ChallengeRoll,
    onBurn: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    momentumValue: Int = 0,
) {
    val verdictColor = when (roll.verdict) {
        Verdict.STRONG_HIT -> MaterialTheme.colorScheme.tertiary
        Verdict.WEAK_HIT -> MaterialTheme.colorScheme.secondary
        Verdict.MISS -> MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(2.dp, verdictColor.copy(alpha = 0.6f)),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(roll.verdict.label, style = MaterialTheme.typography.headlineSmall, color = verdictColor)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                roll.actionDie?.let {
                    DieFace(DieType.D6, it)
                    Text("+", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DieFace(DieType.D10, roll.die1)
                DieFace(DieType.D10, roll.die2)
                if (roll.isMatch) {
                    Surface(shape = RoundedCornerShape(8.dp), color = verdictColor.copy(alpha = 0.2f)) {
                        Text("MATCH", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = verdictColor)
                    }
                }
            }
            Text(
                "Action score: ${roll.actionScore}" + if (roll.burned) " (burned momentum)" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(roll.verdictDetail(), style = MaterialTheme.typography.bodyLarge)
            if (onBurn != null && !roll.burned) {
                androidx.compose.material3.Button(onClick = onBurn, enabled = momentumValue > 0) {
                    Text(
                        if (momentumValue > 0) "Burn Momentum — score becomes $momentumValue"
                        else "No momentum to burn"
                    )
                }
            }
            if (roll.burned) {
                Text(
                    "Momentum burned — the action score was replaced with ${roll.actionScore} (the action die is discarded).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** IronSworn progress track: 10 boxes of 4 ticks. */
@Composable
fun ProgressBoxes(track: ProgressTrack, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        track.boxes.forEach { ticksInBox ->
            Box(
                Modifier
                    .size(width = 24.dp, height = 30.dp)
                    .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = ticksInBox * 0.22f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(ticksInBox.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary,
        letterSpacing = 2.5.sp,
        modifier = modifier.padding(top = 26.dp, bottom = 10.dp),
    )
}

/**
 * A read-only dropdown for picking one value out of many (themes, odds, stats,
 * tracks, filters — anything with more than two options).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownField(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.material3.ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = selected?.let(optionLabel) ?: "—",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(optionLabel(option), color = MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}


/**
 * Story/lore text with Obsidian-style [[wiki links]]. Links render in the accent
 * color and tap through to [onLink].
 */
@Composable
fun LinkedText(
    text: String,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val linkColor = MaterialTheme.colorScheme.tertiary
    val annotated = remember(text, linkColor) {
        androidx.compose.ui.text.buildAnnotatedString {
            var last = 0
            for (match in Regex("\\[\\[([^\\]]+)\\]\\]").findAll(text)) {
                append(text.substring(last, match.range.first))
                pushStringAnnotation(tag = "lore", annotation = match.groupValues[1])
                withStyle(
                    androidx.compose.ui.text.SpanStyle(
                        color = linkColor,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        fontWeight = FontWeight.SemiBold,
                    )
                ) { append(match.groupValues[1]) }
                pop()
                last = match.range.last + 1
            }
            append(text.substring(last))
        }
    }
    androidx.compose.foundation.text.ClickableText(
        text = annotated,
        style = style.copy(color = color),
        onClick = { offset ->
            annotated.getStringAnnotations("lore", offset, offset).firstOrNull()?.let { onLink(it.item) }
        },
        modifier = modifier,
    )
}
