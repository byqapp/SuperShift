package com.example.ui.screens.developer

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.model.GlobalCustomShiftCycleSlot
import com.example.data.model.GlobalCustomShiftPatternCodec
import com.example.data.model.OvertimeRuleType
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftHoursMode
import com.example.data.model.effectiveCycleSlots
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.hasMultiDayCycle
import com.example.data.model.summaryCycleText
import com.example.domain.ShiftScheduleTimeValidator
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalShiftColors
import java.util.Locale
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomShiftManagementItems(
  customShiftTypes: List<CustomShiftTypeEntity>,
  canEdit: Boolean,
  onSaveCustomShift: (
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
  ) -> Unit,
  onToggleCustomShift: (CustomShiftTypeEntity, Boolean) -> Unit,
  onDeleteCustomShift: (String) -> Unit,
  onSaveCustomShiftFull: ((CustomShiftTypeEntity) -> Unit)? = null,
) {
  val c = devColors()
  var showShiftForm by remember { mutableStateOf(false) }
  var editingShift by remember { mutableStateOf<CustomShiftTypeEntity?>(null) }
  var pendingDeleteShift by remember { mutableStateOf<CustomShiftTypeEntity?>(null) }
  val shiftColors = LocalShiftColors.current

  pendingDeleteShift?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteShift = null },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Hapus Shift?", fontWeight = FontWeight.Bold) },
      text = {
        Text("Shift \"${target.name}\" (${target.code}) akan dihapus.")
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteCustomShift(target.cloudId)
            pendingDeleteShift = null
          },
          colors =
            LocalThemeTokens.current.let { tokens ->
              ButtonDefaults.buttonColors(
                containerColor = tokens.dangerSolidBg,
                contentColor = tokens.onDangerSolid,
              )
            },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 44.dp).testTag("confirm_delete_custom_shift"),
        ) {
          Text("Hapus", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingDeleteShift = null },
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Batal", color = c.textSecondary)
        }
      },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    DevCenterCard {
      Text(
        text = "Shift Kustom (${customShiftTypes.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = c.textPrimary,
      )
      Text(
        text = "Buat shift tunggal atau pola siklus multi-hari untuk diterbitkan ke Pilihan Pola Shift pengguna.",
        style = MaterialTheme.typography.bodySmall,
        color = c.textSecondary,
      )
      if (canEdit) {
        Button(
          onClick = {
            editingShift = null
            showShiftForm = !showShiftForm
          },
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle_custom_shift_form_button"),
        ) {
          Icon(
            if (showShiftForm) Icons.Default.Close else Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(if (showShiftForm) "Tutup Form" else "Tambah Shift / Pola Baru", fontWeight = FontWeight.SemiBold)
        }
      }
    }

    AnimatedVisibility(visible = canEdit && (showShiftForm || editingShift != null)) {
      CustomShiftFormCard(
        initial = editingShift,
        onSaveFull = { entity ->
          if (onSaveCustomShiftFull != null) {
            onSaveCustomShiftFull(entity)
          } else {
            onSaveCustomShift(
              entity.cloudId,
              entity.name,
              entity.code,
              ShiftColorCategory.fromNameOrDefault(entity.colorCategory),
              entity.startHour,
              entity.startMinute,
              entity.endHour,
              entity.endMinute,
              entity.breakMinutes,
              ShiftHoursMode.fromNameOrDefault(entity.hoursMode),
              entity.regularHours,
              entity.overtimeHours,
              entity.isWorkDay,
              OvertimeRuleType.fromNameOrDefault(entity.overtimeRule),
              entity.defaultNote,
              entity.isEnabled,
            )
          }
          editingShift = null
          showShiftForm = false
        },
        onCancel = {
          editingShift = null
          showShiftForm = false
        },
      )
    }

    if (customShiftTypes.isEmpty()) {
      DevEmptyStateCard(
        icon = Icons.Default.Layers,
        title = "Belum ada shift kustom",
        subtitle = "Tekan \"Tambah Shift / Pola Baru\" untuk membuat shift atau pola rotasi global.",
      )
    } else {
      customShiftTypes.forEach { item ->
        val cat = ShiftColorCategory.fromNameOrDefault(item.colorCategory)
        val (bg, fg) = shiftCategoryColors(cat)
        val ruleLabel = OvertimeRuleType.fromNameOrDefault(item.overtimeRule).label
        val isMultiDay = item.hasMultiDayCycle()
        val cycleSlots = item.effectiveCycleSlots()

        DevCenterCard(modifier = Modifier.testTag("custom_shift_card_${item.cloudId}")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(bg),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = item.code,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.ExtraBold,
                color = fg,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
              Text(
                text = item.summaryCycleText(),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
              )
            }
            Switch(
              checked = item.isEnabled,
              enabled = canEdit,
              colors = devSwitchColors(),
              onCheckedChange = { onToggleCustomShift(item, it) },
              modifier = Modifier.testTag("toggle_custom_shift_${item.cloudId}"),
            )
          }

          if (isMultiDay) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              cycleSlots.forEach { slot ->
                val (sBg, sFg) = shiftCategoryColors(slot.colorCategory)
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(7.dp))
                      .background(sBg)
                      .padding(horizontal = 8.dp, vertical = 4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = slot.code,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = sFg,
                  )
                }
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (item.showInPatternPicker) {
              DevStatusPill("Tampil di Pola Shift", c.primary)
            }
            if (item.applyShiftPremium) {
              DevStatusPill("Premi Shift", c.info)
            }
            if (!isMultiDay) {
              DevStatusPill(if (item.isWorkDay) "Hari Kerja" else "Libur / Off", c.info)
              DevStatusPill(String.format(Locale.US, "Reg %.1fj • OT %.1fj", item.regularHours, item.overtimeHours), c.success)
            }
            DevStatusPill(ruleLabel, c.warning)
          }

          if (canEdit) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              TextButton(
                onClick = {
                  editingShift = item
                  showShiftForm = true
                },
                modifier = Modifier.heightIn(min = 44.dp).testTag("edit_custom_shift_${item.cloudId}"),
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit", color = c.primary, fontWeight = FontWeight.SemiBold)
              }
              TextButton(
                onClick = { pendingDeleteShift = item },
                modifier = Modifier.heightIn(min = 44.dp).testTag("delete_custom_shift_${item.cloudId}"),
              ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hapus", color = c.danger, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun shiftCategoryColors(
  cat: ShiftColorCategory,
): Pair<Color, Color> {
  val shiftColors = LocalShiftColors.current
  return when (cat) {
    ShiftColorCategory.PAGI -> shiftColors.pagiBg to shiftColors.pagiOnBg
    ShiftColorCategory.SORE -> shiftColors.soreBg to shiftColors.soreOnBg
    ShiftColorCategory.MALAM -> shiftColors.malamBg to shiftColors.malamOnBg
    ShiftColorCategory.OFF -> shiftColors.offBg to shiftColors.offOnBg
    ShiftColorCategory.HOLIDAY -> shiftColors.holidayGradEnd to shiftColors.holidayText
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomShiftFormCard(
  initial: CustomShiftTypeEntity?,
  onSaveFull: (CustomShiftTypeEntity) -> Unit,
  onCancel: () -> Unit,
) {
  val c = devColors()
  val context = LocalContext.current
  val shiftColors = LocalShiftColors.current

  var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
  var code by remember(initial) { mutableStateOf(initial?.code.orEmpty()) }
  var isCycleMode by remember(initial) { mutableStateOf(initial?.hasMultiDayCycle() ?: false) }

  var cycleSlots by remember(initial) {
    mutableStateOf(
      if (initial != null && initial.hasMultiDayCycle()) {
        GlobalCustomShiftPatternCodec.decodeCycle(initial.patternCycleJson)
      } else {
        GlobalCustomShiftPatternCodec.preset42()
      }
    )
  }

  var colorCategory by remember(initial) {
    mutableStateOf(initial?.let { ShiftColorCategory.fromNameOrDefault(it.colorCategory) } ?: ShiftColorCategory.PAGI)
  }
  var isWorkDay by remember(initial) { mutableStateOf(initial?.isWorkDay ?: true) }
  var startHour by remember(initial) { mutableIntStateOf(initial?.startHour ?: 8) }
  var startMinute by remember(initial) { mutableIntStateOf(initial?.startMinute ?: 0) }
  var endHour by remember(initial) { mutableIntStateOf(initial?.endHour ?: 17) }
  var endMinute by remember(initial) { mutableIntStateOf(initial?.endMinute ?: 0) }
  var breakText by remember(initial) { mutableStateOf((initial?.breakMinutes ?: 60).toString()) }
  var hoursMode by remember(initial) {
    mutableStateOf(initial?.let { ShiftHoursMode.fromNameOrDefault(it.hoursMode) } ?: ShiftHoursMode.AUTO_SPLIT)
  }
  var manualRegText by remember(initial) {
    mutableStateOf(initial?.regularHours?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "8")
  }
  var manualOtText by remember(initial) {
    mutableStateOf(initial?.overtimeHours?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "0")
  }
  var overtimeRule by remember(initial) {
    mutableStateOf(initial?.let { OvertimeRuleType.fromNameOrDefault(it.overtimeRule) } ?: OvertimeRuleType.WORKDAY_KEMNAKER)
  }
  var defaultNote by remember(initial) { mutableStateOf(initial?.defaultNote.orEmpty()) }
  var isEnabled by remember(initial) { mutableStateOf(initial?.isEnabled ?: true) }
  var showInPatternPicker by remember(initial) { mutableStateOf(initial?.showInPatternPicker ?: true) }
  var applyShiftPremium by remember(initial) { mutableStateOf(initial?.applyShiftPremium ?: false) }

  val startTotal = startHour * 60 + startMinute
  val endTotal = endHour * 60 + endMinute
  val breakMins = breakText.toIntOrNull()?.coerceIn(0, 720) ?: 0
  val rawDuration = if (endTotal > startTotal) endTotal - startTotal else (endTotal + 24 * 60) - startTotal
  val netMinutes = (rawDuration - breakMins).coerceAtLeast(0)
  val netHours = netMinutes / 60.0

  val previewRegHours =
    when (hoursMode) {
      ShiftHoursMode.AUTO_SPLIT -> if (isWorkDay) min(netHours, 8.0) else 0.0
      ShiftHoursMode.MANUAL -> manualRegText.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 24.0) ?: 0.0
      ShiftHoursMode.FULL_OVERTIME -> 0.0
    }
  val previewOtHours =
    when (hoursMode) {
      ShiftHoursMode.AUTO_SPLIT -> if (isWorkDay) (netHours - 8.0).coerceAtLeast(0.0) else 0.0
      ShiftHoursMode.MANUAL -> manualOtText.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 24.0) ?: 0.0
      ShiftHoursMode.FULL_OVERTIME -> netHours
    }

  val representativeSlot = cycleSlots.firstOrNull { it.isWorkDay } ?: cycleSlots.firstOrNull()
  val draftEntity =
    if (isCycleMode) {
      val normalizedSlots =
        cycleSlots.take(GlobalCustomShiftPatternCodec.MAX_CYCLE_DAYS).mapIndexed { i, s ->
          s.copy(dayIndex = i + 1)
        }
      val rep = normalizedSlots.firstOrNull { it.isWorkDay } ?: normalizedSlots.firstOrNull()
      CustomShiftTypeEntity(
        cloudId = initial?.cloudId.orEmpty(),
        name = name.trim(),
        code = code.trim().uppercase(Locale.US),
        colorCategory = (rep?.colorCategory ?: colorCategory).name,
        startHour = (rep?.startMinutes ?: 480) / 60,
        startMinute = (rep?.startMinutes ?: 480) % 60,
        endHour = (rep?.endMinutes ?: 1020) / 60,
        endMinute = (rep?.endMinutes ?: 1020) % 60,
        breakMinutes = rep?.breakMinutes ?: 0,
        hoursMode = if (hoursMode == ShiftHoursMode.MANUAL) ShiftHoursMode.AUTO_SPLIT.name else hoursMode.name,
        regularHours = rep?.let { min(it.netDurationMinutes() / 60.0, 8.0) } ?: 8.0,
        overtimeHours = rep?.let { ((it.netDurationMinutes() / 60.0) - 8.0).coerceAtLeast(0.0) } ?: 0.0,
        isWorkDay = rep?.isWorkDay ?: true,
        overtimeRule = overtimeRule.name,
        defaultNote = defaultNote.trim(),
        isEnabled = isEnabled,
        showInPatternPicker = showInPatternPicker,
        patternCycleJson = GlobalCustomShiftPatternCodec.encodeCycle(normalizedSlots),
        applyShiftPremium = applyShiftPremium,
        createdByEmail = initial?.createdByEmail.orEmpty(),
        updatedAt = initial?.updatedAt ?: System.currentTimeMillis(),
      )
    } else {
      CustomShiftTypeEntity(
        cloudId = initial?.cloudId.orEmpty(),
        name = name.trim(),
        code = code.trim().uppercase(Locale.US),
        colorCategory = colorCategory.name,
        startHour = startHour,
        startMinute = startMinute,
        endHour = endHour,
        endMinute = endMinute,
        breakMinutes = breakMins,
        hoursMode = hoursMode.name,
        regularHours = previewRegHours,
        overtimeHours = previewOtHours,
        isWorkDay = isWorkDay,
        overtimeRule = overtimeRule.name,
        defaultNote = defaultNote.trim(),
        isEnabled = isEnabled,
        showInPatternPicker = showInPatternPicker,
        patternCycleJson = "",
        applyShiftPremium = applyShiftPremium,
        createdByEmail = initial?.createdByEmail.orEmpty(),
        updatedAt = initial?.updatedAt ?: System.currentTimeMillis(),
      )
    }

  val validationError =
    if (name.isBlank() || code.isBlank()) null
    else ShiftScheduleTimeValidator.validateGlobalCustomShiftEntity(draftEntity)

  val (previewBg, previewFg) = shiftCategoryColors(
    if (isCycleMode) representativeSlot?.colorCategory ?: colorCategory else colorCategory,
  )

  DevCenterCard(borderColor = c.primary.copy(alpha = 0.45f)) {
    Text(
      text = if (initial == null) "Tambah Shift Kustom" else "Edit Shift Kustom",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = c.textPrimary,
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = !isCycleMode,
        onClick = { isCycleMode = false },
        label = { Text("Shift Tunggal") },
        colors = devFilterChipColors(),
        border = devFilterChipBorder(!isCycleMode),
        modifier = Modifier.weight(1f).testTag("custom_shift_mode_single"),
      )
      FilterChip(
        selected = isCycleMode,
        onClick = { isCycleMode = true },
        label = { Text("Pola Siklus (Multi-Hari)") },
        colors = devFilterChipColors(),
        border = devFilterChipBorder(isCycleMode),
        modifier = Modifier.weight(1f).testTag("custom_shift_mode_cycle"),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(60) },
        label = { Text(if (isCycleMode) "Nama Pola Shift" else "Nama Shift") },
        placeholder = { Text(if (isCycleMode) "Pola Operasional 3-1" else "Shift Middle") },
        singleLine = true,
        colors = devTextFieldColors(),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.weight(2f).testTag("custom_shift_name_input"),
      )
      OutlinedTextField(
        value = code,
        onValueChange = { code = it.uppercase(Locale.US).take(3) },
        label = { Text("Kode") },
        placeholder = { Text("MD") },
        singleLine = true,
        colors = devTextFieldColors(),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.weight(1f).testTag("custom_shift_code_input"),
      )
    }

    if (!isCycleMode) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShiftColorCategory.entries.forEach { cat ->
          val selected = colorCategory == cat
          FilterChip(
            selected = selected,
            onClick = { colorCategory = cat },
            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
            colors = devFilterChipColors(),
            border = devFilterChipBorder(selected),
            modifier = Modifier.testTag("custom_shift_color_${cat.name.lowercase()}"),
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Hari Kerja", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        Switch(
          checked = isWorkDay,
          colors = devSwitchColors(),
          onCheckedChange = { isWorkDay = it },
          modifier = Modifier.testTag("custom_shift_workday_switch"),
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = c.cardSubtle,
          border = BorderStroke(1.dp, c.border),
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                TimePickerDialog(context, { _, h, m -> startHour = h; startMinute = m }, startHour, startMinute, true).show()
              }
              .testTag("custom_shift_start_time"),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("Jam Masuk", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AccessTime, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
              Text(formatMinutesAsClock(startTotal), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), color = c.textPrimary)
            }
          }
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = c.cardSubtle,
          border = BorderStroke(1.dp, c.border),
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                TimePickerDialog(context, { _, h, m -> endHour = h; endMinute = m }, endHour, endMinute, true).show()
              }
              .testTag("custom_shift_end_time"),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(if (endTotal <= startTotal) "Jam Pulang (+1h)" else "Jam Pulang", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AccessTime, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
              Text(formatMinutesAsClock(endTotal), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), color = c.textPrimary)
            }
          }
        }
      }

      OutlinedTextField(
        value = breakText,
        onValueChange = { breakText = it.filter { ch -> ch.isDigit() }.take(3) },
        label = { Text("Istirahat (menit)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = devTextFieldColors(),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().testTag("custom_shift_break_input"),
      )
    } else {
      Text("Template Cepat Siklus:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = c.textSecondary)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = false,
          onClick = { cycleSlots = GlobalCustomShiftPatternCodec.preset42() },
          label = { Text("Preset 4-2 (6 hari)") },
          colors = devFilterChipColors(),
          border = devFilterChipBorder(false),
          modifier = Modifier.testTag("custom_shift_preset_42"),
        )
        FilterChip(
          selected = false,
          onClick = { cycleSlots = GlobalCustomShiftPatternCodec.preset62() },
          label = { Text("Preset 6-2 (8 hari)") },
          colors = devFilterChipColors(),
          border = devFilterChipBorder(false),
          modifier = Modifier.testTag("custom_shift_preset_62"),
        )
        FilterChip(
          selected = false,
          onClick = { cycleSlots = GlobalCustomShiftPatternCodec.preset52() },
          label = { Text("Preset 5-2 (7 hari)") },
          colors = devFilterChipColors(),
          border = devFilterChipBorder(false),
          modifier = Modifier.testTag("custom_shift_preset_52"),
        )
        FilterChip(
          selected = false,
          onClick = { cycleSlots = GlobalCustomShiftPatternCodec.preset31() },
          label = { Text("Preset 3-1 (4 hari)") },
          colors = devFilterChipColors(),
          border = devFilterChipBorder(false),
          modifier = Modifier.testTag("custom_shift_preset_31"),
        )
      }

      cycleSlots.forEachIndexed { idx, slot ->
        CycleSlotEditorCard(
          index = idx,
          slot = slot,
          canRemove = cycleSlots.size > 1,
          onUpdate = { updated ->
            cycleSlots = cycleSlots.toMutableList().also { list -> list[idx] = updated }
          },
          onRemove = {
            cycleSlots = cycleSlots.filterIndexed { i, _ -> i != idx }
          },
        )
      }

      if (cycleSlots.size < GlobalCustomShiftPatternCodec.MAX_CYCLE_DAYS) {
        OutlinedButton(
          onClick = {
            val nextIdx = cycleSlots.size + 1
            cycleSlots =
              cycleSlots +
                GlobalCustomShiftCycleSlot(
                  dayIndex = nextIdx,
                  label = "Pagi",
                  code = "P$nextIdx",
                  colorCategory = ShiftColorCategory.PAGI,
                  isWorkDay = true,
                  startMinutes = 8 * 60,
                  endMinutes = 17 * 60,
                  breakMinutes = 60,
                )
          },
          border = BorderStroke(1.dp, c.primary.copy(alpha = 0.55f)),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("custom_shift_add_cycle_day_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Tambah Hari ke-${cycleSlots.size + 1} (Maks ${GlobalCustomShiftPatternCodec.MAX_CYCLE_DAYS})",
            color = c.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    val availableHoursModes =
      if (isCycleMode) listOf(ShiftHoursMode.AUTO_SPLIT, ShiftHoursMode.FULL_OVERTIME)
      else ShiftHoursMode.entries
    availableHoursModes.forEach { mode ->
      val selected = hoursMode == mode
      FilterChip(
        selected = selected,
        onClick = { hoursMode = mode },
        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
        colors = devFilterChipColors(),
        border = devFilterChipBorder(selected),
        modifier = Modifier.fillMaxWidth().testTag("custom_shift_hours_mode_${mode.name.lowercase()}"),
      )
    }

    if (!isCycleMode && hoursMode == ShiftHoursMode.MANUAL) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = manualRegText,
          onValueChange = { manualRegText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
          label = { Text("Jam Reguler") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).testTag("custom_shift_manual_reg_input"),
        )
        OutlinedTextField(
          value = manualOtText,
          onValueChange = { manualOtText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
          label = { Text("Jam Overtime") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).testTag("custom_shift_manual_ot_input"),
        )
      }
    }

    OvertimeRuleType.entries.forEach { rule ->
      val selected = overtimeRule == rule
      FilterChip(
        selected = selected,
        onClick = { overtimeRule = rule },
        label = { Text(rule.label, style = MaterialTheme.typography.labelSmall) },
        colors = devFilterChipColors(),
        border = devFilterChipBorder(selected),
        modifier = Modifier.fillMaxWidth().testTag("custom_shift_ot_rule_${rule.name.lowercase()}"),
      )
    }

    OutlinedTextField(
      value = defaultNote,
      onValueChange = { defaultNote = it.take(200) },
      label = { Text("Catatan (opsional)") },
      singleLine = true,
      colors = devTextFieldColors(),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth().testTag("custom_shift_note_input"),
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Tampilkan di Pilihan Pola Shift User", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        Text("Agar user bisa memilih pola/shift ini di Pengaturan -> Pola Shift", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
      }
      Switch(
        checked = showInPatternPicker,
        colors = devSwitchColors(),
        onCheckedChange = { showInPatternPicker = it },
        modifier = Modifier.testTag("custom_shift_show_in_picker_switch"),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Berlakukan Premi Shift", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        Text("Setiap hari kerja terkonfirmasi dihitung mendapat Tunjangan Premi Shift", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
      }
      Switch(
        checked = applyShiftPremium,
        colors = devSwitchColors(),
        onCheckedChange = { applyShiftPremium = it },
        modifier = Modifier.testTag("custom_shift_premi_switch"),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Aktifkan untuk pengguna", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
      Switch(
        checked = isEnabled,
        colors = devSwitchColors(),
        onCheckedChange = { isEnabled = it },
        modifier = Modifier.testTag("custom_shift_enabled_switch"),
      )
    }

    if (validationError != null) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = c.danger.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, c.danger.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("custom_shift_validation_error"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(18.dp))
          Text(validationError, style = MaterialTheme.typography.bodySmall, color = c.danger)
        }
      }
    }

    HorizontalDivider(color = c.border)

    Surface(shape = RoundedCornerShape(10.dp), color = previewBg, modifier = Modifier.fillMaxWidth()) {
      Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
          modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(previewFg.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(code.ifBlank { "K" }, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.ExtraBold, color = previewFg)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(name.ifBlank { "Pratinjau Shift" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = previewFg)
          Text(
            text =
              if (isCycleMode) {
                val workCount = cycleSlots.count { it.isWorkDay }
                "Siklus ${cycleSlots.size} hari ($workCount kerja, ${cycleSlots.size - workCount} off)"
              } else {
                "Bersih ${formatDurationMinutes(netMinutes)} • Reg %.1fj / OT %.1fj".format(Locale.US, previewRegHours, previewOtHours)
              },
            style = MaterialTheme.typography.labelSmall,
            color = previewFg.copy(alpha = 0.9f),
          )
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedButton(
        onClick = onCancel,
        border = BorderStroke(1.dp, c.borderStrong),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
      ) {
        Text("Batal", color = c.textSecondary, fontWeight = FontWeight.SemiBold)
      }
      Button(
        onClick = { onSaveFull(draftEntity) },
        enabled = name.isNotBlank() && code.isNotBlank() && validationError == null,
        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("save_custom_shift_button"),
      ) {
        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Simpan Shift", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleSlotEditorCard(
  index: Int,
  slot: GlobalCustomShiftCycleSlot,
  canRemove: Boolean,
  onUpdate: (GlobalCustomShiftCycleSlot) -> Unit,
  onRemove: () -> Unit,
) {
  val c = devColors()
  val context = LocalContext.current

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = c.cardSubtle,
    border = BorderStroke(1.dp, c.border),
    modifier = Modifier.fillMaxWidth().testTag("custom_shift_cycle_slot_${index + 1}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Hari ${index + 1}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        if (canRemove) {
          IconButton(
            onClick = onRemove,
            modifier = Modifier.size(36.dp).testTag("custom_shift_remove_cycle_day_${index + 1}"),
          ) {
            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Hapus Hari ${index + 1}", tint = c.danger, modifier = Modifier.size(18.dp))
          }
        }
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
          Triple("Pagi", ShiftColorCategory.PAGI, 7 * 60 to 15 * 60),
          Triple("Sore", ShiftColorCategory.SORE, 15 * 60 to 23 * 60),
          Triple("Malam", ShiftColorCategory.MALAM, 23 * 60 to 7 * 60),
          Triple("Off", ShiftColorCategory.OFF, 0 to 0),
        ).forEach { (presetLabel, cat, times) ->
          val selected = slot.colorCategory == cat && ((cat == ShiftColorCategory.OFF && !slot.isWorkDay) || (cat != ShiftColorCategory.OFF && slot.isWorkDay))
          FilterChip(
            selected = selected,
            onClick = {
              val isWork = cat != ShiftColorCategory.OFF
              onUpdate(
                slot.copy(
                  label = presetLabel,
                  code =
                    when (cat) {
                      ShiftColorCategory.PAGI -> "P${index + 1}"
                      ShiftColorCategory.SORE -> "S${index + 1}"
                      ShiftColorCategory.MALAM -> "M${index + 1}"
                      ShiftColorCategory.OFF -> "L${index + 1}"
                      ShiftColorCategory.HOLIDAY -> "H${index + 1}"
                    },
                  colorCategory = cat,
                  isWorkDay = isWork,
                  startMinutes = if (isWork) times.first else 0,
                  endMinutes = if (isWork) times.second else 0,
                )
              )
            },
            label = { Text(presetLabel, style = MaterialTheme.typography.labelSmall) },
            colors = devFilterChipColors(),
            border = devFilterChipBorder(selected),
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = slot.label,
          onValueChange = { onUpdate(slot.copy(label = it.take(24))) },
          label = { Text("Label") },
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1.6f),
        )
        OutlinedTextField(
          value = slot.code,
          onValueChange = { onUpdate(slot.copy(code = it.uppercase(Locale.US).take(3))) },
          label = { Text("Kode") },
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f),
        )
      }

      if (slot.isWorkDay) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              TimePickerDialog(
                context,
                { _, h, m -> onUpdate(slot.copy(startMinutes = h * 60 + m)) },
                slot.startMinutes / 60,
                slot.startMinutes % 60,
                true,
              ).show()
            },
            border = BorderStroke(1.dp, c.border),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Masuk ${formatMinutesAsClock(slot.startMinutes)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = c.textPrimary)
          }
          OutlinedButton(
            onClick = {
              TimePickerDialog(
                context,
                { _, h, m -> onUpdate(slot.copy(endMinutes = h * 60 + m)) },
                slot.endMinutes / 60,
                slot.endMinutes % 60,
                true,
              ).show()
            },
            border = BorderStroke(1.dp, c.border),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            val cross = if (slot.endMinutes <= slot.startMinutes) "+1" else ""
            Text("Pulang ${formatMinutesAsClock(slot.endMinutes)}$cross", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = c.textPrimary)
          }
        }
        OutlinedTextField(
          value = slot.breakMinutes.toString(),
          onValueChange = { txt ->
            val brk = txt.filter { it.isDigit() }.take(3).toIntOrNull()?.coerceIn(0, 720) ?: 0
            onUpdate(slot.copy(breakMinutes = brk))
          },
          label = { Text("Istirahat (menit)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}
