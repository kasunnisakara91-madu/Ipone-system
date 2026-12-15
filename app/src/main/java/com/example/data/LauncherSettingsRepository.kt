package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "best_ios_settings")

class LauncherSettingsRepository(private val context: Context) {

    private object Keys {
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val DOCK_ICON_COUNT = intPreferencesKey("dock_icon_count")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_WALLPAPER_ID = stringPreferencesKey("selected_wallpaper_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val NOTIFICATION_BADGES_ENABLED = booleanPreferencesKey("notification_badges_enabled")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val DEFAULT_BANNER_DISMISSED = booleanPreferencesKey("default_banner_dismissed")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        LauncherSettings(
            iconSize = prefs[Keys.ICON_SIZE]?.let { runCatching { IconSizeOption.valueOf(it) }.getOrNull() }
                ?: IconSizeOption.MEDIUM,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            dockIconCount = (prefs[Keys.DOCK_ICON_COUNT] ?: 4).coerceIn(3, 5),
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            animationSpeed = prefs[Keys.ANIMATION_SPEED]?.let { runCatching { AnimationSpeed.valueOf(it) }.getOrNull() }
                ?: AnimationSpeed.BALANCED,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            selectedWallpaperId = prefs[Keys.SELECTED_WALLPAPER_ID] ?: "aurora",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH],
            swipeUpAction = prefs[Keys.SWIPE_UP_ACTION]?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: GestureAction.OPEN_APP_DRAWER,
            swipeDownAction = prefs[Keys.SWIPE_DOWN_ACTION]?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: GestureAction.OPEN_SEARCH,
            doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION]?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: GestureAction.OPEN_CONTROL_CENTER,
            longPressAction = prefs[Keys.LONG_PRESS_ACTION]?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: GestureAction.EDIT_HOME,
            notificationBadgesEnabled = prefs[Keys.NOTIFICATION_BADGES_ENABLED] ?: false,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            defaultLauncherBannerDismissed = prefs[Keys.DEFAULT_BANNER_DISMISSED] ?: false
        )
    }

    suspend fun setIconSize(option: IconSizeOption) {
        context.launcherDataStore.edit { it[Keys.ICON_SIZE] = option.name }
    }

    suspend fun setGridColumns(columns: Int) {
        context.launcherDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun setDockIconCount(count: Int) {
        context.launcherDataStore.edit { it[Keys.DOCK_ICON_COUNT] = count.coerceIn(3, 5) }
    }

    suspend fun setShowAppLabels(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_APP_LABELS] = show }
    }

    suspend fun setAnimationSpeed(speed: AnimationSpeed) {
        context.launcherDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.launcherDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setWallpaper(wallpaperId: String, customPath: String? = null) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SELECTED_WALLPAPER_ID] = wallpaperId
            if (customPath != null) {
                prefs[Keys.CUSTOM_WALLPAPER_PATH] = customPath
            } else if (wallpaperId != "custom") {
                prefs.remove(Keys.CUSTOM_WALLPAPER_PATH)
            }
        }
    }

    suspend fun setSwipeUpAction(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_UP_ACTION] = action.name }
    }

    suspend fun setSwipeDownAction(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_DOWN_ACTION] = action.name }
    }

    suspend fun setDoubleTapAction(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.name }
    }

    suspend fun setLongPressAction(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.LONG_PRESS_ACTION] = action.name }
    }

    suspend fun setNotificationBadgesEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.NOTIFICATION_BADGES_ENABLED] = enabled }
    }

    suspend fun toggleHiddenPackage(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_PACKAGES] = if (packageName in current) {
                current - packageName
            } else {
                current + packageName
            }
        }
    }

    suspend fun dismissDefaultBanner() {
        context.launcherDataStore.edit { it[Keys.DEFAULT_BANNER_DISMISSED] = true }
    }

    suspend fun resetAll() {
        context.launcherDataStore.edit { it.clear() }
    }
}
