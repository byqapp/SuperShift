package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
import com.example.data.model.AppLanguage
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.ThemePreferenceMode
import com.example.data.repository.ShiftRepository
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubmenu
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class OnboardingDefaultsAndTutorialRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun unconfiguredSettings(
    language: AppLanguage = AppLanguage.INDONESIAN,
  ) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 0L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.DARK,
      userName = "Pengguna Baru",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = language,
      isShiftScheduleConfigured = false,
      isSalaryConfigured = false,
      setupTutorialCompleted = false,
    )

  private fun createTestRepository(prefsRepo: UserPreferencesRepository): ShiftRepository {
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
      prefsRepository = prefsRepo,
      customShiftTypeDao = fakeCustomShiftDao,
      manualOtDao = fakeManualOtDao,
      userCustomShiftPatternDao = fakeUserCustomShiftDao,
    )
  }

  @Test
  fun freshInstallAndAccountSwitchStartWithZeroSalaryAndUnconfiguredSchedule() = runBlocking {
    val prefsRepo = UserPreferencesRepository(RuntimeEnvironment.getApplication())
    prefsRepo.clearAllPreferencesForDeletion()

    val fresh = prefsRepo.getCurrentSettingsOnce()
    assertEquals(0L, fresh.basicSalary)
    assertFalse(fresh.isShiftScheduleConfigured)
    assertFalse(fresh.isSalaryConfigured)
    assertFalse(fresh.setupTutorialCompleted)

    // Configuring shift and salary marks the respective flags as configured
    prefsRepo.updateShiftPatternSystem(ShiftPatternSystem.SHIFT_6_2)
    prefsRepo.updateBasicSalary(4_250_000L)
    val configured = prefsRepo.getCurrentSettingsOnce()
    assertTrue(configured.isShiftScheduleConfigured)
    assertTrue(configured.isSalaryConfigured)
    assertEquals(4_250_000L, configured.basicSalary)

    // Switching to another account resets back to empty defaults
    prefsRepo.resetPreferencesForAccountSwitch("new_user_uid")
    val switched = prefsRepo.getCurrentSettingsOnce()
    assertEquals(0L, switched.basicSalary)
    assertFalse(switched.isShiftScheduleConfigured)
    assertFalse(switched.isSalaryConfigured)
    assertFalse(switched.setupTutorialCompleted)
  }

  @Test
  fun unconfiguredScheduleProducesNoActiveShiftsZeroHoursAndZeroSalaryReport() {
    val prefsRepo = UserPreferencesRepository(RuntimeEnvironment.getApplication())
    val repo = createTestRepository(prefsRepo)
    val settings = unconfiguredSettings()
    val date = ShiftDate(2026, 11, 2)

    val dayInfo =
      repo.buildDayScheduleInfo(
        date = date,
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = date,
      )
    assertEquals(ShiftType.OFF, dayInfo.effectiveShift)
    assertFalse(dayInfo.isWithinHorizon)
    assertEquals("-", dayInfo.effectiveTimeRangeOverride)
    assertEquals(0.0, dayInfo.effectiveRegularHoursOverride ?: -1.0, 0.001)
    assertEquals(0.0, dayInfo.effectiveOvertimeHoursOverride ?: -1.0, 0.001)

    val horizon = repo.calculateHorizonSummary(settings, emptyMap(), emptyMap())
    assertEquals(0, horizon.totalDays)
    assertEquals(0, horizon.pagiCount)
    assertEquals(0, horizon.malamCount)

    val report =
      repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 11),
        settings = settings,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        today = ShiftDate(2026, 11, 15),
      )
    assertEquals(0, report.totalScheduledWorkDays)
    assertEquals(0L, report.basicSalary)
    assertEquals(0L, report.estimatedTakeHomePay)
  }

  @Test
  fun calendarScreenShowsOnboardingChecklistBannerAndCompletes4StepTutorialWizard() {
    val settings = unconfiguredSettings()
    val today = ShiftDate(2026, 11, 10)
    var selectedPattern: ShiftPatternSystem? = null
    var tutorialCompleted = false
    val uiState =
      CalendarUiState(
        userDisplayName = "User Baru",
        userEmail = "baru@example.com",
        viewedMonth = ShiftYearMonth(2026, 11),
        settings = settings,
        todayScheduleInfo = null,
        calendarDays = emptyList(),
        horizonSummary = null,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          CalendarScreen(
            uiState = uiState,
            onChangeMonth = {},
            onJumpToday = {},
            onJumpToMonth = {},
            onSelectStartDate = {},
            onSelectHorizon = {},
            onSelectDate = {},
            onSyncHolidays = {},
            onSelectShiftPattern = { selectedPattern = it },
            onCompleteSetupTutorial = { tutorialCompleted = true },
          )
        }
      }
    }

    // Auto-opens tutorial wizard on first login when unconfigured
    composeTestRule.onNodeWithTag("setup_tutorial_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutorial_step_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutorial_select_shift_62").performClick()
    assertEquals(ShiftPatternSystem.SHIFT_6_2, selectedPattern)

    // Advance Step 1 -> Step 2 -> Step 3 -> Step 4
    composeTestRule.onNodeWithTag("tutorial_next_button").performClick()
    composeTestRule.onNodeWithTag("tutorial_step_2").assertIsDisplayed()

    composeTestRule.onNodeWithTag("tutorial_next_button").performClick()
    composeTestRule.onNodeWithTag("tutorial_step_3").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutorial_salary_input").assertIsDisplayed()

    composeTestRule.onNodeWithTag("tutorial_next_button").performClick()
    composeTestRule.onNodeWithTag("tutorial_step_4").assertIsDisplayed()

    composeTestRule.onNodeWithTag("tutorial_finish_button").performClick()
    assertTrue(tutorialCompleted)

    // Checklist banner & empty schedule state remain clearly visible on dashboard
    composeTestRule.onNodeWithTag("onboarding_checklist_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("today_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Belum Ada Jadwal Shift").assertIsDisplayed()
  }

  @Test
  fun settingsAndReportScreensShowEmptyDefaultsWithout5000000Salary() {
    val settings = unconfiguredSettings()
    val uiState =
      CalendarUiState(
        userDisplayName = "User Baru",
        userEmail = "baru@example.com",
        viewedMonth = ShiftYearMonth(2026, 11),
        settings = settings,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          SettingsScreen(
            uiState = uiState,
            onSaveBasicSalary = {},
            onSaveAllowance = { _, _, _, _ -> },
            onDeleteAllowance = {},
            onSaveCutoffDay = {},
            onSaveDeductionToggles = { _, _, _, _ -> },
            onSaveShowSalaryFeatures = {},
            onSaveThemeMode = {},
            onSaveThemePreset = {},
            onSaveTextScale = {},
            onSaveLanguage = {},
            onSelectRotationStartDate = {},
            onOpenMembership = {},
            onSyncNow = {},
            onSignOut = {},
            onNavigateToDeveloper = {},
            onSetShiftPatternSystem = {},
            onSetShift62StartPhase = {},
            onSaveShift62Times = { _, _, _, _, _, _ -> },
            onSaveOtPolicy = {},
            onShowFeedback = {},
            requestedSubmenu = SettingsSubmenu.SALARY_ALLOWANCES,
          )
        }
      }
    }

    // Submenu Salary & Allowances should open directly with blank salary field (never prefilled with 5000000)
    composeTestRule.onNodeWithTag("basic_salary_input").assertIsDisplayed()
    composeTestRule.onNodeWithText("5000000").assertDoesNotExist()
  }

  @Test
  fun settingsMenuAndReportShowUnconfiguredShiftAndSalaryPrompts() {
    val settings = unconfiguredSettings()
    val report =
      MonthlyReportSummary(
        yearMonth = ShiftYearMonth(2026, 11),
        periodStartDate = ShiftDate(2026, 11, 1),
        periodEndDate = ShiftDate(2026, 11, 30),
        cutoffDay = 1,
        isFutureMonth = false,
        totalScheduledWorkDays = 0,
        confirmedPresentDays = 0,
        confirmedPagiDays = 0,
        confirmedMalamDays = 0,
        confirmedNormalWorkDays = 0,
        confirmedHolidayWorkDays = 0,
        confirmedOffOvertimeDays = 0,
        unconfirmedWorkDays = 0,
        regularHours = 0,
        normalOvertimeHours = 0,
        holidayOvertimeHours = 0,
        offOvertimeMinutes = 0,
        totalOvertimeMinutes = 0,
        totalWorkedMinutes = 0,
        cutiDays = 0,
        sakitDays = 0,
        unpaidDays = 0,
        basicSalary = 0L,
        fixedMonthlyAllowance = 0L,
        attendanceAllowanceTotal = 0L,
        totalAllowance = 0L,
        allowanceBreakdown = emptyList(),
        hourlyWage = 0.0,
        normalOvertimePay = 0L,
        holidayOvertimePay = 0L,
        offOvertimePay = 0L,
        totalOvertimePay = 0L,
        unpaidDeduction = 0L,
        grossPay = 0L,
        bpjsKesehatanDeduction = 0L,
        bpjsJhtDeduction = 0L,
        bpjsJpDeduction = 0L,
        pph21Deduction = 0L,
        totalTaxAndBpjsDeduction = 0L,
        estimatedTakeHomePay = 0L,
        dailyRows = emptyList(),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          ReportScreen(
            report = report,
            settings = settings,
            onChangeReportMonth = {},
            onJumpToCurrentMonth = {},
            onOpenCalendarForMonth = {},
            onShowFeedback = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("report_unconfigured_schedule_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("report_setup_salary_button").assertIsDisplayed()
  }

  @Test
  fun settingsMenuShowsSetupTutorialCardAndUnconfiguredSummaries() {
    val settings = unconfiguredSettings()
    val uiState =
      CalendarUiState(
        userDisplayName = "User Baru",
        userEmail = "baru@example.com",
        viewedMonth = ShiftYearMonth(2026, 11),
        settings = settings,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          SettingsScreen(
            uiState = uiState,
            onSaveBasicSalary = {},
            onSaveAllowance = { _, _, _, _ -> },
            onDeleteAllowance = {},
            onSaveCutoffDay = {},
            onSaveDeductionToggles = { _, _, _, _ -> },
            onSaveShowSalaryFeatures = {},
            onSaveThemeMode = {},
            onSaveThemePreset = {},
            onSaveTextScale = {},
            onSaveLanguage = {},
            onSelectRotationStartDate = {},
            onOpenMembership = {},
            onSyncNow = {},
            onSignOut = {},
            onNavigateToDeveloper = {},
            onSetShiftPatternSystem = {},
            onSetShift62StartPhase = {},
            onSaveShift62Times = { _, _, _, _, _, _ -> },
            onSaveOtPolicy = {},
            onShowFeedback = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_salary"))
    composeTestRule.onNodeWithTag("settings_menu_shift").assertTextContains("Belum diatur")
    composeTestRule.onNodeWithTag("settings_menu_salary").assertTextContains("Belum diatur")
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_setup_tutorial"))
    composeTestRule.onNodeWithTag("settings_menu_setup_tutorial").assertIsDisplayed()
  }
}
