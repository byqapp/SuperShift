package com.example.data.model

enum class DevRole(val label: String, val badgeText: String) {
  OWNER_DEVELOPER("Owner Developer", "OWNER"),
  ADMIN("Admin", "ADMIN"),
  ADMIN_OPERATIONAL("Admin Operasional", "ADMIN OPS"),
  NONE("Pengguna Biasa", "USER");

  val isStaff: Boolean
    get() = this == OWNER_DEVELOPER || this == ADMIN || this == ADMIN_OPERATIONAL

  companion object {
    fun fromNameOrDefault(name: String?): DevRole =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
  }
}

enum class AdminAccountStatus(val label: String) {
  ACTIVE("Aktif"),
  DISABLED("Nonaktif"),
  PENDING_ACTIVATION("Menunggu Aktivasi");

  companion object {
    fun fromNameOrDefault(name: String?): AdminAccountStatus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DISABLED
  }
}

enum class AdminPermissionGroup(val label: String) {
  DASHBOARD("DASHBOARD"),
  MANAJEMEN_PENGGUNA("MANAJEMEN PENGGUNA"),
  MANAJEMEN_PREMIUM("MANAJEMEN PREMIUM & KOIN"),
  KEUANGAN("KEUANGAN"),
  PROMO_VOUCHER("PROMO & VOUCHER"),
  PENGUMUMAN("PENGUMUMAN"),
  FEEDBACK_SUPPORT("FEEDBACK & SUPPORT"),
  SYSTEM_SECURITY("SYSTEM & SECURITY"),
}

