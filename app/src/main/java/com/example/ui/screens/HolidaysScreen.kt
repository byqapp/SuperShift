package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HolidayEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ShiftDate
import com.example.ui.components.ShiftDatePickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuroraGlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalShiftColors
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.viewmodel.CalendarUiState

@Composable
fun HolidaysScreen(
  uiState: CalendarUiState,
  onChangeYear: (Int) -> Unit,
  onSyncYear: (Int) -> Unit,
  onSaveHoliday: (ShiftDate, String, Boolean) -> Unit,
  onDeleteHoliday: (HolidayEntity) -> Unit,
) {
  var editingHoliday by remember { mutableStateOf<HolidayEntity?>(null) }
  var showAddDialog by remember { mutableStateOf(false) }

  val tokens = LocalThemeTokens.current
  val shiftColors = LocalShiftColors.current
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH

  if (showAddDialog || editingHoliday != null) {
    HolidayEditorDialog(
      initialHoliday = editingHoliday,
      defaultYear = uiState.holidayYear,
      onSave = { date, name, isNational ->
        onSaveHoliday(date, name, isNational)
        showAddDialog = false
        editingHoliday = null
      },
      onDismiss = {
        showAddDialog = false
        editingHoliday = null
      },
    )
  }

  val cardBorder = BorderStroke(1.dp, tokens.borderSubtle)

  Box(modifier = Modifier.fillMaxSize()) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Headerless Year Switcher & Action Controls
      item {
        HolidaySurfaceCard(shapeCorner = 22) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { onChangeYear(uiState.holidayYear - 1) },
                modifier = Modifier.testTag("holiday_prev_year_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = if (isEn) "Previous year" else "Tahun sebelumnya",
                  tint = tokens.textPrimary,
                )
              }
              Text(
                text = uiState.holidayYear.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                modifier = Modifier.testTag("holidays_year_title"),
              )
              IconButton(
                onClick = { onChangeYear(uiState.holidayYear + 1) },
                modifier = Modifier.testTag("holiday_next_year_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = if (isEn) "Next year" else "Tahun berikutnya",
                  tint = tokens.textPrimary,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { onSyncYear(uiState.holidayYear) },
                enabled = !uiState.isSyncingHolidays,
                shape = RoundedCornerShape(tokens.smallCornerDp.dp),
                border = BorderStroke(1.dp, tokens.buttonSecondaryBorder),
                colors =
                  androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = tokens.buttonSecondaryBg,
                    contentColor = tokens.buttonSecondaryFg,
                  ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sync_holidays_button"),
              ) {
                if (uiState.isSyncingHolidays) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accentPrimary)
                } else {
                  Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.holidaysSyncOnlineBtn,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(tokens.smallCornerDp.dp),
                colors =
                  androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = tokens.buttonPrimaryBg,
                    contentColor = tokens.buttonPrimaryFg,
                  ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_manual_holiday_button"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.holidaysAddManualBtn,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

    if (uiState.yearHolidays.isEmpty()) {
      item {
        HolidaySurfaceCard(shapeCorner = 20) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Default.EventAvailable,
              contentDescription = null,
              tint = tokens.accentPrimary,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text =
                if (isEn) "No holidays recorded for ${uiState.holidayYear}"
                else "Belum ada tanggal merah di tahun ${uiState.holidayYear}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = tokens.textPrimary,
            )
            Text(
              text =
                if (isEn) "Tap Sync Online to load holidays automatically or Add Manual."
                else "Tekan Sinkronkan Online untuk memuat otomatis atau Tambah Manual.",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.textSecondary,
            )
          }
        }
      }
    } else {
      items(uiState.yearHolidays, key = { it.dateIso }) { holiday ->
        val parsedDate = ShiftDate.parseIso(holiday.dateIso)
        HolidaySurfaceCard(shapeCorner = 18) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              color = tokens.dangerBg,
              border = BorderStroke(1.dp, tokens.dangerBorder),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = parsedDate?.day?.toString() ?: "--",
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = tokens.dangerFg,
                )
                val shortMonths =
                  if (isEn) ShiftDate.ENGLISH_MONTHS_SHORT else ShiftDate.INDONESIAN_MONTHS_SHORT
                Text(
                  text = parsedDate?.let { shortMonths[it.month - 1] } ?: "",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = tokens.dangerFg,
                )
              }
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = holiday.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
              )
              Text(
                text =
                  buildString {
                    append(parsedDate?.formatLong(strings.language) ?: holiday.dateIso)
                    append(" • ")
                    append(
                      if (holiday.isManual) "Manual"
                      else if (isEn) "National" else "Nasional"
                    )
                  },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
              )
            }

            IconButton(
              onClick = { editingHoliday = holiday },
              modifier = Modifier.testTag("edit_holiday_${holiday.dateIso}"),
            ) {
              Icon(
                Icons.Default.Edit,
                contentDescription = if (isEn) "Edit holiday" else "Edit hari libur",
                tint = tokens.textPrimary,
              )
            }
            IconButton(
              onClick = { onDeleteHoliday(holiday) },
              modifier = Modifier.testTag("delete_holiday_${holiday.dateIso}"),
            ) {
              Icon(
                Icons.Default.Delete,
                contentDescription = if (isEn) "Delete holiday" else "Hapus hari libur",
                tint = tokens.dangerFg,
              )
            }
          }
        }
      }
    }
    }
  }
}

