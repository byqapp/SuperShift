package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftDao {
  @Query("SELECT * FROM shift_overrides")
  fun observeAllOverrides(): Flow<List<ShiftOverrideEntity>>

  @Query("SELECT * FROM shift_overrides")
  suspend fun getAllOverridesOnce(): List<ShiftOverrideEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOverride(overrideEntity: ShiftOverrideEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOverrides(overrides: List<ShiftOverrideEntity>)

  @Query("DELETE FROM shift_overrides WHERE dateIso = :dateIso")
  suspend fun deleteOverride(dateIso: String)

  @Query("DELETE FROM shift_overrides")
  suspend fun clearAllOverrides()

  @Query("SELECT * FROM attendance_logs")
  fun observeAllAttendance(): Flow<List<AttendanceEntity>>

  @Query("SELECT * FROM attendance_logs")
  suspend fun getAllAttendanceOnce(): List<AttendanceEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAttendance(attendance: AttendanceEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAttendances(attendances: List<AttendanceEntity>)

  @Query("DELETE FROM attendance_logs WHERE dateIso = :dateIso")
  suspend fun deleteAttendance(dateIso: String)

  @Query("DELETE FROM attendance_logs")
  suspend fun clearAllAttendance()
}

@Dao
interface HolidayDao {
  @Query("SELECT * FROM holidays WHERE isDeleted = 0 ORDER BY dateIso ASC")
  fun observeActiveHolidays(): Flow<List<HolidayEntity>>

  @Query("SELECT * FROM holidays WHERE isDeleted = 0 ORDER BY dateIso ASC")
  suspend fun getActiveHolidaysOnce(): List<HolidayEntity>

  @Query("SELECT * FROM holidays WHERE year = :year")
  suspend fun getHolidaysForYearIncludingDeleted(year: Int): List<HolidayEntity>

  @Query("SELECT * FROM holidays WHERE isManual = 1 OR isDeleted = 1")
  suspend fun getCustomOrDeletedHolidaysOnce(): List<HolidayEntity>

  @Query("SELECT COUNT(*) FROM holidays WHERE year = :year AND isDeleted = 0")
  suspend fun countActiveHolidaysForYear(year: Int): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHolidays(holidays: List<HolidayEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHoliday(holiday: HolidayEntity)

  @Query("DELETE FROM holidays WHERE dateIso = :dateIso AND isManual = 1")
  suspend fun hardDeleteManualHoliday(dateIso: String)

  @Query("UPDATE holidays SET isDeleted = 1 WHERE dateIso = :dateIso")
  suspend fun softDeleteHoliday(dateIso: String)

  @Query("DELETE FROM holidays")
  suspend fun clearAllHolidays()
}

@Dao
interface ReminderDao {
  @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
  fun observeAllReminders(): Flow<List<ReminderEntity>>

  @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
  suspend fun getAllRemindersOnce(): List<ReminderEntity>

  @Query("SELECT * FROM reminders WHERE isEnabled = 1")
  suspend fun getEnabledRemindersOnce(): List<ReminderEntity>

  @Query("SELECT * FROM reminders WHERE dateIso = :dateIso LIMIT 1")
  suspend fun getReminderByDate(dateIso: String): ReminderEntity?

  @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
  suspend fun getReminderById(id: Long): ReminderEntity?

  @Query("SELECT * FROM reminders WHERE cloudId = :cloudId LIMIT 1")
  suspend fun getReminderByCloudId(cloudId: String): ReminderEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReminder(reminder: ReminderEntity): Long

  @Query("UPDATE reminders SET isEnabled = :enabled WHERE id = :id")
  suspend fun setReminderEnabled(id: Long, enabled: Boolean)

  @Query("DELETE FROM reminders WHERE id = :id")
  suspend fun deleteReminder(id: Long)

  @Query("DELETE FROM reminders WHERE cloudId = :cloudId")
  suspend fun deleteReminderByCloudId(cloudId: String)

  @Query("DELETE FROM reminders WHERE dateIso = :dateIso")
  suspend fun deleteReminderByDate(dateIso: String)

  @Query("DELETE FROM reminders")
  suspend fun clearAllReminders()
}

@Dao
interface AllowanceDao {
  @Query("SELECT * FROM allowances ORDER BY id ASC")
  fun observeAllAllowances(): Flow<List<AllowanceEntity>>

  @Query("SELECT * FROM allowances ORDER BY id ASC")
  suspend fun getAllAllowancesOnce(): List<AllowanceEntity>

  @Query("SELECT * FROM allowances WHERE id = :id LIMIT 1")
  suspend fun getAllowanceById(id: Long): AllowanceEntity?

  @Query("SELECT * FROM allowances WHERE cloudId = :cloudId LIMIT 1")
  suspend fun getAllowanceByCloudId(cloudId: String): AllowanceEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAllowance(allowance: AllowanceEntity): Long

  @Query("DELETE FROM allowances WHERE id = :id")
  suspend fun deleteAllowance(id: Long)

  @Query("DELETE FROM allowances WHERE cloudId = :cloudId")
  suspend fun deleteAllowanceByCloudId(cloudId: String)

  @Query("DELETE FROM allowances")
  suspend fun clearAllAllowances()
}

@Dao
interface CustomShiftTypeDao {
  @Query("SELECT * FROM custom_shift_types ORDER BY updatedAt DESC")
  fun observeAllCustomShiftTypes(): Flow<List<CustomShiftTypeEntity>>

  @Query("SELECT * FROM custom_shift_types WHERE isEnabled = 1 ORDER BY updatedAt DESC")
  fun observeEnabledCustomShiftTypes(): Flow<List<CustomShiftTypeEntity>>

  @Query("SELECT * FROM custom_shift_types ORDER BY updatedAt DESC")
  suspend fun getAllCustomShiftTypesOnce(): List<CustomShiftTypeEntity>

  @Query("SELECT * FROM custom_shift_types WHERE cloudId = :cloudId LIMIT 1")
  suspend fun getByCloudId(cloudId: String): CustomShiftTypeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomShiftType(shift: CustomShiftTypeEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomShiftTypes(shifts: List<CustomShiftTypeEntity>)

  @Query("DELETE FROM custom_shift_types WHERE cloudId = :cloudId")
  suspend fun deleteByCloudId(cloudId: String)

  @Query("DELETE FROM custom_shift_types")
  suspend fun clearAll()
}

@Dao
interface ManualOtDao {
  @Query("SELECT * FROM manual_ot_logs ORDER BY workDateIso ASC, otStartDateIso ASC, startTimeMinutes ASC, id ASC")
  fun observeAllManualOts(): Flow<List<ManualOtLogEntity>>

  @Query("SELECT * FROM manual_ot_logs ORDER BY workDateIso ASC, otStartDateIso ASC, startTimeMinutes ASC, id ASC")
  suspend fun getAllManualOtsOnce(): List<ManualOtLogEntity>

  @Query("SELECT * FROM manual_ot_logs WHERE workDateIso = :workDateIso ORDER BY otStartDateIso ASC, startTimeMinutes ASC, id ASC")
  suspend fun getManualOtsForWorkDate(workDateIso: String): List<ManualOtLogEntity>

  @Query("SELECT * FROM manual_ot_logs WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): ManualOtLogEntity?

  @Query("SELECT * FROM manual_ot_logs WHERE cloudId = :cloudId LIMIT 1")
  suspend fun getByCloudId(cloudId: String): ManualOtLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertManualOt(item: ManualOtLogEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertManualOts(items: List<ManualOtLogEntity>)

  @Query("DELETE FROM manual_ot_logs WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM manual_ot_logs WHERE cloudId = :cloudId")
  suspend fun deleteByCloudId(cloudId: String)

  @Query("DELETE FROM manual_ot_logs")
  suspend fun clearAll()
}

@Dao
interface DeveloperCenterDao {
  // --- Registered Users ---
  @Query("SELECT * FROM registered_users ORDER BY updatedAtMillis DESC")
  fun observeRegisteredUsers(): Flow<List<RegisteredUserEntity>>

  @Query("SELECT * FROM registered_users ORDER BY updatedAtMillis DESC")
  suspend fun getRegisteredUsersOnce(): List<RegisteredUserEntity>

  @Query("SELECT * FROM registered_users WHERE uid = :uid LIMIT 1")
  suspend fun getRegisteredUserByUid(uid: String): RegisteredUserEntity?

  @Query("SELECT * FROM registered_users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
  suspend fun findRegisteredUserByEmail(email: String): RegisteredUserEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRegisteredUser(user: RegisteredUserEntity)

  @Query("UPDATE registered_users SET accountStatus = :status, restrictionReason = :reason, updatedAtMillis = :updatedAt WHERE uid = :uid")
  suspend fun updateUserStatus(uid: String, status: String, reason: String, updatedAt: Long)

  @Query("DELETE FROM registered_users WHERE uid = :uid")
  suspend fun deleteRegisteredUser(uid: String)

  // --- Admin Accounts ---
  @Query("SELECT * FROM admin_accounts ORDER BY updatedAtMillis DESC")
  fun observeAdminAccounts(): Flow<List<AdminAccountEntity>>

  @Query("SELECT * FROM admin_accounts ORDER BY updatedAtMillis DESC")
  suspend fun getAdminAccountsOnce(): List<AdminAccountEntity>

  @Query("SELECT * FROM admin_accounts WHERE uid = :uid LIMIT 1")
  suspend fun getAdminByUid(uid: String): AdminAccountEntity?

  @Query("SELECT * FROM admin_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
  suspend fun findAdminByEmail(email: String): AdminAccountEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAdminAccount(admin: AdminAccountEntity)

  @Query("DELETE FROM admin_accounts WHERE uid = :uid")
  suspend fun deleteAdminByUid(uid: String)

  // --- Activity Logs ---
  @Query("SELECT * FROM admin_activity_logs ORDER BY timestampMillis DESC LIMIT 200")
  fun observeActivityLogs(): Flow<List<AdminActivityLogEntity>>

  @Query("SELECT * FROM admin_activity_logs ORDER BY timestampMillis DESC")
  suspend fun getActivityLogsOnce(): List<AdminActivityLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertActivityLog(log: AdminActivityLogEntity)

  // --- Announcements ---
  @Query("SELECT * FROM app_announcements ORDER BY updatedAtMillis DESC")
  fun observeAnnouncements(): Flow<List<AppAnnouncementEntity>>

  @Query("SELECT * FROM app_announcements WHERE isActive = 1 ORDER BY updatedAtMillis DESC")
  fun observeActiveAnnouncements(): Flow<List<AppAnnouncementEntity>>

  @Query("SELECT * FROM app_announcements ORDER BY updatedAtMillis DESC")
  suspend fun getAnnouncementsOnce(): List<AppAnnouncementEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAnnouncement(item: AppAnnouncementEntity)

  @Query("DELETE FROM app_announcements WHERE id = :id")
  suspend fun deleteAnnouncementById(id: String)

  // --- Support Tickets ---
  @Query("SELECT * FROM support_tickets ORDER BY updatedAtMillis DESC")
  fun observeAllTickets(): Flow<List<SupportTicketEntity>>

  @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY updatedAtMillis DESC")
  fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>>

  @Query("SELECT * FROM support_tickets ORDER BY updatedAtMillis DESC")
  suspend fun getTicketsOnce(): List<SupportTicketEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTicket(ticket: SupportTicketEntity)

  // --- Promo Vouchers & Redemptions ---
  @Query("SELECT * FROM promo_vouchers ORDER BY createdAtMillis DESC")
  fun observeVouchers(): Flow<List<PromoVoucherEntity>>

  @Query("SELECT * FROM promo_vouchers ORDER BY createdAtMillis DESC")
  suspend fun getVouchersOnce(): List<PromoVoucherEntity>

  @Query("SELECT * FROM promo_vouchers WHERE UPPER(code) = UPPER(:code) LIMIT 1")
  suspend fun getVoucherByCode(code: String): PromoVoucherEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertVoucher(voucher: PromoVoucherEntity)

  @Query("SELECT * FROM voucher_redemptions WHERE userId = :userId AND voucherId = :voucherId LIMIT 1")
  suspend fun getVoucherRedemption(userId: String, voucherId: String): VoucherRedemptionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVoucherRedemption(redemption: VoucherRedemptionEntity)

  // --- Payment Transactions ---
  @Query("SELECT * FROM payment_transactions ORDER BY createdAtMillis DESC")
  fun observeTransactions(): Flow<List<PaymentTransactionEntity>>

  @Query("SELECT * FROM payment_transactions ORDER BY createdAtMillis DESC")
  suspend fun getTransactionsOnce(): List<PaymentTransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(tx: PaymentTransactionEntity)

  // --- User Inbox ---
  @Query("SELECT * FROM user_inbox_messages WHERE userId = :userId ORDER BY createdAtMillis DESC")
  fun observeUserInbox(userId: String): Flow<List<UserInboxEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertInboxMessage(msg: UserInboxEntity)

  @Query("UPDATE user_inbox_messages SET isRead = 1 WHERE id = :messageId")
  suspend fun markInboxMessageRead(messageId: String)

  @Query("DELETE FROM user_inbox_messages WHERE id = :messageId")
  suspend fun deleteInboxMessage(messageId: String)

  // --- Backups ---
  @Query("SELECT * FROM database_backups ORDER BY createdAtMillis DESC")
  fun observeBackups(): Flow<List<DatabaseBackupEntity>>

  @Query("SELECT * FROM database_backups ORDER BY createdAtMillis DESC")
  suspend fun getBackupsOnce(): List<DatabaseBackupEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBackup(backup: DatabaseBackupEntity)

  // --- System Config ---
  @Query("SELECT * FROM system_config")
  fun observeAllSystemConfigs(): Flow<List<SystemConfigEntity>>

  @Query("SELECT * FROM system_config WHERE key = :key LIMIT 1")
  suspend fun getSystemConfigOnce(key: String): SystemConfigEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSystemConfig(config: SystemConfigEntity)

  // --- Account Deletion Requests ---
  @Query("SELECT * FROM account_deletion_requests ORDER BY createdAtMillis DESC")
  fun observeAccountDeletionRequests(): Flow<List<AccountDeletionRequestEntity>>

  @Query("SELECT * FROM account_deletion_requests ORDER BY createdAtMillis DESC")
  suspend fun getAccountDeletionRequestsOnce(): List<AccountDeletionRequestEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccountDeletionRequest(item: AccountDeletionRequestEntity)
}

@Dao
interface UserCustomShiftPatternDao {
  @Query("SELECT * FROM user_custom_shift_patterns ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<UserCustomShiftPatternEntity>>

  @Query("SELECT * FROM user_custom_shift_patterns WHERE ownerUid = :ownerUid ORDER BY startDateIso ASC, updatedAtMillis DESC")
  fun observeByOwner(ownerUid: String): Flow<List<UserCustomShiftPatternEntity>>

  @Query("SELECT * FROM user_custom_shift_patterns ORDER BY startDateIso ASC, updatedAtMillis DESC")
  suspend fun getAllOnce(): List<UserCustomShiftPatternEntity>

  @Query("SELECT * FROM user_custom_shift_patterns WHERE ownerUid = :ownerUid ORDER BY startDateIso ASC, updatedAtMillis DESC")
  suspend fun getByOwnerOnce(ownerUid: String): List<UserCustomShiftPatternEntity>

  @Query("SELECT * FROM user_custom_shift_patterns WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): UserCustomShiftPatternEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: UserCustomShiftPatternEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<UserCustomShiftPatternEntity>)

  @Query("DELETE FROM user_custom_shift_patterns WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM user_custom_shift_patterns")
  suspend fun clearAll()
}
