package com.example.manager

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.AppCategory
import com.example.data.AppComponentKey
import com.example.data.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AppManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    private val iconCache = object : LruCache<String, ImageBitmap>(120) {}

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private var packageReceiver: BroadcastReceiver? = null

    fun startWatchingPackages(onAppsChanged: () -> Unit = {}) {
        if (packageReceiver != null) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (pkg != null) {
                    evictPackageIcons(pkg)
                }
                onAppsChanged()
            }
        }
        packageReceiver = receiver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }

    fun stopWatchingPackages() {
        packageReceiver?.let {
            runCatching { context.unregisterReceiver(it) }
            packageReceiver = null
        }
    }

    private fun evictPackageIcons(packageName: String) {
        val keysToRemove = iconCache.snapshot().keys.filter { it.startsWith("$packageName/") }
        keysToRemove.forEach { iconCache.remove(it) }
    }

    suspend fun refreshInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos: List<ResolveInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val ownPackage = context.packageName
        val apps = resolveInfos
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkgName = activityInfo.packageName ?: return@mapNotNull null
                if (pkgName == ownPackage) return@mapNotNull null
                val label = runCatching {
                    info.loadLabel(packageManager)?.toString()?.trim()
                }.getOrNull().takeUnless { it.isNullOrBlank() } ?: pkgName

                val appInfo = activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                AppInfo(
                    packageName = pkgName,
                    activityName = activityInfo.name,
                    label = label,
                    category = resolveCategory(pkgName, label, appInfo),
                    isSystemApp = isSystem
                )
            }
            .distinctBy { it.key.serialize() }
            .sortedBy { it.label.lowercase() }

        _installedApps.value = apps
        apps
    }

    private fun resolveCategory(
        packageName: String,
        label: String,
        appInfo: ApplicationInfo
    ): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_NEWS,
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.INFORMATION
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_ACCESSIBILITY -> return AppCategory.UTILITIES
            }
        }
        val lower = "$packageName $label".lowercase()
        return when {
            listOf("dialer", "phone", "contacts", "messaging", "mms", "sms", "whatsapp", "telegram", "signal", "mail", "gmail")
                .any { lower.contains(it) } -> AppCategory.COMMUNICATION
            listOf("instagram", "facebook", "twitter", "reddit", "tiktok", "snapchat", "discord", "threads", "social")
                .any { lower.contains(it) } -> AppCategory.SOCIAL
            listOf("camera", "gallery", "photos", "music", "spotify", "youtube", "netflix", "video", "vlc", "podcast")
                .any { lower.contains(it) } -> AppCategory.MEDIA
            listOf("docs", "sheets", "notes", "calendar", "drive", "keep", "office", "slack", "tasks", "clock")
                .any { lower.contains(it) } -> AppCategory.PRODUCTIVITY
            listOf("game", "playgames", "puzzle", "arcade", "chess")
                .any { lower.contains(it) } -> AppCategory.GAMES
            listOf("maps", "news", "weather", "chrome", "browser", "firefox", "wiki")
                .any { lower.contains(it) } -> AppCategory.INFORMATION
            listOf("settings", "calculator", "files", "filemanager", "deskclock", "flashlight", "terminal", "vending")
                .any { lower.contains(it) } -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }

    suspend fun getAppIcon(key: AppComponentKey): ImageBitmap? {
        val cacheKey = key.serialize()
        iconCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val component = ComponentName(key.packageName, key.activityName)
                val drawable = packageManager.getActivityIcon(component)
                drawableToImageBitmap(drawable, targetSizePx = 144).also { bitmap ->
                    iconCache.put(cacheKey, bitmap)
                }
            }.getOrNull()
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, targetSizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= targetSizePx * 2 && bmp.height <= targetSizePx * 2) {
                return bmp.asImageBitmap()
            }
        }
        val width = targetSizePx.coerceAtLeast(1)
        val height = targetSizePx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    fun launchApp(key: AppComponentKey): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(key.packageName, key.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = packageManager.getLaunchIntentForPackage(key.packageName)
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull()
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultHomeChooserIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }
}
