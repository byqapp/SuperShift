package com.example.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.PlayBillingManager
import com.example.data.local.AllowanceEntity
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.UserSettings
import com.example.data.model.AbsenceReason
import com.example.data.model.AdminPermission
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.BillingProductIds
import com.example.data.model.BillingUiState
import com.example.data.model.CustomShiftScheduleSlot
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DeveloperStatsSummary
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.DonorStatus
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.HorizonSummary
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.OtApprovalStatus
import com.example.data.model.OtCategory
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OvertimeRuleType
import com.example.data.model.ScheduleHorizon
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftHoursMode
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.SpecialLeaveType
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.SupportTicket
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserAccountStatus
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.UserInboxMessage
import com.example.data.remote.CloudSyncStatus
import com.example.data.remote.DeveloperCenterRepository
import com.example.data.repository.ScheduleDataBundle
import com.example.data.repository.ShiftRepository
import com.example.domain.DeveloperRbacPolicy
import com.example.domain.IosAuroraAccessState
import com.example.domain.IosAuroraTrialPolicy
import com.example.domain.LeaveCalculator
import com.example.domain.LeaveSummary
import com.example.domain.PremiumThemeTrialPolicy
import com.example.domain.SessionAccessSnapshot
import com.example.domain.SessionAuthorizationPolicy
import com.example.domain.ShiftScheduleTimeValidator
import com.example.notifications.ReminderAlarmController
import com.example.ui.i18n.appStringsFor
import com.example.ui.theme.AppThemeId
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingCoinConfirmation(
  val actionLabel: String,
  val cost: Int = 1,
  val onConfirm: () -> Unit,
)

data class CalendarUiState(
  val userEmail: String = "",
  val userDisplayName: String = "",
  val userPhotoUrl: String = "",
  val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.SYNCED,
  val viewedMonth: ShiftYearMonth = ShiftYearMonth.now(),
  val reportMonth: ShiftYearMonth = ShiftYearMonth.now(),
  val holidayYear: Int = ShiftDate.today().year,
  val settings: UserSettings =
    UserSettings(
      rotationStartDate = ShiftDate.today().toYearMonth().atDay(1),
      scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
      basicSalary = 0L,
      payrollCutoffDay = 1,
      enableBpjsKesehatan = false,
      enableBpjsJht = false,
      enableBpjsJp = false,
      enablePph21 = false,
      themeMode = ThemePreferenceMode.AUTO_SYSTEM,
      userName = "",
      userAge = "",
      customGreeting = "",
      defaultReminderMinutesBefore = 60,
      lastSyncStatus = "Memuat...",
      isShiftScheduleConfigured = false,
      isSalaryConfigured = false,
      setupTutorialCompleted = false,
    ),
  val todayScheduleInfo: DayScheduleInfo? = null,
  val yesterdayScheduleInfo: DayScheduleInfo? = null,
  val calendarDays: List<DayScheduleInfo> = emptyList(),
  val monthHolidays: List<DayScheduleInfo> = emptyList(),
  val horizonSummary: HorizonSummary? = null,
  val reportSummary: MonthlyReportSummary? = null,
  val yearHolidays: List<HolidayEntity> = emptyList(),
  val holidayMap: Map<String, HolidayEntity> = emptyMap(),
  val reminders: List<ReminderEntity> = emptyList(),
  val allowances: List<AllowanceEntity> = emptyList(),
  val customShiftTypes: List<CustomShiftTypeEntity> = emptyList(),
  val userCustomShiftPatterns: List<UserCustomShiftPattern> = emptyList(),
  val manualOtLogs: List<ManualOtLogEntity> = emptyList(),
  val overrideMap: Map<String, com.example.data.local.ShiftOverrideEntity> = emptyMap(),
  val attendanceMap: Map<String, com.example.data.local.AttendanceEntity> = emptyMap(),
  val selectedDateInfo: DayScheduleInfo? = null,
  val isSyncingHolidays: Boolean = false,
  val syncBannerMessage: String? = null,
  val billingState: BillingUiState = BillingUiState(),
  val showMembershipSheet: Boolean = false,
  val membershipPromptReason: String? = null,
  val isDeveloperAccount: Boolean = false,
  val developerStats: DeveloperStatsSummary? = null,
  val isLoadingDeveloperStats: Boolean = false,
  val showInsufficientCoinsDialog: Boolean = false,
  val insufficientCoinActionLabel: String? = null,
  val insufficientCoinCost: Int = 1,
  val pendingCoinConfirmation: PendingCoinConfirmation? = null,
  val leaveSummary: LeaveSummary = LeaveSummary(),
  val developerCenterState: DeveloperCenterUiState = DeveloperCenterUiState(),
  val userInboxMessages: List<UserInboxMessage> = emptyList(),
  val userAnnouncements: List<AppAnnouncement> = emptyList(),
  val userSupportTickets: List<SupportTicket> = emptyList(),
  val sessionState: StaffSessionValidationState? = null,
  val sessionAccess: SessionAccessSnapshot = SessionAccessSnapshot(),
  val isDeletingAccount: Boolean = false,
  val effectiveVersionName: String = com.example.BuildConfig.VERSION_NAME,
  val effectiveVersionCode: Int = com.example.BuildConfig.VERSION_CODE,
  val iosAuroraAccessState: IosAuroraAccessState = IosAuroraAccessState(),
  val premiumThemeAccessMap: Map<AppThemeId, IosAuroraAccessState> = emptyMap(),
) {
  val isIosAuroraActive: Boolean
    get() = iosAuroraAccessState.isEffectivelyActive
  val isVerifiedOwnerDeveloper: Boolean
    get() {
      val session = (sessionState as? StaffSessionValidationState.Authorized)?.session ?: return false
      return isDeveloperAccount &&
        sessionAccess.canAccessDeveloperCenter &&
        developerCenterState.access.isOwnerDeveloper &&
        developerCenterState.access.role == DevRole.OWNER_DEVELOPER &&
        DeveloperConfig.isOwnerEmail(session.email) &&
        session.authorized &&
        session.isOwner &&
        session.role == DevRole.OWNER_DEVELOPER &&
        !session.isRestricted &&
        session.accountStatus == UserAccountStatus.ACTIVE &&
        session.emailVerified
    }

  val hasUnlimitedCoins: Boolean
    get() = isVerifiedOwnerDeveloper

  val effectiveDonorStatus: DonorStatus
    get() =
      if (isVerifiedOwnerDeveloper) DonorStatus.LEGENDA_SUPERSHIFT
      else DonorStatus.fromDonation(settings.donationCount, settings.donationCoinsEarned)
}

private data class ModalAndCloudState(
  val billing: BillingUiState,
  val showSheet: Boolean,
  val reason: String?,
  val insufficientCoinRequest: Pair<String, Int>?,
  val pendingCoinConfirmation: PendingCoinConfirmation?,
  val isDeletingAccount: Boolean,
  val cloudSyncStatus: CloudSyncStatus,
  val clockMillis: Long,
)

private data class DeveloperUiSlice(
  val stats: DeveloperStatsSummary?,
  val isLoadingStats: Boolean,
  val centerState: DeveloperCenterUiState,
  val userInbox: List<UserInboxMessage>,
  val userAnnouncements: List<AppAnnouncement>,
  val userSupportTickets: List<SupportTicket>,
  val sessionState: StaffSessionValidationState?,
)