enum class AdminPermission(
  val group: AdminPermissionGroup,
  val label: String,
  val description: String,
) {
  // DASHBOARD
  VIEW_DASHBOARD(
    AdminPermissionGroup.DASHBOARD,
    "Lihat Dashboard Developer",
    "Mengakses ringkasan akun, pengguna aktif, dan status sistem.",
  ),
  VIEW_ANALYTICS(
    AdminPermissionGroup.DASHBOARD,
    "Lihat Analytics Grafik",
    "Melihat grafik pertumbuhan pengguna, retensi, dan aktivitas.",
  ),

  // MANAJEMEN PENGGUNA
  VIEW_USERS(
    AdminPermissionGroup.MANAJEMEN_PENGGUNA,
    "Lihat Daftar Pengguna",
    "Mencari dan melihat daftar akun pengguna terdaftar.",
  ),
  VIEW_USER_DETAIL(
    AdminPermissionGroup.MANAJEMEN_PENGGUNA,
    "Lihat Detail Pengguna",
    "Membaca profil, pola shift, dan status donatur pengguna.",
  ),
  CHANGE_USER_STATUS(
    AdminPermissionGroup.MANAJEMEN_PENGGUNA,
    "Ubah Status Pengguna",
    "Mengubah status akun pengguna (Aktif / Terbatas / Ditangguhkan).",
  ),
  DISABLE_USER(
    AdminPermissionGroup.MANAJEMEN_PENGGUNA,
    "Nonaktifkan Akses Pengguna",
    "Membatasi atau menonaktifkan akses layanan cloud pengguna.",
  ),
  DELETE_USER(
    AdminPermissionGroup.MANAJEMEN_PENGGUNA,
    "Hapus Data Pengguna",
    "Menghapus profil pengguna dari Cloud Firestore.",
  ),

  // MANAJEMEN PREMIUM & KOIN
  VIEW_COIN_BUYERS(
    AdminPermissionGroup.MANAJEMEN_PREMIUM,
    "Lihat Daftar Donatur & Pembeli Koin",
    "Melihat daftar pengguna berdasarkan level badge donatur dan mengirim apresiasi.",
  ),
  VIEW_USER_COIN_STATUS(
    AdminPermissionGroup.MANAJEMEN_PREMIUM,
    "Lihat Status Koin Pengguna",
    "Memantau saldo, akumulasi, dan pemakaian koin pengguna.",
  ),
  VIEW_PURCHASE_HISTORY(
    AdminPermissionGroup.MANAJEMEN_PREMIUM,
    "Lihat Riwayat Pembelian & Donasi",
    "Melihat histori transaksi donasi dan top-up koin.",
  ),

  // KEUANGAN
  VIEW_TRANSACTIONS(
    AdminPermissionGroup.KEUANGAN,
    "Lihat Log Transaksi",
    "Membaca daftar transaksi donasi dan status pembayaran.",
  ),
  VIEW_REVENUE(
    AdminPermissionGroup.KEUANGAN,
    "Lihat Ringkasan Pendapatan",
    "Membaca akumulasi nominal pendapatan dari transaksi tercatat.",
  ),
  VIEW_FINANCIAL_REPORTS(
    AdminPermissionGroup.KEUANGAN,
    "Lihat Laporan Keuangan",
    "Melihat rincian transaksi berhasil, pending, dan refund.",
  ),
  DOWNLOAD_REPORTS(
    AdminPermissionGroup.KEUANGAN,
    "Unduh Ringkasan Laporan",
    "Mengekspor salinan ringkasan transaksi keuangan.",
  ),

  // PROMO & VOUCHER
  VIEW_VOUCHERS(
    AdminPermissionGroup.PROMO_VOUCHER,
    "Lihat Promo & Voucher",
    "Melihat kode promo, bonus koin, dan masa berlaku.",
  ),
  CREATE_VOUCHERS(
    AdminPermissionGroup.PROMO_VOUCHER,
    "Buat Promo & Voucher",
    "Menambahkan kode promo atau bonus koin baru.",
  ),
  EDIT_VOUCHERS(
    AdminPermissionGroup.PROMO_VOUCHER,
    "Edit Promo & Voucher",
    "Memperbarui detail atau masa berlaku voucher.",
  ),
  DISABLE_VOUCHERS(
    AdminPermissionGroup.PROMO_VOUCHER,
    "Nonaktifkan Promo & Voucher",
    "Menghentikan voucher agar tidak dapat digunakan lagi.",
  ),

  // PENGUMUMAN
  VIEW_ANNOUNCEMENTS(
    AdminPermissionGroup.PENGUMUMAN,
    "Lihat Pengumuman",
    "Melihat daftar notifikasi dan pengumuman in-app.",
  ),
  CREATE_ANNOUNCEMENTS(
    AdminPermissionGroup.PENGUMUMAN,
    "Buat Pengumuman",
    "Menerbitkan pengumuman resmi baru di aplikasi.",
  ),
  EDIT_ANNOUNCEMENTS(
    AdminPermissionGroup.PENGUMUMAN,
    "Edit Pengumuman",
    "Memperbarui judul, isi, atau status aktif pengumuman.",
  ),
  DELETE_ANNOUNCEMENTS(
    AdminPermissionGroup.PENGUMUMAN,
    "Hapus Pengumuman",
    "Menghapus pengumuman dari aplikasi.",
  ),

  // FEEDBACK & SUPPORT
  VIEW_TICKETS(
    AdminPermissionGroup.FEEDBACK_SUPPORT,
    "Lihat Laporan & Feedback",
    "Membaca bug report, kritik, dan saran dari pengguna.",
  ),
  UPDATE_TICKET_STATUS(
    AdminPermissionGroup.FEEDBACK_SUPPORT,
    "Ubah Status Tiket",
    "Mengubah status tiket menjadi Diproses atau Selesai.",
  ),
  RESPOND_TICKETS(
    AdminPermissionGroup.FEEDBACK_SUPPORT,
    "Balas Tiket Pengguna",
    "Mengirimkan tanggapan resmi pengembang ke tiket pengguna.",
  ),
  CLOSE_TICKETS(
    AdminPermissionGroup.FEEDBACK_SUPPORT,
    "Tutup Tiket Support",
    "Menandai tiket dukungan telah ditutup.",
  ),

  // SYSTEM & SECURITY
  VIEW_ACTIVITY_LOGS(
    AdminPermissionGroup.SYSTEM_SECURITY,
    "Lihat Log Aktivitas",
    "Memantau audit trail seluruh tindakan Admin dan Owner.",
  ),
  VIEW_APP_HEALTH(
    AdminPermissionGroup.SYSTEM_SECURITY,
    "Lihat Status Kesehatan Aplikasi",
    "Memeriksa konektivitas Cloud Firestore, latensi, dan status sesi.",
  );

  companion object {
    fun parseSet(raw: Collection<String>): Set<AdminPermission> =
      raw.mapNotNull { key -> entries.firstOrNull { it.name == key } }.toSet()

    fun unknownNames(raw: Collection<String>): List<String> =
      raw.filter { key -> entries.none { it.name == key } }.distinct()
  }
}

