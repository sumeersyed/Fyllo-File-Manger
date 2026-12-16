package com.fyllo.filemanager.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyllo.filemanager.domain.model.FileItem
import com.fyllo.filemanager.ui.screens.AUDIO_EXTENSIONS
import java.util.Calendar

enum class FileCategoryFilter(val label: String) {
    ALL("All files"),
    FOLDERS("Folders"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCS("Docs"),
    APPS("Apps"),
    ARCHIVES("Archives")
}

enum class FileNameFilter(val label: String) {
    ALL("All names"),
    A_F("A – F"),
    G_L("G – L"),
    M_R("M – R"),
    S_Z("S – Z"),
    SYMBOLS("0–9 & Symbols")
}

enum class FileSizeFilter(val label: String) {
    ALL("All sizes"),
    UNDER_100KB("< 100 KB"),
    KB100_1MB("100 KB – 1 MB"),
    MB1_10MB("1 MB – 10 MB"),
    MB10_100MB("10 MB – 100 MB"),
    OVER_100MB("> 100 MB")
}

enum class FileDateFilter(val label: String) {
    ANY("Any time"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 days"),
    LAST_30_DAYS("Last 30 days"),
    OLDER_30_DAYS("Older than 30 days")
}

data class FileFilterState(
    val category: FileCategoryFilter = FileCategoryFilter.ALL,
    val name: FileNameFilter = FileNameFilter.ALL,
    val size: FileSizeFilter = FileSizeFilter.ALL,
    val date: FileDateFilter = FileDateFilter.ANY
) {
    val isActive: Boolean
        get() = category != FileCategoryFilter.ALL ||
            name != FileNameFilter.ALL ||
            size != FileSizeFilter.ALL ||
            date != FileDateFilter.ANY
}

private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "svg")
private val VIDEO_EXTS = setOf("mp4", "mkv", "avi", "mov", "3gp", "webm", "ts", "flv", "wmv", "m4v")
private val DOC_EXTS = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf", "md", "odt")
private val ARCHIVE_EXTS = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")

fun applyFileFilters(files: List<FileItem>, filter: FileFilterState): List<FileItem> {
    if (!filter.isActive) return files
    val now = System.currentTimeMillis()
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val sevenDaysAgo = now - 7L * 24 * 60 * 60 * 1000
    val thirtyDaysAgo = now - 30L * 24 * 60 * 60 * 1000

    return files.filter { item ->
        val ext = item.extension.lowercase()
        val mime = item.mimeType?.lowercase() ?: ""

        val matchesCategory = when (filter.category) {
            FileCategoryFilter.ALL -> true
            FileCategoryFilter.FOLDERS -> item.isFolder
            FileCategoryFilter.IMAGES -> !item.isFolder && (mime.startsWith("image/") || ext in IMAGE_EXTS)
            FileCategoryFilter.VIDEOS -> !item.isFolder && (mime.startsWith("video/") || ext in VIDEO_EXTS)
            FileCategoryFilter.AUDIO -> !item.isFolder && (mime.startsWith("audio/") || ext in AUDIO_EXTENSIONS)
            FileCategoryFilter.DOCS -> !item.isFolder && (ext in DOC_EXTS || mime.startsWith("text/") || mime == "application/pdf")
            FileCategoryFilter.APPS -> !item.isFolder && ext == "apk"
            FileCategoryFilter.ARCHIVES -> !item.isFolder && ext in ARCHIVE_EXTS
        }
        if (!matchesCategory) return@filter false

        val firstChar = item.name.trimStart('.').firstOrNull()?.uppercaseChar()
        val matchesName = when (filter.name) {
            FileNameFilter.ALL -> true
            FileNameFilter.A_F -> firstChar != null && firstChar in 'A'..'F'
            FileNameFilter.G_L -> firstChar != null && firstChar in 'G'..'L'
            FileNameFilter.M_R -> firstChar != null && firstChar in 'M'..'R'
            FileNameFilter.S_Z -> firstChar != null && firstChar in 'S'..'Z'
            FileNameFilter.SYMBOLS -> firstChar == null || !firstChar.isLetter()
        }
        if (!matchesName) return@filter false

        val matchesSize = when (filter.size) {
            FileSizeFilter.ALL -> true
            FileSizeFilter.UNDER_100KB -> item.sizeBytes < 100_000L
            FileSizeFilter.KB100_1MB -> item.sizeBytes in 100_000L until 1_000_000L
            FileSizeFilter.MB1_10MB -> item.sizeBytes in 1_000_000L until 10_000_000L
            FileSizeFilter.MB10_100MB -> item.sizeBytes in 10_000_000L until 100_000_000L
            FileSizeFilter.OVER_100MB -> item.sizeBytes >= 100_000_000L
        }
        if (!matchesSize) return@filter false

        val matchesDate = when (filter.date) {
            FileDateFilter.ANY -> true
            FileDateFilter.TODAY -> item.lastModified >= startOfToday
            FileDateFilter.LAST_7_DAYS -> item.lastModified >= sevenDaysAgo
            FileDateFilter.LAST_30_DAYS -> item.lastModified >= thirtyDaysAgo
            FileDateFilter.OLDER_30_DAYS -> item.lastModified < thirtyDaysAgo
        }
        matchesDate
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterFilesBottomSheet(
    currentFilter: FileFilterState,
    onApply: (FileFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Filter files",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(16.dp))

            FilterSectionTitle("Category")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FileCategoryFilter.entries.forEach { cat ->
                    FilterOptionChip(
                        label = cat.label,
                        selected = draft.category == cat,
                        onClick = { draft = draft.copy(category = cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilterSectionTitle("Alphabetical Name")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FileNameFilter.entries.forEach { nf ->
                    FilterOptionChip(
                        label = nf.label,
                        selected = draft.name == nf,
                        onClick = { draft = draft.copy(name = nf) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilterSectionTitle("File Size")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FileSizeFilter.entries.forEach { sf ->
                    FilterOptionChip(
                        label = sf.label,
                        selected = draft.size == sf,
                        onClick = { draft = draft.copy(size = sf) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilterSectionTitle("Date Modified")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FileDateFilter.entries.forEach { df ->
                    FilterOptionChip(
                        label = df.label,
                        selected = draft.date == df,
                        onClick = { draft = draft.copy(date = df) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        draft = FileFilterState()
                        onApply(FileFilterState())
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Text("Reset all", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        onApply(draft)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Apply", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun FilterSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun FilterOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            selectedBorderColor = MaterialTheme.colorScheme.primary
        )
    )
}
