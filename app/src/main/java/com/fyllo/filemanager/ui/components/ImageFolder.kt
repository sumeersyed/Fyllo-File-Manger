package com.fyllo.filemanager.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fyllo.filemanager.ui.theme.LocalEInkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

data class FolderImage(
    val id: String,
    val model: Any,
    val label: String
)

private val MEDIA_PREVIEW_EXTENSIONS = setOf(
    "jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp",
    "mp4", "mkv", "mov", "webm"
)

/**
 * Loads up to [limit] preview image/video URIs from a directory on [Dispatchers.IO].
 */
@Composable
fun rememberFolderPreviewImages(
    folderPath: String,
    limit: Int = 3
): List<FolderImage> {
    var images by remember(folderPath) { mutableStateOf<List<FolderImage>>(emptyList()) }
    LaunchedEffect(folderPath) {
        if (folderPath.isBlank()) {
            images = emptyList()
            return@LaunchedEffect
        }
        images = withContext(Dispatchers.IO) {
            try {
                val dir = File(folderPath)
                if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
                val files = dir.listFiles() ?: return@withContext emptyList()
                files.asSequence()
                    .filter { it.isFile && it.extension.lowercase() in MEDIA_PREVIEW_EXTENSIONS }
                    .sortedByDescending { it.lastModified() }
                    .take(limit)
                    .map { file ->
                        FolderImage(
                            id = file.absolutePath,
                            model = Uri.fromFile(file),
                            label = file.name
                        )
                    }
                    .toList()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
    return images
}

/**
 * Exact normalized SVG path for the back tab plate of the folder:
 * M0,.24 Q0,.14 .07,.14 H.44 Q.48,.14 .51,.09 L.56,.03 Q.59,0 .64,0 H.93 Q1,0 1,.1 V.9 Q1,1 .93,1 H.07 Q0,1 0,.9 Z
 */
val FolderBackShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0.24f * h)
            quadraticBezierTo(0f, 0.14f * h, 0.07f * w, 0.14f * h)
            lineTo(0.44f * w, 0.14f * h)
            quadraticBezierTo(0.48f * w, 0.14f * h, 0.51f * w, 0.09f * h)
            lineTo(0.56f * w, 0.03f * h)
            quadraticBezierTo(0.59f * w, 0f, 0.64f * w, 0f)
            lineTo(0.93f * w, 0f)
            quadraticBezierTo(1f * w, 0f, 1f * w, 0.1f * h)
            lineTo(1f * w, 0.9f * h)
            quadraticBezierTo(1f * w, 1f * h, 0.93f * w, 1f * h)
            lineTo(0.07f * w, 1f * h)
            quadraticBezierTo(0f, 1f * h, 0f, 0.9f * h)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Exact normalized SVG path for the translucent front flap of the folder:
 * M0,.1 Q0,0 .07,0 H.35 Q.39,0 .42,.04 L.48,.12 Q.51,.16 .56,.16 H.93 Q1,.16 1,.26 V.9 Q1,1 .93,1 H.07 Q0,1 0,.9 Z
 */
val FolderFrontShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0.1f * h)
            quadraticBezierTo(0f, 0f, 0.07f * w, 0f)
            lineTo(0.35f * w, 0f)
            quadraticBezierTo(0.39f * w, 0f, 0.42f * w, 0.04f * h)
            lineTo(0.48f * w, 0.12f * h)
            quadraticBezierTo(0.51f * w, 0.16f * h, 0.56f * w, 0.16f * h)
            lineTo(0.93f * w, 0.16f * h)
            quadraticBezierTo(1f * w, 0.16f * h, 1f * w, 0.26f * h)
            lineTo(1f * w, 0.9f * h)
            quadraticBezierTo(1f * w, 1f * h, 0.93f * w, 1f * h)
            lineTo(0.07f * w, 1f * h)
            quadraticBezierTo(0f, 1f * h, 0f, 0.9f * h)
            close()
        }
        return Outline.Generic(path)
    }
}

private val FolderSpring = spring<Float>(
    stiffness = 280f,
    dampingRatio = 0.72f
)

private val FolderDpSpring = spring<Dp>(
    stiffness = 280f,
    dampingRatio = 0.72f
)

/**
 * Compact translucent tab-shaped folder icon for list rows, search results, and cleanup items.
 */
