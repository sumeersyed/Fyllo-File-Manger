package com.fyllo.filemanager.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fyllo.filemanager.domain.model.EmptyAndZeroCleanupResult
import com.fyllo.filemanager.domain.model.EmptyAndZeroCleanupScan
import com.fyllo.filemanager.domain.repository.FileRepository
import com.fyllo.filemanager.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.fyllo.filemanager.workers.AutoCleanWorker
import java.util.concurrent.TimeUnit

data class SettingsState(
    val themeMode: String = "System Default",
    val colorTheme: String = "Default",
    val amoledBlack: Boolean = false,
    val language: String = "System Default",
    val showHiddenFiles: Boolean = false,
    val recycleBinDuration: Int = 30,
    val autoCleanJunk: Boolean = false,
    val junkCleanInterval: String = "Weekly",
    val isOnboardingCompleted: Boolean = false,
    val eInkMode: Boolean = false,
    val enableScrollSound: Boolean = true,
    val liquidGlassBlur: Float = 24f,
    val liquidGlassOpacity: Float = 0.70f,
    val liquidGlassTint: String = "Crystal Clear",
    val liquidGlassRefraction: Boolean = true,
    val liquidGlassWallpaper: String = "" // empty = use bundled default
)

data class EmptyAndZeroCleanerState(
    val isScanning: Boolean = false,
    val isDeleting: Boolean = false,
    val scanResult: EmptyAndZeroCleanupScan? = null,
    val deleteResult: EmptyAndZeroCleanupResult? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val workManager: WorkManager,
    private val fileRepository: FileRepository
) : ViewModel() {

    private val _emptyZeroCleanerState = MutableStateFlow(EmptyAndZeroCleanerState())
    val emptyZeroCleanerState: StateFlow<EmptyAndZeroCleanerState> = _emptyZeroCleanerState.asStateFlow()

    val settingsState: StateFlow<SettingsState> = combine(
        listOf(
            settingsRepository.themeMode,
            settingsRepository.colorTheme,
            settingsRepository.amoledBlack,
            settingsRepository.language,
            settingsRepository.showHiddenFiles,
            settingsRepository.recycleBinDuration,
            settingsRepository.autoCleanJunk,
            settingsRepository.junkCleanInterval,
            settingsRepository.isOnboardingCompleted,
            settingsRepository.eInkMode,
            settingsRepository.enableScrollSound,
            settingsRepository.liquidGlassBlur,
            settingsRepository.liquidGlassOpacity,
            settingsRepository.liquidGlassTint,
            settingsRepository.liquidGlassRefraction,
            settingsRepository.liquidGlassWallpaper
        )
    ) { args: Array<Any?> ->
        SettingsState(
            themeMode = args[0] as String,
            colorTheme = args[1] as String,
            amoledBlack = args[2] as Boolean,
            language = args[3] as String,
            showHiddenFiles = args[4] as Boolean,
            recycleBinDuration = args[5] as Int,
            autoCleanJunk = args[6] as Boolean,
            junkCleanInterval = args[7] as String,
            isOnboardingCompleted = args[8] as Boolean,
            eInkMode = args[9] as Boolean,
            enableScrollSound = args[10] as Boolean,
            liquidGlassBlur = args[11] as Float,
            liquidGlassOpacity = args[12] as Float,
            liquidGlassTint = args[13] as String,
            liquidGlassRefraction = args[14] as Boolean,
            liquidGlassWallpaper = args[15] as String
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsState()
    )

    fun setThemeMode(themeMode: String) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(themeMode)
        }
    }

    fun setColorTheme(colorTheme: String) {
        viewModelScope.launch {
            settingsRepository.setColorTheme(colorTheme)
        }
    }

    fun setAmoledBlack(amoledBlack: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAmoledBlack(amoledBlack)
        }
    }

    fun setEInkMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setEInkMode(enabled)
        }
    }

    fun setEnableScrollSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setEnableScrollSound(enabled) }
    }

    fun setLiquidGlassBlur(blur: Float) {
        viewModelScope.launch { settingsRepository.setLiquidGlassBlur(blur) }
    }

    fun setLiquidGlassOpacity(opacity: Float) {
        viewModelScope.launch { settingsRepository.setLiquidGlassOpacity(opacity) }
    }

    fun setLiquidGlassTint(tint: String) {
        viewModelScope.launch { settingsRepository.setLiquidGlassTint(tint) }
    }

    fun setLiquidGlassRefraction(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLiquidGlassRefraction(enabled) }
    }

    fun setLanguage(language: String) {
        val langCode = when (language) {
            "English" -> "en"
            "Arabic" -> "ar"
            "Spanish" -> "es"
            "French" -> "fr"
            "German" -> "de"
            "Italian" -> "it"
            "Portuguese" -> "pt"
            "Russian" -> "ru"
            "Japanese" -> "ja"
            "Korean" -> "ko"
            "Chinese" -> "zh"
            else -> ""
        }

        val currentLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        val currentTag = if (!currentLocales.isEmpty) currentLocales.toLanguageTags() else ""

        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            if (currentTag != langCode) {
                androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.forLanguageTags(langCode)
                )
            }
        }
    }

    fun setShowHiddenFiles(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowHiddenFiles(show) }
    }

    fun setRecycleBinDuration(days: Int) {
        viewModelScope.launch { settingsRepository.setRecycleBinDuration(days) }
    }

    fun setAutoCleanJunk(autoClean: Boolean) {
        viewModelScope.launch { 
            settingsRepository.setAutoCleanJunk(autoClean)
            if (!autoClean) {
                workManager.cancelUniqueWork("AutoCleanJunkWork")
            } else {
                setJunkCleanInterval(settingsState.value.junkCleanInterval)
            }
        }
    }
    
    fun setJunkCleanInterval(interval: String) {
        viewModelScope.launch { 
            settingsRepository.setJunkCleanInterval(interval)
            
            // Cancel existing work first
            workManager.cancelUniqueWork("AutoCleanJunkWork")
            
            if (interval != "Off") {
                val repeatInterval = when (interval) {
                    "Daily" -> 1L to TimeUnit.DAYS
                    "Weekly" -> 7L to TimeUnit.DAYS
                    "Monthly" -> 30L to TimeUnit.DAYS
                    else -> return@launch
                }
                
                val workRequest = PeriodicWorkRequestBuilder<AutoCleanWorker>(
                    repeatInterval.first, repeatInterval.second
                ).build()
                
                workManager.enqueueUniquePeriodicWork(
                    "AutoCleanJunkWork",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    workRequest
                )
            }
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(completed) }
    }

    fun setLiquidGlassWallpaper(path: String) {
        viewModelScope.launch { settingsRepository.setLiquidGlassWallpaper(path) }
    }

    fun scanEmptyFoldersAndZeroKbFiles() {
        viewModelScope.launch {
            _emptyZeroCleanerState.value = EmptyAndZeroCleanerState(isScanning = true)
            val result = fileRepository.scanEmptyFoldersAndZeroKbFiles()
            _emptyZeroCleanerState.value = EmptyAndZeroCleanerState(
                isScanning = false,
                scanResult = result
            )
        }
    }

    fun deleteEmptyFoldersAndZeroKbFiles(
        includeEmptyFolders: Boolean,
        includeZeroKbFiles: Boolean
    ) {
        val currentScan = _emptyZeroCleanerState.value.scanResult ?: return
        viewModelScope.launch {
            _emptyZeroCleanerState.value = _emptyZeroCleanerState.value.copy(isDeleting = true)
            val foldersToDelete = if (includeEmptyFolders) currentScan.emptyFolders else emptyList()
            val filesToDelete = if (includeZeroKbFiles) currentScan.zeroKbFiles else emptyList()
            val result = fileRepository.deleteEmptyFoldersAndZeroKbFiles(foldersToDelete, filesToDelete)
            _emptyZeroCleanerState.value = EmptyAndZeroCleanerState(
                isScanning = false,
                isDeleting = false,
                scanResult = null,
                deleteResult = result
            )
        }
    }

    fun resetEmptyZeroCleaner() {
        _emptyZeroCleanerState.value = EmptyAndZeroCleanerState()
    }
}
