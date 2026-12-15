package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.formatRupiah
import com.example.domain.OtCalculator
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupOnboardingChecklistBanner(
  settings: UserSettings,
  userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  onOpenTutorial: () -> Unit,
  onOpenShiftPatternSettings: () -> Unit,
  onOpenStartDatePicker: () -> Unit,
  onOpenSalarySettings: () -> Unit,
  onMarkTutorialDone: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current

  val hasActiveCustom = settings.useCustomShiftMode && userCustomPatterns.any { it.isApplied }
  val isScheduleReady = settings.isShiftScheduleConfigured || hasActiveCustom
  val isSalaryReady = settings.isSalaryConfigured || !settings.showSalaryFeatures
  val completedCount = (if (isScheduleReady) 1 else 0) + (if (isSalaryReady) 1 else 0)
  val allPrimaryReady = isScheduleReady && isSalaryReady

  val shape = RoundedCornerShape(tokens.cardCornerDp.dp)
  val borderColor =
    if (allPrimaryReady) tokens.successFg.copy(alpha = 0.45f)
    else tokens.accentPrimary.copy(alpha = 0.48f)

  val cardContent: @Composable () -> Unit = {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(
                Brush.linearGradient(
                  listOf(
                    tokens.accentPrimary.copy(alpha = 0.22f),
                    tokens.accentSecondary.copy(alpha = 0.20f),
                  )
                )
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = tokens.accentPrimary,
            modifier = Modifier.size(20.dp),
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text =
              if (allPrimaryReady) {
                if (isEn) "Initial Setup Ready" else "Pengaturan Awal Siap"
              } else {
                if (isEn) "Complete Initial Setup" else "Atur Jadwal & Gaji Awal"
              },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
          )
          Text(
            text =
              if (!isScheduleReady) {
                if (isEn) "No active shift or hours yet. Follow the step-by-step guide to start."
                else "Belum ada jadwal shift, jam kerja, & gaji pokok aktif. Ikuti panduan untuk mulai."
              } else if (!isSalaryReady) {
                if (isEn) "Shift schedule active. Set Basic Salary or pick Schedule-Only Mode."
                else "Jadwal shift aktif. Atur Gaji Pokok atau pilih Mode Jadwal Saja."
              } else {
                if (isEn) "All core settings are ready. You can review OT & Reminders anytime."
                else "Jadwal & gaji sudah siap. Cek lembur/pengingat atau tutup panduan ini."
              },
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
          )
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (allPrimaryReady) tokens.successBg else tokens.infoBg,
          border =
            BorderStroke(
              1.dp,
              if (allPrimaryReady) tokens.successBorder else tokens.accentPrimary.copy(alpha = 0.35f),
            ),
        ) {
          Text(
            text = "$completedCount/2",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (allPrimaryReady) tokens.successFg else tokens.accentPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { (completedCount / 2f).coerceIn(0.15f, 1f) },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
        color = if (allPrimaryReady) tokens.successFg else tokens.accentPrimary,
        trackColor = tokens.cardInnerBg,
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OnboardingQuickChip(
          label = if (isEn) "1. Shift & Hours" else "1. Pola & Jam Shift",
          done = isScheduleReady,
          onClick = onOpenShiftPatternSettings,
          testTag = "onboarding_step_shift_chip",
        )
        OnboardingQuickChip(
          label = if (isEn) "2. Start Date" else "2. Tgl Mulai",
          done = isScheduleReady,
          onClick = onOpenStartDatePicker,
          testTag = "onboarding_step_date_chip",
        )
        OnboardingQuickChip(
          label =
            if (!settings.showSalaryFeatures) {
              if (isEn) "3. Schedule-Only" else "3. Mode Jadwal"
            } else {
              if (isEn) "3. Basic Salary" else "3. Gaji Pokok"
            },
          done = isSalaryReady,
          onClick = onOpenSalarySettings,
          testTag = "onboarding_step_salary_chip",
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onOpenTutorial,
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .testTag("open_setup_tutorial_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isEn) "Open Setup Guide" else "Buka Panduan Setup",
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (allPrimaryReady) {
          OutlinedButton(
            onClick = onMarkTutorialDone,
            shape = RoundedCornerShape(tokens.smallCornerDp.dp),
            border = BorderStroke(1.dp, tokens.successBorder),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = tokens.successBg,
                contentColor = tokens.successFg,
              ),
            modifier =
              Modifier.heightIn(min = 48.dp)
                .testTag("dismiss_onboarding_banner_button"),
          ) {
            Text(
              text = if (isEn) "Finish" else "Selesai",
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }

  if (tokens.prefersGlassSurface) {
    AuroraGlassSurface(
      shape = shape,
      accentTint = tokens.accentPrimary,
      modifier = Modifier.fillMaxWidth().testTag("onboarding_checklist_banner"),
    ) {
      cardContent()
    }
  } else {
    Surface(
      shape = shape,
      color = tokens.cardBg,
      border = BorderStroke(1.2.dp, borderColor),
      modifier = Modifier.fillMaxWidth().testTag("onboarding_checklist_banner"),
    ) {
      cardContent()
    }
  }
}

@Composable
private fun OnboardingQuickChip(
  label: String,
  done: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val tokens = LocalThemeTokens.current
  val bg = if (done) tokens.successBg else tokens.cardInnerBg
  val fg = if (done) tokens.successFg else tokens.textPrimary
  val border = if (done) tokens.successBorder else tokens.borderSubtle
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
    modifier =
      Modifier.heightIn(min = 48.dp)
        .clip(RoundedCornerShape(999.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = fg,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupTutorialWizardDialog(
  settings: UserSettings,
  customShiftTypes: List<CustomShiftTypeEntity> = emptyList(),
  userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  onSelectShiftPattern: (ShiftPatternSystem) -> Unit,
  onSelectGlobalCustomShift: (String) -> Unit,
  onSelectHorizon: (ScheduleHorizon) -> Unit,
  onOpenStartDatePicker: () -> Unit,
  onSaveBasicSalary: (Long) -> Unit,
  onEnableScheduleOnlyMode: () -> Unit,
  onOpenShiftSettings: () -> Unit,
  onOpenCustomShift: () -> Unit,
  onOpenSalarySettings: () -> Unit,
  onOpenOtSettings: () -> Unit,
  onOpenLeaveSettings: () -> Unit,
  onOpenReminderSettings: () -> Unit,
  onCompleteTutorial: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current
  var currentStep by rememberSaveable { mutableIntStateOf(0) }
  var salaryText by
    rememberSaveable(settings.basicSalary) {
      mutableStateOf(if (settings.basicSalary > 0L) settings.basicSalary.toString() else "")
    }

  val hasActiveCustom = settings.useCustomShiftMode && userCustomPatterns.any { it.isApplied }
  val isScheduleReady = settings.isShiftScheduleConfigured || hasActiveCustom
  val isSalaryReady = settings.isSalaryConfigured || !settings.showSalaryFeatures
  val activeGlobalShift =
    if (settings.isShiftScheduleConfigured && !settings.useCustomShiftMode) {
      OtCalculator.resolveActiveGlobalCustomShift(
        settings,
        customShiftTypes.associateBy { it.cloudId },
      )
    } else null
  val activePatternName =
    when {
      !isScheduleReady -> if (isEn) "Not selected yet" else "Belum dipilih"
      hasActiveCustom ->
        userCustomPatterns.firstOrNull { it.isApplied }?.name ?: "Custom Shift"
      activeGlobalShift != null -> activeGlobalShift.name
      else -> settings.shiftPatternSystem.label
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = tokens.sheetBg,
      border = BorderStroke(1.dp, tokens.borderSubtle),
      tonalElevation = 6.dp,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 20.dp)
          .widthIn(max = 560.dp)
          .testTag("setup_tutorial_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header + Progress
        Column(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = tokens.accentPrimary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text =
                  if (isEn) "Setup Walkthrough (${currentStep + 1}/4)"
                  else "Panduan Pengaturan (${currentStep + 1}/4)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
              )
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("tutorial_skip_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = if (isEn) "Close tutorial" else "Tutup panduan",
                tint = tokens.textSecondary,
              )
            }
          }
          LinearProgressIndicator(
            progress = { (currentStep + 1) / 4f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
            color = tokens.accentPrimary,
            trackColor = tokens.cardInnerBg,
          )
        }

        HorizontalDivider(color = tokens.dividerColor)

        // Scrollable Step Body
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          when (currentStep) {
            0 -> {
              Text(
                text =
                  if (isEn) "Step 1: Choose Shift Pattern & Working Hours"
                  else "Langkah 1: Pilih Pola Shift & Jam Kerja",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                modifier = Modifier.testTag("tutorial_step_1"),
              )
              Text(
                text =
                  if (isEn) {
                    "New accounts start with no active shift schedule or working hours. Pick the pattern that fits your job, or create your own Custom Shift."
                  } else {
                    "Akun baru sengaja dimulai tanpa jadwal shift dan jam kerja aktif. Pilih pola kerja yang sesuai, atau buat Custom Shift pribadi."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isScheduleReady) tokens.successBg else tokens.warningBg,
                border =
                  BorderStroke(
                    1.dp,
                    if (isScheduleReady) tokens.successBorder else tokens.warningBorder,
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector =
                      if (isScheduleReady) Icons.Default.CheckCircle else Icons.Default.Schedule,
                    contentDescription = null,
                    tint = if (isScheduleReady) tokens.successFg else tokens.warningFg,
                  )
                  Text(
                    text =
                      if (isEn) "Current pattern: $activePatternName"
                      else "Pola aktif saat ini: $activePatternName",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isScheduleReady) tokens.successFg else tokens.warningFg,
                  )
                }
              }

              TutorialPatternOptionCard(
                title = "Shift 4-2",
                subtitle =
                  "2 Pagi (${OtCalculator.formattedShift42TimeRange(ShiftType.PAGI, settings)}) • 2 Malam (${OtCalculator.formattedShift42TimeRange(ShiftType.MALAM, settings)}) • 2 Off",
                selected =
                  isScheduleReady &&
                    !settings.useCustomShiftMode &&
                    activeGlobalShift == null &&
                    settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_4_2,
                onClick = { onSelectShiftPattern(ShiftPatternSystem.SHIFT_4_2) },
                testTag = "tutorial_select_shift_42",
              )
              TutorialPatternOptionCard(
                title = "Shift 6-2",
                subtitle =
                  "2 Pagi (${OtCalculator.formattedShift62TimeRange(ShiftType.PAGI, settings)}) • 2 Sore • 2 Malam • 2 Off",
                selected =
                  isScheduleReady &&
                    !settings.useCustomShiftMode &&
                    activeGlobalShift == null &&
                    settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2,
                onClick = { onSelectShiftPattern(ShiftPatternSystem.SHIFT_6_2) },
                testTag = "tutorial_select_shift_62",
              )
              TutorialPatternOptionCard(
                title = if (isEn) "Steady-Day 5-2 (8h)" else "Steady-Day 5-2 (8 Jam)",
                subtitle =
                  "${if (isEn) "Mon–Fri" else "Sen–Jum"} ${OtCalculator.formattedShift52TimeRange(ShiftType.PAGI, settings)} • ${if (isEn) "Sat–Sun Off" else "Sab–Min Off"}",
                selected =
                  isScheduleReady &&
                    !settings.useCustomShiftMode &&
                    activeGlobalShift == null &&
                    settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2,
                onClick = { onSelectShiftPattern(ShiftPatternSystem.SHIFT_5_2) },
                testTag = "tutorial_select_shift_52",
              )

              val enabledGlobals = customShiftTypes.filter { it.isEnabled }
              if (enabledGlobals.isNotEmpty()) {
                Text(
                  text = if (isEn) "Or select a published template:" else "Atau pilih template global:",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = tokens.textPrimary,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  enabledGlobals.take(4).forEach { globalItem ->
                    val isSelected =
                      isScheduleReady &&
                        !settings.useCustomShiftMode &&
                        settings.selectedGlobalCustomShiftId == globalItem.cloudId
                    FilterChip(
                      selected = isSelected,
                      onClick = { onSelectGlobalCustomShift(globalItem.cloudId) },
                      label = { Text(globalItem.name) },
                      modifier = Modifier.heightIn(min = 48.dp),
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    onDismiss()
                    onOpenShiftSettings()
                  },
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("tutorial_edit_shift_hours"),
                ) {
                  Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isEn) "Edit Hours" else "Atur Jam Kerja",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                OutlinedButton(
                  onClick = {
                    onDismiss()
                    onOpenCustomShift()
                  },
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("tutorial_open_custom_shift"),
                ) {
                  Icon(Icons.Default.WorkHistory, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isEn) "Custom Shift" else "Custom Shift",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            1 -> {
              Text(
                text =
                  if (isEn) "Step 2: Set Rotation Start Date & Horizon"
                  else "Langkah 2: Tentukan Tanggal Mulai & Rentang Jadwal",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                modifier = Modifier.testTag("tutorial_step_2"),
              )
              Text(
                text =
                  if (isEn) {
                    "Pick the first day your shift rotation begins and choose how many months ahead the calendar should generate."
                  } else {
                    "Tentukan tanggal awal mulainya siklus rotasi shift Anda, lalu pilih durasi proyeksi kalender (1–12 bulan)."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.cardInnerBg,
                border = BorderStroke(1.dp, tokens.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isEn) "Rotation Start Date" else "Tanggal Mulai Rotasi",
                      style = MaterialTheme.typography.labelMedium,
                      color = tokens.textSecondary,
                    )
                    Text(
                      text = settings.rotationStartDate.formatIndonesianLong(),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = tokens.textPrimary,
                    )
                  }
                  Button(
                    onClick = onOpenStartDatePicker,
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .testTag("tutorial_pick_start_date"),
                  ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEn) "Pick Date" else "Pilih Tanggal")
                  }
                }
              }

              Text(
                text = if (isEn) "Calendar Projection Horizon:" else "Rentang Proyeksi Jadwal:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ScheduleHorizon.entries.forEach { horizon ->
                  val selected = isScheduleReady && settings.scheduleHorizon == horizon
                  FilterChip(
                    selected = selected,
                    onClick = { onSelectHorizon(horizon) },
                    label = { Text(strings.horizonLabel(horizon)) },
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .testTag("tutorial_horizon_${horizon.months}"),
                  )
                }
              }
            }

            2 -> {
              Text(
                text =
                  if (isEn) "Step 3: Set Basic Salary (or Schedule-Only Mode)"
                  else "Langkah 3: Atur Gaji Pokok (atau Mode Jadwal Saja)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                modifier = Modifier.testTag("tutorial_step_3"),
              )
              Text(
                text =
                  if (isEn) {
                    "Your Basic Salary starts empty. Enter your monthly basic salary for OT & payslip estimates, or switch to Schedule-Only Mode."
                  } else {
                    "Nilai gaji pokok dimulai dalam keadaan kosong. Masukkan gaji pokok bulanan Anda untuk estimasi lembur & slip gaji, atau pilih Mode Jadwal Saja."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )

              val parsedSalary = salaryText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
              OutlinedTextField(
                value = salaryText,
                onValueChange = { raw -> salaryText = raw.filter { it.isDigit() }.take(12) },
                label = { Text(if (isEn) "Basic Salary (Rp)" else "Gaji Pokok (Rp)") },
                placeholder = { Text(if (isEn) "e.g. 5000000" else "Contoh: 5000000") },
                supportingText = {
                  Text(
                    text =
                      when {
                        !settings.showSalaryFeatures ->
                          if (isEn) "Schedule-Only Mode active (salary hidden)."
                          else "Mode Jadwal Saja aktif (estimasi gaji disembunyikan)."
                        parsedSalary > 0L ->
                          if (isEn) "Preview: ${formatRupiah(parsedSalary)}"
                          else "Pratinjau: ${formatRupiah(parsedSalary)}"
                        else ->
                          if (isEn) "Not configured yet"
                          else "Belum diatur — isi nominal jika ingin hitung gaji & lembur"
                      }
                  )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tutorial_salary_input"),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    if (parsedSalary > 0L) {
                      onSaveBasicSalary(parsedSalary)
                    }
                  },
                  enabled = parsedSalary > 0L,
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("tutorial_save_salary_button"),
                ) {
                  Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (isEn) "Save Salary" else "Simpan Gaji")
                }

                OutlinedButton(
                  onClick = onEnableScheduleOnlyMode,
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("tutorial_schedule_only_button"),
                ) {
                  Text(
                    text = if (isEn) "Schedule-Only" else "Jadwal Saja",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              OutlinedButton(
                onClick = {
                  onDismiss()
                  onOpenSalarySettings()
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tutorial_open_salary_submenu"),
              ) {
                Text(
                  if (isEn) "Open Full Salary, Allowances & Cutoff Settings"
                  else "Buka Pengaturan Lengkap Gaji, Tunjangan & Cut-Off"
                )
              }
            }

            else -> {
              Text(
                text =
                  if (isEn) "Step 4: Optional Overtime, Leave & Alarms"
                  else "Langkah 4: Lengkapi Lembur, Cuti & Alarm Pengingat",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                modifier = Modifier.testTag("tutorial_step_4"),
              )
              Text(
                text =
                  if (isEn) {
                    "You can also fine-tune overtime policy, annual leave quota, and shift alarm tones before wrapping up."
                  } else {
                    "Sebelum selesai, Anda dapat menyesuaikan aturan lembur, kuota cuti tahunan, serta alarm pengingat shift sesuai kebutuhan."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )

              TutorialShortcutTile(
                icon = Icons.Default.Tune,
                title = if (isEn) "Overtime Rules (OT)" else "Kebijakan & Rumus Lembur (OT)",
                subtitle =
                  if (isEn) "Kemnaker PP 35/2021 divisor & custom multipliers"
                  else "Pembagi jam lembur & pengali sesuai perusahaan",
                onClick = {
                  onDismiss()
                  onOpenOtSettings()
                },
                testTag = "tutorial_open_ot_submenu",
              )
              TutorialShortcutTile(
                icon = Icons.Default.BeachAccess,
                title = if (isEn) "Annual Leave & Quota" else "Cuti Tahunan & Hak Cuti",
                subtitle =
                  if (isEn) "Set starting quota (${settings.annualLeaveBaseQuota} days) & accrual"
                  else "Atur sisa/hak cuti awal (${settings.annualLeaveBaseQuota} hari) & tambah otomatis",
                onClick = {
                  onDismiss()
                  onOpenLeaveSettings()
                },
                testTag = "tutorial_open_leave_submenu",
              )
              TutorialShortcutTile(
                icon = Icons.Default.Alarm,
                title = if (isEn) "Shift Reminders & Alarm" else "Alarm & Pengingat Jadwal Shift",
                subtitle =
                  if (isEn) "Schedule alerts ${settings.defaultReminderMinutesBefore}m before shift"
                  else "Atur nada alarm & pengingat ${settings.defaultReminderMinutesBefore} mnt sebelum masuk",
                onClick = {
                  onDismiss()
                  onOpenReminderSettings()
                },
                testTag = "tutorial_open_reminders_submenu",
              )

              HorizontalDivider(color = tokens.dividerColor)

              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = if (isEn) "Readiness Summary" else "Ringkasan Kesiapan",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = tokens.textPrimary,
                )
                TutorialReadinessRow(
                  label =
                    if (isEn) "Shift Schedule & Hours: $activePatternName"
                    else "Jadwal & Jam Shift: $activePatternName",
                  ready = isScheduleReady,
                )
                TutorialReadinessRow(
                  label =
                    when {
                      !settings.showSalaryFeatures ->
                        if (isEn) "Salary Features: Schedule-Only Mode"
                        else "Fitur Gaji: Mode Jadwal Saja"
                      settings.basicSalary > 0L ->
                        if (isEn) "Basic Salary: ${formatRupiah(settings.basicSalary)}"
                        else "Gaji Pokok: ${formatRupiah(settings.basicSalary)}"
                      else ->
                        if (isEn) "Basic Salary: Not configured yet"
                        else "Gaji Pokok: Belum diatur"
                    },
                  ready = isSalaryReady,
                )
              }
            }
          }
        }

        HorizontalDivider(color = tokens.dividerColor)

        // Footer navigation
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (currentStep > 0) {
            TextButton(
              onClick = { currentStep -= 1 },
              modifier = Modifier.heightIn(min = 48.dp).testTag("tutorial_prev_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isEn) "Back" else "Kembali")
            }
          } else {
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.heightIn(min = 48.dp).testTag("tutorial_later_button"),
            ) {
              Text(if (isEn) "Later" else "Nanti Saja")
            }
          }

          if (currentStep < 3) {
            Button(
              onClick = { currentStep += 1 },
              modifier = Modifier.heightIn(min = 48.dp).testTag("tutorial_next_button"),
            ) {
              Text(if (isEn) "Next" else "Lanjut")
              Spacer(Modifier.width(4.dp))
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          } else {
            Button(
              onClick = onCompleteTutorial,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = tokens.successSolidBg,
                  contentColor = tokens.onSuccessSolid,
                ),
              modifier = Modifier.heightIn(min = 48.dp).testTag("tutorial_finish_button"),
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isEn) "All Settings Ready" else "Semua Pengaturan Siap",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TutorialPatternOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val tokens = LocalThemeTokens.current
  val bg = if (selected) tokens.infoBg else tokens.cardInnerBg
  val border = if (selected) tokens.accentPrimary else tokens.borderSubtle
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (selected) tokens.accentPrimary else tokens.textSecondary,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = tokens.textPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
          color = tokens.textSecondary,
        )
      }
    }
  }
}

@Composable
private fun TutorialShortcutTile(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val tokens = LocalThemeTokens.current
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = tokens.cardInnerBg,
    border = BorderStroke(1.dp, tokens.borderSubtle),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(CircleShape)
            .background(tokens.accentPrimary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(18.dp))
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = tokens.textPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = tokens.textSecondary,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        tint = tokens.textSecondary,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun TutorialReadinessRow(
  label: String,
  ready: Boolean,
) {
  val tokens = LocalThemeTokens.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = if (ready) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
      contentDescription = null,
      tint = if (ready) tokens.successFg else tokens.warningFg,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
      color = if (ready) tokens.textPrimary else tokens.warningFg,
    )
  }
}
