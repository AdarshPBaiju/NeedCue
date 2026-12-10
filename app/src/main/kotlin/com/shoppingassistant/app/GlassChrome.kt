package com.shoppingassistant.app

import android.os.Build
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

internal val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }
internal val LocalLayerBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

internal val liquidGlassSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
internal val backdropBlurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private fun lensDepth(wanted: Float, shortSide: Float): Float =
    minOf(wanted, shortSide * 0.42f).coerceAtLeast(0f)

@Stable
internal class LiquidTouch {
    var down by mutableStateOf(false)
    var at by mutableStateOf(Offset.Unspecified)
}

private fun Modifier.liquidTouch(
    touch: LiquidTouch,
    swell: Boolean,
    press: () -> Float,
): Modifier {
    val tracked = pointerInput(touch) {
        awaitEachGesture {
            val first = awaitPointerEvent(PointerEventPass.Initial)
                .changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
            touch.at = first.position
            touch.down = true
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val still = event.changes.firstOrNull { it.pressed } ?: break
                touch.at = still.position
            }
            touch.down = false
        }
    }
    if (!swell) return tracked
    return tracked.graphicsLayer {
        val p = press()
        if (p == 0f || size.width <= 0f || size.height <= 0f) return@graphicsLayer
        scaleX = 1f + minOf(0.045f, 7.dp.toPx() / size.width) * p
        scaleY = 1f + minOf(0.045f, 4.dp.toPx() / size.height) * p
        val at = touch.at
        if (at.isSpecified) {
            transformOrigin = TransformOrigin(
                1f - (at.x / size.width).coerceIn(0f, 1f),
                1f - (at.y / size.height).coerceIn(0f, 1f),
            )
        }
    }
}

private fun DrawScope.touchLight(touch: LiquidTouch, press: Float, dark: Boolean) {
    val at = touch.at
    val strength = press.coerceIn(0f, 1f)
    if (strength < 0.01f || at.isUnspecified) return
    drawRect(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = (if (dark) 0.26f else 0.44f) * strength),
            1f to Color.Transparent,
            center = at,
            radius = maxOf(size.width, size.height) * 0.62f,
        ),
    )
}

