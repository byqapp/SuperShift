package com.example

import com.example.data.local.AttendanceEntity
import com.example.data.local.UserSettings
import com.example.data.model.AbsenceReason
import com.example.data.model.LeaveReasonCodec
import com.example.data.model.ShiftDate
import com.example.data.model.SpecialLeaveType
import com.example.domain.LeaveCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveCalculatorTest {

  private fun baseSettings(
    baseQuota: Int = 12,
    autoEnabled: Boolean = false,
    accrualDay: Int = 1,
    accrualAmount: Int = 1,
    startDate: ShiftDate = ShiftDate(2026, 1, 1),
  ) =
    UserSettings(
      rotationStartDate = startDate,
      scheduleHorizon = com.example.data.model.ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_000_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = com.example.data.model.ThemePreferenceMode.DARK,
      userName = "Test",
      userAge = "28",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Test",
      annualLeaveBaseQuota = baseQuota,
      monthlyLeaveAccrualEnabled = autoEnabled,
      monthlyLeaveAccrualDay = accrualDay,
      monthlyLeaveAccrualAmount = accrualAmount,
      monthlyLeaveAccrualStartDate = startDate,
    )

  @Test
  fun annualLeaveQuota_andMonthlyAutoAccrual_clampShortMonthsAndExcludeFutureTriggers() {
    // Setting tanggal 31 setiap bulan dimulai 15 Jan 2026, dievaluasi per 31 Mar 2026:
    // Jan 31 (trigger), Feb 28 (clamped from 31!), Mar 31 (trigger) -> 3 triggers
    val settings =
      baseSettings(
        baseQuota = 12,
        autoEnabled = true,
        accrualDay = 31,
        accrualAmount = 1,
        startDate = ShiftDate(2026, 1, 15),
      )

    val summary =
      LeaveCalculator.calculate(
        settings = settings,
        attendanceMap = emptyMap(),
        today = ShiftDate(2026, 3, 31),
      )

    assertEquals(
      listOf(ShiftDate(2026, 1, 31), ShiftDate(2026, 2, 28), ShiftDate(2026, 3, 31)),
      summary.accruedTriggerDates,
    )
    assertEquals(3, summary.autoAccrualEventsCount)
    assertEquals(3, summary.autoAccruedDays)
    assertEquals(15, summary.totalAnnualQuota)
    assertEquals(0, summary.usedAnnualDays)
    assertEquals(15, summary.remainingAnnualDays)
    assertEquals(ShiftDate(2026, 4, 30), summary.nextAutoAccrualDate)
  }

  @Test
  fun leapYearFebruary_clampsDay31ToFeb29() {
    val triggers =
      LeaveCalculator.computeAccruedDates(
        startDate = ShiftDate(2024, 1, 1),
        accrualDayOfMonth = 31,
        today = ShiftDate(2024, 3, 1),
      )

    assertEquals(listOf(ShiftDate(2024, 1, 31), ShiftDate(2024, 2, 29)), triggers)
  }

  @Test
  fun specialLeaves_doNotDeductAnnualQuota_andAllowUsageAnytime() {
    val settings = baseSettings(baseQuota = 12, autoEnabled = false)

    val attendance =
      mapOf(
        // 2 hari cuti tahunan
        "2026-05-04" to AttendanceEntity("2026-05-04", attended = false, absenceReason = AbsenceReason.CUTI.name),
        "2026-05-05" to AttendanceEntity("2026-05-05", attended = false, absenceReason = AbsenceReason.CUTI.name),
        // 3 hari cuti menikah (Cuti Khusus)
        "2026-06-01" to
          AttendanceEntity(
            dateIso = "2026-06-01",
            attended = false,
            absenceReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.MENIKAH),
          ),
        "2026-06-02" to
          AttendanceEntity(
            dateIso = "2026-06-02",
            attended = false,
            absenceReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.MENIKAH),
          ),
        "2026-06-03" to
          AttendanceEntity(
            dateIso = "2026-06-03",
            attended = false,
            absenceReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.MENIKAH),
          ),
        // 2 hari cuti orang tua meninggal (Cuti Khusus)
        "2026-08-10" to
          AttendanceEntity(
            dateIso = "2026-08-10",
            attended = false,
            absenceReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.KELUARGA_INTI_MENINGGAL),
          ),
        "2026-08-11" to
          AttendanceEntity(
            dateIso = "2026-08-11",
            attended = false,
            absenceReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.KELUARGA_INTI_MENINGGAL),
          ),
        // Sakit & attended=true tidak dihitung ke kuota cuti
        "2026-09-01" to AttendanceEntity("2026-09-01", attended = false, absenceReason = AbsenceReason.SAKIT.name),
        "2026-09-02" to AttendanceEntity("2026-09-02", attended = true, absenceReason = AbsenceReason.CUTI.name),
      )

    val summary = LeaveCalculator.calculate(settings, attendance, today = ShiftDate(2026, 9, 10))

    assertEquals(12, summary.totalAnnualQuota)
    assertEquals(2, summary.usedAnnualDays)
    assertEquals(10, summary.remainingAnnualDays)
    assertEquals(5, summary.totalSpecialLeaveDaysUsed)
    assertEquals(3, summary.specialLeaveCountByType[SpecialLeaveType.MENIKAH])
    assertEquals(2, summary.specialLeaveCountByType[SpecialLeaveType.KELUARGA_INTI_MENINGGAL])
    assertNull(summary.nextAutoAccrualDate)
  }

  @Test
  fun leaveReasonCodec_resolvesPaidAbsenceAndLabelsCorrectly() {
    val encodedSpecial = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.KELUARGA_INTI_MENINGGAL)
    assertTrue(LeaveReasonCodec.isSpecialLeave(encodedSpecial))
    assertEquals(SpecialLeaveType.KELUARGA_INTI_MENINGGAL, LeaveReasonCodec.parseSpecialLeaveType(encodedSpecial))
    assertEquals(AbsenceReason.CUTI, AbsenceReason.fromNameOrNull(encodedSpecial))
    assertTrue(AbsenceReason.fromNameOrNull(encodedSpecial)?.isPaid == true)
    assertEquals("Cuti Orang Tua / Keluarga Inti Meninggal", LeaveReasonCodec.displayLabel(encodedSpecial, false))
    assertEquals("Bereavement (Parents / Immediate Family)", LeaveReasonCodec.displayLabel(encodedSpecial, true))
    assertEquals("Cuti Tahunan", LeaveReasonCodec.displayLabel(AbsenceReason.CUTI.name, false))
    assertEquals("Annual Leave", LeaveReasonCodec.displayLabel(AbsenceReason.CUTI.name, true))
  }

  @Test
  fun validateLeaveApplication_detectsDateOverlapAndLogicErrors() {
    val settings = baseSettings(baseQuota = 2, autoEnabled = false)
    val existingAttendance =
      mapOf(
        "2026-06-02" to
          AttendanceEntity(
            dateIso = "2026-06-02",
            attended = false,
            absenceReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.MENIKAH),
          ),
        "2026-06-10" to AttendanceEntity("2026-06-10", attended = false, absenceReason = AbsenceReason.CUTI.name),
      )
    val summary = LeaveCalculator.calculate(settings, existingAttendance, today = ShiftDate(2026, 5, 1))
    assertEquals(1, summary.remainingAnnualDays)

    // 1. Overlap across range (2026-06-01..2026-06-03 overlaps 2026-06-02)
    val overlapResult =
      com.example.domain.LeaveCalculator.validateLeaveApplication(
        startDate = ShiftDate(2026, 6, 1),
        daysCount = 3,
        specialLeaveType = SpecialLeaveType.MENIKAH,
        summary = summary,
        attendanceMap = existingAttendance,
        isEnglish = false,
      )
    assertTrue(overlapResult is com.example.domain.LeaveValidationResult.Invalid)
    assertTrue((overlapResult as com.example.domain.LeaveValidationResult.Invalid).reason.contains("tumpang tindih", ignoreCase = true))

    // 2. Exceeding fixed statutory max days (MENIKAH max = 3)
    val exceedStatutory =
      LeaveCalculator.validateLeaveApplication(
        startDate = ShiftDate(2026, 7, 1),
        daysCount = 4,
        specialLeaveType = SpecialLeaveType.MENIKAH,
        summary = summary,
        attendanceMap = existingAttendance,
        isEnglish = false,
      )
    assertTrue(exceedStatutory is com.example.domain.LeaveValidationResult.Invalid)
    assertTrue((exceedStatutory as com.example.domain.LeaveValidationResult.Invalid).reason.contains("(3 hari)"))

    // 3. Annual leave exceeding remaining quota (remaining = 1, requesting 2)
    val exceedAnnual =
      LeaveCalculator.validateLeaveApplication(
        startDate = ShiftDate(2026, 7, 10),
        daysCount = 2,
        specialLeaveType = null,
        summary = summary,
        attendanceMap = existingAttendance,
        isEnglish = false,
      )
    assertTrue(exceedAnnual is com.example.domain.LeaveValidationResult.Invalid)
    assertTrue((exceedAnnual as com.example.domain.LeaveValidationResult.Invalid).reason.contains("melebihi sisa"))

    // 4. IBADAH_KEAGAMAAN allows multi-day range without statutory fixed-day rejection
    val ibadahValid =
      LeaveCalculator.validateLeaveApplication(
        startDate = ShiftDate(2026, 8, 1),
        daysCount = 5,
        specialLeaveType = SpecialLeaveType.IBADAH_KEAGAMAAN,
        summary = summary,
        attendanceMap = existingAttendance,
        isEnglish = false,
      )
    assertTrue(ibadahValid is com.example.domain.LeaveValidationResult.Valid)
    assertEquals(5, (ibadahValid as com.example.domain.LeaveValidationResult.Valid).daysCount)
  }
}
