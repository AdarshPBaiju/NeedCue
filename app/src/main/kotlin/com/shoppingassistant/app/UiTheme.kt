package com.shoppingassistant.app

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex

internal data class UiPalette(
    val ink: Color,
    val muted: Color,
    val canvas: Color,
    val card: Color,
    val raised: Color,
    val outline: Color,
    val isDark: Boolean,
)

internal val DarkNeutralPalette = UiPalette(
    ink = Color(0xFFF3F3F5),
    muted = Color(0xFF9898A1),
    canvas = Color(0xFF0C0C0E),
    card = Color(0xFF161619),
    raised = Color(0xFF212125),
    outline = Color(0xFF2B2B31),
    isDark = true,
)

internal val LightNeutralPalette = UiPalette(
    ink = Color(0xFF141417),
    muted = Color(0xFF64646E),
    canvas = Color(0xFFF6F6F8),
    card = Color(0xFFFFFFFF),
    raised = Color(0xFFECECF0),
    outline = Color(0xFFE0E0E6),
    isDark = false,
)

internal val LocalUiPalette = compositionLocalOf { DarkNeutralPalette }
internal val Ink: Color @Composable get() = LocalUiPalette.current.ink
internal val Muted: Color @Composable get() = LocalUiPalette.current.muted
internal val Canvas: Color @Composable get() = LocalUiPalette.current.canvas
internal val Card: Color @Composable get() = LocalUiPalette.current.card
internal val CardRaised: Color @Composable get() = LocalUiPalette.current.raised
internal val Outline: Color @Composable get() = LocalUiPalette.current.outline

internal val Coral = Color(0xFFFFB09D)
internal val Accents = listOf(
    Coral,
    Color(0xFFFFC857),
    Color(0xFF8BD874),
    Color(0xFF5DC7B8),
    Color(0xFF6BB2FF),
    Color(0xFFB392FF),
    Color(0xFFEC7AB4),
)

internal val OutfitFamily: FontFamily
    get() = FontFamily(Font(R.font.outfit_variable))

internal fun onAccent(accent: Color): Color =
    if (accent.luminance() > 0.44f) Color(0xFF161618) else Color(0xFFFAFAFC)

internal data class Appearance(
    val accent: Int = 0xFFFFB09D.toInt(),
    val theme: String = "Dark",
    val glass: String = "Liquid Glass",
    val lightGlass: Boolean = false,
    val frostedEdge: Boolean = true,
    val solidBars: Boolean = false,
    val reduceBlur: Boolean = false,
    val sheet: String = "Blur",
    val modalPosition: String = "Bottom",
    val font: String = "Outfit",
    val weight: String = "Medium",
    val dock: String = "Capsule",
    val lens: String = "Stretch",
    val reduceMotion: Boolean = false,
)

internal class AppearanceStore(context: Context) {
    private val preferences = context.getSharedPreferences("shopping_ui", Context.MODE_PRIVATE)

    fun read() = Appearance(
        accent = preferences.getInt("accent", 0xFFFFB09D.toInt()),
        theme = preferences.getString("theme", "Dark") ?: "Dark",
        glass = preferences.getString("glass", "Liquid Glass") ?: "Liquid Glass",
        lightGlass = preferences.getBoolean("lightGlass", false),
        frostedEdge = preferences.getBoolean("frostedEdge", true),
        solidBars = preferences.getBoolean("solidBars", false),
        reduceBlur = preferences.getBoolean("reduceBlur", false),
        sheet = preferences.getString("sheet", "Blur") ?: "Blur",
        modalPosition = preferences.getString("modalPosition", "Bottom") ?: "Bottom",
        font = preferences.getString("font", "Outfit") ?: "Outfit",
        weight = preferences.getString("weight", "Medium") ?: "Medium",
        dock = preferences.getString("dock", "Capsule") ?: "Capsule",
        lens = preferences.getString("lens", "Stretch") ?: "Stretch",
        reduceMotion = preferences.getBoolean("reduceMotion", false),
    )

