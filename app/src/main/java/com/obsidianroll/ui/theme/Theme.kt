package com.obsidianroll.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.obsidianroll.R
import com.obsidianroll.data.ThemeDef

/** Fira Sans for all UI and reading text — OFL licensed (docs/THEMING.md). */
val FiraSans = FontFamily(
    Font(R.font.firasans_regular, FontWeight.Normal),
    Font(R.font.firasans_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.firasans_medium, FontWeight.Medium),
    Font(R.font.firasans_semibold, FontWeight.SemiBold),
    Font(R.font.firasans_bold, FontWeight.Bold),
)

/** Ironsworn-style serif reserved for the big display headings. */
val IronDisplay = FontFamily.Serif

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = IronDisplay, fontWeight = FontWeight.Bold, fontSize = 38.sp),
    displayMedium = TextStyle(fontFamily = IronDisplay, fontWeight = FontWeight.Bold, fontSize = 30.sp),
    headlineLarge = TextStyle(fontFamily = IronDisplay, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = IronDisplay, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineSmall = TextStyle(fontFamily = IronDisplay, fontWeight = FontWeight.SemiBold, fontSize = 23.sp),
    titleLarge = TextStyle(fontFamily = IronDisplay, fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
    titleMedium = TextStyle(fontFamily = FiraSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleSmall = TextStyle(fontFamily = FiraSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = FiraSans, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FiraSans, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FiraSans, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = FiraSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 1.2.sp),
    labelMedium = TextStyle(fontFamily = FiraSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.8.sp),
)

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
