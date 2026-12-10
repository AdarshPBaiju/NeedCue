package com.shoppingassistant.app

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private val StepGlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
internal fun OnboardingPage(
    step: Int,
    accent: Color,
    font: FontFamily,
    reduceMotion: Boolean,
    appearance: Appearance,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onSignIn: () -> Unit,
) {
    val titles = listOf(
        "Make every shop simpler",
        "Capture ideas in one tap",
        "Keep every trip in reach",
    )
    val details = listOf(
        "Plan groceries, track pantry staples, and stay organized without the clutter.",
        "Drop anything into Quick Inbox right away and fill in amounts whenever you want.",
        "Save your favourite stores and share household lists locally on your device.",
    )
    val artworks = listOf(
        R.drawable.onboarding_plan,
        R.drawable.onboarding_quick_add,
        R.drawable.onboarding_household,
    )

    val haze = rememberHazeState()
    val backdrop = rememberLayerBackdrop()
    val glassOn = !appearance.reduceBlur && appearance.glass != "Solid"

    Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0C))) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (glassOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.layerBackdrop(backdrop) else Modifier)
                .hazeSource(haze),
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val ms = if (reduceMotion) 100 else 460
                    fadeIn(tween(ms, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(ms, easing = FastOutSlowInEasing))
                },
                label = "onboarding-artwork",
            ) { page ->
                Image(
                    painter = painterResource(artworks[page.coerceIn(0, artworks.lastIndex)]),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.54f),
                            0.25f to Color.Black.copy(alpha = 0.14f),
                            0.52f to Color.Black.copy(alpha = 0.20f),
                            0.74f to Color.Black.copy(alpha = 0.62f),
                            1f to Color.Black.copy(alpha = 0.90f),
                        ),
                    ),
            )
        }

        CompositionLocalProvider(
            LocalHazeState provides haze.takeIf { glassOn },
            LocalLayerBackdrop provides backdrop.takeIf { glassOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accent.copy(alpha = 0.20f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.needcue_mark), null, tint = accent, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    TextLabel("NeedCue", 15.sp, Color.White, FontWeight.SemiBold, Modifier.weight(1f), font = font, maxLines = 1)
                    GlassPill(appearance) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onSkip)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            TextLabel("Skip", 13.sp, Color.White, FontWeight.SemiBold, font = font)
                        }
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 148.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(110)) togetherWith fadeOut(tween(100))
                                } else {
                                    val forward = targetState > initialState
                                    val enterOffset = { w: Int -> if (forward) w / 5 else -w / 5 }
                                    val exitOffset = { w: Int -> if (forward) -w / 6 else w / 6 }
                                    (fadeIn(tween(260, delayMillis = 40, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(340, easing = StepGlideEasing), initialOffsetX = enterOffset)) togetherWith
                                        (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing), targetOffsetX = exitOffset))
                                }
                            },
                            label = "onboarding-copy",
                        ) { page ->
                            val idx = page.coerceIn(0, titles.lastIndex)
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.width(34.dp).height(3.dp).clip(CircleShape).background(accent))
                                TextLabel(titles[idx], 34.sp, Color.White, FontWeight.SemiBold, font = font, lineHeight = 39.sp)
                                TextLabel(details[idx], 16.sp, Color.White.copy(alpha = 0.80f), font = font, lineHeight = 23.sp)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(3) { index ->
                                val active = step == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 24.dp else 7.dp,
                                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 420f),
                                    label = "step-dot-w",
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (index <= step) accent else Color.White.copy(alpha = 0.34f),
                                    animationSpec = if (reduceMotion) snap() else tween(220),
                                    label = "step-dot-c",
                                )
                                Box(Modifier.width(dotWidth.coerceAtLeast(7.dp)).height(7.dp).clip(CircleShape).background(dotColor))
                            }
                        }
                        TextLabel("${step + 1} of 3", 12.sp, Color.White.copy(alpha = 0.70f), font = font)
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedVisibility(
                            visible = step > 0,
                            enter = if (reduceMotion) fadeIn(tween(80)) else fadeIn(tween(220)) + expandHorizontally(tween(260, easing = StepGlideEasing)),
                            exit = if (reduceMotion) fadeOut(tween(80)) else fadeOut(tween(150)) + shrinkHorizontally(tween(220, easing = FastOutSlowInEasing)),
                        ) {
                            Row {
                                Box(
                                    Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                        .clickable(onClick = onBack),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                        }

                        Box(
                            Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .clickable(onClick = onNext),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextLabel(
                                    if (step == 2) "Start shopping" else "Continue",
                                    16.sp,
                                    onAccent(accent),
                                    FontWeight.SemiBold,
                                    font = font,
                                )
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = onAccent(accent),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = step == 2,
                            enter = if (reduceMotion) fadeIn(tween(80)) else fadeIn(tween(220)) + expandHorizontally(tween(260, easing = StepGlideEasing)),
                            exit = if (reduceMotion) fadeOut(tween(80)) else fadeOut(tween(150)) + shrinkHorizontally(tween(220)),
                        ) {
                            Row {
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    Modifier
                                        .height(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                        .clickable(onClick = onSignIn)
                                        .padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TextLabel("Sign in", 14.sp, Color.White, FontWeight.SemiBold, font = font)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
