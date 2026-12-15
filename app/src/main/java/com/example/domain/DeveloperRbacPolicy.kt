package com.example.domain

import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.PromoVoucher
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.UserAccountStatus

/**
 * Kebijakan otorisasi RBAC murni yang menegakkan prinsip Least Privilege
 * dan menjadi Single Source of Truth untuk seluruh 28 permission granular
 * di UI, Controller, dan Repository.
 */
object DeveloperRbacPolicy {

  /** Template izin minimal (Least Privilege) untuk Admin Operasional (8 izin). */
  val DEFAULT_OPERATIONAL_PERMISSIONS: Set<AdminPermission> =
    setOf(
      AdminPermission.VIEW_DASHBOARD,
      AdminPermission.VIEW_USERS,
      AdminPermission.VIEW_USER_DETAIL,
      AdminPermission.VIEW_TICKETS,
      AdminPermission.UPDATE_TICKET_STATUS,
      AdminPermission.RESPOND_TICKETS,
      AdminPermission.VIEW_ANNOUNCEMENTS,
      AdminPermission.VIEW_APP_HEALTH,
    )

  /** Template izin operasional umum untuk Admin (23 izin; tanpa hapus user/voucher/pengumuman, disable user/voucher, download report, atau manajemen admin/owner). */
  val DEFAULT_ADMIN_PERMISSIONS: Set<AdminPermission> =
    setOf(
      AdminPermission.VIEW_DASHBOARD,
      AdminPermission.VIEW_ANALYTICS,
      AdminPermission.VIEW_USERS,
      AdminPermission.VIEW_USER_DETAIL,
      AdminPermission.CHANGE_USER_STATUS,
      AdminPermission.VIEW_COIN_BUYERS,
      AdminPermission.VIEW_USER_COIN_STATUS,
      AdminPermission.VIEW_PURCHASE_HISTORY,
      AdminPermission.VIEW_TRANSACTIONS,
      AdminPermission.VIEW_REVENUE,
      AdminPermission.VIEW_FINANCIAL_REPORTS,
      AdminPermission.VIEW_VOUCHERS,
      AdminPermission.CREATE_VOUCHERS,
      AdminPermission.EDIT_VOUCHERS,
      AdminPermission.VIEW_ANNOUNCEMENTS,
      AdminPermission.CREATE_ANNOUNCEMENTS,
      AdminPermission.EDIT_ANNOUNCEMENTS,
      AdminPermission.VIEW_TICKETS,
      AdminPermission.UPDATE_TICKET_STATUS,
      AdminPermission.RESPOND_TICKETS,
      AdminPermission.CLOSE_TICKETS,
      AdminPermission.VIEW_ACTIVITY_LOGS,
      AdminPermission.VIEW_APP_HEALTH,
    )

  fun defaultPermissionsFor(role: DevRole): Set<AdminPermission> =
    when (role) {
      DevRole.OWNER_DEVELOPER -> AdminPermission.entries.toSet()
      DevRole.ADMIN -> DEFAULT_ADMIN_PERMISSIONS
      DevRole.ADMIN_OPERATIONAL -> DEFAULT_OPERATIONAL_PERMISSIONS
      DevRole.NONE -> emptySet()
    }

  fun canOpenDeveloperCenter(access: DeveloperCenterAccess): Boolean =
    access.canAccessDeveloperCenter

  fun hasPermission(access: DeveloperCenterAccess, permission: AdminPermission): Boolean =
    when {
      access.isOwnerDeveloper -> true
      access.isActiveAdmin -> permission in access.permissions
      else -> false
    }

  fun hasAnyPermission(access: DeveloperCenterAccess, vararg permissions: AdminPermission): Boolean =
    when {
      access.isOwnerDeveloper -> true
      access.isActiveAdmin -> permissions.any { it in access.permissions }
      else -> false
    }

  fun canManageAdmins(access: DeveloperCenterAccess): Boolean = access.isOwnerDeveloper

