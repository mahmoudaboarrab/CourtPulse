package com.courtpulse.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.courtpulse.app.R
import com.courtpulse.app.ui.theme.CP_STATE_CHANGE_MS
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme

/** `transition-colors duration-state-change` = 100 ms ease-out. */
@Composable
fun stateColor(target: Color): Color =
    animateColorAsState(target, tween(CP_STATE_CHANGE_MS, easing = EaseOut), label = "state").value

fun Modifier.cpBorder(color: Color?, shape: Shape, width: Dp = 1.dp): Modifier =
    if (color == null) this else this.border(width, color, shape)

// ───────────────────────────── Buttons ─────────────────────────────

enum class BtnSize(val h: Dp, val v: Dp) { Sm(16.dp, 8.dp), Md(24.dp, 12.dp), Lg(24.dp, 16.dp) }

enum class BtnStyle { Primary, Secondary, Pill, Danger, OutlineDanger, Muted }

@Composable
fun CpButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BtnStyle = BtnStyle.Primary,
    size: BtnSize = BtnSize.Md,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    shape: Shape? = null,
    textStyle: TextStyle? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val (bg, pressedBg, fg, border) = when (style) {
        BtnStyle.Primary -> Quad(CpColors.Primary, CpColors.PrimaryContainer, CpColors.OnPrimary, null)
        BtnStyle.Secondary -> Quad(CpColors.SurfaceContainerHigh, CpColors.SurfaceContainerHighest, CpColors.OnSurface, CpColors.Outline)
        BtnStyle.Pill -> Quad(CpColors.SurfaceContainerHigh, CpColors.SurfaceContainerHighest, CpColors.OnSurface, CpColors.Outline)
        BtnStyle.Danger -> Quad(CpColors.Error, CpColors.Error.copy(alpha = 0.85f), CpColors.OnError, null)
        BtnStyle.OutlineDanger -> Quad(CpColors.Surface, CpColors.Error.copy(alpha = 0.1f), CpColors.Error, CpColors.Error)
        BtnStyle.Muted -> Quad(CpColors.SurfaceContainer, CpColors.SurfaceContainerHigh, CpColors.OnSurfaceVariant, null)
    }
    val resolvedShape = shape ?: when (style) {
        BtnStyle.Primary, BtnStyle.Pill -> CpShapes.full
        else -> CpShapes.md
    }
    val color = stateColor(if (pressed) pressedBg else bg)
    val ts = textStyle ?: if (size == BtnSize.Sm) CpTheme.type.labelMd else CpTheme.type.labelLg
    Row(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(resolvedShape)
            .background(color)
            .cpBorder(border, resolvedShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = fg),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = size.h, vertical = size.v),
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
        } else if (icon != null) {
            Icon(icon, null, tint = iconTint ?: fg, modifier = Modifier.size(20.dp))
        }
        Text(text, style = ts, color = fg, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

private data class Quad(val a: Color, val b: Color, val c: Color, val d: Color?)

@Composable
fun CpIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CpColors.OnSurface,
    container: Color = CpColors.SurfaceContainer,
    border: Color? = CpColors.OutlineVariant,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    dot: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg = stateColor(if (pressed) CpColors.SurfaceContainerHigh else container)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .cpBorder(border, CircleShape)
            .clickable(interaction, ripple(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
        if (dot) {
            Box(
                Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 8.dp).size(8.dp)
                    .clip(CircleShape).background(CpColors.Error),
            )
        }
    }
}

@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    CpIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.cd_back), onBack, modifier)
}

// ───────────────────────────── Layout pieces ─────────────────────────────

/** Top bar: back button, centered title, 40dp spacer, optional bottom border. */
@Composable
fun ScreenHeader(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    border: Boolean = true,
    titleStyle: TextStyle = CpTheme.type.titleLg,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().background(CpColors.Surface).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
        ) {
            if (onBack != null) BackButton(onBack) else Spacer(Modifier.width(40.dp))
            Text(
                title, style = titleStyle, color = CpColors.OnSurface, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { trailing?.invoke() }
        }
        if (border) HDivider()
    }
}

