package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AllowanceDao
import com.example.data.local.AllowanceEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomShiftTypeDao
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtDao
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.ShiftDao
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AbsenceReason
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DeveloperConfig
import com.example.data.model.OtApprovalStatus
import com.example.data.model.OtCategory
import com.example.data.model.OtLegalBasis
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtValidationResult
import com.example.data.model.OtWageComponentMode
import com.example.data.model.OvertimeRuleType
import com.example.data.model.ScheduleHorizon
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftHoursMode
import com.example.data.model.ShiftOverrideCodec
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.SpecialLeaveType
import com.example.data.model.LeaveReasonCodec
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.WorkTimePattern
import com.example.data.remote.HolidayApiClient
import com.example.data.repository.ShiftRepository
import com.example.domain.LeaveCalculator
import com.example.domain.OtCalculator
import com.example.export.ExcelReportGenerator
import com.example.ui.i18n.DailyWisdomProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShiftCalculationTest {

  private fun defaultSettings(
    startDate: ShiftDate = ShiftDate(2026, 5, 1),
    basicSalary: Long = 5_190_000L,
    cutoffDay: Int = 1,
    bpjsKes: Boolean = false,
    bpjsJht: Boolean = false,
    bpjsJp: Boolean = false,
    pph21: Boolean = false,
  ) =
    UserSettings(
      rotationStartDate = startDate,
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = basicSalary,
      payrollCutoffDay = cutoffDay,
      enableBpjsKesehatan = bpjsKes,
      enableBpjsJht = bpjsJht,
      enableBpjsJp = bpjsJp,
      enablePph21 = pph21,
      themeMode = ThemePreferenceMode.AUTO_SYSTEM,
      userName = "Rezki",
      userAge = "28",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Test",
    )

  @Test
  fun rotationCycle_follows2Pagi2Malam2OffFromStartDate() {
    val start = ShiftDate(2026, 5, 1)
    assertEquals(ShiftType.PAGI, ShiftRepository.calculatePatternShift(start, start))
    assertEquals(ShiftType.PAGI, ShiftRepository.calculatePatternShift(start, start.plusDays(1)))
    assertEquals(ShiftType.MALAM, ShiftRepository.calculatePatternShift(start, start.plusDays(2)))
    assertEquals(ShiftType.MALAM, ShiftRepository.calculatePatternShift(start, start.plusDays(3)))
    assertEquals(ShiftType.OFF, ShiftRepository.calculatePatternShift(start, start.plusDays(4)))
    assertEquals(ShiftType.OFF, ShiftRepository.calculatePatternShift(start, start.plusDays(5)))
    assertEquals(ShiftType.PAGI, ShiftRepository.calculatePatternShift(start, start.plusDays(6)))
    assertEquals(ShiftType.OFF, ShiftRepository.calculatePatternShift(start, start.plusDays(-1)))
  }

  @Test
  fun holidayDateNormalization_handlesSingleDigitMonthAndDay() {
    val normalized = HolidayApiClient.normalizeDateIso("2026-1-5")
    assertEquals("2026-01-05", normalized?.toIsoString())
  }

  @Test
  fun horizonBoundary_onlyIncludesSelectedMonthsAndExcludesFourthMonth() {
    val repo = createTestRepository()
    val settings = defaultSettings(startDate = ShiftDate(2026, 11, 1))
    val holidays =
      mapOf(
        "2027-02-06" to HolidayEntity("2027-02-06", 2027, "Imlek 2578", true, false, false)
      )

    val month1Day = repo.buildDayScheduleInfo(ShiftDate(2026, 11, 1), settings, emptyMap(), emptyMap(), holidays, emptySet())
    val month3End = repo.buildDayScheduleInfo(ShiftDate(2027, 1, 31), settings, emptyMap(), emptyMap(), holidays, emptySet())
    val month4Day = repo.buildDayScheduleInfo(ShiftDate(2027, 2, 6), settings, emptyMap(), emptyMap(), holidays, emptySet())

    assertTrue(month1Day.isWithinHorizon)
    assertTrue(month3End.isWithinHorizon)
    assertFalse(month4Day.isWithinHorizon)
    assertFalse(month4Day.isHolidayWorkOvertime)
  }

  @Test
  fun monthlyReport_calculatesAutomaticKemnakerAllowancesBpjsAndCutoff() {
    val repo = createTestRepository()
    val settings =
      defaultSettings(
        startDate = ShiftDate(2026, 5, 1),
        basicSalary = 4_190_000L, // + 1,000,000 fixed = 5,190,000 -> 30,000/jam exact
        cutoffDay = 20, // Nov 2026 -> 21 Oct .. 20 Nov; May 2026 -> 21 Apr .. 20 May
        bpjsKes = true, // 1% of 5.19M = 51,900
        bpjsJht = true, // 2% of 5.19M = 103,800
        bpjsJp = true, // 1% of 5.19M = 51,900
        pph21 = true,
      )

    val allowances =
      listOf(
        AllowanceEntity(1L, "Tunjangan Jabatan", 1_000_000L, AllowancePaymentType.MONTHLY_FIXED.name),
        AllowanceEntity(2L, "Uang Makan", 50_000L, AllowancePaymentType.PER_ATTENDANCE_DAY.name),
      )

    val holidays =
      mapOf(
        "2026-05-01" to HolidayEntity("2026-05-01", 2026, "Hari Buruh Internasional", true, false, false)
      )
    val attendance =
      mapOf(
        "2026-05-01" to AttendanceEntity("2026-05-01", attended = true),
        "2026-05-02" to AttendanceEntity("2026-05-02", attended = true),
        "2026-05-03" to AttendanceEntity("2026-05-03", attended = false, absenceReason = AbsenceReason.UNPAID.name),
      )

    val report =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 5),
        settings = settings,
        allowancesList = allowances,
        overrideMap = emptyMap(),
        attendanceMap = attendance,
        holidayMap = holidays,
        today = ShiftDate(2026, 5, 20),
      )

    assertFalse(report.isFutureMonth)
    assertEquals(ShiftDate(2026, 4, 21), report.periodStartDate)
    assertEquals(ShiftDate(2026, 5, 20), report.periodEndDate)
    assertEquals(2, report.confirmedPresentDays)
    assertEquals(1_000_000L, report.fixedMonthlyAllowance)
    assertEquals(100_000L, report.attendanceAllowanceTotal) // 2 days * 50,000
    assertEquals(1_100_000L, report.totalAllowance)

    val hourlyWage = 5_190_000.0 / 173.0 // 30,000.0
    assertEquals((7.5 * hourlyWage).roundToLong(), report.normalOvertimePay) // 225,000
    assertEquals((31.0 * hourlyWage).roundToLong(), report.holidayOvertimePay) // 930,000

    assertEquals(51_900L, report.bpjsKesehatanDeduction)
    assertEquals(103_800L, report.bpjsJhtDeduction)
    assertEquals(51_900L, report.bpjsJpDeduction)
    assertTrue(report.pph21Deduction > 0L)

    // Future cut-off period (starts 21 May > today 20 May)
    val futureReport =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = settings,
        allowancesList = allowances,
        overrideMap = emptyMap(),
        attendanceMap = attendance,
        holidayMap = holidays,
        today = ShiftDate(2026, 5, 20),
      )
    assertTrue(futureReport.isFutureMonth)
  }

  @Test
  fun offDayAttendance_automaticallyCountsAsOvertimeAndGeneratesPdf() {
    val repo = createTestRepository()
    val settings =
      defaultSettings(
        startDate = ShiftDate(2026, 5, 1), // 2026-05-05 & 2026-05-06 are OFF days
        basicSalary = 5_190_000L, // 30,000/jam exact
        cutoffDay = 1,
      )
    val allowances =
      listOf(
        AllowanceEntity(1L, "Uang Makan", 50_000L, AllowancePaymentType.PER_ATTENDANCE_DAY.name),
      )
    val attendance =
      mapOf(
        // 07:00–19:00 with 60 min break -> 11 jam = 660 min -> (8*2 + 1*3 + 2*4) = 27x
        "2026-05-05" to
          AttendanceEntity(
            dateIso = "2026-05-05",
            attended = true,
            startTimeMinutes = 7 * 60,
            endTimeMinutes = 19 * 60,
            breakMinutes = 60,
          ),
        // Cross-midnight 19:00–07:00 with 0 min break -> 12 jam = 720 min -> 31x
        "2026-05-06" to
          AttendanceEntity(
            dateIso = "2026-05-06",
            attended = true,
            startTimeMinutes = 19 * 60,
            endTimeMinutes = 7 * 60,
            breakMinutes = 0,
          ),
      )

    val report =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 5),
        settings = settings,
        allowancesList = allowances,
        overrideMap = emptyMap(),
        attendanceMap = attendance,
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 5, 20),
      )

    assertEquals(2, report.confirmedOffOvertimeDays)
    assertEquals(2, report.confirmedPresentDays)
    assertEquals(100_000L, report.attendanceAllowanceTotal) // 2 * 50,000
    assertEquals(0, report.regularHours) // Off day has 0 regular hours
    assertEquals(1380, report.offOvertimeMinutes) // 660 + 720 = 1380 min (23 jam)
    assertEquals(1380, report.totalOvertimeMinutes)
    assertEquals(1380, report.totalWorkedMinutes)

    val hourlyWage = 5_190_000.0 / 173.0 // 30,000.0
    val expectedOffPay = ((27.0 + 31.0) * hourlyWage).roundToLong()
    assertEquals(expectedOffPay, report.offOvertimePay)
    assertEquals(expectedOffPay, report.totalOvertimePay)
    assertTrue(report.dailyRows.any { it.shiftLabel == "Lembur Hari Off" })
    assertEquals(
      "SlipGaji_SuperShift_2026_05.pdf",
      com.example.pdf.ReportPdfGenerator.defaultFileName(report, showSalaryFeatures = true),
    )
    assertEquals(
      "RekapShift_SuperShift_2026_05.pdf",
      com.example.pdf.ReportPdfGenerator.defaultFileName(report, showSalaryFeatures = false),
    )
  }

  @Test
  fun membershipAccess_allFeaturesUnlockedForEveryone_andNoSubscriberBanner() {
    val free = com.example.data.model.MembershipTier.FREE
    val monthly = com.example.data.model.MembershipTier.PREMIUM_MONTHLY
    val lifetime = com.example.data.model.MembershipTier.PREMIUM_LIFETIME

    // Semua fitur kini terbuka gratis untuk semua tier (Free & Premium disembunyikan)
    listOf(free, monthly, lifetime).forEach { tier ->
      assertTrue(com.example.data.model.MembershipAccess.canUseHorizon(tier, ScheduleHorizon.ONE_MONTH))
      assertTrue(com.example.data.model.MembershipAccess.canUseHorizon(tier, ScheduleHorizon.THREE_MONTHS))
      assertTrue(com.example.data.model.MembershipAccess.canUseHorizon(tier, ScheduleHorizon.SIX_MONTHS))
      assertTrue(com.example.data.model.MembershipAccess.canUseHorizon(tier, ScheduleHorizon.TWELVE_MONTHS))
      assertTrue(com.example.data.model.MembershipAccess.canAddMoreAllowances(tier, 10))
      assertTrue(com.example.data.model.MembershipAccess.canExportPdf(tier))
      assertTrue(com.example.data.model.MembershipAccess.canUseCustomCutoff(tier))
      assertTrue(com.example.data.model.MembershipAccess.canUseTaxAndBpjs(tier))
      assertTrue(com.example.data.model.MembershipAccess.canBulkGenerateReminders(tier))
      assertEquals(null, com.example.data.model.MembershipAccess.subscriberThankYouMessage(tier))
      com.example.data.model.AppThemePreset.entries.forEach { preset ->
        assertTrue(com.example.data.model.MembershipAccess.canUseThemePreset(tier, preset))
      }
    }

    // Donor status 4-level progression (15+, 55+, 100+, 150+) & Coin rewards
    assertEquals(
      com.example.data.model.DonorStatus.NONE,
      com.example.data.model.DonorStatus.fromDonation(donationCount = 1, donationCoinsEarned = 14),
    )
    assertEquals(
      com.example.data.model.DonorStatus.SAHABAT_KOPI,
      com.example.data.model.DonorStatus.fromDonation(donationCount = 1, donationCoinsEarned = 15),
    )
    assertEquals(
      com.example.data.model.DonorStatus.MITRA_SETIA,
      com.example.data.model.DonorStatus.fromDonation(donationCount = 2, donationCoinsEarned = 55),
    )
    assertEquals(
      com.example.data.model.DonorStatus.PATRON_UTAMA,
      com.example.data.model.DonorStatus.fromDonation(donationCount = 3, donationCoinsEarned = 100),
    )
    assertEquals(
      com.example.data.model.DonorStatus.LEGENDA_SUPERSHIFT,
      com.example.data.model.DonorStatus.fromDonation(donationCount = 5, donationCoinsEarned = 150),
    )
    assertEquals(5, com.example.data.model.BillingProductIds.coinsForProduct(com.example.data.model.BillingProductIds.DONATE_COFFEE))
    assertEquals(12, com.example.data.model.BillingProductIds.coinsForProduct(com.example.data.model.BillingProductIds.DONATE_MEAL))
    assertEquals(28, com.example.data.model.BillingProductIds.coinsForProduct(com.example.data.model.BillingProductIds.DONATE_CHAMPION))
    assertEquals(10, com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS)
    assertEquals(1, com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN)
    assertEquals(1, com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE)
    assertEquals(1, com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT)
    assertEquals(1, com.example.data.model.CoinCosts.GENERATE_SCHEDULE)

    // Text size options ordering
    assertTrue(
      com.example.data.model.TextScaleOption.SMALL.scaleFactor <
        com.example.data.model.TextScaleOption.MEDIUM.scaleFactor
    )
    assertTrue(
      com.example.data.model.TextScaleOption.MEDIUM.scaleFactor <
        com.example.data.model.TextScaleOption.BIG.scaleFactor
    )
  }

  @Test
  fun customShiftType_developerParameterizedShift_computesScheduleAndOvertimePay() {
    val repo = createTestRepository()
    val settings =
      defaultSettings(
        startDate = ShiftDate(2026, 5, 1),
        basicSalary = 5_190_000L, // 30,000/jam exact
        cutoffDay = 1,
      )
    val customShift =
      CustomShiftTypeEntity(
        cloudId = "shift_mid_10h",
        name = "Shift Middle",
        code = "MD",
        colorCategory = ShiftColorCategory.HOLIDAY.name,
        startHour = 13,
        startMinute = 0,
        endHour = 0,
        endMinute = 0, // 11 jam kotor - 60 mnt istirahat = 10 jam (8j reguler + 2j OT)
        breakMinutes = 60,
        hoursMode = ShiftHoursMode.AUTO_SPLIT.name,
        regularHours = 8.0,
        overtimeHours = 2.0,
        isWorkDay = true,
        overtimeRule = OvertimeRuleType.WORKDAY_KEMNAKER.name,
        defaultNote = "Middle shift kustom",
        isEnabled = true,
      )

    val customMap = mapOf(customShift.cloudId to customShift)
    val overrideMap =
      mapOf(
        "2026-05-05" to
          ShiftOverrideEntity(
            dateIso = "2026-05-05",
            shiftType = ShiftOverrideCodec.encodeCustom("shift_mid_10h"),
            note = "Tugas Middle",
          )
      )
    val attendanceMap =
      mapOf(
        "2026-05-05" to AttendanceEntity(dateIso = "2026-05-05", attended = true),
      )

    val dayInfo =
      repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 5, 5),
        settings = settings,
        overrideMap = overrideMap,
        attendanceMap = attendanceMap,
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 5, 5),
        customShiftMap = customMap,
      )
    assertTrue(dayInfo.isCustomShift)
    assertEquals("MD", dayInfo.effectiveShiftCode)
    assertEquals("Shift Middle", dayInfo.effectiveShiftLabel)
    assertEquals(ShiftColorCategory.HOLIDAY, dayInfo.effectiveColorCategory)

    val report =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 5),
        settings = settings,
        allowancesList = emptyList(),
        overrideMap = overrideMap,
        attendanceMap = attendanceMap,
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 5, 20),
        customShiftMap = customMap,
      )

    assertEquals(1, report.confirmedCustomShiftDays)
    assertEquals(1, report.confirmedPresentDays)
    // 2 jam OT workday = 1.5 + 2.0 = 3.5 * 30,000 = 105,000
    assertEquals(105_000L, report.normalOvertimePay)
    assertEquals(8, report.regularHours)
    assertEquals(120, report.totalOvertimeMinutes)
  }

  @Test
  fun shift62Cycle_8DaysAlwaysStartsPagi1_andMonthYearLeapTransitions() {
    val start = ShiftDate(2024, 2, 27) // Tahun kabisat 2024: Feb 27, 28, 29 -> Mar 1..6
    val settingsPagi1 =
      defaultSettings(startDate = start).copy(
        shiftPatternSystem = ShiftPatternSystem.SHIFT_6_2,
        shift62StartPhase = Shift62StartPhase.PAGI_1,
      )

    val expectedCycle =
      listOf(
        ShiftType.PAGI,  // +0: 2024-02-27 (Pagi 1)
        ShiftType.PAGI,  // +1: 2024-02-28 (Pagi 2)
        ShiftType.SORE,  // +2: 2024-02-29 (kabisat, Sore 1)
        ShiftType.SORE,  // +3: 2024-03-01 (Sore 2)
        ShiftType.MALAM, // +4: 2024-03-02 (Malam 1)
        ShiftType.MALAM, // +5: 2024-03-03 (Malam 2)
        ShiftType.OFF,   // +6: 2024-03-04 (Off 1)
        ShiftType.OFF,   // +7: 2024-03-05 (Off 2)
        ShiftType.PAGI,  // +8: 2024-03-06 (ulang Pagi 1)
      )
    expectedCycle.forEachIndexed { offset, exp ->
      assertEquals("Offset $offset", exp, OtCalculator.calculatePatternShift(settingsPagi1, start.plusDays(offset)))
    }

    // Meskipun preferensi lama tersimpan non-PAGI_1, siklus 6-2 selalu mulai dari Pagi 1 pada rotationStartDate
    Shift62StartPhase.entries.forEach { legacyPhase ->
      val s = settingsPagi1.copy(shift62StartPhase = legacyPhase)
      assertEquals(ShiftType.PAGI, OtCalculator.calculatePatternShift(s, start))
    }

    // Uji lintas pergantian tahun Des 2026 -> Jan 2027 (selalu mulai Pagi 1)
    val yearEnd = ShiftDate(2026, 12, 30)
    val yearSettings =
      defaultSettings(startDate = yearEnd).copy(
        shiftPatternSystem = ShiftPatternSystem.SHIFT_6_2,
        shift62StartPhase = Shift62StartPhase.SORE_1,
      )
    assertEquals(ShiftType.PAGI, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2026, 12, 30)))
    assertEquals(ShiftType.PAGI, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2026, 12, 31)))
    assertEquals(ShiftType.SORE, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 1)))
    assertEquals(ShiftType.SORE, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 2)))
    assertEquals(ShiftType.MALAM, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 3)))
    assertEquals(ShiftType.MALAM, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 4)))
    assertEquals(ShiftType.OFF, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 5)))
    assertEquals(ShiftType.OFF, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 6)))
    assertEquals(ShiftType.PAGI, OtCalculator.calculatePatternShift(yearSettings, ShiftDate(2027, 1, 7)))
  }

  @Test
  fun shift62NightShift_crossesMidnightAndSuggestsNextMorningOt() {
    val repo = createTestRepository()
    val start = ShiftDate(2026, 5, 1) // 1-2 Pagi, 3-4 Sore, 5-6 Malam, 7-8 OFF
    val settings =
      defaultSettings(startDate = start).copy(
        shiftPatternSystem = ShiftPatternSystem.SHIFT_6_2,
        shift62StartPhase = Shift62StartPhase.PAGI_1,
      )

    val malamDay =
      repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 5, 5),
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 5, 10),
      )

    assertEquals(ShiftType.MALAM, malamDay.effectiveShift)
    assertEquals("23:00 – 07:00 (+1 hari)", malamDay.effectiveShiftTimeRange)
    assertEquals(8.0, malamDay.effectiveRegularHours, 0.001)
    assertEquals(0.0, malamDay.effectiveOvertimeHours, 0.001) // Tidak ada OT otomatis di 6-2

    val suggestion = OtCalculator.suggestedOtDefaultsForDay(malamDay, settings)
    // Shift malam tgl 5 Mei selesai tgl 6 Mei pukul 07:00 -> OT mulai 2026-05-06 jam 07:00!
    assertEquals(ShiftDate(2026, 5, 5), suggestion.workDate)
    assertEquals(ShiftDate(2026, 5, 6), suggestion.otStartDate)
    assertEquals(7 * 60, suggestion.startTimeMinutes)
    assertEquals(9 * 60, suggestion.endTimeMinutes)
    assertEquals(OtCategory.WORKDAY, suggestion.category)
  }

  @Test
  fun manualOtValidation_preventsShiftOverlapAndDoubleBooking_andSupportsCrossMidnight() {
    val start = ShiftDate(2026, 5, 1) // 1-2 Pagi (07-15), 3-4 Sore (15-23), 5-6 Malam (23-07), 7-8 OFF
    val settings =
      defaultSettings(startDate = start).copy(
        shiftPatternSystem = ShiftPatternSystem.SHIFT_6_2,
      )

    // 1. OT lintas tengah malam setelah Shift Sore (23:00 tgl 3 Mei -> 02:30 tgl 4 Mei, istirahat 30 mnt = 180 mnt bersih)
    // 4 Mei adalah Shift Sore (15:00-23:00), jadi 23:00..02:30 aman tanpa bentrok!
    val validCrossMidnight =
      OtCalculator.validateManualOt(
        otStartDate = ShiftDate(2026, 5, 3),
        startTimeMinutes = 23 * 60,
        endDate = ShiftDate(2026, 5, 4),
        endTimeMinutes = 2 * 60 + 30,
        breakMinutes = 30,
        workDate = ShiftDate(2026, 5, 3),
        editingId = 0L,
        settings = settings,
        overrideMap = emptyMap(),
        customShiftMap = emptyMap(),
        existingLogs = emptyList(),
      )
    assertTrue(validCrossMidnight is OtValidationResult.Valid)
    assertEquals(180, (validCrossMidnight as OtValidationResult.Valid).netMinutes)

    // 2. OT pada tgl 1 Mei jam 12:00–16:00 harus DITOLAK karena bentrok dengan Shift Pagi (07:00–15:00)
    val clashWithRegular =
      OtCalculator.validateManualOt(
        otStartDate = ShiftDate(2026, 5, 1),
        startTimeMinutes = 12 * 60,
        endDate = ShiftDate(2026, 5, 1),
        endTimeMinutes = 16 * 60,
        breakMinutes = 0,
        workDate = ShiftDate(2026, 5, 1),
        editingId = 0L,
        settings = settings,
        overrideMap = emptyMap(),
        customShiftMap = emptyMap(),
        existingLogs = emptyList(),
      )
    assertTrue(clashWithRegular is OtValidationResult.Invalid)

    // 3. OT baru bentrok dengan catatan OT lain pada jam yang sama
    val existing =
      ManualOtLogEntity(
        id = 10L,
        cloudId = "ot-10",
        workDateIso = "2026-05-01",
        otStartDateIso = "2026-05-01",
        startTimeMinutes = 15 * 60,
        endDateIso = "2026-05-01",
        endTimeMinutes = 17 * 60,
        breakMinutes = 0,
        netMinutes = 120,
        reason = "Closing produksi",
        category = OtCategory.WORKDAY.name,
        approvalStatus = OtApprovalStatus.APPROVED.name,
      )
    val clashWithOtherOt =
      OtCalculator.validateManualOt(
        otStartDate = ShiftDate(2026, 5, 1),
        startTimeMinutes = 16 * 60,
        endDate = ShiftDate(2026, 5, 1),
        endTimeMinutes = 18 * 60,
        breakMinutes = 0,
        workDate = ShiftDate(2026, 5, 1),
        editingId = 0L,
        settings = settings,
        overrideMap = emptyMap(),
        customShiftMap = emptyMap(),
        existingLogs = listOf(existing),
      )
    assertTrue(clashWithOtherOt is OtValidationResult.Invalid)

    // Edit record yg sama (editingId = 10L) diperbolehkan
    val editSelf =
      OtCalculator.validateManualOt(
        otStartDate = ShiftDate(2026, 5, 1),
        startTimeMinutes = 15 * 60,
        endDate = ShiftDate(2026, 5, 1),
        endTimeMinutes = 18 * 60,
        breakMinutes = 0,
        workDate = ShiftDate(2026, 5, 1),
        editingId = 10L,
        settings = settings,
        overrideMap = emptyMap(),
        customShiftMap = emptyMap(),
        existingLogs = listOf(existing),
      )
    assertTrue(editSelf is OtValidationResult.Valid)
    assertEquals(180, (editSelf as OtValidationResult.Valid).netMinutes)
  }

  @Test
  fun shift62Report_multipleOtsSameDayProgressive_categoriesSeparated_editDelete_andExcelExport() =
    runBlocking {
      val repo = createTestRepository()
      val start = ShiftDate(2026, 5, 1)
      // 5,190,000 / 173 = 30,000/jam exact
      val settings =
        defaultSettings(startDate = start, basicSalary = 5_190_000L, cutoffDay = 1).copy(
          shiftPatternSystem = ShiftPatternSystem.SHIFT_6_2,
          shift62StartPhase = Shift62StartPhase.PAGI_1,
          otPolicy =
            OtPolicyConfig(
              legalBasis = OtLegalBasis.PP_35_2021,
              workTimePattern = WorkTimePattern.FIVE_DAYS_40H,
              hourlyDivisor = 173,
              wageComponentMode = OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES,
              includePendingOtInCalculation = false,
            ),
        )
      // Simpan ke preferences agar validation repository memakai pola Shift 6-2
      repo.updateRotationStartDate(start)
      repo.updateShiftPatternSystem(ShiftPatternSystem.SHIFT_6_2)

      // 1) Catatan OT 1 pada 2026-05-01 (Pagi 07-15): 15:00-17:00 = 2 jam WORKDAY
      val res1 =
        repo.saveManualOtLog(
          workDate = ShiftDate(2026, 5, 1),
          otStartDate = ShiftDate(2026, 5, 1),
          startTimeMinutes = 15 * 60,
          endDate = ShiftDate(2026, 5, 1),
          endTimeMinutes = 17 * 60,
          breakMinutes = 0,
          reason = "Sesi 1",
          category = OtCategory.WORKDAY,
          approvalStatus = OtApprovalStatus.APPROVED,
        )
      assertTrue(res1.isSuccess)
      val saved1 = res1.getOrThrow()

      // 2) Catatan OT 2 pada tanggal kerja yg SAMA (2026-05-01): 18:00-20:00 = 2 jam WORKDAY
      // Akumulasi 4 jam WORKDAY => 1*1.5 + 3*2.0 = 7.5x (bukan dua kali jam pertama 1.5x!)
      val res2 =
        repo.saveManualOtLog(
          workDate = ShiftDate(2026, 5, 1),
          otStartDate = ShiftDate(2026, 5, 1),
          startTimeMinutes = 18 * 60,
          endDate = ShiftDate(2026, 5, 1),
          endTimeMinutes = 20 * 60,
          breakMinutes = 0,
          reason = "Sesi 2",
          category = OtCategory.WORKDAY,
          approvalStatus = OtApprovalStatus.APPROVED,
        )
      assertTrue(res2.isSuccess)

      // 3) OT setelah Shift Malam (5 Mei 23:00 - 6 Mei 07:00) -> dimulai 6 Mei 07:00-09:00 = 2 jam WORKDAY
      val resMalam =
        repo.saveManualOtLog(
          workDate = ShiftDate(2026, 5, 5),
          otStartDate = ShiftDate(2026, 5, 6),
          startTimeMinutes = 7 * 60,
          endDate = ShiftDate(2026, 5, 6),
          endTimeMinutes = 9 * 60,
          breakMinutes = 0,
          reason = "Handover pagi",
          category = OtCategory.WORKDAY,
          approvalStatus = OtApprovalStatus.APPROVED,
        )
      assertTrue(resMalam.isSuccess)

      // 4) OT pada hari OFF (7 Mei) 08:00-17:00 istirahat 60m = 8 jam REST_DAY -> 8 * 2x = 16x
      val resOff =
        repo.saveManualOtLog(
          workDate = ShiftDate(2026, 5, 7),
          otStartDate = ShiftDate(2026, 5, 7),
          startTimeMinutes = 8 * 60,
          endDate = ShiftDate(2026, 5, 7),
          endTimeMinutes = 17 * 60,
          breakMinutes = 60,
          reason = "Maintenance OFF",
          category = OtCategory.REST_DAY,
          approvalStatus = OtApprovalStatus.APPROVED,
        )
      assertTrue(resOff.isSuccess)

      // 5) OT Hari Libur Resmi (14 Mei) 07:00-17:00 istirahat 60m = 9 jam PUBLIC_HOLIDAY -> 8*2 + 1*3 = 19x
      val resHoliday =
        repo.saveManualOtLog(
          workDate = ShiftDate(2026, 5, 14),
          otStartDate = ShiftDate(2026, 5, 14),
          startTimeMinutes = 7 * 60,
          endDate = ShiftDate(2026, 5, 14),
          endTimeMinutes = 17 * 60,
          breakMinutes = 60,
          reason = "Operasional Tanggal Merah",
          category = OtCategory.PUBLIC_HOLIDAY,
          approvalStatus = OtApprovalStatus.APPROVED,
        )
      assertTrue(resHoliday.isSuccess)

      // 6) OT PENDING tidak dihitung ketika includePendingOtInCalculation = false
      val resPending =
        repo.saveManualOtLog(
          workDate = ShiftDate(2026, 5, 8),
          otStartDate = ShiftDate(2026, 5, 8),
          startTimeMinutes = 8 * 60,
          endDate = ShiftDate(2026, 5, 8),
          endTimeMinutes = 10 * 60,
          breakMinutes = 0,
          reason = "Menunggu atasan",
          category = OtCategory.REST_DAY,
          approvalStatus = OtApprovalStatus.PENDING,
        )
      assertTrue(resPending.isSuccess)
      val pendingSaved = resPending.getOrThrow()

      // Uji EDIT: ubah Sesi 1 menjadi 15:00-16:00 (1 jam) -> total 1 Mei WORKDAY = 3 jam (1*1.5 + 2*2.0 = 5.5x)
      val edited1 =
        repo.saveManualOtLog(
          id = saved1.id,
          workDate = ShiftDate(2026, 5, 1),
          otStartDate = ShiftDate(2026, 5, 1),
          startTimeMinutes = 15 * 60,
          endDate = ShiftDate(2026, 5, 1),
          endTimeMinutes = 16 * 60,
          breakMinutes = 0,
          reason = "Sesi 1 diedit",
          category = OtCategory.WORKDAY,
          approvalStatus = OtApprovalStatus.APPROVED,
        )
      assertTrue(edited1.isSuccess)
      assertEquals(60, edited1.getOrThrow().netMinutes)

      // Uji DELETE: hapus catatan pending 8 Mei
      repo.deleteManualOtLog(pendingSaved.id)

      val allLogs = repo.observeScheduleBundle() // Ambil langsung dari fake dao via helper
      val logsList = fakeManualOtStorage.toList()
      assertFalse(logsList.any { it.id == pendingSaved.id })

      // Sebelum konfirmasi hadir, laporan Shift 6-2 TIDAK boleh menghitung kehadiran ataupun OT
      val unconfirmedReport =
        repo.calculateMonthlyReport(
          yearMonth = ShiftYearMonth(2026, 5),
          settings = settings,
          allowancesList = emptyList(),
          overrideMap = emptyMap(),
          attendanceMap = emptyMap(),
          holidayMap = emptyMap(),
          today = ShiftDate(2026, 5, 31),
          manualOtLogsList = logsList,
        )
      assertEquals(0, unconfirmedReport.confirmedPresentDays)
      assertEquals(0, unconfirmedReport.confirmedPagiDays)
      assertEquals(0, unconfirmedReport.confirmedSoreDays)
      assertEquals(0, unconfirmedReport.confirmedMalamDays)
      assertEquals(0, unconfirmedReport.regularHours)
      assertEquals(0, unconfirmedReport.totalOvertimeMinutes)
      assertEquals(0L, unconfirmedReport.totalOvertimePay)
      assertEquals(24, unconfirmedReport.unconfirmedWorkDays)
      assertEquals(5, unconfirmedReport.unconfirmedManualOtCount)

      // Setelah seluruh hari di Mei 2026 dikonfirmasi Hadir, barulah kehadiran dan OT dihitung penuh
      val confirmedMayMap =
        (1..31).associate { day ->
          val d = ShiftDate(2026, 5, day)
          d.toIsoString() to AttendanceEntity(dateIso = d.toIsoString(), attended = true)
        }

      val report =
        repo.calculateMonthlyReport(
          yearMonth = ShiftYearMonth(2026, 5),
          settings = settings,
          allowancesList = emptyList(),
          overrideMap = emptyMap(),
          attendanceMap = confirmedMayMap,
          holidayMap = emptyMap(),
          today = ShiftDate(2026, 5, 31),
          manualOtLogsList = logsList,
        )

      // Mei 2026 = 31 hari, siklus 8 hari (2P, 2S, 2M, 2L):
      // 3 full cycles = 24 hari (6P, 6S, 6M, 6L) + sisa 7 hari (2P, 2S, 2M, 1L) -> 8P, 8S, 8M, 7L
      assertEquals(8, report.confirmedPagiDays)
      assertEquals(8, report.confirmedSoreDays)
      assertEquals(8, report.confirmedMalamDays)
      assertEquals(7, report.scheduledOffDays)
      assertEquals(0, report.unconfirmedWorkDays)
      assertEquals(0, report.unconfirmedManualOtCount)

      // WORKDAY: 1 Mei (1h + 2h = 5.5x) + 5 Mei (2h = 3.5x) => 5h = 300m, pay = (5.5 + 3.5) * 30,000 = 270,000
      val wdTot = report.otCategoryBreakdown[OtCategory.WORKDAY]!!
      assertEquals(300, wdTot.totalMinutes)
      assertEquals(270_000L, wdTot.totalPay)
      assertEquals(270_000L, report.normalOvertimePay)

      // REST_DAY: 7 Mei (8h = 16x * 30,000 = 480,000)
      val restTot = report.otCategoryBreakdown[OtCategory.REST_DAY]!!
      assertEquals(480, restTot.totalMinutes)
      assertEquals(480_000L, restTot.totalPay)
      assertEquals(480_000L, report.offOvertimePay)

      // PUBLIC_HOLIDAY: 14 Mei (9h = 19x * 30,000 = 570,000)
      val holTot = report.otCategoryBreakdown[OtCategory.PUBLIC_HOLIDAY]!!
      assertEquals(540, holTot.totalMinutes)
      assertEquals(570_000L, holTot.totalPay)
      assertEquals(570_000L, report.holidayOvertimePay)

      // Total OT: 300 + 480 + 540 = 1320 menit (22 jam), total upah = 1,320,000 (tanpa duplikasi)
      assertEquals(1320, report.totalOvertimeMinutes)
      assertEquals(1_320_000L, report.totalOvertimePay)

      // Pastikan Excel (.xlsx) valid dengan 3 worksheet dan nama file SuperShift
      assertEquals(
        "LaporanOT_Gaji_SuperShift_2026_05.xlsx",
        ExcelReportGenerator.defaultFileName(report, showSalaryFeatures = true),
      )
      val xlsxBytes = ByteArrayOutputStream()
      ExcelReportGenerator.writeReportXlsx(report, settings, xlsxBytes)
      val zipEntries = mutableSetOf<String>()
      ZipInputStream(ByteArrayInputStream(xlsxBytes.toByteArray())).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          zipEntries.add(entry.name)
          entry = zis.nextEntry
        }
      }
      assertTrue(zipEntries.contains("[Content_Types].xml"))
      assertTrue(zipEntries.contains("xl/workbook.xml"))
      assertTrue(zipEntries.contains("xl/worksheets/sheet1.xml"))
      assertTrue(zipEntries.contains("xl/worksheets/sheet2.xml"))
      assertTrue(zipEntries.contains("xl/worksheets/sheet3.xml"))

      // Pastikan nama pola Steady-Day (8j), theme default LIGHT & Developer email konstan tersedia
      assertEquals("Steady-Day (8j)", ShiftPatternSystem.SHIFT_5_2.label)
      assertEquals("Steady-Day (8j)", ShiftPatternSystem.SHIFT_5_2.shortLabel)
      assertEquals(
        "Steady-Day (8j)",
        com.example.ui.i18n.appStringsFor(AppLanguage.INDONESIAN).shiftPatternLabel(ShiftPatternSystem.SHIFT_5_2),
      )
      assertEquals(
        "Steady-Day (8j)",
        com.example.ui.i18n.appStringsFor(AppLanguage.ENGLISH).shiftPatternLabel(ShiftPatternSystem.SHIFT_5_2),
      )
      assertEquals(ThemePreferenceMode.DARK, ThemePreferenceMode.fromNameOrDefault("DARK"))
      assertEquals(ThemePreferenceMode.DARK, ThemePreferenceMode.fromNameOrDefault("AUTO_SYSTEM"))
      assertEquals(ThemePreferenceMode.DARK, ThemePreferenceMode.fromNameOrDefault("AUTO_TIME"))
      assertEquals(ThemePreferenceMode.LIGHT, ThemePreferenceMode.fromNameOrDefault("LIGHT"))
      assertEquals(AppThemePreset.DEFAULT, AppThemePreset.fromNameOrDefault("SILVER"))
      assertEquals("byqapp@gmail.com", DeveloperConfig.DEVELOPER_EMAIL)
    }

  @Test
  fun dailyWisdom_bilingualTimeGreeting_andLanguagePersistenceWorkCorrectly() =
    runBlocking {
      // 1. Verifikasi ucapan selamat sesuai jam smartphone (Indonesia & Inggris)
      assertEquals("Selamat Pagi", DailyWisdomProvider.timeGreeting(6, AppLanguage.INDONESIAN))
      assertEquals("Selamat Siang", DailyWisdomProvider.timeGreeting(12, AppLanguage.INDONESIAN))
      assertEquals("Selamat Sore", DailyWisdomProvider.timeGreeting(16, AppLanguage.INDONESIAN))
      assertEquals("Selamat Malam", DailyWisdomProvider.timeGreeting(22, AppLanguage.INDONESIAN))
      assertEquals("Selamat Malam", DailyWisdomProvider.timeGreeting(2, AppLanguage.INDONESIAN))

      assertEquals("Good Morning", DailyWisdomProvider.timeGreeting(7, AppLanguage.ENGLISH))
      assertEquals("Good Afternoon", DailyWisdomProvider.timeGreeting(13, AppLanguage.ENGLISH))
      assertEquals("Good Evening", DailyWisdomProvider.timeGreeting(17, AppLanguage.ENGLISH))
      assertEquals("Good Night", DailyWisdomProvider.timeGreeting(23, AppLanguage.ENGLISH))

      // 2. Pastikan kalimat bijak berubah setiap hari (31 hari berurutan semua unik)
      val baseDate = ShiftDate(2026, 11, 1)
      val quotesId = (0 until 31).map { DailyWisdomProvider.quoteForDate(baseDate.plusDays(it), AppLanguage.INDONESIAN) }
      val quotesEn = (0 until 31).map { DailyWisdomProvider.quoteForDate(baseDate.plusDays(it), AppLanguage.ENGLISH) }
      assertEquals(31, quotesId.toSet().size)
      assertEquals(31, quotesEn.toSet().size)

      // 3. Verifikasi formatting tanggal & bulan bilingual serta parsing AppLanguage
      assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromNameOrDefault(null))
      assertEquals(AppLanguage.ENGLISH, AppLanguage.fromNameOrDefault("ENGLISH"))
      assertEquals("November 2026", ShiftYearMonth(2026, 11).format(AppLanguage.ENGLISH))
      assertEquals("2 Mei 2026", ShiftDate(2026, 5, 2).formatShort(AppLanguage.INDONESIAN))
      assertEquals("2 May 2026", ShiftDate(2026, 5, 2).formatShort(AppLanguage.ENGLISH))

      // 4. Verifikasi persistensi pilihan bahasa di UserPreferencesRepository
      val context = ApplicationProvider.getApplicationContext<Context>()
      val prefs = UserPreferencesRepository(context)
      prefs.updateAppLanguage(AppLanguage.ENGLISH)
      assertEquals(AppLanguage.ENGLISH, prefs.userSettings.first().appLanguage)
      prefs.updateAppLanguage(AppLanguage.INDONESIAN)
      assertEquals(AppLanguage.INDONESIAN, prefs.userSettings.first().appLanguage)
    }

  @Test
  fun shift62_unconfirmedAttendanceAndOtExcluded_andShiftPremiumAppliesOnlyToSoreMalamIn42And62() =
    runBlocking {
      val repo = createTestRepository()
      val start = ShiftDate(2026, 6, 1)

      val allowances =
        listOf(
          AllowanceEntity(1L, "Tunjangan Kehadiran", 25_000L, AllowancePaymentType.PER_ATTENDANCE_DAY.name),
          AllowanceEntity(2L, "Uang Transport", 30_000L, AllowancePaymentType.PER_ATTENDANCE_DAY.name),
          AllowanceEntity(3L, "Premi Shift", 40_000L, AllowancePaymentType.SHIFT_PREMIUM.name),
        )

      // === A. SHIFT 6-2 ===
      // Pola mulai 1 Juni 2026 (PAGI_1):
      // 1-2: Pagi, 3-4: Sore, 5-6: Malam, 7-8: OFF, 9-10: Pagi, ...
      val settings62 =
        defaultSettings(startDate = start, basicSalary = 5_190_000L, cutoffDay = 1).copy(
          shiftPatternSystem = ShiftPatternSystem.SHIFT_6_2,
          shift62StartPhase = Shift62StartPhase.PAGI_1,
        )

      // Buat 3 catatan OT manual: tgl 1 (Pagi, akan dikonfirmasi Hadir),
      // tgl 9 (Pagi, BELUM dikonfirmasi), tgl 7 (OFF, akan dikonfirmasi Hadir),
      // tgl 10 (Pagi, dikonfirmasi Tidak Hadir / Cuti).
      val manualOts =
        listOf(
          ManualOtLogEntity(
            id = 1L,
            workDateIso = "2026-06-01",
            otStartDateIso = "2026-06-01",
            startTimeMinutes = 15 * 60,
            endDateIso = "2026-06-01",
            endTimeMinutes = 17 * 60,
            breakMinutes = 0,
            netMinutes = 120,
            reason = "OT Pagi 1",
            category = OtCategory.WORKDAY.name,
            approvalStatus = OtApprovalStatus.APPROVED.name,
          ),
          ManualOtLogEntity(
            id = 2L,
            workDateIso = "2026-06-09",
            otStartDateIso = "2026-06-09",
            startTimeMinutes = 15 * 60,
            endDateIso = "2026-06-09",
            endTimeMinutes = 17 * 60,
            breakMinutes = 0,
            netMinutes = 120,
            reason = "OT Belum Konfirmasi",
            category = OtCategory.WORKDAY.name,
            approvalStatus = OtApprovalStatus.APPROVED.name,
          ),
          ManualOtLogEntity(
            id = 3L,
            workDateIso = "2026-06-07",
            otStartDateIso = "2026-06-07",
            startTimeMinutes = 8 * 60,
            endDateIso = "2026-06-07",
            endTimeMinutes = 12 * 60,
            breakMinutes = 0,
            netMinutes = 240,
            reason = "OT Hari OFF",
            category = OtCategory.REST_DAY.name,
            approvalStatus = OtApprovalStatus.APPROVED.name,
          ),
          ManualOtLogEntity(
            id = 4L,
            workDateIso = "2026-06-10",
            otStartDateIso = "2026-06-10",
            startTimeMinutes = 15 * 60,
            endDateIso = "2026-06-10",
            endTimeMinutes = 16 * 60,
            breakMinutes = 0,
            netMinutes = 60,
            reason = "OT Saat Cuti",
            category = OtCategory.WORKDAY.name,
            approvalStatus = OtApprovalStatus.APPROVED.name,
          ),
        )

      // 1) Tanpa konfirmasi sama sekali: semua kehadiran, OT, & tunjangan harian/premi = 0
      val emptyReport62 =
        repo.calculateMonthlyReport(
          yearMonth = ShiftYearMonth(2026, 6),
          settings = settings62,
          allowancesList = allowances,
          overrideMap = emptyMap(),
          attendanceMap = emptyMap(),
          holidayMap = emptyMap(),
          today = ShiftDate(2026, 6, 30),
          manualOtLogsList = manualOts,
        )
      assertEquals(0, emptyReport62.confirmedPresentDays)
      assertEquals(0, emptyReport62.regularHours)
      assertEquals(0, emptyReport62.totalOvertimeMinutes)
      assertEquals(0L, emptyReport62.totalOvertimePay)
      assertEquals(0L, emptyReport62.attendanceAllowanceTotal)
      assertEquals(4, emptyReport62.unconfirmedManualOtCount)

      // 2) Konfirmasi: 1-2 Pagi (Hadir), 3-4 Sore (Hadir), 5-6 Malam (Hadir), 7 OFF (Hadir), 10 Pagi (Tidak/Cuti)
      // Total hadir = 7 hari (2 Pagi, 2 Sore, 2 Malam, 1 OFF); Sore+Malam = 4 hari; tgl 9 belum dikonfirmasi & tgl 10 Cuti
      val attendance62 =
        mapOf(
          "2026-06-01" to AttendanceEntity("2026-06-01", attended = true),
          "2026-06-02" to AttendanceEntity("2026-06-02", attended = true),
          "2026-06-03" to AttendanceEntity("2026-06-03", attended = true),
          "2026-06-04" to AttendanceEntity("2026-06-04", attended = true),
          "2026-06-05" to AttendanceEntity("2026-06-05", attended = true),
          "2026-06-06" to AttendanceEntity("2026-06-06", attended = true),
          "2026-06-07" to AttendanceEntity("2026-06-07", attended = true),
          "2026-06-10" to AttendanceEntity("2026-06-10", attended = false, absenceReason = AbsenceReason.CUTI.name),
        )
      val confirmedReport62 =
        repo.calculateMonthlyReport(
          yearMonth = ShiftYearMonth(2026, 6),
          settings = settings62,
          allowancesList = allowances,
          overrideMap = emptyMap(),
          attendanceMap = attendance62,
          holidayMap = emptyMap(),
          today = ShiftDate(2026, 6, 30),
          manualOtLogsList = manualOts,
        )
      assertEquals(7, confirmedReport62.confirmedPresentDays)
      assertEquals(2, confirmedReport62.confirmedPagiDays)
      assertEquals(2, confirmedReport62.confirmedSoreDays)
      assertEquals(2, confirmedReport62.confirmedMalamDays)
      assertEquals(4, confirmedReport62.confirmedShiftPremiumDays)
      assertEquals(1, confirmedReport62.cutiDays)
      // Hanya OT tgl 1 (120m) & tgl 7 (240m) yang dihitung; tgl 9 (unconfirmed) & tgl 10 (cuti) tidak dihitung
      assertEquals(360, confirmedReport62.totalOvertimeMinutes)
      assertEquals(2, confirmedReport62.unconfirmedManualOtCount)

      val hadiran62 = confirmedReport62.allowanceBreakdown.first { it.name == "Tunjangan Kehadiran" }
      val transport62 = confirmedReport62.allowanceBreakdown.first { it.name == "Uang Transport" }
      val premi62 = confirmedReport62.allowanceBreakdown.first { it.name == "Premi Shift" }
      assertEquals(7L * 25_000L, hadiran62.totalAmount)
      assertEquals(7L * 30_000L, transport62.totalAmount)
      assertEquals(4L * 40_000L, premi62.totalAmount)
      assertEquals(175_000L + 210_000L + 160_000L, confirmedReport62.attendanceAllowanceTotal)

      // === B. SHIFT 4-2 ===
      // Mulai 1 Juni 2026: 1-2 Pagi, 3-4 Malam, 5-6 OFF (+ override 6 Juni jadi Sore untuk verifikasi)
      val settings42 = defaultSettings(startDate = start, basicSalary = 5_190_000L, cutoffDay = 1)
      val attendance42 =
        mapOf(
          "2026-06-01" to AttendanceEntity("2026-06-01", attended = true), // Pagi -> tidak dpt premi
          "2026-06-02" to AttendanceEntity("2026-06-02", attended = true), // Pagi -> tidak dpt premi
          "2026-06-03" to AttendanceEntity("2026-06-03", attended = true), // Malam -> premi +1
          "2026-06-04" to AttendanceEntity("2026-06-04", attended = true), // Malam -> premi +1
          "2026-06-05" to AttendanceEntity("2026-06-05", attended = true), // OFF lembur -> hadir +1, tidak dpt premi
          "2026-06-06" to AttendanceEntity("2026-06-06", attended = true), // Override Sore -> premi +1
        )
      val overrides42 =
        mapOf("2026-06-06" to ShiftOverrideEntity("2026-06-06", ShiftType.SORE.name, "Shift Sore"))
      val report42 =
        repo.calculateMonthlyReport(
          yearMonth = ShiftYearMonth(2026, 6),
          settings = settings42,
          allowancesList = allowances,
          overrideMap = overrides42,
          attendanceMap = attendance42,
          holidayMap = emptyMap(),
          today = ShiftDate(2026, 6, 30),
        )
      assertEquals(6, report42.confirmedPresentDays)
      assertEquals(3, report42.confirmedShiftPremiumDays) // 2 Malam + 1 Sore (2 Pagi & 1 OFF dikecualikan)
      val hadiran42 = report42.allowanceBreakdown.first { it.name == "Tunjangan Kehadiran" }
      val transport42 = report42.allowanceBreakdown.first { it.name == "Uang Transport" }
      val premi42 = report42.allowanceBreakdown.first { it.name == "Premi Shift" }
      assertEquals(6L * 25_000L, hadiran42.totalAmount)
      assertEquals(6L * 30_000L, transport42.totalAmount)
      assertEquals(3L * 40_000L, premi42.totalAmount)
      assertEquals(150_000L + 180_000L + 120_000L, report42.attendanceAllowanceTotal)
    }

  @Test
  fun shift52_steadyDay_scheduleAndAutoOvertimeAndHolidayAndOffRules() = runBlocking {
    val repo = createTestRepository()
    // 1 Juni 2026 = Senin
    val start = ShiftDate(2026, 6, 1)
    val settings52 =
      defaultSettings(startDate = start, basicSalary = 5_190_000L, cutoffDay = 1).copy(
        shiftPatternSystem = ShiftPatternSystem.SHIFT_5_2,
      )

    // 1. Cek jadwal pola Mon-Fri = PAGI (08:00-17:00 = 8j reg), Sat-Sun = OFF
    assertEquals(ShiftType.PAGI, OtCalculator.calculatePatternShift(settings52, ShiftDate(2026, 6, 1))) // Senin
    assertEquals(ShiftType.PAGI, OtCalculator.calculatePatternShift(settings52, ShiftDate(2026, 6, 5))) // Jumat
    assertEquals(ShiftType.OFF, OtCalculator.calculatePatternShift(settings52, ShiftDate(2026, 6, 6)))  // Sabtu
    assertEquals(ShiftType.OFF, OtCalculator.calculatePatternShift(settings52, ShiftDate(2026, 6, 7)))  // Minggu
    assertEquals("08:00 – 17:00", OtCalculator.formattedShift52TimeRange(ShiftType.PAGI))

    // Libur nasional Senin 8 Juni 2026
    val holidayDate = ShiftDate(2026, 6, 8)
    val holidayMap =
      mapOf(
        holidayDate.toIsoString() to
          HolidayEntity(
            dateIso = holidayDate.toIsoString(),
            name = "Libur Uji Nasional",
            year = 2026,
            isManual = true,
          )
      )

    // Validasi manual OT pada tanggal merah 5-2 (08:00-12:00 tidak ditolak walau di jam kerja normal)
    val holidayManualValidation =
      OtCalculator.validateManualOt(
        otStartDate = holidayDate,
        startTimeMinutes = 8 * 60,
        endDate = holidayDate,
        endTimeMinutes = 12 * 60,
        breakMinutes = 0,
        workDate = holidayDate,
        editingId = 0L,
        settings = settings52,
        overrideMap = emptyMap(),
        customShiftMap = emptyMap(),
        existingLogs = emptyList(),
        holidayMap = holidayMap,
      )
    assertTrue(holidayManualValidation is OtValidationResult.Valid)

    // Manual OT tgl 2 Juni (belum hadir -> harus dikecualikan) & tgl 1 Juni (hadir + kelebihan jam)
    val manualOts =
      listOf(
        ManualOtLogEntity(
          id = 1L,
          workDateIso = "2026-06-02",
          otStartDateIso = "2026-06-02",
          startTimeMinutes = 17 * 60,
          endDateIso = "2026-06-02",
          endTimeMinutes = 19 * 60,
          breakMinutes = 0,
          netMinutes = 120,
          reason = "OT belum konfirmasi",
          category = OtCategory.WORKDAY.name,
          approvalStatus = OtApprovalStatus.APPROVED.name,
        ),
      )

    // 2. Tanpa konfirmasi hadir -> 0 hari hadir, 0 OT
    val unconfirmedReport =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = settings52,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = holidayMap,
        today = ShiftDate(2026, 6, 30),
        manualOtLogsList = manualOts,
      )
    assertEquals(0, unconfirmedReport.confirmedPresentDays)
    assertEquals(0, unconfirmedReport.totalOvertimeMinutes)
    assertEquals(1, unconfirmedReport.unconfirmedManualOtCount)

    // 3. Konfirmasi kasus Shift 5-2:
    // - Senin 1 Juni: kerja 08:00–20:00 (istirahat 60m = 11j bersih -> 8j reg + 3j Auto OT WORKDAY)
    // - Rabu 3 Juni: kerja normal 08:00–17:00 (istirahat 60m = 8j bersih -> 8j reg + 0j OT)
    // - Sabtu 6 Juni (OFF): hadir 08:00–17:00 (istirahat 60m = 8j bersih -> 8j Auto OT REST_DAY)
    // - Senin 8 Juni (Tgl Merah): hadir 08:00–17:00 (istirahat 60m = 8j bersih -> 8j Auto OT PUBLIC_HOLIDAY)
    val attendance52 =
      mapOf(
        "2026-06-01" to AttendanceEntity("2026-06-01", attended = true, startTimeMinutes = 8 * 60, endTimeMinutes = 20 * 60, breakMinutes = 60),
        "2026-06-03" to AttendanceEntity("2026-06-03", attended = true, startTimeMinutes = 8 * 60, endTimeMinutes = 17 * 60, breakMinutes = 60),
        "2026-06-06" to AttendanceEntity("2026-06-06", attended = true, startTimeMinutes = 8 * 60, endTimeMinutes = 17 * 60, breakMinutes = 60),
        "2026-06-08" to AttendanceEntity("2026-06-08", attended = true, startTimeMinutes = 8 * 60, endTimeMinutes = 17 * 60, breakMinutes = 60),
      )

    val report52 =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = settings52,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = attendance52,
        holidayMap = holidayMap,
        today = ShiftDate(2026, 6, 30),
        manualOtLogsList = manualOts,
      )

    // hourlyWage = 5_190_000 / 173 = 30_000
    assertEquals(4, report52.confirmedPresentDays)
    assertEquals(16, report52.regularHours) // Tgl 1 (8j) + Tgl 3 (8j)
    // Total OT = 3h workday (180m) + 8h rest (480m) + 8h holiday (480m) = 19h = 1140m
    assertEquals(1140, report52.totalOvertimeMinutes)
    // Workday 3h = (1.5 + 2 + 2) * 30_000 = 165_000
    // Rest 8h = 8 * 2 * 30_000 = 480_000
    // Holiday 8h = 8 * 2 * 30_000 = 480_000
    assertEquals(165_000L, report52.normalOvertimePay)
    assertEquals(480_000L, report52.offOvertimePay)
    assertEquals(480_000L, report52.holidayOvertimePay)
    assertEquals(165_000L + 480_000L + 480_000L, report52.totalOvertimePay)
  }

  @Test
  fun leaveCalculator_autoMonthlyAccrual_shortMonthClamping_andSpecialLeaveDoesNotDeductAnnualQuota() {
    val settings =
      defaultSettings(startDate = ShiftDate(2026, 1, 1)).copy(
        annualLeaveBaseQuota = 12,
        monthlyLeaveAccrualEnabled = true,
        monthlyLeaveAccrualDay = 31,
        monthlyLeaveAccrualAmount = 1,
        monthlyLeaveAccrualStartDate = ShiftDate(2026, 1, 1),
      )

    val menikahEncoded = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.MENIKAH)
    val dukaEncoded = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.KELUARGA_INTI_MENINGGAL)
    val attendanceMap =
      mapOf(
        "2026-02-02" to AttendanceEntity("2026-02-02", attended = false, absenceReason = AbsenceReason.CUTI.name),
        "2026-02-03" to AttendanceEntity("2026-02-03", attended = false, absenceReason = AbsenceReason.CUTI.name),
        "2026-03-10" to AttendanceEntity("2026-03-10", attended = false, absenceReason = menikahEncoded),
        "2026-03-11" to AttendanceEntity("2026-03-11", attended = false, absenceReason = menikahEncoded),
        "2026-03-12" to AttendanceEntity("2026-03-12", attended = false, absenceReason = menikahEncoded),
        "2026-04-01" to AttendanceEntity("2026-04-01", attended = false, absenceReason = dukaEncoded),
        "2026-04-02" to AttendanceEntity("2026-04-02", attended = false, absenceReason = dukaEncoded),
        "2026-04-05" to AttendanceEntity("2026-04-05", attended = false, absenceReason = AbsenceReason.SAKIT.name),
      )

    val summary =
      LeaveCalculator.calculate(
        settings = settings,
        attendanceMap = attendanceMap,
        today = ShiftDate(2026, 4, 15),
      )

    // Jan 31, Feb 28 (clamped), Mar 31 = 3 months accrued -> +3 days
    assertEquals(12, summary.annualBaseQuota)
    assertEquals(3, summary.autoAccrualEventsCount)
    assertEquals(3, summary.autoAccruedDays)
    assertEquals(15, summary.totalAnnualQuota)
    // Only the 2 annual leave days deduct from annual quota
    assertEquals(2, summary.usedAnnualDays)
    assertEquals(13, summary.remainingAnnualDays)
    // Special leaves tracked separately and paid
    assertEquals(5, summary.totalSpecialLeaveDaysUsed)
    assertEquals(3, summary.specialLeaveCountByType[SpecialLeaveType.MENIKAH])
    assertEquals(2, summary.specialLeaveCountByType[SpecialLeaveType.KELUARGA_INTI_MENINGGAL])
    // Next accrual is Apr 30 (clamped from 31)
    assertEquals(ShiftDate(2026, 4, 30), summary.nextAutoAccrualDate)
  }

  @Test
  fun report_specialLeaveCountsAsPaidLeaveWithoutUnpaidDeduction() = runBlocking {
    val repo = createTestRepository()
    val start = ShiftDate(2026, 6, 1)
    val settings =
      defaultSettings(startDate = start, basicSalary = 5_000_000L, cutoffDay = 1).copy(
        shiftPatternSystem = ShiftPatternSystem.SHIFT_5_2,
      )
    val menikahEncoded = LeaveReasonCodec.encode(AbsenceReason.CUTI, SpecialLeaveType.MENIKAH)
    val attendanceMap =
      mapOf(
        "2026-06-01" to AttendanceEntity("2026-06-01", attended = false, absenceReason = AbsenceReason.CUTI.name),
        "2026-06-02" to AttendanceEntity("2026-06-02", attended = false, absenceReason = menikahEncoded),
        "2026-06-03" to AttendanceEntity("2026-06-03", attended = false, absenceReason = menikahEncoded),
        "2026-06-04" to AttendanceEntity("2026-06-04", attended = false, absenceReason = menikahEncoded),
      )

    val report =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = settings,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = attendanceMap,
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 6, 30),
      )

    assertEquals(4, report.cutiDays)
    assertEquals(1, report.annualLeaveDays)
    assertEquals(3, report.specialLeaveDays)
    assertEquals(0, report.unpaidDays)
    assertEquals(0L, report.unpaidDeduction)
    assertEquals("Menikah", report.dailyRows.first { it.date == ShiftDate(2026, 6, 2) }.statusLabel)
  }

  private val fakeManualOtStorage = mutableListOf<ManualOtLogEntity>()

  private fun createTestRepository(): ShiftRepository {
    fakeManualOtStorage.clear()
    var nextManualOtId = 1L
    val manualOtFlow = MutableStateFlow<List<ManualOtLogEntity>>(emptyList())

    val fakeShiftDao =
      object : ShiftDao {
        override fun observeAllOverrides(): Flow<List<ShiftOverrideEntity>> = emptyFlow()
        override suspend fun getAllOverridesOnce() = emptyList<ShiftOverrideEntity>()
        override suspend fun upsertOverride(overrideEntity: ShiftOverrideEntity) {}
        override suspend fun upsertOverrides(overrides: List<ShiftOverrideEntity>) {}
        override suspend fun deleteOverride(dateIso: String) {}
        override suspend fun clearAllOverrides() {}
        override fun observeAllAttendance(): Flow<List<AttendanceEntity>> = emptyFlow()
        override suspend fun getAllAttendanceOnce() = emptyList<AttendanceEntity>()
        override suspend fun upsertAttendance(attendance: AttendanceEntity) {}
        override suspend fun upsertAttendances(attendances: List<AttendanceEntity>) {}
        override suspend fun deleteAttendance(dateIso: String) {}
        override suspend fun clearAllAttendance() {}
      }
    val fakeHolidayDao =
      object : HolidayDao {
        override fun observeActiveHolidays(): Flow<List<HolidayEntity>> = emptyFlow()
        override suspend fun getActiveHolidaysOnce() = emptyList<HolidayEntity>()
        override suspend fun getHolidaysForYearIncludingDeleted(year: Int) = emptyList<HolidayEntity>()
        override suspend fun getCustomOrDeletedHolidaysOnce() = emptyList<HolidayEntity>()
        override suspend fun countActiveHolidaysForYear(year: Int) = 0
        override suspend fun upsertHolidays(holidays: List<HolidayEntity>) {}
        override suspend fun upsertHoliday(holiday: HolidayEntity) {}
        override suspend fun hardDeleteManualHoliday(dateIso: String) {}
        override suspend fun softDeleteHoliday(dateIso: String) {}
        override suspend fun clearAllHolidays() {}
      }
    val fakeReminderDao =
      object : ReminderDao {
        override fun observeAllReminders(): Flow<List<ReminderEntity>> = emptyFlow()
        override suspend fun getAllRemindersOnce() = emptyList<ReminderEntity>()
        override suspend fun getEnabledRemindersOnce() = emptyList<ReminderEntity>()
        override suspend fun getReminderByDate(dateIso: String): ReminderEntity? = null
        override suspend fun getReminderById(id: Long): ReminderEntity? = null
        override suspend fun getReminderByCloudId(cloudId: String): ReminderEntity? = null
        override suspend fun insertReminder(reminder: ReminderEntity) = 1L
        override suspend fun setReminderEnabled(id: Long, enabled: Boolean) {}
        override suspend fun deleteReminder(id: Long) {}
        override suspend fun deleteReminderByCloudId(cloudId: String) {}
        override suspend fun deleteReminderByDate(dateIso: String) {}
        override suspend fun clearAllReminders() {}
      }
    val fakeAllowanceDao =
      object : AllowanceDao {
        override fun observeAllAllowances(): Flow<List<AllowanceEntity>> = emptyFlow()
        override suspend fun getAllAllowancesOnce() = emptyList<AllowanceEntity>()
        override suspend fun getAllowanceById(id: Long): AllowanceEntity? = null
        override suspend fun getAllowanceByCloudId(cloudId: String): AllowanceEntity? = null
        override suspend fun upsertAllowance(allowance: AllowanceEntity) = 1L
        override suspend fun deleteAllowance(id: Long) {}
        override suspend fun deleteAllowanceByCloudId(cloudId: String) {}
        override suspend fun clearAllAllowances() {}
      }
    val fakeCustomShiftDao =
      object : CustomShiftTypeDao {
        override fun observeAllCustomShiftTypes(): Flow<List<CustomShiftTypeEntity>> = emptyFlow()
        override fun observeEnabledCustomShiftTypes(): Flow<List<CustomShiftTypeEntity>> = emptyFlow()
        override suspend fun getAllCustomShiftTypesOnce() = emptyList<CustomShiftTypeEntity>()
        override suspend fun getByCloudId(cloudId: String): CustomShiftTypeEntity? = null
        override suspend fun upsertCustomShiftType(shift: CustomShiftTypeEntity) {}
        override suspend fun upsertCustomShiftTypes(shifts: List<CustomShiftTypeEntity>) {}
        override suspend fun deleteByCloudId(cloudId: String) {}
        override suspend fun clearAll() {}
      }
    val fakeManualOtDao =
      object : ManualOtDao {
        override fun observeAllManualOts(): Flow<List<ManualOtLogEntity>> = manualOtFlow
        override suspend fun getAllManualOtsOnce(): List<ManualOtLogEntity> = fakeManualOtStorage.toList()
        override suspend fun getManualOtsForWorkDate(workDateIso: String): List<ManualOtLogEntity> =
          fakeManualOtStorage.filter { it.workDateIso == workDateIso }
        override suspend fun getById(id: Long): ManualOtLogEntity? =
          fakeManualOtStorage.firstOrNull { it.id == id }
        override suspend fun getByCloudId(cloudId: String): ManualOtLogEntity? =
          fakeManualOtStorage.firstOrNull { it.cloudId == cloudId }
        override suspend fun upsertManualOt(item: ManualOtLogEntity): Long {
          val assignedId = if (item.id > 0L) item.id else nextManualOtId++
          val saved = item.copy(id = assignedId)
          fakeManualOtStorage.removeAll { it.id == assignedId }
          fakeManualOtStorage.add(saved)
          manualOtFlow.value = fakeManualOtStorage.toList()
          return assignedId
        }
        override suspend fun upsertManualOts(items: List<ManualOtLogEntity>) {
          items.forEach { upsertManualOt(it) }
        }
        override suspend fun deleteById(id: Long) {
          fakeManualOtStorage.removeAll { it.id == id }
          manualOtFlow.value = fakeManualOtStorage.toList()
        }
        override suspend fun deleteByCloudId(cloudId: String) {
          fakeManualOtStorage.removeAll { it.cloudId == cloudId }
          manualOtFlow.value = fakeManualOtStorage.toList()
        }
        override suspend fun clearAll() {
          fakeManualOtStorage.clear()
          manualOtFlow.value = emptyList()
        }
      }
    val dummyContext = ApplicationProvider.getApplicationContext<Context>()
    return ShiftRepository(
      shiftDao = fakeShiftDao,
      holidayDao = fakeHolidayDao,
      reminderDao = fakeReminderDao,
      allowanceDao = fakeAllowanceDao,
      prefsRepository = UserPreferencesRepository(dummyContext),
      customShiftTypeDao = fakeCustomShiftDao,
      manualOtDao = fakeManualOtDao,
    )
  }
}
