package com.fyllo.filemanager.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

import android.content.Intent
import androidx.compose.material.icons.filled.OpenInNew
import androidx.core.content.FileProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    uriStr: String,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var pageBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fileName by remember { mutableStateOf("PDF Document") }

    LaunchedEffect(uriStr) {
        withContext(Dispatchers.IO) {
            try {
                val decodedUriStr = try {
                    java.net.URLDecoder.decode(uriStr, "UTF-8")
                } catch (_: Exception) {
                    uriStr
                }
                val uri = if (decodedUriStr.startsWith("/")) {
                    Uri.fromFile(File(decodedUriStr))
                } else {
                    Uri.parse(decodedUriStr)
                }

                val rawPath = uri.path ?: ""
                val rawSegment = uri.lastPathSegment ?: ""
                fileName = File(rawPath).name.ifBlank { rawSegment }.ifBlank { "PDF Document" }

                if (uri.scheme == "content") {
                    context.contentResolver.query(
                        uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            val n = c.getString(0)
                            if (!n.isNullOrBlank()) fileName = n
                        }
                    }
                }

                var pfd: ParcelFileDescriptor? = null

                // 1. Try opening direct PFD
                try {
                    pfd = if (uri.scheme == "content") {
                        context.contentResolver.openFileDescriptor(uri, "r")
                    } else {
                        val file = File(uri.path ?: "")
                        if (file.exists()) {
                            fileName = file.name
                            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                        } else null
                    }
                } catch (_: Exception) {
                    pfd = null
                }

                // 2. If direct PFD fails, copy stream to temp cache file and open
                if (pfd == null) {
                    try {
                        val inputStream = if (uri.scheme == "content") {
                            context.contentResolver.openInputStream(uri)
                        } else {
                            val file = File(uri.path ?: "")
                            if (file.exists()) file.inputStream() else null
                        }

                        if (inputStream != null) {
                            val tempFile = File(context.cacheDir, "temp_view_${System.currentTimeMillis()}.pdf")
                            tempFile.outputStream().use { out ->
                                inputStream.copyTo(out)
                            }
                            inputStream.close()
                            pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                        }
                    } catch (e: Exception) {
                        pfd = null
                    }
                }

                if (pfd != null) {
                    val renderer = PdfRenderer(pfd)
                    val bitmaps = mutableListOf<Bitmap>()
                    val width = context.resources.displayMetrics.widthPixels.coerceAtLeast(720)
                    for (i in 0 until renderer.pageCount) {
                        val page = renderer.openPage(i)
                        val height = ((width.toFloat() / page.width) * page.height).toInt().coerceAtLeast(100)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bitmap)
                        canvas.drawColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bitmap)
                        page.close()
                    }
                    renderer.close()
                    pfd.close()
                    pageBitmaps = bitmaps
                } else {
                    errorMessage = "Could not open PDF file"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to load PDF"
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(fileName, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        try {
                            val decoded = try { java.net.URLDecoder.decode(uriStr, "UTF-8") } catch (_: Exception) { uriStr }
                            val uri = if (decoded.startsWith("/")) Uri.fromFile(File(decoded)) else Uri.parse(decoded)
                            val fileUri = if (uri.scheme == "file") {
                                val file = File(uri.path ?: "")
                                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            } else {
                                uri
                            }
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(fileUri, "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(Intent.createChooser(intent, "Open with"))
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(context, "Cannot open: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open with", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMessage ?: "Error",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = {
                        try {
                            val decoded = try { java.net.URLDecoder.decode(uriStr, "UTF-8") } catch (_: Exception) { uriStr }
                            val uri = if (decoded.startsWith("/")) Uri.fromFile(File(decoded)) else Uri.parse(decoded)
                            val fileUri = if (uri.scheme == "file") {
                                val file = File(uri.path ?: "")
                                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            } else uri
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(fileUri, "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(Intent.createChooser(intent, "Open in PDF App"))
                        } catch (_: Exception) {}
                    }) {
                        Text("Open in external PDF app")
                    }
                }
            } else {
                var scale by remember { mutableStateOf(1f) }
                var offsetX by remember { mutableStateOf(0f) }
                var offsetY by remember { mutableStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                if (scale > 1f) {
                                    offsetX = (offsetX + pan.x * scale).coerceIn(-2000f, 2000f)
                                    offsetY = (offsetY + pan.y * scale).coerceIn(-4000f, 4000f)
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            ),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(pageBitmaps) { index, bitmap ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Page ${index + 1}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${index + 1} / ${pageBitmaps.size}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    if (scale > 1.05f) {
                        FloatingActionButton(
                            onClick = {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(24.dp)
                                .size(48.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text("1x", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
