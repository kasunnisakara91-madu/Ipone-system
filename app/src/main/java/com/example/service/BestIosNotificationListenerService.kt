package com.example.service

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Privacy-preserving NotificationListenerService.
 * Counts active notifications per package name in memory only.
 * Never reads, stores, or transmits notification titles, messages, or contents.
 */
class BestIosNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        recountActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        recountActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        recountActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _badgeCounts.value = emptyMap()
    }

    private fun recountActiveNotifications() {
        val counts = runCatching {
            activeNotifications
                ?.filter { !it.isOngoing }
                ?.groupingBy { it.packageName }
                ?.eachCount()
                ?: emptyMap()
        }.getOrDefault(emptyMap())
        _badgeCounts.value = counts
    }

    companion object {
        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

        fun isNotificationAccessGranted(context: Context): Boolean {
            return runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
            }.getOrDefault(false)
        }

        fun createNotificationListenerSettingsIntent(): Intent {
            return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
