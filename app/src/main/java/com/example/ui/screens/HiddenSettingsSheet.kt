package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppUsageItem
import com.example.data.DayUsageSummary
import com.example.data.InstalledAppInfo
import com.example.data.formatDigitalWellbeingAppRow
import com.example.data.formatDigitalWellbeingTotal
import com.example.ui.theme.DwAccentSubtle
import com.example.ui.theme.DwBackground
import com.example.ui.theme.DwErrorRed
import com.example.ui.theme.DwOnPill
import com.example.ui.theme.DwOutlineSubtle
import com.example.ui.theme.DwPillContainer
import com.example.ui.theme.DwSurfaceCard
import com.example.ui.theme.DwSurfaceCardElevated
import com.example.ui.theme.DwTextMuted
import com.example.ui.theme.DwTextPrimary
import com.example.ui.theme.DwTextSecondary
import com.example.viewmodel.DigitalWellbeingUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenSettingsSheet(
    uiState: DigitalWellbeingUiState,
    getAppIcon: (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onToggleOverridesEnabled: (Boolean) -> Unit,
    onSetAppMinutes: (dateKey: String, packageName: String, minutes: Int?, customName: String?, isCustom: Boolean) -> Unit,
    onSetAppHidden: (dateKey: String, packageName: String, hidden: Boolean) -> Unit,
    onClearAppOverride: (dateKey: String, packageName: String) -> Unit,
    onSetDayCounters: (dateKey: String, unlocks: Int?, notifications: Int?) -> Unit,
    onResetDay: (dateKey: String) -> Unit,
    onResetAll: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editableDays = remember(uiState.weekDays) { uiState.weekDays.filter { !it.isFuture } }
    var editingDateKey by remember(uiState.selectedDay?.dateKey) {
        mutableStateOf(
            uiState.selectedDay?.dateKey
                ?: uiState.todaySummary?.dateKey
                ?: editableDays.lastOrNull()?.dateKey
                ?: ""
        )
    }

    val editingDay: DayUsageSummary? = editableDays.firstOrNull { it.dateKey == editingDateKey }
        ?: uiState.todaySummary
        ?: editableDays.lastOrNull()

    var exactEditApp by remember { mutableStateOf<AppUsageItem?>(null) }
    var showAddAppDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DwBackground,
        contentColor = DwTextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("hidden_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.hidden_settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = DwTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.hidden_settings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = DwTextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hidden_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = DwTextPrimary
                    )
                }
            }

            // Master Toggle & Reset All
            Surface(
                color = DwSurfaceCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Switch(
                            checked = uiState.settings.overridesEnabled,
                            onCheckedChange = onToggleOverridesEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DwOnPill,
                                checkedTrackColor = DwAccentSubtle
                            ),
                            modifier = Modifier.testTag("hidden_master_toggle")
                        )
                        Text(
                            text = stringResource(R.string.hidden_enable_overrides),
                            style = MaterialTheme.typography.titleSmall,
                            color = DwTextPrimary
                        )
                    }

                    TextButton(
                        onClick = onResetAll,
                        modifier = Modifier.testTag("hidden_reset_all_button")
                    ) {
                        Text(
                            text = stringResource(R.string.hidden_reset_all),
                            color = DwErrorRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Day Selector Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(editableDays, key = { _, d -> d.dateKey }) { _, day ->
                    val isSelected = day.dateKey == editingDay?.dateKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { editingDateKey = day.dateKey },
                        label = {
                            Text(
                                text = if (day.isToday) "${day.dayOfWeekLabel} (Today)" else day.dayOfWeekLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DwPillContainer,
                            selectedLabelColor = DwOnPill,
                            containerColor = DwSurfaceCard,
                            labelColor = DwTextSecondary
                        ),
                        border = null,
                        modifier = Modifier.testTag("hidden_day_chip_${day.dateKey}")
                    )
                }
            }

            if (editingDay != null) {
                Spacer(modifier = Modifier.height(10.dp))

                // Selected Day Summary + Add App Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${editingDay.fullDateLabel} · ${formatDigitalWellbeingTotal(editingDay.displayedTotalScreenTimeMs)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = DwAccentSubtle
                        )
                        Text(
                            text = "Actual total: ${formatDigitalWellbeingTotal(editingDay.actualTotalScreenTimeMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DwTextMuted
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { onResetDay(editingDay.dateKey) },
                            modifier = Modifier.testTag("hidden_reset_day_button")
                        ) {
                            Text("Reset day", color = DwTextSecondary)
                        }

                        Button(
                            onClick = { showAddAppDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DwPillContainer,
                                contentColor = DwOnPill
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("hidden_add_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable body: Counters + Per-App Hour Controls
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item(key = "counters_${editingDay.dateKey}") {
                        DayCountersEditorCard(
                            day = editingDay,
                            dayOverride = uiState.settings.dayOverrides[editingDay.dateKey],
                            onUpdateCounters = { unlocks, notifs ->
                                onSetDayCounters(editingDay.dateKey, unlocks, notifs)
                            }
                        )
                    }

                    if (editingDay.allApps.isEmpty()) {
                        item(key = "no_apps_for_day") {
                            Surface(
                                color = DwSurfaceCard,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No apps recorded on this day yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DwTextSecondary
                                    )
                                    OutlinedButton(
                                        onClick = { showAddAppDialog = true },
                                        border = BorderStroke(1.dp, DwOutlineSubtle),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hidden_add_app),
                                            color = DwTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = editingDay.allApps,
                            key = { "${editingDay.dateKey}_${it.packageName}" }
                        ) { app ->
                            HiddenAppOverrideCard(
                                app = app,
                                iconBitmap = remember(app.packageName) { getAppIcon(app.packageName) },
                                onQuickAdjustMinutes = { deltaMinutes ->
                                    val currentMinutes = (app.displayedScreenTimeMs / 60_000L).toInt()
                                    val nextMinutes = (currentMinutes + deltaMinutes).coerceIn(0, 23 * 60 + 59)
                                    onSetAppMinutes(
                                        editingDay.dateKey,
                                        app.packageName,
                                        nextMinutes,
                                        app.appName,
                                        app.isCustomEntry
                                    )
                                },
                                onEditExactClick = { exactEditApp = app },
                                onToggleHidden = {
                                    onSetAppHidden(editingDay.dateKey, app.packageName, !app.isHidden)
                                },
                                onResetApp = {
                                    onClearAppOverride(editingDay.dateKey, app.packageName)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Exact Hours & Minutes Dialog for a single app
    exactEditApp?.let { app ->
        val dayKey = editingDay?.dateKey ?: return@let
        ExactTimeOverrideDialog(
            app = app,
            onDismiss = { exactEditApp = null },
            onSaveMinutes = { totalMinutes ->
                onSetAppMinutes(
                    dayKey,
                    app.packageName,
                    totalMinutes,
                    app.appName,
                    app.isCustomEntry
                )
                exactEditApp = null
            }
        )
    }

    // Add App / Website Dialog
    if (showAddAppDialog && editingDay != null) {
        AddAppOverrideDialog(
            installedApps = uiState.installedApps,
            existingPackages = editingDay.allApps.map { it.packageName }.toSet(),
            onDismiss = { showAddAppDialog = false },
            onAddEntry = { pkg, name, totalMinutes, isCustom ->
                onSetAppMinutes(
                    editingDay.dateKey,
                    pkg,
                    totalMinutes,
                    name,
                    isCustom
                )
                showAddAppDialog = false
            }
        )
    }
}

@Composable
private fun DayCountersEditorCard(
    day: DayUsageSummary,
    dayOverride: com.example.data.DayOverrideConfig?,
    onUpdateCounters: (unlocks: Int?, notifications: Int?) -> Unit
) {
    var unlocksText by remember(day.dateKey, dayOverride?.unlocksOverride, day.actualUnlocks) {
        mutableStateOf((dayOverride?.unlocksOverride ?: day.actualUnlocks).toString())
    }
    var notifsText by remember(day.dateKey, dayOverride?.notificationsOverride, day.actualNotifications) {
        mutableStateOf((dayOverride?.notificationsOverride ?: day.actualNotifications).toString())
    }

    Surface(
        color = DwSurfaceCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.hidden_day_counters),
                style = MaterialTheme.typography.titleSmall,
                color = DwTextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = unlocksText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() }.take(5)
                        unlocksText = cleaned
                        onUpdateCounters(
                            cleaned.toIntOrNull(),
                            notifsText.toIntOrNull()
                        )
                    },
                    label = { Text("Unlocks (real: ${day.actualUnlocks})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DwAccentSubtle,
                        unfocusedBorderColor = DwOutlineSubtle,
                        focusedTextColor = DwTextPrimary,
                        unfocusedTextColor = DwTextPrimary,
                        focusedLabelColor = DwAccentSubtle,
                        unfocusedLabelColor = DwTextSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hidden_unlocks_input")
                )

                OutlinedTextField(
                    value = notifsText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() }.take(5)
                        notifsText = cleaned
                        onUpdateCounters(
                            unlocksText.toIntOrNull(),
                            cleaned.toIntOrNull()
                        )
                    },
                    label = { Text("Notifs (real: ${day.actualNotifications})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DwAccentSubtle,
                        unfocusedBorderColor = DwOutlineSubtle,
                        focusedTextColor = DwTextPrimary,
                        unfocusedTextColor = DwTextPrimary,
                        focusedLabelColor = DwAccentSubtle,
                        unfocusedLabelColor = DwTextSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hidden_notifications_input")
                )
            }
        }
    }
}

@Composable
private fun HiddenAppOverrideCard(
    app: AppUsageItem,
    iconBitmap: ImageBitmap?,
    onQuickAdjustMinutes: (Int) -> Unit,
    onEditExactClick: () -> Unit,
    onToggleHidden: () -> Unit,
    onResetApp: () -> Unit
) {
    Surface(
        color = DwSurfaceCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hidden_app_card_${app.packageName}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DwSurfaceCardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = app.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Text(
                            text = app.appName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = DwTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (app.isHidden) DwTextMuted else DwTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val shownStr = formatDigitalWellbeingAppRow(app.displayedScreenTimeMs)
                    val actualStr = formatDigitalWellbeingAppRow(app.actualScreenTimeMs)
                    Text(
                        text = if (app.isHidden) {
                            "Hidden · Real: $actualStr"
                        } else if (app.isOverridden) {
                            "Showing: $shownStr (Real: $actualStr)"
                        } else {
                            "Actual: $actualStr"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (app.isOverridden) DwAccentSubtle else DwTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEditExactClick,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("hidden_exact_edit_${app.packageName}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit exact hours",
                        tint = DwTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleHidden,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("hidden_visibility_${app.packageName}")
                ) {
                    Icon(
                        imageVector = if (app.isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (app.isHidden) {
                            stringResource(R.string.hidden_show_app)
                        } else {
                            stringResource(R.string.hidden_hide_app)
                        },
                        tint = if (app.isHidden) DwErrorRed else DwTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (app.isOverridden) {
                    IconButton(
                        onClick = onResetApp,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("hidden_reset_${app.packageName}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.hidden_reset_app),
                            tint = DwTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick Hour / Minute Adjustment Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickDeltaChip("-1h", Modifier.weight(1f)) { onQuickAdjustMinutes(-60) }
                QuickDeltaChip("-15m", Modifier.weight(1f)) { onQuickAdjustMinutes(-15) }
                QuickDeltaChip("+15m", Modifier.weight(1f)) { onQuickAdjustMinutes(15) }
                QuickDeltaChip("+1h", Modifier.weight(1f)) { onQuickAdjustMinutes(60) }
            }
        }
    }
}

@Composable
private fun QuickDeltaChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = DwSurfaceCardElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = DwTextPrimary
            )
        }
    }
}

@Composable
private fun ExactTimeOverrideDialog(
    app: AppUsageItem,
    onDismiss: () -> Unit,
    onSaveMinutes: (Int) -> Unit
) {
    val initialTotalMin = (app.displayedScreenTimeMs / 60_000L).toInt()
    var hoursText by remember(app.packageName) { mutableStateOf((initialTotalMin / 60).toString()) }
    var minutesText by remember(app.packageName) { mutableStateOf((initialTotalMin % 60).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DwSurfaceCard,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.headlineSmall,
                color = DwTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Set displayed screen time (Actual: ${formatDigitalWellbeingAppRow(app.actualScreenTimeMs)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = DwTextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            val v = clean.toIntOrNull()
                            if (clean.isEmpty() || (v != null && v <= 23)) {
                                hoursText = clean
                            }
                        },
                        label = { Text(stringResource(R.string.hours_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DwAccentSubtle,
                            unfocusedBorderColor = DwOutlineSubtle,
                            focusedTextColor = DwTextPrimary,
                            unfocusedTextColor = DwTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exact_hours_input")
                    )

                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            val v = clean.toIntOrNull()
                            if (clean.isEmpty() || (v != null && v <= 59)) {
                                minutesText = clean
                            }
                        },
                        label = { Text(stringResource(R.string.minutes_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DwAccentSubtle,
                            unfocusedBorderColor = DwOutlineSubtle,
                            focusedTextColor = DwTextPrimary,
                            unfocusedTextColor = DwTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exact_minutes_input")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val h = (hoursText.toIntOrNull() ?: 0).coerceIn(0, 23)
                    val m = (minutesText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSaveMinutes(h * 60 + m)
                },
                modifier = Modifier.testTag("exact_time_save_button")
            ) {
                Text(stringResource(R.string.save), color = DwPillContainer)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = DwTextSecondary)
            }
        }
    )
}

@Composable
private fun AddAppOverrideDialog(
    installedApps: List<InstalledAppInfo>,
    existingPackages: Set<String>,
    onDismiss: () -> Unit,
    onAddEntry: (packageName: String, displayName: String, totalMinutes: Int, isCustom: Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Installed apps, 1 = Custom site/app
    var customName by remember { mutableStateOf("") }
    var hoursText by remember { mutableStateOf("1") }
    var minutesText by remember { mutableStateOf("0") }
    var selectedInstalled by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val availableInstalled = remember(installedApps, existingPackages, searchQuery) {
        installedApps.filter { app ->
            app.packageName !in existingPackages &&
                (searchQuery.isBlank() || app.appName.contains(searchQuery, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DwSurfaceCard,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.hidden_custom_entry_title),
                style = MaterialTheme.typography.headlineSmall,
                color = DwTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text(stringResource(R.string.hidden_installed_apps)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DwPillContainer,
                            selectedLabelColor = DwOnPill,
                            containerColor = DwSurfaceCardElevated,
                            labelColor = DwTextSecondary
                        ),
                        border = null
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Custom") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DwPillContainer,
                            selectedLabelColor = DwOnPill,
                            containerColor = DwSurfaceCardElevated,
                            labelColor = DwTextSecondary
                        ),
                        border = null
                    )
                }

                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Filter apps") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DwAccentSubtle,
                            unfocusedBorderColor = DwOutlineSubtle,
                            focusedTextColor = DwTextPrimary,
                            unfocusedTextColor = DwTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                    ) {
                        items(availableInstalled, key = { it.packageName }) { app ->
                            val isChosen = selectedInstalled?.packageName == app.packageName
                            Surface(
                                color = if (isChosen) DwSurfaceCardElevated else DwSurfaceCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedInstalled = app }
                            ) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isChosen) DwAccentSubtle else DwTextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(stringResource(R.string.hidden_custom_name_hint)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DwAccentSubtle,
                            unfocusedBorderColor = DwOutlineSubtle,
                            focusedTextColor = DwTextPrimary,
                            unfocusedTextColor = DwTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_custom_name_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            if (clean.isEmpty() || (clean.toIntOrNull() ?: 0) <= 23) hoursText = clean
                        },
                        label = { Text(stringResource(R.string.hours_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DwAccentSubtle,
                            unfocusedBorderColor = DwOutlineSubtle,
                            focusedTextColor = DwTextPrimary,
                            unfocusedTextColor = DwTextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            if (clean.isEmpty() || (clean.toIntOrNull() ?: 0) <= 59) minutesText = clean
                        },
                        label = { Text(stringResource(R.string.minutes_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DwAccentSubtle,
                            unfocusedBorderColor = DwOutlineSubtle,
                            focusedTextColor = DwTextPrimary,
                            unfocusedTextColor = DwTextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val totalMin = (hoursText.toIntOrNull() ?: 0).coerceIn(0, 23) * 60 +
                        (minutesText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    if (selectedTab == 0) {
                        val chosen = selectedInstalled ?: return@TextButton
                        onAddEntry(chosen.packageName, chosen.appName, totalMin, false)
                    } else {
                        val trimmed = customName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddEntry("custom:$trimmed", trimmed, totalMin, true)
                        }
                    }
                },
                modifier = Modifier.testTag("add_app_confirm_button")
            ) {
                Text(stringResource(R.string.save), color = DwPillContainer)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = DwTextSecondary)
            }
        }
    )
}
