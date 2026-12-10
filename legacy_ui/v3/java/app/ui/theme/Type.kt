package com.courtpulse.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.courtpulse.app.R

/** خط Cairo (res/font/cairo.ttf — Variable font من google/fonts) لكل النصوص العربي والإنجليزي. */
val Cairo = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Bold)
)

private val base = Typography()

val Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Cairo),
    displayMedium = base.displayMedium.copy(fontFamily = Cairo),
    displaySmall = base.displaySmall.copy(fontFamily = Cairo),
    headlineLarge = base.headlineLarge.copy(fontFamily = Cairo),
    headlineMedium = base.headlineMedium.copy(fontFamily = Cairo),
    headlineSmall = base.headlineSmall.copy(fontFamily = Cairo),
    titleLarge = base.titleLarge.copy(fontFamily = Cairo),
    titleMedium = base.titleMedium.copy(fontFamily = Cairo),
    titleSmall = base.titleSmall.copy(fontFamily = Cairo),
    bodyLarge = base.bodyLarge.copy(fontFamily = Cairo),
    bodyMedium = base.bodyMedium.copy(fontFamily = Cairo),
    bodySmall = base.bodySmall.copy(fontFamily = Cairo),
    labelLarge = base.labelLarge.copy(fontFamily = Cairo),
    labelMedium = base.labelMedium.copy(fontFamily = Cairo),
    labelSmall = base.labelSmall.copy(fontFamily = Cairo)
)
