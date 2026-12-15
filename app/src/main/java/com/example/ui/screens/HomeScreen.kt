package com.example.ui.screens

import android.appwidget.AppWidgetHostView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AppComponentKey
import com.example.data.AppInfo
import com.example.data.HomeItem
import com.example.manager.GestureManager
import com.example.manager.LauncherDestination
import com.example.manager.WidgetManager
import com.example.ui.components.AppGridLabel
import com.example.ui.components.AppIconImage
import com.example.ui.components.FolderTilePreview
import com.example.ui.components.GlassSurface
import com.example.ui.components.IconWithOptionalBadge
import com.example.ui.components.jiggleAnimation
import com.example.ui.theme.IosBlueDark
import com.example.ui.theme.IosRed
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    widgetManager: WidgetManager,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onLaunchApp: (AppComponentKey) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onActivePageChanged: (Int) -> Unit,
    onOpenFolder: (Long?) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onRemoveAppFromFolder: (Long, AppComponentKey) -> Unit,
    onSwapItems: (Long, Long) -> Unit,
    onCreateFolder: (Long, Long) -> Unit,
    onAddToFolder: (Long, Long) -> Unit,
    onMoveItemToPage: (Long, Int) -> Unit,
    onRemoveHomeItem: (HomeItem) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onResizeWidget: (Long, Int, Int) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onDismissDefaultBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val tokens = LocalGlassTokens.current
    val appMap = remember(uiState.installedApps) {
        uiState.installedApps.associateBy { it.key.serialize() }
    }

    val dockShortcuts = remember(uiState.homeItems, settings.dockIconCount) {
        uiState.homeItems
            .filterIsInstance<HomeItem.AppShortcut>()
            .filter { it.isDock }
            .sortedBy { it.orderIndex }
            .take(settings.dockIconCount)
    }

    val pageCount = remember(uiState.totalPages, uiState.isEditMode) {
        if (uiState.isEditMode) uiState.totalPages + 1 else uiState.totalPages
    }
    val pagerState = rememberPagerState(
        initialPage = uiState.activeHomePage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
        pageCount = { pageCount }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        onActivePageChanged(pagerState.currentPage)
    }

    LaunchedEffect(uiState.activeHomePage) {
        if (uiState.activeHomePage in 0 until pageCount && pagerState.currentPage != uiState.activeHomePage) {
            pagerState.animateScrollToPage(uiState.activeHomePage)
        }
    }

    // Drag-and-drop state in edit mode
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragFingerOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetId by remember { mutableStateOf<Long?>(null) }
    val itemBounds = remember { mutableStateMapOf<Long, Rect>() }

    // Clock ticker for iOS lock/home date-time display
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    var verticalDragAccumulator by remember { mutableFloatStateOf(0f) }
    var dragStartX by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(settings, uiState.isEditMode) {
                detectTapGestures(
                    onDoubleTap = {
                        GestureManager.resolveAction(
                            action = settings.doubleTapAction,
                            onNavigate = onNavigate,
                            onToggleEditMode = { onToggleEditMode(!uiState.isEditMode) }
                        )
                    },
                    onLongPress = {
                        GestureManager.resolveAction(
                            action = settings.longPressAction,
                            onNavigate = onNavigate,
                            onToggleEditMode = { onToggleEditMode(!uiState.isEditMode) }
                        )
                    }
                )
            }
            .pointerInput(settings) {
                val widthPx = size.width.toFloat()
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        verticalDragAccumulator = 0f
                        dragStartX = startOffset.x
                    },
                    onVerticalDrag = { _, dragAmount ->
                        verticalDragAccumulator += dragAmount
                    },
                    onDragEnd = {
                        when {
                            verticalDragAccumulator < -90f -> {
                                GestureManager.resolveAction(
                                    action = settings.swipeUpAction,
                                    onNavigate = onNavigate,
                                    onToggleEditMode = { onToggleEditMode(!uiState.isEditMode) }
                                )
                            }
                            verticalDragAccumulator > 90f -> {
                                // Top-right quadrant swipe down opens Control Center like iOS 18/26
                                if (dragStartX > widthPx * 0.58f) {
                                    onNavigate(LauncherDestination.ControlCenter)
                                } else {
                                    GestureManager.resolveAction(
                                        action = settings.swipeDownAction,
                                        onNavigate = onNavigate,
                                        onToggleEditMode = { onToggleEditMode(!uiState.isEditMode) }
                                    )
                                }
                            }
                        }
                        verticalDragAccumulator = 0f
                    }
                )
            }
    ) {
        val isWideLayout = maxWidth >= 600.dp
        val effectiveColumns = if (isWideLayout) (settings.gridColumns + 2).coerceAtMost(7) else settings.gridColumns
        val iconDp = settings.iconSize.iconDp.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: either Edit Mode controls OR minimal status quick controls
            AnimatedVisibility(visible = uiState.isEditMode) {
                EditModeTopBar(
                    onAddWidget = onOpenWidgetPicker,
                    onOpenWallpapers = { onNavigate(LauncherDestination.Wallpapers) },
                    onOpenSettings = { onNavigate(LauncherDestination.Settings) },
                    onDone = { onToggleEditMode(false) }
                )
            }

            if (!uiState.isEditMode) {
                QuickTopBar(
                    onOpenControlCenter = { onNavigate(LauncherDestination.ControlCenter) },
                    onOpenSettings = { onNavigate(LauncherDestination.Settings) },
                    onOpenAppDrawer = { onNavigate(LauncherDestination.AppDrawer) }
                )
            }

            // Default Launcher prompt banner (only if not default and not dismissed)
            AnimatedVisibility(
                visible = !uiState.isDefaultLauncher &&
                    !settings.defaultLauncherBannerDismissed &&
                    !uiState.isEditMode
            ) {
                DefaultLauncherBanner(
                    onSetDefault = onRequestDefaultLauncher,
                    onDismiss = onDismissDefaultBanner
                )
            }

            // Multi-page Home Pager
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = draggingItem == null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val pageItems = remember(uiState.homeItems, pageIndex, settings.hiddenPackages) {
                    uiState.homeItems
                        .filter { item ->
                            item.page == pageIndex &&
                                !(item is HomeItem.AppShortcut && item.isDock) &&
                                !(item is HomeItem.AppShortcut && item.packageName in settings.hiddenPackages)
                        }
                        .sortedBy { it.orderIndex }
                }

                val widgets = remember(pageItems) { pageItems.filterIsInstance<HomeItem.Widget>() }
                val iconsAndFolders = remember(pageItems) {
                    pageItems.filter { it !is HomeItem.Widget }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    if (pageIndex == 0) {
                        IosDateTimeHeader(
                            timeMillis = currentTimeMillis,
                            textColor = tokens.textOnWallpaper,
                            subTextColor = tokens.subTextOnWallpaper
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Render any Android AppWidgets placed on this page
                    widgets.forEach { widget ->
                        HomeWidgetCard(
                            widget = widget,
                            widgetManager = widgetManager,
                            isEditMode = uiState.isEditMode,
                            onResize = { newX, newY -> onResizeWidget(widget.id, newX, newY) },
                            onRemove = { onRemoveHomeItem(widget) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (iconsAndFolders.isEmpty() && widgets.isEmpty()) {
                        EmptyHomePageCard(
                            pageIndex = pageIndex,
                            onAddWidget = onOpenWidgetPicker,
                            onOpenAppDrawer = { onNavigate(LauncherDestination.AppDrawer) }
                        )
                    } else {
                        // Responsive grid of apps & folders
                        val rows = remember(iconsAndFolders, effectiveColumns) {
                            iconsAndFolders.chunked(effectiveColumns)
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rows.forEachIndexed { rowIdx, rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    for (colIdx in 0 until effectiveColumns) {
                                        val item = rowItems.getOrNull(colIdx)
                                        if (item == null) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        } else {
                                            val appInfo = if (item is HomeItem.AppShortcut) {
                                                appMap[item.componentKey.serialize()]
                                            } else null
                                            val badgeCount = if (item is HomeItem.AppShortcut) {
                                                uiState.badgeCounts[item.packageName] ?: 0
                                            } else if (item is HomeItem.Folder) {
                                                item.apps.sumOf { uiState.badgeCounts[it.packageName] ?: 0 }
                                            } else 0

                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.TopCenter
                                            ) {
                                                HomeGridTile(
                                                    item = item,
                                                    appInfo = appInfo,
                                                    allItemsOnHome = uiState.homeItems,
                                                    iconSize = iconDp,
                                                    showLabel = settings.showAppLabels,
                                                    badgeCount = badgeCount,
                                                    isEditMode = uiState.isEditMode,
                                                    isDropHovered = hoveredTargetId == item.id,
                                                    seed = (rowIdx * effectiveColumns + colIdx),
                                                    iconLoader = iconLoader,
                                                    onBoundsChanged = { rect -> itemBounds[item.id] = rect },
                                                    onClick = {
                                                        if (uiState.isEditMode) {
                                                            if (item is HomeItem.Folder) onOpenFolder(item.id)
                                                        } else {
                                                            when (item) {
                                                                is HomeItem.AppShortcut -> onLaunchApp(item.componentKey)
                                                                is HomeItem.Folder -> onOpenFolder(item.id)
                                                                is HomeItem.Widget -> Unit
                                                            }
                                                        }
                                                    },
                                                    onEnterEditMode = { onToggleEditMode(true) },
                                                    onMoveToPage = { delta ->
                                                        onMoveItemToPage(item.id, (item.page + delta).coerceAtLeast(0))
                                                    },
                                                    onRemove = { onRemoveHomeItem(item) },
                                                    onHidePackage = {
                                                        if (item is HomeItem.AppShortcut) onHidePackage(item.packageName)
                                                    },
                                                    onAppInfo = {
                                                        if (item is HomeItem.AppShortcut) onOpenAppInfo(item.packageName)
                                                    },
                                                    onUninstall = {
                                                        if (item is HomeItem.AppShortcut) onUninstallApp(item.packageName)
                                                    },
                                                    onAddToExistingFolder = { folderId ->
                                                        if (item is HomeItem.AppShortcut) {
                                                            onAddToFolder(item.id, folderId)
                                                        }
                                                    },
                                                    onDragStart = { startRoot ->
                                                        draggingItem = item
                                                        dragFingerOffset = startRoot
                                                    },
                                                    onDragMove = { delta ->
                                                        dragFingerOffset += delta
                                                        hoveredTargetId = itemBounds.entries.firstOrNull { (id, rect) ->
                                                            id != item.id && rect.contains(dragFingerOffset)
                                                        }?.key
                                                    },
                                                    onDragEnd = {
                                                        val targetId = hoveredTargetId
                                                        val currentDrag = draggingItem
                                                        if (currentDrag != null && targetId != null) {
                                                            val targetItem = uiState.homeItems.firstOrNull { it.id == targetId }
                                                            when {
                                                                currentDrag is HomeItem.AppShortcut && targetItem is HomeItem.AppShortcut && !targetItem.isDock -> {
                                                                    onCreateFolder(currentDrag.id, targetItem.id)
                                                                }
                                                                currentDrag is HomeItem.AppShortcut && targetItem is HomeItem.Folder -> {
                                                                    onAddToFolder(currentDrag.id, targetItem.id)
                                                                }
                                                                else -> {
                                                                    onSwapItems(currentDrag.id, targetId)
                                                                }
                                                            }
                                                        }
                                                        draggingItem = null
                                                        hoveredTargetId = null
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // Page indicator dots + iOS Search pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                repeat(pageCount) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(if (active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.4f)
                            )
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }

            GlassSurface(
                modifier = Modifier
                    .testTag("home_search_pill")
                    .clickable { onNavigate(LauncherDestination.Search) },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = tokens.textOnWallpaper,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textOnWallpaper
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Frosted Dock
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("home_dock"),
                shape = RoundedCornerShape(30.dp),
                backgroundColor = tokens.dockSurface,
                borderColor = tokens.dockBorder,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dockShortcuts.isEmpty()) {
                        Text(
                            text = "Tap App Library to pin Dock apps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.subTextOnWallpaper
                        )
                    } else {
                        dockShortcuts.forEachIndexed { idx, dockItem ->
                            val app = appMap[dockItem.componentKey.serialize()]
                            val badge = uiState.badgeCounts[dockItem.packageName] ?: 0
                            Box(
                                modifier = Modifier
                                    .jiggleAnimation(uiState.isEditMode, seed = idx)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (uiState.isEditMode) {
                                            onRemoveHomeItem(dockItem)
                                        } else {
                                            onLaunchApp(dockItem.componentKey)
                                        }
                                    }
                                    .padding(2.dp)
                            ) {
                                IconWithOptionalBadge(
                                    badgeCount = badge,
                                    showRemove = uiState.isEditMode
                                ) {
                                    AppIconImage(
                                        key = dockItem.componentKey,
                                        contentDescription = app?.label ?: dockItem.packageName,
                                        iconLoader = iconLoader,
                                        size = iconDp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating dragged icon overlay
        draggingItem?.let { item ->
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragFingerOffset.x - 40f).roundToInt(),
                            (dragFingerOffset.y - 120f).roundToInt()
                        )
                    }
            ) {
                when (item) {
                    is HomeItem.AppShortcut -> AppIconImage(
                        key = item.componentKey,
                        contentDescription = null,
                        iconLoader = iconLoader,
                        size = iconDp * 1.1f
                    )
                    is HomeItem.Folder -> FolderTilePreview(
                        apps = item.apps,
                        iconLoader = iconLoader,
                        size = iconDp * 1.1f
                    )
                    is HomeItem.Widget -> Unit
                }
            }
        }

        // Open Folder Modal
        val openFolder = uiState.homeItems
            .filterIsInstance<HomeItem.Folder>()
            .firstOrNull { it.id == uiState.openFolderId }

        AnimatedVisibility(
            visible = openFolder != null,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.88f)
        ) {
            openFolder?.let { folder ->
                FolderOverlayDialog(
                    folder = folder,
                    appMap = appMap,
                    badgeCounts = uiState.badgeCounts,
                    iconLoader = iconLoader,
                    onDismiss = { onOpenFolder(null) },
                    onRename = { newTitle -> onRenameFolder(folder.id, newTitle) },
                    onLaunchApp = { key -> onLaunchApp(key) },
                    onRemoveAppFromFolder = { key -> onRemoveAppFromFolder(folder.id, key) }
                )
            }
        }
    }
}

@Composable
private fun QuickTopBar(
    onOpenControlCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppDrawer: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassSurface(
            modifier = Modifier
                .testTag("home_app_library_btn")
                .clickable { onOpenAppDrawer() },
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "App Library",
                    tint = tokens.textOnWallpaper,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textOnWallpaper
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassSurface(
                modifier = Modifier
                    .testTag("home_settings_btn")
                    .clickable { onOpenSettings() },
                shape = CircleShape,
                contentPadding = PaddingValues(9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Launcher Settings",
                    tint = tokens.textOnWallpaper,
                    modifier = Modifier.size(18.dp)
                )
            }

            GlassSurface(
                modifier = Modifier
                    .testTag("home_control_center_btn")
                    .clickable { onOpenControlCenter() },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Control Center",
                        tint = tokens.textOnWallpaper,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Controls",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textOnWallpaper
                    )
                }
            }
        }
    }
}

@Composable
private fun EditModeTopBar(
    onAddWidget: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSettings: () -> Unit,
    onDone: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassSurface(
                modifier = Modifier
                    .testTag("edit_add_widget_btn")
                    .clickable { onAddWidget() },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Widget",
                        tint = tokens.textOnWallpaper,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Widget", style = MaterialTheme.typography.labelMedium, color = tokens.textOnWallpaper)
                }
            }

            GlassSurface(
                modifier = Modifier
                    .testTag("edit_wallpapers_btn")
                    .clickable { onOpenWallpapers() },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wallpaper,
                    contentDescription = "Wallpapers",
                    tint = tokens.textOnWallpaper,
                    modifier = Modifier.size(16.dp)
                )
            }

            GlassSurface(
                modifier = Modifier
                    .testTag("edit_settings_btn")
                    .clickable { onOpenSettings() },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = tokens.textOnWallpaper,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Surface(
            modifier = Modifier
                .testTag("edit_done_btn")
                .clickable { onDone() },
            shape = RoundedCornerShape(50),
            color = IosBlueDark
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Done editing",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun DefaultLauncherBanner(
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onSetDefault() }
            .testTag("default_launcher_banner"),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = IosBlueDark.copy(alpha = 0.25f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = IosBlueDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Set BEST iOS as Default Home",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = tokens.textOnWallpaper
                )
                Text(
                    text = "Tap here to integrate with your Home button",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = tokens.subTextOnWallpaper
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss default launcher banner",
                    tint = tokens.subTextOnWallpaper,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun IosDateTimeHeader(
    timeMillis: Long,
    textColor: Color,
    subTextColor: Color
) {
    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("h:mm", Locale.getDefault()) }
    val date = remember(timeMillis) { Date(timeMillis) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dateFormat.format(date),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp
            ),
            color = subTextColor
        )
        Text(
            text = timeFormat.format(date),
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.Light,
                fontSize = 60.sp
            ),
            color = textColor
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeGridTile(
    item: HomeItem,
    appInfo: AppInfo?,
    allItemsOnHome: List<HomeItem>,
    iconSize: Dp,
    showLabel: Boolean,
    badgeCount: Int,
    isEditMode: Boolean,
    isDropHovered: Boolean,
    seed: Int,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit,
    onEnterEditMode: () -> Unit,
    onMoveToPage: (Int) -> Unit,
    onRemove: () -> Unit,
    onHidePackage: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onAddToExistingFolder: (Long) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var currentBounds by remember { mutableStateOf(Rect.Zero) }
    val existingFolders = remember(allItemsOnHome) {
        allItemsOnHome.filterIsInstance<HomeItem.Folder>()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                currentBounds = rect
                onBoundsChanged(rect)
            }
            .then(
                if (isDropHovered) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .then(
                if (isEditMode) {
                    Modifier.pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = { localOffset ->
                                onDragStart(currentBounds.topLeft + localOffset)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragMove(dragAmount)
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier.jiggleAnimation(isEditMode, seed = seed),
            contentAlignment = Alignment.Center
        ) {
            IconWithOptionalBadge(
                badgeCount = badgeCount,
                showRemove = isEditMode
            ) {
                when (item) {
                    is HomeItem.AppShortcut -> {
                        AppIconImage(
                            key = item.componentKey,
                            contentDescription = appInfo?.label ?: item.packageName,
                            iconLoader = iconLoader,
                            size = iconSize,
                            modifier = if (isEditMode) {
                                Modifier.clickable { onRemove() }
                            } else Modifier
                        )
                    }
                    is HomeItem.Folder -> {
                        FolderTilePreview(
                            apps = item.apps,
                            iconLoader = iconLoader,
                            size = iconSize
                        )
                    }
                    is HomeItem.Widget -> Unit
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            val labelText = when (item) {
                is HomeItem.AppShortcut -> appInfo?.label ?: item.packageName
                is HomeItem.Folder -> item.title
                is HomeItem.Widget -> ""
            }
            AppGridLabel(text = labelText)
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text("Customize Home Screen") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    showMenu = false
                    onEnterEditMode()
                }
            )
            if (item is HomeItem.AppShortcut && existingFolders.isNotEmpty()) {
                existingFolders.take(3).forEach { folder ->
                    DropdownMenuItem(
                        text = { Text("Add to \"${folder.title}\"") },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onAddToExistingFolder(folder.id)
                        }
                    )
                }
            }
            DropdownMenuItem(
                text = { Text("Move to Next Page") },
                leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
                onClick = {
                    showMenu = false
                    onMoveToPage(1)
                }
            )
            if (item.page > 0) {
                DropdownMenuItem(
                    text = { Text("Move to Previous Page") },
                    leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onMoveToPage(-1)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Remove from Home") },
                leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                onClick = {
                    showMenu = false
                    onRemove()
                }
            )
            if (item is HomeItem.AppShortcut) {
                DropdownMenuItem(
                    text = { Text("Hide from App Library") },
                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onHidePackage()
                    }
                )
                DropdownMenuItem(
                    text = { Text("App Info") },
                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onAppInfo()
                    }
                )
                if (appInfo != null && !appInfo.isSystemApp) {
                    DropdownMenuItem(
                        text = { Text("Uninstall", color = IosRed) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = IosRed) },
                        onClick = {
                            showMenu = false
                            onUninstall()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeWidgetCard(
    widget: HomeItem.Widget,
    widgetManager: WidgetManager,
    isEditMode: Boolean,
    onResize: (Int, Int) -> Unit,
    onRemove: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val heightDp = (widget.spanY * 84).coerceIn(96, 360).dp
    val density = LocalDensity.current

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    val container = FrameLayout(ctx)
                    val hostView: AppWidgetHostView? = widgetManager.createHostView(widget.appWidgetId)
                    if (hostView != null) {
                        container.addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                        widgetManager.updateWidgetSize(
                            hostView,
                            widthDp = widget.spanX * 84,
                            heightDp = heightDp.value.toInt()
                        )
                    }
                    container
                },
                update = { container ->
                    val child = container.getChildAt(0) as? AppWidgetHostView
                    if (child != null) {
                        widgetManager.updateWidgetSize(
                            child,
                            widthDp = (container.width / density.density).toInt().coerceAtLeast(180),
                            heightDp = heightDp.value.toInt()
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            )

            if (isEditMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.panelElevated,
                        modifier = Modifier.clickable {
                            val nextY = if (widget.spanY >= 4) 1 else widget.spanY + 1
                            onResize(widget.spanX, nextY)
                        }
                    ) {
                        Text(
                            text = "Size ${widget.spanY}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textOnWallpaper,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = IosRed,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onRemove() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove widget",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHomePageCard(
    pageIndex: Int,
    onAddWidget: () -> Unit,
    onOpenAppDrawer: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = null,
                tint = tokens.textOnWallpaper,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Page ${pageIndex + 1} is Ready",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textOnWallpaper
            )
            Text(
                text = "Add Android widgets or pin apps from your App Library.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.subTextOnWallpaper
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onAddWidget) {
                    Text("Add Widget")
                }
                TextButton(onClick = onOpenAppDrawer) {
                    Text("Open Library")
                }
            }
        }
    }
}

@Composable
private fun FolderOverlayDialog(
    folder: HomeItem.Folder,
    appMap: Map<String, AppInfo>,
    badgeCounts: Map<String, Int>,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onLaunchApp: (AppComponentKey) -> Unit,
    onRemoveAppFromFolder: (AppComponentKey) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var editingTitle by remember(folder.id) { mutableStateOf(folder.title) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.scrimColor)
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 420.dp)
                .clickable(enabled = false) {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                BasicTextField(
                    value = editingTitle,
                    onValueChange = {
                        editingTitle = it
                        onRename(it)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = Color.White,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    ),
                    cursorBrush = SolidColor(IosBlueDark),
                    modifier = Modifier.weight(1f)
                )
            }

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(34.dp),
                contentPadding = PaddingValues(18.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    items(folder.apps, key = { it.serialize() }) { key ->
                        val app = appMap[key.serialize()]
                        val badge = badgeCounts[key.packageName] ?: 0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onLaunchApp(key) }
                                .padding(4.dp)
                        ) {
                            Box {
                                IconWithOptionalBadge(
                                    badgeCount = badge,
                                    showRemove = false
                                ) {
                                    AppIconImage(
                                        key = key,
                                        contentDescription = app?.label ?: key.packageName,
                                        iconLoader = iconLoader,
                                        size = 60.dp
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xCC1F2937),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.TopStart)
                                        .offset(x = (-4).dp, y = (-4).dp)
                                        .clickable { onRemoveAppFromFolder(key) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove from folder",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app?.label ?: key.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textOnWallpaper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