    fun write(value: Appearance) = preferences.edit()
        .putInt("accent", value.accent)
        .putString("theme", value.theme)
        .putString("glass", value.glass)
        .putBoolean("lightGlass", value.lightGlass)
        .putBoolean("frostedEdge", value.frostedEdge)
        .putBoolean("solidBars", value.solidBars)
        .putBoolean("reduceBlur", value.reduceBlur)
        .putString("sheet", value.sheet)
        .putString("modalPosition", value.modalPosition)
        .putString("font", value.font)
        .putString("weight", value.weight)
        .putString("dock", value.dock)
        .putString("lens", value.lens)
        .putBoolean("reduceMotion", value.reduceMotion)
        .apply()
}

@Composable
internal fun animatedPalette(target: UiPalette, reduceMotion: Boolean): UiPalette {
    val steady = remember { arrayOfNulls<UiPalette>(1) }
    val result = if (reduceMotion) {
        target
    } else {
        val spec = tween<Color>(220)
        val ink by animateColorAsState(target.ink, spec, label = "ink")
        val muted by animateColorAsState(target.muted, spec, label = "muted")
        val canvas by animateColorAsState(target.canvas, spec, label = "canvas")
        val card by animateColorAsState(target.card, spec, label = "card")
        val raised by animateColorAsState(target.raised, spec, label = "raised")
        val outline by animateColorAsState(target.outline, spec, label = "outline")
        UiPalette(ink, muted, canvas, card, raised, outline, target.isDark)
    }
    val kept = steady[0]
    if (kept != null && kept == result) return kept
    steady[0] = result
    return result
}

@Composable
internal fun TextLabel(
    text: String,
    size: TextUnit,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    font: FontFamily = FontFamily.SansSerif,
    maxLines: Int = Int.MAX_VALUE,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontFamily = font,
        fontWeight = weight,
        maxLines = maxLines,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun AccentButton(
    text: String,
    accent: Color,
    font: FontFamily,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        if (enabled) accent else accent.copy(alpha = 0.32f),
        tween(160),
        label = "accent-btn-bg",
    )
    val fg = if (enabled) onAccent(accent) else onAccent(accent).copy(alpha = 0.65f)
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextLabel(text, 15.sp, fg, FontWeight.SemiBold, font = font)
    }
}

@Composable
internal fun GlassInput(
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    accent: Color,
    font: FontFamily,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    keyboardType: KeyboardType = KeyboardType.Text,
    onDone: (() -> Unit)? = null,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardRaised)
            .border(1.dp, Outline, RoundedCornerShape(16.dp))
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.weight(1f),
            singleLine = true,
            cursorBrush = SolidColor(accent),
            textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontFamily = font),
            keyboardOptions = KeyboardOptions(imeAction = imeAction, keyboardType = keyboardType),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) TextLabel(hint, 15.sp, Muted, font = font)
                    inner()
                }
            },
        )
    }
}

@Composable
internal fun SearchField(
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    accent: Color,
    font: FontFamily,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.weight(1f),
            singleLine = true,
            cursorBrush = SolidColor(accent),
            textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontFamily = font),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) TextLabel(hint, 15.sp, Muted, font = font)
                    inner()
                }
            },
        )
    }
}

@Composable
internal fun SmallActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    font: FontFamily,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = if (LocalUiPalette.current.isDark) 0.16f else 0.14f))
            .border(1.dp, accent.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (LocalUiPalette.current.isDark) accent else Ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        TextLabel(label, 13.sp, if (LocalUiPalette.current.isDark) accent else Ink, FontWeight.SemiBold, font = font)
    }
}

