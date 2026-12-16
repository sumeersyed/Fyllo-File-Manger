package com.fyllo.filemanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

object FluidAnimationDefaults {
    val FluidSpringSpec = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 380f
    )

    val FluidBounceSpec = spring<Float>(
        dampingRatio = 0.60f,
        stiffness = 450f
    )
}

/**
 * Applies a staggered fluid pop-in animation to items in an options list or menu.
 * @param index The 0-based position of the item in the list.
 * @param baseDelayMs Milliseconds before starting the staggered sequence.
 * @param stepDelayMs Delay per item.
 */
@Composable
fun Modifier.fluidStaggeredEntrance(
    index: Int,
    baseDelayMs: Long = 40L,
    stepDelayMs: Long = 28L
): Modifier {
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(baseDelayMs + (index * stepDelayMs))
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.65f,
                stiffness = 380f
            )
        )
    }

    val progress = animProgress.value
    return this
        .graphicsLayer {
            alpha = progress.coerceIn(0f, 1f)
            scaleX = 0.88f + (progress * 0.12f)
            scaleY = 0.88f + (progress * 0.12f)
            translationY = (1f - progress) * 36f
        }
}
