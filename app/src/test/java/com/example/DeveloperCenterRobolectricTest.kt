package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasTestTag
import com.example.data.local.UserSettings
import com.example.data.model.AccountDeletionRequestRecord
import com.example.data.model.AccountDeletionRequestStatus
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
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
class DeveloperCenterRobolectricTest {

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
      themePreset = AppThemePreset.DEFAULT,
      textScale = TextScaleOption.MEDIUM,
      liquidGlassEnabled = false,
      userName = "",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Tersinkronisasi",
      shiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
      appLanguage = AppLanguage.INDONESIAN,
    )

  private fun ownerAccess() =
    DeveloperCenterAccess(
      uid = "owner-uid-001",
      email = DeveloperConfig.DEVELOPER_EMAIL,
      displayName = "Owner SuperShift",
      emailVerified = true,
      role = DevRole.OWNER_DEVELOPER,
      customClaimsVerified = true,
    )

  @Test
  fun unauthorizedUser_rendersAccessDeniedScreenAndNavigatesBack() {
    var backClicked = false
    val uiState =
      CalendarUiState(
        userEmail = "user.biasa@gmail.com",
        isDeveloperAccount = false,
        settings = baseSettings(),
        developerCenterState =
          DeveloperCenterUiState(
            access =
              DeveloperCenterAccess(
                uid = "user-123",
                email = "user.biasa@gmail.com",
                emailVerified = true,
                role = DevRole.NONE,
                denialReason = "Akun reguler tidak diizinkan mengakses Developer Center.",
              )
          ),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState = uiState,
            onNavigateBack = { backClicked = true },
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
    composeTestRule.onNodeWithText("Akses Ditolak — Developer Center").assertIsDisplayed()
    composeTestRule.onNodeWithTag("access_denied_back_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(backClicked)
  }

  @Test
  fun limitedAdmin_hidesAdminManagementChipAndBlocksDirectRouteAccess() {
    val opsAccess =
      DeveloperCenterAccess(
        uid = "ops-1",
        email = "ops@gmail.com",
        displayName = "Admin Ops",
        emailVerified = true,
        role = DevRole.ADMIN_OPERATIONAL,
        adminStatus = AdminAccountStatus.ACTIVE,
        permissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_TICKETS),
        customClaimsVerified = true,
      )
    var devState by mutableStateOf(
      DeveloperCenterUiState(
        access = opsAccess,
        selectedSubmenu = DeveloperSubmenu.DASHBOARD,
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState =
              CalendarUiState(
                isDeveloperAccount = true,
                settings = baseSettings(),
                developerCenterState = devState,
              ),
            onNavigateBack = {},
            onRefreshAll = {},
            onSelectSubmenu = { devState = devState.copy(selectedSubmenu = it) },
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
    // Top submenu chips under header are removed; navigation uses side drawer
    composeTestRule.onNodeWithTag("dev_chip_dashboard").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dev_chip_admin_management").assertDoesNotExist()

    composeTestRule.onNodeWithTag("developer_drawer_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dev_nav_dashboard").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dev_nav_feedback_support").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dev_nav_admin_management").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dev_nav_security_access").assertDoesNotExist()

    // Simulate direct route attempt to ADMIN_MANAGEMENT
    devState = devState.copy(selectedSubmenu = DeveloperSubmenu.ADMIN_MANAGEMENT)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dev_nav_admin_management").assertDoesNotExist()
    composeTestRule.onNodeWithTag("admin_management_list").assertDoesNotExist()
  }

  @Test
  fun ownerDeveloper_canAddAdminLookupVerifyAndToggleOrRevokeViaConfirmation() {
    val existingAdmin =
      AdminAccountRecord(
        uid = "adm-existing-1",
        email = "staff.lama@gmail.com",
        displayName = "Staff Lama",
        role = DevRole.ADMIN_OPERATIONAL,
        status = AdminAccountStatus.ACTIVE,
        permissions = DeveloperRbacPolicy.DEFAULT_OPERATIONAL_PERMISSIONS,
      )
    val candidateUser =
      RegisteredUserRecord(
        uid = "user-candidate-77",
        email = "calon.admin@gmail.com",
        displayName = "Calon Admin",
      )

    var lookupCalledWith: String? = null
    var addedAdminEmail: String? = null
    var addedRole: DevRole? = null
    var statusChangedTo: AdminAccountStatus? = null
    var revokedUid: String? = null

    var devState by mutableStateOf(
      DeveloperCenterUiState(
        access = ownerAccess(),
        selectedSubmenu = DeveloperSubmenu.ADMIN_MANAGEMENT,
        adminAccounts = listOf(existingAdmin),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState =
              CalendarUiState(
                isDeveloperAccount = true,
                userEmail = DeveloperConfig.DEVELOPER_EMAIL,
                settings = baseSettings(),
                developerCenterState = devState,
              ),
            onNavigateBack = {},
            onRefreshAll = {},
            onSelectSubmenu = { devState = devState.copy(selectedSubmenu = it) },
            onLookupAdminEmail = { email ->
              lookupCalledWith = email
              devState = devState.copy(adminLookupResult = candidateUser, adminLookupMessage = null)
            },
            onClearAdminLookup = {
              devState = devState.copy(adminLookupResult = null, adminLookupMessage = null)
            },
            onAddAdmin = { user, role, perms, onSuccess ->
              addedAdminEmail = user.email
              addedRole = role
              assertTrue(perms.isNotEmpty())
              onSuccess()
            },
            onUpdateAdminRoleAndPermissions = { _, _, _, _ -> },
            onSetAdminStatus = { _, nextStatus -> statusChangedTo = nextStatus },
            onRevokeAdminAccess = { target, onSuccess ->
              revokedUid = target.uid
              onSuccess()
            },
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

    // KPI stat cards & existing admin visible
    composeTestRule.onNodeWithTag("admin_stat_total").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_card_adm-existing-1").assertIsDisplayed()

    // 1. Add Admin flow
    composeTestRule.onNodeWithTag("add_admin_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("add_admin_email_input").performTextInput("calon.admin@gmail.com")
    composeTestRule.onNodeWithTag("add_admin_lookup_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("calon.admin@gmail.com", lookupCalledWith)
    composeTestRule.onNodeWithTag("add_admin_verified_user_card").assertIsDisplayed()

    // Switch role to ADMIN and confirm save
    composeTestRule.onNodeWithTag("add_admin_role_admin").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_add_admin_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("calon.admin@gmail.com", addedAdminEmail)
    assertEquals(DevRole.ADMIN, addedRole)

    // 2. Detail screen + Disable & Revoke confirmations
    composeTestRule.onNodeWithTag("admin_detail_button_adm-existing-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_detail_screen").assertIsDisplayed()

    composeTestRule.onNodeWithTag("admin_detail_screen")
      .performScrollToNode(hasTestTag("admin_toggle_status_button"))
    composeTestRule.onNodeWithTag("admin_toggle_status_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dev_confirm_dialog_yes").performClick()
    composeTestRule.waitForIdle()
    assertEquals(AdminAccountStatus.DISABLED, statusChangedTo)

    composeTestRule.onNodeWithTag("admin_detail_screen")
      .performScrollToNode(hasTestTag("admin_revoke_access_button"))
    composeTestRule.onNodeWithTag("admin_revoke_access_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dev_confirm_dialog_yes").performClick()
    composeTestRule.waitForIdle()
    assertEquals("adm-existing-1", revokedUid)
  }

  @Test
  fun ownerDeveloper_canSendCustomDirectMessageFromFeedbackSupport() {
    val recipient =
      RegisteredUserRecord(
        uid = "user-inbox-1",
        email = "andi@gmail.com",
        displayName = "Andi Shift",
      )
    var sentUid: String? = null
    var sentTitle: String? = null
    var sentBody: String? = null
    var sentCat: String? = null

    val devState =
      DeveloperCenterUiState(
        access = ownerAccess(),
        selectedSubmenu = DeveloperSubmenu.FEEDBACK_SUPPORT,
        registeredUsers = listOf(recipient),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState =
              CalendarUiState(
                isDeveloperAccount = true,
                userEmail = DeveloperConfig.DEVELOPER_EMAIL,
                settings = baseSettings(),
                developerCenterState = devState,
              ),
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
            onSendDirectMessage = { uid, _, _, title, body, category, onSuccess ->
              sentUid = uid
              sentTitle = title
              sentBody = body
              sentCat = category
              onSuccess()
            },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("dev_compose_direct_message_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("dev_dm_user_user-inbox-1").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("dev_dm_title_input").performTextInput("Halo Andi")
    composeTestRule.onNodeWithTag("dev_dm_body_input").performTextInput("Terima kasih telah melaporkan kendala Anda.")
    composeTestRule.onNodeWithTag("dev_dm_send_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("user-inbox-1", sentUid)
    assertEquals("Halo Andi", sentTitle)
    assertEquals("Terima kasih telah melaporkan kendala Anda.", sentBody)
    assertEquals("ADMIN_MESSAGE", sentCat)
  }

  @Test
  fun lightMode_rendersDeveloperCenterDashboardAndAdminManagementCleanly() {
    val existingAdmin =
      AdminAccountRecord(
        uid = "adm-light-1",
        email = "admin.light@gmail.com",
        displayName = "Admin Light",
        role = DevRole.ADMIN_OPERATIONAL,
        status = AdminAccountStatus.ACTIVE,
        permissions = DeveloperRbacPolicy.DEFAULT_OPERATIONAL_PERMISSIONS,
      )
    var devState by mutableStateOf(
      DeveloperCenterUiState(
        access = ownerAccess(),
        selectedSubmenu = DeveloperSubmenu.DASHBOARD,
        adminAccounts = listOf(existingAdmin),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.LIGHT) {
          DeveloperCenterScreen(
            uiState =
              CalendarUiState(
                isDeveloperAccount = true,
                userEmail = DeveloperConfig.DEVELOPER_EMAIL,
                settings = baseSettings().copy(themeMode = ThemePreferenceMode.LIGHT),
                developerCenterState = devState,
              ),
            onNavigateBack = {},
            onRefreshAll = {},
            onSelectSubmenu = { devState = devState.copy(selectedSubmenu = it) },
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
    composeTestRule.onNodeWithTag("dev_dashboard_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dev_kpi_users").assertIsDisplayed()

    composeTestRule.onNodeWithTag("developer_drawer_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dev_nav_admin_management").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("admin_management_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_admin_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_management_list")
      .performScrollToNode(hasTestTag("admin_card_adm-light-1"))
    composeTestRule.onNodeWithTag("admin_card_adm-light-1").assertIsDisplayed()
  }

  @Test
  fun accountDeletionReports_displaysSubmittedRequestsAndUserConsentProof() {
    var reviewedStatus: AccountDeletionRequestStatus? = null
    var reviewedNote = ""
    val sampleReq =
      AccountDeletionRequestRecord(
        id = "del_req_001",
        userId = "uid-budi-99",
        userEmail = "budi.pekerja@gmail.com",
        userName = "Budi Pekerja",
        consentAccepted = true,
        consentText = "Saya setuju menghapus akun Google yang terhubung di aplikasi ini beserta seluruh data terkait secara permanen.",
        consentAcceptedAtMillis = 1_760_000_000_000L,
        status = AccountDeletionRequestStatus.COMPLETED,
        deletedCloudAndLocal = true,
        createdAtMillis = 1_760_000_000_000L,
      )

    val devState =
      DeveloperCenterUiState(
        access = ownerAccess(),
        selectedSubmenu = DeveloperSubmenu.ACCOUNT_DELETION_REPORTS,
        accountDeletionRequests = listOf(sampleReq),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState =
              CalendarUiState(
                isDeveloperAccount = true,
                userEmail = DeveloperConfig.DEVELOPER_EMAIL,
                settings = baseSettings(),
                developerCenterState = devState,
              ),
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
            onUpdateAccountDeletionRequestStatus = { _, newStatus, note, onSuccess ->
              reviewedStatus = newStatus
              reviewedNote = note
              onSuccess()
            },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("dev_account_deletion_reports_list").assertIsDisplayed()
    composeTestRule.onNodeWithText("Laporan Penghapusan Akun").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dev_deletion_total_metric").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dev_deletion_consent_metric").assertIsDisplayed()

    composeTestRule.onNodeWithTag("dev_account_deletion_reports_list")
      .performScrollToNode(hasTestTag("deletion_report_card_del_req_001"))
    composeTestRule.onNodeWithTag("deletion_report_card_del_req_001").assertIsDisplayed()
    composeTestRule.onNodeWithTag("deletion_consent_badge_del_req_001").assertIsDisplayed()
    composeTestRule.onNodeWithText("Persetujuan User: Disetujui").assertIsDisplayed()
    composeTestRule.onNodeWithTag("deletion_consent_proof_del_req_001").assertIsDisplayed()
    composeTestRule.onNodeWithText("Email Google: budi.pekerja@gmail.com").assertIsDisplayed()
    composeTestRule.onNodeWithText("Persetujuan User Disetujui (Checklist Dicentang)").assertIsDisplayed()

    // Owner can review the report and attach a verification note
    composeTestRule.onNodeWithTag("deletion_report_review_button_del_req_001").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("deletion_status_chip_reviewed").performClick()
    composeTestRule.onNodeWithTag("dev_deletion_admin_note_input").performTextInput("Audit disetujui")
    composeTestRule.onNodeWithTag("dev_deletion_save_review_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(AccountDeletionRequestStatus.REVIEWED, reviewedStatus)
    assertEquals("Audit disetujui", reviewedNote)
  }
}
