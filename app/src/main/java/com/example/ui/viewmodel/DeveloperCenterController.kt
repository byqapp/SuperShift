package com.example.ui.viewmodel

import com.example.data.remote.DeveloperCenterRepository
import com.example.data.model.AccountDeletionRequestRecord
import com.example.data.model.AccountDeletionRequestStatus
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterAccess
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.MaintenanceConfig
import com.example.data.model.PromoVoucher
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ReleaseVersionRecord
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.UserAccountStatus
import com.example.data.model.UserInboxMessage
import com.example.domain.DeveloperRbacPolicy
import com.example.domain.SessionAuthorizationPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeveloperCenterController(
  private val scope: CoroutineScope,
  private val currentUserId: String,
  private val currentUserEmail: String,
  private val currentUserDisplayName: String,
  private val repository: DeveloperCenterRepository?,
  private val onToastMessage: (String) -> Unit,
  private val onRequestSessionRevalidation: (suspend () -> Unit)? = null,
  private val authTimeProvider: suspend () -> Long = { System.currentTimeMillis() / 1000L },
) {
  private val _state = MutableStateFlow(DeveloperCenterUiState())
  val state: StateFlow<DeveloperCenterUiState> = _state.asStateFlow()

  private val _userInbox = MutableStateFlow<List<UserInboxMessage>>(emptyList())
  val userInbox: StateFlow<List<UserInboxMessage>> = _userInbox.asStateFlow()

  private val _userAnnouncements = MutableStateFlow<List<AppAnnouncement>>(emptyList())
  val userAnnouncements: StateFlow<List<AppAnnouncement>> = _userAnnouncements.asStateFlow()

  private val _userSupportTickets = MutableStateFlow<List<SupportTicket>>(emptyList())
  val userSupportTickets: StateFlow<List<SupportTicket>> = _userSupportTickets.asStateFlow()

  private var authWatchJob: Job? = null
  private var latestSessionState: StaffSessionValidationState? = null
  private var cachedAuthTimeSec: Long = 0L
  private var sessionEpoch: Long = 0L

  internal fun isSessionAllowingDevCenter(): Boolean {
    if (currentUserId.isBlank()) return false
    val session = latestSessionState ?: return false
    return SessionAuthorizationPolicy.evaluate(
      activeUid = currentUserId,
      sessionState = session,
    ).canAccessDeveloperCenter
  }

  private fun currentSessionSnapshot() =
    latestSessionState?.let {
      SessionAuthorizationPolicy.evaluate(
        activeUid = currentUserId,
        sessionState = it,
      )
    }

  private fun deriveAccessFromSession(
    sessionState: StaffSessionValidationState?,
    authTimeSec: Long = cachedAuthTimeSec,
    denialReasonOverride: String = "",
  ): DeveloperCenterAccess =
    DeveloperCenterAccess.fromStaffSession(
      validationState = sessionState,
      activeUid = currentUserId,
      displayNameFallback = currentUserDisplayName,
      emailFallback = currentUserEmail,
      authTimeSec = authTimeSec,
      denialReasonOverride = denialReasonOverride,
    )

  private fun isAsyncResultStillValid(
    expectedEpoch: Long,
    requiredSubmenu: DeveloperSubmenu? = null,
    permissionCheck: ((DeveloperCenterAccess) -> Boolean)? = null,
  ): Boolean {
    if (sessionEpoch != expectedEpoch || !isSessionAllowingDevCenter()) return false
    val currentAccess = _state.value.access
    if (!currentAccess.canAccessDeveloperCenter) return false
    if (requiredSubmenu != null && !DeveloperRbacPolicy.canAccessSubmenu(currentAccess, requiredSubmenu)) {
      return false
    }
    if (permissionCheck != null && !permissionCheck(currentAccess)) {
      return false
    }
    return true
  }

  private fun pruneUnauthorizedStateSlices(access: DeveloperCenterAccess) {
    val visible = DeveloperRbacPolicy.visibleSubmenus(access)
    _state.update { curr ->
      val nextSubmenu =
        if (DeveloperRbacPolicy.canAccessSubmenu(access, curr.selectedSubmenu)) curr.selectedSubmenu
        else visible.firstOrNull() ?: DeveloperSubmenu.DASHBOARD
      curr.copy(
        access = access,
        selectedSubmenu = nextSubmenu,
        registeredUsers =
          if (DeveloperRbacPolicy.canReadUsersCatalog(access)) curr.registeredUsers else emptyList(),
        transactions =
          if (DeveloperRbacPolicy.canReadFinance(access)) curr.transactions else emptyList(),
        activityLogs =
          if (DeveloperRbacPolicy.canViewActivityLogs(access)) curr.activityLogs else emptyList(),
        supportTickets =
          if (DeveloperRbacPolicy.canReadTickets(access)) curr.supportTickets else emptyList(),
        accountDeletionRequests =
          if (DeveloperRbacPolicy.canReadAccountDeletionReports(access)) curr.accountDeletionRequests
          else emptyList(),
        promoVouchers =
          if (DeveloperRbacPolicy.canReadVouchers(access)) curr.promoVouchers else emptyList(),
        appHealth =
          if (DeveloperRbacPolicy.canViewAppHealth(access)) curr.appHealth
          else com.example.data.model.AppHealthStatus(),
        adminAccounts =
          if (DeveloperRbacPolicy.canManageAdmins(access)) curr.adminAccounts else emptyList(),
        backups =
          if (DeveloperRbacPolicy.canManageBackups(access)) curr.backups else emptyList(),
        isSearchingAdminEmail =
          if (DeveloperRbacPolicy.canManageAdmins(access)) curr.isSearchingAdminEmail else false,
        adminLookupResult =
          if (DeveloperRbacPolicy.canManageAdmins(access)) curr.adminLookupResult else null,
        adminLookupMessage =
          if (DeveloperRbacPolicy.canManageAdmins(access)) curr.adminLookupMessage else null,
      )
    }
  }

  fun updateSessionValidationState(sessionState: StaffSessionValidationState?) {
    latestSessionState = sessionState

    val snap =
      SessionAuthorizationPolicy.evaluate(
        activeUid = currentUserId,
        sessionState = sessionState,
      )
    val prevAccess = _state.value.access
    val wasAllowed = prevAccess.canAccessDeveloperCenter

    if (snap.shouldStopCloudSyncAndUserListeners) {
      cachedAuthTimeSec = 0L
      stop()
      clearPrivilegedCaches(
        denialReason = snap.developerCenterBlockReason(),
        clearUserData = true,
      )
      return
    }

    if (snap.shouldClearPrivilegedCaches) {
      clearPrivilegedCaches(
        denialReason = snap.developerCenterBlockReason(),
        clearUserData = !snap.canUseSupportAndInbox,
      )
      if (wasAllowed && !snap.isSuspended && !snap.isSessionRevoked &&
        sessionState is StaffSessionValidationState.Authorized
      ) {
        onToastMessage(
          deriveAccessFromSession(sessionState).denialReason.ifBlank {
            "Akses Admin Anda telah dicabut atau dinonaktifkan."
          },
        )
      }
      return
    }

    if (snap.canAccessDeveloperCenter) {
      val derived = deriveAccessFromSession(sessionState)
      val roleOrPermsChanged =
        prevAccess.role != derived.role ||
          prevAccess.permissions != derived.permissions ||
          prevAccess.adminStatus != derived.adminStatus
      if (roleOrPermsChanged || !wasAllowed) {
        sessionEpoch += 1L
      }
      pruneUnauthorizedStateSlices(derived)

      if (repository != null) {
        if (authWatchJob?.isActive != true) {
          start()
        } else if (!wasAllowed || roleOrPermsChanged) {
          refreshActiveSubmenuData(derived.role)
        }
      }

      if (derived.authTimeSec == 0L) {
        val epochAtLaunch = sessionEpoch
        scope.launch {
          val fetchedAuthTime = authTimeProvider()
          if (fetchedAuthTime > 0L && sessionEpoch == epochAtLaunch && isSessionAllowingDevCenter()) {
            cachedAuthTimeSec = fetchedAuthTime
            _state.update { curr ->
              curr.copy(access = deriveAccessFromSession(latestSessionState, authTimeSec = fetchedAuthTime))
            }
          }
        }
      }
    }
  }

  fun clearPrivilegedCaches(
    denialReason: String? = null,
    clearUserData: Boolean = false,
  ) {
    sessionEpoch += 1L
    _state.update { curr ->
      curr.copy(
        access =
          if (denialReason != null) {
            DeveloperCenterAccess(
              uid = currentUserId,
              email = currentUserEmail,
              displayName = currentUserDisplayName,
              role = DevRole.NONE,
              denialReason = denialReason,
              isVerifying = latestSessionState == null || latestSessionState is StaffSessionValidationState.Loading,
            )
          } else {
            curr.access
          },
        selectedSubmenu = DeveloperSubmenu.DASHBOARD,
        isLoading = false,
        errorMessage = null,
        registeredUsers = emptyList(),
        adminAccounts = emptyList(),
        transactions = emptyList(),
        supportTickets = emptyList(),
        accountDeletionRequests = emptyList(),
        promoVouchers = emptyList(),
        activityLogs = emptyList(),
        backups = emptyList(),
        appHealth = com.example.data.model.AppHealthStatus(),
        isSearchingAdminEmail = false,
        adminLookupResult = null,
        adminLookupMessage = null,
      )
    }
    if (clearUserData) {
      _userInbox.value = emptyList()
      _userSupportTickets.value = emptyList()
    }
  }

  fun start() {
    if (repository == null || currentUserId.isBlank()) {
      clearPrivilegedCaches(
        denialReason = "Developer Center memerlukan akun Google terautentikasi yang terverifikasi.",
        clearUserData = true,
      )
      return
    }

    val sessionSnap = currentSessionSnapshot()
    if (sessionSnap != null && sessionSnap.shouldStopCloudSyncAndUserListeners) {
      clearPrivilegedCaches(
        denialReason = sessionSnap.developerCenterBlockReason(),
        clearUserData = true,
      )
      return
    }

    authWatchJob?.cancel()
    authWatchJob =
      scope.launch {
        val devAllowedBySession = isSessionAllowingDevCenter()
        if (devAllowedBySession) {
          val derived = deriveAccessFromSession(latestSessionState)
          _state.update { it.copy(access = derived) }
          if (derived.canAccessDeveloperCenter) {
            refreshActiveSubmenuData(derived.role)
            if (derived.authTimeSec == 0L) {
              val fetchedAuthTime = authTimeProvider()
              if (fetchedAuthTime > 0L && isSessionAllowingDevCenter()) {
                cachedAuthTimeSec = fetchedAuthTime
                _state.update { curr ->
                  curr.copy(access = deriveAccessFromSession(latestSessionState, authTimeSec = fetchedAuthTime))
                }
              }
            }
          } else {
            clearPrivilegedCaches(denialReason = derived.denialReason, clearUserData = false)
          }
        } else {
          clearPrivilegedCaches(
            denialReason =
              sessionSnap?.developerCenterBlockReason()
                ?: "Sedang memverifikasi otorisasi sesi server.",
            clearUserData = false,
          )
        }

        launch {
          repository.observeMaintenanceConfig().collectLatest { cfg ->
            _state.update { it.copy(maintenanceConfig = cfg) }
          }
        }
        launch {
          repository.observeFeatureFlags().collectLatest { flags ->
            _state.update { it.copy(featureFlags = flags) }
          }
        }
        launch {
          repository.observeReleaseVersion().collectLatest { ver ->
            _state.update { it.copy(versionRecord = ver) }
          }
        }
        launch {
          repository.observeAnnouncements().collectLatest { items ->
            _state.update { it.copy(announcements = items) }
            _userAnnouncements.value = items.filter { it.isActive }
          }
        }
        launch {
          repository.observeUserInbox(currentUserId).collectLatest { msgs ->
            val snap = currentSessionSnapshot()
            if (snap == null || snap.canUseSupportAndInbox) {
              _userInbox.value = msgs
            } else {
              _userInbox.value = emptyList()
            }
          }
        }
        launch {
          repository.observeUserSupportTickets(currentUserId).collectLatest { tickets ->
            val snap = currentSessionSnapshot()
            if (snap == null || snap.canUseSupportAndInbox) {
              _userSupportTickets.value = tickets
            } else {
              _userSupportTickets.value = emptyList()
            }
          }
        }
      }
  }

  fun stop() {
    sessionEpoch += 1L
    authWatchJob?.cancel()
    authWatchJob = null
  }

  fun selectSubmenu(submenu: DeveloperSubmenu) {
    val access = _state.value.access
    if (!isSessionAllowingDevCenter() || !DeveloperRbacPolicy.canAccessSubmenu(access, submenu)) {
      return
    }
    _state.update { it.copy(selectedSubmenu = submenu, errorMessage = null) }
    loadDataForSubmenu(submenu)
  }

  fun refreshCurrent() {
    scope.launch {
      if (repository == null) return@launch
      _state.update { it.copy(isLoading = true, errorMessage = null) }
      onRequestSessionRevalidation?.invoke()

      if (!isSessionAllowingDevCenter()) {
        val snap = currentSessionSnapshot()
        clearPrivilegedCaches(
          denialReason = snap?.developerCenterBlockReason() ?: "Otorisasi sesi ditolak.",
          clearUserData = snap?.shouldStopCloudSyncAndUserListeners == true,
        )
        return@launch
      }

      val fetchedAuthTime = authTimeProvider()
      if (fetchedAuthTime > 0L) {
        cachedAuthTimeSec = fetchedAuthTime
      }
      val derived = deriveAccessFromSession(latestSessionState)
      _state.update { it.copy(access = derived) }
      if (derived.canAccessDeveloperCenter) {
        refreshActiveSubmenuData(derived.role)
      } else {
        clearPrivilegedCaches(denialReason = derived.denialReason, clearUserData = false)
      }
    }
  }

  private fun refreshActiveSubmenuData(role: DevRole) {
    if (!isSessionAllowingDevCenter()) return
    loadDataForSubmenu(_state.value.selectedSubmenu)
    if (role == DevRole.OWNER_DEVELOPER) {
      loadAdminAccounts()
    }
  }

  private fun loadDataForSubmenu(submenu: DeveloperSubmenu) {
    val repo = repository ?: return
    val accessAtStart = _state.value.access
    if (!isSessionAllowingDevCenter() || !DeveloperRbacPolicy.canAccessSubmenu(accessAtStart, submenu)) return
    val epochAtStart = sessionEpoch

    scope.launch {
      _state.update { it.copy(isLoading = true, errorMessage = null) }
      when (submenu) {
        DeveloperSubmenu.DASHBOARD -> {
          val usersRes =
            if (DeveloperRbacPolicy.canReadUsersCatalog(accessAtStart)) repo.fetchRegisteredUsers(accessAtStart)
            else null
          val txRes =
            if (DeveloperRbacPolicy.canReadFinance(accessAtStart)) repo.fetchTransactions(accessAtStart)
            else null
          val logsRes =
            if (DeveloperRbacPolicy.canViewActivityLogs(accessAtStart)) repo.fetchActivityLogs(accessAtStart, 30L)
            else null
          val healthRes =
            if (DeveloperRbacPolicy.canViewAppHealth(accessAtStart)) repo.runAppHealthCheck(accessAtStart)
            else null
          val deletionRes =
            if (DeveloperRbacPolicy.canReadAccountDeletionReports(accessAtStart)) repo.fetchAccountDeletionRequests(accessAtStart)
            else null

          if (!isAsyncResultStillValid(epochAtStart, submenu)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            val currentAccess = curr.access
            curr.copy(
              isLoading = false,
              registeredUsers =
                if (DeveloperRbacPolicy.canReadUsersCatalog(currentAccess) && usersRes != null) {
                  usersRes.getOrElse { curr.registeredUsers }
                } else emptyList(),
              transactions =
                if (DeveloperRbacPolicy.canReadFinance(currentAccess) && txRes != null) {
                  txRes.getOrElse { curr.transactions }
                } else emptyList(),
              activityLogs =
                if (DeveloperRbacPolicy.canViewActivityLogs(currentAccess) && logsRes != null) {
                  logsRes.getOrElse { curr.activityLogs }
                } else emptyList(),
              accountDeletionRequests =
                if (DeveloperRbacPolicy.canReadAccountDeletionReports(currentAccess) && deletionRes != null) {
                  deletionRes.getOrElse { curr.accountDeletionRequests }
                } else emptyList(),
              appHealth =
                if (DeveloperRbacPolicy.canViewAppHealth(currentAccess) && healthRes != null) {
                  healthRes.getOrElse { curr.appHealth }
                } else com.example.data.model.AppHealthStatus(),
              errorMessage = usersRes?.exceptionOrNull()?.localizedMessage
                ?: txRes?.exceptionOrNull()?.localizedMessage
                ?: logsRes?.exceptionOrNull()?.localizedMessage
                ?: deletionRes?.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.ANALYTICS,
        DeveloperSubmenu.USER_MANAGEMENT,
        DeveloperSubmenu.DONATIONS_COINS -> {
          val usersRes =
            if (DeveloperRbacPolicy.canReadUsersCatalog(accessAtStart)) repo.fetchRegisteredUsers(accessAtStart)
            else null
          if (!isAsyncResultStillValid(epochAtStart, submenu)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            val currentAccess = curr.access
            curr.copy(
              isLoading = false,
              registeredUsers =
                if (DeveloperRbacPolicy.canReadUsersCatalog(currentAccess) && usersRes != null) {
                  usersRes.getOrElse { curr.registeredUsers }
                } else emptyList(),
              errorMessage = usersRes?.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.FINANCE -> {
          val res =
            if (DeveloperRbacPolicy.canReadFinance(accessAtStart)) repo.fetchTransactions(accessAtStart)
            else Result.failure(SecurityException("Izin keuangan diperlukan."))
          if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canReadFinance)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            curr.copy(
              isLoading = false,
              transactions = res.getOrElse { curr.transactions },
              errorMessage = res.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.PROMO_VOUCHERS -> {
          val res =
            if (DeveloperRbacPolicy.canReadVouchers(accessAtStart)) repo.fetchPromoVouchers(accessAtStart)
            else Result.failure(SecurityException("Izin voucher diperlukan."))
          if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canReadVouchers)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            curr.copy(
              isLoading = false,
              promoVouchers = res.getOrElse { curr.promoVouchers },
              errorMessage = res.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.FEEDBACK_SUPPORT -> {
          val ticketsRes =
            if (DeveloperRbacPolicy.canReadTickets(accessAtStart)) repo.fetchAllSupportTickets(accessAtStart)
            else null
          val usersRes =
            if (DeveloperRbacPolicy.canReadUsersCatalog(accessAtStart)) repo.fetchRegisteredUsers(accessAtStart)
            else null
          if (!isAsyncResultStillValid(epochAtStart, submenu)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            val currentAccess = curr.access
            curr.copy(
              isLoading = false,
              supportTickets =
                if (DeveloperRbacPolicy.canReadTickets(currentAccess) && ticketsRes != null) {
                  ticketsRes.getOrElse { curr.supportTickets }
                } else emptyList(),
              registeredUsers =
                if (DeveloperRbacPolicy.canReadUsersCatalog(currentAccess) && usersRes != null) {
                  usersRes.getOrElse { curr.registeredUsers }
                } else emptyList(),
              errorMessage = ticketsRes?.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.ACCOUNT_DELETION_REPORTS -> {
          val res =
            if (DeveloperRbacPolicy.canReadAccountDeletionReports(accessAtStart)) {
              repo.fetchAccountDeletionRequests(accessAtStart)
            } else {
              Result.failure(SecurityException("Izin laporan penghapusan akun diperlukan."))
            }
          if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canReadAccountDeletionReports)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            curr.copy(
              isLoading = false,
              accountDeletionRequests = res.getOrElse { curr.accountDeletionRequests },
              errorMessage = res.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.ADMIN_MANAGEMENT,
        DeveloperSubmenu.SECURITY_ACCESS -> {
          if (DeveloperRbacPolicy.canManageAdmins(accessAtStart)) {
            val res = repo.fetchAdminAccounts(accessAtStart)
            if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canManageAdmins)) {
              _state.update { it.copy(isLoading = false) }
              return@launch
            }
            _state.update { curr ->
              curr.copy(
                isLoading = false,
                adminAccounts = res.getOrElse { curr.adminAccounts },
                errorMessage = res.exceptionOrNull()?.localizedMessage,
              )
            }
          } else {
            _state.update { it.copy(isLoading = false) }
          }
        }
        DeveloperSubmenu.ACTIVITY_LOGS -> {
          val res =
            if (DeveloperRbacPolicy.canViewActivityLogs(accessAtStart)) repo.fetchActivityLogs(accessAtStart, 120L)
            else Result.failure(SecurityException("Izin VIEW_ACTIVITY_LOGS diperlukan."))
          if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canViewActivityLogs)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            curr.copy(
              isLoading = false,
              activityLogs = res.getOrElse { curr.activityLogs },
              errorMessage = res.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.DATABASE_BACKUP -> {
          if (DeveloperRbacPolicy.canManageBackups(accessAtStart)) {
            val res = repo.fetchDatabaseBackups(accessAtStart)
            if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canManageBackups)) {
              _state.update { it.copy(isLoading = false) }
              return@launch
            }
            _state.update { curr ->
              curr.copy(
                isLoading = false,
                backups = res.getOrElse { curr.backups },
                errorMessage = res.exceptionOrNull()?.localizedMessage,
              )
            }
          } else {
            _state.update { it.copy(isLoading = false) }
          }
        }
        DeveloperSubmenu.APP_HEALTH -> {
          val res =
            if (DeveloperRbacPolicy.canViewAppHealth(accessAtStart)) repo.runAppHealthCheck(accessAtStart)
            else Result.failure(SecurityException("Izin VIEW_APP_HEALTH diperlukan."))
          if (!isAsyncResultStillValid(epochAtStart, submenu, DeveloperRbacPolicy::canViewAppHealth)) {
            _state.update { it.copy(isLoading = false) }
            return@launch
          }
          _state.update { curr ->
            curr.copy(
              isLoading = false,
              appHealth = res.getOrElse { curr.appHealth },
              errorMessage = res.exceptionOrNull()?.localizedMessage,
            )
          }
        }
        DeveloperSubmenu.ANNOUNCEMENTS,
        DeveloperSubmenu.FEATURE_MANAGEMENT,
        DeveloperSubmenu.MAINTENANCE_MODE,
        DeveloperSubmenu.VERSION_CONTROL,
        DeveloperSubmenu.DEVELOPER_SETTINGS -> {
          _state.update { it.copy(isLoading = false) }
        }
      }
    }
  }

  private fun loadAdminAccounts() {
    val repo = repository ?: return
    val accessAtStart = _state.value.access
    if (!DeveloperRbacPolicy.canManageAdmins(accessAtStart)) return
    val epochAtStart = sessionEpoch
    scope.launch {
      val res = repo.fetchAdminAccounts(accessAtStart)
      if (!isAsyncResultStillValid(epochAtStart, permissionCheck = DeveloperRbacPolicy::canManageAdmins)) {
        return@launch
      }
      res.onSuccess { list -> _state.update { it.copy(adminAccounts = list) } }
    }
  }

  fun lookupUserByEmail(email: String) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val repo = repository ?: return
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canManageAdmins(access)) {
      onToastMessage("Hanya Owner Developer yang dapat mencari calon Admin.")
      return
    }
    val epochAtStart = sessionEpoch
    scope.launch {
      _state.update {
        it.copy(isSearchingAdminEmail = true, adminLookupResult = null, adminLookupMessage = null)
      }
      val res = repo.lookupRegisteredUserByEmail(access, email)
      if (!isAsyncResultStillValid(epochAtStart, permissionCheck = DeveloperRbacPolicy::canManageAdmins)) {
        _state.update { it.copy(isSearchingAdminEmail = false, adminLookupResult = null) }
        return@launch
      }
      res.onSuccess { user ->
        val msg =
          when {
            user == null ->
              "Email \"$email\" belum tercatat di pengguna terdaftar. Anda dapat langsung menambahkan Admin baru."
            user.uid == access.uid || user.email.equals(access.email, ignoreCase = true) ->
              "Email ini adalah akun Owner Developer dan tidak dapat dijadikan Admin."
            _state.value.adminAccounts.any {
              it.uid == user.uid || it.email.equals(user.email, ignoreCase = true)
            } ->
              "Akun ${user.effectiveName} sudah terdaftar di daftar Admin."
            else -> null
          }
        val validUser = if (msg == null) user else null
        _state.update {
          it.copy(
            isSearchingAdminEmail = false,
            adminLookupResult = validUser,
            adminLookupMessage = msg,
          )
        }
      }.onFailure { err ->
        _state.update {
          it.copy(
            isSearchingAdminEmail = false,
            adminLookupResult = null,
            adminLookupMessage = err.localizedMessage ?: "Gagal memeriksa akun di Cloud Firestore.",
          )
        }
      }
    }
  }

  fun clearAdminLookup() {
    _state.update { it.copy(adminLookupResult = null, adminLookupMessage = null, isSearchingAdminEmail = false) }
  }

  fun addAdminAccount(
    targetUser: RegisteredUserRecord,
    role: DevRole,
    permissions: Set<AdminPermission>,
    onSuccess: () -> Unit,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val repo = repository ?: return
    val access = _state.value.access
    scope.launch {
      val res = repo.addAdminAccount(access, targetUser, role, permissions)
      res.onSuccess {
        loadAdminAccounts()
        onToastMessage("Admin ${targetUser.effectiveName} berhasil ditambahkan.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal menambahkan Admin.")
      }
    }
  }

  fun updateAdminRoleAndPermissions(
    target: AdminAccountRecord,
    newRole: DevRole,
    newPermissions: Set<AdminPermission>,
    onSuccess: () -> Unit,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val repo = repository ?: return
    val access = _state.value.access
    scope.launch {
      val res = repo.updateAdminRoleAndPermissions(access, target, newRole, newPermissions)
      res.onSuccess {
        loadAdminAccounts()
        onToastMessage("Hak akses ${target.email} diperbarui.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal memperbarui hak akses Admin.")
      }
    }
  }

  fun setAdminStatus(target: AdminAccountRecord, newStatus: AdminAccountStatus) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val repo = repository ?: return
    val access = _state.value.access
    scope.launch {
      val res = repo.setAdminStatus(access, target, newStatus)
      res.onSuccess {
        loadAdminAccounts()
        onToastMessage("Status Admin ${target.email} diubah ke ${newStatus.label}.")
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal mengubah status Admin.")
      }
    }
  }

  fun revokeAdminAccess(target: AdminAccountRecord, onSuccess: () -> Unit) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val repo = repository ?: return
    val access = _state.value.access
    scope.launch {
      val res = repo.revokeAdminAccess(access, target)
      res.onSuccess {
        loadAdminAccounts()
        onToastMessage("Akses Admin ${target.email} telah dicabut sepenuhnya.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal mencabut akses Admin.")
      }
    }
  }

  fun updateUserAccountStatus(
    targetUser: RegisteredUserRecord,
    status: UserAccountStatus,
    reason: String,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canUpdateUserStatusTo(access, status)) {
      val required = if (status == UserAccountStatus.SUSPENDED) "DISABLE_USER" else "CHANGE_USER_STATUS"
      onToastMessage("Izin $required diperlukan untuk mengubah status akun ke ${status.label}.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.updateUserAccountStatus(access, targetUser, status, reason)
      res.onSuccess {
        loadDataForSubmenu(DeveloperSubmenu.USER_MANAGEMENT)
        onToastMessage("Status akun ${targetUser.effectiveName} diubah ke ${status.label}.")
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal mengubah status akun pengguna.")
      }
    }
  }

  fun deleteRegisteredUser(targetUser: RegisteredUserRecord) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canDeleteUser(access)) {
      onToastMessage("Izin DELETE_USER diperlukan untuk menghapus pengguna.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.deleteRegisteredUserRecord(access, targetUser)
      res.onSuccess {
        loadDataForSubmenu(DeveloperSubmenu.USER_MANAGEMENT)
        onToastMessage("Akun pengguna ${targetUser.effectiveName} telah dihapus dari daftar.")
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal menghapus akun pengguna.")
      }
    }
  }

  fun sendDonorAppreciation(
    targetUser: RegisteredUserRecord,
    title: String,
    body: String,
    onSuccess: () -> Unit,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canSendInboxMessage(access, "DONOR_APPRECIATION")) {
      onToastMessage("Izin VIEW_COIN_BUYERS diperlukan untuk mengirim ucapan apresiasi donatur.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.sendDonorAppreciation(access, targetUser, title, body)
      res.onSuccess {
        onToastMessage("Ucapan apresiasi terkirim ke kotak masuk ${targetUser.effectiveName}.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal mengirim ucapan apresiasi.")
      }
    }
  }

  fun sendDirectUserMessage(
    targetUid: String,
    targetEmail: String,
    targetLabel: String,
    title: String,
    body: String,
    category: String,
    onSuccess: () -> Unit,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canSendInboxMessage(access, category)) {
      onToastMessage("Anda tidak memiliki izin untuk mengirim pesan kategori $category.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res =
        repo.sendUserInboxMessage(
          actor = access,
          targetUid = targetUid,
          targetEmail = targetEmail,
          targetLabel = targetLabel,
          title = title,
          body = body,
          category = category,
          actionType = if (category == "SUPPORT_REPLY") "SEND_SUPPORT_REPLY" else "SEND_DIRECT_USER_MESSAGE",
        )
      res.onSuccess {
        onToastMessage("Pesan terkirim ke Kotak Masuk ${targetLabel.ifBlank { targetEmail.ifBlank { targetUid } }}.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal mengirim pesan ke kotak masuk pengguna.")
      }
    }
  }

  fun markInboxRead(messageId: String) {
    val repo = repository ?: return
    if (currentUserId.isBlank()) return
    val snap = currentSessionSnapshot()
    if (snap != null && !snap.canUseSupportAndInbox) return
    scope.launch {
      repo.markInboxMessageRead(currentUserId, messageId)
    }
  }

  fun savePromoVoucher(voucher: PromoVoucher, onSuccess: () -> Unit) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canSaveVoucher(access, voucher)) {
      val required =
        when {
          voucher.id.isBlank() -> "CREATE_VOUCHERS"
          !voucher.isActive -> "DISABLE_VOUCHERS"
          else -> "EDIT_VOUCHERS"
        }
      onToastMessage("Izin $required diperlukan untuk operasi voucher ini.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.savePromoVoucher(access, voucher)
      res.onSuccess {
        loadDataForSubmenu(DeveloperSubmenu.PROMO_VOUCHERS)
        onToastMessage("Voucher ${voucher.code} disimpan.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal menyimpan voucher.")
      }
    }
  }

  fun saveAnnouncement(item: AppAnnouncement, onSuccess: () -> Unit) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canSaveAnnouncement(access, item)) {
      val required = if (item.id.isBlank()) "CREATE_ANNOUNCEMENTS" else "EDIT_ANNOUNCEMENTS"
      onToastMessage("Izin $required diperlukan untuk menyimpan pengumuman.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.saveAnnouncement(access, item)
      res.onSuccess {
        onToastMessage("Pengumuman berhasil disimpan.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal menyimpan pengumuman.")
      }
    }
  }

  fun deleteAnnouncement(item: AppAnnouncement) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canDeleteAnnouncement(access)) {
      onToastMessage("Izin DELETE_ANNOUNCEMENTS diperlukan untuk menghapus pengumuman.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.deleteAnnouncement(access, item.id, item.title)
      res.onSuccess { onToastMessage("Pengumuman dihapus.") }
        .onFailure { err -> onToastMessage(err.localizedMessage ?: "Gagal menghapus pengumuman.") }
    }
  }

  fun submitUserSupportTicket(title: String, description: String, category: String, onSuccess: () -> Unit) {
    if (!_state.value.featureFlags.enableSupportTickets) {
      onToastMessage("Fitur Tiket & Bantuan sedang dinonaktifkan sementara oleh pengembang.")
      return
    }
    if (currentUserId.isBlank()) {
      onToastMessage("Masuk dengan akun Google untuk mengirim tiket feedback & support.")
      return
    }
    val snap = currentSessionSnapshot()
    if (snap != null && !snap.canUseSupportAndInbox) {
      onToastMessage(snap.supportBlockReason())
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res =
        repo.submitUserSupportTicket(
          userId = currentUserId,
          userEmail = currentUserEmail,
          userName = currentUserDisplayName.ifBlank { currentUserEmail },
          title = title,
          description = description,
          category = category,
        )
      res.onSuccess {
        onToastMessage("Feedback & laporan Anda berhasil dikirim ke Developer Center.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal mengirim feedback.")
      }
    }
  }

  fun updateSupportTicket(
    ticket: SupportTicket,
    newStatus: SupportTicketStatus,
    responseText: String,
    onSuccess: () -> Unit,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    val check = DeveloperRbacPolicy.validateTicketUpdate(access, ticket, newStatus, responseText)
    if (check.isFailure) {
      onToastMessage(check.exceptionOrNull()?.localizedMessage ?: "Izin pembaruan tiket ditolak.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.updateSupportTicket(access, ticket, newStatus, responseText)
      res.onSuccess {
        loadDataForSubmenu(DeveloperSubmenu.FEEDBACK_SUPPORT)
        onToastMessage("Tiket diperbarui ke ${newStatus.label}.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal memperbarui tiket.")
      }
    }
  }

  fun updateAccountDeletionRequestStatus(
    request: AccountDeletionRequestRecord,
    newStatus: AccountDeletionRequestStatus,
    adminNote: String,
    onSuccess: () -> Unit,
  ) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canUpdateAccountDeletionReports(access)) {
      onToastMessage("Izin pemrosesan laporan penghapusan akun diperlukan.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.updateAccountDeletionRequestStatus(access, request, newStatus, adminNote)
      res.onSuccess {
        loadDataForSubmenu(DeveloperSubmenu.ACCOUNT_DELETION_REPORTS)
        onToastMessage("Laporan penghapusan akun diperbarui ke ${newStatus.label}.")
        onSuccess()
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal memperbarui laporan penghapusan akun.")
      }
    }
  }

  fun saveFeatureFlags(flags: FeatureFlagsConfig) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canManageFeatureFlags(access)) {
      onToastMessage("Hanya Owner Developer yang dapat mengubah Feature Flags global.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.saveFeatureFlags(access, flags)
      res.onSuccess { onToastMessage("Konfigurasi Feature Management disimpan.") }
        .onFailure { err -> onToastMessage(err.localizedMessage ?: "Gagal menyimpan feature flags.") }
    }
  }

  fun saveMaintenanceConfig(config: MaintenanceConfig) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canManageMaintenance(access)) {
      onToastMessage("Hanya Owner Developer yang dapat mengubah Mode Maintenance.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.saveMaintenanceConfig(access, config)
      res.onSuccess {
        onToastMessage(
          if (config.isEnabled) "Mode Maintenance diaktifkan secara global."
          else "Mode Maintenance dinonaktifkan."
        )
      }.onFailure { err -> onToastMessage(err.localizedMessage ?: "Gagal memperbarui Mode Maintenance.") }
    }
  }

  fun saveReleaseVersion(record: ReleaseVersionRecord) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canManageVersionControl(access)) {
      onToastMessage("Hanya Owner Developer yang dapat mengubah Version Control.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.saveReleaseVersion(access, record)
      res.onSuccess { onToastMessage("Informasi Version Control disimpan.") }
        .onFailure { err -> onToastMessage(err.localizedMessage ?: "Gagal menyimpan versi.") }
    }
  }

  fun createDatabaseBackup(title: String) {
    if (!isSessionAllowingDevCenter()) {
      onToastMessage(currentSessionSnapshot()?.developerCenterBlockReason() ?: "Akses Developer Center ditolak.")
      return
    }
    val access = _state.value.access
    if (!DeveloperRbacPolicy.canManageBackups(access)) {
      onToastMessage("Hanya Owner Developer yang dapat membuat backup database.")
      return
    }
    val repo = repository ?: return
    scope.launch {
      val res = repo.createDatabaseBackupSnapshot(access, title)
      res.onSuccess {
        loadDataForSubmenu(DeveloperSubmenu.DATABASE_BACKUP)
        onToastMessage("Snapshot backup \"${it.title}\" berhasil dibuat.")
      }.onFailure { err ->
        onToastMessage(err.localizedMessage ?: "Gagal membuat backup database.")
      }
    }
  }

  fun recordRealDonationTransaction(tierId: String, tierTitle: String, amountIdr: Long, coinsGranted: Int) {
    val repo = repository ?: return
    if (currentUserId.isBlank()) return
    val snap = currentSessionSnapshot()
    if (snap != null && !snap.canPurchaseDonations) return
    scope.launch {
      repo.recordDonationTransaction(
        userId = currentUserId,
        userEmail = currentUserEmail,
        userName = currentUserDisplayName,
        tierId = tierId,
        tierTitle = tierTitle,
        amountIdr = amountIdr,
        coinsGranted = coinsGranted,
      )
    }
  }
}
