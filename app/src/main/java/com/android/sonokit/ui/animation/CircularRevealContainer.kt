package com.android.sonokit.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.hypot

/**
 * Custom Shape that clips content into an expanding circle originating from [centerOffset].
 * When [progress] is 0, the clip area is zero. When [progress] is 1, it covers the entire layout size.
 */
class CircularRevealShape(
    val progress: Float,
    val centerOffset: Offset? = null
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (progress <= 0.001f) {
            return Outline.Rectangle(Rect.Zero)
        }
        if (progress >= 0.999f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }

        // Default origin: Bottom-right FAB location (~85% width, 90% height)
        val center = centerOffset ?: Offset(size.width * 0.85f, size.height * 0.90f)

        // Calculate maximum distance to screen corners from center point
        val maxRadius = hypot(
            maxOf(center.x, size.width - center.x),
            maxOf(center.y, size.height - center.y)
        )
        val currentRadius = maxRadius * progress

        val path = Path().apply {
            addOval(
                Rect(
                    center = center,
                    radius = currentRadius
                )
            )
        }
        return Outline.Generic(path)
    }
}

/**
 * A composable container that executes a Radial/Circular Expansion reveal animation.
 * When [visible] is true, it expands from [originOffset] to cover the screen.
 * When [visible] is false, it contracts smoothly back to [originOffset].
 */
@Composable
fun CircularRevealContainer(
    visible: Boolean,
    onDismissFinished: () -> Unit,
    modifier: Modifier = Modifier,
    originOffset: Offset? = null,
    animationDurationMs: Int = 680,
    content: @Composable () -> Unit
) {
    var isRendered by remember { mutableStateOf(visible) }
    val animProgress = remember { Animatable(if (visible) 1f else 0f) }
    val openEasing = remember { CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f) }
    val closeEasing = remember { CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f) }
    val closeDurationMs = if (animationDurationMs <= 280) animationDurationMs else 280

    LaunchedEffect(visible) {
        if (visible) {
            if (!isRendered) {
                animProgress.snapTo(0f)
                isRendered = true
            }
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = animationDurationMs,
                    easing = openEasing
                )
            )
        } else if (isRendered) {
            animProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = closeDurationMs,
                    easing = closeEasing
                )
            )
            isRendered = false
            onDismissFinished()
        }
    }

    if (isRendered) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    shape = CircularRevealShape(animProgress.value, originOffset)
                }
                .background(MaterialTheme.colorScheme.background)
        ) {
            content()
        }
    }
}