@Composable
internal fun SectionTitle(
    title: String,
    action: String?,
    font: FontFamily,
    weight: FontWeight,
    accent: Color,
    onClick: () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextLabel(title, 19.sp, Ink, weight, Modifier.weight(1f), font = font)
        if (action != null) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextLabel(action, 13.sp, accent, FontWeight.SemiBold, font = font)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Rounded.ChevronRight, null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun ListCard(
    list: ShoppingList,
    items: List<ShoppingItem>,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onClick: () -> Unit,
) {
    val pendingCount = items.count { !it.purchased }
    val partialCount = items.count { it.isPartial }
    val doneCount = items.count { it.purchased }
    val chipTint = if (list.inbox) accent else Muted
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (list.inbox) accent.copy(alpha = 0.16f) else CardRaised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (list.inbox) Icons.Rounded.Inbox else Icons.Rounded.ShoppingBag,
                contentDescription = null,
                tint = if (list.inbox) accent else Ink.copy(alpha = 0.78f),
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            TextLabel(list.name, 16.sp, Ink, weight, font = font, maxLines = 1)
            val subtitle = buildString {
                append(list.category)
                if (items.isNotEmpty()) {
                    append(" — ")
                    if (doneCount == items.size) {
                        append("All picked up")
                    } else {
                        append("$pendingCount left of ${items.size}")
                        if (partialCount > 0) append(" ($partialCount partial)")
                    }
                }
            }
            TextLabel(subtitle, 13.sp, Muted, font = font, maxLines = 1)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .clip(CircleShape)
                .background(if (pendingCount > 0) accent.copy(alpha = 0.14f) else CardRaised)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            TextLabel(
                text = pendingCount.toString(),
                size = 13.sp,
                color = if (pendingCount > 0) (if (LocalUiPalette.current.isDark) accent else Ink) else chipTint,
                weight = FontWeight.SemiBold,
                font = font,
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun ItemCard(
    item: ShoppingItem,
    accent: Color,
    font: FontFamily,
    onToggle: (Boolean) -> Unit = {},
    onPartial: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val boxColor by animateColorAsState(
        when {
            item.purchased -> accent
            item.isPartial -> accent.copy(alpha = 0.18f)
            else -> Color.Transparent
        },
        tween(180),
        label = "check-bg",
    )
    val borderColor by animateColorAsState(
        if (item.purchased || item.isPartial) accent else Muted.copy(alpha = 0.55f),
        tween(180),
        label = "check-border",
    )
    val scale by animateFloatAsState(
        if (item.purchased) 0.96f else 1f,
        spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "check-scale",
    )
    val partialProgress by animateFloatAsState(
        item.progressFraction,
        tween(260),
        label = "item-partial-progress",
    )
    val unitSuffix = if (item.unit.isNotBlank()) " ${item.unit}" else ""

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .border(1.dp, if (item.isPartial) accent.copy(alpha = 0.34f) else Outline, RoundedCornerShape(16.dp))
            .clickable {
                if (onPartial != null) onPartial() else onToggle(!item.purchased)
            }
            .padding(start = 10.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggle(!item.purchased) },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(8.dp))
                    .background(boxColor)
                    .border(1.5.dp, borderColor, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (item.purchased) {
                    Icon(Icons.Rounded.Check, null, tint = onAccent(accent), modifier = Modifier.size(16.dp))
                } else if (item.isPartial) {
                    Icon(Icons.Rounded.Remove, "Partial", tint = accent, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextLabel(
                text = item.name,
                size = 15.sp,
                color = if (item.purchased) Muted else Ink,
                weight = FontWeight.Medium,
                font = font,
                textDecoration = if (item.purchased) TextDecoration.LineThrough else null,
            )
            if (item.isPartial) {
                val pickedText = item.pickedAmount?.let(::formatDecimalAmount) ?: item.purchasedQuantity
                val targetText = item.targetAmount?.let(::formatDecimalAmount) ?: item.quantity
                val leftText = item.remainingAmount?.takeIf { it > java.math.BigDecimal.ZERO }?.let {
                    "${formatDecimalAmount(it)}$unitSuffix left"
                }
                val summary = if (targetText.isNotBlank()) {
                    "$pickedText / $targetText$unitSuffix" + (leftText?.let { " — $it" } ?: "")
                } else {
                    "$pickedText$unitSuffix picked up"
                }
                TextLabel(summary, 12.sp, accent, FontWeight.Medium, font = font)
                if (item.targetAmount != null) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(CardRaised),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(partialProgress.coerceAtLeast(0.04f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                }
            } else {
                val meta = listOfNotNull(
                    listOf(item.quantity, item.unit).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() },
                    item.category.takeIf { it.isNotBlank() && it != "Other" },
                ).joinToString(", ")
                if (meta.isNotBlank()) TextLabel(meta, 12.sp, Muted, font = font)
            }
        }
        if (onPartial != null && !item.purchased && (item.targetAmount != null || item.isPartial)) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (item.isPartial) accent.copy(alpha = 0.16f) else CardRaised)
                    .border(1.dp, if (item.isPartial) accent.copy(alpha = 0.35f) else Outline, CircleShape)
                    .clickable(onClick = onPartial)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                val badge = if (item.isPartial) {
                    val rem = item.remainingAmount?.let(::formatDecimalAmount)
                    if (rem != null) "-$rem$unitSuffix" else "Edit"
                } else {
                    "Partial"
                }
                TextLabel(
                    text = badge,
                    size = 11.sp,
                    color = if (item.isPartial) (if (LocalUiPalette.current.isDark) accent else Ink) else Muted,
                    weight = FontWeight.SemiBold,
                    font = font,
                )
            }
        }
        if (onDelete != null) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.DeleteOutline, "Delete item", tint = Muted, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
internal fun EmptyCard(
    title: String,
    detail: String,
    accent: Color,
    font: FontFamily,
    actionLabel: String = "Get started",
    onAction: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(22.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.DoneAll, null, tint = accent, modifier = Modifier.size(22.dp))
        TextLabel(title, 17.sp, Ink, FontWeight.SemiBold, font = font)
        TextLabel(detail, 14.sp, Muted, font = font, lineHeight = 20.sp)
        if (onAction != null) {
            Spacer(Modifier.height(4.dp))
            AccentButton(actionLabel, accent, font, onClick = onAction)
        }
    }
}

@Composable
internal fun InfoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    font: FontFamily,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardRaised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            TextLabel(title, 15.sp, Ink, FontWeight.SemiBold, font = font)
            if (subtitle.isNotBlank()) TextLabel(subtitle, 13.sp, Muted, font = font)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun PreferenceToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    font: FontFamily,
    reduceMotion: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    val trackColor by animateColorAsState(
        if (checked) accent else if (LocalUiPalette.current.isDark) Color(0xFF2E2E34) else Color(0xFFD2D2DA),
        if (reduceMotion) tween(1) else tween(200),
        label = "toggle-track",
    )
    val thumbColor by animateColorAsState(
        if (checked) onAccent(accent) else if (LocalUiPalette.current.isDark) Color(0xFFB5B5BE) else Color.White,
        if (reduceMotion) tween(1) else tween(200),
        label = "toggle-thumb",
    )
    val thumbOffset by animateDpAsState(
        if (checked) 20.dp else 0.dp,
        if (reduceMotion) tween(1) else spring(dampingRatio = 0.78f, stiffness = 500f),
        label = "toggle-offset",
    )
    val thumbSize by animateDpAsState(
        if (checked) 22.dp else 18.dp,
        if (reduceMotion) tween(1) else spring(dampingRatio = 0.78f, stiffness = 500f),
        label = "toggle-size",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TextLabel(title, 14.sp, Ink, FontWeight.Medium, font = font)
            TextLabel(subtitle, 12.sp, Muted, font = font, lineHeight = 16.sp)
        }
        Box(
            Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(horizontal = 3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                    .size(thumbSize.coerceAtLeast(16.dp))
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

/**
 * Scrollable root-tab header modeled on OpenTune's `HomeScreen` / `TabPillSlot`:
 * the title scrolls smoothly underneath `TopEdgeFrost`, while keeping space on the right
 * for the floating grouped `GlassPill`.
 */
@Composable
internal fun ScrollablePageHeader(
    title: String,
    subtitle: String? = null,
    eyebrow: String? = null,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    pillSlotWidth: Dp,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp, bottom = 6.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!eyebrow.isNullOrBlank()) {
                    TextLabel(eyebrow, 14.sp, accent, FontWeight.SemiBold, font = font, maxLines = 1)
                }
                TextLabel(title, 31.sp, Ink, weight, font = font, lineHeight = 35.sp, maxLines = 2)
            }
            Spacer(Modifier.size(width = pillSlotWidth, height = 48.dp))
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            TextLabel(subtitle, 14.sp, Muted, font = font)
        }
    }
}

