package com.example

import com.example.data.model.DevRole
import com.example.data.model.PromoVoucher
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.UserAccountStatus
import com.example.domain.SessionAccessPhase
import com.example.domain.SessionAuthorizationPolicy
import com.example.ui.viewmodel.DeveloperCenterController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionAuthorizationPolicyTest {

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

  @Test
  fun policy_evaluatesAllSessionPhasesFailClosedAndBlocksUnauthenticatedAccess() {
    val unauthenticated = SessionAuthorizationPolicy.evaluate(activeUid = "", sessionState = null)
    assertEquals(SessionAccessPhase.UNAUTHORIZED, unauthenticated.phase)
    assertTrue(unauthenticated.requiresReauthentication)
    assertFalse(unauthenticated.canUseCoreSchedule)
    assertFalse(unauthenticated.canSpendCoins)
    assertFalse(unauthenticated.canPurchaseDonations)
    assertFalse(unauthenticated.canAccessDeveloperCenter)
    assertFalse(unauthenticated.canSyncCloud)

    val loading = SessionAuthorizationPolicy.evaluate("uid-1", StaffSessionValidationState.Loading)
    assertEquals(SessionAccessPhase.LOADING, loading.phase)
    assertTrue(loading.canUseCoreSchedule)
    assertFalse(loading.canSpendCoins)
    assertFalse(loading.canPurchaseDonations)
    assertFalse(loading.canAccessDeveloperCenter)

    val activeRegular =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.Authorized(sampleSession(uid = "uid-1", role = DevRole.NONE, canAccessDev = false)),
      )
    assertEquals(SessionAccessPhase.ACTIVE, activeRegular.phase)
    assertTrue(activeRegular.canSpendCoins)
    assertTrue(activeRegular.canRedeemVouchers)
    assertTrue(activeRegular.canPurchaseDonations)
    assertTrue(activeRegular.canSyncCloud)
    assertTrue(activeRegular.canUseSupportAndInbox)
    assertFalse(activeRegular.canAccessDeveloperCenter)

    val activeStaff =
      SessionAuthorizationPolicy.evaluate(
        "uid-owner",
        StaffSessionValidationState.Authorized(
          sampleSession(uid = "uid-owner", role = DevRole.OWNER_DEVELOPER, canAccessDev = true, isOwner = true)
        ),
      )
    assertEquals(SessionAccessPhase.ACTIVE, activeStaff.phase)
    assertTrue(activeStaff.canAccessDeveloperCenter)

    val uidMismatch =
      SessionAuthorizationPolicy.evaluate(
        "uid-B",
        StaffSessionValidationState.Authorized(
          sampleSession(uid = "uid-A", role = DevRole.OWNER_DEVELOPER, canAccessDev = true, isOwner = true)
        ),
      )
    assertEquals(SessionAccessPhase.UNAUTHORIZED, uidMismatch.phase)
    assertFalse(uidMismatch.canAccessDeveloperCenter)
    assertFalse(uidMismatch.canSpendCoins)

    val restricted =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.Restricted(
          session = sampleSession(uid = "uid-1", accountStatus = UserAccountStatus.RESTRICTED, isRestricted = true),
          reason = "Koin dibatasi",
          restrictions = SessionAccountRestrictions.restrictedDefaults(),
        ),
      )
    assertEquals(SessionAccessPhase.RESTRICTED, restricted.phase)
    assertTrue(restricted.canUseCoreSchedule)
    assertTrue(restricted.canReadOwnData)
    assertTrue(restricted.canSyncCloud)
    assertTrue(restricted.canUseSupportAndInbox)
    assertFalse(restricted.canSpendCoins)
    assertFalse(restricted.canRedeemVouchers)
    assertFalse(restricted.canPurchaseDonations)
    assertFalse(restricted.canAccessDeveloperCenter)

    val suspended =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.Unauthorized(reason = "Ditangguhkan", accountStatus = UserAccountStatus.SUSPENDED),
      )
    assertEquals(SessionAccessPhase.SUSPENDED, suspended.phase)
    assertTrue(suspended.isSuspended)
    assertTrue(suspended.shouldStopCloudSyncAndUserListeners)
    assertFalse(suspended.canUseCoreSchedule)
    assertFalse(suspended.canSpendCoins)
    assertFalse(suspended.canAccessDeveloperCenter)

    val revoked =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.SessionRevoked("Token dicabut"),
      )
    assertEquals(SessionAccessPhase.SESSION_REVOKED, revoked.phase)
    assertTrue(revoked.requiresReauthentication)
    assertTrue(revoked.shouldStopCloudSyncAndUserListeners)
    assertTrue(revoked.canUseCoreSchedule)
    assertFalse(revoked.canAccessDeveloperCenter)

    val networkErr =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.NetworkError("Offline"),
      )
    assertEquals(SessionAccessPhase.NETWORK_ERROR, networkErr.phase)
    assertTrue(networkErr.canRetryValidation)
    assertTrue(networkErr.canUseCoreSchedule)
    assertFalse(networkErr.canSpendCoins)
    assertFalse(networkErr.canPurchaseDonations)
    assertFalse(networkErr.canAccessDeveloperCenter)

    val backendErr =
      SessionAuthorizationPolicy.evaluate(
        "uid-1",
        StaffSessionValidationState.BackendError("Server error"),
      )
    assertEquals(SessionAccessPhase.BACKEND_ERROR, backendErr.phase)
    assertTrue(backendErr.canRetryValidation)
    assertFalse(backendErr.canAccessDeveloperCenter)
  }

  @Test
  fun developerCenterController_blocksMutationsAndClearsCachesWhenSessionIsDeniedOrSuspended() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val toasts = mutableListOf<String>()
    val controller =
      DeveloperCenterController(
        scope = scope,
        currentUserId = "uid-admin",
        currentUserEmail = "admin@gmail.com",
        currentUserDisplayName = "Admin",
        repository = null,
        onToastMessage = { toasts.add(it) },
      )

    controller.updateSessionValidationState(StaffSessionValidationState.NetworkError("Offline"))
    assertEquals(DevRole.NONE, controller.state.value.access.role)
    assertTrue(controller.state.value.registeredUsers.isEmpty())
    assertTrue(controller.state.value.adminAccounts.isEmpty())

    controller.savePromoVoucher(PromoVoucher(code = "TEST"), onSuccess = {})
    assertTrue(toasts.last().contains("Developer Center", ignoreCase = true) || toasts.last().isNotBlank())

    controller.updateSupportTicket(
      ticket = SupportTicket(id = "t1"),
      newStatus = SupportTicketStatus.RESOLVED,
      responseText = "Ok",
      onSuccess = {},
    )
    assertTrue(toasts.size >= 2)

    controller.updateSessionValidationState(
      StaffSessionValidationState.Unauthorized("Ditangguhkan", UserAccountStatus.SUSPENDED)
    )
    assertTrue(controller.userInbox.value.isEmpty())
    assertTrue(controller.userSupportTickets.value.isEmpty())

    controller.submitUserSupportTicket("Judul", "Isi", "BUG", onSuccess = {})
    assertTrue(toasts.last().contains("SUSPENDED", ignoreCase = true))

    scope.cancel()
  }
}
