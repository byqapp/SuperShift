package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.UserSettings
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.AppLanguage
import com.example.data.model.BillingProductIds
import com.example.data.model.BillingUiState
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.MembershipTier
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.PromoVoucher
import com.example.data.model.ScheduleHorizon
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftYearMonth
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserAccountStatus
import com.example.domain.SessionAccessPhase
import com.example.domain.SessionAuthorizationPolicy
import com.example.ui.components.AccountSuspendedBlockingScreen
import com.example.ui.components.MembershipAndDonationSheet
import com.example.ui.components.SessionStatusBannerCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CoinsScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.developer.DeveloperCenterScreen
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
class StaffSessionAuthorizationTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings() =
    UserSettings(
      rotationStartDate = ShiftDate(2026, 11, 1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 5_500_000L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = true,
      enableBpjsJht = true,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.DARK,
      userName = "Pengguna Uji",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = AppLanguage.INDONESIAN,
    )

  private fun sampleSession(
    uid: String = "uid-1",
    role: DevRole = DevRole.NONE,
    canAccessDev: Boolean = false,
    isOwner: Boolean = false,
    accountStatus: UserAccountStatus = UserAccountStatus.ACTIVE,
    isRestricted: Boolean = false,
    restrictionReason: String = "",
    restrictions: SessionAccountRestrictions =
      SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = canAccessDev),
  ) =
    StaffSessionResponse(
      authorized = accountStatus != UserAccountStatus.SUSPENDED,
      uid = uid,
      email = "$uid@gmail.com",
      emailVerified = true,
      accountStatus = accountStatus,
      role = role,
      adminStatus = if (canAccessDev) StaffAdminStatus.ACTIVE else StaffAdminStatus.NONE,
      permissions = emptySet(),
      isOwner = isOwner,
      canAccessDeveloperCenter = canAccessDev,
      isRestricted = isRestricted,
      restrictionReason = restrictionReason,
      restrictions = restrictions,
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
      confirmedHolidayWorkDays = 0,
      confirmedOffOvertimeDays = 0,
      unconfirmedWorkDays = 0,
      regularHours = 126,
      normalOvertimeHours = 72,
      holidayOvertimeHours = 0,
      offOvertimeMinutes = 0,
      totalOvertimeMinutes = 4320,
      totalWorkedMinutes = 11880,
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
      holidayOvertimePay = 0L,
      offOvertimePay = 0L,
      totalOvertimePay = 1_800_000L,
      unpaidDeduction = 0L,
      grossPay = 7_800_000L,
      bpjsKesehatanDeduction = 55_000L,
      bpjsJhtDeduction = 110_000L,
      bpjsJpDeduction = 0L,
      pph21Deduction = 0L,
      totalTaxAndBpjsDeduction = 165_000L,
      estimatedTakeHomePay = 7_635_000L,
      dailyRows = emptyList(),
    )

  @Test
  fun accountSuspendedBlockingScreen_showsReasonLocalReassuranceAndSignOut() {
    var signedOut = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          AccountSuspendedBlockingScreen(
            reason = "Pelanggaran kebijakan akun.",
            userEmail = "susp@gmail.com",
            onSignOut = { signedOut = true },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("account_suspended_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("suspended_reason_text").assertIsDisplayed()
    composeTestRule.onNodeWithText("Pelanggaran kebijakan akun.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Data jadwal yang sudah tersinkronisasi di Cloud Firestore tetap aman dan tidak dihapus.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("suspended_sign_out_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(signedOut)
  }

  @Test
  fun sessionStatusBannerCard_handlesRestrictedNetworkErrorAndSessionRevokedActions() {
    var retryCount = 0
    var reauthCount = 0
    var signOutCount = 0

    val networkSnap =
      SessionAuthorizationPolicy.evaluate("uid-1", StaffSessionValidationState.NetworkError("Offline"))
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          SessionStatusBannerCard(
            sessionAccess = networkSnap,
            onRetryValidation = { retryCount++ },
            onReauthenticate = { reauthCount++ },
            onSignOut = { signOutCount++ },
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("session_status_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("session_retry_button").performClick()
    assertEquals(1, retryCount)
  }

  @Test
  fun sessionStatusBannerCard_showsReauthAndSignOutOnSessionRevoked() {
    var reauthCount = 0
    var signOutCount = 0
    val revokedSnap =
      SessionAuthorizationPolicy.evaluate("uid-1", StaffSessionValidationState.SessionRevoked("Dicabut"))

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          SessionStatusBannerCard(
            sessionAccess = revokedSnap,
            onRetryValidation = {},
            onReauthenticate = { reauthCount++ },
            onSignOut = { signOutCount++ },
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("session_status_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("session_reauth_button").performClick()
    composeTestRule.onNodeWithTag("session_sign_out_button").performClick()
    assertEquals(1, reauthCount)
    assertEquals(1, signOutCount)
  }

  @Test
  fun coinsScreen_and_membershipSheet_disableDonationsWhenSessionRestricted() {
    val restrictedSnap =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.Restricted(
          session = sampleSession(uid = "uid-1", accountStatus = UserAccountStatus.RESTRICTED, isRestricted = true),
          reason = "Pembatasan donasi aktif",
          restrictions = SessionAccountRestrictions.restrictedDefaults(),
        ),
      )
    val uiState =
      CalendarUiState(
        userEmail = "uid-1@gmail.com",
        settings = baseSettings(),
        sessionAccess = restrictedSnap,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          CoinsScreen(
            uiState = uiState,
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onShowFeedback = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("coins_session_blocked_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_donate_btn_${BillingProductIds.DONATE_COFFEE}"))
    composeTestRule.onNodeWithTag("coins_donate_btn_${BillingProductIds.DONATE_COFFEE}").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_restore_purchases_btn"))
    composeTestRule.onNodeWithTag("coins_restore_purchases_btn").assertIsNotEnabled()
  }

  @Test
  fun membershipSheet_disablesDonationAndRestoreButtonsWhenSessionBlocked() {
    val networkSnap =
      SessionAuthorizationPolicy.evaluate("uid-1", StaffSessionValidationState.NetworkError("Offline"))
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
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
            sessionAccess = networkSnap,
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("membership_session_blocked_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("donate_button_${BillingProductIds.DONATE_COFFEE}").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("restore_purchases_button").assertIsNotEnabled()
  }

  @Test
  fun reportScreen_disablesCoinExportsUnderRestrictedWhilePreservingSummary() {
    val settings = baseSettings()
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          ReportScreen(
            report = sampleReport(),
            settings = settings,
            onChangeReportMonth = {},
            onJumpToCurrentMonth = {},
            onOpenCalendarForMonth = {},
            onShowFeedback = {},
            canUseCoinExport = false,
            coinExportBlockedReason = "Fitur koin dan ekspor berbayar dinonaktifkan karena akun berstatus Terbatas (RESTRICTED).",
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("report_month_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("report_export_blocked_notice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_pdf_save_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("export_pdf_print_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("export_excel_save_button").assertIsNotEnabled()
  }

  @Test
  fun developerCenterScreen_blocksAccessWhenSessionStateIsNotVerifiedEvenIfLegacyAccessCachedTrue() {
    val staleOwnerAccess =
      DeveloperCenterAccess(
        uid = "owner-uid-001",
        email = DeveloperConfig.DEVELOPER_EMAIL,
        displayName = "Owner",
        emailVerified = true,
        role = DevRole.OWNER_DEVELOPER,
        adminStatus = AdminAccountStatus.ACTIVE,
        permissions = AdminPermission.entries.toSet(),
        customClaimsVerified = true,
      )
    val networkState = StaffSessionValidationState.NetworkError("Tidak dapat memverifikasi sesi server.")
    val blockedSnap = SessionAuthorizationPolicy.evaluate("owner-uid-001", networkState)
    val uiState =
      CalendarUiState(
        userEmail = DeveloperConfig.DEVELOPER_EMAIL,
        isDeveloperAccount = true,
        settings = baseSettings(),
        developerCenterState = DeveloperCenterUiState(access = staleOwnerAccess),
        sessionState = networkState,
        sessionAccess = blockedSnap,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState = uiState,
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

    composeTestRule.onNodeWithTag("developer_access_denied_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("developer_center_root").assertDoesNotExist()
  }
}