enum class DeveloperCategory(val label: String, val shortLabel: String) {
  OVERVIEW("Overview", "Overview"),
  BUSINESS_MANAGEMENT("Business Management", "Bisnis"),
  APP_MANAGEMENT("App Management", "Aplikasi"),
  SYSTEM_SECURITY("System & Security", "Sistem"),
}

enum class DeveloperSubmenu(
  val category: DeveloperCategory,
  val label: String,
  val shortLabel: String,
  val ownerOnly: Boolean = false,
) {
  DASHBOARD(DeveloperCategory.OVERVIEW, "Dashboard Developer", "Dashboard"),
  ANALYTICS(DeveloperCategory.OVERVIEW, "Analytics Grafik", "Analytics"),

  USER_MANAGEMENT(DeveloperCategory.BUSINESS_MANAGEMENT, "Manajemen Pengguna", "Pengguna"),
  DONATIONS_COINS(DeveloperCategory.BUSINESS_MANAGEMENT, "Manajemen Donasi & Koin", "Donasi & Koin"),
  FINANCE(DeveloperCategory.BUSINESS_MANAGEMENT, "Keuangan", "Keuangan"),
  PROMO_VOUCHERS(DeveloperCategory.BUSINESS_MANAGEMENT, "Promo & Voucher", "Voucher"),

  ANNOUNCEMENTS(DeveloperCategory.APP_MANAGEMENT, "Notifikasi & Pengumuman", "Pengumuman"),
  FEEDBACK_SUPPORT(DeveloperCategory.APP_MANAGEMENT, "Feedback & Support", "Support"),
  ACCOUNT_DELETION_REPORTS(DeveloperCategory.APP_MANAGEMENT, "Laporan Hapus Akun", "Hapus Akun"),
  FEATURE_MANAGEMENT(DeveloperCategory.APP_MANAGEMENT, "Feature Management", "Fitur & Shift"),
  MAINTENANCE_MODE(DeveloperCategory.APP_MANAGEMENT, "Maintenance Mode", "Maintenance", ownerOnly = true),

  SECURITY_ACCESS(DeveloperCategory.SYSTEM_SECURITY, "Keamanan & Identitas Owner", "Keamanan", ownerOnly = true),
  ADMIN_MANAGEMENT(DeveloperCategory.SYSTEM_SECURITY, "Manajemen Admin", "Kelola Admin", ownerOnly = true),
  ACTIVITY_LOGS(DeveloperCategory.SYSTEM_SECURITY, "Log Aktivitas", "Log Audit"),
  DATABASE_BACKUP(DeveloperCategory.SYSTEM_SECURITY, "Database & Backup", "Backup DB", ownerOnly = true),
  APP_HEALTH(DeveloperCategory.SYSTEM_SECURITY, "App Health", "Kesehatan App"),
  VERSION_CONTROL(DeveloperCategory.SYSTEM_SECURITY, "Version Control", "Versi App", ownerOnly = true),
  DEVELOPER_SETTINGS(DeveloperCategory.SYSTEM_SECURITY, "Pengaturan Developer", "Konfigurasi", ownerOnly = true),
}

enum class UserAccountStatus(val label: String) {
  ACTIVE("Aktif"),
  RESTRICTED("Dibatasi"),
  SUSPENDED("Ditangguhkan");

  companion object {
    fun fromNameOrDefault(name: String?): UserAccountStatus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ACTIVE
  }
}

enum class SupportTicketStatus(val label: String) {
  OPEN("Baru"),
  IN_PROGRESS("Diproses"),
  RESOLVED("Selesai"),
  CLOSED("Ditutup");

  companion object {
    fun fromNameOrDefault(name: String?): SupportTicketStatus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OPEN
  }
}

enum class TransactionStatus(val label: String) {
  SUCCESS("Berhasil"),
  PENDING("Tertunda"),
  REFUNDED("Refund");

  companion object {
    fun fromNameOrDefault(name: String?): TransactionStatus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SUCCESS
  }
}

