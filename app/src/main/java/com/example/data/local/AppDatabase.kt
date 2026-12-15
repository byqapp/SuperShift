package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    ShiftOverrideEntity::class,
    AttendanceEntity::class,
    HolidayEntity::class,
    ReminderEntity::class,
    AllowanceEntity::class,
    CustomShiftTypeEntity::class,
    ManualOtLogEntity::class,
    RegisteredUserEntity::class,
    AdminAccountEntity::class,
    AdminActivityLogEntity::class,
    AppAnnouncementEntity::class,
    SupportTicketEntity::class,
    PromoVoucherEntity::class,
    VoucherRedemptionEntity::class,
    PaymentTransactionEntity::class,
    UserInboxEntity::class,
    DatabaseBackupEntity::class,
    SystemConfigEntity::class,
    UserCustomShiftPatternEntity::class,
    AccountDeletionRequestEntity::class,
  ],
  version = 10,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun shiftDao(): ShiftDao
  abstract fun holidayDao(): HolidayDao
  abstract fun reminderDao(): ReminderDao
  abstract fun allowanceDao(): AllowanceDao
  abstract fun customShiftTypeDao(): CustomShiftTypeDao
  abstract fun manualOtDao(): ManualOtDao
  abstract fun developerCenterDao(): DeveloperCenterDao
  abstract fun userCustomShiftPatternDao(): UserCustomShiftPatternDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `allowances` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `amount` INTEGER NOT NULL,
              `paymentType` TEXT NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `startTimeMinutes` INTEGER")
          db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `endTimeMinutes` INTEGER")
          db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `breakMinutes` INTEGER")
        }
      }

    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `allowances` ADD COLUMN `cloudId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `reminders` ADD COLUMN `cloudId` TEXT NOT NULL DEFAULT ''")
        }
      }

    private val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_shift_types` (
              `cloudId` TEXT NOT NULL PRIMARY KEY,
              `name` TEXT NOT NULL,
              `code` TEXT NOT NULL,
              `colorCategory` TEXT NOT NULL,
              `startHour` INTEGER NOT NULL,
              `startMinute` INTEGER NOT NULL,
              `endHour` INTEGER NOT NULL,
              `endMinute` INTEGER NOT NULL,
              `breakMinutes` INTEGER NOT NULL,
              `hoursMode` TEXT NOT NULL,
              `regularHours` REAL NOT NULL,
              `overtimeHours` REAL NOT NULL,
              `isWorkDay` INTEGER NOT NULL,
              `overtimeRule` TEXT NOT NULL,
              `defaultNote` TEXT NOT NULL DEFAULT '',
              `isEnabled` INTEGER NOT NULL DEFAULT 1,
              `createdByEmail` TEXT NOT NULL DEFAULT '',
              `updatedAt` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    private val MIGRATION_5_6 =
      object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `manual_ot_logs` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `cloudId` TEXT NOT NULL DEFAULT '',
              `workDateIso` TEXT NOT NULL,
              `otStartDateIso` TEXT NOT NULL,
              `startTimeMinutes` INTEGER NOT NULL,
              `endDateIso` TEXT NOT NULL,
              `endTimeMinutes` INTEGER NOT NULL,
              `breakMinutes` INTEGER NOT NULL,
              `netMinutes` INTEGER NOT NULL,
              `reason` TEXT NOT NULL,
              `category` TEXT NOT NULL,
              `approvalStatus` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    private val MIGRATION_6_7 =
      object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `registered_users` (
              `uid` TEXT NOT NULL PRIMARY KEY,
              `email` TEXT NOT NULL DEFAULT '',
              `displayName` TEXT NOT NULL DEFAULT '',
              `userName` TEXT NOT NULL DEFAULT '',
              `accountStatus` TEXT NOT NULL DEFAULT 'ACTIVE',
              `restrictionReason` TEXT NOT NULL DEFAULT '',
              `coinBalance` INTEGER NOT NULL DEFAULT 0,
              `totalCoinsEarned` INTEGER NOT NULL DEFAULT 0,
              `totalCoinsSpent` INTEGER NOT NULL DEFAULT 0,
              `donationCoinsEarned` INTEGER NOT NULL DEFAULT 0,
              `donationCount` INTEGER NOT NULL DEFAULT 0,
              `membershipTier` TEXT NOT NULL DEFAULT 'FREE',
              `showSalaryFeatures` INTEGER NOT NULL DEFAULT 1,
              `shiftPatternSystem` TEXT NOT NULL DEFAULT 'SHIFT_4_2',
              `scheduleHorizonMonths` INTEGER NOT NULL DEFAULT 3,
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `admin_accounts` (
              `uid` TEXT NOT NULL PRIMARY KEY,
              `email` TEXT NOT NULL DEFAULT '',
              `displayName` TEXT NOT NULL DEFAULT '',
              `role` TEXT NOT NULL DEFAULT 'ADMIN_OPERATIONAL',
              `status` TEXT NOT NULL DEFAULT 'ACTIVE',
              `permissionsJson` TEXT NOT NULL DEFAULT '[]',
              `pinHash` TEXT NOT NULL DEFAULT '',
              `pinSalt` TEXT NOT NULL DEFAULT '',
              `addedByUid` TEXT NOT NULL DEFAULT '',
              `addedByEmail` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0,
              `lastActivityAtMillis` INTEGER NOT NULL DEFAULT 0,
              `revokedBeforeSec` INTEGER NOT NULL DEFAULT 0,
              `permissionHistoryJson` TEXT NOT NULL DEFAULT '[]'
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `admin_activity_logs` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `actorUid` TEXT NOT NULL DEFAULT '',
              `actorEmail` TEXT NOT NULL DEFAULT '',
              `actorRole` TEXT NOT NULL DEFAULT 'NONE',
              `actionType` TEXT NOT NULL DEFAULT '',
              `targetUid` TEXT NOT NULL DEFAULT '',
              `targetEmail` TEXT NOT NULL DEFAULT '',
              `targetLabel` TEXT NOT NULL DEFAULT '',
              `summary` TEXT NOT NULL DEFAULT '',
              `details` TEXT NOT NULL DEFAULT '',
              `timestampMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `app_announcements` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `title` TEXT NOT NULL DEFAULT '',
              `body` TEXT NOT NULL DEFAULT '',
              `category` TEXT NOT NULL DEFAULT 'INFO',
              `targetAudience` TEXT NOT NULL DEFAULT 'ALL',
              `isActive` INTEGER NOT NULL DEFAULT 1,
              `createdByEmail` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `support_tickets` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `userId` TEXT NOT NULL DEFAULT '',
              `userEmail` TEXT NOT NULL DEFAULT '',
              `userName` TEXT NOT NULL DEFAULT '',
              `title` TEXT NOT NULL DEFAULT '',
              `description` TEXT NOT NULL DEFAULT '',
              `category` TEXT NOT NULL DEFAULT 'BUG',
              `status` TEXT NOT NULL DEFAULT 'OPEN',
              `adminResponse` TEXT NOT NULL DEFAULT '',
              `respondedByEmail` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `promo_vouchers` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `code` TEXT NOT NULL DEFAULT '',
              `title` TEXT NOT NULL DEFAULT '',
              `bonusCoins` INTEGER NOT NULL DEFAULT 0,
              `discountPercent` INTEGER NOT NULL DEFAULT 0,
              `validUntilIso` TEXT NOT NULL DEFAULT '',
              `maxRedemptions` INTEGER NOT NULL DEFAULT 100,
              `usedCount` INTEGER NOT NULL DEFAULT 0,
              `isActive` INTEGER NOT NULL DEFAULT 1,
              `createdByEmail` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `voucher_redemptions` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `userId` TEXT NOT NULL DEFAULT '',
              `voucherId` TEXT NOT NULL DEFAULT '',
              `code` TEXT NOT NULL DEFAULT '',
              `bonusCoins` INTEGER NOT NULL DEFAULT 0,
              `redeemedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payment_transactions` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `userId` TEXT NOT NULL DEFAULT '',
              `userEmail` TEXT NOT NULL DEFAULT '',
              `userName` TEXT NOT NULL DEFAULT '',
              `tierId` TEXT NOT NULL DEFAULT '',
              `tierTitle` TEXT NOT NULL DEFAULT '',
              `amountIdr` INTEGER NOT NULL DEFAULT 0,
              `coinsGranted` INTEGER NOT NULL DEFAULT 0,
              `status` TEXT NOT NULL DEFAULT 'SUCCESS',
              `paymentMethod` TEXT NOT NULL DEFAULT 'Google Play Billing',
              `notes` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `user_inbox_messages` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `userId` TEXT NOT NULL DEFAULT '',
              `title` TEXT NOT NULL DEFAULT '',
              `body` TEXT NOT NULL DEFAULT '',
              `senderEmail` TEXT NOT NULL DEFAULT '',
              `senderRole` TEXT NOT NULL DEFAULT '',
              `category` TEXT NOT NULL DEFAULT 'ADMIN_MESSAGE',
              `isRead` INTEGER NOT NULL DEFAULT 0,
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `database_backups` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `title` TEXT NOT NULL DEFAULT '',
              `createdByEmail` TEXT NOT NULL DEFAULT '',
              `totalDocs` INTEGER NOT NULL DEFAULT 0,
              `collectionCountsJson` TEXT NOT NULL DEFAULT '{}',
              `snapshotSummary` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `system_config` (
              `key` TEXT NOT NULL PRIMARY KEY,
              `payloadJson` TEXT NOT NULL DEFAULT '{}',
              `updatedByEmail` TEXT NOT NULL DEFAULT '',
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    private val MIGRATION_7_8 =
      object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `manual_ot_logs` ADD COLUMN `manualPayAmount` INTEGER")
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `user_custom_shift_patterns` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `ownerUid` TEXT NOT NULL DEFAULT '',
              `version` INTEGER NOT NULL DEFAULT 1,
              `name` TEXT NOT NULL DEFAULT '',
              `schedulesJson` TEXT NOT NULL DEFAULT '[]',
              `cycleCount` INTEGER NOT NULL DEFAULT 2,
              `startDateIso` TEXT NOT NULL DEFAULT '',
              `isApplied` INTEGER NOT NULL DEFAULT 0,
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    private val MIGRATION_8_9 =
      object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `custom_shift_types` ADD COLUMN `showInPatternPicker` INTEGER NOT NULL DEFAULT 1")
          db.execSQL("ALTER TABLE `custom_shift_types` ADD COLUMN `patternCycleJson` TEXT NOT NULL DEFAULT '[]'")
          db.execSQL("ALTER TABLE `custom_shift_types` ADD COLUMN `applyShiftPremium` INTEGER NOT NULL DEFAULT 0")
        }
      }

    private val MIGRATION_9_10 =
      object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `account_deletion_requests` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `userId` TEXT NOT NULL DEFAULT '',
              `userEmail` TEXT NOT NULL DEFAULT '',
              `userName` TEXT NOT NULL DEFAULT '',
              `consentAccepted` INTEGER NOT NULL DEFAULT 0,
              `consentText` TEXT NOT NULL DEFAULT '',
              `consentAcceptedAtMillis` INTEGER NOT NULL DEFAULT 0,
              `accountScope` TEXT NOT NULL DEFAULT 'GOOGLE_CONNECTED_ACCOUNT',
              `status` TEXT NOT NULL DEFAULT 'COMPLETED',
              `deletedCloudAndLocal` INTEGER NOT NULL DEFAULT 0,
              `adminNote` TEXT NOT NULL DEFAULT '',
              `processedByEmail` TEXT NOT NULL DEFAULT '',
              `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
              `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): AppDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "shiftkarya_db",
              )
              .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
  }
}
