package com.example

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
import com.example.data.local.UserCustomShiftPatternDao
import com.example.data.local.UserCustomShiftPatternEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.GlobalCustomShiftCycleSlot
import com.example.data.model.GlobalCustomShiftPatternCodec
import com.example.data.model.OvertimeRuleType
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftHoursMode
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.ThemePreferenceMode
import com.example.data.repository.ShiftRepository
import com.example.domain.ShiftScheduleTimeValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlobalCustomAndManualHoursTest {

  @Test
  fun validator_rejectsOverlapping42And52AndCircularGlobalCustomPatterns() {
    assertNotNull(
      ShiftScheduleTimeValidator.validateShift42Times(
        pagiStartMinutes = 20 * 60,
        pagiEndMinutes = 14 * 60,
        malamStartMinutes = 12 * 60,
        malamEndMinutes = 22 * 60,
      )
    )
    assertNull(
      ShiftScheduleTimeValidator.validateShift42Times(
        pagiStartMinutes = 6 * 60,
        pagiEndMinutes = 17 * 60,
        malamStartMinutes = 18 * 60,
        malamEndMinutes = 5 * 60,
      )
    )

    assertNotNull(
      ShiftScheduleTimeValidator.validateShift52Times(
        workStartMinutes = 8 * 60,
        workEndMinutes = 12 * 60,
        breakMinutes = 240,
      )
    )
    assertNull(
      ShiftScheduleTimeValidator.validateShift52Times(
        workStartMinutes = 8 * 60,
        workEndMinutes = 18 * 60,
        breakMinutes = 60,
      )
    )

    // Circular wrap-around overlap: last slot 22:00-08:00 (+1 day) vs Day 1 starting 07:00 -> overlap!
    val overlappingCycle =
      listOf(
        GlobalCustomShiftCycleSlot(1, "Pagi", "P1", ShiftColorCategory.PAGI, true, 7 * 60, 15 * 60, 0),
        GlobalCustomShiftCycleSlot(2, "Malam", "M1", ShiftColorCategory.MALAM, true, 22 * 60, 8 * 60, 0),
      )
    val invalidGlobal =
      CustomShiftTypeEntity(
        cloudId = "overlap_cycle",
        name = "Overlap",
        code = "OV",
        colorCategory = ShiftColorCategory.PAGI.name,
        startHour = 7,
        startMinute = 0,
        endHour = 15,
        endMinute = 0,
        breakMinutes = 0,
        hoursMode = ShiftHoursMode.AUTO_SPLIT.name,
        regularHours = 8.0,
        overtimeHours = 0.0,
        isWorkDay = true,
        overtimeRule = OvertimeRuleType.WORKDAY_KEMNAKER.name,
        patternCycleJson = GlobalCustomShiftPatternCodec.encodeCycle(overlappingCycle),
      )
    assertNotNull(ShiftScheduleTimeValidator.validateGlobalCustomShiftEntity(invalidGlobal))
  }

  @Test
  fun manual42And52Hours_propagateToDayScheduleInfoAndMonthlyReport() = runBlocking {
    val repo = createTestRepository()
    val start = ShiftDate(2026, 6, 1) // Monday

    // Custom 4-2: 11 hours per shift (06:00–17:00 Pagi, 18:00–05:00 Malam) -> 8h Reg + 3h OT
    val custom42Settings =
      baseSettings(start, ShiftPatternSystem.SHIFT_4_2).copy(
        shift42PagiStartMinutes = 6 * 60,
        shift42PagiEndMinutes = 17 * 60,
        shift42MalamStartMinutes = 18 * 60,
        shift42MalamEndMinutes = 5 * 60,
      )
    val day42 =
      repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 6, 1),
        settings = custom42Settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = start,
      )
    assertEquals("06:00 – 17:00", day42.effectiveShiftTimeRange)
    assertEquals(8.0, day42.effectiveRegularHours, 0.01)
    assertEquals(3.0, day42.effectiveOvertimeHours, 0.01)

    val report42 =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = custom42Settings,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = mapOf("2026-06-01" to AttendanceEntity("2026-06-01", attended = true)),
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 6, 1),
      )
    val hourly = 5_000_000.0 / 173.0
    assertEquals(kotlin.math.round(5.5 * hourly).toLong(), report42.normalOvertimePay)
    assertEquals(180, report42.totalOvertimeMinutes)

    // Custom Steady-Day (8j): 08:00-18:00 (60m break -> 9h net -> 8h reg + 1h auto OT even with null attendance times)
    val custom52Settings =
      baseSettings(start, ShiftPatternSystem.SHIFT_5_2).copy(
        shift52WorkStartMinutes = 8 * 60,
        shift52WorkEndMinutes = 18 * 60,
        shift52WorkBreakMinutes = 60,
      )
    val attendance52 = mapOf("2026-06-01" to AttendanceEntity("2026-06-01", attended = true))
    val day52 =
      repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 6, 1),
        settings = custom52Settings,
        overrideMap = emptyMap(),
        attendanceMap = attendance52,
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = start,
      )
    assertEquals("08:00 – 18:00", day52.effectiveShiftTimeRange)
    assertEquals(60, day52.excessWorkedMinutesFor52)

    val report52 =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = custom52Settings,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = attendance52,
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 6, 1),
      )
    assertEquals(60, report52.totalOvertimeMinutes)
    assertEquals(kotlin.math.round(1.5 * hourly).toLong(), report52.normalOvertimePay)
  }

  @Test
  fun ownerGlobalCustomShiftPattern_drivesScheduleHorizonAndReportWithShiftPremium() = runBlocking {
    val repo = createTestRepository()
    val start = ShiftDate(2026, 6, 1) // 3-1 preset: Day 1 Pagi (8h), Day 2 Sore (8h), Day 3 Malam (8h), Day 4 Off
    val globalPattern =
      CustomShiftTypeEntity(
        cloudId = "global_3_1",
        name = "Operasional 3-1",
        code = "31",
        colorCategory = ShiftColorCategory.PAGI.name,
        startHour = 7,
        startMinute = 0,
        endHour = 15,
        endMinute = 0,
        breakMinutes = 60,
        hoursMode = ShiftHoursMode.AUTO_SPLIT.name,
        regularHours = 8.0,
        overtimeHours = 0.0,
        isWorkDay = true,
        overtimeRule = OvertimeRuleType.WORKDAY_KEMNAKER.name,
        isEnabled = true,
        showInPatternPicker = true,
        applyShiftPremium = true,
        patternCycleJson = GlobalCustomShiftPatternCodec.encodeCycle(GlobalCustomShiftPatternCodec.preset31()),
      )
    val customShiftMap = mapOf(globalPattern.cloudId to globalPattern)
    val settings =
      baseSettings(start, ShiftPatternSystem.SHIFT_4_2).copy(
        selectedGlobalCustomShiftId = "global_3_1",
      )

    val day1 =
      repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 6, 1),
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = start,
        customShiftMap = customShiftMap,
      )
    val day4Off =
      repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 6, 4),
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = start,
        customShiftMap = customShiftMap,
      )
    assertEquals("Operasional 3-1 (Pagi)", day1.globalCustomShiftName)
    assertEquals(ShiftType.PAGI, day1.effectiveShift)
    assertTrue(day1.isWorkingShift)
    assertEquals(ShiftType.OFF, day4Off.effectiveShift)
    assertTrue(!day4Off.isWorkingShift)

    val attendance =
      mapOf(
        "2026-06-01" to AttendanceEntity("2026-06-01", attended = true),
        "2026-06-02" to AttendanceEntity("2026-06-02", attended = true),
        "2026-06-03" to AttendanceEntity("2026-06-03", attended = true),
        "2026-06-04" to AttendanceEntity("2026-06-04", attended = true), // hadir di hari off
      )
    val premi = AllowanceEntity(id = 1, name = "Premi Shift", amount = 25_000L, paymentType = AllowancePaymentType.SHIFT_PREMIUM.name)
    val report =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 6),
        settings = settings,
        allowancesList = listOf(premi),
        overrideMap = emptyMap(),
        attendanceMap = attendance,
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 6, 4),
        customShiftMap = customShiftMap,
      )
    assertEquals(3, report.confirmedShiftPremiumDays)
    assertEquals(75_000L, report.attendanceAllowanceTotal)
    assertEquals(1, report.confirmedOffOvertimeDays)
  }

  private fun baseSettings(startDate: ShiftDate, pattern: ShiftPatternSystem) =
    UserSettings(
      rotationStartDate = startDate,
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_000_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.LIGHT,
      userName = "Tester",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Offline",
      shiftPatternSystem = pattern,
      appLanguage = AppLanguage.INDONESIAN,
    )

  private fun createTestRepository(): ShiftRepository {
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
        override fun observeAllManualOts(): Flow<List<ManualOtLogEntity>> = emptyFlow()
        override suspend fun getAllManualOtsOnce() = emptyList<ManualOtLogEntity>()
        override suspend fun getManualOtsForWorkDate(workDateIso: String) = emptyList<ManualOtLogEntity>()
        override suspend fun getById(id: Long): ManualOtLogEntity? = null
        override suspend fun getByCloudId(cloudId: String): ManualOtLogEntity? = null
        override suspend fun upsertManualOt(item: ManualOtLogEntity) = 1L
        override suspend fun upsertManualOts(items: List<ManualOtLogEntity>) {}
        override suspend fun deleteById(id: Long) {}
        override suspend fun deleteByCloudId(cloudId: String) {}
        override suspend fun clearAll() {}
      }
    val fakeUserCustomShiftDao =
      object : UserCustomShiftPatternDao {
        override fun observeAll(): Flow<List<UserCustomShiftPatternEntity>> = emptyFlow()
        override fun observeByOwner(ownerUid: String): Flow<List<UserCustomShiftPatternEntity>> = emptyFlow()
        override suspend fun getAllOnce() = emptyList<UserCustomShiftPatternEntity>()
        override suspend fun getByOwnerOnce(ownerUid: String) = emptyList<UserCustomShiftPatternEntity>()
        override suspend fun getById(id: String): UserCustomShiftPatternEntity? = null
        override suspend fun upsert(entity: UserCustomShiftPatternEntity) {}
        override suspend fun upsertAll(entities: List<UserCustomShiftPatternEntity>) {}
        override suspend fun deleteById(id: String) {}
        override suspend fun clearAll() {}
      }
    return ShiftRepository(
      shiftDao = fakeShiftDao,
      holidayDao = fakeHolidayDao,
      reminderDao = fakeReminderDao,
      allowanceDao = fakeAllowanceDao,
      prefsRepository = UserPreferencesRepository(RuntimeEnvironment.getApplication()),
      customShiftTypeDao = fakeCustomShiftDao,
      manualOtDao = fakeManualOtDao,
      userCustomShiftPatternDao = fakeUserCustomShiftDao,
    )
  }
}
