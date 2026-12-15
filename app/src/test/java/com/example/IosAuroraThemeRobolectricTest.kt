package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AdminPermission
import com.example.data.model.AppLanguage
import com.example.data.model.CoinCosts
import com.example.data.model.DailyReportRow
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.HorizonSummary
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
import com.example.domain.SessionAccessPhase
import com.example.domain.SessionAccessSnapshot
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CoinsScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.developer.DeveloperCenterScreen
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
class IosAuroraThemeRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    themeMode: ThemePreferenceMode = ThemePreferenceMode.LIGHT,
    iosAuroraEnabled: Boolean = false,
    iosAuroraTrialStartedAtMillis: Long = 0L,
    iosAuroraUnlocked: Boolean = false,
  ) =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 6_000_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = themeMode,
      userName = "Budi Aurora",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      coinBalance = 10,
      totalCoinsEarned = 10,
      totalCoinsSpent = 0,
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = AppLanguage.INDONESIAN,
      iosAuroraEnabled = iosAuroraEnabled,
      iosAuroraTrialStartedAtMillis = iosAuroraTrialStartedAtMillis,
      iosAuroraUnlocked = iosAuroraUnlocked,
    )

  private fun verifiedOwnerState(
    themeMode: ThemePreferenceMode = ThemePreferenceMode.DARK,
    iosAuroraEnabled: Boolean = true,
  ): CalendarUiState {
    val ownerEmail = DeveloperConfig.DEVELOPER_EMAIL
    val session =
      StaffSessionResponse(
        authorized = true,
        uid = "owner-uid-1",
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
    val settings =
      baseSettings(
        themeMode = themeMode,
        iosAuroraEnabled = iosAuroraEnabled,
      )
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
              activeUid = "owner-uid-1",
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
      isWithinHorizon = true,
      isToday = isToday,
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      effectiveTimeRangeOverride = effectiveRange,
      effectiveRegularHoursOverride = regularHours,
      effectiveOvertimeHoursOverride = overtimeHours,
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
      basicSalary = 6_000_000L,
      fixedMonthlyAllowance = 500_000L,
      attendanceAllowanceTotal = 0L,
      totalAllowance = 500_000L,
      allowanceBreakdown = emptyList(),
      hourlyWage = 37_572.0,
      normalOvertimePay = 1_750_000L,
      holidayOvertimePay = 500_000L,
      offOvertimePay = 100_000L,
      totalOvertimePay = 2_350_000L,
      unpaidDeduction = 0L,
      grossPay = 8_850_000L,
      bpjsKesehatanDeduction = 60_000L,
      bpjsJhtDeduction = 120_000L,
      bpjsJpDeduction = 0L,
      pph21Deduction = 0L,
      totalTaxAndBpjsDeduction = 180_000L,
      estimatedTakeHomePay = 8_670_000L,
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
          DailyReportRow(
            date = ShiftDate(2026, 11, 5),
            shiftLabel = "Off",
            statusLabel = "Off",
            timeDetail = "-",
            regularHours = 0.0,
            overtimeHours = 0.0,
            note = "",
          ),
        ),
    )

  @Test
  fun auroraTrialPolicy_enforces12HourTrialAutoLockUnlockAndOwnerExclusivity() {
    val startMs = 1_760_000_000_000L

    // 1. Never started trial
    val fresh = IosAuroraTrialPolicy.evaluate(baseSettings(), isVerifiedOwnerDeveloper = false, nowMillis = startMs)
    assertTrue(fresh.hasNeverStartedTrial)
    assertFalse(fresh.isTrialActive)
    assertFalse(fresh.isLocked)
    assertFalse(fresh.isEffectivelyActive)
    assertEquals(CoinCosts.UNLOCK_IOS_AURORA, fresh.unlockCostCoins)

    // 2. Trial active at 6 hours elapsed (6 hours left)
    val activeSettings = baseSettings(iosAuroraEnabled = true, iosAuroraTrialStartedAtMillis = startMs)
    val activeEval =
      IosAuroraTrialPolicy.evaluate(
        activeSettings,
        isVerifiedOwnerDeveloper = false,
        nowMillis = startMs + 6L * 3600L * 1000L,
      )
    assertTrue(activeEval.isTrialActive)
    assertFalse(activeEval.isLocked)
    assertTrue(activeEval.isEffectivelyActive)
    assertEquals(6L * 3600L * 1000L, activeEval.remainingTrialMillis)
    assertTrue(IosAuroraTrialPolicy.formatRemaining(activeEval.remainingTrialMillis, isEnglish = false).contains("6j"))

    // 3. Auto-locked at exactly 12 hours elapsed
    val expiredEval =
      IosAuroraTrialPolicy.evaluate(
        activeSettings,
        isVerifiedOwnerDeveloper = false,
        nowMillis = startMs + CoinCosts.IOS_AURORA_TRIAL_MILLIS,
      )
    assertFalse(expiredEval.isTrialActive)
    assertTrue(expiredEval.isLocked)
    assertFalse(expiredEval.isEffectivelyActive)
    assertEquals(10, expiredEval.unlockCostCoins)

    // 4. Permanently unlocked after 10 coins even 30 days later
    val unlockedEval =
      IosAuroraTrialPolicy.evaluate(
        activeSettings.copy(iosAuroraUnlocked = true),
        isVerifiedOwnerDeveloper = false,
        nowMillis = startMs + 30L * 24L * 3600L * 1000L,
      )
    assertTrue(unlockedEval.isPermanentlyUnlocked)
    assertFalse(unlockedEval.isLocked)
    assertTrue(unlockedEval.isEffectivelyActive)

    // 5. Verified Owner has unlimited free access anytime with 0 coin cost
    val ownerEval =
      IosAuroraTrialPolicy.evaluate(
        baseSettings(iosAuroraEnabled = true, iosAuroraTrialStartedAtMillis = startMs),
        isVerifiedOwnerDeveloper = true,
        nowMillis = startMs + 99L * 24L * 3600L * 1000L,
      )
    assertTrue(ownerEval.isOwnerUnlimited)
    assertFalse(ownerEval.isLocked)
    assertTrue(ownerEval.isEffectivelyActive)
    assertEquals(0, ownerEval.unlockCostCoins)
  }

  @Test
  fun userPreferencesRepository_persistsAuroraStateAndResetsOnAccountSwitch() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val prefs = UserPreferencesRepository(context)
    val startMs = 1_760_123_456_000L

    prefs.startIosAuroraTrialAndEnable(startMs)
    var loaded = prefs.userSettings.first()
    assertTrue(loaded.iosAuroraEnabled)
    assertEquals(startMs, loaded.iosAuroraTrialStartedAtMillis)
    assertFalse(loaded.iosAuroraUnlocked)

    prefs.unlockIosAuroraPermanently(enableNow = true)
    loaded = prefs.userSettings.first()
    assertTrue(loaded.iosAuroraEnabled)
    assertTrue(loaded.iosAuroraUnlocked)

    // Switching user account clears Aurora trial/unlock so accounts stay isolated
    prefs.resetPreferencesForAccountSwitch("new-user-uid")
    loaded = prefs.userSettings.first()
    assertFalse(loaded.iosAuroraEnabled)
    assertEquals(0L, loaded.iosAuroraTrialStartedAtMillis)
    assertFalse(loaded.iosAuroraUnlocked)
  }

  @Test
  fun appearanceSubmenu_displaysLockedUnlockButtonForExpiredNonOwner() {
    val now = 1_760_000_000_000L
    val lockedSettings =
      baseSettings(
        themeMode = ThemePreferenceMode.LIGHT,
        iosAuroraEnabled = false,
        iosAuroraTrialStartedAtMillis = now - (13L * 3600L * 1000L),
        iosAuroraUnlocked = false,
      )
    val lockedState =
      CalendarUiState(
        userEmail = "user@gmail.com",
        settings = lockedSettings,
        iosAuroraAccessState =
          IosAuroraTrialPolicy.evaluate(
            lockedSettings,
            isVerifiedOwnerDeveloper = false,
            nowMillis = now,
          ),
      )

    var unlockClicked = false
    var toggleValue: Boolean? = null

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = lockedState.settings.themeMode,
          iosAuroraEnabled = lockedState.isIosAuroraActive,
        ) {
          SettingsScreen(
            uiState = lockedState,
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
            onToggleIosAurora = { toggleValue = it },
            onUnlockIosAurora = { unlockClicked = true },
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
      .performScrollToNode(hasTestTag("ios_aurora_theme_card"))
    composeTestRule.onNodeWithTag("ios_aurora_theme_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ios_aurora_status_badge", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Terkunci (10 Koin)", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("unlock_ios_aurora_button"))
    composeTestRule.onNodeWithTag("unlock_ios_aurora_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue(unlockClicked)
    assertEquals(null, toggleValue)
  }

  @Test
  fun appearanceSubmenu_displaysOwnerUnlimitedBadgeForVerifiedOwner() {
    val ownerState = verifiedOwnerState(themeMode = ThemePreferenceMode.DARK, iosAuroraEnabled = true)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ownerState.settings.themeMode,
          iosAuroraEnabled = ownerState.isIosAuroraActive,
        ) {
          SettingsScreen(
            uiState = ownerState,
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
            onToggleIosAurora = {},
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

    composeTestRule.onNodeWithTag("appearance_submenu_list")
      .performScrollToNode(hasTestTag("ios_aurora_theme_card"))
    composeTestRule.onNodeWithTag("ios_aurora_theme_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ios_aurora_status_badge", useUnmergedTree = true)
      .assert(hasAnyChild(hasText("Owner Unlimited")))
    composeTestRule.onNodeWithTag("ios_aurora_owner_hint", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun auroraLight_rendersReportAndRealDataChartsCleanly() {
    val settings = baseSettings(themeMode = ThemePreferenceMode.LIGHT, iosAuroraEnabled = true)
    val realReport = sampleReport()

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ThemePreferenceMode.LIGHT,
          iosAuroraEnabled = true,
        ) {
          ReportScreen(
            report = realReport,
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
    composeTestRule.onNodeWithTag("report_month_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("salary_estimate_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("report_charts_card").assertIsDisplayed()
  }

  @Test
  fun auroraDark_rendersCalendarScreenWithoutErrors() {
    val ownerState = verifiedOwnerState(themeMode = ThemePreferenceMode.DARK, iosAuroraEnabled = true)
    val month = ShiftYearMonth(2026, 11)
    val todaySchedule =
      dayInfo(
        date = ShiftDate(2026, 11, 22),
        shift = ShiftType.PAGI,
        isToday = true,
        effectiveRange = "07:00 – 19:00",
        regularHours = 7.0,
        overtimeHours = 4.0,
      )
    val calendarState =
      ownerState.copy(
        viewedMonth = month,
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
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ThemePreferenceMode.DARK,
          iosAuroraEnabled = true,
        ) {
          CalendarScreen(
            uiState = calendarState,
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
    composeTestRule.onNodeWithTag("today_hero_card").assertIsDisplayed()
  }

  @Test
  fun auroraDark_rendersDeveloperCenterCleanly() {
    val ownerState = verifiedOwnerState(themeMode = ThemePreferenceMode.DARK, iosAuroraEnabled = true)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ThemePreferenceMode.DARK,
          iosAuroraEnabled = true,
        ) {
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
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("developer_center_root").assertIsDisplayed()
  }

  @Test
  fun auroraLight_rendersCoinsUsageRuleForIosAurora() {
    val state =
      CalendarUiState(
        userEmail = "user@gmail.com",
        settings = baseSettings(themeMode = ThemePreferenceMode.LIGHT, iosAuroraEnabled = true),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(
          themeMode = ThemePreferenceMode.LIGHT,
          iosAuroraEnabled = true,
        ) {
          CoinsScreen(
            uiState = state,
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onShowFeedback = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coins_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_usage_guide_card"))
    composeTestRule
      .onNodeWithText(
        "Buka Tema Premium (iOS Aurora, Industrial Command, Pastel Dream & Obsidian Yellow Glass) Permanen (per tema setelah 12 jam trial)"
      )
      .assertIsDisplayed()
  }
}
