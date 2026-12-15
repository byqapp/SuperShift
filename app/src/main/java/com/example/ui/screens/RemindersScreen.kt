package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ReminderEntity
import com.example.data.model.AppLanguage
import com.example.data.model.SuperShiftReminderSound
import com.example.notifications.ReminderScheduler
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.viewmodel.CalendarUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemindersScreen(
  uiState: CalendarUiState,
  onGenerateMonthReminders: (Int) -> Unit,
  onToggleReminder: (ReminderEntity, Boolean) -> Unit,
  onDeleteReminder: (ReminderEntity) -> Unit,
  onSendTestNotification: () -> Unit,
  onSelectReminderSound: (SuperShiftReminderSound) -> Unit = {},
  onSelectReminderMinutes: (Int) -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val strings = LocalAppStrings.current
  val tokens = LocalThemeTokens.current
  val isEn = strings.language == AppLanguage.ENGLISH
  var hasPermission by remember {
    mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
  }
  var canScheduleExact by remember {
    mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context))
  }
  var selectedMinutesBefore by remember(uiState.settings.defaultReminderMinutesBefore) {
    mutableIntStateOf(
      uiState.settings.defaultReminderMinutesBefore.takeIf { it in listOf(30, 60, 120) } ?: 60
    )
  }
  val activeSound = SuperShiftReminderSound.fromIdOrDefault(uiState.settings.reminderSoundId)
  var previewingSound by remember { mutableStateOf<SuperShiftReminderSound?>(null) }
  var pendingAction by remember { mutableStateOf<String?>(null) }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasPermission = ReminderScheduler.hasNotificationPermission(context)
        canScheduleExact = ReminderScheduler.canScheduleExactAlarms(context)
      } else if (event == Lifecycle.Event.ON_PAUSE) {
        ReminderScheduler.stopSoundPreview()
        previewingSound = null
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      ReminderScheduler.stopSoundPreview()
    }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted && ReminderScheduler.hasNotificationPermission(context)
      if (hasPermission) {
        when (pendingAction) {
          "GENERATE" -> onGenerateMonthReminders(selectedMinutesBefore)
          "TEST" -> onSendTestNotification()
        }
      }
      pendingAction = null
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("reminders_submenu_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Notification Permission Card (Android 13+)
    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      item {
        SettingsSurfaceCard(borderColor = SettingsDangerRed.copy(alpha = 0.5f)) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              Icons.Default.NotificationsOff,
              contentDescription = null,
              tint = SettingsDangerRed,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isEn) "Notification Permission Off" else "Izin Notifikasi Belum Aktif",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (isEn) "Allow notifications so shift reminders appear on time."
                  else "Izinkan notifikasi agar pengingat shift dapat muncul tepat waktu.",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = tokens.dangerSolidBg,
                  contentColor = tokens.onDangerSolid,
                ),
              modifier = Modifier.testTag("grant_notification_permission_button"),
            ) {
              Text(if (isEn) "Allow" else "Izinkan")
            }
          }
        }
      }
    }

    // Exact Alarm Permission Card (Android 12+)
    if (!canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      item {
        SettingsSurfaceCard(borderColor = tokens.warningBorder.copy(alpha = 0.70f)) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              Icons.Default.Alarm,
              contentDescription = null,
              tint = tokens.warningFg,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isEn) "Exact Alarm Access Needed" else "Izin Alarm Tepat Waktu",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (isEn) "Enable exact alarms so shift reminders fire right on schedule without battery delay."
                  else "Aktifkan izin alarm tepat waktu agar pengingat jadwal berbunyi akurat tanpa tertunda hemat baterai.",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
            OutlinedButton(
              onClick = {
                val intent =
                  Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${context.packageName}"),
                  )
                runCatching { context.startActivity(intent) }
              },
              border = BorderStroke(1.dp, tokens.warningBorder.copy(alpha = 0.75f)),
              modifier = Modifier.testTag("grant_exact_alarm_button"),
            ) {
              Text(if (isEn) "Enable" else "Aktifkan", color = tokens.warningFg)
            }
          }
        }
      }
    }

    // Batch Reminder & Test Card
    item {
      SettingsSurfaceCard(borderColor = SettingsAccentCyan.copy(alpha = 0.28f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.remindersTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )
          Text(
            text =
              if (isEn) "Schedule automatic reminders for ${uiState.viewedMonth.format(strings.language)}."
              else "Jadwalkan pengingat otomatis untuk bulan ${uiState.viewedMonth.format(strings.language)}.",
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val options =
              if (isEn) listOf(30 to "30 min", 60 to "1 hr", 120 to "2 hrs")
              else listOf(30 to "30 mnt", 60 to "1 jam", 120 to "2 jam")
            options.forEach { (mins, label) ->
              val active = selectedMinutesBefore == mins
              OutlinedButton(
                onClick = {
                  selectedMinutesBefore = mins
                  onSelectReminderMinutes(mins)
                },
                border =
                  BorderStroke(
                    1.dp,
                    if (active) SettingsAccentCyan else SettingsBorderSubtle,
                  ),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor =
                      if (active) SettingsAccentCyan.copy(alpha = 0.16f) else SettingsInnerBg,
                    contentColor = if (active) SettingsAccentCyan else SettingsTextPrimary,
                  ),
                modifier = Modifier.weight(1f).testTag("reminder_minutes_$mins"),
              ) {
                Text(
                  text = if (active) "✓ $label" else label,
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  pendingAction = "GENERATE"
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onGenerateMonthReminders(selectedMinutesBefore)
                }
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = tokens.buttonPrimaryBg,
                  contentColor = tokens.buttonPrimaryFg,
                ),
              modifier = Modifier.weight(1f).testTag("generate_month_reminders_button"),
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.remindersGenerateMonthBtn)
            }

            OutlinedButton(
              onClick = {
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  pendingAction = "TEST"
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onSendTestNotification()
                }
              },
              border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.45f)),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = SettingsInnerBg,
                  contentColor = SettingsAccentCyan,
                ),
              modifier = Modifier.testTag("test_notification_button"),
            ) {
              Icon(
                Icons.Default.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(strings.remindersTestBtn)
            }
          }
        }
      }
    }

    // Unique SuperShift Alert & Alarm Sound Picker Card
    item {
      SettingsSurfaceCard(borderColor = tokens.accentPrimary.copy(alpha = 0.34f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("reminder_sound_selector_card"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Default.MusicNote,
              contentDescription = null,
              tint = tokens.accentPrimary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (isEn) "SuperShift Alert & Alarm Sound"
                  else "Bunyi Notifikasi & Alarm SuperShift",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (isEn) "Active: ${activeSound.localizedLabel(true)}"
                  else "Aktif: ${activeSound.localizedLabel(false)}",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsAccentCyan,
              )
            }
          }

          SuperShiftReminderSound.entries.forEach { sound ->
            val selected = sound == activeSound
            val isPlaying = previewingSound == sound
            val rowShape = RoundedCornerShape(14.dp)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(min = 54.dp)
                  .clip(rowShape)
                  .background(
                    if (selected) tokens.accentHighlightBg else tokens.cardInnerBg,
                    shape = rowShape,
                  )
                  .border(
                    width = if (selected) 1.4.dp else 1.dp,
                    color = if (selected) tokens.accentPrimary else tokens.borderSubtle,
                    shape = rowShape,
                  )
                  .clickable { onSelectReminderSound(sound) }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("reminder_sound_${sound.id.lowercase(Locale.US)}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector =
                  if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) tokens.accentPrimary else SettingsTextSecondary,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = sound.localizedLabel(isEn),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                  color = SettingsTextPrimary,
                )
                Text(
                  text = sound.localizedDesc(isEn),
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                )
              }
              IconButton(
                onClick = {
                  if (isPlaying) {
                    ReminderScheduler.stopSoundPreview()
                    previewingSound = null
                  } else {
                    previewingSound = sound
                    ReminderScheduler.playSoundPreview(context, sound) {
                      if (previewingSound == sound) {
                        previewingSound = null
                      }
                    }
                  }
                },
                modifier =
                  Modifier.size(48.dp)
                    .testTag("preview_reminder_sound_${sound.id.lowercase(Locale.US)}"),
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                  contentDescription =
                    if (isPlaying) {
                      if (isEn) "Stop sound preview" else "Hentikan pratinjau bunyi"
                    } else {
                      if (isEn) "Preview ${sound.labelEn}" else "Putar pratinjau ${sound.labelId}"
                    },
                  tint = if (isPlaying) tokens.dangerFg else tokens.accentPrimary,
                )
              }
            }
          }
        }
      }
    }

    if (uiState.reminders.isEmpty()) {
      item {
        SettingsSurfaceCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Default.NotificationsActive,
              contentDescription = null,
              tint = SettingsAccentCyan,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = if (isEn) "No Scheduled Reminders Yet" else "Belum Ada Pengingat Terjadwal",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = SettingsTextPrimary,
            )
            Text(
              text =
                if (isEn) "Tap \"Schedule This Month\" above or select a date in Calendar to add a shift reminder."
                else "Tekan \"Jadwalkan Bulan Ini\" di atas atau pilih tanggal pada Kalender untuk menambah pengingat shift.",
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )
          }
        }
      }
    } else {
      items(uiState.reminders, key = { it.id }) { reminder ->
        val locale = remember(isEn) { if (isEn) Locale.US else Locale("in", "ID") }
        val formatter = remember(locale) { SimpleDateFormat("dd MMM yyyy • HH:mm", locale) }
        SettingsSurfaceCard {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = reminder.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text = reminder.message,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
              Text(
                text =
                  if (isEn) "Alarm: ${formatter.format(Date(reminder.triggerAtMillis))} (${reminder.minutesBefore} min prior)"
                  else "Alarm: ${formatter.format(Date(reminder.triggerAtMillis))} (${reminder.minutesBefore} mnt sblm)",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsAccentCyan,
              )
            }
            Switch(
              checked = reminder.isEnabled,
              onCheckedChange = { onToggleReminder(reminder, it) },
              colors = darkSwitchColors(),
              modifier = Modifier.testTag("toggle_reminder_${reminder.id}"),
            )
            IconButton(
              onClick = { onDeleteReminder(reminder) },
              modifier = Modifier.testTag("delete_reminder_${reminder.id}"),
            ) {
              Icon(
                Icons.Default.Delete,
                contentDescription = if (isEn) "Delete reminder" else "Hapus pengingat",
                tint = SettingsDangerRed,
              )
            }
          }
        }
      }
    }
  }
}
