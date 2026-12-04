package com.example.data

enum class UsageMetric(val routeArg: String) {
    SCREEN_TIME("screen_time"),
    NOTIFICATIONS("notifications"),
    TIMES_OPENED("times_opened");

    companion object {
        fun fromRouteArg(arg: String?): UsageMetric =
            entries.firstOrNull { it.routeArg == arg } ?: SCREEN_TIME
    }
}

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class RawAppDayUsage(
    val packageName: String,
    val appName: String,
    val screenTimeMs: Long,
    val notifications: Int,
    val timesOpened: Int
)

data class RawDayUsage(
    val dateKey: String,
    val dayOfWeekLabel: String,
    val fullDateLabel: String,
    val isToday: Boolean,
    val isYesterday: Boolean,
    val isFuture: Boolean,
    val unlocks: Int,
    val notifications: Int,
    val apps: Map<String, RawAppDayUsage>
)

data class AppUsageOverride(
    val packageName: String,
    val customDisplayName: String? = null,
    val screenTimeMinutes: Int? = null,
    val notifications: Int? = null,
    val timesOpened: Int? = null,
    val isHidden: Boolean = false,
    val isCustomEntry: Boolean = false
)

data class DayOverrideConfig(
    val dateKey: String,
    val unlocksOverride: Int? = null,
    val notificationsOverride: Int? = null,
    val appOverrides: Map<String, AppUsageOverride> = emptyMap()
)

data class HiddenSettingsState(
    val overridesEnabled: Boolean = true,
    val dayOverrides: Map<String, DayOverrideConfig> = emptyMap(),
    val appTimersMinutes: Map<String, Int> = emptyMap(),
    val bedtimeEnabled: Boolean = false,
    val bedtimeSchedule: String = "11:00 PM – 7:00 AM",
    val focusModeEnabled: Boolean = false,
    val focusPausedPackages: Set<String> = emptySet()
)

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val actualScreenTimeMs: Long,
    val displayedScreenTimeMs: Long,
    val actualNotifications: Int,
    val displayedNotifications: Int,
    val actualTimesOpened: Int,
    val displayedTimesOpened: Int,
    val timerLimitMinutes: Int? = null,
    val isHidden: Boolean = false,
    val isOverridden: Boolean = false,
    val isCustomEntry: Boolean = false
)

data class DayUsageSummary(
    val dateKey: String,
    val dayOfWeekLabel: String,
    val fullDateLabel: String,
    val isToday: Boolean,
    val isYesterday: Boolean,
    val isFuture: Boolean,
    val actualTotalScreenTimeMs: Long,
    val displayedTotalScreenTimeMs: Long,
    val actualUnlocks: Int,
    val displayedUnlocks: Int,
    val actualNotifications: Int,
    val displayedNotifications: Int,
    val actualTotalTimesOpened: Int,
    val displayedTotalTimesOpened: Int,
    val visibleApps: List<AppUsageItem>,
    val allApps: List<AppUsageItem>
)

data class DonutSegmentData(
    val label: String,
    val packageName: String?,
    val durationMs: Long,
    val fraction: Float
)

/**
 * Formats milliseconds identically to Android Digital Wellbeing:
 * - Header totals: "6 hr, 57 min", "45 min", "0 min"
 * - App list rows: "3 hr, 46 min", "6 minutes", "1 minute", "Less than 1 minute"
 */
fun formatDigitalWellbeingTotal(durationMs: Long): String {
    val totalMinutes = (durationMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours hr, $minutes min"
        hours > 0L -> "$hours hr"
        else -> "$minutes min"
    }
}

fun formatDigitalWellbeingAppRow(durationMs: Long): String {
    if (durationMs <= 0L) return "0 minutes"
    val totalMinutes = durationMs / 60_000L
    if (totalMinutes < 1L) return "Less than 1 minute"
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours hr, $minutes min"
        hours > 0L -> if (hours == 1L) "1 hr" else "$hours hr"
        minutes == 1L -> "1 minute"
        else -> "$minutes minutes"
    }
}

fun formatTimerLimit(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
