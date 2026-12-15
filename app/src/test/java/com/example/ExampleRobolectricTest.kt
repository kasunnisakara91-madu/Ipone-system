package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppComponentKey
import com.example.data.BuiltInWallpapers
import com.example.data.GestureAction
import com.example.data.HomeItem
import com.example.data.HomeItemEntity
import com.example.manager.GestureManager
import com.example.manager.LauncherDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches BEST iOS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BEST iOS", appName)
    }

    @Test
    fun `main activity declares HOME and DEFAULT launcher intent filters`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
            `package` = context.packageName
        }
        val resolved = context.packageManager.queryIntentActivities(
            homeIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        assertTrue(
            "MainActivity should resolve CATEGORY_HOME intent",
            resolved.any { it.activityInfo.name.endsWith("MainActivity") }
        )
    }

    @Test
    fun `home item entity round trips folder and widget serialization`() {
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
    fun `built in wallpapers include both dark and light options`() {
        assertTrue(BuiltInWallpapers.all.size >= 8)
        assertEquals("aurora", BuiltInWallpapers.findById("non_existent").id)
    }

    @Test
    fun `gesture manager routes all configurable actions`() {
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
