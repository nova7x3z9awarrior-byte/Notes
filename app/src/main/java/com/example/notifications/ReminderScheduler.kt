package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.NoteItem

object ReminderScheduler {
  const val CHANNEL_ID = "my_notes_reminders"
  const val EXTRA_NOTE_ID = "extra_reminder_note_id"

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Note Reminders",
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = "Offline reminders scheduled inside My Notes"
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun scheduleNoteReminder(context: Context, note: NoteItem) {
    val triggerAt = note.reminderAtMillis
    if (triggerAt == null || note.trashed || triggerAt <= System.currentTimeMillis()) {
      cancelNoteReminder(context, note.id)
      return
    }
    ensureNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildReceiverPendingIntent(context, note.id)
    runCatching {
      val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
      } else {
        true
      }
      if (canExact) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      } else {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      }
    }
  }

  fun cancelNoteReminder(context: Context, noteId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildReceiverPendingIntent(context, noteId)
    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
  }

  fun rescheduleAll(context: Context, notes: List<NoteItem>) {
    ensureNotificationChannel(context)
    val now = System.currentTimeMillis()
    notes.forEach { note ->
      val triggerAt = note.reminderAtMillis
      if (!note.trashed && triggerAt != null && triggerAt > now) {
        scheduleNoteReminder(context, note)
      }
    }
  }

  private fun buildReceiverPendingIntent(context: Context, noteId: String): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      putExtra(EXTRA_NOTE_ID, noteId)
    }
    return PendingIntent.getBroadcast(
      context,
      noteId.hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }
}
