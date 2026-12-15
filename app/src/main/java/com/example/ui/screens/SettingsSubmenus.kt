package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AllowanceEntity
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.CustomShiftLimits
import com.example.data.model.DonorStatus
import com.example.data.model.OtLegalBasis
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtWageComponentMode
import com.example.data.model.OvertimeRuleType
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftHoursMode
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.WorkTimePattern
import com.example.data.model.effectiveCycleSlots
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.formatRupiah
import com.example.data.model.summaryCycleText
import com.example.domain.OtCalculator
import com.example.domain.ShiftScheduleTimeValidator
import com.example.ui.components.LucideIcons
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassEnabled
import com.example.ui.theme.LocalShiftColors
import com.example.data.remote.CloudSyncStatus
import com.example.ui.viewmodel.CalendarUiState

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.draw.shadow
import com.example.data.model.AppThemePreset
import com.example.data.model.CoinCosts
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.LiquidGlassTransparencyLevels
import com.example.domain.IosAuroraAccessState
import com.example.domain.IosAuroraTrialPolicy
import com.example.domain.PaydayCalculator
import com.example.domain.PremiumThemeTrialPolicy
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.AuroraMotion
import kotlin.math.roundToInt
import com.example.ui.theme.AuroraPeach
import com.example.ui.theme.AuroraPeriwinkle
import com.example.ui.theme.AuroraSkyBlue
import com.example.ui.theme.AuroraSoftViolet
import com.example.ui.theme.AuroraStatusAbsen
import com.example.ui.theme.AuroraStatusHadir
import com.example.ui.theme.AuroraStatusLembur
import com.example.ui.theme.AuroraStatusPagi
import com.example.ui.theme.AuroraSwatchesPreview
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBackgroundBottom
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceVariant
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSecondary
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.LocalAppThemeId
import com.example.ui.theme.LocalAuroraPalette
import com.example.ui.theme.LocalIosAuroraEnabled
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.auroraPressScale
import com.example.ui.theme.rememberAuroraBorderStroke
import com.example.ui.theme.themeIdSwatches

internal val SettingsBg: Color
  @Composable
  get() = LocalThemeTokens.current.mainCanvasBg

internal val SettingsCardBg: Color
  @Composable
  get() =
    LocalThemeTokens.current.let {
      if (it.prefersGlassSurface) it.glassSurfaceBg else it.cardBg
    }

internal val SettingsInnerBg: Color
  @Composable
  get() = LocalThemeTokens.current.cardInnerBg

internal val SettingsAccentCyan: Color
  @Composable
  get() = LocalThemeTokens.current.accentSecondary

internal val SettingsAccentEmerald: Color
  @Composable
  get() = LocalThemeTokens.current.accentPrimary

internal val SettingsTextPrimary: Color
  @Composable
  get() = LocalThemeTokens.current.textPrimary

internal val SettingsTextSecondary: Color
  @Composable
  get() = LocalThemeTokens.current.textSecondary

internal val SettingsBorderSubtle: Color
  @Composable
  get() = LocalThemeTokens.current.borderSubtle

internal val SettingsDangerRed: Color
  @Composable
  get() = LocalThemeTokens.current.dangerFg

@Composable
internal fun SettingsSurfaceCard(
  modifier: Modifier = Modifier,
  borderColor: Color? = null,
  content: @Composable () -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val isGlass = LocalLiquidGlassEnabled.current
  val isDark = LocalIsDarkTheme.current
  if (tokens.prefersGlassSurface || isGlass || tokens.themeId != AppThemeId.DEFAULT) {
    AuroraGlassSurface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(tokens.cardCornerDp.dp),
      accentTint = borderColor,
    ) {
      content()
    }
    return
  }

  val shape = RoundedCornerShape(tokens.cardCornerDp.dp)
  val bgColor = if (isGlass) tokens.glassSurfaceBg else tokens.cardBg
  val borderModifier =
    when {
      borderColor != null -> Modifier.border(1.dp, borderColor, shape)
      isGlass ->
        Modifier.border(
          width = 1.dp,
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  tokens.accentSecondary.copy(alpha = 0.42f),
                  tokens.borderSubtle,
                  tokens.accentPrimary.copy(alpha = 0.34f),
                )
            ),
          shape = shape,
        )
      else -> Modifier.border(1.dp, tokens.borderSubtle, shape)
    }

  Surface(
    shape = shape,
    color = bgColor,
    shadowElevation = if (isDark || isGlass) 0.dp else 1.5.dp,
    modifier = modifier.fillMaxWidth().then(borderModifier),
  ) {
    content()
  }
}

@Composable
internal fun darkOutlinedFieldColors() =
  LocalThemeTokens.current.let { tokens ->
    OutlinedTextFieldDefaults.colors(
      focusedTextColor = tokens.inputText,
      unfocusedTextColor = tokens.inputText,
      focusedBorderColor = tokens.inputFocusedBorder,
      unfocusedBorderColor = tokens.inputBorder,
      focusedLabelColor = tokens.inputFocusedBorder,
      unfocusedLabelColor = tokens.inputLabel,
      cursorColor = tokens.inputCursor,
      focusedPlaceholderColor = tokens.inputPlaceholder,
      unfocusedPlaceholderColor = tokens.inputPlaceholder,
    )
  }

@Composable
internal fun darkFilterChipColors(): androidx.compose.material3.SelectableChipColors =
  LocalThemeTokens.current.let { tokens ->
    FilterChipDefaults.filterChipColors(
      containerColor = tokens.chipBg,
      labelColor = tokens.chipFg,
      selectedContainerColor = tokens.chipSelectedBg,
      selectedLabelColor = tokens.chipSelectedFg,
    )
  }

@Composable
internal fun darkFilterChipBorder(selected: Boolean) =
  LocalThemeTokens.current.let { tokens ->
    FilterChipDefaults.filterChipBorder(
      enabled = true,
      selected = selected,
      borderColor = tokens.chipBorder,
      selectedBorderColor = tokens.chipSelectedBorder,
      borderWidth = 1.dp,
      selectedBorderWidth = 1.3.dp,
    )
  }

@Composable
internal fun darkSwitchColors() =
  LocalThemeTokens.current.let { tokens ->
    SwitchDefaults.colors(
      checkedThumbColor = tokens.switchCheckedThumb,
      checkedTrackColor = tokens.switchCheckedTrack,
      uncheckedThumbColor = tokens.switchUncheckedThumb,
      uncheckedTrackColor = tokens.switchUncheckedTrack,
      uncheckedBorderColor = tokens.switchUncheckedBorder,
    )
  }

@Composable
internal fun darkRadioColors() =
  LocalThemeTokens.current.let { tokens ->
    RadioButtonDefaults.colors(
      selectedColor = tokens.accentPrimary,
      unselectedColor = tokens.textSecondary,
    )
  }

@Composable
internal fun darkPrimaryButtonColors() =
  LocalThemeTokens.current.let { tokens ->
    ButtonDefaults.buttonColors(
      containerColor = tokens.buttonPrimaryBg,
      contentColor = tokens.buttonPrimaryFg,
      disabledContainerColor = tokens.buttonDisabledBg,
      disabledContentColor = tokens.buttonDisabledFg,
    )
  }

