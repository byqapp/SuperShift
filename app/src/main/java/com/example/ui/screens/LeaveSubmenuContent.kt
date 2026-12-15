package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.ShiftDate
import com.example.data.model.SpecialLeaveType
import com.example.data.model.UserCustomShiftPattern
import com.example.data.repository.ShiftRepository
import com.example.domain.LeaveCalculator
import com.example.domain.LeaveSummary
import com.example.domain.LeaveValidationResult
import com.example.ui.components.LucideIcons
import com.example.ui.components.ShiftDatePickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.viewmodel.CalendarUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LeaveSubmenuContent(
  uiState: CalendarUiState,
  onSaveAnnualLeaveSettings: (
    baseQuota: Int,
    autoAccrualEnabled: Boolean,
    accrualDay: Int,
    accrualAmount: Int,
    accrualStartDate: ShiftDate,
  ) -> Unit,
  onAddAnnualLeaveQuota: (Int) -> Unit,
  onApplyLeaveForDate: (startDate: ShiftDate, daysCount: Int, specialLeaveType: SpecialLeaveType?) -> Unit,
  onDeleteLeaveDate: (ShiftDate) -> Unit,
  onShowFeedback: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val summary = uiState.leaveSummary
  val settings = uiState.settings

  var baseQuotaText by remember { mutableStateOf(settings.annualLeaveBaseQuota.toString()) }
  var autoAccrualEnabled by remember { mutableStateOf(settings.monthlyLeaveAccrualEnabled) }
  var accrualDay by remember { mutableIntStateOf(settings.monthlyLeaveAccrualDay.coerceIn(1, 31)) }
  var accrualAmount by remember { mutableIntStateOf(settings.monthlyLeaveAccrualAmount.coerceIn(1, 30)) }
  var accrualStartDate by remember { mutableStateOf(settings.monthlyLeaveAccrualStartDate) }

  var showAccrualStartPicker by remember { mutableStateOf(false) }
  var activeLeaveDialogType by remember { mutableStateOf<LeaveDialogTarget?>(null) }

  LaunchedEffect(settings) {
    baseQuotaText = settings.annualLeaveBaseQuota.toString()
    autoAccrualEnabled = settings.monthlyLeaveAccrualEnabled
    accrualDay = settings.monthlyLeaveAccrualDay.coerceIn(1, 31)
    accrualAmount = settings.monthlyLeaveAccrualAmount.coerceIn(1, 30)
    accrualStartDate = settings.monthlyLeaveAccrualStartDate
  }

  val parsedBaseQuota = baseQuotaText.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 365) ?: 0
  val previewSummary =
    remember(
      parsedBaseQuota,
      autoAccrualEnabled,
      accrualDay,
      accrualAmount,
      accrualStartDate,
      summary.usedAnnualDays,
      summary.totalSpecialLeaveDaysUsed,
    ) {
      val today = ShiftDate.today()
      val accruedDates =
        if (autoAccrualEnabled) {
          LeaveCalculator.computeAccruedDates(
            startDate = accrualStartDate,
            accrualDayOfMonth = accrualDay,
            today = today,
          )
        } else {
          emptyList()
        }
      val autoDays = accruedDates.size * accrualAmount
      val total = parsedBaseQuota + autoDays
      Triple(
        total,
        autoDays,
        if (autoAccrualEnabled) {
          LeaveCalculator.computeNextAccrualDate(
            startDate = accrualStartDate,
            accrualDayOfMonth = accrualDay,
            today = today,
          )
        } else {
          null
        },
      )
    }

  if (showAccrualStartPicker) {
    ShiftDatePickerDialog(
      initialDate = accrualStartDate,
      title =
        if (isEn) "Monthly Leave Accrual Start Date"
        else "Mulai Hitung Penambahan Cuti Bulanan",
      onDateSelected = { picked ->
        accrualStartDate = picked
        showAccrualStartPicker = false
      },
      onDismiss = { showAccrualStartPicker = false },
    )
  }

  activeLeaveDialogType?.let { target ->
    UseLeaveDateDialog(
      target = target,
      isEn = isEn,
      leaveSummary = summary,
      attendanceMap = uiState.attendanceMap,
      settings = settings,
      overrideMap = uiState.overrideMap,
      customShiftTypes = uiState.customShiftTypes,
      userCustomPatterns = uiState.userCustomShiftPatterns,
      onConfirm = { startDate, daysCount ->
        onApplyLeaveForDate(startDate, daysCount, target.specialType)
        onShowFeedback(strings.settingsSavedSuccess)
        activeLeaveDialogType = null
      },
      onDismiss = { activeLeaveDialogType = null },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("leave_submenu_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Ringkasan Total, Terpakai & Sisa Cuti
    item {
      SettingsSurfaceCard(
        modifier = Modifier.testTag("leave_summary_card"),
        borderColor = SettingsAccentEmerald.copy(alpha = 0.36f),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(SettingsAccentEmerald.copy(alpha = 0.14f))
                  .border(1.dp, SettingsAccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = LucideIcons.CalendarCheck,
                contentDescription = null,
                tint = SettingsAccentEmerald,
                modifier = Modifier.size(20.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isEn) "Annual Leave Balance" else "Ringkasan Kuota Cuti",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LeaveStatBox(
              label = if (isEn) "Total Leave" else "Total Cuti",
              value = "${summary.totalAnnualQuota}",
              unit = if (isEn) "days" else "hari",
              accent = SettingsAccentCyan,
              valueTag = "leave_total_value",
              modifier = Modifier.weight(1f),
            )
            LeaveStatBox(
              label = if (isEn) "Used" else "Terpakai",
              value = "${summary.usedAnnualDays}",
              unit = if (isEn) "days" else "hari",
              accent = LocalThemeTokens.current.warningFg,
              valueTag = "leave_used_value",
              modifier = Modifier.weight(1f),
            )
            LeaveStatBox(
              label = if (isEn) "Remaining" else "Sisa Cuti",
              value = "${summary.remainingAnnualDays}",
              unit = if (isEn) "days" else "hari",
              accent = if (summary.remainingAnnualDays >= 0) SettingsAccentEmerald else SettingsDangerRed,
              valueTag = "leave_remaining_value",
              modifier = Modifier.weight(1f),
            )
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SettingsInnerBg,
            border = BorderStroke(1.dp, SettingsBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text =
                  if (isEn) {
                    "Breakdown: Base ${summary.annualBaseQuota} + Auto Accrued ${summary.autoAccruedDays} (${summary.autoAccrualEventsCount} mo) = ${summary.totalAnnualQuota} days"
                  } else {
                    "Rincian: Kuota Dasar ${summary.annualBaseQuota} + Tambah Otomatis ${summary.autoAccruedDays} (${summary.autoAccrualEventsCount} bln) = ${summary.totalAnnualQuota} hari"
                  },
                style = MaterialTheme.typography.labelMedium,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (isEn) {
                    "Statutory Special Leave used: ${summary.totalSpecialLeaveDaysUsed} day(s) (does not deduct Annual Leave)"
                  } else {
                    "Cuti Khusus (Sesuai Aturan) terpakai: ${summary.totalSpecialLeaveDaysUsed} hari (tidak memotong Cuti Tahunan)"
                  },
                style = MaterialTheme.typography.labelSmall,
                color = SettingsAccentCyan,
              )
            }
          }

          OutlinedButton(
            onClick = { activeLeaveDialogType = LeaveDialogTarget(specialType = null) },
            colors = darkSecondaryButtonColors(),
            border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("record_annual_leave_button"),
          ) {
            Icon(LucideIcons.CalendarPlus, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isEn) "Use Annual Leave on Calendar Date" else "Gunakan Cuti Tahunan di Tanggal Kalender",
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // 2. Pengaturan Total Cuti Tahunan
    item {
      SettingsSurfaceCard(
        modifier = Modifier.testTag("leave_quota_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = if (isEn) "Add / Set Total Annual Leave" else "Tambah & Atur Total Cuti Tahunan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
            ) {
              IconButton(
                onClick = {
                  val next = (parsedBaseQuota - 1).coerceAtLeast(0)
                  baseQuotaText = next.toString()
                },
                modifier = Modifier.size(48.dp).testTag("leave_quota_minus_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Remove,
                  contentDescription = if (isEn) "Decrease leave quota" else "Kurangi kuota cuti",
                  tint = SettingsTextPrimary,
                )
              }
            }

            OutlinedTextField(
              value = baseQuotaText,
              onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(3)
                baseQuotaText = digits
              },
              label = { Text(if (isEn) "Base Leave (Days)" else "Total Cuti Dasar (Hari)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors = darkOutlinedFieldColors(),
              modifier = Modifier.weight(1f).testTag("leave_base_quota_input"),
            )

            Surface(
              shape = CircleShape,
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
            ) {
              IconButton(
                onClick = {
                  val next = (parsedBaseQuota + 1).coerceAtMost(365)
                  baseQuotaText = next.toString()
                },
                modifier = Modifier.size(48.dp).testTag("leave_quota_plus_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = if (isEn) "Increase leave quota" else "Tambah kuota cuti",
                  tint = SettingsTextPrimary,
                )
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(1, 3, 6, 12).forEach { addDays ->
              FilterChip(
                selected = false,
                onClick = {
                  val updated = (parsedBaseQuota + addDays).coerceAtMost(365)
                  baseQuotaText = updated.toString()
                  onAddAnnualLeaveQuota(addDays)
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                label = { Text("+$addDays ${if (isEn) "d" else "hr"}") },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(false),
                modifier = Modifier.testTag("leave_quick_add_$addDays"),
              )
            }
          }

          Button(
            onClick = {
              onSaveAnnualLeaveSettings(
                parsedBaseQuota,
                autoAccrualEnabled,
                accrualDay,
                accrualAmount,
                accrualStartDate,
              )
              onShowFeedback(strings.settingsSavedSuccess)
            },
            colors = darkPrimaryButtonColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("save_leave_quota_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isEn) "Save Annual Leave Quota" else "Simpan Total Cuti",
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // 3. Penambahan Cuti Otomatis Setiap Bulan di Kalender Berjalan
    item {
      SettingsSurfaceCard(
        modifier = Modifier.testTag("leave_auto_accrual_card"),
        borderColor =
          if (autoAccrualEnabled) SettingsAccentCyan.copy(alpha = 0.42f)
          else null,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text =
                  if (isEn) "Auto Monthly Leave Accrual"
                  else "Tambah Cuti Otomatis Setiap Bulan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (isEn) "Adds leave monthly on chosen day."
                  else "Menambah cuti otomatis tiap bulan di tanggal pilihan.",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
            Switch(
              checked = autoAccrualEnabled,
              onCheckedChange = { enabled ->
                autoAccrualEnabled = enabled
                onSaveAnnualLeaveSettings(
                  parsedBaseQuota,
                  enabled,
                  accrualDay,
                  accrualAmount,
                  accrualStartDate,
                )
                onShowFeedback(strings.settingsSavedSuccess)
              },
              colors = darkSwitchColors(),
              modifier = Modifier.testTag("toggle_auto_leave_accrual"),
            )
          }

          AnimatedVisibility(visible = autoAccrualEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              HorizontalDivider(color = SettingsBorderSubtle)

              Text(
                text =
                  if (isEn) "Day of Month for Automatic Addition (1–31):"
                  else "Tanggal Penambahan Otomatis Setiap Bulan (1–31):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = SettingsTextPrimary,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = SettingsInnerBg,
                  border = BorderStroke(1.dp, SettingsBorderSubtle),
                ) {
                  IconButton(
                    onClick = { accrualDay = (accrualDay - 1).coerceAtLeast(1) },
                    modifier = Modifier.size(48.dp).testTag("leave_accrual_day_minus"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Remove,
                      contentDescription = if (isEn) "Previous day" else "Kurangi tanggal",
                      tint = SettingsTextPrimary,
                    )
                  }
                }

                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = SettingsInnerBg,
                  border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.4f)),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text =
                        if (isEn) "Day $accrualDay Every Month"
                        else "Setiap Tanggal $accrualDay",
                      style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      color = SettingsAccentCyan,
                      modifier = Modifier.testTag("leave_accrual_day_value"),
                    )
                    Text(
                      text =
                        if (isEn) "Short months (e.g. Feb) trigger on the last day"
                        else "Bulan pendek otomatis menyesuaikan tgl akhir bulan",
                      style = MaterialTheme.typography.labelSmall,
                      color = SettingsTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                Surface(
                  shape = CircleShape,
                  color = SettingsInnerBg,
                  border = BorderStroke(1.dp, SettingsBorderSubtle),
                ) {
                  IconButton(
                    onClick = { accrualDay = (accrualDay + 1).coerceAtMost(31) },
                    modifier = Modifier.size(48.dp).testTag("leave_accrual_day_plus"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Add,
                      contentDescription = if (isEn) "Next day" else "Naikkan tanggal",
                      tint = SettingsTextPrimary,
                    )
                  }
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(1, 5, 10, 15, 25, 31).forEach { dayOption ->
                  val selected = accrualDay == dayOption
                  FilterChip(
                    selected = selected,
                    onClick = { accrualDay = dayOption },
                    label = { Text(if (isEn) "Day $dayOption" else "Tgl $dayOption") },
                    colors = darkFilterChipColors(),
                    border = darkFilterChipBorder(selected),
                    modifier = Modifier.testTag("leave_accrual_day_chip_$dayOption"),
                  )
                }
              }

              Text(
                text =
                  if (isEn) "Days Added per Month:"
                  else "Jumlah Cuti Ditambah per Bulan:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = SettingsTextPrimary,
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(1, 2, 3).forEach { amt ->
                  val selected = accrualAmount == amt
                  FilterChip(
                    selected = selected,
                    onClick = { accrualAmount = amt },
                    label = { Text("+$amt ${if (isEn) "day/mo" else "hari/bln"}") },
                    colors = darkFilterChipColors(),
                    border = darkFilterChipBorder(selected),
                    modifier = Modifier.testTag("leave_accrual_amount_$amt"),
                  )
                }
              }

              OutlinedButton(
                onClick = { showAccrualStartPicker = true },
                colors = darkSecondaryButtonColors(),
                border = BorderStroke(1.dp, SettingsBorderSubtle),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("leave_accrual_start_date_button"),
              ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text =
                    if (isEn) "Start Counting From: ${accrualStartDate.formatShort(strings.language)}"
                    else "Mulai Berlaku Sejak: ${accrualStartDate.formatShort(strings.language)}",
                )
              }

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  val (previewTotal, previewAuto, nextDate) = previewSummary
                  Text(
                    text =
                      if (isEn) "Auto accrued on running calendar: +$previewAuto day(s) (Projected Total: $previewTotal)"
                      else "Tambahan otomatis berjalan s/d hari ini: +$previewAuto hari (Total Jadi: $previewTotal hari)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsAccentEmerald,
                  )
                  nextDate?.let { nd ->
                    Text(
                      text =
                        if (isEn) "Next automatic addition: ${nd.formatShort(strings.language)} (+$accrualAmount day)"
                        else "Penambahan otomatis berikutnya: ${nd.formatShort(strings.language)} (+$accrualAmount hari)",
                      style = MaterialTheme.typography.labelSmall,
                      color = SettingsTextSecondary,
                    )
                  }
                }
              }

              Button(
                onClick = {
                  onSaveAnnualLeaveSettings(
                    parsedBaseQuota,
                    autoAccrualEnabled,
                    accrualDay,
                    accrualAmount,
                    accrualStartDate,
                  )
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                colors = darkPrimaryButtonColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("save_leave_auto_button"),
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = if (isEn) "Save Monthly Accrual Schedule" else "Simpan Jadwal Penambahan Bulanan",
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }
    }

    // 4. Cuti Lain Sesuai Aturan (Dapat Digunakan Kapanpun)
    item {
      SettingsSurfaceCard(
        modifier = Modifier.testTag("special_leave_card"),
        borderColor = SettingsAccentCyan.copy(alpha = 0.28f),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text =
              if (isEn) "Statutory Special Leaves (Anytime)"
              else "Cuti Khusus Sesuai Aturan (Kapanpun)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )
          Text(
            text =
              if (isEn) "Official paid leaves under Labor Law (does not deduct annual quota)."
              else "Cuti resmi dibayar penuh sesuai aturan (tidak memotong cuti tahunan).",
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )

          SpecialLeaveType.entries.forEach { leaveType ->
            val usedCount = summary.specialLeaveCountByType[leaveType] ?: 0
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.fillMaxWidth().testTag("special_leave_item_${leaveType.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = leaveType.label(isEn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsTextPrimary,
                  )
                  Text(
                    text = leaveType.legalBasis(isEn),
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsTextSecondary,
                  )
                  if (usedCount > 0) {
                    Text(
                      text =
                        if (isEn) "Recorded: $usedCount day(s)"
                        else "Sudah digunakan: $usedCount hari",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = SettingsAccentEmerald,
                    )
                  }
                }
                OutlinedButton(
                  onClick = { activeLeaveDialogType = LeaveDialogTarget(specialType = leaveType) },
                  colors = darkSecondaryButtonColors(),
                  border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier.testTag("use_special_leave_${leaveType.name.lowercase()}"),
                ) {
                  Text(
                    text = if (isEn) "Use" else "Gunakan",
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 5. Riwayat Penggunaan Cuti
    if (summary.annualLeaveDates.isNotEmpty() || summary.specialLeaveRecords.isNotEmpty()) {
      item {
        SettingsSurfaceCard(
          modifier = Modifier.testTag("leave_history_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (isEn) "Recorded Leave History" else "Riwayat Cuti Tercatat",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )

            summary.specialLeaveRecords.forEach { rec ->
              LeaveHistoryRow(
                dateText = rec.date.formatShort(strings.language),
                title = rec.type.label(isEn),
                badgeText = if (isEn) "Statutory" else "Sesuai Aturan",
                badgeColor = SettingsAccentCyan,
                dateIso = rec.date.toIsoString(),
                onDelete = {
                  onDeleteLeaveDate(rec.date)
                  onShowFeedback(strings.settingsSavedSuccess)
                },
              )
            }

            summary.annualLeaveDates.forEach { date ->
              LeaveHistoryRow(
                dateText = date.formatShort(strings.language),
                title = if (isEn) "Annual Leave" else "Cuti Tahunan",
                badgeText = if (isEn) "-1 Annual" else "-1 Tahunan",
                badgeColor = SettingsAccentEmerald,
                dateIso = date.toIsoString(),
                onDelete = {
                  onDeleteLeaveDate(date)
                  onShowFeedback(strings.settingsSavedSuccess)
                },
              )
            }
          }
        }
      }
    }
  }
}

private data class LeaveDialogTarget(
  val specialType: SpecialLeaveType?,
)

@Composable
private fun LeaveStatBox(
  label: String,
  value: String,
  unit: String,
  accent: Color,
  valueTag: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalThemeTokens.current
  val safeAccent =
    ContrastProtection.ensureTextContrast(
      preferred = accent,
      background = SettingsInnerBg,
      canvasBg = SettingsCardBg,
    )
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SettingsInnerBg,
    border = BorderStroke(1.dp, safeAccent.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = SettingsTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
        fontWeight = FontWeight.ExtraBold,
        color = safeAccent,
        modifier = Modifier.testTag(valueTag),
      )
      Text(
        text = unit,
        style = MaterialTheme.typography.labelSmall,
        color = SettingsTextSecondary,
      )
    }
  }
}

@Composable
private fun LeaveHistoryRow(
  dateText: String,
  title: String,
  badgeText: String,
  badgeColor: Color,
  dateIso: String,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = SettingsInnerBg,
    border = BorderStroke(1.dp, SettingsBorderSubtle),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = SettingsTextPrimary,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = dateText,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = SettingsTextSecondary,
          )
          val pillBg = badgeColor.copy(alpha = 0.16f)
          val safeBadgeText =
            ContrastProtection.ensureTextContrast(
              preferred = badgeColor,
              background = pillBg,
              canvasBg = SettingsInnerBg,
            )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = pillBg,
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = safeBadgeText,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(48.dp).testTag("delete_leave_$dateIso"),
      ) {
        Icon(
          imageVector = Icons.Default.Delete,
          contentDescription = if (isEn) "Delete leave" else "Hapus cuti",
          tint = SettingsDangerRed,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UseLeaveDateDialog(
  target: LeaveDialogTarget,
  isEn: Boolean,
  leaveSummary: LeaveSummary,
  attendanceMap: Map<String, AttendanceEntity>,
  settings: UserSettings,
  overrideMap: Map<String, ShiftOverrideEntity>,
  customShiftTypes: List<CustomShiftTypeEntity>,
  userCustomPatterns: List<UserCustomShiftPattern>,
  onConfirm: (startDate: ShiftDate, daysCount: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val specialType = target.specialType
  val defaultDays = specialType?.defaultDays ?: 1
  var startDate by remember { mutableStateOf(ShiftDate.today()) }
  var daysCount by remember { mutableIntStateOf(defaultDays) }
  var showDatePicker by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  if (showDatePicker) {
    ShiftDatePickerDialog(
      initialDate = startDate,
      title = if (isEn) "Select Leave Start Date" else "Pilih Tanggal Mulai Cuti",
      onDateSelected = {
        startDate = it
        validationError = null
        showDatePicker = false
      },
      onDismiss = { showDatePicker = false },
    )
  }

  val customShiftMap = remember(customShiftTypes) { customShiftTypes.associateBy { it.cloudId } }
  val isWorkingDay: (ShiftDate) -> Boolean = { candidate ->
    ShiftRepository.isScheduledWorkingDay(
      date = candidate,
      settings = settings,
      overrideMap = overrideMap,
      customShiftMap = customShiftMap,
      userCustomPatterns = userCustomPatterns,
    )
  }
  val resolvedDates =
    remember(startDate, daysCount, settings, overrideMap, customShiftMap, userCustomPatterns) {
      LeaveCalculator.resolveWorkdayLeaveDates(
        startDate = startDate,
        daysCount = daysCount,
        isWorkingDay = isWorkingDay,
      )
    }
  val startsOnOff = remember(startDate, settings, overrideMap, customShiftMap, userCustomPatterns) {
    !isWorkingDay(startDate)
  }
  val firstActiveDate = resolvedDates.firstOrNull() ?: startDate
  val lastActiveDate = resolvedDates.lastOrNull() ?: startDate
  val skippedOffDays =
    if (resolvedDates.isNotEmpty()) (startDate.daysUntil(lastActiveDate) + 1 - resolvedDates.size).coerceAtLeast(0)
    else 0
  val activeDatesPreview =
    if (resolvedDates.size <= 5) {
      resolvedDates.joinToString(", ") { it.formatShort(strings.language) }
    } else {
      "${resolvedDates.take(3).joinToString(", ") { it.formatShort(strings.language) }} … ${lastActiveDate.formatShort(strings.language)}"
    }

  val tokens = LocalThemeTokens.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.modalBg,
    titleContentColor = SettingsTextPrimary,
    textContentColor = SettingsTextSecondary,
    title = {
      Text(
        text =
          specialType?.label(isEn)
            ?: if (isEn) "Use Annual Leave" else "Gunakan Cuti Tahunan",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text =
            if (specialType != null) {
              if (isEn) {
                "${specialType.legalBasisEn}. Automatically marks ${specialType.defaultDays} work day(s) (skipping Off days) and does NOT reduce Annual Leave."
              } else {
                "${specialType.legalBasisId}. Menandai otomatis ${specialType.defaultDays} hari kerja (melangkahi hari Off) dan TIDAK memotong kuota Cuti Tahunan."
              }
            } else {
              if (isEn) "Marks chosen work date(s) as Annual Leave (skips Off days, deducts annual quota)."
              else "Menandai hari kerja pilihan sebagai Cuti Tahunan (otomatis melangkahi hari Off, memotong kuota tahunan)."
            },
          style = MaterialTheme.typography.bodySmall,
          color = SettingsTextSecondary,
        )

        OutlinedButton(
          onClick = { showDatePicker = true },
          colors = darkSecondaryButtonColors(),
          border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("apply_leave_date_picker_button"),
        ) {
          Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text =
              if (isEn) "Date: ${startDate.formatShort(strings.language)}"
              else "Tanggal Mulai: ${startDate.formatShort(strings.language)}",
          )
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = SettingsInnerBg,
          border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().testTag("leave_range_preview"),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text =
                when {
                  resolvedDates.isEmpty() ->
                    if (isEn) "No active work days found in current schedule starting ${startDate.formatShort(strings.language)}."
                    else "Tidak ditemukan hari kerja aktif pada jadwal mulai ${startDate.formatShort(strings.language)}."
                  daysCount == 1 ->
                    if (isEn) "Calendar mark: ${firstActiveDate.formatShort(strings.language)} (1 work day)"
                    else "Penandaan kalender: ${firstActiveDate.formatShort(strings.language)} (1 hari kerja)"
                  else ->
                    if (isEn) {
                      "Calendar mark: ${firstActiveDate.formatShort(strings.language)} – ${lastActiveDate.formatShort(strings.language)} ($daysCount work days)"
                    } else {
                      "Penandaan kalender: ${firstActiveDate.formatShort(strings.language)} – ${lastActiveDate.formatShort(strings.language)} ($daysCount hari kerja)"
                    }
                },
              style = MaterialTheme.typography.labelMedium,
              color = if (resolvedDates.isEmpty()) SettingsDangerRed else SettingsAccentCyan,
            )
            if (startsOnOff && resolvedDates.isNotEmpty()) {
              Text(
                text =
                  if (isEn) {
                    "Start date is an Off day — automatically shifts to next work day (${firstActiveDate.formatShort(strings.language)})."
                  } else {
                    "Tanggal mulai jatuh di hari Off — otomatis maju ke hari kerja terdekat (${firstActiveDate.formatShort(strings.language)})."
                  },
                style = MaterialTheme.typography.labelSmall,
                color = LocalThemeTokens.current.warningFg,
              )
            }
            if (skippedOffDays > 0 && resolvedDates.isNotEmpty()) {
              Text(
                text =
                  if (isEn) "Skips $skippedOffDays Off day(s) • Active dates: $activeDatesPreview"
                  else "Melewati $skippedOffDays hari Off • Tanggal aktif: $activeDatesPreview",
                style = MaterialTheme.typography.labelSmall,
                color = SettingsTextSecondary,
              )
            }
          }
        }

        Text(
          text = if (isEn) "Duration (Days):" else "Durasi Cuti (Hari):",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = SettingsTextPrimary,
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val presetOptions =
            if (specialType != null && specialType.defaultDays > 1) {
              listOf(1, specialType.defaultDays).distinct()
            } else {
              listOf(1, 2, 3)
            }
          presetOptions.forEach { preset ->
            val selected = daysCount == preset
            FilterChip(
              selected = selected,
              onClick = {
                daysCount = preset
                validationError = null
              },
              label = {
                Text(
                  if (specialType != null && preset == specialType.defaultDays && preset > 1) {
                    if (isEn) "$preset d (Rule)" else "$preset hr (Aturan)"
                  } else {
                    "$preset ${if (isEn) "d" else "hari"}"
                  }
                )
              },
              colors = darkFilterChipColors(),
              border = darkFilterChipBorder(selected),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          IconButton(
            onClick = {
              daysCount = (daysCount - 1).coerceAtLeast(1)
              validationError = null
            },
            modifier = Modifier.size(48.dp).testTag("decrease_leave_days_button"),
          ) {
            Icon(Icons.Default.Remove, contentDescription = if (isEn) "Decrease days" else "Kurangi hari", tint = SettingsTextPrimary)
          }
          Text(
            text = "$daysCount ${if (isEn) "day(s)" else "hari"}",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = FontWeight.Bold,
            color = SettingsAccentCyan,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = {
              daysCount = (daysCount + 1).coerceAtMost(90)
              validationError = null
            },
            modifier = Modifier.size(48.dp).testTag("increase_leave_days_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = if (isEn) "Increase days" else "Tambah hari", tint = SettingsTextPrimary)
          }
        }

        validationError?.let { errMsg ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SettingsDangerRed.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SettingsDangerRed.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("leave_validation_error"),
          ) {
            Text(
              text = errMsg,
              style = MaterialTheme.typography.bodySmall,
              color = SettingsDangerRed,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when (
            val check =
              LeaveCalculator.validateLeaveApplication(
                startDate = startDate,
                daysCount = daysCount,
                specialLeaveType = specialType,
                summary = leaveSummary,
                attendanceMap = attendanceMap,
                isEnglish = isEn,
                isWorkingDay = isWorkingDay,
              )
          ) {
            is LeaveValidationResult.Valid -> {
              validationError = null
              onConfirm(startDate, daysCount)
            }
            is LeaveValidationResult.Invalid -> {
              validationError = check.reason
            }
          }
        },
        colors = darkPrimaryButtonColors(),
        modifier = Modifier.testTag("confirm_apply_leave_button"),
      ) {
        Text(if (isEn) "Apply Leave" else "Terapkan Cuti", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel, color = SettingsTextSecondary)
      }
    },
  )
}
