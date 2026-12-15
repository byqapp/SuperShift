package com.example.ui.screens.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.model.AdminPermission
import com.example.data.model.AppAnnouncement
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.MaintenanceConfig
import com.example.data.model.OvertimeRuleType
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftHoursMode
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.LocalThemeTokens

@Composable
fun AnnouncementsSection(
  state: DeveloperCenterUiState,
  onSaveAnnouncement: (AppAnnouncement, () -> Unit) -> Unit,
  onDeleteAnnouncement: (AppAnnouncement) -> Unit,
) {
  val c = devColors()
  val canCreate = DeveloperRbacPolicy.canCreateAnnouncement(state.access)
  val canEdit = DeveloperRbacPolicy.canEditAnnouncement(state.access)
  val canDelete = DeveloperRbacPolicy.canDeleteAnnouncement(state.access)
  var showCreate by remember { mutableStateOf(false) }

  if (showCreate && canCreate) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("INFO") }
    AlertDialog(
      onDismissRequest = { showCreate = false },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Buat Pengumuman", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(80) },
            label = { Text("Judul") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it.take(400) },
            label = { Text("Isi Pengumuman") },
            minLines = 3,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("INFO", "UPDATE", "URGENT").forEach { t ->
              val selected = type == t
              FilterChip(
                selected = selected,
                onClick = { type = t },
                label = { Text(t) },
                colors = devFilterChipColors(),
                border = devFilterChipBorder(selected),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveAnnouncement(
              AppAnnouncement(title = title.trim(), body = body.trim(), category = type, isActive = true)
            ) { showCreate = false }
          },
          enabled = title.isNotBlank() && body.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Publikasikan", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showCreate = false },
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Batal", color = c.textSecondary)
        }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_announcements_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Pengumuman",
        subtitle = "Info & notifikasi untuk pengguna",
        trailing =
          if (canCreate) {
            {
              Button(
                onClick = { showCreate = true },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 44.dp).testTag("create_announcement_button"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Buat", fontWeight = FontWeight.SemiBold)
              }
            }
          } else null,
      )
    }

    if (state.announcements.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.Campaign,
          title = "Belum ada pengumuman",
        )
      }
    } else {
      items(state.announcements, key = { it.id }) { ann ->
        DevCenterCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                DevStatusPill(ann.category, c.info)
                DevStatusPill(
                  if (ann.isActive) "Aktif" else "Nonaktif",
                  if (ann.isActive) c.success else c.textMuted,
                )
              }
              Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
              Text(ann.body, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
              Text(formatDevTimestamp(ann.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
            if (canEdit || canDelete) {
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canEdit) {
                  Switch(
                    checked = ann.isActive,
                    colors = devSwitchColors(),
                    onCheckedChange = { onSaveAnnouncement(ann.copy(isActive = it)) {} },
                    modifier = Modifier.testTag("announcement_switch_${ann.id}"),
                  )
                }
                if (canDelete) {
                  IconButton(
                    onClick = { onDeleteAnnouncement(ann) },
                    modifier = Modifier.size(44.dp).testTag("delete_announcement_${ann.id}"),
                  ) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = c.danger)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun FeedbackSupportSection(
  state: DeveloperCenterUiState,
  onUpdateTicket: (SupportTicket, SupportTicketStatus, String, () -> Unit) -> Unit,
  onSendDirectMessage: (
    targetUid: String,
    targetEmail: String,
    targetLabel: String,
    title: String,
    body: String,
    category: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _ -> },
) {
  val c = devColors()
  val canUpdateStatus = DeveloperRbacPolicy.canUpdateTicketStatus(state.access)
  val canRespondText = DeveloperRbacPolicy.canRespondTickets(state.access)
  val canCloseTicket = DeveloperRbacPolicy.canCloseTickets(state.access)
  val canMutateTicket = canUpdateStatus || canRespondText || canCloseTicket
  val canSendDirectMessage = DeveloperRbacPolicy.canSendInboxMessage(state.access, "ADMIN_MESSAGE")

  var statusFilter by remember { mutableStateOf<SupportTicketStatus?>(null) }
  var activeTicket by remember { mutableStateOf<SupportTicket?>(null) }
  var showComposeDirectDialog by remember { mutableStateOf(false) }

  if (showComposeDirectDialog && canSendDirectMessage) {
    ComposeDirectUserMessageDialog(
      users = state.registeredUsers,
      onSend = { targetUser, title, body, category ->
        onSendDirectMessage(
          targetUser.uid,
          targetUser.email,
          targetUser.effectiveName,
          title,
          body,
          category,
        ) {
          showComposeDirectDialog = false
        }
      },
      onDismiss = { showComposeDirectDialog = false },
    )
  }

  activeTicket?.let { ticket ->
    var newStatus by remember(ticket.id) { mutableStateOf(ticket.status) }
    var responseText by remember(ticket.id) { mutableStateOf(ticket.adminResponse) }
    val ticketUpdateAllowed =
      DeveloperRbacPolicy.validateTicketUpdate(state.access, ticket, newStatus, responseText).isSuccess
    AlertDialog(
      onDismissRequest = { activeTicket = null },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Detail Tiket", fontWeight = FontWeight.Bold) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(ticket.title, fontWeight = FontWeight.Bold, color = c.textPrimary)
          Text("${ticket.userName} (${ticket.userEmail})", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
          Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
          if (canUpdateStatus || canCloseTicket) {
            HorizontalDivider(color = c.border)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SupportTicketStatus.entries.forEach { st ->
                val selected = newStatus == st
                val stAllowed =
                  if (st == SupportTicketStatus.CLOSED) canCloseTicket else canUpdateStatus
                FilterChip(
                  selected = selected,
                  enabled = stAllowed,
                  onClick = { if (stAllowed) newStatus = st },
                  label = { Text(st.label) },
                  colors = devFilterChipColors(),
                  border = devFilterChipBorder(selected),
                  modifier = Modifier.testTag("ticket_status_chip_${st.name.lowercase()}"),
                )
              }
            }
          }
          if (canRespondText) {
            if (!canUpdateStatus && !canCloseTicket) {
              HorizontalDivider(color = c.border)
            }
            OutlinedTextField(
              value = responseText,
              onValueChange = { responseText = it.take(400) },
              label = { Text("Balasan") },
              minLines = 3,
              colors = devTextFieldColors(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("dev_ticket_reply_input"),
            )
            Text(
              text = "Balasan otomatis terkirim ke Kotak Masuk pengguna.",
              style = MaterialTheme.typography.labelSmall,
              color = c.info,
            )
          } else if (ticket.adminResponse.isNotBlank()) {
            HorizontalDivider(color = c.border)
            Text("Balasan: ${ticket.adminResponse}", style = MaterialTheme.typography.bodySmall, color = c.success)
          }
        }
      },
      confirmButton = {
        if (canMutateTicket) {
          Button(
            onClick = {
              onUpdateTicket(ticket, newStatus, responseText) { activeTicket = null }
            },
            enabled = ticketUpdateAllowed,
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 44.dp).testTag("dev_ticket_save_response_button"),
          ) {
            Text(if (canRespondText) "Kirim & Simpan" else "Simpan Status", fontWeight = FontWeight.SemiBold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { activeTicket = null },
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Tutup", color = c.textSecondary)
        }
      },
    )
  }

  val filtered =
    state.supportTickets.filter { t -> statusFilter == null || t.status == statusFilter }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_feedback_support_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Feedback & Support",
        subtitle = "Kelola tiket & pesan pengguna",
        trailing =
          if (canSendDirectMessage) {
            {
              Button(
                onClick = { showComposeDirectDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 44.dp).testTag("dev_compose_direct_message_button"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pesan", fontWeight = FontWeight.SemiBold)
              }
            }
          } else null,
      )
    }

    item {
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = statusFilter == null,
          onClick = { statusFilter = null },
          label = { Text("Semua (${state.supportTickets.size})") },
          colors = devFilterChipColors(),
          border = devFilterChipBorder(statusFilter == null),
        )
        SupportTicketStatus.entries.forEach { st ->
          val selected = statusFilter == st
          FilterChip(
            selected = selected,
            onClick = { statusFilter = st },
            label = { Text(st.label) },
            colors = devFilterChipColors(),
            border = devFilterChipBorder(selected),
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.Feedback,
          title = "Belum ada tiket",
        )
      }
    } else {
      items(filtered, key = { it.id }) { ticket ->
        DevCenterCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DevStatusPill(ticket.category, c.info)
                DevStatusPill(
                  ticket.status.label,
                  when (ticket.status) {
                    SupportTicketStatus.OPEN -> c.warning
                    SupportTicketStatus.IN_PROGRESS -> c.primary
                    SupportTicketStatus.RESOLVED -> c.success
                    SupportTicketStatus.CLOSED -> c.textMuted
                  },
                )
              }
              Text(ticket.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
              Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
              if (ticket.adminResponse.isNotBlank()) {
                Text(
                  text = "Balasan (${ticket.respondedByEmail.ifBlank { "Support" }}): ${ticket.adminResponse}",
                  style = MaterialTheme.typography.labelSmall,
                  color = c.success,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "${ticket.userEmail} • ${formatDevTimestamp(ticket.createdAtMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted,
              )
            }
            OutlinedButton(
              onClick = { activeTicket = ticket },
              border = BorderStroke(1.dp, c.borderStrong),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 44.dp).testTag("ticket_detail_button_${ticket.id}"),
            ) {
              Text(if (canRespondText) "Balas" else "Detail", color = c.primary, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ComposeDirectUserMessageDialog(
  users: List<RegisteredUserRecord>,
  onSend: (targetUser: RegisteredUserRecord, title: String, body: String, category: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val c = devColors()
  var searchQuery by remember { mutableStateOf("") }
  var selectedUser by remember { mutableStateOf<RegisteredUserRecord?>(null) }
  var category by remember { mutableStateOf("ADMIN_MESSAGE") }
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }

  val filteredUsers =
    remember(users, searchQuery) {
      val q = searchQuery.trim().lowercase()
      if (q.isBlank()) users
      else users.filter {
        it.effectiveName.lowercase().contains(q) ||
          it.email.lowercase().contains(q) ||
          it.uid.lowercase().contains(q)
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = c.bgShell,
      border = BorderStroke(1.dp, c.border),
      modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Kirim Pesan Khusus",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        HorizontalDivider(color = c.border)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f, fill = false)
              .heightIn(max = 460.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Cari pengguna") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("dev_dm_user_search_input"),
          )
          if (filteredUsers.isEmpty()) {
            Text(
              text = "Pengguna tidak ditemukan.",
              style = MaterialTheme.typography.labelSmall,
              color = c.textMuted,
            )
          } else {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              filteredUsers.take(8).forEach { user ->
                val isSelected = selectedUser?.uid == user.uid
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (isSelected) c.selectedNavBg else c.cardSubtle,
                  border = BorderStroke(1.dp, if (isSelected) c.primary else c.border),
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { selectedUser = user }
                      .testTag("dev_dm_user_${user.uid}"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = user.effectiveName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = user.email.ifBlank { user.uid },
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Terpilih",
                        tint = c.primary,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              "ADMIN_MESSAGE" to "Pesan Khusus",
              "SUPPORT_REPLY" to "Balasan Support",
              "INFO" to "Informasi",
            ).forEach { (catCode, catLabel) ->
              val selected = category == catCode
              FilterChip(
                selected = selected,
                onClick = { category = catCode },
                label = { Text(catLabel) },
                colors = devFilterChipColors(),
                border = devFilterChipBorder(selected),
              )
            }
          }
          OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(120) },
            label = { Text("Judul") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("dev_dm_title_input"),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it.take(800) },
            label = { Text("Isi Pesan") },
            minLines = 3,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("dev_dm_body_input"),
          )
        }
        HorizontalDivider(color = c.border)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, c.borderStrong),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
          ) {
            Text("Batal", color = c.textSecondary, fontWeight = FontWeight.SemiBold)
          }
          val target = selectedUser
          Button(
            onClick = {
              if (target != null) {
                onSend(target, title.trim(), body.trim(), category)
              }
            },
            enabled = target != null && title.isNotBlank() && body.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dev_dm_send_button"),
          ) {
            Text("Kirim", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun FeatureManagementSection(
  state: DeveloperCenterUiState,
  customShiftTypes: List<CustomShiftTypeEntity>,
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
  onSaveCustomShiftFull: ((CustomShiftTypeEntity) -> Unit)? = null,
) {
  val c = devColors()
  val canEditFlags = DeveloperRbacPolicy.canManageFeatureFlags(state.access)
  val canEditGlobalShifts = DeveloperRbacPolicy.canManageGlobalShifts(state.access)
  val flags = state.featureFlags

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_feature_management_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Manajemen Fitur",
        subtitle = "Atur modul global & shift kustom",
      )
    }

    item {
      DevCenterCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Feature Flags",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          if (!canEditFlags) {
            DevStatusPill("Hanya Owner", c.warning)
          }
        }
        FeatureFlagToggleRow(
          label = "Donasi & Badge Donatur",
          checked = flags.enableDonations,
          enabled = canEditFlags,
          switchTag = "feature_flag_donations_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enableDonations = it)) },
        )
        HorizontalDivider(color = c.border)
        FeatureFlagToggleRow(
          label = "Sistem Koin",
          checked = flags.enableCoinsSystem,
          enabled = canEditFlags,
          switchTag = "feature_flag_coins_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enableCoinsSystem = it)) },
        )
        HorizontalDivider(color = c.border)
        FeatureFlagToggleRow(
          label = "Shift Kustom Global",
          checked = flags.enableCustomShifts,
          enabled = canEditFlags,
          switchTag = "feature_flag_custom_shifts_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enableCustomShifts = it)) },
        )
        HorizontalDivider(color = c.border)
        FeatureFlagToggleRow(
          label = "Ekspor & Slip Gaji",
          checked = flags.enablePayrollExport,
          enabled = canEditFlags,
          switchTag = "feature_flag_payroll_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enablePayrollExport = it)) },
        )
        HorizontalDivider(color = c.border)
        FeatureFlagToggleRow(
          label = "Pengumuman In-App",
          checked = flags.enableInAppAnnouncements,
          enabled = canEditFlags,
          switchTag = "feature_flag_announcements_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enableInAppAnnouncements = it)) },
        )
        HorizontalDivider(color = c.border)
        FeatureFlagToggleRow(
          label = "Tiket Support",
          checked = flags.enableSupportTickets,
          enabled = canEditFlags,
          switchTag = "feature_flag_tickets_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enableSupportTickets = it)) },
        )
        HorizontalDivider(color = c.border)
        FeatureFlagToggleRow(
          label = "Promo & Voucher",
          checked = flags.enablePromoVouchers,
          enabled = canEditFlags,
          switchTag = "feature_flag_vouchers_switch",
          onCheckedChange = { onSaveFeatureFlags(flags.copy(enablePromoVouchers = it)) },
        )
      }
    }

    item {
      CustomShiftManagementItems(
        customShiftTypes = customShiftTypes,
        canEdit = canEditGlobalShifts,
        onSaveCustomShift = onSaveCustomShift,
        onToggleCustomShift = onToggleCustomShift,
        onDeleteCustomShift = onDeleteCustomShift,
        onSaveCustomShiftFull = onSaveCustomShiftFull,
      )
    }
  }
}

@Composable
private fun FeatureFlagToggleRow(
  label: String,
  checked: Boolean,
  enabled: Boolean,
  switchTag: String = "",
  onCheckedChange: (Boolean) -> Unit,
) {
  val c = devColors()
  Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = c.textPrimary,
      modifier = Modifier.weight(1f),
    )
    Switch(
      checked = checked,
      enabled = enabled,
      colors = devSwitchColors(),
      onCheckedChange = onCheckedChange,
      modifier = if (switchTag.isNotBlank()) Modifier.testTag(switchTag) else Modifier,
    )
  }
}