  fun requiredPermissionsFor(submenu: DeveloperSubmenu): Set<AdminPermission> =
    when (submenu) {
      DeveloperSubmenu.DASHBOARD -> setOf(AdminPermission.VIEW_DASHBOARD)
      DeveloperSubmenu.ANALYTICS -> setOf(AdminPermission.VIEW_ANALYTICS)
      DeveloperSubmenu.USER_MANAGEMENT ->
        setOf(
          AdminPermission.VIEW_USERS,
          AdminPermission.VIEW_USER_DETAIL,
          AdminPermission.CHANGE_USER_STATUS,
          AdminPermission.DISABLE_USER,
        )
      DeveloperSubmenu.DONATIONS_COINS ->
        setOf(AdminPermission.VIEW_COIN_BUYERS, AdminPermission.VIEW_USER_COIN_STATUS)
      DeveloperSubmenu.FINANCE ->
        setOf(
          AdminPermission.VIEW_TRANSACTIONS,
          AdminPermission.VIEW_REVENUE,
          AdminPermission.VIEW_FINANCIAL_REPORTS,
          AdminPermission.VIEW_PURCHASE_HISTORY,
        )
      DeveloperSubmenu.PROMO_VOUCHERS ->
        setOf(
          AdminPermission.VIEW_VOUCHERS,
          AdminPermission.CREATE_VOUCHERS,
          AdminPermission.EDIT_VOUCHERS,
          AdminPermission.DISABLE_VOUCHERS,
        )
      DeveloperSubmenu.ANNOUNCEMENTS ->
        setOf(
          AdminPermission.VIEW_ANNOUNCEMENTS,
          AdminPermission.CREATE_ANNOUNCEMENTS,
          AdminPermission.EDIT_ANNOUNCEMENTS,
          AdminPermission.DELETE_ANNOUNCEMENTS,
        )
      DeveloperSubmenu.FEEDBACK_SUPPORT ->
        setOf(
          AdminPermission.VIEW_TICKETS,
          AdminPermission.UPDATE_TICKET_STATUS,
          AdminPermission.RESPOND_TICKETS,
          AdminPermission.CLOSE_TICKETS,
        )
      DeveloperSubmenu.ACCOUNT_DELETION_REPORTS ->
        setOf(
          AdminPermission.VIEW_USERS,
          AdminPermission.VIEW_USER_DETAIL,
          AdminPermission.DELETE_USER,
          AdminPermission.VIEW_TICKETS,
        )
      DeveloperSubmenu.FEATURE_MANAGEMENT ->
        setOf(AdminPermission.VIEW_DASHBOARD)
      DeveloperSubmenu.ACTIVITY_LOGS ->
        setOf(AdminPermission.VIEW_ACTIVITY_LOGS)
      DeveloperSubmenu.APP_HEALTH ->
        setOf(AdminPermission.VIEW_APP_HEALTH)
      DeveloperSubmenu.MAINTENANCE_MODE,
      DeveloperSubmenu.VERSION_CONTROL,
      DeveloperSubmenu.SECURITY_ACCESS,
      DeveloperSubmenu.ADMIN_MANAGEMENT,
      DeveloperSubmenu.DATABASE_BACKUP,
      DeveloperSubmenu.DEVELOPER_SETTINGS ->
        emptySet() // Strictly Owner-only
    }

  fun canAccessSubmenu(access: DeveloperCenterAccess, submenu: DeveloperSubmenu): Boolean {
    if (!canOpenDeveloperCenter(access)) return false
    if (access.isOwnerDeveloper) return true
    if (submenu.ownerOnly) return false

    if (submenu == DeveloperSubmenu.FEATURE_MANAGEMENT) {
      return access.role == DevRole.ADMIN &&
        AdminPermission.VIEW_DASHBOARD in access.permissions
    }

    val required = requiredPermissionsFor(submenu)
    return required.isEmpty() || required.any { it in access.permissions }
  }

  fun visibleSubmenus(access: DeveloperCenterAccess): List<DeveloperSubmenu> =
    DeveloperSubmenu.entries.filter { canAccessSubmenu(access, it) }

  // --- Granular Domain & Action Policies (28 Permissions + Owner-Only) ---

  fun canReadUsersCatalog(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.VIEW_USERS,
      AdminPermission.VIEW_USER_DETAIL,
      AdminPermission.VIEW_DASHBOARD,
      AdminPermission.VIEW_ANALYTICS,
      AdminPermission.VIEW_COIN_BUYERS,
      AdminPermission.VIEW_USER_COIN_STATUS,
    )

