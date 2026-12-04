package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dwDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dw_calibration_prefs"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val OVERRIDES_ENABLED = booleanPreferencesKey("overrides_enabled")
        val DAY_OVERRIDES_JSON = stringPreferencesKey("day_overrides_json")
        val APP_TIMERS_JSON = stringPreferencesKey("app_timers_json")
        val BEDTIME_ENABLED = booleanPreferencesKey("bedtime_enabled")
        val BEDTIME_SCHEDULE = stringPreferencesKey("bedtime_schedule")
        val FOCUS_ENABLED = booleanPreferencesKey("focus_enabled")
        val FOCUS_PACKAGES_JSON = stringPreferencesKey("focus_packages_json")
    }

    val settingsFlow: Flow<HiddenSettingsState> = context.dwDataStore.data.map { prefs ->
        HiddenSettingsState(
            overridesEnabled = prefs[Keys.OVERRIDES_ENABLED] ?: true,
            dayOverrides = parseDayOverrides(prefs[Keys.DAY_OVERRIDES_JSON]),
            appTimersMinutes = parseAppTimers(prefs[Keys.APP_TIMERS_JSON]),
            bedtimeEnabled = prefs[Keys.BEDTIME_ENABLED] ?: false,
            bedtimeSchedule = prefs[Keys.BEDTIME_SCHEDULE] ?: "11:00 PM – 7:00 AM",
            focusModeEnabled = prefs[Keys.FOCUS_ENABLED] ?: false,
            focusPausedPackages = parseStringSet(prefs[Keys.FOCUS_PACKAGES_JSON])
        )
    }

    suspend fun setOverridesEnabled(enabled: Boolean) {
        context.dwDataStore.edit { prefs ->
            prefs[Keys.OVERRIDES_ENABLED] = enabled
        }
    }

    suspend fun setAppScreenTimeOverride(
        dateKey: String,
        packageName: String,
        screenTimeMinutes: Int?,
        customDisplayName: String? = null,
        isCustomEntry: Boolean = false
    ) {
        context.dwDataStore.edit { prefs ->
            val currentMap = parseDayOverrides(prefs[Keys.DAY_OVERRIDES_JSON]).toMutableMap()
            val dayConfig = currentMap[dateKey] ?: DayOverrideConfig(dateKey = dateKey)
            val appMap = dayConfig.appOverrides.toMutableMap()
            val existing = appMap[packageName]

            val updated = AppUsageOverride(
                packageName = packageName,
                customDisplayName = customDisplayName ?: existing?.customDisplayName,
                screenTimeMinutes = screenTimeMinutes,
                notifications = existing?.notifications,
                timesOpened = existing?.timesOpened,
                isHidden = existing?.isHidden ?: false,
                isCustomEntry = isCustomEntry || (existing?.isCustomEntry == true)
            )
            appMap[packageName] = updated
            currentMap[dateKey] = dayConfig.copy(appOverrides = appMap)
            prefs[Keys.DAY_OVERRIDES_JSON] = serializeDayOverrides(currentMap)
            prefs[Keys.OVERRIDES_ENABLED] = true
        }
    }

    suspend fun setAppHidden(dateKey: String, packageName: String, hidden: Boolean) {
        context.dwDataStore.edit { prefs ->
            val currentMap = parseDayOverrides(prefs[Keys.DAY_OVERRIDES_JSON]).toMutableMap()
            val dayConfig = currentMap[dateKey] ?: DayOverrideConfig(dateKey = dateKey)
            val appMap = dayConfig.appOverrides.toMutableMap()
            val existing = appMap[packageName] ?: AppUsageOverride(packageName = packageName)
            appMap[packageName] = existing.copy(isHidden = hidden)
            currentMap[dateKey] = dayConfig.copy(appOverrides = appMap)
            prefs[Keys.DAY_OVERRIDES_JSON] = serializeDayOverrides(currentMap)
        }
    }

    suspend fun clearAppOverride(dateKey: String, packageName: String) {
        context.dwDataStore.edit { prefs ->
            val currentMap = parseDayOverrides(prefs[Keys.DAY_OVERRIDES_JSON]).toMutableMap()
            val dayConfig = currentMap[dateKey] ?: return@edit
            val appMap = dayConfig.appOverrides.toMutableMap()
            appMap.remove(packageName)
            currentMap[dateKey] = dayConfig.copy(appOverrides = appMap)
            prefs[Keys.DAY_OVERRIDES_JSON] = serializeDayOverrides(currentMap)
        }
    }

    suspend fun setDayCountersOverride(
        dateKey: String,
        unlocks: Int?,
        notifications: Int?
    ) {
        context.dwDataStore.edit { prefs ->
            val currentMap = parseDayOverrides(prefs[Keys.DAY_OVERRIDES_JSON]).toMutableMap()
            val dayConfig = currentMap[dateKey] ?: DayOverrideConfig(dateKey = dateKey)
            currentMap[dateKey] = dayConfig.copy(
                unlocksOverride = unlocks,
                notificationsOverride = notifications
            )
            prefs[Keys.DAY_OVERRIDES_JSON] = serializeDayOverrides(currentMap)
            prefs[Keys.OVERRIDES_ENABLED] = true
        }
    }

    suspend fun resetDayOverrides(dateKey: String) {
        context.dwDataStore.edit { prefs ->
            val currentMap = parseDayOverrides(prefs[Keys.DAY_OVERRIDES_JSON]).toMutableMap()
            currentMap.remove(dateKey)
            prefs[Keys.DAY_OVERRIDES_JSON] = serializeDayOverrides(currentMap)
        }
    }

    suspend fun resetAllOverrides() {
        context.dwDataStore.edit { prefs ->
            prefs.remove(Keys.DAY_OVERRIDES_JSON)
        }
    }

    suspend fun setAppTimer(packageName: String, limitMinutes: Int?) {
        context.dwDataStore.edit { prefs ->
            val timers = parseAppTimers(prefs[Keys.APP_TIMERS_JSON]).toMutableMap()
            if (limitMinutes == null || limitMinutes <= 0) {
                timers.remove(packageName)
            } else {
                timers[packageName] = limitMinutes
            }
            prefs[Keys.APP_TIMERS_JSON] = serializeAppTimers(timers)
        }
    }

    suspend fun setBedtimeMode(enabled: Boolean, schedule: String) {
        context.dwDataStore.edit { prefs ->
            prefs[Keys.BEDTIME_ENABLED] = enabled
            prefs[Keys.BEDTIME_SCHEDULE] = schedule
        }
    }

    suspend fun setFocusMode(enabled: Boolean, pausedPackages: Set<String>) {
        context.dwDataStore.edit { prefs ->
            prefs[Keys.FOCUS_ENABLED] = enabled
            prefs[Keys.FOCUS_PACKAGES_JSON] = JSONArray(pausedPackages.toList()).toString()
        }
    }

    private fun serializeDayOverrides(map: Map<String, DayOverrideConfig>): String {
        val root = JSONObject()
        map.forEach { (dateKey, dayConfig) ->
            val dayJson = JSONObject()
            dayConfig.unlocksOverride?.let { dayJson.put("unlocks", it) }
            dayConfig.notificationsOverride?.let { dayJson.put("notifications", it) }
            val appsJson = JSONObject()
            dayConfig.appOverrides.forEach { (pkg, appOverride) ->
                val appJson = JSONObject()
                appOverride.customDisplayName?.let { appJson.put("name", it) }
                appOverride.screenTimeMinutes?.let { appJson.put("minutes", it) }
                appOverride.notifications?.let { appJson.put("notifs", it) }
                appOverride.timesOpened?.let { appJson.put("opens", it) }
                appJson.put("hidden", appOverride.isHidden)
                appJson.put("custom", appOverride.isCustomEntry)
                appsJson.put(pkg, appJson)
            }
            dayJson.put("apps", appsJson)
            root.put(dateKey, dayJson)
        }
        return root.toString()
    }

    private fun parseDayOverrides(raw: String?): Map<String, DayOverrideConfig> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, DayOverrideConfig>()
            val dateKeys = root.keys()
            while (dateKeys.hasNext()) {
                val dateKey = dateKeys.next()
                val dayJson = root.optJSONObject(dateKey) ?: continue
                val unlocks = if (dayJson.has("unlocks") && !dayJson.isNull("unlocks")) {
                    dayJson.getInt("unlocks")
                } else null
                val notifications = if (dayJson.has("notifications") && !dayJson.isNull("notifications")) {
                    dayJson.getInt("notifications")
                } else null
                val appsJson = dayJson.optJSONObject("apps")
                val appOverrides = mutableMapOf<String, AppUsageOverride>()
                if (appsJson != null) {
                    val pkgKeys = appsJson.keys()
                    while (pkgKeys.hasNext()) {
                        val pkg = pkgKeys.next()
                        val appJson = appsJson.optJSONObject(pkg) ?: continue
                        appOverrides[pkg] = AppUsageOverride(
                            packageName = pkg,
                            customDisplayName = appJson.optString("name", "").takeIf { it.isNotEmpty() },
                            screenTimeMinutes = if (appJson.has("minutes") && !appJson.isNull("minutes")) {
                                appJson.getInt("minutes")
                            } else null,
                            notifications = if (appJson.has("notifs") && !appJson.isNull("notifs")) {
                                appJson.getInt("notifs")
                            } else null,
                            timesOpened = if (appJson.has("opens") && !appJson.isNull("opens")) {
                                appJson.getInt("opens")
                            } else null,
                            isHidden = appJson.optBoolean("hidden", false),
                            isCustomEntry = appJson.optBoolean("custom", false)
                        )
                    }
                }
                result[dateKey] = DayOverrideConfig(
                    dateKey = dateKey,
                    unlocksOverride = unlocks,
                    notificationsOverride = notifications,
                    appOverrides = appOverrides
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeAppTimers(timers: Map<String, Int>): String {
        val obj = JSONObject()
        timers.forEach { (pkg, mins) -> obj.put(pkg, mins) }
        return obj.toString()
    }

    private fun parseAppTimers(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val mins = obj.optInt(key, 0)
                if (mins > 0) result[key] = mins
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseStringSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }
}
