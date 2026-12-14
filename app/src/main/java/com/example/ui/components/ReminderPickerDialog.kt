package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReminderPickerDialog(
  existingReminderMillis: Long?,
  accentColor: Color,
  destructiveColor: Color,
  onDismiss: () -> Unit,
  onSetReminder: (Long?) -> Unit,
) {
  val colors = LocalBentoColors.current
  val context = LocalContext.current
  var validationError by remember { mutableStateOf<String?>(null) }

  fun openCustomPicker() {
    validationError = null
    val initial = Calendar.getInstance().apply {
      if (existingReminderMillis != null && existingReminderMillis > System.currentTimeMillis()) {
        timeInMillis = existingReminderMillis
      } else {
        add(Calendar.HOUR_OF_DAY, 1)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
      }
    }
    DatePickerDialog(
      context,
      { _, year, month, day ->
        TimePickerDialog(
          context,
          { _, hourOfDay, minute ->
            val picked = Calendar.getInstance().apply {
              set(Calendar.YEAR, year)
              set(Calendar.MONTH, month)
              set(Calendar.DAY_OF_MONTH, day)
              set(Calendar.HOUR_OF_DAY, hourOfDay)
              set(Calendar.MINUTE, minute)
              set(Calendar.SECOND, 0)
              set(Calendar.MILLISECOND, 0)
            }
            if (picked.timeInMillis <= System.currentTimeMillis()) {
              validationError = "Choose a future time for this reminder."
            } else {
              validationError = null
              onSetReminder(picked.timeInMillis)
            }
          },
          initial.get(Calendar.HOUR_OF_DAY),
          initial.get(Calendar.MINUTE),
          false
        ).show()
      },
      initial.get(Calendar.YEAR),
      initial.get(Calendar.MONTH),
      initial.get(Calendar.DAY_OF_MONTH)
    ).apply {
      datePicker.minDate = System.currentTimeMillis() - 1000L
    }.show()
  }

  val nowCal = Calendar.getInstance()
  val now = nowCal.timeInMillis
  val oneHourMillis = now + 3_600_000L
  val tonightCal = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 20)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
  }
  val tonightMillis = tonightCal.timeInMillis
  val isTonightTomorrow = tonightCal.get(Calendar.YEAR) != nowCal.get(Calendar.YEAR) ||
    tonightCal.get(Calendar.DAY_OF_YEAR) != nowCal.get(Calendar.DAY_OF_YEAR)
  val tomorrowMorningMillis = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, 1)
    set(Calendar.HOUR_OF_DAY, 9)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
        Text("Offline Reminder")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (validationError != null) {
          Text(
            text = validationError!!,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = destructiveColor
          )
        } else if (existingReminderMillis != null) {
          Text(
            text = "Scheduled: ${formatReminderLabel(existingReminderMillis)}",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
            color = accentColor
          )
        } else {
          Text(
            text = "Schedule a local notification for this note.",
            fontSize = 12.5.sp,
            color = colors.textSecondary
          )
        }

        ReminderOptionButton(
          label = "In 1 hour",
          timeHint = formatReminderShortTime(oneHourMillis),
          accentColor = accentColor,
          onClick = { onSetReminder(oneHourMillis) }
        )
        ReminderOptionButton(
          label = if (isTonightTomorrow) "Tomorrow evening" else "Tonight",
          timeHint = "8:00 PM",
          accentColor = accentColor,
          onClick = { onSetReminder(tonightMillis) }
        )
        ReminderOptionButton(
          label = "Tomorrow morning",
          timeHint = "9:00 AM",
          accentColor = accentColor,
          onClick = { onSetReminder(tomorrowMorningMillis) }
        )

        Surface(
          onClick = { openCustomPicker() },
          shape = RoundedCornerShape(14.dp),
          color = colors.heroBadgeBg,
          border = BorderStroke(1.dp, accentColor),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
            Text(
              text = "Pick Date & Time",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = accentColor
            )
          }
        }
      }
    },
    confirmButton = {
      if (existingReminderMillis != null) {
        TextButton(onClick = { onSetReminder(null) }) {
          Text("Clear Reminder", color = destructiveColor, fontWeight = FontWeight.SemiBold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    }
  )
}

@Composable
private fun ReminderOptionButton(
  label: String,
  timeHint: String,
  accentColor: Color,
  onClick: () -> Unit,
) {
  val colors = LocalBentoColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = colors.subtleFill,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 11.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Filled.AccessTime, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
      }
      Text(
        text = timeHint,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        color = colors.textSecondary
      )
    }
  }
}

fun formatReminderLabel(millis: Long): String =
  SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))

private fun formatReminderShortTime(millis: Long): String =
  SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