@Composable
internal fun darkSecondaryButtonColors() =
  LocalThemeTokens.current.let { tokens ->
    ButtonDefaults.outlinedButtonColors(
      contentColor = tokens.buttonSecondaryFg,
    )
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShiftPatternSubmenuContent(
  uiState: CalendarUiState,
  pagiStartMin: Int,
  pagiEndMin: Int,
  soreStartMin: Int,
  soreEndMin: Int,
  malamStartMin: Int,
  malamEndMin: Int,
  onUpdateTimes: (Int, Int, Int, Int, Int, Int) -> Unit,
  onOpenStartDatePicker: () -> Unit,
  onSetShiftPatternSystem: (ShiftPatternSystem) -> Unit,
  @Suppress("UNUSED_PARAMETER") onSetShift62StartPhase: (Shift62StartPhase) -> Unit,
  onSaveShift62Times: (Int, Int, Int, Int, Int, Int) -> Unit,
  onOpenCustomShift: () -> Unit = {},
  onShowFeedback: (String) -> Unit,
  s42PagiStartMin: Int = OtCalculator.DEFAULT_42_PAGI_START,
  s42PagiEndMin: Int = OtCalculator.DEFAULT_42_PAGI_END,
  s42MalamStartMin: Int = OtCalculator.DEFAULT_42_MALAM_START,
  s42MalamEndMin: Int = OtCalculator.DEFAULT_42_MALAM_END,
  onUpdateShift42Times: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
  onSaveShift42Times: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
  s52WorkStartMin: Int = OtCalculator.DEFAULT_52_WORK_START,
  s52WorkEndMin: Int = OtCalculator.DEFAULT_52_WORK_END,
  s52BreakText: String = OtCalculator.DEFAULT_52_WORK_BREAK.toString(),
  onUpdateShift52Times: (Int, Int, String) -> Unit = { _, _, _ -> },
  onSaveShift52Times: (Int, Int, Int) -> Unit = { _, _, _ -> },
  onSelectGlobalCustomShift: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val shiftColors = LocalShiftColors.current
  val availableGlobalShifts =
    remember(uiState.customShiftTypes, uiState.developerCenterState.featureFlags.enableCustomShifts) {
      if (uiState.developerCenterState.featureFlags.enableCustomShifts) {
        uiState.customShiftTypes.filter { it.isEnabled && it.showInPatternPicker }
      } else {
        emptyList()
      }
    }
  val activeGlobalShift =
    if (!uiState.settings.useCustomShiftMode) {
      OtCalculator.resolveActiveGlobalCustomShift(
        uiState.settings,
        uiState.customShiftTypes.associateBy { it.cloudId },
      )
    } else null
  val activePatternBadgeText =
    when {
      !uiState.settings.isShiftScheduleConfigured && !uiState.settings.useCustomShiftMode ->
        if (isEn) "Not set" else "Belum diatur"
      uiState.settings.useCustomShiftMode -> if (isEn) "Custom Mode" else "Mode Kustom"
      activeGlobalShift != null -> activeGlobalShift.code.ifBlank { "DEV" }
      else -> strings.shiftPatternShort(uiState.settings.shiftPatternSystem)
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("settings_shift_pattern_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = SettingsAccentCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.35f)),
              ) {
                Icon(
                  imageVector = LucideIcons.CalendarClock,
                  contentDescription = null,
                  tint = SettingsAccentCyan,
                  modifier = Modifier.padding(8.dp).size(18.dp),
                )
              }
              Column {
                Text(
                  text = strings.settingsShiftPatternTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = SettingsTextPrimary,
                )
                Text(
                  text =
                    if (isEn) "Tap a pattern to configure cycle & working hours"
                    else "Pilih pola untuk mengatur siklus & jam kerja",
                  style = MaterialTheme.typography.labelSmall,
                  color = SettingsTextSecondary,
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = SettingsAccentEmerald.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.45f)),
              modifier = Modifier.testTag("active_shift_pattern_badge"),
            ) {
              Text(
                text = activePatternBadgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = SettingsAccentEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ShiftPatternSystem.entries.forEach { system ->
              val selected =
                uiState.settings.isShiftScheduleConfigured &&
                  !uiState.settings.useCustomShiftMode &&
                  activeGlobalShift == null &&
                  uiState.settings.shiftPatternSystem == system
              FilterChip(
                selected = selected,
                onClick = { onSetShiftPatternSystem(system) },
                label = {
                  Text(
                    text = strings.shiftPatternShort(system),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.testTag("pattern_system_${system.name.lowercase()}"),
              )
            }
          }

          if (availableGlobalShifts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text =
                  if (isEn) "Custom Patterns from Developer:"
                  else "Pola & Shift dari Developer:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SettingsAccentCyan,
              )
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                availableGlobalShifts.forEach { globalShift ->
                  val selected =
                    !uiState.settings.useCustomShiftMode &&
                      uiState.settings.selectedGlobalCustomShiftId == globalShift.cloudId
                  FilterChip(
                    selected = selected,
                    onClick = { onSelectGlobalCustomShift(globalShift.cloudId) },
                    label = {
                      Text(
                        text = "${globalShift.name} (${globalShift.code})",
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    colors = darkFilterChipColors(),
                    border = darkFilterChipBorder(selected),
                    modifier = Modifier.testTag("pattern_system_global_${globalShift.cloudId}"),
                  )
                }
              }
            }
          }

          if (activeGlobalShift != null) {
            val slots = activeGlobalShift.effectiveCycleSlots()
            Text(
              text =
                buildString {
                  append(activeGlobalShift.summaryCycleText())
                  if (activeGlobalShift.defaultNote.isNotBlank()) {
                    append(" • ")
                    append(activeGlobalShift.defaultNote)
                  }
                },
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              slots.forEach { slot ->
                val (bg, fg) =
                  when (slot.colorCategory) {
                    ShiftColorCategory.PAGI -> shiftColors.pagiBg to shiftColors.pagiOnBg
                    ShiftColorCategory.SORE -> shiftColors.soreBg to shiftColors.soreOnBg
                    ShiftColorCategory.MALAM -> shiftColors.malamBg to shiftColors.malamOnBg
                    ShiftColorCategory.OFF -> shiftColors.offBg to shiftColors.offOnBg
                    ShiftColorCategory.HOLIDAY -> shiftColors.holidayGradEnd to shiftColors.holidayText
                  }
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(10.dp))
                      .background(bg)
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = slot.code,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = fg,
                  )
                }
              }
            }
          } else {
            Text(
              text = strings.shiftPatternDesc(uiState.settings.shiftPatternSystem),
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )

            val cyclePills =
              when (uiState.settings.shiftPatternSystem) {
                ShiftPatternSystem.SHIFT_6_2 ->
                  listOf(
                    Triple("P1", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple("P2", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple("S1", shiftColors.soreBg, shiftColors.soreOnBg),
                    Triple("S2", shiftColors.soreBg, shiftColors.soreOnBg),
                    Triple("M1", shiftColors.malamBg, shiftColors.malamOnBg),
                    Triple("M2", shiftColors.malamBg, shiftColors.malamOnBg),
                    Triple("L1", shiftColors.offBg, shiftColors.offOnBg),
                    Triple("L2", shiftColors.offBg, shiftColors.offOnBg),
                  )
                ShiftPatternSystem.SHIFT_5_2 ->
                  listOf(
                    Triple(if (isEn) "Mo" else "Sen", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple(if (isEn) "Tu" else "Sel", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple(if (isEn) "We" else "Rab", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple(if (isEn) "Th" else "Kam", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple(if (isEn) "Fr" else "Jum", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple(if (isEn) "Sa" else "Sab", shiftColors.offBg, shiftColors.offOnBg),
                    Triple(if (isEn) "Su" else "Min", shiftColors.offBg, shiftColors.offOnBg),
                  )
                ShiftPatternSystem.SHIFT_4_2 ->
                  listOf(
                    Triple("P1", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple("P2", shiftColors.pagiBg, shiftColors.pagiOnBg),
                    Triple("M1", shiftColors.malamBg, shiftColors.malamOnBg),
                    Triple("M2", shiftColors.malamBg, shiftColors.malamOnBg),
                    Triple("L1", shiftColors.offBg, shiftColors.offOnBg),
                    Triple("L2", shiftColors.offBg, shiftColors.offOnBg),
                  )
              }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              cyclePills.forEach { (code, bg, fg) ->
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .clip(RoundedCornerShape(10.dp))
                      .background(bg)
                      .padding(vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = code,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = fg,
                  )
                }
              }
            }
          }

          OutlinedButton(
            onClick = onOpenStartDatePicker,
            colors = darkSecondaryButtonColors(),
            border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("settings_start_date_button"),
          ) {
            Icon(
              imageVector = LucideIcons.CalendarClock,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text =
                "${strings.settingsStartDateBtn}: ${uiState.settings.rotationStartDate.formatLong(strings.language)}",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (activeGlobalShift != null) {
            HorizontalDivider(color = SettingsBorderSubtle)
            val gSlots = activeGlobalShift.effectiveCycleSlots()
            val gRule = OvertimeRuleType.fromNameOrDefault(activeGlobalShift.overtimeRule)
            val gMode = ShiftHoursMode.fromNameOrDefault(activeGlobalShift.hoursMode)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth().testTag("global_custom_shift_active_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text =
                    if (isEn) "Active Global Shift Details: ${activeGlobalShift.name}"
                    else "Detail Pola Global Aktif: ${activeGlobalShift.name}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = SettingsTextPrimary,
                )
                gSlots.forEach { slot ->
                  val timeInfo =
                    if (!slot.isWorkDay) "Off"
                    else {
                      val brkNote = if (slot.breakMinutes > 0) " • Ist. ${slot.breakMinutes}m" else ""
                      "${slot.formattedTimeRange()}$brkNote"
                    }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${if (isEn) "Day" else "Hari"} ${slot.dayIndex}: ${slot.label} (${slot.code})",
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                      color = SettingsTextPrimary,
                    )
                    Text(
                      text = timeInfo,
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                      color = SettingsTextSecondary,
                    )
                  }
                }
                Text(
                  text =
                    buildString {
                      append("${gMode.label} • ${gRule.label}")
                      if (activeGlobalShift.applyShiftPremium) {
                        append(if (isEn) " • Shift Premium Active" else " • Premi Shift Aktif")
                      }
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = SettingsAccentEmerald,
                )
              }
            }
          } else if (uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_4_2) {
            HorizontalDivider(color = SettingsBorderSubtle)
            val s42ValidationError =
              ShiftScheduleTimeValidator.validateShift42Times(
                pagiStartMinutes = s42PagiStartMin,
                pagiEndMinutes = s42PagiEndMin,
                malamStartMinutes = s42MalamStartMin,
                malamEndMinutes = s42MalamEndMin,
              )
            Column(
              modifier = Modifier.fillMaxWidth().testTag("shift42_hours_editor_card"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = if (isEn) "4-2 Shift Working Hours:" else "Jam Kerja Shift 4-2:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SettingsTextPrimary,
              )
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                val pDur = formatDurationMinutes(
                  if (s42PagiEndMin > s42PagiStartMin) s42PagiEndMin - s42PagiStartMin
                  else (s42PagiEndMin + 1440) - s42PagiStartMin
                )
                val mDur = formatDurationMinutes(
                  if (s42MalamEndMin > s42MalamStartMin) s42MalamEndMin - s42MalamStartMin
                  else (s42MalamEndMin + 1440) - s42MalamStartMin
                )
                Text(
                  text =
                    if (isEn) {
                      "Morning ${formatMinutesAsClock(s42PagiStartMin)}–${formatMinutesAsClock(s42PagiEndMin)} ($pDur) • Night ${formatMinutesAsClock(s42MalamStartMin)}–${formatMinutesAsClock(s42MalamEndMin)} ($mDur). Overtime (>8h) & holiday pay adjust automatically in Reports."
                    } else {
                      "Pagi ${formatMinutesAsClock(s42PagiStartMin)}–${formatMinutesAsClock(s42PagiEndMin)} ($pDur) • Malam ${formatMinutesAsClock(s42MalamStartMin)}–${formatMinutesAsClock(s42MalamEndMin)} ($mDur). Lembur (>8j) & tanggal merah otomatis menyesuaikan di Laporan."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }

              ShiftTimeRangeRow(
                label = strings.shiftTypeLabel(ShiftType.PAGI),
                startMinutes = s42PagiStartMin,
                endMinutes = s42PagiEndMin,
                accentBg = shiftColors.pagiBg,
                accentFg = shiftColors.pagiOnBg,
                startBtnPrefix = strings.settingsStartTimeBtn,
                endBtnPrefix = strings.settingsEndTimeBtn,
                durationPrefix = strings.settingsDurationPrefix,
                onPickStart = {
                  TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateShift42Times(h * 60 + m, s42PagiEndMin, s42MalamStartMin, s42MalamEndMin) },
                    s42PagiStartMin / 60,
                    s42PagiStartMin % 60,
                    true,
                  ).show()
                },
                onPickEnd = {
                  TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateShift42Times(s42PagiStartMin, h * 60 + m, s42MalamStartMin, s42MalamEndMin) },
                    s42PagiEndMin / 60,
                    s42PagiEndMin % 60,
                    true,
                  ).show()
                },
              )

              ShiftTimeRangeRow(
                label = strings.shiftTypeLabel(ShiftType.MALAM),
                startMinutes = s42MalamStartMin,
                endMinutes = s42MalamEndMin,
                accentBg = shiftColors.malamBg,
                accentFg = shiftColors.malamOnBg,
                startBtnPrefix = strings.settingsStartTimeBtn,
                endBtnPrefix = strings.settingsEndTimeBtn,
                durationPrefix = strings.settingsDurationPrefix,
                onPickStart = {
                  TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateShift42Times(s42PagiStartMin, s42PagiEndMin, h * 60 + m, s42MalamEndMin) },
                    s42MalamStartMin / 60,
                    s42MalamStartMin % 60,
                    true,
                  ).show()
                },
                onPickEnd = {
                  TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateShift42Times(s42PagiStartMin, s42PagiEndMin, s42MalamStartMin, h * 60 + m) },
                    s42MalamEndMin / 60,
                    s42MalamEndMin % 60,
                    true,
                  ).show()
                },
              )

              if (s42ValidationError != null) {
                Text(
                  text = s42ValidationError,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("shift42_validation_error"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    onSaveShift42Times(s42PagiStartMin, s42PagiEndMin, s42MalamStartMin, s42MalamEndMin)
                    onShowFeedback(strings.settingsSavedSuccess)
                  },
                  enabled = s42ValidationError == null,
                  colors = darkPrimaryButtonColors(),
                  modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("save_shift42_times_button"),
                ) {
                  Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isEn) "Save 4-2 Hours" else "Simpan Jam 4-2",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                OutlinedButton(
                  onClick = {
                    onUpdateShift42Times(
                      OtCalculator.DEFAULT_42_PAGI_START,
                      OtCalculator.DEFAULT_42_PAGI_END,
                      OtCalculator.DEFAULT_42_MALAM_START,
                      OtCalculator.DEFAULT_42_MALAM_END,
                    )
                    onSaveShift42Times(
                      OtCalculator.DEFAULT_42_PAGI_START,
                      OtCalculator.DEFAULT_42_PAGI_END,
                      OtCalculator.DEFAULT_42_MALAM_START,
                      OtCalculator.DEFAULT_42_MALAM_END,
                    )
                    onShowFeedback(strings.settingsSavedSuccess)
                  },
                  colors = darkSecondaryButtonColors(),
                  border = BorderStroke(1.dp, SettingsBorderSubtle),
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reset_shift42_times_button"),
                ) {
                  Text(strings.settings62ResetHoursBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          } else if (uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2) {
            HorizontalDivider(color = SettingsBorderSubtle)
            val parsed52Break = s52BreakText.toIntOrNull() ?: 0
            val s52ValidationError =
              ShiftScheduleTimeValidator.validateShift52Times(
                workStartMinutes = s52WorkStartMin,
                workEndMinutes = s52WorkEndMin,
                breakMinutes = parsed52Break,
              )
            val preview52Raw =
              if (s52WorkEndMin > s52WorkStartMin) s52WorkEndMin - s52WorkStartMin
              else (s52WorkEndMin + 1440) - s52WorkStartMin
            val preview52Net = (preview52Raw - parsed52Break.coerceAtLeast(0)).coerceAtLeast(0)

            Column(
              modifier = Modifier.fillMaxWidth().testTag("shift52_hours_editor_card"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = if (isEn) "Steady-Day (8h) Working Hours:" else "Jam Kerja Steady-Day (8j):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SettingsTextPrimary,
              )
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("shift52_hours_info_card"),
              ) {
                Text(
                  text =
                    if (isEn) {
                      "Mon–Fri ${formatMinutesAsClock(s52WorkStartMin)}–${formatMinutesAsClock(s52WorkEndMin)} (Break ${parsed52Break}m • Net ${formatDurationMinutes(preview52Net)}) • Excess hours, Sat–Sun OFF & holidays compute OT automatically."
                    } else {
                      "Sen–Jum ${formatMinutesAsClock(s52WorkStartMin)}–${formatMinutesAsClock(s52WorkEndMin)} (Ist. ${parsed52Break}m • Bersih ${formatDurationMinutes(preview52Net)}) • Kelebihan jam, hari OFF & tanggal merah otomatis dihitung OT."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }

              ShiftTimeRangeRow(
                label = if (isEn) "Mon–Fri Work" else "Kerja Sen–Jum",
                startMinutes = s52WorkStartMin,
                endMinutes = s52WorkEndMin,
                accentBg = shiftColors.pagiBg,
                accentFg = shiftColors.pagiOnBg,
                startBtnPrefix = strings.settingsStartTimeBtn,
                endBtnPrefix = strings.settingsEndTimeBtn,
                durationPrefix = strings.settingsDurationPrefix,
                onPickStart = {
                  TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateShift52Times(h * 60 + m, s52WorkEndMin, s52BreakText) },
                    s52WorkStartMin / 60,
                    s52WorkStartMin % 60,
                    true,
                  ).show()
                },
                onPickEnd = {
                  TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateShift52Times(s52WorkStartMin, h * 60 + m, s52BreakText) },
                    s52WorkEndMin / 60,
                    s52WorkEndMin % 60,
                    true,
                  ).show()
                },
              )

              OutlinedTextField(
                value = s52BreakText,
                onValueChange = { txt ->
                  onUpdateShift52Times(
                    s52WorkStartMin,
                    s52WorkEndMin,
                    txt.filter { ch -> ch.isDigit() }.take(3),
                  )
                },
                label = { Text(if (isEn) "Break Duration (minutes)" else "Durasi Istirahat (menit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = darkOutlinedFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("shift52_break_input"),
              )

              if (s52ValidationError != null) {
                Text(
                  text = s52ValidationError,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("shift52_validation_error"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    onSaveShift52Times(s52WorkStartMin, s52WorkEndMin, parsed52Break)
                    onShowFeedback(strings.settingsSavedSuccess)
                  },
                  enabled = s52ValidationError == null,
                  colors = darkPrimaryButtonColors(),
                  modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("save_shift52_times_button"),
                ) {
                  Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isEn) "Save Steady Hours" else "Simpan Jam Steady",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                OutlinedButton(
                  onClick = {
                    onUpdateShift52Times(
                      OtCalculator.DEFAULT_52_WORK_START,
                      OtCalculator.DEFAULT_52_WORK_END,
                      OtCalculator.DEFAULT_52_WORK_BREAK.toString(),
                    )
                    onSaveShift52Times(
                      OtCalculator.DEFAULT_52_WORK_START,
                      OtCalculator.DEFAULT_52_WORK_END,
                      OtCalculator.DEFAULT_52_WORK_BREAK,
                    )
                    onShowFeedback(strings.settingsSavedSuccess)
                  },
                  colors = darkSecondaryButtonColors(),
                  border = BorderStroke(1.dp, SettingsBorderSubtle),
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reset_shift52_times_button"),
                ) {
                  Text(strings.settings62ResetHoursBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          } else if (uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2) {
            HorizontalDivider(color = SettingsBorderSubtle)
            val s62ValidationError =
              ShiftScheduleTimeValidator.validateShift62Times(
                pagiStartMinutes = pagiStartMin,
                pagiEndMinutes = pagiEndMin,
                soreStartMinutes = soreStartMin,
                soreEndMinutes = soreEndMin,
                malamStartMinutes = malamStartMin,
                malamEndMinutes = malamEndMin,
              )
            Text(
              text = strings.settings62HoursTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = SettingsTextPrimary,
            )

            ShiftTimeRangeRow(
              label = strings.shiftTypeLabel(ShiftType.PAGI),
              startMinutes = pagiStartMin,
              endMinutes = pagiEndMin,
              accentBg = shiftColors.pagiBg,
              accentFg = shiftColors.pagiOnBg,
              startBtnPrefix = strings.settingsStartTimeBtn,
              endBtnPrefix = strings.settingsEndTimeBtn,
              durationPrefix = strings.settingsDurationPrefix,
              onPickStart = {
                TimePickerDialog(
                  context,
                  { _, h, m -> onUpdateTimes(h * 60 + m, pagiEndMin, soreStartMin, soreEndMin, malamStartMin, malamEndMin) },
                  pagiStartMin / 60,
                  pagiStartMin % 60,
                  true,
                ).show()
              },
              onPickEnd = {
                TimePickerDialog(
                  context,
                  { _, h, m -> onUpdateTimes(pagiStartMin, h * 60 + m, soreStartMin, soreEndMin, malamStartMin, malamEndMin) },
                  pagiEndMin / 60,
                  pagiEndMin % 60,
                  true,
                ).show()
              },
            )
            ShiftTimeRangeRow(
              label = strings.shiftTypeLabel(ShiftType.SORE),
              startMinutes = soreStartMin,
              endMinutes = soreEndMin,
              accentBg = shiftColors.soreBg,
              accentFg = shiftColors.soreOnBg,
              startBtnPrefix = strings.settingsStartTimeBtn,
              endBtnPrefix = strings.settingsEndTimeBtn,
              durationPrefix = strings.settingsDurationPrefix,
              onPickStart = {
                TimePickerDialog(
                  context,
                  { _, h, m -> onUpdateTimes(pagiStartMin, pagiEndMin, h * 60 + m, soreEndMin, malamStartMin, malamEndMin) },
                  soreStartMin / 60,
                  soreStartMin % 60,
                  true,
                ).show()
              },
              onPickEnd = {
                TimePickerDialog(
                  context,
                  { _, h, m -> onUpdateTimes(pagiStartMin, pagiEndMin, soreStartMin, h * 60 + m, malamStartMin, malamEndMin) },
                  soreEndMin / 60,
                  soreEndMin % 60,
                  true,
                ).show()
              },
            )
            ShiftTimeRangeRow(
              label = strings.shiftTypeLabel(ShiftType.MALAM),
              startMinutes = malamStartMin,
              endMinutes = malamEndMin,
              accentBg = shiftColors.malamBg,
              accentFg = shiftColors.malamOnBg,
              startBtnPrefix = strings.settingsStartTimeBtn,
              endBtnPrefix = strings.settingsEndTimeBtn,
              durationPrefix = strings.settingsDurationPrefix,
              onPickStart = {
                TimePickerDialog(
                  context,
                  { _, h, m -> onUpdateTimes(pagiStartMin, pagiEndMin, soreStartMin, soreEndMin, h * 60 + m, malamEndMin) },
                  malamStartMin / 60,
                  malamStartMin % 60,
                  true,
                ).show()
              },
              onPickEnd = {
                TimePickerDialog(
                  context,
                  { _, h, m -> onUpdateTimes(pagiStartMin, pagiEndMin, soreStartMin, soreEndMin, malamStartMin, h * 60 + m) },
                  malamEndMin / 60,
                  malamEndMin % 60,
                  true,
                ).show()
              },
            )

            if (s62ValidationError != null) {
              Text(
                text = s62ValidationError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("shift62_validation_error"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  onSaveShift62Times(
                    pagiStartMin,
                    pagiEndMin,
                    soreStartMin,
                    soreEndMin,
                    malamStartMin,
                    malamEndMin,
                  )
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                enabled = s62ValidationError == null,
                colors = darkPrimaryButtonColors(),
                modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("save_shift62_times_button"),
              ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.settings62SaveHoursBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = {
                  onUpdateTimes(
                    OtCalculator.DEFAULT_62_PAGI_START,
                    OtCalculator.DEFAULT_62_PAGI_END,
                    OtCalculator.DEFAULT_62_SORE_START,
                    OtCalculator.DEFAULT_62_SORE_END,
                    OtCalculator.DEFAULT_62_MALAM_START,
                    OtCalculator.DEFAULT_62_MALAM_END,
                  )
                  onSaveShift62Times(
                    OtCalculator.DEFAULT_62_PAGI_START,
                    OtCalculator.DEFAULT_62_PAGI_END,
                    OtCalculator.DEFAULT_62_SORE_START,
                    OtCalculator.DEFAULT_62_SORE_END,
                    OtCalculator.DEFAULT_62_MALAM_START,
                    OtCalculator.DEFAULT_62_MALAM_END,
                  )
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                colors = darkSecondaryButtonColors(),
                border = BorderStroke(1.dp, SettingsBorderSubtle),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reset_shift62_times_button"),
              ) {
                Text(strings.settings62ResetHoursBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }

    item {
      val activeCustomCount = uiState.userCustomShiftPatterns.count { it.isApplied }
      SettingsSurfaceCard(
        borderColor =
          if (uiState.settings.useCustomShiftMode) SettingsAccentEmerald.copy(alpha = 0.65f)
          else SettingsAccentCyan.copy(alpha = 0.35f),
        modifier = Modifier.testTag("custom_shift_submenu_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = SettingsAccentEmerald,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = strings.customShiftTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
            }
            if (activeCustomCount > 0 || uiState.settings.useCustomShiftMode) {
              Surface(
                shape = RoundedCornerShape(50),
                color = SettingsAccentEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.55f)),
              ) {
                Text(
                  text = "$activeCustomCount/${CustomShiftLimits.MAX_ACTIVE_PATTERNS} ${if (isEn) "Active" else "Aktif"}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = SettingsAccentEmerald,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }

          Text(
            text = strings.customShiftSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )

          val customShiftEnabled = uiState.developerCenterState.featureFlags.enableCustomShifts
          if (!customShiftEnabled) {
            Text(
              text =
                if (isEn) "Custom Shift is currently disabled by developer settings."
                else "Fitur Custom Shift sedang dinonaktifkan sementara oleh pengembang.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFF59E0B),
              modifier = Modifier.testTag("custom_shift_disabled_notice"),
            )
          }

          Button(
            onClick = onOpenCustomShift,
            enabled = customShiftEnabled,
            colors = darkPrimaryButtonColors(),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_custom_shift_button"),
          ) {
            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text =
                if (uiState.userCustomShiftPatterns.isEmpty()) strings.customShiftCreateBtn
                else strings.customShiftManageBtn,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SalaryAllowancesSubmenuContent(
  uiState: CalendarUiState,
  basicSalaryText: String,
  onBasicSalaryTextChange: (String) -> Unit,
  cutoffDay: Int,
  onCutoffDayChange: (Int) -> Unit,
  previewHourly: Long,
  onSaveBasicSalary: (Long) -> Unit,
  onOpenAddAllowance: () -> Unit,
  onEditAllowance: (AllowanceEntity) -> Unit,
  onDeleteAllowance: (Long) -> Unit,
  onSaveCutoffDay: (Int) -> Unit,
  onSaveShowSalaryFeatures: (Boolean) -> Unit,
  onShowFeedback: (String) -> Unit,
  onSavePaydayDayOfMonth: (Int) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val parsedBasic = basicSalaryText.filter { it.isDigit() }.toLongOrNull() ?: 0L

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Master toggle to hide/show payroll estimation features
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("settings_payroll_master_card")) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.Wallet,
              contentDescription = null,
              tint = SettingsAccentEmerald,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = strings.settingsPayrollMasterTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (uiState.settings.showSalaryFeatures) strings.settingsPayrollEnabledDesc
                  else strings.settingsPayrollHiddenDesc,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }
          Switch(
            checked = uiState.settings.showSalaryFeatures,
            onCheckedChange = { enabled ->
              onSaveShowSalaryFeatures(enabled)
              onShowFeedback(strings.settingsSavedSuccess)
            },
            colors = darkSwitchColors(),
            modifier = Modifier.testTag("toggle_show_salary_features"),
          )
        }
      }
    }

    // Basic Salary & Allowances
    item {
      SettingsSurfaceCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.Wallet,
              contentDescription = null,
              tint = SettingsAccentCyan,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.settingsBasicAllowanceTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }

          OutlinedTextField(
            value = basicSalaryText,
            onValueChange = { onBasicSalaryTextChange(it.filter { ch -> ch.isDigit() }) },
            label = { Text(strings.settingsBasicSalaryLabel) },
            placeholder = { Text(if (isEn) "e.g. 5000000" else "Contoh: 5000000") },
            supportingText = {
              if (basicSalaryText.isBlank()) {
                Text(
                  text =
                    if (isEn) "Not configured yet — enter your monthly basic salary"
                    else "Belum diatur — isi nominal gaji pokok bulanan Anda",
                  color = SettingsTextSecondary,
                )
              }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = darkOutlinedFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("basic_salary_input"),
          )

          Button(
            onClick = { onSaveBasicSalary(parsedBasic) },
            colors = darkPrimaryButtonColors(),
            modifier = Modifier.fillMaxWidth().testTag("save_salary_settings_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.settingsSaveBasicSalaryBtn)
          }

          HorizontalDivider(color = SettingsBorderSubtle)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = strings.settingsAllowancesTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text = strings.settingsAllowancesSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
            OutlinedButton(
              onClick = onOpenAddAllowance,
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
              modifier = Modifier.testTag("add_allowance_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.settingsAddAllowanceBtn)
            }
          }

          if (uiState.allowances.isEmpty()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
            ) {
              Text(
                text = strings.settingsNoAllowancesText,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              uiState.allowances.forEach { allowance ->
                val type = AllowancePaymentType.fromNameOrDefault(allowance.paymentType)
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = SettingsInnerBg,
                  border = BorderStroke(1.dp, SettingsBorderSubtle),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = allowance.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SettingsTextPrimary,
                      )
                      Text(
                        text = "${formatRupiah(allowance.amount)} • ${strings.allowanceTypeLabel(type)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = SettingsAccentCyan,
                      )
                    }
                    IconButton(
                      onClick = { onEditAllowance(allowance) },
                      modifier = Modifier.testTag("edit_allowance_${allowance.id}"),
                    ) {
                      Icon(
                        Icons.Default.Edit,
                        contentDescription = if (isEn) "Edit allowance" else "Edit tunjangan",
                        tint = SettingsTextPrimary,
                      )
                    }
                    IconButton(
                      onClick = {
                        onDeleteAllowance(allowance.id)
                        onShowFeedback(strings.settingsSavedSuccess)
                      },
                      modifier = Modifier.testTag("delete_allowance_${allowance.id}"),
                    ) {
                      Icon(
                        Icons.Default.Delete,
                        contentDescription = if (isEn) "Delete allowance" else "Hapus tunjangan",
                        tint = SettingsDangerRed,
                      )
                    }
                  }
                }
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SettingsInnerBg,
            border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.35f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${strings.settingsOtHourlyPreview} (÷ ${uiState.settings.otPolicy.hourlyDivisor}):",
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                  modifier = Modifier.weight(1f).padding(end = 6.dp),
                )
                Text(
                  text = "${formatRupiah(previewHourly)} / ${if (isEn) "hr" else "jam"}",
                  style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = SettingsAccentEmerald,
                )
              }
              Text(
                text =
                  "${strings.otLegalBasisShort(uiState.settings.otPolicy.legalBasis)} • ${strings.wageCompLabel(uiState.settings.otPolicy.wageComponentMode)}.",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }
        }
      }
    }

    // Payroll Cut-off Period
    item {
      SettingsSurfaceCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.settingsCutoffTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )
          Text(
            text =
              if (cutoffDay <= 1) {
                strings.settingsCutoffFullMonth
              } else {
                if (isEn) "Active period: Day ${cutoffDay + 1} last month to Day $cutoffDay this month."
                else "Periode aktif: Tanggal ${cutoffDay + 1} bulan lalu s/d tanggal $cutoffDay bulan ini."
              },
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to strings.settingsCutoffFullChip, 20 to "21 – 20", 25 to "26 – 25").forEach { (day, label) ->
              val selected = cutoffDay == day
              FilterChip(
                selected = selected,
                onClick = {
                  onCutoffDayChange(day)
                  onSaveCutoffDay(day)
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                label = { Text(label) },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.testTag("cutoff_preset_$day"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                val next = if (cutoffDay <= 1) 28 else (cutoffDay - 1).coerceAtLeast(1)
                onCutoffDayChange(next)
                onSaveCutoffDay(next)
              },
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.testTag("cutoff_minus_button"),
            ) {
              Text("-1")
            }
            Text(
              text =
                if (cutoffDay <= 1) strings.settingsCutoffFullChip
                else if (isEn) "Closing Day $cutoffDay"
                else "Tutup Buku Tgl $cutoffDay",
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
              color = SettingsTextPrimary,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = {
                val next = if (cutoffDay >= 28) 1 else (cutoffDay + 1).coerceAtMost(28)
                onCutoffDayChange(next)
                onSaveCutoffDay(next)
              },
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.testTag("cutoff_plus_button"),
            ) {
              Text("+1")
            }
          }
        }
      }
    }

    // Payday Date Setting + Bank Business Day Advancement Preview
    item {
      val paydayDay = uiState.settings.paydayDayOfMonth.coerceIn(0, 31)
      val paydayResolution =
        remember(paydayDay, uiState.holidayMap) {
          PaydayCalculator.resolveNextPayday(
            paydayDayOfMonth = paydayDay,
            holidayMap = uiState.holidayMap,
          )
        }

      SettingsSurfaceCard(modifier = Modifier.testTag("payday_settings_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.CalendarCheck,
              contentDescription = null,
              tint = SettingsAccentEmerald,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (isEn) "Payday Date" else "Tanggal Gajian",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }

          Text(
            text =
              if (isEn) {
                "Displayed on the Smart Shift Control card. If payday falls on a weekend or national holiday, it is automatically moved earlier to the last bank business day."
              } else {
                "Ditampilkan pada kartu Smart Shift Control di beranda. Jika tanggal gajian jatuh di hari libur bank (Sabtu/Minggu/Tanggal Merah), tanggal otomatis dimajukan ke hari kerja bank terakhir."
              },
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              1 to (if (isEn) "Day 1" else "Tgl 1"),
              25 to (if (isEn) "Day 25" else "Tgl 25"),
              28 to (if (isEn) "Day 28" else "Tgl 28"),
              31 to (if (isEn) "End of Month" else "Akhir Bulan"),
            ).forEach { (presetDay, chipLabel) ->
              val selected = paydayDay == presetDay
              FilterChip(
                selected = selected,
                onClick = {
                  onSavePaydayDayOfMonth(presetDay)
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                label = { Text(chipLabel) },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.testTag("payday_chip_$presetDay"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                val next = if (paydayDay <= 1) 31 else (paydayDay - 1).coerceAtLeast(1)
                onSavePaydayDayOfMonth(next)
              },
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.testTag("payday_minus_button"),
            ) {
              Text("-1")
            }
            Text(
              text =
                when {
                  paydayDay <= 0 -> if (isEn) "Not set" else "Belum diatur"
                  paydayDay >= 31 -> if (isEn) "End of month (28–31)" else "Akhir Bulan (28–31)"
                  else -> if (isEn) "Every month on Day $paydayDay" else "Setiap tanggal $paydayDay"
                },
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
              color = SettingsTextPrimary,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = {
                val next = if (paydayDay >= 31 || paydayDay <= 0) 1 else (paydayDay + 1).coerceAtMost(31)
                onSavePaydayDayOfMonth(next)
              },
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.testTag("payday_plus_button"),
            ) {
              Text("+1")
            }
          }

          if (paydayDay > 0) {
            TextButton(
              onClick = {
                onSavePaydayDayOfMonth(0)
                onShowFeedback(strings.settingsSavedSuccess)
              },
              modifier = Modifier.testTag("payday_clear_button"),
            ) {
              Text(
                text = if (isEn) "Clear payday date" else "Kosongkan tanggal gajian",
                color = SettingsTextSecondary,
              )
            }
          }

          if (paydayResolution != null) {
            val tokensPay = LocalThemeTokens.current
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SettingsInnerBg,
              border =
                BorderStroke(
                  1.dp,
                  if (paydayResolution.wasAdjustedForNonBankDay) tokensPay.warningBorder else SettingsAccentEmerald.copy(alpha = 0.4f),
                ),
              modifier = Modifier.fillMaxWidth().testTag("payday_preview_box"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text =
                      if (isEn) "Next Payday: ${paydayResolution.effectiveDate.formatLong(strings.language)}"
                      else "Gajian Berikutnya: ${paydayResolution.effectiveDate.formatLong(strings.language)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SettingsTextPrimary,
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                  )
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SettingsAccentEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.5f)),
                  ) {
                    Text(
                      text =
                        when {
                          paydayResolution.isToday -> if (isEn) "TODAY" else "HARI INI"
                          isEn -> "D-${paydayResolution.daysRemaining}"
                          else -> "H-${paydayResolution.daysRemaining}"
                        },
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.ExtraBold,
                      color = SettingsAccentEmerald,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
                if (paydayResolution.wasAdjustedForNonBankDay) {
                  Text(
                    text =
                      if (isEn) {
                        "Nominal date (${paydayResolution.scheduledDate.formatShort(strings.language)}) falls on a non-bank day — moved earlier to last bank business day."
                      } else {
                        "Tanggal normal (${paydayResolution.scheduledDate.formatShort(strings.language)}) jatuh di luar hari kerja bank — otomatis dimajukan ke hari kerja bank terakhir."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokensPay.warningFg,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OvertimeSubmenuContent(
  shiftPatternSystem: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
  hourlyWageBase: Long = 0L,
  policyBasis: OtLegalBasis,
  onPolicyBasisChange: (OtLegalBasis) -> Unit,
  policyWorkPattern: WorkTimePattern,
  onPolicyWorkPatternChange: (WorkTimePattern) -> Unit,
  policyWageMode: OtWageComponentMode,
  onPolicyWageModeChange: (OtWageComponentMode) -> Unit,
  policyDivisorText: String,
  onPolicyDivisorChange: (String) -> Unit,
  policyFirstMultText: String,
  onPolicyFirstMultChange: (String) -> Unit,
  policyNextMultText: String,
  onPolicyNextMultChange: (String) -> Unit,
  policySpecialMultText: String,
  onPolicySpecialMultChange: (String) -> Unit,
  policyIncludePending: Boolean,
  onPolicyIncludePendingChange: (Boolean) -> Unit,
  policyNote: String,
  onPolicyNoteChange: (String) -> Unit,
  onSaveOtPolicy: (OtPolicyConfig) -> Unit,
  onShowFeedback: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isShift62 = shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2
  val isShift52 = shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2
  val divisorValue = (policyDivisorText.toIntOrNull() ?: 173).coerceIn(1, 500)
  val computedHourly = kotlin.math.round(hourlyWageBase.toDouble() / divisorValue).toLong()

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("overtime_submenu_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.Clock,
              contentDescription = null,
              tint = SettingsAccentCyan,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.settingsOtPolicyTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }

          Text(
            text = strings.settingsOtLegalBasisLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OtLegalBasis.entries.forEach { basis ->
              val selected = policyBasis == basis
              FilterChip(
                selected = selected,
                onClick = { onPolicyBasisChange(basis) },
                label = { Text(strings.otLegalBasisShort(basis)) },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.testTag("ot_basis_${basis.name.lowercase()}"),
              )
            }
          }

          Text(
            text = strings.settingsOtWorkPatternLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            WorkTimePattern.entries.forEach { pattern ->
              val selected = policyWorkPattern == pattern
              FilterChip(
                selected = selected,
                onClick = { onPolicyWorkPatternChange(pattern) },
                label = { Text(strings.workTimePatternShort(pattern)) },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.testTag("ot_work_pattern_${pattern.name.lowercase()}"),
              )
            }
          }

          HorizontalDivider(color = SettingsBorderSubtle)

          Text(
            text = strings.settingsOtWageCompLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )
          OtWageComponentMode.entries.forEach { mode ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onPolicyWageModeChange(mode) }
                  .padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = policyWageMode == mode,
                onClick = { onPolicyWageModeChange(mode) },
                colors = darkRadioColors(),
                modifier = Modifier.testTag("ot_wage_mode_${mode.name.lowercase()}"),
              )
              Text(
                text = strings.wageCompLabel(mode),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = SettingsTextPrimary,
              )
            }
          }
        }
      }
    }

    item {
      SettingsSurfaceCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = policyDivisorText,
              onValueChange = { onPolicyDivisorChange(it.filter(Char::isDigit).take(3)) },
              label = { Text(strings.settingsOtDivisorLabel) },
              placeholder = { Text("173") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = darkOutlinedFieldColors(),
              modifier = Modifier.weight(1f).testTag("ot_divisor_input"),
            )
            OutlinedTextField(
              value = policySpecialMultText,
              onValueChange = { onPolicySpecialMultChange(sanitizeDecimalInput(it)) },
              label = { Text(strings.settingsOtSpecialMultLabel) },
              placeholder = { Text("2.0") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              colors = darkOutlinedFieldColors(),
              modifier = Modifier.weight(1f).testTag("ot_special_mult_input"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = policyFirstMultText,
              onValueChange = { onPolicyFirstMultChange(sanitizeDecimalInput(it)) },
              label = { Text(strings.settingsOtFirstMultLabel) },
              placeholder = { Text("1.5") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              colors = darkOutlinedFieldColors(),
              modifier = Modifier.weight(1f).testTag("ot_first_mult_input"),
            )
            OutlinedTextField(
              value = policyNextMultText,
              onValueChange = { onPolicyNextMultChange(sanitizeDecimalInput(it)) },
              label = { Text(strings.settingsOtNextMultLabel) },
              placeholder = { Text("2.0") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              colors = darkOutlinedFieldColors(),
              modifier = Modifier.weight(1f).testTag("ot_next_mult_input"),
            )
          }

          DeductionToggleRow(
            title = strings.settingsOtIncludePendingTitle,
            subtitle = strings.settingsOtIncludePendingSub,
            checked = policyIncludePending,
            tag = "ot_include_pending_switch",
            onCheckedChange = onPolicyIncludePendingChange,
          )

          OutlinedTextField(
            value = policyNote,
            onValueChange = { onPolicyNoteChange(it.take(200)) },
            label = { Text(strings.settingsOtPolicyNoteLabel) },
            placeholder = { Text("PKB 2026") },
            singleLine = true,
            colors = darkOutlinedFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("ot_policy_note_input"),
          )

          Button(
            onClick = {
              val updatedPolicy =
                OtPolicyConfig(
                  legalBasis = policyBasis,
                  workTimePattern = policyWorkPattern,
                  hourlyDivisor = (policyDivisorText.toIntOrNull() ?: 173).coerceIn(1, 500),
                  wageComponentMode = policyWageMode,
                  includePendingOtInCalculation = policyIncludePending,
                  workdayFirstHourMultiplier =
                    (policyFirstMultText.toDoubleOrNull() ?: 1.5).coerceAtLeast(0.0),
                  workdayNextHoursMultiplier =
                    (policyNextMultText.toDoubleOrNull() ?: 2.0).coerceAtLeast(0.0),
                  companySpecialMultiplier =
                    (policySpecialMultText.toDoubleOrNull() ?: 2.0).coerceAtLeast(0.0),
                  companyPolicyNote = policyNote.trim(),
                )
              onSaveOtPolicy(updatedPolicy)
              onShowFeedback(strings.settingsSavedSuccess)
            },
            colors = darkPrimaryButtonColors(),
            modifier = Modifier.fillMaxWidth().testTag("save_ot_policy_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.settingsOtSavePolicyBtn)
          }
        }
      }
    }

    // Bottom Kemnaker Automatic Overtime Formula Card (styled for Menu Atur Light & Dark)
    item {
      SettingsSurfaceCard(
        modifier = Modifier.testTag("overtime_kemnaker_formula_card"),
        borderColor = SettingsAccentCyan.copy(alpha = 0.28f),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.FileText,
              contentDescription = null,
              tint = SettingsAccentEmerald,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text =
                if (isEn) "Kemnaker Auto Overtime Formula (PP No. 35/2021)"
                else "Rumus Otomatis Lembur Kemnaker (PP No. 35/2021)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
              modifier = Modifier.weight(1f),
            )
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SettingsInnerBg,
            border = BorderStroke(1.dp, SettingsBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              val firstMult = policyFirstMultText.ifBlank { "1.5" }
              val nextMult = policyNextMultText.ifBlank { "2.0" }
              val hourlySummary =
                if (computedHourly > 0L) " = ${formatRupiah(computedHourly)}/${if (isEn) "hr" else "jam"}"
                else ""

              Text(
                text =
                  if (isEn) {
                    "1. Hourly Wage = ${strings.wageCompLabel(policyWageMode)} ÷ $divisorValue$hourlySummary"
                  } else {
                    "1. Upah Sejam = ${strings.wageCompLabel(policyWageMode)} ÷ $divisorValue$hourlySummary"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextPrimary,
              )

              Text(
                text =
                  if (isEn) {
                    "2. Workday OT: 1st hr = ${firstMult}×, 2nd+ hrs = ${nextMult}×" +
                      if (!isShift62 && !isShift52) " (Shift 4-2 auto 4h = 7.5×/day)" else ""
                  } else {
                    "2. Hari Kerja Biasa: Jam ke-1 = ${firstMult}×, Jam ke-2 dst = ${nextMult}×" +
                      if (!isShift62 && !isShift52) " (Shift 4-2 auto 4j = 7,5×/hari)" else ""
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )

              Text(
                text =
                  if (isEn) {
                    "3. OFF Day & Public Holiday (${strings.workTimePatternShort(policyWorkPattern)}): ${strings.workTimePatternDesc(policyWorkPattern)}"
                  } else {
                    "3. Hari OFF & Tanggal Merah (${strings.workTimePatternShort(policyWorkPattern)}): ${strings.workTimePatternDesc(policyWorkPattern)}"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )

              Text(
                text =
                  when {
                    isShift52 ->
                      if (isEn) "4. Active Pattern (Steady-Day 8j): >8h net hours, weekend OFF & holiday attendance count automatically."
                      else "4. Pola Aktif (Steady-Day 8j): kelebihan >8 jam, hari OFF & tanggal merah dihitung otomatis."
                    isShift62 ->
                      if (isEn) "4. Active Pattern (Shift 6-2): regular 8h shifts; extra overtime uses Manual OT entries."
                      else "4. Pola Aktif (Shift 6-2): reguler 8 jam; lembur dihitung dari catatan OT Manual."
                    else ->
                      if (isEn) "4. Active Pattern (Shift 4-2): 4h automatic daily OT per 12h shift; Off-day work uses net hours."
                      else "4. Pola Aktif (Shift 4-2): 4j OT otomatis per shift 12 jam; masuk hari OFF otomatis sesuai jam bersih."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsAccentCyan,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun DeductionsTaxSubmenuContent(
  bpjsKes: Boolean,
  bpjsJht: Boolean,
  bpjsJp: Boolean,
  pph21: Boolean,
  onUpdateDeductions: (Boolean, Boolean, Boolean, Boolean) -> Unit,
) {
  val strings = LocalAppStrings.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.Percent,
              contentDescription = null,
              tint = SettingsAccentEmerald,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.settingsDeductionsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }
          Text(
            text = strings.settingsDeductionsSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )
          HorizontalDivider(color = SettingsBorderSubtle)

          DeductionToggleRow(
            title = strings.settingsBpjsKesTitle,
            subtitle = strings.settingsBpjsKesSub,
            checked = bpjsKes,
            tag = "toggle_bpjs_kesehatan",
            onCheckedChange = { onUpdateDeductions(it, bpjsJht, bpjsJp, pph21) },
          )
          DeductionToggleRow(
            title = strings.settingsBpjsJhtTitle,
            subtitle = strings.settingsBpjsJhtSub,
            checked = bpjsJht,
            tag = "toggle_bpjs_jht",
            onCheckedChange = { onUpdateDeductions(bpjsKes, it, bpjsJp, pph21) },
          )
          DeductionToggleRow(
            title = strings.settingsBpjsJpTitle,
            subtitle = strings.settingsBpjsJpSub,
            checked = bpjsJp,
            tag = "toggle_bpjs_jp",
            onCheckedChange = { onUpdateDeductions(bpjsKes, bpjsJht, it, pph21) },
          )
          DeductionToggleRow(
            title = strings.settingsPph21Title,
            subtitle = strings.settingsPph21Sub,
            checked = pph21,
            tag = "toggle_pph21",
            onCheckedChange = { onUpdateDeductions(bpjsKes, bpjsJht, bpjsJp, it) },
          )
        }
      }
    }
  }
}

@Composable
internal fun AppearanceSubmenuContent(
  uiState: CalendarUiState,
  onSaveThemeMode: (ThemePreferenceMode) -> Unit,
  onSaveLiquidGlassEnabled: (Boolean) -> Unit,
  onSaveTextScale: (TextScaleOption) -> Unit,
  onShowFeedback: (String) -> Unit,
  onToggleIosAurora: (Boolean) -> Unit = {},
  onUnlockIosAurora: () -> Unit = {},
  onApplyThemePreset: (AppThemePreset, ThemePreferenceMode?) -> Unit = { _, _ -> },
  onSaveGlassTransparencyForTheme: (String, Float) -> Unit = { _, _ -> },
  onResetGlassTransparencyLevels: () -> Unit = {},
  onTogglePremiumTheme: (AppThemeId, Boolean) -> Unit = { themeId, enable ->
    if (themeId == AppThemeId.IOS_AURORA) {
      onToggleIosAurora(enable)
    } else {
      onApplyThemePreset(
        if (enable) PremiumThemeTrialPolicy.presetFor(themeId) else AppThemePreset.DEFAULT,
        null,
      )
    }
  },
  onUnlockPremiumTheme: (AppThemeId, ThemePreferenceMode?) -> Unit = { themeId, mode ->
    if (themeId == AppThemeId.IOS_AURORA) {
      onUnlockIosAurora()
    } else {
      onApplyThemePreset(PremiumThemeTrialPolicy.presetFor(themeId), mode)
    }
  },
  onSaveHomeHeroCardStyle: (HomeHeroCardStyle) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current
  val activeThemeId = LocalAppThemeId.current
  val isDark = tokens.isDark
  val auroraAccess =
    uiState.premiumThemeAccessMap[AppThemeId.IOS_AURORA] ?: uiState.iosAuroraAccessState
  val industrialAccess =
    uiState.premiumThemeAccessMap[AppThemeId.INDUSTRIAL_COMMAND]
      ?: PremiumThemeTrialPolicy.evaluateTheme(
        AppThemeId.INDUSTRIAL_COMMAND,
        uiState.settings,
        uiState.isVerifiedOwnerDeveloper,
      )
  val pastelAccess =
    uiState.premiumThemeAccessMap[AppThemeId.PASTEL_DREAM]
      ?: PremiumThemeTrialPolicy.evaluateTheme(
        AppThemeId.PASTEL_DREAM,
        uiState.settings,
        uiState.isVerifiedOwnerDeveloper,
      )
  val obsidianAccess =
    uiState.premiumThemeAccessMap[AppThemeId.OBSIDIAN_YELLOW_GLASS]
      ?: PremiumThemeTrialPolicy.evaluateTheme(
        AppThemeId.OBSIDIAN_YELLOW_GLASS,
        uiState.settings,
        uiState.isVerifiedOwnerDeveloper,
      )
  val effectiveAccessMap =
    mapOf(
      AppThemeId.IOS_AURORA to auroraAccess,
      AppThemeId.INDUSTRIAL_COMMAND to industrialAccess,
      AppThemeId.PASTEL_DREAM to pastelAccess,
      AppThemeId.OBSIDIAN_YELLOW_GLASS to obsidianAccess,
    )
  val glassLevels = uiState.settings.liquidGlassTransparencyLevels
  var showThemePreviewStudio by remember { mutableStateOf(false) }

  if (showThemePreviewStudio) {
    ThemePreviewStudioDialog(
      initialThemeId = activeThemeId,
      initialDarkMode = isDark,
      iosAuroraLocked = auroraAccess.isLocked && !auroraAccess.isOwnerUnlimited,
      initialLiquidGlassEnabled = uiState.settings.liquidGlassEnabled,
      initialGlassLevels = glassLevels,
      premiumThemeAccessMap = effectiveAccessMap,
      onDismiss = { showThemePreviewStudio = false },
      onUnlockPremiumTheme = { chosenTheme, chosenMode ->
        showThemePreviewStudio = false
        onUnlockPremiumTheme(chosenTheme, chosenMode)
      },
      onApply = { chosenTheme, chosenMode ->
        val chosenAccess = effectiveAccessMap[chosenTheme]
        if (chosenAccess != null && chosenAccess.isLocked && !chosenAccess.isOwnerUnlimited) {
          showThemePreviewStudio = false
          onUnlockPremiumTheme(chosenTheme, chosenMode)
        } else if (chosenTheme == AppThemeId.IOS_AURORA) {
          onSaveThemeMode(chosenMode)
          onTogglePremiumTheme(AppThemeId.IOS_AURORA, true)
          showThemePreviewStudio = false
          onShowFeedback(strings.settingsSavedSuccess)
        } else {
          onApplyThemePreset(PremiumThemeTrialPolicy.presetFor(chosenTheme), chosenMode)
          showThemePreviewStudio = false
          onShowFeedback(strings.settingsSavedSuccess)
        }
      },
      onApplyGlassSettings = { glassEnabled, updatedLevels ->
        onSaveLiquidGlassEnabled(glassEnabled)
        listOf(
          LiquidGlassTransparencyLevels.KEY_DEFAULT to updatedLevels.defaultLevel,
          LiquidGlassTransparencyLevels.KEY_IOS_AURORA to updatedLevels.iosAuroraLevel,
          LiquidGlassTransparencyLevels.KEY_INDUSTRIAL_COMMAND to updatedLevels.industrialCommandLevel,
          LiquidGlassTransparencyLevels.KEY_PASTEL_DREAM to updatedLevels.pastelDreamLevel,
          LiquidGlassTransparencyLevels.KEY_OBSIDIAN_YELLOW_GLASS to updatedLevels.obsidianYellowLevel,
        ).forEach { (key, value) ->
          onSaveGlassTransparencyForTheme(key, value)
        }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("appearance_submenu_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Display Mode (Modern Dark Mode / Light Mode) & Liquid Glass Effect
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("settings_appearance_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.Palette,
              contentDescription = null,
              tint = tokens.accentPrimary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.settingsAppearanceTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }

          Text(
            text = strings.settingsThemeModeSubheading,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val isCurrentlyDark = LocalIsDarkTheme.current
            listOf(ThemePreferenceMode.DARK, ThemePreferenceMode.LIGHT).forEach { mode ->
              val selected =
                when (uiState.settings.themeMode) {
                  ThemePreferenceMode.DARK -> mode == ThemePreferenceMode.DARK
                  ThemePreferenceMode.LIGHT -> mode == ThemePreferenceMode.LIGHT
                  else -> (mode == ThemePreferenceMode.DARK) == isCurrentlyDark
                }
              val modeAccent =
                if (mode == ThemePreferenceMode.DARK) tokens.accentPrimary else tokens.accentSecondary
              val modeBadgeBg = if (mode == ThemePreferenceMode.DARK) tokens.successBg else tokens.infoBg
              val modeBadgeFg = if (mode == ThemePreferenceMode.DARK) tokens.successFg else tokens.infoFg
              Surface(
                shape = RoundedCornerShape(tokens.smallCornerDp.dp),
                color = if (selected) tokens.accentHighlightBg else SettingsInnerBg,
                border =
                  BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) modeAccent else SettingsBorderSubtle,
                  ),
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.smallCornerDp.dp))
                    .clickable {
                      onSaveThemeMode(mode)
                      onShowFeedback(strings.settingsSavedSuccess)
                    }
                    .testTag("theme_mode_${mode.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(modeBadgeBg)
                        .border(1.dp, modeBadgeFg.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector =
                        if (mode == ThemePreferenceMode.DARK) Icons.Default.DarkMode
                        else Icons.Default.LightMode,
                      contentDescription = null,
                      tint = modeBadgeFg,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = strings.themeModeLabel(mode),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (selected) tokens.onAccentHighlight else SettingsTextPrimary,
                    )
                    Text(
                      text = strings.themeModeDesc(mode),
                      style = MaterialTheme.typography.bodySmall,
                      color = if (selected) tokens.onAccentHighlight.copy(alpha = 0.88f) else SettingsTextSecondary,
                    )
                  }
                  RadioButton(
                    selected = selected,
                    onClick = null,
                    colors = darkRadioColors(),
                  )
                }
              }
            }
          }

          // Liquid Glass Modern toggle + Per-Theme Transparency Level Panel
          val activeThemeGlassKey =
            remember(uiState.settings.themePreset, uiState.isIosAuroraActive) {
              LiquidGlassTransparencyLevels.keyFor(
                preset = uiState.settings.themePreset,
                iosAuroraEnabled = uiState.isIosAuroraActive,
              )
            }
          var selectedGlassThemeKey by remember { mutableStateOf(activeThemeGlassKey) }
          LaunchedEffect(activeThemeGlassKey) {
            selectedGlassThemeKey = activeThemeGlassKey
          }
          val selectedGlassThemeId =
            when (selectedGlassThemeKey) {
              LiquidGlassTransparencyLevels.KEY_IOS_AURORA -> AppThemeId.IOS_AURORA
              LiquidGlassTransparencyLevels.KEY_INDUSTRIAL_COMMAND -> AppThemeId.INDUSTRIAL_COMMAND
              LiquidGlassTransparencyLevels.KEY_PASTEL_DREAM -> AppThemeId.PASTEL_DREAM
              LiquidGlassTransparencyLevels.KEY_OBSIDIAN_YELLOW_GLASS -> AppThemeId.OBSIDIAN_YELLOW_GLASS
              else -> AppThemeId.DEFAULT
            }
          val currentGlassLevel = glassLevels.levelForKey(selectedGlassThemeKey)
          val currentGlassPercent = (currentGlassLevel * 100f).roundToInt().coerceIn(0, 100)
          val isGlassPanelExpanded =
            uiState.settings.liquidGlassEnabled ||
              activeThemeId == AppThemeId.IOS_AURORA ||
              activeThemeId == AppThemeId.PASTEL_DREAM ||
              activeThemeId == AppThemeId.OBSIDIAN_YELLOW_GLASS

          Surface(
            shape = RoundedCornerShape(tokens.smallCornerDp.dp),
            color = if (uiState.settings.liquidGlassEnabled) tokens.accentHighlightBg else SettingsInnerBg,
            border =
              BorderStroke(
                1.dp,
                if (uiState.settings.liquidGlassEnabled) tokens.accentPrimary else SettingsBorderSubtle,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .animateContentSize(animationSpec = AuroraMotion.cardSpring()),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = LucideIcons.Sparkles,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = strings.settingsLiquidGlassTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (uiState.settings.liquidGlassEnabled) tokens.onAccentHighlight else SettingsTextPrimary,
                    )
                    Text(
                      text = strings.settingsLiquidGlassSub,
                      style = MaterialTheme.typography.bodySmall,
                      color = if (uiState.settings.liquidGlassEnabled) tokens.onAccentHighlight.copy(alpha = 0.88f) else SettingsTextSecondary,
                    )
                  }
                }
                Switch(
                  checked = uiState.settings.liquidGlassEnabled,
                  onCheckedChange = { enabled ->
                    onSaveLiquidGlassEnabled(enabled)
                    onShowFeedback(strings.settingsSavedSuccess)
                  },
                  colors = darkSwitchColors(),
                  modifier = Modifier.testTag("toggle_liquid_glass"),
                )
              }

              AnimatedVisibility(
                visible = isGlassPanelExpanded,
                enter = fadeIn(tween(180)) + expandVertically(AuroraMotion.cardSpring()),
                exit = fadeOut(tween(140)) + shrinkVertically(AuroraMotion.cardSpring()),
              ) {
                Column(
                  modifier =
                    Modifier.fillMaxWidth()
                      .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  HorizontalDivider(color = SettingsBorderSubtle)

                  // Header + Reset Button
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = strings.settingsGlassTransparencyTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.settings.liquidGlassEnabled) tokens.onAccentHighlight else SettingsTextPrimary,
                      )
                      Text(
                        text = strings.settingsGlassTransparencySub,
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          if (uiState.settings.liquidGlassEnabled) {
                            tokens.onAccentHighlight.copy(alpha = 0.85f)
                          } else {
                            SettingsTextSecondary
                          },
                      )
                    }

                    TextButton(
                      onClick = {
                        onResetGlassTransparencyLevels()
                        onShowFeedback(strings.settingsSavedSuccess)
                      },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.heightIn(min = 40.dp).testTag("reset_glass_transparency_button"),
                    ) {
                      Icon(
                        imageVector = LucideIcons.RefreshCw,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(14.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text(
                        text = strings.settingsGlassResetBtn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentPrimary,
                      )
                    }
                  }

                  // 5 Per-Theme Selector Tabs
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    listOf(
                      Triple(LiquidGlassTransparencyLevels.KEY_DEFAULT, AppThemeId.DEFAULT, "Default"),
                      Triple(LiquidGlassTransparencyLevels.KEY_IOS_AURORA, AppThemeId.IOS_AURORA, "iOS Aurora"),
                      Triple(LiquidGlassTransparencyLevels.KEY_INDUSTRIAL_COMMAND, AppThemeId.INDUSTRIAL_COMMAND, "Industrial"),
                      Triple(LiquidGlassTransparencyLevels.KEY_PASTEL_DREAM, AppThemeId.PASTEL_DREAM, "Pastel"),
                      Triple(LiquidGlassTransparencyLevels.KEY_OBSIDIAN_YELLOW_GLASS, AppThemeId.OBSIDIAN_YELLOW_GLASS, "Obsidian"),
                    ).forEach { (themeKey, swatchThemeId, shortLabel) ->
                      val isTabSelected = selectedGlassThemeKey == themeKey
                      val tabLevelPct = (glassLevels.levelForKey(themeKey) * 100f).roundToInt().coerceIn(0, 100)
                      val swatches = remember(swatchThemeId) { themeIdSwatches(swatchThemeId) }
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isTabSelected) tokens.chipSelectedBg else tokens.cardBg,
                        border =
                          BorderStroke(
                            width = if (isTabSelected) 1.4.dp else 1.dp,
                            color = if (isTabSelected) tokens.chipSelectedBorder else SettingsBorderSubtle,
                          ),
                        modifier =
                          Modifier.clip(RoundedCornerShape(999.dp))
                            .clickable { selectedGlassThemeKey = themeKey }
                            .testTag("glass_theme_tab_${themeKey.lowercase()}"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Box(
                            modifier =
                              Modifier.size(9.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(swatches)),
                          )
                          Text(
                            text = "$shortLabel $tabLevelPct%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTabSelected) tokens.chipSelectedFg else SettingsTextPrimary,
                            maxLines = 1,
                          )
                        }
                      }
                    }
                  }

                  // Mini Live Glass Preview Strip over Theme Gradient & Orbs
                  val previewSwatches = remember(selectedGlassThemeId) { themeIdSwatches(selectedGlassThemeId) }
                  val previewOverlayAlpha =
                    if (selectedGlassThemeId == AppThemeId.PASTEL_DREAM) {
                      (0.88f - currentGlassLevel * 0.48f).coerceIn(0.40f, 0.88f)
                    } else {
                      (0.88f - currentGlassLevel * 0.52f).coerceIn(0.36f, 0.88f)
                    }
                  val previewGlassBase =
                    if (selectedGlassThemeId == AppThemeId.PASTEL_DREAM) {
                      Color(0xFFFDFBFF).copy(alpha = previewOverlayAlpha)
                    } else if (selectedGlassThemeId == AppThemeId.INDUSTRIAL_COMMAND && isDark) {
                      Color(0xFF151C25).copy(alpha = previewOverlayAlpha)
                    } else if (selectedGlassThemeId == AppThemeId.OBSIDIAN_YELLOW_GLASS && isDark) {
                      Color(0xFF141414).copy(alpha = previewOverlayAlpha)
                    } else if (isDark) {
                      Color(0xFF141D32).copy(alpha = previewOverlayAlpha)
                    } else {
                      Color(0xFFFFFFFF).copy(alpha = previewOverlayAlpha)
                    }
                  val previewTextColor =
                    ContrastProtection.pickBestForeground(
                      surface = previewGlassBase,
                      canvasBg = tokens.mainCanvasBg,
                    )
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(previewSwatches))
                        .border(1.dp, tokens.borderStrong, RoundedCornerShape(12.dp))
                        .testTag("glass_transparency_preview_strip"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(
                      modifier =
                        Modifier.align(Alignment.CenterStart)
                          .offset(x = 18.dp)
                          .size(40.dp)
                          .clip(CircleShape)
                          .background(previewSwatches.last().copy(alpha = 0.85f)),
                    )
                    Box(
                      modifier =
                        Modifier.align(Alignment.CenterEnd)
                          .offset(x = (-22).dp)
                          .size(34.dp)
                          .clip(CircleShape)
                          .background(previewSwatches.first().copy(alpha = 0.85f)),
                    )
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .padding(horizontal = 8.dp, vertical = 6.dp)
                          .clip(RoundedCornerShape(9.dp))
                          .background(previewGlassBase)
                          .border(
                            1.dp,
                            Color.White.copy(alpha = 0.35f + currentGlassLevel * 0.35f),
                            RoundedCornerShape(9.dp),
                          )
                          .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text =
                            when (selectedGlassThemeId) {
                              AppThemeId.IOS_AURORA -> "iOS Aurora Glass"
                              AppThemeId.INDUSTRIAL_COMMAND -> "Industrial HUD Glass"
                              AppThemeId.PASTEL_DREAM -> "Pastel Frosted Glass"
                              AppThemeId.OBSIDIAN_YELLOW_GLASS -> "Obsidian Yellow Glass"
                              AppThemeId.DEFAULT -> "Default Liquid Glass"
                            },
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = previewTextColor,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                          shape = RoundedCornerShape(999.dp),
                          color = tokens.infoBg,
                          border = BorderStroke(1.dp, tokens.infoBorder),
                        ) {
                          Text(
                            text = "$currentGlassPercent%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold,
                            color = tokens.infoFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                  }

                  // Slider + Value Badge
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = strings.settingsGlassPresetFrosted,
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (uiState.settings.liquidGlassEnabled) {
                          tokens.onAccentHighlight.copy(alpha = 0.85f)
                        } else {
                          SettingsTextSecondary
                        },
                    )
                    Slider(
                      value = currentGlassLevel,
                      onValueChange = { newVal ->
                        if (!uiState.settings.liquidGlassEnabled) {
                          onSaveLiquidGlassEnabled(true)
                        }
                        onSaveGlassTransparencyForTheme(selectedGlassThemeKey, newVal.coerceIn(0f, 1f))
                      },
                      valueRange = 0f..1f,
                      colors =
                        SliderDefaults.colors(
                          thumbColor = tokens.accentPrimary,
                          activeTrackColor = tokens.accentPrimary,
                          inactiveTrackColor = tokens.borderStrong,
                        ),
                      modifier = Modifier.weight(1f).testTag("glass_transparency_slider"),
                    )
                    Text(
                      text = strings.settingsGlassPresetCrystal,
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (uiState.settings.liquidGlassEnabled) {
                          tokens.onAccentHighlight.copy(alpha = 0.85f)
                        } else {
                          SettingsTextSecondary
                        },
                    )
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = tokens.accentHighlightBg,
                      border = BorderStroke(1.dp, tokens.accentPrimary),
                    ) {
                      Text(
                        text = "$currentGlassPercent%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.onAccentHighlight,
                        modifier =
                          Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("glass_transparency_value"),
                      )
                    }
                  }

                  // 3 Quick Presets: Frosted (20%), Balanced (50%), Crystal (85%)
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    listOf(
                      Triple(0.20f, "${strings.settingsGlassPresetFrosted} 20%", "glass_preset_frosted"),
                      Triple(0.50f, "${strings.settingsGlassPresetBalanced} 50%", "glass_preset_balanced"),
                      Triple(0.85f, "${strings.settingsGlassPresetCrystal} 85%", "glass_preset_crystal"),
                    ).forEach { (presetValue, presetLabel, tag) ->
                      val isPresetSelected = kotlin.math.abs(currentGlassLevel - presetValue) < 0.03f
                      FilterChip(
                        selected = isPresetSelected,
                        onClick = {
                          if (!uiState.settings.liquidGlassEnabled) {
                            onSaveLiquidGlassEnabled(true)
                          }
                          onSaveGlassTransparencyForTheme(selectedGlassThemeKey, presetValue)
                          onShowFeedback(strings.settingsSavedSuccess)
                        },
                        label = {
                          Text(
                            text = presetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        },
                        colors = darkFilterChipColors(),
                        border = darkFilterChipBorder(isPresetSelected),
                        modifier = Modifier.weight(1f).testTag(tag),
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

    // 1.2 Home Screen Hero Card Style Selector (Standard vs Smart Shift Control)
    item {
      val currentCardStyle = uiState.settings.homeHeroCardStyle
      SettingsSurfaceCard(modifier = Modifier.testTag("home_card_style_selector_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              tint = tokens.accentPrimary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (isEn) "Home Shift Card Style" else "Kartu Tampilan Beranda",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }

          Text(
            text =
              if (isEn) "Choose how today's shift summary card looks on your Home screen."
              else "Pilih tampilan kartu informasi shift hari ini pada halaman Beranda.",
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )

          listOf(
            Triple(
              HomeHeroCardStyle.STANDARD,
              if (isEn) "Standard Card" else "Kartu Standar",
              if (isEn) "Follows your active theme colors with clean shift hours & status."
              else "Mengikuti warna tema aktif dengan tampilan ringkas jam kerja & status.",
            ),
            Triple(
              HomeHeroCardStyle.SMART_SHIFT_CONTROL,
              "Smart Shift Control",
              if (isEn) "Futuristic industrial HUD with live circular timer, shift progress bar, & payday countdown."
              else "Dashboard industrial futuristik dengan timer melingkar real-time, progres bar, & hitung mundur gajian.",
            ),
          ).forEach { (styleOption, label, desc) ->
            val selected = currentCardStyle == styleOption
            val isHudOption = styleOption == HomeHeroCardStyle.SMART_SHIFT_CONTROL
            val tag =
              if (isHudOption) "home_card_style_smart_shift_control"
              else "home_card_style_standard"
            Surface(
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              color =
                when {
                  selected && isHudOption -> Color(0xFF071B22)
                  selected -> tokens.accentHighlightBg
                  else -> SettingsInnerBg
                },
              border =
                BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color =
                    when {
                      selected && isHudOption -> Color(0xFF00FFA3)
                      selected -> tokens.accentPrimary
                      else -> SettingsBorderSubtle
                    },
                ),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(tokens.smallCornerDp.dp))
                  .clickable {
                    onSaveHomeHeroCardStyle(styleOption)
                    onShowFeedback(strings.settingsSavedSuccess)
                  }
                  .testTag(tag),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        if (isHudOption) {
                          Brush.linearGradient(
                            listOf(Color(0xFF00FFA3), Color(0xFF22D3EE), Color(0xFFF59E0B))
                          )
                        } else {
                          Brush.linearGradient(listOf(tokens.accentPrimary, tokens.accentSecondary))
                        }
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector =
                      if (isHudOption) LucideIcons.Clock else LucideIcons.CalendarCheck,
                    contentDescription = null,
                    tint = Color(0xFF051116),
                    modifier = Modifier.size(19.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color =
                        when {
                          selected && isHudOption -> Color(0xFFF4FAFC)
                          selected -> tokens.onAccentHighlight
                          else -> SettingsTextPrimary
                        },
                    )
                    if (isHudOption) {
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF00FFA3).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color(0xFF00FFA3).copy(alpha = 0.7f)),
                      ) {
                        Text(
                          text = "HUD",
                          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                          fontWeight = FontWeight.ExtraBold,
                          color = if (selected && isHudOption) Color(0xFF00FFA3) else tokens.accentPrimary,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                      }
                    }
                  }
                  Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      when {
                        selected && isHudOption -> Color(0xFFA3C2CC)
                        selected -> tokens.onAccentHighlight.copy(alpha = 0.88f)
                        else -> SettingsTextSecondary
                      },
                  )
                }
                RadioButton(
                  selected = selected,
                  onClick = null,
                  colors = darkRadioColors(),
                )
              }
            }
          }
        }
      }
    }

    // 1.5 Premium iOS Aurora Theme Card (12h Trial / 10 Coins Unlock / Owner Unlimited)
    item {
      LimitedPremiumThemeCard(
        themeId = AppThemeId.IOS_AURORA,
        title = strings.settingsIosAuroraTitle,
        subtitle = strings.settingsIosAuroraSub,
        detailNote = null,
        access = auroraAccess,
        isSelected = auroraAccess.isEffectivelyActive && activeThemeId == AppThemeId.IOS_AURORA,
        accentBorderFallback = AuroraPeriwinkle,
        iconGradient = listOf(Color(0xFF0A84FF), Color(0xFF6366F1), Color(0xFF7C3AED)),
        iconVector = LucideIcons.Sparkles,
        testPrefix = "ios_aurora",
        toggleTag = "toggle_ios_aurora",
        trialHint = strings.settingsIosAuroraTrialHint,
        expiredHint = strings.settingsIosAuroraExpiredHint,
        unlockedHint =
          if (isEn) "Permanently unlocked for your account (Light & Dark Aurora ready)."
          else "Tema premium terbuka permanen untuk akun Anda (mendukung Light & Dark Aurora).",
        onToggle = { enable -> onTogglePremiumTheme(AppThemeId.IOS_AURORA, enable) },
        onUnlock = { onUnlockPremiumTheme(AppThemeId.IOS_AURORA, null) },
      )
    }

    // 1.6 Industrial Command Theme Card (12h Trial / 10 Coins Unlock / Owner Unlimited)
    item {
      val industrialSwatches = remember { themeIdSwatches(AppThemeId.INDUSTRIAL_COMMAND) }
      LimitedPremiumThemeCard(
        themeId = AppThemeId.INDUSTRIAL_COMMAND,
        title = strings.settingsIndustrialCommandTitle,
        subtitle = strings.settingsIndustrialCommandSub,
        detailNote = null,
        access = industrialAccess,
        isSelected = industrialAccess.isEffectivelyActive && activeThemeId == AppThemeId.INDUSTRIAL_COMMAND,
        accentBorderFallback = Color(0xFFFF8A24),
        iconGradient = listOf(industrialSwatches[0], industrialSwatches[2]),
        iconVector = LucideIcons.Palette,
        testPrefix = "industrial_command",
        toggleTag = "toggle_industrial_command",
        trialHint = strings.settingsPremiumTrialHint(strings.settingsIndustrialCommandTitle),
        expiredHint = strings.settingsPremiumExpiredHint(strings.settingsIndustrialCommandTitle),
        unlockedHint =
          if (isEn) "Permanently unlocked for your account (supports your Dark & Light choice)."
          else "Tema premium terbuka permanen untuk akun Anda (mengikuti pilihan Mode Gelap/Terang Anda).",
        onToggle = { enable -> onTogglePremiumTheme(AppThemeId.INDUSTRIAL_COMMAND, enable) },
        onUnlock = { onUnlockPremiumTheme(AppThemeId.INDUSTRIAL_COMMAND, null) },
      )
    }

    // 1.7 Pastel Dream Theme Card (12h Trial / 10 Coins Unlock / Owner Unlimited)
    item {
      val pastelSwatches = remember { themeIdSwatches(AppThemeId.PASTEL_DREAM) }
      LimitedPremiumThemeCard(
        themeId = AppThemeId.PASTEL_DREAM,
        title = strings.settingsPastelDreamTitle,
        subtitle = strings.settingsPastelDreamSub,
        detailNote = null,
        access = pastelAccess,
        isSelected = pastelAccess.isEffectivelyActive && activeThemeId == AppThemeId.PASTEL_DREAM,
        accentBorderFallback = pastelSwatches.first(),
        iconGradient = listOf(pastelSwatches[0], pastelSwatches[1], pastelSwatches[2]),
        iconVector = LucideIcons.Sparkles,
        testPrefix = "pastel_dream",
        toggleTag = "toggle_pastel_dream",
        trialHint = strings.settingsPremiumTrialHint(strings.settingsPastelDreamTitle),
        expiredHint = strings.settingsPremiumExpiredHint(strings.settingsPastelDreamTitle),
        unlockedHint =
          if (isEn) "Permanently unlocked for your account (supports your Dark & Light choice)."
          else "Tema premium terbuka permanen untuk akun Anda (mengikuti pilihan Mode Gelap/Terang Anda).",
        onToggle = { enable -> onTogglePremiumTheme(AppThemeId.PASTEL_DREAM, enable) },
        onUnlock = { onUnlockPremiumTheme(AppThemeId.PASTEL_DREAM, null) },
      )
    }

    // 1.8 Obsidian Yellow Glass Theme Card (12h Trial / 10 Coins Unlock / Owner Unlimited)
    item {
      val obsidianSwatches = remember { themeIdSwatches(AppThemeId.OBSIDIAN_YELLOW_GLASS) }
      LimitedPremiumThemeCard(
        themeId = AppThemeId.OBSIDIAN_YELLOW_GLASS,
        title = strings.settingsObsidianYellowTitle,
        subtitle = strings.settingsObsidianYellowSub,
        detailNote = null,
        access = obsidianAccess,
        isSelected = obsidianAccess.isEffectivelyActive && activeThemeId == AppThemeId.OBSIDIAN_YELLOW_GLASS,
        accentBorderFallback = Color(0xFFFFD700),
        iconGradient = listOf(obsidianSwatches[0], obsidianSwatches[1], obsidianSwatches[2]),
        iconVector = LucideIcons.Sparkles,
        testPrefix = "obsidian_yellow",
        toggleTag = "toggle_obsidian_yellow",
        trialHint = strings.settingsPremiumTrialHint(strings.settingsObsidianYellowTitle),
        expiredHint = strings.settingsPremiumExpiredHint(strings.settingsObsidianYellowTitle),
        unlockedHint =
          if (isEn) "Permanently unlocked for your account (supports your Dark & Light choice)."
          else "Tema premium terbuka permanen untuk akun Anda (mengikuti pilihan Mode Gelap/Terang Anda).",
        onToggle = { enable -> onTogglePremiumTheme(AppThemeId.OBSIDIAN_YELLOW_GLASS, enable) },
        onUnlock = { onUnlockPremiumTheme(AppThemeId.OBSIDIAN_YELLOW_GLASS, null) },
      )
    }

    // 1.8 Theme Preview Studio & Reset Default Actions
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("theme_studio_actions_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { showThemePreviewStudio = true },
              colors = darkPrimaryButtonColors(),
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("open_theme_preview_studio_button"),
            ) {
              Icon(
                imageVector = LucideIcons.Palette,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = strings.settingsThemePreviewStudioBtn,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            OutlinedButton(
              onClick = {
                onApplyThemePreset(AppThemePreset.DEFAULT, null)
                onShowFeedback(strings.settingsSavedSuccess)
              },
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, tokens.buttonSecondaryBorder),
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("reset_default_theme_button"),
            ) {
              Icon(
                imageVector = LucideIcons.RefreshCw,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = strings.settingsResetDefaultThemeBtn,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // 2. Text Scale (Small, Medium, Big)
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("settings_text_scale_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.settingsTextScaleTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TextScaleOption.entries.forEach { option ->
              val selected = uiState.settings.textScale == option
              FilterChip(
                selected = selected,
                onClick = {
                  onSaveTextScale(option)
                  onShowFeedback(strings.settingsSavedSuccess)
                },
                label = {
                  Text(
                    text = option.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.weight(1f).testTag("text_scale_${option.name.lowercase()}"),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(tokens.smallCornerDp.dp),
            color = SettingsInnerBg,
            border = BorderStroke(1.dp, SettingsBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.textScaleDisplay(uiState.settings.textScale),
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LimitedPremiumThemeCard(
  themeId: AppThemeId,
  title: String,
  subtitle: String,
  detailNote: String?,
  access: IosAuroraAccessState,
  isSelected: Boolean,
  accentBorderFallback: Color,
  iconGradient: List<Color>,
  iconVector: androidx.compose.ui.graphics.vector.ImageVector,
  testPrefix: String,
  toggleTag: String,
  trialHint: String,
  expiredHint: String,
  unlockedHint: String,
  onToggle: (Boolean) -> Unit,
  onUnlock: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current

  val badgeLabel: String
  val badgeBg: Color
  val badgeFg: Color
  val badgeBorder: Color
  when {
    access.isOwnerUnlimited -> {
      badgeLabel = strings.settingsIosAuroraOwnerBadge
      badgeBg = tokens.successBg
      badgeFg = tokens.successFg
      badgeBorder = tokens.successBorder
    }
    access.isPermanentlyUnlocked -> {
      badgeLabel = strings.settingsIosAuroraUnlockedBadge
      badgeBg = tokens.successBg
      badgeFg = tokens.successFg
      badgeBorder = tokens.successBorder
    }
    access.isTrialActive -> {
      badgeLabel = strings.settingsIosAuroraTrialBadge
      badgeBg = tokens.infoBg
      badgeFg = tokens.infoFg
      badgeBorder = tokens.infoBorder
    }
    access.isLocked -> {
      badgeLabel = strings.settingsIosAuroraLockedBadge
      badgeBg = tokens.warningBg
      badgeFg = tokens.warningFg
      badgeBorder = tokens.warningBorder
    }
    else -> {
      badgeLabel = strings.settingsIosAuroraTrialBadge
      badgeBg = tokens.infoBg
      badgeFg = tokens.infoFg
      badgeBorder = tokens.infoBorder
    }
  }

  val cardBorderTint =
    when {
      isSelected -> tokens.accentPrimary
      access.isLocked -> tokens.warningBorder
      else -> accentBorderFallback
    }

  SettingsSurfaceCard(
    borderColor = cardBorderTint.copy(alpha = if (isSelected) 0.85f else 0.50f),
    modifier =
      Modifier.animateContentSize(animationSpec = AuroraMotion.cardSpring())
        .testTag("${testPrefix}_theme_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AuroraSwatchesPreview(
        modifier = Modifier.fillMaxWidth().height(10.dp),
        themeId = themeId,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val iconInk = ContrastProtection.bestOnGradient(iconGradient)
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(13.dp))
              .background(Brush.linearGradient(colors = iconGradient))
              .border(1.dp, tokens.borderStrong, RoundedCornerShape(13.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (access.isLocked) Icons.Default.Lock else iconVector,
            contentDescription = null,
            tint = iconInk,
            modifier = Modifier.size(20.dp),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = SettingsTextPrimary,
              modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = badgeBg,
              border = BorderStroke(1.dp, badgeBorder),
              modifier = Modifier.testTag("${testPrefix}_status_badge"),
            ) {
              Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = badgeFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )
        }

        Switch(
          checked = isSelected,
          onCheckedChange = { enable ->
            if (access.isLocked && !access.isOwnerUnlimited) {
              onUnlock()
            } else {
              onToggle(enable)
            }
          },
          colors = darkSwitchColors(),
          modifier = Modifier.testTag(toggleTag),
        )
      }

      if (!detailNote.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          color = SettingsInnerBg,
          border = BorderStroke(1.dp, SettingsBorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = detailNote,
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(tokens.smallCornerDp.dp),
        color = SettingsInnerBg,
        border = BorderStroke(1.dp, badgeBorder.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          when {
            access.isOwnerUnlimited -> {
              Text(
                text = strings.settingsIosAuroraOwnerHint,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.successFg,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("${testPrefix}_owner_hint"),
              )
            }
            access.isPermanentlyUnlocked -> {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = tokens.successFg,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = unlockedHint,
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextPrimary,
                )
              }
            }
            access.isTrialActive -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (isEn) "Free trial active:" else "Sisa masa percobaan:",
                  style = MaterialTheme.typography.labelMedium,
                  color = SettingsTextSecondary,
                )
                Text(
                  text = IosAuroraTrialPolicy.formatRemaining(access.remainingTrialMillis, isEn),
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = tokens.infoFg,
                  modifier = Modifier.testTag("${testPrefix}_trial_countdown"),
                )
              }
              Text(
                text = trialHint,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
            access.isLocked -> {
              Text(
                text = expiredHint,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.warningFg,
                fontWeight = FontWeight.Medium,
              )
            }
            else -> {
              Text(
                text = trialHint,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }
        }
      }

      if (access.isLocked && !access.isOwnerUnlimited) {
        val unlockInteraction = remember { MutableInteractionSource() }
        Button(
          onClick = onUnlock,
          colors = darkPrimaryButtonColors(),
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 48.dp)
              .auroraPressScale(unlockInteraction)
              .testTag("unlock_${testPrefix}_button"),
          interactionSource = unlockInteraction,
        ) {
          Icon(
            imageVector = LucideIcons.Coins,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = strings.settingsIosAuroraUnlockBtn,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
internal fun LanguageSubmenuContent(
  currentLanguage: AppLanguage,
  onSaveLanguage: (AppLanguage) -> Unit,
  onShowFeedback: (String) -> Unit,
) {
  val strings = LocalAppStrings.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("settings_language_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = LucideIcons.Languages,
              contentDescription = null,
              tint = SettingsAccentEmerald,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.settingsLanguageTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppLanguage.entries.forEach { lang ->
              val selected = currentLanguage == lang
              FilterChip(
                selected = selected,
                onClick = {
                  onSaveLanguage(lang)
                  onShowFeedback(
                    if (lang == AppLanguage.ENGLISH) "Settings saved"
                    else "Pengaturan berhasil"
                  )
                },
                label = {
                  Text(
                    text = lang.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.weight(1f).testTag("language_${lang.name.lowercase()}"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun DataBackupSubmenuContent(
  uiState: CalendarUiState,
  onSyncNow: () -> Unit,
  onRequestSignOut: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onOpenMembership: (String?) -> Unit = {},
  isDeletingAccount: Boolean = false,
  onRequestDeleteAccount: () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("data_backup_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = LucideIcons.DatabaseBackup,
              contentDescription = null,
              tint = SettingsAccentCyan,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.settingsMenuBackupTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text = uiState.userEmail.ifBlank { strings.settingsGoogleConnectedTitle },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onSyncNow,
              colors = darkPrimaryButtonColors(),
              modifier = Modifier.weight(1f).testTag("sync_now_button"),
            ) {
              Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.settingsSyncNowBtn, maxLines = 1)
            }
            OutlinedButton(
              onClick = onRequestSignOut,
              border = BorderStroke(1.dp, SettingsDangerRed.copy(alpha = 0.55f)),
              modifier = Modifier.weight(1f).testTag("sign_out_button"),
            ) {
              Icon(
                LucideIcons.LogOut,
                contentDescription = null,
                tint = SettingsDangerRed,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(strings.settingsSignOutBtn, color = SettingsDangerRed, maxLines = 1)
            }
          }
        }
      }
    }

    item {
      SettingsSurfaceCard(
        modifier = Modifier.testTag("delete_account_section"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Delete,
              contentDescription = null,
              tint = SettingsDangerRed,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isEn) "Delete Account & Cloud Data" else "Hapus Akun & Semua Data",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsDangerRed,
              )
              Text(
                text =
                  if (isEn) {
                    "Permanently clear shift schedules, attendance logs, overtime, allowances, and reminders from Cloud Firestore and this device."
                  } else {
                    "Hapus permanen jadwal shift, catatan kehadiran, lembur, tunjangan, dan pengingat dari Cloud Firestore serta perangkat ini."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }

          OutlinedButton(
            onClick = onRequestDeleteAccount,
            enabled = !isDeletingAccount,
            border = BorderStroke(1.dp, SettingsDangerRed.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("delete_account_button"),
          ) {
            if (isDeletingAccount) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = SettingsDangerRed,
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (isEn) "Deleting account data..." else "Menghapus data akun...",
                color = SettingsDangerRed,
                maxLines = 1,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = null,
                tint = SettingsDangerRed,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (isEn) "Delete Account & Data" else "Hapus Akun & Data",
                color = SettingsDangerRed,
                fontWeight = FontWeight.SemiBold,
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
internal fun AboutSubmenuContent(
  appVersionName: String = BuildConfig.VERSION_NAME,
  @Suppress("UNUSED_PARAMETER") onOpenMembership: (String?) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val tokens = LocalThemeTokens.current
  val themeId = tokens.themeId
  val isDark = tokens.isDark
  val resolvedVersion = appVersionName.trim().ifBlank { BuildConfig.VERSION_NAME }
  val sloganGradient =
    remember(themeId, isDark) {
      when (themeId) {
        AppThemeId.INDUSTRIAL_COMMAND ->
          Brush.linearGradient(
            colors =
              if (isDark) listOf(Color(0xFFFF8A24), Color(0xFFF5B942), Color(0xFFE5A04A))
              else listOf(Color(0xFF9A3412), Color(0xFFC2410C), Color(0xFF1E293B))
          )
        AppThemeId.PASTEL_DREAM ->
          Brush.linearGradient(
            colors =
              if (isDark) listOf(Color(0xFFB9A7F5), Color(0xFFA9D9F4), Color(0xFFF4BDD4))
              else listOf(Color(0xFF4C3A9E), Color(0xFF2875A6), Color(0xFF9D174D))
          )
        AppThemeId.IOS_AURORA ->
          Brush.linearGradient(
            colors =
              if (isDark) listOf(AuroraSkyBlue, AuroraPeriwinkle, AuroraSoftViolet, AuroraPeach)
              else listOf(Color(0xFF0369A1), Color(0xFF4338CA), Color(0xFF6D28D9))
          )
        AppThemeId.OBSIDIAN_YELLOW_GLASS ->
          Brush.linearGradient(
            colors =
              if (isDark) listOf(Color(0xFFFFD700), Color(0xFFFFEA70), Color(0xFFFFC107))
              else listOf(Color(0xFF8A5D00), Color(0xFFB47800), Color(0xFF141414))
          )
        AppThemeId.DEFAULT ->
          Brush.linearGradient(
            colors =
              if (isDark) listOf(Color(0xFF34D399), Color(0xFF22D3EE), Color(0xFF60A5FA), Color(0xFFA78BFA))
              else listOf(Color(0xFF047857), Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF7C3AED))
          )
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard(modifier = Modifier.testTag("about_supershift_card")) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.supershift_launcher_icon),
              contentDescription = "Logo SuperShift",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(52.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .border(1.dp, SettingsAccentEmerald.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "SuperShift",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = SettingsTextPrimary,
              )
              Text(
                text = strings.authTagline,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsAccentCyan,
              )
            }
          }

          HorizontalDivider(color = SettingsBorderSubtle)

          AboutInfoRow(
            label = strings.settingsAboutVersionLabel,
            value = "v$resolvedVersion",
          )
          AboutInfoRow(
            label = "Developer",
            value = strings.settingsAboutDevByQ,
          )

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SettingsInnerBg,
            border = BorderStroke(1.dp, SettingsBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = strings.settingsAboutDescription,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = SettingsTextSecondary,
              )
              HorizontalDivider(color = SettingsBorderSubtle)
              Text(
                text = strings.settingsAboutSlogan,
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    brush = sloganGradient,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 21.sp,
                    letterSpacing = 0.2.sp,
                  ),
                modifier = Modifier.testTag("about_slogan_text"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AboutInfoRow(
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = SettingsTextSecondary,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
      fontWeight = FontWeight.Bold,
      color = SettingsTextPrimary,
    )
  }
}

@Composable
private fun ShiftTimeRangeRow(
  label: String,
  startMinutes: Int,
  endMinutes: Int,
  accentBg: Color,
  accentFg: Color,
  startBtnPrefix: String,
  endBtnPrefix: String,
  durationPrefix: String,
  onPickStart: () -> Unit,
  onPickEnd: () -> Unit,
) {
  val raw = if (endMinutes > startMinutes) endMinutes - startMinutes else (endMinutes + 1440) - startMinutes
  val crossNote = if (endMinutes <= startMinutes) " (+1h)" else ""
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SettingsInnerBg,
    border = BorderStroke(1.dp, SettingsBorderSubtle),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(shape = RoundedCornerShape(8.dp), color = accentBg) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accentFg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = "$durationPrefix: ${formatDurationMinutes(raw)}$crossNote",
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
          color = SettingsTextSecondary,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onPickStart,
          colors = darkSecondaryButtonColors(),
          border = BorderStroke(1.dp, SettingsBorderSubtle),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "$startBtnPrefix: ${formatMinutesAsClock(startMinutes)}",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = SettingsTextPrimary,
            maxLines = 1,
          )
        }
        OutlinedButton(
          onClick = onPickEnd,
          colors = darkSecondaryButtonColors(),
          border = BorderStroke(1.dp, SettingsBorderSubtle),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "$endBtnPrefix: ${formatMinutesAsClock(endMinutes)}",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = SettingsTextPrimary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun DeductionToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  tag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = SettingsTextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = SettingsTextSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = darkSwitchColors(),
      modifier = Modifier.testTag(tag),
    )
  }
}

@Composable
internal fun AllowanceEditorDialog(
  initial: AllowanceEntity?,
  onSave: (Long, String, Long, AllowancePaymentType) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  var name by remember { mutableStateOf(initial?.name.orEmpty()) }
  var amountText by remember { mutableStateOf(initial?.amount?.toString().orEmpty()) }
  var paymentType by remember {
    mutableStateOf(
      initial?.let { AllowancePaymentType.fromNameOrDefault(it.paymentType) }
        ?: AllowancePaymentType.PER_ATTENDANCE_DAY
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SettingsCardBg,
    titleContentColor = SettingsTextPrimary,
    textContentColor = SettingsTextPrimary,
    title = {
      Text(
        if (initial == null) {
          if (isEn) "Add Allowance" else "Tambah Tunjangan"
        } else {
          if (isEn) "Edit Allowance" else "Edit Tunjangan"
        }
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(if (isEn) "Allowance Name" else "Nama Tunjangan") },
          placeholder = { Text(if (isEn) "e.g. Meal / Shift Premium" else "Misal: Uang Makan / Premi Shift") },
          singleLine = true,
          colors = darkOutlinedFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("allowance_name_input"),
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
          label = { Text(if (isEn) "Amount (Rp)" else "Nominal (Rp)") },
          placeholder = { Text("50000") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          colors = darkOutlinedFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("allowance_amount_input"),
        )
        Text(
          text = if (isEn) "Payment Schedule:" else "Skema Pembayaran:",
          style = MaterialTheme.typography.labelLarge,
          color = SettingsTextPrimary,
        )
        AllowancePaymentType.entries.forEach { type ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { paymentType = type }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = paymentType == type,
              onClick = { paymentType = type },
              colors = darkRadioColors(),
              modifier = Modifier.testTag("allowance_type_${type.name.lowercase()}"),
            )
            Column {
              Text(
                text = strings.allowanceTypeLabel(type),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  when (type) {
                    AllowancePaymentType.MONTHLY_FIXED ->
                      if (isEn) "Full monthly, included in OT base"
                      else "Penuh tiap bulan & masuk dasar OT"
                    AllowancePaymentType.PER_ATTENDANCE_DAY ->
                      if (isEn) "Multiplied per confirmed attendance day"
                      else "Dikalikan per hari hadir (Makan/Transport)"
                    AllowancePaymentType.SHIFT_PREMIUM ->
                      if (isEn) "Paid per confirmed Afternoon/Night shift"
                      else "Dibayar per hadir Shift Sore/Malam"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedAmount = amountText.toLongOrNull() ?: 0L
          if (name.isNotBlank() && parsedAmount > 0L) {
            onSave(initial?.id ?: 0L, name.trim(), parsedAmount, paymentType)
          }
        },
        enabled = name.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
        colors = darkPrimaryButtonColors(),
        modifier = Modifier.testTag("save_allowance_dialog_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel, color = SettingsTextSecondary)
      }
    },
  )
}

private fun sanitizeDecimalInput(raw: String): String {
  val sb = StringBuilder()
  var hasDot = false
  for (ch in raw.replace(',', '.')) {
    if (ch.isDigit()) {
      sb.append(ch)
    } else if (ch == '.' && !hasDot) {
      hasDot = true
      if (sb.isEmpty()) sb.append('0')
      sb.append('.')
    }
  }
  return sb.toString().take(6)
}
