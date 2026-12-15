package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettings
import com.example.data.remote.DeveloperCenterRepository
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DevRole
import com.example.data.model.ScheduleHorizon
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.MaintenanceConfig
import com.example.data.model.PaymentTransactionRecord
import com.example.data.model.PromoVoucher
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ReleaseVersionRecord
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.UserAccountStatus
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.developer.AnnouncementsSection
import com.example.ui.screens.developer.DeveloperCenterScreen
import com.example.ui.screens.developer.DonationsCoinsSection
import com.example.ui.screens.developer.FeatureManagementSection
import com.example.ui.screens.developer.FeedbackSupportSection
import com.example.ui.screens.developer.FinanceSection
import com.example.ui.screens.developer.PromoVouchersSection
import com.example.ui.screens.developer.UserManagementSection
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.DeveloperCenterController
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class D4GranularRbacMigrationTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var db: AppDatabase
  private lateinit var repository: DeveloperCenterRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = DeveloperCenterRepository(context, db.developerCenterDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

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

  private fun adminAccess(
    role: DevRole = DevRole.ADMIN,
    permissions: Set<AdminPermission> = emptySet(),
  ): DeveloperCenterAccess =
    DeveloperCenterAccess(
      uid = "admin-uid-1",
      email = "admin@supershift.test",
      displayName = "Admin Test",
      emailVerified = true,
      role = role,
      adminStatus = AdminAccountStatus.ACTIVE,
      permissions = permissions,
      customClaimsVerified = true,
      claimsRoleRaw = role.name,
      authTimeSec = 1_700_000_000L,
    )

  private fun ownerAccess(): DeveloperCenterAccess =
    DeveloperCenterAccess(
      uid = "owner-uid-1",
      email = DeveloperConfig.DEVELOPER_EMAIL,
      displayName = "Owner",
      emailVerified = true,
      role = DevRole.OWNER_DEVELOPER,
      adminStatus = AdminAccountStatus.ACTIVE,
      permissions = AdminPermission.entries.toSet(),
      customClaimsVerified = true,
      claimsRoleRaw = DevRole.OWNER_DEVELOPER.name,
      authTimeSec = 1_700_000_000L,
      ownerConfigUid = "owner-uid-1",
      ownerConfigEmail = DeveloperConfig.DEVELOPER_EMAIL,
    )

  private fun adminSession(
    uid: String = "admin-uid-1",
    role: DevRole = DevRole.ADMIN,
    adminStatus: StaffAdminStatus = StaffAdminStatus.ACTIVE,
    permissions: Set<AdminPermission>,
  ): StaffSessionResponse =
    StaffSessionResponse(
      authorized = true,
      uid = uid,
      email = "admin@supershift.test",
      emailVerified = true,
      accountStatus = UserAccountStatus.ACTIVE,
      role = role,
      adminStatus = adminStatus,
      permissions = permissions,
      isOwner = false,
      canAccessDeveloperCenter = adminStatus == StaffAdminStatus.ACTIVE,
      isRestricted = false,
      restrictions =
        SessionAccountRestrictions.normalActive(
          canAccessDeveloperCenter = adminStatus == StaffAdminStatus.ACTIVE,
        ),
    )

  @Test
  fun adminPermissionParseSet_excludesUnknownPermissionsFailClosed() {
    val raw = listOf("VIEW_DASHBOARD", "SUPER_GOD_MODE", "CLOSE_TICKETS", "UNKNOWN_PERM")
    val parsed = AdminPermission.parseSet(raw)
    val unknown = AdminPermission.unknownNames(raw)

    assertEquals(
      setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.CLOSE_TICKETS),
      parsed,
    )
    assertEquals(listOf("SUPER_GOD_MODE", "UNKNOWN_PERM"), unknown)
  }

  @Test
  fun networkAndBackendErrors_denyAll28Permissions() {
    val errStates =
      listOf(
        StaffSessionValidationState.NetworkError("Offline"),
        StaffSessionValidationState.BackendError("Server error"),
        StaffSessionValidationState.Unauthorized("Unauthorized"),
        StaffSessionValidationState.SessionRevoked("Revoked"),
      )
    errStates.forEach { st ->
      val access = DeveloperCenterAccess.fromStaffSession(st, activeUid = "admin-uid-1")
      assertFalse(access.canAccessDeveloperCenter)
      AdminPermission.entries.forEach { perm ->
        assertFalse("Error state must deny $perm", DeveloperRbacPolicy.hasPermission(access, perm))
      }
      assertTrue(DeveloperRbacPolicy.visibleSubmenus(access).isEmpty())
    }
  }

  @Test
  fun repositoryMethods_failClosedBeforeFirestore_whenActorLacksExactPermission() = runTest {
    val emptyAdmin = adminAccess(role = DevRole.ADMIN_OPERATIONAL, permissions = emptySet())
    val dummyUser = RegisteredUserRecord(uid = "u-1", email = "u@gmail.com", displayName = "User")
    val dummyTicket =
      SupportTicket(
        id = "t-1",
        userId = "u-1",
        userEmail = "u@gmail.com",
        title = "Bug",
        status = SupportTicketStatus.OPEN,
        adminResponse = "",
      )

    // Owner-only reads & writes reject regular Admin (even with DEFAULT_ADMIN_PERMISSIONS)
    val fullNonOwnerAdmin = adminAccess(role = DevRole.ADMIN, permissions = DeveloperRbacPolicy.DEFAULT_ADMIN_PERMISSIONS)
    assertTrue(repository.fetchAdminAccounts(fullNonOwnerAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.lookupRegisteredUserByEmail(fullNonOwnerAdmin, "x@y.com").exceptionOrNull() is SecurityException)
    assertTrue(repository.saveFeatureFlags(fullNonOwnerAdmin, FeatureFlagsConfig()).exceptionOrNull() is SecurityException)
    assertTrue(repository.saveMaintenanceConfig(fullNonOwnerAdmin, MaintenanceConfig()).exceptionOrNull() is SecurityException)
    assertTrue(repository.saveReleaseVersion(fullNonOwnerAdmin, ReleaseVersionRecord()).exceptionOrNull() is SecurityException)
    assertTrue(repository.fetchDatabaseBackups(fullNonOwnerAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.createDatabaseBackupSnapshot(fullNonOwnerAdmin, "test").exceptionOrNull() is SecurityException)

    // Catalog, Finance, Vouchers, Tickets, Logs, AppHealth reads
    assertTrue(repository.fetchRegisteredUsers(emptyAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.fetchTransactions(emptyAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.fetchPromoVouchers(emptyAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.fetchAllSupportTickets(emptyAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.fetchActivityLogs(emptyAdmin).exceptionOrNull() is SecurityException)
    assertTrue(repository.runAppHealthCheck(emptyAdmin).exceptionOrNull() is SecurityException)

    // DISABLE_USER vs CHANGE_USER_STATUS
    val onlyChangeStatus = adminAccess(permissions = setOf(AdminPermission.CHANGE_USER_STATUS))
    assertTrue(
      repository.updateUserAccountStatus(onlyChangeStatus, dummyUser, UserAccountStatus.SUSPENDED, "spam")
        .exceptionOrNull() is SecurityException,
    )
    val onlyDisableUser = adminAccess(permissions = setOf(AdminPermission.DISABLE_USER))
    assertTrue(
      repository.updateUserAccountStatus(onlyDisableUser, dummyUser, UserAccountStatus.RESTRICTED, "restrict")
        .exceptionOrNull() is SecurityException,
    )

    // VIEW_COIN_BUYERS for appreciation
    assertTrue(
      repository.sendDonorAppreciation(onlyChangeStatus, dummyUser, "Hi", "Body")
        .exceptionOrNull() is SecurityException,
    )

    // CREATE_VOUCHERS / EDIT_VOUCHERS / DISABLE_VOUCHERS split
    val editOnlyVoucher = adminAccess(permissions = setOf(AdminPermission.EDIT_VOUCHERS))
    assertTrue(
      repository.savePromoVoucher(editOnlyVoucher, PromoVoucher(id = "", code = "NEW10", isActive = true))
        .exceptionOrNull() is SecurityException,
    )
    assertTrue(
      repository.savePromoVoucher(editOnlyVoucher, PromoVoucher(id = "v-1", code = "OLD10", isActive = false))
        .exceptionOrNull() is SecurityException,
    )
    val disableOnlyVoucher = adminAccess(permissions = setOf(AdminPermission.DISABLE_VOUCHERS))
    assertTrue(
      repository.savePromoVoucher(disableOnlyVoucher, PromoVoucher(id = "v-1", code = "OLD10", isActive = true))
        .exceptionOrNull() is SecurityException,
    )

    // CREATE / EDIT / DELETE_ANNOUNCEMENTS split
    val viewOnlyAnn = adminAccess(permissions = setOf(AdminPermission.VIEW_ANNOUNCEMENTS))
    assertTrue(
      repository.saveAnnouncement(viewOnlyAnn, AppAnnouncement(id = "", title = "T", body = "B"))
        .exceptionOrNull() is SecurityException,
    )
    assertTrue(
      repository.saveAnnouncement(viewOnlyAnn, AppAnnouncement(id = "a-1", title = "T", body = "B"))
        .exceptionOrNull() is SecurityException,
    )
    assertTrue(
      repository.deleteAnnouncement(adminAccess(permissions = setOf(AdminPermission.EDIT_ANNOUNCEMENTS)), "a-1", "T")
        .exceptionOrNull() is SecurityException,
    )

    // UPDATE_TICKET_STATUS / RESPOND_TICKETS / CLOSE_TICKETS split
    val statusOnlyTicket = adminAccess(permissions = setOf(AdminPermission.UPDATE_TICKET_STATUS))
    assertTrue(
      repository.updateSupportTicket(statusOnlyTicket, dummyTicket, SupportTicketStatus.CLOSED, "")
        .exceptionOrNull() is SecurityException,
    )
    assertTrue(
      repository.updateSupportTicket(statusOnlyTicket, dummyTicket, SupportTicketStatus.IN_PROGRESS, "Balasan")
        .exceptionOrNull() is SecurityException,
    )
    val replyOnlyTicket = adminAccess(permissions = setOf(AdminPermission.RESPOND_TICKETS))
    assertTrue(
      repository.updateSupportTicket(replyOnlyTicket, dummyTicket, SupportTicketStatus.RESOLVED, "Balasan")
        .exceptionOrNull() is SecurityException,
    )
    val viewOnlyTicket = adminAccess(permissions = setOf(AdminPermission.VIEW_TICKETS))
    assertTrue(
      repository.updateSupportTicket(viewOnlyTicket, dummyTicket, SupportTicketStatus.OPEN, "")
        .exceptionOrNull() is SecurityException,
    )
  }

  @Test
  fun controller_prunesUnauthorizedSlicesOnShrinkAndClearsAllOnRevocation() = runTest {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val controllerScope = TestScope(dispatcher)
    val toastMessages = mutableListOf<String>()

    val controller =
      DeveloperCenterController(
        scope = controllerScope,
        currentUserId = "admin-uid-1",
        currentUserEmail = "admin@supershift.test",
        currentUserDisplayName = "Admin Test",
        repository = null,
        onToastMessage = { toastMessages.add(it) },
        authTimeProvider = { 1_700_000_000L },
      )

    // 1. Grant initial broad Admin permissions and navigate to FINANCE
    controller.updateSessionValidationState(
      StaffSessionValidationState.Authorized(
        adminSession(
          permissions = setOf(
            AdminPermission.VIEW_DASHBOARD,
            AdminPermission.VIEW_TRANSACTIONS,
            AdminPermission.VIEW_TICKETS,
            AdminPermission.CLOSE_TICKETS,
          ),
        ),
      ),
    )
    advanceUntilIdle()
    controller.selectSubmenu(DeveloperSubmenu.FINANCE)
    assertEquals(DeveloperSubmenu.FINANCE, controller.state.value.selectedSubmenu)

    // 2. Shrink permissions: remove VIEW_TRANSACTIONS -> selectedSubmenu must leave FINANCE
    controller.updateSessionValidationState(
      StaffSessionValidationState.Authorized(
        adminSession(permissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_TICKETS)),
      ),
    )
    advanceUntilIdle()
    assertEquals(DeveloperSubmenu.DASHBOARD, controller.state.value.selectedSubmenu)
    assertFalse(DeveloperRbacPolicy.canReadFinance(controller.state.value.access))
    assertFalse(DeveloperRbacPolicy.canCloseTickets(controller.state.value.access))

    // 3. Unauthorized mutation attempt is rejected by controller before repository
    controller.updateSupportTicket(
      ticket = SupportTicket(id = "t-1", status = SupportTicketStatus.OPEN),
      newStatus = SupportTicketStatus.CLOSED,
      responseText = "",
      onSuccess = {},
    )
    assertTrue(toastMessages.any { it.contains("CLOSE_TICKETS") })

    // 4. Revocation / NetworkError clears all privileged state and stops access
    controller.updateSessionValidationState(StaffSessionValidationState.SessionRevoked("Dicabut"))
    advanceUntilIdle()
    assertFalse(controller.state.value.access.canAccessDeveloperCenter)
    assertTrue(controller.state.value.registeredUsers.isEmpty())
    assertTrue(controller.state.value.transactions.isEmpty())
    assertTrue(controller.state.value.supportTickets.isEmpty())

    controller.stop()
  }

  @Test
  fun userManagementUi_splitsChangeUserStatusAndDisableUser() {
    val target = RegisteredUserRecord(uid = "u-1", email = "u@gmail.com", displayName = "Budi")
    var state by mutableStateOf(
      DeveloperCenterUiState(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_USERS, AdminPermission.CHANGE_USER_STATUS)),
        registeredUsers = listOf(target),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          UserManagementSection(state = state, onUpdateUserStatus = { _, _, _ -> })
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("user_detail_button_u-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("user_status_chip_active").assertIsEnabled()
    composeTestRule.onNodeWithTag("user_status_chip_restricted").assertIsEnabled()
    composeTestRule.onNodeWithTag("user_status_chip_suspended").assertIsNotEnabled()

    // Now switch actor to DISABLE_USER only
    state =
      state.copy(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_USERS, AdminPermission.DISABLE_USER)),
      )
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("user_status_chip_active").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("user_status_chip_restricted").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("user_status_chip_suspended").assertIsEnabled()
  }

  @Test
  fun financeUi_enforcesPurchaseHistoryRevenueAndFinancialReports() {
    val tx =
      PaymentTransactionRecord(
        id = "tx-1",
        userEmail = "buyer@gmail.com",
        tierTitle = "Kopi Support",
        amountIdr = 25000L,
        coinsGranted = 10,
        status = TransactionStatus.SUCCESS,
      )
    var state by mutableStateOf(
      DeveloperCenterUiState(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_PURCHASE_HISTORY)),
        transactions = listOf(tx),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          FinanceSection(state = state)
        }
      }
    }
    composeTestRule.waitForIdle()

    // VIEW_PURCHASE_HISTORY shows transaction list, hides Revenue and Refund KPIs
    composeTestRule.onNodeWithTag("finance_tx_card_tx-1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_revenue_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("finance_refund_card").assertDoesNotExist()

    // VIEW_FINANCIAL_REPORTS shows Revenue, Refund, and transaction list
    state = state.copy(access = adminAccess(permissions = setOf(AdminPermission.VIEW_FINANCIAL_REPORTS)))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("finance_revenue_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_refund_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_tx_card_tx-1").assertIsDisplayed()
  }

  @Test
  fun promoVouchersUi_splitsCreateEditAndDisableVouchers() {
    val activeVoucher = PromoVoucher(id = "v-1", code = "AKTIF10", bonusCoins = 10, isActive = true)
    val inactiveVoucher = PromoVoucher(id = "v-2", code = "MATI10", bonusCoins = 10, isActive = false)
    var state by mutableStateOf(
      DeveloperCenterUiState(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_VOUCHERS, AdminPermission.EDIT_VOUCHERS)),
        promoVouchers = listOf(activeVoucher, inactiveVoucher),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          PromoVouchersSection(state = state, onSaveVoucher = { _, _ -> })
        }
      }
    }
    composeTestRule.waitForIdle()

    // EDIT_VOUCHERS without CREATE/DISABLE: no + button, active switch disabled, inactive switch enabled
    composeTestRule.onNodeWithTag("create_voucher_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("voucher_switch_AKTIF10").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("voucher_switch_MATI10").assertIsEnabled()

    // DISABLE_VOUCHERS + CREATE_VOUCHERS without EDIT_VOUCHERS
    state =
      state.copy(
        access = adminAccess(permissions = setOf(AdminPermission.CREATE_VOUCHERS, AdminPermission.DISABLE_VOUCHERS)),
      )
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("create_voucher_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("voucher_switch_AKTIF10").assertIsEnabled()
    composeTestRule.onNodeWithTag("voucher_switch_MATI10").assertIsNotEnabled()
  }

  @Test
  fun announcementsAndSupportUi_enforceGranularSplitPermissions() {
    val ann = AppAnnouncement(id = "a-1", title = "Info Rilis", body = "Pembaruan", isActive = true)
    val ticket =
      SupportTicket(
        id = "t-1",
        userId = "u-1",
        userEmail = "u@gmail.com",
        title = "Kendala Jadwal",
        description = "Tidak tampil",
        status = SupportTicketStatus.OPEN,
      )
    var annState by mutableStateOf(
      DeveloperCenterUiState(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_ANNOUNCEMENTS, AdminPermission.CREATE_ANNOUNCEMENTS)),
        announcements = listOf(ann),
      )
    )
    var ticketState by mutableStateOf(
      DeveloperCenterUiState(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_TICKETS, AdminPermission.UPDATE_TICKET_STATUS)),
        supportTickets = listOf(ticket),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          if (annState.access.permissions.contains(AdminPermission.VIEW_ANNOUNCEMENTS)) {
            AnnouncementsSection(
              state = annState,
              onSaveAnnouncement = { _, _ -> },
              onDeleteAnnouncement = {},
            )
          } else {
            FeedbackSupportSection(
              state = ticketState,
              onUpdateTicket = { _, _, _, _ -> },
            )
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    // Announcements: CREATE only -> create button visible, switch and delete hidden
    composeTestRule.onNodeWithTag("create_announcement_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("announcement_switch_a-1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("delete_announcement_a-1").assertDoesNotExist()

    // Switch content to FeedbackSupportSection with UPDATE_TICKET_STATUS only
    annState = annState.copy(access = adminAccess(permissions = setOf(AdminPermission.VIEW_TICKETS)))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("ticket_detail_button_t-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("ticket_status_chip_in_progress").assertIsEnabled()
    composeTestRule.onNodeWithTag("ticket_status_chip_closed").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("dev_ticket_reply_input").assertDoesNotExist()
  }

  @Test
  fun donationsCoinsAndFeatureManagementAndSystemConfig_enforceExactBoundaries() {
    val donor =
      RegisteredUserRecord(
        uid = "d-1",
        email = "donor@gmail.com",
        displayName = "Donatur",
        coinBalance = 50,
        donationCount = 2,
        donationCoinsEarned = 20,
      )
    val devState =
      DeveloperCenterUiState(
        access = adminAccess(role = DevRole.ADMIN, permissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_APP_HEALTH)),
        selectedSubmenu = DeveloperSubmenu.FEATURE_MANAGEMENT,
        registeredUsers = listOf(donor),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DeveloperCenterScreen(
            uiState =
              CalendarUiState(
                isDeveloperAccount = true,
                userEmail = "admin@supershift.test",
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
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Top submenu chips under header are removed; RBAC navigation lives in side drawer
    composeTestRule.onNodeWithTag("dev_chip_app_health").assertDoesNotExist()
    composeTestRule.onNodeWithTag("developer_drawer_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dev_nav_app_health").assertExists()
    composeTestRule.onNodeWithTag("dev_nav_maintenance_mode").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dev_nav_version_control").assertDoesNotExist()

    // Non-owner Admin on FEATURE_MANAGEMENT sees Feature Flags disabled (Owner-only)
    composeTestRule.onNodeWithTag("feature_flag_donations_switch").assertIsNotEnabled()
    composeTestRule.onNodeWithText("Hanya Owner").assertIsDisplayed()
  }

  @Test
  fun donationsCoinsUi_separatesViewCoinBuyersAndViewUserCoinStatus() {
    val donor =
      RegisteredUserRecord(
        uid = "d-1",
        email = "donor@gmail.com",
        displayName = "Donatur",
        coinBalance = 50,
        donationCount = 1,
        donationCoinsEarned = 10,
      )
    var state by mutableStateOf(
      DeveloperCenterUiState(
        access = adminAccess(permissions = setOf(AdminPermission.VIEW_COIN_BUYERS)),
        registeredUsers = listOf(donor),
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          DonationsCoinsSection(state = state, onSendAppreciation = { _, _, _, _ -> })
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("donations_total_donors_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("donations_circulating_coins_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("send_appreciation_d-1").assertIsDisplayed()

    state = state.copy(access = adminAccess(permissions = setOf(AdminPermission.VIEW_USER_COIN_STATUS)))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("donations_total_donors_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("donations_circulating_coins_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("send_appreciation_d-1").assertDoesNotExist()
  }
}
