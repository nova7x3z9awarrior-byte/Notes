package com.example.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.backup.BackupManager
import com.example.data.local.MyNotesDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.NotesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = MyNotesDatabase.getInstance(context)
        val repository = NotesRepository(
          context = context.applicationContext,
          noteDao = db.noteDao(),
          preferencesStore = PreferencesStore(context.applicationContext),
          backupManager = BackupManager(context.applicationContext)
        )
        val note = repository.getNoteById(noteId) ?: return@launch
        if (note.trashed) {
          repository.clearReminder(note.id)
          return@launch
        }

        ReminderScheduler.ensureNotificationChannel(context)
        if (!ReminderScheduler.hasNotificationPermission(context)) return@launch

        val openIntent = Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra(ReminderScheduler.EXTRA_NOTE_ID, note.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
          context,
          note.id.hashCode(),
          openIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (note.locked) "Locked Note" else note.title.ifBlank { "My Notes Reminder" }
        val bodyText = when {
          note.locked -> "Protected note reminder"
          note.body.isNotBlank() -> note.body.replace('\n', ' ').take(140)
          note.checklist.isNotEmpty() -> {
            val openCount = note.checklist.count { !it.done }
            "$openCount checklist ${if (openCount == 1) "item" else "items"} remaining"
          }
          else -> "Tap to view your note in ${note.folder}"
        }

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
          .setSmallIcon(R.drawable.ic_notification_reminder)
          .setContentTitle(title)
          .setContentText(bodyText)
          .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .setCategory(NotificationCompat.CATEGORY_REMINDER)
          .setAutoCancel(true)
          .setContentIntent(contentPendingIntent)
          .build()

        repository.clearReminder(note.id)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(note.id.hashCode(), notification)
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class BootReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = MyNotesDatabase.getInstance(context)
        val repository = NotesRepository(
          context = context.applicationContext,
          noteDao = db.noteDao(),
          preferencesStore = PreferencesStore(context.applicationContext),
          backupManager = BackupManager(context.applicationContext)
        )
        val notes = repository.getAllNotesSnapshot()
        ReminderScheduler.rescheduleAll(context.applicationContext, notes)
      } finally {
        pendingResult.finish()
      }
    }
  }
}
