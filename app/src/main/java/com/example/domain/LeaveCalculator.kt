package com.example.domain

import com.example.data.local.AttendanceEntity
import com.example.data.local.UserSettings
import com.example.data.model.LeaveReasonCodec
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftYearMonth
import com.example.data.model.SpecialLeaveType

data class SpecialLeaveRecord(
  val date: ShiftDate,
  val type: SpecialLeaveType,
)

data class LeaveSummary(
  val annualBaseQuota: Int = 12,
  val autoAccrualEnabled: Boolean = false,
  val autoAccrualDay: Int = 1,
  val autoAccrualAmount: Int = 1,
  val autoAccrualStartDate: ShiftDate = ShiftDate.today(),
  val autoAccruedDays: Int = 0,
  val autoAccrualEventsCount: Int = 0,
  val totalAnnualQuota: Int = 12,
  val usedAnnualDays: Int = 0,
  val remainingAnnualDays: Int = 12,
  val nextAutoAccrualDate: ShiftDate? = null,
  val accruedTriggerDates: List<ShiftDate> = emptyList(),
  val annualLeaveDates: List<ShiftDate> = emptyList(),
  val specialLeaveRecords: List<SpecialLeaveRecord> = emptyList(),
  val specialLeaveCountByType: Map<SpecialLeaveType, Int> = emptyMap(),
) {
  val totalSpecialLeaveDaysUsed: Int
    get() = specialLeaveRecords.size
}

sealed interface LeaveValidationResult {
  data class Valid(val daysCount: Int) : LeaveValidationResult
  data class Invalid(val reason: String) : LeaveValidationResult
}

/**
 * Pure domain calculator for Annual Leave quota, automatic monthly accruals on the running calendar,
 * used/remaining balance, and statutory Special Leaves (which do not deduct Annual Leave).
 */
object LeaveCalculator {

  private const val MAX_ACCRUAL_MONTHS = 120

  fun resolveWorkdayLeaveDates(
    startDate: ShiftDate,
    daysCount: Int,
    maxScanDays: Int = 365,
    isWorkingDay: (ShiftDate) -> Boolean,
  ): List<ShiftDate> {
    val safeDays = daysCount.coerceIn(1, 90)
    val result = mutableListOf<ShiftDate>()
    val scanLimit = maxScanDays.coerceAtLeast(safeDays)
    for (offset in 0 until scanLimit) {
      val candidate = startDate.plusDays(offset)
      if (isWorkingDay(candidate)) {
        result += candidate
        if (result.size >= safeDays) break
      }
    }
    return result
  }

