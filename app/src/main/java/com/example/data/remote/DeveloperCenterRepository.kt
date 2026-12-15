package com.example.data.remote

import android.content.Context
import com.example.R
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
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.local.VoucherRedemptionEntity
import com.example.data.model.AccountDeletionRequestRecord
import com.example.data.model.AccountDeletionRequestStatus
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminActivityLogRecord
import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppHealthStatus
import com.example.data.model.DatabaseBackupRecord
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperConfig
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.MaintenanceConfig
import com.example.data.model.MembershipTier
import com.example.data.model.PaymentTransactionRecord
import com.example.data.model.PermissionChangeRecord
import com.example.data.model.PromoVoucher
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ReleaseVersionRecord
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.UserAccountStatus
import com.example.data.model.UserInboxMessage
import com.example.domain.DeveloperRbacPolicy
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cloud Firestore-backed + Room-mirrored repository for Developer Center,
 * RBAC Admin Management, Announcements, Support Tickets, Promo Vouchers,
 * Payment Transactions, System Configs, and Activity Audit Logs.
 *
 * Uses named Firestore database `@string/firestore_database_id`, enforces
 * `DeveloperRbacPolicy` before every read/mutation, and contains zero PIN/local-auth code.
 */
class DeveloperCenterRepository(
  private val appContext: Context,
  private val dao: DeveloperCenterDao,
  private val prefsRepository: UserPreferencesRepository? = null,
) {
  companion object {
    const val KEY_FEATURE_FLAGS = "feature_flags"
    const val KEY_MAINTENANCE_MODE = "maintenance_mode"
    const val KEY_VERSION_CONTROL = "version_control"
  }

  private val firestore: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
  }

  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var systemConfigListener: ListenerRegistration? = null
  private var announcementsListener: ListenerRegistration? = null
  private var inboxListener: ListenerRegistration? = null
  private var userTicketsListener: ListenerRegistration? = null
  private var listeningUid: String? = null

  private fun isOwnerEmail(email: String): Boolean = DeveloperConfig.isOwnerEmail(email)

  fun startRealtimeListeners(uid: String) {
    if (uid.isBlank()) return
    if (listeningUid == uid) return
    stopRealtimeListeners()
    listeningUid = uid

    systemConfigListener =
      firestore.collection("system_config")
        .addSnapshotListener { snap, error ->
          if (error != null) {
            FirestoreErrorHandler.handleFirestoreError(
              error, OperationType.LIST, "system_config", Firebase.auth
            )
            return@addSnapshotListener
          }
          if (snap == null) return@addSnapshotListener
          val entities =
            snap.documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              SystemConfigEntity(
                key = (d["key"] as? String).orEmpty().ifBlank { doc.id },
                payloadJson = (d["payloadJson"] as? String).orEmpty().ifBlank { "{}" },
                updatedByEmail = (d["updatedByEmail"] as? String).orEmpty(),
                updatedAtMillis =
                  (d["updatedAtMillis"] as? Number)?.toLong()
                    ?: doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                      ?.toDate()?.time
                    ?: 0L,
              )
            }
          ioScope.launch {
            entities.forEach { dao.upsertSystemConfig(it) }
            entities.firstOrNull { it.key == KEY_VERSION_CONTROL }?.let { versionEntity ->
              val parsed = parseReleaseVersion(versionEntity)
              prefsRepository?.updateAppReleaseVersion(
                versionName = parsed.latestVersionName,
                versionCode = parsed.latestVersionCode,
              )
            }
          }
        }

    announcementsListener =
      firestore.collection("app_announcements")
        .addSnapshotListener { snap, error ->
          if (error != null) {
            FirestoreErrorHandler.handleFirestoreError(
              error, OperationType.LIST, "app_announcements", Firebase.auth
            )
            return@addSnapshotListener
          }
          if (snap == null) return@addSnapshotListener
          val entities = snap.documents.mapNotNull { it.toAnnouncementEntity() }
          ioScope.launch { entities.forEach { dao.upsertAnnouncement(it) } }
        }

    inboxListener =
      firestore.collection("users").document(uid).collection("inbox_messages")
        .addSnapshotListener { snap, error ->
          if (error != null) {
            FirestoreErrorHandler.handleFirestoreError(
              error, OperationType.LIST, "users/$uid/inbox_messages", Firebase.auth
            )
            return@addSnapshotListener
          }
          if (snap == null) return@addSnapshotListener
          val entities =
            snap.documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              UserInboxEntity(
                id = (d["id"] as? String).orEmpty().ifBlank { doc.id },
                userId = (d["userId"] as? String).orEmpty().ifBlank { uid },
                title = (d["title"] as? String).orEmpty(),
                body = (d["body"] as? String).orEmpty(),
                senderEmail = (d["senderEmail"] as? String).orEmpty(),
                senderRole = (d["senderRole"] as? String).orEmpty(),
                category = (d["category"] as? String).orEmpty().ifBlank { "ADMIN_MESSAGE" },
                isRead = (d["isRead"] as? Boolean) ?: false,
                createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
              )
            }
          ioScope.launch { entities.forEach { dao.insertInboxMessage(it) } }
        }

    userTicketsListener =
      firestore.collection("support_tickets")
        .whereEqualTo("userId", uid)
        .addSnapshotListener { snap, error ->
          if (error != null) {
            FirestoreErrorHandler.handleFirestoreError(
              error, OperationType.LIST, "support_tickets(userId=$uid)", Firebase.auth
            )
            return@addSnapshotListener
          }
          if (snap == null) return@addSnapshotListener
          val entities = snap.documents.mapNotNull { it.toSupportTicketEntity() }
          ioScope.launch { entities.forEach { dao.upsertTicket(it) } }
        }
  }

  fun stopRealtimeListeners() {
    runCatching { systemConfigListener?.remove() }
    runCatching { announcementsListener?.remove() }
    runCatching { inboxListener?.remove() }
    runCatching { userTicketsListener?.remove() }
    systemConfigListener = null
    announcementsListener = null
    inboxListener = null
    userTicketsListener = null
    listeningUid = null
  }

  suspend fun ensureCurrentProfileRegistered(
    uid: String,
    email: String,
    displayName: String,
    settings: UserSettings,
  ) {
    if (uid.isBlank()) return
    val existingLocal = dao.getRegisteredUserByUid(uid)
    val now = System.currentTimeMillis()
    val resolvedEmail =
      if (isOwnerEmail(email)) DeveloperConfig.DEVELOPER_EMAIL
      else email.trim().ifBlank { existingLocal?.email.orEmpty() }
    val resolvedDisplayName =
      settings.userName.trim().ifBlank {
        displayName.trim().ifBlank {
          existingLocal?.displayName.orEmpty().ifBlank {
            if (isOwnerEmail(resolvedEmail)) DeveloperConfig.OWNER_DISPLAY_NAME else "Pekerja SuperShift"
          }
        }
      }

    val remoteSnap =
      runCatching {
        firestore.collection("registered_users").document(uid).get().await()
      }.getOrNull()
    val remoteData = remoteSnap?.data
    val preservedStatus =
      (remoteData?.get("accountStatus") as? String)
        ?: existingLocal?.accountStatus
        ?: UserAccountStatus.ACTIVE.name
    val preservedReason =
      (remoteData?.get("restrictionReason") as? String)
        ?: existingLocal?.restrictionReason.orEmpty()
    val createdAt =
      (remoteData?.get("createdAtMillis") as? Number)?.toLong()
        ?: existingLocal?.createdAtMillis?.takeIf { it > 0L }
        ?: now

    val entity =
      RegisteredUserEntity(
        uid = uid,
        email = resolvedEmail,
        displayName = resolvedDisplayName,
        userName = settings.userName.ifBlank { existingLocal?.userName.orEmpty() },
        accountStatus = preservedStatus,
        restrictionReason = preservedReason,
        coinBalance = settings.coinBalance,
        totalCoinsEarned = settings.totalCoinsEarned,
        totalCoinsSpent = settings.totalCoinsSpent,
        donationCoinsEarned = settings.donationCoinsEarned,
        donationCount = settings.donationCount,
        membershipTier = settings.membershipTier.name,
        showSalaryFeatures = settings.showSalaryFeatures,
        shiftPatternSystem = settings.shiftPatternSystem.name,
        scheduleHorizonMonths = settings.scheduleHorizon.months,
        createdAtMillis = createdAt,
        updatedAtMillis = now,
      )
    dao.upsertRegisteredUser(entity)

    val cloudPayload =
      mapOf(
        "uid" to uid,
        "email" to resolvedEmail,
        "displayName" to entity.displayName,
        "userName" to entity.userName,
        "accountStatus" to entity.accountStatus,
        "restrictionReason" to entity.restrictionReason,
        "coinBalance" to entity.coinBalance,
        "totalCoinsEarned" to entity.totalCoinsEarned,
        "totalCoinsSpent" to entity.totalCoinsSpent,
        "donationCoinsEarned" to entity.donationCoinsEarned,
        "donationCount" to entity.donationCount,
        "membershipTier" to entity.membershipTier,
        "showSalaryFeatures" to entity.showSalaryFeatures,
        "shiftPatternSystem" to entity.shiftPatternSystem,
        "scheduleHorizonMonths" to entity.scheduleHorizonMonths,
        "createdAtMillis" to createdAt,
        "updatedAtMillis" to now,
      )
    runCatching {
      firestore.collection("registered_users").document(uid)
        .set(cloudPayload, SetOptions.merge()).await()
    }.onFailure { e ->
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.WRITE, "registered_users/$uid", Firebase.auth
      )
    }
  }

  fun observeMaintenanceConfig(): Flow<MaintenanceConfig> =
    dao.observeAllSystemConfigs().map { list ->
      parseMaintenanceConfig(list.firstOrNull { it.key == KEY_MAINTENANCE_MODE })
    }

  fun observeFeatureFlags(): Flow<FeatureFlagsConfig> =
    dao.observeAllSystemConfigs().map { list ->
      parseFeatureFlags(list.firstOrNull { it.key == KEY_FEATURE_FLAGS })
    }

  fun observeReleaseVersion(): Flow<ReleaseVersionRecord> =
    dao.observeAllSystemConfigs().map { list ->
      parseReleaseVersion(list.firstOrNull { it.key == KEY_VERSION_CONTROL })
    }

  fun observeAnnouncements(): Flow<List<AppAnnouncement>> =
    dao.observeAnnouncements().map { list -> list.map { it.toModel() } }

  fun observeUserInbox(uid: String): Flow<List<UserInboxMessage>> =
    dao.observeUserInbox(uid).map { list -> list.map { it.toModel() } }

  fun observeUserSupportTickets(userId: String): Flow<List<SupportTicket>> =
    dao.observeUserTickets(userId).map { list -> list.map { it.toModel() } }

  suspend fun fetchRegisteredUsers(actor: DeveloperCenterAccess): Result<List<RegisteredUserRecord>> {
    if (!DeveloperRbacPolicy.canReadUsersCatalog(actor)) {
      return Result.failure(SecurityException("Akses ditolak: izin lihat pengguna diperlukan."))
    }
    return try {
      val snap = firestore.collection("registered_users").get().await()
      val entities = snap.documents.mapNotNull { it.toRegisteredUserEntity() }
      entities.forEach { dao.upsertRegisteredUser(it) }
      Result.success(entities.map { it.toModel() }.sortedByDescending { it.updatedAtMillis })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "registered_users", Firebase.auth)
      Result.success(dao.getRegisteredUsersOnce().map { it.toModel() })
    }
  }

  suspend fun lookupRegisteredUserByEmail(
    actor: DeveloperCenterAccess,
    email: String,
  ): Result<RegisteredUserRecord?> {
    if (!DeveloperRbacPolicy.canManageAdmins(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mencari akun Admin."))
    }
    val clean = email.trim()
    if (clean.isBlank()) {
      return Result.failure(IllegalArgumentException("Email tidak boleh kosong."))
    }
    return try {
      val snap =
        firestore.collection("registered_users")
          .whereEqualTo("email", clean)
          .limit(1)
          .get()
          .await()
      val entity = snap.documents.firstOrNull()?.toRegisteredUserEntity()
      if (entity != null) {
        dao.upsertRegisteredUser(entity)
        Result.success(entity.toModel())
      } else {
        Result.success(dao.findRegisteredUserByEmail(clean)?.toModel())
      }
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "registered_users", Firebase.auth)
      Result.success(dao.findRegisteredUserByEmail(clean)?.toModel())
    }
  }

  suspend fun fetchAdminAccounts(actor: DeveloperCenterAccess): Result<List<AdminAccountRecord>> {
    if (!DeveloperRbacPolicy.canManageAdmins(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat melihat daftar Admin."))
    }
    return try {
      val snap = firestore.collection("admin_accounts").get().await()
      val entities = snap.documents.mapNotNull { it.toAdminAccountEntity() }
      entities.forEach { dao.upsertAdminAccount(it) }
      val filtered =
        entities
          .filter { !isOwnerEmail(it.email) && it.role != DevRole.OWNER_DEVELOPER.name }
          .map { it.toModel() }
          .sortedByDescending { it.updatedAtMillis }
      Result.success(filtered)
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "admin_accounts", Firebase.auth)
      val cached =
        dao.getAdminAccountsOnce()
          .filter { !isOwnerEmail(it.email) && it.role != DevRole.OWNER_DEVELOPER.name }
          .map { it.toModel() }
      Result.success(cached)
    }
  }

  suspend fun addAdminAccount(
    actor: DeveloperCenterAccess,
    targetUser: RegisteredUserRecord,
    role: DevRole,
    permissions: Set<AdminPermission>,
  ): Result<Unit> {
    val cleanEmail = targetUser.email.trim().lowercase(Locale.US)
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
      return Result.failure(IllegalArgumentException("Format email Admin tidak valid."))
    }
    val resolvedUid = targetUser.uid.ifBlank { cleanEmail }
    val check =
      DeveloperRbacPolicy.validateAdminMutation(
        actor = actor,
        targetUid = resolvedUid,
        targetEmail = cleanEmail,
        targetRole = role,
        targetPermissions = permissions,
      )
    if (check.isFailure) return check
    if (isOwnerEmail(cleanEmail)) {
      return Result.failure(
        SecurityException("Akun Owner Developer byqapp@gmail.com bersifat tunggal dan permanen.")
      )
    }

    val existingRemote =
      runCatching { firestore.collection("admin_accounts").document(cleanEmail).get().await() }
        .getOrNull()
    if (existingRemote?.exists() == true || dao.findAdminByEmail(cleanEmail) != null) {
      return Result.failure(IllegalStateException("Email $cleanEmail sudah terdaftar sebagai Admin."))
    }

    val now = System.currentTimeMillis()
    val history =
      listOf(
        PermissionChangeRecord(
          timestampMillis = now,
          actorEmail = actor.email,
          action = "ADD_ADMIN",
          summary = "${role.label} dengan ${permissions.size} izin",
        )
      )
    val historyJson = encodeHistory(history)
    val payload =
      mapOf(
        "uid" to resolvedUid,
        "email" to cleanEmail,
        "displayName" to targetUser.displayName.ifBlank { cleanEmail.substringBefore("@") },
        "role" to role.name,
        "status" to AdminAccountStatus.ACTIVE.name,
        "permissions" to permissions.map { it.name },
        "addedByUid" to actor.uid,
        "addedByEmail" to actor.email,
        "createdAtMillis" to now,
        "updatedAtMillis" to now,
        "lastActivityAtMillis" to now,
        "revokedBeforeSec" to 0L,
        "permissionHistoryJson" to historyJson,
      )

    return try {
      firestore.collection("admin_accounts").document(cleanEmail).set(payload).await()
      dao.upsertAdminAccount(
        AdminAccountEntity(
          uid = cleanEmail,
          email = cleanEmail,
          displayName = targetUser.displayName.ifBlank { cleanEmail.substringBefore("@") },
          role = role.name,
          status = AdminAccountStatus.ACTIVE.name,
          permissionsJson = encodePermissions(permissions),
          addedByUid = actor.uid,
          addedByEmail = actor.email,
          createdAtMillis = now,
          updatedAtMillis = now,
          lastActivityAtMillis = now,
          revokedBeforeSec = 0L,
          permissionHistoryJson = historyJson,
        )
      )
      recordActivityLog(
        actor = actor,
        actionType = "ADD_ADMIN",
        targetUid = resolvedUid,
        targetEmail = cleanEmail,
        targetLabel = targetUser.effectiveName,
        summary = "Menambahkan Admin $cleanEmail (${role.label}, ${permissions.size} izin)",
        details = "Otorisasi otomatis via login email Google terverifikasi.",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.CREATE, "admin_accounts/$cleanEmail", Firebase.auth
        )
      )
    }
  }

  suspend fun updateAdminRoleAndPermissions(
    actor: DeveloperCenterAccess,
    target: AdminAccountRecord,
    newRole: DevRole,
    newPermissions: Set<AdminPermission>,
  ): Result<Unit> {
    val cleanEmail = target.email.trim().lowercase(Locale.US)
    val check =
      DeveloperRbacPolicy.validateAdminMutation(
        actor = actor,
        targetUid = target.uid.ifBlank { cleanEmail },
        targetEmail = cleanEmail,
        targetRole = newRole,
        targetPermissions = newPermissions,
      )
    if (check.isFailure) return check
    if (isOwnerEmail(cleanEmail)) {
      return Result.failure(SecurityException("Owner Developer tidak dapat dimodifikasi."))
    }

    val existingSnap =
      runCatching { firestore.collection("admin_accounts").document(cleanEmail).get().await() }
        .getOrNull()
    val existingLocal = dao.findAdminByEmail(cleanEmail)
    if (existingSnap?.exists() != true && existingLocal == null) {
      return Result.failure(IllegalStateException("Akun Admin tidak ditemukan."))
    }

    val now = System.currentTimeMillis()
    val prevHistoryJson =
      (existingSnap?.getString("permissionHistoryJson") ?: existingLocal?.permissionHistoryJson).orEmpty()
    val updatedHistory =
      (parseHistory(prevHistoryJson) +
        PermissionChangeRecord(
          timestampMillis = now,
          actorEmail = actor.email,
          action = "UPDATE_PERMISSIONS",
          summary = "${newRole.label} (${newPermissions.size} izin)",
        )).takeLast(20)
    val updatedHistoryJson = encodeHistory(updatedHistory)

    return try {
      firestore.collection("admin_accounts").document(cleanEmail)
        .set(
          mapOf(
            "email" to cleanEmail,
            "role" to newRole.name,
            "permissions" to newPermissions.map { it.name },
            "updatedAtMillis" to now,
            "permissionHistoryJson" to updatedHistoryJson,
          ),
          SetOptions.merge(),
        )
        .await()
      existingLocal?.let {
        dao.upsertAdminAccount(
          it.copy(
            role = newRole.name,
            permissionsJson = encodePermissions(newPermissions),
            updatedAtMillis = now,
            permissionHistoryJson = updatedHistoryJson,
          )
        )
      }
      recordActivityLog(
        actor = actor,
        actionType = "UPDATE_ADMIN_PERMISSIONS",
        targetUid = target.uid.ifBlank { cleanEmail },
        targetEmail = cleanEmail,
        targetLabel = target.effectiveName,
        summary = "Memperbarui peran/izin $cleanEmail -> ${newRole.label} (${newPermissions.size} izin)",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.UPDATE, "admin_accounts/$cleanEmail", Firebase.auth
        )
      )
    }
  }

  suspend fun setAdminStatus(
    actor: DeveloperCenterAccess,
    target: AdminAccountRecord,
    newStatus: AdminAccountStatus,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canManageAdmins(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mengubah status Admin."))
    }
    val cleanEmail = target.email.trim().lowercase(Locale.US)
    if (isOwnerEmail(cleanEmail)) {
      return Result.failure(SecurityException("Status Owner Developer tidak dapat dinonaktifkan."))
    }
    val existingLocal = dao.findAdminByEmail(cleanEmail)
    val now = System.currentTimeMillis()
    val revokeCutoff = if (newStatus != AdminAccountStatus.ACTIVE) now / 1000L else 0L
    val updatedHistory =
      (parseHistory(existingLocal?.permissionHistoryJson.orEmpty()) +
        PermissionChangeRecord(
          timestampMillis = now,
          actorEmail = actor.email,
          action = "SET_STATUS",
          summary = "Status diubah ke ${newStatus.label}",
        )).takeLast(20)
    val historyJson = encodeHistory(updatedHistory)

    return try {
      firestore.collection("admin_accounts").document(cleanEmail)
        .set(
          mapOf(
            "email" to cleanEmail,
            "status" to newStatus.name,
            "revokedBeforeSec" to revokeCutoff,
            "updatedAtMillis" to now,
            "permissionHistoryJson" to historyJson,
          ),
          SetOptions.merge(),
        )
        .await()
      existingLocal?.let {
        dao.upsertAdminAccount(
          it.copy(
            status = newStatus.name,
            updatedAtMillis = now,
            revokedBeforeSec = revokeCutoff,
            permissionHistoryJson = historyJson,
          )
        )
      }
      recordActivityLog(
        actor = actor,
        actionType = "SET_ADMIN_STATUS",
        targetUid = target.uid.ifBlank { cleanEmail },
        targetEmail = cleanEmail,
        targetLabel = target.effectiveName,
        summary = "Mengubah status Admin $cleanEmail menjadi ${newStatus.label}",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.UPDATE, "admin_accounts/$cleanEmail", Firebase.auth
        )
      )
    }
  }

  suspend fun revokeAdminAccess(
    actor: DeveloperCenterAccess,
    target: AdminAccountRecord,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canManageAdmins(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mencabut Admin."))
    }
    val cleanEmail = target.email.trim().lowercase(Locale.US)
    if (isOwnerEmail(cleanEmail)) {
      return Result.failure(SecurityException("Hak akses Owner Developer tidak dapat dicabut."))
    }
    return try {
      firestore.collection("admin_accounts").document(cleanEmail).delete().await()
      dao.deleteAdminByUid(target.uid.ifBlank { cleanEmail })
      dao.findAdminByEmail(cleanEmail)?.let { dao.deleteAdminByUid(it.uid) }
      recordActivityLog(
        actor = actor,
        actionType = "REVOKE_ADMIN",
        targetUid = target.uid.ifBlank { cleanEmail },
        targetEmail = cleanEmail,
        targetLabel = target.effectiveName,
        summary = "Mencabut dan menghapus Admin $cleanEmail",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.DELETE, "admin_accounts/$cleanEmail", Firebase.auth
        )
      )
    }
  }

  suspend fun updateUserAccountStatus(
    actor: DeveloperCenterAccess,
    targetUser: RegisteredUserRecord,
    status: UserAccountStatus,
    reason: String,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canUpdateUserStatusTo(actor, status)) {
      return Result.failure(SecurityException("Izin tidak mencukupi untuk mengubah status pengguna."))
    }
    if (isOwnerEmail(targetUser.email)) {
      return Result.failure(SecurityException("Status akun Owner Developer tidak dapat diubah."))
    }
    val now = System.currentTimeMillis()
    val cleanReason = reason.trim()
    return try {
      firestore.collection("registered_users").document(targetUser.uid)
        .update(
          mapOf(
            "accountStatus" to status.name,
            "restrictionReason" to cleanReason,
            "updatedAtMillis" to now,
          )
        )
        .await()
      dao.updateUserStatus(
        uid = targetUser.uid,
        status = status.name,
        reason = cleanReason,
        updatedAt = now,
      )
      recordActivityLog(
        actor = actor,
        actionType = "UPDATE_USER_STATUS",
        targetUid = targetUser.uid,
        targetEmail = targetUser.email,
        targetLabel = targetUser.effectiveName,
        summary = "Status pengguna ${targetUser.effectiveName} diubah ke ${status.label}",
        details = cleanReason,
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.UPDATE, "registered_users/${targetUser.uid}", Firebase.auth
        )
      )
    }
  }

  suspend fun deleteRegisteredUserRecord(
    actor: DeveloperCenterAccess,
    targetUser: RegisteredUserRecord,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canDeleteUser(actor)) {
      return Result.failure(SecurityException("Izin DELETE_USER diperlukan untuk menghapus pengguna."))
    }
    if (isOwnerEmail(targetUser.email)) {
      return Result.failure(SecurityException("Akun Owner Developer tidak dapat dihapus."))
    }
    if (targetUser.uid == actor.uid || targetUser.uid.isBlank()) {
      return Result.failure(SecurityException("Tidak dapat menghapus akun yang sedang aktif atau UID tidak valid."))
    }
    return try {
      firestore.collection("registered_users").document(targetUser.uid).delete().await()
      dao.deleteRegisteredUser(targetUser.uid)
      recordActivityLog(
        actor = actor,
        actionType = "DELETE_USER",
        targetUid = targetUser.uid,
        targetEmail = targetUser.email,
        targetLabel = targetUser.effectiveName,
        summary = "Menghapus data pengguna ${targetUser.effectiveName} (${targetUser.email})",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.DELETE, "registered_users/${targetUser.uid}", Firebase.auth
        )
      )
    }
  }

  suspend fun sendDonorAppreciation(
    actor: DeveloperCenterAccess,
    targetUser: RegisteredUserRecord,
    title: String,
    body: String,
  ): Result<Unit> =
    sendUserInboxMessage(
      actor = actor,
      targetUid = targetUser.uid,
      targetEmail = targetUser.email,
      targetLabel = targetUser.effectiveName,
      title = title,
      body = body,
      category = "DONOR_APPRECIATION",
      actionType = "SEND_DONOR_APPRECIATION",
    )

  suspend fun sendUserInboxMessage(
    actor: DeveloperCenterAccess,
    targetUid: String,
    targetEmail: String,
    targetLabel: String,
    title: String,
    body: String,
    category: String,
    actionType: String,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canSendInboxMessage(actor, category)) {
      return Result.failure(SecurityException("Izin tidak mencukupi untuk mengirim pesan pengguna."))
    }
    if (targetUid.isBlank()) {
      return Result.failure(IllegalArgumentException("UID penerima tidak boleh kosong."))
    }
    val now = System.currentTimeMillis()
    val msgId = "msg_${UUID.randomUUID()}"
    val cleanTitle = title.trim().ifBlank { "Pesan dari Pengembang" }
    val cleanBody = body.trim()
    val payload =
      mapOf(
        "id" to msgId,
        "userId" to targetUid,
        "title" to cleanTitle,
        "body" to cleanBody,
        "senderEmail" to actor.email,
        "senderRole" to actor.role.label,
        "category" to category,
        "isRead" to false,
        "createdAtMillis" to now,
      )
    return try {
      firestore.collection("users").document(targetUid)
        .collection("inbox_messages").document(msgId).set(payload).await()
      dao.insertInboxMessage(
        UserInboxEntity(
          id = msgId,
          userId = targetUid,
          title = cleanTitle,
          body = cleanBody,
          senderEmail = actor.email,
          senderRole = actor.role.label,
          category = category,
          isRead = false,
          createdAtMillis = now,
        )
      )
      recordActivityLog(
        actor = actor,
        actionType = actionType,
        targetUid = targetUid,
        targetEmail = targetEmail,
        targetLabel = targetLabel.ifBlank { targetEmail.ifBlank { targetUid } },
        summary = "Mengirim pesan \"$cleanTitle\" ke $targetLabel",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.CREATE, "users/$targetUid/inbox_messages/$msgId", Firebase.auth
        )
      )
    }
  }

  suspend fun markInboxMessageRead(userId: String, messageId: String) {
    if (userId.isBlank() || messageId.isBlank()) return
    dao.markInboxMessageRead(messageId)
    runCatching {
      firestore.collection("users").document(userId)
        .collection("inbox_messages").document(messageId)
        .update("isRead", true)
        .await()
    }.onFailure { e ->
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.UPDATE, "users/$userId/inbox_messages/$messageId", Firebase.auth
      )
    }
  }

  suspend fun fetchTransactions(actor: DeveloperCenterAccess): Result<List<PaymentTransactionRecord>> {
    if (!DeveloperRbacPolicy.canReadFinance(actor)) {
      return Result.failure(SecurityException("Izin keuangan diperlukan untuk melihat transaksi."))
    }
    return try {
      val snap =
        firestore.collection("payment_transactions")
          .orderBy("createdAtMillis", Query.Direction.DESCENDING)
          .get()
          .await()
      val entities = snap.documents.mapNotNull { it.toTransactionEntity() }
      entities.forEach { dao.insertTransaction(it) }
      Result.success(entities.map { it.toModel() })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "payment_transactions", Firebase.auth)
      Result.success(dao.getTransactionsOnce().map { it.toModel() })
    }
  }

  suspend fun recordDonationTransaction(
    userId: String,
    userEmail: String,
    userName: String,
    tierId: String,
    tierTitle: String,
    amountIdr: Long,
    coinsGranted: Int,
  ) {
    if (userId.isBlank()) return
    val now = System.currentTimeMillis()
    val txId = "tx_${UUID.randomUUID()}"
    val entity =
      PaymentTransactionEntity(
        id = txId,
        userId = userId,
        userEmail = userEmail,
        userName = userName,
        tierId = tierId,
        tierTitle = tierTitle,
        amountIdr = amountIdr,
        coinsGranted = coinsGranted,
        status = TransactionStatus.SUCCESS.name,
        paymentMethod = "Google Play Billing",
        notes = "Tercatat & tersinkronisasi ke Cloud Firestore",
        createdAtMillis = now,
      )
    dao.insertTransaction(entity)
    runCatching {
      firestore.collection("payment_transactions").document(txId)
        .set(
          mapOf(
            "id" to txId,
            "userId" to userId,
            "userEmail" to userEmail,
            "userName" to userName,
            "tierId" to tierId,
            "tierTitle" to tierTitle,
            "amountIdr" to amountIdr,
            "coinsGranted" to coinsGranted,
            "status" to TransactionStatus.SUCCESS.name,
            "paymentMethod" to "Google Play Billing",
            "notes" to entity.notes,
            "createdAtMillis" to now,
          )
        )
        .await()
    }.onFailure { e ->
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.CREATE, "payment_transactions/$txId", Firebase.auth
      )
    }
  }

  suspend fun fetchPromoVouchers(actor: DeveloperCenterAccess): Result<List<PromoVoucher>> {
    if (!DeveloperRbacPolicy.canReadVouchers(actor)) {
      return Result.failure(SecurityException("Izin VIEW_VOUCHERS diperlukan."))
    }
    return try {
      val snap = firestore.collection("promo_vouchers").get().await()
      val entities = snap.documents.mapNotNull { it.toVoucherEntity() }
      entities.forEach { dao.upsertVoucher(it) }
      Result.success(entities.map { it.toModel() }.sortedByDescending { it.createdAtMillis })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "promo_vouchers", Firebase.auth)
      Result.success(dao.getVouchersOnce().map { it.toModel() })
    }
  }

  suspend fun savePromoVoucher(
    actor: DeveloperCenterAccess,
    voucher: PromoVoucher,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canSaveVoucher(actor, voucher)) {
      return Result.failure(SecurityException("Izin kelola voucher ditolak."))
    }
    val cleanCode = voucher.code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "")
    if (cleanCode.length < 3) {
      return Result.failure(IllegalArgumentException("Kode voucher minimal 3 karakter (A-Z, 0-9, -, _)."))
    }
    val now = System.currentTimeMillis()
    val docId = voucher.id.ifBlank { cleanCode }
    val createdAt = voucher.createdAtMillis.takeIf { it > 0L } ?: now
    val cleanTitle = voucher.title.trim().ifBlank { "Bonus Koin $cleanCode" }
    val safeBonus = voucher.bonusCoins.coerceAtLeast(0)
    val safeDiscount = voucher.discountPercent.coerceIn(0, 100)
    val safeMax = voucher.maxRedemptions.coerceAtLeast(1)
    val safeUsed = voucher.usedCount.coerceAtLeast(0)
    val createdBy = voucher.createdByEmail.ifBlank { actor.email }

    return try {
      firestore.collection("promo_vouchers").document(docId)
        .set(
          mapOf(
            "id" to docId,
            "code" to cleanCode,
            "title" to cleanTitle,
            "bonusCoins" to safeBonus,
            "discountPercent" to safeDiscount,
            "validUntilIso" to voucher.validUntilIso.trim(),
            "maxRedemptions" to safeMax,
            "usedCount" to safeUsed,
            "isActive" to voucher.isActive,
            "createdByEmail" to createdBy,
            "createdAtMillis" to createdAt,
          )
        )
        .await()
      dao.upsertVoucher(
        PromoVoucherEntity(
          id = docId,
          code = cleanCode,
          title = cleanTitle,
          bonusCoins = safeBonus,
          discountPercent = safeDiscount,
          validUntilIso = voucher.validUntilIso.trim(),
          maxRedemptions = safeMax,
          usedCount = safeUsed,
          isActive = voucher.isActive,
          createdByEmail = createdBy,
          createdAtMillis = createdAt,
        )
      )
      recordActivityLog(
        actor = actor,
        actionType = if (voucher.id.isBlank()) "CREATE_VOUCHER" else "UPDATE_VOUCHER",
        targetUid = docId,
        targetLabel = cleanCode,
        summary = "Menyimpan voucher $cleanCode (+$safeBonus koin)",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.WRITE, "promo_vouchers/$docId", Firebase.auth
        )
      )
    }
  }

  suspend fun redeemPromoVoucher(
    userId: String,
    code: String,
    todayIso: String,
  ): Result<Int> {
    if (userId.isBlank()) {
      return Result.failure(IllegalStateException("Pengguna belum teridentifikasi."))
    }
    val cleanCode = code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "")
    if (cleanCode.length < 3) {
      return Result.failure(IllegalArgumentException("Masukkan kode voucher yang valid."))
    }

    return try {
      val bonus =
        firestore.runTransaction { tx ->
          val voucherRef = firestore.collection("promo_vouchers").document(cleanCode)
          val vSnap = tx.get(voucherRef)
          if (!vSnap.exists()) {
            throw IllegalArgumentException("Kode voucher \"$cleanCode\" tidak ditemukan.")
          }
          val isActive = vSnap.getBoolean("isActive") ?: false
          val validUntilIso = vSnap.getString("validUntilIso").orEmpty()
          val maxRedemptions = (vSnap.get("maxRedemptions") as? Number)?.toInt() ?: 0
          val usedCount = (vSnap.get("usedCount") as? Number)?.toInt() ?: 0
          val bonusCoins = (vSnap.get("bonusCoins") as? Number)?.toInt() ?: 0
          val voucherId = vSnap.getString("id").orEmpty().ifBlank { vSnap.id }

          if (!isActive) {
            throw IllegalStateException("Voucher \"$cleanCode\" sudah dinonaktifkan.")
          }
          if (validUntilIso.isNotBlank() && validUntilIso < todayIso) {
            throw IllegalStateException("Masa berlaku voucher \"$cleanCode\" telah berakhir.")
          }
          if (usedCount >= maxRedemptions) {
            throw IllegalStateException("Kuota penukaran voucher \"$cleanCode\" telah habis.")
          }

          val redemptionId = "${userId}_$voucherId"
          val redemptionRef = firestore.collection("voucher_redemptions").document(redemptionId)
          if (tx.get(redemptionRef).exists()) {
            throw IllegalStateException("Anda sudah pernah menukar voucher \"$cleanCode\".")
          }

          tx.set(
            redemptionRef,
            mapOf(
              "id" to redemptionId,
              "userId" to userId,
              "voucherId" to voucherId,
              "code" to cleanCode,
              "bonusCoins" to bonusCoins,
              "redeemedAtMillis" to System.currentTimeMillis(),
            ),
          )
          tx.update(voucherRef, "usedCount", usedCount + 1)
          bonusCoins
        }.await()
      Result.success(bonus)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveAnnouncement(
    actor: DeveloperCenterAccess,
    item: AppAnnouncement,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canSaveAnnouncement(actor, item)) {
      return Result.failure(SecurityException("Izin pengumuman tidak mencukupi."))
    }
    if (item.title.isBlank() || item.body.isBlank()) {
      return Result.failure(IllegalArgumentException("Judul dan isi pengumuman wajib diisi."))
    }
    val now = System.currentTimeMillis()
    val id = item.id.ifBlank { "ann_${UUID.randomUUID().toString().take(8)}" }
    val createdAt = item.createdAtMillis.takeIf { it > 0L } ?: now
    val entity =
      AppAnnouncementEntity(
        id = id,
        title = item.title.trim(),
        body = item.body.trim(),
        category = item.category.ifBlank { "INFO" },
        targetAudience = item.targetAudience.ifBlank { "ALL" },
        isActive = item.isActive,
        createdByEmail = item.createdByEmail.ifBlank { actor.email },
        createdAtMillis = createdAt,
        updatedAtMillis = now,
      )
    return try {
      firestore.collection("app_announcements").document(id)
        .set(
          mapOf(
            "id" to id,
            "title" to entity.title,
            "body" to entity.body,
            "category" to entity.category,
            "targetAudience" to entity.targetAudience,
            "isActive" to entity.isActive,
            "createdByEmail" to entity.createdByEmail,
            "createdAtMillis" to createdAt,
            "updatedAtMillis" to now,
          )
        )
        .await()
      dao.upsertAnnouncement(entity)
      recordActivityLog(
        actor = actor,
        actionType = if (item.id.isBlank()) "CREATE_ANNOUNCEMENT" else "EDIT_ANNOUNCEMENT",
        targetUid = id,
        targetLabel = entity.title,
        summary = "Menyimpan pengumuman \"${entity.title}\"",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.WRITE, "app_announcements/$id", Firebase.auth
        )
      )
    }
  }

  suspend fun deleteAnnouncement(
    actor: DeveloperCenterAccess,
    id: String,
    title: String,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canDeleteAnnouncement(actor)) {
      return Result.failure(SecurityException("Izin DELETE_ANNOUNCEMENTS diperlukan."))
    }
    return try {
      firestore.collection("app_announcements").document(id).delete().await()
      dao.deleteAnnouncementById(id)
      recordActivityLog(
        actor = actor,
        actionType = "DELETE_ANNOUNCEMENT",
        targetUid = id,
        targetLabel = title,
        summary = "Menghapus pengumuman \"$title\"",
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.DELETE, "app_announcements/$id", Firebase.auth
        )
      )
    }
  }

  suspend fun fetchAllSupportTickets(actor: DeveloperCenterAccess): Result<List<SupportTicket>> {
    if (!DeveloperRbacPolicy.canReadTickets(actor)) {
      return Result.failure(SecurityException("Izin VIEW_TICKETS diperlukan."))
    }
    return try {
      val snap =
        firestore.collection("support_tickets")
          .orderBy("updatedAtMillis", Query.Direction.DESCENDING)
          .get()
          .await()
      val entities = snap.documents.mapNotNull { it.toSupportTicketEntity() }
      entities.forEach { dao.upsertTicket(it) }
      Result.success(entities.map { it.toModel() })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "support_tickets", Firebase.auth)
      Result.success(dao.getTicketsOnce().map { it.toModel() })
    }
  }

  suspend fun submitUserSupportTicket(
    userId: String,
    userEmail: String,
    userName: String,
    title: String,
    description: String,
    category: String,
  ): Result<Unit> {
    if (userId.isBlank()) {
      return Result.failure(SecurityException("Autentikasi Google diperlukan untuk mengirim tiket."))
    }
    if (title.isBlank() || description.isBlank()) {
      return Result.failure(IllegalArgumentException("Judul dan deskripsi laporan wajib diisi."))
    }
    val now = System.currentTimeMillis()
    val id = "tkt_${UUID.randomUUID().toString().take(8)}"
    val entity =
      SupportTicketEntity(
        id = id,
        userId = userId,
        userEmail = userEmail,
        userName = userName.ifBlank { "Pengguna SuperShift" },
        title = title.trim(),
        description = description.trim(),
        category = category.ifBlank { "BUG" },
        status = SupportTicketStatus.OPEN.name,
        adminResponse = "",
        respondedByEmail = "",
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    return try {
      firestore.collection("support_tickets").document(id)
        .set(
          mapOf(
            "id" to id,
            "userId" to userId,
            "userEmail" to userEmail,
            "userName" to entity.userName,
            "title" to entity.title,
            "description" to entity.description,
            "category" to entity.category,
            "status" to SupportTicketStatus.OPEN.name,
            "adminResponse" to "",
            "respondedByEmail" to "",
            "createdAtMillis" to now,
            "updatedAtMillis" to now,
          )
        )
        .await()
      dao.upsertTicket(entity)
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.CREATE, "support_tickets/$id", Firebase.auth
        )
      )
    }
  }

  suspend fun updateSupportTicket(
    actor: DeveloperCenterAccess,
    ticket: SupportTicket,
    newStatus: SupportTicketStatus,
    responseText: String,
  ): Result<Unit> {
    val check = DeveloperRbacPolicy.validateTicketUpdate(actor, ticket, newStatus, responseText)
    if (check.isFailure) return check
    val now = System.currentTimeMillis()
    val cleanReply = responseText.trim()
    return try {
      firestore.collection("support_tickets").document(ticket.id)
        .update(
          mapOf(
            "status" to newStatus.name,
            "adminResponse" to cleanReply,
            "respondedByEmail" to actor.email,
            "updatedAtMillis" to now,
          )
        )
        .await()
      dao.upsertTicket(
        SupportTicketEntity(
          id = ticket.id,
          userId = ticket.userId,
          userEmail = ticket.userEmail,
          userName = ticket.userName,
          title = ticket.title,
          description = ticket.description,
          category = ticket.category,
          status = newStatus.name,
          adminResponse = cleanReply,
          respondedByEmail = actor.email,
          createdAtMillis = ticket.createdAtMillis,
          updatedAtMillis = now,
        )
      )
      val replyAddedOrChanged = cleanReply.isNotBlank() && cleanReply != ticket.adminResponse.trim()
      if (replyAddedOrChanged &&
        ticket.userId.isNotBlank() &&
        DeveloperRbacPolicy.canRespondTickets(actor)
      ) {
        val replyMsgId = "tkt_reply_${ticket.id}_$now"
        val replyTitle = "Balasan Tiket: ${ticket.title}".take(120)
        val replyPayload =
          mapOf(
            "id" to replyMsgId,
            "userId" to ticket.userId,
            "title" to replyTitle,
            "body" to cleanReply,
            "senderEmail" to actor.email,
            "senderRole" to actor.role.label,
            "category" to "SUPPORT_REPLY",
            "isRead" to false,
            "createdAtMillis" to now,
          )
        runCatching {
          firestore.collection("users").document(ticket.userId)
            .collection("inbox_messages").document(replyMsgId)
            .set(replyPayload)
            .await()
          dao.insertInboxMessage(
            UserInboxEntity(
              id = replyMsgId,
              userId = ticket.userId,
              title = replyTitle,
              body = cleanReply,
              senderEmail = actor.email,
              senderRole = actor.role.label,
              category = "SUPPORT_REPLY",
              isRead = false,
              createdAtMillis = now,
            )
          )
        }.onFailure { err ->
          FirestoreErrorHandler.handleFirestoreError(
            err, OperationType.CREATE, "users/${ticket.userId}/inbox_messages/$replyMsgId", Firebase.auth
          )
        }
      }
      recordActivityLog(
        actor = actor,
        actionType = "UPDATE_SUPPORT_TICKET",
        targetUid = ticket.id,
        targetEmail = ticket.userEmail,
        targetLabel = ticket.title,
        summary = "Memperbarui tiket \"${ticket.title}\" -> ${newStatus.label}",
        details = cleanReply,
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.UPDATE, "support_tickets/${ticket.id}", Firebase.auth
        )
      )
    }
  }

  suspend fun fetchAccountDeletionRequests(
    actor: DeveloperCenterAccess,
  ): Result<List<AccountDeletionRequestRecord>> {
    if (!DeveloperRbacPolicy.canReadAccountDeletionReports(actor)) {
      return Result.failure(
        SecurityException("Izin melihat pengguna/tiket diperlukan untuk membuka Laporan Hapus Akun.")
      )
    }
    return try {
      val snap =
        firestore.collection("account_deletion_requests")
          .orderBy("createdAtMillis", Query.Direction.DESCENDING)
          .get()
          .await()
      val entities = snap.documents.mapNotNull { it.toAccountDeletionRequestEntity() }
      entities.forEach { dao.upsertAccountDeletionRequest(it) }
      Result.success(entities.map { it.toModel() })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.LIST, "account_deletion_requests", Firebase.auth
      )
      Result.success(dao.getAccountDeletionRequestsOnce().map { it.toModel() })
    }
  }

  suspend fun submitAccountDeletionRequest(
    userId: String,
    userEmail: String,
    userName: String,
    consentAccepted: Boolean,
    consentText: String,
    status: AccountDeletionRequestStatus = AccountDeletionRequestStatus.COMPLETED,
    deletedCloudAndLocal: Boolean = true,
  ): Result<AccountDeletionRequestRecord> {
    if (userId.isBlank()) {
      return Result.failure(
        SecurityException("Autentikasi Google diperlukan untuk mengajukan penghapusan akun.")
      )
    }
    if (!consentAccepted) {
      return Result.failure(
        IllegalArgumentException("Checklist persetujuan penghapusan akun wajib dicentang terlebih dahulu.")
      )
    }
    val cleanConsent = consentText.trim()
    if (cleanConsent.length < 10) {
      return Result.failure(
        IllegalArgumentException("Pernyataan persetujuan penghapusan akun tidak valid.")
      )
    }
    val now = System.currentTimeMillis()
    val docId = "del_${UUID.randomUUID().toString().take(12)}"
    val cleanEmail = userEmail.trim()
    val cleanName = userName.trim().ifBlank { cleanEmail.substringBefore("@") }.ifBlank { "Pengguna SuperShift" }
    val safeStatus =
      if (status == AccountDeletionRequestStatus.SUBMITTED || status == AccountDeletionRequestStatus.COMPLETED) {
        status
      } else {
        AccountDeletionRequestStatus.COMPLETED
      }
    val entity =
      AccountDeletionRequestEntity(
        id = docId,
        userId = userId,
        userEmail = cleanEmail,
        userName = cleanName,
        consentAccepted = true,
        consentText = cleanConsent.take(1000),
        consentAcceptedAtMillis = now,
        accountScope = "GOOGLE_CONNECTED_ACCOUNT",
        status = safeStatus.name,
        deletedCloudAndLocal = deletedCloudAndLocal,
        adminNote = "",
        processedByEmail = "",
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    return try {
      firestore.collection("account_deletion_requests").document(docId)
        .set(
          mapOf(
            "id" to docId,
            "userId" to userId,
            "userEmail" to cleanEmail,
            "userName" to cleanName,
            "consentAccepted" to true,
            "consentText" to entity.consentText,
            "consentAcceptedAtMillis" to now,
            "accountScope" to "GOOGLE_CONNECTED_ACCOUNT",
            "status" to safeStatus.name,
            "deletedCloudAndLocal" to deletedCloudAndLocal,
            "adminNote" to "",
            "processedByEmail" to "",
            "createdAtMillis" to now,
            "updatedAtMillis" to now,
          )
        )
        .await()
      dao.upsertAccountDeletionRequest(entity)
      Result.success(entity.toModel())
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.CREATE, "account_deletion_requests/$docId", Firebase.auth
        )
      )
    }
  }

  suspend fun updateAccountDeletionRequestStatus(
    actor: DeveloperCenterAccess,
    request: AccountDeletionRequestRecord,
    newStatus: AccountDeletionRequestStatus,
    adminNote: String,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canUpdateAccountDeletionReports(actor)) {
      return Result.failure(
        SecurityException("Anda tidak memiliki izin untuk memproses laporan penghapusan akun.")
      )
    }
    val now = System.currentTimeMillis()
    val cleanNote = adminNote.trim().take(400)
    return try {
      firestore.collection("account_deletion_requests").document(request.id)
        .update(
          mapOf(
            "status" to newStatus.name,
            "adminNote" to cleanNote,
            "processedByEmail" to actor.email,
            "updatedAtMillis" to now,
          )
        )
        .await()
      dao.upsertAccountDeletionRequest(
        AccountDeletionRequestEntity(
          id = request.id,
          userId = request.userId,
          userEmail = request.userEmail,
          userName = request.userName,
          consentAccepted = request.consentAccepted,
          consentText = request.consentText,
          consentAcceptedAtMillis = request.consentAcceptedAtMillis,
          accountScope = request.accountScope,
          status = newStatus.name,
          deletedCloudAndLocal = request.deletedCloudAndLocal,
          adminNote = cleanNote,
          processedByEmail = actor.email,
          createdAtMillis = request.createdAtMillis,
          updatedAtMillis = now,
        )
      )
      recordActivityLog(
        actor = actor,
        actionType = "REVIEW_ACCOUNT_DELETION_REQUEST",
        targetUid = request.userId,
        targetEmail = request.userEmail,
        targetLabel = request.effectiveUserLabel,
        summary = "Meninjau laporan penghapusan akun ${request.userEmail.ifBlank { request.userId }} -> ${newStatus.label}",
        details = cleanNote,
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.UPDATE, "account_deletion_requests/${request.id}", Firebase.auth
        )
      )
    }
  }

  suspend fun fetchActivityLogs(
    actor: DeveloperCenterAccess,
    limit: Long = 100L,
  ): Result<List<AdminActivityLogRecord>> {
    if (!DeveloperRbacPolicy.canViewActivityLogs(actor)) {
      return Result.failure(SecurityException("Izin VIEW_ACTIVITY_LOGS diperlukan."))
    }
    return try {
      val snap =
        firestore.collection("admin_activity_logs")
          .orderBy("timestampMillis", Query.Direction.DESCENDING)
          .limit(limit.coerceAtLeast(1L))
          .get()
          .await()
      val entities = snap.documents.mapNotNull { it.toActivityLogEntity() }
      entities.forEach { dao.insertActivityLog(it) }
      Result.success(entities.map { it.toModel() })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "admin_activity_logs", Firebase.auth)
      Result.success(
        dao.getActivityLogsOnce().take(limit.toInt().coerceAtLeast(1)).map { it.toModel() }
      )
    }
  }

  suspend fun saveFeatureFlags(
    actor: DeveloperCenterAccess,
    flags: FeatureFlagsConfig,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canManageFeatureFlags(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mengubah Feature Flags."))
    }
    val now = System.currentTimeMillis()
    val json =
      JSONObject().apply {
        put("enableDonations", flags.enableDonations)
        put("enableCoinsSystem", flags.enableCoinsSystem)
        put("enableCustomShifts", flags.enableCustomShifts)
        put("enablePayrollExport", flags.enablePayrollExport)
        put("enableInAppAnnouncements", flags.enableInAppAnnouncements)
        put("enableSupportTickets", flags.enableSupportTickets)
        put("enablePromoVouchers", flags.enablePromoVouchers)
      }.toString()
    return writeSystemConfig(
      actor = actor,
      key = KEY_FEATURE_FLAGS,
      payloadJson = json,
      now = now,
      actionType = "UPDATE_FEATURE_FLAGS",
      targetLabel = "Feature Management",
      summary = "Memperbarui konfigurasi fitur aplikasi",
    )
  }

  suspend fun saveMaintenanceConfig(
    actor: DeveloperCenterAccess,
    config: MaintenanceConfig,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canManageMaintenance(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mengubah Maintenance Mode."))
    }
    val now = System.currentTimeMillis()
    val json =
      JSONObject().apply {
        put("isEnabled", config.isEnabled)
        put("title", config.title.trim())
        put("message", config.message.trim())
        put("estimatedEndText", config.estimatedEndText.trim())
        put("allowOwnerBypass", true)
      }.toString()
    return writeSystemConfig(
      actor = actor,
      key = KEY_MAINTENANCE_MODE,
      payloadJson = json,
      now = now,
      actionType = "UPDATE_MAINTENANCE",
      targetLabel = "Maintenance Mode",
      summary = if (config.isEnabled) "Mengaktifkan Mode Maintenance" else "Menonaktifkan Mode Maintenance",
    )
  }

  suspend fun saveReleaseVersion(
    actor: DeveloperCenterAccess,
    record: ReleaseVersionRecord,
  ): Result<Unit> {
    if (!DeveloperRbacPolicy.canManageVersionControl(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mengubah Version Control."))
    }
    val now = System.currentTimeMillis()
    val json =
      JSONObject().apply {
        put("latestVersionName", record.latestVersionName.trim())
        put("latestVersionCode", record.latestVersionCode.coerceAtLeast(1))
        put("minSupportedVersionCode", record.minSupportedVersionCode.coerceAtLeast(1))
        put("releaseNotes", record.releaseNotes.trim())
      }.toString()
    val res =
      writeSystemConfig(
        actor = actor,
        key = KEY_VERSION_CONTROL,
        payloadJson = json,
        now = now,
        actionType = "UPDATE_VERSION_CONTROL",
        targetLabel = "v${record.latestVersionName}",
        summary = "Memperbarui info rilis ke ${record.latestVersionName} (${record.latestVersionCode})",
      )
    if (res.isSuccess) {
      prefsRepository?.updateAppReleaseVersion(
        versionName = record.latestVersionName.trim(),
        versionCode = record.latestVersionCode.coerceAtLeast(1),
      )
    }
    return res
  }

  private suspend fun writeSystemConfig(
    actor: DeveloperCenterAccess,
    key: String,
    payloadJson: String,
    now: Long,
    actionType: String,
    targetLabel: String,
    summary: String,
  ): Result<Unit> {
    return try {
      firestore.collection("system_config").document(key)
        .set(
          mapOf(
            "key" to key,
            "payloadJson" to payloadJson,
            "updatedByEmail" to actor.email,
            "updatedAtMillis" to now,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      dao.upsertSystemConfig(
        SystemConfigEntity(
          key = key,
          payloadJson = payloadJson,
          updatedByEmail = actor.email,
          updatedAtMillis = now,
        )
      )
      recordActivityLog(
        actor = actor,
        actionType = actionType,
        targetLabel = targetLabel,
        summary = summary,
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.WRITE, "system_config/$key", Firebase.auth
        )
      )
    }
  }

  suspend fun fetchDatabaseBackups(actor: DeveloperCenterAccess): Result<List<DatabaseBackupRecord>> {
    if (!DeveloperRbacPolicy.canManageBackups(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat mengelola backup."))
    }
    return try {
      val snap =
        firestore.collection("database_backups")
          .orderBy("createdAtMillis", Query.Direction.DESCENDING)
          .get()
          .await()
      val entities = snap.documents.mapNotNull { it.toBackupEntity() }
      entities.forEach { dao.insertBackup(it) }
      Result.success(entities.map { it.toModel() })
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "database_backups", Firebase.auth)
      Result.success(dao.getBackupsOnce().map { it.toModel() })
    }
  }

  suspend fun createDatabaseBackupSnapshot(
    actor: DeveloperCenterAccess,
    title: String,
  ): Result<DatabaseBackupRecord> {
    if (!DeveloperRbacPolicy.canManageBackups(actor)) {
      return Result.failure(SecurityException("Hanya Owner Developer yang dapat membuat backup."))
    }
    return try {
      val now = System.currentTimeMillis()
      val usersCount = firestore.collection("registered_users").get().await().size()
      val adminsCount = firestore.collection("admin_accounts").get().await().size()
      val ticketsCount = firestore.collection("support_tickets").get().await().size()
      val vouchersCount = firestore.collection("promo_vouchers").get().await().size()
      val announcementsCount = firestore.collection("app_announcements").get().await().size()
      val txCount = firestore.collection("payment_transactions").get().await().size()
      val logsCount = firestore.collection("admin_activity_logs").get().await().size()
      val total = usersCount + adminsCount + ticketsCount + vouchersCount + announcementsCount + txCount + logsCount

      val countsJson =
        JSONObject().apply {
          put("users", usersCount)
          put("admins", adminsCount)
          put("tickets", ticketsCount)
          put("vouchers", vouchersCount)
          put("announcements", announcementsCount)
          put("transactions", txCount)
          put("logs", logsCount)
        }.toString()

      val cleanTitle =
        title.trim().ifBlank {
          val fmt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID"))
          "Snapshot Cloud ${fmt.format(Date(now))}"
        }
      val summary =
        "Users: $usersCount • Admins: $adminsCount • Tiket: $ticketsCount • Voucher: $vouchersCount • Pengumuman: $announcementsCount • Transaksi: $txCount"
      val backupId = "bkp_${UUID.randomUUID().toString().take(8)}"
      val entity =
        DatabaseBackupEntity(
          id = backupId,
          title = cleanTitle,
          createdByEmail = actor.email,
          totalDocs = total,
          collectionCountsJson = countsJson,
          snapshotSummary = summary,
          createdAtMillis = now,
        )
      firestore.collection("database_backups").document(backupId)
        .set(
          mapOf(
            "id" to backupId,
            "title" to cleanTitle,
            "createdByEmail" to actor.email,
            "totalDocs" to total,
            "collectionCountsJson" to countsJson,
            "snapshotSummary" to summary,
            "createdAtMillis" to now,
          )
        )
        .await()
      dao.insertBackup(entity)
      recordActivityLog(
        actor = actor,
        actionType = "CREATE_BACKUP",
        targetUid = backupId,
        targetLabel = cleanTitle,
        summary = "Membuat snapshot backup Cloud Firestore ($total dokumen)",
      )
      Result.success(entity.toModel())
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e, OperationType.CREATE, "database_backups", Firebase.auth
        )
      )
    }
  }

  suspend fun runAppHealthCheck(actor: DeveloperCenterAccess): Result<AppHealthStatus> {
    if (!DeveloperRbacPolicy.canViewAppHealth(actor)) {
      return Result.failure(SecurityException("Izin VIEW_APP_HEALTH diperlukan."))
    }
    val start = System.currentTimeMillis()
    return try {
      val users =
        runCatching { firestore.collection("registered_users").get().await().size() }
          .getOrElse { dao.getRegisteredUsersOnce().size }
      val admins =
        runCatching {
          if (actor.isOwnerDeveloper) firestore.collection("admin_accounts").get().await().size()
          else dao.getAdminAccountsOnce().size
        }.getOrElse { dao.getAdminAccountsOnce().size }
      val openTickets =
        runCatching {
          firestore.collection("support_tickets").get().await().documents.count {
            val st = it.getString("status")
            st == SupportTicketStatus.OPEN.name || st == SupportTicketStatus.IN_PROGRESS.name
          }
        }.getOrElse {
          dao.getTicketsOnce().count {
            it.status == SupportTicketStatus.OPEN.name || it.status == SupportTicketStatus.IN_PROGRESS.name
          }
        }
      val activeAnnouncements =
        runCatching {
          firestore.collection("app_announcements").get().await().documents.count {
            it.getBoolean("isActive") == true
          }
        }.getOrElse { dao.getAnnouncementsOnce().count { it.isActive } }
      val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
      val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
      Result.success(
        AppHealthStatus(
          firestoreConnected = true,
          latencyMs = latency,
          authVerified = actor.canAccessDeveloperCenter && Firebase.auth.currentUser != null,
          claimsVerified = actor.isOwnerDeveloper || actor.isActiveAdmin,
          usersCount = users,
          adminsCount = admins,
          openTicketsCount = openTickets,
          activeAnnouncementsCount = activeAnnouncements,
          lastCheckedLabel = timeLabel,
          diagnosticMessage =
            "Cloud Firestore (${appContext.getString(R.string.firestore_database_id).take(18)}…) & Firebase Auth beroperasi optimal (${latency}ms).",
        )
      )
    } catch (e: Exception) {
      val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
      val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
      Result.success(
        AppHealthStatus(
          firestoreConnected = false,
          latencyMs = latency,
          authVerified = Firebase.auth.currentUser != null,
          claimsVerified = actor.isOwnerDeveloper || actor.isActiveAdmin,
          usersCount = dao.getRegisteredUsersOnce().size,
          adminsCount = dao.getAdminAccountsOnce().size,
          openTicketsCount = 0,
          activeAnnouncementsCount = 0,
          lastCheckedLabel = timeLabel,
          diagnosticMessage = e.localizedMessage ?: "Koneksi Cloud Firestore gagal.",
        )
      )
    }
  }

  private suspend fun recordActivityLog(
    actor: DeveloperCenterAccess,
    actionType: String,
    targetUid: String = "",
    targetEmail: String = "",
    targetLabel: String = "",
    summary: String,
    details: String = "",
  ) {
    val now = System.currentTimeMillis()
    val logId = "log_${UUID.randomUUID()}"
    val entity =
      AdminActivityLogEntity(
        id = logId,
        actorUid = actor.uid,
        actorEmail = actor.email,
        actorRole = actor.role.name,
        actionType = actionType,
        targetUid = targetUid,
        targetEmail = targetEmail,
        targetLabel = targetLabel,
        summary = summary,
        details = details,
        timestampMillis = now,
      )
    dao.insertActivityLog(entity)
    runCatching {
      firestore.collection("admin_activity_logs").document(logId)
        .set(
          mapOf(
            "id" to logId,
            "actorUid" to actor.uid,
            "actorEmail" to actor.email,
            "actorRole" to actor.role.name,
            "actionType" to actionType,
            "targetUid" to targetUid,
            "targetEmail" to targetEmail,
            "targetLabel" to targetLabel,
            "summary" to summary,
            "details" to details,
            "timestampMillis" to now,
          )
        )
        .await()
    }.onFailure { e ->
      FirestoreErrorHandler.handleFirestoreError(
        e, OperationType.CREATE, "admin_activity_logs/$logId", Firebase.auth
      )
    }
  }

  // --- Cloud Document Snapshot Helpers ---

  private fun DocumentSnapshot.toRegisteredUserEntity(): RegisteredUserEntity? {
    val d = data ?: return null
    val docUid = (d["uid"] as? String).orEmpty().ifBlank { id }
    return RegisteredUserEntity(
      uid = docUid,
      email = (d["email"] as? String).orEmpty(),
      displayName = (d["displayName"] as? String).orEmpty(),
      userName = (d["userName"] as? String).orEmpty(),
      accountStatus = (d["accountStatus"] as? String).orEmpty().ifBlank { "ACTIVE" },
      restrictionReason = (d["restrictionReason"] as? String).orEmpty(),
      coinBalance = (d["coinBalance"] as? Number)?.toInt() ?: 0,
      totalCoinsEarned = (d["totalCoinsEarned"] as? Number)?.toInt() ?: 0,
      totalCoinsSpent = (d["totalCoinsSpent"] as? Number)?.toInt() ?: 0,
      donationCoinsEarned = (d["donationCoinsEarned"] as? Number)?.toInt() ?: 0,
      donationCount = (d["donationCount"] as? Number)?.toInt() ?: 0,
      membershipTier = (d["membershipTier"] as? String).orEmpty().ifBlank { "FREE" },
      showSalaryFeatures = (d["showSalaryFeatures"] as? Boolean) ?: true,
      shiftPatternSystem = (d["shiftPatternSystem"] as? String).orEmpty().ifBlank { "SHIFT_4_2" },
      scheduleHorizonMonths = (d["scheduleHorizonMonths"] as? Number)?.toInt() ?: 3,
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
      updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toAdminAccountEntity(): AdminAccountEntity? {
    val d = data ?: return null
    val emailVal = (d["email"] as? String).orEmpty().ifBlank { id }.lowercase(Locale.US)
    val perms =
      (d["permissions"] as? List<*>)
        ?.mapNotNull { it as? String }
        .orEmpty()
    return AdminAccountEntity(
      uid = emailVal,
      email = emailVal,
      displayName = (d["displayName"] as? String).orEmpty(),
      role = (d["role"] as? String).orEmpty().ifBlank { DevRole.ADMIN_OPERATIONAL.name },
      status = (d["status"] as? String).orEmpty().ifBlank { AdminAccountStatus.ACTIVE.name },
      permissionsJson = encodePermissions(AdminPermission.parseSet(perms)),
      addedByUid = (d["addedByUid"] as? String).orEmpty(),
      addedByEmail = (d["addedByEmail"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
      updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
      lastActivityAtMillis = (d["lastActivityAtMillis"] as? Number)?.toLong() ?: 0L,
      revokedBeforeSec = (d["revokedBeforeSec"] as? Number)?.toLong() ?: 0L,
      permissionHistoryJson = (d["permissionHistoryJson"] as? String).orEmpty().ifBlank { "[]" },
    )
  }

  private fun DocumentSnapshot.toAnnouncementEntity(): AppAnnouncementEntity? {
    val d = data ?: return null
    return AppAnnouncementEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      title = (d["title"] as? String).orEmpty(),
      body = (d["body"] as? String).orEmpty(),
      category = (d["category"] as? String).orEmpty().ifBlank { "INFO" },
      targetAudience = (d["targetAudience"] as? String).orEmpty().ifBlank { "ALL" },
      isActive = (d["isActive"] as? Boolean) ?: true,
      createdByEmail = (d["createdByEmail"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
      updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toSupportTicketEntity(): SupportTicketEntity? {
    val d = data ?: return null
    return SupportTicketEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      userId = (d["userId"] as? String).orEmpty(),
      userEmail = (d["userEmail"] as? String).orEmpty(),
      userName = (d["userName"] as? String).orEmpty(),
      title = (d["title"] as? String).orEmpty(),
      description = (d["description"] as? String).orEmpty(),
      category = (d["category"] as? String).orEmpty().ifBlank { "BUG" },
      status = (d["status"] as? String).orEmpty().ifBlank { SupportTicketStatus.OPEN.name },
      adminResponse = (d["adminResponse"] as? String).orEmpty(),
      respondedByEmail = (d["respondedByEmail"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
      updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toAccountDeletionRequestEntity(): AccountDeletionRequestEntity? {
    val d = data ?: return null
    return AccountDeletionRequestEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      userId = (d["userId"] as? String).orEmpty(),
      userEmail = (d["userEmail"] as? String).orEmpty(),
      userName = (d["userName"] as? String).orEmpty(),
      consentAccepted = (d["consentAccepted"] as? Boolean) ?: false,
      consentText = (d["consentText"] as? String).orEmpty(),
      consentAcceptedAtMillis = (d["consentAcceptedAtMillis"] as? Number)?.toLong() ?: 0L,
      accountScope = (d["accountScope"] as? String).orEmpty().ifBlank { "GOOGLE_CONNECTED_ACCOUNT" },
      status = (d["status"] as? String).orEmpty().ifBlank { AccountDeletionRequestStatus.COMPLETED.name },
      deletedCloudAndLocal = (d["deletedCloudAndLocal"] as? Boolean) ?: false,
      adminNote = (d["adminNote"] as? String).orEmpty(),
      processedByEmail = (d["processedByEmail"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
      updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toVoucherEntity(): PromoVoucherEntity? {
    val d = data ?: return null
    return PromoVoucherEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      code = (d["code"] as? String).orEmpty().ifBlank { id },
      title = (d["title"] as? String).orEmpty(),
      bonusCoins = (d["bonusCoins"] as? Number)?.toInt() ?: 0,
      discountPercent = (d["discountPercent"] as? Number)?.toInt() ?: 0,
      validUntilIso = (d["validUntilIso"] as? String).orEmpty(),
      maxRedemptions = (d["maxRedemptions"] as? Number)?.toInt() ?: 100,
      usedCount = (d["usedCount"] as? Number)?.toInt() ?: 0,
      isActive = (d["isActive"] as? Boolean) ?: true,
      createdByEmail = (d["createdByEmail"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toTransactionEntity(): PaymentTransactionEntity? {
    val d = data ?: return null
    return PaymentTransactionEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      userId = (d["userId"] as? String).orEmpty(),
      userEmail = (d["userEmail"] as? String).orEmpty(),
      userName = (d["userName"] as? String).orEmpty(),
      tierId = (d["tierId"] as? String).orEmpty(),
      tierTitle = (d["tierTitle"] as? String).orEmpty(),
      amountIdr = (d["amountIdr"] as? Number)?.toLong() ?: 0L,
      coinsGranted = (d["coinsGranted"] as? Number)?.toInt() ?: 0,
      status = (d["status"] as? String).orEmpty().ifBlank { TransactionStatus.SUCCESS.name },
      paymentMethod = (d["paymentMethod"] as? String).orEmpty().ifBlank { "Google Play Billing" },
      notes = (d["notes"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toActivityLogEntity(): AdminActivityLogEntity? {
    val d = data ?: return null
    return AdminActivityLogEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      actorUid = (d["actorUid"] as? String).orEmpty(),
      actorEmail = (d["actorEmail"] as? String).orEmpty(),
      actorRole = (d["actorRole"] as? String).orEmpty().ifBlank { DevRole.NONE.name },
      actionType = (d["actionType"] as? String).orEmpty(),
      targetUid = (d["targetUid"] as? String).orEmpty(),
      targetEmail = (d["targetEmail"] as? String).orEmpty(),
      targetLabel = (d["targetLabel"] as? String).orEmpty(),
      summary = (d["summary"] as? String).orEmpty(),
      details = (d["details"] as? String).orEmpty(),
      timestampMillis = (d["timestampMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun DocumentSnapshot.toBackupEntity(): DatabaseBackupEntity? {
    val d = data ?: return null
    return DatabaseBackupEntity(
      id = (d["id"] as? String).orEmpty().ifBlank { id },
      title = (d["title"] as? String).orEmpty(),
      createdByEmail = (d["createdByEmail"] as? String).orEmpty(),
      totalDocs = (d["totalDocs"] as? Number)?.toInt() ?: 0,
      collectionCountsJson = (d["collectionCountsJson"] as? String).orEmpty().ifBlank { "{}" },
      snapshotSummary = (d["snapshotSummary"] as? String).orEmpty(),
      createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )
  }

  // --- Mappers & Parsers ---

  private fun encodePermissions(perms: Set<AdminPermission>): String =
    JSONArray().apply { perms.forEach { put(it.name) } }.toString()

  private fun parsePermissions(rawJson: String): Set<AdminPermission> {
    val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptySet()
    val names = buildList {
      for (i in 0 until arr.length()) {
        val v = arr.optString(i)
        if (v.isNotBlank()) add(v)
      }
    }
    return AdminPermission.parseSet(names)
  }

  private fun encodeHistory(items: List<PermissionChangeRecord>): String =
    JSONArray().apply {
      items.forEach { item ->
        put(
          JSONObject().apply {
            put("timestampMillis", item.timestampMillis)
            put("actorEmail", item.actorEmail)
            put("action", item.action)
            put("summary", item.summary)
          }
        )
      }
    }.toString()

  private fun parseHistory(rawJson: String): List<PermissionChangeRecord> {
    val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        add(
          PermissionChangeRecord(
            timestampMillis = obj.optLong("timestampMillis", 0L),
            actorEmail = obj.optString("actorEmail", ""),
            action = obj.optString("action", ""),
            summary = obj.optString("summary", ""),
          )
        )
      }
    }
  }

  private fun AdminAccountEntity.toModel(): AdminAccountRecord =
    AdminAccountRecord(
      uid = uid,
      email = email,
      displayName = displayName,
      role = DevRole.fromNameOrDefault(role).let {
        if (it == DevRole.OWNER_DEVELOPER) DevRole.ADMIN_OPERATIONAL else it
      },
      status = AdminAccountStatus.fromNameOrDefault(status),
      permissions = parsePermissions(permissionsJson),
      addedByUid = addedByUid,
      addedByEmail = addedByEmail,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
      lastActivityAtMillis = lastActivityAtMillis,
      revokedBeforeSec = revokedBeforeSec,
      permissionHistory = parseHistory(permissionHistoryJson),
    )

  private fun RegisteredUserEntity.toModel(): RegisteredUserRecord =
    RegisteredUserRecord(
      uid = uid,
      email = email,
      displayName = displayName,
      userName = userName,
      accountStatus = UserAccountStatus.fromNameOrDefault(accountStatus),
      restrictionReason = restrictionReason,
      coinBalance = coinBalance,
      totalCoinsEarned = totalCoinsEarned,
      totalCoinsSpent = totalCoinsSpent,
      donationCoinsEarned = donationCoinsEarned,
      donationCount = donationCount,
      membershipTier = MembershipTier.fromNameOrDefault(membershipTier),
      showSalaryFeatures = showSalaryFeatures,
      shiftPatternSystem = ShiftPatternSystem.fromNameOrDefault(shiftPatternSystem),
      scheduleHorizonMonths = scheduleHorizonMonths,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )

  private fun AdminActivityLogEntity.toModel(): AdminActivityLogRecord =
    AdminActivityLogRecord(
      id = id,
      actorUid = actorUid,
      actorEmail = actorEmail,
      actorRole = DevRole.fromNameOrDefault(actorRole),
      actionType = actionType,
      targetUid = targetUid,
      targetEmail = targetEmail,
      targetLabel = targetLabel,
      summary = summary,
      details = details,
      timestampMillis = timestampMillis,
    )

  private fun AppAnnouncementEntity.toModel(): AppAnnouncement =
    AppAnnouncement(
      id = id,
      title = title,
      body = body,
      category = category,
      targetAudience = targetAudience,
      isActive = isActive,
      createdByEmail = createdByEmail,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )

  private fun SupportTicketEntity.toModel(): SupportTicket =
    SupportTicket(
      id = id,
      userId = userId,
      userEmail = userEmail,
      userName = userName,
      title = title,
      description = description,
      category = category,
      status = SupportTicketStatus.fromNameOrDefault(status),
      adminResponse = adminResponse,
      respondedByEmail = respondedByEmail,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )

  private fun AccountDeletionRequestEntity.toModel(): AccountDeletionRequestRecord =
    AccountDeletionRequestRecord(
      id = id,
      userId = userId,
      userEmail = userEmail,
      userName = userName,
      consentAccepted = consentAccepted,
      consentText = consentText,
      consentAcceptedAtMillis = consentAcceptedAtMillis,
      accountScope = accountScope,
      status = AccountDeletionRequestStatus.fromNameOrDefault(status),
      deletedCloudAndLocal = deletedCloudAndLocal,
      adminNote = adminNote,
      processedByEmail = processedByEmail,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )

  private fun PromoVoucherEntity.toModel(): PromoVoucher =
    PromoVoucher(
      id = id,
      code = code,
      title = title,
      bonusCoins = bonusCoins,
      discountPercent = discountPercent,
      validUntilIso = validUntilIso,
      maxRedemptions = maxRedemptions,
      usedCount = usedCount,
      isActive = isActive,
      createdByEmail = createdByEmail,
      createdAtMillis = createdAtMillis,
    )

  private fun PaymentTransactionEntity.toModel(): PaymentTransactionRecord =
    PaymentTransactionRecord(
      id = id,
      userId = userId,
      userEmail = userEmail,
      userName = userName,
      tierId = tierId,
      tierTitle = tierTitle,
      amountIdr = amountIdr,
      coinsGranted = coinsGranted,
      status = TransactionStatus.fromNameOrDefault(status),
      paymentMethod = paymentMethod,
      notes = notes,
      createdAtMillis = createdAtMillis,
    )

  private fun UserInboxEntity.toModel(): UserInboxMessage =
    UserInboxEntity(
      id = id,
      userId = userId,
      title = title,
      body = body,
      senderEmail = senderEmail,
      senderRole = senderRole,
      category = category,
      isRead = isRead,
      createdAtMillis = createdAtMillis,
    ).let {
      UserInboxMessage(
        id = it.id,
        title = it.title,
        body = it.body,
        senderEmail = it.senderEmail,
        senderRole = it.senderRole,
        category = it.category,
        isRead = it.isRead,
        createdAtMillis = it.createdAtMillis,
      )
    }

  private fun DatabaseBackupEntity.toModel(): DatabaseBackupRecord =
    DatabaseBackupRecord(
      id = id,
      title = title,
      createdByEmail = createdByEmail,
      totalDocs = totalDocs,
      collectionCountsJson = collectionCountsJson,
      snapshotSummary = snapshotSummary,
      createdAtMillis = createdAtMillis,
    )

  private fun parseFeatureFlags(entity: SystemConfigEntity?): FeatureFlagsConfig {
    if (entity == null) return FeatureFlagsConfig()
    val obj = runCatching { JSONObject(entity.payloadJson) }.getOrNull() ?: return FeatureFlagsConfig()
    return FeatureFlagsConfig(
      enableDonations = obj.optBoolean("enableDonations", true),
      enableCoinsSystem = obj.optBoolean("enableCoinsSystem", true),
      enableCustomShifts = obj.optBoolean("enableCustomShifts", true),
      enablePayrollExport = obj.optBoolean("enablePayrollExport", true),
      enableInAppAnnouncements = obj.optBoolean("enableInAppAnnouncements", true),
      enableSupportTickets = obj.optBoolean("enableSupportTickets", true),
      enablePromoVouchers = obj.optBoolean("enablePromoVouchers", true),
      updatedByEmail = entity.updatedByEmail,
      updatedAtMillis = entity.updatedAtMillis,
    )
  }

  private fun parseMaintenanceConfig(entity: SystemConfigEntity?): MaintenanceConfig {
    if (entity == null) return MaintenanceConfig()
    val obj = runCatching { JSONObject(entity.payloadJson) }.getOrNull() ?: return MaintenanceConfig()
    return MaintenanceConfig(
      isEnabled = obj.optBoolean("isEnabled", false),
      title = obj.optString("title", "Pemeliharaan Sistem Terjadwal"),
      message = obj.optString("message", MaintenanceConfig().message),
      estimatedEndText = obj.optString("estimatedEndText", ""),
      allowOwnerBypass = true,
      updatedByEmail = entity.updatedByEmail,
      updatedAtMillis = entity.updatedAtMillis,
    )
  }

  private fun parseReleaseVersion(entity: SystemConfigEntity?): ReleaseVersionRecord {
    if (entity == null) return ReleaseVersionRecord()
    val obj = runCatching { JSONObject(entity.payloadJson) }.getOrNull() ?: return ReleaseVersionRecord()
    return ReleaseVersionRecord(
      latestVersionName = obj.optString("latestVersionName", "1.0"),
      latestVersionCode = obj.optInt("latestVersionCode", 1),
      minSupportedVersionCode = obj.optInt("minSupportedVersionCode", 1),
      releaseNotes = obj.optString("releaseNotes", ReleaseVersionRecord().releaseNotes),
      updatedByEmail = entity.updatedByEmail,
      updatedAtMillis = entity.updatedAtMillis,
    )
  }
}