@Composable
fun MaintenanceModeSection(
  state: DeveloperCenterUiState,
  onSaveMaintenance: (MaintenanceConfig) -> Unit,
) {
  val c = devColors()
  val canToggle = DeveloperRbacPolicy.canManageMaintenance(state.access)
  val current = state.maintenanceConfig
  var enabled by remember(current) { mutableStateOf(current.isEnabled) }
  var message by remember(current) { mutableStateOf(current.message) }
  var confirmToggle by remember { mutableStateOf(false) }

  if (confirmToggle) {
    DevConfirmActionDialog(
      title = if (enabled) "Aktifkan Maintenance?" else "Matikan Maintenance?",
      message =
        if (enabled) "Pengguna akan melihat layar pemeliharaan. Owner tetap bisa masuk."
        else "Aplikasi kembali normal untuk semua pengguna.",
      confirmLabel = if (enabled) "Aktifkan" else "Nonaktifkan",
      isDestructive = enabled,
      onConfirm = {
        confirmToggle = false
        onSaveMaintenance(current.copy(isEnabled = enabled, message = message))
      },
      onDismiss = { confirmToggle = false },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_maintenance_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Mode Maintenance",
        subtitle = "Batasi akses sementara selama pemeliharaan",
      )
    }

    item {
      DevCenterCard(
        borderColor =
          if (current.isEnabled) c.danger.copy(alpha = 0.50f)
          else c.border,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Default.Build,
              contentDescription = null,
              tint = if (current.isEnabled) c.danger else c.success,
            )
            Column {
              Text(
                text = if (current.isEnabled) "Maintenance Aktif" else "Aplikasi Normal",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
              )
              Text(
                text = "Owner dikecualikan",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
              )
            }
          }
          Switch(
            checked = enabled,
            enabled = canToggle,
            colors = devSwitchColors(),
            onCheckedChange = { enabled = it },
            modifier = Modifier.testTag("maintenance_mode_switch"),
          )
        }

        OutlinedTextField(
          value = message,
          onValueChange = { message = it.take(260) },
          enabled = canToggle,
          label = { Text("Pesan untuk Pengguna") },
          minLines = 3,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        if (canToggle) {
          Button(
            onClick = { confirmToggle = true },
            colors =
              LocalThemeTokens.current.let { tokens ->
                ButtonDefaults.buttonColors(
                  containerColor = if (enabled) tokens.dangerSolidBg else tokens.buttonPrimaryBg,
                  contentColor = if (enabled) tokens.onDangerSolid else tokens.buttonPrimaryFg,
                )
              },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_maintenance_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Simpan Pengaturan", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun AccountDeletionReportsSection(
  state: DeveloperCenterUiState,
  onUpdateRequestStatus: (
    com.example.data.model.AccountDeletionRequestRecord,
    com.example.data.model.AccountDeletionRequestStatus,
    String,
    () -> Unit,
  ) -> Unit = { _, _, _, _ -> },
) {
  val c = devColors()
  val canUpdate = DeveloperRbacPolicy.canUpdateAccountDeletionReports(state.access)
  var statusFilter by remember {
    mutableStateOf<com.example.data.model.AccountDeletionRequestStatus?>(null)
  }
  var activeRequest by remember {
    mutableStateOf<com.example.data.model.AccountDeletionRequestRecord?>(null)
  }

  activeRequest?.let { req ->
    var newStatus by remember(req.id) { mutableStateOf(req.status) }
    var adminNote by remember(req.id) { mutableStateOf(req.adminNote) }

    Dialog(
      onDismissRequest = { activeRequest = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.bgShell,
        border = BorderStroke(1.dp, c.borderStrong),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp)
            .heightIn(max = 600.dp),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Tinjau Laporan Hapus Akun",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "${req.effectiveUserLabel} (${req.userEmail.ifBlank { req.userId }})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (req.consentAccepted) c.success.copy(alpha = 0.14f) else c.danger.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, if (req.consentAccepted) c.success else c.danger),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text =
                    if (req.consentAccepted) {
                      "Persetujuan User: DISETUJUI (Checklist Dicentang)"
                    } else {
                      "Persetujuan User: BELUM DISETUJUI"
                    },
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (req.consentAccepted) c.success else c.danger,
                )
                if (req.consentText.isNotBlank()) {
                  Text(
                    text = "\"${req.consentText}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textPrimary,
                  )
                }
                if (req.consentAcceptedAtMillis > 0L) {
                  Text(
                    text = "Disetujui pada: ${formatDevTimestamp(req.consentAcceptedAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                  )
                }
              }
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              com.example.data.model.AccountDeletionRequestStatus.entries.forEach { st ->
                val selected = newStatus == st
                FilterChip(
                  selected = selected,
                  enabled = canUpdate,
                  onClick = { newStatus = st },
                  label = { Text(st.label) },
                  colors = devFilterChipColors(),
                  border = devFilterChipBorder(selected),
                  modifier = Modifier.testTag("deletion_status_chip_${st.name.lowercase()}"),
                )
              }
            }
            OutlinedTextField(
              value = adminNote,
              onValueChange = { adminNote = it.take(400) },
              enabled = canUpdate,
              label = { Text("Catatan Admin / Verifikasi") },
              minLines = 2,
              colors = devTextFieldColors(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("dev_deletion_admin_note_input"),
            )
          }
          HorizontalDivider(color = c.border)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { activeRequest = null },
              border = BorderStroke(1.dp, c.borderStrong),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
              Text("Tutup", color = c.textSecondary)
            }
            if (canUpdate) {
              Button(
                onClick = {
                  onUpdateRequestStatus(req, newStatus, adminNote) { activeRequest = null }
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dev_deletion_save_review_button"),
              ) {
                Text("Simpan Tinjauan", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }

  val allRequests = state.accountDeletionRequests
  val consentApprovedCount = allRequests.count { it.consentAccepted }
  val filtered =
    allRequests.filter { req -> statusFilter == null || req.status == statusFilter }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_account_deletion_reports_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Laporan Penghapusan Akun",
        subtitle = "Audit permintaan hapus akun & bukti persetujuan checklist user",
      )
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DevMetricCard(
          icon = Icons.Default.DeleteForever,
          label = "Total Laporan",
          value = allRequests.size.toString(),
          subtitle = "Permintaan masuk",
          accent = c.danger,
          modifier = Modifier.weight(1f).testTag("dev_deletion_total_metric"),
        )
        DevMetricCard(
          icon = Icons.Default.VerifiedUser,
          label = "Persetujuan User",
          value = consentApprovedCount.toString(),
          subtitle = "Checklist disetujui",
          accent = c.success,
          modifier = Modifier.weight(1f).testTag("dev_deletion_consent_metric"),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = statusFilter == null,
          onClick = { statusFilter = null },
          label = { Text("Semua (${allRequests.size})") },
          colors = devFilterChipColors(),
          border = devFilterChipBorder(statusFilter == null),
        )
        com.example.data.model.AccountDeletionRequestStatus.entries.forEach { st ->
          val selected = statusFilter == st
          FilterChip(
            selected = selected,
            onClick = { statusFilter = st },
            label = { Text(st.label) },
            colors = devFilterChipColors(),
            border = devFilterChipBorder(selected),
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.DeleteForever,
          title = "Belum ada laporan penghapusan akun",
          subtitle = "Setiap user yang mengajukan hapus akun beserta persetujuannya akan tercatat di sini.",
        )
      }
    } else {
      items(filtered, key = { it.id }) { req ->
        DevCenterCard(
          modifier = Modifier.testTag("deletion_report_card_${req.id}"),
        ) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DevStatusPill(
              text = req.status.label,
              color =
                when (req.status) {
                  com.example.data.model.AccountDeletionRequestStatus.SUBMITTED -> c.warning
                  com.example.data.model.AccountDeletionRequestStatus.COMPLETED -> c.danger
                  com.example.data.model.AccountDeletionRequestStatus.REVIEWED -> c.success
                },
            )
            DevStatusPill(
              text =
                if (req.consentAccepted) "Persetujuan User: Disetujui" else "Persetujuan User: Belum Disetujui",
              color = if (req.consentAccepted) c.success else c.danger,
              modifier = Modifier.testTag("deletion_consent_badge_${req.id}"),
            )
            DevStatusPill("Akun Google Terhubung", c.info)
          }

          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = req.effectiveUserLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
            Text(
              text = "Email Google: ${req.userEmail.ifBlank { "-" }}",
              style = MaterialTheme.typography.bodySmall,
              color = c.textSecondary,
            )
            Text(
              text = "UID: ${req.userId.ifBlank { "-" }}",
              style = MaterialTheme.typography.labelSmall,
              color = c.textMuted,
            )
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (req.consentAccepted) c.success.copy(alpha = 0.12f) else c.danger.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, if (req.consentAccepted) c.success else c.danger),
            modifier = Modifier.fillMaxWidth().testTag("deletion_consent_proof_${req.id}"),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = if (req.consentAccepted) c.success else c.danger,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text =
                    if (req.consentAccepted) {
                      "Persetujuan User Disetujui (Checklist Dicentang)"
                    } else {
                      "Persetujuan User Tidak Tercatat"
                    },
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (req.consentAccepted) c.success else c.danger,
                )
              }
              if (req.consentText.isNotBlank()) {
                Text(
                  text = "\"${req.consentText}\"",
                  style = MaterialTheme.typography.bodySmall,
                  color = c.textPrimary,
                )
              }
              Text(
                text =
                  if (req.consentAcceptedAtMillis > 0L) {
                    "Waktu Persetujuan: ${formatDevTimestamp(req.consentAcceptedAtMillis)}"
                  } else {
                    "Waktu Diajukan: ${formatDevTimestamp(req.createdAtMillis)}"
                  },
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text =
                  "Data Cloud & Perangkat: " +
                    if (req.deletedCloudAndLocal) "Dihapus Permanen" else "Menunggu Penghapusan",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
              )
              if (req.adminNote.isNotBlank()) {
                Text(
                  text = "Catatan (${req.processedByEmail.ifBlank { "Staff" }}): ${req.adminNote}",
                  style = MaterialTheme.typography.labelSmall,
                  color = c.info,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (canUpdate) {
              OutlinedButton(
                onClick = { activeRequest = req },
                border = BorderStroke(1.dp, c.borderStrong),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("deletion_report_review_button_${req.id}"),
              ) {
                Text("Tinjau", color = c.primary, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}
