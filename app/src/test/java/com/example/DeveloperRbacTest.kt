package com.example

import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.domain.DeveloperRbacPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperRbacTest {

  private fun ownerAccess() =
    DeveloperCenterAccess(
      uid = "owner-uid-001",
      email = DeveloperConfig.DEVELOPER_EMAIL,
      displayName = "Owner SuperShift",
      emailVerified = true,
      role = DevRole.OWNER_DEVELOPER,
      customClaimsVerified = true,
      claimsRoleRaw = "OWNER_DEVELOPER",
      authTimeSec = 1_700_000_000L,
    )

  private fun operationalAdminAccess(
    status: AdminAccountStatus = AdminAccountStatus.ACTIVE,
    permissions: Set<AdminPermission> = DeveloperRbacPolicy.DEFAULT_OPERATIONAL_PERMISSIONS,
    authTimeSec: Long = 1_700_000_000L,
    revokedBeforeSec: Long = 0L,
  ) =
    DeveloperCenterAccess(
      uid = "admin-uid-123",
      email = "ops.admin@gmail.com",
      displayName = "Admin Ops",
      emailVerified = true,
      role = DevRole.ADMIN_OPERATIONAL,
      adminStatus = status,
      permissions = permissions,
      customClaimsVerified = true,
      claimsRoleRaw = "ADMIN_OPERATIONAL",
      authTimeSec = authTimeSec,
      revokedBeforeSec = revokedBeforeSec,
    )

  @Test
  fun ownerDeveloper_hasFullAccessToAll18SubmenusAndAdminManagement() {
    val owner = ownerAccess()
    assertTrue(DeveloperRbacPolicy.canOpenDeveloperCenter(owner))
    assertTrue(DeveloperRbacPolicy.canManageAdmins(owner))
    assertEquals(18, DeveloperSubmenu.entries.size)
    assertEquals(18, DeveloperRbacPolicy.visibleSubmenus(owner).size)

    AdminPermission.entries.forEach { perm ->
      assertTrue("Owner must have $perm", DeveloperRbacPolicy.hasPermission(owner, perm))
    }
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(owner, DeveloperSubmenu.ADMIN_MANAGEMENT))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(owner, DeveloperSubmenu.SECURITY_ACCESS))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(owner, DeveloperSubmenu.DATABASE_BACKUP))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(owner, DeveloperSubmenu.DEVELOPER_SETTINGS))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(owner, DeveloperSubmenu.ACCOUNT_DELETION_REPORTS))
    assertTrue(DeveloperRbacPolicy.canReadAccountDeletionReports(owner))
    assertTrue(DeveloperRbacPolicy.canUpdateAccountDeletionReports(owner))
  }

  @Test
  fun regularUser_cannotAccessDeveloperCenterOrAnySubmenu() {
    val user =
      DeveloperCenterAccess(
        uid = "regular-uid-99",
        email = "pekerja@gmail.com",
        emailVerified = true,
        role = DevRole.NONE,
      )
    assertFalse(DeveloperRbacPolicy.canOpenDeveloperCenter(user))
    assertFalse(DeveloperRbacPolicy.canManageAdmins(user))
    assertTrue(DeveloperRbacPolicy.visibleSubmenus(user).isEmpty())
    assertFalse(DeveloperRbacPolicy.hasPermission(user, AdminPermission.VIEW_DASHBOARD))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(user, DeveloperSubmenu.DASHBOARD))
  }

  @Test
  fun operationalAdmin_enforcesLeastPrivilegeAndBlocksOwnerOnlyModules() {
    val ops = operationalAdminAccess()
    assertTrue(DeveloperRbacPolicy.canOpenDeveloperCenter(ops))
    assertFalse(DeveloperRbacPolicy.canManageAdmins(ops))

    // Permitted operational submenus
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.DASHBOARD))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.USER_MANAGEMENT))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.FEEDBACK_SUPPORT))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.ANNOUNCEMENTS))

    // Blocked Owner-only & high-privilege submenus
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.ADMIN_MANAGEMENT))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.SECURITY_ACCESS))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.DATABASE_BACKUP))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.DEVELOPER_SETTINGS))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.FEATURE_MANAGEMENT))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.MAINTENANCE_MODE))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.VERSION_CONTROL))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.FINANCE))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.APP_HEALTH))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(ops, DeveloperSubmenu.ACCOUNT_DELETION_REPORTS))
    assertFalse(DeveloperRbacPolicy.hasPermission(ops, AdminPermission.DELETE_USER))
    assertTrue(DeveloperRbacPolicy.canUpdateAccountDeletionReports(ops))

    val readOnlyViewer =
      operationalAdminAccess(permissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_USERS))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(readOnlyViewer, DeveloperSubmenu.ACCOUNT_DELETION_REPORTS))
    assertFalse(DeveloperRbacPolicy.canUpdateAccountDeletionReports(readOnlyViewer))

    val noDeleteAccessAdmin =
      operationalAdminAccess(permissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_APP_HEALTH))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(noDeleteAccessAdmin, DeveloperSubmenu.ACCOUNT_DELETION_REPORTS))
  }

  @Test
  fun roleBaselines_matchExpectedPermissionCounts() {
    assertEquals(28, AdminPermission.entries.size)
    assertEquals(28, DeveloperRbacPolicy.defaultPermissionsFor(DevRole.OWNER_DEVELOPER).size)
    assertEquals(23, DeveloperRbacPolicy.DEFAULT_ADMIN_PERMISSIONS.size)
    assertEquals(8, DeveloperRbacPolicy.DEFAULT_OPERATIONAL_PERMISSIONS.size)
    assertEquals(0, DeveloperRbacPolicy.defaultPermissionsFor(DevRole.NONE).size)

    assertEquals(
      setOf(
        AdminPermission.DISABLE_USER,
        AdminPermission.DELETE_USER,
        AdminPermission.DOWNLOAD_REPORTS,
        AdminPermission.DISABLE_VOUCHERS,
        AdminPermission.DELETE_ANNOUNCEMENTS,
      ),
      AdminPermission.entries.toSet() - DeveloperRbacPolicy.DEFAULT_ADMIN_PERMISSIONS,
    )
  }

  @Test
  fun d4GapFixes_enforceGranularPoliciesAndOwnerOnlySystemConfig() {
    val adminDefault =
      DeveloperCenterAccess(
        uid = "adm-1",
        email = "adm@gmail.com",
        emailVerified = true,
        role = DevRole.ADMIN,
        adminStatus = AdminAccountStatus.ACTIVE,
        permissions = DeveloperRbacPolicy.DEFAULT_ADMIN_PERMISSIONS,
        customClaimsVerified = true,
      )

    // VIEW_APP_HEALTH grants APP_HEALTH only, never MAINTENANCE_MODE or VERSION_CONTROL
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(adminDefault, DeveloperSubmenu.APP_HEALTH))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(adminDefault, DeveloperSubmenu.MAINTENANCE_MODE))
    assertFalse(DeveloperRbacPolicy.canAccessSubmenu(adminDefault, DeveloperSubmenu.VERSION_CONTROL))
    assertFalse(DeveloperRbacPolicy.canManageMaintenance(adminDefault))
    assertFalse(DeveloperRbacPolicy.canManageVersionControl(adminDefault))
    assertFalse(DeveloperRbacPolicy.canManageFeatureFlags(adminDefault))
    assertTrue(DeveloperRbacPolicy.canManageGlobalShifts(adminDefault))

    // DISABLE_USER vs CHANGE_USER_STATUS
    assertTrue(DeveloperRbacPolicy.canUpdateUserStatusTo(adminDefault, com.example.data.model.UserAccountStatus.RESTRICTED))
    assertFalse(DeveloperRbacPolicy.canUpdateUserStatusTo(adminDefault, com.example.data.model.UserAccountStatus.SUSPENDED))

    // DISABLE_VOUCHERS vs EDIT_VOUCHERS
    val activeVoucher = com.example.data.model.PromoVoucher(id = "v1", code = "TEST", isActive = true)
    assertFalse(DeveloperRbacPolicy.canSaveVoucher(adminDefault, activeVoucher.copy(isActive = false)))
    assertTrue(DeveloperRbacPolicy.canSaveVoucher(adminDefault, activeVoucher.copy(isActive = true)))

    // VIEW_PURCHASE_HISTORY grants FINANCE submenu and transaction list
    val historyOnly = operationalAdminAccess(permissions = setOf(AdminPermission.VIEW_PURCHASE_HISTORY))
    assertTrue(DeveloperRbacPolicy.canAccessSubmenu(historyOnly, DeveloperSubmenu.FINANCE))
    assertTrue(DeveloperRbacPolicy.canReadFinance(historyOnly))
    assertTrue(DeveloperRbacPolicy.canViewTransactionList(historyOnly))
    assertFalse(DeveloperRbacPolicy.canViewRevenue(historyOnly))
  }

  @Test
  fun disabledOrRevokedAdmin_immediatelyLosesAccess() {
    val disabled = operationalAdminAccess(status = AdminAccountStatus.DISABLED)
    assertFalse(DeveloperRbacPolicy.canOpenDeveloperCenter(disabled))
    assertTrue(DeveloperRbacPolicy.visibleSubmenus(disabled).isEmpty())

    val revokedToken =
      operationalAdminAccess(
        status = AdminAccountStatus.ACTIVE,
        authTimeSec = 1_700_000_000L,
        revokedBeforeSec = 1_700_000_500L,
      )
    assertFalse(DeveloperRbacPolicy.canOpenDeveloperCenter(revokedToken))
    assertFalse(DeveloperRbacPolicy.hasPermission(revokedToken, AdminPermission.VIEW_DASHBOARD))
  }

  @Test
  fun validateAdminMutation_enforcesOwnerAuthorityAndPreventsOwnerCreation() {
    val owner = ownerAccess()
    val nonOwnerAdmin = operationalAdminAccess()

    // Non-owner cannot add or edit admins
    assertTrue(
      DeveloperRbacPolicy.validateAdminMutation(
        actor = nonOwnerAdmin,
        targetUid = "u-1",
        targetEmail = "calon@gmail.com",
        targetRole = DevRole.ADMIN_OPERATIONAL,
        targetPermissions = setOf(AdminPermission.VIEW_DASHBOARD),
      ).isFailure
    )

    // Cannot assign OWNER_DEVELOPER role
    assertTrue(
      DeveloperRbacPolicy.validateAdminMutation(
        actor = owner,
        targetUid = "u-2",
        targetEmail = "calon@gmail.com",
        targetRole = DevRole.OWNER_DEVELOPER,
        targetPermissions = setOf(AdminPermission.VIEW_DASHBOARD),
      ).isFailure
    )

    // Cannot target Owner email
    assertTrue(
      DeveloperRbacPolicy.validateAdminMutation(
        actor = owner,
        targetUid = "u-3",
        targetEmail = DeveloperConfig.DEVELOPER_EMAIL,
        targetRole = DevRole.ADMIN,
        targetPermissions = setOf(AdminPermission.VIEW_DASHBOARD),
      ).isFailure
    )

    // Cannot save with empty permissions
    assertTrue(
      DeveloperRbacPolicy.validateAdminMutation(
        actor = owner,
        targetUid = "u-4",
        targetEmail = "calon@gmail.com",
        targetRole = DevRole.ADMIN_OPERATIONAL,
        targetPermissions = emptySet(),
      ).isFailure
    )

    // Valid mutation succeeds
    assertTrue(
      DeveloperRbacPolicy.validateAdminMutation(
        actor = owner,
        targetUid = "u-5",
        targetEmail = "staff@gmail.com",
        targetRole = DevRole.ADMIN_OPERATIONAL,
        targetPermissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_TICKETS),
      ).isSuccess
    )
  }
}
