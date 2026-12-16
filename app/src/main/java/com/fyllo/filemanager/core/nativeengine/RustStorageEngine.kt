package com.fyllo.filemanager.core.nativeengine

import android.net.Uri
import android.webkit.MimeTypeMap
import com.fyllo.filemanager.domain.model.DuplicateGroup
import com.fyllo.filemanager.domain.model.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class NativeJunkItem(
    val file: File,
    val name: String,
    val exactSizeBytes: Long,
    val isFolder: Boolean,
    val category: String
)

data class NativeDeepScanResult(
    val largeFiles: List<FileItem>,
    val oldFiles: List<FileItem>,
    val duplicateGroups: List<DuplicateGroup>,
    val junkItems: List<NativeJunkItem>,
    val totalFilesScanned: Int,
    val scanDurationMs: Long
)

data class NativeDeleteResult(
    val deletedCount: Int,
    val freedBytes: Long,
    val failedPaths: List<String>
)

/**
 * JNI bridge to the multi-threaded Rust storage engine (`libfyllo_storage_engine.so`).
 * Provides single-pass parallel filesystem scanning with 100% exact filenames & byte sizes,
 * BLAKE3 duplicate detection, recursive junk sizing, and ultra-fast native read/write/delete.
 */
object RustStorageEngine {

