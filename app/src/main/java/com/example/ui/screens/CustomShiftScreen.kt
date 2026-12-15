package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.CustomShiftGradientPreset
import com.example.data.model.CustomShiftLimits
import com.example.data.model.CustomShiftScheduleSlot
import com.example.data.model.CustomShiftTimeCategory
import com.example.data.model.ShiftDate
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.ui.components.ShiftDatePickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.rememberAuroraBorderStroke
import com.example.ui.viewmodel.CalendarUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomShiftScreen(
  uiState: CalendarUiState,
  onNavigateBack: () -> Unit,
  onSavePattern: (
    id: String?,
    name: String,
    schedules: List<CustomShiftScheduleSlot>,
    cycleCount: Int,
    startDate: ShiftDate,
    applyToCalendar: Boolean,
    onResult: (Result<UserCustomShiftPattern>) -> Unit,
  ) -> Unit,
  onApplyPattern: (patternId: String, onResult: (Result<UserCustomShiftPattern>) -> Unit) -> Unit,
  onDeactivatePattern: (patternId: String) -> Unit,
  onDuplicatePattern: (patternId: String) -> Unit,
  onDeletePattern: (patternId: String) -> Unit,
  onDisableCustomShiftMode: () -> Unit,
  onShowFeedback: (String) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isDark = LocalIsDarkTheme.current

  val patterns = uiState.userCustomShiftPatterns
  val activeCount = patterns.count { it.isApplied }

  var isFormVisible by rememberSaveable { mutableStateOf(patterns.isEmpty()) }
  var editingPattern by remember { mutableStateOf<UserCustomShiftPattern?>(null) }
  var pendingDeletePattern by remember { mutableStateOf<UserCustomShiftPattern?>(null) }
  var listErrorMessage by remember { mutableStateOf<String?>(null) }

  BackHandler {
    if (isFormVisible && patterns.isNotEmpty()) {
      isFormVisible = false
      editingPattern = null
    } else {
      onNavigateBack()
    }
  }

  val tokens = LocalThemeTokens.current

  pendingDeletePattern?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeletePattern = null },
      containerColor = tokens.modalBg,
      titleContentColor = tokens.textPrimary,
      textContentColor = tokens.textSecondary,
      title = {
        Text(
          text = if (isEn) "Delete Custom Shift?" else "Hapus Pola Custom Shift?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            if (isEn) {
              "Pattern \"${target.name}\" will be permanently deleted from your device and cloud account."
            } else {
              "Pola \"${target.name}\" akan dihapus permanen dari perangkat dan akun Anda."
            },
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeletePattern(target.id)
            pendingDeletePattern = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.dangerSolidBg, contentColor = tokens.onDangerSolid),
          modifier = Modifier.testTag("confirm_delete_custom_shift_button"),
        ) {
          Text(strings.customShiftDeleteBtn, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeletePattern = null }) {
          Text(strings.cancel, color = tokens.textSecondary)
        }
      },
    )
  }

  Box(modifier = Modifier.fillMaxSize()) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    Column(modifier = Modifier.fillMaxSize()) {
      // Top Header Bar
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        IconButton(
          onClick = {
            if (isFormVisible && patterns.isNotEmpty()) {
              isFormVisible = false
              editingPattern = null
            } else {
              onNavigateBack()
            }
          },
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(SettingsCardBg)
              .then(
                if (tokens.prefersGlassSurface) Modifier.border(rememberAuroraBorderStroke(), CircleShape)
                else Modifier.border(1.dp, SettingsBorderSubtle, CircleShape)
              )
              .testTag("custom_shift_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (isEn) "Back" else "Kembali",
            tint = SettingsTextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (isFormVisible) {
                if (editingPattern != null) {
                  if (isEn) "Edit Custom Shift" else "Edit Custom Shift"
                } else {
                  strings.customShiftCreateBtn
                }
              } else {
                strings.customShiftTitle
              },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = strings.customShiftSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (activeCount > 0) SettingsAccentEmerald.copy(alpha = if (isDark) 0.22f else 0.14f)
            else SettingsInnerBg,
          border =
            BorderStroke(
              1.dp,
              if (activeCount > 0) SettingsAccentEmerald.copy(alpha = 0.6f) else SettingsBorderSubtle,
            ),
          modifier = Modifier.testTag("custom_shift_active_count_pill"),
        ) {
          Text(
            text = "$activeCount/${CustomShiftLimits.MAX_ACTIVE_PATTERNS} ${if (isEn) "Active" else "Aktif"}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = FontWeight.Bold,
            color = if (activeCount > 0) SettingsAccentEmerald else SettingsTextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
      HorizontalDivider(color = SettingsBorderSubtle)

      if (isFormVisible) {
        CustomShiftFormContent(
          initial = editingPattern,
          isEn = isEn,
          onSave = { id, name, schedules, cycleCount, startDate, applyToCalendar, onErr ->
            onSavePattern(id, name, schedules, cycleCount, startDate, applyToCalendar) { res ->
              if (res.isSuccess) {
                isFormVisible = false
                editingPattern = null
                onShowFeedback(
                  if (applyToCalendar) strings.settingsSavedSuccess
                  else if (isEn) "Pattern saved" else "Pola disimpan",
                )
              } else {
                onErr(
                  res.exceptionOrNull()?.localizedMessage
                    ?: if (isEn) "Failed to save custom shift." else "Gagal menyimpan Custom Shift.",
                )
              }
            }
          },
          onCancel = {
            if (patterns.isNotEmpty()) {
              isFormVisible = false
              editingPattern = null
            } else {
              onNavigateBack()
            }
          },
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("custom_shift_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (uiState.settings.useCustomShiftMode) {
            item {
              SettingsSurfaceCard(
                borderColor = SettingsAccentEmerald.copy(alpha = 0.55f),
                modifier = Modifier.testTag("custom_shift_active_mode_banner"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = SettingsAccentEmerald,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text =
                        if (isEn) {
                          "Custom Shift mode is active ($activeCount/${CustomShiftLimits.MAX_ACTIVE_PATTERNS} applied). Regular 4-2 / 6-2 / 5-2 shifts are paused."
                        } else {
                          "Mode Custom Shift aktif ($activeCount/${CustomShiftLimits.MAX_ACTIVE_PATTERNS} diterapkan). Shift reguler (4-2 / 6-2 / 5-2) dinonaktifkan sementara."
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = SettingsTextPrimary,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  OutlinedButton(
                    onClick = {
                      onDisableCustomShiftMode()
                      onShowFeedback(strings.settingsSavedSuccess)
                    },
                    colors = darkSecondaryButtonColors(),
                    border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("custom_shift_disable_mode_button"),
                  ) {
                    Text(strings.customShiftBackRegularBtn)
                  }
                }
              }
            }
          }

          if (!listErrorMessage.isNullOrBlank()) {
            item {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("custom_shift_list_error"),
              ) {
                Text(
                  text = listErrorMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }
          }

          item {
            Button(
              onClick = {
                listErrorMessage = null
                editingPattern = null
                isFormVisible = true
              },
              colors = darkPrimaryButtonColors(),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("custom_shift_create_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(strings.customShiftCreateBtn, fontWeight = FontWeight.Bold)
            }
          }

          if (patterns.isEmpty()) {
            item {
              SettingsSurfaceCard(modifier = Modifier.testTag("custom_shift_empty_state")) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = SettingsAccentCyan,
                    modifier = Modifier.size(34.dp),
                  )
                  Text(
                    text = if (isEn) "No Custom Shift patterns yet" else "Belum ada pola Custom Shift",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SettingsTextPrimary,
                  )
                  Text(
                    text =
                      if (isEn) {
                        "Create your own 2 to 6 schedule pattern with custom times, gradient colors, and 2–5 cycles."
                      } else {
                        "Buat pola 2 hingga 6 jadwal lengkap dengan jam kerja, warna gradasi kalender, dan siklus 2–5 kali."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsTextSecondary,
                  )
                }
              }
            }
          } else {
            itemsIndexed(patterns, key = { _, item -> item.id }) { _, pattern ->
              CustomShiftPatternCard(
                pattern = pattern,
                isEn = isEn,
                onEdit = {
                  listErrorMessage = null
                  editingPattern = pattern
                  isFormVisible = true
                },
                onDuplicate = {
                  listErrorMessage = null
                  onDuplicatePattern(pattern.id)
                },
                onDelete = {
                  listErrorMessage = null
                  pendingDeletePattern = pattern
                },
                onToggleApply = {
                  listErrorMessage = null
                  if (pattern.isApplied) {
                    onDeactivatePattern(pattern.id)
                  } else {
                    onApplyPattern(pattern.id) { res ->
                      if (res.isFailure) {
                        listErrorMessage =
                          res.exceptionOrNull()?.localizedMessage
                            ?: if (isEn) "Failed to apply pattern." else "Gagal menerapkan pola."
                      } else {
                        onShowFeedback(strings.settingsSavedSuccess)
                      }
                    }
                  }
                },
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
private fun CustomShiftPatternCard(
  pattern: UserCustomShiftPattern,
  isEn: Boolean,
  onEdit: () -> Unit,
  onDuplicate: () -> Unit,
  onDelete: () -> Unit,
  onToggleApply: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isDark = LocalIsDarkTheme.current

  SettingsSurfaceCard(
    borderColor =
      if (pattern.isApplied) SettingsAccentEmerald.copy(alpha = 0.7f) else SettingsBorderSubtle,
    modifier = Modifier.testTag("custom_shift_card_${pattern.id}"),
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
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = pattern.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
            ) {
              Text(
                text = "v${pattern.version}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = SettingsTextSecondary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(Modifier.height(3.dp))
          val cycleDesc =
            if (pattern.cycleCount <= 1) {
              if (isEn) "1x (No Cycle)" else "1x (Tanpa Siklus)"
            } else {
              "${pattern.cycleCount} ${if (isEn) "cycles" else "siklus"}"
            }
          Text(
            text =
              "${pattern.startDate.formatIndonesianShort()} – ${pattern.endDate.formatIndonesianShort()} • ${pattern.schedules.size} ${if (isEn) "slots" else "jadwal"} × $cycleDesc (${pattern.totalDays} ${if (isEn) "days" else "hari"})",
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )
        }

        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (pattern.isApplied) SettingsAccentEmerald.copy(alpha = if (isDark) 0.22f else 0.14f)
            else SettingsInnerBg,
          border =
            BorderStroke(
              1.dp,
              if (pattern.isApplied) SettingsAccentEmerald else SettingsBorderSubtle,
            ),
        ) {
          Text(
            text =
              if (pattern.isApplied) (if (isEn) "Applied" else "Aktif")
              else (if (isEn) "Draft" else "Tersimpan"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (pattern.isApplied) SettingsAccentEmerald else SettingsTextSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      // Schedule Gradient Pills Preview
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        pattern.schedules.forEachIndexed { idx, slot ->
          val stops = listOf(Color(slot.gradientPreset.startHex), Color(slot.gradientPreset.endHex))
          val grad = Brush.linearGradient(stops)
          val pillInk = ContrastProtection.bestOnGradient(stops)
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(grad)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = slot.timeCategory.code,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.ExtraBold,
                color = pillInk,
              )
              Text(
                text = "J${idx + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = pillInk.copy(alpha = 0.90f),
              )
            }
          }
        }
      }

      HorizontalDivider(color = SettingsBorderSubtle)

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Button(
          onClick = onToggleApply,
          colors =
            if (pattern.isApplied) {
              ButtonDefaults.buttonColors(
                containerColor = SettingsInnerBg,
                contentColor = SettingsTextPrimary,
              )
            } else {
              darkPrimaryButtonColors()
            },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("custom_shift_toggle_apply_${pattern.id}"),
        ) {
          Icon(
            imageVector =
              if (pattern.isApplied) Icons.Default.PauseCircleOutline else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(5.dp))
          Text(
            text =
              if (pattern.isApplied) strings.customShiftDeactivateBtn
              else strings.customShiftApplyBtn,
            style = MaterialTheme.typography.labelMedium,
          )
        }

        OutlinedButton(
          onClick = onEdit,
          colors = darkSecondaryButtonColors(),
          border = BorderStroke(1.dp, SettingsBorderSubtle),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("custom_shift_edit_${pattern.id}"),
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.customShiftEditBtn, style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
          onClick = onDuplicate,
          colors = darkSecondaryButtonColors(),
          border = BorderStroke(1.dp, SettingsBorderSubtle),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("custom_shift_duplicate_${pattern.id}"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.customShiftDuplicateBtn, style = MaterialTheme.typography.labelMedium)
        }

        TextButton(
          onClick = onDelete,
          modifier = Modifier.testTag("custom_shift_delete_${pattern.id}"),
        ) {
          Icon(
            Icons.Default.Delete,
            contentDescription = null,
            tint = SettingsDangerRed,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            strings.customShiftDeleteBtn,
            color = SettingsDangerRed,
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomShiftFormContent(
  initial: UserCustomShiftPattern?,
  isEn: Boolean,
  onSave: (
    id: String?,
    name: String,
    schedules: List<CustomShiftScheduleSlot>,
    cycleCount: Int,
    startDate: ShiftDate,
    applyToCalendar: Boolean,
    onError: (String) -> Unit,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val isDark = LocalIsDarkTheme.current

  var patternName by remember(initial?.id) {
    mutableStateOf(initial?.name ?: "")
  }
  var slots by remember(initial?.id) {
    mutableStateOf(
      initial?.schedules?.takeIf { it.size >= CustomShiftLimits.MIN_SLOTS }
        ?: defaultInitialCustomSlots()
    )
  }
  var expandedIndices by remember(initial?.id) {
    mutableStateOf(setOf(0))
  }
  var cycleCount by remember(initial?.id) {
    mutableIntStateOf(initial?.cycleCount?.coerceIn(1, 5) ?: 2)
  }
  var startDate by remember(initial?.id) {
    mutableStateOf(initial?.startDate ?: ShiftDate.today())
  }
  var showStartDatePicker by remember { mutableStateOf(false) }
  var errorMessage by remember(initial?.id) { mutableStateOf<String?>(null) }

  val totalDays = slots.size * cycleCount
  val previewEndDate = startDate.plusDays(totalDays - 1)

  if (showStartDatePicker) {
    ShiftDatePickerDialog(
      initialDate = startDate,
      title = strings.customShiftStartDateLabel,
      onDateSelected = { picked ->
        startDate = picked
        errorMessage = null
      },
      onDismiss = { showStartDatePicker = false },
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth().testTag("custom_shift_form_scroll"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 1. Pattern Name
      item {
        SettingsSurfaceCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = patternName,
              onValueChange = {
                patternName = it.take(60)
                errorMessage = null
              },
              label = { Text(strings.customShiftPatternNameLabel) },
              placeholder = {
                Text(if (isEn) "e.g. Project A Shift" else "Contoh: Pola Shift Tim A")
              },
              singleLine = true,
              colors = darkOutlinedFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("custom_shift_name_input"),
            )
          }
        }
      }

      // 2. Schedule Slots (Min 2, Max 6)
      itemsIndexed(slots, key = { idx, _ -> "slot_$idx" }) { idx, slot ->
        val slotNumber = idx + 1
        val isExpanded = idx in expandedIndices
        val canDelete = idx >= CustomShiftLimits.MIN_SLOTS

        CustomShiftSlotCard(
          slotNumber = slotNumber,
          slot = slot,
          isExpanded = isExpanded,
          canDelete = canDelete,
          isEn = isEn,
          onToggleExpand = {
            expandedIndices =
              if (isExpanded) expandedIndices - idx else expandedIndices + idx
          },
          onUpdateSlot = { updated ->
            slots =
              slots.mapIndexed { sIdx, existing ->
                if (sIdx == idx) updated.copy(orderIndex = sIdx + 1) else existing
              }
            errorMessage = null
          },
          onDeleteSlot = {
            if (slots.size > CustomShiftLimits.MIN_SLOTS && canDelete) {
              slots =
                slots.filterIndexed { sIdx, _ -> sIdx != idx }
                  .mapIndexed { newIdx, item -> item.copy(orderIndex = newIdx + 1) }
              expandedIndices =
                expandedIndices
                  .filter { it != idx }
                  .map { if (it > idx) it - 1 else it }
                  .toSet()
              errorMessage = null
            }
          },
          onPickStartTime = {
            TimePickerDialog(
              context,
              { _, h, m ->
                val newStart = h * 60 + m
                slots =
                  slots.mapIndexed { sIdx, existing ->
                    if (sIdx == idx) existing.copy(startMinutes = newStart) else existing
                  }
              },
              slot.startMinutes / 60,
              slot.startMinutes % 60,
              true,
            ).show()
          },
          onPickEndTime = {
            TimePickerDialog(
              context,
              { _, h, m ->
                val newEnd = h * 60 + m
                slots =
                  slots.mapIndexed { sIdx, existing ->
                    if (sIdx == idx) existing.copy(endMinutes = newEnd) else existing
                  }
              },
              slot.endMinutes / 60,
              slot.endMinutes % 60,
              true,
            ).show()
          },
        )
      }

      // 3. Adaptive Add Schedule Button (up to 6 schedules)
      item {
        if (slots.size < CustomShiftLimits.MAX_SLOTS) {
          val nextNumber = slots.size + 1
          OutlinedButton(
            onClick = {
              val nextIdx = slots.size
              val defaultCategory =
                when (nextIdx) {
                  2 -> CustomShiftTimeCategory.MALAM
                  3 -> CustomShiftTimeCategory.OFF
                  else -> CustomShiftTimeCategory.PAGI
                }
              val newSlot =
                CustomShiftScheduleSlot(
                  orderIndex = nextNumber,
                  timeCategory = defaultCategory,
                  startMinutes = defaultCategory.defaultStartMinutes,
                  endMinutes = defaultCategory.defaultEndMinutes,
                  gradientPreset = CustomShiftGradientPreset.defaultForCategory(defaultCategory),
                )
              slots = slots + newSlot
              expandedIndices = expandedIndices + nextIdx
              errorMessage = null
            },
            colors = darkSecondaryButtonColors(),
            border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.6f)),
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .testTag("custom_shift_add_slot_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = "${strings.customShiftAddSlotPrefix} $nextNumber",
              fontWeight = FontWeight.Bold,
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SettingsInnerBg,
            border = BorderStroke(1.dp, SettingsBorderSubtle),
            modifier = Modifier.fillMaxWidth().testTag("custom_shift_max_slots_note"),
          ) {
            Text(
              text =
                if (isEn) "Maximum of ${CustomShiftLimits.MAX_SLOTS} schedules per pattern reached."
                else "Maksimal ${CustomShiftLimits.MAX_SLOTS} jadwal per pola telah tercapai.",
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      // 4. Cycle Count (2, 3, 4, 5) + Start Date
      item {
        SettingsSurfaceCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = null,
                tint = SettingsAccentCyan,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.customShiftCycleLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
            }

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CustomShiftLimits.VALID_CYCLES.forEach { cycle ->
                val selected = cycleCount == cycle
                val cycleLabel =
                  if (cycle == 1) {
                    if (isEn) "1x (No Cycle)" else "1x (Tanpa Siklus)"
                  } else {
                    "${cycle}x"
                  }
                FilterChip(
                  selected = selected,
                  onClick = {
                    cycleCount = cycle
                    errorMessage = null
                  },
                  label = {
                    Text(
                      text = cycleLabel,
                      fontWeight = FontWeight.Bold,
                    )
                  },
                  colors = darkFilterChipColors(),
                  border = darkFilterChipBorder(selected),
                  modifier = Modifier.testTag("custom_shift_cycle_$cycle"),
                )
              }
            }

            HorizontalDivider(color = SettingsBorderSubtle)

            OutlinedButton(
              onClick = { showStartDatePicker = true },
              colors = darkSecondaryButtonColors(),
              border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.55f)),
              modifier =
                Modifier.fillMaxWidth()
                  .height(48.dp)
                  .testTag("custom_shift_start_date_button"),
            ) {
              Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "${strings.customShiftStartDateLabel}: ${startDate.formatLong(strings.language)}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SettingsAccentEmerald.copy(alpha = if (isDark) 0.14f else 0.10f),
              border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth().testTag("custom_shift_range_preview"),
            ) {
              Text(
                text =
                  if (isEn) {
                    "Schedule range: ${startDate.formatIndonesianShort()} – ${previewEndDate.formatIndonesianShort()} ($totalDays days total)"
                  } else {
                    "Rentang kalender: ${startDate.formatIndonesianShort()} – ${previewEndDate.formatIndonesianShort()} (Total $totalDays hari)"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextPrimary,
                modifier = Modifier.padding(11.dp),
              )
            }
          }
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("custom_shift_error_banner"),
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }
    }

    // Bottom Sticky Save / Apply Action Bar
    Surface(
      color = SettingsCardBg,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, SettingsBorderSubtle),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            if (patternName.trim().isBlank()) {
              errorMessage =
                if (isEn) "Shift pattern name is required." else "Nama Pola Shift wajib diisi."
              return@OutlinedButton
            }
            onSave(
              initial?.id,
              patternName.trim(),
              slots,
              cycleCount,
              startDate,
              false,
            ) { err -> errorMessage = err }
          },
          colors = darkSecondaryButtonColors(),
          border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.6f)),
          modifier = Modifier.weight(1f).height(48.dp).testTag("custom_shift_save_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.customShiftSaveBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Button(
          onClick = {
            if (patternName.trim().isBlank()) {
              errorMessage =
                if (isEn) "Shift pattern name is required." else "Nama Pola Shift wajib diisi."
              return@Button
            }
            onSave(
              initial?.id,
              patternName.trim(),
              slots,
              cycleCount,
              startDate,
              true,
            ) { err -> errorMessage = err }
          },
          colors = darkPrimaryButtonColors(),
          modifier = Modifier.weight(1.25f).height(48.dp).testTag("custom_shift_apply_button"),
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            strings.customShiftApplyBtn,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomShiftSlotCard(
  slotNumber: Int,
  slot: CustomShiftScheduleSlot,
  isExpanded: Boolean,
  canDelete: Boolean,
  isEn: Boolean,
  onToggleExpand: () -> Unit,
  onUpdateSlot: (CustomShiftScheduleSlot) -> Unit,
  onDeleteSlot: () -> Unit,
  onPickStartTime: () -> Unit,
  onPickEndTime: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val slotStops = listOf(Color(slot.gradientPreset.startHex), Color(slot.gradientPreset.endHex))
  val gradientBrush = Brush.linearGradient(slotStops)
  val slotInk = ContrastProtection.bestOnGradient(slotStops)

  SettingsSurfaceCard(
    borderColor = Color(slot.gradientPreset.startHex).copy(alpha = 0.55f),
    modifier = Modifier.testTag("custom_shift_slot_card_$slotNumber"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Tappable Header
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 15.dp, vertical = 13.dp)
            .testTag("custom_shift_slot_header_$slotNumber"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(gradientBrush),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = slot.timeCategory.code,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = FontWeight.ExtraBold,
            color = slotInk,
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${if (isEn) "Schedule" else "Jadwal"} $slotNumber • ${slot.timeCategory.localizedLabel(isEn)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )
          Text(
            text = slot.formattedTimeRange(),
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )
        }

        Icon(
          imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = null,
          tint = SettingsTextSecondary,
        )
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(color = SettingsBorderSubtle)

          // 1. Time Category (Pagi, Sore, Malam, Off)
          Text(
            text = strings.customShiftTimeLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CustomShiftTimeCategory.entries.forEach { category ->
              val selected = slot.timeCategory == category
              FilterChip(
                selected = selected,
                onClick = {
                  val defaultPreset = CustomShiftGradientPreset.defaultForCategory(category)
                  onUpdateSlot(
                    slot.copy(
                      timeCategory = category,
                      startMinutes = category.defaultStartMinutes,
                      endMinutes = category.defaultEndMinutes,
                      gradientPreset = defaultPreset,
                    )
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(category.localizedLabel(isEn)) },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier =
                  Modifier.testTag("slot_${slotNumber}_time_${category.name.lowercase()}"),
              )
            }
          }

          // 2. Work Hours (only for working shifts)
          if (slot.isWorkDay) {
            Text(
              text = strings.customShiftWorkHoursLabel,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = SettingsTextPrimary,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                onClick = onPickStartTime,
                shape = RoundedCornerShape(12.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsBorderSubtle),
                modifier = Modifier.weight(1f).testTag("slot_${slotNumber}_start_time"),
              ) {
                Column(modifier = Modifier.padding(11.dp)) {
                  Text(
                    text = strings.customShiftStartHourLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsTextSecondary,
                  )
                  Spacer(Modifier.height(3.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Default.AccessTime,
                      contentDescription = null,
                      tint = SettingsAccentCyan,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = formatMinutesAsClock(slot.startMinutes),
                      style =
                        MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      color = SettingsTextPrimary,
                    )
                  }
                }
              }

              Surface(
                onClick = onPickEndTime,
                shape = RoundedCornerShape(12.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsBorderSubtle),
                modifier = Modifier.weight(1f).testTag("slot_${slotNumber}_end_time"),
              ) {
                Column(modifier = Modifier.padding(11.dp)) {
                  Text(
                    text =
                      if (slot.endMinutes <= slot.startMinutes) {
                        "${strings.customShiftEndHourLabel} (+1)"
                      } else {
                        strings.customShiftEndHourLabel
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsTextSecondary,
                  )
                  Spacer(Modifier.height(3.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Default.AccessTime,
                      contentDescription = null,
                      tint = SettingsAccentCyan,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = formatMinutesAsClock(slot.endMinutes),
                      style =
                        MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      color = SettingsTextPrimary,
                    )
                  }
                }
              }
            }
            Text(
              text =
                "${if (isEn) "Duration" else "Durasi"}: ${formatDurationMinutes(slot.rawDurationMinutes())}",
              style = MaterialTheme.typography.labelSmall,
              color = SettingsAccentEmerald,
            )
          } else {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  if (isEn) "Rest / Off day — no work hours required."
                  else "Hari istirahat / Off — tidak memerlukan jam kerja.",
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          // 3. Gradient Color Picker
          Text(
            text = strings.customShiftColorLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            itemsIndexed(CustomShiftGradientPreset.entries) { _, preset ->
              val selected = slot.gradientPreset == preset
              val tokens = LocalThemeTokens.current
              val swatchStops = listOf(Color(preset.startHex), Color(preset.endHex))
              val swatchBrush = Brush.linearGradient(swatchStops)
              val swatchCheckTint = ContrastProtection.bestOnGradient(swatchStops)
              Surface(
                onClick = { onUpdateSlot(slot.copy(gradientPreset = preset)) },
                shape = RoundedCornerShape(12.dp),
                color = SettingsInnerBg,
                border =
                  BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) tokens.focusRing else SettingsBorderSubtle,
                  ),
                modifier = Modifier.testTag("slot_${slotNumber}_color_${preset.id.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(22.dp)
                        .clip(CircleShape)
                        .background(swatchBrush),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (selected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = swatchCheckTint,
                        modifier = Modifier.size(13.dp),
                      )
                    }
                  }
                  Text(
                    text = preset.localizedLabel(isEn),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = SettingsTextPrimary,
                  )
                }
              }
            }
          }

          // 4. Remove Schedule Button (Jadwal 3..6 only)
          if (canDelete) {
            OutlinedButton(
              onClick = onDeleteSlot,
              border = BorderStroke(1.dp, SettingsDangerRed.copy(alpha = 0.55f)),
              modifier =
                Modifier.fillMaxWidth()
                  .height(44.dp)
                  .testTag("custom_shift_delete_slot_$slotNumber"),
            ) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                tint = SettingsDangerRed,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = strings.customShiftDeleteSlotBtn,
                color = SettingsDangerRed,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }
}

private fun categoryIcon(category: CustomShiftTimeCategory): ImageVector =
  when (category) {
    CustomShiftTimeCategory.PAGI -> Icons.Default.WbSunny
    CustomShiftTimeCategory.SORE -> Icons.Default.WbTwilight
    CustomShiftTimeCategory.MALAM -> Icons.Default.DarkMode
    CustomShiftTimeCategory.OFF -> Icons.Default.Hotel
  }

private fun defaultInitialCustomSlots(): List<CustomShiftScheduleSlot> =
  listOf(
    CustomShiftScheduleSlot(
      orderIndex = 1,
      timeCategory = CustomShiftTimeCategory.PAGI,
      startMinutes = CustomShiftTimeCategory.PAGI.defaultStartMinutes,
      endMinutes = CustomShiftTimeCategory.PAGI.defaultEndMinutes,
      gradientPreset = CustomShiftGradientPreset.EMERALD_DAWN,
    ),
    CustomShiftScheduleSlot(
      orderIndex = 2,
      timeCategory = CustomShiftTimeCategory.SORE,
      startMinutes = CustomShiftTimeCategory.SORE.defaultStartMinutes,
      endMinutes = CustomShiftTimeCategory.SORE.defaultEndMinutes,
      gradientPreset = CustomShiftGradientPreset.AMBER_SUNSET,
    ),
  )
