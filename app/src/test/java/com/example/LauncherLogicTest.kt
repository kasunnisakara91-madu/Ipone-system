package com.example

import com.example.data.AppComponentKey
import com.example.data.BuiltInWallpapers
import com.example.data.GestureAction
import com.example.data.HomeItem
import com.example.data.HomeItemEntity
import com.example.data.WallpaperTone
import com.example.manager.GestureManager
import com.example.manager.LauncherDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherLogicTest {

    @Test
    fun `component key serializes and deserializes cleanly`() {
        val key = AppComponentKey("com.demo.app", "com.demo.app.MainActivity")
        val serialized = key.serialize()
        assertEquals("com.demo.app/com.demo.app.MainActivity", serialized)
        assertEquals(key, AppComponentKey.deserialize(serialized))
        assertNull(AppComponentKey.deserialize("invalid"))
    }

    @Test
    fun `home item entity round trips shortcut, folder, and widget`() {
        val shortcut = HomeItem.AppShortcut(
            id = 1L,
            page = 0,
            orderIndex = 2,
            isDock = true,
            packageName = "com.android.dialer",
            activityName = "com.android.dialer.MainActivity"
        )
        val restoredShortcut = HomeItemEntity.fromDomain(shortcut).toDomain() as? HomeItem.AppShortcut
        assertNotNull(restoredShortcut)
        assertEquals(shortcut, restoredShortcut)

        val folder = HomeItem.Folder(
            id = 42L,
            page = 1,
            orderIndex = 3,
            title = "Media",
            apps = listOf(
                AppComponentKey("com.demo.music", "com.demo.music.PlayerActivity"),
                AppComponentKey("com.demo.video", "com.demo.video.MainActivity")
            )
        )
        val restoredFolder = HomeItemEntity.fromDomain(folder).toDomain() as? HomeItem.Folder
        assertNotNull(restoredFolder)
        assertEquals("Media", restoredFolder?.title)
        assertEquals(2, restoredFolder?.apps?.size)

        val widget = HomeItem.Widget(
            id = 7L,
            page = 0,
            orderIndex = 0,
            appWidgetId = 99,
            spanX = 4,
            spanY = 2
        )
        val restoredWidget = HomeItemEntity.fromDomain(widget).toDomain() as? HomeItem.Widget
        assertNotNull(restoredWidget)
        assertEquals(99, restoredWidget?.appWidgetId)
        assertEquals(4, restoredWidget?.spanX)
        assertEquals(2, restoredWidget?.spanY)
    }

    @Test
    fun `built in wallpapers include dark and light themes with safe fallback`() {
        assertTrue(BuiltInWallpapers.all.any { it.tone == WallpaperTone.DARK })
        assertTrue(BuiltInWallpapers.all.any { it.tone == WallpaperTone.LIGHT })
        assertEquals("aurora", BuiltInWallpapers.findById("unknown_id").id)
    }

    @Test
    fun `gesture manager dispatches all launcher actions`() {
        var destination: LauncherDestination? = null
        var editToggled = false

        GestureManager.resolveAction(
            action = GestureAction.OPEN_CONTROL_CENTER,
            onNavigate = { destination = it },
            onToggleEditMode = { editToggled = true }
        )
        assertEquals(LauncherDestination.ControlCenter, destination)

        GestureManager.resolveAction(
            action = GestureAction.EDIT_HOME,
            onNavigate = { destination = it },
            onToggleEditMode = { editToggled = true }
        )
        assertTrue(editToggled)
    }
}
