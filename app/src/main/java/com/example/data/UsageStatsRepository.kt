package com.example.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class UsageStatsRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val labelCache = ConcurrentHashMap<String, String>()

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun getInstalledLauncherApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seen = HashSet<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            labelCache[pkg] = label
            InstalledAppInfo(packageName = pkg, appName = label)
        }.sortedBy { it.appName.lowercase(Locale.getDefault()) }
    }

    fun getCachedOrLoadAppIcon(packageName: String): ImageBitmap? {
        if (packageName.startsWith("custom:")) return null
        iconCache[packageName]?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawableToBitmap(drawable, 96)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache[packageName] = imageBitmap
            imageBitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveAppName(packageName: String): String {
        labelCache[packageName]?.let { return it }
        return try {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            val label = pm.getApplicationLabel(appInfo).toString()
            labelCache[packageName] = label
            label
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    /**
     * Queries real phone usage for the Sunday–Saturday week offset by [weekOffset]
     * (0 = current week, -1 = previous week, etc.).
     */
    suspend fun queryWeekRealUsage(weekOffset: Int = 0): List<RawDayUsage> = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        val todayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMs = todayCal.timeInMillis
        val yesterdayStartMs = todayStartMs - 86_400_000L

        // Find Sunday of the target week
        val weekStartCal = (todayCal.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.SUNDAY
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            add(Calendar.WEEK_OF_YEAR, weekOffset)
        }

        val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayShortFormat = SimpleDateFormat("EEE", Locale.US)
        val fullDateFormat = SimpleDateFormat("EEE, MMM d", Locale.US)

        val hasPermission = hasUsageStatsPermission()
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        val launcherPackages = getInstalledLauncherApps().map { it.packageName }.toSet()

        val days = mutableListOf<RawDayUsage>()
        for (i in 0 until 7) {
            val dayCal = (weekStartCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, i)
            }
            val dayStartMs = dayCal.timeInMillis
            val dayEndMs = dayStartMs + 86_400_000L
            val isToday = dayStartMs == todayStartMs
            val isYesterday = dayStartMs == yesterdayStartMs
            val isFuture = dayStartMs > todayStartMs

            val dateKey = dateKeyFormat.format(Date(dayStartMs))
            val dayShort = dayShortFormat.format(Date(dayStartMs))
            val fullDate = fullDateFormat.format(Date(dayStartMs))

            if (!hasPermission || usageStatsManager == null || isFuture) {
                days.add(
                    RawDayUsage(
                        dateKey = dateKey,
                        dayOfWeekLabel = dayShort,
                        fullDateLabel = fullDate,
                        isToday = isToday,
                        isYesterday = isYesterday,
                        isFuture = isFuture,
                        unlocks = 0,
                        notifications = 0,
                        apps = emptyMap()
                    )
                )
                continue
            }

            val effectiveEndMs = minOf(dayEndMs, nowMillis)
            val realDay = computeDayFromUsageManager(
                usm = usageStatsManager,
                dayStartMs = dayStartMs,
                dayEndMs = effectiveEndMs,
                dateKey = dateKey,
                dayShort = dayShort,
                fullDate = fullDate,
                isToday = isToday,
                isYesterday = isYesterday,
                launcherPackages = launcherPackages
            )
            days.add(realDay)
        }
        days
    }

    private fun computeDayFromUsageManager(
        usm: UsageStatsManager,
        dayStartMs: Long,
        dayEndMs: Long,
        dateKey: String,
        dayShort: String,
        fullDate: String,
        isToday: Boolean,
        isYesterday: Boolean,
        launcherPackages: Set<String>
    ): RawDayUsage {
        val durationsMs = mutableMapOf<String, Long>()
        val openCounts = mutableMapOf<String, Int>()
        var keyguardUnlocks = 0
        var screenInteractiveCount = 0

        try {
            val events = usm.queryEvents(dayStartMs, dayEndMs)
            val event = UsageEvents.Event()
            var activePackage: String? = null
            var activeStartTime = 0L
            var lastOpenedPackage: String? = null

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                val ts = event.timeStamp

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        // Close previous active package if different
                        if (activePackage != null && activePackage != pkg && activeStartTime > 0L) {
                            val delta = (ts - activeStartTime).coerceAtLeast(0L)
                            if (delta in 1L..MAX_SINGLE_SESSION_MS) {
                                durationsMs[activePackage!!] = (durationsMs[activePackage!!] ?: 0L) + delta
                            }
                        }
                        if (activePackage != pkg) {
                            activePackage = pkg
                            activeStartTime = ts
                        }
                        if (lastOpenedPackage != pkg) {
                            openCounts[pkg] = (openCounts[pkg] ?: 0) + 1
                            lastOpenedPackage = pkg
                        }
                    }

                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        if (activePackage == pkg && activeStartTime > 0L) {
                            val delta = (ts - activeStartTime).coerceAtLeast(0L)
                            if (delta in 1L..MAX_SINGLE_SESSION_MS) {
                                durationsMs[pkg] = (durationsMs[pkg] ?: 0L) + delta
                            }
                            activePackage = null
                            activeStartTime = 0L
                        }
                    }

                    UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                    UsageEvents.Event.KEYGUARD_SHOWN -> {
                        if (activePackage != null && activeStartTime > 0L) {
                            val delta = (ts - activeStartTime).coerceAtLeast(0L)
                            if (delta in 1L..MAX_SINGLE_SESSION_MS) {
                                durationsMs[activePackage!!] = (durationsMs[activePackage!!] ?: 0L) + delta
                            }
                        }
                        activePackage = null
                        activeStartTime = 0L
                        lastOpenedPackage = null
                    }

                    UsageEvents.Event.KEYGUARD_HIDDEN -> {
                        keyguardUnlocks++
                    }

                    UsageEvents.Event.SCREEN_INTERACTIVE -> {
                        screenInteractiveCount++
                    }
                }
            }

            // Close any session still active at end of window
            if (activePackage != null && activeStartTime > 0L && dayEndMs > activeStartTime) {
                val delta = (dayEndMs - activeStartTime).coerceAtLeast(0L)
                if (delta in 1L..MAX_SINGLE_SESSION_MS) {
                    durationsMs[activePackage!!] = (durationsMs[activePackage!!] ?: 0L) + delta
                }
            }
        } catch (_: SecurityException) {
            // Permission revoked mid-query
        } catch (_: Exception) {
            // Defensive guard for vendor quirks
        }

        // Fallback to INTERVAL_DAILY stats if events were purged by OS (older days)
        if (durationsMs.isEmpty()) {
            try {
                val dailyStats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStartMs,
                    dayEndMs
                ) ?: emptyList()

                dailyStats.forEach { stat ->
                    val pkg = stat.packageName ?: return@forEach
                    if (stat.totalTimeInForeground > 0L &&
                        stat.lastTimeUsed in dayStartMs..dayEndMs
                    ) {
                        durationsMs[pkg] = (durationsMs[pkg] ?: 0L) + stat.totalTimeInForeground
                    }
                }
            } catch (_: Exception) {
                // Ignore fallback failure
            }
        }

        val notificationCounts = UsageNotificationListenerService.getNotificationCountsForDate(
            context,
            dateKey
        )

        val allPackages = (durationsMs.keys + openCounts.keys + notificationCounts.keys)
            .filter { pkg -> isTrackableUserApp(pkg, launcherPackages) }

        val appMap = mutableMapOf<String, RawAppDayUsage>()
        allPackages.forEach { pkg ->
            val timeMs = durationsMs[pkg] ?: 0L
            val opens = openCounts[pkg] ?: 0
            val notifs = notificationCounts[pkg] ?: 0
            if (timeMs > 0L || opens > 0 || notifs > 0) {
                appMap[pkg] = RawAppDayUsage(
                    packageName = pkg,
                    appName = resolveAppName(pkg),
                    screenTimeMs = timeMs,
                    notifications = notifs,
                    timesOpened = opens
                )
            }
        }

        val realUnlocks = if (keyguardUnlocks > 0) keyguardUnlocks else screenInteractiveCount
        val realNotifications = notificationCounts.values.sum()

        return RawDayUsage(
            dateKey = dateKey,
            dayOfWeekLabel = dayShort,
            fullDateLabel = fullDate,
            isToday = isToday,
            isYesterday = isYesterday,
            isFuture = false,
            unlocks = realUnlocks,
            notifications = realNotifications,
            apps = appMap
        )
    }

    private fun isTrackableUserApp(packageName: String, launcherPackages: Set<String>): Boolean {
        if (packageName == context.packageName) return false
        if (packageName in IGNORED_SYSTEM_PACKAGES) return false
        if (launcherPackages.isEmpty()) return true
        return packageName in launcherPackages || !packageName.startsWith("com.android.systemui")
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) minOf(drawable.intrinsicWidth, sizePx) else sizePx
        val height = if (drawable.intrinsicHeight > 0) minOf(drawable.intrinsicHeight, sizePx) else sizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val MAX_SINGLE_SESSION_MS = 6L * 60L * 60L * 1000L // 6h safety cap per event gap
        private val IGNORED_SYSTEM_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher3",
            "com.sec.android.app.launcher",
            "com.miui.home",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller"
        )
    }
}
