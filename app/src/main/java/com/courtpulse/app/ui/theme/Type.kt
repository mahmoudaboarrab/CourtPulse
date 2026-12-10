package com.courtpulse.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.courtpulse.app.R

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) = Font(
    resId = res,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Cairo (variable font, bundled) — Arabic + UI text. */
val CairoFamily = FontFamily(
    variable(R.font.cairo, 400),
    variable(R.font.cairo, 600),
    variable(R.font.cairo, 700),
    variable(R.font.cairo, 800),
)

/** Instrument Sans (variable font, bundled) — UI text when the language is English. */
val InstrumentSansFamily = FontFamily(
    variable(R.font.instrument_sans, 400),
    variable(R.font.instrument_sans, 600),
    variable(R.font.instrument_sans, 700),
    variable(R.font.instrument_sans, 800),
)

/**
 * Mono family for 6-digit codes, times and numbers (`font-mono` in the HTML = Source Code Pro).
 * The Source Code Pro TTF could not be downloaded in this environment, so the platform monospace
 * font is used. To switch: drop `source_code_pro.ttf` into res/font and replace this value with
 * `FontFamily(variable(R.font.source_code_pro, 600), variable(R.font.source_code_pro, 700))`.
 */
val MonoFamily: FontFamily = FontFamily.Monospace

/** Type scale tokens from the Tailwind config. */
@Immutable
data class CpTypography(
    val displayLg: TextStyle,
    val displayLgMobile: TextStyle,
    val headlineLg: TextStyle,
    val headlineLgMobile: TextStyle,
    val headlineMd: TextStyle,
    val titleLg: TextStyle,
    val titleMd: TextStyle,
    val bodyMd: TextStyle,
    val bodySm: TextStyle,
    val labelLg: TextStyle,
    val labelMd: TextStyle,
    val labelSm: TextStyle,
    val monoLg: TextStyle,
    val monoSm: TextStyle,
    /** `font-mono text-display-lg tracking-widest` — the huge booking code. */
    val monoDisplay: TextStyle,
    /** `font-mono text-title-lg` — numbers in the day strip. */
    val monoTitle: TextStyle,
    /** `font-mono text-display-lg-mobile` — dashboard stat numbers. */
    val monoStat: TextStyle,
)

fun cpTypography(ui: FontFamily): CpTypography {
    fun s(size: Int, line: Int, w: Int, family: FontFamily = ui) =
        TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(w))
    return CpTypography(
        displayLg = s(40, 48, 800),
        displayLgMobile = s(30, 38, 800),
        headlineLg = s(32, 40, 700),
        headlineLgMobile = s(24, 32, 700),
        headlineMd = s(20, 28, 700),
        titleLg = s(18, 26, 700),
        titleMd = s(16, 24, 600),
        bodyMd = s(14, 22, 400),
        bodySm = s(12, 18, 400),
        labelLg = s(14, 20, 700),
        labelMd = s(12, 18, 600),
        labelSm = s(12, 16, 600),
        monoLg = s(22, 28, 700, MonoFamily),
        monoSm = s(13, 18, 600, MonoFamily),
        monoDisplay = s(40, 48, 700, MonoFamily).copy(letterSpacing = 6.sp),
        monoTitle = s(18, 26, 700, MonoFamily),
        monoStat = s(30, 38, 700, MonoFamily),
    )
}
