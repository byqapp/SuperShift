package com.example.data.model

/**
 * Status admin pada respons validasi sesi server (`StaffSessionManager`).
 * Mencakup seluruh status termasuk REVOKED, RESTRICTED, dan NONE.
 */
enum class StaffAdminStatus {
  ACTIVE,
  DISABLED,
  PENDING_ACTIVATION,
  REVOKED,
  RESTRICTED,
  NONE,
  UNKNOWN;

  companion object {
    fun fromNameOrDefault(name: String?): StaffAdminStatus {
      val normalized = name?.trim()?.uppercase().orEmpty()
      if (normalized.isEmpty()) return NONE
      return entries.firstOrNull { it.name == normalized } ?: UNKNOWN
    }
  }
}

/**
 * Hak akses fitur pengguna yang dikembalikan bersama objek `restrictions`
 * pada validasi sesi server.
 */
data class SessionAccountRestrictions(
  val canReadOwnData: Boolean = true,
  val canUseCoreSchedule: Boolean = true,
  val canAccessDeveloperCenter: Boolean = false,
  val canSpendCoins: Boolean = true,
  val canRedeemVouchers: Boolean = true,
  val canPurchaseDonations: Boolean = true,
) {
  companion object {
    fun normalActive(canAccessDeveloperCenter: Boolean = false): SessionAccountRestrictions =
      SessionAccountRestrictions(
        canReadOwnData = true,
        canUseCoreSchedule = true,
        canAccessDeveloperCenter = canAccessDeveloperCenter,
        canSpendCoins = true,
        canRedeemVouchers = true,
        canPurchaseDonations = true,
      )

    fun restrictedDefaults(): SessionAccountRestrictions =
      SessionAccountRestrictions(
        canReadOwnData = true,
        canUseCoreSchedule = true,
        canAccessDeveloperCenter = false,
        canSpendCoins = false,
        canRedeemVouchers = false,
        canPurchaseDonations = false,
      )
  }
}

/**
 * Representasi respons terverifikasi dari validator sesi Google & Cloud Firestore.
 */
data class StaffSessionResponse(
  val authorized: Boolean,
  val uid: String,
  val email: String,
  val emailVerified: Boolean,
  val accountStatus: UserAccountStatus,
  val role: DevRole,
  val adminStatus: StaffAdminStatus,
  val permissions: Set<AdminPermission>,
  val rawPermissions: List<String> = emptyList(),
  val isOwner: Boolean,
  val canAccessDeveloperCenter: Boolean,
  val isRestricted: Boolean,
  val restrictionReason: String = "",
  val restrictions: SessionAccountRestrictions,
  val claimsUpdated: Boolean = false,
  val requiresTokenRefresh: Boolean = false,
  val needsOwnerBootstrap: Boolean = false,
  val databaseId: String = "",
)

/**
 * State validasi sesi yang diproduksi oleh [com.example.auth.StaffSessionManager].
 * Memisahkan secara tegas status aktif, terbatas (`Restricted`), ditolak (`Unauthorized`),
 * dan pencabutan sesi (`SessionRevoked`).
 */
sealed class StaffSessionValidationState {
  data object Loading : StaffSessionValidationState()

  data class Authorized(
    val session: StaffSessionResponse,
  ) : StaffSessionValidationState()

  data class Restricted(
    val session: StaffSessionResponse,
    val reason: String,
    val restrictions: SessionAccountRestrictions,
  ) : StaffSessionValidationState()

  data class Unauthorized(
    val reason: String,
    val accountStatus: UserAccountStatus? = null,
    val errorCode: String? = null,
  ) : StaffSessionValidationState()

  data class SessionRevoked(
    val reason: String,
    val session: StaffSessionResponse? = null,
  ) : StaffSessionValidationState()

  data class NetworkError(
    val message: String,
    val isRetryable: Boolean = true,
  ) : StaffSessionValidationState()

  data class BackendError(
    val message: String,
    val errorCode: String? = null,
  ) : StaffSessionValidationState()
}
