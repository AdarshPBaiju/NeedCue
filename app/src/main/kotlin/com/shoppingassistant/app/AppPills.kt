package com.shoppingassistant.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

internal object AppPills {
    enum class Kind { DONE, INFO, ERROR }

    data class Action(val label: String, val onClick: () -> Unit)

    data class Pill(
        val text: String,
        val kind: Kind = Kind.INFO,
        val action: Action? = null,
    )

    private val _posted = MutableSharedFlow<Pill>(extraBufferCapacity = 16)
    val posted = _posted.asSharedFlow()

    fun done(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _posted.tryEmit(
            Pill(
                text = text,
                kind = Kind.DONE,
                action = if (actionLabel != null && onAction != null) Action(actionLabel, onAction) else null,
            ),
        )
    }

    fun info(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _posted.tryEmit(
            Pill(
                text = text,
                kind = Kind.INFO,
                action = if (actionLabel != null && onAction != null) Action(actionLabel, onAction) else null,
            ),
        )
    }

    fun error(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _posted.tryEmit(
            Pill(
                text = text,
                kind = Kind.ERROR,
                action = if (actionLabel != null && onAction != null) Action(actionLabel, onAction) else null,
            ),
        )
    }
}

private val TICK_EASING = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val OUT_EASING = CubicBezierEasing(0.4f, 0f, 1f, 1f)

