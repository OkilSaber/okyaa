package com.okyaa.client.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/** Console palette (design 5). The app is always dark, whatever the system setting. */
object Term {
    val Bg = Color(0xFF161616)
    val Panel = Color(0xFF242423)
    val Line = Color(0xFF333331)
    val Fg = Color(0xFFEDEDEA)
    val Muted = Color(0xFF8A8983)
    val Green = Color(0xFF97C459)
    val Amber = Color(0xFFEF9F27)
    val Red = Color(0xFFE24B4A)
    val Blue = Color(0xFF85B7EB)
}

private val ConsoleColors = darkColorScheme(
    primary = Term.Green,
    onPrimary = Term.Bg,
    background = Term.Bg,
    onBackground = Term.Fg,
    surface = Term.Bg,
    onSurface = Term.Fg,
    surfaceVariant = Term.Panel,
    onSurfaceVariant = Term.Muted,
    surfaceContainer = Term.Panel,
    outline = Term.Muted,
    outlineVariant = Term.Line,
    tertiary = Term.Green,
)

private fun TextStyle.mono() = copy(fontFamily = FontFamily.Monospace)

private val ConsoleType = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.mono(), displayMedium = t.displayMedium.mono(), displaySmall = t.displaySmall.mono(),
        headlineLarge = t.headlineLarge.mono(), headlineMedium = t.headlineMedium.mono(), headlineSmall = t.headlineSmall.mono(),
        titleLarge = t.titleLarge.mono(), titleMedium = t.titleMedium.mono(), titleSmall = t.titleSmall.mono(),
        bodyLarge = t.bodyLarge.mono(), bodyMedium = t.bodyMedium.mono(), bodySmall = t.bodySmall.mono(),
        labelLarge = t.labelLarge.mono(), labelMedium = t.labelMedium.mono(), labelSmall = t.labelSmall.mono(),
    )
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ConsoleColors, typography = ConsoleType, content = content)
}

/**
 * A sub-category filter, as nyaa.si lists it ("Anime - Raw"). The API only accepts
 * a sub-category together with its category, so both keys travel together.
 */
data class SubCategory(val category: String, val key: String, val label: String)

val SubCategories = listOf(
    SubCategory("anime", "amv", "Anime - Anime Music Video"),
    SubCategory("anime", "eng", "Anime - English-translated"),
    SubCategory("anime", "non-eng", "Anime - Non-English-translated"),
    SubCategory("anime", "raw", "Anime - Raw"),
    SubCategory("audio", "lossless", "Audio - Lossless"),
    SubCategory("audio", "lossy", "Audio - Lossy"),
    SubCategory("manga", "eng", "Literature - English-translated"),
    SubCategory("manga", "non-eng", "Literature - Non-English-translated"),
    SubCategory("manga", "raw", "Literature - Raw"),
    SubCategory("live_action", "eng", "Live Action - English-translated"),
    SubCategory("live_action", "promo", "Live Action - Idol/Promotional Video"),
    SubCategory("live_action", "non-eng", "Live Action - Non-English-translated"),
    SubCategory("live_action", "raw", "Live Action - Raw"),
    SubCategory("pictures", "graphics", "Pictures - Graphics"),
    SubCategory("pictures", "photos", "Pictures - Photos"),
    SubCategory("software", "applications", "Software - Applications"),
    SubCategory("software", "games", "Software - Games"),
)
