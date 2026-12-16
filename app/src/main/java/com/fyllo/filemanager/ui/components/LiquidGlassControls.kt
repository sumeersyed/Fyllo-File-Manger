package com.fyllo.filemanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyllo.filemanager.ui.theme.LocalLiquidGlassConfig

/**
 * Custom Liquid Glass Switch matching Screenshot 2.
 * Pill track with vibrant gradient background (amber/green/primary) and directional chevron,
 * with a convex circular liquid glass lens thumb that reveals the color underneath
 * with specular rim and reflection.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFFE65100), // Sunset Amber / Green accent
    inactiveColor: Color = Color(0xFF334155),
    checkedIcon: ImageVector? = null,
    uncheckedIcon: ImageVector? = null,
    width: Dp = 52.dp,
    height: Dp = 30.dp
) {
    val trackPadding = 2.dp
    val thumbSize = height - (trackPadding * 2) // Perfectly nestled inside pill track with 2dp breathing room
    val maxOffset = width - height

    val thumbOffsetAnim = remember { Animatable(if (checked) 1f else 0f) }

    LaunchedEffect(checked) {
        thumbOffsetAnim.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
    }

    val trackShape = RoundedCornerShape(100)

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(trackShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        // Track Pill
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (checked) {
                        Brush.horizontalGradient(
                            listOf(
                                activeColor,
                                activeColor.copy(alpha = 0.92f)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                inactiveColor,
                                inactiveColor.copy(alpha = 0.88f)
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.40f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    ),
                    shape = trackShape
                )
        ) {
            // Directional Chevron indicator inside the track (Screenshot 2)
            if (checked) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier
                        .padding(start = 7.dp)
                        .size(13.dp)
                        .align(Alignment.CenterStart)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier
                        .padding(end = 7.dp)
                        .size(13.dp)
                        .align(Alignment.CenterEnd)
                )
            }
        }

        // Circular Liquid Glass Thumb Lens (Screenshot 2)
        val currentOffset = trackPadding + (maxOffset * thumbOffsetAnim.value)
        Box(
            modifier = Modifier
                .offset(x = currentOffset)
                .size(thumbSize)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    spotColor = Color.Black.copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                // Frosted lens base with glass translucency
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.12f)
                        ),
                        center = Offset(thumbSize.value * 0.4f, thumbSize.value * 0.35f)
                    )
                )
                // Top-light specular convex dome reflection (Screenshot 2)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.75f),
                            Color.White.copy(alpha = 0.15f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.30f)
                        )
                    )
                )
                // Specular rim border
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            Color.White.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.80f),
                            Color.White.copy(alpha = 0.20f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Inner icon if provided
            if (checked && checkedIcon != null) {
                Icon(
                    imageVector = checkedIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(15.dp)
                )
            } else if (!checked && uncheckedIcon != null) {
                Icon(
                    imageVector = uncheckedIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