  fun canViewUserDetail(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_USER_DETAIL)

  fun canChangeUserStatus(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.CHANGE_USER_STATUS)

  fun canDisableUser(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.DISABLE_USER)

  /** Kebijakan eksplisit untuk fitur penghapusan akun pengguna (fitur belum diimplementasikan di UI Android). */
  fun canDeleteUser(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.DELETE_USER)

  fun canUpdateUserStatusTo(
    access: DeveloperCenterAccess,
    newStatus: UserAccountStatus,
  ): Boolean =
    when (newStatus) {
      UserAccountStatus.SUSPENDED -> canDisableUser(access)
      UserAccountStatus.ACTIVE,
      UserAccountStatus.RESTRICTED -> canChangeUserStatus(access)
    }

  fun canViewCoinBuyers(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_COIN_BUYERS)

  fun canViewUserCoinStatus(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_USER_COIN_STATUS)

  fun canReadFinance(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.VIEW_TRANSACTIONS,
      AdminPermission.VIEW_REVENUE,
      AdminPermission.VIEW_FINANCIAL_REPORTS,
      AdminPermission.VIEW_PURCHASE_HISTORY,
    )

  fun canViewTransactionList(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.VIEW_TRANSACTIONS,
      AdminPermission.VIEW_PURCHASE_HISTORY,
      AdminPermission.VIEW_FINANCIAL_REPORTS,
    )

  fun canViewRevenue(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.VIEW_REVENUE,
      AdminPermission.VIEW_FINANCIAL_REPORTS,
    )

  fun canViewFinancialReports(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_FINANCIAL_REPORTS)

  /** Kebijakan eksplisit untuk ekspor/unduh laporan keuangan (fitur belum diimplementasikan di UI Android). */
  fun canDownloadReports(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.DOWNLOAD_REPORTS)

  fun canReadVouchers(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.VIEW_VOUCHERS,
      AdminPermission.CREATE_VOUCHERS,
      AdminPermission.EDIT_VOUCHERS,
      AdminPermission.DISABLE_VOUCHERS,
    )

  fun canCreateVoucher(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.CREATE_VOUCHERS)

  fun canEditVoucher(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.EDIT_VOUCHERS)

  fun canDisableVoucher(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.DISABLE_VOUCHERS)

  fun canSaveVoucher(access: DeveloperCenterAccess, voucher: PromoVoucher): Boolean =
    when {
      voucher.id.isBlank() -> canCreateVoucher(access)
      !voucher.isActive -> canDisableVoucher(access)
      else -> canEditVoucher(access)
    }

  fun canViewAnnouncements(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_ANNOUNCEMENTS)

  fun canCreateAnnouncement(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.CREATE_ANNOUNCEMENTS)

  fun canEditAnnouncement(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.EDIT_ANNOUNCEMENTS)

  fun canDeleteAnnouncement(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.DELETE_ANNOUNCEMENTS)

  fun canSaveAnnouncement(access: DeveloperCenterAccess, item: AppAnnouncement): Boolean =
    if (item.id.isBlank()) canCreateAnnouncement(access) else canEditAnnouncement(access)

  fun canReadTickets(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_TICKETS)

  fun canUpdateTicketStatus(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.UPDATE_TICKET_STATUS)

  fun canRespondTickets(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.RESPOND_TICKETS)

  fun canCloseTickets(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.CLOSE_TICKETS)

  fun canReadAccountDeletionReports(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.VIEW_USERS,
      AdminPermission.VIEW_USER_DETAIL,
      AdminPermission.DELETE_USER,
      AdminPermission.VIEW_TICKETS,
    )

  fun canUpdateAccountDeletionReports(access: DeveloperCenterAccess): Boolean =
    hasAnyPermission(
      access,
      AdminPermission.DELETE_USER,
      AdminPermission.CHANGE_USER_STATUS,
      AdminPermission.UPDATE_TICKET_STATUS,
    )

