package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountDeletionRequestEntity
import com.example.data.local.AdminAccountEntity
import com.example.data.local.AdminActivityLogEntity
import com.example.data.local.AppAnnouncementEntity
import com.example.data.local.DatabaseBackupEntity
import com.example.data.local.DeveloperCenterDao
import com.example.data.local.PaymentTransactionEntity
import com.example.data.local.PromoVoucherEntity
import com.example.data.local.RegisteredUserEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.SystemConfigEntity
import com.example.data.local.UserInboxEntity
import com.example.data.local.VoucherRedemptionEntity
import com.example.data.model.AccountDeletionRequestRecord
import com.example.data.model.AccountDeletionRequestStatus
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperConfig
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.UserAccountStatus
import com.example.data.remote.DeveloperCenterRepository
import com.example.domain.DeveloperRbacPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verification for immutable Owner security lock (`byqapp@gmail.com`),
 * automatic Google Sign-In role isolation, and fail-closed RBAC guardrails
 * in [DeveloperCenterRepository].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalDeveloperCenterSecurityTest {

  private class InMemoryDeveloperCenterDao : DeveloperCenterDao {
    private val users = MutableStateFlow<List<RegisteredUserEntity>>(emptyList())
    private val admins = MutableStateFlow<List<AdminAccountEntity>>(emptyList())
    private val logs = MutableStateFlow<List<AdminActivityLogEntity>>(emptyList())
    private val announcements = MutableStateFlow<List<AppAnnouncementEntity>>(emptyList())
    private val tickets = MutableStateFlow<List<SupportTicketEntity>>(emptyList())
    private val vouchers = MutableStateFlow<List<PromoVoucherEntity>>(emptyList())
    private val redemptions = mutableListOf<VoucherRedemptionEntity>()
    private val transactions = MutableStateFlow<List<PaymentTransactionEntity>>(emptyList())
    private val inbox = MutableStateFlow<List<UserInboxEntity>>(emptyList())
    private val backups = MutableStateFlow<List<DatabaseBackupEntity>>(emptyList())
    private val configs = MutableStateFlow<List<SystemConfigEntity>>(emptyList())
    private val deletionRequests = MutableStateFlow<List<AccountDeletionRequestEntity>>(emptyList())

    override fun observeRegisteredUsers(): Flow<List<RegisteredUserEntity>> = users
    override suspend fun getRegisteredUsersOnce(): List<RegisteredUserEntity> = users.value
    override suspend fun getRegisteredUserByUid(uid: String): RegisteredUserEntity? =
      users.value.firstOrNull { it.uid == uid }
    override suspend fun findRegisteredUserByEmail(email: String): RegisteredUserEntity? =
      users.value.firstOrNull { it.email.equals(email, ignoreCase = true) }
    override suspend fun upsertRegisteredUser(user: RegisteredUserEntity) {
      users.value = users.value.filterNot { it.uid == user.uid } + user
    }
    override suspend fun updateUserStatus(uid: String, status: String, reason: String, updatedAt: Long) {
      users.value = users.value.map {
        if (it.uid == uid) it.copy(accountStatus = status, restrictionReason = reason, updatedAtMillis = updatedAt)
        else it
      }
    }
    override suspend fun deleteRegisteredUser(uid: String) {
      users.value = users.value.filterNot { it.uid == uid }
    }

    override fun observeAdminAccounts(): Flow<List<AdminAccountEntity>> = admins
    override suspend fun getAdminAccountsOnce(): List<AdminAccountEntity> = admins.value
    override suspend fun getAdminByUid(uid: String): AdminAccountEntity? =
      admins.value.firstOrNull { it.uid == uid }
    override suspend fun findAdminByEmail(email: String): AdminAccountEntity? =
      admins.value.firstOrNull { it.email.equals(email, ignoreCase = true) }
    override suspend fun upsertAdminAccount(admin: AdminAccountEntity) {
      admins.value = admins.value.filterNot { it.uid == admin.uid } + admin
    }
    override suspend fun deleteAdminByUid(uid: String) {
      admins.value = admins.value.filterNot { it.uid == uid }
    }

    override fun observeActivityLogs(): Flow<List<AdminActivityLogEntity>> = logs
    override suspend fun getActivityLogsOnce(): List<AdminActivityLogEntity> = logs.value
    override suspend fun insertActivityLog(log: AdminActivityLogEntity) {
      logs.value = listOf(log) + logs.value
    }

    override fun observeAnnouncements(): Flow<List<AppAnnouncementEntity>> = announcements
    override fun observeActiveAnnouncements(): Flow<List<AppAnnouncementEntity>> =
      announcements.map { list -> list.filter { it.isActive } }
    override suspend fun getAnnouncementsOnce(): List<AppAnnouncementEntity> = announcements.value
    override suspend fun upsertAnnouncement(item: AppAnnouncementEntity) {
      announcements.value = announcements.value.filterNot { it.id == item.id } + item
    }
    override suspend fun deleteAnnouncementById(id: String) {
      announcements.value = announcements.value.filterNot { it.id == id }
    }

    override fun observeAllTickets(): Flow<List<SupportTicketEntity>> = tickets
    override fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>> =
      tickets.map { list -> list.filter { it.userId == userId } }
    override suspend fun getTicketsOnce(): List<SupportTicketEntity> = tickets.value
    override suspend fun upsertTicket(ticket: SupportTicketEntity) {
      tickets.value = tickets.value.filterNot { it.id == ticket.id } + ticket
    }

    override fun observeVouchers(): Flow<List<PromoVoucherEntity>> = vouchers
    override suspend fun getVouchersOnce(): List<PromoVoucherEntity> = vouchers.value
    override suspend fun getVoucherByCode(code: String): PromoVoucherEntity? =
      vouchers.value.firstOrNull { it.code.equals(code, ignoreCase = true) }
    override suspend fun upsertVoucher(voucher: PromoVoucherEntity) {
      vouchers.value = vouchers.value.filterNot { it.id == voucher.id } + voucher
    }
    override suspend fun getVoucherRedemption(userId: String, voucherId: String): VoucherRedemptionEntity? =
      redemptions.firstOrNull { it.userId == userId && it.voucherId == voucherId }
    override suspend fun insertVoucherRedemption(redemption: VoucherRedemptionEntity) {
      redemptions.add(redemption)
    }

    override fun observeTransactions(): Flow<List<PaymentTransactionEntity>> = transactions
    override suspend fun getTransactionsOnce(): List<PaymentTransactionEntity> = transactions.value
    override suspend fun insertTransaction(tx: PaymentTransactionEntity) {
      transactions.value = listOf(tx) + transactions.value
    }

    override fun observeUserInbox(userId: String): Flow<List<UserInboxEntity>> =
      inbox.map { list -> list.filter { it.userId == userId } }
    override suspend fun insertInboxMessage(msg: UserInboxEntity) {
      inbox.value = listOf(msg) + inbox.value
    }
    override suspend fun markInboxMessageRead(messageId: String) {
      inbox.value = inbox.value.map { if (it.id == messageId) it.copy(isRead = true) else it }
    }
    override suspend fun deleteInboxMessage(messageId: String) {
      inbox.value = inbox.value.filterNot { it.id == messageId }
    }

    override fun observeBackups(): Flow<List<DatabaseBackupEntity>> = backups
    override suspend fun getBackupsOnce(): List<DatabaseBackupEntity> = backups.value
    override suspend fun insertBackup(backup: DatabaseBackupEntity) {
      backups.value = listOf(backup) + backups.value
    }

    override fun observeAllSystemConfigs(): Flow<List<SystemConfigEntity>> = configs
    override suspend fun getSystemConfigOnce(key: String): SystemConfigEntity? =
      configs.value.firstOrNull { it.key == key }
    override suspend fun upsertSystemConfig(config: SystemConfigEntity) {
      configs.value = configs.value.filterNot { it.key == config.key } + config
    }

    override fun observeAccountDeletionRequests(): Flow<List<AccountDeletionRequestEntity>> = deletionRequests
    override suspend fun getAccountDeletionRequestsOnce(): List<AccountDeletionRequestEntity> = deletionRequests.value
    override suspend fun upsertAccountDeletionRequest(item: AccountDeletionRequestEntity) {
      deletionRequests.value = listOf(item) + deletionRequests.value.filterNot { it.id == item.id }
    }
  }

  private fun verifiedOwnerAccess() =
    DeveloperCenterAccess(
      uid = "owner-byqapp-uid",
      email = DeveloperConfig.DEVELOPER_EMAIL,
      displayName = DeveloperConfig.OWNER_DISPLAY_NAME,
      emailVerified = true,
      role = DevRole.OWNER_DEVELOPER,
      adminStatus = AdminAccountStatus.ACTIVE,
      permissions = AdminPermission.entries.toSet(),
      customClaimsVerified = true,
      claimsRoleRaw = DevRole.OWNER_DEVELOPER.name,
      authTimeSec = 1_750_000_000L,
      ownerConfigUid = "owner-byqapp-uid",
      ownerConfigEmail = DeveloperConfig.DEVELOPER_EMAIL,
    )

  @Test
  fun ownerConfig_isLockedPermanentlyToByqappAndRejectsOldEmail() {
    assertEquals("byqapp@gmail.com", DeveloperConfig.DEVELOPER_EMAIL)
    assertTrue(DeveloperConfig.isOwnerEmail("BYQAPP@gmail.com "))
    assertFalse(DeveloperConfig.isOwnerEmail("rezki.dp08@gmail.com"))
    assertFalse(DeveloperConfig.isOwnerEmail("other@gmail.com"))
  }

  @Test
  fun developerCenterRepository_protectsImmutableOwnerFromAnyMutation() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dao = InMemoryDeveloperCenterDao()
    val repo = DeveloperCenterRepository(context, dao)
    val owner = verifiedOwnerAccess()

    // Cannot register Owner email as an Admin
    val addOwnerRes =
      repo.addAdminAccount(
        actor = owner,
        targetUser = RegisteredUserRecord(uid = "x", email = "byqapp@gmail.com", displayName = "Spoof"),
        role = DevRole.ADMIN,
        permissions = setOf(AdminPermission.VIEW_DASHBOARD),
      )
    assertTrue(addOwnerRes.isFailure)

    // Cannot suspend or modify Owner user status
    val suspendOwnerRes =
      repo.updateUserAccountStatus(
        actor = owner,
        targetUser = RegisteredUserRecord(uid = "owner-byqapp-uid", email = DeveloperConfig.DEVELOPER_EMAIL),
        status = UserAccountStatus.SUSPENDED,
        reason = "Attack",
      )
    assertTrue(suspendOwnerRes.isFailure)

    // Cannot disable or revoke Owner UID via admin mutations
    val ownerAsFakeAdmin =
      AdminAccountRecord(
        uid = "owner-byqapp-uid",
        email = DeveloperConfig.DEVELOPER_EMAIL,
        role = DevRole.OWNER_DEVELOPER,
      )
    assertTrue(repo.setAdminStatus(owner, ownerAsFakeAdmin, AdminAccountStatus.DISABLED).isFailure)
    assertTrue(repo.revokeAdminAccess(owner, ownerAsFakeAdmin).isFailure)
    assertTrue(
      repo.updateAdminRoleAndPermissions(
        owner,
        ownerAsFakeAdmin,
        DevRole.ADMIN_OPERATIONAL,
        setOf(AdminPermission.VIEW_DASHBOARD),
      ).isFailure
    )
  }

  @Test
  fun developerCenterRepository_enforcesRbacBeforeFirestoreAccess() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dao = InMemoryDeveloperCenterDao()
    val repo = DeveloperCenterRepository(context, dao)

    // Non-owner cannot add Admin
    val nonOwnerAdmin =
      DeveloperCenterAccess(
        uid = "adm-1",
        email = "ops@supershift.app",
        displayName = "Ops",
        emailVerified = true,
        role = DevRole.ADMIN_OPERATIONAL,
        adminStatus = AdminAccountStatus.ACTIVE,
        permissions = DeveloperRbacPolicy.DEFAULT_OPERATIONAL_PERMISSIONS,
        customClaimsVerified = true,
      )
    val addRes =
      repo.addAdminAccount(
        actor = nonOwnerAdmin,
        targetUser = RegisteredUserRecord(uid = "adm-2", email = "ops2@supershift.app", displayName = "Ops 2"),
        role = DevRole.ADMIN_OPERATIONAL,
        permissions = DeveloperRbacPolicy.DEFAULT_OPERATIONAL_PERMISSIONS,
      )
    assertTrue(addRes.exceptionOrNull() is SecurityException)

    // Admin with only VIEW_TICKETS cannot close tickets
    val limitedAdmin =
      DeveloperCenterAccess(
        uid = "adm-1",
        email = "ops@supershift.app",
        displayName = "Ops",
        emailVerified = true,
        role = DevRole.ADMIN_OPERATIONAL,
        adminStatus = AdminAccountStatus.ACTIVE,
        permissions = setOf(AdminPermission.VIEW_TICKETS),
        customClaimsVerified = true,
      )
    val closeRes =
      repo.updateSupportTicket(
        actor = limitedAdmin,
        ticket = SupportTicket(id = "t-1", userId = "u-1", title = "Help", status = SupportTicketStatus.OPEN),
        newStatus = SupportTicketStatus.CLOSED,
        responseText = "",
      )
    assertTrue(closeRes.exceptionOrNull() is SecurityException)
  }

  @Test
  fun accountDeletionRequest_enforcesConsentChecklistAndReportRbac() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dao = InMemoryDeveloperCenterDao()
    val repo = DeveloperCenterRepository(context, dao)

    // Unauthenticated user cannot submit deletion request
    val unauthRes =
      repo.submitAccountDeletionRequest(
        userId = "",
        userEmail = "budi@gmail.com",
        userName = "Budi",
        consentAccepted = true,
        consentText = "Saya setuju menghapus akun Google yang terhubung di aplikasi ini.",
      )
    assertTrue(unauthRes.exceptionOrNull() is SecurityException)

    // Missing consent checklist acceptance is rejected
    val uncheckedConsentRes =
      repo.submitAccountDeletionRequest(
        userId = "uid-budi",
        userEmail = "budi@gmail.com",
        userName = "Budi",
        consentAccepted = false,
        consentText = "Saya setuju menghapus akun Google yang terhubung di aplikasi ini.",
      )
    assertTrue(uncheckedConsentRes.exceptionOrNull() is IllegalArgumentException)

    // Short / invalid consent statement is rejected
    val invalidConsentTextRes =
      repo.submitAccountDeletionRequest(
        userId = "uid-budi",
        userEmail = "budi@gmail.com",
        userName = "Budi",
        consentAccepted = true,
        consentText = "ok",
      )
    assertTrue(invalidConsentTextRes.exceptionOrNull() is IllegalArgumentException)

    // Admin without VIEW_USERS/VIEW_TICKETS/DELETE_USER cannot read or review deletion reports
    val limitedAdmin =
      DeveloperCenterAccess(
        uid = "adm-limited",
        email = "viewer@supershift.app",
        displayName = "Viewer",
        emailVerified = true,
        role = DevRole.ADMIN_OPERATIONAL,
        adminStatus = AdminAccountStatus.ACTIVE,
        permissions = setOf(AdminPermission.VIEW_DASHBOARD),
        customClaimsVerified = true,
      )
    val fetchRes = repo.fetchAccountDeletionRequests(limitedAdmin)
    assertTrue(fetchRes.exceptionOrNull() is SecurityException)

    val updateRes =
      repo.updateAccountDeletionRequestStatus(
        actor = limitedAdmin,
        request =
          AccountDeletionRequestRecord(
            id = "del-1",
            userId = "uid-budi",
            userEmail = "budi@gmail.com",
            consentAccepted = true,
            consentText = "Saya setuju menghapus akun Google yang terhubung di aplikasi ini.",
          ),
        newStatus = AccountDeletionRequestStatus.REVIEWED,
        adminNote = "Diverifikasi",
      )
    assertTrue(updateRes.exceptionOrNull() is SecurityException)
  }
}
