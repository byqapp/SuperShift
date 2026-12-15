package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.local.AllowanceEntity
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DonorStatus
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtWageComponentMode
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.SpecialLeaveType
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.formatRupiah
import com.example.domain.OtCalculator
import com.example.ui.components.LucideIcons
import com.example.ui.components.ShiftDatePickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppThemeId
import com.example.ui.theme.LocalAuroraPalette
import com.example.ui.theme.LocalIosAuroraEnabled
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.rememberAuroraBorderStroke
import com.example.data.remote.CloudSyncStatus
import com.example.ui.viewmodel.CalendarUiState

enum class SettingsSubmenu {
  SHIFT_PATTERN,
  SALARY_ALLOWANCES,
  OVERTIME,
  DEDUCTIONS_TAX,
  LEAVE,
  NOTIFICATIONS_REMINDERS,
  APPEARANCE,
  LANGUAGE,
  DATA_BACKUP,
  ABOUT,
  INBOX,
  FEEDBACK_SUPPORT,
}

@Composable
fun SettingsScreen(
  uiState: CalendarUiState,
  onSaveBasicSalary: (Long) -> Unit,
  onSaveAllowance: (Long, String, Long, AllowancePaymentType) -> Unit,
  onDeleteAllowance: (Long) -> Unit,
  onSaveCutoffDay: (Int) -> Unit,
  onSaveDeductionToggles: (Boolean, Boolean, Boolean, Boolean) -> Unit,
  onSaveShowSalaryFeatures: (Boolean) -> Unit,
  onSaveThemeMode: (ThemePreferenceMode) -> Unit,
  onSaveThemePreset: (AppThemePreset) -> Unit,
  onSaveTextScale: (TextScaleOption) -> Unit,
  onSaveLanguage: (AppLanguage) -> Unit,
  onSelectRotationStartDate: (ShiftDate) -> Unit,
  onOpenMembership: (String?) -> Unit,
  onSyncNow: () -> Unit,
  onSignOut: () -> Unit,
  onNavigateToDeveloper: () -> Unit,
  onSetShiftPatternSystem: (ShiftPatternSystem) -> Unit,
  onSetShift62StartPhase: (Shift62StartPhase) -> Unit,
  onSaveShift62Times: (Int, Int, Int, Int, Int, Int) -> Unit,
  onSaveOtPolicy: (OtPolicyConfig) -> Unit,
  onShowFeedback: (String) -> Unit,
  onSaveLiquidGlassEnabled: (Boolean) -> Unit = {},
  onGenerateMonthReminders: (Int) -> Unit = {},
  onToggleReminder: (com.example.data.local.ReminderEntity, Boolean) -> Unit = { _, _ -> },
  onDeleteReminder: (com.example.data.local.ReminderEntity) -> Unit = {},
  onSendTestNotification: () -> Unit = {},
  onSelectReminderSound: (com.example.data.model.SuperShiftReminderSound) -> Unit = {},
  onSelectReminderMinutes: (Int) -> Unit = {},
  onSaveAnnualLeaveSettings: (Int, Boolean, Int, Int, ShiftDate) -> Unit = { _, _, _, _, _ -> },
  onAddAnnualLeaveQuota: (Int) -> Unit = {},
  onApplyLeaveForDate: (ShiftDate, Int, SpecialLeaveType?) -> Unit = { _, _, _ -> },
  onDeleteLeaveDate: (ShiftDate) -> Unit = {},
  onSubmitSupportTicket: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
  onMarkInboxRead: (String) -> Unit = {},
  isDeletingAccount: Boolean = false,
  onDeleteAccount: () -> Unit = {},
  onDeleteAccountWithConsent: (consentAccepted: Boolean, consentText: String) -> Unit = { _, _ ->
    onDeleteAccount()
  },
  onSaveDisplayName: (String) -> Unit = {},
  onOpenCustomShift: () -> Unit = {},
  onToggleIosAurora: (Boolean) -> Unit = {},
  onUnlockIosAurora: () -> Unit = {},
  onSaveShift42Times: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
  onSaveShift52Times: (Int, Int, Int) -> Unit = { _, _, _ -> },
  onSelectGlobalCustomShift: (String) -> Unit = {},
  onApplyThemeSelection: (AppThemePreset, ThemePreferenceMode?) -> Unit = { preset, mode ->
    if (mode != null) onSaveThemeMode(mode)
    onSaveThemePreset(preset)
  },
  onSaveGlassTransparencyForTheme: (String, Float) -> Unit = { _, _ -> },
  onResetGlassTransparencyLevels: () -> Unit = {},
  onTogglePremiumTheme: (AppThemeId, Boolean) -> Unit = { themeId, enable ->
    if (themeId == AppThemeId.IOS_AURORA) {
      onToggleIosAurora(enable)
    } else {
      onApplyThemeSelection(
        if (enable) com.example.domain.PremiumThemeTrialPolicy.presetFor(themeId)
        else AppThemePreset.DEFAULT,
        null,
      )
    }
  },
  onUnlockPremiumTheme: (AppThemeId, ThemePreferenceMode?) -> Unit = { themeId, mode ->
    if (themeId == AppThemeId.IOS_AURORA) {
      onUnlockIosAurora()
    } else {
      onApplyThemeSelection(
        com.example.domain.PremiumThemeTrialPolicy.presetFor(themeId),
        mode,
      )
    }
  },
  requestedSubmenu: SettingsSubmenu? = null,
  onConsumeRequestedSubmenu: () -> Unit = {},
  onReopenSetupTutorial: () -> Unit = {},
  onSavePaydayDayOfMonth: (Int) -> Unit = {},
  onSaveHomeHeroCardStyle: (HomeHeroCardStyle) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isAurora = LocalIosAuroraEnabled.current

  var activeSubmenu by rememberSaveable { mutableStateOf<SettingsSubmenu?>(null) }
  BackHandler(enabled = activeSubmenu != null) { activeSubmenu = null }
  LaunchedEffect(requestedSubmenu) {
    if (requestedSubmenu != null) {
      activeSubmenu = requestedSubmenu
      onConsumeRequestedSubmenu()
    }
  }

  var basicSalaryText by remember {
    mutableStateOf(if (uiState.settings.basicSalary > 0L) uiState.settings.basicSalary.toString() else "")
  }
  var cutoffDay by remember { mutableIntStateOf(uiState.settings.payrollCutoffDay) }

  var bpjsKes by remember { mutableStateOf(uiState.settings.enableBpjsKesehatan) }
  var bpjsJht by remember { mutableStateOf(uiState.settings.enableBpjsJht) }
  var bpjsJp by remember { mutableStateOf(uiState.settings.enableBpjsJp) }
  var pph21 by remember { mutableStateOf(uiState.settings.enablePph21) }

  var pagiStartMin by remember { mutableIntStateOf(uiState.settings.shift62PagiStartMinutes) }
  var pagiEndMin by remember { mutableIntStateOf(uiState.settings.shift62PagiEndMinutes) }
  var soreStartMin by remember { mutableIntStateOf(uiState.settings.shift62SoreStartMinutes) }
  var soreEndMin by remember { mutableIntStateOf(uiState.settings.shift62SoreEndMinutes) }
  var malamStartMin by remember { mutableIntStateOf(uiState.settings.shift62MalamStartMinutes) }
  var malamEndMin by remember { mutableIntStateOf(uiState.settings.shift62MalamEndMinutes) }

  var s42PagiStartMin by remember { mutableIntStateOf(uiState.settings.shift42PagiStartMinutes) }
  var s42PagiEndMin by remember { mutableIntStateOf(uiState.settings.shift42PagiEndMinutes) }
  var s42MalamStartMin by remember { mutableIntStateOf(uiState.settings.shift42MalamStartMinutes) }
  var s42MalamEndMin by remember { mutableIntStateOf(uiState.settings.shift42MalamEndMinutes) }

  var s52WorkStartMin by remember { mutableIntStateOf(uiState.settings.shift52WorkStartMinutes) }
  var s52WorkEndMin by remember { mutableIntStateOf(uiState.settings.shift52WorkEndMinutes) }
  var s52BreakText by remember { mutableStateOf(uiState.settings.shift52WorkBreakMinutes.toString()) }

  var policyBasis by remember { mutableStateOf(uiState.settings.otPolicy.legalBasis) }
  var policyWorkPattern by remember { mutableStateOf(uiState.settings.otPolicy.workTimePattern) }
  var policyDivisorText by remember { mutableStateOf(uiState.settings.otPolicy.hourlyDivisor.toString()) }
  var policyWageMode by remember { mutableStateOf(uiState.settings.otPolicy.wageComponentMode) }
  var policyIncludePending by remember {
    mutableStateOf(uiState.settings.otPolicy.includePendingOtInCalculation)
  }
  var policyFirstMultText by remember {
    mutableStateOf(uiState.settings.otPolicy.workdayFirstHourMultiplier.toString())
  }
  var policyNextMultText by remember {
    mutableStateOf(uiState.settings.otPolicy.workdayNextHoursMultiplier.toString())
  }
  var policySpecialMultText by remember {
    mutableStateOf(uiState.settings.otPolicy.companySpecialMultiplier.toString())
  }
  var policyNote by remember { mutableStateOf(uiState.settings.otPolicy.companyPolicyNote) }

  var showStartDatePicker by remember { mutableStateOf(false) }
  var showAddAllowanceDialog by remember { mutableStateOf(false) }
  var editingAllowance by remember { mutableStateOf<AllowanceEntity?>(null) }
  var showSignOutDialog by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var deleteConsentChecked by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.settings) {
    basicSalaryText =
      if (uiState.settings.basicSalary > 0L) uiState.settings.basicSalary.toString() else ""
    cutoffDay = uiState.settings.payrollCutoffDay
    bpjsKes = uiState.settings.enableBpjsKesehatan
    bpjsJht = uiState.settings.enableBpjsJht
    bpjsJp = uiState.settings.enableBpjsJp
    pph21 = uiState.settings.enablePph21
    pagiStartMin = uiState.settings.shift62PagiStartMinutes
    pagiEndMin = uiState.settings.shift62PagiEndMinutes
    soreStartMin = uiState.settings.shift62SoreStartMinutes
    soreEndMin = uiState.settings.shift62SoreEndMinutes
    malamStartMin = uiState.settings.shift62MalamStartMinutes
    malamEndMin = uiState.settings.shift62MalamEndMinutes
    s42PagiStartMin = uiState.settings.shift42PagiStartMinutes
    s42PagiEndMin = uiState.settings.shift42PagiEndMinutes
    s42MalamStartMin = uiState.settings.shift42MalamStartMinutes
    s42MalamEndMin = uiState.settings.shift42MalamEndMinutes
    s52WorkStartMin = uiState.settings.shift52WorkStartMinutes
    s52WorkEndMin = uiState.settings.shift52WorkEndMinutes
    s52BreakText = uiState.settings.shift52WorkBreakMinutes.toString()
    policyBasis = uiState.settings.otPolicy.legalBasis
    policyWorkPattern = uiState.settings.otPolicy.workTimePattern
    policyDivisorText = uiState.settings.otPolicy.hourlyDivisor.toString()
    policyWageMode = uiState.settings.otPolicy.wageComponentMode
    policyIncludePending = uiState.settings.otPolicy.includePendingOtInCalculation
    policyFirstMultText = uiState.settings.otPolicy.workdayFirstHourMultiplier.toString()
    policyNextMultText = uiState.settings.otPolicy.workdayNextHoursMultiplier.toString()
    policySpecialMultText = uiState.settings.otPolicy.companySpecialMultiplier.toString()
    policyNote = uiState.settings.otPolicy.companyPolicyNote
  }

  val activeGlobalCustomShift =
    if (!uiState.settings.useCustomShiftMode) {
      OtCalculator.resolveActiveGlobalCustomShift(
        uiState.settings,
        uiState.customShiftTypes.associateBy { it.cloudId },
      )
    } else null

  if (showStartDatePicker) {
    val pickerTitle =
      when {
        activeGlobalCustomShift != null ->
          if (isEn) "Choose Start Date (${activeGlobalCustomShift.name})"
          else "Pilih Tanggal Mulai (${activeGlobalCustomShift.name})"
        uiState.settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 ->
          if (isEn) "Choose Reference Start Date (Steady-Day (8j))"
          else "Pilih Tanggal Referensi Jadwal (Steady-Day (8j))"
        else ->
          if (isEn) "Choose Start Date (Morning Day 1)" else "Pilih Tanggal Mulai (Pagi Ke-1)"
      }
    ShiftDatePickerDialog(
      initialDate = uiState.settings.rotationStartDate,
      title = pickerTitle,
      onDateSelected = onSelectRotationStartDate,
      onDismiss = { showStartDatePicker = false },
    )
  }

  if (showAddAllowanceDialog || editingAllowance != null) {
    AllowanceEditorDialog(
      initial = editingAllowance,
      onSave = { id, name, amount, type ->
        onSaveAllowance(id, name, amount, type)
        showAddAllowanceDialog = false
        editingAllowance = null
      },
      onDismiss = {
        showAddAllowanceDialog = false
        editingAllowance = null
      },
    )
  }

  if (showSignOutDialog) {
    AlertDialog(
      onDismissRequest = { showSignOutDialog = false },
      containerColor = SettingsCardBg,
      titleContentColor = SettingsTextPrimary,
      textContentColor = SettingsTextSecondary,
      title = { Text(strings.settingsSignOutDialogTitle) },
      text = {
        Text("${strings.settingsSignOutDialogBody} (${uiState.userEmail}).")
      },
          confirmButton = {
        val tokens = LocalThemeTokens.current
        Button(
          onClick = {
            showSignOutDialog = false
            onSignOut()
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.dangerSolidBg, contentColor = tokens.onDangerSolid),
          modifier = Modifier.testTag("confirm_sign_out_button"),
        ) {
          Text(strings.confirmSignOut)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutDialog = false }) {
          Text(strings.cancel, color = SettingsTextSecondary)
        }
      },
    )
  }

  if (showDeleteAccountDialog) {
    val tokens = LocalThemeTokens.current
    val consentStatement =
      if (isEn) {
        "I agree to permanently delete the Google account connected to this app along with all associated data."
      } else {
        "Saya setuju menghapus akun Google yang terhubung di aplikasi ini beserta seluruh data terkait secara permanen."
      }
    val connectedEmailHint = uiState.userEmail.trim().ifBlank { "-" }
    AlertDialog(
      onDismissRequest = {
        showDeleteAccountDialog = false
        deleteConsentChecked = false
      },
      containerColor = tokens.modalBg,
      titleContentColor = SettingsTextPrimary,
      textContentColor = SettingsTextSecondary,
      modifier = Modifier.testTag("delete_account_dialog"),
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = tokens.dangerFg,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = if (isEn) "Account Deletion Warning" else "Peringatan Penghapusan Akun",
            fontWeight = FontWeight.Bold,
            color = tokens.dangerFg,
          )
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text =
              if (isEn) {
                "This action cannot be undone. All shift schedules, attendance logs, manual overtime, allowances, and reminders linked to your connected Google account ($connectedEmailHint) in Cloud Firestore and on this device will be permanently deleted."
              } else {
                "Tindakan ini tidak dapat dibatalkan. Seluruh jadwal shift, log kehadiran, lembur manual, tunjangan, dan pengingat pada akun Google yang terhubung ($connectedEmailHint) di Cloud Firestore serta perangkat ini akan dihapus permanen."
              },
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (deleteConsentChecked) tokens.successBg else tokens.dangerBg,
            border =
              BorderStroke(
                1.dp,
                if (deleteConsentChecked) tokens.successBorder else tokens.dangerBorder,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Checkbox) {
                  deleteConsentChecked = !deleteConsentChecked
                }
                .testTag("delete_account_consent_row"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Checkbox(
                checked = deleteConsentChecked,
                onCheckedChange = { deleteConsentChecked = it },
                colors =
                  CheckboxDefaults.colors(
                    checkedColor = tokens.successSolidBg,
                    checkmarkColor = tokens.onSuccessSolid,
                    uncheckedColor = tokens.dangerFg,
                  ),
                modifier = Modifier.testTag("delete_account_consent_checkbox"),
              )
              Column(
                modifier = Modifier.weight(1f).padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text =
                    if (isEn) "User Consent Agreement" else "Persetujuan Penghapusan Akun",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (deleteConsentChecked) tokens.successFg else tokens.dangerFg,
                )
                Text(
                  text = consentStatement,
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextPrimary,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (deleteConsentChecked) {
              val accepted = deleteConsentChecked
              showDeleteAccountDialog = false
              deleteConsentChecked = false
              onDeleteAccountWithConsent(accepted, consentStatement)
            }
          },
          enabled = deleteConsentChecked && !isDeletingAccount,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.dangerSolidBg,
              contentColor = tokens.onDangerSolid,
              disabledContainerColor = tokens.buttonDisabledBg,
              disabledContentColor = tokens.buttonDisabledFg,
            ),
          modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_account_button"),
        ) {
          Text(if (isEn) "Delete" else "Hapus", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showDeleteAccountDialog = false
            deleteConsentChecked = false
          },
          modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_delete_account_button"),
        ) {
          Text(if (isEn) "Cancel" else "Batal", color = SettingsTextSecondary, fontWeight = FontWeight.SemiBold)
        }
      },
    )
  }

  val parsedBasic = basicSalaryText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val fixedAllowanceSum =
    uiState.allowances
      .filter {
        AllowancePaymentType.fromNameOrDefault(it.paymentType) == AllowancePaymentType.MONTHLY_FIXED
      }
      .sumOf { it.amount }
  val otHourlyWageBase =
    if (policyWageMode == OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES) {
      parsedBasic + fixedAllowanceSum
    } else {
      parsedBasic
    }
  val previewHourly =
    kotlin.math.round(
      OtCalculator.computeHourlyWage(parsedBasic, fixedAllowanceSum, uiState.settings.otPolicy)
    ).toLong()

  Box(
    modifier = Modifier.fillMaxSize(),
  ) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    AnimatedContent(
      targetState = activeSubmenu,
      transitionSpec = {
        val enterOffset: (Int) -> Int = { fullWidth ->
          if (targetState != null) fullWidth / 8 else -fullWidth / 8
        }
        val exitOffset: (Int) -> Int = { fullWidth ->
          if (targetState != null) -fullWidth / 12 else fullWidth / 12
        }
        if (isAurora) {
          (fadeIn(com.example.ui.theme.AuroraMotion.cardSpring()) +
            slideInHorizontally(com.example.ui.theme.AuroraMotion.cardSpring(), enterOffset)) togetherWith
            (fadeOut(tween(150)) + slideOutHorizontally(tween(160), exitOffset))
        } else {
          (fadeIn(tween(180)) + slideInHorizontally(tween(200), enterOffset)) togetherWith
            (fadeOut(tween(140)) + slideOutHorizontally(tween(160), exitOffset))
        }
      },
      label = "settings_submenu_transition",
    ) { submenu ->
      if (submenu == null) {
        SettingsDashboardContent(
          uiState = uiState,
          onOpenSubmenu = { activeSubmenu = it },
          onSyncNow = onSyncNow,
          onRequestSignOut = { showSignOutDialog = true },
          onRequestDeleteAccount = {
            deleteConsentChecked = false
            showDeleteAccountDialog = true
          },
          isDeletingAccount = isDeletingAccount,
          onNavigateToDeveloper = onNavigateToDeveloper,
          onSaveDisplayName = onSaveDisplayName,
          onReopenSetupTutorial = onReopenSetupTutorial,
        )
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          val (headerTitle, headerSubtitle) =
            when (submenu) {
              SettingsSubmenu.SHIFT_PATTERN -> strings.settingsMenuShiftTitle to strings.settingsMenuShiftDesc
              SettingsSubmenu.SALARY_ALLOWANCES -> strings.settingsMenuSalaryTitle to strings.settingsMenuSalaryDesc
              SettingsSubmenu.OVERTIME -> strings.settingsMenuOvertimeTitle to strings.settingsMenuOvertimeDesc
              SettingsSubmenu.DEDUCTIONS_TAX -> strings.settingsMenuDeductionTitle to strings.settingsMenuDeductionDesc
              SettingsSubmenu.LEAVE -> strings.settingsMenuLeaveTitle to strings.settingsMenuLeaveDesc
              SettingsSubmenu.NOTIFICATIONS_REMINDERS -> strings.settingsMenuRemindersTitle to strings.settingsMenuRemindersDesc
              SettingsSubmenu.APPEARANCE -> strings.settingsMenuAppearanceTitle to strings.settingsMenuAppearanceDesc
              SettingsSubmenu.LANGUAGE -> strings.settingsMenuLanguageTitle to strings.settingsMenuLanguageDesc
              SettingsSubmenu.DATA_BACKUP -> strings.settingsMenuBackupTitle to strings.settingsMenuBackupDesc
              SettingsSubmenu.ABOUT -> strings.settingsMenuAboutTitle to strings.settingsMenuAboutDesc
              SettingsSubmenu.INBOX -> strings.settingsMenuInboxTitle to strings.settingsMenuInboxDesc
              SettingsSubmenu.FEEDBACK_SUPPORT -> strings.settingsMenuFeedbackTitle to strings.settingsMenuFeedbackDesc
            }

          SettingsSubmenuTopHeader(
            title = headerTitle,
            subtitle = headerSubtitle,
            backContentDescription = strings.settingsBackToDashboardDesc,
            onBack = { activeSubmenu = null },
          )

          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (submenu) {
              SettingsSubmenu.SHIFT_PATTERN ->
                ShiftPatternSubmenuContent(
                  uiState = uiState,
                  pagiStartMin = pagiStartMin,
                  pagiEndMin = pagiEndMin,
                  soreStartMin = soreStartMin,
                  soreEndMin = soreEndMin,
                  malamStartMin = malamStartMin,
                  malamEndMin = malamEndMin,
                  onUpdateTimes = { ps, pe, ss, se, ms, me ->
                    pagiStartMin = ps
                    pagiEndMin = pe
                    soreStartMin = ss
                    soreEndMin = se
                    malamStartMin = ms
                    malamEndMin = me
                  },
                  onOpenStartDatePicker = { showStartDatePicker = true },
                  onSetShiftPatternSystem = onSetShiftPatternSystem,
                  onSetShift62StartPhase = onSetShift62StartPhase,
                  onSaveShift62Times = onSaveShift62Times,
                  s42PagiStartMin = s42PagiStartMin,
                  s42PagiEndMin = s42PagiEndMin,
                  s42MalamStartMin = s42MalamStartMin,
                  s42MalamEndMin = s42MalamEndMin,
                  onUpdateShift42Times = { ps, pe, ms, me ->
                    s42PagiStartMin = ps
                    s42PagiEndMin = pe
                    s42MalamStartMin = ms
                    s42MalamEndMin = me
                  },
                  onSaveShift42Times = onSaveShift42Times,
                  s52WorkStartMin = s52WorkStartMin,
                  s52WorkEndMin = s52WorkEndMin,
                  s52BreakText = s52BreakText,
                  onUpdateShift52Times = { ws, we, brk ->
                    s52WorkStartMin = ws
                    s52WorkEndMin = we
                    s52BreakText = brk
                  },
                  onSaveShift52Times = onSaveShift52Times,
                  onSelectGlobalCustomShift = onSelectGlobalCustomShift,
                  onOpenCustomShift = onOpenCustomShift,
                  onShowFeedback = onShowFeedback,
                )

              SettingsSubmenu.SALARY_ALLOWANCES ->
                SalaryAllowancesSubmenuContent(
                  uiState = uiState,
                  basicSalaryText = basicSalaryText,
                  onBasicSalaryTextChange = { basicSalaryText = it },
                  cutoffDay = cutoffDay,
                  onCutoffDayChange = { cutoffDay = it },
                  previewHourly = previewHourly,
                  onSaveBasicSalary = onSaveBasicSalary,
                  onOpenAddAllowance = { showAddAllowanceDialog = true },
                  onEditAllowance = { editingAllowance = it },
                  onDeleteAllowance = onDeleteAllowance,
                  onSaveCutoffDay = onSaveCutoffDay,
                  onSaveShowSalaryFeatures = onSaveShowSalaryFeatures,
                  onShowFeedback = onShowFeedback,
                  onSavePaydayDayOfMonth = onSavePaydayDayOfMonth,
                )

              SettingsSubmenu.OVERTIME ->
                OvertimeSubmenuContent(
                  shiftPatternSystem = uiState.settings.shiftPatternSystem,
                  hourlyWageBase = otHourlyWageBase,
                  policyBasis = policyBasis,
                  onPolicyBasisChange = { policyBasis = it },
                  policyWorkPattern = policyWorkPattern,
                  onPolicyWorkPatternChange = { policyWorkPattern = it },
                  policyWageMode = policyWageMode,
                  onPolicyWageModeChange = { policyWageMode = it },
                  policyDivisorText = policyDivisorText,
                  onPolicyDivisorChange = { policyDivisorText = it },
                  policyFirstMultText = policyFirstMultText,
                  onPolicyFirstMultChange = { policyFirstMultText = it },
                  policyNextMultText = policyNextMultText,
                  onPolicyNextMultChange = { policyNextMultText = it },
                  policySpecialMultText = policySpecialMultText,
                  onPolicySpecialMultChange = { policySpecialMultText = it },
                  policyIncludePending = policyIncludePending,
                  onPolicyIncludePendingChange = { policyIncludePending = it },
                  policyNote = policyNote,
                  onPolicyNoteChange = { policyNote = it },
                  onSaveOtPolicy = onSaveOtPolicy,
                  onShowFeedback = onShowFeedback,
                )

              SettingsSubmenu.DEDUCTIONS_TAX ->
                DeductionsTaxSubmenuContent(
                  bpjsKes = bpjsKes,
                  bpjsJht = bpjsJht,
                  bpjsJp = bpjsJp,
                  pph21 = pph21,
                  onUpdateDeductions = { k, j, p, tax ->
                    bpjsKes = k
                    bpjsJht = j
                    bpjsJp = p
                    pph21 = tax
                    onSaveDeductionToggles(k, j, p, tax)
                  },
                )

              SettingsSubmenu.LEAVE ->
                LeaveSubmenuContent(
                  uiState = uiState,
                  onSaveAnnualLeaveSettings = onSaveAnnualLeaveSettings,
                  onAddAnnualLeaveQuota = onAddAnnualLeaveQuota,
                  onApplyLeaveForDate = onApplyLeaveForDate,
                  onDeleteLeaveDate = onDeleteLeaveDate,
                  onShowFeedback = onShowFeedback,
                )

              SettingsSubmenu.NOTIFICATIONS_REMINDERS ->
                RemindersScreen(
                  uiState = uiState,
                  onGenerateMonthReminders = onGenerateMonthReminders,
                  onToggleReminder = onToggleReminder,
                  onDeleteReminder = onDeleteReminder,
                  onSendTestNotification = onSendTestNotification,
                  onSelectReminderSound = onSelectReminderSound,
                  onSelectReminderMinutes = onSelectReminderMinutes,
                )

              SettingsSubmenu.APPEARANCE ->
                AppearanceSubmenuContent(
                  uiState = uiState,
                  onSaveThemeMode = onSaveThemeMode,
                  onSaveLiquidGlassEnabled = onSaveLiquidGlassEnabled,
                  onSaveGlassTransparencyForTheme = onSaveGlassTransparencyForTheme,
                  onResetGlassTransparencyLevels = onResetGlassTransparencyLevels,
                  onSaveTextScale = onSaveTextScale,
                  onShowFeedback = onShowFeedback,
                  onToggleIosAurora = onToggleIosAurora,
                  onUnlockIosAurora = onUnlockIosAurora,
                  onApplyThemePreset = onApplyThemeSelection,
                  onTogglePremiumTheme = onTogglePremiumTheme,
                  onUnlockPremiumTheme = onUnlockPremiumTheme,
                  onSaveHomeHeroCardStyle = onSaveHomeHeroCardStyle,
                )

              SettingsSubmenu.LANGUAGE ->
                LanguageSubmenuContent(
                  currentLanguage = uiState.settings.appLanguage,
                  onSaveLanguage = onSaveLanguage,
                  onShowFeedback = onShowFeedback,
                )

              SettingsSubmenu.DATA_BACKUP ->
                DataBackupSubmenuContent(
                  uiState = uiState,
                  onSyncNow = onSyncNow,
                  onRequestSignOut = { showSignOutDialog = true },
                  onOpenMembership = onOpenMembership,
                  isDeletingAccount = isDeletingAccount,
                  onRequestDeleteAccount = {
                    deleteConsentChecked = false
                    showDeleteAccountDialog = true
                  },
                )

              SettingsSubmenu.ABOUT ->
                AboutSubmenuContent(
                  appVersionName = uiState.effectiveVersionName,
                  onOpenMembership = onOpenMembership,
                )

              SettingsSubmenu.INBOX ->
                InboxSubmenuContent(
                  uiState = uiState,
                  onMarkInboxRead = onMarkInboxRead,
                  onOpenFeedbackSubmenu = { activeSubmenu = SettingsSubmenu.FEEDBACK_SUPPORT },
                )

              SettingsSubmenu.FEEDBACK_SUPPORT ->
                FeedbackSupportSubmenuContent(
                  uiState = uiState,
                  onSubmitSupportTicket = onSubmitSupportTicket,
                )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSubmenuTopHeader(
  title: String,
  @Suppress("UNUSED_PARAMETER") subtitle: String,
  backContentDescription: String,
  onBack: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().background(Color.Transparent),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val isAuroraHeader = LocalIosAuroraEnabled.current
      IconButton(
        onClick = onBack,
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(SettingsCardBg)
            .then(
              if (isAuroraHeader) Modifier.border(rememberAuroraBorderStroke(), CircleShape)
              else Modifier.border(1.dp, SettingsBorderSubtle, CircleShape)
            )
            .testTag("settings_submenu_back_button"),
      ) {
        Icon(
          imageVector = LucideIcons.ArrowLeft,
          contentDescription = backContentDescription,
          tint = SettingsTextPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = SettingsTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
    }
    HorizontalDivider(color = SettingsBorderSubtle)
  }
}

@Composable
private fun SettingsDashboardContent(
  uiState: CalendarUiState,
  onOpenSubmenu: (SettingsSubmenu) -> Unit,
  onSyncNow: () -> Unit,
  onRequestSignOut: () -> Unit,
  onRequestDeleteAccount: () -> Unit = {},
  isDeletingAccount: Boolean = false,
  onNavigateToDeveloper: () -> Unit,
  onSaveDisplayName: (String) -> Unit = {},
  onReopenSetupTutorial: () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH

  val activeDeductionCount =
    listOf(
      uiState.settings.enableBpjsKesehatan,
      uiState.settings.enableBpjsJht,
      uiState.settings.enableBpjsJp,
      uiState.settings.enablePph21,
    ).count { it }

  val activeThemeId = LocalAppThemeId.current
  val appearanceSummary =
    buildString {
      when (activeThemeId) {
        AppThemeId.IOS_AURORA -> {
          append(strings.settingsIosAuroraTitle)
          append(" • ")
        }
        AppThemeId.INDUSTRIAL_COMMAND -> {
          append(strings.settingsIndustrialCommandTitle)
          append(" • ")
        }
        AppThemeId.PASTEL_DREAM -> {
          append(strings.settingsPastelDreamTitle)
          append(" • ")
        }
        AppThemeId.OBSIDIAN_YELLOW_GLASS -> {
          append(strings.settingsObsidianYellowTitle)
          append(" • ")
        }
        AppThemeId.DEFAULT -> Unit
      }
      append(strings.themeModeLabel(uiState.settings.themeMode))
      if (uiState.settings.liquidGlassEnabled) {
        val levelPct =
          (uiState.settings.liquidGlassTransparencyLevels.levelFor(
            uiState.settings.themePreset,
            uiState.isIosAuroraActive,
          ) * 100f).toInt()
        append(" • ")
        append("${strings.settingsLiquidGlassActiveLabel} ($levelPct%)")
      }
      append(" • ")
      append(uiState.settings.textScale.label)
    }

  val effectiveDisplayName =
    uiState.settings.userName.trim().ifBlank {
      uiState.userDisplayName.ifBlank {
        uiState.userEmail.substringBefore("@").ifBlank { strings.defaultMemberName }
      }
    }
  var showEditDisplayNameDialog by remember { mutableStateOf(false) }
  var draftDisplayName by remember(effectiveDisplayName) { mutableStateOf(effectiveDisplayName) }

  if (showEditDisplayNameDialog) {
    Dialog(
      onDismissRequest = { showEditDisplayNameDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = SettingsCardBg,
        border = BorderStroke(1.dp, SettingsBorderSubtle),
        modifier =
          Modifier.widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .testTag("edit_display_name_dialog"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = strings.settingsEditDisplayNameTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
          )
          OutlinedTextField(
            value = draftDisplayName,
            onValueChange = { if (it.length <= 40) draftDisplayName = it },
            label = { Text(strings.settingsEditDisplayNameLabel) },
            singleLine = true,
            colors = darkOutlinedFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("display_name_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { showEditDisplayNameDialog = false },
              modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_display_name_button"),
            ) {
              Text(strings.cancel, color = SettingsTextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = {
                val cleaned = draftDisplayName.trim()
                if (cleaned.isNotEmpty()) {
                  onSaveDisplayName(cleaned)
                  showEditDisplayNameDialog = false
                }
              },
              enabled = draftDisplayName.trim().isNotEmpty(),
              colors = darkPrimaryButtonColors(),
              modifier = Modifier.heightIn(min = 48.dp).testTag("save_display_name_button"),
            ) {
              Text(strings.save)
            }
          }
        }
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("settings_dashboard_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Header
    item {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = strings.settingsHeaderTitle,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
          color = SettingsTextPrimary,
          modifier = Modifier.testTag("settings_header_title"),
        )
        Text(
          text = strings.settingsHeaderSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = SettingsTextSecondary,
          modifier = Modifier.testTag("settings_header_subtitle"),
        )
      }
    }

    // 2. Account & Storage Status Card
    item {
      SettingsAccountCard(
        uiState = uiState,
        onSyncNow = onSyncNow,
        onRequestSignOut = onRequestSignOut,
        onNavigateToDeveloper = onNavigateToDeveloper,
        onRequestEditDisplayName = {
          draftDisplayName = effectiveDisplayName
          showEditDisplayNameDialog = true
        },
      )
    }

    // 3. Pengaturan Utama (4 menu navigasi)
    item {
      SettingsSectionLabel(text = strings.settingsSectionMain)
    }
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val activeGlobal =
          if (!uiState.settings.useCustomShiftMode) {
            OtCalculator.resolveActiveGlobalCustomShift(
              uiState.settings,
              uiState.customShiftTypes.associateBy { it.cloudId },
            )
          } else null
        val shiftSummaryValue =
          if (!uiState.settings.isShiftScheduleConfigured && !uiState.settings.useCustomShiftMode) {
            if (isEn) "Not configured yet" else "Belum diatur"
          } else {
            val shiftSummaryLabel =
              when {
                uiState.settings.useCustomShiftMode -> strings.customShiftTitle
                activeGlobal != null -> activeGlobal.name
                else -> strings.shiftPatternShort(uiState.settings.shiftPatternSystem)
              }
            "$shiftSummaryLabel • ${uiState.settings.rotationStartDate.formatShort(strings.language)}"
          }
        SettingsDashboardMenuCard(
          icon = LucideIcons.CalendarClock,
          iconTint = SettingsAccentCyan,
          title = strings.settingsMenuShiftTitle,
          description = strings.settingsMenuShiftDesc,
          summaryValue = shiftSummaryValue,
          tag = "settings_menu_shift",
          onClick = { onOpenSubmenu(SettingsSubmenu.SHIFT_PATTERN) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.Wallet,
          iconTint = SettingsAccentEmerald,
          title = strings.settingsMenuSalaryTitle,
          description = strings.settingsMenuSalaryDesc,
          summaryValue =
            if (uiState.settings.showSalaryFeatures) {
              if (uiState.settings.basicSalary > 0L) formatRupiah(uiState.settings.basicSalary)
              else if (isEn) "Not configured yet" else "Belum diatur"
            } else {
              if (isEn) "Hidden (Schedule only)" else "Mode Jadwal Saja"
            },
          tag = "settings_menu_salary",
          onClick = { onOpenSubmenu(SettingsSubmenu.SALARY_ALLOWANCES) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.Clock,
          iconTint = SettingsAccentCyan,
          title = strings.settingsMenuOvertimeTitle,
          description = strings.settingsMenuOvertimeDesc,
          summaryValue =
            "${strings.otLegalBasisShort(uiState.settings.otPolicy.legalBasis)} • ÷${uiState.settings.otPolicy.hourlyDivisor}",
          tag = "settings_menu_overtime",
          onClick = { onOpenSubmenu(SettingsSubmenu.OVERTIME) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.Percent,
          iconTint = SettingsAccentEmerald,
          title = strings.settingsMenuDeductionTitle,
          description = strings.settingsMenuDeductionDesc,
          summaryValue =
            if (activeDeductionCount == 0) {
              if (isEn) "All off" else "Nonaktif"
            } else {
              if (isEn) "$activeDeductionCount active" else "$activeDeductionCount aktif"
            },
          tag = "settings_menu_deductions",
          onClick = { onOpenSubmenu(SettingsSubmenu.DEDUCTIONS_TAX) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.CalendarCheck,
          iconTint = SettingsAccentCyan,
          title = strings.settingsMenuLeaveTitle,
          description = strings.settingsMenuLeaveDesc,
          summaryValue =
            if (isEn) {
              "Remaining ${uiState.leaveSummary.remainingAnnualDays} / ${uiState.leaveSummary.totalAnnualQuota} d"
            } else {
              "Sisa ${uiState.leaveSummary.remainingAnnualDays} / ${uiState.leaveSummary.totalAnnualQuota} hr"
            },
          tag = "settings_menu_leave",
          onClick = { onOpenSubmenu(SettingsSubmenu.LEAVE) },
        )
      }
    }

    // 4. Personalisasi (2 menu navigasi saja)
    item {
      Spacer(Modifier.height(2.dp))
      SettingsSectionLabel(text = strings.settingsSectionPersonalization)
    }
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsDashboardMenuCard(
          icon = LucideIcons.Palette,
          iconTint = SettingsAccentCyan,
          title = strings.settingsMenuAppearanceTitle,
          description = strings.settingsMenuAppearanceDesc,
          summaryValue = appearanceSummary,
          tag = "settings_menu_appearance",
          onClick = { onOpenSubmenu(SettingsSubmenu.APPEARANCE) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.Languages,
          iconTint = SettingsAccentEmerald,
          title = strings.settingsMenuLanguageTitle,
          description = strings.settingsMenuLanguageDesc,
          summaryValue = uiState.settings.appLanguage.label,
          tag = "settings_menu_language",
          onClick = { onOpenSubmenu(SettingsSubmenu.LANGUAGE) },
        )
      }
    }

    // 5. Lainnya
    item {
      Spacer(Modifier.height(2.dp))
      SettingsSectionLabel(text = strings.settingsSectionOther)
    }
    item {
      val activeReminderCount = uiState.reminders.count { it.isEnabled }
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsDashboardMenuCard(
          icon = LucideIcons.Bell,
          iconTint = SettingsAccentEmerald,
          title = strings.settingsMenuRemindersTitle,
          description = strings.settingsMenuRemindersDesc,
          summaryValue =
            if (activeReminderCount == 0) {
              if (isEn) "No active alarms" else "Belum aktif"
            } else {
              if (isEn) "$activeReminderCount active" else "$activeReminderCount aktif"
            },
          tag = "settings_menu_reminders",
          onClick = { onOpenSubmenu(SettingsSubmenu.NOTIFICATIONS_REMINDERS) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.DatabaseBackup,
          iconTint = SettingsAccentCyan,
          title = strings.settingsMenuBackupTitle,
          description = strings.settingsMenuBackupDesc,
          summaryValue =
            buildString {
              val cloudLabel =
                when (uiState.cloudSyncStatus) {
                  CloudSyncStatus.SYNCED -> if (isEn) "Cloud Synced" else "Cloud Tersinkron"
                  CloudSyncStatus.SYNCING -> if (isEn) "Syncing..." else "Menyinkronkan..."
                  CloudSyncStatus.OFFLINE -> if (isEn) "Offline Cache" else "Mode Offline"
                  CloudSyncStatus.ERROR -> if (isEn) "Sync Error" else "Gagal Sinkron"
                }
              append(
                if (uiState.isDeveloperAccount) {
                  val rolePrefix =
                    if (uiState.developerCenterState.access.isOwnerDeveloper) "Owner"
                    else "Admin"
                  "$rolePrefix • $cloudLabel"
                } else {
                  cloudLabel
                }
              )
            },
          tag = "settings_menu_backup",
          onClick = { onOpenSubmenu(SettingsSubmenu.DATA_BACKUP) },
        )
        SettingsDashboardMenuCard(
          icon = LucideIcons.Info,
          iconTint = SettingsAccentEmerald,
          title = strings.settingsMenuAboutTitle,
          description = strings.settingsMenuAboutDesc,
          summaryValue = "v${uiState.effectiveVersionName} • ${strings.settingsAboutDevByQ}",
          tag = "settings_menu_about",
          onClick = { onOpenSubmenu(SettingsSubmenu.ABOUT) },
        )
        val unreadInboxCount = uiState.userInboxMessages.count { !it.isRead }
        val activeAnnouncementsCount =
          if (uiState.developerCenterState.featureFlags.enableInAppAnnouncements) {
            uiState.userAnnouncements.size
          } else {
            0
          }
        val inboxSummary =
          when {
            unreadInboxCount > 0 ->
              if (isEn) "$unreadInboxCount new message(s)" else "$unreadInboxCount pesan baru"
            uiState.userInboxMessages.isNotEmpty() ->
              if (isEn) "${uiState.userInboxMessages.size} message(s)" else "${uiState.userInboxMessages.size} pesan tersimpan"
            activeAnnouncementsCount > 0 ->
              if (isEn) "$activeAnnouncementsCount announcement(s)" else "$activeAnnouncementsCount pengumuman aktif"
            else ->
              if (isEn) "No messages yet" else "Belum ada pesan"
          }
        SettingsDashboardMenuCard(
          icon = LucideIcons.Mail,
          iconTint = SettingsAccentEmerald,
          title = strings.settingsMenuInboxTitle,
          description = strings.settingsMenuInboxDesc,
          summaryValue = inboxSummary,
          tag = "settings_menu_inbox",
          onClick = { onOpenSubmenu(SettingsSubmenu.INBOX) },
        )
        val ticketsCount = uiState.userSupportTickets.size
        SettingsDashboardMenuCard(
          icon = LucideIcons.MessageSquare,
          iconTint = SettingsAccentCyan,
          title = strings.settingsMenuFeedbackTitle,
          description = strings.settingsMenuFeedbackDesc,
          summaryValue =
            if (ticketsCount > 0) {
              if (isEn) "$ticketsCount sent ticket(s)" else "$ticketsCount tiket terkirim"
            } else {
              if (isEn) "Send to Owner Developer & Admin" else "Kirim ke Owner Developer & Admin"
            },
          tag = "settings_menu_feedback_support",
          onClick = { onOpenSubmenu(SettingsSubmenu.FEEDBACK_SUPPORT) },
        )

        val setupReady =
          uiState.settings.isShiftScheduleConfigured &&
            (uiState.settings.isSalaryConfigured || !uiState.settings.showSalaryFeatures)
        SettingsDashboardMenuCard(
          icon = Icons.Default.AutoAwesome,
          iconTint = SettingsAccentEmerald,
          title = if (isEn) "Initial Setup Guide" else "Panduan Pengaturan Awal",
          description =
            if (isEn) "Guided tutorial for shift pattern, hours & basic salary"
            else "Tuntunan langkah demi langkah atur jadwal shift, jam kerja & gaji pokok",
          summaryValue =
            if (setupReady) {
              if (isEn) "Ready" else "Siap"
            } else {
              if (isEn) "Needs setup" else "Perlu diatur"
            },
          tag = "settings_menu_setup_tutorial",
          onClick = onReopenSetupTutorial,
        )

        Spacer(Modifier.height(6.dp))

        val tokens = LocalThemeTokens.current
        Button(
          onClick = onRequestDeleteAccount,
          enabled = !isDeletingAccount,
          shape = RoundedCornerShape(tokens.cardCornerDp.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.dangerSolidBg,
              contentColor = tokens.onDangerSolid,
              disabledContainerColor = tokens.dangerSolidBg.copy(alpha = 0.55f),
              disabledContentColor = tokens.onDangerSolid.copy(alpha = 0.8f),
            ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 56.dp)
              .testTag("settings_delete_account_request_button"),
        ) {
          Icon(
            imageVector = Icons.Default.DeleteForever,
            contentDescription = if (isEn) "Account Deletion Request" else "Permintaan Penghapusan Akun",
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = if (isEn) "Account Deletion Request" else "Permintaan Penghapusan Akun",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsAccountCard(
  uiState: CalendarUiState,
  onSyncNow: () -> Unit,
  onRequestSignOut: () -> Unit,
  onNavigateToDeveloper: () -> Unit,
  onRequestEditDisplayName: () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val effectiveDisplayName =
    uiState.settings.userName.trim().ifBlank {
      uiState.userDisplayName.ifBlank {
        uiState.userEmail.substringBefore("@").ifBlank { strings.defaultMemberName }
      }
    }

  SettingsSurfaceCard(
    modifier = Modifier.testTag("settings_login_card"),
    borderColor = SettingsAccentEmerald.copy(alpha = 0.34f),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      SettingsAccentCyan.copy(alpha = 0.22f),
                      SettingsAccentEmerald.copy(alpha = 0.22f),
                    )
                )
              )
              .border(
                1.dp,
                SettingsAccentEmerald.copy(alpha = 0.55f),
                CircleShape,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = LucideIcons.User,
            contentDescription = null,
            tint = SettingsAccentEmerald,
            modifier = Modifier.size(22.dp),
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = effectiveDisplayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SettingsTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("settings_display_name_text"),
          )
          Text(
            text = uiState.userEmail.ifBlank { strings.settingsGoogleConnectedTitle },
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onRequestEditDisplayName,
          modifier = Modifier.size(48.dp).testTag("edit_display_name_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = strings.settingsEditDisplayNameDesc,
            tint = SettingsAccentCyan,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Google Sync Status Pill
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SettingsInnerBg,
        border = BorderStroke(1.dp, SettingsBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val tokens = LocalThemeTokens.current
          val (cloudTint, cloudStatusText) =
            when (uiState.cloudSyncStatus) {
              CloudSyncStatus.SYNCED ->
                SettingsAccentEmerald to strings.settingsSyncedGoogleAccount
              CloudSyncStatus.SYNCING ->
                SettingsAccentCyan to "${strings.settingsSyncedGoogleAccount} (${strings.settingsSyncingDefault})"
              CloudSyncStatus.OFFLINE ->
                tokens.warningFg to
                  if (isEn) "${strings.settingsSyncedGoogleAccount} • Offline cache"
                  else "${strings.settingsSyncedGoogleAccount} • Mode offline"
              CloudSyncStatus.ERROR ->
                SettingsDangerRed to
                  if (isEn) "${strings.settingsSyncedGoogleAccount} • Sync retry needed"
                  else "${strings.settingsSyncedGoogleAccount} • Perlu sinkronisasi ulang"
            }
          Icon(
            imageVector = LucideIcons.DatabaseBackup,
            contentDescription = null,
            tint = cloudTint,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = cloudStatusText,
            style = MaterialTheme.typography.bodySmall,
            color = SettingsTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("settings_sync_status_text"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val tokens = LocalThemeTokens.current
        Button(
          onClick = onSyncNow,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          modifier = Modifier.weight(1f).testTag("sync_now_button"),
        ) {
          Icon(
            imageVector = LucideIcons.RefreshCw,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(strings.settingsSyncNowBtn, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        OutlinedButton(
          onClick = onRequestSignOut,
          border = BorderStroke(1.dp, SettingsDangerRed.copy(alpha = 0.5f)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = LucideIcons.LogOut,
            contentDescription = null,
            tint = SettingsDangerRed,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = strings.settingsSignOutBtn,
            color = SettingsDangerRed,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
          )
        }
      }

      // Server-Authoritative Staff & Owner Gate
      if (uiState.isDeveloperAccount) {
        HorizontalDivider(color = SettingsBorderSubtle)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SettingsInnerBg,
          border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.4f)),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onNavigateToDeveloper)
              .testTag("open_developer_menu_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.AdminPanelSettings,
              contentDescription = null,
              tint = SettingsAccentCyan,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.settingsDevTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text = uiState.userEmail.ifBlank { uiState.developerCenterState.access.email.ifBlank { "-" } },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            val badgeText =
              when (uiState.developerCenterState.access.role) {
                com.example.data.model.DevRole.OWNER_DEVELOPER -> "OWNER"
                com.example.data.model.DevRole.ADMIN -> "ADMIN"
                com.example.data.model.DevRole.ADMIN_OPERATIONAL -> "ADMIN OPS"
                com.example.data.model.DevRole.NONE -> "DEV"
              }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = SettingsAccentCyan.copy(alpha = 0.18f),
              modifier = Modifier.testTag("settings_developer_badge"),
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = SettingsAccentCyan,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Icon(
              imageVector = LucideIcons.ChevronRight,
              contentDescription = null,
              tint = SettingsTextSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.9.sp),
    fontWeight = FontWeight.Bold,
    color = SettingsTextSecondary,
    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
  )
}

@Composable
private fun SettingsDashboardMenuCard(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  @Suppress("UNUSED_PARAMETER") description: String,
  summaryValue: String,
  tag: String,
  onClick: () -> Unit,
) {
  SettingsSurfaceCard(
    modifier =
      Modifier.clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(iconTint.copy(alpha = 0.14f))
            .border(1.dp, iconTint.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(21.dp),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = SettingsTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = summaryValue,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
          fontWeight = FontWeight.Medium,
          color = iconTint,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = LucideIcons.ChevronRight,
        contentDescription = null,
        tint = SettingsTextSecondary,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
