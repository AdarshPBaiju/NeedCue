package com.shoppingassistant.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.exp
import kotlin.math.ln

internal object Opening {
    var played = false
    var awaitSplashExit by mutableStateOf(false)
}

internal const val MARK_VIEWPORT = 108f
internal const val MARK_LEFT = 31.32f
internal const val MARK_RIGHT = 76.68f
internal const val MARK_TOP = 31.6545f
internal const val MARK_BOTTOM = 76.3455f

private const val SPLASH_VIEWPORT = 288f
private val OPENING_DARK_FIELD = Color(0xFF0C0C0E)
private val OPENING_LIGHT_FIELD = Color.White
private const val SETTLE_MS = 400L
private const val DIVE_DELAY_MS = 320L
private const val DIVE_MS = 560L
private const val ZOOM = 42f
private val RIM = 2.dp

/** Exact NeedCue polygonal N mark from `ic_launcher_foreground.xml` in a 108x108 viewport. */
internal fun needcueMarkPath(): Path = Path().apply {
    fillType = PathFillType.EvenOdd
    // Left notched piece
    moveTo(31.32f, 38.4786f)
    lineTo(41.6899f, 31.6545f)
    lineTo(62.0283f, 46.7076f)
    lineTo(62.0283f, 58.6163f)
    lineTo(39.2814f, 41.6899f)
    lineTo(39.2814f, 65.6411f)
    lineTo(44.6336f, 61.8276f)
    lineTo(44.6336f, 67.3136f)
    lineTo(31.32f, 76.3455f)
    close()
    // Right diagonal/vertical piece
    moveTo(44.6336f, 50.1196f)
    lineTo(63.9016f, 64.303f)
    lineTo(63.9016f, 40.4188f)
    lineTo(76.68f, 31.6545f)
    lineTo(76.68f, 67.5143f)
    lineTo(63.7009f, 76.3455f)
    lineTo(44.6336f, 61.8276f)
    close()
}

/**
 * Exact NeedCue splash icon vector from `needcue_splash_icon.xml` in a 288x288 viewport,
 * matching the Android 12+ system splash icon pixel-for-pixel at `1.dp.toPx()`.
 */
private fun needcueSplashMarkPath(): Path = Path().apply {
    fillType = PathFillType.EvenOdd
    moveTo(79.2f, 99.6531f)
    lineTo(108.8283f, 80.1558f)
    lineTo(166.9381f, 123.1646f)
    lineTo(166.9381f, 157.1894f)
    lineTo(101.9469f, 108.8283f)
    lineTo(101.9469f, 177.2602f)
    lineTo(117.2389f, 166.3646f)
    lineTo(117.2389f, 182.0389f)
    lineTo(79.2f, 207.8442f)
    close()
    moveTo(117.2389f, 132.9133f)
    lineTo(172.2903f, 173.4372f)
    lineTo(172.2903f, 105.1965f)
    lineTo(208.8f, 80.1558f)
    lineTo(208.8f, 182.6124f)
    lineTo(171.7168f, 207.8442f)
    lineTo(117.2389f, 166.3646f)
    close()
}

/**
 * Single continuous OpenTune-style splash reveal for both Light and Dark modes:
 * Holds exact 1:1 size with Android's system splash until handoff, sweeps a gentle sheen
 * across the N mark while breathing +4%, and smoothly transitions without pausing into
 * the window-cutout dive into the live app.
 */
@Composable
internal fun OpeningReveal(
    isDark: Boolean,
    accent: Color,
    onDive: (Float) -> Unit,
    onDone: () -> Unit,
) {
    val mark = remember { needcueSplashMarkPath() }
    val settle = remember { Animatable(0f) }
    val dive = remember { Animatable(0f) }
    val report by rememberUpdatedState(onDive)
    val finish by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        if (Opening.awaitSplashExit) {
            withTimeoutOrNull(1_200L) {
                snapshotFlow { Opening.awaitSplashExit }.first { !it }
            }
            Opening.awaitSplashExit = false
        }
        coroutineScope {
            val settleJob = launch {
                runFramePhase(settle, SETTLE_MS, CubicBezierEasing(0.22f, 0f, 0.36f, 1f))
            }
            delay(DIVE_DELAY_MS)
            val diveJob = launch {
                runFramePhase(dive, DIVE_MS, CubicBezierEasing(0.45f, 0f, 0.8f, 0.45f)) { report(it) }
            }
            settleJob.join()
            diveJob.join()
        }
        report(1f)
        finish()
    }

    val fieldColor = if (isDark) OPENING_DARK_FIELD else OPENING_LIGHT_FIELD
    val markColor = if (isDark) Color.White else Color.Black
    val sheenColor = if (isDark) Color(0xFFD0D0D6) else Color.White

    Canvas(
        Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val d = dive.value
        val st = settle.value
        val base = 1.dp.toPx()
        val breathe = 1f + 0.04f * st
        val s = base * breathe * exp(ln(ZOOM) * d * d)
        val window = smoothStep(0.02f, 0.28f, d)
        val fade = 1f - smoothStep(0.78f, 1f, d)
        val rimAlpha = fade * smoothStep(0.02f, 0.24f, d)
        val rimMix = smoothStep(0.06f, 0.45f, d)
        val rimColor = lerp(markColor, accent, rimMix * 0.65f)

        drawRect(fieldColor, alpha = fade)
        val rim = Stroke(width = RIM.toPx() / s, join = StrokeJoin.Round)
        translate(center.x - SPLASH_VIEWPORT / 2f * s, center.y - SPLASH_VIEWPORT / 2f * s) {
            scale(s, s, pivot = Offset.Zero) {
                if (window < 1f) {
                    drawPath(mark, markColor, alpha = 1f - window)
                }

                if (st in 0.04f..0.96f && d < 0.08f) {
                    val x = -40f + 368f * st
                    drawPath(
                        mark,
                        Brush.linearGradient(
                            listOf(
                                sheenColor.copy(alpha = 0f),
                                sheenColor.copy(alpha = if (isDark) 0.55f else 0.72f),
                                sheenColor.copy(alpha = 0f),
                            ),
                            start = Offset(x - 42f, 75f),
                            end = Offset(x + 42f, 215f),
                        ),
                        blendMode = BlendMode.SrcAtop,
                    )
                }

                if (window > 0f) {
                    drawPath(mark, Color.Black, alpha = window, blendMode = BlendMode.DstOut)
                }
                if (rimAlpha > 0f) {
                    drawPath(mark, rimColor, alpha = rimAlpha, style = rim)
                }
            }
        }
    }
}

private suspend fun runFramePhase(
    target: Animatable<Float, AnimationVector1D>,
    ms: Long,
    easing: Easing,
    onStep: (Float) -> Unit = {},
) {
    var elapsed = 0f
    var last = withFrameNanos { it }
    while (elapsed < ms) {
        val now = withFrameNanos { it }
        val frameMs = ((now - last) / 1_000_000f).coerceIn(0f, 18f)
        last = now
        elapsed = (elapsed + frameMs).coerceAtMost(ms.toFloat())
        val eased = easing.transform(elapsed / ms.toFloat())
        target.snapTo(eased)
        onStep(eased)
    }
}

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
