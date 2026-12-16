package com.fyllo.filemanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyllo.filemanager.ui.theme.LocalEInkMode
import com.fyllo.filemanager.ui.theme.LocalLiquidGlassConfig
import kotlin.math.abs

import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search

enum class DashboardNavTab {
    HOME, FILES, SEARCH, APPS
}

private data class NavItemData(
    val tab: DashboardNavTab,
    val title: String,
    val icon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemData(DashboardNavTab.HOME, "Home", Icons.Outlined.Home),
    NavItemData(DashboardNavTab.FILES, "Files", Icons.Outlined.Folder),
    NavItemData(DashboardNavTab.SEARCH, "Search", Icons.Outlined.Search),
    NavItemData(DashboardNavTab.APPS, "Apps", Icons.Outlined.GridView)
)

/**
 * Centered Floating 3D Liquid Glass Dock matching Screenshot 3 reference.
 * Pure frosted glass — NO RGB rainbow colors.
 * Authentic 3D cylinder optics, specular glare, and vertical beam reflection.
 */
@Composable
fun FloatingBottomDock(
    selectedTab: DashboardNavTab = DashboardNavTab.HOME,
    onTabSelected: (DashboardNavTab) -> Unit,
    onFabClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isEInk = LocalEInkMode.current
    val glassConfig = LocalLiquidGlassConfig.current
    val isLiquidGlass = glassConfig.isEnabled

    val selectedIndex = NAV_ITEMS.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)

    val animatedTabPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 340f),
        label = "liquidLensPosition"
    )

    // Crisp pure white glass specular border
    val glassBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.88f),
            Color.White.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.65f),
            Color.White.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.82f)
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    val normalBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)
        )
    )

    val einkBorder = Brush.linearGradient(
        listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)
    )

    val outerBorderBrush = when {
        isEInk -> einkBorder
        isLiquidGlass -> glassBorder
        else -> normalBorder
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val dockShape = RoundedCornerShape(32.dp)

        // Dock pill: ~318dp wide x 60dp high — exact proportion from Screenshot 3
        Box(
            modifier = Modifier
                .width(318.dp)
                .height(60.dp)
                .shadow(
                    elevation = if (isEInk) 0.dp else 18.dp,
                    shape = dockShape,
                    spotColor = Color(0xFF040B1E).copy(alpha = 0.50f)
                )
                .clip(dockShape)
                .background(
                    when {
                        isEInk -> MaterialTheme.colorScheme.surface
                        isLiquidGlass -> Color(0xFF09132E).copy(alpha = glassConfig.opacity.coerceIn(0f, 1f))
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    }
                )
                // 3D Cylindrical top and bottom specular glare (Screenshot 1)
                .then(
                    if (isLiquidGlass) Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f)
                            )
                        )
                    ) else Modifier
                )
                .border(width = if (isLiquidGlass) 1.3.dp else 1.dp, brush = outerBorderBrush, shape = dockShape)
        ) {
            if (isLiquidGlass) {
                // Left-cap subtle inner meniscus glow (Screenshot 3)
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .align(Alignment.CenterStart)
                        .offset(x = (-8).dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Center-right vertical specular light band reflection (Screenshot 3)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(52.dp)
                        .align(Alignment.Center)
                        .offset(x = 18.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.10f),
                                    Color.White.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Right-cap convex bubble meniscus highlight (Screenshot 3)
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(topEnd = 30.dp, bottomEnd = 30.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    Color(0xFF8B9FFF).copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(140f, 60f)
                            )
                        )
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val totalWidth = maxWidth
                val itemWidth = totalWidth / NAV_ITEMS.size

                val bubbleOffset = itemWidth * animatedTabPosition

                // Active tab soft fluid ambient glow (NO hard borders, NO dark circle — exact Screenshot 3)
                if (isLiquidGlass) {
                    Box(
                        modifier = Modifier
                            .offset(x = bubbleOffset)
                            .width(itemWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp, vertical = 5.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.20f),
                                        Color.White.copy(alpha = 0.06f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // Tab icons + labels
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NAV_ITEMS.forEachIndexed { index, item ->
                        val isSelected = selectedIndex == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onTabSelected(item.tab) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = when {
                                        isEInk -> MaterialTheme.colorScheme.onBackground
                                        isSelected -> Color.White
                                        isLiquidGlass -> Color.White.copy(alpha = 0.72f)
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.title,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        isEInk -> MaterialTheme.colorScheme.onBackground
                                        isSelected -> Color.White
                                        isLiquidGlass -> Color.White.copy(alpha = 0.72f)
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
