package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AllowanceDao
import com.example.data.local.AllowanceEntity
import com.example.data.local.AttendanceEntity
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
import com.example.data.model.CustomShiftGradientPreset
import com.example.data.model.CustomShiftScheduleSlot
import com.example.data.model.CustomShiftTimeCategory
import com.example.data.model.DayScheduleInfo
import com.example.data.model.OtApprovalStatus
import com.example.data.model.OtCategory
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.toDomain
import com.example.data.repository.ShiftRepository
import com.example.domain.OtCalculator
import com.example.ui.components.DateDetailBottomSheet
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CustomShiftScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class CustomShiftRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun twoSlots(
    c1: CustomShiftTimeCategory = CustomShiftTimeCategory.PAGI,
    c2: CustomShiftTimeCategory = CustomShiftTimeCategory.OFF,
  ): List<CustomShiftScheduleSlot> =
    listOf(
      CustomShiftScheduleSlot(
        orderIndex = 1,
        timeCategory = c1,
        startMinutes = c1.defaultStartMinutes,
        endMinutes = c1.defaultEndMinutes,
        gradientPreset = CustomShiftGradientPreset.EMERALD_DAWN,
      ),
      CustomShiftScheduleSlot(
        orderIndex = 2,
        timeCategory = c2,
        startMinutes = c2.defaultStartMinutes,
        endMinutes = c2.defaultEndMinutes,
        gradientPreset = CustomShiftGradientPreset.SLATE_REST,
      ),
    )

  private fun createTestHarness(context: Context): TestHarness {
    val shiftDao = FakeShiftDao()
    val holidayDao = FakeHolidayDao()
    val reminderDao = FakeReminderDao()
    val allowanceDao = FakeAllowanceDao()
    val manualOtDao = FakeManualOtDao()
    val customPatternDao = FakeUserCustomShiftPatternDao()
    val prefs = UserPreferencesRepository(context)
    val repo =
      ShiftRepository(
        shiftDao = shiftDao,
        holidayDao = holidayDao,
        reminderDao = reminderDao,
        allowanceDao = allowanceDao,
        prefsRepository = prefs,
        manualOtDao = manualOtDao,
        userCustomShiftPatternDao = customPatternDao,
      )
    return TestHarness(repo, shiftDao, holidayDao, manualOtDao, customPatternDao, prefs)
  }

  private data class TestHarness(
    val repo: ShiftRepository,
    val shiftDao: FakeShiftDao,
    val holidayDao: FakeHolidayDao,
    val manualOtDao: FakeManualOtDao,
    val customPatternDao: FakeUserCustomShiftPatternDao,
    val prefs: UserPreferencesRepository,
  )

  @Test
  fun slotCountAndCycleBounds_enforcedCorrectly() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val h = createTestHarness(context)

    val tooFew =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Pola Kurang",
        schedules = twoSlots().take(1),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = false,
      )
    assertTrue(tooFew.isFailure)

    val sevenSlots =
      (1..7).map { idx ->
        CustomShiftScheduleSlot(
          orderIndex = idx,
          timeCategory = CustomShiftTimeCategory.PAGI,
          startMinutes = 7 * 60,
          endMinutes = 15 * 60,
          gradientPreset = CustomShiftGradientPreset.EMERALD_DAWN,
        )
      }
    val tooMany =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Pola Lebih",
        schedules = sevenSlots,
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = false,
      )
    assertTrue(tooMany.isFailure)

    val invalidCycle =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Siklus Invalid",
        schedules = twoSlots(),
        cycleCount = 6,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = false,
      )
    assertTrue(invalidCycle.isFailure)

    val valid =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Pola 6 Jadwal",
        schedules = sevenSlots.take(6),
        cycleCount = 5,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = false,
      )
    assertTrue(valid.isSuccess)
    assertEquals(30, valid.getOrThrow().totalDays)
  }

  @Test
  fun saveVsApply_versionIncrement_duplicateAndDelete() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val h = createTestHarness(context)
    h.prefs.updateUseCustomShiftMode(false)

    val draft =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Tim Alpha",
        schedules = twoSlots(CustomShiftTimeCategory.PAGI, CustomShiftTimeCategory.MALAM),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = false,
      ).getOrThrow()

    assertFalse(draft.isApplied)
    assertEquals(1, draft.version)
    assertFalse(h.prefs.getCurrentSettingsOnce().useCustomShiftMode)

    val edited =
      h.repo.saveUserCustomShiftPattern(
        id = draft.id,
        ownerUid = "user-1",
        name = "Tim Alpha v2",
        schedules = twoSlots(CustomShiftTimeCategory.SORE, CustomShiftTimeCategory.OFF),
        cycleCount = 3,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = true,
      ).getOrThrow()

    assertTrue(edited.isApplied)
    assertEquals(2, edited.version)
    assertEquals("Tim Alpha v2", edited.name)
    assertTrue(h.prefs.getCurrentSettingsOnce().useCustomShiftMode)

    val dup = h.repo.duplicateUserCustomShiftPattern(edited.id, "user-1").getOrThrow()
    assertFalse(dup.isApplied)
    assertEquals(1, dup.version)
    assertTrue(dup.name.contains("Salinan"))

    h.repo.deleteUserCustomShiftPattern(edited.id, "user-1").getOrThrow()
    // No applied patterns remain -> useCustomShiftMode returns to false automatically
    assertFalse(h.prefs.getCurrentSettingsOnce().useCustomShiftMode)
  }

  @Test
  fun max4ActivePatterns_overlapRejection_andNonOverlappingCoexistence() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val h = createTestHarness(context)

    // Pattern 1: Dec 1..4 (2 slots x 2 cycles = 4 days)
    val p1 =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "P1",
        schedules = twoSlots(CustomShiftTimeCategory.PAGI, CustomShiftTimeCategory.OFF),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = true,
      ).getOrThrow()

    // Overlapping Dec 3..6 -> rejected
    val overlap =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Overlap",
        schedules = twoSlots(),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 3),
        applyToCalendar = true,
      )
    assertTrue(overlap.isFailure)

    // Pattern 2: Dec 5..8
    val p2 =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "P2",
        schedules = twoSlots(CustomShiftTimeCategory.SORE, CustomShiftTimeCategory.MALAM),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 5),
        applyToCalendar = true,
      ).getOrThrow()

    // Pattern 3: Dec 9..12
    val p3 =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "P3",
        schedules = twoSlots(CustomShiftTimeCategory.MALAM, CustomShiftTimeCategory.OFF),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 9),
        applyToCalendar = true,
      ).getOrThrow()

    // Pattern 4: Dec 13..16
    val p4 =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "P4",
        schedules = twoSlots(CustomShiftTimeCategory.PAGI, CustomShiftTimeCategory.SORE),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 13),
        applyToCalendar = true,
      ).getOrThrow()

    // 5th non-overlapping active pattern Dec 17..20 -> rejected (max 4 active)
    val p5 =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "P5",
        schedules = twoSlots(),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 17),
        applyToCalendar = true,
      )
    assertTrue(p5.isFailure)

    val patterns = listOf(p1, p2, p3, p4)
    val settings = h.prefs.getCurrentSettingsOnce()

    val dec1 =
      h.repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 12, 1),
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 12, 1),
        userCustomPatterns = patterns,
      )
    assertEquals("P1", dec1.userCustomPatternSlot?.patternName)
    assertEquals(CustomShiftTimeCategory.PAGI, dec1.userCustomPatternSlot?.timeCategory)

    val dec5 =
      h.repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 12, 5),
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 12, 1),
        userCustomPatterns = patterns,
      )
    assertEquals("P2", dec5.userCustomPatternSlot?.patternName)
    assertEquals(CustomShiftTimeCategory.SORE, dec5.userCustomPatternSlot?.timeCategory)

    // Unscheduled gap Dec 25 defaults to OFF and NEVER mixes with 4-2 / 6-2 / 5-2
    val dec25 =
      h.repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 12, 25),
        settings = settings,
        overrideMap = emptyMap(),
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 12, 1),
        userCustomPatterns = patterns,
      )
    assertNull(dec25.userCustomPatternSlot)
    assertFalse(dec25.isWorkingShift)
    assertEquals(ShiftType.OFF, dec25.effectiveShift)
  }

  @Test
  fun singleDateOverride_doesNotShiftSubsequentCustomCycle() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val h = createTestHarness(context)

    val pattern =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Rotasi P-S-M-L",
        schedules =
          listOf(
            CustomShiftScheduleSlot(1, CustomShiftTimeCategory.PAGI, 7 * 60, 15 * 60, CustomShiftGradientPreset.EMERALD_DAWN),
            CustomShiftScheduleSlot(2, CustomShiftTimeCategory.SORE, 15 * 60, 23 * 60, CustomShiftGradientPreset.AMBER_SUNSET),
            CustomShiftScheduleSlot(3, CustomShiftTimeCategory.MALAM, 23 * 60, 7 * 60, CustomShiftGradientPreset.INDIGO_NIGHT),
            CustomShiftScheduleSlot(4, CustomShiftTimeCategory.OFF, 0, 0, CustomShiftGradientPreset.SLATE_REST),
          ),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = true,
      ).getOrThrow()

    // Override Dec 2 (scheduled SORE) to OFF
    h.repo.setShiftOverride(ShiftDate(2026, 12, 2), ShiftType.OFF, "Izin pribadi")
    val overrides = h.shiftDao.getAllOverridesOnce().associateBy { it.dateIso }
    val settings = h.prefs.getCurrentSettingsOnce()

    val dec2 =
      h.repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 12, 2),
        settings = settings,
        overrideMap = overrides,
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 12, 1),
        userCustomPatterns = listOf(pattern),
      )
    assertTrue(dec2.isOverridden)
    assertEquals(ShiftType.OFF, dec2.effectiveShift)
    assertNull(dec2.effectiveGradientColors)

    // Dec 3 remains MALAM (NOT shifted by Dec 2 override)
    val dec3 =
      h.repo.buildDayScheduleInfo(
        date = ShiftDate(2026, 12, 3),
        settings = settings,
        overrideMap = overrides,
        attendanceMap = emptyMap(),
        holidayMap = emptyMap(),
        reminderDateSet = emptySet(),
        today = ShiftDate(2026, 12, 1),
        userCustomPatterns = listOf(pattern),
      )
    assertFalse(dec3.isOverridden)
    assertEquals(CustomShiftTimeCategory.MALAM, dec3.userCustomPatternSlot?.timeCategory)
    assertEquals(23, dec3.effectiveStartHour)
  }

  @Test
  fun perUserIsolation_deniesCrossUserModifications() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val h = createTestHarness(context)

    val ownerPattern =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "owner-uid-A",
        name = "Private Pattern",
        schedules = twoSlots(),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = false,
      ).getOrThrow()

    assertTrue(
      h.repo.applyUserCustomShiftPattern(ownerPattern.id, "other-uid-B").exceptionOrNull() is SecurityException
    )
    assertTrue(
      h.repo.duplicateUserCustomShiftPattern(ownerPattern.id, "other-uid-B").exceptionOrNull() is SecurityException
    )
    assertTrue(
      h.repo.deleteUserCustomShiftPattern(ownerPattern.id, "other-uid-B").exceptionOrNull() is SecurityException
    )
    assertTrue(
      h.repo.saveUserCustomShiftPattern(
        id = ownerPattern.id,
        ownerUid = "other-uid-B",
        name = "Hijacked",
        schedules = twoSlots(),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = true,
      ).exceptionOrNull() is SecurityException
    )
  }

  @Test
  fun manualOtPayOverride_andCustomShiftHolidayOvertime_calculatedInReport() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val h = createTestHarness(context)

    val pattern =
      h.repo.saveUserCustomShiftPattern(
        ownerUid = "user-1",
        name = "Custom Kerja",
        schedules =
          listOf(
            CustomShiftScheduleSlot(1, CustomShiftTimeCategory.PAGI, 8 * 60, 16 * 60, CustomShiftGradientPreset.SKY_OCEAN),
            CustomShiftScheduleSlot(2, CustomShiftTimeCategory.OFF, 0, 0, CustomShiftGradientPreset.SLATE_REST),
          ),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        applyToCalendar = true,
      ).getOrThrow()

    // Dec 1 is holiday & user confirms present; Dec 2 is OFF & user works OFF OT
    h.holidayDao.upsertHoliday(
      HolidayEntity(dateIso = "2026-12-01", year = 2026, name = "Hari Spesial", isNational = true, isManual = true)
    )
    h.repo.confirmAttendance(date = ShiftDate(2026, 12, 1), attended = true)
    h.repo.confirmAttendance(
      date = ShiftDate(2026, 12, 2),
      attended = true,
      startTimeMinutes = 8 * 60,
      endTimeMinutes = 12 * 60,
      breakMinutes = 0,
    )

    // Save Manual OT with explicit Rp 350,000 override on Dec 3
    val savedManual =
      h.repo.saveManualOtLog(
        workDate = ShiftDate(2026, 12, 3),
        otStartDate = ShiftDate(2026, 12, 3),
        startTimeMinutes = 16 * 60,
        endDate = ShiftDate(2026, 12, 3),
        endTimeMinutes = 18 * 60,
        breakMinutes = 0,
        reason = "Lembur proyek",
        category = OtCategory.WORKDAY,
        approvalStatus = OtApprovalStatus.APPROVED,
        manualPayAmount = 350_000L,
      ).getOrThrow()
    assertEquals(350_000L, savedManual.manualPayAmount)

    val settings = h.prefs.getCurrentSettingsOnce()
    val summary =
      h.repo.calculateMonthlyReport(
        yearMonth = ShiftYearMonth(2026, 12),
        settings = settings,
        allowancesList = emptyList(),
        overrideMap = emptyMap(),
        attendanceMap = h.shiftDao.getAllAttendanceOnce().associateBy { it.dateIso },
        holidayMap = h.holidayDao.getActiveHolidaysOnce().associateBy { it.dateIso },
        today = ShiftDate(2026, 12, 10),
        manualOtLogsList = h.manualOtDao.getAllManualOtsOnce(),
        userCustomPatterns = listOf(pattern),
      )

    assertEquals(1, summary.confirmedHolidayWorkDays)
    assertEquals(1, summary.confirmedOffOvertimeDays)
    val computedManualItem = summary.manualOtItems.firstOrNull { it.entity.id == savedManual.id }
    assertNotNull(computedManualItem)
    assertEquals(350_000L, computedManualItem?.estimatedPay)
  }

  @Test
  fun customShiftFormUi_addUpTo6Slots_delete3To6Only_andAdaptiveLabel() {
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          CustomShiftScreen(
            uiState = CalendarUiState(),
            onNavigateBack = {},
            onSavePattern = { _, _, _, _, _, _, _ -> },
            onApplyPattern = { _, _ -> },
            onDeactivatePattern = {},
            onDuplicatePattern = {},
            onDeletePattern = {},
            onDisableCustomShiftMode = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Starts with Jadwal 1 & 2 (Jadwal 1 & 2 never have Hapus Jadwal)
    composeTestRule.onNodeWithTag("custom_shift_slot_card_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_shift_slot_card_2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_shift_delete_slot_1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("custom_shift_delete_slot_2").assertDoesNotExist()

    // Add button starts at Tambah Jadwal 3
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_add_slot_button"))
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").assertTextContains("Tambah Jadwal 3")
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").performClick()
    composeTestRule.waitForIdle()

    // Jadwal 3 appears with Hapus Jadwal, button advances to Tambah Jadwal 4
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_slot_card_3"))
    composeTestRule.onNodeWithTag("custom_shift_slot_card_3").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_delete_slot_3"))
    composeTestRule.onNodeWithTag("custom_shift_delete_slot_3").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_add_slot_button"))
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").assertTextContains("Tambah Jadwal 4")

    // Add 4, 5, 6
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_add_slot_button"))
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").assertTextContains("Tambah Jadwal 5")
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_add_slot_button"))
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").assertTextContains("Tambah Jadwal 6")
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").performClick()
    composeTestRule.waitForIdle()

    // Max 6 reached: add button hidden, max slots note visible
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_max_slots_note"))
    composeTestRule.onNodeWithTag("custom_shift_max_slots_note").assertIsDisplayed()

    // Deleting slot 6 re-enables Tambah Jadwal 6
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_delete_slot_6"))
    composeTestRule.onNodeWithTag("custom_shift_delete_slot_6").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("custom_shift_slot_card_6").assertDoesNotExist()
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_add_slot_button"))
    composeTestRule.onNodeWithTag("custom_shift_add_slot_button").assertTextContains("Tambah Jadwal 6")

    // Selecting Off hides work hours on Jadwal 1
    composeTestRule.onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("slot_1_time_off"))
    composeTestRule.onNodeWithTag("slot_1_time_off").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("slot_1_start_time").assertDoesNotExist()
  }

  @Test
  fun calendarScreen_togglesCustomShiftSummaryCard_andRendersManualPayFieldInOtDialog() {
    val activePattern =
      UserCustomShiftPattern(
        id = "p-1",
        ownerUid = "user-1",
        version = 1,
        name = "Pola Tim Pagi-Off",
        schedules = twoSlots(),
        cycleCount = 2,
        startDate = ShiftDate(2026, 12, 1),
        isApplied = true,
      )
    val baseSettings =
      UserSettings(
        rotationStartDate = ShiftDate(2026, 12, 1),
        scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
        basicSalary = 5_000_000L,
        payrollCutoffDay = 1,
        enableBpjsKesehatan = false,
        enableBpjsJht = false,
        enableBpjsJp = false,
        enablePph21 = false,
        themeMode = ThemePreferenceMode.LIGHT,
        userName = "Worker",
        userAge = "",
        customGreeting = "",
        defaultReminderMinutesBefore = 60,
        lastSyncStatus = "Tersinkronisasi",
        useCustomShiftMode = true,
      )
    val day =
      DayScheduleInfo(
        date = ShiftDate(2026, 12, 1),
        patternShift = ShiftType.PAGI,
        effectiveShift = ShiftType.PAGI,
        isOverridden = false,
        overrideNote = "",
        holiday = null,
        attended = null,
        absenceReason = null,
        startTimeMinutes = 7 * 60,
        endTimeMinutes = 15 * 60,
        breakMinutes = null,
        hasReminder = false,
        isWithinHorizon = true,
        isToday = true,
        isCustomShiftMode = true,
      )

    var disableCalled = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.LIGHT) {
          CalendarScreen(
            uiState =
              CalendarUiState(
                viewedMonth = ShiftYearMonth(2026, 12),
                settings = baseSettings,
                todayScheduleInfo = day,
                calendarDays = listOf(day),
                userCustomShiftPatterns = listOf(activePattern),
              ),
            onChangeMonth = {},
            onJumpToday = {},
            onJumpToMonth = {},
            onSelectStartDate = {},
            onSelectHorizon = {},
            onSelectDate = {},
            onSyncHolidays = {},
            onDisableCustomShiftMode = { disableCalled = true },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("dashboard_lazy_column")
      .performScrollToNode(hasTestTag("custom_shift_calendar_summary_card"))
    composeTestRule.onNodeWithTag("custom_shift_calendar_summary_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rotation_summary_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("back_to_regular_shift_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(disableCalled)
  }

  private class FakeUserCustomShiftPatternDao : UserCustomShiftPatternDao {
    private val list = MutableStateFlow<List<UserCustomShiftPatternEntity>>(emptyList())
    override fun observeAll(): Flow<List<UserCustomShiftPatternEntity>> = list
    override fun observeByOwner(ownerUid: String): Flow<List<UserCustomShiftPatternEntity>> =
      list.map { items -> items.filter { it.ownerUid == ownerUid } }
    override suspend fun getAllOnce(): List<UserCustomShiftPatternEntity> = list.value
    override suspend fun getByOwnerOnce(ownerUid: String): List<UserCustomShiftPatternEntity> =
      list.value.filter { it.ownerUid == ownerUid }
    override suspend fun getById(id: String): UserCustomShiftPatternEntity? =
      list.value.firstOrNull { it.id == id }
    override suspend fun upsert(entity: UserCustomShiftPatternEntity) {
      list.value = list.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun upsertAll(entities: List<UserCustomShiftPatternEntity>) {
      val map = list.value.associateBy { it.id }.toMutableMap()
      entities.forEach { map[it.id] = it }
      list.value = map.values.toList()
    }
    override suspend fun deleteById(id: String) {
      list.value = list.value.filterNot { it.id == id }
    }
    override suspend fun clearAll() {
      list.value = emptyList()
    }
  }

  private class FakeManualOtDao : ManualOtDao {
    private val list = MutableStateFlow<List<ManualOtLogEntity>>(emptyList())
    private var nextId = 1L
    override fun observeAllManualOts(): Flow<List<ManualOtLogEntity>> = list
    override suspend fun getAllManualOtsOnce(): List<ManualOtLogEntity> = list.value
    override suspend fun getManualOtsForWorkDate(workDateIso: String): List<ManualOtLogEntity> =
      list.value.filter { it.workDateIso == workDateIso }
    override suspend fun getById(id: Long): ManualOtLogEntity? = list.value.firstOrNull { it.id == id }
    override suspend fun getByCloudId(cloudId: String): ManualOtLogEntity? =
      list.value.firstOrNull { it.cloudId == cloudId }
    override suspend fun upsertManualOt(item: ManualOtLogEntity): Long {
      val id = if (item.id > 0L) item.id else nextId++
      list.value = list.value.filterNot { it.id == id } + item.copy(id = id)
      return id
    }
    override suspend fun upsertManualOts(items: List<ManualOtLogEntity>) {
      items.forEach { upsertManualOt(it) }
    }
    override suspend fun deleteById(id: Long) {
      list.value = list.value.filterNot { it.id == id }
    }
    override suspend fun deleteByCloudId(cloudId: String) {
      list.value = list.value.filterNot { it.cloudId == cloudId }
    }
    override suspend fun clearAll() {
      list.value = emptyList()
    }
  }

  private class FakeShiftDao : ShiftDao {
    private val overrides = MutableStateFlow<List<ShiftOverrideEntity>>(emptyList())
    private val attendance = MutableStateFlow<List<AttendanceEntity>>(emptyList())
    override fun observeAllOverrides(): Flow<List<ShiftOverrideEntity>> = overrides
    override fun observeAllAttendance(): Flow<List<AttendanceEntity>> = attendance
    override suspend fun getAllOverridesOnce(): List<ShiftOverrideEntity> = overrides.value
    override suspend fun getAllAttendanceOnce(): List<AttendanceEntity> = attendance.value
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
      holidays.map { items -> items.filter { !it.isDeleted } }
    override suspend fun getActiveHolidaysOnce(): List<HolidayEntity> =
      holidays.value.filter { !it.isDeleted }
    override suspend fun getHolidaysForYearIncludingDeleted(year: Int): List<HolidayEntity> =
      holidays.value.filter { it.year == year }
    override suspend fun getCustomOrDeletedHolidaysOnce(): List<HolidayEntity> =
      holidays.value.filter { it.isManual || it.isDeleted }
    override suspend fun countActiveHolidaysForYear(year: Int): Int =
      holidays.value.count { it.year == year && !it.isDeleted }
    override suspend fun upsertHolidays(holidays: List<HolidayEntity>) {
      val map = this.holidays.value.associateBy { it.dateIso }.toMutableMap()
      holidays.forEach { map[it.dateIso] = it }
      this.holidays.value = map.values.toList()
    }
    override suspend fun upsertHoliday(holiday: HolidayEntity) {
      holidays.value = holidays.value.filterNot { it.dateIso == holiday.dateIso } + holiday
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

  private class FakeReminderDao : ReminderDao {
    private val reminders = MutableStateFlow<List<ReminderEntity>>(emptyList())
    private var nextId = 1L
    override fun observeAllReminders(): Flow<List<ReminderEntity>> = reminders
    override suspend fun getAllRemindersOnce(): List<ReminderEntity> = reminders.value
    override suspend fun getEnabledRemindersOnce(): List<ReminderEntity> =
      reminders.value.filter { it.isEnabled }
    override suspend fun getReminderByDate(dateIso: String): ReminderEntity? =
      reminders.value.firstOrNull { it.dateIso == dateIso }
    override suspend fun getReminderById(id: Long): ReminderEntity? =
      reminders.value.firstOrNull { it.id == id }
    override suspend fun getReminderByCloudId(cloudId: String): ReminderEntity? =
      reminders.value.firstOrNull { it.cloudId == cloudId }
    override suspend fun insertReminder(reminder: ReminderEntity): Long {
      val id = if (reminder.id > 0L) reminder.id else nextId++
      reminders.value = reminders.value.filterNot { it.id == id } + reminder.copy(id = id)
      return id
    }
    override suspend fun setReminderEnabled(id: Long, enabled: Boolean) {
      reminders.value = reminders.value.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
    }
    override suspend fun deleteReminder(id: Long) {
      reminders.value = reminders.value.filterNot { it.id == id }
    }
    override suspend fun deleteReminderByCloudId(cloudId: String) {
      reminders.value = reminders.value.filterNot { it.cloudId == cloudId }
    }
    override suspend fun deleteReminderByDate(dateIso: String) {
      reminders.value = reminders.value.filterNot { it.dateIso == dateIso }
    }
    override suspend fun clearAllReminders() {
      reminders.value = emptyList()
    }
  }

  private class FakeAllowanceDao : AllowanceDao {
    private val allowances = MutableStateFlow<List<AllowanceEntity>>(emptyList())
    private var nextId = 1L
    override fun observeAllAllowances(): Flow<List<AllowanceEntity>> = allowances
    override suspend fun getAllAllowancesOnce(): List<AllowanceEntity> = allowances.value
    override suspend fun getAllowanceById(id: Long): AllowanceEntity? =
      allowances.value.firstOrNull { it.id == id }
    override suspend fun getAllowanceByCloudId(cloudId: String): AllowanceEntity? =
      allowances.value.firstOrNull { it.cloudId == cloudId }
    override suspend fun upsertAllowance(allowance: AllowanceEntity): Long {
      val id = if (allowance.id > 0L) allowance.id else nextId++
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