/** Large tab title header ("الرئيسية", "حجوزاتي"…). */
@Composable
fun TabHeader(title: String, modifier: Modifier = Modifier, overline: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding()
            .padding(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f, fill = false)) {
            if (overline != null) Text(overline, style = CpTheme.type.labelSm, color = CpColors.Primary)
            Text(title, style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), content = trailing)
    }
}

@Composable
fun HDivider(modifier: Modifier = Modifier, color: Color = CpColors.OutlineVariant) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/** Sticky bottom bar (bg surface-container-low, top border). */
@Composable
fun BottomBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(CpColors.SurfaceContainerLow).navigationBarsPadding()) {
        HDivider()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = CpSpacing.page, vertical = CpSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
            content = content,
        )
    }
}

@Composable
fun CpCard(
    modifier: Modifier = Modifier,
    border: Color? = CpColors.OutlineVariant,
    container: Color = CpColors.SurfaceContainer,
    shape: Shape = CpShapes.lg,
    padding: PaddingValues = PaddingValues(CpSpacing.lg),
    gap: Dp = CpSpacing.md,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(shape).background(container).cpBorder(border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = horizontalAlignment,
        content = content,
    )
}

/** Circle/rounded icon tile, e.g. `w-10 h-10 rounded-full bg-primary/15 text-primary`. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 40.dp, iconSize: Dp = 22.dp, shape: Shape = CircleShape, container: Color = tint.copy(alpha = 0.15f), border: Color? = null) {
    Box(modifier.size(size).clip(shape).background(container).cpBorder(border, shape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Small key/value block used in the summary grids. */
@Composable
fun InfoCell(label: String, value: String, modifier: Modifier = Modifier, valueStyle: TextStyle = CpTheme.type.bodyMd, valueColor: Color = CpColors.OnSurface, labelStyle: TextStyle = CpTheme.type.labelSm) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
        Text(label, style = labelStyle, color = CpColors.OnSurfaceVariant)
        Text(value, style = valueStyle, color = valueColor)
    }
}

