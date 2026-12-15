package com.example.domain

import com.example.data.model.StaffSessionValidationState
import com.example.data.model.UserAccountStatus

enum class SessionAccessPhase {
  LOADING,
  ACTIVE,
  RESTRICTED,
  SUSPENDED,
  SESSION_REVOKED,
  UNAUTHORIZED,
  NETWORK_ERROR,
  BACKEND_ERROR,
}

/**
 * Representasi terpusat keputusan otorisasi Android yang diturunkan langsung
 * dari `StaffSessionManager.sessionState` dengan prinsip fail-closed.
 */
data class SessionAccessSnapshot(
  val phase: SessionAccessPhase = SessionAccessPhase.LOADING,
  val isSessionVerified: Boolean = false,
  val isSuspended: Boolean = false,
  val isRestricted: Boolean = false,
  val isSessionRevoked: Boolean = false,
  val canUseCoreSchedule: Boolean = true,
  val canReadOwnData: Boolean = true,
  val canSpendCoins: Boolean = true,
  val canRedeemVouchers: Boolean = false,
  val canPurchaseDonations: Boolean = true,
  val canAccessDeveloperCenter: Boolean = false,
  val canSyncCloud: Boolean = false,
  val canUseSupportAndInbox: Boolean = true,
  val canRetryValidation: Boolean = false,
  val requiresReauthentication: Boolean = false,
  val statusTitle: String = "",
  val statusMessage: String = "",
  val restrictionReason: String = "",
) {
  val shouldClearPrivilegedCaches: Boolean
    get() = !canAccessDeveloperCenter

  val shouldStopCloudSyncAndUserListeners: Boolean
    get() = isSuspended || isSessionRevoked || phase == SessionAccessPhase.UNAUTHORIZED

  fun coinBlockReason(): String =
    when (phase) {
      SessionAccessPhase.RESTRICTED ->
        "Fitur koin dan ekspor berbayar dinonaktifkan karena akun berstatus Terbatas (RESTRICTED)."
      SessionAccessPhase.SUSPENDED ->
        "Akun Anda ditangguhkan (SUSPENDED). Fitur koin dinonaktifkan."
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED ->
        "Sesi akun belum terotorisasi atau telah dicabut. Silakan masuk ulang dengan akun Google untuk menggunakan fitur koin."
      SessionAccessPhase.NETWORK_ERROR ->
        "Tidak dapat memverifikasi sesi. Fitur koin dinonaktifkan sementara."
      SessionAccessPhase.BACKEND_ERROR ->
        "Verifikasi sesi gagal. Fitur koin dinonaktifkan sementara demi keamanan."
      SessionAccessPhase.LOADING ->
        "Sedang memverifikasi sesi akun Anda. Mohon tunggu sebentar."
      SessionAccessPhase.ACTIVE -> ""
    }

  fun donationBlockReason(): String =
    when (phase) {
      SessionAccessPhase.RESTRICTED ->
        "Donasi & pembelian koin dinonaktifkan karena akun berstatus Terbatas (RESTRICTED)."
      SessionAccessPhase.SUSPENDED ->
        "Akun Anda ditangguhkan (SUSPENDED). Donasi & pembelian dinonaktifkan."
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED ->
        "Sesi tidak valid atau dicabut. Silakan autentikasi ulang sebelum melakukan donasi."
      SessionAccessPhase.NETWORK_ERROR ->
        "Sesi belum terverifikasi. Coba lagi sebentar lagi."
      SessionAccessPhase.BACKEND_ERROR ->
        "Verifikasi sesi gagal. Donasi & pemulihan pembelian dinonaktifkan sementara."
      SessionAccessPhase.LOADING ->
        "Sedang memverifikasi sesi akun Anda sebelum membuka transaksi."
      SessionAccessPhase.ACTIVE -> ""
    }

  fun developerCenterBlockReason(): String =
    when (phase) {
      SessionAccessPhase.LOADING ->
        "Sedang memverifikasi otorisasi sesi server."
      SessionAccessPhase.RESTRICTED ->
        restrictionReason.ifBlank {
          "Akses Developer Center diblokir karena akun berstatus Terbatas (RESTRICTED)."
        }
      SessionAccessPhase.SUSPENDED ->
        restrictionReason.ifBlank {
          "Akses Developer Center ditolak karena akun berstatus SUSPENDED."
        }
      SessionAccessPhase.SESSION_REVOKED ->
        statusMessage.ifBlank {
          "Sesi atau hak akses staf telah dicabut."
        }
      SessionAccessPhase.UNAUTHORIZED ->
        statusMessage.ifBlank {
          "Otorisasi sesi ditolak."
        }
      SessionAccessPhase.NETWORK_ERROR ->
        statusMessage.ifBlank {
          "Developer Center memerlukan verifikasi sesi server aktif."
        }
      SessionAccessPhase.BACKEND_ERROR ->
        statusMessage.ifBlank {
          "Gagal memverifikasi otorisasi Developer Center."
        }
      SessionAccessPhase.ACTIVE ->
        if (canAccessDeveloperCenter) ""
        else "Akun Google ini tidak memiliki otorisasi Owner Developer maupun Admin."
    }

  fun syncBlockReason(): String =
    when (phase) {
      SessionAccessPhase.SUSPENDED ->
        "Akun berstatus SUSPENDED. Sinkronisasi cloud dihentikan; data di cache tetap aman."
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED ->
        "Sesi dicabut atau belum terotorisasi."
      SessionAccessPhase.NETWORK_ERROR ->
        "Verifikasi tertunda. Ketuk Coba Lagi pada banner status sesi."
      SessionAccessPhase.BACKEND_ERROR ->
        "Verifikasi sesi gagal."
      SessionAccessPhase.LOADING ->
        "Sedang memverifikasi sesi Cloud Firestore."
      SessionAccessPhase.RESTRICTED,
      SessionAccessPhase.ACTIVE -> ""
    }

  fun supportBlockReason(): String =
    when (phase) {
      SessionAccessPhase.SUSPENDED -> "Akun berstatus SUSPENDED tidak dapat mengirim tiket atau mengubah kotak masuk."
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED -> "Autentikasi ulang dengan Google diperlukan sebelum mengirim feedback."
      SessionAccessPhase.NETWORK_ERROR,
      SessionAccessPhase.BACKEND_ERROR -> "Verifikasi sesi diperlukan sebelum mengirim feedback."
      SessionAccessPhase.LOADING -> "Sedang memverifikasi sesi akun Anda."
      SessionAccessPhase.RESTRICTED,
      SessionAccessPhase.ACTIVE -> ""
    }
}

