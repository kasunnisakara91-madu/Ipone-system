package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnimationSpeed
import com.example.data.AppCategory
import com.example.data.AppComponentKey
import com.example.data.AppInfo
import com.example.data.BuiltInWallpapers
import com.example.data.GestureAction
import com.example.data.HomeItem
import com.example.data.IconSizeOption
import com.example.data.LauncherDatabase
import com.example.data.LauncherLayoutRepository
import com.example.data.LauncherSettings
import com.example.data.LauncherSettingsRepository
import com.example.data.ThemeMode
import com.example.data.WallpaperPreset
import com.example.data.WallpaperTone
import com.example.manager.AppManager
import com.example.manager.BatteryStatus
import com.example.manager.ControlCenterManager
import com.example.manager.LauncherDestination
import com.example.manager.WallpaperHelper
import com.example.manager.WidgetManager
import com.example.service.BestIosNotificationListenerService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val installedApps: List<AppInfo> = emptyList(),
    val homeItems: List<HomeItem> = emptyList(),
    val recentApps: List<AppInfo> = emptyList(),
    val badgeCounts: Map<String, Int> = emptyMap(),
    val isDefaultLauncher: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val isEditMode: Boolean = false,
    val currentDestination: LauncherDestination = LauncherDestination.Home,
    val openFolderId: Long? = null,
    val showWidgetPicker: Boolean = false,
    val activeHomePage: Int = 0
) {
    val wallpaperIsDark: Boolean
        get() = if (settings.selectedWallpaperId == "custom" && settings.customWallpaperPath != null) {
            true
        } else {
            BuiltInWallpapers.findById(settings.selectedWallpaperId).tone == WallpaperTone.DARK
        }

    val totalPages: Int
        get() {
            val maxPage = homeItems.filter {
                !(it is HomeItem.AppShortcut && it.isDock)
            }.maxOfOrNull { it.page } ?: 0
            return (maxPage + 1).coerceAtLeast(1)
        }
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val appManager = AppManager(appContext)
    val widgetManager = WidgetManager(appContext)
    val controlCenterManager = ControlCenterManager(appContext)

    private val settingsRepository = LauncherSettingsRepository(appContext)
    private val layoutRepository = LauncherLayoutRepository(
        LauncherDatabase.getInstance(appContext).homeLayoutDao()
    )

    private val _currentDestination = MutableStateFlow<LauncherDestination>(LauncherDestination.Home)
    private val _isEditMode = MutableStateFlow(false)
    private val _openFolderId = MutableStateFlow<Long?>(null)
    private val _showWidgetPicker = MutableStateFlow(false)
    private val _activeHomePage = MutableStateFlow(0)
    private val _isDefaultLauncher = MutableStateFlow(appManager.isDefaultLauncher())
    private val _isNotificationAccessGranted = MutableStateFlow(
        BestIosNotificationListenerService.isNotificationAccessGranted(appContext)
    )

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    val batteryStatus: StateFlow<BatteryStatus> = controlCenterManager.batteryStatus
    val torchAvailable: StateFlow<Boolean> = controlCenterManager.torchAvailable
    val isTorchOn: StateFlow<Boolean> = controlCenterManager.isTorchOn
    val volumeFraction: StateFlow<Float> = controlCenterManager.volumeFraction
    val windowBrightness: StateFlow<Float> = controlCenterManager.windowBrightness

    private val dynamicUiFlags = combine(
        _currentDestination,
        _isEditMode,
        _openFolderId,
        _showWidgetPicker,
        _activeHomePage
    ) { dest, edit, folderId, widgetPicker, activePage ->
        DynamicFlags(dest, edit, folderId, widgetPicker, activePage)
    }

    private val permissionFlags = combine(
        _isDefaultLauncher,
        _isNotificationAccessGranted,
        BestIosNotificationListenerService.badgeCounts
    ) { isDefault, notifGranted, badges ->
        PermissionFlags(isDefault, notifGranted, badges)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        settingsRepository.settingsFlow,
        appManager.installedApps,
        layoutRepository.homeItems,
        layoutRepository.recentApps,
        dynamicUiFlags,
        permissionFlags
    ) { values ->
        val settings = values[0] as LauncherSettings
        @Suppress("UNCHECKED_CAST")
        val apps = values[1] as List<AppInfo>
        @Suppress("UNCHECKED_CAST")
        val items = values[2] as List<HomeItem>
        @Suppress("UNCHECKED_CAST")
        val recentKeys = values[3] as List<AppComponentKey>
        val flags = values[4] as DynamicFlags
        val perms = values[5] as PermissionFlags

        val appMap = apps.associateBy { it.key.serialize() }
        val resolvedRecent = recentKeys.mapNotNull { appMap[it.serialize()] }
            .filter { it.packageName !in settings.hiddenPackages }

        LauncherUiState(
            settings = settings,
            installedApps = apps,
            homeItems = items,
            recentApps = resolvedRecent,
            badgeCounts = if (settings.notificationBadgesEnabled && perms.notifGranted) {
                perms.badges
            } else {
                emptyMap()
            },
            isDefaultLauncher = perms.isDefault,
            isNotificationAccessGranted = perms.notifGranted,
            isEditMode = flags.isEditMode,
            currentDestination = flags.destination,
            openFolderId = flags.openFolderId,
            showWidgetPicker = flags.showWidgetPicker,
            activeHomePage = flags.activeHomePage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState()
    )

    init {
        appManager.startWatchingPackages {
            refreshAppsAndSyncLayout()
        }
        refreshAppsAndSyncLayout()
    }

    override fun onCleared() {
        super.onCleared()
        appManager.stopWatchingPackages()
        controlCenterManager.stopObserving()
        widgetManager.stopListening()
    }

    fun onLauncherResumed() {
        _isDefaultLauncher.value = appManager.isDefaultLauncher()
        _isNotificationAccessGranted.value =
            BestIosNotificationListenerService.isNotificationAccessGranted(appContext)
        controlCenterManager.refreshVolume()
        refreshAppsAndSyncLayout()
    }

    fun onHomeButtonPressed() {
        _openFolderId.value = null
        _showWidgetPicker.value = false
        _isEditMode.value = false
        _currentDestination.value = LauncherDestination.Home
        _activeHomePage.value = 0
    }

    fun navigateTo(destination: LauncherDestination) {
        if (destination != LauncherDestination.Home) {
            _isEditMode.value = false
        }
        _currentDestination.value = destination
    }

    fun setActiveHomePage(page: Int) {
        _activeHomePage.value = page.coerceAtLeast(0)
    }

    fun toggleEditMode(enabled: Boolean = !_isEditMode.value) {
        _isEditMode.value = enabled
    }

    fun openFolder(folderId: Long?) {
        _openFolderId.value = folderId
    }

    fun setShowWidgetPicker(show: Boolean) {
        _showWidgetPicker.value = show
    }

    fun refreshAppsAndSyncLayout() {
        viewModelScope.launch {
            val apps = appManager.refreshInstalledApps()
            if (apps.isEmpty()) return@launch
            val installedKeys = apps.map { it.key.serialize() }.toSet()

            if (!layoutRepository.isInitialized()) {
                val initialItems = buildInitialLayout(apps, settingsRepository.settingsFlow.first().dockIconCount)
                layoutRepository.insertAll(initialItems)
            } else {
                val existing = layoutRepository.homeItems.first()
                var changed = false
                val cleaned = existing.mapNotNull { item ->
                    when (item) {
                        is HomeItem.AppShortcut -> {
                            if (item.componentKey.serialize() in installedKeys) item else {
                                changed = true
                                null
                            }
                        }
                        is HomeItem.Folder -> {
                            val filteredApps = item.apps.filter { it.serialize() in installedKeys }
                            if (filteredApps.size != item.apps.size) changed = true
                            if (filteredApps.isEmpty()) {
                                changed = true
                                null
                            } else {
                                item.copy(apps = filteredApps)
                            }
                        }
                        is HomeItem.Widget -> item
                    }
                }.toMutableList()

                // Add any newly installed apps that are not yet placed anywhere on Home
                val placedKeys = buildSet {
                    cleaned.forEach { item ->
                        when (item) {
                            is HomeItem.AppShortcut -> add(item.componentKey.serialize())
                            is HomeItem.Folder -> item.apps.forEach { add(it.serialize()) }
                            is HomeItem.Widget -> Unit
                        }
                    }
                }
                val newApps = apps.filter { it.key.serialize() !in placedKeys }
                if (newApps.isNotEmpty()) {
                    changed = true
                    var lastPage = cleaned.filter { !(it is HomeItem.AppShortcut && it.isDock) }
                        .maxOfOrNull { it.page } ?: 0
                    var nextOrder = (cleaned.filter { it.page == lastPage && !(it is HomeItem.AppShortcut && it.isDock) }
                        .maxOfOrNull { it.orderIndex } ?: -1) + 1
                    newApps.forEach { app ->
                        if (nextOrder >= 16) {
                            lastPage += 1
                            nextOrder = 0
                        }
                        cleaned.add(
                            HomeItem.AppShortcut(
                                id = 0,
                                page = lastPage,
                                orderIndex = nextOrder++,
                                isDock = false,
                                packageName = app.packageName,
                                activityName = app.activityName
                            )
                        )
                    }
                }
                if (changed) {
                    layoutRepository.replaceAll(cleaned)
                }
            }
        }
    }

    private fun buildInitialLayout(apps: List<AppInfo>, dockCount: Int): List<HomeItem> {
        val result = mutableListOf<HomeItem>()
        val preferredDock = apps.filter {
            it.category == AppCategory.COMMUNICATION ||
                it.packageName.contains("camera") ||
                it.packageName.contains("chrome") ||
                it.packageName.contains("browser") ||
                it.packageName.contains("settings")
        }
        val dockApps = (preferredDock + apps).distinctBy { it.key.serialize() }.take(dockCount)
        val dockKeys = dockApps.map { it.key.serialize() }.toSet()

        dockApps.forEachIndexed { idx, app ->
            result.add(
                HomeItem.AppShortcut(
                    id = 0,
                    page = 0,
                    orderIndex = idx,
                    isDock = true,
                    packageName = app.packageName,
                    activityName = app.activityName
                )
            )
        }

        val pageApps = apps.filter { it.key.serialize() !in dockKeys }
        val firstPageCapacity = 12 // leaves room for the signature iOS clock/date header on page 0
        val nextPageCapacity = 16

        pageApps.forEachIndexed { idx, app ->
            val page: Int
            val order: Int
            if (idx < firstPageCapacity) {
                page = 0
                order = idx
            } else {
                val offset = idx - firstPageCapacity
                page = 1 + (offset / nextPageCapacity)
                order = offset % nextPageCapacity
            }
            result.add(
                HomeItem.AppShortcut(
                    id = 0,
                    page = page,
                    orderIndex = order,
                    isDock = false,
                    packageName = app.packageName,
                    activityName = app.activityName
                )
            )
        }
        return result
    }

    suspend fun getAppIcon(key: AppComponentKey): ImageBitmap? = appManager.getAppIcon(key)

    fun launchApp(app: AppInfo) {
        launchAppKey(app.key)
    }

    fun launchAppKey(key: AppComponentKey) {
        val launched = appManager.launchApp(key)
        if (launched) {
            viewModelScope.launch {
                layoutRepository.recordLaunch(key)
            }
            _openFolderId.value = null
            if (_currentDestination.value != LauncherDestination.Home) {
                _currentDestination.value = LauncherDestination.Home
            }
        } else {
            _toastMessages.tryEmit("Unable to launch application")
        }
    }

    fun openAppInfo(packageName: String) {
        appManager.openAppInfo(packageName)
    }

    fun uninstallApp(packageName: String) {
        appManager.requestUninstall(packageName)
    }

    fun swapOrReorderItems(sourceId: Long, targetId: Long) {
        if (sourceId == targetId) return
        viewModelScope.launch {
            val items = layoutRepository.homeItems.first()
            val source = items.firstOrNull { it.id == sourceId } ?: return@launch
            val target = items.firstOrNull { it.id == targetId } ?: return@launch

            val updatedSource = when (source) {
                is HomeItem.AppShortcut -> source.copy(
                    page = target.page,
                    orderIndex = target.orderIndex,
                    isDock = (target as? HomeItem.AppShortcut)?.isDock ?: false
                )
                is HomeItem.Folder -> source.copy(page = target.page, orderIndex = target.orderIndex)
                is HomeItem.Widget -> source.copy(page = target.page, orderIndex = target.orderIndex)
            }
            val updatedTarget = when (target) {
                is HomeItem.AppShortcut -> target.copy(
                    page = source.page,
                    orderIndex = source.orderIndex,
                    isDock = (source as? HomeItem.AppShortcut)?.isDock ?: false
                )
                is HomeItem.Folder -> target.copy(page = source.page, orderIndex = source.orderIndex)
                is HomeItem.Widget -> target.copy(page = source.page, orderIndex = source.orderIndex)
            }
            layoutRepository.updateItems(listOf(updatedSource, updatedTarget))
        }
    }

    fun moveItemToPage(itemId: Long, targetPage: Int) {
        viewModelScope.launch {
            val items = layoutRepository.homeItems.first()
            val item = items.firstOrNull { it.id == itemId } ?: return@launch
            val safePage = targetPage.coerceAtLeast(0)
            val nextOrder = (items.filter { it.page == safePage && !(it is HomeItem.AppShortcut && it.isDock) }
                .maxOfOrNull { it.orderIndex } ?: -1) + 1
            val updated = when (item) {
                is HomeItem.AppShortcut -> item.copy(page = safePage, orderIndex = nextOrder, isDock = false)
                is HomeItem.Folder -> item.copy(page = safePage, orderIndex = nextOrder)
                is HomeItem.Widget -> item.copy(page = safePage, orderIndex = nextOrder)
            }
            layoutRepository.updateItem(updated)
        }
    }

    fun createFolderFromItems(sourceShortcutId: Long, targetShortcutId: Long, defaultTitle: String = "Folder") {
        if (sourceShortcutId == targetShortcutId) return
        viewModelScope.launch {
            val items = layoutRepository.homeItems.first()
            val source = items.firstOrNull { it.id == sourceShortcutId } as? HomeItem.AppShortcut ?: return@launch
            val target = items.firstOrNull { it.id == targetShortcutId } as? HomeItem.AppShortcut ?: return@launch
            if (target.isDock) return@launch

            val folder = HomeItem.Folder(
                id = 0,
                page = target.page,
                orderIndex = target.orderIndex,
                title = defaultTitle,
                apps = listOf(target.componentKey, source.componentKey)
            )
            layoutRepository.deleteById(source.id)
            layoutRepository.deleteById(target.id)
            val newId = layoutRepository.insertItem(folder)
            _openFolderId.value = newId
        }
    }

    fun addShortcutToFolder(sourceShortcutId: Long, folderId: Long) {
        viewModelScope.launch {
            val items = layoutRepository.homeItems.first()
            val source = items.firstOrNull { it.id == sourceShortcutId } as? HomeItem.AppShortcut ?: return@launch
            val folder = items.firstOrNull { it.id == folderId } as? HomeItem.Folder ?: return@launch
            if (folder.apps.any { it == source.componentKey }) return@launch

            val updatedFolder = folder.copy(apps = folder.apps + source.componentKey)
            layoutRepository.deleteById(source.id)
            layoutRepository.updateItem(updatedFolder)
        }
    }

    fun renameFolder(folderId: Long, newTitle: String) {
        val clean = newTitle.trim().take(24).ifEmpty { "Folder" }
        viewModelScope.launch {
            val folder = layoutRepository.homeItems.first()
                .firstOrNull { it.id == folderId } as? HomeItem.Folder ?: return@launch
            layoutRepository.updateItem(folder.copy(title = clean))
        }
    }

    fun removeAppFromFolder(folderId: Long, appKey: AppComponentKey) {
        viewModelScope.launch {
            val folder = layoutRepository.homeItems.first()
                .firstOrNull { it.id == folderId } as? HomeItem.Folder ?: return@launch
            val remaining = folder.apps.filterNot { it == appKey }
            when {
                remaining.isEmpty() -> {
                    layoutRepository.deleteById(folder.id)
                    _openFolderId.value = null
                }
                remaining.size == 1 -> {
                    val onlyApp = remaining.first()
                    layoutRepository.deleteById(folder.id)
                    layoutRepository.insertItem(
                        HomeItem.AppShortcut(
                            id = 0,
                            page = folder.page,
                            orderIndex = folder.orderIndex,
                            isDock = false,
                            packageName = onlyApp.packageName,
                            activityName = onlyApp.activityName
                        )
                    )
                    _openFolderId.value = null
                }
                else -> {
                    layoutRepository.updateItem(folder.copy(apps = remaining))
                }
            }
        }
    }

    fun addAppToHome(app: AppInfo, page: Int = _activeHomePage.value, toDock: Boolean = false) {
        viewModelScope.launch {
            val items = layoutRepository.homeItems.first()
            if (toDock) {
                val maxDock = settingsRepository.settingsFlow.first().dockIconCount
                val dockItems = items.filter { it is HomeItem.AppShortcut && it.isDock }
                if (dockItems.size >= maxDock) {
                    _toastMessages.tryEmit("Dock is full ($maxDock icons max)")
                    return@launch
                }
                layoutRepository.insertItem(
                    HomeItem.AppShortcut(
                        id = 0,
                        page = 0,
                        orderIndex = (dockItems.maxOfOrNull { it.orderIndex } ?: -1) + 1,
                        isDock = true,
                        packageName = app.packageName,
                        activityName = app.activityName
                    )
                )
                _toastMessages.tryEmit("Added ${app.label} to Dock")
            } else {
                val pageItems = items.filter { it.page == page && !(it is HomeItem.AppShortcut && it.isDock) }
                val nextOrder = (pageItems.maxOfOrNull { it.orderIndex } ?: -1) + 1
                layoutRepository.insertItem(
                    HomeItem.AppShortcut(
                        id = 0,
                        page = page,
                        orderIndex = nextOrder,
                        isDock = false,
                        packageName = app.packageName,
                        activityName = app.activityName
                    )
                )
                _toastMessages.tryEmit("Added ${app.label} to Home")
            }
        }
    }

    fun removeHomeItem(item: HomeItem) {
        viewModelScope.launch {
            if (item is HomeItem.Widget) {
                widgetManager.deleteAppWidgetId(item.appWidgetId)
            }
            layoutRepository.deleteById(item.id)
        }
    }

    fun addWidgetToPage(appWidgetId: Int, page: Int, spanX: Int, spanY: Int) {
        viewModelScope.launch {
            val items = layoutRepository.homeItems.first()
            val nextOrder = (items.filter { it.page == page && !(it is HomeItem.AppShortcut && it.isDock) }
                .maxOfOrNull { it.orderIndex } ?: -1) + 1
            layoutRepository.insertItem(
                HomeItem.Widget(
                    id = 0,
                    page = page,
                    orderIndex = nextOrder,
                    appWidgetId = appWidgetId,
                    spanX = spanX.coerceIn(2, 4),
                    spanY = spanY.coerceIn(1, 4)
                )
            )
            _showWidgetPicker.value = false
            _toastMessages.tryEmit("Widget added to page ${page + 1}")
        }
    }

    fun resizeWidget(widgetId: Long, spanX: Int, spanY: Int) {
        viewModelScope.launch {
            val widget = layoutRepository.homeItems.first()
                .firstOrNull { it.id == widgetId } as? HomeItem.Widget ?: return@launch
            layoutRepository.updateItem(
                widget.copy(
                    spanX = spanX.coerceIn(2, 4),
                    spanY = spanY.coerceIn(1, 4)
                )
            )
        }
    }

    // Settings updates
    fun setIconSize(option: IconSizeOption) = viewModelScope.launch {
        settingsRepository.setIconSize(option)
    }

    fun setGridColumns(columns: Int) = viewModelScope.launch {
        settingsRepository.setGridColumns(columns)
    }

    fun setDockIconCount(count: Int) = viewModelScope.launch {
        settingsRepository.setDockIconCount(count)
    }

    fun setShowAppLabels(show: Boolean) = viewModelScope.launch {
        settingsRepository.setShowAppLabels(show)
    }

    fun setAnimationSpeed(speed: AnimationSpeed) = viewModelScope.launch {
        settingsRepository.setAnimationSpeed(speed)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        settingsRepository.setThemeMode(mode)
    }

    fun setSwipeUpAction(action: GestureAction) = viewModelScope.launch {
        settingsRepository.setSwipeUpAction(action)
    }

    fun setSwipeDownAction(action: GestureAction) = viewModelScope.launch {
        settingsRepository.setSwipeDownAction(action)
    }

    fun setDoubleTapAction(action: GestureAction) = viewModelScope.launch {
        settingsRepository.setDoubleTapAction(action)
    }

    fun setLongPressAction(action: GestureAction) = viewModelScope.launch {
        settingsRepository.setLongPressAction(action)
    }

    fun setNotificationBadgesEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setNotificationBadgesEnabled(enabled)
    }

    fun toggleHiddenPackage(packageName: String) = viewModelScope.launch {
        settingsRepository.toggleHiddenPackage(packageName)
    }

    fun dismissDefaultLauncherBanner() = viewModelScope.launch {
        settingsRepository.dismissDefaultBanner()
    }

    fun applyBuiltInWallpaper(preset: WallpaperPreset, alsoSetSystemWallpaper: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWallpaper(preset.id, null)
            if (alsoSetSystemWallpaper) {
                val ok = WallpaperHelper.applySystemWallpaperFromPreset(appContext, preset)
                _toastMessages.tryEmit(
                    if (ok) "Wallpaper applied to Home & System" else "Applied to BEST iOS Home"
                )
            } else {
                _toastMessages.tryEmit("Wallpaper applied to BEST iOS Home")
            }
        }
    }

    fun applyCustomGalleryWallpaper(
        sourceUri: Uri,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float,
        alsoSetSystemWallpaper: Boolean
    ) {
        viewModelScope.launch {
            val savedPath = WallpaperHelper.saveCroppedGalleryWallpaper(
                context = appContext,
                sourceUri = sourceUri,
                zoom = zoom,
                panXFraction = panXFraction,
                panYFraction = panYFraction
            )
            if (savedPath != null) {
                settingsRepository.setWallpaper("custom", savedPath)
                if (alsoSetSystemWallpaper) {
                    WallpaperHelper.applySystemWallpaperFromFile(appContext, savedPath)
                }
                _toastMessages.tryEmit("Custom wallpaper saved & applied")
            } else {
                _toastMessages.tryEmit("Could not process selected image")
            }
        }
    }

    fun resetAllSettingsAndLayout() {
        viewModelScope.launch {
            val currentWidgets = layoutRepository.homeItems.first().filterIsInstance<HomeItem.Widget>()
            currentWidgets.forEach { widgetManager.deleteAppWidgetId(it.appWidgetId) }
            settingsRepository.resetAll()
            layoutRepository.clearAll()
            val apps = appManager.refreshInstalledApps()
            if (apps.isNotEmpty()) {
                layoutRepository.insertAll(buildInitialLayout(apps, 4))
            }
            _toastMessages.tryEmit("Launcher settings & layout reset")
        }
    }

    fun createDefaultHomeIntent(): Intent = appManager.createDefaultHomeChooserIntent()

    fun createNotificationAccessIntent(): Intent =
        BestIosNotificationListenerService.createNotificationListenerSettingsIntent()

    private data class DynamicFlags(
        val destination: LauncherDestination,
        val isEditMode: Boolean,
        val openFolderId: Long?,
        val showWidgetPicker: Boolean,
        val activeHomePage: Int
    )

    private data class PermissionFlags(
        val isDefault: Boolean,
        val notifGranted: Boolean,
        val badges: Map<String, Int>
    )
}
