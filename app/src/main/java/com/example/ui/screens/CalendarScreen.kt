package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.CustomShiftLimits
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DonorStatus
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.formatDurationMinutes
import com.example.data.model.summaryCycleText
import com.example.domain.OtCalculator
import com.example.ui.components.SetupOnboardingChecklistBanner
import com.example.ui.components.SetupTutorialWizardDialog
import com.example.ui.components.ShiftDatePickerDialog
import com.example.ui.components.SmartShiftControlCard
import com.example.ui.i18n.DailyWisdomProvider
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.AuroraMotion
import com.example.ui.theme.AuroraStatusOff
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.rememberAuroraBorderStroke
import com.example.data.remote.CloudSyncStatus
import com.example.ui.viewmodel.CalendarUiState
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Adaptive Dashboard Tokens derived cleanly from Contrast-Protected LocalThemeTokens
private val DashCardBg: Color
  @Composable
  get() = LocalThemeTokens.current.let { if (it.prefersGlassSurface) it.glassSurfaceBg else it.cardBg }
private val DashCardAltBg: Color
  @Composable
  get() = LocalThemeTokens.current.let { if (it.prefersGlassSurface) it.glassSurfaceBg else it.cardBg }
private val DashInnerBg: Color
  @Composable
  get() = LocalThemeTokens.current.cardInnerBg
private val DashEmerald: Color
  @Composable
  get() = LocalThemeTokens.current.accentPrimary
private val DashCyan: Color
  @Composable
  get() = LocalThemeTokens.current.accentSecondary
private val DashPagiBg: Color
  @Composable
  get() = LocalThemeTokens.current.shiftPagiAccent
private val DashSoreBg: Color
  @Composable
  get() = LocalThemeTokens.current.shiftSoreAccent
private val DashMalamBg: Color
  @Composable
  get() = LocalThemeTokens.current.shiftMalamAccent
private val DashOffBg: Color
  @Composable
  get() = LocalThemeTokens.current.shiftOffAccent
private val DashOtColor: Color
  @Composable
  get() = LocalThemeTokens.current.otSolidBg
private val DashHolidayRed: Color
  @Composable
  get() = LocalThemeTokens.current.holidayAccent
private val DashMutedText: Color
  @Composable
  get() = LocalThemeTokens.current.textMuted
private val DashTextPrimary: Color
  @Composable
  get() = LocalThemeTokens.current.textPrimary
private val DashTextSecondary: Color
  @Composable
  get() = LocalThemeTokens.current.textSecondary
private val DashSubtleBorder: Color
  @Composable
  get() = LocalThemeTokens.current.borderSubtle
private val DashCalendarCardBorder: Color
  @Composable
  get() = LocalThemeTokens.current.borderStrong
private val DashCalendarCellBorder: Color
  @Composable
  get() = LocalThemeTokens.current.borderSubtle

