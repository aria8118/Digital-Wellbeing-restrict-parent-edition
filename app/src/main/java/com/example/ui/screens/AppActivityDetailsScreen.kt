package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppUsageItem
import com.example.data.UsageMetric
import com.example.data.formatDigitalWellbeingAppRow
import com.example.data.formatDigitalWellbeingTotal
import com.example.data.formatTimerLimit
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.DwAccentSubtle
import com.example.ui.theme.DwBackButtonBg
import com.example.ui.theme.DwDetailsBackground
import com.example.ui.theme.DwDivider
import com.example.ui.theme.DwOnPill
import com.example.ui.theme.DwPillContainer
import com.example.ui.theme.DwSurfaceCard
import com.example.ui.theme.DwTextPrimary
import com.example.ui.theme.DwTextSecondary
import com.example.ui.theme.DwTopBarSurface
import com.example.viewmodel.DigitalWellbeingUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppActivityDetailsScreen(
    uiState: DigitalWellbeingUiState,
    canNavigateNextDay: Boolean,
    getAppIcon: (String) -> ImageBitmap?,
    onBackClick: () -> Unit,
    onSelectMetric: (UsageMetric) -> Unit,
    onSelectDay: (Int) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onAppTimerClick: (AppUsageItem) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRefreshClick: () -> Unit,
    onSecretTriggerActivated: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showMetricMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Discreet 5-tap secret trigger on top bar title
    var titleTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val selectedDay = uiState.selectedDay
    val sortedApps = remember(selectedDay, uiState.selectedMetric) {
        val apps = selectedDay?.visibleApps ?: emptyList()
        when (uiState.selectedMetric) {
            UsageMetric.SCREEN_TIME -> apps.sortedByDescending { it.displayedScreenTimeMs }
            UsageMetric.NOTIFICATIONS -> apps.filter { it.displayedNotifications > 0 }
                .sortedByDescending { it.displayedNotifications }
                .ifEmpty { apps }
            UsageMetric.TIMES_OPENED -> apps.sortedByDescending { it.displayedTimesOpened }
        }
    }

    val totalDisplayText = when (uiState.selectedMetric) {
        UsageMetric.SCREEN_TIME -> formatDigitalWellbeingTotal(
            selectedDay?.displayedTotalScreenTimeMs ?: 0L
        )
        UsageMetric.NOTIFICATIONS -> (selectedDay?.displayedNotifications ?: 0).toString()
        UsageMetric.TIMES_OPENED -> (selectedDay?.displayedTotalTimesOpened ?: 0).toString()
    }

    val subtitleDayLabel = when {
        selectedDay == null -> stringResource(R.string.today_label)
        selectedDay.isToday -> stringResource(R.string.today_label)
        selectedDay.isYesterday -> stringResource(R.string.yesterday_label)
        else -> selectedDay.fullDateLabel
    }

    val metricLabel = when (uiState.selectedMetric) {
        UsageMetric.SCREEN_TIME -> stringResource(R.string.metric_screen_time)
        UsageMetric.NOTIFICATIONS -> stringResource(R.string.metric_notifications)
        UsageMetric.TIMES_OPENED -> stringResource(R.string.metric_times_opened)
    }

    Scaffold(
        containerColor = DwDetailsBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = DwTopBarSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("details_back_button")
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

                    Spacer(modifier = Modifier.width(8.dp))

                    val titleInteraction = remember { MutableInteractionSource() }
                    Text(
                        text = stringResource(R.string.app_activity_details_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = DwTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = titleInteraction,
                                indication = null
                            ) {
                                val now = System.currentTimeMillis()
                                titleTapCount = if (now - lastTapMs > 2_000L) 1 else titleTapCount + 1
                                lastTapMs = now
                                if (titleTapCount >= 5) {
                                    titleTapCount = 0
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSecretTriggerActivated()
                                }
                            }
                            .testTag("details_screen_title")
                    )

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("details_more_button")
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
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
                item(key = "header_and_chart") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(18.dp))

                        // Light Metric Selector Pill ("Screen time ▾")
                        Box {
                            Surface(
                                color = DwPillContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showMetricMenu = true }
                                    .testTag("metric_selector_pill")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .padding(start = 20.dp, end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = metricLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DwOnPill
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = DwOnPill,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showMetricMenu,
                                onDismissRequest = { showMetricMenu = false },
                                containerColor = DwSurfaceCard
                            ) {
                                UsageMetric.entries.forEach { metric ->
                                    val label = when (metric) {
                                        UsageMetric.SCREEN_TIME -> stringResource(R.string.metric_screen_time)
                                        UsageMetric.NOTIFICATIONS -> stringResource(R.string.metric_notifications)
                                        UsageMetric.TIMES_OPENED -> stringResource(R.string.metric_times_opened)
                                    }
                                    DropdownMenuItem(
                                        text = { Text(label, color = DwTextPrimary) },
                                        onClick = {
                                            showMetricMenu = false
                                            onSelectMetric(metric)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Selected Day Big Total (long-press discreetly unlocks hidden settings)
                        val totalInteraction = remember { MutableInteractionSource() }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .combinedClickable(
                                    interactionSource = totalInteraction,
                                    indication = null,
                                    onClick = {},
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSecretTriggerActivated()
                                    }
                                )
                                .testTag("details_total_duration")
                        ) {
                            Text(
                                text = totalDisplayText,
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                                color = DwTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitleDayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DwTextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // 7-day Weekly Bar Chart
                        WeeklyBarChart(
                            days = uiState.weekDays,
                            selectedDayIndex = uiState.selectedDayIndex,
                            metric = uiState.selectedMetric,
                            onSelectDay = onSelectDay
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Date Navigation Row (<   Fri, Dec 4   >)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 36.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = onPreviousDay,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("previous_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_previous_day),
                                    tint = DwTextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Text(
                                text = selectedDay?.fullDateLabel ?: "",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                color = DwTextPrimary,
                                modifier = Modifier.testTag("selected_date_label")
                            )

                            if (canNavigateNextDay) {
                                IconButton(
                                    onClick = onNextDay,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("next_day_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_next_day),
                                        tint = DwTextPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(48.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                if (sortedApps.isEmpty()) {
                    item(key = "empty_day") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_activity_recorded),
                                style = MaterialTheme.typography.bodyLarge,
                                color = DwTextSecondary
                            )
                        }
                    }
                } else {
                    items(
                        items = sortedApps,
                        key = { it.packageName }
                    ) { app ->
                        AppUsageRow(
                            app = app,
                            metric = uiState.selectedMetric,
                            iconBitmap = remember(app.packageName) { getAppIcon(app.packageName) },
                            onTimerClick = { onAppTimerClick(app) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    app: AppUsageItem,
    metric: UsageMetric,
    iconBitmap: ImageBitmap?,
    onTimerClick: () -> Unit
) {
    val usageSubtitle = when (metric) {
        UsageMetric.SCREEN_TIME -> {
            val base = formatDigitalWellbeingAppRow(app.displayedScreenTimeMs)
            val timer = app.timerLimitMinutes
            if (timer != null && timer > 0) {
                "$base · Timer: ${formatTimerLimit(timer)}"
            } else {
                base
            }
        }
        UsageMetric.NOTIFICATIONS -> {
            val n = app.displayedNotifications
            if (n == 1) "1 notification" else "$n notifications"
        }
        UsageMetric.TIMES_OPENED -> {
            val o = app.displayedTimesOpened
            if (o == 1) "Opened 1 time" else "Opened $o times"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTimerClick)
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
            .testTag("app_usage_row_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App Icon Slot (matches Screenshot 2: real app icon for apps, clean blank slot for web domains)
        Box(
            modifier = Modifier.size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(18.dp))

        // App Title & Duration
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = DwTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = usageSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = DwTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Subtle Vertical Divider
        Box(
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .width(1.dp)
                .height(30.dp)
                .background(DwDivider)
        )

        // Hourglass App Timer Button (48dp touch target)
        IconButton(
            onClick = onTimerClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("app_timer_button_${app.packageName}")
        ) {
            val hasTimer = (app.timerLimitMinutes ?: 0) > 0
            Icon(
                imageVector = if (hasTimer) Icons.Filled.HourglassBottom else Icons.Outlined.HourglassEmpty,
                contentDescription = stringResource(R.string.cd_set_app_timer),
                tint = if (hasTimer) DwAccentSubtle else DwTextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
