package com.fyllo.filemanager.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fyllo.filemanager.ui.theme.LiquidGlassConfig

/**
 * Blurred wallpaper backdrop for the Liquid Glass theme.
 * Renders the user-selected wallpaper (bundled asset or custom URI) with
 * dynamic blur, then a neutral dark/light readability overlay.
 * No RGB rainbow colors — pure frosted glass aesthetic.
 */
@Composable
fun LiquidGlassBackdrop(
    config: LiquidGlassConfig,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedBlur by animateFloatAsState(
        targetValue = config.blurRadius.coerceIn(0f, 50f),
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "backdropBlur"
    )

    val context = LocalContext.current

    // Resolve image source: "asset:wallpapers/xxx.jpg", content URI string, or default
    val imageData: Any? = when {
        config.wallpaperPath.startsWith("asset:") -> {
            val assetName = config.wallpaperPath.removePrefix("asset:")
            Uri.parse("file:///android_asset/$assetName")
        }
        config.wallpaperPath.startsWith("content://") || config.wallpaperPath.startsWith("file://") -> {
            Uri.parse(config.wallpaperPath)
        }
        else -> {
            // Default: first bundled wallpaper
            Uri.parse("file:///android_asset/wallpapers/Duo Wallpapers (12).jpg")
        }
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.fillMaxSize().blur(animatedBlur.dp)
    } else {
        Modifier.fillMaxSize()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Base fallback color: deep royal blue / indigo mesh gradient (Screenshot 1)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                Color(0xFF0B1226),
                                Color(0xFF13234A),
                                Color(0xFF091024),
                                Color(0xFF040711)
                            )
                        )
                    } else {
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                Color(0xFFDDE7F5),
                                Color(0xFFBACDE8),
                                Color(0xFFCFDCF0)
                            )
                        )
                    }
                )
        )

        // Wallpaper image with blur
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageData)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = blurModifier
        )

        // Neutral ambient contrast shield — NO RGB, pure dark/light tint
        val overlayAlpha = if (isDark) 0.35f else 0.20f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) Color.Black.copy(alpha = overlayAlpha)
                    else Color.White.copy(alpha = overlayAlpha)
                )
        )
    }
}
