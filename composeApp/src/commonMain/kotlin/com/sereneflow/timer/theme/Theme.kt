package com.sereneflow.timer.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.sereneflow.timer.model.AppThemeMode
import com.sereneflow.timer.ui.platform.SystemBarAppearance

val LocalSereneColors = staticCompositionLocalOf { ZenSagePalette }

@Composable
fun SereneFlowTheme(
    themeMode: AppThemeMode = AppThemeMode.ZEN_SAGE,
    isDark: Boolean = isSystemInDarkTheme() || themeMode == AppThemeMode.MIDNIGHT_STARLIGHT,
    content: @Composable () -> Unit
) {
    val palette = getSerenePalette(themeMode, isDark)

    SystemBarAppearance(darkBackground = palette.isDark)

    CompositionLocalProvider(LocalSereneColors provides palette) {
        MaterialTheme(
            colorScheme = remember(palette) { palette.materialColorScheme() },
            content = content
        )
    }
}

/**
 * Material's colour scheme for this palette, with every role set: a role left out keeps Material's
 * baseline lavender or grey, which Material's own components show (dialogs and the time picker on
 * the surface containers, menus, switch tracks, chip borders, the time picker's AM/PM selector on
 * the tertiary container). The roles the palette doesn't name are derived from those it does. Only
 * the error roles keep Material's values, its standard reds.
 */
internal fun SerenePalette.materialColorScheme(): ColorScheme {
    // Surface containers, lowest to highest. Light palettes step from white through the background
    // to surfaceVariant; dark ones up from the background through the card colours, so a menu or
    // dialog stands out from the cards beneath it as Material's do.
    val containers = if (isDark) {
        listOf(background, surface, surfaceVariant, lerp(surfaceVariant, cardBorder, 0.5f), cardBorder)
    } else {
        listOf(surface, background, lerp(background, surfaceVariant, 0.4f), lerp(background, surfaceVariant, 0.7f), surfaceVariant)
    }
    val secondaryContainer = lerp(surface, secondary, if (isDark) 0.25f else 0.2f)
    // At least 3:1 against the containers it borders (switch tracks, the AM/PM selector).
    val outline = lerp(onSurfaceVariant, surface, 0.3f)
    // Shown on inverseSurface (onSurface), so the other brightness's primary.
    val inversePrimary = if (isDark) lerp(primary, Color.Black, 0.35f) else lerp(primary, Color.White, 0.45f)
    // Fixed roles are the same light tones in light and dark schemes.
    val primaryFixed = lerp(primary, Color.White, 0.75f)
    val primaryFixedDim = lerp(primary, Color.White, 0.55f)
    val onPrimaryFixed = lerp(primary, Color.Black, 0.75f)
    val onPrimaryFixedVariant = lerp(primary, Color.Black, 0.35f)
    val secondaryFixed = lerp(secondary, Color.White, 0.75f)
    val secondaryFixedDim = lerp(secondary, Color.White, 0.55f)
    val onSecondaryFixed = lerp(secondary, Color.Black, 0.75f)
    val onSecondaryFixedVariant = lerp(secondary, Color.Black, 0.35f)

    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onPrimaryContainer,
        // The palettes have one accent family; tertiary (the time picker's AM/PM) is its secondary.
        tertiary = secondary,
        onTertiary = onSecondary,
        tertiaryContainer = secondaryContainer,
        onTertiaryContainer = onPrimaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = onSurface,
        inverseOnSurface = surface,
        outline = outline,
        outlineVariant = cardBorder,
        surfaceBright = if (isDark) lerp(cardBorder, onSurface, 0.08f) else surface,
        surfaceDim = if (isDark) background else lerp(surfaceVariant, onSurface, 0.06f),
        surfaceContainerLowest = containers[0],
        surfaceContainerLow = containers[1],
        surfaceContainer = containers[2],
        surfaceContainerHigh = containers[3],
        surfaceContainerHighest = containers[4],
        primaryFixed = primaryFixed,
        primaryFixedDim = primaryFixedDim,
        onPrimaryFixed = onPrimaryFixed,
        onPrimaryFixedVariant = onPrimaryFixedVariant,
        secondaryFixed = secondaryFixed,
        secondaryFixedDim = secondaryFixedDim,
        onSecondaryFixed = onSecondaryFixed,
        onSecondaryFixedVariant = onSecondaryFixedVariant,
        tertiaryFixed = secondaryFixed,
        tertiaryFixedDim = secondaryFixedDim,
        onTertiaryFixed = onSecondaryFixed,
        onTertiaryFixedVariant = onSecondaryFixedVariant
    )
}
