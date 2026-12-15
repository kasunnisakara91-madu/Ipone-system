package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppComponentKey
import com.example.data.AppInfo
import com.example.manager.ControlCenterManager
import com.example.manager.LauncherDestination
import com.example.ui.components.AppGridLabel
import com.example.ui.components.AppIconImage
import com.example.ui.components.GlassSurface
import com.example.ui.theme.IosBlueDark
import com.example.ui.theme.LocalGlassTokens

@Composable
fun SearchScreen(
    installedApps: List<AppInfo>,
    recentApps: List<AppInfo>,
    hiddenPackages: Set<String>,
    controlCenterManager: ControlCenterManager,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val searchableApps = remember(installedApps, hiddenPackages) {
        installedApps.filter { it.packageName !in hiddenPackages }
    }

    val matchedApps = remember(searchableApps, query) {
        if (query.isBlank()) emptyList()
        else searchableApps.filter { it.label.contains(query, ignoreCase = true) }
    }

    val quickActions = remember {
        listOf(
            Triple("Wi-Fi Settings", Icons.Rounded.Wifi) { controlCenterManager.openWifiSettings() },
            Triple("Bluetooth Settings", Icons.Rounded.Bluetooth) { controlCenterManager.openBluetoothSettings() },
            Triple("Wallpapers", Icons.Rounded.Wallpaper) { onNavigate(LauncherDestination.Wallpapers) },
            Triple("Launcher Settings", Icons.Rounded.Settings) { onNavigate(LauncherDestination.Settings) }
        )
    }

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
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .clickable(enabled = false) {},
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Spotlight Search") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spotlight_search_input")
                    )
                }

                GlassSurface(
                    modifier = Modifier
                        .clickable { onClose() }
                        .testTag("spotlight_cancel_btn"),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textOnWallpaper
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (query.isBlank() && recentApps.isNotEmpty()) {
                    item {
                        Text(
                            text = "Suggestions",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textOnWallpaper
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                items(recentApps.take(6), key = { "spot_${it.key.serialize()}" }) { app ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(68.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onLaunchApp(app) }
                                            .padding(4.dp)
                                    ) {
                                        AppIconImage(app.key, app.label, iconLoader, 54.dp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        AppGridLabel(app.label)
                                    }
                                }
                            }
                        }
                    }
                }

                if (matchedApps.isNotEmpty()) {
                    item {
                        Text(
                            text = "Applications",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textOnWallpaper
                        )
                    }
                    items(matchedApps, key = { "search_${it.key.serialize()}" }) { app ->
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onLaunchApp(app) },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppIconImage(app.key, app.label, iconLoader, 46.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textOnWallpaper,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.category.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.subTextOnWallpaper
                                    )
                                }
                            }
                        }
                    }
                }

                val filteredActions = quickActions.filter { (label, _, _) ->
                    query.isBlank() || label.contains(query, ignoreCase = true)
                }
                if (filteredActions.isNotEmpty()) {
                    item {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textOnWallpaper
                        )
                    }
                    items(filteredActions, key = { it.first }) { (label, icon, action) ->
                        QuickSearchActionRow(label = label, icon = icon, onClick = action)
                    }
                }

                if (query.isNotBlank()) {
                    item {
                        QuickSearchActionRow(
                            label = "Search web for \"$query\"",
                            icon = Icons.Rounded.Public,
                            onClick = {
                                val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSearchActionRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = IosBlueDark,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textOnWallpaper
            )
        }
    }
}
