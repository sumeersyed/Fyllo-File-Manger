package com.fyllo.filemanager.ui.screens

import android.net.Uri
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fyllo.filemanager.core.nativeengine.NativeJunkItem
import com.fyllo.filemanager.core.nativeengine.RustStorageEngine
import com.fyllo.filemanager.domain.model.DuplicateGroup
import com.fyllo.filemanager.domain.model.FileItem
import com.fyllo.filemanager.domain.model.FileOperationState
import com.fyllo.filemanager.domain.repository.FileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class CleanupTab {
    LARGE, OLD, DUPLICATE, JUNK
}

class StorageCleanupViewModel(
    private val fileRepository: FileRepository
) : ViewModel() {

    private val _currentTab = MutableStateFlow(CleanupTab.LARGE)
    val currentTab: StateFlow<CleanupTab> = _currentTab.asStateFlow()

    private val _largeFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val largeFiles: StateFlow<List<FileItem>> = _largeFiles.asStateFlow()

    private val _oldFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val oldFiles: StateFlow<List<FileItem>> = _oldFiles.asStateFlow()

    private val _duplicateFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val duplicateFiles: StateFlow<List<FileItem>> = _duplicateFiles.asStateFlow()

    private val _duplicateGroups = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicateGroups: StateFlow<List<DuplicateGroup>> = _duplicateGroups.asStateFlow()

    private val _junkFiles = MutableStateFlow<List<NativeJunkItem>>(emptyList())
    val junkFiles: StateFlow<List<NativeJunkItem>> = _junkFiles.asStateFlow()

    private val _scanSummary = MutableStateFlow<String?>(null)
    val scanSummary: StateFlow<String?> = _scanSummary.asStateFlow()

    private val _minLargeMb = MutableStateFlow(10L)
    val minLargeMb: StateFlow<Long> = _minLargeMb.asStateFlow()

    private val _oldDays = MutableStateFlow(180L)
    val oldDays: StateFlow<Long> = _oldDays.asStateFlow()

    private val _isScanning = MutableStateFlow(true)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _selectedUris = MutableStateFlow<Set<Uri>>(emptySet())
    val selectedUris: StateFlow<Set<Uri>> = _selectedUris.asStateFlow()

    private val _operationState = MutableStateFlow<FileOperationState>(FileOperationState.Idle)
    val operationState: StateFlow<FileOperationState> = _operationState.asStateFlow()

    init {
        performDeepScan()
    }

    fun selectTab(tab: CleanupTab) {
        _currentTab.value = tab
        _selectedUris.value = emptySet()
    }

    fun toggleSelection(uri: Uri) {
        val current = _selectedUris.value.toMutableSet()
        if (current.contains(uri)) current.remove(uri)
        else current.add(uri)
        _selectedUris.value = current
    }

    fun setMinLargeMb(mb: Long) {
        if (_minLargeMb.value != mb) {
            _minLargeMb.value = mb
            performDeepScan()
        }
    }

    fun setOldDays(days: Long) {
        if (_oldDays.value != days) {
            _oldDays.value = days
            performDeepScan()
        }
    }

    fun selectAll() {
        val allUris = when (_currentTab.value) {
            CleanupTab.LARGE -> _largeFiles.value.map { it.uri }.toSet()
            CleanupTab.OLD -> _oldFiles.value.map { it.uri }.toSet()
            CleanupTab.DUPLICATE -> _duplicateGroups.value.flatMap { it.items }.map { it.uri }.toSet()
            CleanupTab.JUNK -> _junkFiles.value.map { Uri.fromFile(it.file) }.toSet()
        }
        if (_selectedUris.value.size == allUris.size && allUris.isNotEmpty()) {
            _selectedUris.value = emptySet()
        } else {
            _selectedUris.value = allUris
        }
    }

    fun selectDuplicatesKeepOne() {
        val extraUris = _duplicateGroups.value
            .flatMap { group -> group.items.drop(1) }
            .map { it.uri }
            .toSet()
        _selectedUris.value = extraUris
    }

    fun performDeepScan() {
        viewModelScope.launch {
            _isScanning.value = true
            _selectedUris.value = emptySet()

            val rootPath = Environment.getExternalStorageDirectory().absolutePath
            val nativeResult = RustStorageEngine.deepScan(
                rootPath = rootPath,
                minLargeBytes = _minLargeMb.value * 1024L * 1024L,
                daysOld = _oldDays.value,
                maxResults = 200
            )

            if (nativeResult != null) {
                _largeFiles.value = nativeResult.largeFiles
                _oldFiles.value = nativeResult.oldFiles
                _duplicateGroups.value = nativeResult.duplicateGroups
                _duplicateFiles.value = nativeResult.duplicateGroups.flatMap { it.items }
                _junkFiles.value = nativeResult.junkItems
                _scanSummary.value = "Rust Engine • ${nativeResult.totalFilesScanned} files in ${nativeResult.scanDurationMs} ms"
                _isScanning.value = false
                return@launch
            }

            _scanSummary.value = null
            val largeJob = launch {
                _largeFiles.value = fileRepository.getLargestFiles(50)
            }
            val oldJob = launch {
                _oldFiles.value = fileRepository.getOldFiles(daysOld = _oldDays.value, limit = 50)
            }
            val dupJob = launch {
                val groups = fileRepository.getDuplicateGroups()
                _duplicateGroups.value = groups
                _duplicateFiles.value = groups.flatMap { it.items }
            }
            val junkJob = launch {
                val junk = withContext(Dispatchers.IO) { collectJunkFiles() }
                _junkFiles.value = junk
            }

            largeJob.join()
            oldJob.join()
            dupJob.join()
            junkJob.join()

            _isScanning.value = false
        }
    }

    fun deleteSelectedFiles(permanent: Boolean = true) {
        val uris = _selectedUris.value.toList()
        if (uris.isEmpty()) return

        viewModelScope.launch {
            if (permanent && RustStorageEngine.isAvailable && uris.all { it.scheme == "file" && it.path != null }) {
                _operationState.value = FileOperationState.Running(
                    progress = 0.5f,
                    currentFile = "Deleting ${uris.size} items...",
                    processedBytes = 0L,
                    totalBytes = 0L,
                    operationType = "Delete"
                )
                val paths = uris.mapNotNull { it.path }
                val res = RustStorageEngine.deletePaths(paths)
                if (res != null && res.deletedCount > 0) {
                    _operationState.value = FileOperationState.Completed
                    performDeepScan()
                    _selectedUris.value = emptySet()
                    kotlinx.coroutines.delay(500)
                    _operationState.value = FileOperationState.Idle
                    return@launch
                }
            }

            fileRepository.deleteFiles(uris, permanent = permanent).collect { state ->
                _operationState.value = state
                if (state == FileOperationState.Completed) {
                    performDeepScan()
                    _selectedUris.value = emptySet()
                    kotlinx.coroutines.delay(500)
                    _operationState.value = FileOperationState.Idle
                }
            }
        }
    }

    fun cleanJunk() {
        viewModelScope.launch {
            _isScanning.value = true
            val paths = _junkFiles.value.map { it.file.absolutePath }
            val nativeRes = RustStorageEngine.deletePaths(paths)
            if (nativeRes == null) {
                withContext(Dispatchers.IO) {
                    _junkFiles.value.forEach { item ->
                        try {
                            val file = item.file
                            if (file.exists()) {
                                if (file.isDirectory) file.deleteRecursively()
                                else file.delete()
                            }
                        } catch (_: Exception) {}
                    }
                }
            }
            _junkFiles.value = emptyList()
            _isScanning.value = false
            performDeepScan()
        }
    }

    private fun collectJunkFiles(): List<NativeJunkItem> {
        val junk = mutableListOf<NativeJunkItem>()
        val ext = Environment.getExternalStorageDirectory()

        fun dirSize(f: File): Long = if (f.isDirectory) {
            f.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else f.length()

        val androidData = File(ext, "Android/data")
        if (androidData.exists() && androidData.canRead()) {
            androidData.listFiles()?.forEach { appDir ->
                val cacheDir = File(appDir, "cache")
                if (cacheDir.exists() && cacheDir.canRead()) {
                    val sz = dirSize(cacheDir)
                    if (sz > 0) {
                        junk.add(NativeJunkItem(cacheDir, "${appDir.name} cache", sz, true, "App Cache"))
                    }
                }
            }
        }

        listOf(
            "DCIM/.thumbnails",
            "Pictures/.thumbnails",
            "Download/.thumbnails",
            ".thumbnails"
        ).forEach { path ->
            val dir = File(ext, path)
            if (dir.exists() && dir.isDirectory) {
                val sz = dirSize(dir)
                if (sz > 0) junk.add(NativeJunkItem(dir, path, sz, true, "Thumbnails"))
            }
        }

        ext.listFiles()?.filter { f ->
            f.isFile && (f.name.endsWith(".log") || f.name.endsWith(".tmp"))
        }?.forEach { f ->
            junk.add(NativeJunkItem(f, f.name, f.length(), false, "Temp / Log"))
        }

        return junk
    }
}