object SessionAuthorizationPolicy {

  fun evaluate(
    activeUid: String,
    sessionState: StaffSessionValidationState?,
  ): SessionAccessSnapshot {
    val cleanActiveUid = activeUid.trim()
    if (cleanActiveUid.isEmpty()) {
      return SessionAccessSnapshot(
        phase = SessionAccessPhase.UNAUTHORIZED,
        isSessionVerified = false,
        canUseCoreSchedule = false,
        canReadOwnData = false,
        canSpendCoins = false,
        canRedeemVouchers = false,
        canPurchaseDonations = false,
        canAccessDeveloperCenter = false,
        canSyncCloud = false,
        canUseSupportAndInbox = false,
        canRetryValidation = false,
        requiresReauthentication = true,
        statusTitle = "Belum Masuk",
        statusMessage = "Silakan masuk dengan akun Google Anda.",
      )
    }

    return when (sessionState) {
      null,
      is StaffSessionValidationState.Loading ->
        SessionAccessSnapshot(
          phase = SessionAccessPhase.LOADING,
          isSessionVerified = false,
          canUseCoreSchedule = true,
          canReadOwnData = true,
          canSpendCoins = false,
          canRedeemVouchers = false,
          canPurchaseDonations = false,
          canAccessDeveloperCenter = false,
          canSyncCloud = false,
          canUseSupportAndInbox = false,
          statusTitle = "Memverifikasi Sesi...",
          statusMessage = "Menunggu verifikasi status sesi Google & Cloud Firestore.",
        )

      is StaffSessionValidationState.Authorized -> {
        val session = sessionState.session
        if (session.uid != cleanActiveUid) {
          return SessionAccessSnapshot(
            phase = SessionAccessPhase.UNAUTHORIZED,
            isSessionVerified = false,
            canUseCoreSchedule = true,
            canReadOwnData = true,
            canSpendCoins = false,
            canRedeemVouchers = false,
            canPurchaseDonations = false,
            canAccessDeveloperCenter = false,
            canSyncCloud = false,
            canUseSupportAndInbox = false,
            canRetryValidation = true,
            requiresReauthentication = true,
            statusTitle = "Identitas Sesi Tidak Cocok",
            statusMessage = "Silakan masuk ulang dengan akun Google aktif Anda.",
          )
        }
        if (session.accountStatus == UserAccountStatus.SUSPENDED || !session.authorized) {
          val reason = session.restrictionReason.ifBlank {
            "Akun Anda ditangguhkan oleh pengembang. Data jadwal Anda yang tersimpan tetap aman."
          }
          return SessionAccessSnapshot(
            phase = SessionAccessPhase.SUSPENDED,
            isSessionVerified = true,
            isSuspended = true,
            canUseCoreSchedule = false,
            canReadOwnData = false,
            canSpendCoins = false,
            canRedeemVouchers = false,
            canPurchaseDonations = false,
            canAccessDeveloperCenter = false,
            canSyncCloud = false,
            canUseSupportAndInbox = false,
            restrictionReason = reason,
            statusTitle = "Akun Ditangguhkan (SUSPENDED)",
            statusMessage = reason,
          )
        }
        if (session.isRestricted || session.accountStatus == UserAccountStatus.RESTRICTED) {
          val reason = session.restrictionReason.ifBlank {
            "Akun Anda berstatus Terbatas (RESTRICTED). Fitur jadwal inti tetap aktif, sementara koin, donasi, dan Developer Center dibatasi."
          }
          return SessionAccessSnapshot(
            phase = SessionAccessPhase.RESTRICTED,
            isSessionVerified = true,
            isRestricted = true,
            canUseCoreSchedule = session.restrictions.canUseCoreSchedule,
            canReadOwnData = session.restrictions.canReadOwnData,
            canSpendCoins = false,
            canRedeemVouchers = false,
            canPurchaseDonations = false,
            canAccessDeveloperCenter = false,
            canSyncCloud = session.restrictions.canReadOwnData,
            canUseSupportAndInbox = true,
            restrictionReason = reason,
            statusTitle = "Akun Berstatus Terbatas (RESTRICTED)",
            statusMessage = reason,
          )
        }
        val allowDevCenter =
          session.canAccessDeveloperCenter && session.restrictions.canAccessDeveloperCenter
        SessionAccessSnapshot(
          phase = SessionAccessPhase.ACTIVE,
          isSessionVerified = true,
          canUseCoreSchedule = session.restrictions.canUseCoreSchedule,
          canReadOwnData = session.restrictions.canReadOwnData,
          canSpendCoins = session.restrictions.canSpendCoins,
          canRedeemVouchers = session.restrictions.canRedeemVouchers,
          canPurchaseDonations = session.restrictions.canPurchaseDonations,
          canAccessDeveloperCenter = allowDevCenter,
          canSyncCloud = session.restrictions.canReadOwnData,
          canUseSupportAndInbox = true,
          statusTitle = "Sesi Terverifikasi",
          statusMessage = "",
        )
      }

      is StaffSessionValidationState.Restricted -> {
        if (sessionState.session.uid != cleanActiveUid) {
          return SessionAccessSnapshot(
            phase = SessionAccessPhase.UNAUTHORIZED,
            canUseCoreSchedule = true,
            canReadOwnData = true,
            canSpendCoins = false,
            canRedeemVouchers = false,
            canPurchaseDonations = false,
            canAccessDeveloperCenter = false,
            canSyncCloud = false,
            canUseSupportAndInbox = false,
            canRetryValidation = true,
            requiresReauthentication = true,
            statusTitle = "Identitas Sesi Tidak Cocok",
            statusMessage = "Silakan masuk ulang dengan akun Google aktif Anda.",
          )
        }
        val reason = sessionState.reason.ifBlank { sessionState.session.restrictionReason }
        SessionAccessSnapshot(
          phase = SessionAccessPhase.RESTRICTED,
          isSessionVerified = true,
          isRestricted = true,
          canUseCoreSchedule = sessionState.restrictions.canUseCoreSchedule,
          canReadOwnData = sessionState.restrictions.canReadOwnData,
          canSpendCoins = false,
          canRedeemVouchers = false,
          canPurchaseDonations = false,
          canAccessDeveloperCenter = false,
          canSyncCloud = sessionState.restrictions.canReadOwnData,
          canUseSupportAndInbox = true,
          restrictionReason = reason,
          statusTitle = "Akun Berstatus Terbatas (RESTRICTED)",
          statusMessage = reason.ifBlank {
            "Fitur jadwal inti & baca data pribadi tetap aktif. Fitur koin, voucher, donasi, dan Developer Center dinonaktifkan sementara."
          },
        )
      }

      is StaffSessionValidationState.Unauthorized -> {
        if (sessionState.accountStatus == UserAccountStatus.SUSPENDED) {
          val reason = sessionState.reason.ifBlank {
            "Akun Anda ditangguhkan oleh pengembang. Data jadwal Anda tetap tersimpan aman."
          }
          SessionAccessSnapshot(
            phase = SessionAccessPhase.SUSPENDED,
            isSessionVerified = true,
            isSuspended = true,
            canUseCoreSchedule = false,
            canReadOwnData = false,
            canSpendCoins = false,
            canRedeemVouchers = false,
            canPurchaseDonations = false,
            canAccessDeveloperCenter = false,
            canSyncCloud = false,
            canUseSupportAndInbox = false,
            restrictionReason = reason,
            statusTitle = "Akun Ditangguhkan (SUSPENDED)",
            statusMessage = reason,
          )
        } else {
          SessionAccessSnapshot(
            phase = SessionAccessPhase.UNAUTHORIZED,
            isSessionVerified = false,
            canUseCoreSchedule = true,
            canReadOwnData = true,
            canSpendCoins = false,
            canRedeemVouchers = false,
            canPurchaseDonations = false,
            canAccessDeveloperCenter = false,
            canSyncCloud = false,
            canUseSupportAndInbox = false,
            canRetryValidation = true,
            requiresReauthentication = true,
            statusTitle = "Otorisasi Sesi Ditolak",
            statusMessage = sessionState.reason.ifBlank {
              "Sesi akun Google Anda tidak terotorisasi. Silakan masuk ulang."
            },
          )
        }
      }

      is StaffSessionValidationState.SessionRevoked ->
        SessionAccessSnapshot(
          phase = SessionAccessPhase.SESSION_REVOKED,
          isSessionVerified = false,
          isSessionRevoked = true,
          canUseCoreSchedule = true,
          canReadOwnData = true,
          canSpendCoins = false,
          canRedeemVouchers = false,
          canPurchaseDonations = false,
          canAccessDeveloperCenter = false,
          canSyncCloud = false,
          canUseSupportAndInbox = false,
          canRetryValidation = true,
          requiresReauthentication = true,
          statusTitle = "Sesi / Hak Akses Dicabut",
          statusMessage = sessionState.reason.ifBlank {
            "Sesi atau hak akses staf telah dicabut. Silakan masuk ulang dengan akun Google untuk melanjutkan."
          },
        )

      is StaffSessionValidationState.NetworkError ->
        SessionAccessSnapshot(
          phase = SessionAccessPhase.NETWORK_ERROR,
          isSessionVerified = false,
          canUseCoreSchedule = true,
          canReadOwnData = true,
          canSpendCoins = false,
          canRedeemVouchers = false,
          canPurchaseDonations = false,
          canAccessDeveloperCenter = false,
          canSyncCloud = false,
          canUseSupportAndInbox = false,
          canRetryValidation = true,
          statusTitle = "Verifikasi Sesi Offline / Tertunda",
          statusMessage = sessionState.message.ifBlank {
            "Koneksi terganggu. Jadwal & hitungan offline tetap berjalan, sedangkan fitur sensitif dinonaktifkan sementara."
          },
        )

      is StaffSessionValidationState.BackendError ->
        SessionAccessSnapshot(
          phase = SessionAccessPhase.BACKEND_ERROR,
          isSessionVerified = false,
          canUseCoreSchedule = true,
          canReadOwnData = true,
          canSpendCoins = false,
          canRedeemVouchers = false,
          canPurchaseDonations = false,
          canAccessDeveloperCenter = false,
          canSyncCloud = false,
          canUseSupportAndInbox = false,
          canRetryValidation = true,
          statusTitle = "Verifikasi Sesi Gagal",
          statusMessage = sessionState.message.ifBlank {
            "Layanan verifikasi sesi Cloud Firestore mengalami kendala. Silakan coba ulangi."
          },
        )
    }
  }
}
