package com.example.auth

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.AdminPermission
import com.example.data.model.DevRole
import com.example.data.model.DeveloperConfig
import com.example.data.model.SessionAccountRestrictions
import com.example.data.model.StaffAdminStatus
import com.example.data.model.StaffSessionResponse
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.UserAccountStatus
import com.example.data.remote.FirestoreErrorHandler
import com.example.data.remote.OperationType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Automatic verified-email session & RBAC resolver backed directly by Firebase Auth +
 * Cloud Firestore real-time listeners (no Cloud Functions, no PIN/OTP, no local bypass).
 *
 * Role resolution on authenticated Google sign-in:
 * - Verified `byqapp@gmail.com` -> sole immutable `OWNER_DEVELOPER` (all 28 permissions).
 * - Verified email matching `/admin_accounts/{emailLower}` -> automatic `ADMIN` or `ADMIN_OPERATIONAL`.
 * - Any other verified Google user -> regular user (`DevRole.NONE`).
 */
class StaffSessionManager(
  private val appContext: Context,
) {
  companion object {
    private const val TAG = "StaffSessionManager"
  }

  private val firestore: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
  }

  private val _sessionState = MutableStateFlow<StaffSessionValidationState?>(null)
  val sessionState: StateFlow<StaffSessionValidationState?> = _sessionState.asStateFlow()

  private var boundUid: String? = null
  private var boundUser: AuthenticatedUser? = null
  private var userProfileListener: ListenerRegistration? = null
  private var adminAccountListener: ListenerRegistration? = null
  private var latestProfileSnap: DocumentSnapshot? = null
  private var latestAdminSnap: DocumentSnapshot? = null
  private var hasProfileSnapshot: Boolean = false
  private var hasAdminSnapshot: Boolean = false

  fun bindAuthenticatedUser(user: AuthenticatedUser?) {
    if (user == null) {
      stopAllListeners()
      boundUid = null
      boundUser = null
      _sessionState.value = null
      return
    }
    if (boundUid == user.uid &&
      boundUser?.email.equals(user.email, ignoreCase = true) &&
      boundUser?.emailVerified == user.emailVerified &&
      boundUser?.authTimeSec == user.authTimeSec &&
      userProfileListener != null
    ) {
      return
    }
    stopAllListeners()
    boundUid = user.uid
    boundUser = user
    hasProfileSnapshot = false
    hasAdminSnapshot = false
    latestProfileSnap = null
    latestAdminSnap = null

    val emailLower = user.email.trim().lowercase(Locale.US)
    val isOwner = DeveloperConfig.isOwnerEmail(emailLower) && user.emailVerified

    // Owner is recognized immediately upon verified Google login while profile listener attaches
    if (isOwner) {
      emitCurrentState(user)
    } else {
      _sessionState.value = StaffSessionValidationState.Loading
    }

    userProfileListener =
      firestore.collection("registered_users").document(user.uid)
        .addSnapshotListener { snapshot, error ->
          if (boundUid != user.uid) return@addSnapshotListener
          if (error != null) {
            FirestoreErrorHandler.handleFirestoreError(
              error = error,
              operationType = OperationType.GET,
              path = "registered_users/${user.uid}",
              auth = Firebase.auth,
            )
            if (!isOwner && !hasProfileSnapshot) {
              _sessionState.value =
                StaffSessionValidationState.NetworkError(
                  message = "Gagal memeriksa status akun dari server. Data jadwal tetap tersedia.",
                  isRetryable = true,
                )
              return@addSnapshotListener
            }
          } else {
            latestProfileSnap = snapshot
            hasProfileSnapshot = true
          }
          emitCurrentState(user)
        }

    if (!isOwner && emailLower.isNotBlank() && user.emailVerified) {
      adminAccountListener =
        firestore.collection("admin_accounts").document(emailLower)
          .addSnapshotListener { snapshot, error ->
            if (boundUid != user.uid) return@addSnapshotListener
            if (error != null) {
              FirestoreErrorHandler.handleFirestoreError(
                error = error,
                operationType = OperationType.GET,
                path = "admin_accounts/$emailLower",
                auth = Firebase.auth,
              )
              // Regular users won't have an admin doc; PERMISSION_DENIED or missing doc -> not admin
              latestAdminSnap = null
              hasAdminSnapshot = true
            } else {
              latestAdminSnap = snapshot
              hasAdminSnapshot = true
            }
            emitCurrentState(user)
          }
    } else {
      hasAdminSnapshot = true
    }
  }

  fun revalidateActiveSession() {
    val active = boundUser ?: return
    val uid = active.uid
    boundUid = null
    bindAuthenticatedUser(active.copy(uid = uid))
  }

  fun stopAllListeners() {
    runCatching { userProfileListener?.remove() }.onFailure {
      Log.w(TAG, "Error removing userProfileListener: ${it.message}")
    }
    runCatching { adminAccountListener?.remove() }.onFailure {
      Log.w(TAG, "Error removing adminAccountListener: ${it.message}")
    }
    userProfileListener = null
    adminAccountListener = null
  }

  private fun emitCurrentState(user: AuthenticatedUser) {
    val emailLower = user.email.trim().lowercase(Locale.US)
    val dbId = appContext.getString(R.string.firestore_database_id)
    val isOwner = DeveloperConfig.isOwnerEmail(emailLower) && user.emailVerified

    if (isOwner) {
      _sessionState.value =
        StaffSessionValidationState.Authorized(
          StaffSessionResponse(
            authorized = true,
            uid = user.uid,
            email = DeveloperConfig.DEVELOPER_EMAIL,
            emailVerified = true,
            accountStatus = UserAccountStatus.ACTIVE,
            role = DevRole.OWNER_DEVELOPER,
            adminStatus = StaffAdminStatus.ACTIVE,
            permissions = AdminPermission.entries.toSet(),
            rawPermissions = AdminPermission.entries.map { it.name },
            isOwner = true,
            canAccessDeveloperCenter = true,
            isRestricted = false,
            restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = true),
            databaseId = dbId,
          )
        )
      return
    }

    if (!hasProfileSnapshot || !hasAdminSnapshot) {
      return
    }

    val profileData = latestProfileSnap?.data
    val accountStatus =
      UserAccountStatus.fromNameOrDefault(profileData?.get("accountStatus") as? String)
    val restrictionReason = (profileData?.get("restrictionReason") as? String).orEmpty()

    if (accountStatus == UserAccountStatus.SUSPENDED) {
      _sessionState.value =
        StaffSessionValidationState.Unauthorized(
          reason = restrictionReason.ifBlank {
            "Akun Anda ditangguhkan (SUSPENDED) oleh pengembang."
          },
          accountStatus = UserAccountStatus.SUSPENDED,
          errorCode = "ACCOUNT_SUSPENDED",
        )
      return
    }

    if (accountStatus == UserAccountStatus.RESTRICTED) {
      val restrictedResponse =
        StaffSessionResponse(
          authorized = true,
          uid = user.uid,
          email = user.email,
          emailVerified = user.emailVerified,
          accountStatus = UserAccountStatus.RESTRICTED,
          role = DevRole.NONE,
          adminStatus = StaffAdminStatus.RESTRICTED,
          permissions = emptySet(),
          isOwner = false,
          canAccessDeveloperCenter = false,
          isRestricted = true,
          restrictionReason = restrictionReason,
          restrictions = SessionAccountRestrictions.restrictedDefaults(),
          databaseId = dbId,
        )
      _sessionState.value =
        StaffSessionValidationState.Restricted(
          session = restrictedResponse,
          reason = restrictionReason,
          restrictions = SessionAccountRestrictions.restrictedDefaults(),
        )
      return
    }

    val adminSnap = latestAdminSnap
    if (user.emailVerified && adminSnap != null && adminSnap.exists()) {
      val adminData = adminSnap.data.orEmpty()
      val rawRole = DevRole.fromNameOrDefault(adminData["role"] as? String)
      val effectiveRole =
        when (rawRole) {
          DevRole.ADMIN,
          DevRole.ADMIN_OPERATIONAL -> rawRole
          else -> DevRole.ADMIN_OPERATIONAL
        }
      val status = StaffAdminStatus.fromNameOrDefault(adminData["status"] as? String)
      val revokedBeforeSec = (adminData["revokedBeforeSec"] as? Number)?.toLong() ?: 0L
      val rawPerms =
        (adminData["permissions"] as? List<*>)
          ?.mapNotNull { it as? String }
          .orEmpty()
      val permissions = AdminPermission.parseSet(rawPerms)

      val isRevoked =
        revokedBeforeSec > 0L && (user.authTimeSec <= 0L || user.authTimeSec < revokedBeforeSec)
      if (isRevoked) {
        val revokedSession =
          StaffSessionResponse(
            authorized = false,
            uid = user.uid,
            email = user.email,
            emailVerified = true,
            accountStatus = UserAccountStatus.ACTIVE,
            role = DevRole.NONE,
            adminStatus = StaffAdminStatus.REVOKED,
            permissions = emptySet(),
            isOwner = false,
            canAccessDeveloperCenter = false,
            isRestricted = false,
            restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = false),
            databaseId = dbId,
          )
        _sessionState.value =
          StaffSessionValidationState.SessionRevoked(
            reason = "Hak akses Admin Anda telah dicabut atau kedaluwarsa. Silakan masuk ulang.",
            session = revokedSession,
          )
        return
      }

      if (status == StaffAdminStatus.ACTIVE && permissions.isNotEmpty()) {
        _sessionState.value =
          StaffSessionValidationState.Authorized(
            StaffSessionResponse(
              authorized = true,
              uid = user.uid,
              email = user.email,
              emailVerified = true,
              accountStatus = UserAccountStatus.ACTIVE,
              role = effectiveRole,
              adminStatus = StaffAdminStatus.ACTIVE,
              permissions = permissions,
              rawPermissions = rawPerms,
              isOwner = false,
              canAccessDeveloperCenter = true,
              isRestricted = false,
              restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = true),
              databaseId = dbId,
            )
          )
        return
      }

      // Disabled or Pending Admin continues safely as regular authenticated user
      _sessionState.value =
        StaffSessionValidationState.Authorized(
          StaffSessionResponse(
            authorized = true,
            uid = user.uid,
            email = user.email,
            emailVerified = user.emailVerified,
            accountStatus = UserAccountStatus.ACTIVE,
            role = DevRole.NONE,
            adminStatus = status,
            permissions = emptySet(),
            isOwner = false,
            canAccessDeveloperCenter = false,
            isRestricted = false,
            restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = false),
            databaseId = dbId,
          )
        )
      return
    }

    // Standard authenticated user
    _sessionState.value =
      StaffSessionValidationState.Authorized(
        StaffSessionResponse(
          authorized = true,
          uid = user.uid,
          email = user.email,
          emailVerified = user.emailVerified,
          accountStatus = UserAccountStatus.ACTIVE,
          role = DevRole.NONE,
          adminStatus = StaffAdminStatus.NONE,
          permissions = emptySet(),
          isOwner = false,
          canAccessDeveloperCenter = false,
          isRestricted = false,
          restrictions = SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = false),
          databaseId = dbId,
        )
      )
  }
}