/** OpenTune-style morphing status/update pill floating cleanly under the status bar. */
@Composable
internal fun PillHost(
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val queue = remember { Channel<AppPills.Pill>(Channel.UNLIMITED) }
    val dismissals = remember { Channel<Unit>(Channel.CONFLATED) }

    LaunchedEffect(Unit) {
        AppPills.posted.collect { queue.trySend(it) }
    }

    var current by remember { mutableStateOf<AppPills.Pill?>(null) }
    val dot = remember { Animatable(0f) }
    val stretch = remember { Animatable(0f) }
    val mark = remember { Animatable(0f) }
    val reduce by rememberUpdatedState(reduceMotion)

    LaunchedEffect(Unit) {
        var next: AppPills.Pill? = null
        while (true) {
            val pill = next ?: queue.receive()
            next = null
            dismissals.tryReceive()
            dot.snapTo(0f)
            stretch.snapTo(0f)
            mark.snapTo(0f)
            current = pill
            val shownAt = System.currentTimeMillis()

            if (reduce) {
                stretch.snapTo(1f)
                mark.snapTo(1f)
                dot.animateTo(1f, tween(140))
            } else coroutineScope {
                launch { dot.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 500f)) }
                launch { delay(80); mark.animateTo(1f, tween(340, easing = TICK_EASING)) }
                delay(140)
                stretch.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 360f, visibilityThreshold = 0.001f))
            }

            val hold = (2200L + pill.text.length * 28L).coerceAtMost(4800L) +
                if (pill.action != null) 1600L else 0L
            next = withTimeoutOrNull(hold) {
                select<AppPills.Pill?> {
                    queue.onReceive { it }
                    dismissals.onReceive { null }
                }
            }
            if (next != null) {
                delay((600L - (System.currentTimeMillis() - shownAt)).coerceAtLeast(0L))
            }
            if (reduce) {
                dot.animateTo(0f, tween(110))
            } else coroutineScope {
                launch { stretch.animateTo(0f, tween(200, easing = OUT_EASING)) }
                delay(100)
                dot.animateTo(0f, tween(150, easing = OUT_EASING))
            }
            current = null
        }
    }

    val pill = current ?: return
    val density = LocalDensity.current
    val lift = with(density) { 18.dp.toPx() }
    val shadowPx = with(density) { 10.dp.toPx() }
    val palette = LocalUiPalette.current
    val badge = when (pill.kind) {
        AppPills.Kind.DONE -> accent
        AppPills.Kind.ERROR -> Color(0xFFE55353)
        AppPills.Kind.INFO -> palette.raised
    }
    val markInk = when (pill.kind) {
        AppPills.Kind.DONE -> onAccent(accent)
        AppPills.Kind.ERROR -> Color.White
        AppPills.Kind.INFO -> accent
    }

    Box(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            Modifier
                .wrapContentWidth()
                .widthIn(max = 420.dp)
                .heightIn(min = 44.dp)
                .graphicsLayer {
                    val d = dot.value.coerceIn(0f, 1.15f)
                    val s = stretch.value.coerceIn(0f, 1f)
                    val m = 0.28f + 0.72f * d
                    scaleX = m
                    scaleY = m
                    alpha = d.coerceIn(0f, 1f)
                    translationY = -(1f - d) * lift
                    shape = PillMorphShape(s)
                    clip = true
                    shadowElevation = shadowPx * d.coerceIn(0f, 1f)
                }
                .glassSurface(
                    shape = CircleShape,
                    appearance = appearance,
                    tintOverride = if (palette.isDark) palette.card.copy(alpha = 0.72f) else palette.card.copy(alpha = 0.84f),
                    touchResponse = false,
                    swell = false,
                    elevatedShadow = true,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { dismissals.trySend(Unit) }
                .padding(start = 7.dp, end = 14.dp, top = 7.dp, bottom = 7.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(badge),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(16.dp)) {
                    val p = mark.value.coerceIn(0f, 1f)
                    val w = size.width
                    val h = size.height
                    when (pill.kind) {
                        AppPills.Kind.DONE -> {
                            val full = Path().apply {
                                moveTo(w * 0.18f, h * 0.54f)
                                lineTo(w * 0.42f, h * 0.76f)
                                lineTo(w * 0.84f, h * 0.26f)
                            }
                            val partial = Path()
                            val pm = PathMeasure()
                            pm.setPath(full, false)
                            pm.getSegment(0f, pm.length * p, partial, true)
                            drawPath(
                                partial,
                                markInk,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                        AppPills.Kind.ERROR -> {
                            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            if (p > 0f) {
                                val t1 = (p * 2f).coerceAtMost(1f)
                                drawLine(markInk, Offset(w * 0.25f, h * 0.25f), Offset(w * (0.25f + 0.5f * t1), h * (0.25f + 0.5f * t1)), strokeWidth = stroke.width, cap = StrokeCap.Round)
                            }
                            if (p > 0.5f) {
                                val t2 = ((p - 0.5f) * 2f).coerceAtMost(1f)
                                drawLine(markInk, Offset(w * 0.75f, h * 0.25f), Offset(w * (0.75f - 0.5f * t2), h * (0.25f + 0.5f * t2)), strokeWidth = stroke.width, cap = StrokeCap.Round)
                            }
                        }
                        AppPills.Kind.INFO -> {
                            drawCircle(markInk, radius = 1.4.dp.toPx(), center = Offset(w * 0.5f, h * 0.28f), alpha = p)
                            drawLine(markInk, Offset(w * 0.5f, h * 0.46f), Offset(w * 0.5f, h * (0.46f + 0.34f * p)), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            TextLabel(
                text = pill.text,
                size = 13.sp,
                color = palette.ink,
                weight = FontWeight.Medium,
                font = font,
                maxLines = 2,
                modifier = Modifier.weight(1f, fill = false),
            )
            pill.action?.let { action ->
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .clickable {
                            action.onClick()
                            dismissals.trySend(Unit)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    TextLabel(action.label, 12.sp, accent, FontWeight.SemiBold, font = font)
                }
            }
        }
    }
}

private class PillMorphShape(private val stretch: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): androidx.compose.ui.graphics.Outline {
        val h = size.height
        val w = h + (size.width - h).coerceAtLeast(0f) * stretch
        val left = ((size.width - w) / 2f).coerceAtLeast(0f)
        val r = h / 2f
        return androidx.compose.ui.graphics.Outline.Rounded(RoundRect(left, 0f, left + w, h, CornerRadius(r, r)))
    }
}

internal data class ReleaseHighlight(
    val icon: ImageVector,
    val title: String,
    val detail: String,
)

@Composable
internal fun WhatsNewSheet(
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    onDismiss: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val highlights = remember {
        listOf(
            ReleaseHighlight(Icons.Rounded.Scale, "Partial quantities", "Track exact amounts like 1.7 / 2 kg with automatic remaining calculations."),
            ReleaseHighlight(Icons.Rounded.AutoAwesome, "Liquid Glass & opening dive", "Refractive backdrop glass, scrollable titles, grouped action pill, and launch reveal."),
            ReleaseHighlight(Icons.Rounded.PersonOutline, "Local profiles & switching", "Sign in, create accounts, switch household profiles, or stay in guest mode."),
            ReleaseHighlight(Icons.Rounded.Shield, "Delete safeguards & status pills", "Confirmation alerts before removing lists, items, or shops, plus quick undo pills."),
        )
    }

    AppModalContainer(
        appearance = appearance,
        accent = accent,
        onDismiss = onDismiss,
        zIndex = 4f,
    ) { sheetAppearance ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.NewReleases, null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                TextLabel("What's new in v${BuildConfig.VERSION_NAME}", 19.sp, Ink, FontWeight.SemiBold, font = font)
                TextLabel("Installed and ready offline", 12.sp, Muted, font = font)
            }
            GlassIcon(sheetAppearance, Icons.Rounded.Close, "Close", onDismiss, size = 38.dp)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            highlights.forEachIndexed { index, note ->
                val shown = remember { Animatable(if (appearance.reduceMotion) 1f else 0f) }
                LaunchedEffect(appearance.reduceMotion) {
                    if (appearance.reduceMotion) shown.snapTo(1f)
                    else {
                        delay(50L + index * 45L)
                        shown.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 320f))
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = shown.value.coerceIn(0f, 1f)
                            translationY = (1f - shown.value) * 18.dp.toPx()
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardRaised)
                        .border(1.dp, Outline, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(note.icon, null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextLabel(note.title, 14.sp, Ink, FontWeight.SemiBold, font = font)
                        TextLabel(note.detail, 12.sp, Muted, font = font, lineHeight = 17.sp)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardRaised)
                    .border(1.dp, Outline, RoundedCornerShape(16.dp))
                    .clickable(onClick = onCheckUpdates)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                TextLabel("Check updates", 14.sp, Ink, FontWeight.Medium, font = font)
            }
            AccentButton("Got it", accent, font, Modifier.weight(1f), onClick = onDismiss)
        }
    }
}