@Composable
fun ImageFolderIcon(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    folderPath: String = "",
    dark: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val isEInk = LocalEInkMode.current
    val previews = rememberFolderPreviewImages(folderPath, limit = 2)
    val context = LocalContext.current

    val backColor = when {
        isEInk -> MaterialTheme.colorScheme.surfaceVariant
        dark -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        else -> tint.copy(alpha = 0.28f)
    }
    val frontBrush = when {
        isEInk -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
        dark -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                tint.copy(alpha = 0.52f),
                tint.copy(alpha = 0.24f)
            )
        )
    }

    val backHeight = size * 0.86f
    val frontHeight = size * 0.74f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Back tab plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(backHeight)
                .clip(FolderBackShape)
                .background(backColor)
                .border(
                    width = 0.6.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    shape = FolderBackShape
                )
        )

        // Tucked preview sheets / thumbnails inside the folder
        val cardCount = if (previews.isNotEmpty()) previews.size else 2
        for (i in 0 until cardCount) {
            val offsetRatio = if (cardCount > 1) i.toFloat() / (cardCount - 1) - 0.5f else 0f
            val yLift = (i * 2.5f + 5f).dp
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(size * 0.56f)
                    .offset(y = -yLift)
                    .graphicsLayer {
                        rotationZ = offsetRatio * 4f
                    }
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    .border(
                        width = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(4.dp)
                    )
            ) {
                if (i < previews.size) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(previews[i].model)
                            .size(96)
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Translucent front flap
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(frontHeight)
                .clip(FolderFrontShape)
                .background(frontBrush)
                .border(
                    width = 0.75.dp,
                    color = if (isEInk) MaterialTheme.colorScheme.outline else Color.White.copy(alpha = 0.45f),
                    shape = FolderFrontShape
                )
        )
    }
}

/**
 * Full interactive translucent tab-shaped folder card with sliding preview images,
 * spring physics, and front-flap tilt. Designed for grid views across the app.
 */
