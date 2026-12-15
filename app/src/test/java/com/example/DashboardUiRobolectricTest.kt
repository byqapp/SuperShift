package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.DayScheduleInfo
import com.example.data.model.HorizonSummary
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.ThemePreferenceMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CalendarScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class DashboardUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(pattern: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_000_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.DARK,
      userName = "",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      shiftPatternSystem = pattern,
      appLanguage = AppLanguage.INDONESIAN,
    )

  private fun dayInfo(
    date: ShiftDate,
    shift: ShiftType,
    isToday: Boolean = false,
    isWithinHorizon: Boolean = true,
    pattern: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
    effectiveRange: String? = null,
    regularHours: Double? = null,
    overtimeHours: Double? = null,
  ) =
    DayScheduleInfo(
      date = date,
      patternShift = shift,
      effectiveShift = shift,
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
      isWithinHorizon = isWithinHorizon,
      isToday = isToday,
      shiftPatternSystem = pattern,
      effectiveTimeRangeOverride = effectiveRange,
      effectiveRegularHoursOverride = regularHours,
      effectiveOvertimeHoursOverride = overtimeHours,
    )

  @Test
  fun dashboard_displaysDynamicGreetingAndWorkingTodayHeroCard() {
    val today = ShiftDate(2026, 11, 22)
    val todaySchedule =
      dayInfo(
        date = today,
        shift = ShiftType.PAGI,
        isToday = true,
        pattern = ShiftPatternSystem.SHIFT_4_2,
        effectiveRange = "07:00 – 19:00",
        regularHours = 7.0,
        overtimeHours = 4.0,
      )
    val uiState =
      CalendarUiState(
        userDisplayName = "Budi Santoso",
        userEmail = "budi@example.com",
        viewedMonth = ShiftYearMonth(2026, 11),
        settings = baseSettings(ShiftPatternSystem.SHIFT_4_2),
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
            holidayWorkCount = 1,
          ),
      )

    composeTestRule.setContent {
      androidx.compose.runtime.CompositionLocalProvider(
        LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)
      ) {
        ShiftKaryaTheme {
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

    composeTestRule.onNodeWithText("Budi Santoso 👋").assertIsDisplayed()
    composeTestRule.onNodeWithTag("today_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("07:00 – 19:00").assertIsDisplayed()
    composeTestRule.onNodeWithText("Masuk Kerja").assertIsDisplayed()
    composeTestRule.onNodeWithText("11 Jam").assertIsDisplayed()

    composeTestRule.onNodeWithTag("dashboard_lazy_column").performScrollToIndex(4)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("rotation_summary_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Rotasi Shift 4-2").assertIsDisplayed()
  }

  @Test
  fun dashboard_offDayTodayShowsRestMessageAndShift62CalendarClickWorks() {
    val today = ShiftDate(2026, 11, 22)
    val todayOff =
      dayInfo(
        date = today,
        shift = ShiftType.OFF,
        isToday = true,
        pattern = ShiftPatternSystem.SHIFT_6_2,
      )
    val soreDay =
      dayInfo(
        date = ShiftDate(2026, 11, 23),
        shift = ShiftType.SORE,
        isToday = false,
        pattern = ShiftPatternSystem.SHIFT_6_2,
        effectiveRange = "15:00 – 23:00",
        regularHours = 8.0,
        overtimeHours = 0.0,
      )
    val uiState =
      CalendarUiState(
        viewedMonth = ShiftYearMonth(2026, 11),
        settings =
          baseSettings(ShiftPatternSystem.SHIFT_6_2).copy(
            donationCount = 4,
            donationCoinsEarned = 150,
            themeMode = ThemePreferenceMode.LIGHT,
          ),
        todayScheduleInfo = todayOff,
        calendarDays = listOf(todayOff, soreDay),
        horizonSummary =
          HorizonSummary(
            horizon = ScheduleHorizon.THREE_MONTHS,
            startDate = ShiftDate(2026, 11, 1),
            endDate = ShiftDate(2027, 1, 31),
            totalDays = 92,
            pagiCount = 24,
            soreCount = 22,
            malamCount = 22,
            offCount = 24,
            holidayWorkCount = 0,
          ),
      )

    var clickedDate: ShiftDate? = null
    composeTestRule.setContent {
      androidx.compose.runtime.CompositionLocalProvider(
        LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)
      ) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.LIGHT) {
          CalendarScreen(
            uiState = uiState,
            onChangeMonth = {},
            onJumpToday = {},
            onJumpToMonth = {},
            onSelectStartDate = {},
            onSelectHorizon = {},
            onSelectDate = { clickedDate = it },
            onSyncHolidays = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Mode Tamu (Lokal) / mode login badge below name must not exist; Donor Yang Terbaik badge displayed beside name
    composeTestRule.onNodeWithTag("greeting_guest_badge").assertDoesNotExist()
    composeTestRule.onNodeWithTag("greeting_donor_badge").assertIsDisplayed()
    composeTestRule.onNodeWithText("Yang Terbaik", substring = true, ignoreCase = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("dashboard_lazy_column").performScrollToIndex(1)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("today_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hari ini Anda Off / Libur.\nSelamat beristirahat!").assertIsDisplayed()
    composeTestRule.onNodeWithText("Libur / Istirahat").assertIsDisplayed()

    composeTestRule.onNodeWithTag("dashboard_lazy_column").performScrollToIndex(2)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calendar_day_2026-11-23").performClick()
    composeTestRule.waitForIdle()
    assertEquals(ShiftDate(2026, 11, 23), clickedDate)

    // Rotasi Shift sekarang berada di bawah Tanggal Merah Bulan Ini (index 4)
    composeTestRule.onNodeWithTag("dashboard_lazy_column").performScrollToIndex(4)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("rotation_summary_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Rotasi Shift 6-2").assertIsDisplayed()
  }
}
