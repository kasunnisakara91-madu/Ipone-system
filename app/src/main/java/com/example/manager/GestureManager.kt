package com.example.manager

import com.example.data.GestureAction

sealed interface LauncherDestination {
    data object Home : LauncherDestination
    data object AppDrawer : LauncherDestination
    data object Search : LauncherDestination
    data object ControlCenter : LauncherDestination
    data object Wallpapers : LauncherDestination
    data object Settings : LauncherDestination
}

object GestureManager {
    fun resolveAction(
        action: GestureAction,
        onNavigate: (LauncherDestination) -> Unit,
        onToggleEditMode: () -> Unit
    ) {
        when (action) {
            GestureAction.OPEN_APP_DRAWER -> onNavigate(LauncherDestination.AppDrawer)
            GestureAction.OPEN_SEARCH -> onNavigate(LauncherDestination.Search)
            GestureAction.OPEN_CONTROL_CENTER -> onNavigate(LauncherDestination.ControlCenter)
            GestureAction.OPEN_WALLPAPERS -> onNavigate(LauncherDestination.Wallpapers)
            GestureAction.OPEN_SETTINGS -> onNavigate(LauncherDestination.Settings)
            GestureAction.EDIT_HOME -> onToggleEditMode()
            GestureAction.NONE -> Unit
        }
    }
}
