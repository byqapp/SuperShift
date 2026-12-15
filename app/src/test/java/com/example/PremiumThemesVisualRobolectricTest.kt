package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.auth.GoogleAuthManager
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AdminPermission
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.BillingUiState
import com.example.data.model.CoinCosts
import com.example.data.model.DailyReportRow
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.HorizonSummary
import com.example.data.model.LiquidGlassTransparencyLevels
import com.example.data.model.MembershipTier
import com.example.data.model.MonthlyReportSummary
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
import com.example.domain.IosAuroraTrialPolicy
import com.example.domain.PremiumThemeTrialPolicy
import com.example.domain.SessionAccessPhase
import com.example.domain.SessionAccessSnapshot
import com.example.ui.components.MembershipAndDonationSheet
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CoinsScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.developer.DeveloperCenterScreen
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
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
class PremiumThemesVisualRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    themeMode: ThemePreferenceMode = ThemePreferenceMode.DARK,
    themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    iosAuroraEnabled: Boolean = false,
  ) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 6_500_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = themeMode,
      userName = "Rekan Shift",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      themePreset = themePreset,
      coinBalance = CoinCosts.INITIAL_INSTALL_COINS,
      totalCoinsEarned = CoinCosts.INITIAL_INSTALL_COINS,
      totalCoinsSpent = 0,
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = AppLanguage.INDONESIAN,
      iosAuroraEnabled = iosAuroraEnabled,
      iosAuroraTrialStartedAtMillis = 0L,
      iosAuroraUnlocked = false,
    )

  private fun verifiedOwnerState(
    themeMode: ThemePreferenceMode,
    themePreset: AppThemePreset,
  ): CalendarUiState {
    val ownerEmail = DeveloperConfig.DEVELOPER_EMAIL
    val session =
      StaffSessionResponse(
        authorized = true,
        uid = "owner-uid-theme",
        email = ownerEmail,
        emailVerified = true,
        accountStatus = UserAccountStatus.ACTIVE,
        role = DevRole.OWNER_DEVELOPER,
        adminStatus = StaffAdminStatus.ACTIVE,
        permissions = AdminPermission.entries.toSet(),
        isOwner = true,
        canAccessDeveloperCenter = true,
        isRestricted = false,
        restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = true),
      )
    val validation = StaffSessionValidationState.Authorized(session)
    val settings = baseSettings(themeMode = themeMode, themePreset = themePreset)
    return CalendarUiState(
      isDeveloperAccount = true,
      userEmail = ownerEmail,
      userDisplayName = DeveloperConfig.OWNER_DISPLAY_NAME,
      sessionState = validation,
      sessionAccess =
        SessionAccessSnapshot(
          phase = SessionAccessPhase.ACTIVE,
          isSessionVerified = true,
          canAccessDeveloperCenter = true,
          canSyncCloud = true,
        ),
      developerCenterState =
        DeveloperCenterUiState(
          access =
            DeveloperCenterAccess.fromStaffSession(
              validationState = validation,
              activeUid = "owner-uid-theme",
              emailFallback = ownerEmail,
            ),
          selectedSubmenu = DeveloperSubmenu.DASHBOARD,
        ),
      settings = settings,
      iosAuroraAccessState = IosAuroraTrialPolicy.evaluate(settings, isVerifiedOwnerDeveloper = true),
    )
  }

  private fun dayInfo(
    date: ShiftDate,
    shift: ShiftType,
    isToday: Boolean = false,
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
      isWithinHorizon = true,
      isToday = isToday,
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
    )

  private fun sampleReport() =
    MonthlyReportSummary(
      yearMonth = ShiftYearMonth(2026, 11),
      periodStartDate = ShiftDate(2026, 11, 1),
      periodEndDate = ShiftDate(2026, 11, 30),
      cutoffDay = 1,
      isFutureMonth = false,
      totalScheduledWorkDays = 20,
      confirmedPresentDays = 16,
      confirmedPagiDays = 8,
      confirmedMalamDays = 8,
      confirmedNormalWorkDays = 15,
      confirmedHolidayWorkDays = 1,
      confirmedOffOvertimeDays = 1,
      unconfirmedWorkDays = 2,
      regularHours = 128,
      normalOvertimeHours = 64,
      holidayOvertimeHours = 12,
      offOvertimeMinutes = 60,
      totalOvertimeMinutes = 4620,
      totalWorkedMinutes = 12300,
      cutiDays = 1,
      sakitDays = 0,
      unpaidDays = 1,
      basicSalary = 6_500_000L,
      fixedMonthlyAllowance = 500_000L,
      attendanceAllowanceTotal = 0L,
      totalAllowance = 500_000L,
      allowanceBreakdown = emptyList(),
      hourlyWage = 40_462.0,
      normalOvertimePay = 1_850_000L,
      holidayOvertimePay = 520_000L,
      offOvertimePay = 120_000L,
      totalOvertimePay = 2_490_000L,
      unpaidDeduction = 0L,
      grossPay = 9_490_000L,
      bpjsKesehatanDeduction = 65_000L,
      bpjsJhtDeduction = 130_000L,
      bpjsJpDeduction = 0L,
      pph21Deduction = 0L,
      totalTaxAndBpjsDeduction = 195_000L,
      estimatedTakeHomePay = 9_295_000L,
      dailyRows =
        listOf(
          DailyReportRow(
            date = ShiftDate(2026, 11, 1),
            shiftLabel = "Pagi",
            statusLabel = "Hadir",
            timeDetail = "07:00 – 19:00",
            regularHours = 7.0,
            overtimeHours = 4.0,
            note = "",
          ),
          DailyReportRow(
            date = ShiftDate(2026, 11, 2),
            shiftLabel = "Malam",
            statusLabel = "Hadir",
            timeDetail = "19:00 – 07:00",
            regularHours = 7.0,
            overtimeHours = 4.0,
            note = "",
          ),
        ),
    )

  @Test
  fun userPreferencesRepository_persistsIndustrialAndPastelPresetsAndModes() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val prefs = UserPreferencesRepository(context)

    prefs.selectThemePresetWithMode(AppThemePreset.INDUSTRIAL_COMMAND, ThemePreferenceMode.DARK)
    var loaded = prefs.userSettings.first()
    assertEquals(AppThemePreset.INDUSTRIAL_COMMAND, loaded.themePreset)
    assertEquals(ThemePreferenceMode.DARK, loaded.themeMode)
    assertFalse(loaded.iosAuroraEnabled)

    prefs.selectThemePresetWithMode(AppThemePreset.PASTEL_DREAM, ThemePreferenceMode.LIGHT)
    loaded = prefs.userSettings.first()
    assertEquals(AppThemePreset.PASTEL_DREAM, loaded.themePreset)
    assertEquals(ThemePreferenceMode.LIGHT, loaded.themeMode)
    assertFalse(loaded.iosAuroraEnabled)

    prefs.selectThemePresetWithMode(AppThemePreset.DEFAULT, ThemePreferenceMode.DARK)
    loaded = prefs.userSettings.first()
    assertEquals(AppThemePreset.DEFAULT, loaded.themePreset)
  }

  @Test
  fun premiumThemeTrialPolicy_enforces12hTrialLockUnlockAndOwnerUnlimitedAcrossAllLimitedThemes() {
    val startMs = 1_760_000_000_000L
    val limitedIds =
      listOf(
        AppThemeId.IOS_AURORA,
        AppThemeId.INDUSTRIAL_COMMAND,
        AppThemeId.PASTEL_DREAM,
        AppThemeId.OBSIDIAN_YELLOW_GLASS,
      )

    limitedIds.forEach { themeId ->
      val freshSettings = baseSettings(themeMode = ThemePreferenceMode.LIGHT)
      val fresh = PremiumThemeTrialPolicy.evaluateTheme(themeId, freshSettings, isVerifiedOwnerDeveloper = false, nowMillis = startMs)
      assertTrue("$themeId should start with hasNeverStartedTrial", fresh.hasNeverStartedTrial)
      assertFalse(fresh.isLocked)
      assertEquals(CoinCosts.UNLOCK_PREMIUM_THEME, fresh.unlockCostCoins)

      val activeSettings =
        when (themeId) {
          AppThemeId.IOS_AURORA ->
            freshSettings.copy(iosAuroraEnabled = true, iosAuroraTrialStartedAtMillis = startMs)
          AppThemeId.INDUSTRIAL_COMMAND ->
            freshSettings.copy(themePreset = AppThemePreset.INDUSTRIAL_COMMAND, industrialTrialStartedAtMillis = startMs)
          AppThemeId.PASTEL_DREAM ->
            freshSettings.copy(themePreset = AppThemePreset.PASTEL_DREAM, pastelTrialStartedAtMillis = startMs)
          AppThemeId.OBSIDIAN_YELLOW_GLASS ->
            freshSettings.copy(themePreset = AppThemePreset.OBSIDIAN_YELLOW_GLASS, obsidianTrialStartedAtMillis = startMs)
          AppThemeId.DEFAULT -> freshSettings
        }

      // Within 12h: effectively active
      val midTrial =
        PremiumThemeTrialPolicy.evaluateTheme(
          themeId,
          activeSettings,
          isVerifiedOwnerDeveloper = false,
          nowMillis = startMs + 5L * 3600L * 1000L,
        )
      assertTrue("$themeId should be active mid-trial", midTrial.isTrialActive)
      assertTrue(midTrial.isEffectivelyActive)
      assertEquals(
        if (themeId == AppThemeId.IOS_AURORA) AppThemePreset.DEFAULT to true
        else PremiumThemeTrialPolicy.presetFor(themeId) to false,
        PremiumThemeTrialPolicy.resolveEffectiveTheme(activeSettings, false, nowMillis = startMs + 5L * 3600L * 1000L),
      )

      // After 12h: auto-locked and resolveEffectiveTheme falls back to DEFAULT
      val expired =
        PremiumThemeTrialPolicy.evaluateTheme(
          themeId,
          activeSettings,
          isVerifiedOwnerDeveloper = false,
          nowMillis = startMs + CoinCosts.PREMIUM_THEME_TRIAL_MILLIS,
        )
      assertTrue("$themeId must lock after 12h", expired.isLocked)
      assertFalse(expired.isEffectivelyActive)
      assertEquals(10, expired.unlockCostCoins)
      assertEquals(
        AppThemePreset.DEFAULT to false,
        PremiumThemeTrialPolicy.resolveEffectiveTheme(activeSettings, false, nowMillis = startMs + CoinCosts.PREMIUM_THEME_TRIAL_MILLIS),
      )

      // After permanent unlock: active even 30 days later
      val unlockedSettings =
        when (themeId) {
          AppThemeId.IOS_AURORA -> activeSettings.copy(iosAuroraUnlocked = true)
          AppThemeId.INDUSTRIAL_COMMAND -> activeSettings.copy(industrialUnlocked = true)
          AppThemeId.PASTEL_DREAM -> activeSettings.copy(pastelUnlocked = true)
          AppThemeId.OBSIDIAN_YELLOW_GLASS -> activeSettings.copy(obsidianUnlocked = true)
          AppThemeId.DEFAULT -> activeSettings
        }
      val unlocked =
        PremiumThemeTrialPolicy.evaluateTheme(
          themeId,
          unlockedSettings,
          isVerifiedOwnerDeveloper = false,
          nowMillis = startMs + 30L * 24L * 3600L * 1000L,
        )
      assertTrue("$themeId unlocked permanently", unlocked.isPermanentlyUnlocked)
      assertFalse(unlocked.isLocked)
      assertTrue(unlocked.isEffectivelyActive)

      // Verified Owner: unlimited free access anytime
      val owner =
        PremiumThemeTrialPolicy.evaluateTheme(
          themeId,
          activeSettings,
          isVerifiedOwnerDeveloper = true,
          nowMillis = startMs + 99L * 24L * 3600L * 1000L,
        )
      assertTrue("$themeId owner unlimited", owner.isOwnerUnlimited)
      assertFalse(owner.isLocked)
      assertEquals(0, owner.unlockCostCoins)
      assertTrue(owner.isEffectivelyActive)
    }
  }

  @Test
  fun userPreferencesRepository_defaultsToUserChosenMode_andPersistsObsidianTrialUnlockAndAccountSwitch() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    // Fresh unconfigured defaults no longer force Modern Dark (follow system/user choice)
    assertEquals(ThemePreferenceMode.AUTO_SYSTEM, CalendarUiState().settings.themeMode)

    val prefs = UserPreferencesRepository(context)
    // Choose Light mode explicitly and activate Obsidian Yellow Glass trial without altering Light mode
    prefs.updateThemeMode(ThemePreferenceMode.LIGHT)
    val startMs = 1_760_500_000_000L
    prefs.startPremiumThemeTrialAndEnable(AppThemePreset.OBSIDIAN_YELLOW_GLASS, startMs)
    var loaded = prefs.userSettings.first()
    assertEquals(ThemePreferenceMode.LIGHT, loaded.themeMode)
    assertEquals(AppThemePreset.OBSIDIAN_YELLOW_GLASS, loaded.themePreset)
    assertEquals(startMs, loaded.obsidianTrialStartedAtMillis)
    assertFalse(loaded.obsidianUnlocked)

    prefs.unlockPremiumThemePermanently(AppThemePreset.OBSIDIAN_YELLOW_GLASS, enableNow = true)
    loaded = prefs.userSettings.first()
    assertTrue(loaded.obsidianUnlocked)
    assertEquals(ThemePreferenceMode.LIGHT, loaded.themeMode)

    // Account switch resets limited theme trials/unlocks cleanly while preserving user's Dark/Light choice
    prefs.resetPreferencesForAccountSwitch("other-uid-2")
    loaded = prefs.userSettings.first()
    assertEquals(ThemePreferenceMode.LIGHT, loaded.themeMode)
    assertEquals(AppThemePreset.DEFAULT, loaded.themePreset)
    assertEquals(0L, loaded.obsidianTrialStartedAtMillis)
    assertFalse(loaded.obsidianUnlocked)
    assertEquals(0L, loaded.industrialTrialStartedAtMillis)
    assertFalse(loaded.industrialUnlocked)
    assertEquals(0L, loaded.pastelTrialStartedAtMillis)
    assertFalse(loaded.pastelUnlocked)
  }

  @Test
  fun appearanceSubmenu_displaysIndustrialAndPastelCardsBelowAuroraAndSupportsPreviewStudio() {
    val initialState =
      CalendarUiState(
        userEmail = "user@gmail.com",
        settings = baseSettings(themeMode = ThemePreferenceMode.DARK, themePreset = AppThemePreset.DEFAULT),
      )

    var appliedPreset: AppThemePreset? = null
    var appliedMode: ThemePreferenceMode? = null
    var toggledAurora: Boolean? = null

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = initialState.settings.themeMode,
          themePreset = initialState.settings.themePreset,
          iosAuroraEnabled = false,
        ) {
          SettingsScreen(
            uiState = initialState,
            onSaveBasicSalary = {},
            onSaveAllowance = { _, _, _, _ -> },
            onDeleteAllowance = {},
            onSaveCutoffDay = {},
            onSaveDeductionToggles = { _, _, _, _ -> },
            onSaveShowSalaryFeatures = {},
            onSaveThemeMode = {},
            onSaveThemePreset = { appliedPreset = it },
            onApplyThemeSelection = { preset, mode ->
              appliedPreset = preset
              appliedMode = mode
            },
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
            onToggleIosAurora = { toggledAurora = it },
            onUnlockIosAurora = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_appearance"))
    composeTestRule.onNodeWithTag("settings_menu_appearance").performClick()
    composeTestRule.waitForIdle()

    // Check card placement & ordering (compare each adjacent pair in the same viewport)
    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("industrial_command_theme_card"))
    composeTestRule.onNodeWithTag("industrial_command_theme_card").assertIsDisplayed()
    val auroraTopAtIndustrial =
      composeTestRule.onNodeWithTag("ios_aurora_theme_card").fetchSemanticsNode().boundsInRoot.top
    val industrialTopAtIndustrial =
      composeTestRule.onNodeWithTag("industrial_command_theme_card").fetchSemanticsNode().boundsInRoot.top
    assertTrue("Industrial Command must appear below iOS Aurora", industrialTopAtIndustrial > auroraTopAtIndustrial)

    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("pastel_dream_theme_card"))
    composeTestRule.onNodeWithTag("pastel_dream_theme_card").assertIsDisplayed()
    val industrialTopAtPastel =
      composeTestRule.onNodeWithTag("industrial_command_theme_card").fetchSemanticsNode().boundsInRoot.top
    val pastelTopAtPastel =
      composeTestRule.onNodeWithTag("pastel_dream_theme_card").fetchSemanticsNode().boundsInRoot.top
    assertTrue("Pastel Dream must appear below Industrial Command", pastelTopAtPastel > industrialTopAtPastel)

    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("obsidian_yellow_theme_card"))
    composeTestRule.onNodeWithTag("obsidian_yellow_theme_card").assertIsDisplayed()
    val pastelTopAtObsidian =
      composeTestRule.onNodeWithTag("pastel_dream_theme_card").fetchSemanticsNode().boundsInRoot.top
    val obsidianTopAtObsidian =
      composeTestRule.onNodeWithTag("obsidian_yellow_theme_card").fetchSemanticsNode().boundsInRoot.top
    assertTrue("Obsidian Yellow Glass must appear below Pastel Dream", obsidianTopAtObsidian > pastelTopAtObsidian)

    // Open Theme Preview Studio, test Cancel leaves no persisted changes, then Apply persists Pastel Dream Dark
    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("open_theme_preview_studio_button"))
    composeTestRule.onNodeWithTag("open_theme_preview_studio_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("theme_preview_studio_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("preview_contrast_audit_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("preview_select_${AppThemeId.PASTEL_DREAM.name.lowercase()}").performClick()
    composeTestRule.onNodeWithTag("preview_mode_dark").performClick()
    composeTestRule.onNodeWithTag("preview_tab_laporan").performClick()
    composeTestRule.onNodeWithTag("preview_cancel_theme_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(null, appliedPreset)

    // Reopen and Apply Industrial Command Light
    composeTestRule.onNodeWithTag("open_theme_preview_studio_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("preview_select_${AppThemeId.INDUSTRIAL_COMMAND.name.lowercase()}").performClick()
    composeTestRule.onNodeWithTag("preview_mode_light").performClick()
    composeTestRule.onNodeWithTag("preview_apply_theme_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(AppThemePreset.INDUSTRIAL_COMMAND, appliedPreset)
    assertEquals(ThemePreferenceMode.LIGHT, appliedMode)
    assertEquals(null, toggledAurora)

    // Test Reset Default button
    composeTestRule.onNodeWithTag("reset_default_theme_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(AppThemePreset.DEFAULT, appliedPreset)
    assertEquals(null, appliedMode)
  }

  @Test
  fun industrialAndPastelThemes_renderCoreScreensCleanlyInDarkAndLight() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val authManager = GoogleAuthManager(context)
    val month = ShiftYearMonth(2026, 11)
    val today = dayInfo(date = ShiftDate(2026, 11, 22), shift = ShiftType.PAGI, isToday = true)

    val combinations =
      listOf(
        AppThemePreset.INDUSTRIAL_COMMAND to ThemePreferenceMode.DARK,
        AppThemePreset.INDUSTRIAL_COMMAND to ThemePreferenceMode.LIGHT,
        AppThemePreset.PASTEL_DREAM to ThemePreferenceMode.LIGHT,
        AppThemePreset.PASTEL_DREAM to ThemePreferenceMode.DARK,
        AppThemePreset.OBSIDIAN_YELLOW_GLASS to ThemePreferenceMode.DARK,
        AppThemePreset.OBSIDIAN_YELLOW_GLASS to ThemePreferenceMode.LIGHT,
      )

    var activePair by androidx.compose.runtime.mutableStateOf(combinations.first())

    composeTestRule.setContent {
      val (preset, mode) = activePair
      val ownerState =
        verifiedOwnerState(themeMode = mode, themePreset = preset).copy(
          viewedMonth = month,
          todayScheduleInfo = today,
          calendarDays = listOf(today),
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
      val report = sampleReport()

      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = mode,
          themePreset = preset,
          iosAuroraEnabled = false,
          liquidGlassEnabled = preset == AppThemePreset.PASTEL_DREAM,
        ) {
          CalendarScreen(
            uiState = ownerState,
            onChangeMonth = {},
            onJumpToday = {},
            onJumpToMonth = {},
            onSelectStartDate = {},
            onSelectHorizon = {},
            onSelectDate = {},
            onSyncHolidays = {},
          )
          ReportScreen(
            report = report,
            settings = ownerState.settings,
            onChangeReportMonth = {},
            onJumpToCurrentMonth = {},
            onOpenCalendarForMonth = {},
            onShowFeedback = {},
          )
          CoinsScreen(
            uiState = ownerState,
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onShowFeedback = {},
          )
          DeveloperCenterScreen(
            uiState = ownerState,
            onNavigateBack = {},
            onRefreshAll = {},
            onSelectSubmenu = {},
            onLookupAdminEmail = {},
            onClearAdminLookup = {},
            onAddAdmin = { _, _, _, _ -> },
            onUpdateAdminRoleAndPermissions = { _, _, _, _ -> },
            onSetAdminStatus = { _, _ -> },
            onRevokeAdminAccess = { _, _ -> },
            onUpdateUserStatus = { _, _, _ -> },
            onSendDonorAppreciation = { _, _, _, _ -> },
            onSavePromoVoucher = { _, _ -> },
            onSaveAnnouncement = { _, _ -> },
            onDeleteAnnouncement = {},
            onUpdateSupportTicket = { _, _, _, _ -> },
            onSaveFeatureFlags = {},
            onSaveCustomShift = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onToggleCustomShift = { _, _ -> },
            onDeleteCustomShift = {},
            onSaveMaintenance = {},
            onCreateBackup = {},
            onSaveReleaseVersion = {},
            onReauthenticateOwner = {},
          )
          AuthScreen(googleAuthManager = authManager)
          MembershipAndDonationSheet(
            currentTier = MembershipTier.FREE,
            donationCount = 0,
            billingState = BillingUiState(),
            promptReason = null,
            onDismiss = {},
            onPurchaseMonthly = {},
            onPurchaseLifetime = {},
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onUnavailableNotice = {},
            isUnlimitedOwner = false,
          )
        }
      }
    }

    combinations.forEach { pair ->
      composeTestRule.runOnIdle { activePair = pair }
      composeTestRule.waitForIdle()
    }
  }

  @Test
  fun userPreferencesRepository_persistsAndResetsPerThemeGlassTransparencyLevels() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val prefs = UserPreferencesRepository(context)

    prefs.updateGlassTransparencyForTheme(LiquidGlassTransparencyLevels.KEY_DEFAULT, 0.72f)
    prefs.updateGlassTransparencyForTheme(LiquidGlassTransparencyLevels.KEY_IOS_AURORA, 0.88f)
    prefs.updateGlassTransparencyForTheme(LiquidGlassTransparencyLevels.KEY_INDUSTRIAL_COMMAND, 0.61f)
    prefs.updateGlassTransparencyForTheme(LiquidGlassTransparencyLevels.KEY_PASTEL_DREAM, 0.54f)
    prefs.updateGlassTransparencyForTheme(LiquidGlassTransparencyLevels.KEY_OBSIDIAN_YELLOW_GLASS, 0.77f)

    var loaded = prefs.userSettings.first().liquidGlassTransparencyLevels
    assertEquals(0.72f, loaded.defaultLevel, 0.01f)
    assertEquals(0.88f, loaded.iosAuroraLevel, 0.01f)
    assertEquals(0.61f, loaded.industrialCommandLevel, 0.01f)
    assertEquals(0.54f, loaded.pastelDreamLevel, 0.01f)
    assertEquals(0.77f, loaded.obsidianYellowLevel, 0.01f)

    prefs.resetGlassTransparencyLevels()
    loaded = prefs.userSettings.first().liquidGlassTransparencyLevels
    assertEquals(LiquidGlassTransparencyLevels.DEFAULT_STANDARD, loaded.defaultLevel, 0.01f)
    assertEquals(LiquidGlassTransparencyLevels.DEFAULT_IOS_AURORA, loaded.iosAuroraLevel, 0.01f)
    assertEquals(LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL, loaded.industrialCommandLevel, 0.01f)
    assertEquals(LiquidGlassTransparencyLevels.DEFAULT_PASTEL_DREAM, loaded.pastelDreamLevel, 0.01f)
    assertEquals(LiquidGlassTransparencyLevels.DEFAULT_OBSIDIAN_YELLOW, loaded.obsidianYellowLevel, 0.01f)
  }

  @Test
  fun appearanceSubmenu_perThemeGlassTransparencyControls_switchTabsApplyPresetsAndReset() {
    var currentSettings by
      mutableStateOf(
        baseSettings(themeMode = ThemePreferenceMode.DARK, themePreset = AppThemePreset.DEFAULT)
          .copy(liquidGlassEnabled = true),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = currentSettings.themeMode,
          themePreset = currentSettings.themePreset,
          iosAuroraEnabled = currentSettings.iosAuroraEnabled,
          liquidGlassEnabled = currentSettings.liquidGlassEnabled,
          liquidGlassTransparencyLevels = currentSettings.liquidGlassTransparencyLevels,
        ) {
          SettingsScreen(
            uiState = CalendarUiState(userEmail = "user@gmail.com", settings = currentSettings),
            onSaveBasicSalary = {},
            onSaveAllowance = { _, _, _, _ -> },
            onDeleteAllowance = {},
            onSaveCutoffDay = {},
            onSaveDeductionToggles = { _, _, _, _ -> },
            onSaveShowSalaryFeatures = {},
            onSaveThemeMode = {},
            onSaveThemePreset = {},
            onSaveLiquidGlassEnabled = { enabled ->
              currentSettings = currentSettings.copy(liquidGlassEnabled = enabled)
            },
            onSaveGlassTransparencyForTheme = { key, level ->
              currentSettings =
                currentSettings.copy(
                  liquidGlassTransparencyLevels =
                    currentSettings.liquidGlassTransparencyLevels.withLevelForKey(key, level),
                )
            },
            onResetGlassTransparencyLevels = {
              currentSettings =
                currentSettings.copy(liquidGlassTransparencyLevels = LiquidGlassTransparencyLevels())
            },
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
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_appearance"))
    composeTestRule.onNodeWithTag("settings_menu_appearance").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("glass_transparency_preview_strip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("glass_transparency_value").assertTextEquals("45%")

    // Switch to Industrial Command tab & apply Crystal 85% preset
    composeTestRule.onNodeWithTag("glass_theme_tab_${LiquidGlassTransparencyLevels.KEY_INDUSTRIAL_COMMAND.lowercase()}")
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("glass_transparency_value").assertTextEquals("40%")

    composeTestRule.onNodeWithTag("glass_preset_crystal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("glass_transparency_value").assertTextEquals("85%")
    assertEquals(0.85f, currentSettings.liquidGlassTransparencyLevels.industrialCommandLevel, 0.01f)

    // Switch to Pastel Dream tab & verify default 25% stayed independent
    composeTestRule.onNodeWithTag("glass_theme_tab_${LiquidGlassTransparencyLevels.KEY_PASTEL_DREAM.lowercase()}")
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("glass_transparency_value").assertTextEquals("25%")

    // Switch to Obsidian Yellow Glass tab & verify default 42%
    composeTestRule.onNodeWithTag("glass_theme_tab_${LiquidGlassTransparencyLevels.KEY_OBSIDIAN_YELLOW_GLASS.lowercase()}")
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("glass_transparency_value").assertTextEquals("42%")

    composeTestRule.onNodeWithTag("reset_glass_transparency_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(
      LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL,
      currentSettings.liquidGlassTransparencyLevels.industrialCommandLevel,
      0.01f,
    )
  }

  @Test
  fun appearanceSubmenu_obsidianYellowAndIndustrialLockedForExpiredNonOwnerAndUnlimitedForOwner() {
    val now = 1_760_000_000_000L
    val expiredSettings =
      baseSettings(themeMode = ThemePreferenceMode.DARK, themePreset = AppThemePreset.DEFAULT).copy(
        industrialTrialStartedAtMillis = now - (13L * 3600L * 1000L),
        pastelTrialStartedAtMillis = now - (13L * 3600L * 1000L),
        obsidianTrialStartedAtMillis = now - (13L * 3600L * 1000L),
      )
    val lockedUiState =
      CalendarUiState(
        userEmail = "worker@gmail.com",
        settings = expiredSettings,
        premiumThemeAccessMap = PremiumThemeTrialPolicy.evaluateAll(expiredSettings, isVerifiedOwnerDeveloper = false, nowMillis = now),
      )

    var unlockedTheme: AppThemeId? = null
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = expiredSettings.themeMode, themePreset = expiredSettings.themePreset) {
          SettingsScreen(
            uiState = lockedUiState,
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
            onUnlockPremiumTheme = { id, _ -> unlockedTheme = id },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_appearance"))
    composeTestRule.onNodeWithTag("settings_menu_appearance").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("unlock_obsidian_yellow_button"))
    composeTestRule.onNodeWithTag("obsidian_yellow_status_badge", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("unlock_obsidian_yellow_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(AppThemeId.OBSIDIAN_YELLOW_GLASS, unlockedTheme)
  }
}