  fun validateTicketUpdate(
    access: DeveloperCenterAccess,
    ticket: SupportTicket,
    newStatus: SupportTicketStatus,
    responseText: String,
  ): Result<Unit> {
    if (!canOpenDeveloperCenter(access)) {
      return Result.failure(SecurityException("Akses Developer Center ditolak."))
    }
    val cleanReply = responseText.trim()
    val statusChanged = newStatus != ticket.status
    val replyChanged = cleanReply != ticket.adminResponse.trim()

    if (statusChanged) {
      if (newStatus == SupportTicketStatus.CLOSED && !canCloseTickets(access)) {
        return Result.failure(SecurityException("Izin CLOSE_TICKETS diperlukan untuk menutup tiket."))
      }
      if (newStatus != SupportTicketStatus.CLOSED && !canUpdateTicketStatus(access)) {
        return Result.failure(SecurityException("Izin UPDATE_TICKET_STATUS diperlukan untuk mengubah status tiket."))
      }
    }

    if (replyChanged && !canRespondTickets(access)) {
      return Result.failure(SecurityException("Izin RESPOND_TICKETS diperlukan untuk membalas tiket."))
    }

    if (!statusChanged && !replyChanged) {
      val hasAnyMutation =
        canUpdateTicketStatus(access) || canRespondTickets(access) || canCloseTickets(access)
      if (!hasAnyMutation) {
        return Result.failure(SecurityException("Anda tidak memiliki izin untuk memperbarui tiket."))
      }
    }

    return Result.success(Unit)
  }

  fun canSendInboxMessage(
    access: DeveloperCenterAccess,
    category: String = "ADMIN_MESSAGE",
  ): Boolean {
    if (!canOpenDeveloperCenter(access)) return false
    return when (category.uppercase()) {
      "DONOR_APPRECIATION" -> hasPermission(access, AdminPermission.VIEW_COIN_BUYERS)
      "SUPPORT_REPLY" -> hasPermission(access, AdminPermission.RESPOND_TICKETS)
      else ->
        hasAnyPermission(
          access,
          AdminPermission.RESPOND_TICKETS,
          AdminPermission.UPDATE_TICKET_STATUS,
          AdminPermission.VIEW_USERS,
          AdminPermission.VIEW_USER_DETAIL,
          AdminPermission.VIEW_COIN_BUYERS,
        )
    }
  }

  fun canViewActivityLogs(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_ACTIVITY_LOGS)

  fun canViewAppHealth(access: DeveloperCenterAccess): Boolean =
    hasPermission(access, AdminPermission.VIEW_APP_HEALTH)

  fun canManageFeatureFlags(access: DeveloperCenterAccess): Boolean = access.isOwnerDeveloper

  fun canManageGlobalShifts(access: DeveloperCenterAccess): Boolean =
    access.isOwnerDeveloper ||
      (access.isActiveAdmin &&
        access.role == DevRole.ADMIN &&
        AdminPermission.VIEW_DASHBOARD in access.permissions)

  fun canManageMaintenance(access: DeveloperCenterAccess): Boolean = access.isOwnerDeveloper

  fun canManageVersionControl(access: DeveloperCenterAccess): Boolean = access.isOwnerDeveloper

  fun canManageBackups(access: DeveloperCenterAccess): Boolean = access.isOwnerDeveloper

  fun validateAdminMutation(
    actor: DeveloperCenterAccess,
    targetUid: String,
    targetEmail: String,
    targetRole: DevRole,
    targetPermissions: Set<AdminPermission>,
  ): Result<Unit> {
    if (!actor.isOwnerDeveloper) {
      return Result.failure(
        SecurityException("Hanya Owner Developer yang dapat mengelola akun dan hak akses Admin.")
      )
    }
    if (targetUid.isBlank()) {
      return Result.failure(IllegalArgumentException("UID akun target tidak boleh kosong."))
    }
    if (targetUid == actor.uid || targetEmail.equals(DeveloperConfig.DEVELOPER_EMAIL, ignoreCase = true)) {
      return Result.failure(
        SecurityException("Identitas Owner Developer tidak dapat diubah atau ditambahkan sebagai Admin.")
      )
    }
    if (targetRole != DevRole.ADMIN && targetRole != DevRole.ADMIN_OPERATIONAL) {
      return Result.failure(
        SecurityException("Peran yang dapat ditetapkan hanya Admin atau Admin Operasional.")
      )
    }
    if (targetPermissions.isEmpty()) {
      return Result.failure(
        IllegalArgumentException("Pilih minimal satu hak akses sebelum menyimpan akun Admin.")
      )
    }
    return Result.success(Unit)
  }
}