/**
 * OpenTune-matched glass surface:
 * - On Android 13+ with Liquid Glass or Frosted and blur enabled: uses `com.kyant.backdrop`
 *   with real edge lens refraction, vibrancy/saturation lift, specular rim, and outer shadow.
 * - Light mode optimization: uses a clean luminous film, dark hairline outer edge so glass stays
 *   crisp over light surfaces, and skips expensive chromatic aberration / inner shadows when
 *   `appearance.lightGlass` is enabled.
 * - On older Android or when `LayerBackdrop` is not provided: uses Haze with `Fixed(0.5f)` scale
 *   or solid tonal elevation when blur is reduced.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    appearance: Appearance,
    tintOverride: Color? = null,
    touchResponse: Boolean = true,
    swell: Boolean = true,
    elevatedShadow: Boolean = false,
): Modifier {
    val palette = LocalUiPalette.current
    val dark = palette.isDark
    val backdrop = LocalLayerBackdrop.current
    val haze = LocalHazeState.current
    val glassOn = !appearance.reduceBlur && appearance.glass != "Solid"
    val isLiquid = appearance.glass == "Liquid Glass"
    val lite = appearance.lightGlass || GlassPerformance.autoLite
    val canBackdrop = backdrop != null && glassOn && backdropBlurSupported
    val canLens = canBackdrop && liquidGlassSupported

    if (canBackdrop) {
        DisposableEffect(Unit) {
            GlassPerformance.glassShowing++
            onDispose { GlassPerformance.glassShowing-- }
        }
    }

    val touch = remember { LiquidTouch() }
    val live = canLens && !lite && !appearance.reduceMotion && touchResponse
    val press by animateFloatAsState(
        if (live && touch.down) 1f else 0f,
        spring(dampingRatio = 0.52f, stiffness = 340f),
        label = "liquid-press",
    )
    val base = if (live) this.liquidTouch(touch, swell) { press } else this

    val outerShadow = if (elevatedShadow) {
        Modifier.shadow(
            elevation = if (dark) 16.dp else 12.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (dark) 0.36f else 0.14f),
            spotColor = Color.Black.copy(alpha = if (dark) 0.44f else 0.18f),
        )
    } else {
        Modifier
    }

    if (canLens && isLiquid) {
        // Clear Liquid Glass (OpenTune web/clear lens): light blur + crisp lens refraction + vibrant color lift.
        val film = tintOverride ?: if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.42f)
        val blurDp = if (lite) 4.dp else 6.dp
        val rimBrush = if (dark) {
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.56f),
                0.5f to Color.White.copy(alpha = 0.09f),
                1f to Color.White.copy(alpha = 0.30f),
            )
        } else {
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.96f),
                0.48f to palette.ink.copy(alpha = 0.10f),
                1f to Color.White.copy(alpha = 0.72f),
            )
        }
        return base
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(
                        brightness = if (dark) 0.03f else 0.01f,
                        saturation = if (dark) 1.65f else 1.35f,
                    )
                    blur(blurDp.toPx())
                    val depth = lensDepth(if (lite) 16.dp.toPx() else 22.dp.toPx(), size.minDimension)
                    lens(depth, depth * 2f, depthEffect = true, chromaticAberration = !lite)
                },
                highlight = { Highlight.Default },
                shadow = { Shadow.Default },
                onDrawSurface = {
                    drawRect(film)
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.10f else 0.24f),
                            0.46f to Color.Transparent,
                        ),
                    )
                    touchLight(touch, press, dark)
                },
            )
            .border(1.dp, rimBrush, shape)
            .then(if (!dark) Modifier.border(0.6.dp, palette.ink.copy(alpha = 0.08f), shape) else Modifier)
    }

    if (canLens) {
        // Frosted Liquid Glass (Apple/OpenTune Frosted): deeper blur + vibrancy + curved sheen.
        val film = tintOverride ?: if (dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.48f)
        val blurDp = if (lite) 12.dp else 18.dp
        val rimBrush = if (dark) {
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.58f),
                0.45f to Color.White.copy(alpha = 0.14f),
                1f to Color.White.copy(alpha = 0.42f),
            )
        } else {
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.94f),
                0.48f to palette.ink.copy(alpha = 0.11f),
                1f to Color.White.copy(alpha = 0.72f),
            )
        }
        return base
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurDp.toPx())
                    val depth = lensDepth(if (lite) 20.dp.toPx() else 28.dp.toPx(), size.minDimension)
                    lens(depth, 56.dp.toPx() * depth / 28.dp.toPx(), depthEffect = true, chromaticAberration = !lite)
                },
                highlight = { Highlight.Default },
                shadow = { Shadow.Default },
                innerShadow = if (lite) null else ({ InnerShadow.Default }),
                onDrawSurface = {
                    drawRect(film)
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.10f else 0.22f),
                            0.5f to Color.Transparent,
                        ),
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0.72f to Color.Transparent,
                            1f to Color.White.copy(alpha = if (dark) 0.06f else 0.14f),
                        ),
                    )
                    touchLight(touch, press, dark)
                },
            )
            .border(1.dp, rimBrush, shape)
            .then(if (!dark) Modifier.border(0.6.dp, palette.ink.copy(alpha = 0.08f), shape) else Modifier)
    }

    if (canBackdrop) {
        // Android 12 RenderEffect blur fallback
        val blurDp = if (lite) 10.dp else 18.dp
        val film = tintOverride ?: if (dark) Color.Black.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.62f)
        return base
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(saturation = if (dark) 1.8f else 1.25f)
                    blur(blurDp.toPx())
                },
                shadow = { Shadow.Default },
                onDrawSurface = { drawRect(film) },
            )
            .border(0.8.dp, palette.ink.copy(alpha = if (dark) 0.14f else 0.10f), shape)
    }

    // Haze fallback or Solid surface
    val clipped = base.then(outerShadow).clip(shape)
    val edgeColor = palette.ink.copy(alpha = if (dark) 0.12f else 0.10f)
    if (haze == null || !glassOn) {
        val solidColor = when {
            tintOverride != null && tintOverride.alpha >= 1f -> tintOverride
            tintOverride != null -> lerp(palette.raised, tintOverride.copy(alpha = 1f), tintOverride.alpha)
            else -> palette.raised
        }
        return clipped
            .background(solidColor)
            .border(0.8.dp, edgeColor, shape)
    }

    val hazeTint = tintOverride ?: if (dark) {
        Color.Black.copy(alpha = if (isLiquid) 0.22f else 0.34f)
    } else {
        Color.White.copy(alpha = if (isLiquid) 0.66f else 0.78f)
    }
    val hazeBlur = when {
        lite -> 8.dp
        isLiquid -> 10.dp
        else -> 18.dp
    }
    return clipped
        .hazeEffect(
            state = haze,
            style = HazeStyle(
                backgroundColor = palette.canvas,
                tint = HazeTint(hazeTint),
                blurRadius = hazeBlur,
                noiseFactor = 0f,
            ),
        ) {
            inputScale = HazeInputScale.Fixed(0.5f)
        }
        .border(0.8.dp, edgeColor, shape)
}

@Composable
internal fun GlassPanel(
    appearance: Appearance,
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    tintOverride: Color? = null,
    touchResponse: Boolean = true,
    elevatedShadow: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.glassSurface(
            shape = RoundedCornerShape(radius),
            appearance = appearance,
            tintOverride = tintOverride,
            touchResponse = touchResponse,
            elevatedShadow = elevatedShadow,
        ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
internal fun GlassIcon(
    appearance: Appearance,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = Ink,
) {
    Box(
        modifier
            .size(size)
            .glassSurface(
                shape = CircleShape,
                appearance = appearance,
                touchResponse = true,
                elevatedShadow = false,
            )
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

/**
 * OpenTune-matched top-right grouped glass pill (`48.dp` tall capsule with `2.dp` end padding),
 * holding the page actions alongside the account avatar button.
 */
