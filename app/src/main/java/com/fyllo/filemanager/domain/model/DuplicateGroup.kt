package com.fyllo.filemanager.domain.model

data class DuplicateGroup(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val isFolder: Boolean,
    val itemCount: Int = 0,
    val items: List<FileItem>
)

data class EmptyAndZeroCleanupScan(
    val emptyFolders: List<String>,
    val zeroKbFiles: List<String>
)

data class EmptyAndZeroCleanupResult(
    val deletedEmptyFolders: Int,
    val deletedZeroKbFiles: Int
)