@Composable
fun InfoGrid(cells: List<@Composable (Modifier) -> Unit>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
        cells.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                row.forEach { it(Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ───────────────────────────── Chips & badges ─────────────────────────────

@Composable
fun CpChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: ImageVector? = null) {
    val bg = stateColor(if (selected) CpColors.Primary else CpColors.SurfaceContainer)
    val fg = stateColor(if (selected) CpColors.OnPrimary else CpColors.OnSurfaceVariant)
    Row(
        modifier.clip(CpShapes.full).background(bg).cpBorder(if (selected) null else CpColors.OutlineVariant, CpShapes.full)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = CpSpacing.lg, vertical = CpSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Text(text, style = CpTheme.type.labelMd, color = fg, maxLines = 1)
        if (trailing != null) Icon(trailing, null, tint = fg, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun CpBadge(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = CpColors.SurfaceContainer,
    content: Color = CpColors.Primary,
    border: Color? = CpColors.OutlineVariant,
    style: TextStyle = CpTheme.type.labelMd,
    shape: Shape = CpShapes.full,
    icon: ImageVector? = null,
    ltr: Boolean = false,
) {
    Row(
        modifier.clip(shape).background(container).cpBorder(border, shape).padding(horizontal = CpSpacing.md, vertical = CpSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        if (icon != null) Icon(icon, null, tint = CpColors.Primary, modifier = Modifier.size(16.dp))
        if (ltr) LtrText(text, style, content) else Text(text, style = style, color = content, maxLines = 1)
    }
}

/** 6-digit code pill, always LTR, mono. */
@Composable
fun CodePill(code: String, modifier: Modifier = Modifier, hash: Boolean = false, color: Color = CpColors.Primary, shape: Shape = CpShapes.full, border: Color = CpColors.Primary.copy(alpha = 0.4f)) {
    CpBadge(
        (if (hash) "#" else "") + code, modifier, container = CpColors.SurfaceContainerHigh, content = color,
        border = border, style = CpTheme.type.monoSm, shape = shape, ltr = true,
    )
}

@Composable
fun LtrText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(text, style = style, color = color, modifier = modifier, maxLines = 1)
    }
}

@Composable
fun AmenityTag(icon: ImageVector, text: String, highlighted: Boolean = false) {
    Row(
        Modifier.clip(CpShapes.sm).background(CpColors.SurfaceContainerHigh)
            .border(1.dp, if (highlighted) CpColors.Primary.copy(alpha = 0.4f) else CpColors.OutlineVariant, CpShapes.sm)
            .padding(horizontal = CpSpacing.md, vertical = CpSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Icon(icon, null, tint = CpColors.Primary, modifier = Modifier.size(16.dp))
        Text(text, style = CpTheme.type.labelMd, color = if (highlighted) CpColors.Primary else CpColors.OnSurface)
    }
}

@Composable
fun RatingPill(label: String, modifier: Modifier = Modifier, border: Color? = null) {
    Row(
        modifier.clip(CpShapes.full).background(CpColors.SurfaceContainer).cpBorder(border, CpShapes.full)
            .padding(horizontal = CpSpacing.sm, vertical = CpSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Icon(Icons.Filled.Star, null, tint = CpColors.Primary, modifier = Modifier.size(14.dp))
        LtrText(label, CpTheme.type.labelMd.copy(fontFamily = CpTheme.type.monoSm.fontFamily), CpColors.OnSurface)
    }
}

// ───────────────────────────── Inputs ─────────────────────────────

@Composable
fun CpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    ltr: Boolean = false,
    mono: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    container: Color = CpColors.SurfaceContainerHigh,
    enabled: Boolean = true,
    verticalPadding: Dp = CpSpacing.md,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    /** Optional end slot inside the field (e.g. the show/hide icon of a secret field). */
    trailing: (@Composable () -> Unit)? = null,
    /** Optional helper/error line under the field. */
    supportingText: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = stateColor(
        when {
            isError -> CpColors.Error
            focused -> CpColors.Primary
            else -> CpColors.Outline
        },
    )
    val style = (if (mono) CpTheme.type.monoSm else CpTheme.type.bodyMd).copy(
        color = CpColors.OnSurface,
        textAlign = if (ltr) TextAlign.Left else TextAlign.Start,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
        if (label != null) Text(label, style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
        val field: @Composable () -> Unit = {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                textStyle = style,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
                cursorBrush = SolidColor(CpColors.Primary),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    Row(
                        Modifier.fillMaxWidth().clip(CpShapes.md).background(container)
                            .border(if (focused) 2.dp else 1.dp, borderColor, CpShapes.md)
                            .padding(start = CpSpacing.md, end = if (trailing != null) CpSpacing.xs else CpSpacing.md)
                            .padding(vertical = if (trailing != null) 0.dp else verticalPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f).padding(vertical = if (trailing != null) verticalPadding else 0.dp)) {
                            if (value.isEmpty() && placeholder != null) {
                                Text(placeholder, style = style.copy(color = CpColors.OnSurfaceVariant))
                            }
                            inner()
                        }
                        trailing?.invoke()
                    }
                },
            )
        }
        if (ltr) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { field() } else field()
        if (supportingText != null) {
            Text(
                supportingText, style = CpTheme.type.bodySm,
                color = if (isError) CpColors.Error else CpColors.OnSurfaceVariant,
            )
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    val border = stateColor(if (focused) CpColors.Primary else CpColors.OutlineVariant)
    val style = CpTheme.type.bodyMd.copy(color = CpColors.OnSurface)
    BasicTextField(
        value = value, onValueChange = onValueChange, singleLine = true, textStyle = style,
        keyboardOptions = keyboardOptions,
        cursorBrush = SolidColor(CpColors.Primary),
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().clip(CpShapes.full).background(CpColors.SurfaceContainer).border(1.dp, border, CpShapes.full)
                    .padding(horizontal = CpSpacing.lg, vertical = CpSpacing.sm + 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
            ) {
                Icon(Icons.Outlined.Search, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(22.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = style.copy(color = CpColors.OnSurfaceVariant), maxLines = 1)
                    inner()
                }
            }
        },
    )
}

/** 6 OTP boxes (always LTR). Filled boxes get the primary border, as in the HTML. */
@Composable
fun OtpInput(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, isError: Boolean = false) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicTextField(
            value = value,
            onValueChange = { v -> onValueChange(v.filter(Char::isDigit).take(6)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent),
            modifier = modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    Box(Modifier.size(1.dp).alpha(0f)) { inner() }
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                        repeat(6) { i ->
                            val ch = value.getOrNull(i)
                            val active = i == value.length
                            val border = when {
                                isError -> CpColors.Error
                                ch != null || active -> CpColors.Primary
                                else -> CpColors.Outline
                            }
                            Box(
                                Modifier.weight(1f).height(48.dp).clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
                                    .border(1.dp, stateColor(border), CpShapes.md),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    ch?.toString() ?: "•", style = CpTheme.type.monoLg,
                                    color = if (ch != null) CpColors.OnSurface else CpColors.OnSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun StarRating(stars: Int, onChange: ((Int) -> Unit)?, modifier: Modifier = Modifier, size: Dp = 40.dp, gap: Dp = CpSpacing.md) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            (1..5).forEach { i ->
                val on = i <= stars
                Icon(
                    if (on) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    stringResource(R.string.cd_star, i),
                    tint = stateColor(if (on) CpColors.Primary else CpColors.OnSurfaceVariant),
                    modifier = Modifier.size(size).then(
                        if (onChange != null) Modifier.clip(CircleShape).clickable(role = Role.Button) { onChange(i) } else Modifier,
                    ),
                )
            }
        }
    }
}

@Composable
fun CpSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = CpColors.OnPrimary, checkedTrackColor = CpColors.Primary,
            uncheckedThumbColor = CpColors.OnSurfaceVariant, uncheckedTrackColor = CpColors.SurfaceContainerHigh,
            uncheckedBorderColor = CpColors.Outline,
        ),
    )
}

@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(CpShapes.full).background(CpColors.SurfaceContainer)
            .border(1.dp, CpColors.OutlineVariant, CpShapes.full).padding(CpSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).clip(CpShapes.full).background(stateColor(if (on) CpColors.Primary else Color.Transparent))
                    .clickable(role = Role.Tab) { onSelect(i) }.padding(vertical = CpSpacing.sm, horizontal = CpSpacing.md),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = CpTheme.type.labelMd, color = stateColor(if (on) CpColors.OnPrimary else CpColors.OnSurfaceVariant))
            }
        }
    }
}