class ShiftViewModel(
  private val currentUserId: String,
  private val currentUserEmail: String,
  private val currentUserDisplayName: String,
  private val repository: ShiftRepository,
  private val billingManager: PlayBillingManager,
  private val alarmController: ReminderAlarmController,
  private val currentUserPhotoUrl: String = "",
  private val devCenterRepository: DeveloperCenterRepository? = null,
  private val sessionStateFlow: StateFlow<StaffSessionValidationState?> = MutableStateFlow(null),
  private val onRequestSessionRevalidation: (suspend () -> Unit)? = null,
  private val onSyncCloudRequested: (suspend () -> Result<Unit>)? = null,
  private val sessionAuthTimeSec: Long = 0L,
) : ViewModel() {

  private val viewedMonthFlow = MutableStateFlow(ShiftYearMonth.now())
  private val reportMonthFlow = MutableStateFlow(ShiftYearMonth.now())
  private val holidayYearFlow = MutableStateFlow(ShiftDate.today().year)
  private val selectedDateIsoFlow = MutableStateFlow<String?>(null)
  private val isSyncingFlow = MutableStateFlow(false)
  private val syncBannerFlow = MutableStateFlow<String?>(null)
  private val showMembershipSheetFlow = MutableStateFlow(false)
  private val membershipPromptReasonFlow = MutableStateFlow<String?>(null)
  private val developerStatsFlow = MutableStateFlow<DeveloperStatsSummary?>(null)
  private val isLoadingDevStatsFlow = MutableStateFlow(false)
  private val insufficientCoinRequestFlow = MutableStateFlow<Pair<String, Int>?>(null)
  private val pendingCoinConfirmationFlow = MutableStateFlow<PendingCoinConfirmation?>(null)
  private val isDeletingAccountFlow = MutableStateFlow(false)
  private val clockMillisFlow = MutableStateFlow(System.currentTimeMillis())

  val devCenterController =
    DeveloperCenterController(
      scope = viewModelScope,
      currentUserId = currentUserId,
      currentUserEmail = currentUserEmail,
      currentUserDisplayName = currentUserDisplayName,
      repository = devCenterRepository,
      onToastMessage = { msg -> syncBannerFlow.value = msg },
      onRequestSessionRevalidation = onRequestSessionRevalidation,
      authTimeProvider = {
        sessionAuthTimeSec.takeIf { it > 0L } ?: (System.currentTimeMillis() / 1000L)
      },
    )

  private val syncedYears = mutableSetOf<Int>()

  private val currentSessionAccess: SessionAccessSnapshot
    get() =
      SessionAuthorizationPolicy.evaluate(
        activeUid = currentUserId,
        sessionState = sessionStateFlow.value,
      )

  private val hasVerifiedDeveloperAccess: Boolean
    get() =
      devCenterRepository != null &&
        currentSessionAccess.canAccessDeveloperCenter &&
        devCenterController.state.value.access.canAccessDeveloperCenter

  private fun isStrictVerifiedOwner(): Boolean {
    val session = (sessionStateFlow.value as? StaffSessionValidationState.Authorized)?.session ?: return false
    val devAccess = devCenterController.state.value.access
    val snap = currentSessionAccess
    return hasVerifiedDeveloperAccess &&
      snap.canAccessDeveloperCenter &&
      devAccess.isOwnerDeveloper &&
      devAccess.role == DevRole.OWNER_DEVELOPER &&
      DeveloperConfig.isOwnerEmail(session.email) &&
      session.authorized &&
      session.isOwner &&
      session.role == DevRole.OWNER_DEVELOPER &&
      !session.isRestricted &&
      session.accountStatus == UserAccountStatus.ACTIVE &&
      session.emailVerified
  }

  private fun settingsSavedMessage(language: AppLanguage = uiState.value.settings.appLanguage): String =
    appStringsFor(language).settingsSavedSuccess

  private var lastSyncedSoundId: String? = null

  private fun syncReminderSoundChannelIfNeeded(reminderSoundId: String) {
    if (lastSyncedSoundId != reminderSoundId) {
      lastSyncedSoundId = reminderSoundId
      alarmController.onSoundPreferenceChanged(
        com.example.data.model.SuperShiftReminderSound.fromIdOrDefault(reminderSoundId)
      )
    }
  }

  init {
    if (devCenterRepository != null) {
      devCenterController.updateSessionValidationState(sessionStateFlow.value)
      devCenterController.start()
      viewModelScope.launch {
        sessionStateFlow.collect { latestSession ->
          handleSessionStateChanged(latestSession)
        }
      }
      viewModelScope.launch {
        repository.userSettings.collect { settings ->
          val now = System.currentTimeMillis()
          clockMillisFlow.value = now
          enforceLimitedThemeLockIfExpired(settings, now)
          syncReminderSoundChannelIfNeeded(settings.reminderSoundId)
          devCenterRepository.ensureCurrentProfileRegistered(
            uid = currentUserId,
            email = currentUserEmail,
            displayName = currentUserDisplayName,
            settings = settings,
          )
        }
      }
    } else {
      viewModelScope.launch {
        repository.userSettings.collect { settings ->
          val now = System.currentTimeMillis()
          clockMillisFlow.value = now
          enforceLimitedThemeLockIfExpired(settings, now)
          syncReminderSoundChannelIfNeeded(settings.reminderSoundId)
        }
      }
    }
    billingManager.onLocalBillingUpdated = {
      // Local billing persisted directly in DataStore
    }
    billingManager.onDonationConsumed = { productId, coinsGranted ->
      val access = currentSessionAccess
      if (!access.isSuspended && !access.isSessionRevoked && access.canPurchaseDonations) {
        val (tierTitle, amountIdr) =
          when (productId) {
            BillingProductIds.DONATE_COFFEE -> "Traktir Kopi" to 15_000L
            BillingProductIds.DONATE_MEAL -> "Traktir Makan Siang" to 35_000L
            BillingProductIds.DONATE_CHAMPION -> "Supporter Spesial" to 75_000L
            else -> "Donasi SuperShift" to 15_000L
          }
        devCenterController.recordRealDonationTransaction(
          tierId = productId,
          tierTitle = tierTitle,
          amountIdr = amountIdr,
          coinsGranted = coinsGranted,
        )
      }
    }

    val currentYear = ShiftDate.today().year
    ensureHolidaysLoadedForYear(currentYear, forceRefresh = false)
    ensureHolidaysLoadedForYear(currentYear + 1, forceRefresh = false)
    viewModelScope.launch {
      runCatching {
        repository.getEnabledRemindersOnce().forEach { reminder ->
          alarmController.scheduleReminder(reminder)
        }
      }
    }
    viewModelScope.launch {
      billingManager.events.collect { msg ->
        syncBannerFlow.value = msg
      }
    }
  }

  private suspend fun enforceLimitedThemeLockIfExpired(
    settings: UserSettings,
    nowMillis: Long,
  ) {
    val owner = isStrictVerifiedOwner()
    val auroraEval = IosAuroraTrialPolicy.evaluate(settings, owner, nowMillis)
    if (auroraEval.isLocked && settings.iosAuroraEnabled) {
      repository.updateIosAuroraEnabled(false)
    }
    if (!settings.iosAuroraEnabled && settings.themePreset.isLimitedPremiumTheme()) {
      val activeThemeId = AppThemeId.resolve(settings.themePreset, iosAuroraEnabled = false)
      val activeEval =
        PremiumThemeTrialPolicy.evaluateTheme(activeThemeId, settings, owner, nowMillis)
      if (activeEval.isLocked) {
        repository.updateThemePreset(AppThemePreset.DEFAULT)
      }
    }
  }

  private suspend fun handleSessionStateChanged(latestSession: StaffSessionValidationState?) {
    val snap =
      SessionAuthorizationPolicy.evaluate(
        activeUid = currentUserId,
        sessionState = latestSession,
      )
    devCenterController.updateSessionValidationState(latestSession)

    if (snap.shouldStopCloudSyncAndUserListeners) {
      developerStatsFlow.value = null
      isLoadingDevStatsFlow.value = false
      pendingCoinConfirmationFlow.value = null
      insufficientCoinRequestFlow.value = null
      showMembershipSheetFlow.value = false
    } else if (snap.shouldClearPrivilegedCaches) {
      developerStatsFlow.value = null
      isLoadingDevStatsFlow.value = false
      if (!snap.canSpendCoins) {
        pendingCoinConfirmationFlow.value = null
        insufficientCoinRequestFlow.value = null
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    billingManager.onLocalBillingUpdated = null
    billingManager.onDonationConsumed = null
    devCenterController.stop()
  }

  suspend fun prepareSignOut() {
    billingManager.onLocalBillingUpdated = null
    billingManager.onDonationConsumed = null
    devCenterController.stop()
    devCenterController.clearPrivilegedCaches(denialReason = null, clearUserData = true)
    developerStatsFlow.value = null
    isLoadingDevStatsFlow.value = false
    pendingCoinConfirmationFlow.value = null
    insufficientCoinRequestFlow.value = null
    showMembershipSheetFlow.value = false
  }

  fun deleteAccountAndData(
    consentAccepted: Boolean = true,
    consentText: String =
      "Saya menyetujui penghapusan akun Google yang terhubung di aplikasi ini beserta seluruh data terkait.",
    @Suppress("UNUSED_PARAMETER") onReauthenticate: suspend () -> Result<Unit> = { Result.success(Unit) },
    onFinalizeSessionSignOut: suspend () -> Unit,
    onFinished: (Result<Unit>) -> Unit,
  ) {
    if (isDeletingAccountFlow.value) return
    if (!consentAccepted) {
      val err = IllegalArgumentException("Checklist persetujuan penghapusan akun wajib dicentang terlebih dahulu.")
      syncBannerFlow.value = err.message
      onFinished(Result.failure(err))
      return
    }
    val authorizedSession = (sessionStateFlow.value as? StaffSessionValidationState.Authorized)?.session
    val isOwnerAccount =
      (authorizedSession != null &&
        authorizedSession.isOwner &&
        authorizedSession.role == DevRole.OWNER_DEVELOPER) ||
        DeveloperConfig.isOwnerEmail(currentUserEmail)
    if (isOwnerAccount) {
      val err =
        SecurityException(
          "Akun Owner Developer byqapp@gmail.com tidak dapat dihapus langsung untuk menjaga kunci otorisasi sistem."
        )
      syncBannerFlow.value = err.message
      onFinished(Result.failure(err))
      return
    }
    viewModelScope.launch {
      isDeletingAccountFlow.value = true
      var result: Result<Unit> = Result.failure(IllegalStateException("Proses dibatalkan."))
      try {
        val currentSettingsName = uiState.value.settings.userName
        val effectiveUserName =
          currentSettingsName.trim().ifBlank { currentUserDisplayName.trim() }
        val logConsentRes =
          devCenterRepository?.submitAccountDeletionRequest(
            userId = currentUserId,
            userEmail = currentUserEmail,
            userName = effectiveUserName,
            consentAccepted = consentAccepted,
            consentText = consentText,
            status = com.example.data.model.AccountDeletionRequestStatus.COMPLETED,
            deletedCloudAndLocal = true,
          ) ?: Result.success(Unit)
        if (logConsentRes.isFailure) {
          result = Result.failure(
            logConsentRes.exceptionOrNull()
              ?: IllegalStateException("Gagal mencatat persetujuan penghapusan akun.")
          )
        } else {
          runCatching {
            repository.getAllRemindersOnce().forEach { reminder ->
              alarmController.cancelReminder(reminder.id)
            }
          }
          val cloudRes = repository.deleteAccountCloudAndLocal(currentUserId)
          if (cloudRes.isSuccess) {
            prepareSignOut()
            onFinalizeSessionSignOut()
            result = Result.success(Unit)
          } else {
            result = cloudRes
          }
        }
      } catch (ce: kotlinx.coroutines.CancellationException) {
        throw ce
      } catch (e: Exception) {
        result = Result.failure(e)
      } finally {
        isDeletingAccountFlow.value = false
      }
      if (result.isFailure) {
        syncBannerFlow.value =
          result.exceptionOrNull()?.localizedMessage ?: "Gagal menghapus akun & data cloud."
      }
      onFinished(result)
    }
  }

  fun syncCloudNow() {
    viewModelScope.launch {
      val syncRes: Result<Unit> =
        if (onSyncCloudRequested != null) {
          onSyncCloudRequested.invoke()
        } else {
          runCatching { repository.syncSettingsToCloud() }
        }
      onRequestSessionRevalidation?.invoke()
      syncBannerFlow.value =
        if (syncRes.isSuccess) {
          "Sinkronisasi Cloud Firestore berhasil."
        } else {
          syncRes.exceptionOrNull()?.localizedMessage
            ?: "Gagal menyinkronkan data ke Cloud Firestore."
        }
    }
  }

  private val modalStateFlow =
    combine(
      combine(
        billingManager.billingState,
        showMembershipSheetFlow,
        membershipPromptReasonFlow,
      ) { billing, showSheet, reason ->
        Triple(billing, showSheet, reason)
      },
      insufficientCoinRequestFlow,
      pendingCoinConfirmationFlow,
      combine(
        isDeletingAccountFlow,
        repository.cloudSyncStatus,
        clockMillisFlow,
      ) { isDeleting, cloudSync, clockMillis ->
        Triple(isDeleting, cloudSync, clockMillis)
      },
    ) { triple, insufficientReq, pendingConfirm, sysTriple ->
      ModalAndCloudState(
        billing = triple.first,
        showSheet = triple.second,
        reason = triple.third,
        insufficientCoinRequest = insufficientReq,
        pendingCoinConfirmation = pendingConfirm,
        isDeletingAccount = sysTriple.first,
        cloudSyncStatus = sysTriple.second,
        clockMillis = sysTriple.third,
      )
    }

  private val developerStateFlow =
    combine(
      combine(
        developerStatsFlow,
        isLoadingDevStatsFlow,
        devCenterController.state,
        sessionStateFlow,
      ) { stats, loadingStats, centerState, session ->
        listOf(stats, loadingStats, centerState, session)
      },
      devCenterController.userInbox,
      combine(
        devCenterController.userAnnouncements,
        devCenterController.userSupportTickets,
      ) { announcements, tickets -> announcements to tickets },
    ) { quad, inbox, annAndTickets ->
      @Suppress("UNCHECKED_CAST")
      DeveloperUiSlice(
        stats = quad[0] as DeveloperStatsSummary?,
        isLoadingStats = quad[1] as Boolean,
        centerState = quad[2] as DeveloperCenterUiState,
        userInbox = inbox,
        userAnnouncements = annAndTickets.first,
        userSupportTickets = annAndTickets.second,
        sessionState = quad[3] as StaffSessionValidationState?,
      )
    }

  val uiState: StateFlow<CalendarUiState> =
    combine(
      repository.observeScheduleBundle(),
      viewedMonthFlow,
      reportMonthFlow,
      holidayYearFlow,
      selectedDateIsoFlow,
      isSyncingFlow,
      syncBannerFlow,
      modalStateFlow,
      developerStateFlow,
    ) { values ->
      val bundle = values[0] as ScheduleDataBundle
      val viewedMonth = values[1] as ShiftYearMonth
      val reportMonth = values[2] as ShiftYearMonth
      val holidayYear = values[3] as Int
      val selectedIso = values[4] as String?
      val isSyncing = values[5] as Boolean
      val syncBanner = values[6] as String?
      val modalAndCloud = values[7] as ModalAndCloudState
      val devSlice = values[8] as DeveloperUiSlice

      val today = ShiftDate.today()
      val reminderDates = bundle.remindersList.filter { it.isEnabled }.map { it.dateIso }.toSet()
      val customShiftMap = bundle.customShiftTypesList.associateBy { it.cloudId }
      val activeUserCustomPatterns =
        bundle.userCustomShiftPatternsList.filter {
          it.ownerUid.isBlank() || it.ownerUid == currentUserId
        }
      val manualOtByWorkDate = bundle.manualOtLogsList.groupBy { it.workDateIso }
      val fixedMonthlyAllowance =
        bundle.allowancesList
          .filter { AllowancePaymentType.fromNameOrDefault(it.paymentType) == AllowancePaymentType.MONTHLY_FIXED }
          .sumOf { it.amount }

      val todayScheduleInfo =
        repository.buildDayScheduleInfo(
          date = today,
          settings = bundle.settings,
          overrideMap = bundle.overrideMap,
          attendanceMap = bundle.attendanceMap,
          holidayMap = bundle.holidayMap,
          reminderDateSet = reminderDates,
          today = today,
          customShiftMap = customShiftMap,
          manualOtLogsForDay = manualOtByWorkDate[today.toIsoString()].orEmpty(),
          fixedMonthlyAllowance = fixedMonthlyAllowance,
          userCustomPatterns = activeUserCustomPatterns,
        )
      val yesterdayDate = today.plusDays(-1)
      val yesterdayScheduleInfo =
        repository.buildDayScheduleInfo(
          date = yesterdayDate,
          settings = bundle.settings,
          overrideMap = bundle.overrideMap,
          attendanceMap = bundle.attendanceMap,
          holidayMap = bundle.holidayMap,
          reminderDateSet = reminderDates,
          today = today,
          customShiftMap = customShiftMap,
          manualOtLogsForDay = manualOtByWorkDate[yesterdayDate.toIsoString()].orEmpty(),
          fixedMonthlyAllowance = fixedMonthlyAllowance,
          userCustomPatterns = activeUserCustomPatterns,
        )

      val daysInMonth = viewedMonth.lengthOfMonth()
      val calendarDays =
        (1..daysInMonth).map { day ->
          val d = viewedMonth.atDay(day)
          repository.buildDayScheduleInfo(
            date = d,
            settings = bundle.settings,
            overrideMap = bundle.overrideMap,
            attendanceMap = bundle.attendanceMap,
            holidayMap = bundle.holidayMap,
            reminderDateSet = reminderDates,
            today = today,
            customShiftMap = customShiftMap,
            manualOtLogsForDay = manualOtByWorkDate[d.toIsoString()].orEmpty(),
            fixedMonthlyAllowance = fixedMonthlyAllowance,
            userCustomPatterns = activeUserCustomPatterns,
          )
        }

      val monthHolidays = calendarDays.filter { it.holiday != null }
      val horizonSummary =
        repository.calculateHorizonSummary(
          settings = bundle.settings,
          overrideMap = bundle.overrideMap,
          holidayMap = bundle.holidayMap,
          customShiftMap = customShiftMap,
          userCustomPatterns = activeUserCustomPatterns,
        )
      val reportSummary =
        repository.calculateMonthlyReport(
          yearMonth = reportMonth,
          settings = bundle.settings,
          allowancesList = bundle.allowancesList,
          overrideMap = bundle.overrideMap,
          attendanceMap = bundle.attendanceMap,
          holidayMap = bundle.holidayMap,
          today = today,
          customShiftMap = customShiftMap,
          manualOtLogsList = bundle.manualOtLogsList,
          userCustomPatterns = activeUserCustomPatterns,
        )

      val yearHolidays = bundle.holidaysList.filter { it.year == holidayYear }

      val selectedDateInfo =
        selectedIso?.let { iso ->
          ShiftDate.parseIso(iso)?.let { parsed ->
            repository.buildDayScheduleInfo(
              date = parsed,
              settings = bundle.settings,
              overrideMap = bundle.overrideMap,
              attendanceMap = bundle.attendanceMap,
              holidayMap = bundle.holidayMap,
              reminderDateSet = reminderDates,
              today = today,
              customShiftMap = customShiftMap,
              manualOtLogsForDay = manualOtByWorkDate[iso].orEmpty(),
              fixedMonthlyAllowance = fixedMonthlyAllowance,
              userCustomPatterns = activeUserCustomPatterns,
            )
          }
        }

      val leaveSummary =
        LeaveCalculator.calculate(
          settings = bundle.settings,
          attendanceMap = bundle.attendanceMap,
          today = today,
        )

      val sessionAccess =
        SessionAuthorizationPolicy.evaluate(
          activeUid = currentUserId,
          sessionState = devSlice.sessionState,
        )
      val verifiedDevAccount =
        devCenterRepository != null &&
          sessionAccess.canAccessDeveloperCenter &&
          devSlice.centerState.access.canAccessDeveloperCenter

      val resolvedVersionName =
        devSlice.centerState.versionRecord.latestVersionName
          .trim()
          .ifBlank { com.example.BuildConfig.VERSION_NAME }
      val resolvedVersionCode =
        devSlice.centerState.versionRecord.latestVersionCode
          .takeIf { it > 0 }
          ?: com.example.BuildConfig.VERSION_CODE

      val verifiedOwner =
        verifiedDevAccount &&
          devSlice.centerState.access.isOwnerDeveloper &&
          devSlice.centerState.access.role == DevRole.OWNER_DEVELOPER &&
          (devSlice.sessionState as? StaffSessionValidationState.Authorized)?.session?.let { s ->
            com.example.data.model.DeveloperConfig.isOwnerEmail(s.email) &&
              s.authorized &&
              s.isOwner &&
              s.role == DevRole.OWNER_DEVELOPER &&
              !s.isRestricted &&
              s.accountStatus == UserAccountStatus.ACTIVE &&
              s.emailVerified
          } == true

      val auroraAccess =
        IosAuroraTrialPolicy.evaluate(
          settings = bundle.settings,
          isVerifiedOwnerDeveloper = verifiedOwner,
          nowMillis = modalAndCloud.clockMillis,
        )
      val premiumAccessMap =
        PremiumThemeTrialPolicy.evaluateAll(
          settings = bundle.settings,
          isVerifiedOwnerDeveloper = verifiedOwner,
          nowMillis = modalAndCloud.clockMillis,
        )

      CalendarUiState(
        userEmail = currentUserEmail,
        userDisplayName = currentUserDisplayName,
        userPhotoUrl = currentUserPhotoUrl,
        cloudSyncStatus = modalAndCloud.cloudSyncStatus,
        viewedMonth = viewedMonth,
        reportMonth = reportMonth,
        holidayYear = holidayYear,
        settings = bundle.settings,
        todayScheduleInfo = todayScheduleInfo,
        yesterdayScheduleInfo = yesterdayScheduleInfo,
        calendarDays = calendarDays,
        monthHolidays = monthHolidays,
        horizonSummary = horizonSummary,
        reportSummary = reportSummary,
        yearHolidays = yearHolidays,
        holidayMap = bundle.holidayMap,
        reminders = bundle.remindersList,
        allowances = bundle.allowancesList,
        customShiftTypes = bundle.customShiftTypesList,
        userCustomShiftPatterns = activeUserCustomPatterns,
        manualOtLogs = bundle.manualOtLogsList,
        overrideMap = bundle.overrideMap,
        attendanceMap = bundle.attendanceMap,
        selectedDateInfo = selectedDateInfo,
        isSyncingHolidays = isSyncing,
        syncBannerMessage = syncBanner,
        billingState = modalAndCloud.billing,
        showMembershipSheet = modalAndCloud.showSheet,
        membershipPromptReason = modalAndCloud.reason,
        isDeveloperAccount = verifiedDevAccount,
        developerStats = if (verifiedDevAccount) devSlice.stats else null,
        isLoadingDeveloperStats = verifiedDevAccount && devSlice.isLoadingStats,
        showInsufficientCoinsDialog = modalAndCloud.insufficientCoinRequest != null,
        insufficientCoinActionLabel = modalAndCloud.insufficientCoinRequest?.first,
        insufficientCoinCost = modalAndCloud.insufficientCoinRequest?.second ?: 1,
        pendingCoinConfirmation = modalAndCloud.pendingCoinConfirmation,
        leaveSummary = leaveSummary,
        developerCenterState = devSlice.centerState,
        userInboxMessages = devSlice.userInbox,
        userAnnouncements = devSlice.userAnnouncements,
        userSupportTickets = devSlice.userSupportTickets,
        sessionState = devSlice.sessionState,
        sessionAccess = sessionAccess,
        isDeletingAccount = modalAndCloud.isDeletingAccount,
        effectiveVersionName = resolvedVersionName,
        effectiveVersionCode = resolvedVersionCode,
        iosAuroraAccessState = auroraAccess,
        premiumThemeAccessMap = premiumAccessMap,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue =
        CalendarUiState(
          userEmail = currentUserEmail,
          userDisplayName = currentUserDisplayName,
          userPhotoUrl = currentUserPhotoUrl,
          isDeveloperAccount = false,
          sessionState = sessionStateFlow.value,
          sessionAccess =
            SessionAuthorizationPolicy.evaluate(
              activeUid = currentUserId,
              sessionState = sessionStateFlow.value,
            ),
        ),
    )

  fun changeViewedMonth(delta: Int) {
    val next = viewedMonthFlow.value.plusMonths(delta)
    viewedMonthFlow.value = next
    ensureHolidaysLoadedForYear(next.year, forceRefresh = false)
  }

  fun jumpToCurrentMonth() {
    val now = ShiftYearMonth.now()
    viewedMonthFlow.value = now
    ensureHolidaysLoadedForYear(now.year, forceRefresh = false)
  }

  fun jumpToMonth(yearMonth: ShiftYearMonth) {
    viewedMonthFlow.value = yearMonth
    ensureHolidaysLoadedForYear(yearMonth.year, forceRefresh = false)
  }

  fun changeReportMonth(delta: Int) {
    val next = reportMonthFlow.value.plusMonths(delta)
    reportMonthFlow.value = next
    ensureHolidaysLoadedForYear(next.year, forceRefresh = false)
    ensureHolidaysLoadedForYear(next.plusMonths(-1).year, forceRefresh = false)
  }

  fun jumpReportToCurrentMonth() {
    reportMonthFlow.value = ShiftYearMonth.now()
  }

  fun changeHolidayYear(year: Int) {
    holidayYearFlow.value = year
    ensureHolidaysLoadedForYear(year, forceRefresh = false)
  }

  fun syncHolidaysForYear(year: Int) {
    ensureHolidaysLoadedForYear(year, forceRefresh = true)
  }

  private fun ensureHolidaysLoadedForYear(year: Int, forceRefresh: Boolean) {
    if (!forceRefresh && syncedYears.contains(year)) return
    syncedYears.add(year)
    viewModelScope.launch {
      isSyncingFlow.value = true
      val message = repository.ensureHolidaysForYear(year, forceRefresh = forceRefresh)
      syncBannerFlow.value = message
      isSyncingFlow.value = false
    }
  }

  fun clearSyncBanner() {
    syncBannerFlow.value = null
  }

  fun showBannerMessage(message: String) {
    syncBannerFlow.value = message
  }

  fun openMembershipSheet(reason: String? = null) {
    if (!uiState.value.developerCenterState.featureFlags.enableDonations) {
      syncBannerFlow.value = "Fitur Donasi & Top-up Koin sedang dinonaktifkan sementara oleh pengembang."
      return
    }
    val snap = currentSessionAccess
    if (snap.isSuspended) {
      syncBannerFlow.value = snap.donationBlockReason()
      return
    }
    membershipPromptReasonFlow.value = reason
    showMembershipSheetFlow.value = true
    if (snap.canPurchaseDonations) {
      billingManager.queryAvailableProducts()
    }
  }

  fun dismissMembershipSheet() {
    showMembershipSheetFlow.value = false
    membershipPromptReasonFlow.value = null
  }

  fun dismissInsufficientCoinsDialog() {
    insufficientCoinRequestFlow.value = null
  }

  fun requestCoinConfirmation(
    actionLabel: String,
    cost: Int = 1,
    onConfirm: () -> Unit,
  ) {
    if (!uiState.value.developerCenterState.featureFlags.enableCoinsSystem) {
      onConfirm()
      return
    }
    val snap = currentSessionAccess
    if (!snap.canSpendCoins) {
      syncBannerFlow.value = snap.coinBlockReason()
      return
    }
    if (isStrictVerifiedOwner()) {
      onConfirm()
      return
    }
    if (uiState.value.settings.coinBalance < cost) {
      insufficientCoinRequestFlow.value = actionLabel to cost
      return
    }
    pendingCoinConfirmationFlow.value = PendingCoinConfirmation(actionLabel, cost, onConfirm)
  }

  fun confirmPendingCoinAction() {
    val pending = pendingCoinConfirmationFlow.value ?: return
    pendingCoinConfirmationFlow.value = null
    if (!uiState.value.developerCenterState.featureFlags.enableCoinsSystem) {
      pending.onConfirm()
      return
    }
    val snap = currentSessionAccess
    if (!snap.canSpendCoins) {
      syncBannerFlow.value = snap.coinBlockReason()
      return
    }
    pending.onConfirm()
  }

  fun dismissPendingCoinConfirmation() {
    pendingCoinConfirmationFlow.value = null
  }

  fun checkCanExportReport(actionLabel: String): Boolean {
    if (!uiState.value.developerCenterState.featureFlags.enablePayrollExport) {
      syncBannerFlow.value = "Ekspor laporan slip gaji sedang dinonaktifkan sementara oleh pengembang."
      return false
    }
    if (!uiState.value.developerCenterState.featureFlags.enableCoinsSystem) return true
    val snap = currentSessionAccess
    if (!snap.canSpendCoins) {
      syncBannerFlow.value = snap.coinBlockReason()
      return false
    }
    if (isStrictVerifiedOwner()) return true
    val hasCoins = uiState.value.settings.coinBalance >= com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT
    if (!hasCoins) {
      insufficientCoinRequestFlow.value = actionLabel to com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT
    }
    return hasCoins
  }

  suspend fun consumeReportExportCoin(actionLabel: String): Boolean {
    if (!uiState.value.developerCenterState.featureFlags.enablePayrollExport) {
      syncBannerFlow.value = "Ekspor laporan slip gaji sedang dinonaktifkan sementara oleh pengembang."
      return false
    }
    if (!uiState.value.developerCenterState.featureFlags.enableCoinsSystem) return true
    val snap = currentSessionAccess
    if (!snap.canSpendCoins) {
      syncBannerFlow.value = snap.coinBlockReason()
      return false
    }
    if (isStrictVerifiedOwner()) return true
    val deducted = repository.trySpendCoins(com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT)
    if (!deducted) {
      insufficientCoinRequestFlow.value = actionLabel to com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT
      return false
    }
    return true
  }

  fun redeemPromoVoucher(
    code: String,
    onResult: (Result<Int>) -> Unit = {},
  ) {
    val flags = uiState.value.developerCenterState.featureFlags
    if (!flags.enablePromoVouchers) {
      val err = IllegalStateException("Fitur penukaran voucher promo sedang dinonaktifkan sementara.")
      syncBannerFlow.value = err.message
      onResult(Result.failure(err))
      return
    }
    val repo = devCenterRepository
    if (repo == null || currentUserId.isBlank()) {
      val err = IllegalStateException("Layanan penukaran voucher tidak tersedia.")
      syncBannerFlow.value = err.message
      onResult(Result.failure(err))
      return
    }
    val snap = currentSessionAccess
    if (!snap.canSpendCoins) {
      val err = SecurityException(snap.coinBlockReason())
      syncBannerFlow.value = err.message
      onResult(Result.failure(err))
      return
    }
    viewModelScope.launch {
      val res = repo.redeemPromoVoucher(currentUserId, code, ShiftDate.today().toIsoString())
      res.onSuccess { bonusCoins ->
        if (bonusCoins > 0 && !isStrictVerifiedOwner()) {
          repository.grantPromoCoins(bonusCoins)
        }
        syncBannerFlow.value =
          if (uiState.value.settings.appLanguage == AppLanguage.ENGLISH) {
            "Promo voucher redeemed! +$bonusCoins bonus coins added."
          } else {
            "Voucher berhasil ditukar! +$bonusCoins koin bonus ditambahkan."
          }
      }.onFailure { err ->
        syncBannerFlow.value = err.localizedMessage ?: "Gagal menukar kode voucher."
      }
      onResult(res)
    }
  }

  fun purchaseMonthlyPremium(activity: Activity) {
    if (!uiState.value.developerCenterState.featureFlags.enableDonations) {
      syncBannerFlow.value = "Fitur donasi sedang dinonaktifkan sementara oleh pengembang."
      return
    }
    val snap = currentSessionAccess
    if (!snap.canPurchaseDonations) {
      syncBannerFlow.value = snap.donationBlockReason()
      return
    }
    billingManager.launchPurchase(activity, BillingProductIds.PREMIUM_MONTHLY)
  }

  fun purchaseLifetimePremium(activity: Activity) {
    if (!uiState.value.developerCenterState.featureFlags.enableDonations) {
      syncBannerFlow.value = "Fitur donasi sedang dinonaktifkan sementara oleh pengembang."
      return
    }
    val snap = currentSessionAccess
    if (!snap.canPurchaseDonations) {
      syncBannerFlow.value = snap.donationBlockReason()
      return
    }
    billingManager.launchPurchase(activity, BillingProductIds.PREMIUM_LIFETIME)
  }

  fun purchaseDonation(activity: Activity, productId: String) {
    if (!uiState.value.developerCenterState.featureFlags.enableDonations) {
      syncBannerFlow.value = "Fitur donasi sedang dinonaktifkan sementara oleh pengembang."
      return
    }
    val snap = currentSessionAccess
    if (!snap.canPurchaseDonations) {
      syncBannerFlow.value = snap.donationBlockReason()
      return
    }
    billingManager.launchPurchase(activity, productId)
  }

  fun restorePurchases() {
    val snap = currentSessionAccess
    if (!snap.canPurchaseDonations) {
      syncBannerFlow.value = snap.donationBlockReason()
      return
    }
    billingManager.refreshPurchases(notifyUser = true)
  }

  fun refreshBillingOnResume() {
    if (!currentSessionAccess.canPurchaseDonations) return
    billingManager.refreshPurchases(notifyUser = false)
  }

  fun selectDate(date: ShiftDate?) {
    selectedDateIsoFlow.value = date?.toIsoString()
  }

  fun setRotationStartDate(date: ShiftDate) {
    viewModelScope.launch {
      if (uiState.value.settings.shift62StartPhase != Shift62StartPhase.PAGI_1) {
        repository.updateShift62StartPhase(Shift62StartPhase.PAGI_1)
      }
      repository.updateRotationStartDate(date)
      viewedMonthFlow.value = date.toYearMonth()
      ensureHolidaysLoadedForYear(date.year, forceRefresh = false)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun setScheduleHorizon(horizon: ScheduleHorizon) {
    if (!uiState.value.settings.isShiftScheduleConfigured) {
      applyScheduleHorizon(horizon, chargeCoins = false)
      return
    }
    val actionLabel = "Generate Jadwal ${horizon.label}"
    requestCoinConfirmation(
      actionLabel = actionLabel,
      cost = com.example.data.model.CoinCosts.GENERATE_SCHEDULE,
    ) {
      applyScheduleHorizon(horizon, chargeCoins = true)
    }
  }

  private fun applyScheduleHorizon(horizon: ScheduleHorizon, chargeCoins: Boolean = true) {
    viewModelScope.launch {
      val coinsEnabled = chargeCoins && uiState.value.developerCenterState.featureFlags.enableCoinsSystem
      if (coinsEnabled) {
        val snap = currentSessionAccess
        if (!snap.canSpendCoins) {
          syncBannerFlow.value = snap.coinBlockReason()
          return@launch
        }
        if (!isStrictVerifiedOwner() &&
          !repository.trySpendCoins(com.example.data.model.CoinCosts.GENERATE_SCHEDULE)
        ) {
          insufficientCoinRequestFlow.value =
            "Generate Jadwal ${horizon.label}" to com.example.data.model.CoinCosts.GENERATE_SCHEDULE
          return@launch
        }
      }
      repository.updateScheduleHorizon(horizon)
      val startYm = uiState.value.settings.rotationStartDate.toYearMonth()
      val endYm = startYm.plusMonths(horizon.months - 1)
      if (viewedMonthFlow.value < startYm || viewedMonthFlow.value > endYm) {
        viewedMonthFlow.value = startYm
      }
      for (y in startYm.year..endYm.year) {
        ensureHolidaysLoadedForYear(y, forceRefresh = false)
      }
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun setShiftPatternSystem(system: ShiftPatternSystem) {
    val current = uiState.value.settings
    if (current.isShiftScheduleConfigured &&
      current.shiftPatternSystem == system &&
      !current.useCustomShiftMode &&
      current.selectedGlobalCustomShiftId.isBlank()
    ) {
      return
    }
    if (!current.isShiftScheduleConfigured) {
      applyShiftPatternSystem(system, chargeCoins = false)
      return
    }
    val actionLabel = "Ganti Pola Shift ke ${system.label}"
    requestCoinConfirmation(
      actionLabel = actionLabel,
      cost = com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN,
    ) {
      applyShiftPatternSystem(system, chargeCoins = true)
    }
  }

  private fun applyShiftPatternSystem(system: ShiftPatternSystem, chargeCoins: Boolean = true) {
    viewModelScope.launch {
      val coinsEnabled = chargeCoins && uiState.value.developerCenterState.featureFlags.enableCoinsSystem
      if (coinsEnabled) {
        val snap = currentSessionAccess
        if (!snap.canSpendCoins) {
          syncBannerFlow.value = snap.coinBlockReason()
          return@launch
        }
        if (!isStrictVerifiedOwner() &&
          !repository.trySpendCoins(com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN)
        ) {
          insufficientCoinRequestFlow.value =
            "Ganti Pola Shift ke ${system.label}" to com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN
          return@launch
        }
      }
      if (uiState.value.settings.useCustomShiftMode) {
        repository.setCustomShiftModeEnabled(false)
      }
      if (uiState.value.settings.selectedGlobalCustomShiftId.isNotBlank()) {
        repository.updateSelectedGlobalCustomShiftId("")
      }
      if (system == ShiftPatternSystem.SHIFT_6_2 &&
        uiState.value.settings.shift62StartPhase != Shift62StartPhase.PAGI_1
      ) {
        repository.updateShift62StartPhase(Shift62StartPhase.PAGI_1)
      }
      repository.updateShiftPatternSystem(system)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun selectGlobalCustomShift(cloudId: String) {
    val cleanId = cloudId.trim()
    if (cleanId.isBlank()) return
    val current = uiState.value.settings
    if (current.isShiftScheduleConfigured &&
      !current.useCustomShiftMode &&
      current.selectedGlobalCustomShiftId == cleanId
    ) {
      return
    }
    val shiftName =
      uiState.value.customShiftTypes.firstOrNull { it.cloudId == cleanId }?.name?.ifBlank { "Shift Kustom" }
        ?: "Shift Kustom"
    val actionLabel = "Ganti Pola Shift ke $shiftName"
    if (!current.isShiftScheduleConfigured) {
      applySelectGlobalCustomShift(cleanId, actionLabel, chargeCoins = false)
      return
    }
    requestCoinConfirmation(
      actionLabel = actionLabel,
      cost = com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN,
    ) {
      applySelectGlobalCustomShift(cleanId, actionLabel, chargeCoins = true)
    }
  }

  private fun applySelectGlobalCustomShift(
    cloudId: String,
    actionLabel: String,
    chargeCoins: Boolean = true,
  ) {
    viewModelScope.launch {
      val coinsEnabled = chargeCoins && uiState.value.developerCenterState.featureFlags.enableCoinsSystem
      if (coinsEnabled) {
        val snap = currentSessionAccess
        if (!snap.canSpendCoins) {
          syncBannerFlow.value = snap.coinBlockReason()
          return@launch
        }
        if (!isStrictVerifiedOwner() &&
          !repository.trySpendCoins(com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN)
        ) {
          insufficientCoinRequestFlow.value =
            actionLabel to com.example.data.model.CoinCosts.CHANGE_SHIFT_PATTERN
          return@launch
        }
      }
      if (uiState.value.settings.useCustomShiftMode) {
        repository.setCustomShiftModeEnabled(false)
      }
      repository.updateSelectedGlobalCustomShiftId(cloudId)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveUserCustomShift(
    id: String? = null,
    name: String,
    schedules: List<CustomShiftScheduleSlot>,
    cycleCount: Int,
    startDate: ShiftDate,
    applyToCalendar: Boolean,
    onResult: (Result<UserCustomShiftPattern>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        repository.saveUserCustomShiftPattern(
          id = id,
          ownerUid = currentUserId,
          name = name,
          schedules = schedules,
          cycleCount = cycleCount,
          startDate = startDate,
          applyToCalendar = applyToCalendar,
        )
      if (result.isSuccess) {
        val saved = result.getOrNull()
        if (applyToCalendar && saved != null) {
          viewedMonthFlow.value = saved.startDate.toYearMonth()
          for (y in saved.startDate.year..saved.endDate.year) {
            ensureHolidaysLoadedForYear(y, forceRefresh = false)
          }
          syncBannerFlow.value = settingsSavedMessage()
        } else {
          syncBannerFlow.value =
            if (uiState.value.settings.appLanguage == AppLanguage.ENGLISH) {
              "Custom shift pattern saved."
            } else {
              "Pola Custom Shift disimpan."
            }
        }
      } else {
        syncBannerFlow.value =
          result.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan pola Custom Shift."
      }
      onResult(result)
    }
  }

  fun applyUserCustomShift(
    patternId: String,
    onResult: (Result<UserCustomShiftPattern>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        repository.applyUserCustomShiftPattern(
          patternId = patternId,
          ownerUid = currentUserId,
        )
      if (result.isSuccess) {
        val applied = result.getOrNull()
        if (applied != null) {
          viewedMonthFlow.value = applied.startDate.toYearMonth()
          for (y in applied.startDate.year..applied.endDate.year) {
            ensureHolidaysLoadedForYear(y, forceRefresh = false)
          }
        }
        syncBannerFlow.value = settingsSavedMessage()
      } else {
        syncBannerFlow.value =
          result.exceptionOrNull()?.localizedMessage ?: "Gagal menerapkan pola Custom Shift."
      }
      onResult(result)
    }
  }

  fun deactivateUserCustomShift(
    patternId: String,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        repository.deactivateUserCustomShiftPattern(
          patternId = patternId,
          ownerUid = currentUserId,
        )
      syncBannerFlow.value =
        if (result.isSuccess) settingsSavedMessage()
        else result.exceptionOrNull()?.localizedMessage ?: "Gagal menonaktifkan Custom Shift."
      onResult(result)
    }
  }

  fun duplicateUserCustomShift(
    patternId: String,
    onResult: (Result<UserCustomShiftPattern>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        repository.duplicateUserCustomShiftPattern(
          patternId = patternId,
          ownerUid = currentUserId,
        )
      syncBannerFlow.value =
        if (result.isSuccess) {
          if (uiState.value.settings.appLanguage == AppLanguage.ENGLISH) {
            "Custom shift pattern duplicated."
          } else {
            "Pola Custom Shift diduplikasi."
          }
        } else {
          result.exceptionOrNull()?.localizedMessage ?: "Gagal menduplikasi Custom Shift."
        }
      onResult(result)
    }
  }

  fun deleteUserCustomShift(
    patternId: String,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        repository.deleteUserCustomShiftPattern(
          patternId = patternId,
          ownerUid = currentUserId,
        )
      syncBannerFlow.value =
        if (result.isSuccess) {
          if (uiState.value.settings.appLanguage == AppLanguage.ENGLISH) {
            "Custom shift pattern deleted."
          } else {
            "Pola Custom Shift dihapus."
          }
        } else {
          result.exceptionOrNull()?.localizedMessage ?: "Gagal menghapus Custom Shift."
        }
      onResult(result)
    }
  }

  fun disableCustomShiftMode() {
    viewModelScope.launch {
      repository.setCustomShiftModeEnabled(false)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun setShift62StartPhase(@Suppress("UNUSED_PARAMETER") phase: Shift62StartPhase) {
    viewModelScope.launch {
      repository.updateShift62StartPhase(Shift62StartPhase.PAGI_1)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveShift62Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    soreStartMinutes: Int,
    soreEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ) {
    val err =
      ShiftScheduleTimeValidator.validateShift62Times(
        pagiStartMinutes = pagiStartMinutes,
        pagiEndMinutes = pagiEndMinutes,
        soreStartMinutes = soreStartMinutes,
        soreEndMinutes = soreEndMinutes,
        malamStartMinutes = malamStartMinutes,
        malamEndMinutes = malamEndMinutes,
      )
    if (err != null) {
      syncBannerFlow.value = err
      return
    }
    viewModelScope.launch {
      repository.updateShift62Times(
        pagiStartMinutes = pagiStartMinutes,
        pagiEndMinutes = pagiEndMinutes,
        soreStartMinutes = soreStartMinutes,
        soreEndMinutes = soreEndMinutes,
        malamStartMinutes = malamStartMinutes,
        malamEndMinutes = malamEndMinutes,
      )
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveShift42Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ) {
    val err =
      ShiftScheduleTimeValidator.validateShift42Times(
        pagiStartMinutes = pagiStartMinutes,
        pagiEndMinutes = pagiEndMinutes,
        malamStartMinutes = malamStartMinutes,
        malamEndMinutes = malamEndMinutes,
      )
    if (err != null) {
      syncBannerFlow.value = err
      return
    }
    viewModelScope.launch {
      repository.updateShift42Times(
        pagiStartMinutes = pagiStartMinutes,
        pagiEndMinutes = pagiEndMinutes,
        malamStartMinutes = malamStartMinutes,
        malamEndMinutes = malamEndMinutes,
      )
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveShift52Times(
    workStartMinutes: Int,
    workEndMinutes: Int,
    breakMinutes: Int,
  ) {
    val err =
      ShiftScheduleTimeValidator.validateShift52Times(
        workStartMinutes = workStartMinutes,
        workEndMinutes = workEndMinutes,
        breakMinutes = breakMinutes,
      )
    if (err != null) {
      syncBannerFlow.value = err
      return
    }
    viewModelScope.launch {
      repository.updateShift52Times(
        workStartMinutes = workStartMinutes,
        workEndMinutes = workEndMinutes,
        breakMinutes = breakMinutes,
      )
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveOtPolicy(policy: OtPolicyConfig) {
    viewModelScope.launch {
      repository.updateOtPolicy(policy)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun setShiftOverride(date: ShiftDate, shiftType: ShiftType, note: String) {
    viewModelScope.launch { repository.setShiftOverride(date, shiftType, note) }
  }

  fun setCustomShiftOverride(date: ShiftDate, rawShiftType: String, note: String) {
    viewModelScope.launch { repository.setShiftOverrideRaw(date, rawShiftType, note) }
  }

  fun clearShiftOverride(date: ShiftDate) {
    viewModelScope.launch { repository.clearShiftOverride(date) }
  }

  fun confirmAttendance(
    date: ShiftDate,
    attended: Boolean,
    reason: AbsenceReason? = null,
    startTimeMinutes: Int? = null,
    endTimeMinutes: Int? = null,
    breakMinutes: Int? = null,
    specialLeaveType: SpecialLeaveType? = null,
  ) {
    viewModelScope.launch {
      repository.confirmAttendance(
        date = date,
        attended = attended,
        absenceReason = reason,
        startTimeMinutes = startTimeMinutes,
        endTimeMinutes = endTimeMinutes,
        breakMinutes = breakMinutes,
        specialLeaveType = specialLeaveType,
      )
    }
  }

  fun clearAttendance(date: ShiftDate) {
    viewModelScope.launch { repository.clearAttendance(date) }
  }

  fun saveAnnualLeaveSettings(
    baseQuota: Int,
    autoAccrualEnabled: Boolean,
    accrualDay: Int,
    accrualAmount: Int,
    accrualStartDate: ShiftDate,
  ) {
    viewModelScope.launch {
      repository.updateAnnualLeaveSettings(
        baseQuota = baseQuota,
        autoAccrualEnabled = autoAccrualEnabled,
        accrualDay = accrualDay,
        accrualAmount = accrualAmount,
        accrualStartDate = accrualStartDate,
      )
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun addAnnualLeaveQuota(deltaDays: Int) {
    viewModelScope.launch {
      repository.addAnnualLeaveQuota(deltaDays)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun applyLeaveForDate(
    startDate: ShiftDate,
    daysCount: Int = 1,
    specialLeaveType: SpecialLeaveType? = null,
    allowOverwriteStartDate: Boolean = false,
  ) {
    viewModelScope.launch {
      val res =
        repository.applyLeaveRange(
          startDate = startDate,
          daysCount = daysCount,
          specialLeaveType = specialLeaveType,
          allowOverwriteStartDate = allowOverwriteStartDate,
        )
      if (res.isSuccess) {
        val appliedDates = res.getOrNull().orEmpty()
        val appliedDays = appliedDates.size.takeIf { it > 0 } ?: daysCount
        val endDate = appliedDates.maxOrNull() ?: startDate.plusDays((appliedDays - 1).coerceAtLeast(0))
        for (yr in startDate.year..endDate.year) {
          ensureHolidaysLoadedForYear(yr, forceRefresh = false)
        }
        val isEn = uiState.value.settings.appLanguage == AppLanguage.ENGLISH
        syncBannerFlow.value =
          if (isEn) "Leave marked on calendar ($appliedDays work day(s), Off days skipped)."
          else "Cuti ditandai di kalender ($appliedDays hari kerja, hari Off dilangkahi)."
      } else {
        syncBannerFlow.value =
          res.exceptionOrNull()?.localizedMessage ?: "Gagal menerapkan cuti ke kalender."
      }
    }
  }

  fun saveManualOt(
    id: Long = 0L,
    workDate: ShiftDate,
    otStartDate: ShiftDate,
    startTimeMinutes: Int,
    endDate: ShiftDate,
    endTimeMinutes: Int,
    breakMinutes: Int,
    reason: String,
    category: OtCategory,
    approvalStatus: OtApprovalStatus,
    manualPayAmount: Long? = null,
    onResult: (Result<ManualOtLogEntity>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        repository.saveManualOtLog(
          id = id,
          workDate = workDate,
          otStartDate = otStartDate,
          startTimeMinutes = startTimeMinutes,
          endDate = endDate,
          endTimeMinutes = endTimeMinutes,
          breakMinutes = breakMinutes,
          reason = reason,
          category = category,
          approvalStatus = approvalStatus,
          manualPayAmount = manualPayAmount,
        )
      if (result.isSuccess) {
        syncBannerFlow.value =
          if (id > 0L) "Catatan OT berhasil diperbarui." else "Catatan OT berhasil disimpan."
      } else {
        syncBannerFlow.value = result.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan OT."
      }
      onResult(result)
    }
  }

  fun deleteManualOt(id: Long) {
    viewModelScope.launch {
      repository.deleteManualOtLog(id)
      syncBannerFlow.value = "Catatan OT dihapus."
    }
  }

  fun saveManualHoliday(date: ShiftDate, name: String, isNational: Boolean) {
    viewModelScope.launch {
      repository.saveManualHoliday(date, name, isNational)
      holidayYearFlow.value = date.year
    }
  }

  fun deleteHoliday(holiday: HolidayEntity) {
    viewModelScope.launch { repository.deleteHoliday(holiday) }
  }

  fun saveBasicSalary(basicSalary: Long) {
    if (!uiState.value.settings.isSalaryConfigured) {
      applySaveBasicSalary(basicSalary, chargeCoins = false)
      return
    }
    requestCoinConfirmation(
      actionLabel = "Simpan Gaji Pokok",
      cost = com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE,
    ) {
      applySaveBasicSalary(basicSalary, chargeCoins = true)
    }
  }

  private fun applySaveBasicSalary(basicSalary: Long, chargeCoins: Boolean = true) {
    viewModelScope.launch {
      val coinsEnabled = chargeCoins && uiState.value.developerCenterState.featureFlags.enableCoinsSystem
      if (coinsEnabled) {
        val snap = currentSessionAccess
        if (!snap.canSpendCoins) {
          syncBannerFlow.value = snap.coinBlockReason()
          return@launch
        }
        if (!isStrictVerifiedOwner() &&
          !repository.trySpendCoins(com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE)
        ) {
          insufficientCoinRequestFlow.value =
            "Ubah Gaji Pokok" to com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE
          return@launch
        }
      }
      repository.updateBasicSalary(basicSalary)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveAllowance(id: Long = 0L, name: String, amount: Long, type: AllowancePaymentType) {
    val label = if (id > 0L) "Ubah Tunjangan \"$name\"" else "Tambah Tunjangan \"$name\""
    requestCoinConfirmation(
      actionLabel = label,
      cost = com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE,
    ) {
      applySaveAllowance(id, name, amount, type)
    }
  }

  private fun applySaveAllowance(id: Long, name: String, amount: Long, type: AllowancePaymentType) {
    viewModelScope.launch {
      val coinsEnabled = uiState.value.developerCenterState.featureFlags.enableCoinsSystem
      if (coinsEnabled) {
        val snap = currentSessionAccess
        if (!snap.canSpendCoins) {
          syncBannerFlow.value = snap.coinBlockReason()
          return@launch
        }
        if (!isStrictVerifiedOwner() &&
          !repository.trySpendCoins(com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE)
        ) {
          insufficientCoinRequestFlow.value =
            (if (id > 0L) "Ubah Tunjangan" else "Tambah Tunjangan") to com.example.data.model.CoinCosts.MODIFY_SALARY_OR_ALLOWANCE
          return@launch
        }
      }
      repository.upsertAllowance(id, name, amount, type)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun deleteAllowance(id: Long) {
    viewModelScope.launch {
      repository.deleteAllowance(id)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun savePayrollCutoffDay(cutoffDay: Int) {
    viewModelScope.launch {
      repository.updatePayrollCutoffDay(cutoffDay)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun savePaydayDayOfMonth(dayOfMonth: Int) {
    viewModelScope.launch {
      repository.updatePaydayDayOfMonth(dayOfMonth)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveHomeHeroCardStyle(style: HomeHeroCardStyle) {
    viewModelScope.launch {
      repository.updateHomeHeroCardStyle(style)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveDeductionToggles(
    bpjsKesehatan: Boolean,
    bpjsJht: Boolean,
    bpjsJp: Boolean,
    pph21: Boolean,
  ) {
    viewModelScope.launch {
      repository.updateDeductionToggles(bpjsKesehatan, bpjsJht, bpjsJp, pph21)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveThemeMode(mode: ThemePreferenceMode) {
    viewModelScope.launch {
      repository.updateThemeMode(mode)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveThemePreset(
    preset: AppThemePreset,
    explicitMode: ThemePreferenceMode? = null,
  ) {
    if (preset.isLimitedPremiumTheme()) {
      val themeId = AppThemeId.resolve(preset, iosAuroraEnabled = false)
      togglePremiumTheme(themeId = themeId, enable = true, explicitMode = explicitMode)
      return
    }
    viewModelScope.launch {
      repository.selectThemePresetWithMode(preset, explicitMode)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveTextScale(scale: TextScaleOption) {
    viewModelScope.launch {
      repository.updateTextScale(scale)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveAppLanguage(language: AppLanguage) {
    viewModelScope.launch {
      repository.updateAppLanguage(language)
      syncBannerFlow.value = settingsSavedMessage(language)
    }
  }

  fun saveLiquidGlassEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updateLiquidGlassEnabled(enabled)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveGlassTransparencyForTheme(
    themeKey: String,
    level: Float,
    showFeedback: Boolean = false,
  ) {
    viewModelScope.launch {
      repository.updateGlassTransparencyForTheme(themeKey, level)
      if (showFeedback) {
        syncBannerFlow.value = settingsSavedMessage()
      }
    }
  }

  fun resetGlassTransparencyLevels() {
    viewModelScope.launch {
      repository.resetGlassTransparencyLevels()
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  private fun themeDisplayName(themeId: AppThemeId): String =
    when (themeId) {
      AppThemeId.IOS_AURORA -> "iOS Aurora"
      AppThemeId.INDUSTRIAL_COMMAND -> "Industrial Command"
      AppThemeId.PASTEL_DREAM -> "Pastel Dream"
      AppThemeId.OBSIDIAN_YELLOW_GLASS -> "Obsidian Yellow Glass"
      AppThemeId.DEFAULT -> "Default"
    }

  fun refreshPremiumThemeTrialStates(nowMillis: Long = System.currentTimeMillis()) {
    clockMillisFlow.value = nowMillis
    val settings = uiState.value.settings
    val owner = isStrictVerifiedOwner()
    val isEn = settings.appLanguage == AppLanguage.ENGLISH

    val auroraAccess = IosAuroraTrialPolicy.evaluate(settings, owner, nowMillis)
    if (auroraAccess.isLocked && settings.iosAuroraEnabled) {
      viewModelScope.launch {
        repository.updateIosAuroraEnabled(false)
        syncBannerFlow.value =
          if (isEn) "Your 12-hour iOS Aurora trial has ended. Unlock permanently for 10 Coins."
          else "Masa percobaan 12 jam tema iOS Aurora telah berakhir. Buka permanen dengan 10 Koin."
      }
      return
    }

    if (!settings.iosAuroraEnabled && settings.themePreset.isLimitedPremiumTheme()) {
      val activeThemeId = AppThemeId.resolve(settings.themePreset, iosAuroraEnabled = false)
      val activeAccess =
        PremiumThemeTrialPolicy.evaluateTheme(activeThemeId, settings, owner, nowMillis)
      if (activeAccess.isLocked) {
        val label = themeDisplayName(activeThemeId)
        viewModelScope.launch {
          repository.updateThemePreset(AppThemePreset.DEFAULT)
          syncBannerFlow.value =
            if (isEn) "Your 12-hour $label trial has ended. Unlock permanently for 10 Coins."
            else "Masa percobaan 12 jam tema $label telah berakhir. Buka permanen dengan 10 Koin."
        }
      }
    }
  }

  fun refreshIosAuroraTrialState(nowMillis: Long = System.currentTimeMillis()) {
    refreshPremiumThemeTrialStates(nowMillis)
  }

  fun togglePremiumTheme(
    themeId: AppThemeId,
    enable: Boolean,
    explicitMode: ThemePreferenceMode? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    clockMillisFlow.value = nowMillis
    if (themeId == AppThemeId.DEFAULT) {
      viewModelScope.launch {
        repository.selectThemePresetWithMode(AppThemePreset.DEFAULT, explicitMode)
        syncBannerFlow.value = settingsSavedMessage()
      }
      return
    }

    val settings = uiState.value.settings
    val isEn = settings.appLanguage == AppLanguage.ENGLISH
    val preset = PremiumThemeTrialPolicy.presetFor(themeId)
    val themeName = themeDisplayName(themeId)

    if (isStrictVerifiedOwner()) {
      viewModelScope.launch {
        if (themeId == AppThemeId.IOS_AURORA) {
          repository.updateIosAuroraEnabled(enable)
        } else if (enable) {
          repository.selectThemePresetWithMode(preset, explicitMode)
        } else {
          repository.selectThemePresetWithMode(AppThemePreset.DEFAULT, explicitMode)
        }
        syncBannerFlow.value = settingsSavedMessage()
      }
      return
    }

    if (!enable) {
      viewModelScope.launch {
        if (themeId == AppThemeId.IOS_AURORA) {
          repository.updateIosAuroraEnabled(false)
        } else {
          repository.selectThemePresetWithMode(AppThemePreset.DEFAULT, explicitMode)
        }
        syncBannerFlow.value = settingsSavedMessage()
      }
      return
    }

    val access =
      PremiumThemeTrialPolicy.evaluateTheme(
        themeId = themeId,
        settings = settings,
        isVerifiedOwnerDeveloper = false,
        nowMillis = nowMillis,
      )
    when {
      access.isPermanentlyUnlocked || access.isTrialActive -> {
        viewModelScope.launch {
          if (themeId == AppThemeId.IOS_AURORA) {
            repository.updateIosAuroraEnabled(true)
          } else {
            repository.selectThemePresetWithMode(preset, explicitMode)
          }
          syncBannerFlow.value = settingsSavedMessage()
        }
      }
      access.hasNeverStartedTrial -> {
        viewModelScope.launch {
          if (themeId == AppThemeId.IOS_AURORA) {
            repository.startIosAuroraTrialAndEnable(nowMillis)
          } else {
            repository.startPremiumThemeTrialAndEnable(preset, nowMillis, explicitMode)
          }
          syncBannerFlow.value =
            if (isEn) "$themeName active (12h free trial started)"
            else "Tema $themeName aktif (Percobaan gratis 12 jam dimulai)"
        }
      }
      else -> {
        unlockPremiumThemeWithCoins(themeId, explicitMode)
      }
    }
  }

  fun unlockPremiumThemeWithCoins(
    themeId: AppThemeId,
    explicitMode: ThemePreferenceMode? = null,
  ) {
    if (themeId == AppThemeId.DEFAULT) return
    val settings = uiState.value.settings
    val isEn = settings.appLanguage == AppLanguage.ENGLISH
    val preset = PremiumThemeTrialPolicy.presetFor(themeId)
    val themeName = themeDisplayName(themeId)

    if (isStrictVerifiedOwner()) {
      viewModelScope.launch {
        if (themeId == AppThemeId.IOS_AURORA) {
          repository.updateIosAuroraEnabled(true)
        } else {
          repository.selectThemePresetWithMode(preset, explicitMode)
        }
        syncBannerFlow.value = settingsSavedMessage()
      }
      return
    }

    val access =
      PremiumThemeTrialPolicy.evaluateTheme(
        themeId = themeId,
        settings = settings,
        isVerifiedOwnerDeveloper = false,
      )
    if (access.isPermanentlyUnlocked) {
      viewModelScope.launch {
        if (themeId == AppThemeId.IOS_AURORA) {
          repository.updateIosAuroraEnabled(true)
        } else {
          repository.selectThemePresetWithMode(preset, explicitMode)
        }
        syncBannerFlow.value = settingsSavedMessage()
      }
      return
    }

    val actionLabel =
      if (isEn) "Unlock $themeName Theme Permanently (10 Coins)"
      else "Buka Tema $themeName Permanen (10 Koin)"
    val snap = currentSessionAccess
    if (!snap.canSpendCoins) {
      syncBannerFlow.value = snap.coinBlockReason()
      return
    }
    val cost = com.example.data.model.CoinCosts.UNLOCK_IOS_AURORA
    if (settings.coinBalance < cost) {
      insufficientCoinRequestFlow.value = actionLabel to cost
      return
    }
    pendingCoinConfirmationFlow.value =
      PendingCoinConfirmation(actionLabel = actionLabel, cost = cost) {
        applyUnlockPremiumThemeWithCoins(themeId, explicitMode, actionLabel)
      }
  }

  private fun applyUnlockPremiumThemeWithCoins(
    themeId: AppThemeId,
    explicitMode: ThemePreferenceMode?,
    actionLabel: String,
  ) {
    viewModelScope.launch {
      val snap = currentSessionAccess
      if (!snap.canSpendCoins) {
        syncBannerFlow.value = snap.coinBlockReason()
        return@launch
      }
      val cost = com.example.data.model.CoinCosts.UNLOCK_IOS_AURORA
      if (!isStrictVerifiedOwner() && !repository.trySpendCoins(cost)) {
        insufficientCoinRequestFlow.value = actionLabel to cost
        return@launch
      }
      if (themeId == AppThemeId.IOS_AURORA) {
        repository.unlockIosAuroraPermanently(enableNow = true)
      } else {
        repository.unlockPremiumThemePermanently(
          preset = PremiumThemeTrialPolicy.presetFor(themeId),
          enableNow = true,
          mode = explicitMode,
        )
      }
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun toggleIosAuroraTheme(enable: Boolean, nowMillis: Long = System.currentTimeMillis()) {
    togglePremiumTheme(
      themeId = AppThemeId.IOS_AURORA,
      enable = enable,
      explicitMode = null,
      nowMillis = nowMillis,
    )
  }

  fun unlockIosAuroraWithCoins() {
    unlockPremiumThemeWithCoins(themeId = AppThemeId.IOS_AURORA, explicitMode = null)
  }

  fun saveProfile(name: String, age: String, greeting: String) {
    viewModelScope.launch {
      repository.updateProfile(name, age, greeting)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveDisplayName(displayName: String) {
    val trimmed = displayName.trim()
    if (trimmed.isBlank()) return
    viewModelScope.launch {
      val current = uiState.value.settings
      repository.updateProfile(
        name = trimmed,
        age = current.userAge,
        greeting = current.customGreeting,
      )
      devCenterRepository?.ensureCurrentProfileRegistered(
        uid = currentUserId,
        email = currentUserEmail,
        displayName = trimmed,
        settings = current.copy(userName = trimmed),
      )
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun saveShowSalaryFeatures(show: Boolean) {
    viewModelScope.launch {
      repository.updateShowSalaryFeatures(show)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun completeSetupTutorial() {
    viewModelScope.launch {
      repository.updateSetupTutorialCompleted(true)
    }
  }

  fun reopenSetupTutorial() {
    viewModelScope.launch {
      repository.updateSetupTutorialCompleted(false)
    }
  }

  fun confirmScheduleOnlySetup() {
    viewModelScope.launch {
      repository.updateShowSalaryFeatures(false)
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  // --- DEVELOPER ACCOUNT & CUSTOM SHIFT TYPES ---

  fun refreshDeveloperStats() {
    if (!hasVerifiedDeveloperAccess) {
      syncBannerFlow.value = currentSessionAccess.developerCenterBlockReason()
      return
    }
    devCenterController.refreshCurrent()
    viewModelScope.launch {
      isLoadingDevStatsFlow.value = true
      val res = repository.fetchDeveloperStatistics()
      if (res.isSuccess) {
        developerStatsFlow.value = res.getOrNull()
      } else {
        syncBannerFlow.value =
          res.exceptionOrNull()?.localizedMessage ?: "Gagal memuat statistik pengembang."
      }
      isLoadingDevStatsFlow.value = false
    }
  }

  fun saveCustomShiftType(
    cloudId: String,
    name: String,
    code: String,
    colorCategory: ShiftColorCategory,
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int,
    breakMinutes: Int,
    hoursMode: ShiftHoursMode,
    manualRegularHours: Double,
    manualOvertimeHours: Double,
    isWorkDay: Boolean,
    overtimeRule: OvertimeRuleType,
    defaultNote: String,
    isEnabled: Boolean,
  ) {
    val access = devCenterController.state.value.access
    if (!hasVerifiedDeveloperAccess || !DeveloperRbacPolicy.canManageGlobalShifts(access)) {
      syncBannerFlow.value = "Akses ditolak: izin kelola shift global diperlukan."
      return
    }
    viewModelScope.launch {
      val entity =
        CustomShiftTypeEntity(
          cloudId = cloudId,
          name = name,
          code = code,
          colorCategory = colorCategory.name,
          startHour = startHour.coerceIn(0, 23),
          startMinute = startMinute.coerceIn(0, 59),
          endHour = endHour.coerceIn(0, 23),
          endMinute = endMinute.coerceIn(0, 59),
          breakMinutes = breakMinutes.coerceIn(0, 720),
          hoursMode = hoursMode.name,
          regularHours = manualRegularHours,
          overtimeHours = manualOvertimeHours,
          isWorkDay = isWorkDay,
          overtimeRule = overtimeRule.name,
          defaultNote = defaultNote,
          isEnabled = isEnabled,
          createdByEmail =
            currentUserEmail.ifBlank {
              (sessionStateFlow.value as? StaffSessionValidationState.Authorized)?.session?.email.orEmpty()
            },
        )
      val res = repository.saveCustomShiftType(entity)
      syncBannerFlow.value =
        if (res.isSuccess) {
          "Jenis shift \"${entity.name.trim()}\" berhasil disimpan ke Cloud Firestore & cache lokal."
        } else {
          res.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan shift kustom."
        }
    }
  }

  fun saveCustomShiftTypeEntity(entity: CustomShiftTypeEntity) {
    val access = devCenterController.state.value.access
    if (!hasVerifiedDeveloperAccess || !DeveloperRbacPolicy.canManageGlobalShifts(access)) {
      syncBannerFlow.value = "Akses ditolak: izin kelola shift global diperlukan."
      return
    }
    viewModelScope.launch {
      val resolvedEmail =
        entity.createdByEmail.ifBlank {
          currentUserEmail.ifBlank {
            (sessionStateFlow.value as? StaffSessionValidationState.Authorized)?.session?.email.orEmpty()
          }
        }
      val enriched = entity.copy(createdByEmail = resolvedEmail)
      val res = repository.saveCustomShiftType(enriched)
      syncBannerFlow.value =
        if (res.isSuccess) {
          "Shift kustom \"${enriched.name.trim()}\" berhasil disimpan ke Cloud Firestore & cache lokal."
        } else {
          res.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan shift kustom."
        }
    }
  }

  fun toggleCustomShiftType(item: CustomShiftTypeEntity, enabled: Boolean) {
    val access = devCenterController.state.value.access
    if (!hasVerifiedDeveloperAccess || !DeveloperRbacPolicy.canManageGlobalShifts(access)) {
      syncBannerFlow.value = "Akses ditolak: izin kelola shift global diperlukan."
      return
    }
    viewModelScope.launch {
      val res = repository.saveCustomShiftType(item.copy(isEnabled = enabled))
      if (res.isFailure) {
        syncBannerFlow.value =
          res.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui status shift kustom."
      }
    }
  }

  fun deleteCustomShiftType(cloudId: String) {
    val access = devCenterController.state.value.access
    if (!hasVerifiedDeveloperAccess || !DeveloperRbacPolicy.canManageGlobalShifts(access)) {
      syncBannerFlow.value = "Akses ditolak: izin kelola shift global diperlukan."
      return
    }
    viewModelScope.launch {
      val res = repository.deleteCustomShiftType(cloudId)
      syncBannerFlow.value =
        if (res.isSuccess) "Jenis shift kustom dihapus dari Cloud Firestore & cache lokal."
        else res.exceptionOrNull()?.localizedMessage ?: "Gagal menghapus shift kustom."
    }
  }

  fun saveReminderSound(sound: com.example.data.model.SuperShiftReminderSound) {
    viewModelScope.launch {
      repository.updateReminderSound(sound.id)
      alarmController.onSoundPreferenceChanged(sound)
      val enabled = repository.getEnabledRemindersOnce()
      enabled.forEach { alarmController.scheduleReminder(it) }
      syncBannerFlow.value =
        if (uiState.value.settings.appLanguage == AppLanguage.ENGLISH) {
          "Alert tone set to ${sound.labelEn}"
        } else {
          "Nada pengingat diatur ke ${sound.labelId}"
        }
    }
  }

  fun saveDefaultReminderMinutes(minutes: Int) {
    viewModelScope.launch {
      repository.updateDefaultReminderMinutes(minutes)
    }
  }

  fun addShiftReminder(dayInfo: DayScheduleInfo, minutesBefore: Int) {
    if (!dayInfo.isWorkingShift) return
    viewModelScope.launch {
      val nowMillis = System.currentTimeMillis()
      val shiftStartMillis =
        dayInfo.date.toEpochMillisAtLocalTime(
          hour = dayInfo.effectiveStartHour,
          minute = dayInfo.effectiveStartMinute,
        )
      val rawTriggerMillis = shiftStartMillis - (minutesBefore * 60_000L)
      val triggerMillis =
        when {
          rawTriggerMillis > nowMillis -> rawTriggerMillis
          shiftStartMillis > nowMillis -> nowMillis + 10_000L
          else -> {
            syncBannerFlow.value =
              if (uiState.value.settings.appLanguage == AppLanguage.ENGLISH) {
                "Selected shift has already passed."
              } else {
                "Jadwal shift pada tanggal ini sudah terlewat."
              }
            return@launch
          }
        }
      val title = "${dayInfo.effectiveShiftLabel} (${dayInfo.date.formatIndonesianShort()})"
      val holidayNote = dayInfo.holiday?.let { " • Tanggal Merah: ${it.name}" }.orEmpty()
      val message =
        "Masuk pukul ${String.format(Locale.US, "%02d:%02d", dayInfo.effectiveStartHour, dayInfo.effectiveStartMinute)} (${dayInfo.effectiveShiftTimeRange})$holidayNote"
      val entity =
        ReminderEntity(
          dateIso = dayInfo.date.toIsoString(),
          title = title,
          message = message,
          triggerAtMillis = triggerMillis,
          minutesBefore = minutesBefore,
          isEnabled = true,
        )
      val saved = repository.saveReminder(entity)
      alarmController.scheduleReminder(saved)
    }
  }

  fun generateMonthlyShiftReminders(yearMonth: ShiftYearMonth, minutesBefore: Int): Int {
    val currentState = uiState.value
    val nowMillis = System.currentTimeMillis()
    val workDays =
      (1..yearMonth.lengthOfMonth()).mapNotNull { day ->
        val date = yearMonth.atDay(day)
        val info = currentState.calendarDays.firstOrNull { it.date == date }
        if (info != null && info.isWithinHorizon && info.isWorkingShift) {
          val shiftStartMillis =
            info.date.toEpochMillisAtLocalTime(
              info.effectiveStartHour,
              info.effectiveStartMinute,
            )
          val rawTriggerMillis = shiftStartMillis - (minutesBefore * 60_000L)
          val triggerMillis =
            when {
              rawTriggerMillis > nowMillis -> rawTriggerMillis
              shiftStartMillis > nowMillis -> nowMillis + 10_000L
              else -> null
            }
          if (triggerMillis != null) info to triggerMillis else null
        } else null
      }

    viewModelScope.launch {
      repository.updateDefaultReminderMinutes(minutesBefore)
      workDays.forEach { (info, triggerMillis) ->
        val title = "${info.effectiveShiftLabel} (${info.date.formatIndonesianShort()})"
        val holidayNote = info.holiday?.let { " • Tanggal Merah: ${it.name}" }.orEmpty()
        val message =
          "Masuk pukul ${String.format(Locale.US, "%02d:%02d", info.effectiveStartHour, info.effectiveStartMinute)} (${info.effectiveShiftTimeRange})$holidayNote"
        val entity =
          ReminderEntity(
            dateIso = info.date.toIsoString(),
            title = title,
            message = message,
            triggerAtMillis = triggerMillis,
            minutesBefore = minutesBefore,
            isEnabled = true,
          )
        val saved = repository.saveReminder(entity)
        alarmController.scheduleReminder(saved)
      }
    }
    return workDays.size
  }

  fun toggleReminder(reminder: ReminderEntity, enabled: Boolean) {
    viewModelScope.launch {
      repository.setReminderEnabled(reminder.id, enabled)
      if (enabled) {
        alarmController.scheduleReminder(reminder.copy(isEnabled = true))
      } else {
        alarmController.cancelReminder(reminder.id)
      }
      syncBannerFlow.value = settingsSavedMessage()
    }
  }

  fun deleteReminder(reminder: ReminderEntity) {
    viewModelScope.launch {
      alarmController.cancelReminder(reminder.id)
      repository.deleteReminder(reminder.id)
    }
  }

  fun sendTestNotification(): Boolean {
    val activeSound =
      com.example.data.model.SuperShiftReminderSound.fromIdOrDefault(
        uiState.value.settings.reminderSoundId
      )
    alarmController.onSoundPreferenceChanged(activeSound)
    val isEn = uiState.value.settings.appLanguage == AppLanguage.ENGLISH
    val title = if (isEn) "SuperShift Reminder Test" else "Tes Pengingat SuperShift"
    val message =
      if (isEn) {
        "Active alert sound: ${activeSound.labelEn}. Your shift reminder alarm is ready!"
      } else {
        "Bunyi aktif: ${activeSound.labelId}. Alarm pengingat jadwal shift siap mengingatkan tepat waktu!"
      }
    return alarmController.showNotificationNow(
      id = 9999,
      title = title,
      message = message,
    )
  }
}
