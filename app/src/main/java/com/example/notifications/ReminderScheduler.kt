package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ReminderEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.SuperShiftReminderSound
import java.util.Locale

interface ReminderAlarmController {
  fun scheduleReminder(reminder: ReminderEntity)

  fun cancelReminder(reminderId: Long)

  fun showNotificationNow(id: Int, title: String, message: String): Boolean

  fun onSoundPreferenceChanged(sound: SuperShiftReminderSound) {}
}

class AndroidReminderAlarmController(private val context: Context) : ReminderAlarmController {
  private val appContext = context.applicationContext

  override fun scheduleReminder(reminder: ReminderEntity) {
    ReminderScheduler.scheduleReminder(appContext, reminder)
  }

  override fun cancelReminder(reminderId: Long) {
    ReminderScheduler.cancelReminder(appContext, reminderId)
  }

  override fun showNotificationNow(id: Int, title: String, message: String): Boolean {
    return ReminderScheduler.showNotificationNow(appContext, id, title, message)
  }

  override fun onSoundPreferenceChanged(sound: SuperShiftReminderSound) {
    ReminderScheduler.setSelectedSoundPref(appContext, sound)
  }
}

object ReminderScheduler {
  const val CHANNEL_ID = "shiftkarya_reminders"
  const val CHANNEL_PREFIX_V2 = "shiftkarya_reminders_v2_"
  const val ACTION_TRIGGER_SHIFT_REMINDER = "com.example.action.TRIGGER_SHIFT_REMINDER"
  const val EXTRA_REMINDER_ID = "extra_reminder_id"
  const val EXTRA_TITLE = "extra_title"
  const val EXTRA_MESSAGE = "extra_message"

  private val previewLock = Any()
  @Volatile private var previewPlayer: MediaPlayer? = null
  @Volatile private var previewRingtone: Ringtone? = null

  fun channelIdForSound(sound: SuperShiftReminderSound): String =
    "$CHANNEL_PREFIX_V2${sound.id.lowercase(Locale.US)}"

  fun rawResIdForSound(sound: SuperShiftReminderSound): Int =
    when (sound) {
      SuperShiftReminderSound.AURORA_CHIME -> R.raw.supershift_aurora_chime
      SuperShiftReminderSound.COMMAND_PULSE -> R.raw.supershift_command_pulse
      SuperShiftReminderSound.MORNING_BELL -> R.raw.supershift_morning_bell
      SuperShiftReminderSound.DIGITAL_BEACON -> R.raw.supershift_digital_beacon
      SuperShiftReminderSound.PASTEL_HARP -> R.raw.supershift_pastel_harp
      SuperShiftReminderSound.SYSTEM_DEFAULT -> 0
    }

  fun soundUriFor(context: Context, sound: SuperShiftReminderSound): Uri {
    val rawId = rawResIdForSound(sound)
    return if (rawId != 0) {
      Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$rawId")
    } else {
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ?: Settings.System.DEFAULT_NOTIFICATION_URI
    }
  }

  fun getSelectedSound(context: Context): SuperShiftReminderSound {
    val saved =
      runCatching {
        context
          .getSharedPreferences(UserPreferencesRepository.REMINDER_PREFS_NAME, Context.MODE_PRIVATE)
          .getString(UserPreferencesRepository.PREF_KEY_REMINDER_SOUND_ID, null)
      }.getOrNull()
    return SuperShiftReminderSound.fromIdOrDefault(saved)
  }

