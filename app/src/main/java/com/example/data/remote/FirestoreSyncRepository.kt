package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.auth.AuthenticatedUser
import com.example.data.local.AllowanceDao
import com.example.data.local.AllowanceEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomShiftTypeDao
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtDao
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.ShiftDao
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserCustomShiftPatternDao
import com.example.data.local.UserCustomShiftPatternEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DeveloperStatsSummary
import com.example.data.model.MembershipTier
import com.example.data.model.OtLegalBasis
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtWageComponentMode
import com.example.data.model.ScheduleHorizon
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserAccountStatus
import com.example.data.model.WorkTimePattern
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class CloudSyncStatus {
  SYNCED,
  SYNCING,
  OFFLINE,
  ERROR,
}

/**
 * Bidirectional Cloud Firestore synchronization repository for authenticated users.
 * Always connects to the provisioned named Firestore database ID (`@string/firestore_database_id`)
 * and enforces strict per-user data isolation on account switching.
 */
class FirestoreSyncRepository(
  private val appContext: Context,
  private val shiftDao: ShiftDao,
  private val holidayDao: HolidayDao,
  private val reminderDao: ReminderDao,
  private val allowanceDao: AllowanceDao,
  private val prefsRepository: UserPreferencesRepository,
  private val customShiftTypeDao: CustomShiftTypeDao? = null,
  private val manualOtDao: ManualOtDao? = null,
  private val userCustomShiftPatternDao: UserCustomShiftPatternDao? = null,
) {
  private val firestore: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
  }

  private val _syncStatus = MutableStateFlow(CloudSyncStatus.SYNCED)
  val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var listenerJob: Job? = null
  private var customShiftsListener: ListenerRegistration? = null
  private var activeUserId: String? = null
  private var activeUserEmail: String = ""

  private fun activeUidOrNull(): String? =
    Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: activeUserId

  suspend fun startSyncForUser(
    user: AuthenticatedUser,
    onCustomShiftsChanged: (suspend (List<CustomShiftTypeEntity>) -> Unit)? = null,
  ): Result<Unit> {
    if (user.uid.isBlank()) return Result.success(Unit)
    activeUserId = user.uid
    activeUserEmail = user.email
    _syncStatus.value = CloudSyncStatus.SYNCING

    return try {
      val previousOwnerUid = prefsRepository.getSyncedOwnerUid()
      if (previousOwnerUid.isNotBlank() && previousOwnerUid != user.uid) {
        clearLocalUserTables()
        prefsRepository.resetPreferencesForAccountSwitch(user.uid)
      } else if (previousOwnerUid.isBlank()) {
        prefsRepository.setSyncedOwnerUid(user.uid)
      }

      // 1. Sync root user settings
      val userDocRef = firestore.collection("users").document(user.uid)
      val settingsSnap = userDocRef.get().await()
      if (settingsSnap.exists()) {
        val remoteSettings = mapDocToUserSettings(settingsSnap.data.orEmpty())
        prefsRepository.applyRemoteSettings(remoteSettings, user.uid)
      } else {
        val localSettings = prefsRepository.getCurrentSettingsOnce()
        pushSettings(user.uid, user.email, localSettings)
      }

      // 2. Sync subcollections cleanly
      syncOverrides(user.uid)
      syncAttendance(user.uid)
      syncHolidays(user.uid)
      syncReminders(user.uid)
      syncAllowances(user.uid)
      syncManualOts(user.uid)
      syncUserCustomShiftPatterns(user.uid)

      // 3. Attach real-time global custom shifts listener
      attachCustomShiftsListener(onCustomShiftsChanged)

      prefsRepository.updateLastSyncStatus("Tersinkronisasi dengan Cloud Firestore")
      _syncStatus.value = CloudSyncStatus.SYNCED
      Result.success(Unit)
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        error = e,
        operationType = OperationType.GET,
        path = "users/${user.uid}",
        auth = Firebase.auth,
      )
      _syncStatus.value = CloudSyncStatus.OFFLINE
      Result.failure(e)
    }
  }

  fun stopListeners() {
    runCatching { customShiftsListener?.remove() }
    customShiftsListener = null
    listenerJob?.cancel()
    listenerJob = null
    activeUserId = null
    activeUserEmail = ""
  }

  private fun attachCustomShiftsListener(
    onCustomShiftsChanged: (suspend (List<CustomShiftTypeEntity>) -> Unit)? = null,
  ) {
    customShiftsListener?.remove()
    customShiftsListener =
      firestore.collection("custom_shifts")
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            FirestoreErrorHandler.handleFirestoreError(
              error = error,
              operationType = OperationType.LIST,
              path = "custom_shifts",
              auth = Firebase.auth,
            )
            return@addSnapshotListener
          }
          if (snapshot == null) return@addSnapshotListener
          val list =
            snapshot.documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              CustomShiftTypeEntity(
                cloudId = (d["cloudId"] as? String).orEmpty().ifBlank { doc.id },
                name = (d["name"] as? String).orEmpty().ifBlank { "Shift Kustom" },
                code = (d["code"] as? String).orEmpty().ifBlank { "K" },
                colorCategory = (d["colorCategory"] as? String).orEmpty().ifBlank { "PAGI" },
                startHour = (d["startHour"] as? Number)?.toInt() ?: 8,
                startMinute = (d["startMinute"] as? Number)?.toInt() ?: 0,
                endHour = (d["endHour"] as? Number)?.toInt() ?: 17,
                endMinute = (d["endMinute"] as? Number)?.toInt() ?: 0,
                breakMinutes = (d["breakMinutes"] as? Number)?.toInt() ?: 60,
                hoursMode = (d["hoursMode"] as? String).orEmpty().ifBlank { "AUTO_SPLIT" },
                regularHours = (d["regularHours"] as? Number)?.toDouble() ?: 8.0,
                overtimeHours = (d["overtimeHours"] as? Number)?.toDouble() ?: 0.0,
                isWorkDay = (d["isWorkDay"] as? Boolean) ?: true,
                overtimeRule = (d["overtimeRule"] as? String).orEmpty().ifBlank { "WORKDAY_KEMNAKER" },
                defaultNote = (d["defaultNote"] as? String).orEmpty(),
                isEnabled = (d["isEnabled"] as? Boolean) ?: true,
                createdByEmail = (d["createdByEmail"] as? String).orEmpty(),
                updatedAt =
                  (d["updatedAtMillis"] as? Number)?.toLong()
                    ?: doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                      ?.toDate()?.time
                    ?: System.currentTimeMillis(),
                showInPatternPicker = (d["showInPatternPicker"] as? Boolean) ?: true,
                patternCycleJson = (d["patternCycleJson"] as? String).orEmpty().ifBlank { "[]" },
                applyShiftPremium = (d["applyShiftPremium"] as? Boolean) ?: false,
              )
            }
          val expectedUid = activeUserId
          listenerJob?.cancel()
          listenerJob =
            ioScope.launch {
              if (activeUserId != expectedUid) return@launch
              customShiftTypeDao?.clearAll()
              if (list.isNotEmpty()) {
                customShiftTypeDao?.upsertCustomShiftTypes(list)
              }
              onCustomShiftsChanged?.invoke(list)
            }
        }
  }

  private suspend fun clearLocalUserTables() {
    shiftDao.clearAllOverrides()
    shiftDao.clearAllAttendance()
    allowanceDao.clearAllAllowances()
    reminderDao.clearAllReminders()
    holidayDao.clearAllHolidays()
    manualOtDao?.clearAll()
    userCustomShiftPatternDao?.clearAll()
  }

  private suspend fun syncOverrides(uid: String) {
    val col = firestore.collection("users").document(uid).collection("shift_overrides")
    val snap = col.get().await()
    if (snap.isEmpty) {
      shiftDao.getAllOverridesOnce().forEach { pushShiftOverride(it) }
    } else {
      val items =
        snap.documents.mapNotNull { doc ->
          val d = doc.data ?: return@mapNotNull null
          ShiftOverrideEntity(
            dateIso = (d["dateIso"] as? String).orEmpty().ifBlank { doc.id },
            shiftType = (d["shiftType"] as? String).orEmpty(),
            note = (d["note"] as? String).orEmpty(),
          )
        }
      shiftDao.clearAllOverrides()
      if (items.isNotEmpty()) shiftDao.upsertOverrides(items)
    }
  }

  private suspend fun syncAttendance(uid: String) {
    val col = firestore.collection("users").document(uid).collection("attendance_logs")
    val snap = col.get().await()
    if (snap.isEmpty) {
      shiftDao.getAllAttendanceOnce().forEach { pushAttendance(it) }
    } else {
      val items =
        snap.documents.mapNotNull { doc ->
          val d = doc.data ?: return@mapNotNull null
          AttendanceEntity(
            dateIso = (d["dateIso"] as? String).orEmpty().ifBlank { doc.id },
            attended = (d["attended"] as? Boolean) ?: false,
            absenceReason = d["absenceReason"] as? String,
            startTimeMinutes = (d["startTimeMinutes"] as? Number)?.toInt(),
            endTimeMinutes = (d["endTimeMinutes"] as? Number)?.toInt(),
            breakMinutes = (d["breakMinutes"] as? Number)?.toInt(),
            updatedAt = (d["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
          )
        }
      shiftDao.clearAllAttendance()
      if (items.isNotEmpty()) shiftDao.upsertAttendances(items)
    }
  }

  private suspend fun syncHolidays(uid: String) {
    val col = firestore.collection("users").document(uid).collection("holidays")
    val snap = col.get().await()
    if (snap.isEmpty) {
      holidayDao.getCustomOrDeletedHolidaysOnce().forEach { pushHoliday(it) }
    } else {
      val remoteCustom =
        snap.documents.mapNotNull { doc ->
          val d = doc.data ?: return@mapNotNull null
          HolidayEntity(
            dateIso = (d["dateIso"] as? String).orEmpty().ifBlank { doc.id },
            year = (d["year"] as? Number)?.toInt() ?: ShiftDate.today().year,
            name = (d["name"] as? String).orEmpty(),
            isNational = (d["isNational"] as? Boolean) ?: true,
            isManual = (d["isManual"] as? Boolean) ?: false,
            isDeleted = (d["isDeleted"] as? Boolean) ?: false,
          )
        }
      if (remoteCustom.isNotEmpty()) {
        holidayDao.upsertHolidays(remoteCustom)
      }
    }
  }

  private suspend fun syncReminders(uid: String) {
    val col = firestore.collection("users").document(uid).collection("reminders")
    val snap = col.get().await()
    if (snap.isEmpty) {
      reminderDao.getAllRemindersOnce().forEach { pushReminder(it) }
    } else {
      reminderDao.clearAllReminders()
      snap.documents.forEach { doc ->
        val d = doc.data ?: return@forEach
        val cid = (d["cloudId"] as? String).orEmpty().ifBlank { doc.id }
        reminderDao.insertReminder(
          ReminderEntity(
            cloudId = cid,
            dateIso = (d["dateIso"] as? String).orEmpty(),
            title = (d["title"] as? String).orEmpty(),
            message = (d["message"] as? String).orEmpty(),
            triggerAtMillis = (d["triggerAtMillis"] as? Number)?.toLong() ?: 0L,
            minutesBefore = (d["minutesBefore"] as? Number)?.toInt() ?: 60,
            isEnabled = (d["isEnabled"] as? Boolean) ?: true,
          )
        )
      }
    }
  }

  private suspend fun syncAllowances(uid: String) {
    val col = firestore.collection("users").document(uid).collection("allowances")
    val snap = col.get().await()
    if (snap.isEmpty) {
      allowanceDao.getAllAllowancesOnce().forEach { pushAllowance(it) }
    } else {
      allowanceDao.clearAllAllowances()
      snap.documents.forEach { doc ->
        val d = doc.data ?: return@forEach
        val cid = (d["cloudId"] as? String).orEmpty().ifBlank { doc.id }
        allowanceDao.upsertAllowance(
          AllowanceEntity(
            cloudId = cid,
            name = (d["name"] as? String).orEmpty(),
            amount = (d["amount"] as? Number)?.toLong() ?: 0L,
            paymentType = (d["paymentType"] as? String).orEmpty().ifBlank { "MONTHLY_FIXED" },
          )
        )
      }
    }
  }

  private suspend fun syncManualOts(uid: String) {
    val dao = manualOtDao ?: return
    val col = firestore.collection("users").document(uid).collection("manual_ot_logs")
    val snap = col.get().await()
    if (snap.isEmpty) {
      dao.getAllManualOtsOnce().forEach { pushManualOt(it) }
    } else {
      val items =
        snap.documents.mapNotNull { doc ->
          val d = doc.data ?: return@mapNotNull null
          val cid = (d["cloudId"] as? String).orEmpty().ifBlank { doc.id }
          ManualOtLogEntity(
            cloudId = cid,
            workDateIso = (d["workDateIso"] as? String).orEmpty(),
            otStartDateIso = (d["otStartDateIso"] as? String).orEmpty(),
            startTimeMinutes = (d["startTimeMinutes"] as? Number)?.toInt() ?: 0,
            endDateIso = (d["endDateIso"] as? String).orEmpty(),
            endTimeMinutes = (d["endTimeMinutes"] as? Number)?.toInt() ?: 0,
            breakMinutes = (d["breakMinutes"] as? Number)?.toInt() ?: 0,
            netMinutes = (d["netMinutes"] as? Number)?.toInt() ?: 0,
            reason = (d["reason"] as? String).orEmpty(),
            category = (d["category"] as? String).orEmpty().ifBlank { "WORKDAY" },
            approvalStatus = (d["approvalStatus"] as? String).orEmpty().ifBlank { "APPROVED" },
            manualPayAmount = (d["manualPayAmount"] as? Number)?.toLong(),
            updatedAt = (d["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
          )
        }
      dao.clearAll()
      if (items.isNotEmpty()) dao.upsertManualOts(items)
    }
  }

  private suspend fun syncUserCustomShiftPatterns(uid: String) {
    val dao = userCustomShiftPatternDao ?: return
    val col = firestore.collection("users").document(uid).collection("custom_shift_patterns")
    val snap = col.get().await()
    if (snap.isEmpty) {
      dao.getByOwnerOnce(uid).forEach { pushUserCustomShiftPattern(it) }
    } else {
      val items =
        snap.documents.mapNotNull { doc ->
          val d = doc.data ?: return@mapNotNull null
          val cid = (d["id"] as? String).orEmpty().ifBlank { doc.id }
          UserCustomShiftPatternEntity(
            id = cid,
            ownerUid = uid,
            version = (d["version"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1,
            name = (d["name"] as? String).orEmpty().ifBlank { "Custom Shift" },
            schedulesJson = (d["schedulesJson"] as? String).orEmpty().ifBlank { "[]" },
            cycleCount = (d["cycleCount"] as? Number)?.toInt()?.coerceIn(1, 5) ?: 2,
            startDateIso = (d["startDateIso"] as? String).orEmpty(),
            isApplied = (d["isApplied"] as? Boolean) ?: false,
            createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
          )
        }
      dao.clearAll()
      if (items.isNotEmpty()) dao.upsertAll(items)
    }
  }

  suspend fun pushSettings(
    uid: String = activeUidOrNull().orEmpty(),
    email: String = Firebase.auth.currentUser?.email ?: activeUserEmail,
    settings: UserSettings,
  ) {
    if (uid.isBlank()) return
    val map =
      mapOf(
        "uid" to uid,
        "email" to email,
        "rotationStartDate" to settings.rotationStartDate.toIsoString(),
        "scheduleHorizonMonths" to settings.scheduleHorizon.months,
        "basicSalary" to settings.basicSalary,
        "payrollCutoffDay" to settings.payrollCutoffDay,
        "enableBpjsKesehatan" to settings.enableBpjsKesehatan,
        "enableBpjsJht" to settings.enableBpjsJht,
        "enableBpjsJp" to settings.enableBpjsJp,
        "enablePph21" to settings.enablePph21,
        "themeMode" to settings.themeMode.name,
        "themePreset" to settings.themePreset.name,
        "textScale" to settings.textScale.name,
        "userName" to settings.userName,
        "userAge" to settings.userAge,
        "customGreeting" to settings.customGreeting,
        "defaultReminderMinutesBefore" to settings.defaultReminderMinutesBefore,
        "reminderSoundId" to settings.reminderSoundId,
        "membershipTier" to settings.membershipTier.name,
        "donationCount" to settings.donationCount,
        "showSalaryFeatures" to settings.showSalaryFeatures,
        "shiftPatternSystem" to settings.shiftPatternSystem.name,
        "shift62StartPhase" to settings.shift62StartPhase.name,
        "shift62PagiStartMinutes" to settings.shift62PagiStartMinutes,
        "shift62PagiEndMinutes" to settings.shift62PagiEndMinutes,
        "shift62SoreStartMinutes" to settings.shift62SoreStartMinutes,
        "shift62SoreEndMinutes" to settings.shift62SoreEndMinutes,
        "shift62MalamStartMinutes" to settings.shift62MalamStartMinutes,
        "shift62MalamEndMinutes" to settings.shift62MalamEndMinutes,
        "otLegalBasis" to settings.otPolicy.legalBasis.name,
        "otWorkTimePattern" to settings.otPolicy.workTimePattern.name,
        "otHourlyDivisor" to settings.otPolicy.hourlyDivisor,
        "otWageComponentMode" to settings.otPolicy.wageComponentMode.name,
        "otIncludePending" to settings.otPolicy.includePendingOtInCalculation,
        "otWorkdayFirstMult" to settings.otPolicy.workdayFirstHourMultiplier,
        "otWorkdayNextMult" to settings.otPolicy.workdayNextHoursMultiplier,
        "otSpecialMult" to settings.otPolicy.companySpecialMultiplier,
        "otCompanyPolicyNote" to settings.otPolicy.companyPolicyNote,
        "appLanguage" to settings.appLanguage.name,
        "liquidGlassEnabled" to settings.liquidGlassEnabled,
        "liquidGlassLevelDefault" to settings.liquidGlassTransparencyLevels.defaultLevel.toDouble(),
        "liquidGlassLevelIosAurora" to settings.liquidGlassTransparencyLevels.iosAuroraLevel.toDouble(),
        "liquidGlassLevelIndustrial" to settings.liquidGlassTransparencyLevels.industrialCommandLevel.toDouble(),
        "liquidGlassLevelPastel" to settings.liquidGlassTransparencyLevels.pastelDreamLevel.toDouble(),
        "liquidGlassLevelObsidian" to settings.liquidGlassTransparencyLevels.obsidianYellowLevel.toDouble(),
        "coinBalance" to settings.coinBalance,
        "totalCoinsEarned" to settings.totalCoinsEarned,
        "totalCoinsSpent" to settings.totalCoinsSpent,
        "donationCoinsEarned" to settings.donationCoinsEarned,
        "annualLeaveBaseQuota" to settings.annualLeaveBaseQuota,
        "monthlyLeaveAccrualEnabled" to settings.monthlyLeaveAccrualEnabled,
        "monthlyLeaveAccrualDay" to settings.monthlyLeaveAccrualDay,
        "monthlyLeaveAccrualAmount" to settings.monthlyLeaveAccrualAmount,
        "monthlyLeaveAccrualStartDate" to settings.monthlyLeaveAccrualStartDate.toIsoString(),
        "useCustomShiftMode" to settings.useCustomShiftMode,
        "iosAuroraEnabled" to settings.iosAuroraEnabled,
        "iosAuroraTrialStartedAtMillis" to settings.iosAuroraTrialStartedAtMillis,
        "iosAuroraUnlocked" to settings.iosAuroraUnlocked,
        "industrialTrialStartedAtMillis" to settings.industrialTrialStartedAtMillis,
        "industrialUnlocked" to settings.industrialUnlocked,
        "pastelTrialStartedAtMillis" to settings.pastelTrialStartedAtMillis,
        "pastelUnlocked" to settings.pastelUnlocked,
        "obsidianTrialStartedAtMillis" to settings.obsidianTrialStartedAtMillis,
        "obsidianUnlocked" to settings.obsidianUnlocked,
        "shift42PagiStartMinutes" to settings.shift42PagiStartMinutes,
        "shift42PagiEndMinutes" to settings.shift42PagiEndMinutes,
        "shift42MalamStartMinutes" to settings.shift42MalamStartMinutes,
        "shift42MalamEndMinutes" to settings.shift42MalamEndMinutes,
        "shift52WorkStartMinutes" to settings.shift52WorkStartMinutes,
        "shift52WorkEndMinutes" to settings.shift52WorkEndMinutes,
        "shift52WorkBreakMinutes" to settings.shift52WorkBreakMinutes,
        "selectedGlobalCustomShiftId" to settings.selectedGlobalCustomShiftId,
        "isShiftScheduleConfigured" to settings.isShiftScheduleConfigured,
        "isSalaryConfigured" to settings.isSalaryConfigured,
        "setupTutorialCompleted" to settings.setupTutorialCompleted,
        "homeHeroCardStyle" to settings.homeHeroCardStyle.name,
        "paydayDayOfMonth" to settings.paydayDayOfMonth,
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }

    try {
      _syncStatus.value = CloudSyncStatus.SYNCING
      firestore.collection("users").document(uid).set(map, SetOptions.merge()).await()
      _syncStatus.value = CloudSyncStatus.SYNCED
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid", Firebase.auth)
      _syncStatus.value = CloudSyncStatus.OFFLINE
    }
  }

  suspend fun pushShiftOverride(entity: ShiftOverrideEntity) {
    val uid = activeUidOrNull() ?: return
    val map =
      mapOf(
        "dateIso" to entity.dateIso,
        "shiftType" to entity.shiftType,
        "note" to entity.note,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      firestore.collection("users").document(uid)
        .collection("shift_overrides").document(entity.dateIso).set(map).await()
      _syncStatus.value = CloudSyncStatus.SYNCED
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/shift_overrides/${entity.dateIso}", Firebase.auth
      )
      _syncStatus.value = CloudSyncStatus.OFFLINE
    }
  }

  suspend fun deleteShiftOverride(dateIso: String) {
    val uid = activeUidOrNull() ?: return
    try {
      firestore.collection("users").document(uid)
        .collection("shift_overrides").document(dateIso).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/shift_overrides/$dateIso", Firebase.auth
      )
    }
  }

  suspend fun pushAttendance(entity: AttendanceEntity) {
    val uid = activeUidOrNull() ?: return
    val map =
      mapOf(
        "dateIso" to entity.dateIso,
        "attended" to entity.attended,
        "absenceReason" to entity.absenceReason,
        "startTimeMinutes" to entity.startTimeMinutes,
        "endTimeMinutes" to entity.endTimeMinutes,
        "breakMinutes" to entity.breakMinutes,
        "updatedAtMillis" to entity.updatedAt,
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
    try {
      firestore.collection("users").document(uid)
        .collection("attendance_logs").document(entity.dateIso).set(map).await()
      _syncStatus.value = CloudSyncStatus.SYNCED
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/attendance_logs/${entity.dateIso}", Firebase.auth
      )
      _syncStatus.value = CloudSyncStatus.OFFLINE
    }
  }

  suspend fun deleteAttendance(dateIso: String) {
    val uid = activeUidOrNull() ?: return
    try {
      firestore.collection("users").document(uid)
        .collection("attendance_logs").document(dateIso).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/attendance_logs/$dateIso", Firebase.auth
      )
    }
  }

  suspend fun pushHoliday(entity: HolidayEntity) {
    val uid = activeUidOrNull() ?: return
    val map =
      mapOf(
        "dateIso" to entity.dateIso,
        "year" to entity.year,
        "name" to entity.name,
        "isNational" to entity.isNational,
        "isManual" to entity.isManual,
        "isDeleted" to entity.isDeleted,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      firestore.collection("users").document(uid)
        .collection("holidays").document(entity.dateIso).set(map).await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/holidays/${entity.dateIso}", Firebase.auth
      )
    }
  }

  suspend fun deleteHoliday(dateIso: String) {
    val uid = activeUidOrNull() ?: return
    try {
      firestore.collection("users").document(uid)
        .collection("holidays").document(dateIso).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/holidays/$dateIso", Firebase.auth
      )
    }
  }

  suspend fun pushManualOt(entity: ManualOtLogEntity) {
    val uid = activeUidOrNull() ?: return
    val cid = entity.cloudId.ifBlank { return }
    val map =
      mapOf(
        "cloudId" to cid,
        "workDateIso" to entity.workDateIso,
        "otStartDateIso" to entity.otStartDateIso,
        "startTimeMinutes" to entity.startTimeMinutes,
        "endDateIso" to entity.endDateIso,
        "endTimeMinutes" to entity.endTimeMinutes,
        "breakMinutes" to entity.breakMinutes,
        "netMinutes" to entity.netMinutes,
        "reason" to entity.reason,
        "category" to entity.category,
        "approvalStatus" to entity.approvalStatus,
        "manualPayAmount" to entity.manualPayAmount,
        "updatedAtMillis" to entity.updatedAt,
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
    try {
      firestore.collection("users").document(uid)
        .collection("manual_ot_logs").document(cid).set(map).await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/manual_ot_logs/$cid", Firebase.auth
      )
    }
  }

  suspend fun deleteManualOt(cloudId: String) {
    val uid = activeUidOrNull() ?: return
    if (cloudId.isBlank()) return
    try {
      firestore.collection("users").document(uid)
        .collection("manual_ot_logs").document(cloudId).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/manual_ot_logs/$cloudId", Firebase.auth
      )
    }
  }

  suspend fun pushUserCustomShiftPattern(entity: UserCustomShiftPatternEntity) {
    val uid = activeUidOrNull()?.takeIf { it.isNotBlank() } ?: entity.ownerUid.takeIf { it.isNotBlank() } ?: return
    val cid = entity.id.ifBlank { return }
    val map =
      mapOf(
        "id" to cid,
        "ownerUid" to uid,
        "version" to entity.version.coerceAtLeast(1),
        "name" to entity.name,
        "schedulesJson" to entity.schedulesJson,
        "cycleCount" to entity.cycleCount.coerceIn(1, 5),
        "startDateIso" to entity.startDateIso,
        "isApplied" to entity.isApplied,
        "createdAtMillis" to entity.createdAtMillis,
        "updatedAtMillis" to entity.updatedAtMillis,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      firestore.collection("users").document(uid)
        .collection("custom_shift_patterns").document(cid).set(map).await()
      _syncStatus.value = CloudSyncStatus.SYNCED
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/custom_shift_patterns/$cid", Firebase.auth
      )
      _syncStatus.value = CloudSyncStatus.OFFLINE
    }
  }

  suspend fun deleteUserCustomShiftPattern(patternId: String) {
    val uid = activeUidOrNull() ?: return
    if (patternId.isBlank()) return
    try {
      firestore.collection("users").document(uid)
        .collection("custom_shift_patterns").document(patternId).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/custom_shift_patterns/$patternId", Firebase.auth
      )
    }
  }

  suspend fun pushAllowance(entity: AllowanceEntity) {
    val uid = activeUidOrNull() ?: return
    val cid = entity.cloudId.ifBlank { return }
    val map =
      mapOf(
        "cloudId" to cid,
        "name" to entity.name,
        "amount" to entity.amount,
        "paymentType" to entity.paymentType,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      firestore.collection("users").document(uid)
        .collection("allowances").document(cid).set(map).await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/allowances/$cid", Firebase.auth
      )
    }
  }

  suspend fun deleteAllowance(cloudId: String) {
    val uid = activeUidOrNull() ?: return
    if (cloudId.isBlank()) return
    try {
      firestore.collection("users").document(uid)
        .collection("allowances").document(cloudId).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/allowances/$cloudId", Firebase.auth
      )
    }
  }

  suspend fun pushReminder(entity: ReminderEntity) {
    val uid = activeUidOrNull() ?: return
    val cid = entity.cloudId.ifBlank { return }
    val map =
      mapOf(
        "cloudId" to cid,
        "dateIso" to entity.dateIso,
        "title" to entity.title,
        "message" to entity.message,
        "triggerAtMillis" to entity.triggerAtMillis,
        "minutesBefore" to entity.minutesBefore,
        "isEnabled" to entity.isEnabled,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      firestore.collection("users").document(uid)
        .collection("reminders").document(cid).set(map).await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "users/$uid/reminders/$cid", Firebase.auth
      )
    }
  }

  suspend fun deleteReminder(cloudId: String) {
    val uid = activeUidOrNull() ?: return
    if (cloudId.isBlank()) return
    try {
      firestore.collection("users").document(uid)
        .collection("reminders").document(cloudId).delete().await()
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.DELETE, "users/$uid/reminders/$cloudId", Firebase.auth
      )
    }
  }

  suspend fun pushCustomShift(entity: CustomShiftTypeEntity): Result<Unit> {
    val map =
      mapOf(
        "cloudId" to entity.cloudId,
        "name" to entity.name,
        "code" to entity.code,
        "colorCategory" to entity.colorCategory,
        "startHour" to entity.startHour,
        "startMinute" to entity.startMinute,
        "endHour" to entity.endHour,
        "endMinute" to entity.endMinute,
        "breakMinutes" to entity.breakMinutes,
        "hoursMode" to entity.hoursMode,
        "regularHours" to entity.regularHours,
        "overtimeHours" to entity.overtimeHours,
        "isWorkDay" to entity.isWorkDay,
        "overtimeRule" to entity.overtimeRule,
        "defaultNote" to entity.defaultNote,
        "isEnabled" to entity.isEnabled,
        "createdByEmail" to entity.createdByEmail,
        "updatedAtMillis" to entity.updatedAt,
        "showInPatternPicker" to entity.showInPatternPicker,
        "patternCycleJson" to entity.patternCycleJson,
        "applyShiftPremium" to entity.applyShiftPremium,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return try {
      firestore.collection("custom_shifts").document(entity.cloudId).set(map).await()
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.WRITE, "custom_shifts/${entity.cloudId}", Firebase.auth
        )
      )
    }
  }

  suspend fun deleteCustomShift(cloudId: String): Result<Unit> {
    return try {
      firestore.collection("custom_shifts").document(cloudId).delete().await()
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.DELETE, "custom_shifts/$cloudId", Firebase.auth
        )
      )
    }
  }

  suspend fun fetchCloudDeveloperStats(
    localCustomShiftCount: Int,
  ): Result<DeveloperStatsSummary> {
    return try {
      val usersSnap = firestore.collection("registered_users").get().await()
      val txSnap = firestore.collection("payment_transactions").get().await()
      val customSnap = firestore.collection("custom_shifts").get().await()
      val now = System.currentTimeMillis()
      val sevenDaysAgo = now - 7L * 24L * 3600L * 1000L

      val docs = usersSnap.documents
      var activeLast7 = 0
      var donors = 0
      var salaryEnabled = 0
      var scheduleOnly = 0
      val horizonDist = mutableMapOf<Int, Int>()

      docs.forEach { doc ->
        val d = doc.data ?: return@forEach
        val updatedAt = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L
        if (updatedAt >= sevenDaysAgo) activeLast7++
        val donationCount = (d["donationCount"] as? Number)?.toInt() ?: 0
        if (donationCount > 0) donors++
        val showSal = (d["showSalaryFeatures"] as? Boolean) ?: true
        if (showSal) salaryEnabled++ else scheduleOnly++
        val horizon = (d["scheduleHorizonMonths"] as? Number)?.toInt() ?: 3
        horizonDist[horizon] = (horizonDist[horizon] ?: 0) + 1
      }

      val timeLabel = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date(now))
      Result.success(
        DeveloperStatsSummary(
          totalRegisteredUsers = docs.size,
          activeLast7Days = activeLast7,
          totalDonors = donors,
          totalDonationTransactions = txSnap.size(),
          salaryFeatureEnabledUsers = salaryEnabled,
          scheduleOnlyUsers = scheduleOnly,
          bpjsOrPphUsers = 0,
          customShiftTypesCount = customSnap.size().coerceAtLeast(localCustomShiftCount),
          horizonDistribution = horizonDist,
          fetchedAtLabel = timeLabel,
          isCloudBacked = true,
          statusMessage = "Statistik disinkronkan langsung dari Cloud Firestore.",
        )
      )
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.LIST, "registered_users", Firebase.auth
      )
      Result.failure(e)
    }
  }

  suspend fun deleteUserCloudData(uid: String): Result<Unit> {
    if (uid.isBlank()) return Result.success(Unit)
    return try {
      val subcollections =
        listOf(
          "shift_overrides",
          "attendance_logs",
          "holidays",
          "reminders",
          "allowances",
          "manual_ot_logs",
          "custom_shift_patterns",
          "inbox_messages",
        )
      val userRef = firestore.collection("users").document(uid)
      for (sub in subcollections) {
        val snap = userRef.collection(sub).get().await()
        snap.documents.forEach { doc -> doc.reference.delete().await() }
      }
      runCatching { userRef.delete().await() }
      runCatching { firestore.collection("registered_users").document(uid).delete().await() }

      val tickets =
        firestore.collection("support_tickets").whereEqualTo("userId", uid).get().await()
      tickets.documents.forEach { it.reference.delete().await() }

      val redemptions =
        firestore.collection("voucher_redemptions").whereEqualTo("userId", uid).get().await()
      redemptions.documents.forEach { it.reference.delete().await() }

      val txs =
        firestore.collection("payment_transactions").whereEqualTo("userId", uid).get().await()
      txs.documents.forEach { it.reference.delete().await() }

      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.DELETE, "users/$uid", Firebase.auth
        )
      )
    }
  }

  private fun mapDocToUserSettings(d: Map<String, Any>): UserSettings {
    val defaultStart = ShiftDate.today().toYearMonth().atDay(1)
    val startDate = (d["rotationStartDate"] as? String)?.let { ShiftDate.parseIso(it) } ?: defaultStart
    val otPolicy =
      OtPolicyConfig(
        legalBasis = OtLegalBasis.fromNameOrDefault(d["otLegalBasis"] as? String),
        workTimePattern = WorkTimePattern.fromNameOrDefault(d["otWorkTimePattern"] as? String),
        hourlyDivisor = ((d["otHourlyDivisor"] as? Number)?.toInt() ?: 173).coerceIn(1, 500),
        wageComponentMode = OtWageComponentMode.fromNameOrDefault(d["otWageComponentMode"] as? String),
        includePendingOtInCalculation = (d["otIncludePending"] as? Boolean) ?: true,
        workdayFirstHourMultiplier =
          ((d["otWorkdayFirstMult"] as? Number)?.toDouble() ?: 1.5).coerceAtLeast(0.0),
        workdayNextHoursMultiplier =
          ((d["otWorkdayNextMult"] as? Number)?.toDouble() ?: 2.0).coerceAtLeast(0.0),
        companySpecialMultiplier =
          ((d["otSpecialMult"] as? Number)?.toDouble() ?: 2.0).coerceAtLeast(0.0),
        companyPolicyNote = (d["otCompanyPolicyNote"] as? String).orEmpty(),
      )
    val resolvedBasicSalary = ((d["basicSalary"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
    val resolvedShowSalary = (d["showSalaryFeatures"] as? Boolean) ?: true
    val legacyHasSchedule =
      d.containsKey("rotationStartDate") ||
        d.containsKey("shiftPatternSystem") ||
        (d["useCustomShiftMode"] as? Boolean) == true ||
        !(d["selectedGlobalCustomShiftId"] as? String).isNullOrBlank()
    val isScheduleConfigured = (d["isShiftScheduleConfigured"] as? Boolean) ?: legacyHasSchedule
    val isSalaryConfigured =
      (d["isSalaryConfigured"] as? Boolean) ?: (resolvedBasicSalary > 0L || !resolvedShowSalary)
    val tutorialCompleted = (d["setupTutorialCompleted"] as? Boolean) ?: isScheduleConfigured
    return UserSettings(
      rotationStartDate = startDate,
      scheduleHorizon = ScheduleHorizon.fromMonths((d["scheduleHorizonMonths"] as? Number)?.toInt() ?: 3),
      basicSalary = resolvedBasicSalary,
      payrollCutoffDay = ((d["payrollCutoffDay"] as? Number)?.toInt() ?: 1).coerceIn(1, 28),
      enableBpjsKesehatan = (d["enableBpjsKesehatan"] as? Boolean) ?: false,
      enableBpjsJht = (d["enableBpjsJht"] as? Boolean) ?: false,
      enableBpjsJp = (d["enableBpjsJp"] as? Boolean) ?: false,
      enablePph21 = (d["enablePph21"] as? Boolean) ?: false,
      themeMode = ThemePreferenceMode.fromNameOrDefault(d["themeMode"] as? String),
      userName = (d["userName"] as? String).orEmpty(),
      userAge = (d["userAge"] as? String).orEmpty(),
      customGreeting = (d["customGreeting"] as? String).orEmpty(),
      defaultReminderMinutesBefore =
        ((d["defaultReminderMinutesBefore"] as? Number)?.toInt() ?: 60).coerceIn(0, 1440),
      reminderSoundId =
        com.example.data.model.SuperShiftReminderSound.fromIdOrDefault(
          d["reminderSoundId"] as? String
        ).id,
      lastSyncStatus = "Tersinkronisasi dengan Cloud Firestore",
      membershipTier = MembershipTier.fromNameOrDefault(d["membershipTier"] as? String),
      donationCount = ((d["donationCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      themePreset = AppThemePreset.fromNameOrDefault(d["themePreset"] as? String),
      textScale = TextScaleOption.fromNameOrDefault(d["textScale"] as? String),
      showSalaryFeatures = resolvedShowSalary,
      shiftPatternSystem = ShiftPatternSystem.fromNameOrDefault(d["shiftPatternSystem"] as? String),
      shift62StartPhase = Shift62StartPhase.fromNameOrDefault(d["shift62StartPhase"] as? String),
      shift62PagiStartMinutes =
        ((d["shift62PagiStartMinutes"] as? Number)?.toInt() ?: 420).coerceIn(0, 1439),
      shift62PagiEndMinutes =
        ((d["shift62PagiEndMinutes"] as? Number)?.toInt() ?: 900).coerceIn(0, 1439),
      shift62SoreStartMinutes =
        ((d["shift62SoreStartMinutes"] as? Number)?.toInt() ?: 900).coerceIn(0, 1439),
      shift62SoreEndMinutes =
        ((d["shift62SoreEndMinutes"] as? Number)?.toInt() ?: 1380).coerceIn(0, 1439),
      shift62MalamStartMinutes =
        ((d["shift62MalamStartMinutes"] as? Number)?.toInt() ?: 1380).coerceIn(0, 1439),
      shift62MalamEndMinutes =
        ((d["shift62MalamEndMinutes"] as? Number)?.toInt() ?: 420).coerceIn(0, 1439),
      otPolicy = otPolicy,
      appLanguage = AppLanguage.fromNameOrDefault(d["appLanguage"] as? String),
      liquidGlassEnabled = (d["liquidGlassEnabled"] as? Boolean) ?: false,
      liquidGlassTransparencyLevels =
        com.example.data.model.LiquidGlassTransparencyLevels(
          defaultLevel =
            ((d["liquidGlassLevelDefault"] as? Number)?.toFloat()
              ?: com.example.data.model.LiquidGlassTransparencyLevels.DEFAULT_STANDARD).coerceIn(0f, 1f),
          iosAuroraLevel =
            ((d["liquidGlassLevelIosAurora"] as? Number)?.toFloat()
              ?: com.example.data.model.LiquidGlassTransparencyLevels.DEFAULT_IOS_AURORA).coerceIn(0f, 1f),
          industrialCommandLevel =
            ((d["liquidGlassLevelIndustrial"] as? Number)?.toFloat()
              ?: com.example.data.model.LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL).coerceIn(0f, 1f),
          pastelDreamLevel =
            ((d["liquidGlassLevelPastel"] as? Number)?.toFloat()
              ?: com.example.data.model.LiquidGlassTransparencyLevels.DEFAULT_PASTEL_DREAM).coerceIn(0f, 1f),
          obsidianYellowLevel =
            ((d["liquidGlassLevelObsidian"] as? Number)?.toFloat()
              ?: com.example.data.model.LiquidGlassTransparencyLevels.DEFAULT_OBSIDIAN_YELLOW).coerceIn(0f, 1f),
        ),
      coinBalance =
        ((d["coinBalance"] as? Number)?.toInt()
          ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS).coerceAtLeast(0),
      totalCoinsEarned =
        ((d["totalCoinsEarned"] as? Number)?.toInt()
          ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS).coerceAtLeast(0),
      totalCoinsSpent = ((d["totalCoinsSpent"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      donationCoinsEarned = ((d["donationCoinsEarned"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      annualLeaveBaseQuota = ((d["annualLeaveBaseQuota"] as? Number)?.toInt() ?: 12).coerceIn(0, 365),
      monthlyLeaveAccrualEnabled = (d["monthlyLeaveAccrualEnabled"] as? Boolean) ?: false,
      monthlyLeaveAccrualDay = ((d["monthlyLeaveAccrualDay"] as? Number)?.toInt() ?: 1).coerceIn(1, 31),
      monthlyLeaveAccrualAmount =
        ((d["monthlyLeaveAccrualAmount"] as? Number)?.toInt() ?: 1).coerceIn(1, 30),
      monthlyLeaveAccrualStartDate =
        (d["monthlyLeaveAccrualStartDate"] as? String)?.let { ShiftDate.parseIso(it) } ?: defaultStart,
      useCustomShiftMode = (d["useCustomShiftMode"] as? Boolean) ?: false,
      iosAuroraEnabled = (d["iosAuroraEnabled"] as? Boolean) ?: false,
      iosAuroraTrialStartedAtMillis =
        ((d["iosAuroraTrialStartedAtMillis"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
      iosAuroraUnlocked = (d["iosAuroraUnlocked"] as? Boolean) ?: false,
      industrialTrialStartedAtMillis =
        ((d["industrialTrialStartedAtMillis"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
      industrialUnlocked = (d["industrialUnlocked"] as? Boolean) ?: false,
      pastelTrialStartedAtMillis =
        ((d["pastelTrialStartedAtMillis"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
      pastelUnlocked = (d["pastelUnlocked"] as? Boolean) ?: false,
      obsidianTrialStartedAtMillis =
        ((d["obsidianTrialStartedAtMillis"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
      obsidianUnlocked = (d["obsidianUnlocked"] as? Boolean) ?: false,
      shift42PagiStartMinutes =
        ((d["shift42PagiStartMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_42_PAGI_START).coerceIn(0, 1439),
      shift42PagiEndMinutes =
        ((d["shift42PagiEndMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_42_PAGI_END).coerceIn(0, 1439),
      shift42MalamStartMinutes =
        ((d["shift42MalamStartMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_42_MALAM_START).coerceIn(0, 1439),
      shift42MalamEndMinutes =
        ((d["shift42MalamEndMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_42_MALAM_END).coerceIn(0, 1439),
      shift52WorkStartMinutes =
        ((d["shift52WorkStartMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_52_WORK_START).coerceIn(0, 1439),
      shift52WorkEndMinutes =
        ((d["shift52WorkEndMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_52_WORK_END).coerceIn(0, 1439),
      shift52WorkBreakMinutes =
        ((d["shift52WorkBreakMinutes"] as? Number)?.toInt()
          ?: com.example.domain.OtCalculator.DEFAULT_52_WORK_BREAK).coerceIn(0, 720),
      selectedGlobalCustomShiftId = (d["selectedGlobalCustomShiftId"] as? String).orEmpty(),
      isShiftScheduleConfigured = isScheduleConfigured,
      isSalaryConfigured = isSalaryConfigured,
      setupTutorialCompleted = tutorialCompleted,
      homeHeroCardStyle =
        com.example.data.model.HomeHeroCardStyle.fromNameOrDefault(d["homeHeroCardStyle"] as? String),
      paydayDayOfMonth = ((d["paydayDayOfMonth"] as? Number)?.toInt() ?: 0).coerceIn(0, 31),
    )
  }
}
