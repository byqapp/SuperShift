package com.example.ui.navigation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ShiftKaryaApp
import com.example.auth.GoogleSignInResult
import com.example.data.model.AppLanguage
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DevRole
import com.example.data.model.StaffSessionValidationState
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserAccountStatus
import com.example.data.remote.CloudSyncStatus
import com.example.ui.screens.developer.DevAccessDeniedScreen
import com.example.notifications.AndroidReminderAlarmController
import com.example.notifications.ReminderScheduler
import com.example.ui.components.AccountSuspendedBlockingScreen
import com.example.ui.components.DateDetailBottomSheet
import com.example.ui.components.LucideIcons
import com.example.ui.components.MembershipAndDonationSheet
import com.example.ui.components.SessionStatusBannerCard
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CoinsScreen
import com.example.ui.screens.CustomShiftScreen
import com.example.ui.screens.DeveloperScreen
import com.example.ui.screens.HolidaysScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubmenu
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.example.domain.IosAuroraTrialPolicy
import com.example.domain.PremiumThemeTrialPolicy
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.AuroraMotion
import com.example.ui.theme.LocalAuroraPalette
import com.example.ui.theme.LocalIosAuroraEnabled
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.ShiftViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val ROUTE_CALENDAR = "calendar"
const val ROUTE_REPORT = "report"
const val ROUTE_HOLIDAYS = "holidays"
const val ROUTE_COINS = "coins"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_DEVELOPER = "developer"
const val ROUTE_CUSTOM_SHIFT = "custom_shift"

data class NavDestinationItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private fun buildNavItems(strings: AppStrings): List<NavDestinationItem> =
  listOf(
    NavDestinationItem(
      route = ROUTE_CALENDAR,
      label = strings.navCalendar,
      selectedIcon = Icons.Filled.CalendarMonth,
      unselectedIcon = Icons.Outlined.CalendarMonth,
    ),
    NavDestinationItem(
      route = ROUTE_REPORT,
      label = strings.navReport,
      selectedIcon = Icons.Filled.Assessment,
      unselectedIcon = Icons.Outlined.Assessment,
    ),
    NavDestinationItem(
      route = ROUTE_HOLIDAYS,
      label = strings.navHolidays,
      selectedIcon = Icons.Filled.Event,
      unselectedIcon = Icons.Outlined.Event,
    ),
    NavDestinationItem(
      route = ROUTE_COINS,
      label = strings.navCoins,
      selectedIcon = LucideIcons.Coins,
      unselectedIcon = LucideIcons.Coins,
    ),
    NavDestinationItem(
      route = ROUTE_SETTINGS,
      label = strings.navSettings,
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings,
    ),
  )

