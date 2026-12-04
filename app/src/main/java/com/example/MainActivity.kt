package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppUsageItem
import com.example.data.UsageMetric
import com.example.ui.components.AppTimerDialog
import com.example.ui.components.BedtimeModeDialog
import com.example.ui.components.FocusModeDialog
import com.example.ui.screens.AppActivityDetailsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HiddenSettingsSheet
import com.example.ui.theme.DigitalWellbeingTheme
import com.example.viewmodel.DigitalWellbeingViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_APP_ACTIVITY_DETAILS = "app_activity_details/{metric}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            DigitalWellbeingTheme {
                DigitalWellbeingApp(
                    onFinishApp = { finish() }
                )
            }
        }
    }
}

@Composable
private fun DigitalWellbeingApp(
    onFinishApp: () -> Unit,
    viewModel: DigitalWellbeingViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var activeTimerApp by remember { mutableStateOf<AppUsageItem?>(null) }
    var showBedtimeDialog by remember { mutableStateOf(false) }
    var showFocusDialog by remember { mutableStateOf(false) }

    // Automatically refresh real UsageStatsManager data whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsageData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_DASHBOARD
    ) {
        composable(route = ROUTE_DASHBOARD) {
            DashboardScreen(
                uiState = uiState,
                onBackClick = onFinishApp,
                onViewDetailsClick = { metric ->
                    viewModel.selectMetric(metric)
                    navController.navigate("app_activity_details/${metric.routeArg}")
                },
                onRequestUsageAccess = { openUsageAccessSettings(context) },
                onRequestNotificationAccess = { openNotificationListenerSettings(context) },
                onRefreshClick = { viewModel.refreshUsageData() },
                onBedtimeClick = { showBedtimeDialog = true },
                onFocusModeClick = { showFocusDialog = true },
                onSecretTriggerActivated = { viewModel.openHiddenSettings() }
            )
        }

        composable(
            route = ROUTE_APP_ACTIVITY_DETAILS,
            arguments = listOf(
                navArgument("metric") {
                    type = NavType.StringType
                    defaultValue = UsageMetric.SCREEN_TIME.routeArg
                }
            )
        ) {
            AppActivityDetailsScreen(
                uiState = uiState,
                canNavigateNextDay = viewModel.canNavigateNextDay(),
                getAppIcon = viewModel::getAppIcon,
                onBackClick = { navController.popBackStack() },
                onSelectMetric = { viewModel.selectMetric(it) },
                onSelectDay = { viewModel.selectDayIndex(it) },
                onPreviousDay = { viewModel.navigatePreviousDay() },
                onNextDay = { viewModel.navigateNextDay() },
                onAppTimerClick = { app -> activeTimerApp = app },
                onRequestUsageAccess = { openUsageAccessSettings(context) },
                onRequestNotificationAccess = { openNotificationListenerSettings(context) },
                onRefreshClick = { viewModel.refreshUsageData() },
                onSecretTriggerActivated = { viewModel.openHiddenSettings() }
            )
        }
    }

    // App Timer Dialog
    activeTimerApp?.let { app ->
        AppTimerDialog(
            app = app,
            onDismiss = { activeTimerApp = null },
            onSaveTimer = { minutes ->
                viewModel.setAppTimer(app.packageName, minutes)
                activeTimerApp = null
            }
        )
    }

    // Bedtime Mode Dialog
    if (showBedtimeDialog) {
        BedtimeModeDialog(
            enabled = uiState.settings.bedtimeEnabled,
            currentSchedule = uiState.settings.bedtimeSchedule,
            onDismiss = { showBedtimeDialog = false },
            onSave = { enabled, schedule ->
                viewModel.setBedtimeMode(enabled, schedule)
                showBedtimeDialog = false
            }
        )
    }

    // Focus Mode Dialog
    if (showFocusDialog) {
        FocusModeDialog(
            enabled = uiState.settings.focusModeEnabled,
            pausedPackages = uiState.settings.focusPausedPackages,
            installedApps = uiState.installedApps,
            onDismiss = { showFocusDialog = false },
            onSave = { enabled, paused ->
                viewModel.setFocusMode(enabled, paused)
                showFocusDialog = false
            }
        )
    }

    // Hidden Hours Override Settings Sheet (discreetly unlocked via 5-tap title or long-press total)
    if (uiState.isHiddenSheetVisible) {
        HiddenSettingsSheet(
            uiState = uiState,
            getAppIcon = viewModel::getAppIcon,
            onDismiss = { viewModel.closeHiddenSettings() },
            onToggleOverridesEnabled = { viewModel.setOverridesEnabled(it) },
            onSetAppMinutes = { dateKey, pkg, mins, name, isCustom ->
                viewModel.setAppScreenTimeOverride(dateKey, pkg, mins, name, isCustom)
            },
            onSetAppHidden = { dateKey, pkg, hidden ->
                viewModel.setAppHidden(dateKey, pkg, hidden)
            },
            onClearAppOverride = { dateKey, pkg ->
                viewModel.clearAppOverride(dateKey, pkg)
            },
            onSetDayCounters = { dateKey, unlocks, notifs ->
                viewModel.setDayCountersOverride(dateKey, unlocks, notifs)
            },
            onResetDay = { dateKey -> viewModel.resetDayOverrides(dateKey) },
            onResetAll = { viewModel.resetAllOverrides() }
        )
    }
}

private fun openUsageAccessSettings(context: Context) {
    val specificIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(specificIntent)
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

private fun openNotificationListenerSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
