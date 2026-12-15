package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class AppCategory(val displayName: String) {
    COMMUNICATION("Communication"),
    SOCIAL("Social"),
    PRODUCTIVITY("Productivity"),
    MEDIA("Entertainment"),
    UTILITIES("Utilities"),
    GAMES("Games"),
    INFORMATION("Reading & Info"),
    OTHER("Other")
}

data class AppComponentKey(
    val packageName: String,
    val activityName: String
) {
    fun serialize(): String = "$packageName/$activityName"

    companion object {
        fun deserialize(raw: String): AppComponentKey? {
            val idx = raw.indexOf('/')
            if (idx <= 0 || idx >= raw.length - 1) return null
            return AppComponentKey(
                packageName = raw.substring(0, idx),
                activityName = raw.substring(idx + 1)
            )
        }
    }
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isSystemApp: Boolean
) {
    val key: AppComponentKey get() = AppComponentKey(packageName, activityName)
}

sealed interface HomeItem {
    val id: Long
    val page: Int
    val orderIndex: Int

    data class AppShortcut(
        override val id: Long,
        override val page: Int,
        override val orderIndex: Int,
        val isDock: Boolean,
        val packageName: String,
        val activityName: String
    ) : HomeItem {
        val componentKey: AppComponentKey get() = AppComponentKey(packageName, activityName)
    }

    data class Folder(
        override val id: Long,
        override val page: Int,
        override val orderIndex: Int,
        val title: String,
        val apps: List<AppComponentKey>
    ) : HomeItem

    data class Widget(
        override val id: Long,
        override val page: Int,
        override val orderIndex: Int,
        val appWidgetId: Int,
        val spanX: Int = 4,
        val spanY: Int = 2
    ) : HomeItem
}

enum class IconSizeOption(val label: String, val iconDp: Int) {
    SMALL("Compact", 52),
    MEDIUM("Standard", 60),
    LARGE("Large", 68)
}

enum class AnimationSpeed(val label: String, val durationMultiplier: Float) {
    RELAXED("Relaxed", 1.35f),
    BALANCED("Balanced", 1.0f),
    SNAPPY("Snappy", 0.6f)
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class GestureAction(val label: String) {
    OPEN_APP_DRAWER("Open App Library"),
    OPEN_SEARCH("Open Spotlight Search"),
    OPEN_CONTROL_CENTER("Open Control Center"),
    OPEN_WALLPAPERS("Open Wallpapers"),
    OPEN_SETTINGS("Open Launcher Settings"),
    EDIT_HOME("Customize Home Screen"),
    NONE("Disabled")
}

data class LauncherSettings(
    val iconSize: IconSizeOption = IconSizeOption.MEDIUM,
    val gridColumns: Int = 4,
    val dockIconCount: Int = 4,
    val showAppLabels: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.BALANCED,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedWallpaperId: String = "aurora",
    val customWallpaperPath: String? = null,
    val swipeUpAction: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTapAction: GestureAction = GestureAction.OPEN_CONTROL_CENTER,
    val longPressAction: GestureAction = GestureAction.EDIT_HOME,
    val notificationBadgesEnabled: Boolean = false,
    val hiddenPackages: Set<String> = emptySet(),
    val defaultLauncherBannerDismissed: Boolean = false
)

enum class WallpaperTone {
    LIGHT,
    DARK
}

sealed class WallpaperPreset(
    val id: String,
    val title: String,
    val tone: WallpaperTone
) {
    class DrawableWallpaper(
        id: String,
        title: String,
        tone: WallpaperTone,
        @DrawableRes val drawableRes: Int
    ) : WallpaperPreset(id, title, tone)

    class GradientWallpaper(
        id: String,
        title: String,
        tone: WallpaperTone,
        val colors: List<Color>
    ) : WallpaperPreset(id, title, tone)
}

object BuiltInWallpapers {
    val all: List<WallpaperPreset> = listOf(
        WallpaperPreset.DrawableWallpaper(
            id = "aurora",
            title = "Liquid Aurora",
            tone = WallpaperTone.LIGHT,
            drawableRes = R.drawable.img_wallpaper_aurora_1797297071158
        ),
        WallpaperPreset.DrawableWallpaper(
            id = "obsidian",
            title = "Obsidian Fold",
            tone = WallpaperTone.DARK,
            drawableRes = R.drawable.img_wallpaper_obsidian_1797297073050
        ),
        WallpaperPreset.DrawableWallpaper(
            id = "dawn",
            title = "Pearl Dawn",
            tone = WallpaperTone.LIGHT,
            drawableRes = R.drawable.img_wallpaper_dawn_1797297073010
        ),
        WallpaperPreset.DrawableWallpaper(
            id = "prism",
            title = "Refraction Prism",
            tone = WallpaperTone.DARK,
            drawableRes = R.drawable.img_wallpaper_prism_1797297074273
        ),
        WallpaperPreset.GradientWallpaper(
            id = "midnight_indigo",
            title = "Midnight Glass",
            tone = WallpaperTone.DARK,
            colors = listOf(Color(0xFF070D19), Color(0xFF15274D), Color(0xFF1E3F66), Color(0xFF0A1220))
        ),
        WallpaperPreset.GradientWallpaper(
            id = "emerald_mist",
            title = "Emerald Mist",
            tone = WallpaperTone.DARK,
            colors = listOf(Color(0xFF071B1E), Color(0xFF0E3E44), Color(0xFF1B6462), Color(0xFF091A22))
        ),
        WallpaperPreset.GradientWallpaper(
            id = "glacier_silk",
            title = "Glacier Silk",
            tone = WallpaperTone.LIGHT,
            colors = listOf(Color(0xFFDDEEFF), Color(0xFFE8E2FF), Color(0xFFCDE9F6), Color(0xFFF6F9FF))
        ),
        WallpaperPreset.GradientWallpaper(
            id = "warm_quartz",
            title = "Warm Quartz",
            tone = WallpaperTone.LIGHT,
            colors = listOf(Color(0xFFFFEDE4), Color(0xFFF4D9E6), Color(0xFFDDE7FB), Color(0xFFFFF6F0))
        )
    )

    fun findById(id: String): WallpaperPreset =
        all.firstOrNull { it.id == id } ?: all.first()
}
