package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperConfig
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.UserAccountStatus
import com.example.data.repository.ShiftRepository
import com.example.ui.viewmodel.DeveloperCenterController
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class D3SessionAuthorizationHardeningTest {

  private lateinit var db: AppDatabase
  private lateinit var prefsRepository: UserPreferencesRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    prefsRepository = UserPreferencesRepository(context)
  }

  @After
  fun tearDown() {
    db.close()
  }

  private val ownerTestUid = "owner-byqapp-uid"

  private fun ownerSession(
    uid: String = ownerTestUid,
    email: String = DeveloperConfig.DEVELOPER_EMAIL,
    emailVerified: Boolean = true,
    isRestricted: Boolean = false,
    accountStatus: UserAccountStatus = UserAccountStatus.ACTIVE,
  ): StaffSessionResponse =
    StaffSessionResponse(
      authorized = true,
      uid = uid,
      email = email,
      emailVerified = emailVerified,
      accountStatus = accountStatus,
      role = DevRole.OWNER_DEVELOPER,
      adminStatus = StaffAdminStatus.NONE,
      permissions = emptySet(),
      isOwner = true,
      canAccessDeveloperCenter = !isRestricted && accountStatus == UserAccountStatus.ACTIVE,
      isRestricted = isRestricted,
      restrictions =
        if (isRestricted) SessionAccountRestrictions.restrictedDefaults()
        else SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = true),
    )

  private fun adminSession(
    uid: String = "admin-uid-1",
    role: DevRole = DevRole.ADMIN_OPERATIONAL,
    adminStatus: StaffAdminStatus = StaffAdminStatus.ACTIVE,
    permissions: Set<AdminPermission> = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_USERS),
    canAccessDeveloperCenter: Boolean = adminStatus == StaffAdminStatus.ACTIVE,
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
      canAccessDeveloperCenter = canAccessDeveloperCenter,
      isRestricted = false,
      restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = canAccessDeveloperCenter),
    )

  @Test
  fun `fromStaffSession grants Owner all permissions and isolates Admin permissions`() {
    val ownerAccess =
      DeveloperCenterAccess.fromStaffSession(
        validationState = StaffSessionValidationState.Authorized(ownerSession()),
        activeUid = ownerTestUid,
      )
    assertTrue(ownerAccess.isOwnerDeveloper)
    assertTrue(ownerAccess.canAccessDeveloperCenter)
    assertEquals(AdminPermission.entries.toSet(), ownerAccess.permissions)

    val opsAccess =
      DeveloperCenterAccess.fromStaffSession(
        validationState = StaffSessionValidationState.Authorized(adminSession()),
        activeUid = "admin-uid-1",
      )
    assertFalse(opsAccess.isOwnerDeveloper)
    assertTrue(opsAccess.isActiveAdmin)
    assertEquals(setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.VIEW_USERS), opsAccess.permissions)
  }

  @Test
  fun `fromStaffSession and DeveloperCenterAccess fail closed on unverified claims restricted revoked mismatch or missing authTime`() {
    val manualUnverifiedClaim =
      DeveloperCenterAccess(
        uid = ownerTestUid,
        email = DeveloperConfig.DEVELOPER_EMAIL,
        emailVerified = true,
        role = DevRole.OWNER_DEVELOPER,
        customClaimsVerified = false,
      )
    assertFalse(manualUnverifiedClaim.isOwnerDeveloper)
    assertFalse(manualUnverifiedClaim.canAccessDeveloperCenter)

    val missingAuthTimeAdmin =
      DeveloperCenterAccess(
        uid = "admin-uid-1",
        email = "admin@supershift.test",
        emailVerified = true,
        role = DevRole.ADMIN,
        adminStatus = AdminAccountStatus.ACTIVE,
        customClaimsVerified = true,
        authTimeSec = 0L,
        revokedBeforeSec = 1_700_000_000L,
      )
    assertFalse(missingAuthTimeAdmin.isActiveAdmin)
    assertFalse(missingAuthTimeAdmin.canAccessDeveloperCenter)

    // UID mismatch
    val mismatchedUid =
      DeveloperCenterAccess.fromStaffSession(
        validationState = StaffSessionValidationState.Authorized(ownerSession(uid = "other-uid")),
        activeUid = ownerTestUid,
      )
    assertFalse(mismatchedUid.canAccessDeveloperCenter)
    assertFalse(mismatchedUid.isOwnerDeveloper)

    // Unverified email
    val unverifiedEmail =
      DeveloperCenterAccess.fromStaffSession(
        validationState = StaffSessionValidationState.Authorized(ownerSession(emailVerified = false)),
        activeUid = ownerTestUid,
      )
    assertFalse(unverifiedEmail.canAccessDeveloperCenter)

    // Restricted / Revoked
    val restricted =
      DeveloperCenterAccess.fromStaffSession(
        validationState =
          StaffSessionValidationState.Restricted(
            session = ownerSession(isRestricted = true, accountStatus = UserAccountStatus.RESTRICTED),
            reason = "Restricted",
            restrictions = SessionAccountRestrictions.restrictedDefaults(),
          ),
        activeUid = ownerTestUid,
      )
    assertFalse(restricted.canAccessDeveloperCenter)
    assertFalse(restricted.isOwnerDeveloper)

    val revoked =
      DeveloperCenterAccess.fromStaffSession(
        validationState = StaffSessionValidationState.SessionRevoked(reason = "Token revoked"),
        activeUid = ownerTestUid,
      )
    assertFalse(revoked.canAccessDeveloperCenter)
    assertEquals(DevRole.NONE, revoked.role)
  }

  @Test
  fun `DeveloperCenterController fails closed when null session and revokes immediately on transition`() {
    val testScope = TestScope(StandardTestDispatcher())
    val controller =
      DeveloperCenterController(
        scope = testScope,
        currentUserId = "admin-uid-1",
        currentUserEmail = "admin@supershift.test",
        currentUserDisplayName = "Admin Ops",
        repository = null,
        onToastMessage = {},
      )

    assertFalse(controller.isSessionAllowingDevCenter())

    controller.updateSessionValidationState(
      StaffSessionValidationState.SessionRevoked(reason = "Token revoked"),
    )
    assertFalse(controller.isSessionAllowingDevCenter())
    assertFalse(controller.state.value.access.canAccessDeveloperCenter)
    assertEquals(DevRole.NONE, controller.state.value.access.role)
    assertTrue(controller.state.value.registeredUsers.isEmpty())
    assertTrue(controller.state.value.adminAccounts.isEmpty())

    controller.updateSessionValidationState(
      StaffSessionValidationState.Authorized(
        adminSession(role = DevRole.NONE, adminStatus = StaffAdminStatus.DISABLED, permissions = emptySet(), canAccessDeveloperCenter = false),
      ),
    )
    assertFalse(controller.isSessionAllowingDevCenter())
    assertFalse(controller.state.value.access.canAccessDeveloperCenter)
  }

  @Test
  fun `ShiftRepository saves deletes custom shifts and computes local statistics via Room`() = runTest {
    val customDao = db.customShiftTypeDao()
    val shiftRepo =
      ShiftRepository(
        shiftDao = db.shiftDao(),
        holidayDao = db.holidayDao(),
        reminderDao = db.reminderDao(),
        allowanceDao = db.allowanceDao(),
        prefsRepository = prefsRepository,
        customShiftTypeDao = customDao,
        manualOtDao = db.manualOtDao(),
        developerCenterDao = db.developerCenterDao(),
      )

    val sampleShift =
      CustomShiftTypeEntity(
        cloudId = "global_shift_01",
        name = "Shift Audit Test",
        code = "AT",
        colorCategory = "PAGI",
        startHour = 8,
        startMinute = 0,
        endHour = 17,
        endMinute = 0,
        breakMinutes = 60,
        hoursMode = "AUTO_SPLIT",
        regularHours = 8.0,
        overtimeHours = 0.0,
        isWorkDay = true,
        overtimeRule = "WORKDAY_KEMNAKER",
        createdByEmail = DeveloperConfig.DEVELOPER_EMAIL,
      )

    assertTrue(shiftRepo.saveCustomShiftType(sampleShift).isSuccess)
    assertEquals(1, customDao.getAllCustomShiftTypesOnce().size)

    val statsResult = shiftRepo.fetchDeveloperStatistics()
    assertTrue(statsResult.isSuccess)
    assertEquals(1, statsResult.getOrThrow().customShiftTypesCount)
    assertFalse(statsResult.getOrThrow().isCloudBacked)

    assertTrue(shiftRepo.deleteCustomShiftType("global_shift_01").isSuccess)
    assertTrue(customDao.getAllCustomShiftTypesOnce().isEmpty())
    assertEquals("byqapp@gmail.com", DeveloperConfig.DEVELOPER_EMAIL)
  }
}
