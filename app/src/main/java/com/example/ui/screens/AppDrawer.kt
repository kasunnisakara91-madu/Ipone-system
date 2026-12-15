package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.AppComponentKey
import com.example.data.AppInfo
import com.example.ui.components.AppGridLabel
import com.example.ui.components.AppIconImage
import com.example.ui.components.GlassSurface
import com.example.ui.components.IconWithOptionalBadge
import com.example.ui.theme.IosBlueDark
import com.example.ui.theme.IosRed
import com.example.ui.theme.LocalGlassTokens

private enum class DrawerViewMode {
    CATEGORIES,
    ALPHABETICAL
}

@Composable
fun AppDrawerScreen(
    installedApps: List<AppInfo>,
    recentApps: List<AppInfo>,
    hiddenPackages: Set<String>,
    badgeCounts: Map<String, Int>,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onAddToHome: (AppInfo, Boolean) -> Unit,
    onHidePackage: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val tokens = LocalGlassTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf(DrawerViewMode.CATEGORIES) }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val visibleApps = remember(installedApps, hiddenPackages) {
        installedApps.filter { it.packageName !in hiddenPackages }
    }

    val filteredApps = remember(visibleApps, searchQuery) {
        if (searchQuery.isBlank()) visibleApps
        else visibleApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.category.displayName.contains(searchQuery, ignoreCase = true)
        }
    }

    val groupedByCategory = remember(visibleApps) {
        AppCategory.entries.mapNotNull { cat ->
            val list = visibleApps.filter { it.category == cat }
            if (list.isEmpty()) null else cat to list
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.scrimColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 600.dp
        val categoryColumns = if (isWide) 3 else 2

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (selectedCategory != null) {
                                selectedCategory = null
                            } else {
                                onClose()
                            }
                        },
                        modifier = Modifier.testTag("drawer_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = tokens.textOnWallpaper
                        )
                    }
                    Text(
                        text = selectedCategory?.displayName ?: "App Library",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textOnWallpaper
                    )
                }

                // Categories vs A-Z toggle
                GlassSurface(
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (viewMode == DrawerViewMode.CATEGORIES) IosBlueDark else Color.Transparent,
                            modifier = Modifier
                                .testTag("drawer_mode_categories")
                                .clickable {
                                    viewMode = DrawerViewMode.CATEGORIES
                                    selectedCategory = null
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Categories view",
                                tint = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).size(18.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (viewMode == DrawerViewMode.ALPHABETICAL) IosBlueDark else Color.Transparent,
                            modifier = Modifier
                                .testTag("drawer_mode_alpha")
                                .clickable {
                                    viewMode = DrawerViewMode.ALPHABETICAL
                                    selectedCategory = null
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SortByAlpha,
                                contentDescription = "Alphabetical view",
                                tint = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search bar
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${visibleApps.size} installed apps") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_search_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                searchQuery.isNotBlank() -> {
                    AlphabeticalAppList(
                        apps = filteredApps,
                        badgeCounts = badgeCounts,
                        iconLoader = iconLoader,
                        onLaunchApp = onLaunchApp,
                        onAddToHome = onAddToHome,
                        onHidePackage = onHidePackage,
                        onOpenAppInfo = onOpenAppInfo,
                        onUninstallApp = onUninstallApp
                    )
                }
                selectedCategory != null -> {
                    val categoryApps = visibleApps.filter { it.category == selectedCategory }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isWide) 6 else 4),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(categoryApps, key = { it.key.serialize() }) { app ->
                            DrawerAppTile(
                                app = app,
                                badgeCount = badgeCounts[app.packageName] ?: 0,
                                iconLoader = iconLoader,
                                onLaunch = { onLaunchApp(app) },
                                onAddToHome = { onAddToHome(app, false) },
                                onAddToDock = { onAddToHome(app, true) },
                                onHide = { onHidePackage(app.packageName) },
                                onAppInfo = { onOpenAppInfo(app.packageName) },
                                onUninstall = { onUninstallApp(app.packageName) }
                            )
                        }
                    }
                }
                viewMode == DrawerViewMode.CATEGORIES -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (recentApps.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Recent Apps",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textOnWallpaper,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                GlassSurface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        items(recentApps.take(8), key = { "recent_${it.key.serialize()}" }) { app ->
                                            DrawerAppTile(
                                                app = app,
                                                badgeCount = badgeCounts[app.packageName] ?: 0,
                                                iconLoader = iconLoader,
                                                onLaunch = { onLaunchApp(app) },
                                                onAddToHome = { onAddToHome(app, false) },
                                                onAddToDock = { onAddToHome(app, true) },
                                                onHide = { onHidePackage(app.packageName) },
                                                onAppInfo = { onOpenAppInfo(app.packageName) },
                                                onUninstall = { onUninstallApp(app.packageName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val chunkedCategories = groupedByCategory.chunked(categoryColumns)
                        items(chunkedCategories) { rowCategories ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowCategories.forEach { (category, apps) ->
                                    CategoryClusterCard(
                                        category = category,
                                        apps = apps,
                                        iconLoader = iconLoader,
                                        onLaunchApp = onLaunchApp,
                                        onOpenCategory = { selectedCategory = category },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(categoryColumns - rowCategories.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                else -> {
                    AlphabeticalAppList(
                        apps = visibleApps,
                        badgeCounts = badgeCounts,
                        iconLoader = iconLoader,
                        onLaunchApp = onLaunchApp,
                        onAddToHome = onAddToHome,
                        onHidePackage = onHidePackage,
                        onOpenAppInfo = onOpenAppInfo,
                        onUninstallApp = onUninstallApp
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryClusterCard(
    category: AppCategory,
    apps: List<AppInfo>,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenCategory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .clickable { onOpenCategory() },
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val topThree = apps.take(3)
            val remaining = apps.drop(3)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                topThree.getOrNull(0)?.let { app ->
                    AppIconImage(
                        key = app.key,
                        contentDescription = app.label,
                        iconLoader = iconLoader,
                        size = 56.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLaunchApp(app) }
                    )
                }
                topThree.getOrNull(1)?.let { app ->
                    AppIconImage(
                        key = app.key,
                        contentDescription = app.label,
                        iconLoader = iconLoader,
                        size = 56.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLaunchApp(app) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (topThree.size >= 3) {
                    val third = topThree[2]
                    AppIconImage(
                        key = third.key,
                        contentDescription = third.label,
                        iconLoader = iconLoader,
                        size = 56.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLaunchApp(third) }
                    )
                }
                if (remaining.isNotEmpty()) {
                    // 2x2 mini preview tile that opens category
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { onOpenCategory() }
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                remaining.getOrNull(0)?.let {
                                    AppIconImage(it.key, null, iconLoader, 20.dp)
                                }
                                remaining.getOrNull(1)?.let {
                                    AppIconImage(it.key, null, iconLoader, 20.dp)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                remaining.getOrNull(2)?.let {
                                    AppIconImage(it.key, null, iconLoader, 20.dp)
                                }
                                remaining.getOrNull(3)?.let {
                                    AppIconImage(it.key, null, iconLoader, 20.dp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = category.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textOnWallpaper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${apps.size} apps",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.subTextOnWallpaper
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlphabeticalAppList(
    apps: List<AppInfo>,
    badgeCounts: Map<String, Int>,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onAddToHome: (AppInfo, Boolean) -> Unit,
    onHidePackage: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val grouped = remember(apps) {
        apps.groupBy { app ->
            val first = app.label.firstOrNull()?.uppercaseChar() ?: '#'
            if (first.isLetter()) first.toString() else "#"
        }
    }

    if (apps.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No matching apps found",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.subTextOnWallpaper
            )
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        grouped.forEach { (letter, groupApps) ->
            item(key = "header_$letter") {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = IosBlueDark,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp)
                )
            }
            items(groupApps, key = { it.key.serialize() }) { app ->
                var showMenu by remember { mutableStateOf(false) }
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .combinedClickable(
                            onClick = { onLaunchApp(app) },
                            onLongClick = { showMenu = true }
                        ),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconWithOptionalBadge(
                            badgeCount = badgeCounts[app.packageName] ?: 0,
                            showRemove = false
                        ) {
                            AppIconImage(
                                key = app.key,
                                contentDescription = app.label,
                                iconLoader = iconLoader,
                                size = 46.dp
                            )
                        }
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
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                contentDescription = "App options",
                                tint = tokens.subTextOnWallpaper
                            )
                        }
                    }

                    AppContextDropdown(
                        expanded = showMenu,
                        app = app,
                        onDismiss = { showMenu = false },
                        onAddToHome = { onAddToHome(app, false) },
                        onAddToDock = { onAddToHome(app, true) },
                        onHide = { onHidePackage(app.packageName) },
                        onAppInfo = { onOpenAppInfo(app.packageName) },
                        onUninstall = { onUninstallApp(app.packageName) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppTile(
    app: AppInfo,
    badgeCount: Int,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onLaunch: () -> Unit,
    onAddToHome: () -> Unit,
    onAddToDock: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = { showMenu = true }
            )
            .padding(4.dp)
    ) {
        IconWithOptionalBadge(badgeCount = badgeCount, showRemove = false) {
            AppIconImage(
                key = app.key,
                contentDescription = app.label,
                iconLoader = iconLoader,
                size = 56.dp
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        AppGridLabel(text = app.label)

        AppContextDropdown(
            expanded = showMenu,
            app = app,
            onDismiss = { showMenu = false },
            onAddToHome = onAddToHome,
            onAddToDock = onAddToDock,
            onHide = onHide,
            onAppInfo = onAppInfo,
            onUninstall = onUninstall
        )
    }
}

@Composable
private fun AppContextDropdown(
    expanded: Boolean,
    app: AppInfo,
    onDismiss: () -> Unit,
    onAddToHome: () -> Unit,
    onAddToDock: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Add to Home Screen") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null) },
            onClick = {
                onDismiss()
                onAddToHome()
            }
        )
        DropdownMenuItem(
            text = { Text("Pin to Dock") },
            leadingIcon = { Icon(Icons.Rounded.Dock, contentDescription = null) },
            onClick = {
                onDismiss()
                onAddToDock()
            }
        )
        DropdownMenuItem(
            text = { Text("Hide from Library") },
            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
            onClick = {
                onDismiss()
                onHide()
            }
        )
        DropdownMenuItem(
            text = { Text("App Info") },
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            onClick = {
                onDismiss()
                onAppInfo()
            }
        )
        if (!app.isSystemApp) {
            DropdownMenuItem(
                text = { Text("Uninstall", color = IosRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = IosRed) },
                onClick = {
                    onDismiss()
                    onUninstall()
                }
            )
        }
    }
}