enum class AccountDeletionRequestStatus(val label: String) {
  SUBMITTED("Diajukan User"),
  COMPLETED("Akun Dihapus"),
  REVIEWED("Ditinjau Admin");

  companion object {
    fun fromNameOrDefault(name: String?): AccountDeletionRequestStatus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SUBMITTED
  }
}

data class DeveloperCenterAccess(
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val emailVerified: Boolean = false,
  val role: DevRole = DevRole.NONE,
  val adminStatus: AdminAccountStatus? = null,
  val permissions: Set<AdminPermission> = emptySet(),
  val customClaimsVerified: Boolean = false,
  val claimsRoleRaw: String = "",
  val authTimeSec: Long = 0L,
  val revokedBeforeSec: Long = 0L,
  val ownerConfigUid: String = "",
  val ownerConfigEmail: String = "",
  val isVerifying: Boolean = false,
  val denialReason: String = "",
) {
  val isOwnerDeveloper: Boolean
    get() =
      role == DevRole.OWNER_DEVELOPER &&
        uid.isNotBlank() &&
        emailVerified &&
        customClaimsVerified

  val isActiveAdmin: Boolean
    get() =
      (role == DevRole.ADMIN || role == DevRole.ADMIN_OPERATIONAL) &&
        adminStatus == AdminAccountStatus.ACTIVE &&
        uid.isNotBlank() &&
        emailVerified &&
        customClaimsVerified &&
        (revokedBeforeSec == 0L || (authTimeSec > 0L && authTimeSec >= revokedBeforeSec))

  val canAccessDeveloperCenter: Boolean
    get() = isOwnerDeveloper || isActiveAdmin

  companion object {
    fun fromStaffSession(
      validationState: StaffSessionValidationState?,
      activeUid: String,
      displayNameFallback: String = "",
      emailFallback: String = "",
      authTimeSec: Long = 0L,
      denialReasonOverride: String = "",
    ): DeveloperCenterAccess {
      val cleanActiveUid = activeUid.trim()
      if (cleanActiveUid.isBlank()) {
        return DeveloperCenterAccess(
          uid = "",
          email = emailFallback,
          displayName = displayNameFallback,
          role = DevRole.NONE,
          isVerifying = false,
          denialReason = denialReasonOverride.ifBlank { "Anda belum masuk ke sesi terverifikasi." },
        )
      }

      return when (validationState) {
        null,
        StaffSessionValidationState.Loading ->
          DeveloperCenterAccess(
            uid = cleanActiveUid,
            email = emailFallback,
            displayName = displayNameFallback,
            role = DevRole.NONE,
            authTimeSec = authTimeSec,
            isVerifying = true,
            denialReason = denialReasonOverride.ifBlank {
              "Sedang memverifikasi otorisasi sesi server."
            },
          )

        is StaffSessionValidationState.Authorized -> {
          val session = validationState.session
          if (session.uid != cleanActiveUid) {
            return DeveloperCenterAccess(
              uid = cleanActiveUid,
              email = emailFallback,
              displayName = displayNameFallback,
              role = DevRole.NONE,
              authTimeSec = authTimeSec,
              isVerifying = false,
              denialReason = "Identitas sesi tidak cocok dengan pengguna aktif.",
            )
          }
          if (!session.authorized ||
            session.accountStatus != UserAccountStatus.ACTIVE ||
            session.isRestricted
          ) {
            return DeveloperCenterAccess(
              uid = cleanActiveUid,
              email = session.email.ifBlank { emailFallback },
              displayName = displayNameFallback,
              emailVerified = session.emailVerified,
              role = DevRole.NONE,
              authTimeSec = authTimeSec,
              isVerifying = false,
              denialReason = denialReasonOverride.ifBlank {
                session.restrictionReason.ifBlank { "Akun tidak berhak mengakses Developer Center." }
              },
            )
          }
          if (!session.emailVerified) {
            return DeveloperCenterAccess(
              uid = cleanActiveUid,
              email = session.email.ifBlank { emailFallback },
              displayName = displayNameFallback,
              emailVerified = false,
              role = DevRole.NONE,
              authTimeSec = authTimeSec,
              isVerifying = false,
              denialReason = "Verifikasi email akun Google Anda diperlukan.",
            )
          }
          val allowDevCenter =
            session.canAccessDeveloperCenter && session.restrictions.canAccessDeveloperCenter
          if (session.isOwner && session.role == DevRole.OWNER_DEVELOPER && allowDevCenter) {
            DeveloperCenterAccess(
              uid = session.uid,
              email = session.email.ifBlank { emailFallback },
              displayName = displayNameFallback,
              emailVerified = true,
              role = DevRole.OWNER_DEVELOPER,
              adminStatus = AdminAccountStatus.ACTIVE,
              permissions = AdminPermission.entries.toSet(),
              customClaimsVerified = true,
              claimsRoleRaw = DevRole.OWNER_DEVELOPER.name,
              authTimeSec = authTimeSec,
              ownerConfigUid = session.uid,
              ownerConfigEmail = session.email.ifBlank { emailFallback },
              isVerifying = false,
            )
          } else if ((session.role == DevRole.ADMIN || session.role == DevRole.ADMIN_OPERATIONAL) &&
            session.adminStatus == StaffAdminStatus.ACTIVE &&
            allowDevCenter
          ) {
            DeveloperCenterAccess(
              uid = session.uid,
              email = session.email.ifBlank { emailFallback },
              displayName = displayNameFallback,
              emailVerified = true,
              role = session.role,
              adminStatus = AdminAccountStatus.ACTIVE,
              permissions = session.permissions,
              customClaimsVerified = true,
              claimsRoleRaw = session.role.name,
              authTimeSec = authTimeSec,
              isVerifying = false,
            )
          } else {
            val mappedAdminStatus =
              when (session.adminStatus) {
                StaffAdminStatus.ACTIVE -> AdminAccountStatus.ACTIVE
                StaffAdminStatus.DISABLED -> AdminAccountStatus.DISABLED
                StaffAdminStatus.PENDING_ACTIVATION -> AdminAccountStatus.PENDING_ACTIVATION
                else -> null
              }
            val blockMsg =
              when (session.adminStatus) {
                StaffAdminStatus.DISABLED ->
                  "Akun Admin Anda telah dinonaktifkan oleh Owner Developer."
                StaffAdminStatus.PENDING_ACTIVATION ->
                  "Akun Admin Anda berstatus Menunggu Aktivasi oleh Owner Developer."
                StaffAdminStatus.REVOKED ->
                  "Sesi Admin Anda telah dicabut. Silakan masuk ulang dengan akun Google Anda."
                else ->
                  "Akses Ditolak: Akun Anda tidak memiliki otorisasi Owner Developer maupun Admin."
              }
            DeveloperCenterAccess(
              uid = session.uid,
              email = session.email.ifBlank { emailFallback },
              displayName = displayNameFallback,
              emailVerified = true,
              role = DevRole.NONE,
              adminStatus = mappedAdminStatus,
              permissions = emptySet(),
              customClaimsVerified = false,
              claimsRoleRaw = session.role.name,
              authTimeSec = authTimeSec,
              isVerifying = false,
              denialReason = denialReasonOverride.ifBlank { blockMsg },
            )
          }
        }

        is StaffSessionValidationState.Restricted ->
          DeveloperCenterAccess(
            uid = cleanActiveUid,
            email = validationState.session.email.ifBlank { emailFallback },
            displayName = displayNameFallback,
            emailVerified = validationState.session.emailVerified,
            role = DevRole.NONE,
            authTimeSec = authTimeSec,
            isVerifying = false,
            denialReason = denialReasonOverride.ifBlank {
              validationState.reason.ifBlank {
                "Akses Developer Center diblokir karena akun berstatus Terbatas (RESTRICTED)."
              }
            },
          )

        is StaffSessionValidationState.SessionRevoked ->
          DeveloperCenterAccess(
            uid = cleanActiveUid,
            email = validationState.session?.email.orEmpty().ifBlank { emailFallback },
            displayName = displayNameFallback,
            role = DevRole.NONE,
            authTimeSec = authTimeSec,
            isVerifying = false,
            denialReason = denialReasonOverride.ifBlank { validationState.reason },
          )

        is StaffSessionValidationState.Unauthorized ->
          DeveloperCenterAccess(
            uid = cleanActiveUid,
            email = emailFallback,
            displayName = displayNameFallback,
            role = DevRole.NONE,
            authTimeSec = authTimeSec,
            isVerifying = false,
            denialReason = denialReasonOverride.ifBlank { validationState.reason },
          )

        is StaffSessionValidationState.NetworkError ->
          DeveloperCenterAccess(
            uid = cleanActiveUid,
            email = emailFallback,
            displayName = displayNameFallback,
            role = DevRole.NONE,
            authTimeSec = authTimeSec,
            isVerifying = false,
            denialReason = denialReasonOverride.ifBlank { validationState.message },
          )

        is StaffSessionValidationState.BackendError ->
          DeveloperCenterAccess(
            uid = cleanActiveUid,
            email = emailFallback,
            displayName = displayNameFallback,
            role = DevRole.NONE,
            authTimeSec = authTimeSec,
            isVerifying = false,
            denialReason = denialReasonOverride.ifBlank { validationState.message },
          )
      }
    }
  }
}

