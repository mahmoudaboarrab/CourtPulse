package com.courtpulse.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.courtpulse.app.core.AppLanguage

val LocalCpTypography = staticCompositionLocalOf { cpTypography(CairoFamily) }

object CpTheme {
    val type: CpTypography
        @Composable @ReadOnlyComposable get() = LocalCpTypography.current
}

private val CpColorScheme = darkColorScheme(
    primary = CpColors.Primary,
    onPrimary = CpColors.OnPrimary,
    primaryContainer = CpColors.PrimaryContainer,
    onPrimaryContainer = CpColors.OnPrimary,
    secondary = CpColors.Secondary,
    onSecondary = CpColors.OnSurface,
    background = CpColors.Background,
    onBackground = CpColors.OnSurface,
    surface = CpColors.Surface,
    onSurface = CpColors.OnSurface,
    surfaceVariant = CpColors.SurfaceContainerHigh,
    onSurfaceVariant = CpColors.OnSurfaceVariant,
    surfaceContainerLowest = CpColors.SurfaceContainerLowest,
    surfaceContainerLow = CpColors.SurfaceContainerLow,
    surfaceContainer = CpColors.SurfaceContainer,
    surfaceContainerHigh = CpColors.SurfaceContainerHigh,
    surfaceContainerHighest = CpColors.SurfaceContainerHighest,
    outline = CpColors.Outline,
    outlineVariant = CpColors.OutlineVariant,
    error = CpColors.Error,
    onError = CpColors.OnError,
    scrim = CpColors.Scrim,
    inverseSurface = CpColors.SurfaceContainerHighest,
    inverseOnSurface = CpColors.OnSurface,
    inversePrimary = CpColors.PrimaryContainer,
)

/** Dark-only theme. Cairo for Arabic, Instrument Sans for English, mono for codes. */
@Composable
fun CourtPulseTheme(language: AppLanguage, content: @Composable () -> Unit) {
    val type = remember(language) {
        cpTypography(if (language == AppLanguage.EN) InstrumentSansFamily else CairoFamily)
    }
    val m3Type = remember(type) {
        Typography(
            displayLarge = type.displayLg,
            headlineLarge = type.headlineLg,
            headlineMedium = type.headlineMd,
            titleLarge = type.titleLg,
            titleMedium = type.titleMd,
            bodyLarge = type.bodyMd,
            bodyMedium = type.bodyMd,
            bodySmall = type.bodySm,
            labelLarge = type.labelLg,
            labelMedium = type.labelMd,
            labelSmall = type.labelSm,
        )
    }
    CompositionLocalProvider(LocalCpTypography provides type) {
        MaterialTheme(colorScheme = CpColorScheme, typography = m3Type, content = content)
    }
}
