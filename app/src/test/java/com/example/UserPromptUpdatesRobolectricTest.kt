package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.auth.GoogleAuthManager
import com.example.data.local.AllowanceDao
import com.example.data.local.AllowanceEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.ShiftDao
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AdminPermission
import com.example.data.model.AppLanguage
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DevRole
import com.example.data.model.DeveloperConfig
import com.example.data.model.DonorStatus
import com.example.data.model.HorizonSummary
import com.example.data.model.ScheduleHorizon
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserAccountStatus
import com.example.data.repository.ShiftRepository
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class UserPromptUpdatesRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    userName: String = "",
    themeMode: ThemePreferenceMode = ThemePreferenceMode.LIGHT,
  ) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_000_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = themeMode,
      userName = userName,
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      appLanguage = AppLanguage.INDONESIAN,
    )

  @Test
  fun authScreen_hidesRemovedSyncCopy_andShowsSubtleBrandVersionFooter() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val googleAuthManager = GoogleAuthManager(context)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          AuthScreen(
            googleAuthManager = googleAuthManager,
            onAuthSuccess = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("auth_version_footer").assertIsDisplayed()
    composeTestRule.onNodeWithText("SuperShift byQ App • v${BuildConfig.VERSION_NAME}").assertIsDisplayed()

    composeTestRule.onNodeWithText("Sinkronisasi Cloud Firestore", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Akses Owner & Admin terdeteksi otomatis", substring = true).assertDoesNotExist()
  }

  @Test
  fun settingsScreen_showsGoogleSyncedCopy_andAllowsEditingDisplayName() {
    var savedName: String? = null
    val uiState =
      CalendarUiState(
        userDisplayName = "Rezki Google",
        userEmail = "user@gmail.com",
        settings = baseSettings(userName = "Rezki Shift"),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.LIGHT) {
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
            onSaveDisplayName = { savedName = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_sync_status_text").assertIsDisplayed()
    composeTestRule.onNodeWithText("Tersinkronisasi Akun Google").assertIsDisplayed()
    composeTestRule.onNodeWithText("Cloud Firestore Aktif", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Rezki Shift").assertIsDisplayed()

    composeTestRule.onNodeWithTag("edit_display_name_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("edit_display_name_dialog").assertIsDisplayed()

    composeTestRule.onNodeWithTag("display_name_input").performTextClearance()
    composeTestRule.onNodeWithTag("display_name_input").performTextInput("Budi Baru")
    composeTestRule.onNodeWithTag("save_display_name_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("Budi Baru", savedName)
  }

  @Test
  fun calendarScreen_lightMode_rendersCalendarAndPrioritizesCustomDisplayName() {
    val today = ShiftDate(2026, 11, 22)
    val todaySchedule =
      DayScheduleInfo(
        date = today,
        patternShift = ShiftType.PAGI,
        effectiveShift = ShiftType.PAGI,
        customShift = null,
        isOverridden = false,
        overrideNote = "",
        holiday = null,
        attended = null,
        absenceReason = null,
        startTimeMinutes = null,
        endTimeMinutes = null,
        breakMinutes = null,
        hasReminder = false,
        isWithinHorizon = true,
        isToday = true,
        shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      )
    val uiState =
      CalendarUiState(
        userDisplayName = "Google Default Name",
        userEmail = "worker@gmail.com",
        viewedMonth = ShiftYearMonth(2026, 11),
        settings = baseSettings(userName = "Nama Panggilan User", themeMode = ThemePreferenceMode.LIGHT),
        todayScheduleInfo = todaySchedule,
        calendarDays = listOf(todaySchedule),
        horizonSummary =
          HorizonSummary(
            horizon = ScheduleHorizon.THREE_MONTHS,
            startDate = ShiftDate(2026, 11, 1),
            endDate = ShiftDate(2027, 1, 31),
            totalDays = 92,
            pagiCount = 30,
            soreCount = 0,
            malamCount = 30,
            offCount = 32,
            holidayWorkCount = 0,
          ),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.LIGHT) {
          CalendarScreen(
            uiState = uiState,
            onChangeMonth = {},
            onJumpToday = {},
            onJumpToMonth = {},
            onSelectStartDate = {},
            onSelectHorizon = {},
            onSelectDate = {},
            onSyncHolidays = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Nama Panggilan User", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Google Default Name").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dashboard_lazy_column")
      .performScrollToNode(hasTestTag("shift_calendar_card"))
    composeTestRule.onNodeWithTag("shift_calendar_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calendar_day_2026-11-22").assertIsDisplayed()
  }

  @Test
  fun ownerUnlimitedAndTopDonor_strictlyLockedToVerifiedOwnerOnly() {
    val nonOwnerAdminSession =
      StaffSessionResponse(
        authorized = true,
        uid = "admin-uid",
        email = "admin.staff@gmail.com",
        emailVerified = true,
        accountStatus = UserAccountStatus.ACTIVE,
        role = DevRole.ADMIN,
        adminStatus = StaffAdminStatus.ACTIVE,
        permissions = setOf(AdminPermission.VIEW_DASHBOARD),
        isOwner = false,
        canAccessDeveloperCenter = true,
        isRestricted = false,
        restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = true),
      )
    val nonOwnerState =
      CalendarUiState(
        isDeveloperAccount = true,
        userEmail = "admin.staff@gmail.com",
        sessionState = StaffSessionValidationState.Authorized(nonOwnerAdminSession),
        settings = baseSettings().copy(coinBalance = 10, donationCount = 0, donationCoinsEarned = 0),
      )
    assertFalse(nonOwnerState.isVerifiedOwnerDeveloper)
    assertFalse(nonOwnerState.hasUnlimitedCoins)
    assertEquals(DonorStatus.NONE, nonOwnerState.effectiveDonorStatus)

    val spoofedEmailUnverifiedState =
      CalendarUiState(
        isDeveloperAccount = true,
        userEmail = DeveloperConfig.DEVELOPER_EMAIL,
        sessionState = StaffSessionValidationState.Loading,
        settings = baseSettings().copy(coinBalance = 10, donationCount = 0, donationCoinsEarned = 0),
      )
    assertFalse(spoofedEmailUnverifiedState.isVerifiedOwnerDeveloper)
    assertFalse(spoofedEmailUnverifiedState.hasUnlimitedCoins)
    assertEquals(DonorStatus.NONE, spoofedEmailUnverifiedState.effectiveDonorStatus)
  }

  @Test
  fun saveReminder_reusesExistingEntryForSameDateToPreventDuplicates() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fakeReminderDao = FakeReminderDao()
    val repo =
      ShiftRepository(
        shiftDao = FakeShiftDao(),
        holidayDao = FakeHolidayDao(),
        reminderDao = fakeReminderDao,
        allowanceDao = FakeAllowanceDao(),
        prefsRepository = UserPreferencesRepository(context),
      )

    val saved1 =
      repo.saveReminder(
        ReminderEntity(
          dateIso = "2026-12-01",
          title = "Shift Pagi",
          message = "Masuk 07:00",
          triggerAtMillis = 1_796_083_200_000L,
          minutesBefore = 60,
          isEnabled = true,
        )
      )
    val saved2 =
      repo.saveReminder(
        ReminderEntity(
          dateIso = "2026-12-01",
          title = "Shift Malam",
          message = "Masuk 19:00",
          triggerAtMillis = 1_796_122_800_000L,
          minutesBefore = 30,
          isEnabled = true,
        )
      )

    assertEquals(saved1.id, saved2.id)
    val list = fakeReminderDao.observeAllReminders().first()
    assertEquals(1, list.size)
    assertEquals("Shift Malam", list.first().title)
    assertEquals(30, list.first().minutesBefore)
  }

  private class FakeReminderDao : ReminderDao {
    private val items = MutableStateFlow<List<ReminderEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAllReminders(): Flow<List<ReminderEntity>> = items
    override suspend fun getAllRemindersOnce(): List<ReminderEntity> = items.value
    override suspend fun getEnabledRemindersOnce(): List<ReminderEntity> =
      items.value.filter { it.isEnabled }
    override suspend fun getReminderByDate(dateIso: String): ReminderEntity? =
      items.value.firstOrNull { it.dateIso == dateIso }
    override suspend fun getReminderById(id: Long): ReminderEntity? =
      items.value.firstOrNull { it.id == id }
    override suspend fun getReminderByCloudId(cloudId: String): ReminderEntity? =
      items.value.firstOrNull { it.cloudId == cloudId }
    override suspend fun insertReminder(reminder: ReminderEntity): Long {
      val resolvedId = if (reminder.id > 0L) reminder.id else nextId++
      val stored = reminder.copy(id = resolvedId)
      items.value = items.value.filterNot { it.id == resolvedId } + stored
      return resolvedId
    }
    override suspend fun setReminderEnabled(id: Long, enabled: Boolean) {
      items.value = items.value.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
    }
    override suspend fun deleteReminder(id: Long) {
      items.value = items.value.filterNot { it.id == id }
    }
    override suspend fun deleteReminderByCloudId(cloudId: String) {
      items.value = items.value.filterNot { it.cloudId == cloudId }
    }
    override suspend fun deleteReminderByDate(dateIso: String) {
      items.value = items.value.filterNot { it.dateIso == dateIso }
    }
    override suspend fun clearAllReminders() {
      items.value = emptyList()
    }
  }

  private class FakeShiftDao : ShiftDao {
    private val overrides = MutableStateFlow<List<ShiftOverrideEntity>>(emptyList())
    private val attendance = MutableStateFlow<List<AttendanceEntity>>(emptyList())
    override fun observeAllOverrides(): Flow<List<ShiftOverrideEntity>> = overrides
    override suspend fun getAllOverridesOnce(): List<ShiftOverrideEntity> = overrides.value
    override suspend fun upsertOverride(overrideEntity: ShiftOverrideEntity) {
      overrides.value = overrides.value.filterNot { it.dateIso == overrideEntity.dateIso } + overrideEntity
    }
    override suspend fun upsertOverrides(overrides: List<ShiftOverrideEntity>) {
      val map = this.overrides.value.associateBy { it.dateIso }.toMutableMap()
      overrides.forEach { map[it.dateIso] = it }
      this.overrides.value = map.values.toList()
    }
    override suspend fun deleteOverride(dateIso: String) {
      overrides.value = overrides.value.filterNot { it.dateIso == dateIso }
    }
    override suspend fun clearAllOverrides() {
      overrides.value = emptyList()
    }
    override fun observeAllAttendance(): Flow<List<AttendanceEntity>> = attendance
    override suspend fun getAllAttendanceOnce(): List<AttendanceEntity> = attendance.value
    override suspend fun upsertAttendance(attendance: AttendanceEntity) {
      this.attendance.value = this.attendance.value.filterNot { it.dateIso == attendance.dateIso } + attendance
    }
    override suspend fun upsertAttendances(attendances: List<AttendanceEntity>) {
      val map = this.attendance.value.associateBy { it.dateIso }.toMutableMap()
      attendances.forEach { map[it.dateIso] = it }
      this.attendance.value = map.values.toList()
    }
    override suspend fun deleteAttendance(dateIso: String) {
      attendance.value = attendance.value.filterNot { it.dateIso == dateIso }
    }
    override suspend fun clearAllAttendance() {
      attendance.value = emptyList()
    }
  }

  private class FakeHolidayDao : HolidayDao {
    private val holidays = MutableStateFlow<List<HolidayEntity>>(emptyList())
    override fun observeActiveHolidays(): Flow<List<HolidayEntity>> =
      holidays.map { list -> list.filter { !it.isDeleted } }
    override suspend fun getActiveHolidaysOnce(): List<HolidayEntity> =
      holidays.value.filter { !it.isDeleted }
    override suspend fun getHolidaysForYearIncludingDeleted(year: Int): List<HolidayEntity> =
      holidays.value.filter { it.year == year }
    override suspend fun getCustomOrDeletedHolidaysOnce(): List<HolidayEntity> =
      holidays.value.filter { it.isManual || it.isDeleted }
    override suspend fun countActiveHolidaysForYear(year: Int): Int =
      holidays.value.count { it.year == year && !it.isDeleted }
    override suspend fun upsertHoliday(holiday: HolidayEntity) {
      holidays.value = holidays.value.filterNot { it.dateIso == holiday.dateIso } + holiday
    }
    override suspend fun upsertHolidays(holidays: List<HolidayEntity>) {
      val map = this.holidays.value.associateBy { it.dateIso }.toMutableMap()
      holidays.forEach { map[it.dateIso] = it }
      this.holidays.value = map.values.toList()
    }
    override suspend fun hardDeleteManualHoliday(dateIso: String) {
      holidays.value = holidays.value.filterNot { it.dateIso == dateIso && it.isManual }
    }
    override suspend fun softDeleteHoliday(dateIso: String) {
      holidays.value = holidays.value.map { if (it.dateIso == dateIso) it.copy(isDeleted = true) else it }
    }
    override suspend fun clearAllHolidays() {
      holidays.value = emptyList()
    }
  }

  private class FakeAllowanceDao : AllowanceDao {
    private val allowances = MutableStateFlow<List<AllowanceEntity>>(emptyList())
    override fun observeAllAllowances(): Flow<List<AllowanceEntity>> = allowances
    override suspend fun getAllAllowancesOnce(): List<AllowanceEntity> = allowances.value
    override suspend fun getAllowanceById(id: Long): AllowanceEntity? =
      allowances.value.firstOrNull { it.id == id }
    override suspend fun getAllowanceByCloudId(cloudId: String): AllowanceEntity? =
      allowances.value.firstOrNull { it.cloudId == cloudId }
    override suspend fun upsertAllowance(allowance: AllowanceEntity): Long {
      val id = if (allowance.id > 0L) allowance.id else (allowances.value.maxOfOrNull { it.id } ?: 0L) + 1L
      allowances.value = allowances.value.filterNot { it.id == id } + allowance.copy(id = id)
      return id
    }
    override suspend fun deleteAllowance(id: Long) {
      allowances.value = allowances.value.filterNot { it.id == id }
    }
    override suspend fun deleteAllowanceByCloudId(cloudId: String) {
      allowances.value = allowances.value.filterNot { it.cloudId == cloudId }
    }
    override suspend fun clearAllAllowances() {
      allowances.value = emptyList()
    }
  }
}
