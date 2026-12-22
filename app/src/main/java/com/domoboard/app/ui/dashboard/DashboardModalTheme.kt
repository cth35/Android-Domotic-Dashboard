package com.domoboard.app.ui.dashboard

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.domoboard.app.ui.theme.AccentBlue
import com.domoboard.app.ui.theme.SurfaceDark
import com.domoboard.app.ui.theme.SurfaceVariantDark
import com.domoboard.app.ui.theme.TextPrimary

@Composable
internal fun DashboardModalTheme(content: @Composable () -> Unit) {
    val theme = LocalDashboardTheme.current
    val surface = theme.cards.asThemeColor(theme.background.asThemeColor(SurfaceDark))
    val isLight = surface.luminance() > 0.4f
    val base = if (isLight) lightColorScheme() else MaterialTheme.colorScheme
    val foreground = theme.headings.color.asThemeColor(if (isLight) Color(0xFF182335) else TextPrimary)
    val secondary = theme.secondary.color.asThemeColor(
        if (isLight) Color(0xFF4B5D72) else Color(0xFFA8ABB3)
    )
    val variant = if (theme.cards.isBlank() && theme.background.isBlank()) SurfaceVariantDark
        else lerp(surface, foreground, 0.09f)
    val accent = theme.widgetAccent.asThemeColor(
        theme.chartColor.asThemeColor(if (isLight) Color(0xFF175A93) else AccentBlue)
    )
    val onAccent = if (accent.luminance() > 0.35f) Color.Black else Color.White
    val typography = MaterialTheme.typography
    val headingFont = theme.headings.font.family()
    val bodyFont = theme.secondary.font.family()
    val valueFont = theme.primary.font.family()

    MaterialTheme(
        colorScheme = base.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = lerp(surface, accent, 0.18f),
            onPrimaryContainer = foreground,
            secondary = accent,
            secondaryContainer = lerp(surface, accent, 0.18f),
            onSecondaryContainer = foreground,
            surface = surface,
            onSurface = foreground,
            surfaceVariant = variant,
            onSurfaceVariant = secondary,
            outline = secondary.copy(alpha = 0.7f),
            outlineVariant = secondary.copy(alpha = 0.35f),
            surfaceTint = Color.Transparent
        ),
        typography = typography.copy(
            headlineSmall = typography.headlineSmall.copy(fontFamily = headingFont),
            titleLarge = typography.titleLarge.copy(fontFamily = headingFont),
            titleMedium = typography.titleMedium.copy(fontFamily = headingFont),
            titleSmall = typography.titleSmall.copy(fontFamily = headingFont),
            bodyLarge = typography.bodyLarge.copy(fontFamily = bodyFont),
            bodyMedium = typography.bodyMedium.copy(fontFamily = bodyFont),
            bodySmall = typography.bodySmall.copy(fontFamily = bodyFont),
            labelLarge = typography.labelLarge.copy(fontFamily = bodyFont),
            labelMedium = typography.labelMedium.copy(fontFamily = bodyFont),
            labelSmall = typography.labelSmall.copy(fontFamily = bodyFont),
            displaySmall = typography.displaySmall.copy(fontFamily = valueFont)
        ),
        content = content
    )
}

internal val ModalSurface: Color @Composable get() = MaterialTheme.colorScheme.surface
internal val ModalSurfaceVariant: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
internal val ModalText: Color @Composable get() = MaterialTheme.colorScheme.onSurface
internal val ModalSecondaryText: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val ModalAccent: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val ModalOnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
internal val ModalHeadingFont @Composable get() = MaterialTheme.typography.titleLarge.fontFamily
internal val ModalBodyFont @Composable get() = MaterialTheme.typography.bodyMedium.fontFamily
internal val ModalValueFont @Composable get() = MaterialTheme.typography.displaySmall.fontFamily
