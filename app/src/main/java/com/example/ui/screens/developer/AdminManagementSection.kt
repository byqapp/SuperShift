package com.example.ui.screens.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAccountRecord
import com.example.data.model.AdminAccountStatus
import com.example.data.model.AdminPermission
import com.example.data.model.DevRole
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.RegisteredUserRecord
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens

private enum class AdminListFilter(val label: String) {
  ALL("Semua"),
  ACTIVE("Aktif"),
  DISABLED("Nonaktif"),
  PENDING("Menunggu"),
}

@Composable
fun AdminManagementSection(
  state: DeveloperCenterUiState,
  onLookupEmail: (String) -> Unit,
  onClearLookup: () -> Unit,
  onAddAdmin: (RegisteredUserRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit,
  onUpdateAdminRoleAndPermissions: (AdminAccountRecord, DevRole, Set<AdminPermission>, () -> Unit) -> Unit,
  onSetAdminStatus: (AdminAccountRecord, AdminAccountStatus) -> Unit,
  onRevokeAdminAccess: (AdminAccountRecord, () -> Unit) -> Unit,
  onNavigateBack: () -> Unit,
) {
  if (!state.access.isOwnerDeveloper) {
    DevAccessDeniedScreen(
      reason = "Hanya tersedia untuk Owner Developer.",
      onNavigateBack = onNavigateBack,
    )
    return
  }

  val c = devColors()
  var showAddDialog by remember { mutableStateOf(false) }
  var selectedAdminUid by remember { mutableStateOf<String?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var activeFilter by remember { mutableStateOf(AdminListFilter.ALL) }

  if (showAddDialog) {
    AddAdminDialog(
      isSearching = state.isSearchingAdminEmail,
      lookupResult = state.adminLookupResult,
      lookupMessage = state.adminLookupMessage,
      onLookupEmail = onLookupEmail,
      onClearLookup = onClearLookup,
      onSaveAdmin = { target, role, perms ->
        onAddAdmin(target, role, perms) {
          onClearLookup()
          showAddDialog = false
        }
      },
      onDismiss = {
        onClearLookup()
        showAddDialog = false
      },
    )
  }

  val detailAdmin =
    selectedAdminUid?.let { uid -> state.adminAccounts.firstOrNull { it.uid == uid } }
  if (detailAdmin != null) {
    AdminDetailPanel(
      admin = detailAdmin,
      onBack = { selectedAdminUid = null },
      onUpdateRoleAndPermissions = { newRole, newPerms ->
        onUpdateAdminRoleAndPermissions(detailAdmin, newRole, newPerms) {}
      },
      onSetStatus = { newStatus -> onSetAdminStatus(detailAdmin, newStatus) },
      onRevokeAccess = {
        onRevokeAdminAccess(detailAdmin) {
          selectedAdminUid = null
        }
      },
    )
    return
  }

  val admins = state.adminAccounts
  val activeCount = admins.count { it.status == AdminAccountStatus.ACTIVE }
  val disabledCount = admins.count { it.status == AdminAccountStatus.DISABLED }
  val limitedCount =
    admins.count {
      it.status == AdminAccountStatus.ACTIVE && it.permissions.size < AdminPermission.entries.size
    }

  val filteredAdmins =
    admins.filter { admin ->
      val matchesFilter =
        when (activeFilter) {
          AdminListFilter.ALL -> true
          AdminListFilter.ACTIVE -> admin.status == AdminAccountStatus.ACTIVE
          AdminListFilter.DISABLED -> admin.status == AdminAccountStatus.DISABLED
          AdminListFilter.PENDING -> admin.status == AdminAccountStatus.PENDING_ACTIVATION
        }
      val q = searchQuery.trim().lowercase()
      val matchesQuery =
        q.isBlank() ||
          admin.displayName.lowercase().contains(q) ||
          admin.email.lowercase().contains(q) ||
          admin.uid.lowercase().contains(q)
      matchesFilter && matchesQuery
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("admin_management_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Manajemen Admin",
        subtitle = "Kelola akun admin & hak akses",
        trailing = {
          Button(
            onClick = {
              onClearLookup()
              showAddDialog = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 44.dp).testTag("add_admin_button"),
          ) {
            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tambah Admin", fontWeight = FontWeight.SemiBold)
          }
        },
      )
    }

    item {
      DevCenterCard(
        borderColor = c.primary.copy(alpha = 0.45f),
        modifier = Modifier.testTag("immutable_owner_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = c.primary,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Owner Tunggal Terkunci (${DeveloperConfig.DEVELOPER_EMAIL})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
            Text(
              text = "Akses penuh ${AdminPermission.entries.size}/${AdminPermission.entries.size} izin • Tidak dapat diubah, dinonaktifkan, atau dihapus dari menu aplikasi.",
              style = MaterialTheme.typography.bodySmall,
              color = c.textSecondary,
            )
          }
          DevStatusPill("OWNER", c.primary)
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DevMetricCard(
            icon = Icons.Default.Group,
            label = "Total Admin",
            value = admins.size.toString(),
            subtitle = "Terdaftar",
            accent = c.info,
            modifier = Modifier.weight(1f).testTag("admin_stat_total"),
          )
          DevMetricCard(
            icon = Icons.Default.VerifiedUser,
            label = "Aktif",
            value = activeCount.toString(),
            subtitle = "Memiliki akses",
            accent = c.success,
            modifier = Modifier.weight(1f).testTag("admin_stat_active"),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DevMetricCard(
            icon = Icons.Default.PowerSettingsNew,
            label = "Nonaktif",
            value = disabledCount.toString(),
            subtitle = "Diblokir",
            accent = c.danger,
            modifier = Modifier.weight(1f).testTag("admin_stat_disabled"),
          )
          DevMetricCard(
            icon = Icons.Default.Lock,
            label = "Terbatas",
            value = limitedCount.toString(),
            subtitle = "Sebagian izin",
            accent = c.warning,
            modifier = Modifier.weight(1f).testTag("admin_stat_limited"),
          )
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = c.textMuted) },
          placeholder = { Text("Cari nama, email, atau UID...") },
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_search_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AdminListFilter.entries.forEach { filter ->
            val selected = activeFilter == filter
            FilterChip(
              selected = selected,
              onClick = { activeFilter = filter },
              label = { Text(filter.label) },
              colors = devFilterChipColors(),
              border = devFilterChipBorder(selected),
              modifier = Modifier.testTag("admin_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }
    }

    if (filteredAdmins.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.AdminPanelSettings,
          title = if (admins.isEmpty()) "Belum ada admin" else "Data tidak ditemukan",
          subtitle =
            if (admins.isEmpty()) "Tekan \"Tambah Admin\" untuk menambahkan staf."
            else "Ubah kata kunci atau filter status.",
        )
      }
    } else {
      items(filteredAdmins, key = { it.uid }) { admin ->
        DevCenterCard(
          borderColor =
            if (admin.status == AdminAccountStatus.ACTIVE) c.border
            else c.danger.copy(alpha = 0.40f),
          modifier = Modifier.testTag("admin_card_${admin.uid}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(44.dp)
                  .clip(CircleShape)
                  .background(c.primary.copy(alpha = if (c.isDark) 0.20f else 0.10f))
                  .border(1.dp, c.primary.copy(alpha = 0.35f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = admin.effectiveName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = c.primary,
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = admin.effectiveName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = admin.email,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                DevRolePill(admin.role)
                DevAdminStatusPill(admin.status)
              }
            }
            OutlinedButton(
              onClick = { selectedAdminUid = admin.uid },
              border = BorderStroke(1.dp, c.borderStrong),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 44.dp).testTag("admin_detail_button_${admin.uid}"),
            ) {
              Text("Detail", color = c.primary, fontWeight = FontWeight.SemiBold)
            }
          }

          HorizontalDivider(color = c.border)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${admin.permissions.size}/${AdminPermission.entries.size} izin",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
              color = c.primary,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Aktivitas: ${formatDevTimestamp(admin.lastActivityAtMillis)}",
              style = MaterialTheme.typography.labelSmall,
              color = c.textMuted,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminDetailPanel(
  admin: AdminAccountRecord,
  onBack: () -> Unit,
  onUpdateRoleAndPermissions: (DevRole, Set<AdminPermission>) -> Unit,
  onSetStatus: (AdminAccountStatus) -> Unit,
  onRevokeAccess: () -> Unit,
) {
  val c = devColors()
  var editedRole by remember(admin.uid, admin.role) { mutableStateOf(admin.role) }
  var editedPerms by remember(admin.uid, admin.permissions) { mutableStateOf(admin.permissions) }
  var confirmSavePerms by remember { mutableStateOf(false) }
  var confirmToggleStatus by remember { mutableStateOf(false) }
  var confirmRevoke by remember { mutableStateOf(false) }

  if (confirmSavePerms) {
    DevConfirmActionDialog(
      title = "Simpan Hak Akses?",
      message = "Role ${editedRole.label} (${editedPerms.size} izin) untuk ${admin.email} akan langsung diterapkan.",
      confirmLabel = "Simpan",
      onConfirm = {
        confirmSavePerms = false
        onUpdateRoleAndPermissions(editedRole, editedPerms)
      },
      onDismiss = { confirmSavePerms = false },
    )
  }

  if (confirmToggleStatus) {
    val nextStatus =
      if (admin.status == AdminAccountStatus.ACTIVE) AdminAccountStatus.DISABLED
      else AdminAccountStatus.ACTIVE
    DevConfirmActionDialog(
      title =
        if (nextStatus == AdminAccountStatus.DISABLED) "Nonaktifkan Admin?"
        else "Aktifkan Admin?",
      message =
        if (nextStatus == AdminAccountStatus.DISABLED)
          "Akses ${admin.email} akan dibekukan dan sesi dicabut."
        else "Akses ${admin.email} akan diaktifkan kembali.",
      confirmLabel =
        if (nextStatus == AdminAccountStatus.DISABLED) "Nonaktifkan" else "Aktifkan",
      isDestructive = nextStatus == AdminAccountStatus.DISABLED,
      onConfirm = {
        confirmToggleStatus = false
        onSetStatus(nextStatus)
      },
      onDismiss = { confirmToggleStatus = false },
    )
  }

  if (confirmRevoke) {
    DevConfirmActionDialog(
      title = "Cabut Akses Admin?",
      message = "Hak admin ${admin.email} akan dihapus permanen. Akun pengguna reguler tetap aman.",
      confirmLabel = "Cabut Akses",
      isDestructive = true,
      onConfirm = {
        confirmRevoke = false
        onRevokeAccess()
      },
      onDismiss = { confirmRevoke = false },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("admin_detail_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("admin_detail_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = c.textPrimary)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Detail Admin",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          Text(
            text = admin.email,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
          )
        }
      }
    }

    item {
      DevCenterCard {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(c.primary.copy(alpha = if (c.isDark) 0.22f else 0.12f))
                .border(1.dp, c.primary.copy(alpha = 0.40f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = admin.effectiveName.take(1).uppercase(),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = c.primary,
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = admin.effectiveName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
            Text(
              text = "UID: ${admin.uid}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
              color = c.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              DevRolePill(admin.role)
              DevAdminStatusPill(admin.status)
            }
          }
        }
        HorizontalDivider(color = c.border)
        DevKeyValueRow("Ditambahkan oleh", admin.addedByEmail.ifBlank { "Owner Developer" })
        DevKeyValueRow("Dibuat", formatDevTimestamp(admin.createdAtMillis))
        DevKeyValueRow("Aktivitas Terakhir", formatDevTimestamp(admin.lastActivityAtMillis))
      }
    }

    item {
      DevCenterCard {
        Text(
          text = "Role & Hak Akses",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(DevRole.ADMIN_OPERATIONAL, DevRole.ADMIN).forEach { roleOption ->
            val selected = editedRole == roleOption
            FilterChip(
              selected = selected,
              onClick = {
                editedRole = roleOption
                editedPerms = DeveloperRbacPolicy.defaultPermissionsFor(roleOption)
              },
              label = { Text(roleOption.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              colors = devFilterChipColors(),
              border = devFilterChipBorder(selected),
              modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("detail_role_${roleOption.name.lowercase()}"),
            )
          }
        }

        AdminPermissionsChecklistGrid(
          selectedPermissions = editedPerms,
          onTogglePermission = { perm ->
            editedPerms = if (editedPerms.contains(perm)) editedPerms - perm else editedPerms + perm
          },
        )

        Button(
          onClick = { confirmSavePerms = true },
          enabled = editedPerms.isNotEmpty(),
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_permissions_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Simpan Hak Akses (${editedPerms.size} izin)", fontWeight = FontWeight.Bold)
        }
      }
    }

    item {
      DevCenterCard(borderColor = c.danger.copy(alpha = 0.35f)) {
        Text(
          text = "Keamanan Akun",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        OutlinedButton(
          onClick = { confirmToggleStatus = true },
          border =
            BorderStroke(
              1.dp,
              if (admin.status == AdminAccountStatus.ACTIVE) c.warning else c.success,
            ),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_toggle_status_button"),
        ) {
          Icon(
            Icons.Default.PowerSettingsNew,
            contentDescription = null,
            tint = if (admin.status == AdminAccountStatus.ACTIVE) c.warning else c.success,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text =
              if (admin.status == AdminAccountStatus.ACTIVE) "Nonaktifkan Admin"
              else "Aktifkan Admin",
            color = if (admin.status == AdminAccountStatus.ACTIVE) c.warning else c.success,
            fontWeight = FontWeight.Bold,
          )
        }

        Button(
          onClick = { confirmRevoke = true },
          colors =
            LocalThemeTokens.current.let { tokens ->
              ButtonDefaults.buttonColors(
                containerColor = tokens.dangerSolidBg,
                contentColor = tokens.onDangerSolid,
              )
            },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_revoke_access_button"),
        ) {
          Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Cabut Akses Admin", fontWeight = FontWeight.Bold)
        }
      }
    }

    item {
      DevCenterCard {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Default.History, contentDescription = null, tint = c.info, modifier = Modifier.size(18.dp))
          Text(
            text = "Riwayat Perubahan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        if (admin.permissionHistory.isEmpty()) {
          Text(
            text = "Belum ada riwayat perubahan.",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
          )
        } else {
          admin.permissionHistory.take(15).forEach { entry ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = c.cardSubtle,
              border = BorderStroke(1.dp, c.border),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = entry.summary,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = c.textPrimary,
                )
                Text(
                  text = "${entry.actorEmail} • ${formatDevTimestamp(entry.timestampMillis)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = c.textMuted,
                )
              }
            }
          }
        }
      }
    }
  }
}
