package com.fyllo.filemanager.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextViewerScreen(
    uriStr: String,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var textContent by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fileName by remember { mutableStateOf("Text Document") }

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

                // Resolve filename: try URI path, then ContentResolver display name
                val rawPath = uri.path ?: ""
                val rawSegment = uri.lastPathSegment ?: ""
                fileName = File(rawPath).name.ifBlank { rawSegment }.ifBlank { "Document" }

                // Resolve MIME type from ContentResolver (for ACTION_VIEW content URIs)
                val mimeType = if (uri.scheme == "content") {
                    context.contentResolver.getType(uri) ?: ""
                } else ""

                // Also check display name from ContentResolver for content:// URIs
                if (uri.scheme == "content" && (fileName.isBlank() || !fileName.contains('.'))) {
                    context.contentResolver.query(
                        uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            val n = c.getString(0)
                            if (!n.isNullOrBlank()) fileName = n
                        }
                    }
                }

                val ext = fileName.substringAfterLast('.', "").lowercase()

                // Detect docx/doc by MIME or extension
                val isDocxFile = ext == "docx" ||
                    mimeType.contains("wordprocessingml") ||
                    mimeType.contains("openxmlformats") && mimeType.contains("word")
                val isDocFile = (ext == "doc" || mimeType == "application/msword") && !isDocxFile
                val isOdt = ext == "odt" || mimeType.contains("opendocument.text")
                val isSpreadsheet = ext in listOf("xlsx", "ods") || mimeType.contains("spreadsheetml")
                val isPresentation = ext in listOf("pptx", "odp") || mimeType.contains("presentationml")

                val inputStream: InputStream? = if (uri.scheme == "content") {
                    try {
                        context.contentResolver.openInputStream(uri)
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    val file = File(uri.path ?: "")
                    if (file.exists()) { fileName = file.name; file.inputStream() } else null
                }

                if (inputStream != null) {
                    textContent = when {
                        isDocxFile || isOdt -> parseDocxToText(inputStream)
                        isDocFile -> parseDocToText(inputStream)
                        isSpreadsheet || isPresentation -> parseXmlZipToText(inputStream)
                        else -> readTextWithCharsetDetection(inputStream)
                    }
                    try { inputStream.close() } catch (_: Exception) {}
                } else {
                    errorMessage = "Could not open document"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to load file"
            } finally {
                isLoading = false
            }
        }
    }

    var isEditing by remember { mutableStateOf(false) }
    var editedText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(textContent) {
        editedText = textContent
    }

    // Derive whether content is a formatted doc (affects font/spacing)
    val isDocxContent = remember(fileName) {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        ext in listOf("docx", "odt")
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
                    // "Open with" external app button
                    IconButton(onClick = {
                        try {
                            val uri = Uri.parse(uriStr)
                            val intent = if (uri.scheme == "file") {
                                val file = File(uri.path ?: "")
                                val fileUri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(fileUri, getMimeForExt(fileName.substringAfterLast('.', "")))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            } else {
                                Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, getMimeForExt(fileName.substringAfterLast('.', "")))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            }
                            context.startActivity(Intent.createChooser(intent, "Open with"))
                        } catch (_: Exception) {}
                    }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open with", tint = MaterialTheme.colorScheme.primary)
                    }
                    // Edit only for non-docx plain text
                    if (!isLoading && errorMessage == null && !isDocxContent) {
                        if (isEditing) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        isSaving = true
                                        withContext(Dispatchers.IO) {
                                            try {
                                                val uri = Uri.parse(uriStr)
                                                if (uri.scheme == "content") {
                                                    context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                                                        out.write(editedText.toByteArray(Charsets.UTF_8))
                                                    }
                                                } else {
                                                    File(uri.path ?: "").writeText(editedText, Charsets.UTF_8)
                                                }
                                                withContext(Dispatchers.Main) {
                                                    textContent = editedText
                                                    isEditing = false
                                                    android.widget.Toast.makeText(context, "Saved successfully", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) {
                                                    android.widget.Toast.makeText(context, "Save failed: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            } finally {
                                                isSaving = false
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            IconButton(onClick = { isEditing = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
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
            if (isLoading || isSaving) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "Error",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (isEditing) {
                TextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            } else {
                val verticalScrollState = rememberScrollState()
                val horizontalScrollState = rememberScrollState()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(verticalScrollState)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    Text(
                        text = textContent.ifBlank { "(Empty document)" },
                        fontFamily = if (isDocxContent) FontFamily.Default else FontFamily.Monospace,
                        fontSize = if (isDocxContent) 14.sp else 13.sp,
                        lineHeight = if (isDocxContent) 22.sp else 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

/** Parse a DOCX / ODT (zip) file and extract readable text */
private fun parseDocxToText(inputStream: InputStream): String {
    val builder = StringBuilder()
    try {
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                if (name == "word/document.xml" || name.endsWith("document.xml") || name == "content.xml") {
                    val xmlString = String(zip.readBytes(), Charsets.UTF_8)

                    // Normalize line breaks & tabs
                    val normalized = xmlString
                        .replace(Regex("<w:br[^>]*/>|<w:br[^>]*>"), "\n")
                        .replace(Regex("<w:tab[^>]*/>|<w:tab[^>]*>"), "\t")
                        .replace(Regex("</w:p>"), "\n\n")
                        .replace(Regex("</text:p>"), "\n\n")

                    // Extract text inside <w:t> tags (handles both w:t and t with any attributes)
                    val pPattern = Regex("<(?:w:)?p(?:\\s+[^>]*)?>([\\s\\S]*?)</(?:w:)?p>")
                    val tPattern = Regex("<(?:w:)?t(?:\\s+[^>]*)?>([\\s\\S]*?)</(?:w:)?t>")
                    val pMatches = pPattern.findAll(normalized).toList()

                    if (pMatches.isNotEmpty()) {
                        for (pMatch in pMatches) {
                            val pContent = pMatch.groupValues[1]
                            val runs = tPattern.findAll(pContent).map { unescapeXml(it.groupValues[1]) }.joinToString("")
                            if (runs.isNotBlank()) {
                                builder.append(runs.trim()).append("\n\n")
                            }
                        }
                    } else {
                        // Fallback: extract all <w:t> or <text:p> directly
                        val allRuns = tPattern.findAll(normalized).map { unescapeXml(it.groupValues[1]) }.joinToString(" ")
                        if (allRuns.isNotBlank()) {
                            builder.append(allRuns)
                        } else {
                            // Strip any remaining XML tags
                            val textOnly = unescapeXml(normalized.replace(Regex("<[^>]+>"), " "))
                            builder.append(textOnly.trim())
                        }
                    }
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    } catch (e: Exception) {
        builder.append("[Error reading document: ${e.message}]")
    }
    val result = builder.toString().trim()
    return if (result.isNotEmpty()) result else "[Document contains no text or is empty]"
}

/** Parse legacy binary .doc (OLE2 compound binary) into readable text */
private fun parseDocToText(inputStream: InputStream): String {
    try {
        val bytes = inputStream.readBytes()
        val builder = StringBuilder()

        // 1. Try UTF-16LE characters (Word 97-2003 standard)
        var i = 0
        var currentRun = StringBuilder()
        while (i < bytes.size - 1) {
            val charCode = (bytes[i].toInt() and 0xFF) or ((bytes[i + 1].toInt() and 0xFF) shl 8)
            val c = charCode.toChar()
            if (c == '\r' || c == '\n') {
                if (currentRun.length >= 3) {
                    builder.append(currentRun.toString().trim()).append("\n")
                }
                currentRun.clear()
                i += 2
            } else if (c in ' '..'~' || c in '\u00A0'..'\u024F') {
                currentRun.append(c)
                i += 2
            } else {
                if (currentRun.length >= 4) {
                    builder.append(currentRun.toString().trim()).append("\n")
                }
                currentRun.clear()
                i += 2
            }
        }
        if (currentRun.length >= 4) {
            builder.append(currentRun.toString().trim()).append("\n")
        }

        val utf16Text = builder.toString().trim()
        if (utf16Text.length >= 15) {
            return utf16Text
        }

        // 2. Fallback: ASCII runs >= 4
        builder.clear()
        currentRun.clear()
        for (b in bytes) {
            val c = b.toInt().toChar()
            if (c == '\n' || c == '\r') {
                if (currentRun.length >= 3) builder.append(currentRun.toString().trim()).append("\n")
                currentRun.clear()
            } else if (c in ' '..'~') {
                currentRun.append(c)
            } else {
                if (currentRun.length >= 4) builder.append(currentRun.toString().trim()).append("\n")
                currentRun.clear()
            }
        }
        val asciiText = builder.toString().trim()
        return if (asciiText.length >= 10) asciiText else "[Binary .doc format — use 'Open With' to view in a Word-compatible app]"
    } catch (e: Exception) {
        return "[Could not parse .doc file: ${e.message}]"
    }
}

private fun unescapeXml(text: String): String {
    return text
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
}

/** Read text file with auto charset detection: tries UTF-8 first, falls back to ISO-8859-1 */
private fun readTextWithCharsetDetection(inputStream: InputStream): String {
    val bytes = inputStream.readBytes()
    // Try UTF-8 first
    return try {
        val utf8 = String(bytes, Charsets.UTF_8)
        // Validate: if it has replacement chars (U+FFFD), it's not valid UTF-8
        if (utf8.contains('\uFFFD')) {
            String(bytes, Charsets.ISO_8859_1)
        } else utf8
    } catch (_: Exception) {
        String(bytes, Charsets.ISO_8859_1)
    }
}

/** Parse OpenXML / ODF zip packages like pptx, xlsx, ods, odp to extract readable preview text */
private fun parseXmlZipToText(inputStream: InputStream): String {
    val builder = StringBuilder()
    try {
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                if (name.endsWith(".xml") && (name.contains("sharedstrings") || name.contains("slide") || name.contains("content"))) {
                    val xmlString = String(zip.readBytes(), Charsets.UTF_8)
                    val textRegex = Regex("<[^>]+>([^<]+)<")
                    val matches = textRegex.findAll(xmlString).map { unescapeXml(it.groupValues[1].trim()) }.filter { it.isNotBlank() }
                    for (t in matches) {
                        builder.append(t).append("\n")
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    } catch (_: Exception) {}
    val result = builder.toString().trim()
    return if (result.isNotEmpty()) result else "[Preview not available — use 'Open With' to view in a compatible Office app]"
}

private fun getMimeForExt(ext: String): String = when (ext.lowercase()) {
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "doc"  -> "application/msword"
    "pdf"  -> "application/pdf"
    "xls"  -> "application/vnd.ms-excel"
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "ppt"  -> "application/vnd.ms-powerpoint"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    "odt"  -> "application/vnd.oasis.opendocument.text"
    "ods"  -> "application/vnd.oasis.opendocument.spreadsheet"
    "odp"  -> "application/vnd.oasis.opendocument.presentation"
    "rtf"  -> "application/rtf"
    "epub" -> "application/epub+zip"
    "txt"  -> "text/plain"
    "csv"  -> "text/csv"
    "json" -> "application/json"
    "xml"  -> "application/xml"
    "html", "htm" -> "text/html"
    else   -> "application/octet-stream"
}