@Composable
private fun shiftSwatchColors(category: ShiftColorCategory): Pair<Color, Color?> {
  val tokens = LocalThemeTokens.current
  val useTinted =
    tokens.themeId == AppThemeId.INDUSTRIAL_COMMAND ||
      tokens.themeId == AppThemeId.PASTEL_DREAM ||
      tokens.themeId == AppThemeId.OBSIDIAN_YELLOW_GLASS
  return if (useTinted) {
    when (category) {
      ShiftColorCategory.PAGI -> tokens.shiftPagiBg to tokens.shiftPagiAccent
      ShiftColorCategory.SORE -> tokens.shiftSoreBg to tokens.shiftSoreAccent
      ShiftColorCategory.MALAM -> tokens.shiftMalamBg to tokens.shiftMalamAccent
      ShiftColorCategory.OFF -> tokens.shiftOffBg to tokens.shiftOffAccent
      ShiftColorCategory.HOLIDAY -> tokens.warningBg to tokens.warningBorder
    }
  } else {
    when (category) {
      ShiftColorCategory.PAGI -> tokens.shiftPagiAccent to null
      ShiftColorCategory.SORE -> tokens.shiftSoreAccent to null
      ShiftColorCategory.MALAM -> tokens.shiftMalamAccent to null
      ShiftColorCategory.OFF ->
        if (tokens.themeId == AppThemeId.IOS_AURORA) Color(0xFF7B8CA3) to AuroraStatusOff
        else tokens.shiftOffAccent to null
      ShiftColorCategory.HOLIDAY -> tokens.otSolidBg to null
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
  uiState: CalendarUiState,
  onChangeMonth: (Int) -> Unit,
  onJumpToday: () -> Unit,
  onJumpToMonth: (ShiftYearMonth) -> Unit,
  onSelectStartDate: (ShiftDate) -> Unit,
  onSelectHorizon: (ScheduleHorizon) -> Unit,
  onSelectDate: (ShiftDate) -> Unit,
  onSyncHolidays: () -> Unit,
  onSyncCloudNow: () -> Unit = {},
  onOpenScheduleSettings: () -> Unit = {},
  onOpenAccountSettings: () -> Unit = {},
  onOpenDeveloperConsole: () -> Unit = {},
  onOpenDonationSheet: () -> Unit = {},
  onOpenCustomShift: () -> Unit = {},
  onDisableCustomShiftMode: () -> Unit = {},
  onSelectShiftPattern: (ShiftPatternSystem) -> Unit = {},
  onSelectGlobalCustomShift: (String) -> Unit = {},
  onSaveBasicSalary: (Long) -> Unit = {},
  onEnableScheduleOnlyMode: () -> Unit = {},
  onOpenShiftSettings: () -> Unit = onOpenScheduleSettings,
  onOpenSalarySettings: () -> Unit = onOpenScheduleSettings,
  onOpenOtSettings: () -> Unit = onOpenScheduleSettings,
  onOpenLeaveSettings: () -> Unit = onOpenScheduleSettings,
  onOpenReminderSettings: () -> Unit = onOpenScheduleSettings,
  onCompleteSetupTutorial: () -> Unit = {},
) {
  var showStartDatePicker by remember { mutableStateOf(false) }
  var showSetupTutorialDialog by remember { mutableStateOf(false) }
  var autoOpenedTutorial by remember { mutableStateOf(false) }
  var selectedDateHighlight by remember { mutableStateOf<ShiftDate?>(null) }
  var entered by remember { mutableStateOf(false) }
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isShift62 = uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2
  val isShift52 = uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2

  LaunchedEffect(Unit) {
    entered = true
  }

  val hasActiveCustomPattern =
    uiState.settings.useCustomShiftMode && uiState.userCustomShiftPatterns.any { it.isApplied }
  val isScheduleConfigured = uiState.settings.isShiftScheduleConfigured || hasActiveCustomPattern

  LaunchedEffect(
    uiState.settings.lastSyncStatus,
    uiState.settings.setupTutorialCompleted,
    isScheduleConfigured,
  ) {
    if (!autoOpenedTutorial &&
      uiState.settings.lastSyncStatus != "Memuat..." &&
      !uiState.settings.setupTutorialCompleted &&
      !isScheduleConfigured
    ) {
      autoOpenedTutorial = true
      showSetupTutorialDialog = true
    }
  }

  if (showStartDatePicker) {
    ShiftDatePickerDialog(
      initialDate = uiState.settings.rotationStartDate,
      title =
        if (isShift52) {
          if (isEn) "Choose Schedule Reference Date" else "Pilih Tanggal Referensi Jadwal"
        } else {
          if (isEn) "Choose Start Date (Morning Day 1)" else "Pilih Tanggal Mulai (Pagi Ke-1)"
        },
      onDateSelected = onSelectStartDate,
      onDismiss = { showStartDatePicker = false },
    )
  }

  if (showSetupTutorialDialog) {
    SetupTutorialWizardDialog(
      settings = uiState.settings,
      customShiftTypes = uiState.customShiftTypes,
      userCustomPatterns = uiState.userCustomShiftPatterns,
      onSelectShiftPattern = onSelectShiftPattern,
      onSelectGlobalCustomShift = onSelectGlobalCustomShift,
      onSelectHorizon = onSelectHorizon,
      onOpenStartDatePicker = { showStartDatePicker = true },
      onSaveBasicSalary = onSaveBasicSalary,
      onEnableScheduleOnlyMode = onEnableScheduleOnlyMode,
      onOpenShiftSettings = onOpenShiftSettings,
      onOpenCustomShift = onOpenCustomShift,
      onOpenSalarySettings = onOpenSalarySettings,
      onOpenOtSettings = onOpenOtSettings,
      onOpenLeaveSettings = onOpenLeaveSettings,
      onOpenReminderSettings = onOpenReminderSettings,
      onCompleteTutorial = {
        showSetupTutorialDialog = false
        onCompleteSetupTutorial()
      },
      onDismiss = { showSetupTutorialDialog = false },
    )
  }

  Box(
    modifier = Modifier.fillMaxSize(),
  ) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("dashboard_lazy_column"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1. Minimalist Modern Dashboard Header + Dynamic Time Greeting
      item {
        AnimatedVisibility(
          visible = entered,
          enter =
            fadeIn(tween(260, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(260, easing = FastOutSlowInEasing)) { -14 },
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            DashboardHeaderBar(
              uiState = uiState,
              onSyncCloudNow = onSyncCloudNow,
              onOpenAccountSettings = onOpenAccountSettings,
              onOpenDeveloperConsole = onOpenDeveloperConsole,
              onOpenDonationSheet = onOpenDonationSheet,
            )
            DashboardGreetingSection(uiState = uiState)
            if (!uiState.settings.setupTutorialCompleted || !isScheduleConfigured) {
              SetupOnboardingChecklistBanner(
                settings = uiState.settings,
                userCustomPatterns = uiState.userCustomShiftPatterns,
                onOpenTutorial = { showSetupTutorialDialog = true },
                onOpenShiftPatternSettings = onOpenShiftSettings,
                onOpenStartDatePicker = { showStartDatePicker = true },
                onOpenSalarySettings = onOpenSalarySettings,
                onMarkTutorialDone = onCompleteSetupTutorial,
              )
            }
          }
        }
      }

      // 2. Hero Today's Shift Card
      item {
        AnimatedVisibility(
          visible = entered,
          enter =
            fadeIn(tween(300, delayMillis = 60, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(300, delayMillis = 60, easing = FastOutSlowInEasing)) { 18 },
        ) {
          val heroOnCardClick: () -> Unit = {
            val todayInfo = uiState.todayScheduleInfo
            if (todayInfo != null && todayInfo.isWithinHorizon) {
              selectedDateHighlight = todayInfo.date
              onSelectDate(todayInfo.date)
            } else if (!isScheduleConfigured) {
              showSetupTutorialDialog = true
            } else {
              onOpenScheduleSettings()
            }
          }
          val heroSetupClick: () -> Unit = {
            if (!isScheduleConfigured) showSetupTutorialDialog = true else onOpenShiftSettings()
          }
          if (uiState.settings.homeHeroCardStyle == HomeHeroCardStyle.SMART_SHIFT_CONTROL) {
            SmartShiftControlCard(
              todayInfo = uiState.todayScheduleInfo,
              yesterdayInfo = uiState.yesterdayScheduleInfo,
              settings = uiState.settings,
              holidayMap = uiState.holidayMap,
              isScheduleConfigured = isScheduleConfigured,
              onCardClick = heroOnCardClick,
              onSetupScheduleClick = heroSetupClick,
              onOpenPaydaySettings = onOpenSalarySettings,
            )
          } else {
            TodayHeroScheduleCard(
              todayInfo = uiState.todayScheduleInfo,
              isScheduleConfigured = isScheduleConfigured,
              onCardClick = heroOnCardClick,
              onSetupScheduleClick = heroSetupClick,
            )
          }
        }
      }

      // 3. Centerpiece Shift Calendar Card
      item {
        ShiftCalendarCard(
          uiState = uiState,
          selectedDateHighlight = selectedDateHighlight,
          onChangeMonth = onChangeMonth,
          onJumpToday = onJumpToday,
          onJumpToMonth = onJumpToMonth,
          onDayClick = { date ->
            selectedDateHighlight = date
            onSelectDate(date)
          },
        )
      }

      // 4. Compact Monthly Holidays Card
      item {
        MonthlyHolidaysSummaryCard(
          uiState = uiState,
          isShift62 = isShift62,
          onSyncHolidays = onSyncHolidays,
          onSelectDate = { date ->
            selectedDateHighlight = date
            onSelectDate(date)
          },
        )
      }

      // 5. Dynamic Shift Rotation Summary Card (below Monthly Holidays)
      item {
        AnimatedVisibility(
          visible = entered,
          enter =
            fadeIn(tween(320, delayMillis = 110, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(320, delayMillis = 110, easing = FastOutSlowInEasing)) { 18 },
        ) {
          if (uiState.settings.useCustomShiftMode &&
            uiState.developerCenterState.featureFlags.enableCustomShifts
          ) {
            CustomShiftCalendarSummaryCard(
              uiState = uiState,
              onOpenCustomShift = onOpenCustomShift,
              onDisableCustomShiftMode = onDisableCustomShiftMode,
            )
          } else {
            RotationSummaryCard(
              uiState = uiState,
              onOpenScheduleSettings = onOpenScheduleSettings,
              onOpenStartDatePicker = { showStartDatePicker = true },
              onSelectHorizon = onSelectHorizon,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DashboardHeaderBar(
  uiState: CalendarUiState,
  onSyncCloudNow: () -> Unit,
  onOpenAccountSettings: () -> Unit,
  onOpenDeveloperConsole: () -> Unit,
  onOpenDonationSheet: () -> Unit,
) {
  val strings = LocalAppStrings.current

  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Left: SuperShift Logo + Gradient Title
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.supershift_launcher_icon),
        contentDescription = "Logo SuperShift",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .border(1.dp, DashEmerald.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
      )
      val isDark = LocalIsDarkTheme.current
      val brandPrimaryColor = DashTextPrimary
      val brandEmerald = DashEmerald
      val brandCyan = DashCyan
      val brandText =
        remember(isDark, brandPrimaryColor, brandEmerald, brandCyan) {
          buildAnnotatedString {
            withStyle(SpanStyle(color = brandPrimaryColor)) { append("Super") }
            withStyle(
              SpanStyle(
                brush = Brush.horizontalGradient(listOf(brandEmerald, brandCyan))
              )
            ) {
              append("Shift")
            }
          }
        }
      Text(
        text = brandText,
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic,
            letterSpacing = (-0.5).sp,
          ),
      )
    }

    // Right: Sync status + Optional Developer/Donate + Profile Avatar
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val (syncIcon, syncTint) =
        when (uiState.cloudSyncStatus) {
          CloudSyncStatus.SYNCED -> Icons.Default.CloudDone to DashEmerald
          CloudSyncStatus.SYNCING -> Icons.Default.CloudSync to DashCyan
          CloudSyncStatus.OFFLINE -> Icons.Default.CloudOff to Color(0xFFF59E0B)
          CloudSyncStatus.ERROR -> Icons.Default.CloudOff to Color(0xFFEF4444)
        }

      HeaderCircleButton(
        onClick = onSyncCloudNow,
        borderColor = syncTint.copy(alpha = 0.35f),
        testTag = "top_cloud_sync_button",
      ) {
        Icon(
          imageVector = syncIcon,
          contentDescription = strings.topSyncGoogleDesc,
          tint = syncTint,
          modifier = Modifier.size(18.dp),
        )
      }

      if (uiState.isDeveloperAccount) {
        HeaderCircleButton(
          onClick = onOpenDeveloperConsole,
          borderColor = DashEmerald.copy(alpha = 0.45f),
          testTag = "top_developer_button",
        ) {
          Icon(
            imageVector = Icons.Default.AdminPanelSettings,
            contentDescription = strings.topDeveloperDesc,
            tint = DashEmerald,
            modifier = Modifier.size(19.dp),
          )
        }
      }

      if (uiState.developerCenterState.featureFlags.enableDonations) {
        HeaderCircleButton(
          onClick = onOpenDonationSheet,
          borderColor = DashSubtleBorder,
          testTag = "top_donate_button",
        ) {
          Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = strings.topDonateDesc,
            tint = Color(0xFFF43F5E),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // User Account Photo / Avatar button
      UserAccountAvatarButton(
        photoUrl = uiState.userPhotoUrl,
        onClick = onOpenAccountSettings,
      )
    }
  }
}

@Composable
private fun HeaderCircleButton(
  onClick: () -> Unit,
  borderColor: Color,
  testTag: String,
  content: @Composable () -> Unit,
) {
  val tokens = LocalThemeTokens.current
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (tokens.prefersGlassSurface) tokens.glassSurfaceBg else tokens.cardBg,
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.72f)),
    shadowElevation = if (tokens.prefersGlassSurface || tokens.isDark) 0.dp else 1.5.dp,
    modifier = Modifier.size(40.dp).testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      content()
    }
  }
}

@Composable
private fun UserAccountAvatarButton(
  photoUrl: String,
  onClick: () -> Unit,
) {
  var loadedBitmap by remember(photoUrl) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(photoUrl) {
    loadedBitmap =
      if (photoUrl.isNotBlank()) {
        withContext(Dispatchers.IO) {
          runCatching {
            URL(photoUrl).openStream().use { stream ->
              BitmapFactory.decodeStream(stream)
            }
          }.getOrNull()
        }
      } else {
        null
      }
  }

  val tokens = LocalThemeTokens.current
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (tokens.prefersGlassSurface) tokens.glassSurfaceBg else tokens.cardBg,
    border = BorderStroke(1.dp, DashCyan.copy(alpha = 0.55f)),
    shadowElevation = if (tokens.prefersGlassSurface || tokens.isDark) 0.dp else 1.5.dp,
    modifier = Modifier.size(40.dp).testTag("dashboard_profile_button"),
  ) {
    val bmp = loadedBitmap
    if (bmp != null) {
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = "Foto Profil Pengguna",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Outlined.PersonOutline,
          contentDescription = "Akun Pengguna",
          tint = DashTextPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardGreetingSection(uiState: CalendarUiState) {
  val strings = LocalAppStrings.current
  var currentHour by remember {
    mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
  }
  var currentDate by remember { mutableStateOf(ShiftDate.today()) }

  LaunchedEffect(Unit) {
    while (true) {
      delay(30_000L)
      currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
      currentDate = ShiftDate.today()
    }
  }

  val timeGreeting = DailyWisdomProvider.timeGreeting(currentHour, strings.language)
  val activeDisplayName =
    uiState.settings.userName.ifBlank {
      uiState.userDisplayName.ifBlank {
        uiState.userEmail.substringBefore("@").ifBlank { strings.defaultMemberName }
      }
    }

  val donorStatus = uiState.effectiveDonorStatus
  val isDark = LocalIsDarkTheme.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val dailyWisdomQuote = DailyWisdomProvider.quoteForDate(currentDate, strings.language)

  Column(
    modifier = Modifier.fillMaxWidth().testTag("home_greeting_card"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(
        text = "$timeGreeting,",
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
        color = DashTextSecondary,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "$activeDisplayName 👋",
          style =
            MaterialTheme.typography.headlineMedium.copy(
              fontSize = 26.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-0.5).sp,
            ),
          color = DashTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.align(Alignment.CenterVertically),
        )
        if (donorStatus.isDonor) {
          com.example.ui.components.DonorLevelBadgePill(
            donorStatus = donorStatus,
            isEnglish = isEn,
            donationCount = uiState.settings.donationCount,
            modifier = Modifier.align(Alignment.CenterVertically).testTag("greeting_donor_badge"),
          )
        }
        if (uiState.isDeveloperAccount) {
          val devBadgeLabel =
            when (uiState.developerCenterState.access.role) {
              com.example.data.model.DevRole.OWNER_DEVELOPER -> "OWNER"
              com.example.data.model.DevRole.ADMIN -> "ADMIN"
              com.example.data.model.DevRole.ADMIN_OPERATIONAL -> "ADMIN OPS"
              com.example.data.model.DevRole.NONE -> strings.badgeDeveloper
            }
          StatusBadgeChip(
            label = devBadgeLabel,
            bgColor = DashEmerald.copy(alpha = if (isDark) 0.16f else 0.12f),
            borderColor = DashEmerald.copy(alpha = 0.45f),
            textColor = DashEmerald,
            modifier = Modifier.align(Alignment.CenterVertically).testTag("greeting_developer_badge"),
          )
        }
      }
    }

    // Compact daily wisdom pill (keeps daily inspiring quote intact cleanly)
    val wisdomRow: @Composable () -> Unit = {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = strings.dailyWisdomLabel,
          tint = DashEmerald,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "“$dailyWisdomQuote”",
          style =
            MaterialTheme.typography.bodySmall.copy(
              fontStyle = FontStyle.Italic,
              fontSize = 12.sp,
              lineHeight = 17.sp,
            ),
          color = DashTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    val tokens = LocalThemeTokens.current
    if (tokens.prefersGlassSurface) {
      AuroraGlassSurface(
        shape = RoundedCornerShape(tokens.cardCornerDp.dp),
        modifier = Modifier.fillMaxWidth().testTag("daily_wisdom_card"),
      ) {
        wisdomRow()
      }
    } else {
      Surface(
        shape = RoundedCornerShape(tokens.smallCornerDp.dp),
        color = DashCardBg,
        border = BorderStroke(1.dp, DashSubtleBorder),
        modifier = Modifier.fillMaxWidth().testTag("daily_wisdom_card"),
      ) {
        wisdomRow()
      }
    }
  }
}

@Composable
private fun StatusBadgeChip(
  label: String,
  bgColor: Color,
  borderColor: Color,
  textColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier,
  ) {
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
        ),
      color = textColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun TodayHeroScheduleCard(
  todayInfo: DayScheduleInfo?,
  isScheduleConfigured: Boolean = true,
  onCardClick: () -> Unit,
  onSetupScheduleClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current
  val isDark = tokens.isDark
  val isWithinHorizon = todayInfo != null && todayInfo.isWithinHorizon
  val isOff = todayInfo != null && isWithinHorizon && !todayInfo.isWorkingShift
  val hasOt =
    todayInfo != null &&
      isWithinHorizon &&
      (todayInfo.hasAnyOvertimeMarker || todayInfo.isHolidayWorkOvertime)

  val customGrad = if (isWithinHorizon) todayInfo?.effectiveGradientColors else null

  val rawAccentPrimary: Color
  val rawAccentSecondary: Color
  when {
    customGrad != null -> {
      rawAccentPrimary = Color(customGrad.first)
      rawAccentSecondary = Color(customGrad.second)
    }
    todayInfo == null || !isWithinHorizon -> {
      rawAccentPrimary = tokens.accentPrimary
      rawAccentSecondary = tokens.accentSecondary
    }
    todayInfo.effectiveColorCategory == ShiftColorCategory.PAGI -> {
      rawAccentPrimary = tokens.shiftPagiAccent
      rawAccentSecondary = tokens.accentSecondary
    }
    todayInfo.effectiveColorCategory == ShiftColorCategory.SORE -> {
      rawAccentPrimary = tokens.shiftSoreAccent
      rawAccentSecondary = tokens.goldAccent
    }
    todayInfo.effectiveColorCategory == ShiftColorCategory.MALAM -> {
      rawAccentPrimary = tokens.shiftMalamAccent
      rawAccentSecondary = tokens.accentSecondary
    }
    else -> {
      rawAccentPrimary = tokens.shiftOffAccent
      rawAccentSecondary = tokens.textSecondary
    }
  }

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.985f else 1f,
      animationSpec = if (tokens.themeId != AppThemeId.DEFAULT) AuroraMotion.pressSpring() else tween(110),
      label = "hero_card_scale",
    )

  val cardShape = RoundedCornerShape(tokens.cardCornerDp.dp)
  val cardGradientColors = tokens.heroGradient
  val heroPrimaryInk = tokens.onHeroPrimary
  val heroSecondaryInk = tokens.onHeroSecondary
  val accentPrimary =
    ContrastProtection.ensureLargeOrUiContrast(
      preferred = rawAccentPrimary,
      background = cardGradientColors.first(),
      canvasBg = tokens.mainCanvasBg,
    )
  val accentSecondary =
    ContrastProtection.ensureLargeOrUiContrast(
      preferred = rawAccentSecondary,
      background = cardGradientColors.first(),
      canvasBg = tokens.mainCanvasBg,
    )
  val statusTextColor =
    ContrastProtection.ensureOnGradientContrast(
      preferred = rawAccentPrimary,
      gradientStops = cardGradientColors,
      canvasBg = tokens.mainCanvasBg,
    )
  val heroDivider =
    ContrastProtection.ensureLargeOrUiContrast(
      preferred = tokens.dividerColor,
      background = cardGradientColors.first(),
      canvasBg = tokens.mainCanvasBg,
    ).copy(alpha = 0.45f)

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(cardShape)
        .background(Brush.linearGradient(colors = cardGradientColors))
        .border(
          width = 1.1.dp,
          brush =
            if (tokens.prefersGlassSurface) {
              Brush.verticalGradient(
                listOf(
                  tokens.glassBorderTop,
                  accentPrimary.copy(alpha = 0.55f),
                )
              )
            } else {
              Brush.linearGradient(
                colors =
                  listOf(
                    accentPrimary.copy(alpha = 0.65f),
                    accentSecondary.copy(alpha = 0.48f),
                    tokens.borderStrong,
                  )
              )
            },
          shape = cardShape,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onCardClick,
        )
        .testTag("today_hero_card"),
  ) {
    val heroTransition = rememberInfiniteTransition(label = "today_hero_effect")
    val heroSweep by
      heroTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 5_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "hero_sweep",
      )
    val heroPulse by
      heroTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "hero_pulse",
      )

    // Bottom-right subtle radial glow + theme-specific 120Hz hero polish
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                rawAccentPrimary.copy(alpha = if (isDark) 0.22f else 0.12f),
                rawAccentSecondary.copy(alpha = if (isDark) 0.08f else 0.05f),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.85f, size.height * 0.85f),
            radius = size.width * 0.55f,
          ),
        center = Offset(size.width * 0.85f, size.height * 0.85f),
        radius = size.width * 0.55f,
      )

      when (tokens.themeId) {
        AppThemeId.IOS_AURORA, AppThemeId.PASTEL_DREAM, AppThemeId.OBSIDIAN_YELLOW_GLASS -> {
          val sweepX = size.width * heroSweep
          val bandWidth = size.width * 0.42f
          val sheenAlpha =
            when (tokens.themeId) {
              AppThemeId.PASTEL_DREAM -> if (isDark) 0.10f else 0.34f
              AppThemeId.OBSIDIAN_YELLOW_GLASS -> if (isDark) 0.14f else 0.24f
              else -> if (isDark) 0.12f else 0.28f
            }
          drawRect(
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = sheenAlpha),
                    rawAccentSecondary.copy(alpha = sheenAlpha * 0.55f),
                    Color.Transparent,
                  ),
                start = Offset(sweepX - bandWidth, 0f),
                end = Offset(sweepX + bandWidth, size.height),
              )
          )
        }

        AppThemeId.INDUSTRIAL_COMMAND -> {
          val bracketLen = 14.dp.toPx()
          val bracketPad = 7.dp.toPx()
          val bracketAlpha = 0.34f + 0.36f * heroPulse
          val bracketColor = accentPrimary.copy(alpha = bracketAlpha)
          val stroke = 1.6.dp.toPx()
          // Top-left & bottom-right tactical HUD corner ticks
          drawLine(bracketColor, Offset(bracketPad, bracketPad), Offset(bracketPad + bracketLen, bracketPad), strokeWidth = stroke)
          drawLine(bracketColor, Offset(bracketPad, bracketPad), Offset(bracketPad, bracketPad + bracketLen), strokeWidth = stroke)
          drawLine(bracketColor, Offset(size.width - bracketPad - bracketLen, size.height - bracketPad), Offset(size.width - bracketPad, size.height - bracketPad), strokeWidth = stroke)
          drawLine(bracketColor, Offset(size.width - bracketPad, size.height - bracketPad - bracketLen), Offset(size.width - bracketPad, size.height - bracketPad), strokeWidth = stroke)
        }

        AppThemeId.DEFAULT -> {
          if (tokens.prefersGlassSurface) {
            val sweepX = size.width * heroSweep
            val bandWidth = size.width * 0.36f
            drawRect(
              brush =
                Brush.linearGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      Color.White.copy(alpha = if (isDark) 0.08f else 0.22f),
                      Color.Transparent,
                    ),
                  start = Offset(sweepX - bandWidth, 0f),
                  end = Offset(sweepX + bandWidth, size.height),
                )
            )
          }
        }
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top Row: Today's full date + Shift Pill Badge + OT Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = null,
            tint = accentPrimary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = (todayInfo?.date ?: ShiftDate.today()).formatLong(strings.language),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = heroPrimaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (hasOt) {
            Surface(
              shape = RoundedCornerShape(50),
              color = tokens.otSolidBg,
              border = BorderStroke(1.dp, tokens.onOtSolid.copy(alpha = 0.25f)),
            ) {
              Text(
                text = "OT",
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                  ),
                color = tokens.onOtSolid,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          val pillLabel =
            if (!isWithinHorizon) {
              strings.todayLabel
            } else {
              todayInfo.customShift?.name
                ?: todayInfo.userCustomPatternSlot?.let {
                  if (it.isWorkDay) it.timeCategory.localizedLabel(isEn) else "Off"
                }
                ?: strings.shiftTypeLabel(todayInfo.effectiveShift)
            }
          val pillBg = tokens.heroBadgeBg
          val pillFg = tokens.heroBadgeFg
          Surface(
            shape = RoundedCornerShape(50),
            color = pillBg,
            border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier.size(7.dp).clip(CircleShape).background(accentPrimary)
              )
              Text(
                text = pillLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = pillFg,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Middle Row: Time/Message on left + Dynamic Glowing Clock illustration on right
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f).padding(end = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          when {
            todayInfo == null || !isWithinHorizon -> {
              Text(
                text =
                  if (!isScheduleConfigured) {
                    if (isEn) "No Active Shift Schedule" else "Belum Ada Jadwal Shift"
                  } else {
                    strings.dashNotSetTitle
                  },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = heroPrimaryInk,
              )
              Text(
                text =
                  if (!isScheduleConfigured) {
                    if (isEn) "No active shift or working hours yet. Open the Setup Guide to pick your rotation."
                    else "Belum ada jadwal kerja & jam shift aktif. Buka Panduan Setup untuk mengatur jadwal Anda."
                  } else {
                    strings.dashNotSetDesc
                  },
                style = MaterialTheme.typography.bodySmall,
                color = heroSecondaryInk,
              )
              Spacer(Modifier.height(2.dp))
              Surface(
                onClick = onSetupScheduleClick,
                shape = RoundedCornerShape(tokens.smallCornerDp.dp),
                color = tokens.buttonPrimaryBg,
                border = BorderStroke(1.dp, tokens.borderStrong),
                modifier = Modifier.testTag("hero_setup_schedule_button"),
              ) {
                Text(
                  text =
                    if (!isScheduleConfigured) {
                      if (isEn) "Start Setup Guide" else "Mulai Panduan Setup"
                    } else {
                      strings.dashSetupScheduleBtn
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = tokens.buttonPrimaryFg,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
            isOff -> {
              Text(
                text =
                  if (isEn) "Today is your Off / Rest day.\nHave a great rest!"
                  else "Hari ini Anda Off / Libur.\nSelamat beristirahat!",
                style =
                  MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                color = heroPrimaryInk,
              )
              val offSubTint =
                ContrastProtection.ensureOnGradientContrast(
                  preferred = tokens.warningFg,
                  gradientStops = cardGradientColors,
                  canvasBg = tokens.mainCanvasBg,
                )
              if (todayInfo.isOffOvertimeConfirmed) {
                Text(
                  text = "${strings.todayOffOtPrefix} • ${formatDurationMinutes(todayInfo.netOffWorkedMinutes)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = offSubTint,
                )
              } else if (todayInfo.manualOtCount > 0) {
                Text(
                  text =
                    if (isEn) "${todayInfo.manualOtCount} OT logged (${formatDurationMinutes(todayInfo.manualOtTotalMinutes)})"
                    else "${todayInfo.manualOtCount} OT tercatat (${formatDurationMinutes(todayInfo.manualOtTotalMinutes)})",
                  style = MaterialTheme.typography.labelMedium,
                  color = offSubTint,
                )
              }
            }
            else -> {
              val rawRange = todayInfo.effectiveShiftTimeRange
              val cleanRange = rawRange.replace("(+1 hari)", "").trim()
              val isOvernight = rawRange.contains("+1")
              val parts = cleanRange.split("–", "-").map { it.trim() }

              Text(
                text = cleanRange,
                style =
                  MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                  ),
                color = heroPrimaryInk,
                maxLines = 1,
              )
              Text(
                text =
                  if (parts.size >= 2) {
                    val overnightSuffix = if (isOvernight) " (+1)" else ""
                    "${strings.dashEntryTimeLabel} ${parts[0]}  •  ${strings.dashExitTimeLabel} ${parts[1]}$overnightSuffix"
                  } else {
                    strings.dashScheduleTodayLabel
                  },
                style = MaterialTheme.typography.bodySmall,
                color = heroSecondaryInk,
              )
            }
          }
        }

        // Dynamic Accent Alarm Clock Vector Artwork
        ShiftAlarmClockArtwork(
          accentColor = accentPrimary,
          secondaryColor = accentSecondary,
          startHour = todayInfo?.effectiveStartHour ?: 7,
          isOffDay = isOff || !isWithinHorizon,
          modifier = Modifier.size(84.dp),
        )
      }

      if (todayInfo != null && isWithinHorizon) {
        HorizontalDivider(color = heroDivider)

        // Bottom Bar: Status + Duration
        val statusValue =
          when {
            todayInfo.isOffOvertimeConfirmed -> strings.dashOffOtStatus
            isOff -> strings.dashOffStatus
            todayInfo.attended == true -> "${strings.dashWorkingStatus} ✓"
            todayInfo.attended == false ->
              todayInfo.effectiveAbsenceLabel(isEn) ?: strings.holidayNotAttended
            else -> strings.dashWorkingStatus
          }

        val totalMinutes =
          when {
            todayInfo.isOffOvertimeConfirmed -> todayInfo.netOffWorkedMinutes
            isOff -> todayInfo.manualOtTotalMinutes
            else ->
              ((todayInfo.effectiveRegularHours + todayInfo.effectiveOvertimeHours) * 60.0)
                .roundToInt() + todayInfo.manualOtTotalMinutes
          }
        val hoursUnit = if (isEn) "hrs" else "Jam"
        val durationValue =
          if (totalMinutes <= 0) "0 $hoursUnit"
          else if (totalMinutes % 60 == 0) "${totalMinutes / 60} $hoursUnit"
          else formatDurationMinutes(totalMinutes)

        val statusIconInk =
          ContrastProtection.pickBestForeground(
            surface = statusTextColor,
            darkCandidate = Color(0xFF10151B),
            lightCandidate = Color.White,
            minRatio = ContrastProtection.WCAG_LARGE_OR_UI,
            canvasBg = cardGradientColors.first(),
          )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(statusTextColor),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isOff && !todayInfo.isOffOvertimeConfirmed) Icons.Default.Schedule else Icons.Default.Check,
                contentDescription = null,
                tint = statusIconInk,
                modifier = Modifier.size(17.dp),
              )
            }
            Column {
              Text(
                text = strings.dashStatusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = heroSecondaryInk,
              )
              Text(
                text = statusValue,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = statusTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Box(
            modifier =
              Modifier.padding(horizontal = 10.dp)
                .width(1.dp)
                .height(30.dp)
                .background(heroDivider)
          )

          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(tokens.heroBadgeBg)
                  .border(1.dp, accentPrimary.copy(alpha = 0.45f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = tokens.heroBadgeFg,
                modifier = Modifier.size(17.dp),
              )
            }
            Column {
              Text(
                text = strings.dashDurationLabel,
                style = MaterialTheme.typography.labelMedium,
                color = heroSecondaryInk,
              )
              Text(
                text = durationValue,
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                  ),
                fontWeight = FontWeight.Bold,
                color = heroPrimaryInk,
                maxLines = 1,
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
private fun ShiftAlarmClockArtwork(
  accentColor: Color,
  secondaryColor: Color,
  startHour: Int,
  isOffDay: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.52f, h * 0.56f)
    val radius = w * 0.34f

    // Soft radial halo behind clock
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(accentColor.copy(alpha = 0.38f), Color.Transparent),
          center = center,
          radius = w * 0.56f,
        ),
      center = center,
      radius = w * 0.56f,
    )

    // Twin alarm bells
    rotate(degrees = -34f, pivot = center) {
      drawArc(
        brush = Brush.verticalGradient(listOf(accentColor, secondaryColor)),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = true,
        topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 1.28f),
        size = Size(radius * 0.84f, radius * 0.52f),
      )
    }
    rotate(degrees = 34f, pivot = center) {
      drawArc(
        brush = Brush.verticalGradient(listOf(accentColor, secondaryColor)),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = true,
        topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 1.28f),
        size = Size(radius * 0.84f, radius * 0.52f),
      )
    }

    // Little stand legs
    drawLine(
      color = accentColor.copy(alpha = 0.9f),
      start = Offset(center.x - radius * 0.48f, center.y + radius * 0.78f),
      end = Offset(center.x - radius * 0.70f, center.y + radius * 1.06f),
      strokeWidth = 3.5.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = accentColor.copy(alpha = 0.9f),
      start = Offset(center.x + radius * 0.48f, center.y + radius * 0.78f),
      end = Offset(center.x + radius * 0.70f, center.y + radius * 1.06f),
      strokeWidth = 3.5.dp.toPx(),
      cap = StrokeCap.Round,
    )

    // Outer metallic gradient bezel
    drawCircle(
      brush = Brush.linearGradient(listOf(accentColor, secondaryColor)),
      radius = radius,
      center = center,
    )

    // Crisp dial face
    drawCircle(
      color = Color(0xFFF1F5F9),
      radius = radius * 0.80f,
      center = center,
    )

    // Minimalist hour ticks (12, 3, 6, 9)
    val tickInner = radius * 0.62f
    val tickOuter = radius * 0.73f
    listOf(0f, 90f, 180f, 270f).forEach { deg ->
      val rad = Math.toRadians(deg.toDouble())
      val sx = center.x + (tickInner * kotlin.math.cos(rad)).toFloat()
      val sy = center.y + (tickInner * kotlin.math.sin(rad)).toFloat()
      val ex = center.x + (tickOuter * kotlin.math.cos(rad)).toFloat()
      val ey = center.y + (tickOuter * kotlin.math.sin(rad)).toFloat()
      drawLine(
        color = Color(0xFF1E293B),
        start = Offset(sx, sy),
        end = Offset(ex, ey),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    // Clock hands pointing to shift start hour (or peaceful 10:10 on Off)
    val hourAngleDeg =
      if (isOffDay) -150f
      else ((startHour % 12) * 30f) - 90f
    val minuteAngleDeg = if (isOffDay) -30f else -90f

    val hRad = Math.toRadians(hourAngleDeg.toDouble())
    drawLine(
      color = Color(0xFF0F172A),
      start = center,
      end =
        Offset(
          center.x + (radius * 0.42f * kotlin.math.cos(hRad)).toFloat(),
          center.y + (radius * 0.42f * kotlin.math.sin(hRad)).toFloat(),
        ),
      strokeWidth = 2.8.dp.toPx(),
      cap = StrokeCap.Round,
    )

    val mRad = Math.toRadians(minuteAngleDeg.toDouble())
    drawLine(
      color = accentColor,
      start = center,
      end =
        Offset(
          center.x + (radius * 0.56f * kotlin.math.cos(mRad)).toFloat(),
          center.y + (radius * 0.56f * kotlin.math.sin(mRad)).toFloat(),
        ),
      strokeWidth = 2.dp.toPx(),
      cap = StrokeCap.Round,
    )

    drawCircle(
      color = accentColor,
      radius = 3.dp.toPx(),
      center = center,
    )
  }
}

@Composable
private fun DashboardGlassContainer(
  modifier: Modifier = Modifier,
  solidColor: Color = DashCardBg,
  solidBorder: BorderStroke = BorderStroke(1.dp, DashSubtleBorder),
  accentTint: Color? = null,
  content: @Composable () -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val shape = RoundedCornerShape(tokens.cardCornerDp.dp)
  if (tokens.prefersGlassSurface) {
    AuroraGlassSurface(
      shape = shape,
      accentTint = accentTint,
      modifier = modifier.fillMaxWidth(),
    ) {
      content()
    }
  } else {
    Surface(
      shape = shape,
      color = solidColor,
      border = solidBorder,
      shadowElevation = 0.dp,
      modifier = modifier.fillMaxWidth(),
    ) {
      content()
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RotationSummaryCard(
  uiState: CalendarUiState,
  onOpenScheduleSettings: () -> Unit,
  onOpenStartDatePicker: () -> Unit,
  onSelectHorizon: (ScheduleHorizon) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val activeGlobalShift =
    if (!uiState.settings.useCustomShiftMode) {
      OtCalculator.resolveActiveGlobalCustomShift(
        uiState.settings,
        uiState.customShiftTypes.associateBy { it.cloudId },
      )
    } else null
  val isShift62 =
    uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 && activeGlobalShift == null
  val isShift52 =
    uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 && activeGlobalShift == null

  DashboardGlassContainer(
    solidColor = DashCardAltBg,
    solidBorder = BorderStroke(1.dp, DashSubtleBorder),
    modifier = Modifier.testTag("rotation_summary_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(15.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top row: Dynamic Pattern Name & Sequence + "Atur Jadwal >" button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                Brush.linearGradient(
                  listOf(DashEmerald.copy(alpha = 0.20f), DashCyan.copy(alpha = 0.20f))
                )
              )
              .border(1.dp, DashCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Sync,
            contentDescription = null,
            tint = DashCyan,
            modifier = Modifier.size(22.dp),
          )
        }

        val isConfigured = uiState.settings.isShiftScheduleConfigured
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text =
              when {
                !isConfigured ->
                  if (isEn) "Shift Schedule Not Set" else "Jadwal Shift Belum Diatur"
                activeGlobalShift != null -> activeGlobalShift.name
                isShift62 -> if (isEn) "Shift 6-2 Pattern" else "Rotasi Shift 6-2"
                isShift52 -> if (isEn) "Steady-Day (8j) Pattern" else "Pola Steady-Day (8j)"
                else -> if (isEn) "Shift 4-2 Rotation" else "Rotasi Shift 4-2"
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DashTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              when {
                !isConfigured ->
                  if (isEn) "No active shift pattern or working hours yet. Select a pattern or horizon below."
                  else "Belum ada pola shift & jam kerja aktif. Pilih pola atau rentang tanggal di bawah."
                activeGlobalShift != null -> activeGlobalShift.summaryCycleText()
                isShift62 ->
                  if (isEn) "Pattern: 2 Morning • 2 Afternoon • 2 Night • 2 Off"
                  else "Pola: 2 Pagi • 2 Sore • 2 Malam • 2 Off"
                isShift52 -> {
                  val range52 = OtCalculator.formattedShift52TimeRange(ShiftType.PAGI, uiState.settings)
                  if (isEn) "Pattern: Mon–Fri $range52 • Sat–Sun Off"
                  else "Pola: Sen–Jum $range52 • Sab–Min Off"
                }
                else ->
                  if (isEn) "Pattern: 2 Morning • 2 Night • 2 Off"
                  else "Pola: 2 Pagi • 2 Malam • 2 Off"
              },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = DashMutedText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        val tokensRot2 = LocalThemeTokens.current
        Surface(
          onClick = onOpenScheduleSettings,
          shape = RoundedCornerShape(999.dp),
          color = tokensRot2.buttonSecondaryBg,
          border = BorderStroke(1.dp, tokensRot2.buttonSecondaryBorder),
          modifier = Modifier.testTag("open_schedule_settings_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = null,
              tint = tokensRot2.accentPrimary,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = strings.dashSetupScheduleBtn,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = tokensRot2.buttonSecondaryFg,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = tokensRot2.buttonSecondaryFg,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }

      // Dynamic Shift Counts Strip (Pagi, Sore if applicable, Malam, Off)
      if (uiState.settings.isShiftScheduleConfigured) {
      uiState.horizonSummary?.let { summary ->
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val (pagiFill, pagiBorder) = shiftSwatchColors(ShiftColorCategory.PAGI)
          val (soreFill, soreBorder) = shiftSwatchColors(ShiftColorCategory.SORE)
          val (malamFill, malamBorder) = shiftSwatchColors(ShiftColorCategory.MALAM)
          val (offFill, offBorder) = shiftSwatchColors(ShiftColorCategory.OFF)
          ShiftCountMiniPill(
            label = if (isEn) "${summary.pagiCount} Morning" else "${summary.pagiCount} Pagi",
            dotColor = pagiFill,
            borderColor = pagiBorder,
          )
          if (isShift62 || summary.soreCount > 0) {
            ShiftCountMiniPill(
              label = if (isEn) "${summary.soreCount} Afternoon" else "${summary.soreCount} Sore",
              dotColor = soreFill,
              borderColor = soreBorder,
            )
          }
          if (!isShift52 || summary.malamCount > 0) {
            ShiftCountMiniPill(
              label = if (isEn) "${summary.malamCount} Night" else "${summary.malamCount} Malam",
              dotColor = malamFill,
              borderColor = malamBorder,
            )
          }
          ShiftCountMiniPill(
            label = "${summary.offCount} Off",
            dotColor = offFill,
            borderColor = offBorder,
          )
          if (summary.customShiftCount > 0) {
            ShiftCountMiniPill(
              label =
                if (isEn) "${summary.customShiftCount} Custom"
                else "${summary.customShiftCount} Kustom",
              dotColor = DashCyan,
            )
          }
          if (summary.holidayWorkCount > 0) {
            ShiftCountMiniPill(
              label =
                if (isShift62) {
                  if (isEn) "${summary.holidayWorkCount} Holidays" else "${summary.holidayWorkCount} Tgl Merah"
                } else {
                  if (isEn) "${summary.holidayWorkCount} Hol. OT" else "${summary.holidayWorkCount} OT Libur"
                },
              dotColor = DashOtColor,
            )
          }
        }
      }
      }

      HorizontalDivider(color = DashSubtleBorder)

      // Start Date & Quick Horizon Selector Row (keeps all quick schedule generation intact)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val startStr = uiState.settings.rotationStartDate.formatShort(strings.language)
        Surface(
          onClick = onOpenStartDatePicker,
          shape = RoundedCornerShape(10.dp),
          color = DashInnerBg,
          border = BorderStroke(1.dp, DashEmerald.copy(alpha = 0.35f)),
          modifier = Modifier.testTag("change_start_date_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = strings.startDateButton,
              tint = DashEmerald,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = startStr,
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.SemiBold,
                ),
              color = DashTextPrimary,
              maxLines = 1,
            )
          }
        }

        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          ScheduleHorizon.entries.forEach { horizon ->
            val selected =
              uiState.settings.isShiftScheduleConfigured && uiState.settings.scheduleHorizon == horizon
            val tokensChip = LocalThemeTokens.current
            Surface(
              onClick = { onSelectHorizon(horizon) },
              shape = RoundedCornerShape(10.dp),
              color = if (selected) tokensChip.chipSelectedBg else tokensChip.chipBg,
              border =
                BorderStroke(
                  1.dp,
                  if (selected) tokensChip.chipSelectedBorder else tokensChip.chipBorder,
                ),
              modifier = Modifier.weight(1f).testTag("horizon_chip_${horizon.months}"),
            ) {
              Text(
                text = strings.horizonShort(horizon),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokensChip.chipSelectedFg else tokensChip.chipFg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(vertical = 7.dp),
              )
            }
          }
      }
    }
  }
}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomShiftCalendarSummaryCard(
  uiState: CalendarUiState,
  onOpenCustomShift: () -> Unit,
  onDisableCustomShiftMode: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val activePatterns = uiState.userCustomShiftPatterns.filter { it.isApplied }.sortedBy { it.startDate }

  DashboardGlassContainer(
    solidColor = DashCardAltBg,
    solidBorder = BorderStroke(1.dp, DashEmerald.copy(alpha = 0.50f)),
    accentTint = DashEmerald,
    modifier = Modifier.testTag("custom_shift_calendar_summary_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(15.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                Brush.linearGradient(
                  listOf(DashEmerald.copy(alpha = 0.22f), DashCyan.copy(alpha = 0.22f))
                )
              )
              .border(1.dp, DashEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = null,
            tint = DashEmerald,
            modifier = Modifier.size(22.dp),
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text =
              if (isEn) "Custom Shift (${activePatterns.size}/${CustomShiftLimits.MAX_ACTIVE_PATTERNS} Active)"
              else "Custom Shift (${activePatterns.size}/${CustomShiftLimits.MAX_ACTIVE_PATTERNS} Aktif)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DashTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (activePatterns.isEmpty()) {
                if (isEn) "No active custom patterns. Outside dates default to Off."
                else "Belum ada pola aktif. Tanggal lain otomatis Off."
              } else {
                if (isEn) "Active custom patterns on calendar (no mixing with regular shifts)"
                else "Pola Custom Shift aktif di kalender (terpisah dari shift reguler)"
              },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = DashMutedText,
          )
        }
      }

      if (activePatterns.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          activePatterns.forEach { pattern ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DashInnerBg,
              border = BorderStroke(1.dp, DashSubtleBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = pattern.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DashTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val cycleText =
                    if (pattern.cycleCount <= 1) {
                      if (isEn) "1x (No Cycle)" else "Tanpa Siklus (1x)"
                    } else {
                      "${pattern.cycleCount}x"
                    }
                  Text(
                    text =
                      "${pattern.startDate.formatShort(strings.language)} – ${pattern.endDate.formatShort(strings.language)} • $cycleText",
                    style = MaterialTheme.typography.labelSmall,
                    color = DashMutedText,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                  pattern.schedules.forEach { slot ->
                    val slotStops =
                      listOf(
                        Color(slot.gradientPreset.startHex),
                        Color(slot.gradientPreset.endHex),
                      )
                    val slotCodeInk = ContrastProtection.bestOnGradient(slotStops)
                    Box(
                      modifier =
                        Modifier.size(18.dp)
                          .clip(RoundedCornerShape(5.dp))
                          .background(Brush.linearGradient(slotStops)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = slot.timeCategory.code,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.Bold,
                        color = slotCodeInk,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = DashSubtleBorder)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          onClick = onOpenCustomShift,
          shape = RoundedCornerShape(10.dp),
          color = DashEmerald.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, DashEmerald.copy(alpha = 0.55f)),
          modifier = Modifier.weight(1f).testTag("open_custom_shift_summary_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              tint = DashEmerald,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = strings.customShiftManageBtn,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = DashTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          onClick = onDisableCustomShiftMode,
          shape = RoundedCornerShape(10.dp),
          color = DashInnerBg,
          border = BorderStroke(1.dp, DashCyan.copy(alpha = 0.5f)),
          modifier = Modifier.weight(1f).testTag("back_to_regular_shift_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.customShiftBackRegularBtn,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = DashCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ShiftCountMiniPill(
  label: String,
  dotColor: Color,
  borderColor: Color? = null,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = DashInnerBg,
    border = BorderStroke(1.dp, DashSubtleBorder),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier =
          Modifier.size(9.dp)
            .clip(CircleShape)
            .background(dotColor)
            .then(
              if (borderColor != null) Modifier.border(1.2.dp, borderColor, CircleShape)
              else Modifier
            )
      )
      Text(
        text = label,
        style =
          MaterialTheme.typography.labelMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
          ),
        color = DashTextPrimary,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShiftCalendarCard(
  uiState: CalendarUiState,
  selectedDateHighlight: ShiftDate?,
  onChangeMonth: (Int) -> Unit,
  onJumpToday: () -> Unit,
  onJumpToMonth: (ShiftYearMonth) -> Unit,
  onDayClick: (ShiftDate) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isShift62 = uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2
  val isShift52 = uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2

  val startYm = uiState.settings.rotationStartDate.toYearMonth()
  val activeCustomPatterns =
    uiState.userCustomShiftPatterns.filter { it.isApplied }.sortedBy { it.startDate }
  val horizonMonths =
    remember(
      uiState.settings.useCustomShiftMode,
      activeCustomPatterns,
      startYm,
      uiState.settings.scheduleHorizon,
    ) {
      if (uiState.settings.useCustomShiftMode && activeCustomPatterns.isNotEmpty()) {
        val minYm = activeCustomPatterns.minOf { it.startDate }.toYearMonth()
        val maxYm = activeCustomPatterns.maxOf { it.endDate }.toYearMonth()
        buildList {
          var cursor = minYm
          var guard = 0
          while (cursor <= maxYm && guard < 24) {
            add(cursor)
            cursor = cursor.plusMonths(1)
            guard++
          }
        }
      } else {
        (0 until uiState.settings.scheduleHorizon.months).map { offset -> startYm.plusMonths(offset) }
      }
    }
  val monthListState = rememberLazyListState()
  val activeHorizonIndex = horizonMonths.indexOf(uiState.viewedMonth)

  LaunchedEffect(activeHorizonIndex) {
    if (activeHorizonIndex >= 0) {
      monthListState.animateScrollToItem(activeHorizonIndex)
    }
  }

  val tokensCal = LocalThemeTokens.current
  val isDark = tokensCal.isDark
  DashboardGlassContainer(
    solidColor = DashCardBg,
    solidBorder = BorderStroke(if (isDark) 1.dp else 1.5.dp, DashCalendarCardBorder),
    modifier = Modifier.testTag("shift_calendar_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Calendar Header Row matching reference layout
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(
            imageVector = Icons.Default.CalendarMonth,
            contentDescription = null,
            tint = DashEmerald,
            modifier = Modifier.size(19.dp),
          )
          Text(
            text = strings.dashCalendarTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
            fontWeight = FontWeight.Bold,
            color = DashTextPrimary,
            maxLines = 1,
          )
        }

        Spacer(Modifier.weight(1f))

        IconButton(
          onClick = { onChangeMonth(-1) },
          modifier = Modifier.size(34.dp).testTag("prev_month_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = strings.prevMonthDesc,
            tint = DashTextPrimary,
          )
        }

        Text(
          text = uiState.viewedMonth.format(strings.language),
          style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
          fontWeight = FontWeight.Bold,
          color = DashTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 2.dp).testTag("calendar_month_title"),
        )

        IconButton(
          onClick = { onChangeMonth(1) },
          modifier = Modifier.size(34.dp).testTag("next_month_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = strings.nextMonthDesc,
            tint = DashTextPrimary,
          )
        }

        Surface(
          onClick = onJumpToday,
          shape = RoundedCornerShape(10.dp),
          color = DashInnerBg,
          border = BorderStroke(if (isDark) 1.dp else 1.5.dp, DashCalendarCellBorder),
          modifier = Modifier.padding(start = 2.dp).size(34.dp).testTag("jump_today_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Today,
              contentDescription = strings.jumpTodayDesc,
              tint = DashCyan,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }

      // Quick Horizon Month Strip
      LazyRow(
        state = monthListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        itemsIndexed(horizonMonths) { _, ym ->
          val isCurrent = ym == uiState.viewedMonth
          val shortMonth =
            if (isEn) ShiftDate.ENGLISH_MONTHS_SHORT[ym.month - 1]
            else ShiftDate.INDONESIAN_MONTHS_SHORT[ym.month - 1]
          val shortYear = (ym.year % 100).toString().padStart(2, '0')
          Surface(
            onClick = { onJumpToMonth(ym) },
            shape = RoundedCornerShape(10.dp),
            color = if (isCurrent) tokensCal.chipSelectedBg else tokensCal.chipBg,
            border =
              BorderStroke(
                if (isDark) 1.dp else 1.5.dp,
                if (isCurrent) tokensCal.chipSelectedBorder else tokensCal.chipBorder,
              ),
            modifier = Modifier.testTag("horizon_month_chip_${ym.year}_${ym.month}"),
          ) {
            Text(
              text = "$shortMonth '$shortYear",
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                ),
              color = if (isCurrent) tokensCal.chipSelectedFg else tokensCal.chipFg,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              maxLines = 1,
            )
          }
        }
      }

      // Weekday Headers (Sen..Min)
      Row(modifier = Modifier.fillMaxWidth()) {
        strings.weekdaysShort.forEachIndexed { idx, day ->
          Text(
            text = day,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (idx == 6) DashHolidayRed else DashMutedText,
          )
        }
      }

      // Smooth Month Transition for 7-Column Calendar Grid
      AnimatedContent(
        targetState = Pair(uiState.viewedMonth, uiState.calendarDays),
        transitionSpec = {
          if (tokensCal.themeId != AppThemeId.DEFAULT) {
            fadeIn(AuroraMotion.cardSpring()) togetherWith fadeOut(tween(140))
          } else {
            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
          }
        },
        label = "calendar_month_grid",
      ) { (_, days) ->
        if (days.isNotEmpty()) {
          val hasTodayCell = remember(days) { days.any { it.isToday } }
          val todayPulse =
            if (hasTodayCell) {
              val todayTransition = rememberInfiniteTransition(label = "today_date_highlight")
              val pulse by
                todayTransition.animateFloat(
                  initialValue = 0f,
                  targetValue = 1f,
                  animationSpec =
                    infiniteRepeatable(
                      animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                      repeatMode = RepeatMode.Reverse,
                    ),
                  label = "today_pulse",
                )
              pulse
            } else {
              0f
            }
          val firstDayOffset = days.first().date.dayOfWeekMondayFirst() - 1
          val totalSlots = firstDayOffset + days.size
          val rowCount = (totalSlots + 6) / 7

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until rowCount) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                for (col in 0 until 7) {
                  val slotIndex = row * 7 + col
                  val dayIndex = slotIndex - firstDayOffset
                  if (dayIndex in days.indices) {
                    val dayInfo = days[dayIndex]
                    DarkCalendarDayCell(
                      dayInfo = dayInfo,
                      isSelected = selectedDateHighlight == dayInfo.date,
                      todayPulse = if (dayInfo.isToday) todayPulse else 0f,
                      modifier = Modifier.weight(1f),
                      onClick = { onDayClick(dayInfo.date) },
                    )
                  } else {
                    Spacer(modifier = Modifier.weight(1f).aspectRatio(0.84f))
                  }
                }
              }
            }
          }
        }
      }

      // Sleek Compact Legend (synchronized 1:1 with calendar cell fills & borders)
      FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val (pagiFill, pagiBorder) = shiftSwatchColors(ShiftColorCategory.PAGI)
        val (soreFill, soreBorder) = shiftSwatchColors(ShiftColorCategory.SORE)
        val (malamFill, malamBorder) = shiftSwatchColors(ShiftColorCategory.MALAM)
        val (offFill, offBorder) = shiftSwatchColors(ShiftColorCategory.OFF)
        DarkLegendItem(color = pagiFill, borderColor = pagiBorder, label = strings.legendPagi)
        if (uiState.settings.useCustomShiftMode || isShift62 || (uiState.horizonSummary?.soreCount ?: 0) > 0) {
          DarkLegendItem(color = soreFill, borderColor = soreBorder, label = strings.legendSore)
        }
        if (uiState.settings.useCustomShiftMode || !isShift52 || (uiState.horizonSummary?.malamCount ?: 0) > 0) {
          DarkLegendItem(color = malamFill, borderColor = malamBorder, label = strings.legendMalam)
        }
        DarkLegendItem(color = offFill, borderColor = offBorder, label = strings.legendOff)
        DarkLegendItem(color = DashOtColor, label = "OT", isCircle = true)
        DarkLegendItem(color = DashHolidayRed, label = strings.outsideHorizonHolidayLabel, isCircle = true)
      }
    }
  }
}

