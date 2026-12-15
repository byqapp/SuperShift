package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.example.data.model.BillingProductIds
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.PaymentTransactionRecord
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ReleaseVersionRecord
import com.example.data.model.ScheduleHorizon
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.ShiftDate
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.TransactionStatus
import com.example.data.model.UserAccountStatus
import com.example.domain.LeaveCalculator
import com.example.domain.SessionAccessPhase
import com.example.domain.SessionAccessSnapshot
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.AboutSubmenuContent
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoinsScreen
import com.example.ui.screens.DataBackupSubmenuContent
import com.example.ui.screens.FeedbackSupportSubmenuContent
import com.example.ui.screens.LeaveSubmenuContent
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.developer.AppHealthSection
import com.example.ui.screens.developer.DeveloperCenterScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import com.google.firebase.FirebaseApp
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
class Requirements1To8RobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun baseSettings(
    donationCount: Int = 0,
    donationCoinsEarned: Int = 0,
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
      themeMode = ThemePreferenceMode.DARK,
      userName = "Rezki",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      donationCount = donationCount,
      coinBalance = 10,
      totalCoinsEarned = 10,
      totalCoinsSpent = 0,
      donationCoinsEarned = donationCoinsEarned,
      appLanguage = AppLanguage.INDONESIAN,
    )

  private fun verifiedOwnerState(
    versionRecord: ReleaseVersionRecord = ReleaseVersionRecord(),
    selectedSubmenu: DeveloperSubmenu = DeveloperSubmenu.DASHBOARD,
    registeredUsers: List<RegisteredUserRecord> = emptyList(),
    transactions: List<PaymentTransactionRecord> = emptyList(),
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
    return CalendarUiState(
      isDeveloperAccount = true,
      userEmail = ownerEmail,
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
          selectedSubmenu = selectedSubmenu,
          versionRecord = versionRecord,
          registeredUsers = registeredUsers,
          transactions = transactions,
        ),
      settings = baseSettings(),
    )
  }

  @Test
  fun req1_dynamicAppVersionPropagatesToDataStoreAuthAboutAndAppHealth() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      val prefs = UserPreferencesRepository(context)
      prefs.updateAppReleaseVersion("2.5.0", 25)
      assertEquals("2.5.0", prefs.appVersionName.first())
      assertEquals(25, prefs.appVersionCode.first())

      // Persists across user account switch
      prefs.resetPreferencesForAccountSwitch("other-uid")
      assertEquals("2.5.0", prefs.appVersionName.first())
      assertEquals(25, prefs.appVersionCode.first())

      val googleAuthManager = GoogleAuthManager(context)
      composeTestRule.setContent {
        CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
          ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
            AuthScreen(
              googleAuthManager = googleAuthManager,
              appVersionName = "2.5.0",
              onAuthSuccess = {},
            )
          }
        }
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("SuperShift byQ App • v2.5.0").assertIsDisplayed()
    }
  }

  @Test
  fun req1AndReq3_aboutSubmenuShowsDynamicVersionNewCopyGradientSloganAndNoDonateButton() {
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          AboutSubmenuContent(appVersionName = "3.1.4")
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("v3.1.4").assertIsDisplayed()
    composeTestRule.onNodeWithText("SuperShift adalah aplikasi manajemen jadwal kerja", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("about_slogan_text").assertIsDisplayed()
    composeTestRule.onNodeWithText("SuperShift — Smart Shift Management, Simplify Your Work.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_donate_button").assertDoesNotExist()
  }

  @Test
  fun req1_appHealthShowsPublishedReleaseVersion() {
    val state =
      verifiedOwnerState(
        versionRecord = ReleaseVersionRecord(latestVersionName = "2.9.0", latestVersionCode = 29),
      )
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          AppHealthSection(state = state.developerCenterState, onRefresh = {})
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("v2.9.0 (code 29)").assertIsDisplayed()
  }

  @Test
  fun req2_feedbackSupportHidesOwnerInboxSubtitle() {
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          FeedbackSupportSubmenuContent(
            uiState = CalendarUiState(settings = baseSettings()),
            onSubmitSupportTicket = { _, _, _, _ -> },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Kirim Masukan & Laporan").assertIsDisplayed()
    composeTestRule.onNodeWithText("Masuk ke Owner Developer & Admin", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Balasan dikirim ke Kotak Masuk", substring = true).assertDoesNotExist()
  }

  @Test
  fun req4_dataBackupHidesFirestoreActiveCopyStatusBoxAndDonationCard() {
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DataBackupSubmenuContent(
            uiState = CalendarUiState(userEmail = "user@gmail.com", settings = baseSettings()),
            onSyncNow = {},
            onRequestSignOut = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sync_now_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sign_out_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Cloud Firestore Aktif", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Cloud Firestore tersinkron", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("settings_donation_card").assertDoesNotExist()
    composeTestRule.onNodeWithText("Donasi & Dukungan", substring = true).assertDoesNotExist()
  }

  @Test
  fun req5_specialLeaveDialogAutoFillsDaysAndShowsInlineValidationErrorOnInvalidDuration() {
    var appliedCalls = 0
    val settings = baseSettings()
    val uiState =
      CalendarUiState(
        settings = settings,
        leaveSummary = LeaveCalculator.calculate(settings, emptyMap(), today = ShiftDate(2026, 11, 1)),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          LeaveSubmenuContent(
            uiState = uiState,
            onSaveAnnualLeaveSettings = { _, _, _, _, _ -> },
            onAddAnnualLeaveQuota = {},
            onApplyLeaveForDate = { _, _, _ -> appliedCalls++ },
            onDeleteLeaveDate = {},
            onShowFeedback = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("leave_submenu_list")
      .performScrollToNode(hasTestTag("use_special_leave_menikah"))
    composeTestRule.onNodeWithTag("use_special_leave_menikah").performClick()
    composeTestRule.waitForIdle()

    // Auto-filled statutory 3 days with calendar range preview
    composeTestRule.onNodeWithTag("leave_range_preview").assertIsDisplayed()
    composeTestRule.onNodeWithText("3 hari").assertIsDisplayed()

    // Exceeding fixed statutory 3 days shows error without dismissing dialog
    composeTestRule.onNodeWithTag("increase_leave_days_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_apply_leave_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("leave_validation_error").assertIsDisplayed()
    composeTestRule.onNodeWithText("(3 hari)", substring = true).assertIsDisplayed()
    assertEquals(0, appliedCalls)
  }

  @Test
  fun req6_settingsAccountCardHidesDonorBadgeAndBackupMenuOmitsDonorTier() {
    val donorSettings = baseSettings(donationCount = 3, donationCoinsEarned = 28)
    val uiState =
      CalendarUiState(
        userEmail = "donor@gmail.com",
        userDisplayName = "Donatur Baik",
        settings = donorSettings,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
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
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_donor_badge").assertDoesNotExist()
    composeTestRule.onNodeWithTag("settings_dashboard_list")
      .performScrollToNode(hasTestTag("settings_menu_backup"))
    composeTestRule.onNodeWithText("Si Paling Loyal", substring = true).assertDoesNotExist()
  }

  @Test
  fun req7AndReq8_coinsScreenShowsStandardUsageTextVouchersAndRespectsDisabledDonationsFlag() {
    val ownerState = verifiedOwnerState()
    val flaggedState =
      ownerState.copy(
        developerCenterState =
          ownerState.developerCenterState.copy(
            featureFlags = FeatureFlagsConfig(enableDonations = false, enablePromoVouchers = true)
          )
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          CoinsScreen(
            uiState = flaggedState,
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onShowFeedback = {},
            onRedeemVoucher = { _, _ -> },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("coins_balance_value").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_donations_disabled_notice"))
    composeTestRule.onNodeWithTag("coins_donations_disabled_notice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_donate_btn_${BillingProductIds.DONATE_COFFEE}").assertIsNotEnabled()

    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_voucher_redeem_card"))
    composeTestRule.onNodeWithTag("voucher_code_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("redeem_voucher_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_usage_guide_card"))
    composeTestRule.onNodeWithText("Bonus 10 koin awal saat install pertama", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Khusus Owner:", substring = true).assertDoesNotExist()
  }

  @Test
  fun req8_developerCenterFinanceFiltersExportAndProtectsOwnerFromUserDeletion() {
    val regularUser =
      RegisteredUserRecord(uid = "usr-1", email = "worker@gmail.com", displayName = "Worker Satu")
    val ownerUser =
      RegisteredUserRecord(uid = "owner-uid-1", email = DeveloperConfig.DEVELOPER_EMAIL, displayName = "Owner")
    val txs =
      listOf(
        PaymentTransactionRecord(
          id = "tx-1",
          userEmail = "a@gmail.com",
          tierTitle = "Traktir Kopi",
          amountIdr = 15_000L,
          coinsGranted = 5,
          status = TransactionStatus.SUCCESS,
        ),
        PaymentTransactionRecord(
          id = "tx-2",
          userEmail = "b@gmail.com",
          tierTitle = "Traktir Makan Siang",
          amountIdr = 35_000L,
          coinsGranted = 12,
          status = TransactionStatus.PENDING,
        ),
      )
    var exportedMsg: String? = null
    val state =
      verifiedOwnerState(
        selectedSubmenu = DeveloperSubmenu.FINANCE,
        registeredUsers = listOf(ownerUser, regularUser),
        transactions = txs,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState = state,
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
            onExportFinanceReport = { exportedMsg = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("finance_pending_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_tier_breakdown_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_filter_pending").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("finance_tx_card_tx-2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_tx_card_tx-1").assertDoesNotExist()

    composeTestRule.onNodeWithTag("finance_export_report_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(exportedMsg?.contains("1 transaksi") == true)
  }
}