  fun validateLeaveApplication(
    startDate: ShiftDate,
    daysCount: Int,
    specialLeaveType: SpecialLeaveType?,
    summary: LeaveSummary,
    attendanceMap: Map<String, AttendanceEntity>,
    isEnglish: Boolean = false,
    isWorkingDay: ((ShiftDate) -> Boolean)? = null,
    allowOverwriteStartDate: Boolean = false,
  ): LeaveValidationResult {
    if (daysCount < 1 || daysCount > 90) {
      val msg =
        if (isEnglish) "Leave duration must be between 1 and 90 days."
        else "Durasi cuti harus antara 1 sampai 90 hari."
      return LeaveValidationResult.Invalid(msg)
    }

    val annualSet = summary.annualLeaveDates.toSet()
    val effectiveRemainingAnnual =
      if (allowOverwriteStartDate && startDate in annualSet) summary.remainingAnnualDays + 1
      else summary.remainingAnnualDays

    if (specialLeaveType != null) {
      if (specialLeaveType != SpecialLeaveType.IBADAH_KEAGAMAAN &&
        daysCount > specialLeaveType.defaultDays
      ) {
        val label = specialLeaveType.label(isEnglish)
        val msg =
          if (isEnglish) {
            "$label cannot exceed its statutory limit of ${specialLeaveType.defaultDays} days."
          } else {
            "$label tidak boleh melebihi batas hak sesuai aturan (${specialLeaveType.defaultDays} hari)."
          }
        return LeaveValidationResult.Invalid(msg)
      }
    } else {
      if (daysCount > effectiveRemainingAnnual) {
        val rem = effectiveRemainingAnnual.coerceAtLeast(0)
        val msg =
          if (isEnglish) {
            "Requested $daysCount day(s) exceeds remaining Annual Leave quota ($rem day(s))."
          } else {
            "Pengajuan $daysCount hari melebihi sisa kuota Cuti Tahunan ($rem hari tersedia)."
          }
        return LeaveValidationResult.Invalid(msg)
      }
    }

    val targetDates =
      if (isWorkingDay != null) {
        val resolved = resolveWorkdayLeaveDates(startDate, daysCount, isWorkingDay = isWorkingDay)
        if (resolved.size < daysCount) {
          val msg =
            if (isEnglish) {
              "Not enough active working days found starting ${startDate.formatShort(com.example.data.model.AppLanguage.ENGLISH)} to apply $daysCount day(s) of leave."
            } else {
              "Hari kerja aktif tidak mencukupi mulai ${startDate.formatIndonesianShort()} untuk menandai $daysCount hari cuti."
            }
          return LeaveValidationResult.Invalid(msg)
        }
        resolved
      } else {
        (0 until daysCount).map { startDate.plusDays(it) }
      }

    val specialByDate = summary.specialLeaveRecords.associateBy { it.date }
    val conflicts = mutableListOf<String>()

    for (d in targetDates) {
      val iso = d.toIsoString()
      val existingAttendance = attendanceMap[iso]
      if (allowOverwriteStartDate && d == startDate && existingAttendance?.attended != true) {
        continue
      }
      val existingSpecial = specialByDate[d]
      val conflictLabel =
        when {
          existingSpecial != null -> existingSpecial.type.shortLabel(isEnglish)
          d in annualSet -> if (isEnglish) "Annual Leave" else "Cuti Tahunan"
          existingAttendance != null -> {
            val sp = LeaveReasonCodec.parseSpecialLeaveType(existingAttendance.absenceReason)
            when {
              existingAttendance.attended -> if (isEnglish) "Work Attendance" else "Kehadiran Kerja"
              sp != null -> sp.shortLabel(isEnglish)
              LeaveReasonCodec.isAnnualLeave(existingAttendance.absenceReason) ->
                if (isEnglish) "Annual Leave" else "Cuti Tahunan"
              else -> if (isEnglish) "Absence Log" else "Catatan Izin/Sakit"
            }
          }
          else -> null
        }
      if (conflictLabel != null) {
        conflicts += "${d.formatIndonesianShort()} ($conflictLabel)"
      }
    }

    if (conflicts.isNotEmpty()) {
      val listed = conflicts.take(3).joinToString(", ")
      val extra = if (conflicts.size > 3) " (+${conflicts.size - 3})" else ""
      val msg =
        if (isEnglish) {
          "Date overlap detected on: $listed$extra. Choose other dates or clear existing leave/attendance first."
        } else {
          "Terjadi tumpang tindih jadwal pada tanggal: $listed$extra. Pilih rentang lain atau hapus catatan cuti/kehadiran yang sudah ada."
        }
      return LeaveValidationResult.Invalid(msg)
    }

    return LeaveValidationResult.Valid(daysCount)
  }