// ───────────────────────────── Images ─────────────────────────────

/** Court photo: bundled drawable name (court_1_2) or a content:// URI from the photo picker. */
@Composable
fun CourtImage(ref: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    when {
        ref.isNullOrBlank() -> Box(modifier.background(CpColors.SurfaceContainerLowest))
        ref.contains("://") -> AsyncImage(
            model = ref, contentDescription = contentDescription, contentScale = ContentScale.Crop,
            modifier = modifier.background(CpColors.SurfaceContainerLowest),
        )
        else -> {
            @Suppress("DiscouragedApi")
            val id = remember(ref) { context.resources.getIdentifier(ref, "drawable", context.packageName) }
            if (id != 0) {
                Image(painterResource(id), contentDescription, contentScale = ContentScale.Crop, modifier = modifier)
            } else {
                Box(modifier.background(CpColors.SurfaceContainerLowest))
            }
        }
    }
}

// ───────────────────────────── States ─────────────────────────────

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(CpSpacing.xl), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = CpColors.Primary, strokeWidth = 3.dp)
    }
}

/** Pulsing placeholder block (skeleton). */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = CpShapes.lg) {
    val t = rememberInfiniteTransition(label = "sk")
    val a by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Box(modifier.alpha(a).clip(shape).background(CpColors.SurfaceContainer))
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String? = null, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(vertical = CpSpacing.xl * 2, horizontal = CpSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CpSpacing.md),
    ) {
        IconTile(icon, CpColors.Primary, size = 56.dp, iconSize = 28.dp)
        Text(title, style = CpTheme.type.titleLg, color = CpColors.OnSurface, textAlign = TextAlign.Center)
        if (body != null) Text(body, style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

@Composable
fun ErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        Icons.Outlined.CloudOff, stringResource(R.string.state_error_title), stringResource(R.string.state_error_body), modifier,
    ) {
        CpButton(stringResource(R.string.action_retry), onRetry, size = BtnSize.Sm)
    }
}

@Composable
fun FullScreenBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(CpColors.Surface), content = content)
}

val BorderPrimary40 get() = BorderStroke(1.dp, CpColors.Primary.copy(alpha = 0.4f))
