package com.noor.quran.feature.onboarding.steps

import android.text.format.DateFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R

/**
 * The reminder time. iOS shows a compact `DatePicker`; Android's equivalent
 * is the Material 3 time picker in a dialog, in the device's 12/24-hour style.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimeDialog(hour: Int, minute: Int, onConfirm: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val colors = OnboardingTheme.colors
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val picker = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = is24Hour)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = { Text(stringResource(R.string.onboarding_daily_reminderTime), color = colors.ink) },
        text = {
            TimePicker(
                state = picker,
                colors = TimePickerDefaults.colors(
                    clockDialSelectedContentColor = colors.onPrimary,
                    selectorColor = colors.primary,
                    timeSelectorSelectedContainerColor = colors.selectedFill,
                    timeSelectorSelectedContentColor = colors.ink,
                    periodSelectorSelectedContainerColor = colors.selectedFill,
                    periodSelectorSelectedContentColor = colors.ink,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picker.hour, picker.minute) }) {
                Text(stringResource(R.string.profile_done), color = colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dashboard_cancel), color = colors.secondary) }
        },
    )
}