@Composable
internal fun GlassPill(
    appearance: Appearance,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .height(48.dp)
            .glassSurface(
                shape = CircleShape,
                appearance = appearance,
                touchResponse = true,
                swell = false,
                elevatedShadow = true,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun GlassPillAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Ink,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun AccountPillAvatar(
    account: AuthAccount?,
    accent: Color,
    font: FontFamily,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (account != null) accent else CardRaised)
            .border(1.dp, if (account != null) accent else Outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (account != null) {
            TextLabel(
                text = account.name.take(1).uppercase(),
                size = 15.sp,
                color = onAccent(accent),
                weight = FontWeight.Bold,
                font = font,
            )
        } else {
            Icon(Icons.Rounded.Person, "Account", tint = Ink, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
internal fun FloatingBackButton(
    appearance: Appearance,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassIcon(
        appearance = appearance,
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        label = "Back",
        onClick = onBack,
        modifier = modifier,
        size = 48.dp,
    )
}

/** Progressive blur + soft fade under the status bar when `appearance.frostedEdge` is on. */
@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun TopEdgeFrost(appearance: Appearance, modifier: Modifier = Modifier) {
    if (!appearance.frostedEdge) return
    val haze = LocalHazeState.current
    val canvas = Canvas
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val height = (statusTop + 34.dp).coerceAtLeast(0.dp)
    val glassOn = !appearance.reduceBlur && appearance.glass != "Solid"
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (haze == null || !glassOn) {
                    Modifier
                } else {
                    Modifier.hazeEffect(haze) {
                        backgroundColor = canvas
                        tints = emptyList()
                        blurRadius = if (appearance.lightGlass || GlassPerformance.autoLite) 10.dp else 20.dp
                        noiseFactor = 0f
                        inputScale = HazeInputScale.Fixed(0.5f)
                        progressive = HazeProgressive.verticalGradient(
                            easing = EaseOutCubic,
                            startIntensity = 1f,
                            endIntensity = 0f,
                        )
                    }
                },
            )
            .background(
                Brush.verticalGradient(
                    0f to canvas.copy(alpha = 0.72f),
                    0.55f to canvas.copy(alpha = 0.30f),
                    1f to canvas.copy(alpha = 0f),
                ),
            ),
    )
}

/** Optional solid bar backing behind system status and navigation bars when `appearance.solidBars` is on. */
@Composable
internal fun BoxScope.SystemBarBackdrops(appearance: Appearance) {
    if (!appearance.solidBars) return
    val barColor = Canvas.copy(alpha = 0.94f)
    val topHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (topHeight > 0.dp) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topHeight)
                .background(barColor),
        )
    }
    if (bottomHeight > 0.dp) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomHeight)
                .background(barColor),
        )
    }
}

/** Raised glass lens source over the dock, matching OpenTune's `LensSource` + `raisedLens`. */
internal class LensSource internal constructor(
    internal val layer: LayerBackdrop,
    internal val combined: Backdrop,
)

@Composable
internal fun rememberLensSource(appearance: Appearance): LensSource? {
    val page = LocalLayerBackdrop.current
    if (page == null || !liquidGlassSupported || appearance.reduceBlur || appearance.glass == "Solid" || appearance.lightGlass || GlassPerformance.autoLite) {
        return null
    }
    val layer = rememberLayerBackdrop()
    val combined = rememberCombinedBackdrop(page, layer)
    return remember(layer, combined) { LensSource(layer, combined) }
}

internal fun Modifier.dockLensSource(source: LensSource?): Modifier =
    if (source == null) this else this.layerBackdrop(source.layer)

internal fun Modifier.raisedDockLens(source: LensSource?, shape: Shape, dark: Boolean): Modifier =
    if (source != null) {
        this.drawBackdrop(
            backdrop = source.combined,
            shape = { shape },
            effects = {
                val d = size.minDimension
                lens(d * 0.24f, d * 0.55f, depthEffect = true, chromaticAberration = true)
            },
            highlight = { Highlight.Default },
            onDrawSurface = {
                drawRect(Color.White.copy(alpha = if (dark) 0.03f else 0.12f))
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (dark) 0.10f else 0.22f),
                        0.45f to Color.Transparent,
                    ),
                )
            },
        )
    } else {
        this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.12f else 0.45f),
                        Color.White.copy(alpha = if (dark) 0.02f else 0.15f),
                        Color.White.copy(alpha = if (dark) 0.06f else 0.25f),
                    ),
                ),
            )
    }