  fun setSelectedSoundPref(context: Context, sound: SuperShiftReminderSound) {
    runCatching {
      context
        .getSharedPreferences(UserPreferencesRepository.REMINDER_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(UserPreferencesRepository.PREF_KEY_REMINDER_SOUND_ID, sound.id)
        .apply()
    }
    createNotificationChannel(context, sound)
  }

  fun createNotificationChannel(
    context: Context,
    sound: SuperShiftReminderSound = getSelectedSound(context),
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val audioAttributes =
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ALARM)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
      val channelId = channelIdForSound(sound)
      val channel =
        NotificationChannel(
            channelId,
            "Pengingat Shift • ${sound.labelId}",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "Notifikasi pengingat sebelum jam masuk kerja dan jadwal shift"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
            enableLights(true)
            setSound(soundUriFor(context, sound), audioAttributes)
          }
      manager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    val runtimeGranted =
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        true
      } else {
        ContextCompat.checkSelfPermission(
          context,
          android.Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
      }
    if (!runtimeGranted) return false
    return runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }
      .getOrDefault(true)
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
  }

  fun scheduleReminder(context: Context, reminder: ReminderEntity) {
    val activeSound = getSelectedSound(context)
    createNotificationChannel(context, activeSound)
    if (!reminder.isEnabled) {
      cancelReminder(context, reminder.id)
      return
    }
    if (reminder.triggerAtMillis <= System.currentTimeMillis()) return

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context, reminder)
    try {
      if (canScheduleExactAlarms(context)) {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          reminder.triggerAtMillis,
          pendingIntent,
        )
      } else {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          reminder.triggerAtMillis,
          pendingIntent,
        )
      }
    } catch (_: SecurityException) {
      runCatching {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          reminder.triggerAtMillis,
          pendingIntent,
        )
      }.onFailure {
        runCatching {
          alarmManager.set(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pendingIntent)
        }
      }
    }
  }

  fun cancelReminder(context: Context, reminderId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent =
      Intent(context, ReminderReceiver::class.java).apply {
        action = ACTION_TRIGGER_SHIFT_REMINDER
      }
    val existing =
      PendingIntent.getBroadcast(
        context,
        requestCodeFor(reminderId),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (existing != null) {
      alarmManager.cancel(existing)
      existing.cancel()
    }
  }

  fun showNotificationNow(context: Context, id: Int, title: String, message: String): Boolean {
    val activeSound = getSelectedSound(context)
    createNotificationChannel(context, activeSound)
    if (!hasNotificationPermission(context)) return false

    val tapIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val tapPendingIntent =
      PendingIntent.getActivity(
        context,
        id,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val soundUri = soundUriFor(context, activeSound)
    val channelId = channelIdForSound(activeSound)
    val notification =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_notification_shift)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setSound(soundUri)
        .setVibrate(longArrayOf(0L, 280L, 140L, 280L))
        .setAutoCancel(true)
        .setContentIntent(tapPendingIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(id, notification)
      true
    }.getOrDefault(false)
  }

  fun playSoundPreview(
    context: Context,
    sound: SuperShiftReminderSound,
    onCompleted: () -> Unit = {},
  ) {
    val appCtx = context.applicationContext
    stopSoundPreview()
    synchronized(previewLock) {
      val rawId = rawResIdForSound(sound)
      if (rawId == 0) {
        val uri = soundUriFor(appCtx, sound)
        val ringtone = runCatching { RingtoneManager.getRingtone(appCtx, uri) }.getOrNull()
        if (ringtone != null) {
          previewRingtone = ringtone
          runCatching { ringtone.play() }
        } else {
          onCompleted()
        }
        return
      }
      val player =
        runCatching {
          MediaPlayer().apply {
            setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            val afd = appCtx.resources.openRawResourceFd(rawId)
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            prepare()
            setOnCompletionListener { mp ->
              synchronized(previewLock) {
                if (previewPlayer === mp) {
                  previewPlayer = null
                }
              }
              runCatching { mp.release() }
              onCompleted()
            }
            start()
          }
        }.getOrNull()
      if (player != null) {
        previewPlayer = player
      } else {
        onCompleted()
      }
    }
  }

  fun stopSoundPreview() {
    synchronized(previewLock) {
      previewPlayer?.let { mp ->
        runCatching {
          if (mp.isPlaying) mp.stop()
        }
        runCatching { mp.release() }
      }
      previewPlayer = null
      previewRingtone?.let { ringtone ->
        runCatching { ringtone.stop() }
      }
      previewRingtone = null
    }
  }

  private fun requestCodeFor(reminderId: Long): Int =
    (reminderId and 0x7FFFFFFFL).toInt().coerceAtLeast(1)

  private fun buildPendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
    val intent =
      Intent(context, ReminderReceiver::class.java).apply {
        action = ACTION_TRIGGER_SHIFT_REMINDER
        putExtra(EXTRA_REMINDER_ID, reminder.id)
        putExtra(EXTRA_TITLE, reminder.title)
        putExtra(EXTRA_MESSAGE, reminder.message)
      }
    return PendingIntent.getBroadcast(
      context,
      requestCodeFor(reminder.id),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