@Composable
fun ShiftKaryaRoot() {
  val context = LocalContext.current
  val app = remember(context) { context.applicationContext as ShiftKaryaApp }
  val authUser by
    app.googleAuthManager
      .authStateFlow()
      .collectAsStateWithLifecycle(initialValue = app.googleAuthManager.currentUser())
  val rootSettings by app.preferencesRepository.userSettings.collectAsStateWithLifecycle(initialValue = null)
  val rootAppVersion by
    app.preferencesRepository.appVersionName.collectAsStateWithLifecycle(
      initialValue = com.example.BuildConfig.VERSION_NAME
    )
  val scope = rememberCoroutineScope()

  LaunchedEffect(authUser?.uid, authUser?.email, authUser?.emailVerified) {
    val active = authUser
    if (active == null) {
      app.devCenterRepository.stopRealtimeListeners()
      app.firestoreSyncRepository.stopListeners()
      app.staffSessionManager.bindAuthenticatedUser(null)
    } else {
      val realAuthTimeSec = app.googleAuthManager.fetchAuthTimeSec()
      val resolvedUser =
        if (realAuthTimeSec > 0L) active.copy(authTimeSec = realAuthTimeSec)
        else active
      app.staffSessionManager.bindAuthenticatedUser(resolvedUser)
      app.firestoreSyncRepository.startSyncForUser(resolvedUser)
      app.devCenterRepository.startRealtimeListeners(resolvedUser.uid)
    }
  }

  val activeUser = authUser
  if (activeUser == null) {
    val activeStrings = appStringsFor(rootSettings?.appLanguage ?: AppLanguage.INDONESIAN)
    val (preLoginPreset, preLoginAuroraActive) =
      rootSettings?.let {
        PremiumThemeTrialPolicy.resolveEffectiveTheme(it, isVerifiedOwnerDeveloper = false)
      } ?: (com.example.data.model.AppThemePreset.DEFAULT to false)
    CompositionLocalProvider(LocalAppStrings provides activeStrings) {
      ShiftKaryaTheme(
        themeMode = rootSettings?.themeMode ?: ThemePreferenceMode.AUTO_SYSTEM,
        themePreset = preLoginPreset,
        textScale = rootSettings?.textScale ?: com.example.data.model.TextScaleOption.MEDIUM,
        liquidGlassEnabled = rootSettings?.liquidGlassEnabled ?: false,
        iosAuroraEnabled = preLoginAuroraActive,
        liquidGlassTransparencyLevels =
          rootSettings?.liquidGlassTransparencyLevels
            ?: com.example.data.model.LiquidGlassTransparencyLevels(),
      ) {
        AuthScreen(
          googleAuthManager = app.googleAuthManager,
          appVersionName = rootAppVersion,
          authScope = scope,
        )
      }
    }
  } else {
    val sessionKey = activeUser.uid
    key(sessionKey) {
      val viewModel: ShiftViewModel =
        viewModel(
          key = sessionKey,
          factory =
            viewModelFactory {
              initializer {
                val appInstance = checkNotNull(this[APPLICATION_KEY]) as ShiftKaryaApp
                val alarmController = AndroidReminderAlarmController(appInstance)
                ShiftViewModel(
                  currentUserId = activeUser.uid,
                  currentUserEmail = activeUser.email,
                  currentUserDisplayName = activeUser.displayName,
                  repository = appInstance.shiftRepository,
                  billingManager = appInstance.playBillingManager,
                  alarmController = alarmController,
                  currentUserPhotoUrl = activeUser.photoUrl,
                  devCenterRepository = appInstance.devCenterRepository,
                  sessionStateFlow = appInstance.staffSessionManager.sessionState,
                  onRequestSessionRevalidation = {
                    appInstance.staffSessionManager.revalidateActiveSession()
                  },
                  onSyncCloudRequested = {
                    val userNow = appInstance.googleAuthManager.currentUser() ?: activeUser
                    appInstance.firestoreSyncRepository.startSyncForUser(userNow)
                  },
                  sessionAuthTimeSec = activeUser.authTimeSec,
                )
              }
            },
        )
      ShiftKaryaMainContent(
        viewModel = viewModel,
        onReturnToAuth = {
          scope.launch {
            viewModel.prepareSignOut()
            app.devCenterRepository.stopRealtimeListeners()
            app.firestoreSyncRepository.stopListeners()
            app.staffSessionManager.bindAuthenticatedUser(null)
            app.googleAuthManager.signOut()
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShiftKaryaMainContent(
  viewModel: ShiftViewModel,
  onReturnToAuth: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val app = remember(context) { context.applicationContext as ShiftKaryaApp }

  val activeStrings = remember(uiState.settings.appLanguage) { appStringsFor(uiState.settings.appLanguage) }
  val isEn = activeStrings.language == AppLanguage.ENGLISH
  val navItems = remember(activeStrings) { buildNavItems(activeStrings) }

  var animatedFeedbackMessage by remember { mutableStateOf<String?>(null) }
  var animatedFeedbackSeq by remember { mutableIntStateOf(0) }
  val showAnimatedFeedback: (String) -> Unit = { msg ->
    if (msg.isNotBlank()) {
      animatedFeedbackMessage = msg
      animatedFeedbackSeq += 1
    }
  }

  LaunchedEffect(animatedFeedbackSeq) {
    if (animatedFeedbackSeq > 0 && animatedFeedbackMessage != null) {
      delay(2500L)
      animatedFeedbackMessage = null
    }
  }

  var pendingReminderRequest by remember { mutableStateOf<Pair<DayScheduleInfo, Int>?>(null) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      val pending = pendingReminderRequest
      pendingReminderRequest = null
      if (granted && pending != null) {
        viewModel.addShiftReminder(pending.first, pending.second)
        showAnimatedFeedback(activeStrings.settingsSavedSuccess)
      } else {
        scope.launch {
          snackbarHostState.showSnackbar(
            if (granted) activeStrings.permissionNotificationGranted
            else activeStrings.permissionNotificationDenied
          )
        }
      }
    }

  LaunchedEffect(uiState.syncBannerMessage) {
    val msg = uiState.syncBannerMessage
    if (!msg.isNullOrBlank()) {
      if (msg == activeStrings.settingsSavedSuccess ||
        msg == "Pengaturan berhasil" ||
        msg == "Settings saved"
      ) {
        showAnimatedFeedback(msg)
      } else {
        snackbarHostState.showSnackbar(msg)
      }
      viewModel.clearSyncBanner()
    }
  }

  var requestedSettingsSubmenu by remember { mutableStateOf<SettingsSubmenu?>(null) }
  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }
  val openSettingsSubmenu: (SettingsSubmenu) -> Unit = { submenu ->
    requestedSettingsSubmenu = submenu
    navigateToTab(ROUTE_SETTINGS)
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshBillingOnResume()
        viewModel.refreshPremiumThemeTrialStates()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val anyPremiumTrialActive =
    uiState.iosAuroraAccessState.isTrialActive ||
      uiState.premiumThemeAccessMap.values.any { it.isTrialActive }
  LaunchedEffect(anyPremiumTrialActive) {
    if (anyPremiumTrialActive) {
      while (true) {
        delay(30_000L)
        viewModel.refreshPremiumThemeTrialStates()
      }
    }
  }

  val performSignOut: () -> Unit = {
    onReturnToAuth()
  }
  val performRetryValidation: () -> Unit = {
    scope.launch {
      app.staffSessionManager.revalidateActiveSession()
    }
  }
  val performGoogleReauth: () -> Unit = {
    scope.launch {
      val activityCtx = context.findMainActivity() ?: context
      when (val res = app.googleAuthManager.signInWithGoogle(activityCtx)) {
        is GoogleSignInResult.Success -> {
          app.staffSessionManager.bindAuthenticatedUser(res.user)
          app.staffSessionManager.revalidateActiveSession()
          viewModel.devCenterController.refreshCurrent()
          snackbarHostState.showSnackbar("Autentikasi ulang Google berhasil.")
        }
        is GoogleSignInResult.Cancelled -> Unit
        is GoogleSignInResult.NoCredential -> {
          snackbarHostState.showSnackbar("Akun Google tidak tersedia di perangkat ini.")
        }
        is GoogleSignInResult.Failure -> {
          snackbarHostState.showSnackbar(res.message)
        }
      }
    }
  }

  CompositionLocalProvider(LocalAppStrings provides activeStrings) {
  ShiftKaryaTheme(
    themeMode = uiState.settings.themeMode,
    themePreset = uiState.settings.themePreset,
    textScale = uiState.settings.textScale,
    liquidGlassEnabled = uiState.settings.liquidGlassEnabled,
    iosAuroraEnabled = uiState.isIosAuroraActive,
    liquidGlassTransparencyLevels = uiState.settings.liquidGlassTransparencyLevels,
  ) {
    if (uiState.sessionAccess.isSuspended) {
      AccountSuspendedBlockingScreen(
        reason = uiState.sessionAccess.statusMessage,
        userEmail = uiState.userEmail,
        onSignOut = performSignOut,
      )
      return@ShiftKaryaTheme
    }

    if (uiState.showMembershipSheet) {
      MembershipAndDonationSheet(
        currentTier = uiState.settings.membershipTier,
        donationCount = uiState.settings.donationCount,
        donationCoinsEarned = uiState.settings.donationCoinsEarned,
        coinBalance = uiState.settings.coinBalance,
        isUnlimitedOwner = uiState.hasUnlimitedCoins,
        billingState = uiState.billingState,
        promptReason = uiState.membershipPromptReason,
        onDismiss = viewModel::dismissMembershipSheet,
        onPurchaseMonthly = viewModel::purchaseMonthlyPremium,
        onPurchaseLifetime = viewModel::purchaseLifetimePremium,
        onPurchaseDonation = viewModel::purchaseDonation,
        onRestorePurchases = viewModel::restorePurchases,
        onUnavailableNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
        sessionAccess = uiState.sessionAccess,
      )
    }

    if (uiState.showInsufficientCoinsDialog) {
      val actionDesc = uiState.insufficientCoinActionLabel.orEmpty()
      val coinCost = uiState.insufficientCoinCost.coerceAtLeast(1)
      val costText =
        if (isEn) "$coinCost ${if (coinCost == 1) "Coin" else "Coins"}"
        else "$coinCost Koin"
      val tokens = LocalThemeTokens.current
      AlertDialog(
        onDismissRequest = viewModel::dismissInsufficientCoinsDialog,
        containerColor = tokens.modalBg,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
          Text(
            text = activeStrings.coinsInsufficientTitle,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Text(
            text =
              if (actionDesc.isNotBlank()) {
                "${activeStrings.coinsInsufficientBodyPrefix}\n\n" +
                  (if (isEn) "Action: $actionDesc ($costText)" else "Aksi: $actionDesc ($costText)")
              } else {
                activeStrings.coinsInsufficientBodyPrefix
              },
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.dismissInsufficientCoinsDialog()
              navigateToTab(ROUTE_COINS)
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = tokens.buttonPrimaryBg,
                contentColor = tokens.buttonPrimaryFg,
              ),
            modifier = Modifier.testTag("insufficient_coins_go_to_coins_btn"),
          ) {
            Text(activeStrings.coinsGoToCoinsBtn, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(
            onClick = viewModel::dismissInsufficientCoinsDialog,
            modifier = Modifier.testTag("insufficient_coins_dismiss_btn"),
          ) {
            Text(activeStrings.cancel, color = tokens.textSecondary)
          }
        },
      )
    }

    uiState.pendingCoinConfirmation?.let { pending ->
      val tokens = LocalThemeTokens.current
      val confirmBody =
        if (pending.cost > 1) {
          if (isEn) "Are you sure you want to spend ${pending.cost} Coins to ${pending.actionLabel}?"
          else "Apakah Anda yakin menggunakan ${pending.cost} Koin untuk ${pending.actionLabel}?"
        } else {
          "${activeStrings.coinsConfirmMessagePrefix} ${pending.actionLabel}?"
        }
      AlertDialog(
        onDismissRequest = viewModel::dismissPendingCoinConfirmation,
        containerColor = tokens.modalBg,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
          Text(
            text = activeStrings.coinsConfirmTitle,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Text(
            text = confirmBody,
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          Button(
            onClick = viewModel::confirmPendingCoinAction,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = tokens.buttonPrimaryBg,
                contentColor = tokens.buttonPrimaryFg,
              ),
            modifier = Modifier.testTag("coin_confirm_yes_button"),
          ) {
            Text(activeStrings.coinsConfirmYes, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(
            onClick = viewModel::dismissPendingCoinConfirmation,
            modifier = Modifier.testTag("coin_confirm_cancel_button"),
          ) {
            Text(activeStrings.coinsConfirmCancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        },
      )
    }

    uiState.selectedDateInfo?.let { selectedDay ->
      DateDetailBottomSheet(
        dayInfo = selectedDay,
        settings = uiState.settings,
        customShiftTypes = uiState.customShiftTypes,
        manualOtLogs = uiState.manualOtLogs,
        overrideMap = uiState.overrideMap,
        holidayMap = uiState.holidayMap,
        userCustomPatterns = uiState.userCustomShiftPatterns,
        onDismiss = { viewModel.selectDate(null) },
        onConfirmAttendance = { attended, reason, startMin, endMin, breakMin, specialLeaveType ->
          viewModel.confirmAttendance(
            date = selectedDay.date,
            attended = attended,
            reason = reason,
            startTimeMinutes = startMin,
            endTimeMinutes = endMin,
            breakMinutes = breakMin,
            specialLeaveType = specialLeaveType,
          )
        },
        onApplyLeaveRange = { startDate, daysCount, specialLeaveType ->
          viewModel.applyLeaveForDate(
            startDate = startDate,
            daysCount = daysCount,
            specialLeaveType = specialLeaveType,
            allowOverwriteStartDate = true,
          )
        },
        onClearAttendance = { viewModel.clearAttendance(selectedDay.date) },
        onSetOverride = { shiftType, note ->
          viewModel.setShiftOverride(selectedDay.date, shiftType, note)
        },
        onSetCustomOverride = { rawShiftType, note ->
          viewModel.setCustomShiftOverride(selectedDay.date, rawShiftType, note)
        },
        onClearOverride = { viewModel.clearShiftOverride(selectedDay.date) },
        onAddReminder = { minutesBefore ->
          if (!ReminderScheduler.hasNotificationPermission(context) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
          ) {
            pendingReminderRequest = selectedDay to minutesBefore
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          } else {
            viewModel.addShiftReminder(selectedDay, minutesBefore)
            showAnimatedFeedback(activeStrings.settingsSavedSuccess)
          }
        },
        onSaveManualOt = { id, otStartDate, startMin, endDate, endMin, brkMin, reason, category, status, manualPayAmount, onDone ->
          viewModel.saveManualOt(
            id = id,
            workDate = selectedDay.date,
            otStartDate = otStartDate,
            startTimeMinutes = startMin,
            endDate = endDate,
            endTimeMinutes = endMin,
            breakMinutes = brkMin,
            reason = reason,
            category = category,
            approvalStatus = status,
            manualPayAmount = manualPayAmount,
            onResult = onDone,
          )
        },
        onDeleteManualOt = viewModel::deleteManualOt,
      )
    }

    val isDarkCustomShellTab =
      currentDestination == null ||
        currentDestination.hierarchy.any {
          it.route == ROUTE_CALENDAR ||
            it.route == ROUTE_REPORT ||
            it.route == ROUTE_HOLIDAYS ||
            it.route == ROUTE_COINS ||
            it.route == ROUTE_SETTINGS ||
            it.route == ROUTE_DEVELOPER ||
            it.route == ROUTE_CUSTOM_SHIFT
        }
    val isDarkTheme = com.example.ui.theme.LocalIsDarkTheme.current

    val view = LocalView.current
    DisposableEffect(view, isDarkTheme) {
      val window = context.findMainActivity()?.window
      if (window != null && !view.isInEditMode) {
        val controller = WindowCompat.getInsetsController(window, view)
        val prevStatus = controller.isAppearanceLightStatusBars
        val prevNav = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = !isDarkTheme
        controller.isAppearanceLightNavigationBars = !isDarkTheme
        onDispose {
          controller.isAppearanceLightStatusBars = prevStatus
          controller.isAppearanceLightNavigationBars = prevNav
        }
      } else {
        onDispose {}
      }
    }

    val maintenanceCfg = uiState.developerCenterState.maintenanceConfig
    val verifiedOwnerSession =
      (uiState.sessionState as? StaffSessionValidationState.Authorized)?.session
    val isOwnerDev =
      uiState.isDeveloperAccount &&
        uiState.sessionAccess.canAccessDeveloperCenter &&
        uiState.developerCenterState.access.isOwnerDeveloper &&
        verifiedOwnerSession != null &&
        verifiedOwnerSession.authorized &&
        verifiedOwnerSession.isOwner &&
        verifiedOwnerSession.role == DevRole.OWNER_DEVELOPER &&
        !verifiedOwnerSession.isRestricted &&
        verifiedOwnerSession.accountStatus == UserAccountStatus.ACTIVE &&
        verifiedOwnerSession.emailVerified
    if (maintenanceCfg.isEnabled && !isOwnerDev) {
      DevAccessDeniedScreen(
        reason = maintenanceCfg.message.ifBlank { "Aplikasi SuperShift sedang dalam pemeliharaan berkala. Silakan coba beberapa saat lagi." },
        onNavigateBack = { performSignOut() },
      )
      return@ShiftKaryaTheme
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      ModernDarkBackdrop(modifier = Modifier.matchParentSize())

      val useNavigationRail = maxWidth >= 600.dp

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
          if (!isDarkCustomShellTab) {
            val tokens = LocalThemeTokens.current
            val circleBg = if (tokens.prefersGlassSurface) tokens.glassSurfaceBg else tokens.cardBg
            val circleBorder = tokens.borderSubtle
            val brandPrimary = tokens.textPrimary
            val emeraldBrand = tokens.accentPrimary
            val cyanBrand = tokens.accentSecondary

            TopAppBar(
              title = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.supershift_launcher_icon),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                      Modifier.size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, emeraldBrand.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                  )
                  Text(
                    text =
                      buildAnnotatedString {
                        withStyle(SpanStyle(color = brandPrimary)) { append("Super") }
                        withStyle(
                          SpanStyle(
                            brush = Brush.horizontalGradient(listOf(emeraldBrand, cyanBrand))
                          )
                        ) {
                          append("Shift")
                        }
                      },
                    style =
                      MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (-0.4).sp,
                      ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              },
              actions = {
                Row(
                  modifier = Modifier.padding(end = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val (syncIcon, syncTint) =
                    when (uiState.cloudSyncStatus) {
                      CloudSyncStatus.SYNCED -> Icons.Default.CloudDone to emeraldBrand
                      CloudSyncStatus.SYNCING -> Icons.Default.CloudSync to cyanBrand
                      CloudSyncStatus.OFFLINE -> Icons.Default.CloudOff to tokens.warningFg
                      CloudSyncStatus.ERROR -> Icons.Default.CloudOff to tokens.dangerFg
                    }
                  Surface(
                    onClick = viewModel::syncCloudNow,
                    shape = CircleShape,
                    color = circleBg,
                    border = BorderStroke(1.dp, syncTint.copy(alpha = 0.45f)),
                    modifier = Modifier.size(38.dp).testTag("top_cloud_sync_button"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = syncIcon,
                        contentDescription = activeStrings.topSyncGoogleDesc,
                        tint = syncTint,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  if (uiState.isDeveloperAccount && uiState.sessionAccess.canAccessDeveloperCenter) {
                    Surface(
                      onClick = {
                        if (currentDestination?.route != ROUTE_DEVELOPER) {
                          navController.navigate(ROUTE_DEVELOPER) { launchSingleTop = true }
                        }
                      },
                      shape = CircleShape,
                      color = circleBg,
                      border = BorderStroke(1.dp, emeraldBrand.copy(alpha = 0.45f)),
                      modifier = Modifier.size(38.dp).testTag("top_developer_button"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          Icons.Default.AdminPanelSettings,
                          contentDescription = activeStrings.topDeveloperDesc,
                          tint = emeraldBrand,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                  if (uiState.developerCenterState.featureFlags.enableDonations) {
                    Surface(
                      onClick = { viewModel.openMembershipSheet(null) },
                      shape = CircleShape,
                      color = circleBg,
                      border = BorderStroke(1.dp, circleBorder),
                      modifier = Modifier.size(38.dp).testTag("top_donate_button"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          Icons.Default.Favorite,
                          contentDescription = activeStrings.topDonateDesc,
                          tint = tokens.chartAlert,
                          modifier = Modifier.size(17.dp),
                        )
                      }
                    }
                  }
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = Color.Transparent,
                  titleContentColor = tokens.textPrimary,
                ),
            )
          }
        },
        bottomBar = {
          if (!useNavigationRail) {
            FloatingMainBottomNavBar(
              items = navItems,
              currentDestination = currentDestination,
              isDarkTheme = isDarkTheme,
              onSelectTab = navigateToTab,
            )
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavigationRail) {
            val tokens = LocalThemeTokens.current
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = tokens.navBarBg,
            ) {
              Spacer(Modifier.weight(1f))
              navItems.forEach { item ->
                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  label = {
                    Text(
                      text = item.label,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor = tokens.navActiveFg,
                      selectedTextColor = tokens.navActiveFg,
                      indicatorColor = tokens.navActiveIndicator,
                      unselectedIconColor = tokens.navInactiveFg,
                      unselectedTextColor = tokens.navInactiveFg,
                    ),
                  modifier = Modifier.testTag("nav_${item.route}"),
                )
              }
              Spacer(Modifier.weight(1f))
            }
          }

          Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (currentDestination?.route != ROUTE_DEVELOPER) {
              SessionStatusBannerCard(
                sessionAccess = uiState.sessionAccess,
                onRetryValidation = performRetryValidation,
                onReauthenticate = performGoogleReauth,
                onSignOut = performSignOut,
                modifier = Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp, vertical = 6.dp),
              )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            NavHost(
              navController = navController,
              startDestination = ROUTE_CALENDAR,
              enterTransition = {
                if (uiState.isIosAuroraActive) fadeIn(AuroraMotion.tabSpring())
                else fadeIn(tween(180))
              },
              exitTransition = { fadeOut(tween(140)) },
              modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).fillMaxHeight(),
            ) {
              composable(ROUTE_CALENDAR) {
                CalendarScreen(
                  uiState = uiState,
                  onChangeMonth = viewModel::changeViewedMonth,
                  onJumpToday = viewModel::jumpToCurrentMonth,
                  onJumpToMonth = viewModel::jumpToMonth,
                  onSelectStartDate = viewModel::setRotationStartDate,
                  onSelectHorizon = { horizon ->
                    viewModel.setScheduleHorizon(horizon)
                  },
                  onSelectDate = viewModel::selectDate,
                  onSyncHolidays = { viewModel.syncHolidaysForYear(uiState.viewedMonth.year) },
                  onSyncCloudNow = viewModel::syncCloudNow,
                  onOpenScheduleSettings = { navigateToTab(ROUTE_SETTINGS) },
                  onOpenAccountSettings = { navigateToTab(ROUTE_SETTINGS) },
                  onOpenDeveloperConsole = {
                    if (uiState.isDeveloperAccount &&
                      uiState.sessionAccess.canAccessDeveloperCenter &&
                      currentDestination?.route != ROUTE_DEVELOPER
                    ) {
                      navController.navigate(ROUTE_DEVELOPER) { launchSingleTop = true }
                    }
                  },
                  onOpenDonationSheet = { viewModel.openMembershipSheet(null) },
                  onOpenCustomShift = {
                    navController.navigate(ROUTE_CUSTOM_SHIFT) { launchSingleTop = true }
                  },
                  onDisableCustomShiftMode = viewModel::disableCustomShiftMode,
                  onSelectShiftPattern = viewModel::setShiftPatternSystem,
                  onSelectGlobalCustomShift = viewModel::selectGlobalCustomShift,
                  onSaveBasicSalary = viewModel::saveBasicSalary,
                  onEnableScheduleOnlyMode = viewModel::confirmScheduleOnlySetup,
                  onOpenShiftSettings = { openSettingsSubmenu(SettingsSubmenu.SHIFT_PATTERN) },
                  onOpenSalarySettings = { openSettingsSubmenu(SettingsSubmenu.SALARY_ALLOWANCES) },
                  onOpenOtSettings = { openSettingsSubmenu(SettingsSubmenu.OVERTIME) },
                  onOpenLeaveSettings = { openSettingsSubmenu(SettingsSubmenu.LEAVE) },
                  onOpenReminderSettings = {
                    openSettingsSubmenu(SettingsSubmenu.NOTIFICATIONS_REMINDERS)
                  },
                  onCompleteSetupTutorial = viewModel::completeSetupTutorial,
                )
              }
              composable(ROUTE_REPORT) {
                val exportAllowedByFlag = uiState.developerCenterState.featureFlags.enablePayrollExport
                val coinsAllowedBySession =
                  !uiState.developerCenterState.featureFlags.enableCoinsSystem ||
                    uiState.sessionAccess.canSpendCoins
                ReportScreen(
                  report = uiState.reportSummary,
                  settings = uiState.settings,
                  onChangeReportMonth = viewModel::changeReportMonth,
                  onJumpToCurrentMonth = viewModel::jumpReportToCurrentMonth,
                  onOpenCalendarForMonth = {
                    viewModel.jumpToMonth(uiState.reportMonth)
                    navigateToTab(ROUTE_CALENDAR)
                  },
                  onShowFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                  onCheckCanExport = viewModel::checkCanExportReport,
                  onConsumeExportCoin = viewModel::consumeReportExportCoin,
                  onRequestCoinConfirmation = viewModel::requestCoinConfirmation,
                  canUseCoinExport = exportAllowedByFlag && coinsAllowedBySession,
                  coinExportBlockedReason =
                    if (!exportAllowedByFlag) {
                      if (isEn) "Payroll & schedule export is currently disabled by developer."
                      else "Fitur ekspor laporan sedang dinonaktifkan sementara oleh pengembang."
                    } else {
                      uiState.sessionAccess.coinBlockReason()
                    },
                  onOpenSalarySettings = { openSettingsSubmenu(SettingsSubmenu.SALARY_ALLOWANCES) },
                  onOpenShiftSettings = { openSettingsSubmenu(SettingsSubmenu.SHIFT_PATTERN) },
                )
              }
              composable(ROUTE_HOLIDAYS) {
                HolidaysScreen(
                  uiState = uiState,
                  onChangeYear = viewModel::changeHolidayYear,
                  onSyncYear = viewModel::syncHolidaysForYear,
                  onSaveHoliday = { date, name, isNational ->
                    viewModel.saveManualHoliday(date, name, isNational)
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        if (isEn) "Holiday \"$name\" saved"
                        else "Tanggal merah \"$name\" disimpan"
                      )
                    }
                  },
                  onDeleteHoliday = { holiday ->
                    viewModel.deleteHoliday(holiday)
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        if (isEn) "Holiday \"${holiday.name}\" deleted"
                        else "Tanggal merah \"${holiday.name}\" dihapus"
                      )
                    }
                  },
                )
              }
              composable(ROUTE_COINS) {
                CoinsScreen(
                  uiState = uiState,
                  onPurchaseDonation = viewModel::purchaseDonation,
                  onRestorePurchases = viewModel::restorePurchases,
                  onShowFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                  onMarkInboxRead = viewModel.devCenterController::markInboxRead,
                  onRedeemVoucher = viewModel::redeemPromoVoucher,
                )
              }
              composable(ROUTE_SETTINGS) {
                SettingsScreen(
                  uiState = uiState,
                  onSaveBasicSalary = viewModel::saveBasicSalary,
                  onSaveAllowance = viewModel::saveAllowance,
                  onDeleteAllowance = viewModel::deleteAllowance,
                  onSaveCutoffDay = viewModel::savePayrollCutoffDay,
                  onSaveDeductionToggles = viewModel::saveDeductionToggles,
                  onSaveShowSalaryFeatures = viewModel::saveShowSalaryFeatures,
                  onSaveThemeMode = viewModel::saveThemeMode,
                  onSaveThemePreset = viewModel::saveThemePreset,
                  onSaveTextScale = viewModel::saveTextScale,
                  onSaveLanguage = viewModel::saveAppLanguage,
                  onSelectRotationStartDate = { date ->
                    viewModel.setRotationStartDate(date)
                  },
                  onOpenMembership = viewModel::openMembershipSheet,
                  onSyncNow = viewModel::syncCloudNow,
                  onSignOut = performSignOut,
                  onNavigateToDeveloper = {
                    if (uiState.isDeveloperAccount &&
                      uiState.sessionAccess.canAccessDeveloperCenter &&
                      uiState.developerCenterState.access.canAccessDeveloperCenter
                    ) {
                      navController.navigate(ROUTE_DEVELOPER) { launchSingleTop = true }
                    } else {
                      scope.launch {
                        snackbarHostState.showSnackbar(uiState.sessionAccess.developerCenterBlockReason())
                      }
                    }
                  },
                  onSetShiftPatternSystem = viewModel::setShiftPatternSystem,
                  onSetShift62StartPhase = viewModel::setShift62StartPhase,
                  onSaveShift62Times = viewModel::saveShift62Times,
                  onSaveShift42Times = viewModel::saveShift42Times,
                  onSaveShift52Times = viewModel::saveShift52Times,
                  onSelectGlobalCustomShift = viewModel::selectGlobalCustomShift,
                  onSaveOtPolicy = viewModel::saveOtPolicy,
                  onShowFeedback = { msg -> showAnimatedFeedback(msg) },
                  onSaveLiquidGlassEnabled = viewModel::saveLiquidGlassEnabled,
                  onSaveGlassTransparencyForTheme = { key, level ->
                    viewModel.saveGlassTransparencyForTheme(key, level)
                  },
                  onResetGlassTransparencyLevels = viewModel::resetGlassTransparencyLevels,
                  onToggleIosAurora = { enable -> viewModel.toggleIosAuroraTheme(enable) },
                  onUnlockIosAurora = viewModel::unlockIosAuroraWithCoins,
                  onTogglePremiumTheme = { themeId, enable ->
                    viewModel.togglePremiumTheme(themeId, enable)
                  },
                  onUnlockPremiumTheme = { themeId, explicitMode ->
                    viewModel.unlockPremiumThemeWithCoins(themeId, explicitMode)
                  },
                  onApplyThemeSelection = { preset, explicitMode ->
                    viewModel.saveThemePreset(preset, explicitMode)
                  },
                  onGenerateMonthReminders = { minutesBefore ->
                    val count =
                      viewModel.generateMonthlyShiftReminders(uiState.viewedMonth, minutesBefore)
                    val monthStr = uiState.viewedMonth.format(activeStrings.language)
                    if (count > 0) {
                      showAnimatedFeedback(activeStrings.settingsSavedSuccess)
                    } else {
                      scope.launch {
                        snackbarHostState.showSnackbar(
                          if (isEn) "No upcoming shifts scheduled in $monthStr"
                          else "Tidak ada jadwal shift mendatang pada bulan $monthStr"
                        )
                      }
                    }
                  },
                  onToggleReminder = viewModel::toggleReminder,
                  onDeleteReminder = viewModel::deleteReminder,
                  onSendTestNotification = {
                    val sent = viewModel.sendTestNotification()
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        if (sent) {
                          if (isEn) "Test notification sent" else "Notifikasi tes dikirim"
                        } else {
                          activeStrings.permissionNotificationDenied
                        }
                      )
                    }
                  },
                  onSelectReminderSound = viewModel::saveReminderSound,
                  onSelectReminderMinutes = viewModel::saveDefaultReminderMinutes,
                  onSaveAnnualLeaveSettings = viewModel::saveAnnualLeaveSettings,
                  onAddAnnualLeaveQuota = viewModel::addAnnualLeaveQuota,
                  onApplyLeaveForDate = { startDate, daysCount, specialLeaveType ->
                    viewModel.applyLeaveForDate(
                      startDate = startDate,
                      daysCount = daysCount,
                      specialLeaveType = specialLeaveType,
                      allowOverwriteStartDate = false,
                    )
                  },
                  onDeleteLeaveDate = viewModel::clearAttendance,
                  onSubmitSupportTicket = viewModel.devCenterController::submitUserSupportTicket,
                  onMarkInboxRead = viewModel.devCenterController::markInboxRead,
                  isDeletingAccount = uiState.isDeletingAccount,
                  onSaveDisplayName = viewModel::saveDisplayName,
                  onOpenCustomShift = {
                    navController.navigate(ROUTE_CUSTOM_SHIFT) { launchSingleTop = true }
                  },
                  onDeleteAccountWithConsent = { consentAccepted, consentText ->
                    viewModel.deleteAccountAndData(
                      consentAccepted = consentAccepted,
                      consentText = consentText,
                      onFinalizeSessionSignOut = {
                        app.devCenterRepository.stopRealtimeListeners()
                        app.firestoreSyncRepository.stopListeners()
                        app.staffSessionManager.stopAllListeners()
                        app.googleAuthManager.signOut()
                      },
                      onFinished = { res ->
                        scope.launch {
                          snackbarHostState.showSnackbar(
                            if (res.isSuccess) {
                              if (isEn) "Cloud & device account data cleared permanently."
                              else "Seluruh data akun cloud dan perangkat berhasil dihapus permanen."
                            } else {
                              res.exceptionOrNull()?.localizedMessage
                                ?: if (isEn) "Failed to delete account data." else "Gagal menghapus data akun."
                            }
                          )
                        }
                      },
                    )
                  },
                  requestedSubmenu = requestedSettingsSubmenu,
                  onConsumeRequestedSubmenu = { requestedSettingsSubmenu = null },
                  onReopenSetupTutorial = {
                    viewModel.reopenSetupTutorial()
                    navigateToTab(ROUTE_CALENDAR)
                  },
                  onSavePaydayDayOfMonth = viewModel::savePaydayDayOfMonth,
                  onSaveHomeHeroCardStyle = viewModel::saveHomeHeroCardStyle,
                )
              }
              composable(ROUTE_CUSTOM_SHIFT) {
                CustomShiftScreen(
                  uiState = uiState,
                  onNavigateBack = { navController.popBackStack() },
                  onSavePattern = viewModel::saveUserCustomShift,
                  onApplyPattern = viewModel::applyUserCustomShift,
                  onDeactivatePattern = viewModel::deactivateUserCustomShift,
                  onDuplicatePattern = viewModel::duplicateUserCustomShift,
                  onDeletePattern = viewModel::deleteUserCustomShift,
                  onDisableCustomShiftMode = viewModel::disableCustomShiftMode,
                  onShowFeedback = { msg -> showAnimatedFeedback(msg) },
                )
              }
              composable(ROUTE_DEVELOPER) {
                val devCtrl = viewModel.devCenterController
                val devRouteAllowed =
                  uiState.isDeveloperAccount &&
                    uiState.sessionAccess.canAccessDeveloperCenter &&
                    uiState.developerCenterState.access.canAccessDeveloperCenter
                if (devRouteAllowed) {
                  DeveloperScreen(
                    uiState = uiState,
                    onNavigateBack = { navController.popBackStack() },
                    onRefreshStats = viewModel::refreshDeveloperStats,
                    onSaveCustomShift = viewModel::saveCustomShiftType,
                    onToggleCustomShift = viewModel::toggleCustomShiftType,
                    onDeleteCustomShift = viewModel::deleteCustomShiftType,
                    onSelectSubmenu = devCtrl::selectSubmenu,
                    onLookupAdminEmail = devCtrl::lookupUserByEmail,
                    onClearAdminLookup = devCtrl::clearAdminLookup,
                    onAddAdmin = devCtrl::addAdminAccount,
                    onUpdateAdminRoleAndPermissions = devCtrl::updateAdminRoleAndPermissions,
                    onSetAdminStatus = devCtrl::setAdminStatus,
                    onRevokeAdminAccess = devCtrl::revokeAdminAccess,
                    onUpdateUserStatus = devCtrl::updateUserAccountStatus,
                    onSendDonorAppreciation = devCtrl::sendDonorAppreciation,
                    onSavePromoVoucher = devCtrl::savePromoVoucher,
                    onSaveAnnouncement = devCtrl::saveAnnouncement,
                    onDeleteAnnouncement = devCtrl::deleteAnnouncement,
                    onUpdateSupportTicket = devCtrl::updateSupportTicket,
                    onSaveFeatureFlags = devCtrl::saveFeatureFlags,
                    onSaveMaintenance = devCtrl::saveMaintenanceConfig,
                    onCreateBackup = devCtrl::createDatabaseBackup,
                    onSaveReleaseVersion = devCtrl::saveReleaseVersion,
                    onReauthenticateOwner = performGoogleReauth,
                    onSendDirectMessage = devCtrl::sendDirectUserMessage,
                    onDeleteUser = devCtrl::deleteRegisteredUser,
                    onExportFinanceReport = viewModel::showBannerMessage,
                    onSaveCustomShiftFull = viewModel::saveCustomShiftTypeEntity,
                    onUpdateAccountDeletionRequestStatus = devCtrl::updateAccountDeletionRequestStatus,
                  )
                } else {
                  val denialReason =
                    if (!uiState.sessionAccess.canAccessDeveloperCenter) {
                      uiState.sessionAccess.developerCenterBlockReason()
                    } else {
                      uiState.developerCenterState.access.denialReason
                    }
                  DevAccessDeniedScreen(
                    reason = denialReason,
                    onNavigateBack = { navController.popBackStack() },
                  )
                }
              }
            }
            }
          }
        }
      }

      AnimatedVisibility(
        visible = !animatedFeedbackMessage.isNullOrBlank(),
        enter =
          slideInVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) { -it - 40 } +
            fadeIn(animationSpec = tween(220)) +
            scaleIn(initialScale = 0.94f, animationSpec = tween(240)),
        exit =
          slideOutVertically(animationSpec = tween(200)) { -it - 40 } +
            fadeOut(animationSpec = tween(180)) +
            scaleOut(targetScale = 0.95f, animationSpec = tween(180)),
        modifier =
          Modifier.align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 10.dp, start = 20.dp, end = 20.dp),
      ) {
        val tokens = LocalThemeTokens.current
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = tokens.toastBg,
          border = BorderStroke(1.5.dp, tokens.toastBorder),
          shadowElevation = 10.dp,
          modifier = Modifier.testTag("animated_settings_feedback_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = tokens.toastAccent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = animatedFeedbackMessage.orEmpty(),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = tokens.toastFg,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
  }
}

@Composable
private fun FloatingMainBottomNavBar(
  items: List<NavDestinationItem>,
  currentDestination: androidx.navigation.NavDestination?,
  @Suppress("UNUSED_PARAMETER") isDarkTheme: Boolean,
  onSelectTab: (String) -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val themeId = tokens.themeId
  val activeColor = tokens.navActiveFg
  val inactiveColor = tokens.navInactiveFg
  val navCorner =
    when (themeId) {
      AppThemeId.INDUSTRIAL_COMMAND -> 16.dp
      AppThemeId.IOS_AURORA, AppThemeId.PASTEL_DREAM -> 28.dp
      AppThemeId.OBSIDIAN_YELLOW_GLASS -> 24.dp
      AppThemeId.DEFAULT -> 26.dp
    }
  val itemCorner = if (themeId == AppThemeId.INDUSTRIAL_COMMAND) 12.dp else 22.dp

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 6.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    val barContent: @Composable () -> Unit = {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val selected =
            currentDestination?.hierarchy?.any { it.route == item.route } == true ||
              (currentDestination == null && item.route == ROUTE_CALENDAR)
          val itemColor by
            animateColorAsState(
              targetValue = if (selected) activeColor else inactiveColor,
              animationSpec =
                if (themeId != AppThemeId.DEFAULT) AuroraMotion.tabSpring() else tween(180),
              label = "nav_item_color",
            )
          val interactionSource = remember { MutableInteractionSource() }

          Box(
            modifier =
              Modifier.weight(1f)
                .height(56.dp)
                .clip(RoundedCornerShape(itemCorner))
                .then(
                  if (selected) {
                    Modifier.background(tokens.navActiveIndicator)
                  } else {
                    Modifier
                  }
                )
                .clickable(
                  interactionSource = interactionSource,
                  indication = ripple(color = activeColor),
                  role = Role.Tab,
                  onClick = { onSelectTab(item.route) },
                )
                .testTag("nav_${item.route}"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = itemColor,
                modifier = Modifier.size(21.dp),
              )
              Text(
                text = item.label,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  ),
                color = itemColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    if (tokens.prefersGlassSurface) {
      AuroraGlassSurface(
        shape = RoundedCornerShape(navCorner),
        elevated = true,
        accentTint = tokens.accentPrimary,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      ) {
        barContent()
      }
    } else {
      Surface(
        shape = RoundedCornerShape(navCorner),
        color = tokens.navBarBg,
        border = BorderStroke(1.dp, tokens.navBarBorder),
        shadowElevation = if (tokens.isDark) 12.dp else 8.dp,
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      ) {
        barContent()
      }
    }
  }
}

private tailrec fun Context.findMainActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findMainActivity()
    else -> null
  }