  fun calculate(
    settings: UserSettings,
    attendanceMap: Map<String, AttendanceEntity>,
    today: ShiftDate = ShiftDate.today(),
  ): LeaveSummary {
    val baseQuota = settings.annualLeaveBaseQuota.coerceAtLeast(0)
    val accrualDay = settings.monthlyLeaveAccrualDay.coerceIn(1, 31)
    val accrualAmount = settings.monthlyLeaveAccrualAmount.coerceIn(1, 30)
    val startDate = settings.monthlyLeaveAccrualStartDate

    val triggerDates =
      if (settings.monthlyLeaveAccrualEnabled) {
        computeAccruedDates(
          startDate = startDate,
          accrualDayOfMonth = accrualDay,
          today = today,
        )
      } else {
        emptyList()
      }

    val autoAccruedDays = triggerDates.size * accrualAmount
    val totalAnnualQuota = baseQuota + autoAccruedDays

    val annualDates = mutableListOf<ShiftDate>()
    val specialRecords = mutableListOf<SpecialLeaveRecord>()
    val specialCounts = mutableMapOf<SpecialLeaveType, Int>()

    attendanceMap.values.forEach { entry ->
      if (!entry.attended) {
        val parsedDate = ShiftDate.parseIso(entry.dateIso) ?: return@forEach
        val specialType = LeaveReasonCodec.parseSpecialLeaveType(entry.absenceReason)
        if (specialType != null) {
          specialRecords += SpecialLeaveRecord(parsedDate, specialType)
          specialCounts[specialType] = (specialCounts[specialType] ?: 0) + 1
        } else if (LeaveReasonCodec.isAnnualLeave(entry.absenceReason)) {
          annualDates += parsedDate
        }
      }
    }

    val sortedAnnualDates = annualDates.sorted()
    val sortedSpecialRecords = specialRecords.sortedByDescending { it.date }
    val usedAnnual = sortedAnnualDates.size
    val remainingAnnual = totalAnnualQuota - usedAnnual

    val nextAccrualDate =
      if (settings.monthlyLeaveAccrualEnabled) {
        computeNextAccrualDate(
          startDate = startDate,
          accrualDayOfMonth = accrualDay,
          today = today,
        )
      } else {
        null
      }

    return LeaveSummary(
      annualBaseQuota = baseQuota,
      autoAccrualEnabled = settings.monthlyLeaveAccrualEnabled,
      autoAccrualDay = accrualDay,
      autoAccrualAmount = accrualAmount,
      autoAccrualStartDate = startDate,
      autoAccruedDays = autoAccruedDays,
      autoAccrualEventsCount = triggerDates.size,
      totalAnnualQuota = totalAnnualQuota,
      usedAnnualDays = usedAnnual,
      remainingAnnualDays = remainingAnnual,
      nextAutoAccrualDate = nextAccrualDate,
      accruedTriggerDates = triggerDates,
      annualLeaveDates = sortedAnnualDates,
      specialLeaveRecords = sortedSpecialRecords,
      specialLeaveCountByType = specialCounts,
    )
  }

  fun computeAccruedDates(
    startDate: ShiftDate,
    accrualDayOfMonth: Int,
    today: ShiftDate,
  ): List<ShiftDate> {
    if (startDate > today) return emptyList()
    val safeDay = accrualDayOfMonth.coerceIn(1, 31)
    val startYm = startDate.toYearMonth()
    val endYm = today.toYearMonth()
    val totalMonthSpan =
      ((endYm.year - startYm.year) * 12 + (endYm.month - startYm.month)).coerceIn(0, MAX_ACCRUAL_MONTHS)

    val result = mutableListOf<ShiftDate>()
    for (offset in 0..totalMonthSpan) {
      val ym = startYm.plusMonths(offset)
      val triggerDay = safeDay.coerceAtMost(ym.lengthOfMonth())
      val triggerDate = ym.atDay(triggerDay)
      if (triggerDate >= startDate && triggerDate <= today) {
        result += triggerDate
      }
    }
    return result
  }

  fun computeNextAccrualDate(
    startDate: ShiftDate,
    accrualDayOfMonth: Int,
    today: ShiftDate,
  ): ShiftDate {
    val safeDay = accrualDayOfMonth.coerceIn(1, 31)
    val anchor = if (startDate > today) startDate else today
    var ym: ShiftYearMonth = anchor.toYearMonth()
    repeat(3) {
      val candidate = ym.atDay(safeDay.coerceAtMost(ym.lengthOfMonth()))
      if (candidate > today && candidate >= startDate) {
        return candidate
      }
      ym = ym.plusMonths(1)
    }
    return ym.atDay(safeDay.coerceAtMost(ym.lengthOfMonth()))
  }
}