/**
 * Scrollable sub-page header modeled on OpenTune's `PageHeader`:
 * keeps room at top-left for the floating `GlassBackButton` while the large display title
 * scrolls cleanly beneath `TopEdgeFrost`.
 */
@Composable
internal fun SubPageHeader(
    title: String,
    subtitle: String? = null,
    font: FontFamily,
    weight: FontWeight,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.size(56.dp))
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(Modifier.height(14.dp))
        TextLabel(title, 30.sp, Ink, weight, font = font, lineHeight = 34.sp, maxLines = 2)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            TextLabel(subtitle, 14.sp, Muted, font = font)
        }
    }
}

/**
 * Unified modal card container shared across all add, edit, and detail cards.
 * Placement (`Center` vs `Bottom`) and surface style (`Blur`, `Accent wash`, `Solid`)
 * are controlled from Appearance settings.
 */
@Composable
internal fun AppModalContainer(
    appearance: Appearance,
    accent: Color,
    onDismiss: () -> Unit,
    tintOverride: Color? = null,
    zIndex: Float = 4f,
    content: @Composable ColumnScope.(sheetAppearance: Appearance) -> Unit,
) {
    val palette = LocalUiPalette.current
    val isCentered = appearance.modalPosition == "Center"
    val sheetAppearance = when (appearance.sheet) {
        "Solid" -> appearance.copy(glass = "Solid", reduceBlur = true)
        else -> appearance
    }
    val sheetTint = tintOverride ?: when (appearance.sheet) {
        "Accent wash" -> accent.copy(alpha = if (palette.isDark) 0.14f else 0.16f)
        "Solid" -> Card
        else -> null
    }
    // Consume leftover scroll so dragging inside a bottom modal never moves the list behind it.
    val consumeModalScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
        }
    }

    Box(Modifier.fillMaxSize().zIndex(zIndex)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        GlassPanel(
            appearance = sheetAppearance,
            tintOverride = sheetTint,
            touchResponse = false,
            elevatedShadow = true,
            radius = 28.dp,
            modifier = Modifier
                .align(if (isCentered) Alignment.Center else Alignment.BottomCenter)
                .imePadding()
                .then(
                    if (isCentered) {
                        Modifier
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                            .widthIn(max = 440.dp)
                            .fillMaxWidth()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    },
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {},
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .nestedScroll(consumeModalScroll)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .then(
                        if (!isCentered) Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        else Modifier,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!isCentered) {
                    Box(
                        Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Muted.copy(alpha = 0.4f))
                            .align(Alignment.CenterHorizontally),
                    )
                }
                content(sheetAppearance)
            }
        }
    }
}

