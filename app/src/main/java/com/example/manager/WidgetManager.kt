package com.example.manager

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import android.graphics.Canvas

data class WidgetProviderDisplay(
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val appName: String,
    val defaultSpanX: Int,
    val defaultSpanY: Int
)

class WidgetManager(private val context: Context) {

    companion object {
        const val APP_WIDGET_HOST_ID = 1024
    }

    private val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(context)
    }.getOrNull()

    private val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, APP_WIDGET_HOST_ID)

    private var isListening = false

    fun startListening() {
        if (!isListening) {
            runCatching {
                appWidgetHost.startListening()
                isListening = true
            }
        }
    }

    fun stopListening() {
        if (isListening) {
            runCatching {
                appWidgetHost.stopListening()
                isListening = false
            }
        }
    }

    fun getInstalledProviders(): List<WidgetProviderDisplay> {
        val manager = appWidgetManager ?: return emptyList()
        val pm = context.packageManager
        return runCatching {
            manager.installedProviders.map { info ->
                val label = runCatching { info.loadLabel(pm) }.getOrNull() ?: info.provider.shortClassName
                val appName = runCatching {
                    val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrNull() ?: info.provider.packageName

                val spanX = ((info.minWidth + 30) / 70).coerceIn(1, 4)
                val spanY = ((info.minHeight + 30) / 70).coerceIn(1, 4)

                WidgetProviderDisplay(
                    providerInfo = info,
                    label = label,
                    appName = appName,
                    defaultSpanX = spanX.coerceAtLeast(2),
                    defaultSpanY = spanY.coerceAtLeast(2)
                )
            }.sortedWith(compareBy({ it.appName.lowercase() }, { it.label.lowercase() }))
        }.getOrDefault(emptyList())
    }

    fun loadProviderIcon(info: AppWidgetProviderInfo): ImageBitmap? {
        return runCatching {
            val drawable = info.loadIcon(context, context.resources.displayMetrics.densityDpi)
                ?: return null
            val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, 96, 96)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun bindAppWidgetIdIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
        val manager = appWidgetManager ?: return false
        return runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager?.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun createConfigureIntent(appWidgetId: Int): Intent? {
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        val configureComponent = info.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configureComponent
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun createHostView(appWidgetId: Int): AppWidgetHostView? {
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }

    fun updateWidgetSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        runCatching {
            val options = Bundle()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                hostView.updateAppWidgetSize(options, widthDp, heightDp, widthDp, heightDp)
            }
        }
    }
}
