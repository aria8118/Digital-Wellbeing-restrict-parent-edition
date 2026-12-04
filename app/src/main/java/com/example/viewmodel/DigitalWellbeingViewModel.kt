package com.example.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppUsageItem
import com.example.data.DayUsageSummary
import com.example.data.DonutSegmentData
import com.example.data.HiddenSettingsState
import com.example.data.InstalledAppInfo
import com.example.data.RawDayUsage
import com.example.data.SettingsDataStore
import com.example.data.UsageMetric
import com.example.data.UsageNotificationListenerService
import com.example.data.UsageStatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DigitalWellbeingUiState(
    val isLoading: Boolean = true,
    val hasUsagePermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val weekOffset: Int = 0,
    val weekDays: List<DayUsageSummary> = emptyList(),
    val selectedDayIndex: Int = 0,
    val todaySummary: DayUsageSummary? = null,
    val todayDonutSegments: List<DonutSegmentData> = emptyList(),
    val selectedMetric: UsageMetric = UsageMetric.SCREEN_TIME,
    val settings: HiddenSettingsState = HiddenSettingsState(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isHiddenSheetVisible: Boolean = false
) {
    val selectedDay: DayUsageSummary?
        get() = weekDays.getOrNull(selectedDayIndex) ?: todaySummary
}

class DigitalWellbeingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UsageStatsRepository(application.applicationContext)
    private val settingsDataStore = SettingsDataStore(application.applicationContext)

    private val _isLoading = MutableStateFlow(true)
    private val _hasUsagePermission = MutableStateFlow(false)
    private val _hasNotificationPermission = MutableStateFlow(false)
    private val _weekOffset = MutableStateFlow(0)
    private val _rawWeekDays = MutableStateFlow<List<RawDayUsage>>(emptyList())
    private val _rawCurrentWeekDays = MutableStateFlow<List<RawDayUsage>>(emptyList())
    private val _selectedDayIndex = MutableStateFlow(0)
    private val _selectedMetric = MutableStateFlow(UsageMetric.SCREEN_TIME)
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isHiddenSheetVisible = MutableStateFlow(false)

    val uiState: StateFlow<DigitalWellbeingUiState> = combine(
        combine(_isLoading, _hasUsagePermission, _hasNotificationPermission) { l, u, n -> Triple(l, u, n) },
        combine(_weekOffset, _rawWeekDays, _rawCurrentWeekDays) { w, r, cur -> Triple(w, r, cur) },
        combine(_selectedDayIndex, _selectedMetric, _isHiddenSheetVisible) { idx, metric, hidden -> Triple(idx, metric, hidden) },
        settingsDataStore.settingsFlow,
        _installedApps
    ) { perms, weeks, nav, settings, installed ->
        val (loading, hasUsage, hasNotif) = perms
        val (weekOff, rawWeek, rawCurrentWeek) = weeks
        val (selectedIdx, metric, hiddenVisible) = nav

        val mergedWeek = rawWeek.map { mergeDayWithSettings(it, settings) }
        val mergedCurrentWeek = rawCurrentWeek.map { mergeDayWithSettings(it, settings) }
        val today = mergedCurrentWeek.firstOrNull { it.isToday } ?: mergedWeek.firstOrNull { it.isToday }
        val donut = buildDonutSegments(today)

        val safeIdx = selectedIdx.coerceIn(0, (mergedWeek.size - 1).coerceAtLeast(0))

        DigitalWellbeingUiState(
            isLoading = loading,
            hasUsagePermission = hasUsage,
            hasNotificationPermission = hasNotif,
            weekOffset = weekOff,
            weekDays = mergedWeek,
            selectedDayIndex = safeIdx,
            todaySummary = today,
            todayDonutSegments = donut,
            selectedMetric = metric,
            settings = settings,
            installedApps = installed,
            isHiddenSheetVisible = hiddenVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DigitalWellbeingUiState()
    )

    init {
        refreshUsageData()
    }

    fun refreshUsageData() {
        viewModelScope.launch {
            _isLoading.value = true
            val usageGranted = repository.hasUsageStatsPermission()
            val notifGranted = UsageNotificationListenerService.isEnabled(getApplication())
            _hasUsagePermission.value = usageGranted
            _hasNotificationPermission.value = notifGranted

            val currentWeek = repository.queryWeekRealUsage(weekOffset = 0)
            _rawCurrentWeekDays.value = currentWeek

            val targetWeek = if (_weekOffset.value == 0) {
                currentWeek
            } else {
                repository.queryWeekRealUsage(weekOffset = _weekOffset.value)
            }
            _rawWeekDays.value = targetWeek

            // Select Today by default when on current week and first load or out of bounds
            if (_weekOffset.value == 0) {
                val todayIdx = targetWeek.indexOfFirst { it.isToday }
                if (todayIdx >= 0 && (_selectedDayIndex.value !in targetWeek.indices || targetWeek[_selectedDayIndex.value].isFuture)) {
                    _selectedDayIndex.value = todayIdx
                }
            }

            if (_installedApps.value.isEmpty()) {
                _installedApps.value = repository.getInstalledLauncherApps()
            }
            _isLoading.value = false
        }
    }

    fun getAppIcon(packageName: String): ImageBitmap? =
        repository.getCachedOrLoadAppIcon(packageName)

    fun selectMetric(metric: UsageMetric) {
        _selectedMetric.value = metric
    }

    fun selectDayIndex(index: Int) {
        val days = _rawWeekDays.value
        val target = days.getOrNull(index) ?: return
        if (!target.isFuture) {
            _selectedDayIndex.value = index
        }
    }

    fun navigatePreviousDay() {
        val currentIdx = _selectedDayIndex.value
        if (currentIdx > 0) {
            _selectedDayIndex.value = currentIdx - 1
        } else {
            // Move to previous week, Saturday (index 6)
            viewModelScope.launch {
                _weekOffset.value -= 1
                val prevWeek = repository.queryWeekRealUsage(_weekOffset.value)
                _rawWeekDays.value = prevWeek
                _selectedDayIndex.value = (prevWeek.size - 1).coerceAtLeast(0)
            }
        }
    }

    fun navigateNextDay() {
        val days = _rawWeekDays.value
        val currentIdx = _selectedDayIndex.value
        val nextDay = days.getOrNull(currentIdx + 1)
        if (nextDay != null && !nextDay.isFuture) {
            _selectedDayIndex.value = currentIdx + 1
        } else if (nextDay == null && _weekOffset.value < 0) {
            // Move to next week, Sunday (index 0)
            viewModelScope.launch {
                _weekOffset.value += 1
                val nextWeek = if (_weekOffset.value == 0) {
                    _rawCurrentWeekDays.value
                } else {
                    repository.queryWeekRealUsage(_weekOffset.value)
                }
                _rawWeekDays.value = nextWeek
                _selectedDayIndex.value = 0
            }
        }
    }

    fun canNavigateNextDay(): Boolean {
        val state = uiState.value
        val current = state.selectedDay ?: return false
        return !current.isToday && !current.isFuture
    }

    // Hidden Settings Sheet Visibility
    fun openHiddenSettings() {
        _isHiddenSheetVisible.value = true
    }

    fun closeHiddenSettings() {
        _isHiddenSheetVisible.value = false
    }

    // Hidden Settings Mutators
    fun setOverridesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setOverridesEnabled(enabled) }
    }

    fun setAppScreenTimeOverride(
        dateKey: String,
        packageName: String,
        minutes: Int?,
        customDisplayName: String? = null,
        isCustomEntry: Boolean = false
    ) {
        viewModelScope.launch {
            settingsDataStore.setAppScreenTimeOverride(
                dateKey = dateKey,
                packageName = packageName,
                screenTimeMinutes = minutes?.coerceAtLeast(0),
                customDisplayName = customDisplayName,
                isCustomEntry = isCustomEntry
            )
        }
    }

    fun setAppHidden(dateKey: String, packageName: String, hidden: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAppHidden(dateKey, packageName, hidden)
        }
    }

    fun clearAppOverride(dateKey: String, packageName: String) {
        viewModelScope.launch {
            settingsDataStore.clearAppOverride(dateKey, packageName)
        }
    }

    fun setDayCountersOverride(dateKey: String, unlocks: Int?, notifications: Int?) {
        viewModelScope.launch {
            settingsDataStore.setDayCountersOverride(
                dateKey = dateKey,
                unlocks = unlocks?.coerceAtLeast(0),
                notifications = notifications?.coerceAtLeast(0)
            )
        }
    }

    fun resetDayOverrides(dateKey: String) {
        viewModelScope.launch { settingsDataStore.resetDayOverrides(dateKey) }
    }

    fun resetAllOverrides() {
        viewModelScope.launch { settingsDataStore.resetAllOverrides() }
    }

    // Digital Wellbeing Tools (App Timers, Bedtime, Focus Mode)
    fun setAppTimer(packageName: String, minutes: Int?) {
        viewModelScope.launch { settingsDataStore.setAppTimer(packageName, minutes) }
    }

    fun setBedtimeMode(enabled: Boolean, schedule: String) {
        viewModelScope.launch { settingsDataStore.setBedtimeMode(enabled, schedule) }
    }

    fun setFocusMode(enabled: Boolean, pausedPackages: Set<String>) {
        viewModelScope.launch { settingsDataStore.setFocusMode(enabled, pausedPackages) }
    }

    private fun mergeDayWithSettings(
        raw: RawDayUsage,
        settings: HiddenSettingsState
    ): DayUsageSummary {
        val dayOverride = if (settings.overridesEnabled) settings.dayOverrides[raw.dateKey] else null
        val overrideMap = dayOverride?.appOverrides ?: emptyMap()

        val allPackageKeys = LinkedHashSet<String>().apply {
            addAll(raw.apps.keys)
            addAll(overrideMap.keys)
        }

        val allItems = allPackageKeys.map { pkg ->
            val rawApp = raw.apps[pkg]
            val ov = overrideMap[pkg]

            val actualMs = rawApp?.screenTimeMs ?: 0L
            val displayedMs = if (ov?.screenTimeMinutes != null) {
                ov.screenTimeMinutes.toLong() * 60_000L
            } else {
                actualMs
            }

            val actualNotifs = rawApp?.notifications ?: 0
            val displayedNotifs = ov?.notifications ?: actualNotifs

            val actualOpens = rawApp?.timesOpened ?: 0
            val displayedOpens = ov?.timesOpened ?: actualOpens

            val appName = ov?.customDisplayName
                ?: rawApp?.appName
                ?: pkg.removePrefix("custom:")

            val isOverridden = ov != null && (
                ov.screenTimeMinutes != null ||
                    ov.notifications != null ||
                    ov.timesOpened != null ||
                    ov.isHidden ||
                    ov.isCustomEntry
                )

            AppUsageItem(
                packageName = pkg,
                appName = appName,
                actualScreenTimeMs = actualMs,
                displayedScreenTimeMs = displayedMs,
                actualNotifications = actualNotifs,
                displayedNotifications = displayedNotifs,
                actualTimesOpened = actualOpens,
                displayedTimesOpened = displayedOpens,
                timerLimitMinutes = settings.appTimersMinutes[pkg],
                isHidden = ov?.isHidden ?: false,
                isOverridden = isOverridden,
                isCustomEntry = ov?.isCustomEntry ?: false
            )
        }.sortedByDescending { it.displayedScreenTimeMs }

        val visibleItems = allItems.filter { !it.isHidden && (it.displayedScreenTimeMs > 0L || it.displayedNotifications > 0 || it.displayedTimesOpened > 0) }

        val actualTotalMs = raw.apps.values.sumOf { it.screenTimeMs }
        val displayedTotalMs = visibleItems.sumOf { it.displayedScreenTimeMs }

        val actualUnlocks = raw.unlocks
        val displayedUnlocks = dayOverride?.unlocksOverride ?: actualUnlocks

        val actualNotifications = raw.notifications
        val displayedNotifications = dayOverride?.notificationsOverride ?: actualNotifications

        val actualOpens = raw.apps.values.sumOf { it.timesOpened }
        val displayedOpens = visibleItems.sumOf { it.displayedTimesOpened }

        return DayUsageSummary(
            dateKey = raw.dateKey,
            dayOfWeekLabel = raw.dayOfWeekLabel,
            fullDateLabel = raw.fullDateLabel,
            isToday = raw.isToday,
            isYesterday = raw.isYesterday,
            isFuture = raw.isFuture,
            actualTotalScreenTimeMs = actualTotalMs,
            displayedTotalScreenTimeMs = displayedTotalMs,
            actualUnlocks = actualUnlocks,
            displayedUnlocks = displayedUnlocks,
            actualNotifications = actualNotifications,
            displayedNotifications = displayedNotifications,
            actualTotalTimesOpened = actualOpens,
            displayedTotalTimesOpened = displayedOpens,
            visibleApps = visibleItems,
            allApps = allItems
        )
    }

    private fun buildDonutSegments(today: DayUsageSummary?): List<DonutSegmentData> {
        if (today == null || today.displayedTotalScreenTimeMs <= 0L) return emptyList()
        val apps = today.visibleApps.filter { it.displayedScreenTimeMs > 0L }
        if (apps.isEmpty()) return emptyList()

        val total = apps.sumOf { it.displayedScreenTimeMs }.toFloat().coerceAtLeast(1f)
        if (apps.size <= 3) {
            return apps.map { app ->
                DonutSegmentData(
                    label = shortenDonutLabel(app.appName),
                    packageName = app.packageName,
                    durationMs = app.displayedScreenTimeMs,
                    fraction = app.displayedScreenTimeMs / total
                )
            }
        }

        // Top 2 apps + "Other" (exact Digital Wellbeing visual style from Screenshot 1)
        val topTwo = apps.take(2)
        val otherMs = apps.drop(2).sumOf { it.displayedScreenTimeMs }
        val segments = topTwo.map { app ->
            DonutSegmentData(
                label = shortenDonutLabel(app.appName),
                packageName = app.packageName,
                durationMs = app.displayedScreenTimeMs,
                fraction = app.displayedScreenTimeMs / total
            )
        }.toMutableList()

        if (otherMs > 0L) {
            segments.add(
                DonutSegmentData(
                    label = "Other",
                    packageName = null,
                    durationMs = otherMs,
                    fraction = otherMs / total
                )
            )
        }
        return segments
    }

    private fun shortenDonutLabel(name: String): String {
        val trimmed = name.trim()
        return if (trimmed.length > 9) {
            trimmed.take(6).trimEnd() + "..."
        } else {
            trimmed
        }
    }
}
