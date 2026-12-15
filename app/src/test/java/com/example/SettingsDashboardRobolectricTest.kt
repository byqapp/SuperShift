package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DeveloperConfig
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.SpecialLeaveType
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserInboxMessage
import com.example.domain.LeaveSummary
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SettingsDashboardRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    language: AppLanguage = AppLanguage.INDONESIAN,
    pattern: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
    liquidGlass: Boolean = false,
  ) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_500_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = true,
      enableBpjsJht = true,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.LIGHT,
      themePreset = AppThemePreset.DEFAULT,
      textScale = TextScaleOption.MEDIUM,
      liquidGlassEnabled = liquidGlass,
      userName = "",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      shiftPatternSystem = pattern,
      appLanguage = language,
    )

  private fun renderSettings(
    uiState: CalendarUiState,
    onSaveThemeMode: (ThemePreferenceMode) -> Unit = {},
    onSaveLiquidGlass: (Boolean) -> Unit = {},
    onNavigateToDeveloper: () -> Unit = {},
    onSaveAnnualLeaveSettings: (Int, Boolean, Int, Int, ShiftDate) -> Unit = { _, _, _, _, _ -> },
    onAddAnnualLeaveQuota: (Int) -> Unit = {},
    onApplyLeaveForDate: (ShiftDate, Int, SpecialLeaveType?) -> Unit = { _, _, _ -> },
    onSubmitSupportTicket: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onMarkInboxRead: (String) -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onDeleteAccountWithConsent: (Boolean, String) -> Unit = { _, _ -> onDeleteAccount() },
    onSaveShift42Times: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onSaveShift52Times: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onSelectGlobalCustomShift: (String) -> Unit = {},
  ) {
    val strings = appStringsFor(uiState.settings.appLanguage)
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides strings) {
        ShiftKaryaTheme(
          themeMode = uiState.settings.themeMode,
          themePreset = uiState.settings.themePreset,
          textScale = uiState.settings.textScale,
          liquidGlassEnabled = uiState.settings.liquidGlassEnabled,
        ) {
          SettingsScreen(
            uiState = uiState,
            onSaveBasicSalary = {},
            onSaveAllowance = { _, _, _, _ -> },
            onDeleteAllowance = {},
            onSaveCutoffDay = {},
            onSaveDeductionToggles = { _, _, _, _ -> },
            onSaveShowSalaryFeatures = {},
            onSaveThemeMode = onSaveThemeMode,
            onSaveThemePreset = {},
            onSaveTextScale = {},
            onSaveLanguage = {},
            onSelectRotationStartDate = {},
            onOpenMembership = {},
            onSyncNow = {},
            onSignOut = {},
            onNavigateToDeveloper = onNavigateToDeveloper,
            onSetShiftPatternSystem = {},
            onSetShift62StartPhase = {},
            onSaveShift62Times = { _, _, _, _, _, _ -> },
            onSaveOtPolicy = {},
            onShowFeedback = {},
            onSaveLiquidGlassEnabled = onSaveLiquidGlass,
            onSaveAnnualLeaveSettings = onSaveAnnualLeaveSettings,
            onAddAnnualLeaveQuota = onAddAnnualLeaveQuota,
            onApplyLeaveForDate = onApplyLeaveForDate,
            onSubmitSupportTicket = onSubmitSupportTicket,
            onMarkInboxRead = onMarkInboxRead,
            onDeleteAccount = onDeleteAccount,
            onDeleteAccountWithConsent = onDeleteAccountWithConsent,
            onSaveShift42Times = onSaveShift42Times,
            onSaveShift52Times = onSaveShift52Times,
            onSelectGlobalCustomShift = onSelectGlobalCustomShift,
          )
        }
      }
    }
    composeTestRule.waitForIdle()
  }

  @Test
  fun dashboard_displaysHeaderGoogleAccountCardAndAllCategorizedMenuItems() {
    val uiState =
      CalendarUiState(
        userDisplayName = "Andi Pekerja",
        userEmail = "andi@gmail.com",
        settings = baseSettings(),
      )
    renderSettings(uiState)

    composeTestRule.onNodeWithTag("settings_header_title").assertIsDisplayed()
    composeTestRule.onNodeWithText("Pengaturan").assertIsDisplayed()
    composeTestRule.onNodeWithText("Kelola dan sesuaikan SuperShift").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_login_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("andi@gmail.com").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sync_now_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sign_out_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_developer_menu_button").assertDoesNotExist()

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_deductions"))
    composeTestRule.onNodeWithTag("settings_menu_shift").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_salary").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_overtime").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_deductions").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_about"))
    composeTestRule.onNodeWithTag("settings_menu_appearance").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_language").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_backup").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_about").assertIsDisplayed()
  }

  @Test
  fun dashboard_opensSubmenusTogglesLiquidGlassAndReturnsBack() {
    var liquidGlassToggledTo: Boolean? = null
    var savedThemeMode: ThemePreferenceMode? = null
    val uiState =
      CalendarUiState(
        userDisplayName = "Rezki Pratama",
        userEmail = DeveloperConfig.DEVELOPER_EMAIL,
        isDeveloperAccount = true,
        settings = baseSettings(pattern = ShiftPatternSystem.SHIFT_6_2, liquidGlass = false),
      )
    renderSettings(
      uiState = uiState,
      onSaveThemeMode = { savedThemeMode = it },
      onSaveLiquidGlass = { liquidGlassToggledTo = it },
    )

    // Developer badge gated strictly for developer email
    composeTestRule.onNodeWithTag("open_developer_menu_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_developer_badge", useUnmergedTree = true).assertIsDisplayed()

    // Open Appearance submenu & toggle Modern Dark / Light mode + Liquid Glass
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_appearance"))
    composeTestRule.onNodeWithTag("settings_menu_appearance").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_submenu_back_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_mode_dark").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(ThemePreferenceMode.DARK, savedThemeMode)
    composeTestRule.onNodeWithTag("theme_mode_light").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_mode_auto_system").assertDoesNotExist()
    composeTestRule.onNodeWithTag("theme_mode_auto_time").assertDoesNotExist()
    composeTestRule.onNodeWithTag("theme_preset_default").assertDoesNotExist()
    composeTestRule.onNodeWithTag("theme_preset_pastel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("theme_preset_silver").assertDoesNotExist()
    composeTestRule.onNodeWithTag("toggle_liquid_glass").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(true, liquidGlassToggledTo)
    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("settings_text_scale_card"))
    composeTestRule.onNodeWithTag("settings_text_scale_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("text_scale_medium").assertIsDisplayed()

    // Return to dashboard
    composeTestRule.onNodeWithTag("settings_submenu_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_dashboard_list").assertIsDisplayed()

    // Open About SuperShift submenu
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_about"))
    composeTestRule.onNodeWithTag("settings_menu_about").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("about_supershift_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("byQ").assertIsDisplayed()
    composeTestRule.onNodeWithText("v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
  }

  @Test
  fun dashboard_developerAccountCanTriggerConsoleAndShiftSubmenuWorks() {
    var devOpened = false
    val uiState =
      CalendarUiState(
        userDisplayName = "Rezki",
        userEmail = DeveloperConfig.DEVELOPER_EMAIL,
        isDeveloperAccount = true,
        settings = baseSettings(language = AppLanguage.ENGLISH),
      )
    renderSettings(
      uiState = uiState,
      onNavigateToDeveloper = { devOpened = true },
    )

    composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_developer_menu_button").performClick()
    assertTrue(devOpened)

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_shift"))
    composeTestRule.onNodeWithTag("settings_menu_shift").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pattern_system_shift_4_2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pattern_system_shift_6_2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pattern_system_shift_5_2").assertIsDisplayed()
    composeTestRule.onNodeWithText("Steady-Day (8j)").assertIsDisplayed()
  }

  @Test
  fun shift62Submenu_hidesStartPhaseSelectorAndSupportsDarkTheme() {
    val uiState =
      CalendarUiState(
        settings =
          baseSettings(pattern = ShiftPatternSystem.SHIFT_6_2)
            .copy(themeMode = ThemePreferenceMode.DARK),
      )
    renderSettings(uiState)

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_shift"))
    composeTestRule.onNodeWithTag("settings_menu_shift").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_start_date_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_shift62_times_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shift62_phase_pagi_1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("shift62_phase_sore_1").assertDoesNotExist()
  }

  @Test
  fun dashboard_opensNotificationsAndRemindersSubmenuAndReturnsBack() {
    val uiState =
      CalendarUiState(
        userDisplayName = "Budi",
        settings = baseSettings(),
      )
    renderSettings(uiState)

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_reminders"))
    composeTestRule.onNodeWithTag("settings_menu_reminders").assertIsDisplayed()
    composeTestRule.onNodeWithText("Notifikasi dan Pengingat").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_reminders").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_submenu_back_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("generate_month_reminders_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("test_notification_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_submenu_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_dashboard_list").assertIsDisplayed()
  }

  @Test
  fun dashboard_opensLeaveSubmenuDisplaysTotalsAutoAccrualAndSpecialLeaves() {
    var savedAccrualEnabled: Boolean? = null
    var savedAccrualDay: Int? = null
    var addedQuotaDelta: Int? = null
    var appliedLeaveDays: Int? = null
    var appliedSpecialType: SpecialLeaveType? = null

    val uiState =
      CalendarUiState(
        userDisplayName = "Sinta",
        settings =
          baseSettings().copy(
            annualLeaveBaseQuota = 12,
            monthlyLeaveAccrualEnabled = false,
            monthlyLeaveAccrualDay = 1,
          ),
        leaveSummary =
          LeaveSummary(
            annualBaseQuota = 12,
            autoAccruedDays = 2,
            autoAccrualEventsCount = 2,
            totalAnnualQuota = 14,
            usedAnnualDays = 3,
            remainingAnnualDays = 11,
            specialLeaveRecords =
              listOf(
                com.example.domain.SpecialLeaveRecord(ShiftDate(2026, 11, 10), SpecialLeaveType.KELUARGA_INTI_MENINGGAL),
                com.example.domain.SpecialLeaveRecord(ShiftDate(2026, 11, 11), SpecialLeaveType.KELUARGA_INTI_MENINGGAL),
              ),
            specialLeaveCountByType = mapOf(SpecialLeaveType.KELUARGA_INTI_MENINGGAL to 2),
          ),
      )

    renderSettings(
      uiState = uiState,
      onSaveAnnualLeaveSettings = { _, enabled, day, _, _ ->
        savedAccrualEnabled = enabled
        savedAccrualDay = day
      },
      onAddAnnualLeaveQuota = { addedQuotaDelta = it },
      onApplyLeaveForDate = { _, days, specialType ->
        appliedLeaveDays = days
        appliedSpecialType = specialType
      },
    )

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_leave"))
    composeTestRule.onNodeWithTag("settings_menu_leave").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Summary card displays Total, Terpakai, Sisa
    composeTestRule.onNodeWithTag("leave_summary_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("leave_total_value", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("14").assertIsDisplayed()
    composeTestRule.onNodeWithText("3").assertIsDisplayed()
    composeTestRule.onNodeWithText("11").assertIsDisplayed()

    // Quick add quota
    composeTestRule.onNodeWithTag("leave_submenu_list")
      .performScrollToNode(hasTestTag("leave_quick_add_3"))
    composeTestRule.onNodeWithTag("leave_quick_add_3").performClick()
    composeTestRule.waitForIdle()
    assertEquals(3, addedQuotaDelta)

    // Enable auto monthly accrual and choose day 15
    composeTestRule.onNodeWithTag("leave_submenu_list")
      .performScrollToNode(hasTestTag("toggle_auto_leave_accrual"))
    composeTestRule.onNodeWithTag("toggle_auto_leave_accrual").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("leave_submenu_list")
      .performScrollToNode(hasTestTag("leave_accrual_day_chip_15"))
    composeTestRule.onNodeWithTag("leave_accrual_day_chip_15").performClick()
    composeTestRule.onNodeWithTag("leave_submenu_list")
      .performScrollToNode(hasTestTag("save_leave_auto_button"))
    composeTestRule.onNodeWithTag("save_leave_auto_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(true, savedAccrualEnabled)
    assertEquals(15, savedAccrualDay)

    // Special leaves (Menikah & Orang Tua Meninggal)
    composeTestRule.onNodeWithTag("leave_submenu_list")
      .performScrollToNode(hasTestTag("use_special_leave_menikah"))
    composeTestRule.onNodeWithTag("use_special_leave_menikah").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("confirm_apply_leave_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(SpecialLeaveType.MENIKAH, appliedSpecialType)
    assertEquals(3, appliedLeaveDays)
  }

  @Test
  fun dashboard_opensInboxAndFeedbackSupportSubmenusWithOrderAndReplies() {
    var markedReadId: String? = null
    var submittedTitle: String? = null
    var submittedDesc: String? = null
    var submittedCat: String? = null

    val uiState =
      CalendarUiState(
        userDisplayName = "Rina",
        userEmail = "rina@gmail.com",
        settings = baseSettings(),
        userInboxMessages =
          listOf(
            UserInboxMessage(
              id = "msg_1",
              title = "Balasan Support: Jadwal",
              body = "Sudah kami periksa, jadwal Shift 6-2 Anda aktif.",
              senderEmail = DeveloperConfig.DEVELOPER_EMAIL,
              senderRole = "OWNER_DEVELOPER",
              category = "SUPPORT_REPLY",
              isRead = false,
              createdAtMillis = 1_760_000_000_000L,
            )
          ),
        userSupportTickets =
          listOf(
            SupportTicket(
              id = "tkt_1",
              userId = "uid_rina",
              userEmail = "rina@gmail.com",
              userName = "Rina",
              title = "Cek Sinkronisasi Shift",
              description = "Apakah jadwal otomatis tersimpan?",
              category = "Pertanyaan",
              status = SupportTicketStatus.RESOLVED,
              adminResponse = "Ya, semua jadwal Anda tersimpan otomatis ke Cloud.",
              respondedByEmail = DeveloperConfig.DEVELOPER_EMAIL,
              createdAtMillis = 1_760_000_000_000L,
            )
          ),
      )

    renderSettings(
      uiState = uiState,
      onSubmitSupportTicket = { title, desc, cat, onSuccess ->
        submittedTitle = title
        submittedDesc = desc
        submittedCat = cat
        onSuccess()
      },
      onMarkInboxRead = { markedReadId = it },
    )

    // Scroll to bottom of Menu Atur: Kotak Masuk sits directly above Feedback & Support
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_feedback_support"))
    composeTestRule.onNodeWithTag("settings_menu_inbox").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_menu_feedback_support").assertIsDisplayed()

    val inboxTop =
      composeTestRule.onNodeWithTag("settings_menu_inbox").fetchSemanticsNode().boundsInRoot.top
    val feedbackTop =
      composeTestRule.onNodeWithTag("settings_menu_feedback_support").fetchSemanticsNode().boundsInRoot.top
    assertTrue("Kotak Masuk must be directly above Feedback & Support", inboxTop < feedbackTop)

    // Open Kotak Masuk and mark unread message as read
    composeTestRule.onNodeWithTag("settings_menu_inbox").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("inbox_message_msg_1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Balasan Support: Jadwal").assertIsDisplayed()
    composeTestRule.onNodeWithTag("inbox_mark_read_msg_1").performClick()
    composeTestRule.waitForIdle()
    assertEquals("msg_1", markedReadId)

    // Return to Settings dashboard and open bottom-most Feedback & Support submenu
    composeTestRule.onNodeWithTag("settings_submenu_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_feedback_support"))
    composeTestRule.onNodeWithTag("settings_menu_feedback_support").performClick()
    composeTestRule.waitForIdle()

    // Verify submitted ticket + Owner reply rendered in history
    composeTestRule.onNodeWithTag("settings_feedback_list")
      .performScrollToNode(hasTestTag("feedback_ticket_card_tkt_1"))
    composeTestRule.onNodeWithText("Ya, semua jadwal Anda tersimpan otomatis ke Cloud.").assertIsDisplayed()

    // Scroll back to form, select Bug, type and submit
    composeTestRule.onNodeWithTag("settings_feedback_list")
      .performScrollToNode(hasTestTag("feedback_submit_button"))
    composeTestRule.onNodeWithTag("feedback_category_bug").performClick()
    composeTestRule.onNodeWithTag("feedback_title_input").performTextInput("Bug Tombol Ekspor")
    composeTestRule.onNodeWithTag("feedback_body_input").performTextInput("Mohon cek ukuran font di PDF")
    composeTestRule.onNodeWithTag("feedback_submit_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("Bug Tombol Ekspor", submittedTitle)
    assertEquals("Mohon cek ukuran font di PDF", submittedDesc)
    assertEquals("Bug", submittedCat)
  }

  @Test
  fun overtimeSubmenu_displaysKemnakerFormulaCardAtBottomInLightAndDarkModes() {
    val uiState =
      CalendarUiState(
        userDisplayName = "Budi",
        settings =
          baseSettings(pattern = ShiftPatternSystem.SHIFT_5_2)
            .copy(
              themeMode = ThemePreferenceMode.DARK,
              basicSalary = 5_500_000L,
            ),
      )
    renderSettings(uiState)

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_overtime"))
    composeTestRule.onNodeWithTag("settings_menu_overtime").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("overtime_submenu_list")
      .performScrollToNode(hasTestTag("overtime_kemnaker_formula_card"))
    composeTestRule.onNodeWithTag("overtime_kemnaker_formula_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Rumus Otomatis Lembur Kemnaker (PP No. 35/2021)").assertIsDisplayed()
  }

  @Test
  fun dataBackupSubmenu_authenticatedUserCanConfirmPermanentAccountDeletion() {
    var deletedTriggered = false
    val uiState =
      CalendarUiState(
        userDisplayName = "Budi",
        userEmail = "budi@gmail.com",
        settings = baseSettings(),
      )
    renderSettings(
      uiState = uiState,
      onDeleteAccount = { deletedTriggered = true },
    )

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_backup"))
    composeTestRule.onNodeWithTag("settings_menu_backup").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("data_backup_list")
      .performScrollToNode(hasTestTag("delete_account_button"))
    composeTestRule.onNodeWithTag("delete_account_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("delete_account_dialog").assertIsDisplayed()
    // Confirm button stays disabled until the consent checkbox is checked
    composeTestRule.onNodeWithTag("confirm_delete_account_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("delete_account_consent_checkbox").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_delete_account_button").assertIsEnabled().performClick()
    composeTestRule.waitForIdle()

    assertTrue(deletedTriggered)
  }

  @Test
  fun dashboard_displaysBottomAccountDeletionRequestButtonWithConsentPopupAndCancelHapusButtons() {
    var consentAcceptedArg: Boolean? = null
    var consentTextArg = ""
    val uiState =
      CalendarUiState(
        userDisplayName = "Budi",
        userEmail = "budi@gmail.com",
        settings = baseSettings(),
      )
    renderSettings(
      uiState = uiState,
      onDeleteAccountWithConsent = { accepted, text ->
        consentAcceptedArg = accepted
        consentTextArg = text
      },
    )

    // Scroll to the very bottom of Menu Atur
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_delete_account_request_button"))
    composeTestRule.onNodeWithTag("settings_menu_feedback_support").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_delete_account_request_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Permintaan Penghapusan Akun").assertIsDisplayed()

    val feedbackBottom =
      composeTestRule.onNodeWithTag("settings_menu_feedback_support").fetchSemanticsNode().boundsInRoot.bottom
    val deleteButtonTop =
      composeTestRule.onNodeWithTag("settings_delete_account_request_button").fetchSemanticsNode().boundsInRoot.top
    assertTrue("Account deletion button must sit below Feedback & Support", feedbackBottom <= deleteButtonTop)

    // Tap bottom button -> opens warning popup with Batal & Hapus + consent checklist
    composeTestRule.onNodeWithTag("settings_delete_account_request_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("delete_account_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Peringatan Penghapusan Akun").assertIsDisplayed()
    composeTestRule.onNodeWithTag("cancel_delete_account_button").assertIsDisplayed().assertIsEnabled()
    composeTestRule.onNodeWithTag("confirm_delete_account_button").assertIsDisplayed().assertIsNotEnabled()

    // Dismiss via Batal resets without deleting
    composeTestRule.onNodeWithTag("cancel_delete_account_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("delete_account_dialog").assertDoesNotExist()
    assertEquals(null, consentAcceptedArg)

    // Reopen, tick consent checklist, then tap Hapus
    composeTestRule.onNodeWithTag("settings_delete_account_request_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_delete_account_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("delete_account_consent_checkbox").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_delete_account_button").assertIsEnabled().performClick()
    composeTestRule.waitForIdle()

    assertEquals(true, consentAcceptedArg)
    assertTrue(consentTextArg.contains("akun Google", ignoreCase = true))
  }

  @Test
  fun shift42And52Submenus_showManualHoursEditors_andGlobalCustomPatternChipsTriggerSelection() {
    var saved42 = false
    val globalShift =
      com.example.data.local.CustomShiftTypeEntity(
        cloudId = "dev_pattern_31",
        name = "Pola Operasional 3-1",
        code = "31",
        colorCategory = com.example.data.model.ShiftColorCategory.PAGI.name,
        startHour = 7,
        startMinute = 0,
        endHour = 15,
        endMinute = 0,
        breakMinutes = 60,
        hoursMode = com.example.data.model.ShiftHoursMode.AUTO_SPLIT.name,
        regularHours = 8.0,
        overtimeHours = 0.0,
        isWorkDay = true,
        overtimeRule = com.example.data.model.OvertimeRuleType.WORKDAY_KEMNAKER.name,
        isEnabled = true,
        showInPatternPicker = true,
        patternCycleJson =
          com.example.data.model.GlobalCustomShiftPatternCodec.encodeCycle(
            com.example.data.model.GlobalCustomShiftPatternCodec.preset31()
          ),
      )

    // 1. Verify 4-2 manual hours editor & Global Custom Shift chip
    var selectedGlobalId = ""
    renderSettings(
      uiState =
        CalendarUiState(
          settings = baseSettings(pattern = ShiftPatternSystem.SHIFT_4_2),
          customShiftTypes = listOf(globalShift),
        ),
      onSaveShift42Times = { _, _, _, _ -> saved42 = true },
      onSelectGlobalCustomShift = { selectedGlobalId = it },
    )
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_shift"))
    composeTestRule.onNodeWithTag("settings_menu_shift").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("shift42_hours_editor_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_shift42_times_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue(saved42)

    composeTestRule.onNodeWithTag("pattern_system_global_dev_pattern_31").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals("dev_pattern_31", selectedGlobalId)
  }

  @Test
  fun shift52Submenu_displaysInteractiveWorkingHoursAndBreakEditor() {
    var saved52Break = -1
    renderSettings(
      uiState =
        CalendarUiState(
          settings = baseSettings(pattern = ShiftPatternSystem.SHIFT_5_2),
        ),
      onSaveShift52Times = { _, _, brk -> saved52Break = brk },
    )

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_shift"))
    composeTestRule.onNodeWithTag("settings_menu_shift").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("shift52_hours_editor_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shift52_hours_info_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shift52_break_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_shift52_times_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(60, saved52Break)
  }
}
