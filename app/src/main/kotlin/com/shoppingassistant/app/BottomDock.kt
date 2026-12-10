package com.shoppingassistant.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class DockTab(
    val title: String,
    val icon: ImageVector,
    val selected: ImageVector,
    val page: String,
)

internal val dockTabs = listOf(
    DockTab("Home", Icons.Outlined.Home, Icons.Filled.Home, "Home"),
    DockTab("Lists", Icons.Outlined.Checklist, Icons.Filled.Checklist, "Lists"),
    DockTab("Shops", Icons.Outlined.Storefront, Icons.Filled.Storefront, "Shops"),
    DockTab("Family", Icons.Outlined.FamilyRestroom, Icons.Filled.FamilyRestroom, "Family"),
    DockTab("More", Icons.Outlined.GridView, Icons.Filled.GridView, "More"),
)

private val DOCK_INSET = 5.dp
private val DOCK_HEIGHT = 68.dp
private val PILL_SHAPE = RoundedCornerShape(percent = 50)

@Composable
internal fun BottomDock(
    activePage: String,
    dockAway: Boolean,
    accent: Color,
    font: FontFamily,
    appearance: Appearance,
    onTab: (String) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalUiPalette.current
    val dark = palette.isDark
    val haptics = LocalHapticFeedback.current

    val awayProgressState = animateFloatAsState(
        targetValue = if (dockAway) 1f else 0f,
        animationSpec = if (appearance.reduceMotion) {
            snap()
        } else when (appearance.dock) {
            "Minimize" -> tween(260, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
            "Sink" -> tween(360, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            else -> tween(320, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
        },
        label = "dock-away",
    )
    val dockHidden by remember(dockAway) { derivedStateOf { dockAway && awayProgressState.value >= 0.995f } }

    if (dockHidden) return

    val selectedIndex = dockTabs.indexOfFirst { it.page == activePage }.takeIf { it >= 0 }
    var resting by remember { mutableIntStateOf(selectedIndex ?: 0) }
    if (selectedIndex != null) resting = selectedIndex

    val lensAlpha by animateFloatAsState(
        targetValue = if (selectedIndex != null) 1f else 0f,
        animationSpec = if (appearance.reduceMotion) snap() else tween(200, easing = FastOutSlowInEasing),
        label = "dock-lens-alpha",
    )

    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
            .graphicsLayer {
                val p = awayProgressState.value
                alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                val travel = when (appearance.dock) {
                    "Sink" -> 38.dp.toPx()
                    "Minimize" -> 86.dp.toPx()
                    else -> 76.dp.toPx()
                }
                translationY = travel * p
                val scale = when (appearance.dock) {
                    "Sink" -> 1f - 0.08f * p
                    "Minimize" -> 1f - 0.04f * p
                    else -> 1f - 0.03f * p
                }
                scaleX = scale
                scaleY = scale
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val dockWidth = maxWidth
            val slot = ((dockWidth - DOCK_INSET * 2) / dockTabs.size).coerceAtLeast(0.dp)
            var dragTarget by remember { mutableStateOf<Int?>(null) }
            var suppressTap by remember { mutableStateOf(false) }
            var fingerDown by remember { mutableStateOf(false) }
            var dragCentre by remember { mutableStateOf<Dp?>(null) }

            val currentSelected by rememberUpdatedState(selectedIndex)
            val currentOnTab by rememberUpdatedState(onTab)
            val hops = appearance.lens == "Stretch" && !appearance.reduceMotion && !appearance.lightGlass &&
                !GlassPerformance.autoLite && !appearance.reduceBlur && appearance.glass != "Solid" && liquidGlassSupported

            val (leftPos, rightPos) = rememberStretchingLens(
                index = dragTarget ?: resting,
                slot = slot,
                style = if (appearance.reduceMotion) "Glide" else appearance.lens,
                dragCentre = dragCentre,
            )

            val lensScale by animateFloatAsState(
                if (fingerDown) 1.07f else 1f,
                spring(dampingRatio = 0.48f, stiffness = 400f),
                label = "lens-swell",
            )
            val lensSource = if (hops) rememberLensSource(appearance) else null
            val hopAnim = remember { PillHopMotion(resting.toFloat()) }
            val scrubbing = dragCentre != null
            val touchSlop = LocalViewConfiguration.current.touchSlop
            val showHopLens by remember(hops, scrubbing) {
                derivedStateOf { hops && (scrubbing || hopAnim.hop > 0.005f) }
            }

            LaunchedEffect(resting, hops, scrubbing) {
                if (!hops) return@LaunchedEffect
                if (scrubbing) {
                    snapshotFlow { dragCentre }.collect { centre ->
                        centre?.let { hopAnim.hold(it / slot - 0.5f) }
                    }
                    return@LaunchedEffect
                }
                val target = resting.toFloat()
                if (hopAnim.settledAt(target)) return@LaunchedEffect
                hopAnim.takeOff()
                var last = -1L
                while (true) {
                    val now = withFrameNanos { it }
                    if (last >= 0) hopAnim.step(target, ((now - last) / 1_000_000f).coerceAtMost(20f))
                    last = now
                    if (hopAnim.settledAt(target)) {
                        hopAnim.snapTo(target)
                        break
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(DOCK_HEIGHT)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .dockLensSource(lensSource)
                        .glassSurface(
                            shape = PILL_SHAPE,
                            appearance = appearance,
                            touchResponse = false,
                            swell = false,
                            elevatedShadow = true,
                        )
                        .clip(PILL_SHAPE)
                        .pointerInput(dockAway, slot) {
                            if (dockAway) return@pointerInput
                            val slotPx = slot.toPx()
                            val insetPx = DOCK_INSET.toPx()
                            val strayPx = 48.dp.toPx()
                            fun slotAt(x: Float): Int = ((x - insetPx) / slotPx).toInt().coerceIn(0, dockTabs.lastIndex)
                            fun centreAt(x: Float): Dp {
                                val half = slotPx / 2f
                                return (x - insetPx).coerceIn(half, maxOf(half, slotPx * dockTabs.size - half)).toDp()
                            }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                suppressTap = false
                                try {
                                    var lastX = down.position.x
                                    val engaged = withTimeoutOrNull(150L) {
                                        var alive = true
                                        while (alive) {
                                            val e = awaitPointerEvent(PointerEventPass.Initial)
                                            val ch = e.changes.firstOrNull { it.id == down.id }
                                            if (ch == null || !ch.pressed || abs(ch.position.y - down.position.y) > touchSlop) {
                                                alive = false
                                            } else {
                                                lastX = ch.position.x
                                            }
                                        }
                                        false
                                    } ?: true
                                    if (engaged) {
                                        fingerDown = true
                                        dragTarget = slotAt(lastX)
                                        dragCentre = centreAt(lastX)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!ch.pressed) {
                                                ch.consume()
                                                suppressTap = true
                                                val target = dragTarget
                                                val strayed = abs(ch.position.y - down.position.y) > strayPx
                                                if (target != null && !strayed && target != currentSelected) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    currentOnTab(dockTabs[target].page)
                                                }
                                                break
                                            }
                                            ch.consume()
                                            dragCentre = centreAt(ch.position.x)
                                            val s = slotAt(ch.position.x)
                                            if (s != dragTarget) {
                                                dragTarget = s
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                } finally {
                                    dragTarget = null
                                    fingerDown = false
                                    dragCentre = null
                                }
                            }
                        },
                ) {
                    Box(Modifier.fillMaxSize().padding(DOCK_INSET)) {
                        val activeFillTop = if (dark) accent.copy(alpha = 0.24f) else accent.copy(alpha = 0.28f)
                        val activeFillBottom = if (dark) accent.copy(alpha = 0.12f) else accent.copy(alpha = 0.16f)
                        val activeRim = if (dark) accent.copy(alpha = 0.40f) else accent.copy(alpha = 0.45f)

                        if (hops) {
                            Box(
                                Modifier
                                    .offset { IntOffset((hopAnim.x * slot.toPx()).roundToInt(), 0) }
                                    .width(slot)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        val h = hopAnim.hop
                                        alpha = lensAlpha * (1f - h.coerceIn(0f, 1f))
                                        scaleX = 1f - 0.10f * h.coerceAtMost(0f)
                                        scaleY = 1f + 0.14f * h.coerceAtMost(0f)
                                    }
                                    .clip(PILL_SHAPE)
                                    .background(Brush.verticalGradient(listOf(activeFillTop, activeFillBottom)))
                                    .border(1.dp, activeRim, PILL_SHAPE),
                            )
                        } else {
                            Box(
                                Modifier
                                    .offset { IntOffset(leftPos().roundToPx(), 0) }
                                    .layout { measurable, constraints ->
                                        val w = (rightPos() - leftPos()).roundToPx().coerceAtLeast(0)
                                        val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                    }
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        alpha = lensAlpha
                                        scaleX = lensScale
                                        scaleY = lensScale
                                    }
                                    .clip(PILL_SHAPE)
                                    .background(Brush.verticalGradient(listOf(activeFillTop, activeFillBottom)))
                                    .border(1.dp, activeRim, PILL_SHAPE),
                            )
                        }

                        Row(Modifier.fillMaxSize()) {
                            dockTabs.forEachIndexed { index, tab ->
                                val isSelected = selectedIndex == index
                                val activeColor = if (dark) accent else palette.ink
                                val inactiveColor = if (dark) palette.ink.copy(alpha = 0.72f) else palette.ink.copy(alpha = 0.64f)
                                val itemTint by animateColorAsState(
                                    if (isSelected) activeColor else inactiveColor,
                                    tween(160),
                                    label = "dock-tab-tint",
                                )
                                Column(
                                    Modifier
                                        .width(slot)
                                        .fillMaxHeight()
                                        .clip(PILL_SHAPE)
                                        .clickable(
                                            enabled = !dockAway,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            if (suppressTap) {
                                                suppressTap = false
                                            } else {
                                                if (!isSelected) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onTab(tab.page)
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.selected else tab.icon,
                                        contentDescription = tab.title,
                                        tint = itemTint,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    TextLabel(
                                        text = tab.title,
                                        size = 10.sp,
                                        color = itemTint,
                                        weight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        font = font,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                if (showHopLens) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .layout { measurable, constraints ->
                                val h = constraints.maxHeight
                                val up = hopAnim.hop.coerceIn(0f, 1f)
                                val round = maxOf(slot.toPx(), h * 1.16f)
                                val w = androidx.compose.ui.util.lerp(slot.toPx(), round, up)
                                val lh = androidx.compose.ui.util.lerp(h - DOCK_INSET.toPx() * 2, round, up)
                                val placeable = measurable.measure(
                                    Constraints.fixed(w.roundToInt().coerceAtLeast(0), lh.roundToInt().coerceAtLeast(0)),
                                )
                                layout(constraints.maxWidth, h) {
                                    val centre = DOCK_INSET.toPx() + slot.toPx() * (hopAnim.x + 0.5f)
                                    placeable.place((centre - w / 2f).roundToInt(), ((h - lh) / 2f).roundToInt())
                                }
                            }
                            .graphicsLayer {
                                alpha = (hopAnim.hop / 0.3f).coerceIn(0f, 1f) * lensAlpha
                            }
                            .raisedDockLens(lensSource, PILL_SHAPE, dark)
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    0f to Color.White.copy(alpha = if (dark) 0.52f else 0.88f),
                                    0.5f to Color.White.copy(alpha = if (dark) 0.08f else 0.22f),
                                    1f to Color.White.copy(alpha = if (dark) 0.34f else 0.62f),
                                ),
                                PILL_SHAPE,
                            ),
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        Box(
            Modifier
                .size(DOCK_HEIGHT)
                .glassSurface(
                    shape = CircleShape,
                    appearance = appearance,
                    touchResponse = true,
                    swell = true,
                    elevatedShadow = true,
                )
                .clip(CircleShape)
                .clickable(enabled = !dockAway) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickAdd()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, "Quick add", tint = Ink, modifier = Modifier.size(28.dp))
        }
    }
}

private class PillHopMotion(start: Float) {
    var x by mutableFloatStateOf(start)
    var hop by mutableFloatStateOf(0f)
    private var vx = 0f
    private var vh = 0f
    private var lift = 90f

    fun hold(at: Float) {
        x = at
        hop = 1f
        vx = 0f
        vh = 0f
        lift = 90f
    }

    fun takeOff() {
        lift = 0f
    }

    fun step(target: Float, dtMs: Float) {
        val dt = dtMs / 1000f
        val xAccel = 520f * (target - x) - 2f * 0.9f * sqrt(520f) * vx
        vx += xAccel * dt
        x += vx * dt

        val goal = if (lift < 90f) {
            lift += dtMs
            1f
        } else if (abs(target - x) > 0.14f) {
            1f
        } else {
            0f
        }
        val spec = if (goal > hop) 1800f to 1.0f else 300f to 0.72f
        val hAccel = spec.first * (goal - hop) - 2f * spec.second * sqrt(spec.first) * vh
        vh += hAccel * dt
        hop += vh * dt
    }

    fun settledAt(target: Float): Boolean =
        abs(target - x) < 0.005f && abs(hop) < 0.005f && abs(vh) < 0.02f && abs(vx) < 0.02f

    fun snapTo(target: Float) {
        x = target
        hop = 0f
        vx = 0f
        vh = 0f
    }
}

@Composable
private fun rememberStretchingLens(
    index: Int,
    slot: Dp,
    style: String,
    dragCentre: Dp?,
): Pair<() -> Dp, () -> Dp> {
    val currentIndex by rememberUpdatedState(index)
    val currentSlot by rememberUpdatedState(slot)
    val currentStyle by rememberUpdatedState(style)
    val currentCentre by rememberUpdatedState(dragCentre)

    var leftPos by remember { mutableFloatStateOf(slot.value * index) }
    var rightPos by remember { mutableFloatStateOf(slot.value * (index + 1)) }
    var leftVel by remember { mutableFloatStateOf(0f) }
    var rightVel by remember { mutableFloatStateOf(0f) }
    var dragged by remember { mutableStateOf(false) }
    var stretchValue by remember { mutableFloatStateOf(1f) }
    var stretchVel by remember { mutableFloatStateOf(0f) }

    val trackSpring = spring<Float>(dampingRatio = 1f, stiffness = 2800f)
    val rubberLead = spring<Float>(dampingRatio = 0.55f, stiffness = 380f)
    val rubberTrail = spring<Float>(dampingRatio = 0.45f, stiffness = 240f)
    val stretchTrack = spring<Float>(dampingRatio = 0.5f, stiffness = 520f)
    val stretchReturn = spring<Float>(dampingRatio = 0.4f, stiffness = 300f)

    LaunchedEffect(Unit) {
        var lastFrame = 0L
        var prevCentreFrame: Float? = null
        var asleep = false
        while (true) {
            if (asleep) {
                val at = Triple(currentIndex, currentSlot, currentCentre)
                snapshotFlow { Triple(currentIndex, currentSlot, currentCentre) }.first { it != at }
                asleep = false
                lastFrame = 0L
            }
            withFrameNanos { frame ->
                val dt = if (lastFrame == 0L) 0.016f else ((frame - lastFrame) / 1e9f).coerceIn(0f, 0.032f)
                lastFrame = frame
                val slotV = currentSlot.value
                val centre = currentCentre
                val stretchTarget: Float
                val stretchSpring: SpringSpec<Float>
                if (centre != null) {
                    dragged = true
                    val speed = abs(centre.value - (prevCentreFrame ?: centre.value))
                    prevCentreFrame = centre.value
                    stretchTarget = (1f + speed / maxOf(1f, slotV) * 0.9f).coerceAtMost(1.45f)
                    stretchSpring = stretchTrack
                } else {
                    prevCentreFrame = null
                    stretchTarget = 1f
                    stretchSpring = stretchReturn
                }

                val toLeft: Float
                val toRight: Float
                val lead: SpringSpec<Float>
                val follow: SpringSpec<Float>
                if (centre != null) {
                    val half = slotV / 2f * stretchValue
                    toLeft = centre.value - half
                    toRight = centre.value + half
                    lead = trackSpring
                    follow = trackSpring
                } else {
                    toLeft = slotV * currentIndex
                    toRight = slotV * (currentIndex + 1)
                    val pair = if (dragged) rubberLead to rubberTrail else lensSprings(currentStyle)
                    lead = pair.first
                    follow = pair.second
                }
                val movingRight = toLeft > leftPos
                val lSpec = if (movingRight) follow else lead
                val rSpec = if (movingRight) lead else follow

                val steps = (dt / 0.0075f).toInt().coerceIn(1, 6)
                val h = dt / steps
                repeat(steps) {
                    val sAccel = stretchSpring.stiffness * (stretchTarget - stretchValue) -
                        2f * stretchSpring.dampingRatio * sqrt(stretchSpring.stiffness) * stretchVel
                    stretchVel += sAccel * h
                    stretchValue += stretchVel * h

                    val lAccel = lSpec.stiffness * (toLeft - leftPos) -
                        2f * lSpec.dampingRatio * sqrt(lSpec.stiffness) * leftVel
                    leftVel += lAccel * h
                    leftPos += leftVel * h

                    val rAccel = rSpec.stiffness * (toRight - rightPos) -
                        2f * rSpec.dampingRatio * sqrt(rSpec.stiffness) * rightVel
                    rightVel += rAccel * h
                    rightPos += rightVel * h
                }
                if (!leftPos.isFinite() || !rightPos.isFinite() || abs(leftPos) > 10000f || abs(rightPos) > 10000f) {
                    leftPos = toLeft
                    rightPos = toRight
                    leftVel = 0f
                    rightVel = 0f
                }
                if (centre == null &&
                    abs(toLeft - leftPos) < 0.01f &&
                    abs(toRight - rightPos) < 0.01f &&
                    abs(leftVel) < 0.05f &&
                    abs(rightVel) < 0.05f
                ) {
                    leftPos = toLeft
                    rightPos = toRight
                    leftVel = 0f
                    rightVel = 0f
                    dragged = false
                    if (abs(stretchValue - 1f) < 0.001f && abs(stretchVel) < 0.01f) {
                        stretchValue = 1f
                        stretchVel = 0f
                        asleep = true
                    }
                }
            }
        }
    }
    return ({ leftPos.dp } to { rightPos.dp })
}

private fun lensSprings(style: String): Pair<SpringSpec<Float>, SpringSpec<Float>> = when (style) {
    "Jelly" -> spring<Float>(dampingRatio = 0.5f, stiffness = 480f) to spring(dampingRatio = 0.55f, stiffness = 190f)
    "Glide" -> spring<Float>(dampingRatio = 0.88f, stiffness = 360f).let { it to it }
    else -> spring<Float>(dampingRatio = 1f, stiffness = 520f) to spring(dampingRatio = 1f, stiffness = 170f)
}