@Composable
private fun HolidayEditorDialog(
  initialHoliday: HolidayEntity?,
  defaultYear: Int,
  onSave: (ShiftDate, String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  var selectedDate by remember {
    mutableStateOf(
      initialHoliday?.let { ShiftDate.parseIso(it.dateIso) } ?: ShiftDate(defaultYear, 1, 1)
    )
  }
  var name by remember { mutableStateOf(initialHoliday?.name.orEmpty()) }
  var isNational by remember { mutableStateOf(initialHoliday?.isNational ?: true) }
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    ShiftDatePickerDialog(
      initialDate = selectedDate,
      title = if (isEn) "Pick Holiday Date" else "Pilih Tanggal Libur",
      onDateSelected = { selectedDate = it },
      onDismiss = { showDatePicker = false },
    )
  }

  val tokens = LocalThemeTokens.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.modalBg,
    titleContentColor = tokens.textPrimary,
    textContentColor = tokens.textSecondary,
    title = {
      Text(
        if (isEn) {
          if (initialHoliday == null) "Add Holiday" else "Edit Holiday"
        } else {
          if (initialHoliday == null) "Tambah Tanggal Merah" else "Edit Tanggal Merah"
        }
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
          onClick = { showDatePicker = true },
          border = BorderStroke(1.dp, tokens.buttonSecondaryBorder),
          colors =
            androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
              containerColor = tokens.buttonSecondaryBg,
              contentColor = tokens.buttonSecondaryFg,
            ),
          modifier = Modifier.fillMaxWidth().testTag("pick_holiday_date_button"),
        ) {
          Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(selectedDate.formatLong(strings.language))
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(if (isEn) "Holiday Name" else "Keterangan / Nama Hari Libur") },
          placeholder = { Text(if (isEn) "e.g. Company Leave Day" else "Misal: Cuti Bersama Perusahaan") },
          singleLine = true,
          colors = darkOutlinedFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("holiday_name_input"),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isNational, onCheckedChange = { isNational = it })
          Text(
            if (isEn) "Count as Official National Holiday OT" else "Hitung sebagai Hari Libur Resmi Kemnaker",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textPrimary,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { if (name.isNotBlank()) onSave(selectedDate, name, isNational) },
        enabled = name.isNotBlank(),
        colors = darkPrimaryButtonColors(),
        modifier = Modifier.testTag("save_holiday_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel, color = tokens.textSecondary) }
    },
  )
}

@Composable
private fun HolidaySurfaceCard(
  shapeCorner: Int = 20,
  content: @Composable () -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val corner = tokens.cardCornerDp.coerceAtMost(shapeCorner)
  if (tokens.prefersGlassSurface) {
    AuroraGlassCard(
      shape = RoundedCornerShape(corner.dp),
      contentPadding = 0.dp,
    ) {
      content()
    }
  } else {
    Card(
      shape = RoundedCornerShape(corner.dp),
      colors = CardDefaults.cardColors(containerColor = tokens.cardBg),
      border = BorderStroke(1.dp, tokens.borderSubtle),
    ) {
      content()
    }
  }
}
