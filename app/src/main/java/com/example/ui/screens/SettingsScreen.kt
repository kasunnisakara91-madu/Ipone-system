package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnimationSpeed
import com.example.data.AppInfo
import com.example.data.GestureAction
import com.example.data.IconSizeOption
import com.example.data.ThemeMode
import com.example.ui.components.GlassSurface
import com.example.ui.theme.IosBlueDark
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosRed
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.LauncherUiState

@Composable
fun SettingsScreen(
    uiState: LauncherUiState,
    onSetIconSize: (IconSizeOption) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetDockCount: (Int) -> Unit,
    onSetShowAppLabels: (Boolean) -> Unit,
    onSetAnimationSpeed: (AnimationSpeed) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSwipeUp: (GestureAction) -> Unit,
    onSetSwipeDown: (GestureAction) -> Unit,
    onSetDoubleTap: (GestureAction) -> Unit,
    onSetLongPress: (GestureAction) -> Unit,
    onSetNotificationBadges: (Boolean) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onToggleHiddenPackage: (String) -> Unit,
    onOpenWallpapers: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onResetSettings: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val tokens = LocalGlassTokens.current
    val settings = uiState.settings
    var showResetConfirm by remember { mutableStateOf(false) }
    var showHiddenAppsDialog by remember { mutableStateOf(false) }
    var showNotifExplainer by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.scrimColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("settings_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = tokens.textOnWallpaper
                    )
                }
                Text(
                    text = "Launcher Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textOnWallpaper
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Default Home App Section
                SettingsSectionCard(title = "System Home Integration") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = if (uiState.isDefaultLauncher) IosGreen else IosBlueDark
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Default Home Launcher",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textOnWallpaper
                                )
                                Text(
                                    text = if (uiState.isDefaultLauncher) {
                                        "BEST iOS is active as your Home app"
                                    } else {
                                        "Not set as default Home yet"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (uiState.isDefaultLauncher) IosGreen else tokens.subTextOnWallpaper
                                )
                            }
                        }
                        Button(
                            onClick = onRequestDefaultLauncher,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("settings_default_home_btn")
                        ) {
                            Text(if (uiState.isDefaultLauncher) "Manage" else "Set Home")
                        }
                    }
                }

                // Appearance & Theme
                SettingsSectionCard(title = "Appearance & Wallpapers") {
                    Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = tokens.subTextOnWallpaper)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenWallpapers() }
                            .padding(vertical = 6.dp)
                            .testTag("settings_wallpapers_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = IosBlueDark)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Wallpaper Studio", style = MaterialTheme.typography.titleMedium, color = tokens.textOnWallpaper)
                                Text("Built-in themes & cropped gallery photos", style = MaterialTheme.typography.bodyMedium, color = tokens.subTextOnWallpaper)
                            }
                        }
                        Text("Open", color = IosBlueDark, style = MaterialTheme.typography.labelMedium)
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Text("Animation Speed", style = MaterialTheme.typography.labelMedium, color = tokens.subTextOnWallpaper)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationSpeed.entries.forEach { speed ->
                            FilterChip(
                                selected = settings.animationSpeed == speed,
                                onClick = { onSetAnimationSpeed(speed) },
                                label = { Text(speed.label) }
                            )
                        }
                    }
                }

                // Home Screen Layout
                SettingsSectionCard(title = "Home Grid & Dock") {
                    Text("Icon Size", style = MaterialTheme.typography.labelMedium, color = tokens.subTextOnWallpaper)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconSizeOption.entries.forEach { opt ->
                            FilterChip(
                                selected = settings.iconSize == opt,
                                onClick = { onSetIconSize(opt) },
                                label = { Text(opt.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Text("Grid Columns", style = MaterialTheme.typography.labelMedium, color = tokens.subTextOnWallpaper)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 5).forEach { cols ->
                            FilterChip(
                                selected = settings.gridColumns == cols,
                                onClick = { onSetGridColumns(cols) },
                                label = { Text("$cols Columns") }
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Text("Dock Icon Count", style = MaterialTheme.typography.labelMedium, color = tokens.subTextOnWallpaper)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5).forEach { count ->
                            FilterChip(
                                selected = settings.dockIconCount == count,
                                onClick = { onSetDockCount(count) },
                                label = { Text("$count Icons") }
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show App Labels", style = MaterialTheme.typography.titleMedium, color = tokens.textOnWallpaper)
                            Text("Display app names beneath Home icons", style = MaterialTheme.typography.bodyMedium, color = tokens.subTextOnWallpaper)
                        }
                        Switch(
                            checked = settings.showAppLabels,
                            onCheckedChange = onSetShowAppLabels,
                            modifier = Modifier.testTag("settings_labels_switch")
                        )
                    }
                }

                // Gestures
                SettingsSectionCard(title = "Gestures") {
                    GesturePickerRow(
                        label = "Swipe Up",
                        current = settings.swipeUpAction,
                        onSelect = onSetSwipeUp
                    )
                    HorizontalDivider(color = tokens.panelBorder)
                    GesturePickerRow(
                        label = "Swipe Down",
                        current = settings.swipeDownAction,
                        onSelect = onSetSwipeDown
                    )
                    HorizontalDivider(color = tokens.panelBorder)
                    GesturePickerRow(
                        label = "Double Tap",
                        current = settings.doubleTapAction,
                        onSelect = onSetDoubleTap
                    )
                    HorizontalDivider(color = tokens.panelBorder)
                    GesturePickerRow(
                        label = "Long Press Empty Space",
                        current = settings.longPressAction,
                        onSelect = onSetLongPress
                    )
                }

                // Notification Badges & Hidden Apps
                SettingsSectionCard(title = "Notification Badges & Privacy") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = IosBlueDark)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Notification Badges", style = MaterialTheme.typography.titleMedium, color = tokens.textOnWallpaper)
                                Text(
                                    text = if (uiState.isNotificationAccessGranted) {
                                        "Permission granted • Count-only mode"
                                    } else {
                                        "Requires optional Notification Access"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.subTextOnWallpaper
                                )
                            }
                        }
                        Switch(
                            checked = settings.notificationBadgesEnabled,
                            onCheckedChange = { enabled ->
                                onSetNotificationBadges(enabled)
                                if (enabled && !uiState.isNotificationAccessGranted) {
                                    showNotifExplainer = true
                                }
                            },
                            modifier = Modifier.testTag("settings_badges_switch")
                        )
                    }

                    if (settings.notificationBadgesEnabled && !uiState.isNotificationAccessGranted) {
                        Button(
                            onClick = { showNotifExplainer = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Notification Badge Access")
                        }
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showHiddenAppsDialog = true }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = IosBlueDark)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Hidden Apps", style = MaterialTheme.typography.titleMedium, color = tokens.textOnWallpaper)
                                Text("${settings.hiddenPackages.size} hidden from Home & Library", style = MaterialTheme.typography.bodyMedium, color = tokens.subTextOnWallpaper)
                            }
                        }
                        Text("Manage", color = IosBlueDark, style = MaterialTheme.typography.labelMedium)
                    }

                    HorizontalDivider(color = tokens.panelBorder)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = IosGreen)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Local-first privacy: no login, no analytics, and zero notification content stored or uploaded.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.subTextOnWallpaper
                        )
                    }
                }

                // Reset
                SettingsSectionCard(title = "Reset") {
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IosRed),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reset_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset Settings & Home Layout")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset BEST iOS?") },
            text = { Text("This restores default settings, wallpapers, folders, and Home pages.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetSettings()
                    }
                ) {
                    Text("Reset", color = IosRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showNotifExplainer) {
        AlertDialog(
            onDismissRequest = { showNotifExplainer = false },
            title = { Text("Enable Notification Badges") },
            text = { Text(stringResource(R.string.notification_access_explanation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotifExplainer = false
                        onOpenNotificationAccessSettings()
                    }
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifExplainer = false }) { Text("Not Now") }
            }
        )
    }

    if (showHiddenAppsDialog) {
        val hiddenApps: List<AppInfo> = uiState.installedApps.filter {
            it.packageName in settings.hiddenPackages
        }.distinctBy { it.packageName }

        AlertDialog(
            onDismissRequest = { showHiddenAppsDialog = false },
            title = { Text("Hidden Applications") },
            text = {
                if (hiddenApps.isEmpty()) {
                    Text("No apps are currently hidden. Long press any app icon to hide it.")
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(hiddenApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.label, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onToggleHiddenPackage(app.packageName) }) {
                                    Text("Unhide")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenAppsDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.subTextOnWallpaper,
            modifier = Modifier.padding(start = 6.dp)
        )
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun GesturePickerRow(
    label: String,
    current: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textOnWallpaper
            )
            Text(
                text = current.label,
                style = MaterialTheme.typography.bodyMedium,
                color = IosBlueDark
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GestureAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        expanded = false
                        onSelect(action)
                    }
                )
            }
        }
    }
}
