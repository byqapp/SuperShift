package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.HolidayEntity
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.CustomShiftGradientPreset
import com.example.data.model.CustomShiftScheduleSlot
import com.example.data.model.CustomShiftTimeCategory
import com.example.data.model.DayScheduleInfo
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.SpecialLeaveType
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserCustomShiftPattern
import com.example.data.repository.ShiftRepository
import com.example.domain.LeaveCalculator
import com.example.domain.LeaveSummary
import com.example.domain.LeaveValidationResult
import com.example.domain.PaydayCalculator
import com.example.ui.components.DateDetailBottomSheet
import com.example.ui.components.ShiftLivePhase
import com.example.ui.components.SmartShiftControlCard
import com.example.ui.components.computeShiftLiveProgress
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.AppearanceSubmenuContent
import com.example.ui.screens.CustomShiftScreen
import com.example.ui.screens.SalaryAllowancesSubmenuContent
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.theme.buildThemeTokens
import com.example.ui.viewmodel.CalendarUiState
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SmartControlPaydayLeaveTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    pattern: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
    paydayDayOfMonth: Int = 25,
    cardStyle: HomeHeroCardStyle = HomeHeroCardStyle.SMART_SHIFT_CONTROL,
    useCustomShiftMode: Boolean = false,
  ): UserSettings =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 12, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 6_000_000L,
      payrollCutoffDay = 1,
      paydayDayOfMonth = paydayDayOfMonth,
      homeHeroCardStyle = cardStyle,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.DARK,
      userName = "Rani",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Siap",
      themePreset = AppThemePreset.DEFAULT,
      shiftPatternSystem = pattern,
      useCustomShiftMode = useCustomShiftMode,
      appLanguage = AppLanguage.INDONESIAN,
      isShiftScheduleConfigured = true,
      isSalaryConfigured = true,
      setupTutorialCompleted = true,
    )

  private fun dayInfo(
    date: ShiftDate,
    shift: ShiftType,
    pattern: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
    attended: Boolean? = null,
  ): DayScheduleInfo =
    DayScheduleInfo(
      date = date,
      patternShift = shift,
      effectiveShift = shift,
      customShift = null,
      isOverridden = false,
      overrideNote = "",
      holiday = null,
      attended = attended,
      absenceReason = null,
      startTimeMinutes = null,
      endTimeMinutes = null,
      breakMinutes = null,
      hasReminder = false,
      isWithinHorizon = true,
      isToday = date == ShiftDate(2026, 12, 13),
      shiftPatternSystem = pattern,
    )

  @Test
  fun paydayCalculator_advancesWeekendsAndBankHolidaysToLastBusinessDay() {
    val (sched1, eff1) = PaydayCalculator.resolveForMonth(ShiftYearMonth(2026, 12), 15, emptyMap())
    assertEquals(ShiftDate(2026, 12, 15), eff1)
    assertEquals(sched1, eff1)

    val (sched2, eff2) = PaydayCalculator.resolveForMonth(ShiftYearMonth(2026, 12), 26, emptyMap())
    assertEquals(ShiftDate(2026, 12, 26), sched2)
    assertEquals(ShiftDate(2026, 12, 25), eff2)

    val holidayMap =
      mapOf(
        "2026-12-25" to
          HolidayEntity(
            dateIso = "2026-12-25",
            name = "Hari Raya Natal",
            year = 2026,
            isManual = false,
          )
      )
    val (_, eff3) = PaydayCalculator.resolveForMonth(ShiftYearMonth(2026, 12), 26, holidayMap)
    assertEquals(ShiftDate(2026, 12, 24), eff3)

    val (sched4, eff4) = PaydayCalculator.resolveForMonth(ShiftYearMonth(2026, 2), 31, emptyMap())
    assertEquals(ShiftDate(2026, 2, 28), sched4)
    assertEquals(ShiftDate(2026, 2, 27), eff4)

    val nextRes = PaydayCalculator.resolveNextPayday(25, holidayMap, ShiftDate(2026, 12, 20))
    assertEquals(ShiftDate(2026, 12, 24), nextRes?.effectiveDate)
    assertEquals(4, nextRes?.daysRemaining)
    assertTrue(nextRes?.wasAdjustedForNonBankDay == true)
  }

  @Test
  fun leaveCalculator_skipsOffDaysWhenStartingOnMalam2In42Pattern() {
    val settings = baseSettings(pattern = ShiftPatternSystem.SHIFT_4_2)
    val isWorkingDay: (ShiftDate) -> Boolean = { candidate ->
      ShiftRepository.isScheduledWorkingDay(candidate, settings)
    }

    assertTrue(isWorkingDay(ShiftDate(2026, 12, 4)))
    assertFalse(isWorkingDay(ShiftDate(2026, 12, 5)))
    assertFalse(isWorkingDay(ShiftDate(2026, 12, 6)))
    assertTrue(isWorkingDay(ShiftDate(2026, 12, 7)))
    assertTrue(isWorkingDay(ShiftDate(2026, 12, 8)))

    val resolved =
      LeaveCalculator.resolveWorkdayLeaveDates(
        startDate = ShiftDate(2026, 12, 4),
        daysCount = 3,
        isWorkingDay = isWorkingDay,
      )
    assertEquals(
      listOf(
        ShiftDate(2026, 12, 4),
        ShiftDate(2026, 12, 7),
        ShiftDate(2026, 12, 8),
      ),
      resolved,
    )

    val validation =
      LeaveCalculator.validateLeaveApplication(
        startDate = ShiftDate(2026, 12, 4),
        daysCount = 3,
        specialLeaveType = SpecialLeaveType.MENIKAH,
        summary = LeaveSummary(),
        attendanceMap = emptyMap(),
        isEnglish = false,
        isWorkingDay = isWorkingDay,
      )
    assertTrue(validation is LeaveValidationResult.Valid)
  }

  @Test
  fun customShiftPattern_supportsSingleCycle1xWithoutRepetition() {
    val pattern =
      UserCustomShiftPattern(
        id = "p-1x",
        ownerUid = "uid-test",
        name = "Pola 1x Proyek",
        schedules =
          listOf(
            CustomShiftScheduleSlot(
              orderIndex = 1,
              timeCategory = CustomShiftTimeCategory.PAGI,
              startMinutes = 7 * 60,
              endMinutes = 19 * 60,
              gradientPreset = CustomShiftGradientPreset.EMERALD_DAWN,
            ),
            CustomShiftScheduleSlot(
              orderIndex = 2,
              timeCategory = CustomShiftTimeCategory.MALAM,
              startMinutes = 19 * 60,
              endMinutes = 7 * 60,
              gradientPreset = CustomShiftGradientPreset.INDIGO_NIGHT,
            ),
            CustomShiftScheduleSlot(
              orderIndex = 3,
              timeCategory = CustomShiftTimeCategory.OFF,
              startMinutes = 0,
              endMinutes = 0,
              gradientPreset = CustomShiftGradientPreset.SLATE_REST,
            ),
          ),
        cycleCount = 1,
        startDate = ShiftDate(2026, 12, 1),
        isApplied = true,
      )
    assertEquals(3, pattern.totalDays)
    assertEquals(ShiftDate(2026, 12, 3), pattern.endDate)
    assertEquals(1, pattern.slotForDate(ShiftDate(2026, 12, 1))?.first)
    assertEquals(CustomShiftTimeCategory.OFF, pattern.slotForDate(ShiftDate(2026, 12, 3))?.second?.timeCategory)
    assertNull(pattern.slotForDate(ShiftDate(2026, 12, 4)))
  }

  @Test
  fun allThemes_haveMutuallyDistinctShiftAndOffAndHolidayColors() {
    AppThemeId.entries.forEach { themeId ->
      listOf(false, true).forEach { isDark ->
        val tokens = buildThemeTokens(themeId = themeId, isDark = isDark, liquidGlassEnabled = false)
        val bgColors = listOf(tokens.shiftPagiBg, tokens.shiftSoreBg, tokens.shiftMalamBg, tokens.shiftOffBg)
        assertEquals(
          "Shift bg colors must all be distinct in $themeId (isDark=$isDark)",
          4,
          bgColors.distinct().size,
        )
        assertNotEquals(
          "Pagi vs Malam bg must differ in $themeId (isDark=$isDark)",
          tokens.shiftPagiBg,
          tokens.shiftMalamBg,
        )
        assertNotEquals(
          "Off accent must differ from Holiday accent in $themeId (isDark=$isDark)",
          tokens.shiftOffAccent,
          tokens.holidayAccent,
        )
        assertNotEquals(
          "Off accent must differ from Sore accent in $themeId (isDark=$isDark)",
          tokens.shiftOffAccent,
          tokens.shiftSoreAccent,
        )
      }
    }
  }

  @Test
  fun smartShiftControlCard_computesDynamicProgressAndRendersHudElements() {
    val today = ShiftDate(2026, 12, 13)
    val info = dayInfo(today, ShiftType.PAGI)
    val midCal =
      Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 13, 13, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val progress =
      computeShiftLiveProgress(
        todayInfo = info,
        yesterdayInfo = null,
        isScheduleConfigured = true,
        nowMillis = midCal.timeInMillis,
      )
    assertEquals(ShiftLivePhase.IN_PROGRESS, progress.phase)
    assertEquals(50, progress.progressPercent)

    val yesterdayMalam = dayInfo(ShiftDate(2026, 12, 12), ShiftType.MALAM)
    val todayOff = dayInfo(today, ShiftType.OFF)
    val overnightCal =
      Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 13, 1, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val overnightProgress =
      computeShiftLiveProgress(
        todayInfo = todayOff,
        yesterdayInfo = yesterdayMalam,
        isScheduleConfigured = true,
        nowMillis = overnightCal.timeInMillis,
      )
    assertEquals(ShiftLivePhase.IN_PROGRESS, overnightProgress.phase)
    assertTrue(overnightProgress.isCarryOverFromYesterday)
    assertEquals(50, overnightProgress.progressPercent)

    val settings = baseSettings(paydayDayOfMonth = 25)
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          SmartShiftControlCard(
            todayInfo = info,
            yesterdayInfo = null,
            settings = settings,
            holidayMap = emptyMap(),
            isScheduleConfigured = true,
            nowMillisOverride = midCal.timeInMillis,
            onCardClick = {},
            onSetupScheduleClick = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("smart_hud_clock_range", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("smart_hud_circular_timer", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("smart_hud_progress_percent", useUnmergedTree = true).assertTextContains("50%")
    composeTestRule.onNodeWithTag("smart_hud_payday_countdown").assertIsDisplayed()
  }

  @Test
  fun appearanceCardStyleSelector_triggersCallback() {
    var selectedStyle: HomeHeroCardStyle? = null
    val settings = baseSettings(paydayDayOfMonth = 25, cardStyle = HomeHeroCardStyle.STANDARD)
    val uiState = CalendarUiState(settings = settings)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          AppearanceSubmenuContent(
            uiState = uiState,
            onSaveThemeMode = {},
            onSaveLiquidGlassEnabled = {},
            onSaveTextScale = {},
            onShowFeedback = {},
            onSaveHomeHeroCardStyle = { selectedStyle = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_card_style_smart_shift_control").performClick()
    assertEquals(HomeHeroCardStyle.SMART_SHIFT_CONTROL, selectedStyle)
  }

  @Test
  fun paydaySetting_triggersCallbackAndShowsPreview() {
    var savedPayday: Int? = null
    val settings = baseSettings(paydayDayOfMonth = 25, cardStyle = HomeHeroCardStyle.STANDARD)
    val uiState = CalendarUiState(settings = settings)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          SalaryAllowancesSubmenuContent(
            uiState = uiState,
            basicSalaryText = "6000000",
            onBasicSalaryTextChange = {},
            cutoffDay = 1,
            onCutoffDayChange = {},
            previewHourly = 34_682L,
            onSaveBasicSalary = {},
            onOpenAddAllowance = {},
            onEditAllowance = {},
            onDeleteAllowance = {},
            onSaveCutoffDay = {},
            onSaveShowSalaryFeatures = {},
            onShowFeedback = {},
            onSavePaydayDayOfMonth = { savedPayday = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("payday_settings_card"))
    composeTestRule.onNodeWithTag("payday_settings_card").assertIsDisplayed()
    composeTestRule
      .onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("payday_chip_31"))
    composeTestRule.onNodeWithTag("payday_chip_31").performClick()
    assertEquals(31, savedPayday)
    composeTestRule
      .onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("payday_preview_box"))
    composeTestRule.onNodeWithTag("payday_preview_box").assertIsDisplayed()
  }

  @Test
  fun customShiftScreen_displaysSingleCycle1xOption() {
    val uiState = CalendarUiState(settings = baseSettings())
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          CustomShiftScreen(
            uiState = uiState,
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
    composeTestRule
      .onNodeWithTag("custom_shift_form_scroll")
      .performScrollToNode(hasTestTag("custom_shift_cycle_1"))
    composeTestRule.onNodeWithTag("custom_shift_cycle_1").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithText("1x (Tanpa Siklus)").assertIsDisplayed()
  }

  @Test
  fun dateDetailSheet_workingDayAppliesCutiMenikahSkippingOffDays() {
    val settings42 = baseSettings(pattern = ShiftPatternSystem.SHIFT_4_2)
    val malam2 = ShiftDate(2026, 12, 4)
    var appliedStart: ShiftDate? = null
    var appliedCount: Int? = null
    var appliedType: SpecialLeaveType? = null

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DateDetailBottomSheet(
            dayInfo = dayInfo(malam2, ShiftType.MALAM, ShiftPatternSystem.SHIFT_4_2, attended = null),
            settings = settings42,
            onDismiss = {},
            onConfirmAttendance = { _, _, _, _, _, _ -> },
            onApplyLeaveRange = { start, count, sp ->
              appliedStart = start
              appliedCount = count
              appliedType = sp
            },
            onClearAttendance = {},
            onSetOverride = { _, _ -> },
            onClearOverride = {},
            onAddReminder = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_present_no_button").performClick()
    composeTestRule.onNodeWithTag("special_leave_chip_menikah").performClick()
    composeTestRule.onNodeWithTag("special_leave_range_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("apply_special_leave_range_button").performClick()
    assertEquals(malam2, appliedStart)
    assertEquals(3, appliedCount)
    assertEquals(SpecialLeaveType.MENIKAH, appliedType)
  }

  @Test
  fun dateDetailSheet_offDayBlocksLeaveSelection() {
    val settings62 = baseSettings(pattern = ShiftPatternSystem.SHIFT_6_2)
    val offDay62 = dayInfo(ShiftDate(2026, 12, 7), ShiftType.OFF, ShiftPatternSystem.SHIFT_6_2)
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DateDetailBottomSheet(
            dayInfo = offDay62,
            settings = settings62,
            onDismiss = {},
            onConfirmAttendance = { _, _, _, _, _, _ -> },
            onApplyLeaveRange = { _, _, _ -> },
            onClearAttendance = {},
            onSetOverride = { _, _ -> },
            onClearOverride = {},
            onAddReminder = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_present_no_button").performClick()
    composeTestRule.onNodeWithTag("off_day_leave_blocked_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("absence_reason_cuti").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("special_leave_chip_menikah").assertIsNotEnabled()
  }
}