@Composable
internal fun ModalCardHeader(
    title: String,
    subtitle: String? = null,
    sheetAppearance: Appearance,
    font: FontFamily,
    onDismiss: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TextLabel(title, 20.sp, Ink, FontWeight.SemiBold, font = font, maxLines = 1)
            if (!subtitle.isNullOrBlank()) {
                TextLabel(subtitle, 13.sp, Muted, font = font)
            }
        }
        Spacer(Modifier.width(8.dp))
        GlassIcon(sheetAppearance, Icons.Rounded.Close, "Close", onDismiss, size = 38.dp)
    }
}

@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    appearance: Appearance = Appearance(),
    font: FontFamily,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalUiPalette.current
    val danger = Color(0xFFE55353)
    AppModalContainer(
        appearance = appearance,
        accent = danger,
        onDismiss = onDismiss,
        tintOverride = if (palette.isDark) Color(0xFF1D1315).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.84f),
        zIndex = 5f,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(danger),
            )
            TextLabel(title, 19.sp, palette.ink, FontWeight.SemiBold, font = font)
        }
        TextLabel(message, 14.sp, palette.muted, font = font, lineHeight = 20.sp)
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(palette.raised.copy(alpha = 0.85f))
                    .border(1.dp, palette.outline, CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                TextLabel("Cancel", 14.sp, palette.ink, FontWeight.Medium, font = font)
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(danger)
                    .clickable(onClick = onConfirm)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                TextLabel(confirmLabel, 14.sp, Color.White, FontWeight.SemiBold, font = font)
            }
        }
    }
}

