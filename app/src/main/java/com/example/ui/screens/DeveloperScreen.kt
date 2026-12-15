package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.model.AccountDeletionRequestRecord
import com.example.data.model.AccountDeletionRequestStatus
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.DevRole
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.MaintenanceConfig
import com.example.data.model.OvertimeRuleType
import com.example.data.model.PromoVoucher
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ReleaseVersionRecord
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftHoursMode
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.data.model.UserAccountStatus
import com.example.ui.screens.developer.DeveloperCenterScreen
import com.example.ui.viewmodel.CalendarUiState

@Composable
fun DeveloperScreen(
  uiState: CalendarUiState,
  onNavigateBack: () -> Unit,
  onRefreshStats: () -> Unit,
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
  onSelectSubmenu: (DeveloperSubmenu) -> Unit = {},
  onLookupAdminEmail: (String) -> Unit = {},
  onClearAdminLookup: () -> Unit = {},
  onAddAdmin: (RegisteredUserRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit = { _, _, _, _ -> },
  onUpdateAdminRoleAndPermissions: (AdminAccountRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit = { _, _, _, _ -> },
  onSetAdminStatus: (AdminAccountRecord, AdminAccountStatus) -> Unit = { _, _ -> },
  onRevokeAdminAccess: (AdminAccountRecord, () -> Unit) -> Unit = { _, _ -> },
  onUpdateUserStatus: (RegisteredUserRecord, UserAccountStatus, String) -> Unit = { _, _, _ -> },
  onSendDonorAppreciation: (RegisteredUserRecord, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
  onSavePromoVoucher: (PromoVoucher, () -> Unit) -> Unit = { _, _ -> },
  onSaveAnnouncement: (AppAnnouncement, () -> Unit) -> Unit = { _, _ -> },
  onDeleteAnnouncement: (AppAnnouncement) -> Unit = {},
  onUpdateSupportTicket: (SupportTicket, SupportTicketStatus, String, () -> Unit) -> Unit = { _, _, _, _ -> },
  onSaveFeatureFlags: (FeatureFlagsConfig) -> Unit = {},
  onSaveMaintenance: (MaintenanceConfig) -> Unit = {},
  onCreateBackup: (String) -> Unit = {},
  onSaveReleaseVersion: (ReleaseVersionRecord) -> Unit = {},
  onReauthenticateOwner: () -> Unit = {},
  onSendDirectMessage: (String, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
  onDeleteUser: (RegisteredUserRecord) -> Unit = {},
  onExportFinanceReport: (String) -> Unit = {},
  onSaveCustomShiftFull: ((CustomShiftTypeEntity) -> Unit)? = null,
  onUpdateAccountDeletionRequestStatus: (
    AccountDeletionRequestRecord,
    AccountDeletionRequestStatus,
    String,
    () -> Unit,
  ) -> Unit = { _, _, _, _ -> },
) {
  DeveloperCenterScreen(
    uiState = uiState,
    onNavigateBack = onNavigateBack,
    onRefreshAll = onRefreshStats,
    onSelectSubmenu = onSelectSubmenu,
    onLookupAdminEmail = onLookupAdminEmail,
    onClearAdminLookup = onClearAdminLookup,
    onAddAdmin = onAddAdmin,
    onUpdateAdminRoleAndPermissions = onUpdateAdminRoleAndPermissions,
    onSetAdminStatus = onSetAdminStatus,
    onRevokeAdminAccess = onRevokeAdminAccess,
    onUpdateUserStatus = onUpdateUserStatus,
    onSendDonorAppreciation = onSendDonorAppreciation,
    onSavePromoVoucher = onSavePromoVoucher,
    onSaveAnnouncement = onSaveAnnouncement,
    onDeleteAnnouncement = onDeleteAnnouncement,
    onUpdateSupportTicket = onUpdateSupportTicket,
    onSaveFeatureFlags = onSaveFeatureFlags,
    onSaveCustomShift = onSaveCustomShift,
    onToggleCustomShift = onToggleCustomShift,
    onDeleteCustomShift = onDeleteCustomShift,
    onSaveMaintenance = onSaveMaintenance,
    onCreateBackup = onCreateBackup,
    onSaveReleaseVersion = onSaveReleaseVersion,
    onReauthenticateOwner = onReauthenticateOwner,
    onSendDirectMessage = onSendDirectMessage,
    onDeleteUser = onDeleteUser,
    onExportFinanceReport = onExportFinanceReport,
    onSaveCustomShiftFull = onSaveCustomShiftFull,
    onUpdateAccountDeletionRequestStatus = onUpdateAccountDeletionRequestStatus,
  )
}
