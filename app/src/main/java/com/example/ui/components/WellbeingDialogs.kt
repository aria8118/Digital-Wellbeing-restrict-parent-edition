package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppUsageItem
import com.example.data.InstalledAppInfo
import com.example.ui.theme.DwAccentSubtle
import com.example.ui.theme.DwErrorRed
import com.example.ui.theme.DwOnPill
import com.example.ui.theme.DwPillContainer
import com.example.ui.theme.DwSurfaceCard
import com.example.ui.theme.DwSurfaceCardElevated
import com.example.ui.theme.DwTextPrimary
import com.example.ui.theme.DwTextSecondary

@Composable
fun AppTimerDialog(
    app: AppUsageItem,
    onDismiss: () -> Unit,
    onSaveTimer: (Int?) -> Unit
) {
    val initialTotal = app.timerLimitMinutes ?: 30
    var hours by remember(app.packageName) { mutableIntStateOf(initialTotal / 60) }
    var minutes by remember(app.packageName) { mutableIntStateOf((initialTotal % 60 / 5) * 5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DwSurfaceCard,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.app_timer_dialog_title, app.appName),
                style = MaterialTheme.typography.headlineSmall,
                color = DwTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_timer_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DwTextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NumericStepperColumn(
                        label = stringResource(R.string.hours_label),
                        value = hours,
                        onDecrement = { if (hours > 0) hours -= 1 },
                        onIncrement = { if (hours < 23) hours += 1 },
                        tagPrefix = "timer_hours"
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DwTextPrimary
                    )
                    NumericStepperColumn(
                        label = stringResource(R.string.minutes_label),
                        value = minutes,
                        onDecrement = {
                            minutes = if (minutes >= 5) minutes - 5 else 55
                        },
                        onIncrement = {
                            minutes = (minutes + 5) % 60
                        },
                        tagPrefix = "timer_minutes"
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val total = hours * 60 + minutes
                    onSaveTimer(if (total > 0) total else null)
                },
                modifier = Modifier.testTag("timer_save_button")
            ) {
                Text(stringResource(R.string.ok), color = DwPillContainer)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if ((app.timerLimitMinutes ?: 0) > 0) {
                    TextButton(
                        onClick = { onSaveTimer(null) },
                        modifier = Modifier.testTag("timer_delete_button")
                    ) {
                        Text(stringResource(R.string.delete_timer), color = DwErrorRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = DwTextSecondary)
                }
            }
        }
    )
}

@Composable
private fun NumericStepperColumn(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = DwTextSecondary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = DwSurfaceCardElevated,
                    contentColor = DwTextPrimary
                ),
                modifier = Modifier.testTag("${tagPrefix}_minus")
            ) {
                Text("−", style = MaterialTheme.typography.titleLarge)
            }

            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.headlineMedium,
                color = DwTextPrimary
            )

            FilledTonalIconButton(
                onClick = onIncrement,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = DwSurfaceCardElevated,
                    contentColor = DwTextPrimary
                ),
                modifier = Modifier.testTag("${tagPrefix}_plus")
            ) {
                Text("+", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
fun BedtimeModeDialog(
    enabled: Boolean,
    currentSchedule: String,
    onDismiss: () -> Unit,
    onSave: (Boolean, String) -> Unit
) {
    var isEnabled by remember { mutableStateOf(enabled) }
    val schedules = listOf(
        "10:00 PM – 6:30 AM",
        "11:00 PM – 7:00 AM",
        "11:30 PM – 7:30 AM",
        "12:00 AM – 8:00 AM"
    )
    var selectedSchedule by remember { mutableStateOf(currentSchedule) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DwSurfaceCard,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.bedtime_mode_title),
                style = MaterialTheme.typography.headlineSmall,
                color = DwTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Use Bedtime schedule",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DwTextPrimary
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DwOnPill,
                            checkedTrackColor = DwPillContainer
                        ),
                        modifier = Modifier.testTag("bedtime_switch")
                    )
                }

                schedules.forEach { slot ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedSchedule == slot,
                            onCheckedChange = { if (it) selectedSchedule = slot },
                            colors = CheckboxDefaults.colors(
                                checkedColor = DwPillContainer,
                                checkmarkColor = DwOnPill
                            )
                        )
                        Text(
                            text = slot,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DwTextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(isEnabled, selectedSchedule) },
                modifier = Modifier.testTag("bedtime_save_button")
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
fun FocusModeDialog(
    enabled: Boolean,
    pausedPackages: Set<String>,
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (Boolean, Set<String>) -> Unit
) {
    var isEnabled by remember { mutableStateOf(enabled) }
    var selected by remember { mutableStateOf(pausedPackages) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DwSurfaceCard,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.focus_mode_title),
                style = MaterialTheme.typography.headlineSmall,
                color = DwTextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Turn on Focus mode",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DwTextPrimary
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DwOnPill,
                            checkedTrackColor = DwPillContainer
                        ),
                        modifier = Modifier.testTag("focus_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Select distracting apps:",
                    style = MaterialTheme.typography.labelMedium,
                    color = DwTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        val isChecked = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selected = if (checked) {
                                        selected + app.packageName
                                    } else {
                                        selected - app.packageName
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = DwAccentSubtle,
                                    checkmarkColor = DwOnPill
                                )
                            )
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DwTextPrimary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(isEnabled, selected) },
                modifier = Modifier.testTag("focus_save_button")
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