@Composable
private fun DarkCalendarDayCell(
  dayInfo: DayScheduleInfo,
  isSelected: Boolean,
  todayPulse: Float = 0f,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val themeId = tokens.themeId
  val isDark = tokens.isDark
  val isAurora = themeId == AppThemeId.IOS_AURORA
  val showShift = dayInfo.isWithinHorizon
  val isSunday = dayInfo.date.dayOfWeekMondayFirst() == 7
  val hasHoliday = dayInfo.holiday != null
  val hasOt =
    showShift && (dayInfo.hasAnyOvertimeMarker || dayInfo.isHolidayWorkOvertime)

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = if (themeId != AppThemeId.DEFAULT) AuroraMotion.pressSpring() else tween(90),
      label = "day_cell_scale",
    )

  val useTintedThemeCells =
    themeId == AppThemeId.INDUSTRIAL_COMMAND ||
      themeId == AppThemeId.PASTEL_DREAM ||
      themeId == AppThemeId.OBSIDIAN_YELLOW_GLASS

  // Strictly preserve base shift colors; do NOT override base color with holiday color
  val baseBg =
    if (!showShift) {
      tokens.shiftOutsideBg
    } else if (useTintedThemeCells) {
      when (dayInfo.effectiveColorCategory) {
        ShiftColorCategory.PAGI -> tokens.shiftPagiBg
        ShiftColorCategory.SORE -> tokens.shiftSoreBg
        ShiftColorCategory.MALAM -> tokens.shiftMalamBg
        ShiftColorCategory.OFF -> tokens.shiftOffBg
        ShiftColorCategory.HOLIDAY -> tokens.warningBg
      }
    } else {
      when (dayInfo.effectiveColorCategory) {
        ShiftColorCategory.PAGI -> DashPagiBg
        ShiftColorCategory.SORE -> DashSoreBg
        ShiftColorCategory.MALAM -> DashMalamBg
        ShiftColorCategory.OFF -> DashOffBg
        ShiftColorCategory.HOLIDAY -> DashOtColor
      }
    }

  val customGrad = if (showShift) dayInfo.effectiveGradientColors else null

  val contentColor =
    when {
      !showShift ->
        when {
          hasHoliday -> tokens.shiftOutsideHolidayFg
          isSunday -> tokens.shiftOutsideSundayFg
          else -> tokens.shiftOutsideOnBg
        }
      customGrad != null ->
        ContrastProtection.bestOnGradient(
          gradientStops = listOf(Color(customGrad.first), Color(customGrad.second)),
          darkCandidate = Color(0xFF10151B),
          lightCandidate = Color.White,
          canvasBg = tokens.cardBg,
        )
      useTintedThemeCells ->
        when (dayInfo.effectiveColorCategory) {
          ShiftColorCategory.PAGI -> tokens.shiftPagiOnBg
          ShiftColorCategory.SORE -> tokens.shiftSoreOnBg
          ShiftColorCategory.MALAM -> tokens.shiftMalamOnBg
          ShiftColorCategory.OFF -> tokens.shiftOffOnBg
          ShiftColorCategory.HOLIDAY -> tokens.warningFg
        }
      else ->
        ContrastProtection.pickBestForeground(
          surface = baseBg,
          darkCandidate = Color(0xFF10151B),
          lightCandidate = Color.White,
          canvasBg = tokens.cardBg,
        )
    }

  val cornerDp = tokens.smallCornerDp.coerceAtMost(13)
  val shape = RoundedCornerShape(cornerDp.dp)
  val todayRingColor = tokens.focusRing
  val todaySecondaryColor = tokens.accentPrimary
  val borderModifier =
    when {
      dayInfo.isToday ->
        Modifier.border(
          width = (2.3f + 0.4f * todayPulse).dp,
          color = todayRingColor.copy(alpha = 0.85f + 0.15f * todayPulse),
          shape = shape,
        )
      isSelected -> Modifier.border(if (isDark && !isAurora) 2.dp else 2.5.dp, tokens.textPrimary, shape)
      hasHoliday -> Modifier.border(if (isDark && !isAurora) 1.2.dp else 1.8.dp, DashHolidayRed, shape)
      useTintedThemeCells && showShift -> {
        val catAccent =
          when (dayInfo.effectiveColorCategory) {
            ShiftColorCategory.PAGI -> tokens.shiftPagiAccent
            ShiftColorCategory.SORE -> tokens.shiftSoreAccent
            ShiftColorCategory.MALAM -> tokens.shiftMalamAccent
            ShiftColorCategory.OFF -> tokens.shiftOffAccent
            ShiftColorCategory.HOLIDAY -> tokens.warningBorder
          }
        Modifier.border(1.dp, catAccent.copy(alpha = if (isDark) 0.55f else 0.72f), shape)
      }
      else -> Modifier.border(if (isAurora || isDark) 0.9.dp else 1.4.dp, DashCalendarCellBorder, shape)
    }

  val todayAuraModifier =
    if (dayInfo.isToday) {
      Modifier.drawBehind {
        val cornerPx = cornerDp.dp.toPx()
        val haloExpand = (2.5f + 2.5f * todayPulse).dp.toPx()
        // Outer luminous aura matched to active theme (zero shadow polygon overhead at 120Hz)
        drawRoundRect(
          color = todayRingColor.copy(alpha = (if (isDark) 0.24f else 0.20f) + 0.16f * todayPulse),
          topLeft = Offset(-haloExpand, -haloExpand),
          size = Size(size.width + haloExpand * 2f, size.height + haloExpand * 2f),
          cornerRadius = CornerRadius(cornerPx + haloExpand, cornerPx + haloExpand),
          style = Stroke(width = (2.2f + 1.2f * todayPulse).dp.toPx()),
        )
        drawRoundRect(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  todayRingColor.copy(alpha = (if (isDark) 0.16f else 0.12f) + 0.12f * todayPulse),
                  todaySecondaryColor.copy(alpha = 0.05f),
                  Color.Transparent,
                ),
              center = Offset(size.width * 0.5f, size.height * 0.5f),
              radius = size.maxDimension * (0.76f + 0.12f * todayPulse),
            ),
          topLeft = Offset(-haloExpand, -haloExpand),
          size = Size(size.width + haloExpand * 2f, size.height + haloExpand * 2f),
          cornerRadius = CornerRadius(cornerPx + haloExpand, cornerPx + haloExpand),
        )
      }
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .aspectRatio(0.84f)
        .then(todayAuraModifier)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .then(
          when {
            customGrad != null ->
              Modifier.background(
                Brush.linearGradient(
                  listOf(Color(customGrad.first), Color(customGrad.second))
                )
              )
            isAurora && showShift && dayInfo.effectiveColorCategory == ShiftColorCategory.OFF ->
              Modifier.background(
                Brush.verticalGradient(
                  listOf(AuroraStatusOff, Color(0xFF64748B))
                )
              )
            isAurora && showShift ->
              Modifier.background(
                Brush.verticalGradient(
                  listOf(baseBg, baseBg.copy(alpha = 0.88f))
                )
              )
            else -> Modifier.background(baseBg)
          }
        )
        .then(
          if (dayInfo.isToday) {
            Modifier.drawBehind {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        todayRingColor.copy(alpha = (if (isDark) 0.24f else 0.18f) + 0.14f * todayPulse),
                        Color.Transparent,
                      ),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.65f,
                  ),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = size.maxDimension * 0.65f,
              )
            }
          } else {
            Modifier
          }
        )
        .then(borderModifier)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .padding(4.dp)
        .testTag("calendar_day_${dayInfo.date.toIsoString()}"),
  ) {
    // Top-center pulsing theme beacon pill on Today's date for instant recognition
    if (dayInfo.isToday) {
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .width((12f + 4f * todayPulse).dp)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(todayRingColor.copy(alpha = 0.85f + 0.15f * todayPulse))
            .testTag("calendar_today_beacon"),
      )
    }

    // Top-right OT orange indicator dot
    if (hasOt) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .size(7.dp)
            .clip(CircleShape)
            .background(tokens.otSolidBg)
            .border(1.dp, tokens.cardBg.copy(alpha = 0.85f), CircleShape)
      )
    }

    // Top-left Holiday star/dot indicator (does NOT replace base shift color!)
    if (hasHoliday) {
      Box(
        modifier =
          Modifier.align(Alignment.TopStart)
            .size(6.dp)
            .clip(CircleShape)
            .background(DashHolidayRed)
      )
    }

    // Center content: Day number + Shift Letter (P / S / M / L)
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = dayInfo.date.day.toString(),
        style =
          MaterialTheme.typography.labelMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 13.5.sp,
            fontWeight = if (dayInfo.isToday) FontWeight.ExtraBold else FontWeight.Bold,
          ),
        color = contentColor,
        maxLines = 1,
      )
      if (showShift) {
        Text(
          text = dayInfo.effectiveShiftCode,
          style =
            MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
            ),
          color = contentColor.copy(alpha = 0.94f),
          maxLines = 1,
        )
      }
    }

    // Bottom corner markers: Attendance check/cross + Reminder bell / Override
    if (showShift) {
      Row(
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        when {
          dayInfo.isOverridden ->
            Icon(
              imageVector = Icons.Default.SwapHoriz,
              contentDescription = "Diubah",
              tint = contentColor.copy(alpha = 0.88f),
              modifier = Modifier.size(9.dp),
            )
          dayInfo.hasReminder ->
            Icon(
              imageVector = Icons.Default.NotificationsActive,
              contentDescription = "Pengingat",
              tint = contentColor.copy(alpha = 0.88f),
              modifier = Modifier.size(9.dp),
            )
          else -> Spacer(Modifier.size(9.dp))
        }

        when (dayInfo.attended) {
          true ->
            Box(
              modifier =
                Modifier.size(11.dp)
                  .clip(CircleShape)
                  .background(tokens.successSolidBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Hadir",
                tint = tokens.onSuccessSolid,
                modifier = Modifier.size(8.dp),
              )
            }
          false ->
            Box(
              modifier =
                Modifier.size(11.dp)
                  .clip(CircleShape)
                  .background(tokens.dangerSolidBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = dayInfo.effectiveAbsenceLabel(false) ?: "Tidak hadir",
                tint = tokens.onDangerSolid,
                modifier = Modifier.size(8.dp),
              )
            }
          null -> Spacer(Modifier.size(11.dp))
        }
      }
    }
  }
}