data class PermissionChangeRecord(
  val timestampMillis: Long = 0L,
  val actorEmail: String = "",
  val action: String = "",
  val summary: String = "",
)

data class AdminAccountRecord(
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: DevRole = DevRole.ADMIN_OPERATIONAL,
  val status: AdminAccountStatus = AdminAccountStatus.ACTIVE,
  val permissions: Set<AdminPermission> = emptySet(),
  val addedByUid: String = "",
  val addedByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
  val lastActivityAtMillis: Long = 0L,
  val revokedBeforeSec: Long = 0L,
  val permissionHistory: List<PermissionChangeRecord> = emptyList(),
) {
  val effectiveName: String
    get() = displayName.ifBlank { email.substringBefore("@") }.ifBlank { uid }
}

data class RegisteredUserRecord(
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val userName: String = "",
  val accountStatus: UserAccountStatus = UserAccountStatus.ACTIVE,
  val restrictionReason: String = "",
  val coinBalance: Int = 0,
  val totalCoinsEarned: Int = 0,
  val totalCoinsSpent: Int = 0,
  val donationCoinsEarned: Int = 0,
  val donationCount: Int = 0,
  val membershipTier: MembershipTier = MembershipTier.FREE,
  val showSalaryFeatures: Boolean = true,
  val shiftPatternSystem: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
  val scheduleHorizonMonths: Int = 3,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  val effectiveName: String
    get() = displayName.ifBlank { userName }.ifBlank { email.substringBefore("@") }.ifBlank { uid }

  val donorStatus: DonorStatus
    get() = DonorStatus.fromDonation(donationCount = donationCount, donationCoinsEarned = donationCoinsEarned)
}

