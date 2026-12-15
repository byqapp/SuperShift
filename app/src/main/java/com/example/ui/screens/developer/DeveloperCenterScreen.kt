package com.example.ui.screens.developer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.model.AccountDeletionRequestRecord
import com.example.data.model.AccountDeletionRequestStatus
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCategory
import com.example.data.model.DeveloperCenterUiState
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
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.viewmodel.CalendarUiState
import kotlinx.coroutines.launch

@Composable
fun DeveloperCenterScreen(
  uiState: CalendarUiState,
  onNavigateBack: () -> Unit,
  onRefreshAll: () -> Unit,
  onSelectSubmenu: (DeveloperSubmenu) -> Unit,
  onLookupAdminEmail: (String) -> Unit,
  onClearAdminLookup: () -> Unit,
  onAddAdmin: (RegisteredUserRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit,
  onUpdateAdminRoleAndPermissions: (AdminAccountRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit,
  onSetAdminStatus: (AdminAccountRecord, AdminAccountStatus) -> Unit,
  onRevokeAdminAccess: (AdminAccountRecord, () -> Unit) -> Unit,
  onUpdateUserStatus: (RegisteredUserRecord, UserAccountStatus, String) -> Unit,
  onSendDonorAppreciation: (RegisteredUserRecord, String, String, () -> Unit) -> Unit,
  onSavePromoVoucher: (PromoVoucher, () -> Unit) -> Unit,
  onSaveAnnouncement: (AppAnnouncement, () -> Unit) -> Unit,
  onDeleteAnnouncement: (AppAnnouncement) -> Unit,
  onUpdateSupportTicket: (SupportTicket, SupportTicketStatus, String, () -> Unit) -> Unit,
  onSaveFeatureFlags: (FeatureFlagsConfig) -> Unit,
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
  onSaveMaintenance: (MaintenanceConfig) -> Unit,
  onCreateBackup: (String) -> Unit,
  onSaveReleaseVersion: (ReleaseVersionRecord) -> Unit,
  onReauthenticateOwner: () -> Unit,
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
  BackHandler(onBack = onNavigateBack)

  val devState = uiState.developerCenterState
  val access = devState.access
  val sessionDenied =
    uiState.sessionState != null && !uiState.sessionAccess.canAccessDeveloperCenter

  // Hard security gate: Unauthorized, restricted, offline, or revoked users see explicit Access Denied UI
  if (!uiState.isDeveloperAccount || !access.canAccessDeveloperCenter || sessionDenied) {
    val effectiveReason =
      if (sessionDenied) uiState.sessionAccess.developerCenterBlockReason()
      else access.denialReason
    DevAccessDeniedScreen(
      reason = effectiveReason,
      onNavigateBack = onNavigateBack,
    )
    return
  }

  LaunchedEffect(access.uid, access.role) {
    onRefreshAll()
  }

  val visibleSubmenus = DeveloperRbacPolicy.visibleSubmenus(access)
  val activeSubmenu =
    if (DeveloperRbacPolicy.canAccessSubmenu(access, devState.selectedSubmenu)) devState.selectedSubmenu
    else visibleSubmenus.firstOrNull() ?: DeveloperSubmenu.DASHBOARD

  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val c = devColors()

  BoxWithConstraints(modifier = Modifier.fillMaxSize().testTag("developer_center_root")) {
    DevCenterBackdrop(modifier = Modifier.matchParentSize())

    val isTabletOrDesktop = maxWidth >= 840.dp

    if (isTabletOrDesktop) {
      Row(modifier = Modifier.fillMaxSize()) {
        Surface(
          color = c.bgShell,
          modifier = Modifier.width(264.dp).fillMaxHeight(),
        ) {
          Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
              DeveloperSidebarContent(
                devState = devState,
                visibleSubmenus = visibleSubmenus,
                activeSubmenu = activeSubmenu,
                onSelectSubmenu = onSelectSubmenu,
                onNavigateBack = onNavigateBack,
              )
            }
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.border))
          }
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
          DeveloperCenterTopBar(
            devState = devState,
            activeSubmenu = activeSubmenu,
            showDrawerButton = false,
            onOpenDrawer = {},
            onNavigateBack = onNavigateBack,
            onRefresh = onRefreshAll,
          )
          Box(modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
            DeveloperActiveSubmenuBody(
              activeSubmenu = activeSubmenu,
              uiState = uiState,
              devState = devState,
              onNavigateBack = onNavigateBack,
              onRefreshAll = onRefreshAll,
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
              onSelectSubmenu = onSelectSubmenu,
              onDeleteUser = onDeleteUser,
              onExportFinanceReport = onExportFinanceReport,
              onSaveCustomShiftFull = onSaveCustomShiftFull,
              onUpdateAccountDeletionRequestStatus = onUpdateAccountDeletionRequestStatus,
            )
          }
        }
      }
    } else {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(
            drawerContainerColor = c.bgShell,
            drawerContentColor = c.textPrimary,
            modifier = Modifier.width(288.dp),
          ) {
            DeveloperSidebarContent(
              devState = devState,
              visibleSubmenus = visibleSubmenus,
              activeSubmenu = activeSubmenu,
              onSelectSubmenu = { sub ->
                onSelectSubmenu(sub)
                scope.launch { drawerState.close() }
              },
              onNavigateBack = onNavigateBack,
            )
          }
        },
      ) {
        Column(modifier = Modifier.fillMaxSize()) {
          DeveloperCenterTopBar(
            devState = devState,
            activeSubmenu = activeSubmenu,
            showDrawerButton = true,
            onOpenDrawer = { scope.launch { drawerState.open() } },
            onNavigateBack = onNavigateBack,
            onRefresh = onRefreshAll,
          )

          Box(modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
            DeveloperActiveSubmenuBody(
              activeSubmenu = activeSubmenu,
              uiState = uiState,
              devState = devState,
              onNavigateBack = onNavigateBack,
              onRefreshAll = onRefreshAll,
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
              onSelectSubmenu = onSelectSubmenu,
              onDeleteUser = onDeleteUser,
              onExportFinanceReport = onExportFinanceReport,
              onSaveCustomShiftFull = onSaveCustomShiftFull,
              onUpdateAccountDeletionRequestStatus = onUpdateAccountDeletionRequestStatus,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DeveloperCenterTopBar(
  devState: DeveloperCenterUiState,
  activeSubmenu: DeveloperSubmenu,
  showDrawerButton: Boolean,
  onOpenDrawer: () -> Unit,
  onNavigateBack: () -> Unit,
  onRefresh: () -> Unit,
) {
  val c = devColors()
  val tokens = LocalThemeTokens.current
  Surface(
    color = c.bgShell,
    tonalElevation = if (c.isDark || tokens.prefersGlassSurface) 0.dp else 1.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (showDrawerButton) {
          IconButton(
            onClick = onOpenDrawer,
            modifier = Modifier.size(48.dp).testTag("developer_drawer_button"),
          ) {
            Icon(Icons.Default.Menu, contentDescription = "Menu Navigasi", tint = c.textPrimary)
          }
        }
        IconButton(
          onClick = onNavigateBack,
          modifier = Modifier.size(48.dp).testTag("developer_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = c.textPrimary)
        }

        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(c.primary.copy(alpha = if (c.isDark) 0.22f else 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Default.AdminPanelSettings,
            contentDescription = null,
            tint = c.primary,
            modifier = Modifier.size(20.dp),
          )
        }

        Spacer(Modifier.width(6.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Developer Center",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${activeSubmenu.label} • ${devState.access.role.label}",
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onRefresh,
          modifier = Modifier.size(48.dp).testTag("developer_refresh_stats_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = "Segarkan Data", tint = c.primary)
        }
      }
      HorizontalDivider(color = c.border)
    }
  }
}

@Composable
private fun DeveloperSidebarContent(
  devState: DeveloperCenterUiState,
  visibleSubmenus: List<DeveloperSubmenu>,
  activeSubmenu: DeveloperSubmenu,
  onSelectSubmenu: (DeveloperSubmenu) -> Unit,
  onNavigateBack: () -> Unit,
) {
  val c = devColors()
  Column(
    modifier =
      Modifier.fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(c.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.AdminPanelSettings,
            contentDescription = null,
            tint = c.onPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = "SuperShift Admin",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
      }
      if (devState.access.email.isNotBlank()) {
        Text(
          text = devState.access.email,
          style = MaterialTheme.typography.labelSmall,
          color = c.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      DevRolePill(devState.access.role)
    }

    HorizontalDivider(color = c.border)

    DeveloperCategory.entries.forEach { category ->
      val catSubs = visibleSubmenus.filter { it.category == category }
      if (catSubs.isNotEmpty()) {
        Text(
          text = category.label.uppercase(),
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
          fontWeight = FontWeight.Bold,
          color = c.textMuted,
          modifier = Modifier.padding(top = 6.dp, start = 6.dp),
        )
        catSubs.forEach { sub ->
          val selected = sub == activeSubmenu
          val itemCorner = LocalThemeTokens.current.smallCornerDp.dp
          Surface(
            shape = RoundedCornerShape(itemCorner),
            color = if (selected) c.selectedNavBg else Color.Transparent,
            border = if (selected) BorderStroke(1.dp, c.selectedNavBorder) else null,
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(itemCorner))
                .clickable { onSelectSubmenu(sub) }
                .testTag("dev_nav_${sub.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = iconForSubmenu(sub),
                contentDescription = null,
                tint = if (selected) c.primary else c.textSecondary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = sub.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) c.primary else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.weight(1f))
    HorizontalDivider(color = c.border)

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = c.cardSubtle,
      border = BorderStroke(1.dp, c.border),
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(10.dp))
          .clickable(onClick = onNavigateBack),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = null,
          tint = c.textSecondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Kembali ke Aplikasi",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = c.textPrimary,
        )
      }
    }
  }
}

@Composable
private fun DeveloperActiveSubmenuBody(
  activeSubmenu: DeveloperSubmenu,
  uiState: CalendarUiState,
  devState: DeveloperCenterUiState,
  onNavigateBack: () -> Unit,
  onRefreshAll: () -> Unit,
  onLookupAdminEmail: (String) -> Unit,
  onClearAdminLookup: () -> Unit,
  onAddAdmin: (RegisteredUserRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit,
  onUpdateAdminRoleAndPermissions: (AdminAccountRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit,
  onSetAdminStatus: (AdminAccountRecord, AdminAccountStatus) -> Unit,
  onRevokeAdminAccess: (AdminAccountRecord, () -> Unit) -> Unit,
  onUpdateUserStatus: (RegisteredUserRecord, UserAccountStatus, String) -> Unit,
  onSendDonorAppreciation: (RegisteredUserRecord, String, String, () -> Unit) -> Unit,
  onSavePromoVoucher: (PromoVoucher, () -> Unit) -> Unit,
  onSaveAnnouncement: (AppAnnouncement, () -> Unit) -> Unit,
  onDeleteAnnouncement: (AppAnnouncement) -> Unit,
  onUpdateSupportTicket: (SupportTicket, SupportTicketStatus, String, () -> Unit) -> Unit,
  onSaveFeatureFlags: (FeatureFlagsConfig) -> Unit,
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
  onSaveMaintenance: (MaintenanceConfig) -> Unit,
  onCreateBackup: (String) -> Unit,
  onSaveReleaseVersion: (ReleaseVersionRecord) -> Unit,
  onReauthenticateOwner: () -> Unit,
  onSendDirectMessage: (String, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
  onSelectSubmenu: (DeveloperSubmenu) -> Unit = {},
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
  if (!DeveloperRbacPolicy.canAccessSubmenu(devState.access, activeSubmenu)) {
    DevAccessDeniedScreen(
      reason = "Menu ${activeSubmenu.label} tidak termasuk hak akses akun Anda.",
      onNavigateBack = onNavigateBack,
    )
    return
  }

  when (activeSubmenu) {
    DeveloperSubmenu.DASHBOARD ->
      DashboardDeveloperSection(
        state = devState,
        developerStats = uiState.developerStats,
        customShiftCount = uiState.customShiftTypes.size,
        onRefresh = onRefreshAll,
        onSelectSubmenu = onSelectSubmenu,
      )
    DeveloperSubmenu.ANALYTICS ->
      AnalyticsGrafikSection(state = devState, developerStats = uiState.developerStats)
    DeveloperSubmenu.USER_MANAGEMENT ->
      UserManagementSection(
        state = devState,
        onUpdateUserStatus = onUpdateUserStatus,
        onSendDirectMessage = onSendDirectMessage,
        onDeleteUser = onDeleteUser,
      )
    DeveloperSubmenu.DONATIONS_COINS ->
      DonationsCoinsSection(state = devState, onSendAppreciation = onSendDonorAppreciation)
    DeveloperSubmenu.FINANCE ->
      FinanceSection(
        state = devState,
        onExportReport = onExportFinanceReport,
      )
    DeveloperSubmenu.PROMO_VOUCHERS ->
      PromoVouchersSection(state = devState, onSaveVoucher = onSavePromoVoucher)
    DeveloperSubmenu.ANNOUNCEMENTS ->
      AnnouncementsSection(
        state = devState,
        onSaveAnnouncement = onSaveAnnouncement,
        onDeleteAnnouncement = onDeleteAnnouncement,
      )
    DeveloperSubmenu.FEEDBACK_SUPPORT ->
      FeedbackSupportSection(
        state = devState,
        onUpdateTicket = onUpdateSupportTicket,
        onSendDirectMessage = onSendDirectMessage,
      )
    DeveloperSubmenu.ACCOUNT_DELETION_REPORTS ->
      AccountDeletionReportsSection(
        state = devState,
        onUpdateRequestStatus = onUpdateAccountDeletionRequestStatus,
      )
    DeveloperSubmenu.FEATURE_MANAGEMENT ->
      FeatureManagementSection(
        state = devState,
        customShiftTypes = uiState.customShiftTypes,
        onSaveFeatureFlags = onSaveFeatureFlags,
        onSaveCustomShift = onSaveCustomShift,
        onToggleCustomShift = onToggleCustomShift,
        onDeleteCustomShift = onDeleteCustomShift,
        onSaveCustomShiftFull = onSaveCustomShiftFull,
      )
    DeveloperSubmenu.MAINTENANCE_MODE ->
      MaintenanceModeSection(state = devState, onSaveMaintenance = onSaveMaintenance)
    DeveloperSubmenu.SECURITY_ACCESS ->
      SecurityOwnerIdentitySection(
        state = devState,
        onReauthenticateOwner = onReauthenticateOwner,
        onRefreshClaims = onRefreshAll,
        onNavigateBack = onNavigateBack,
      )
    DeveloperSubmenu.ADMIN_MANAGEMENT ->
      AdminManagementSection(
        state = devState,
        onLookupEmail = onLookupAdminEmail,
        onClearLookup = onClearAdminLookup,
        onAddAdmin = onAddAdmin,
        onUpdateAdminRoleAndPermissions = onUpdateAdminRoleAndPermissions,
        onSetAdminStatus = onSetAdminStatus,
        onRevokeAdminAccess = onRevokeAdminAccess,
        onNavigateBack = onNavigateBack,
      )
    DeveloperSubmenu.ACTIVITY_LOGS ->
      ActivityLogsSection(state = devState)
    DeveloperSubmenu.DATABASE_BACKUP ->
      DatabaseBackupSection(
        state = devState,
        onCreateBackup = onCreateBackup,
        onNavigateBack = onNavigateBack,
      )
    DeveloperSubmenu.APP_HEALTH ->
      AppHealthSection(state = devState, onRefresh = onRefreshAll)
    DeveloperSubmenu.VERSION_CONTROL ->
      VersionControlSection(state = devState, onSaveVersion = onSaveReleaseVersion)
    DeveloperSubmenu.DEVELOPER_SETTINGS ->
      DeveloperSettingsSection(state = devState, onNavigateBack = onNavigateBack)
  }
}

private fun iconForSubmenu(submenu: DeveloperSubmenu): ImageVector =
  when (submenu) {
    DeveloperSubmenu.DASHBOARD -> Icons.Default.Dashboard
    DeveloperSubmenu.ANALYTICS -> Icons.Default.Analytics
    DeveloperSubmenu.USER_MANAGEMENT -> Icons.Default.Group
    DeveloperSubmenu.DONATIONS_COINS -> Icons.Default.Favorite
    DeveloperSubmenu.FINANCE -> Icons.Default.Payments
    DeveloperSubmenu.PROMO_VOUCHERS -> Icons.Default.ConfirmationNumber
    DeveloperSubmenu.ANNOUNCEMENTS -> Icons.Default.Campaign
    DeveloperSubmenu.FEEDBACK_SUPPORT -> Icons.Default.Feedback
    DeveloperSubmenu.ACCOUNT_DELETION_REPORTS -> Icons.Default.DeleteForever
    DeveloperSubmenu.FEATURE_MANAGEMENT -> Icons.Default.Layers
    DeveloperSubmenu.MAINTENANCE_MODE -> Icons.Default.Build
    DeveloperSubmenu.SECURITY_ACCESS -> Icons.Default.Security
    DeveloperSubmenu.ADMIN_MANAGEMENT -> Icons.Default.SupervisorAccount
    DeveloperSubmenu.ACTIVITY_LOGS -> Icons.Default.History
    DeveloperSubmenu.DATABASE_BACKUP -> Icons.Default.Backup
    DeveloperSubmenu.APP_HEALTH -> Icons.Default.HealthAndSafety
    DeveloperSubmenu.VERSION_CONTROL -> Icons.Default.SystemUpdate
    DeveloperSubmenu.DEVELOPER_SETTINGS -> Icons.Default.Settings
  }