@Composable
private fun DarkLegendItem(
  color: Color,
  label: String,
  isCircle: Boolean = false,
  isBorderOnly: Boolean = false,
  borderColor: Color? = null,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(4.dp)
    Box(
      modifier =
        Modifier.size(11.dp)
          .clip(shape)
          .then(
            when {
              isBorderOnly -> Modifier.border(1.5.dp, color, shape)
              borderColor != null -> Modifier.background(color).border(1.2.dp, borderColor, shape)
              else -> Modifier.background(color)
            }
          )
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
      color = DashMutedText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MonthlyHolidaysSummaryCard(
  uiState: CalendarUiState,
  isShift62: Boolean,
  onSyncHolidays: () -> Unit,
  onSelectDate: (ShiftDate) -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalThemeTokens.current

  DashboardGlassContainer(
    solidColor = DashCardAltBg,
    solidBorder = BorderStroke(1.dp, DashSubtleBorder),
    modifier = Modifier.testTag("monthly_holidays_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(15.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = DashHolidayRed,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = strings.dashHolidaysTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
            fontWeight = FontWeight.Bold,
            color = DashTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (uiState.monthHolidays.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(50),
              color = tokens.dangerBg,
              border = BorderStroke(1.dp, tokens.dangerBorder),
            ) {
              Text(
                text = uiState.monthHolidays.size.toString(),
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = tokens.dangerFg,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }

        TextButton(onClick = onSyncHolidays) {
          Icon(
            Icons.Default.Sync,
            contentDescription = null,
            tint = DashCyan,
            modifier = Modifier.size(15.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (uiState.isSyncingHolidays) strings.syncingLabel else strings.syncLabel,
            color = DashCyan,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (uiState.monthHolidays.isEmpty()) {
        Text(
          text = strings.dashNoHolidaysAvailable,
          style = MaterialTheme.typography.bodySmall,
          color = DashMutedText,
        )
      } else {
        val otInk = tokens.warningFg
        val holInk = tokens.dangerFg
        uiState.monthHolidays.forEach { dayInfo ->
          val holiday = dayInfo.holiday ?: return@forEach
          val isHolOt = dayInfo.isHolidayWorkOvertime || dayInfo.manualOtCount > 0
          Surface(
            onClick = { onSelectDate(dayInfo.date) },
            shape = RoundedCornerShape(tokens.smallCornerDp.dp),
            color = if (isHolOt) tokens.warningBg else DashInnerBg,
            border =
              BorderStroke(
                1.dp,
                if (isHolOt) tokens.warningBorder else DashSubtleBorder,
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                      if (isHolOt) tokens.warningSolidBg
                      else tokens.dangerBg
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = dayInfo.date.day.toString(),
                  style =
                    MaterialTheme.typography.titleSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = if (isHolOt) tokens.onWarningSolid else holInk,
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = holiday.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = DashTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val shiftTitle =
                  dayInfo.customShift?.name
                    ?: dayInfo.globalCustomShiftName
                    ?: strings.shiftTypeLabel(dayInfo.effectiveShift)
                Text(
                  text =
                    when {
                      !dayInfo.isWithinHorizon -> strings.holidayOutOfHorizon
                      dayInfo.isHolidayWorkOvertime -> "$shiftTitle • ${strings.holidayAutoOt}"
                      dayInfo.manualOtCount > 0 ->
                        "$shiftTitle • ${dayInfo.manualOtCount} OT (${formatDurationMinutes(dayInfo.manualOtTotalMinutes)})"
                      isShift62 && dayInfo.isWorkingShift ->
                        "$shiftTitle • ${strings.holidayAddManualOtHint}"
                      else -> "$shiftTitle (${strings.holidayNotAttended})"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = if (isHolOt) otInk else DashMutedText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              if (isHolOt) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = tokens.otSolidBg,
                ) {
                  Text(
                    text = if (dayInfo.manualOtCount > 1) "OT×${dayInfo.manualOtCount}" else "OT",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onOtSolid,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
