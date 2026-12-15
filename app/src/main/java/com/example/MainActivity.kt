package com.example

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.manager.LauncherDestination
import com.example.manager.WidgetProviderDisplay
import com.example.ui.components.WallpaperBackground
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.ControlCenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpaperScreen
import com.example.ui.screens.WidgetPickerSheet
import com.example.ui.theme.BestIosTheme
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private var pendingWidgetDisplay: WidgetProviderDisplay? = null
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val defaultHomeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onLauncherResumed()
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val provider = pendingWidgetDisplay
        if (result.resultCode == Activity.RESULT_OK &&
            widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            provider != null
        ) {
            viewModel.addWidgetToPage(
                appWidgetId = widgetId,
                page = viewModel.uiState.value.activeHomePage,
                spanX = provider.defaultSpanX,
                spanY = provider.defaultSpanY
            )
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.widgetManager.deleteAppWidgetId(widgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetDisplay = null
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val provider = pendingWidgetDisplay
        if (result.resultCode == Activity.RESULT_OK &&
            widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            provider != null
        ) {
            proceedToConfigureOrAddWidget(widgetId, provider)
        } else {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                viewModel.widgetManager.deleteAppWidgetId(widgetId)
            }
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingWidgetDisplay = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val batteryStatus by viewModel.batteryStatus.collectAsStateWithLifecycle()
            val torchAvailable by viewModel.torchAvailable.collectAsStateWithLifecycle()
            val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
            val volumeFraction by viewModel.volumeFraction.collectAsStateWithLifecycle()
            val windowBrightness by viewModel.windowBrightness.collectAsStateWithLifecycle()

            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.toastMessages.collectLatest { message ->
                    snackbarHostState.showSnackbar(message)
                }
            }

            LaunchedEffect(windowBrightness) {
                val attrs = window.attributes
                attrs.screenBrightness = windowBrightness
                window.attributes = attrs
            }

            val animMillis = (260 * uiState.settings.animationSpeed.durationMultiplier).toInt().coerceIn(100, 500)

            BestIosTheme(
                themeMode = uiState.settings.themeMode,
                wallpaperIsDark = uiState.wallpaperIsDark
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WallpaperBackground(settings = uiState.settings)

                    HomeScreen(
                        uiState = uiState,
                        widgetManager = viewModel.widgetManager,
                        iconLoader = { key -> viewModel.getAppIcon(key) },
                        onLaunchApp = { key -> viewModel.launchAppKey(key) },
                        onOpenAppInfo = { pkg -> viewModel.openAppInfo(pkg) },
                        onUninstallApp = { pkg -> viewModel.uninstallApp(pkg) },
                        onHidePackage = { pkg -> viewModel.toggleHiddenPackage(pkg) },
                        onNavigate = { dest -> viewModel.navigateTo(dest) },
                        onToggleEditMode = { enabled -> viewModel.toggleEditMode(enabled) },
                        onActivePageChanged = { page -> viewModel.setActiveHomePage(page) },
                        onOpenFolder = { id -> viewModel.openFolder(id) },
                        onRenameFolder = { id, title -> viewModel.renameFolder(id, title) },
                        onRemoveAppFromFolder = { fId, key -> viewModel.removeAppFromFolder(fId, key) },
                        onSwapItems = { src, dst -> viewModel.swapOrReorderItems(src, dst) },
                        onCreateFolder = { src, dst -> viewModel.createFolderFromItems(src, dst) },
                        onAddToFolder = { src, fId -> viewModel.addShortcutToFolder(src, fId) },
                        onMoveItemToPage = { itemId, page -> viewModel.moveItemToPage(itemId, page) },
                        onRemoveHomeItem = { item -> viewModel.removeHomeItem(item) },
                        onOpenWidgetPicker = { viewModel.setShowWidgetPicker(true) },
                        onResizeWidget = { id, sx, sy -> viewModel.resizeWidget(id, sx, sy) },
                        onRequestDefaultLauncher = { launchDefaultHomeChooser() },
                        onDismissDefaultBanner = { viewModel.dismissDefaultLauncherBanner() }
                    )

                    AnimatedVisibility(
                        visible = uiState.currentDestination == LauncherDestination.AppDrawer,
                        enter = fadeIn(tween(animMillis)) + slideInVertically(tween(animMillis)) { it / 4 },
                        exit = fadeOut(tween(animMillis)) + slideOutVertically(tween(animMillis)) { it / 4 }
                    ) {
                        AppDrawerScreen(
                            installedApps = uiState.installedApps,
                            recentApps = uiState.recentApps,
                            hiddenPackages = uiState.settings.hiddenPackages,
                            badgeCounts = uiState.badgeCounts,
                            iconLoader = { key -> viewModel.getAppIcon(key) },
                            onLaunchApp = { app -> viewModel.launchApp(app) },
                            onAddToHome = { app, toDock ->
                                viewModel.addAppToHome(app, uiState.activeHomePage, toDock)
                            },
                            onHidePackage = { pkg -> viewModel.toggleHiddenPackage(pkg) },
                            onOpenAppInfo = { pkg -> viewModel.openAppInfo(pkg) },
                            onUninstallApp = { pkg -> viewModel.uninstallApp(pkg) },
                            onClose = { viewModel.navigateTo(LauncherDestination.Home) }
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.currentDestination == LauncherDestination.ControlCenter,
                        enter = fadeIn(tween(animMillis)) + slideInVertically(tween(animMillis)) { -it / 4 },
                        exit = fadeOut(tween(animMillis)) + slideOutVertically(tween(animMillis)) { -it / 4 }
                    ) {
                        ControlCenterScreen(
                            controlCenterManager = viewModel.controlCenterManager,
                            batteryStatus = batteryStatus,
                            torchAvailable = torchAvailable,
                            isTorchOn = isTorchOn,
                            volumeFraction = volumeFraction,
                            windowBrightness = windowBrightness,
                            onOpenWallpapers = { viewModel.navigateTo(LauncherDestination.Wallpapers) },
                            onOpenLauncherSettings = { viewModel.navigateTo(LauncherDestination.Settings) },
                            onClose = { viewModel.navigateTo(LauncherDestination.Home) }
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.currentDestination == LauncherDestination.Search,
                        enter = fadeIn(tween(animMillis)) + slideInVertically(tween(animMillis)) { -it / 6 },
                        exit = fadeOut(tween(animMillis)) + slideOutVertically(tween(animMillis)) { -it / 6 }
                    ) {
                        SearchScreen(
                            installedApps = uiState.installedApps,
                            recentApps = uiState.recentApps,
                            hiddenPackages = uiState.settings.hiddenPackages,
                            controlCenterManager = viewModel.controlCenterManager,
                            iconLoader = { key -> viewModel.getAppIcon(key) },
                            onLaunchApp = { app -> viewModel.launchApp(app) },
                            onNavigate = { dest -> viewModel.navigateTo(dest) },
                            onClose = { viewModel.navigateTo(LauncherDestination.Home) }
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.currentDestination == LauncherDestination.Wallpapers,
                        enter = fadeIn(tween(animMillis)),
                        exit = fadeOut(tween(animMillis))
                    ) {
                        WallpaperScreen(
                            selectedWallpaperId = uiState.settings.selectedWallpaperId,
                            onApplyBuiltIn = { preset, alsoSystem ->
                                viewModel.applyBuiltInWallpaper(preset, alsoSystem)
                            },
                            onApplyCustomUri = { uri, zoom, panX, panY, alsoSystem ->
                                viewModel.applyCustomGalleryWallpaper(uri, zoom, panX, panY, alsoSystem)
                            },
                            onClose = { viewModel.navigateTo(LauncherDestination.Home) }
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.currentDestination == LauncherDestination.Settings,
                        enter = fadeIn(tween(animMillis)),
                        exit = fadeOut(tween(animMillis))
                    ) {
                        SettingsScreen(
                            uiState = uiState,
                            onSetIconSize = viewModel::setIconSize,
                            onSetGridColumns = viewModel::setGridColumns,
                            onSetDockCount = viewModel::setDockIconCount,
                            onSetShowAppLabels = viewModel::setShowAppLabels,
                            onSetAnimationSpeed = viewModel::setAnimationSpeed,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetSwipeUp = viewModel::setSwipeUpAction,
                            onSetSwipeDown = viewModel::setSwipeDownAction,
                            onSetDoubleTap = viewModel::setDoubleTapAction,
                            onSetLongPress = viewModel::setLongPressAction,
                            onSetNotificationBadges = viewModel::setNotificationBadgesEnabled,
                            onOpenNotificationAccessSettings = {
                                runCatching { startActivity(viewModel.createNotificationAccessIntent()) }
                            },
                            onToggleHiddenPackage = viewModel::toggleHiddenPackage,
                            onOpenWallpapers = { viewModel.navigateTo(LauncherDestination.Wallpapers) },
                            onRequestDefaultLauncher = { launchDefaultHomeChooser() },
                            onResetSettings = viewModel::resetAllSettingsAndLayout,
                            onClose = { viewModel.navigateTo(LauncherDestination.Home) }
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.showWidgetPicker,
                        enter = fadeIn(tween(animMillis)) + slideInVertically(tween(animMillis)) { it / 3 },
                        exit = fadeOut(tween(animMillis)) + slideOutVertically(tween(animMillis)) { it / 3 }
                    ) {
                        WidgetPickerSheet(
                            widgetManager = viewModel.widgetManager,
                            onSelectWidget = { display -> startAddWidgetFlow(display) },
                            onDismiss = { viewModel.setShowWidgetPicker(false) }
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetManager.startListening()
        viewModel.controlCenterManager.startObserving()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onLauncherResumed()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetManager.stopListening()
        viewModel.controlCenterManager.stopObserving()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            viewModel.onHomeButtonPressed()
        }
    }

    private fun launchDefaultHomeChooser() {
        runCatching {
            defaultHomeLauncher.launch(viewModel.createDefaultHomeIntent())
        }
    }

    private fun startAddWidgetFlow(display: WidgetProviderDisplay) {
        val widgetId = viewModel.widgetManager.allocateAppWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetDisplay = display

        val allowed = viewModel.widgetManager.bindAppWidgetIdIfAllowed(
            widgetId,
            display.providerInfo.provider
        )
        if (allowed) {
            proceedToConfigureOrAddWidget(widgetId, display)
        } else {
            val bindIntent = viewModel.widgetManager.createBindIntent(
                widgetId,
                display.providerInfo.provider
            )
            runCatching {
                bindWidgetLauncher.launch(bindIntent)
            }.onFailure {
                viewModel.widgetManager.deleteAppWidgetId(widgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingWidgetDisplay = null
            }
        }
    }

    private fun proceedToConfigureOrAddWidget(widgetId: Int, display: WidgetProviderDisplay) {
        val configureIntent = viewModel.widgetManager.createConfigureIntent(widgetId)
        if (configureIntent != null) {
            runCatching {
                configureWidgetLauncher.launch(configureIntent)
            }.onFailure {
                viewModel.addWidgetToPage(
                    appWidgetId = widgetId,
                    page = viewModel.uiState.value.activeHomePage,
                    spanX = display.defaultSpanX,
                    spanY = display.defaultSpanY
                )
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingWidgetDisplay = null
            }
        } else {
            viewModel.addWidgetToPage(
                appWidgetId = widgetId,
                page = viewModel.uiState.value.activeHomePage,
                spanX = display.defaultSpanX,
                spanY = display.defaultSpanY
            )
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingWidgetDisplay = null
        }
    }
}
