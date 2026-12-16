package com.fyllo.filemanager.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.AutoAwesome
import com.fyllo.filemanager.ui.theme.LocalLiquidGlassConfig
import com.fyllo.filemanager.ui.theme.liquidGlassSurface
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import com.fyllo.filemanager.ui.theme.LocalEInkMode
import com.fyllo.filemanager.ui.theme.LocalLiquidGlassConfig
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.PaddingValues
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AddPhotoAlternate
import coil.compose.AsyncImage
import com.fyllo.filemanager.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToManage: () -> Unit,
    onBackClick: () -> Unit
) {
    val state by viewModel.settingsState.collectAsState()
    
    var showThemeModeDialog by remember { mutableStateOf(false) }
    var showColorThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showRecycleBinDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showJunkCleanIntervalDialog by remember { mutableStateOf(false) }
    var showEmptyZeroCleanerDialog by remember { mutableStateOf(false) }
    val emptyZeroCleanerState by viewModel.emptyZeroCleanerState.collectAsState()

    val context = LocalContext.current
    val appLockManager = remember { com.fyllo.filemanager.core.AppLockManager(context) }
    var isAppLockEnabled by remember { mutableStateOf(appLockManager.isAppLockEnabled) }
    var isBiometricEnabled by remember { mutableStateOf(appLockManager.isBiometricEnabled) }
    var showPasscodeSetupDialog by remember { mutableStateOf(false) }

    val deviceAdminManager = remember { com.fyllo.filemanager.core.admin.DeviceAdminManager(context) }
    var isDeviceAdminActive by remember { mutableStateOf(deviceAdminManager.isAdminActive) }
    var showDeactivateAdminDialog by remember { mutableStateOf(false) }
    var adminPinInput by remember { mutableStateOf("") }
    var adminPinError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ─── Appearance Section ─────────────────────────────
            SettingsCardSection(title = "Appearance") {
                SettingsItem(
                    icon = Icons.Outlined.BrightnessMedium,
                    title = stringResource(R.string.theme),
                    subtitle = state.themeMode,
                    onClick = { showThemeModeDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsItem(
                    icon = Icons.Outlined.Palette,
                    title = "Color Theme",
                    subtitle = state.colorTheme,
                    onClick = { showColorThemeDialog = true }
                )
                if (state.colorTheme == "Liquid Glass") {
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    LiquidGlassStudio(
                        state = state,
                        onBlurChange = { viewModel.setLiquidGlassBlur(it) },
                        onOpacityChange = { viewModel.setLiquidGlassOpacity(it) },
                        onTintChange = { viewModel.setLiquidGlassTint(it) },
                        onRefractionChange = { viewModel.setLiquidGlassRefraction(it) },
                        onWallpaperChange = { viewModel.setLiquidGlassWallpaper(it) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsSwitchItem(
                    icon = Icons.Outlined.DarkMode,
                    title = stringResource(R.string.amoled_black),
                    checked = state.amoledBlack,
                    onCheckedChange = { viewModel.setAmoledBlack(it) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsSwitchItem(
                    icon = Icons.Outlined.BrightnessMedium, // Reusing icon, maybe better one exists but this is fine
                    title = "E-ink Mode",
                    checked = state.eInkMode,
                    onCheckedChange = { viewModel.setEInkMode(it) }
                )
            }

            // ─── General Section ────────────────────────────────
            SettingsCardSection(title = "General") {
                SettingsItem(
                    icon = Icons.Outlined.Language,
                    title = stringResource(R.string.language),
                    subtitle = state.language,
                    onClick = { showLanguageDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsSwitchItem(
                    icon = Icons.Outlined.Visibility,
                    title = stringResource(R.string.show_hidden_files),
                    checked = state.showHiddenFiles,
                    onCheckedChange = { viewModel.setShowHiddenFiles(it) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsSwitchItem(
                    icon = Icons.Outlined.VolumeUp,
                    title = "Media Scroll Sound",
                    subtitle = "Subtle iOS tick click sound when scrolling photos and videos",
                    checked = state.enableScrollSound,
                    onCheckedChange = { viewModel.setEnableScrollSound(it) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsItem(
                    icon = Icons.Outlined.Delete,
                    title = stringResource(R.string.keep_in_recycle_bin),
                    subtitle = "${state.recycleBinDuration} days",
                    onClick = { showRecycleBinDialog = true }
                )
            }

            // ─── Storage Section ────────────────────────────────
            SettingsCardSection(title = "Storage") {
                SettingsItem(
                    icon = Icons.Outlined.Analytics,
                    title = "Analyze Storage",
                    subtitle = "View storage usage details",
                    onClick = { onNavigateToManage() }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsItem(
                    icon = Icons.Outlined.Delete,
                    title = "Clean Empty Folders & 0 KB Files",
                    subtitle = "Remove unnecessary empty folders and 0 KB files across storage",
                    onClick = {
                        showEmptyZeroCleanerDialog = true
                        viewModel.scanEmptyFoldersAndZeroKbFiles()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsSwitchItem(
                    icon = Icons.Outlined.CleaningServices,
                    title = stringResource(R.string.auto_clean_junk),
                    checked = state.autoCleanJunk,
                    onCheckedChange = { viewModel.setAutoCleanJunk(it) }
                )
                if (state.autoCleanJunk) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    SettingsItem(
                        icon = Icons.Outlined.CleaningServices,
                        title = "Junk Clean Interval",
                        subtitle = state.junkCleanInterval,
                        onClick = { showJunkCleanIntervalDialog = true }
                    )
                }
            }

            // ─── Security & Privacy Section ─────────────────────
    SettingsCardSection(title = "Security & Privacy") {
        SettingsSwitchItem(
            icon = Icons.Outlined.Security,
            title = "Uninstall Protection (Device Admin)",
            subtitle = if (isDeviceAdminActive) "Active - Admin Passcode required to uninstall" else "Tap to enable Device Admin protection",
            checked = isDeviceAdminActive,
            onCheckedChange = { enabled ->
                if (enabled) {
                    if (!appLockManager.hasAppLockPin()) {
                        showPasscodeSetupDialog = true
                    }
                    if (context is android.app.Activity) {
                        deviceAdminManager.requestAdminRights(context)
                    }
                    isDeviceAdminActive = deviceAdminManager.isAdminActive
                } else {
                    if (appLockManager.hasAppLockPin()) {
                        adminPinInput = ""
                        adminPinError = null
                        showDeactivateAdminDialog = true
                    } else {
                        deviceAdminManager.deactivateAdminRights()
                        isDeviceAdminActive = false
                        android.widget.Toast.makeText(context, "Uninstall Protection deactivated", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
        SettingsSwitchItem(
            icon = Icons.Outlined.Lock,
            title = "App Lock",
            checked = isAppLockEnabled,
            onCheckedChange = { enabled ->
                appLockManager.isAppLockEnabled = enabled
                isAppLockEnabled = enabled
                if (enabled && !appLockManager.hasAppLockPin()) {
                    showPasscodeSetupDialog = true
                }
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
        SettingsItem(
            icon = Icons.Outlined.Lock,
            title = "Set App Lock Passcode",
            subtitle = if (appLockManager.hasAppLockPin()) "Passcode is set" else "Tap to set 4-digit passcode",
            onClick = { showPasscodeSetupDialog = true }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
        SettingsSwitchItem(
            icon = Icons.Outlined.Fingerprint,
            title = "Biometric Unlock",
            checked = isBiometricEnabled,
            onCheckedChange = { enabled ->
                appLockManager.isBiometricEnabled = enabled
                isBiometricEnabled = enabled
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
        SettingsItem(
            icon = Icons.Outlined.Delete,
            title = "Uninstall File Manager",
            subtitle = "Requires Admin Passcode to deactivate protection",
            onClick = {
                adminPinInput = ""
                adminPinError = null
                showDeactivateAdminDialog = true
            }
        )
    }

            // ─── Other Section ──────────────────────────────────
            SettingsCardSection(title = "Other") {
                SettingsItem(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.about),
                    subtitle = stringResource(R.string.version),
                    onClick = { showAboutDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                SettingsItem(
                    icon = Icons.Outlined.Code,
                    title = stringResource(R.string.developer),
                    subtitle = "Raven Team",
                    onClick = { showAboutDialog = true }
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showPasscodeSetupDialog) {
        PasscodeSetupDialog(
            onPasscodeSet = { pin ->
                appLockManager.setAppLockPin(pin)
                showPasscodeSetupDialog = false
                android.widget.Toast.makeText(context, "Passcode updated successfully", android.widget.Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPasscodeSetupDialog = false }
        )
    }

    if (showDeactivateAdminDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateAdminDialog = false },
            icon = { Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Enter Admin Passcode") },
            text = {
                Column {
                    Text("Enter your 4-digit Admin Passcode to deactivate Device Administrator rights and proceed with uninstallation.")
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = adminPinInput,
                        onValueChange = { if (it.length <= 4 && it.all { char -> char.isDigit() }) adminPinInput = it },
                        label = { Text("4-Digit Passcode") },
                        singleLine = true,
                        isError = adminPinError != null,
                        supportingText = adminPinError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (appLockManager.verifyAppLockPin(adminPinInput) || appLockManager.verifySafeFolderPin(adminPinInput)) {
                            deviceAdminManager.deactivateAdminRights()
                            isDeviceAdminActive = false
                            showDeactivateAdminDialog = false
                            android.widget.Toast.makeText(context, "Admin verified. Deactivating protection...", android.widget.Toast.LENGTH_SHORT).show()
                            try {
                                val uninstallIntent = android.content.Intent(android.content.Intent.ACTION_DELETE).apply {
                                    data = android.net.Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(uninstallIntent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        } else {
                            adminPinError = "Incorrect Admin Passcode"
                        }
                    }
                ) {
                    Text("Confirm & Uninstall")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeactivateAdminDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showThemeModeDialog) {
        OptionsDialog(
            title = "Theme Mode",
            options = listOf("Light", "Dark", "System Default"),
            selectedOption = state.themeMode,
            onOptionSelected = { viewModel.setThemeMode(it); showThemeModeDialog = false },
            onDismiss = { showThemeModeDialog = false }
        )
    }

    if (showColorThemeDialog) {
        OptionsDialog(
            title = stringResource(R.string.theme),
            options = listOf("Default", "Liquid Glass", "Purple", "Pink", "Ocean Blue", "Forest Green", "E-ink"),
            selectedOption = state.colorTheme,
            onOptionSelected = { viewModel.setColorTheme(it); showColorThemeDialog = false },
            onDismiss = { showColorThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        OptionsDialog(
            title = stringResource(R.string.language),
            options = listOf("System Default", "English", "Arabic", "Spanish", "French", "German", "Italian", "Portuguese", "Russian", "Japanese", "Korean", "Chinese"),
            selectedOption = state.language,
            onOptionSelected = { viewModel.setLanguage(it); showLanguageDialog = false },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showRecycleBinDialog) {
        OptionsDialog(
            title = stringResource(R.string.keep_in_recycle_bin),
            options = listOf("7", "14", "30", "60"),
            selectedOption = state.recycleBinDuration.toString(),
            onOptionSelected = { viewModel.setRecycleBinDuration(it.toInt()); showRecycleBinDialog = false },
            onDismiss = { showRecycleBinDialog = false },
            postfix = " days"
        )
    }

    if (showJunkCleanIntervalDialog) {
        OptionsDialog(
            title = "Junk Clean Interval",
            options = listOf("Daily", "Weekly", "Monthly"),
            selectedOption = state.junkCleanInterval,
            onOptionSelected = { viewModel.setJunkCleanInterval(it); showJunkCleanIntervalDialog = false },
            onDismiss = { showJunkCleanIntervalDialog = false }
        )
    }

    if (showEmptyZeroCleanerDialog) {
        var includeEmptyFolders by remember { mutableStateOf(true) }
        var includeZeroKbFiles by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = {
                if (!emptyZeroCleanerState.isScanning && !emptyZeroCleanerState.isDeleting) {
                    showEmptyZeroCleanerDialog = false
                    viewModel.resetEmptyZeroCleaner()
                }
            },
            title = {
                Text(
                    "Empty Folders & 0 KB Files",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        emptyZeroCleanerState.isScanning -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                Text("Scanning entire device storage...")
                            }
                        }
                        emptyZeroCleanerState.isDeleting -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                Text("Removing unnecessary items...")
                            }
                        }
                        emptyZeroCleanerState.deleteResult != null -> {
                            val res = emptyZeroCleanerState.deleteResult!!
                            Text(
                                "Cleanup complete!\n• Deleted ${res.deletedEmptyFolders} empty folders\n• Deleted ${res.deletedZeroKbFiles} 0 KB files",
                                fontSize = 14.sp
                            )
                        }
                        emptyZeroCleanerState.scanResult != null -> {
                            val scan = emptyZeroCleanerState.scanResult!!
                            val totalFound = scan.emptyFolders.size + scan.zeroKbFiles.size
                            if (totalFound == 0) {
                                Text("No unnecessary empty folders or 0 KB files found in device storage.")
                            } else {
                                Text(
                                    "System and protected folders (.nomedia, Android/data, DCIM, Download, etc.) are safely excluded.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { includeEmptyFolders = !includeEmptyFolders },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.Checkbox(
                                        checked = includeEmptyFolders,
                                        onCheckedChange = { includeEmptyFolders = it }
                                    )
                                    Text("Empty folders (${scan.emptyFolders.size})", fontSize = 14.sp)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { includeZeroKbFiles = !includeZeroKbFiles },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.Checkbox(
                                        checked = includeZeroKbFiles,
                                        onCheckedChange = { includeZeroKbFiles = it }
                                    )
                                    Text("0 KB files (${scan.zeroKbFiles.size})", fontSize = 14.sp)
                                }

                                val previewItems = buildList {
                                    if (includeEmptyFolders) addAll(scan.emptyFolders.map { "[Folder] $it" })
                                    if (includeZeroKbFiles) addAll(scan.zeroKbFiles.map { "[0 KB] $it" })
                                }
                                if (previewItems.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .verticalScroll(rememberScrollState())
                                            .background(
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        previewItems.take(50).forEach { path ->
                                            Text(
                                                text = path,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                                            )
                                        }
                                        if (previewItems.size > 50) {
                                            Text(
                                                text = "...and ${previewItems.size - 50} more",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val scan = emptyZeroCleanerState.scanResult
                val hasSelection = scan != null && (
                    (includeEmptyFolders && scan.emptyFolders.isNotEmpty()) ||
                        (includeZeroKbFiles && scan.zeroKbFiles.isNotEmpty())
                    )
                when {
                    emptyZeroCleanerState.deleteResult != null -> {
                        Button(onClick = {
                            showEmptyZeroCleanerDialog = false
                            viewModel.resetEmptyZeroCleaner()
                        }) {
                            Text("Done")
                        }
                    }
                    hasSelection -> {
                        Button(onClick = {
                            viewModel.deleteEmptyFoldersAndZeroKbFiles(
                                includeEmptyFolders = includeEmptyFolders,
                                includeZeroKbFiles = includeZeroKbFiles
                            )
                        }) {
                            Text("Delete")
                        }
                    }
                    else -> {
                        TextButton(
                            enabled = !emptyZeroCleanerState.isScanning && !emptyZeroCleanerState.isDeleting,
                            onClick = {
                                showEmptyZeroCleanerDialog = false
                                viewModel.resetEmptyZeroCleaner()
                            }
                        ) {
                            Text("Close")
                        }
                    }
                }
            },
            dismissButton = {
                if (emptyZeroCleanerState.scanResult != null && !emptyZeroCleanerState.isScanning && !emptyZeroCleanerState.isDeleting) {
                    TextButton(onClick = {
                        showEmptyZeroCleanerDialog = false
                        viewModel.resetEmptyZeroCleaner()
                    }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
fun SettingsCardSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        SettingsCategoryTitle(title)
        val glassConfig = LocalLiquidGlassConfig.current
        val shape = RoundedCornerShape(20.dp)
        val boxModifier = if (glassConfig.isEnabled) {
            Modifier
                .fillMaxWidth()
                .liquidGlassSurface(shape = shape)
        } else {
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    shape = shape
                )
        }
        Box(modifier = boxModifier) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
    }
}

@Composable
fun SettingsCategoryTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp, top = 6.dp)
    )
}

@Composable
fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface) },
        supportingContent = if (subtitle.isNotBlank()) {
            { Text(subtitle, color = MaterialTheme.colorScheme.primary) }
        } else null,
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        },
        modifier = Modifier.clickable { onClick() },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun SettingsSwitchItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val liquidGlassConfig = LocalLiquidGlassConfig.current
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface) },
        supportingContent = if (subtitle != null) { { Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } } else null,
        trailingContent = {
            if (liquidGlassConfig.isEnabled) {
                com.fyllo.filemanager.ui.components.LiquidGlassSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    activeColor = MaterialTheme.colorScheme.primary,
                    inactiveColor = MaterialTheme.colorScheme.surfaceVariant
                )
            } else {
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun OptionsDialog(
    title: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    postfix: String = ""
) {
    AlertDialog(
        modifier = Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(text = title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOptionSelected(option) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selectedOption,
                            onClick = { onOptionSelected(option) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = "$option$postfix", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {

    AlertDialog(
        modifier = Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(text = "About File Manager", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.app_logo),
                    contentDescription = "Logo",
                    modifier = Modifier
                        .size(72.dp)
                        .padding(bottom = 16.dp)
                )
                Text(stringResource(R.string.version), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Developed by Raven Team", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Developer: SYED SUMEER", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun PasscodeSetupDialog(
    onPasscodeSet: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var enterPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val maxPinLength = 4

    val currentPinDisplay = if (isConfirming) confirmPin else enterPin

    val onNumberClick: (String) -> Unit = { digit ->
        errorMsg = null
        if (!isConfirming) {
            if (enterPin.length < maxPinLength) {
                enterPin += digit
                if (enterPin.length == maxPinLength) {
                    isConfirming = true
                }
            }
        } else {
            if (confirmPin.length < maxPinLength) {
                confirmPin += digit
                if (confirmPin.length == maxPinLength) {
                    if (confirmPin == enterPin) {
                        onPasscodeSet(confirmPin)
                    } else {
                        errorMsg = "Passcodes do not match. Try again."
                        confirmPin = ""
                        enterPin = ""
                        isConfirming = false
                    }
                }
            }
        }
    }

    val onDeleteClick = {
        errorMsg = null
        if (!isConfirming) {
            if (enterPin.isNotEmpty()) enterPin = enterPin.dropLast(1)
        } else {
            if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Lock",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isConfirming) "Confirm Passcode" else "Set 4-Digit Passcode",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = when {
                        errorMsg != null -> errorMsg!!
                        isConfirming -> "Re-enter your 4-digit code to confirm"
                        else -> "Enter a 4-digit passcode for App Lock"
                    },
                    fontSize = 13.sp,
                    color = if (errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (i in 0 until maxPinLength) {
                        val isActive = i < currentPinDisplay.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .then(
                                    if (!isActive) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape)
                                    else Modifier
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { num ->
                                KeypadButton(text = num, onClick = { onNumberClick(num) })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Spacer(modifier = Modifier.size(60.dp))
                        KeypadButton(text = "0", onClick = { onNumberClick("0") })
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .clickable { onDeleteClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun LiquidGlassStudio(
    state: SettingsState,
    onBlurChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onTintChange: (String) -> Unit,
    onRefractionChange: (Boolean) -> Unit,
    onWallpaperChange: (String) -> Unit
) {
    val glassColor = Color.White
    var demoSwitchChecked by remember { mutableStateOf(true) }
    val context = LocalContext.current

    // Resolve wallpaper image for live preview
    val previewImageData: Any = remember(state.liquidGlassWallpaper) {
        when {
            state.liquidGlassWallpaper.startsWith("asset:") -> {
                val assetName = state.liquidGlassWallpaper.removePrefix("asset:")
                android.net.Uri.parse("file:///android_asset/$assetName")
            }
            state.liquidGlassWallpaper.startsWith("content://") || state.liquidGlassWallpaper.startsWith("file://") -> {
                android.net.Uri.parse(state.liquidGlassWallpaper)
            }
            state.liquidGlassWallpaper.isNotEmpty() && state.liquidGlassWallpaper.startsWith("/") -> {
                android.net.Uri.fromFile(java.io.File(state.liquidGlassWallpaper))
            }
            else -> {
                android.net.Uri.parse("file:///android_asset/wallpapers/Duo Wallpapers (12).jpg")
            }
        }
    }

    var showInAppGalleryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Liquid Glass Customization",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Interactive Liquid Glass Preview Card
        // Displays the user's real selected background wallpaper underneath with live blur & opacity lens
        val previewShape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(previewShape)
        ) {
            // Live wallpaper backdrop
            AsyncImage(
                model = coil.request.ImageRequest.Builder(context)
                    .data(previewImageData)
                    .crossfade(true)
                    .build(),
                contentDescription = "Live Wallpaper Preview",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(state.liquidGlassBlur.dp)
            )

            // Ambient dark contrast shield
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )

            // Floating Liquid Glass Lens Card on top of backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassSurface(shape = previewShape, borderWidth = 1.4.dp)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(glassColor.copy(alpha = 0.35f))
                                .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BlurOn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column {
                            Text(
                                text = if (state.liquidGlassBlur == 0f) "Crystal Clear Glass" else "Frosted Liquid Glass",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Blur: ${state.liquidGlassBlur.toInt()} dp • Opacity: ${(state.liquidGlassOpacity * 100).toInt()}%",
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Interactive Liquid Glass Switch Demo in preview
                    com.fyllo.filemanager.ui.components.LiquidGlassSwitch(
                        checked = demoSwitchChecked,
                        onCheckedChange = { demoSwitchChecked = it },
                        activeColor = Color(0xFFE65100),
                        inactiveColor = Color(0xFF2E7D32)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Blur Slider (0 dp to 50 dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Blur Intensity",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (state.liquidGlassBlur == 0f) "0 dp • Clear Glass" else "${state.liquidGlassBlur.toInt()} dp • Blur Glass",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${state.liquidGlassBlur.toInt()} dp",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = state.liquidGlassBlur,
            onValueChange = onBlurChange,
            valueRange = 0f..50f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Opacity Slider (0% to 100%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Glass Opacity",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (state.liquidGlassOpacity <= 0.05f) "0% • Completely Transparent" else "${(state.liquidGlassOpacity * 100).toInt()}% • Opacity",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${(state.liquidGlassOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = state.liquidGlassOpacity,
            onValueChange = onOpacityChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Specular Rim Highlight with LiquidGlassSwitch (Screenshot 2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Specular Rim Highlights",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "High-definition 3D convex glass border reflection",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            com.fyllo.filemanager.ui.components.LiquidGlassSwitch(
                checked = state.liquidGlassRefraction,
                onCheckedChange = onRefractionChange,
                activeColor = Color(0xFF2E7D32),
                inactiveColor = Color(0xFF334155)
            )
        }

        // ── Wallpaper Picker ─────────────────────────────────────────────
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Background Wallpaper",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        val bundledWallpapers = remember {
            try {
                context.assets.list("wallpapers")?.toList() ?: emptyList()
            } catch (_: Exception) { emptyList() }
        }
        val customPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) { }
                onWallpaperChange(uri.toString())
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // "None" (default dark) option
            item {
                val isSelected = state.liquidGlassWallpaper.isEmpty()
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1117))
                        .border(
                            if (isSelected) 2.dp else 0.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onWallpaperChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Default", color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
            // Bundled wallpapers
            items(bundledWallpapers) { name ->
                val assetPath = "wallpapers/$name"
                val isSelected = state.liquidGlassWallpaper == "asset:$assetPath"
                AsyncImage(
                    model = coil.request.ImageRequest.Builder(context)
                        .data(android.net.Uri.parse("file:///android_asset/$assetPath"))
                        .crossfade(true).build(),
                    contentDescription = name,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            if (isSelected) 2.dp else 0.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onWallpaperChange("asset:$assetPath") }
                )
            }
            // Custom image picker (opens in-app gallery or system picker)
            item {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { showInAppGalleryDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Custom", tint = Color.White, modifier = Modifier.size(24.dp))
                        Text("Custom", color = Color.White, fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    // In-app Image Picker Dialog for selecting wallpapers directly from device gallery
    if (showInAppGalleryDialog) {
        InAppImagePickerDialog(
            onDismiss = { showInAppGalleryDialog = false },
            onImageSelected = { selectedUri ->
                onWallpaperChange(selectedUri)
                showInAppGalleryDialog = false
            }
        )
    }
}

/**
 * In-app Image Picker Dialog that organizes images folder-wise (e.g. All Photos, Camera, Screenshots, Downloads, Wallpapers)
 * so users can easily select their custom wallpaper from their favorite albums.
 */
@Composable
private fun InAppImagePickerDialog(
    onDismiss: () -> Unit,
    onImageSelected: (String) -> Unit
) {
    val context = LocalContext.current
    var folderMap by remember { mutableStateOf<Map<String, List<android.net.Uri>>>(emptyMap()) }
    var selectedFolder by remember { mutableStateOf("All Photos") }
    var isLoading by remember { mutableStateOf(true) }

    val systemPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            onImageSelected(uri.toString())
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val folders = mutableMapOf<String, MutableList<android.net.Uri>>()
            val allList = mutableListOf<android.net.Uri>()
            try {
                val projection = arrayOf(
                    android.provider.MediaStore.Images.Media._ID,
                    android.provider.MediaStore.Images.Media.BUCKET_DISPLAY_NAME
                )
                val sortOrder = "${android.provider.MediaStore.Images.Media.DATE_ADDED} DESC"
                context.contentResolver.query(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    sortOrder
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Images.Media._ID)
                    val bucketCol = cursor.getColumnIndex(android.provider.MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                    var count = 0
                    while (cursor.moveToNext() && count < 300) {
                        val id = cursor.getLong(idCol)
                        val bucketName = if (bucketCol != -1) cursor.getString(bucketCol) ?: "Other" else "Other"
                        val uri = android.content.ContentUris.withAppendedId(
                            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        allList.add(uri)
                        folders.getOrPut(bucketName) { mutableListOf() }.add(uri)
                        count++
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            val resultMap = mutableMapOf<String, List<android.net.Uri>>()
            resultMap["All Photos"] = allList
            folders.forEach { (name, list) ->
                resultMap[name] = list
            }
            folderMap = resultMap
            isLoading = false
        }
    }

    val currentImages = folderMap[selectedFolder] ?: emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Choose Wallpaper",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isLoading) "Loading albums..." else "${folderMap.size - 1} folders • ${currentImages.size} photos",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.clickable { systemPickerLauncher.launch(arrayOf("image/*")) }
                ) {
                    Text(
                        text = "Files",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (folderMap.isEmpty() || currentImages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No images found.\nTap 'Files' to browse device storage.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Folder / Album Selection Chips
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(folderMap.keys.toList()) { folderName ->
                            val isSelected = folderName == selectedFolder
                            val count = folderMap[folderName]?.size ?: 0
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                modifier = Modifier.clickable { selectedFolder = folderName }
                            ) {
                                Text(
                                    text = "$folderName ($count)",
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Photos Grid with neat rounded cards and specular borders
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(currentImages.size) { index ->
                            val uri = currentImages[index]
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .size(86.dp)
                                    .clickable { onImageSelected(uri.toString()) }
                            ) {
                                AsyncImage(
                                    model = coil.request.ImageRequest.Builder(context)
                                        .data(uri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