data class AdminActivityLogRecord(
  val id: String = "",
  val actorUid: String = "",
  val actorEmail: String = "",
  val actorRole: DevRole = DevRole.NONE,
  val actionType: String = "",
  val targetUid: String = "",
  val targetEmail: String = "",
  val targetLabel: String = "",
  val summary: String = "",
  val details: String = "",
  val timestampMillis: Long = 0L,
)

data class UserInboxMessage(
  val id: String = "",
  val title: String = "",
  val body: String = "",
  val senderEmail: String = "",
  val senderRole: String = "",
  val category: String = "DONOR_APPRECIATION",
  val isRead: Boolean = false,
  val createdAtMillis: Long = 0L,
)

data class AppAnnouncement(
  val id: String = "",
  val title: String = "",
  val body: String = "",
  val category: String = "INFO",
  val targetAudience: String = "ALL",
  val isActive: Boolean = true,
  val createdByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

data class SupportTicket(
  val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val userName: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = "BUG",
  val status: SupportTicketStatus = SupportTicketStatus.OPEN,
  val adminResponse: String = "",
  val respondedByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

data class PromoVoucher(
  val id: String = "",
  val code: String = "",
  val title: String = "",
  val bonusCoins: Int = 0,
  val discountPercent: Int = 0,
  val validUntilIso: String = "",
  val maxRedemptions: Int = 100,
  val usedCount: Int = 0,
  val isActive: Boolean = true,
  val createdByEmail: String = "",
  val createdAtMillis: Long = 0L,
)

data class PaymentTransactionRecord(
  val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val userName: String = "",
  val tierId: String = "",
  val tierTitle: String = "",
  val amountIdr: Long = 0L,
  val coinsGranted: Int = 0,
  val status: TransactionStatus = TransactionStatus.SUCCESS,
  val paymentMethod: String = "Google Play Billing",
  val notes: String = "",
  val createdAtMillis: Long = 0L,
)

data class FeatureFlagsConfig(
  val enableDonations: Boolean = true,
  val enableCoinsSystem: Boolean = true,
  val enableCustomShifts: Boolean = true,
  val enablePayrollExport: Boolean = true,
  val enableInAppAnnouncements: Boolean = true,
  val enableSupportTickets: Boolean = true,
  val enablePromoVouchers: Boolean = true,
  val updatedByEmail: String = "",
  val updatedAtMillis: Long = 0L,
)

data class MaintenanceConfig(
  val isEnabled: Boolean = false,
  val title: String = "Pemeliharaan Sistem Terjadwal",
  val message: String = "SuperShift sedang menjalani pembaruan sistem untuk meningkatkan keandalan. Owner Developer tetap memiliki akses penuh.",
  val estimatedEndText: String = "",
  val allowOwnerBypass: Boolean = true,
  val updatedByEmail: String = "",
  val updatedAtMillis: Long = 0L,
)

data class DatabaseBackupRecord(
  val id: String = "",
  val title: String = "",
  val createdByEmail: String = "",
  val totalDocs: Int = 0,
  val collectionCountsJson: String = "{}",
  val snapshotSummary: String = "",
  val createdAtMillis: Long = 0L,
)

data class ReleaseVersionRecord(
  val latestVersionName: String = "1.0",
  val latestVersionCode: Int = 1,
  val minSupportedVersionCode: Int = 1,
  val releaseNotes: String = "Rilis awal SuperShift byQ dengan Developer Center.",
  val updatedByEmail: String = "",
  val updatedAtMillis: Long = 0L,
)

data class AppHealthStatus(
  val firestoreConnected: Boolean = false,
  val latencyMs: Long = 0L,
  val authVerified: Boolean = false,
  val claimsVerified: Boolean = false,
  val usersCount: Int = 0,
  val adminsCount: Int = 0,
  val openTicketsCount: Int = 0,
  val activeAnnouncementsCount: Int = 0,
  val lastCheckedLabel: String = "",
  val diagnosticMessage: String = "",
)

data class AccountDeletionRequestRecord(
  val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val userName: String = "",
  val consentAccepted: Boolean = false,
  val consentText: String = "",
  val consentAcceptedAtMillis: Long = 0L,
  val accountScope: String = "GOOGLE_CONNECTED_ACCOUNT",
  val status: AccountDeletionRequestStatus = AccountDeletionRequestStatus.COMPLETED,
  val deletedCloudAndLocal: Boolean = false,
  val adminNote: String = "",
  val processedByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  val effectiveUserLabel: String
    get() = userName.ifBlank { userEmail.substringBefore("@") }.ifBlank { userId }
}

data class DeveloperCenterUiState(
  val access: DeveloperCenterAccess = DeveloperCenterAccess(),
  val selectedSubmenu: DeveloperSubmenu = DeveloperSubmenu.DASHBOARD,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
  val adminAccounts: List<AdminAccountRecord> = emptyList(),
  val registeredUsers: List<RegisteredUserRecord> = emptyList(),
  val activityLogs: List<AdminActivityLogRecord> = emptyList(),
  val announcements: List<AppAnnouncement> = emptyList(),
  val supportTickets: List<SupportTicket> = emptyList(),
  val accountDeletionRequests: List<AccountDeletionRequestRecord> = emptyList(),
  val promoVouchers: List<PromoVoucher> = emptyList(),
  val transactions: List<PaymentTransactionRecord> = emptyList(),
  val featureFlags: FeatureFlagsConfig = FeatureFlagsConfig(),
  val maintenanceConfig: MaintenanceConfig = MaintenanceConfig(),
  val backups: List<DatabaseBackupRecord> = emptyList(),
  val versionRecord: ReleaseVersionRecord = ReleaseVersionRecord(),
  val appHealth: AppHealthStatus = AppHealthStatus(),
  val adminLookupResult: RegisteredUserRecord? = null,
  val adminLookupMessage: String? = null,
  val isSearchingAdminEmail: Boolean = false,
)
