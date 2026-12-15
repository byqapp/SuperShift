package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shift_overrides")
data class ShiftOverrideEntity(
  @PrimaryKey val dateIso: String,
  val shiftType: String,
  val note: String = "",
)

@Entity(tableName = "attendance_logs")
data class AttendanceEntity(
  @PrimaryKey val dateIso: String,
  val attended: Boolean,
  val absenceReason: String? = null,
  val startTimeMinutes: Int? = null,
  val endTimeMinutes: Int? = null,
  val breakMinutes: Int? = null,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "holidays")
data class HolidayEntity(
  @PrimaryKey val dateIso: String,
  val year: Int,
  val name: String,
  val isNational: Boolean = true,
  val isManual: Boolean = false,
  val isDeleted: Boolean = false,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateIso: String,
  val title: String,
  val message: String,
  val triggerAtMillis: Long,
  val minutesBefore: Int,
  val isEnabled: Boolean = true,
  val cloudId: String = "",
)

@Entity(tableName = "allowances")
data class AllowanceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val amount: Long,
  val paymentType: String, // MONTHLY_FIXED or PER_ATTENDANCE_DAY
  val cloudId: String = "",
)

@Entity(tableName = "custom_shift_types")
data class CustomShiftTypeEntity(
  @PrimaryKey val cloudId: String,
  val name: String,
  val code: String,
  val colorCategory: String, // PAGI, SORE, MALAM, OFF, HOLIDAY
  val startHour: Int,
  val startMinute: Int,
  val endHour: Int,
  val endMinute: Int,
  val breakMinutes: Int,
  val hoursMode: String, // AUTO_SPLIT, MANUAL, FULL_OVERTIME
  val regularHours: Double,
  val overtimeHours: Double,
  val isWorkDay: Boolean,
  val overtimeRule: String, // WORKDAY_KEMNAKER, REST_OR_HOLIDAY_KEMNAKER, NONE
  val defaultNote: String = "",
  val isEnabled: Boolean = true,
  val createdByEmail: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
  val showInPatternPicker: Boolean = true,
  val patternCycleJson: String = "[]",
  val applyShiftPremium: Boolean = false,
)

@Entity(tableName = "manual_ot_logs")
data class ManualOtLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val cloudId: String = "",
  val workDateIso: String,
  val otStartDateIso: String,
  val startTimeMinutes: Int,
  val endDateIso: String,
  val endTimeMinutes: Int,
  val breakMinutes: Int,
  val netMinutes: Int,
  val reason: String,
  val category: String,       // WORKDAY, REST_DAY, PUBLIC_HOLIDAY, COMPANY_SPECIAL
  val approvalStatus: String, // APPROVED, PENDING, REJECTED
  val manualPayAmount: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "registered_users")
data class RegisteredUserEntity(
  @PrimaryKey val uid: String,
  val email: String = "",
  val displayName: String = "",
  val userName: String = "",
  val accountStatus: String = "ACTIVE",
  val restrictionReason: String = "",
  val coinBalance: Int = 0,
  val totalCoinsEarned: Int = 0,
  val totalCoinsSpent: Int = 0,
  val donationCoinsEarned: Int = 0,
  val donationCount: Int = 0,
  val membershipTier: String = "FREE",
  val showSalaryFeatures: Boolean = true,
  val shiftPatternSystem: String = "SHIFT_4_2",
  val scheduleHorizonMonths: Int = 3,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

@Entity(tableName = "admin_accounts")
data class AdminAccountEntity(
  @PrimaryKey val uid: String,
  val email: String = "",
  val displayName: String = "",
  val role: String = "ADMIN_OPERATIONAL",
  val status: String = "ACTIVE",
  val permissionsJson: String = "[]",
  val pinHash: String = "",
  val pinSalt: String = "",
  val addedByUid: String = "",
  val addedByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
  val lastActivityAtMillis: Long = 0L,
  val revokedBeforeSec: Long = 0L,
  val permissionHistoryJson: String = "[]",
)

@Entity(tableName = "admin_activity_logs")
data class AdminActivityLogEntity(
  @PrimaryKey val id: String,
  val actorUid: String = "",
  val actorEmail: String = "",
  val actorRole: String = "NONE",
  val actionType: String = "",
  val targetUid: String = "",
  val targetEmail: String = "",
  val targetLabel: String = "",
  val summary: String = "",
  val details: String = "",
  val timestampMillis: Long = 0L,
)

@Entity(tableName = "app_announcements")
data class AppAnnouncementEntity(
  @PrimaryKey val id: String,
  val title: String = "",
  val body: String = "",
  val category: String = "INFO",
  val targetAudience: String = "ALL",
  val isActive: Boolean = true,
  val createdByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val userEmail: String = "",
  val userName: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = "BUG",
  val status: String = "OPEN",
  val adminResponse: String = "",
  val respondedByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

@Entity(tableName = "promo_vouchers")
data class PromoVoucherEntity(
  @PrimaryKey val id: String,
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

@Entity(tableName = "voucher_redemptions")
data class VoucherRedemptionEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val voucherId: String = "",
  val code: String = "",
  val bonusCoins: Int = 0,
  val redeemedAtMillis: Long = 0L,
)

@Entity(tableName = "payment_transactions")
data class PaymentTransactionEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val userEmail: String = "",
  val userName: String = "",
  val tierId: String = "",
  val tierTitle: String = "",
  val amountIdr: Long = 0L,
  val coinsGranted: Int = 0,
  val status: String = "SUCCESS",
  val paymentMethod: String = "Google Play Billing",
  val notes: String = "",
  val createdAtMillis: Long = 0L,
)

@Entity(tableName = "user_inbox_messages")
data class UserInboxEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  val senderEmail: String = "",
  val senderRole: String = "",
  val category: String = "ADMIN_MESSAGE",
  val isRead: Boolean = false,
  val createdAtMillis: Long = 0L,
)

@Entity(tableName = "database_backups")
data class DatabaseBackupEntity(
  @PrimaryKey val id: String,
  val title: String = "",
  val createdByEmail: String = "",
  val totalDocs: Int = 0,
  val collectionCountsJson: String = "{}",
  val snapshotSummary: String = "",
  val createdAtMillis: Long = 0L,
)

@Entity(tableName = "system_config")
data class SystemConfigEntity(
  @PrimaryKey val key: String,
  val payloadJson: String = "{}",
  val updatedByEmail: String = "",
  val updatedAtMillis: Long = 0L,
)

@Entity(tableName = "user_custom_shift_patterns")
data class UserCustomShiftPatternEntity(
  @PrimaryKey val id: String,
  val ownerUid: String = "",
  val version: Int = 1,
  val name: String = "",
  val schedulesJson: String = "[]",
  val cycleCount: Int = 2,
  val startDateIso: String = "",
  val isApplied: Boolean = false,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

@Entity(tableName = "account_deletion_requests")
data class AccountDeletionRequestEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val userEmail: String = "",
  val userName: String = "",
  val consentAccepted: Boolean = false,
  val consentText: String = "",
  val consentAcceptedAtMillis: Long = 0L,
  val accountScope: String = "GOOGLE_CONNECTED_ACCOUNT",
  val status: String = "COMPLETED",
  val deletedCloudAndLocal: Boolean = false,
  val adminNote: String = "",
  val processedByEmail: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)
