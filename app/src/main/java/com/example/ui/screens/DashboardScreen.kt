package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UsageMetric
import com.example.ui.components.UsageDonutChart
import com.example.ui.theme.DwBackButtonBg
import com.example.ui.theme.DwBackground
import com.example.ui.theme.DwOnPill
import com.example.ui.theme.DwOutlineSubtle
import com.example.ui.theme.DwPillContainer
import com.example.ui.theme.DwSurfaceCard
import com.example.ui.theme.DwTextPrimary
import com.example.ui.theme.DwTextSecondary
import com.example.viewmodel.DigitalWellbeingUiState

@Composable
fun DashboardScreen(
    uiState: DigitalWellbeingUiState,
    onBackClick: () -> Unit,
    onViewDetailsClick: (UsageMetric) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRefreshClick: () -> Unit,
    onBedtimeClick: () -> Unit,
    onFocusModeClick: () -> Unit,
    onSecretTriggerActivated: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Discreet 5-tap secret trigger on the "Digital Wellbeing" header title
    var titleTapCount by remember { mutableIntStateOf(0) }
    var lastTitleTapMs by remember { mutableLongStateOf(0L) }

    val today = uiState.todaySummary
    val timersCount = uiState.settings.appTimersMinutes.size
    val timersSubtitle = when (timersCount) {
        0 -> stringResource(R.string.no_timers_set)
        1 -> stringResource(R.string.one_timer_set)
        else -> stringResource(R.string.multiple_timers_set, timersCount)
    }

    Scaffold(
        containerColor = DwBackground,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Top Bar with Circular Back Button and Overflow Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dashboard_back_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(DwBackButtonBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = DwTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dashboard_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = DwTextPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = DwSurfaceCard
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.menu_refresh),
                                        color = DwTextPrimary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onRefreshClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.menu_manage_usage_access),
                                        color = DwTextPrimary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onRequestUsageAccess()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.menu_notification_access),
                                        color = DwTextPrimary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onRequestNotificationAccess()
                                }
                            )
                        }
                    }
                }

                // Large "Digital Wellbeing" Title (5 quick taps unlocks hidden hours editor)
                val titleInteraction = remember { MutableInteractionSource() }
                Text(
                    text = stringResource(R.string.dashboard_title),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                    color = DwTextPrimary,
                    modifier = Modifier
                        .padding(start = 8.dp, top = 8.dp, bottom = 24.dp)
                        .clickable(
                            interactionSource = titleInteraction,
                            indication = null
                        ) {
                            val now = System.currentTimeMillis()
                            if (now - lastTitleTapMs > 2_000L) {
                                titleTapCount = 1
                            } else {
                                titleTapCount += 1
                            }
                            lastTitleTapMs = now
                            if (titleTapCount >= 5) {
                                titleTapCount = 0
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSecretTriggerActivated()
                            }
                        }
                        .testTag("dashboard_title")
                )

                // Real Usage Access Permission Banner (only shown if not granted yet)
                if (!uiState.hasUsagePermission) {
                    Surface(
                        color = DwSurfaceCard,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("usage_permission_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.usage_access_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = DwTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.usage_access_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DwTextSecondary
                            )
                            Button(
                                onClick = onRequestUsageAccess,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DwPillContainer,
                                    contentColor = DwOnPill
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .height(48.dp)
                                    .testTag("grant_usage_access_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.grant_usage_access),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Main Usage Donut Card
                Surface(
                    color = DwSurfaceCard,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_usage_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UsageDonutChart(
                            totalDurationMs = today?.displayedTotalScreenTimeMs ?: 0L,
                            segments = uiState.todayDonutSegments,
                            onChartClick = { onViewDetailsClick(UsageMetric.SCREEN_TIME) },
                            onSecretLongPress = onSecretTriggerActivated
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { onViewDetailsClick(UsageMetric.SCREEN_TIME) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, DwOutlineSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("view_app_activity_details_button")
                        ) {
                            Text(
                                text = stringResource(R.string.view_app_activity_details),
                                style = MaterialTheme.typography.labelLarge,
                                color = DwTextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Two Stat Cards: Unlocks & Notifications
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCounterCard(
                        value = (today?.displayedUnlocks ?: 0).toString(),
                        label = stringResource(R.string.unlocks_label),
                        onClick = { onViewDetailsClick(UsageMetric.TIMES_OPENED) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unlocks_card")
                    )

                    StatCounterCard(
                        value = (today?.displayedNotifications ?: 0).toString(),
                        label = stringResource(R.string.notifications_label),
                        onClick = { onViewDetailsClick(UsageMetric.NOTIFICATIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notifications_card")
                    )
                }

                // Profile Disclaimer Text (identical copy from Digital Wellbeing)
                Text(
                    text = stringResource(R.string.profile_disclaimer),
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                    color = DwTextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 18.dp)
                )

                // Section: Ways to disconnect
                Text(
                    text = stringResource(R.string.ways_to_disconnect),
                    style = MaterialTheme.typography.titleSmall,
                    color = DwTextPrimary,
                    modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 12.dp)
                )

                DisconnectSettingCard(
                    title = stringResource(R.string.app_timers_title),
                    subtitle = timersSubtitle,
                    icon = Icons.Outlined.HourglassEmpty,
                    onClick = { onViewDetailsClick(UsageMetric.SCREEN_TIME) },
                    modifier = Modifier.testTag("app_timers_card")
                )

                Spacer(modifier = Modifier.height(10.dp))

                DisconnectSettingCard(
                    title = stringResource(R.string.bedtime_mode_title),
                    subtitle = if (uiState.settings.bedtimeEnabled) {
                        uiState.settings.bedtimeSchedule
                    } else {
                        stringResource(R.string.tap_to_set_up)
                    },
                    icon = Icons.Outlined.Bedtime,
                    onClick = onBedtimeClick,
                    modifier = Modifier.testTag("bedtime_mode_card")
                )

                Spacer(modifier = Modifier.height(10.dp))

                DisconnectSettingCard(
                    title = stringResource(R.string.focus_mode_title),
                    subtitle = if (uiState.settings.focusModeEnabled) {
                        "${uiState.settings.focusPausedPackages.size} apps paused"
                    } else {
                        stringResource(R.string.tap_to_set_up)
                    },
                    icon = Icons.Outlined.DoNotDisturbOn,
                    onClick = onFocusModeClick,
                    modifier = Modifier.testTag("focus_mode_card")
                )

                // Section: Reduce interruptions
                Text(
                    text = stringResource(R.string.reduce_interruptions),
                    style = MaterialTheme.typography.titleSmall,
                    color = DwTextPrimary,
                    modifier = Modifier.padding(start = 8.dp, top = 22.dp, bottom = 12.dp)
                )

                DisconnectSettingCard(
                    title = stringResource(R.string.manage_notifications_title),
                    subtitle = if (uiState.hasNotificationPermission) {
                        stringResource(R.string.notifications_active_subtitle)
                    } else {
                        stringResource(R.string.manage_notifications_subtitle)
                    },
                    icon = Icons.Outlined.NotificationsActive,
                    onClick = onRequestNotificationAccess,
                    modifier = Modifier.testTag("manage_notifications_card")
                )

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun StatCounterCard(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DwSurfaceCard,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                color = DwTextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = DwTextSecondary
            )
        }
    }
}

@Composable
private fun DisconnectSettingCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DwSurfaceCard,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = DwTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DwTextSecondary
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DwTextSecondary,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(22.dp)
            )
        }
    }
}
