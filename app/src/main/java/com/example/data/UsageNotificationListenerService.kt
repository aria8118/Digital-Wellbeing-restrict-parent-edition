package com.example.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UsageNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        val pkg = sbn?.packageName ?: return
        if (pkg == applicationContext.packageName) return
        if (sbn.isOngoing) return

        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(sbn.postTime))
        incrementNotificationCount(applicationContext, dateKey, pkg)
    }

    companion object {
        private const val PREFS_NAME = "dw_real_notification_counts"

        fun isEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val expected = ComponentName(context, UsageNotificationListenerService::class.java)
                .flattenToString()
            return enabledListeners.split(":").any {
                it.equals(expected, ignoreCase = true) ||
                    it.contains(context.packageName, ignoreCase = true)
            }
        }

        private fun incrementNotificationCount(context: Context, dateKey: String, packageName: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = "$dateKey|$packageName"
            val current = prefs.getInt(key, 0)
            prefs.edit().putInt(key, current + 1).apply()
        }

        fun getNotificationCountsForDate(context: Context, dateKey: String): Map<String, Int> {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prefix = "$dateKey|"
            val result = mutableMapOf<String, Int>()
            prefs.all.forEach { (k, v) ->
                if (k.startsWith(prefix) && v is Int && v > 0) {
                    result[k.removePrefix(prefix)] = v
                }
            }
            return result
        }
    }
}
