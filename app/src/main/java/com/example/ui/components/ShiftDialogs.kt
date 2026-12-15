package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserSettings
import com.example.data.model.AbsenceReason
import com.example.data.model.AppLanguage
import com.example.data.model.DayScheduleInfo
import com.example.data.model.OtApprovalStatus
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.OtCategory
import com.example.data.model.OtValidationResult
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftOverrideCodec
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.SpecialLeaveType
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.formatRupiah
import com.example.data.model.formattedTimeRange
import com.example.data.repository.ShiftRepository
import com.example.domain.LeaveCalculator
import com.example.domain.OtCalculator
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalShiftColors
import com.example.ui.theme.LocalThemeTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftDatePickerDialog(
  initialDate: ShiftDate,
  title: String,
  onDateSelected: (ShiftDate) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialMillis = remember(initialDate) {
    // Convert ShiftDate to UTC midnight millis for Material3 DatePicker
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(initialDate.year, initialDate.month - 1, initialDate.day, 0, 0, 0)
    cal.timeInMillis
  }
  val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          datePickerState.selectedDateMillis?.let { millis ->
            onDateSelected(ShiftDate.fromUtcMillis(millis))
          }
          onDismiss()
        },
        modifier = Modifier.testTag("confirm_date_picker_button"),
      ) {
        Text("Pilih")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  ) {
    DatePicker(
      state = datePickerState,
      title = {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(start = 24.dp, top = 16.dp),
        )
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DateDetailBottomSheet(
  dayInfo: DayScheduleInfo,
  settings: UserSettings,
  customShiftTypes: List<CustomShiftTypeEntity> = emptyList(),
  manualOtLogs: List<ManualOtLogEntity> = emptyList(),
  overrideMap: Map<String, ShiftOverrideEntity> = emptyMap(),
  holidayMap: Map<String, HolidayEntity> = emptyMap(),
  userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  onDismiss: () -> Unit,
  onConfirmAttendance: (Boolean, AbsenceReason?, Int?, Int?, Int?, SpecialLeaveType?) -> Unit,
  onApplyLeaveRange: (ShiftDate, Int, SpecialLeaveType?) -> Unit = { _, _, _ -> },
  onClearAttendance: () -> Unit,
  onSetOverride: (ShiftType, String) -> Unit,
  onSetCustomOverride: (String, String) -> Unit = { _, _ -> },
  onClearOverride: () -> Unit,
  onAddReminder: (Int) -> Unit,
  onSaveManualOt: (
    id: Long,
    otStartDate: ShiftDate,
    startTimeMinutes: Int,
    endDate: ShiftDate,
    endTimeMinutes: Int,
    breakMinutes: Int,
    reason: String,
    category: OtCategory,
    approvalStatus: OtApprovalStatus,
    manualPayAmount: Long?,
    onDone: (Result<ManualOtLogEntity>) -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
  onDeleteManualOt: (Long) -> Unit = {},
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val shiftColors = LocalShiftColors.current
  val context = LocalContext.current
  val isShift62 =
    dayInfo.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 &&
      dayInfo.globalCustomShiftName == null &&
      !dayInfo.isCustomShiftMode
  val isShift52 =
    dayInfo.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 &&
      dayInfo.globalCustomShiftName == null &&
      !dayInfo.isCustomShiftMode

  var actual52StartMinutes by remember(dayInfo.date, dayInfo.startTimeMinutes, dayInfo.configured52StartMinutes) {
    mutableIntStateOf(dayInfo.startTimeMinutes ?: dayInfo.configured52StartMinutes)
  }
  var actual52EndMinutes by remember(dayInfo.date, dayInfo.endTimeMinutes, dayInfo.configured52EndMinutes) {
    mutableIntStateOf(dayInfo.endTimeMinutes ?: dayInfo.configured52EndMinutes)
  }
  var actual52BreakText by remember(dayInfo.date, dayInfo.breakMinutes, dayInfo.configured52BreakMinutes) {
    mutableStateOf((dayInfo.breakMinutes ?: dayInfo.configured52BreakMinutes).toString())
  }
  val actual52BreakMinutes = actual52BreakText.toIntOrNull()?.coerceIn(0, 600) ?: 0
  val actual52RawMinutes =
    if (actual52EndMinutes > actual52StartMinutes) actual52EndMinutes - actual52StartMinutes
    else (actual52EndMinutes + 24 * 60) - actual52StartMinutes
  val actual52NetMinutes = (actual52RawMinutes - actual52BreakMinutes).coerceAtLeast(0)
  val actual52IsFullOt = !dayInfo.isWorkingShift || dayInfo.holiday != null
  val actual52AutoOtMinutes =
    if (actual52IsFullOt) actual52NetMinutes else (actual52NetMinutes - 8 * 60).coerceAtLeast(0)
  val actual52RegMinutes = (actual52NetMinutes - actual52AutoOtMinutes).coerceAtLeast(0)

  var showOverrideEditor by remember(dayInfo.date) { mutableStateOf(false) }
  var overrideNote by remember(dayInfo.date, dayInfo.overrideNote) {
    mutableStateOf(dayInfo.overrideNote)
  }
  var showAbsenceReasons by remember(dayInfo.date, dayInfo.attended) {
    mutableStateOf(dayInfo.attended == false)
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
  var selectedRangeSpecialLeave by remember(dayInfo.date, dayInfo.specialLeaveType) {
    mutableStateOf(dayInfo.specialLeaveType)
  }
  var showSpecialLeaveRangePrompt by remember(dayInfo.date) { mutableStateOf(false) }
  var annualLeaveRangeDays by remember(dayInfo.date) { mutableIntStateOf(1) }

  var showManualOtDialog by remember(dayInfo.date) { mutableStateOf(false) }
  var editingManualOt by remember(dayInfo.date) { mutableStateOf<ManualOtLogEntity?>(null) }
  var pendingDeleteOt by remember(dayInfo.date) { mutableStateOf<ManualOtLogEntity?>(null) }

  var offStartMinutes by remember(dayInfo.date, dayInfo.startTimeMinutes) {
    mutableIntStateOf(dayInfo.startTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES)
  }
  var offEndMinutes by remember(dayInfo.date, dayInfo.endTimeMinutes) {
    mutableIntStateOf(dayInfo.endTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES)
  }
  var offBreakText by remember(dayInfo.date, dayInfo.breakMinutes) {
    mutableStateOf((dayInfo.breakMinutes ?: DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES).toString())
  }
  var showOffOvertimeEditor by remember(dayInfo.date, dayInfo.attended) {
    mutableStateOf(dayInfo.isOffOvertimeConfirmed)
  }

  val offBreakMinutes = offBreakText.toIntOrNull()?.coerceIn(0, 600) ?: 0
  val offRawDurationMinutes =
    if (offEndMinutes > offStartMinutes) offEndMinutes - offStartMinutes
    else (offEndMinutes + 24 * 60) - offStartMinutes
  val offNetDurationMinutes = (offRawDurationMinutes - offBreakMinutes).coerceAtLeast(0)

  if (showManualOtDialog || editingManualOt != null) {
    ManualOtEditorDialog(
      dayInfo = dayInfo,
      settings = settings,
      initial = editingManualOt,
      customShiftMap = customShiftTypes.associateBy { it.cloudId },
      overrideMap = overrideMap,
      holidayMap = holidayMap,
      existingLogs = manualOtLogs,
      userCustomPatterns = userCustomPatterns,
      onSave = { otId, otStartDate, startMin, endDate, endMin, brkMin, reason, category, status, manualPay, onErr ->
        onSaveManualOt(
          otId,
          otStartDate,
          startMin,
          endDate,
          endMin,
          brkMin,
          reason,
          category,
          status,
          manualPay,
        ) { res ->
          if (res.isSuccess) {
            showManualOtDialog = false
            editingManualOt = null
          } else {
            onErr(res.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan OT.")
          }
        }
      },
      onDismiss = {
        showManualOtDialog = false
        editingManualOt = null
      },
    )
  }

  pendingDeleteOt?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteOt = null },
      title = { Text("Hapus Catatan OT?") },
      text = {
        Text(
          "Catatan lembur ${OtCalculator.formatManualOtTimeSummary(target)} akan dihapus permanen."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteManualOt(target.id)
            pendingDeleteOt = null
          },
          modifier = Modifier.testTag("confirm_delete_manual_ot_button"),
        ) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteOt = null }) { Text("Batal") }
      },
    )
  }

  val tokens = LocalThemeTokens.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.sheetBg,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = dayInfo.date.formatIndonesianLong(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              when {
                !dayInfo.isWithinHorizon -> "Di luar rentang jadwal shift yang dipilih"
                dayInfo.isCustomShiftMode ->
                  if (dayInfo.isOverridden) {
                    "Custom Shift: ${dayInfo.userCustomPatternSlot?.patternName ?: "Off"} (Diubah manual)"
                  } else {
                    dayInfo.userCustomPatternSlot?.let {
                      "Custom Shift: ${it.patternName} (Siklus #${it.cycleIndex})"
                    } ?: "Custom Shift: Off (Di luar jadwal pola aktif)"
                  }
                dayInfo.globalCustomShiftName != null && !dayInfo.isCustomShiftMode ->
                  if (dayInfo.isOverridden) {
                    "Pola ${dayInfo.globalCustomShiftName}: ${dayInfo.patternShift.label} (Diubah manual)"
                  } else {
                    "Pola ${dayInfo.globalCustomShiftName} (${dayInfo.effectiveShiftTimeRange})"
                  }
                dayInfo.isOverridden ->
                  when {
                    isShift62 -> "Pola 6-2: ${dayInfo.patternShift.label} (Diubah manual)"
                    isShift52 -> "Steady-Day (8j): ${dayInfo.patternShift.label} (Diubah manual)"
                    else -> "Pola utama: ${dayInfo.patternShift.label} (Diubah manual)"
                  }
                isShift62 -> "Pola Shift 6-2: 2 Pagi • 2 Sore • 2 Malam • 2 Off"
                isShift52 ->
                  "Pola Steady-Day (8j): Sen–Jum ${OtCalculator.formattedShift52TimeRange(ShiftType.PAGI, settings)} • Sab–Min Off"
                else -> "Sesuai pola rotasi: 2 Pagi • 2 Malam • 2 Off"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Tutup detail tanggal")
        }
      }

      if (!dayInfo.isWithinHorizon) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Kalender Biasa (Belum Ada Jadwal Shift)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                "Tanggal ini berada di luar rentang Generate Jadwal Cepat yang aktif. Pilih opsi 3, 6, atau 12 Bulan di Kalender untuk menampilkan jadwal shift pada bulan ini.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        // Effective Shift Banner
        val shiftBg =
          when (dayInfo.effectiveColorCategory) {
            ShiftColorCategory.PAGI -> shiftColors.pagiBg
            ShiftColorCategory.SORE -> shiftColors.soreBg
            ShiftColorCategory.MALAM -> shiftColors.malamBg
            ShiftColorCategory.OFF -> shiftColors.offBg
            ShiftColorCategory.HOLIDAY -> shiftColors.holidayGradEnd
          }
        val shiftText =
          when (dayInfo.effectiveColorCategory) {
            ShiftColorCategory.PAGI -> shiftColors.pagiOnBg
            ShiftColorCategory.SORE -> shiftColors.soreOnBg
            ShiftColorCategory.MALAM -> shiftColors.malamOnBg
            ShiftColorCategory.OFF -> shiftColors.offOnBg
            ShiftColorCategory.HOLIDAY -> shiftColors.holidayText
          }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = shiftBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = dayInfo.effectiveShiftLabel,
                style = MaterialTheme.typography.titleLarge,
                color = shiftText,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(2.dp))
              val totalEffectiveHours = dayInfo.effectiveRegularHours + dayInfo.effectiveOvertimeHours
              val hoursSummary =
                when {
                  isShift52 && !dayInfo.isCustomShift ->
                    if (dayInfo.excessWorkedMinutesFor52 > 0) {
                      "8.0j reguler + ${formatDurationMinutes(dayInfo.excessWorkedMinutesFor52)} OT otomatis"
                    } else {
                      String.format(Locale.US, "%.1fj reguler (istirahat 60 mnt)", dayInfo.effectiveRegularHours)
                    }
                  isShift62 && !dayInfo.isCustomShift ->
                    String.format(Locale.US, "%.1fj reguler • OT manual", dayInfo.effectiveRegularHours)
                  else ->
                    String.format(
                      Locale.US,
                      "%.1fj (%.1fj reg + %.1fj OT)",
                      totalEffectiveHours,
                      dayInfo.effectiveRegularHours,
                      dayInfo.effectiveOvertimeHours,
                    )
                }
              val timeParts = dayInfo.effectiveShiftTimeRange.split("–", "-").map { it.trim() }
              val entryExitDetail =
                if (dayInfo.isWorkingShift && timeParts.size >= 2) {
                  "Masuk: ${timeParts[0]} • Pulang: ${timeParts[1]}"
                } else {
                  dayInfo.effectiveShiftTimeRange
                }
              Text(
                text =
                  when {
                    isShift52 && dayInfo.isHolidayWorkOvertime ->
                      "Status: Lembur Tanggal Merah • Durasi: ${formatDurationMinutes(dayInfo.net52WorkedMinutes)}"
                    dayInfo.isOffOvertimeConfirmed ->
                      "Status: Lembur Hari Off • Durasi: ${formatDurationMinutes(dayInfo.netOffWorkedMinutes)}"
                    dayInfo.isWorkingShift ->
                      "$entryExitDetail\nDurasi: $hoursSummary"
                    isShift62 || isShift52 ->
                      if (dayInfo.manualOtCount > 0) {
                        "Status: Libur / Off • ${dayInfo.manualOtCount} Catatan OT (${formatDurationMinutes(dayInfo.manualOtTotalMinutes)})"
                      } else {
                        "Status: Libur / Off • 0 jam"
                      }
                    else ->
                      "Status: Libur / Off • 0 jam"
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = shiftText.copy(alpha = 0.92f),
              )
              if (dayInfo.isOverridden && dayInfo.overrideNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Catatan: ${dayInfo.overrideNote}",
                  style = MaterialTheme.typography.labelMedium,
                  color = shiftText,
                )
              }
            }
            Box(
              modifier =
                Modifier.size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(shiftText.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = dayInfo.effectiveShiftCode,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = shiftText,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Holiday Banner (Prominent Amber/Gold/Flame if working on holiday)
      dayInfo.holiday?.let { holiday ->
        val modifier =
          if (dayInfo.isHolidayWorkOvertime) {
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.linearGradient(
                  listOf(shiftColors.holidayGradStart, shiftColors.holidayGradEnd)
                )
              )
              .border(1.5.dp, shiftColors.holidayBorder, RoundedCornerShape(16.dp))
          } else {
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
              .border(1.dp, shiftColors.holidayBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
          }
        Row(
          modifier = modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Star,
            contentDescription = "Tanggal Merah Nasional",
            tint = shiftColors.holidayFlame,
            modifier = Modifier.size(24.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (dayInfo.isHolidayWorkOvertime) {
                  "Overtime Tanggal Merah • ${holiday.name}"
                } else {
                  "Tanggal Merah • ${holiday.name}"
                },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = shiftColors.holidayText,
            )
            Text(
              text =
                when {
                  dayInfo.isHolidayWorkOvertime ->
                    "Masuk pada hari libur nasional dihitung tarif lembur hari libur Kemnaker."
                  isShift52 ->
                    if (holiday.isManual) "Libur Tambahan Manual • Konfirmasi \"Ya (Hadir)\" atau Tambah OT untuk tarif Libur Resmi."
                    else "Libur Nasional • Konfirmasi \"Ya (Hadir)\" (100% OT Libur Resmi) atau catat via Tambah OT."
                  isShift62 ->
                    if (holiday.isManual) "Libur Tambahan Manual • Catat lembur via Tambah OT (Libur Resmi)."
                    else "Libur Nasional • Catat lembur via tombol Tambah OT (Libur Resmi)."
                  else ->
                    if (holiday.isManual) "Libur Tambahan Manual" else "Libur Nasional"
                },
              style = MaterialTheme.typography.bodySmall,
              color = shiftColors.holidayText.copy(alpha = 0.9f),
            )
          }
        }
      }

      if (dayInfo.isWithinHorizon) {
      HorizontalDivider()

      // Attendance Confirmation Section
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Konfirmasi Kehadiran",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (!dayInfo.isWorkingShift && !isShift62 && !isShift52) {
          Text(
            text =
              "Tanggal ini dijadwalkan Off/Libur. Jika Anda masuk bekerja pada hari Off, kehadiran otomatis dihitung sebagai Overtime di Hari Off sesuai jam kerja bersih.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          val offBtnBg =
            if (dayInfo.isOffOvertimeConfirmed) shiftColors.pagiAccent
            else tokens.buttonPrimaryBg
          val offBtnFg = ContrastProtection.pickBestForeground(offBtnBg, canvasBg = tokens.sheetBg)
          Button(
            onClick = {
              showOffOvertimeEditor = true
              onConfirmAttendance(true, null, offStartMinutes, offEndMinutes, offBreakMinutes, null)
            },
            modifier = Modifier.fillMaxWidth().testTag("confirm_off_overtime_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = offBtnBg,
                contentColor = offBtnFg,
              ),
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              if (dayInfo.isOffOvertimeConfirmed) "Hadir Lembur Hari Off (Aktif)"
              else "Hadir di Hari Off (Otomatis Overtime)",
            )
          }

          AnimatedVisibility(visible = showOffOvertimeEditor || dayInfo.isOffOvertimeConfirmed) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Konfirmasi Jam Kerja Overtime Off",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )

                // Quick time presets
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  val presets =
                    listOf(
                      Triple("07:00–19:00", 7 * 60, 19 * 60),
                      Triple("19:00–07:00", 19 * 60, 7 * 60),
                      Triple("08:00–17:00", 8 * 60, 17 * 60),
                    )
                  presets.forEach { (label, pStart, pEnd) ->
                    FilterChip(
                      selected = offStartMinutes == pStart && offEndMinutes == pEnd,
                      onClick = {
                        offStartMinutes = pStart
                        offEndMinutes = pEnd
                      },
                      label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }

                // Start & End Time Pickers
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier =
                      Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          TimePickerDialog(
                            context,
                            { _, hour, minute -> offStartMinutes = hour * 60 + minute },
                            offStartMinutes / 60,
                            offStartMinutes % 60,
                            true,
                          ).show()
                        }
                        .testTag("off_start_time_button"),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(
                        text = "Jam Masuk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(Modifier.height(4.dp))
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          Icons.Default.AccessTime,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                          tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          text = formatMinutesAsClock(offStartMinutes),
                          style =
                            MaterialTheme.typography.titleMedium.copy(
                              fontFamily = JetBrainsMonoFamily,
                            ),
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }

                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier =
                      Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          TimePickerDialog(
                            context,
                            { _, hour, minute -> offEndMinutes = hour * 60 + minute },
                            offEndMinutes / 60,
                            offEndMinutes % 60,
                            true,
                          ).show()
                        }
                        .testTag("off_end_time_button"),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(
                        text =
                          if (offEndMinutes <= offStartMinutes) "Jam Pulang (+1 hari)"
                          else "Jam Pulang",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(Modifier.height(4.dp))
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          Icons.Default.AccessTime,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                          tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          text = formatMinutesAsClock(offEndMinutes),
                          style =
                            MaterialTheme.typography.titleMedium.copy(
                              fontFamily = JetBrainsMonoFamily,
                            ),
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                }

                // Break duration quick chips + custom input
                Text(
                  text = "Jam Istirahat (menit)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  listOf(0, 30, 60, 90).forEach { mins ->
                    FilterChip(
                      selected = offBreakMinutes == mins,
                      onClick = { offBreakText = mins.toString() },
                      label = { Text(if (mins == 0) "Tanpa Ist." else "$mins mnt") },
                      modifier = Modifier.testTag("off_break_chip_$mins"),
                    )
                  }
                }
                OutlinedTextField(
                  value = offBreakText,
                  onValueChange = { input -> offBreakText = input.filter { it.isDigit() } },
                  label = { Text("Durasi istirahat (menit)") },
                  suffix = { Text("menit") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("off_break_input"),
                )

                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = shiftColors.holidayGradStart,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Total Overtime Hari Off",
                        style = MaterialTheme.typography.labelMedium,
                        color = shiftColors.holidayText,
                      )
                      Text(
                        text = "Otomatis tarif hari istirahat Kemnaker",
                        style = MaterialTheme.typography.labelSmall,
                        color = shiftColors.holidayText.copy(alpha = 0.8f),
                      )
                    }
                    Text(
                      text = formatDurationMinutes(offNetDurationMinutes),
                      style =
                        MaterialTheme.typography.titleMedium.copy(
                          fontFamily = JetBrainsMonoFamily,
                        ),
                      fontWeight = FontWeight.Bold,
                      color = shiftColors.holidayFlame,
                    )
                  }
                }

                Button(
                  onClick = {
                    onConfirmAttendance(true, null, offStartMinutes, offEndMinutes, offBreakMinutes, null)
                  },
                  modifier = Modifier.fillMaxWidth().testTag("save_off_overtime_button"),
                ) {
                  Text("Simpan Jam Overtime Hari Off")
                }
              }
            }
          }

          if (dayInfo.attended != null) {
            TextButton(
              onClick = {
                showOffOvertimeEditor = false
                onClearAttendance()
              }
            ) {
              Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Reset Status Hari Off")
            }
          }
        } else {
          if (!dayInfo.isWorkingShift && isShift62) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  "Tanggal ini dijadwalkan OFF/Libur (tidak ada OT otomatis pada Shift 6-2). Jika Anda masuk lembur di hari OFF, konfirmasi \"Ya (Hadir)\" agar catatan OT dihitung pada menu Laporan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
              )
            }
          } else if (isShift52 && (!dayInfo.isWorkingShift || dayInfo.holiday != null)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = shiftColors.holidayGradStart.copy(alpha = 0.7f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  if (dayInfo.holiday != null) {
                    "Tanggal Merah pada Steady-Day (8j): jika Anda masuk bekerja, tekan \"Ya (Hadir)\" agar 100% jam kerja bersih otomatis dihitung sebagai Lembur Libur Resmi sesuai ketentuan berlaku."
                  } else {
                    "Hari OFF (Sabtu/Minggu) pada Steady-Day (8j): jika Anda masuk bekerja, tekan \"Ya (Hadir)\" agar 100% jam kerja bersih otomatis dihitung sebagai Lembur Hari Off sesuai ketentuan berlaku."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = shiftColors.holidayText,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            val yesBtnBg =
              if (dayInfo.attended == true) shiftColors.pagiAccent
              else tokens.buttonSecondaryBg
            val yesBtnFg =
              if (dayInfo.attended == true) ContrastProtection.pickBestForeground(yesBtnBg, canvasBg = tokens.sheetBg)
              else tokens.buttonSecondaryFg
            Button(
              onClick = {
                showAbsenceReasons = false
                if (isShift52) {
                  onConfirmAttendance(
                    true,
                    null,
                    actual52StartMinutes,
                    actual52EndMinutes,
                    actual52BreakMinutes,
                    null,
                  )
                } else {
                  onConfirmAttendance(true, null, null, null, null, null)
                }
              },
              modifier = Modifier.weight(1f).testTag("confirm_present_yes_button"),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = yesBtnBg,
                  contentColor = yesBtnFg,
                ),
            ) {
              Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("Ya (Hadir)")
            }

            val noBtnBg =
              if (dayInfo.attended == false) shiftColors.offAccent
              else tokens.buttonSecondaryBg
            val noBtnFg =
              if (dayInfo.attended == false) ContrastProtection.pickBestForeground(noBtnBg, canvasBg = tokens.sheetBg)
              else tokens.buttonSecondaryFg
            Button(
              onClick = {
                showAbsenceReasons = true
                if (dayInfo.isWorkingShift) {
                  onConfirmAttendance(
                    false,
                    dayInfo.absenceReason ?: AbsenceReason.CUTI,
                    null,
                    null,
                    null,
                    dayInfo.specialLeaveType,
                  )
                }
              },
              modifier = Modifier.weight(1f).testTag("confirm_present_no_button"),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = noBtnBg,
                  contentColor = noBtnFg,
                ),
            ) {
              Icon(
                Icons.Default.EventBusy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("Tidak")
            }
          }

          if (isShift52 && dayInfo.attended != false) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth().testTag("shift52_hours_editor_card"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text =
                    if (actual52IsFullOt) "Jam Kerja Aktual Steady-Day (8j) (100% Lembur)"
                    else "Jam Kerja Aktual Steady-Day (8j) (Kelebihan >8j Auto OT)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  val presets =
                    listOf(
                      Triple("08:00–17:00", 8 * 60, 17 * 60),
                      Triple("08:00–19:00", 8 * 60, 19 * 60),
                      Triple("08:00–21:00", 8 * 60, 21 * 60),
                    )
                  presets.forEach { (label, pStart, pEnd) ->
                    FilterChip(
                      selected = actual52StartMinutes == pStart && actual52EndMinutes == pEnd,
                      onClick = {
                        actual52StartMinutes = pStart
                        actual52EndMinutes = pEnd
                      },
                      label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier =
                      Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          TimePickerDialog(
                            context,
                            { _, hour, minute -> actual52StartMinutes = hour * 60 + minute },
                            actual52StartMinutes / 60,
                            actual52StartMinutes % 60,
                            true,
                          ).show()
                        }
                        .testTag("shift52_start_time_button"),
                  ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Text(
                        text = "Jam Masuk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(Modifier.height(2.dp))
                      Text(
                        text = formatMinutesAsClock(actual52StartMinutes),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier =
                      Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          TimePickerDialog(
                            context,
                            { _, hour, minute -> actual52EndMinutes = hour * 60 + minute },
                            actual52EndMinutes / 60,
                            actual52EndMinutes % 60,
                            true,
                          ).show()
                        }
                        .testTag("shift52_end_time_button"),
                  ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Text(
                        text =
                          if (actual52EndMinutes <= actual52StartMinutes) "Jam Pulang (+1 hari)"
                          else "Jam Pulang",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(Modifier.height(2.dp))
                      Text(
                        text = formatMinutesAsClock(actual52EndMinutes),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  listOf(0, 30, 60, 90).forEach { mins ->
                    FilterChip(
                      selected = actual52BreakMinutes == mins,
                      onClick = { actual52BreakText = mins.toString() },
                      label = { Text(if (mins == 0) "0 mnt" else "$mins mnt") },
                      modifier = Modifier.testTag("shift52_break_chip_$mins"),
                    )
                  }
                }

                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color =
                    if (actual52AutoOtMinutes > 0) shiftColors.holidayGradStart
                    else MaterialTheme.colorScheme.surface,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text =
                          "Bersih: ${formatDurationMinutes(actual52NetMinutes)} (Reg: ${formatDurationMinutes(actual52RegMinutes)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text =
                          when {
                            dayInfo.holiday != null -> "Auto OT Libur Resmi (2x–4x)"
                            !dayInfo.isWorkingShift -> "Auto OT Hari Off (2x–4x)"
                            actual52AutoOtMinutes > 0 -> "Kelebihan Jam Kerja (OT 1,5x/2x)"
                            else -> "Jam Reguler Normal (8 jam)"
                          },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (actual52AutoOtMinutes > 0) shiftColors.holidayText else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                    Text(
                      text = "OT ${formatDurationMinutes(actual52AutoOtMinutes)}",
                      style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      color = if (actual52AutoOtMinutes > 0) shiftColors.holidayFlame else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Button(
                  onClick = {
                    showAbsenceReasons = false
                    onConfirmAttendance(
                      true,
                      null,
                      actual52StartMinutes,
                      actual52EndMinutes,
                      actual52BreakMinutes,
                      null,
                    )
                  },
                  modifier = Modifier.fillMaxWidth().testTag("save_shift52_hours_button"),
                ) {
                  Text("Simpan Hadir & Jam Kerja Steady-Day (8j)")
                }
              }
            }
          }

          AnimatedVisibility(visible = showAbsenceReasons || dayInfo.attended == false) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              if (!dayInfo.isWorkingShift) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = shiftColors.holidayGradStart.copy(alpha = 0.72f),
                  border = BorderStroke(1.dp, shiftColors.holidayBorder.copy(alpha = 0.65f)),
                  modifier = Modifier.fillMaxWidth().testTag("off_day_leave_blocked_banner"),
                ) {
                  Text(
                    text =
                      "Hari ini adalah jadwal Off / Libur. Cuti hanya diterapkan pada hari kerja (Pagi / Sore / Malam) — pilih tanggal hari kerja untuk menetapkan cuti.",
                    style = MaterialTheme.typography.bodySmall,
                    color = shiftColors.holidayText,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }

              Text(
                text = "Pilih alasan tidak masuk:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AbsenceReason.entries.forEach { reason ->
                  val isLeaveReason = reason == AbsenceReason.CUTI
                  val chipEnabled = dayInfo.isWorkingShift || !isLeaveReason
                  val selected =
                    dayInfo.attended == false &&
                      dayInfo.absenceReason == reason &&
                      dayInfo.specialLeaveType == null
                  FilterChip(
                    selected = selected,
                    enabled = chipEnabled,
                    onClick = {
                      showSpecialLeaveRangePrompt = false
                      selectedRangeSpecialLeave = null
                      onConfirmAttendance(false, reason, null, null, null, null)
                    },
                    label = {
                      Text(if (reason == AbsenceReason.CUTI) "Cuti Tahunan (Dibayar)" else reason.label)
                    },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = shiftColors.offBg,
                        selectedLabelColor = shiftColors.offOnBg,
                      ),
                    modifier = Modifier.testTag("absence_reason_${reason.name.lowercase()}"),
                  )
                }
              }

              if (dayInfo.isWorkingShift &&
                dayInfo.attended == false &&
                dayInfo.absenceReason == AbsenceReason.CUTI &&
                dayInfo.specialLeaveType == null
              ) {
                val annualWorkDates =
                  remember(dayInfo.date, annualLeaveRangeDays, settings, overrideMap, customShiftMap, userCustomPatterns) {
                    LeaveCalculator.resolveWorkdayLeaveDates(
                      startDate = dayInfo.date,
                      daysCount = annualLeaveRangeDays,
                      isWorkingDay = isWorkingDay,
                    )
                  }
                val annualSpanEnd = annualWorkDates.lastOrNull() ?: dayInfo.date
                val annualSkippedOff =
                  if (annualWorkDates.isNotEmpty()) {
                    (dayInfo.date.daysUntil(annualSpanEnd) + 1 - annualWorkDates.size).coerceAtLeast(0)
                  } else {
                    0
                  }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth().testTag("annual_leave_range_card"),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "Rentang Cuti Tahunan (Otomatis Langkahi Off)",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      IconButton(
                        onClick = { annualLeaveRangeDays = (annualLeaveRangeDays - 1).coerceAtLeast(1) },
                        modifier = Modifier.size(48.dp).testTag("annual_leave_range_minus"),
                      ) {
                        Icon(Icons.Default.Remove, contentDescription = "Kurangi hari cuti")
                      }
                      Text(
                        text = "$annualLeaveRangeDays hari kerja",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                      )
                      IconButton(
                        onClick = { annualLeaveRangeDays = (annualLeaveRangeDays + 1).coerceAtMost(14) },
                        modifier = Modifier.size(48.dp).testTag("annual_leave_range_plus"),
                      ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah hari cuti")
                      }
                    }
                    if (annualLeaveRangeDays > 1 && annualWorkDates.isNotEmpty()) {
                      val previewDates = annualWorkDates.joinToString(", ") { it.formatIndonesianShort() }
                      Text(
                        text =
                          if (annualSkippedOff > 0) "Tanggal aktif: $previewDates ($annualSkippedOff hari Off dilangkahi)"
                          else "Tanggal aktif: $previewDates",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Button(
                        onClick = {
                          onApplyLeaveRange(dayInfo.date, annualLeaveRangeDays, null)
                          onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("apply_annual_leave_range_button"),
                      ) {
                        Text(
                          "Terapkan $annualLeaveRangeDays Hari Kerja (Langkahi Off)",
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }
              }

              Text(
                text = "Cuti Khusus Sesuai Aturan (tidak potong kuota tahunan):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                SpecialLeaveType.entries.forEach { specialType ->
                  val selected =
                    (dayInfo.attended == false && dayInfo.specialLeaveType == specialType) ||
                      (showSpecialLeaveRangePrompt && selectedRangeSpecialLeave == specialType)
                  FilterChip(
                    selected = selected,
                    enabled = dayInfo.isWorkingShift,
                    onClick = {
                      if (specialType.defaultDays <= 1) {
                        showSpecialLeaveRangePrompt = false
                        selectedRangeSpecialLeave = specialType
                        onConfirmAttendance(false, AbsenceReason.CUTI, null, null, null, specialType)
                      } else {
                        selectedRangeSpecialLeave = specialType
                        showSpecialLeaveRangePrompt = true
                      }
                    },
                    label = { Text(specialType.shortLabelId) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                      ),
                    modifier = Modifier.testTag("special_leave_chip_${specialType.name.lowercase()}"),
                  )
                }
              }

              val promptType = selectedRangeSpecialLeave
              if (dayInfo.isWorkingShift &&
                showSpecialLeaveRangePrompt &&
                promptType != null &&
                promptType.defaultDays > 1
              ) {
                val specialWorkDates =
                  remember(dayInfo.date, promptType, settings, overrideMap, customShiftMap, userCustomPatterns) {
                    LeaveCalculator.resolveWorkdayLeaveDates(
                      startDate = dayInfo.date,
                      daysCount = promptType.defaultDays,
                      isWorkingDay = isWorkingDay,
                    )
                  }
                val specialSpanEnd = specialWorkDates.lastOrNull() ?: dayInfo.date
                val specialSkippedOff =
                  if (specialWorkDates.isNotEmpty()) {
                    (dayInfo.date.daysUntil(specialSpanEnd) + 1 - specialWorkDates.size).coerceAtLeast(0)
                  } else {
                    0
                  }
                val activeDatesText = specialWorkDates.joinToString(", ") { it.formatIndonesianShort() }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                  modifier = Modifier.fillMaxWidth().testTag("special_leave_range_card"),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "${promptType.labelId} (${promptType.defaultDays} Hari Kerja)",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text =
                        if (specialSkippedOff > 0) {
                          "Diterapkan pada: $activeDatesText • Melewati $specialSkippedOff hari Off."
                        } else {
                          "Diterapkan pada: $activeDatesText."
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.testTag("special_leave_range_preview"),
                    )
                    Button(
                      onClick = {
                        showSpecialLeaveRangePrompt = false
                        onApplyLeaveRange(dayInfo.date, promptType.defaultDays, promptType)
                        onDismiss()
                      },
                      modifier = Modifier.fillMaxWidth().testTag("apply_special_leave_range_button"),
                    ) {
                      Text(
                        "Terapkan ${promptType.defaultDays} Hari Kerja (Langkahi Off)",
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    OutlinedButton(
                      onClick = {
                        showSpecialLeaveRangePrompt = false
                        onConfirmAttendance(false, AbsenceReason.CUTI, null, null, null, promptType)
                      },
                      modifier = Modifier.fillMaxWidth().testTag("apply_special_leave_single_button"),
                    ) {
                      Text("1 Hari Ini Saja")
                    }
                  }
                }
              }
            }
          }

          if (dayInfo.attended != null) {
            TextButton(
              onClick = {
                showAbsenceReasons = false
                onClearAttendance()
              }
            ) {
              Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Reset Konfirmasi Kehadiran")
            }
          }
        }
      }

      HorizontalDivider()

      // Manual OT Section (Always available on Pagi, Sore, Malam, and OFF)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Catatan Lembur (OT Manual)",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text =
                if (dayInfo.manualOtCount == 0) "Belum ada catatan OT pada tanggal ini"
                else "${dayInfo.manualOtCount} catatan • Total ${formatDurationMinutes(dayInfo.manualOtTotalMinutes)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
            onClick = {
              editingManualOt = null
              showManualOtDialog = true
            },
            modifier = Modifier.testTag("add_manual_ot_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Tambah OT")
          }
        }

        if ((isShift62 || isShift52) && dayInfo.manualOtCount > 0 && dayInfo.attended != true) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            modifier =
              Modifier.fillMaxWidth()
                .testTag(if (isShift62) "shift62_unconfirmed_ot_banner" else "shift52_unconfirmed_ot_banner"),
          ) {
            Text(
              text =
                "Kehadiran tanggal ini belum dikonfirmasi Hadir — OT tersimpan tetapi belum dihitung pada menu Laporan sampai Anda menekan \"Ya (Hadir)\".",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        if (dayInfo.effectiveShift == ShiftType.MALAM && isShift62) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = shiftColors.malamBg.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text =
                "Shift Malam berakhir pukul ${formatMinutesAsClock(settings.shift62MalamEndMinutes)} hari berikutnya. Tambah OT otomatis menyarankan mulai ${formatMinutesAsClock(settings.shift62MalamEndMinutes)} pada tanggal selesai shift.",
              style = MaterialTheme.typography.bodySmall,
              color = shiftColors.malamOnBg,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        dayInfo.manualOtEntries.forEach { computed ->
          val entry = computed.entity
          val startD = ShiftDate.parseIso(entry.otStartDateIso) ?: dayInfo.date
          val endD = ShiftDate.parseIso(entry.endDateIso) ?: startD
          val statusContainer =
            when (computed.approvalStatus) {
              OtApprovalStatus.APPROVED -> shiftColors.pagiBg
              OtApprovalStatus.PENDING -> shiftColors.holidayGradEnd
              OtApprovalStatus.REJECTED -> shiftColors.offBg
            }
          val statusContent =
            when (computed.approvalStatus) {
              OtApprovalStatus.APPROVED -> shiftColors.pagiOnBg
              OtApprovalStatus.PENDING -> shiftColors.holidayText
              OtApprovalStatus.REJECTED -> shiftColors.offOnBg
            }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth().testTag("manual_ot_card_${entry.id}"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                  Text(
                    text = computed.category.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = statusContainer,
                ) {
                  Text(
                    text = computed.approvalStatus.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusContent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    "${startD.formatIndonesianShort()} ${formatMinutesAsClock(entry.startTimeMinutes)} → ${endD.formatIndonesianShort()} ${formatMinutesAsClock(entry.endTimeMinutes)}",
                  style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = formatDurationMinutes(entry.netMinutes),
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              if (entry.breakMinutes > 0) {
                Text(
                  text = "Istirahat tidak dibayar: ${entry.breakMinutes} menit",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              if (entry.reason.isNotBlank()) {
                Text(
                  text = "Alasan: ${entry.reason}",
                  style = MaterialTheme.typography.bodySmall,
                )
              }

              if (settings.showSalaryFeatures) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = computed.formulaDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                  )
                  Text(
                    text = formatRupiah(computed.estimatedPay),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
              ) {
                TextButton(
                  onClick = { editingManualOt = entry },
                  modifier = Modifier.testTag("edit_manual_ot_${entry.id}"),
                ) {
                  Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Edit")
                }
                TextButton(
                  onClick = { pendingDeleteOt = entry },
                  modifier = Modifier.testTag("delete_manual_ot_${entry.id}"),
                ) {
                  Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }

      HorizontalDivider()

      // Shift Override Section
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Pengecualian / Tukar Shift",
            style = MaterialTheme.typography.titleMedium,
          )
          TextButton(
            onClick = { showOverrideEditor = !showOverrideEditor },
            modifier = Modifier.testTag("toggle_override_editor_button"),
          ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (showOverrideEditor) "Tutup" else "Ubah Tanggal Ini")
          }
        }

        AnimatedVisibility(visible = showOverrideEditor || dayInfo.isOverridden) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = overrideNote,
              onValueChange = { overrideNote = it },
              label = { Text("Catatan penyesuaian (opsional)") },
              placeholder = { Text("Misal: Tukar shift dengan Budi") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("override_note_input"),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val visibleStandardShifts =
                ShiftType.entries.filter { shift ->
                  shift != ShiftType.SORE ||
                    isShift62 ||
                    dayInfo.effectiveShift == ShiftType.SORE ||
                    dayInfo.patternShift == ShiftType.SORE
                }
              visibleStandardShifts.forEach { shift ->
                val isSelected = !dayInfo.isCustomShift && dayInfo.effectiveShift == shift
                FilterChip(
                  selected = isSelected,
                  onClick = { onSetOverride(shift, overrideNote) },
                  label = { Text("${shift.shortLabel} (${shift.code})") },
                  modifier = Modifier.testTag("override_shift_${shift.name.lowercase()}"),
                )
              }
              customShiftTypes.filter { it.isEnabled }.forEach { custom ->
                val isSelected = dayInfo.customShift?.cloudId == custom.cloudId
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    val noteToSave = overrideNote.ifBlank { custom.defaultNote }
                    if (overrideNote.isBlank() && custom.defaultNote.isNotBlank()) {
                      overrideNote = custom.defaultNote
                    }
                    onSetCustomOverride(ShiftOverrideCodec.encodeCustom(custom.cloudId), noteToSave)
                  },
                  label = { Text("${custom.name} (${custom.code})") },
                  modifier = Modifier.testTag("override_shift_custom_${custom.cloudId}"),
                )
              }
            }
            if (dayInfo.isOverridden) {
              OutlinedButton(
                onClick = {
                  overrideNote = ""
                  onClearOverride()
                },
                modifier = Modifier.testTag("reset_override_button"),
              ) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                val resetLabel =
                  if (dayInfo.isCustomShiftMode) {
                    dayInfo.userCustomPatternSlot?.timeCategory?.labelId ?: "Off"
                  } else {
                    dayInfo.patternShift.shortLabel
                  }
                Text("Kembalikan ke Pola Utama ($resetLabel)")
              }
            }
          }
        }
      }

      // Schedule Reminder Section
      if (dayInfo.isWorkingShift) {
        HorizontalDivider()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Pengingat Jadwal Shift",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text =
              if (dayInfo.hasReminder) "Pengingat sudah aktif untuk tanggal ini."
              else "Pasang notifikasi pengingat sebelum jam masuk shift:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30 to "30 mnt sblm", 60 to "1 jam sblm", 120 to "2 jam sblm").forEach {
              (mins, label) ->
              OutlinedButton(
                onClick = { onAddReminder(mins) },
                modifier = Modifier.testTag("add_reminder_${mins}_button"),
              ) {
                Icon(
                  Icons.Default.NotificationsActive,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(label)
              }
            }
          }
        }
      }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualOtEditorDialog(
  dayInfo: DayScheduleInfo,
  settings: UserSettings,
  initial: ManualOtLogEntity?,
  customShiftMap: Map<String, CustomShiftTypeEntity>,
  overrideMap: Map<String, ShiftOverrideEntity>,
  holidayMap: Map<String, HolidayEntity>,
  existingLogs: List<ManualOtLogEntity>,
  userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  onSave: (
    id: Long,
    otStartDate: ShiftDate,
    startTimeMinutes: Int,
    endDate: ShiftDate,
    endTimeMinutes: Int,
    breakMinutes: Int,
    reason: String,
    category: OtCategory,
    approvalStatus: OtApprovalStatus,
    manualPayAmount: Long?,
    onError: (String) -> Unit,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val suggestion = remember(dayInfo.date, initial) {
    OtCalculator.suggestedOtDefaultsForDay(dayInfo, settings)
  }

  var otStartDate by remember(initial) {
    mutableStateOf(
      initial?.otStartDateIso?.let { ShiftDate.parseIso(it) } ?: suggestion.otStartDate
    )
  }
  var startTimeMinutes by remember(initial) {
    mutableIntStateOf(initial?.startTimeMinutes ?: suggestion.startTimeMinutes)
  }
  var endDate by remember(initial) {
    mutableStateOf(
      initial?.endDateIso?.let { ShiftDate.parseIso(it) } ?: suggestion.endDate
    )
  }
  var endTimeMinutes by remember(initial) {
    mutableIntStateOf(initial?.endTimeMinutes ?: suggestion.endTimeMinutes)
  }
  var breakText by remember(initial) {
    mutableStateOf((initial?.breakMinutes ?: suggestion.breakMinutes).toString())
  }
  var reason by remember(initial) {
    mutableStateOf(initial?.reason.orEmpty())
  }
  var category by remember(initial) {
    mutableStateOf(
      initial?.let { OtCategory.fromNameOrDefault(it.category) } ?: suggestion.category
    )
  }
  var approvalStatus by remember(initial) {
    mutableStateOf(
      initial?.let { OtApprovalStatus.fromNameOrDefault(it.approvalStatus) }
        ?: OtApprovalStatus.APPROVED
    )
  }
  var manualPayText by remember(initial) {
    mutableStateOf(initial?.manualPayAmount?.takeIf { it > 0L }?.toString().orEmpty())
  }

  var showStartDatePicker by remember { mutableStateOf(false) }
  var showEndDatePicker by remember { mutableStateOf(false) }
  var saveError by remember { mutableStateOf<String?>(null) }

  val breakMinutes = breakText.toIntOrNull()?.coerceIn(0, 720) ?: 0

  val validation =
    remember(
      otStartDate,
      startTimeMinutes,
      endDate,
      endTimeMinutes,
      breakMinutes,
      dayInfo.date,
      initial,
      settings,
      overrideMap,
      holidayMap,
      customShiftMap,
      existingLogs,
      userCustomPatterns,
    ) {
      OtCalculator.validateManualOt(
        otStartDate = otStartDate,
        startTimeMinutes = startTimeMinutes,
        endDate = endDate,
        endTimeMinutes = endTimeMinutes,
        breakMinutes = breakMinutes,
        workDate = dayInfo.date,
        editingId = initial?.id ?: 0L,
        settings = settings,
        overrideMap = overrideMap,
        customShiftMap = customShiftMap,
        existingLogs = existingLogs,
        holidayMap = holidayMap,
        userCustomPatterns = userCustomPatterns,
      )
    }

  if (showStartDatePicker) {
    ShiftDatePickerDialog(
      initialDate = otStartDate,
      title = "Tanggal Mulai OT",
      onDateSelected = { picked ->
        otStartDate = picked
        if (picked > endDate) {
          endDate = picked
        }
        saveError = null
      },
      onDismiss = { showStartDatePicker = false },
    )
  }

  if (showEndDatePicker) {
    ShiftDatePickerDialog(
      initialDate = endDate,
      title = "Tanggal Selesai OT",
      onDateSelected = { picked ->
        endDate = picked
        saveError = null
      },
      onDismiss = { showEndDatePicker = false },
    )
  }

  val tokens = LocalThemeTokens.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.modalBg,
    title = {
      Text(
        text = if (initial == null) "Tambah Catatan OT" else "Edit Catatan OT",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Tgl Kerja Shift: ${dayInfo.date.formatIndonesianShort()} (${dayInfo.effectiveShiftLabel})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(10.dp),
          )
        }

        // Start Date & Start Time
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier =
              Modifier.weight(1.2f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showStartDatePicker = true }
                .testTag("ot_start_date_button"),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "Tgl Mulai OT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                Text(
                  text = otStartDate.formatIndonesianShort(),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  TimePickerDialog(
                    context,
                    { _, h, m ->
                      startTimeMinutes = h * 60 + m
                      saveError = null
                    },
                    startTimeMinutes / 60,
                    startTimeMinutes % 60,
                    true,
                  ).show()
                }
                .testTag("ot_start_time_button"),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "Jam Mulai",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(15.dp))
                Text(
                  text = formatMinutesAsClock(startTimeMinutes),
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        // End Date & End Time
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier =
              Modifier.weight(1.2f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showEndDatePicker = true }
                .testTag("ot_end_date_button"),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = if (endDate > otStartDate) "Tgl Selesai (+1h)" else "Tgl Selesai OT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                Text(
                  text = endDate.formatIndonesianShort(),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  TimePickerDialog(
                    context,
                    { _, h, m ->
                      val newEnd = h * 60 + m
                      endTimeMinutes = newEnd
                      if (newEnd <= startTimeMinutes && endDate == otStartDate) {
                        endDate = otStartDate.plusDays(1)
                      }
                      saveError = null
                    },
                    endTimeMinutes / 60,
                    endTimeMinutes % 60,
                    true,
                  ).show()
                }
                .testTag("ot_end_time_button"),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "Jam Selesai",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(15.dp))
                Text(
                  text = formatMinutesAsClock(endTimeMinutes),
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        // Break Duration
        Text(
          text = "Istirahat Tidak Dibayar (menit)",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(0, 30, 60, 90).forEach { mins ->
            FilterChip(
              selected = breakMinutes == mins,
              onClick = { breakText = mins.toString() },
              label = { Text(if (mins == 0) "0 mnt" else "$mins mnt") },
            )
          }
        }
        OutlinedTextField(
          value = breakText,
          onValueChange = { breakText = it.filter { ch -> ch.isDigit() }.take(3) },
          label = { Text("Istirahat (menit)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("ot_break_input"),
        )

        // Category
        Text(
          text = "Kategori OT",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OtCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("ot_category_${cat.name.lowercase()}"),
            )
          }
        }

        // Approval Status
        Text(
          text = "Status Persetujuan",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OtApprovalStatus.entries.forEach { st ->
            FilterChip(
              selected = approvalStatus == st,
              onClick = { approvalStatus = st },
              label = { Text(st.shortLabel, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("ot_status_${st.name.lowercase()}"),
            )
          }
        }

        // Reason
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it.take(180) },
          label = { Text("Alasan / Keterangan OT") },
          placeholder = { Text("Misal: Serah terima / troubleshooting mesin") },
          singleLine = false,
          maxLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("ot_reason_input"),
        )

        // Optional Manual Overtime Pay Override
        OutlinedTextField(
          value = manualPayText,
          onValueChange = { input -> manualPayText = input.filter { ch -> ch.isDigit() }.take(12) },
          label = { Text("Masukkan Jumlah Bayar Overtime (Rp, Opsional)") },
          placeholder = { Text("Kosongkan untuk hitung otomatis PP 35/2021") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("ot_manual_pay_input"),
        )

        // Live Validation & Net Duration Preview
        when (validation) {
          is OtValidationResult.Valid -> {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Durasi OT Bersih",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                Text(
                  text = formatDurationMinutes(validation.netMinutes),
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
          is OtValidationResult.Invalid -> {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = validation.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }

        if (!saveError.isNullOrBlank()) {
          Text(
            text = saveError!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            initial?.id ?: 0L,
            otStartDate,
            startTimeMinutes,
            endDate,
            endTimeMinutes,
            breakMinutes,
            reason.trim(),
            category,
            approvalStatus,
            manualPayText.toLongOrNull()?.takeIf { it > 0L },
          ) { err ->
            saveError = err
          }
        },
        enabled = validation is OtValidationResult.Valid,
        modifier = Modifier.testTag("save_manual_ot_button"),
      ) {
        Text("Simpan OT")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