private const val SHIMMER_MS = 1_500L

@Composable
internal fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    reduceMotion: Boolean = false,
) {
    val palette = LocalUiPalette.current
    val base = palette.raised
    val sheen = Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.60f)
    val screenPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    var left by remember { mutableFloatStateOf(0f) }
    val tick = if (reduceMotion) null else rememberInfiniteTransition(label = "skeleton")
        .animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SHIMMER_MS.toInt(), easing = LinearEasing), RepeatMode.Restart),
            label = "skeleton-tick",
        )

    Box(
        modifier
            .onGloballyPositioned { left = it.positionInWindow().x }
            .clip(shape)
            .drawBehind {
                drawRect(base)
                if (tick == null) return@drawBehind
                tick.value
                val band = 220.dp.toPx()
                val phase = (android.os.SystemClock.uptimeMillis() % SHIMMER_MS) / SHIMMER_MS.toFloat()
                val x = -band + phase * (screenPx + band * 2) - left
                drawRect(
                    Brush.linearGradient(
                        0f to sheen.copy(alpha = 0f),
                        0.5f to sheen,
                        1f to sheen.copy(alpha = 0f),
                        start = Offset(x - band / 2f, 0f),
                        end = Offset(x + band / 2f, size.height * 0.35f),
                    ),
                )
            },
    )
}

@Composable
internal fun ListCardSkeleton(reduceMotion: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(Modifier.size(44.dp), RoundedCornerShape(14.dp), reduceMotion)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SkeletonBox(Modifier.fillMaxWidth(0.55f).height(15.dp), RoundedCornerShape(6.dp), reduceMotion)
            SkeletonBox(Modifier.fillMaxWidth(0.40f).height(12.dp), RoundedCornerShape(6.dp), reduceMotion)
        }
        Spacer(Modifier.width(12.dp))
        SkeletonBox(Modifier.size(width = 30.dp, height = 24.dp), CircleShape, reduceMotion)
    }
}

@Composable
internal fun ItemCardSkeleton(reduceMotion: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(Modifier.size(26.dp), RoundedCornerShape(8.dp), reduceMotion)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBox(Modifier.fillMaxWidth(0.62f).height(14.dp), RoundedCornerShape(6.dp), reduceMotion)
            SkeletonBox(Modifier.fillMaxWidth(0.32f).height(11.dp), RoundedCornerShape(6.dp), reduceMotion)
        }
        Spacer(Modifier.width(10.dp))
        SkeletonBox(Modifier.size(width = 52.dp, height = 24.dp), CircleShape, reduceMotion)
    }
}

@Composable
internal fun ShopCardSkeleton(reduceMotion: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(Modifier.size(40.dp), RoundedCornerShape(12.dp), reduceMotion)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBox(Modifier.fillMaxWidth(0.58f).height(14.dp), RoundedCornerShape(6.dp), reduceMotion)
            SkeletonBox(Modifier.fillMaxWidth(0.74f).height(12.dp), RoundedCornerShape(6.dp), reduceMotion)
        }
    }
}

internal fun greeting(): String = when (java.time.LocalTime.now().hour) {
    in 0..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}
