package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action
    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED
    ) {
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          ReminderScheduler.createNotificationChannel(context)
          val db = AppDatabase.getInstance(context)
          val enabled = db.reminderDao().getEnabledRemindersOnce()
          enabled.forEach { ReminderScheduler.scheduleReminder(context, it) }
        } finally {
          pendingResult.finish()
        }
      }
      return
    }

    val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
    val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Pengingat Jadwal Shift"
    val message =
      intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
        ?: "Waktunya bersiap untuk jadwal shift Anda hari ini."

    ReminderScheduler.showNotificationNow(
      context = context,
      id = (reminderId and 0x7FFFFFFFL).toInt().coerceAtLeast(100),
      title = title,
      message = message,
    )
  }
}