    val isAvailable: Boolean = try {
        System.loadLibrary("fyllo_storage_engine")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    private external fun nativeDeepScan(
        rootPath: String,
        minLargeBytes: Long,
        oldCutoffMs: Long,
        maxResults: Int
    ): String

    private external fun nativeDeletePaths(pathsJson: String): String

    private external fun nativeFastCopy(srcPath: String, dstPath: String): Long

    private external fun nativeFastMove(srcPath: String, dstPath: String): Long

    private external fun nativeFastRead(path: String): ByteArray?

    private external fun nativeFastWrite(path: String, data: ByteArray): Long

    suspend fun deepScan(
        rootPath: String,
        minLargeBytes: Long = 10L * 1024L * 1024L, // 10 MB
        daysOld: Long = 180L,
        maxResults: Int = 200
    ): NativeDeepScanResult? = withContext(Dispatchers.IO) {
        if (!isAvailable) return@withContext null
        try {
            val cutoffMs = (System.currentTimeMillis() - (daysOld * 24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
            val rawJson = nativeDeepScan(rootPath, minLargeBytes, cutoffMs, maxResults)
            if (rawJson.isBlank() || rawJson == "{}") return@withContext null
            val root = JSONObject(rawJson)

            val large = parseFileArray(root.optJSONArray("largeFiles"))
            val old = parseFileArray(root.optJSONArray("oldFiles"))
            val dupGroups = parseDuplicateGroups(root.optJSONArray("duplicateGroups"))
            val junk = parseJunkItems(root.optJSONArray("junkItems"))

            NativeDeepScanResult(
                largeFiles = large,
                oldFiles = old,
                duplicateGroups = dupGroups,
                junkItems = junk,
                totalFilesScanned = root.optInt("totalFilesScanned", 0),
                scanDurationMs = root.optLong("scanDurationMs", 0L)
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun deletePaths(paths: List<String>): NativeDeleteResult? = withContext(Dispatchers.IO) {
        if (!isAvailable || paths.isEmpty()) return@withContext null
        try {
            val arr = JSONArray(paths)
            val rawJson = nativeDeletePaths(arr.toString())
            if (rawJson.isBlank() || rawJson == "{}") return@withContext null
            val obj = JSONObject(rawJson)
            val failedArr = obj.optJSONArray("failedPaths")
            val failed = buildList {
                if (failedArr != null) {
                    for (i in 0 until failedArr.length()) {
                        add(failedArr.optString(i))
                    }
                }
            }
            NativeDeleteResult(
                deletedCount = obj.optInt("deletedCount", 0),
                freedBytes = obj.optLong("freedBytes", 0L),
                failedPaths = failed
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fastCopy(srcPath: String, dstPath: String): Long = withContext(Dispatchers.IO) {
        if (!isAvailable) return@withContext -1L
        try {
            nativeFastCopy(srcPath, dstPath)
        } catch (_: Throwable) {
            -1L
        }
    }

    suspend fun fastMove(srcPath: String, dstPath: String): Long = withContext(Dispatchers.IO) {
        if (!isAvailable) return@withContext -1L
        try {
            nativeFastMove(srcPath, dstPath)
        } catch (_: Throwable) {
            -1L
        }
    }

    suspend fun fastReadBytes(path: String): ByteArray? = withContext(Dispatchers.IO) {
        if (!isAvailable) return@withContext null
        try {
            nativeFastRead(path)
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fastWriteBytes(path: String, data: ByteArray): Long = withContext(Dispatchers.IO) {
        if (!isAvailable) return@withContext -1L
        try {
            nativeFastWrite(path, data)
        } catch (_: Throwable) {
            -1L
        }
    }

    /**
     * Formats exact storage size with 2-decimal precision and exact byte count,
     * e.g. "14.82 MB (15,540,224 B)".
     */
    fun formatExactSize(bytes: Long): String {
        val exact = java.text.NumberFormat.getIntegerInstance().format(bytes)
        val unitStr = when {
            bytes >= 1_000_000_000L -> String.format("%.2f GB", bytes / 1_000_000_000.0)
            bytes >= 1_000_000L -> String.format("%.2f MB", bytes / 1_000_000.0)
            bytes >= 1_000L -> String.format("%.2f KB", bytes / 1_000.0)
            else -> "$bytes B"
        }
        return if (bytes >= 1_000L) "$unitStr ($exact B)" else unitStr
    }

    private fun parseFileArray(arr: JSONArray?, isFolder: Boolean = false): List<FileItem> {
        if (arr == null) return emptyList()
        val list = ArrayList<FileItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = obj.optString("path")
            val name = obj.optString("name")
            val sizeBytes = obj.optLong("sizeBytes", 0L)
            val modifiedMs = obj.optLong("modifiedMs", 0L)
            val ext = obj.optString("extension", "")
            val file = File(path)
            val mime = if (isFolder) null else MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(ext.lowercase())
            list.add(
                FileItem(
                    id = "${if (isFolder) "dir" else "file"}_${path.hashCode()}_$i",
                    name = name,
                    uri = Uri.fromFile(file),
                    path = path,
                    isFolder = isFolder,
                    sizeBytes = sizeBytes,
                    lastModified = modifiedMs,
                    mimeType = mime,
                    extension = ext
                )
            )
        }
        return list
    }

    private fun parseDuplicateGroups(arr: JSONArray?): List<DuplicateGroup> {
        if (arr == null) return emptyList()
        val groups = ArrayList<DuplicateGroup>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val isFolder = obj.optBoolean("isFolder", false)
            val items = parseFileArray(obj.optJSONArray("items"), isFolder = isFolder)
            if (items.size < 2) continue
            groups.add(
                DuplicateGroup(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    sizeBytes = obj.optLong("sizeBytes", 0L),
                    isFolder = isFolder,
                    itemCount = obj.optInt("itemCount", items.size),
                    items = items
                )
            )
        }
        return groups
    }

    private fun parseJunkItems(arr: JSONArray?): List<NativeJunkItem> {
        if (arr == null) return emptyList()
        val items = ArrayList<NativeJunkItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = obj.optString("path")
            items.add(
                NativeJunkItem(
                    file = File(path),
                    name = obj.optString("name"),
                    exactSizeBytes = obj.optLong("sizeBytes", 0L),
                    isFolder = obj.optBoolean("isFolder", false),
                    category = obj.optString("category", "Junk")
                )
            )
        }
        return items
    }
}
