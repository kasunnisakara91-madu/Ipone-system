package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.manager.BatteryStatus
import com.example.manager.ControlCenterManager
import com.example.ui.components.GlassSurface
import com.example.ui.theme.IosBlueDark
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.LocalGlassTokens

@Composable
fun ControlCenterScreen(
    controlCenterManager: ControlCenterManager,
    batteryStatus: BatteryStatus,
    torchAvailable: Boolean,
    isTorchOn: Boolean,
    volumeFraction: Float,
    windowBrightness: Float,
    onOpenWallpapers: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val tokens = LocalGlassTokens.current
    val autoRotateEnabled = remember { controlCenterManager.isAutoRotateEnabled() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.scrimColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable { onClose() }
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .clickable(enabled = false) {},
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Control Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textOnWallpaper
                    )
                    Text(
                        text = "System panels & quick hardware controls",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.subTextOnWallpaper
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("control_center_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Control Center",
                        tint = tokens.textOnWallpaper
                    )
                }
            }

            // Row 1: Connectivity Cluster + Battery & Display Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ControlTileCircle(
                                icon = Icons.Rounded.Wifi,
                                label = "Wi-Fi",
                                activeColor = IosBlueDark,
                                isActive = true,
                                testTag = "cc_wifi_btn",
                                onClick = { controlCenterManager.openWifiSettings() }
                            )
                            ControlTileCircle(
                                icon = Icons.Rounded.Bluetooth,
                                label = "Bluetooth",
                                activeColor = IosBlueDark,
                                isActive = true,
                                testTag = "cc_bluetooth_btn",
                                onClick = { controlCenterManager.openBluetoothSettings() }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ControlTileCircle(
                                icon = Icons.Rounded.AirplanemodeActive,
                                label = "Airplane",
                                activeColor = IosOrange,
                                isActive = false,
                                testTag = "cc_airplane_btn",
                                onClick = { controlCenterManager.openAirplaneModeSettings() }
                            )
                            ControlTileCircle(
                                icon = Icons.Rounded.Settings,
                                label = "Android",
                                activeColor = Color(0xFF64748B),
                                isActive = false,
                                testTag = "cc_android_settings_btn",
                                onClick = { controlCenterManager.openSystemSettings() }
                            )
                        }
                    }
                }

                // Battery Status Card
                GlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(148.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (batteryStatus.isCharging) {
                                    Icons.Rounded.BatteryChargingFull
                                } else {
                                    Icons.Rounded.BatteryStd
                                },
                                contentDescription = "Battery",
                                tint = if (batteryStatus.isCharging) IosGreen else tokens.textOnWallpaper,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = batteryStatus.statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (batteryStatus.isCharging) IosGreen else tokens.subTextOnWallpaper
                            )
                        }
                        Column {
                            Text(
                                text = "${batteryStatus.levelPercent}%",
                                style = MaterialTheme.typography.displayMedium,
                                color = tokens.textOnWallpaper
                            )
                            Text(
                                text = "Device Battery",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.subTextOnWallpaper
                            )
                        }
                    }
                }
            }

            // Row 2: Brightness & Volume Vertical Pill Sliders + Quick Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                VerticalControlPill(
                    title = "Brightness",
                    fraction = windowBrightness,
                    icon = Icons.Rounded.BrightnessHigh,
                    testTag = "cc_brightness_slider",
                    onFractionChange = { controlCenterManager.setWindowBrightness(it) },
                    onLongAction = { controlCenterManager.openDisplaySettings() },
                    modifier = Modifier.weight(1f)
                )

                VerticalControlPill(
                    title = "Volume",
                    fraction = volumeFraction,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    testTag = "cc_volume_slider",
                    onFractionChange = { controlCenterManager.setVolumeFraction(it) },
                    onLongAction = { controlCenterManager.openSoundSettings() },
                    modifier = Modifier.weight(1f)
                )

                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Flashlight Tile
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(enabled = torchAvailable) {
                                controlCenterManager.toggleTorch()
                            }
                            .testTag("cc_flashlight_btn"),
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = if (isTorchOn) IosOrange.copy(alpha = 0.82f) else tokens.panelSurface,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = "Flashlight",
                                tint = if (isTorchOn) Color.White else tokens.textOnWallpaper,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Flashlight",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isTorchOn) Color.White else tokens.textOnWallpaper
                                )
                                Text(
                                    text = when {
                                        !torchAvailable -> "Unavailable"
                                        isTorchOn -> "On"
                                        else -> "Off"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTorchOn) Color.White.copy(alpha = 0.9f) else tokens.subTextOnWallpaper
                                )
                            }
                        }
                    }

                    // Rotation & Display shortcut
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { controlCenterManager.openDisplaySettings() }
                            .testTag("cc_rotation_btn"),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = "Rotation & Display",
                                tint = if (autoRotateEnabled) IosBlueDark else tokens.textOnWallpaper,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Rotation",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textOnWallpaper
                                )
                                Text(
                                    text = if (autoRotateEnabled) "Auto-Rotate On" else "Locked • Tap for Display",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.subTextOnWallpaper
                                )
                            }
                        }
                    }
                }
            }

            // Row 3: Quick Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickShortcutTile(
                    icon = Icons.Rounded.DisplaySettings,
                    title = "Display",
                    onClick = { controlCenterManager.openDisplaySettings() },
                    modifier = Modifier.weight(1f)
                )
                QuickShortcutTile(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Wallpapers",
                    onClick = {
                        onClose()
                        onOpenWallpapers()
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickShortcutTile(
                    icon = Icons.Rounded.Tune,
                    title = "Launcher",
                    onClick = {
                        onClose()
                        onOpenLauncherSettings()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ControlTileCircle(
    icon: ImageVector,
    label: String,
    activeColor: Color,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(4.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isActive) activeColor else Color.White.copy(alpha = 0.16f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.subTextOnWallpaper
        )
    }
}

@Composable
private fun VerticalControlPill(
    title: String,
    fraction: Float,
    icon: ImageVector,
    testTag: String,
    onFractionChange: (Float) -> Unit,
    onLongAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(154.dp)
                .clip(RoundedCornerShape(28.dp))
                .pointerInput(fraction) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val delta = -dragAmount / size.height.toFloat()
                        onFractionChange((fraction + delta).coerceIn(0.05f, 1f))
                    }
                }
                .clickable { onLongAction() }
                .testTag(testTag),
            shape = RoundedCornerShape(28.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction.coerceIn(0.08f, 1f))
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.84f))
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (fraction > 0.3f) Color(0xFF0F172A) else tokens.textOnWallpaper,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "$title ${(fraction * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = tokens.subTextOnWallpaper
        )
    }
}

@Composable
private fun QuickShortcutTile(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tokens.textOnWallpaper,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textOnWallpaper
            )
        }
    }
}
