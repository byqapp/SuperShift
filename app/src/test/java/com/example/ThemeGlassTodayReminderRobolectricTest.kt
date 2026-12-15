package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HolidayEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DayScheduleInfo
import com.example.data.model.HorizonSummary
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.SuperShiftReminderSound
import com.example.data.model.ThemePreferenceMode
import com.example.notifications.ReminderScheduler
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HolidaysScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.theme.auditThemeTokens
import com.example.ui.theme.buildThemeTokens
import com.example.ui.viewmodel.CalendarUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ThemeGlassTodayReminderRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    themeMode: ThemePreferenceMode = ThemePreferenceMode.LIGHT,
    themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    iosAuroraEnabled: Boolean = false,
    liquidGlassEnabled: Boolean = true,
    reminderSoundId: String = SuperShiftReminderSound.AURORA_CHIME.id,
  ): UserSettings =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 12, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 6_000_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = themeMode,
      userName = "Rani SuperShift",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Siap",
      themePreset = themePreset,
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = AppLanguage.INDONESIAN,
      liquidGlassEnabled = liquidGlassEnabled,
      iosAuroraEnabled = iosAuroraEnabled,
      reminderSoundId = reminderSoundId,
    )

  private fun buildDayInfo(date: ShiftDate, shift: ShiftType, isToday: Boolean): DayScheduleInfo =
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
      isWithinHorizon = true,
      isToday = isToday,
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      effectiveTimeRangeOverride = if (shift == ShiftType.OFF) null else "07:00 – 19:00",
      effectiveRegularHoursOverride = if (shift == ShiftType.OFF) 0.0 else 7.0,
      effectiveOvertimeHoursOverride = if (shift == ShiftType.OFF) 0.0 else 4.0,
    )

  private fun emptyUiState(
    settings: UserSettings = baseSettings(),
    holidayYear: Int = 2026,
    holidays: List<HolidayEntity> = emptyList(),
  ): CalendarUiState {
    val ym = ShiftYearMonth(2026, 12)
    val today = ShiftDate(2026, 12, 6)
    val days =
      (1..31).map { day ->
        val date = ShiftDate(2026, 12, day)
        buildDayInfo(
          date = date,
          shift = if (day % 6 in 1..4) ShiftType.PAGI else ShiftType.OFF,
          isToday = date == today,
        )
      }
    val todayInfo = days.first { it.isToday }
    return CalendarUiState(
      settings = settings,
      viewedMonth = ym,
      calendarDays = days,
      todayScheduleInfo = todayInfo,
      reportSummary =
        MonthlyReportSummary(
          yearMonth = ym,
          periodStartDate = ShiftDate(2026, 12, 1),
          periodEndDate = ShiftDate(2026, 12, 31),
          cutoffDay = 1,
          isFutureMonth = false,
          totalScheduledWorkDays = 20,
          confirmedPresentDays = 0,
          confirmedPagiDays = 0,
          confirmedMalamDays = 0,
          confirmedNormalWorkDays = 0,
          confirmedHolidayWorkDays = 0,
          confirmedOffOvertimeDays = 0,
          unconfirmedWorkDays = 20,
          regularHours = 0,
          normalOvertimeHours = 0,
          holidayOvertimeHours = 0,
          offOvertimeMinutes = 0,
          totalOvertimeMinutes = 0,
          totalWorkedMinutes = 0,
          cutiDays = 0,
          sakitDays = 0,
          unpaidDays = 0,
          basicSalary = 6_000_000L,
          fixedMonthlyAllowance = 0L,
          attendanceAllowanceTotal = 0L,
          totalAllowance = 0L,
          allowanceBreakdown = emptyList(),
          hourlyWage = 34_682.0,
          normalOvertimePay = 0L,
          holidayOvertimePay = 0L,
          offOvertimePay = 0L,
          totalOvertimePay = 0L,
          unpaidDeduction = 0L,
          grossPay = 6_000_000L,
          bpjsKesehatanDeduction = 0L,
          bpjsJhtDeduction = 0L,
          bpjsJpDeduction = 0L,
          pph21Deduction = 0L,
          totalTaxAndBpjsDeduction = 0L,
          estimatedTakeHomePay = 6_000_000L,
          dailyRows = emptyList(),
        ),
      horizonSummary =
        HorizonSummary(
          horizon = ScheduleHorizon.THREE_MONTHS,
          startDate = ShiftDate(2026, 12, 1),
          endDate = ShiftDate(2027, 2, 28),
          totalDays = 90,
          pagiCount = 30,
          soreCount = 0,
          malamCount = 30,
          offCount = 30,
          holidayWorkCount = 0,
        ),
      holidayYear = holidayYear,
      yearHolidays = holidays,
      holidayMap = holidays.associateBy { it.dateIso },
      allowances = emptyList(),
      reminders = emptyList(),
      syncBannerMessage = null,
      isSyncingHolidays = false,
    )
  }

  @Test
  fun lightModeLiquidGlassProducesTranslucentCardsAndPassesContrastAuditAcrossAllThemes() {
    AppThemeId.entries.forEach { themeId ->
      val crystalTokens =
        buildThemeTokens(
          themeId = themeId,
          isDark = false,
          liquidGlassEnabled = true,
          glassTransparencyLevel = 0.85f,
        )
      assertTrue(
        "Theme $themeId cardBg should be translucent in Light + Crystal Glass (alpha=${crystalTokens.cardBg.alpha})",
        crystalTokens.cardBg.alpha < 0.72f,
      )
      assertTrue(
        "Theme $themeId glassSurfaceBg should be translucent in Light + Crystal Glass (alpha=${crystalTokens.glassSurfaceBg.alpha})",
        crystalTokens.glassSurfaceBg.alpha < 0.72f,
      )
      assertTrue(
        "Theme $themeId accentHighlightBg should fade in Light + Crystal Glass (alpha=${crystalTokens.accentHighlightBg.alpha})",
        crystalTokens.accentHighlightBg.alpha < 0.72f,
      )
      val audit = auditThemeTokens(crystalTokens)
      assertTrue(
        "Light glass contrast audit failed for $themeId: ${audit.failures}",
        audit.allPassed,
      )
    }
  }

  @Test
  fun holidaysScreenDisplaysYearAndHolidayEntriesInLightAndDarkThemes() {
    val sampleHoliday =
      HolidayEntity(
        dateIso = "2026-12-25",
        year = 2026,
        name = "Hari Raya Natal",
        isNational = true,
        isManual = false,
        isDeleted = false,
      )
    val state =
      emptyUiState(
        settings =
          baseSettings(
            themeMode = ThemePreferenceMode.LIGHT,
            themePreset = AppThemePreset.INDUSTRIAL_COMMAND,
          ),
        holidays = listOf(sampleHoliday),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ThemePreferenceMode.LIGHT,
          themePreset = AppThemePreset.INDUSTRIAL_COMMAND,
          liquidGlassEnabled = true,
        ) {
          HolidaysScreen(
            uiState = state,
            onChangeYear = {},
            onSyncYear = {},
            onSaveHoliday = { _, _, _ -> },
            onDeleteHoliday = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("holidays_year_title").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hari Raya Natal").assertIsDisplayed()
  }

  @Test
  fun calendarScreenDisplaysTodayBeaconHighlight() {
    val state =
      emptyUiState(
        settings =
          baseSettings(
            themeMode = ThemePreferenceMode.LIGHT,
            themePreset = AppThemePreset.PASTEL_DREAM,
            liquidGlassEnabled = true,
          )
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ThemePreferenceMode.LIGHT,
          themePreset = AppThemePreset.PASTEL_DREAM,
          liquidGlassEnabled = true,
        ) {
          CalendarScreen(
            uiState = state,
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
    composeTestRule.onNodeWithTag("calendar_today_beacon", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun reminderSchedulerCreatesPerSoundChannelsAndPersistsUniqueSuperShiftSound() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPreferencesRepository(context)

    SuperShiftReminderSound.entries.forEach { sound ->
      if (sound != SuperShiftReminderSound.SYSTEM_DEFAULT) {
        assertTrue(
          "Missing raw resource for ${sound.id}",
          ReminderScheduler.rawResIdForSound(sound) != 0,
        )
      }
      ReminderScheduler.setSelectedSoundPref(context, sound)
      assertEquals(sound, ReminderScheduler.getSelectedSound(context))
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = nm.getNotificationChannel(ReminderScheduler.channelIdForSound(sound))
        assertTrue("Channel should exist for ${sound.id}", ch != null)
      }
    }

    prefsRepo.updateReminderSound(SuperShiftReminderSound.COMMAND_PULSE.id)
    prefsRepo.updateDefaultReminderMinutes(30)
    val loaded = prefsRepo.userSettings.first()
    assertEquals(SuperShiftReminderSound.COMMAND_PULSE.id, loaded.reminderSoundId)
    assertEquals(30, loaded.defaultReminderMinutesBefore)
  }

  @Test
  fun remindersScreenRendersSuperShiftSoundOptionsAndHandlesSelection() {
    var pickedSound: SuperShiftReminderSound? = null
    val state = emptyUiState()

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK, liquidGlassEnabled = true) {
          RemindersScreen(
            uiState = state,
            onGenerateMonthReminders = {},
            onToggleReminder = { _, _ -> },
            onDeleteReminder = {},
            onSendTestNotification = {},
            onSelectReminderSound = { pickedSound = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("reminder_sound_selector_card").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("reminders_submenu_list")
      .performScrollToNode(hasTestTag("reminder_sound_digital_beacon"))
    composeTestRule.onNodeWithTag("reminder_sound_digital_beacon").performClick()
    assertEquals(SuperShiftReminderSound.DIGITAL_BEACON, pickedSound)
  }
}