@Composable
fun ImageFolder(
    label: String,
    itemCount: Int,
    subtitle: String,
    folderPath: String = "",
    images: List<FolderImage>? = null,
    dark: Boolean = false,
    archive: Boolean = false,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: () -> Unit,
    onHold2s: () -> Unit = {},
    onOptionsClick: (() -> Unit)? = null,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isEInk = LocalEInkMode.current

    val loadedImages = if (images == null) rememberFolderPreviewImages(folderPath, limit = 3) else emptyList()
    val folderImages = images ?: loadedImages

    var isPressed by remember { mutableStateOf(false) }
    var pinned by remember { mutableStateOf(false) }
    var selectedImageId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            delay(2000)
            onHold2s()
        }
    }

    val open = isPressed || pinned

    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val fgColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    val backColor = when {
        isEInk -> MaterialTheme.colorScheme.surface
        dark -> fgColor.copy(alpha = 0.35f)
        else -> cardBg.copy(alpha = 0.72f)
    }

    val frontBrush = when {
        isEInk -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
        dark -> Brush.linearGradient(
            listOf(
                fgColor.copy(alpha = 0.65f),
                fgColor.copy(alpha = 0.86f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                cardBg.copy(alpha = 0.56f),
                cardBg.copy(alpha = 0.26f)
            )
        )
    }

    val flapRotateX by animateFloatAsState(
        targetValue = if (pinned) -26f else if (open) -14f else 0f,
        animationSpec = FolderSpring,
        label = "flapRotateX"
    )
    val flapTranslateY by animateDpAsState(
        targetValue = if (open) 4.dp else 0.dp,
        animationSpec = FolderDpSpring,
        label = "flapTranslateY"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isSelected) primaryColor.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .border(
                width = if (isSelected) 2.dp else if (isEInk) 1.dp else 0.dp,
                color = if (isSelected) primaryColor else if (isEInk) MaterialTheme.colorScheme.outline else Color.Transparent,
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(isSelectionMode, onClick) {
                awaitEachGesture {
                    awaitFirstDown()
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    isPressed = false
                    if (up != null) {
                        onClick()
                    }
                }
            }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top utility bar (selection checkbox + options menu)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = null,
                    colors = if (isEInk) CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.onBackground,
                        checkmarkColor = MaterialTheme.colorScheme.background
                    ) else CheckboxDefaults.colors(),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Spacer(modifier = Modifier.size(22.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onInfoClick != null) {
                    IconButton(onClick = onInfoClick, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Folder Info",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (onOptionsClick != null) {
                    IconButton(onClick = onOptionsClick, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (onInfoClick == null) {
                    Spacer(modifier = Modifier.size(24.dp))
                }
            }
        }

        // Translucent Tab-Shaped Folder Stack
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Back tab plate
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
                    .height(112.dp)
                    .shadow(
                        elevation = if (isEInk) 0.dp else 6.dp,
                        shape = FolderBackShape,
                        ambientColor = fgColor.copy(alpha = 0.14f),
                        spotColor = fgColor.copy(alpha = 0.14f)
                    )
                    .clip(FolderBackShape)
                    .background(backColor)
                    .border(
                        width = 1.dp,
                        color = if (isEInk) MaterialTheme.colorScheme.outline else Color.White.copy(alpha = 0.32f),
                        shape = FolderBackShape
                    )
            )

            // Sliding preview cards (real images when present, or sleek placeholder sheets)
            val displayCount = if (folderImages.isNotEmpty()) folderImages.size else 2
            for (i in 0 until displayCount) {
                val offset = if (displayCount > 1) i.toFloat() / (displayCount - 1) - 0.5f else 0f
                val image = folderImages.getOrNull(i)
                val active = image != null && selectedImageId == image.id

                val targetX by animateDpAsState(
                    targetValue = when {
                        pinned -> (offset * 46f).dp
                        open -> (offset * 8f).dp
                        else -> 0.dp
                    },
                    animationSpec = FolderDpSpring,
                    label = "cardX_$i"
                )
                val targetY by animateDpAsState(
                    targetValue = when {
                        pinned -> if (active) (-72).dp else (-58f + abs(offset) * 14f).dp
                        active -> (-42).dp
                        open -> (-20f - i * 8f).dp
                        else -> (-i * (if (archive) 3f else 6f) - 14f).dp
                    },
                    animationSpec = FolderDpSpring,
                    label = "cardY_$i"
                )
                val targetRotate by animateFloatAsState(
                    targetValue = when {
                        pinned && active -> 0f
                        pinned -> offset * 14f
                        active -> 0f
                        open -> offset * 7f
                        else -> offset * 2.5f
                    },
                    animationSpec = FolderSpring,
                    label = "cardRot_$i"
                )
                val targetScale by animateFloatAsState(
                    targetValue = when {
                        pinned -> if (active) 1.08f else 1f
                        active -> 1.03f
                        else -> 1f
                    },
                    animationSpec = FolderSpring,
                    label = "cardScale_$i"
                )

                Box(
                    modifier = Modifier
                        .zIndex((i + 1).toFloat())
                        .fillMaxWidth(0.82f)
                        .height(82.dp)
                        .offset(x = targetX, y = targetY)
                        .graphicsLayer {
                            rotationZ = targetRotate
                            scaleX = targetScale
                            scaleY = targetScale
                        }
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 0.8.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .then(
                            if (image != null) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    pinned = true
                                    selectedImageId = if (active) null else image.id
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (image != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(image.model)
                                .size(240)
                                .crossfade(true)
                                .build(),
                            contentDescription = image.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        )
                                    )
                                )
                        )
                    }
                }
            }

            // Frosted translucent front flap
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
                    .height(94.dp)
                    .graphicsLayer {
                        rotationX = flapRotateX
                        translationY = with(density) { flapTranslateY.toPx() }
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        cameraDistance = 12f * density.density
                    }
                    .clip(FolderFrontShape)
                    .background(frontBrush)
                    .then(
                        if (!isEInk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(0.dp)
                        } else {
                            Modifier
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (isEInk) MaterialTheme.colorScheme.outline else Color.White.copy(alpha = 0.42f),
                        shape = FolderFrontShape
                    )
            )

            // Front label, item count & action pill
            Row(
                modifier = Modifier
                    .zIndex(20f)
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
                    .height(74.dp)
                    .graphicsLayer {
                        translationY = with(density) { flapTranslateY.toPx() }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = label,
                        color = if (dark) onPrimaryColor else fgColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = (if (dark) onPrimaryColor else fgColor).copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Action pill (+ / ... / X) to toggle fan-out preview
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (archive) {
                                Modifier
                                    .background(cardBg.copy(alpha = 0.35f))
                                    .border(
                                        width = 1.dp,
                                        color = fgColor.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                            } else {
                                Modifier
                                    .shadow(3.dp, RoundedCornerShape(8.dp))
                                    .background(primaryColor)
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            pinned = !pinned
                            if (!pinned) selectedImageId = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            pinned -> Icons.Default.Close
                            archive -> Icons.Default.MoreHoriz
                            else -> Icons.Default.Add
                        },
                        contentDescription = if (pinned) "Close $label preview" else "Preview $label folder",
                        tint = if (archive) (if (dark) onPrimaryColor else fgColor) else onPrimaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Selected preview label at bottom
            val selectedLabel = selectedImageId?.let { id -> folderImages.find { it.id == id }?.label }
            if (selectedLabel != null) {
                Text(
                    text = selectedLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .alpha(0.9f)
                )
            }
        }
    }
}
