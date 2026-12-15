package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.local.HolidayEntity
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftYearMonth
import com.example.data.model.ThemePreferenceMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.HolidaysScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ReportAndHolidaysRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun sampleSettings(themeMode: ThemePreferenceMode = ThemePreferenceMode.DARK) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_500_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = true,
      enableBpjsJht = true,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = themeMode,
      userName = "Budi",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = AppLanguage.INDONESIAN,
    )

  private fun sampleReport() =
    MonthlyReportSummary(
      yearMonth = ShiftYearMonth(2026, 11),
      periodStartDate = ShiftDate(2026, 11, 1),
      periodEndDate = ShiftDate(2026, 11, 30),
      cutoffDay = 1,
      isFutureMonth = false,
      totalScheduledWorkDays = 20,
      confirmedPresentDays = 18,
      confirmedPagiDays = 9,
      confirmedMalamDays = 9,
      confirmedNormalWorkDays = 18,
      confirmedHolidayWorkDays = 1,
      confirmedOffOvertimeDays = 0,
      unconfirmedWorkDays = 0,
      regularHours = 126,
      normalOvertimeHours = 72,
      holidayOvertimeHours = 8,
      offOvertimeMinutes = 0,
      totalOvertimeMinutes = 4800,
      totalWorkedMinutes = 12360,
      cutiDays = 0,
      sakitDays = 0,
      unpaidDays = 0,
      basicSalary = 5_500_000L,
      fixedMonthlyAllowance = 500_000L,
      attendanceAllowanceTotal = 0L,
      totalAllowance = 500_000L,
      allowanceBreakdown = emptyList(),
      hourlyWage = 34682.0,
      normalOvertimePay = 1_800_000L,
      holidayOvertimePay = 400_000L,
      offOvertimePay = 0L,
      totalOvertimePay = 2_200_000L,
      unpaidDeduction = 0L,
      grossPay = 8_200_000L,
      bpjsKesehatanDeduction = 55_000L,
      bpjsJhtDeduction = 110_000L,
      bpjsJpDeduction = 0L,
      pph21Deduction = 0L,
      totalTaxAndBpjsDeduction = 165_000L,
      estimatedTakeHomePay = 8_035_000L,
      dailyRows = emptyList(),
    )

  @Test
  fun reportScreen_showsOnlyMonthNameAndSingleRowCompactExportButtonsWithoutKemnakerCard() {
    val settings = sampleSettings(ThemePreferenceMode.DARK)
    val strings = appStringsFor(settings.appLanguage)
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides strings) {
        ShiftKaryaTheme(themeMode = settings.themeMode) {
          ReportScreen(
            report = sampleReport(),
            settings = settings,
            onChangeReportMonth = {},
            onJumpToCurrentMonth = {},
            onOpenCalendarForMonth = {},
            onShowFeedback = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Month header shows only month + year without "Laporan"
    composeTestRule.onNodeWithTag("report_month_title").assertIsDisplayed()
    composeTestRule.onNodeWithText("November 2026").assertIsDisplayed()
    composeTestRule.onNodeWithText("Laporan November 2026").assertDoesNotExist()

    // Export card shows ONLY the 3 single-row compact buttons without title or coin description
    composeTestRule.onNodeWithTag("report_export_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_pdf_save_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_pdf_print_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_excel_save_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("report_export_coin_hint").assertDoesNotExist()
    composeTestRule.onNodeWithText("Ekspor Slip Gaji & Laporan").assertDoesNotExist()

    // Verify all 3 export buttons sit side-by-side on the same row
    val pdfBounds = composeTestRule.onNodeWithTag("export_pdf_save_button").fetchSemanticsNode().boundsInRoot
    val printBounds = composeTestRule.onNodeWithTag("export_pdf_print_button").fetchSemanticsNode().boundsInRoot
    val excelBounds = composeTestRule.onNodeWithTag("export_excel_save_button").fetchSemanticsNode().boundsInRoot
    assertTrue("PDF must be left of Print", pdfBounds.right <= printBounds.left + 2f)
    assertTrue("Print must be left of Excel", printBounds.right <= excelBounds.left + 2f)
    assertTrue("PDF and Excel should share the same horizontal row", kotlin.math.abs(pdfBounds.top - excelBounds.top) < 8f)

    // Kemnaker formula card moved out of ReportScreen into Overtime submenu
    composeTestRule.onNodeWithText("Rumus Otomatis Lembur Kemnaker (PP No. 35/2021)").assertDoesNotExist()
  }

  @Test
  fun holidaysScreen_isHeaderlessInLightModeAndShowsActionControls() {
    val settings = sampleSettings(ThemePreferenceMode.LIGHT)
    val strings = appStringsFor(settings.appLanguage)
    val uiState =
      CalendarUiState(
        holidayYear = 2026,
        yearHolidays =
          listOf(
            HolidayEntity(
              dateIso = "2026-12-25",
              year = 2026,
              name = "Hari Raya Natal",
              isNational = true,
            ),
          ),
        settings = settings,
      )
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides strings) {
        ShiftKaryaTheme(themeMode = settings.themeMode) {
          HolidaysScreen(
            uiState = uiState,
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
    composeTestRule.onNodeWithText("2026").assertIsDisplayed()
    composeTestRule.onNodeWithText("Libur Nasional 2026").assertDoesNotExist()
    composeTestRule.onNodeWithTag("sync_holidays_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_manual_holiday_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hari Raya Natal").assertIsDisplayed()
  }
}
