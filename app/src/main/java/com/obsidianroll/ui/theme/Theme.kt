package com.obsidianroll.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.obsidianroll.data.ThemeDef

fun ThemeDef.toColorScheme(): ColorScheme {
    fun c(v: Long) = Color(v)
    return darkColorScheme(
        primary = c(primary),
        onPrimary = Color.White,
        secondary = c(secondary),
        onSecondary = Color.White,
        tertiary = c(accent),
        background = c(background),
        onBackground = c(onSurface),
        surface = c(surface),
        onSurface = c(onSurface),
        surfaceVariant = c(surfaceVariant),
        onSurfaceVariant = c(onSurfaceDim),
        surfaceContainer = c(surface),
        surfaceContainerHigh = c(surfaceVariant),
        error = Color(0xFFE57373),
    )
}

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 1.sp),
)

@Composable
fun ObsidianTheme(
    theme: ThemeDef,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = theme.toColorScheme(),
        typography = AppTypography,
        content = content,
    )
}
