package com.example.ui.screens.developer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.DonorStatus
import com.example.data.model.PromoVoucher
import com.example.data.model.RegisteredUserRecord
import com.example.data.model.TransactionStatus
import com.example.data.model.UserAccountStatus
import com.example.data.model.formatRupiah
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens
import java.util.Locale

@Composable
fun UserManagementSection(
  state: DeveloperCenterUiState,
  onUpdateUserStatus: (RegisteredUserRecord, UserAccountStatus, String) -> Unit,
  onSendDirectMessage: (
    targetUid: String,
    targetEmail: String,
    targetLabel: String,
    title: String,
    body: String,
    category: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _ -> },
  onDeleteUser: (RegisteredUserRecord) -> Unit = {},
) {
  val c = devColors()
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<UserAccountStatus?>(null) }
  var selectedUser by remember { mutableStateOf<RegisteredUserRecord?>(null) }
  var dmTargetUser by remember { mutableStateOf<RegisteredUserRecord?>(null) }
  var deleteConfirmUser by remember { mutableStateOf<RegisteredUserRecord?>(null) }
  val canViewDetail = DeveloperRbacPolicy.canViewUserDetail(state.access)
  val canViewCoins = DeveloperRbacPolicy.canViewUserCoinStatus(state.access)
  val canViewBuyers = DeveloperRbacPolicy.canViewCoinBuyers(state.access)
  val canChangeStatus = DeveloperRbacPolicy.canChangeUserStatus(state.access)
  val canDisableUser = DeveloperRbacPolicy.canDisableUser(state.access)
  val canDeleteUser = DeveloperRbacPolicy.canDeleteUser(state.access)
  val canEditAnyStatus = canChangeStatus || canDisableUser
  val canMessageUser = DeveloperRbacPolicy.canSendInboxMessage(state.access, "ADMIN_MESSAGE")
  val canOpenUserDialog = canViewDetail || canEditAnyStatus || canMessageUser || canDeleteUser

  deleteConfirmUser?.let { victim ->
    AlertDialog(
      onDismissRequest = { deleteConfirmUser = null },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Hapus Profil Pengguna?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text =
            "Data profil ${victim.effectiveName} (${victim.email}) akan dihapus dari Cloud Firestore dan dicatat pada log audit.",
          style = MaterialTheme.typography.bodySmall,
          color = c.textSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteUser(victim)
            deleteConfirmUser = null
          },
          colors =
            LocalThemeTokens.current.let { tokens ->
              ButtonDefaults.buttonColors(
                containerColor = tokens.dangerSolidBg,
                contentColor = tokens.onDangerSolid,
              )
            },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 44.dp).testTag("confirm_delete_user_button"),
        ) {
          Text("Hapus Permanen", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { deleteConfirmUser = null },
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Batal", color = c.textSecondary)
        }
      },
      modifier = Modifier.testTag("delete_user_confirm_dialog"),
    )
  }

  dmTargetUser?.let { recipient ->
    var dmTitle by remember(recipient.uid) { mutableStateOf("") }
    var dmBody by remember(recipient.uid) { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { dmTargetUser = null },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Kirim Pesan", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "${recipient.effectiveName} (${recipient.email})",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
          )
          OutlinedTextField(
            value = dmTitle,
            onValueChange = { dmTitle = it.take(120) },
            label = { Text("Judul") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("user_dm_title_input"),
          )
          OutlinedTextField(
            value = dmBody,
            onValueChange = { dmBody = it.take(800) },
            label = { Text("Isi Pesan") },
            minLines = 3,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("user_dm_body_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSendDirectMessage(
              recipient.uid,
              recipient.email,
              recipient.effectiveName,
              dmTitle.trim(),
              dmBody.trim(),
              "ADMIN_MESSAGE",
            ) {
              dmTargetUser = null
            }
          },
          enabled = dmTitle.isNotBlank() && dmBody.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 44.dp).testTag("user_dm_send_button"),
        ) {
          Text("Kirim", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { dmTargetUser = null },
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Batal", color = c.textSecondary)
        }
      },
    )
  }

  selectedUser?.let { target ->
    var nextStatus by remember(target.uid) { mutableStateOf(target.accountStatus) }
    var reason by remember(target.uid) { mutableStateOf(target.restrictionReason) }
    val canSaveSelectedStatus = DeveloperRbacPolicy.canUpdateUserStatusTo(state.access, nextStatus)
    Dialog(
      onDismissRequest = { selectedUser = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.bgShell,
        border = BorderStroke(1.dp, c.border),
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Detail Pengguna",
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(target.effectiveName, fontWeight = FontWeight.Bold, color = c.textPrimary)
              Text(target.email, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
              if (canViewDetail) {
                Text(
                  text = "UID: ${target.uid}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = c.textMuted,
                )
              }
            }
            if (canViewDetail || canViewCoins) {
              HorizontalDivider(color = c.border)
              if (canViewDetail || canViewCoins) {
                DevKeyValueRow("Saldo Koin", "${target.coinBalance}")
                DevKeyValueRow("Total Diperoleh", "${target.totalCoinsEarned} Koin")
                DevKeyValueRow("Total Terpakai", "${target.totalCoinsSpent} Koin")
                DevKeyValueRow("Koin Donasi", "${target.donationCoinsEarned} Koin")
              }
              if (canViewDetail) {
                DevKeyValueRow("Donasi", "${target.donationCount}x (${target.donorStatus.label})")
                DevKeyValueRow("Pola Shift", target.shiftPatternSystem.label)
                DevKeyValueRow("Durasi Jadwal", "${target.scheduleHorizonMonths} Bulan")
                DevKeyValueRow("Pembaruan", formatDevTimestamp(target.updatedAtMillis))
              }
            }

            if (canMessageUser) {
              OutlinedButton(
                onClick = {
                  selectedUser = null
                  dmTargetUser = target
                },
                border = BorderStroke(1.dp, c.borderStrong),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("user_detail_send_message_button"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Kirim Pesan", color = c.primary, fontWeight = FontWeight.SemiBold)
              }
            }
            if (canEditAnyStatus) {
              HorizontalDivider(color = c.border)
              Text("Status Akun", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = c.textPrimary)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                UserAccountStatus.entries.forEach { st ->
                  val selected = nextStatus == st
                  val statusAllowed = DeveloperRbacPolicy.canUpdateUserStatusTo(state.access, st)
                  FilterChip(
                    selected = selected,
                    enabled = statusAllowed,
                    onClick = { if (statusAllowed) nextStatus = st },
                    label = { Text(st.label) },
                    colors = devFilterChipColors(),
                    border = devFilterChipBorder(selected),
                    modifier = Modifier.testTag("user_status_chip_${st.name.lowercase()}"),
                  )
                }
              }
              OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(150) },
                label = { Text("Alasan (opsional)") },
                singleLine = true,
                colors = devTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("user_status_reason_input"),
              )
            }
            val isProtectedOwnerOrSelf =
              DeveloperConfig.isOwnerEmail(target.email) || target.uid == state.access.uid
            if (canDeleteUser && !isProtectedOwnerOrSelf) {
              HorizontalDivider(color = c.border)
              OutlinedButton(
                onClick = {
                  selectedUser = null
                  deleteConfirmUser = target
                },
                border = BorderStroke(1.dp, c.danger.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("user_detail_delete_button"),
              ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hapus Pengguna", color = c.danger, fontWeight = FontWeight.SemiBold)
              }
            }
          }
          HorizontalDivider(color = c.border)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { selectedUser = null },
              border = BorderStroke(1.dp, c.borderStrong),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            ) {
              Text("Tutup", color = c.textSecondary, fontWeight = FontWeight.SemiBold)
            }
            if (canEditAnyStatus) {
              Button(
                onClick = {
                  onUpdateUserStatus(target, nextStatus, reason)
                  selectedUser = null
                },
                enabled = canSaveSelectedStatus,
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("user_status_save_button"),
              ) {
                Text("Simpan", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }

  val filtered =
    state.registeredUsers.filter { u ->
      val matchStatus = statusFilter == null || u.accountStatus == statusFilter
      val q = searchQuery.trim().lowercase()
      val matchQ =
        q.isBlank() ||
          u.displayName.lowercase().contains(q) ||
          u.email.lowercase().contains(q) ||
          u.uid.lowercase().contains(q)
      matchStatus && matchQ
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_user_management_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Manajemen Pengguna",
        subtitle = "${state.registeredUsers.size} akun terdaftar",
      )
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
          modifier = Modifier.fillMaxWidth().testTag("dev_user_search_input"),
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = { Text("Semua (${state.registeredUsers.size})") },
            colors = devFilterChipColors(),
            border = devFilterChipBorder(statusFilter == null),
          )
          UserAccountStatus.entries.forEach { st ->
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
    }

    if (filtered.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.Group,
          title = "Tidak ada pengguna",
          subtitle = "Ubah filter atau kata kunci pencarian.",
        )
      }
    } else {
      items(filtered, key = { it.uid }) { user ->
        DevCenterCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(c.info.copy(alpha = if (c.isDark) 0.18f else 0.10f)),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = user.effectiveName.take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.info,
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = user.effectiveName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  if (canViewDetail) {
                    "${user.email.ifBlank { user.uid }} • ${user.shiftPatternSystem.shortLabel} • ${user.scheduleHorizonMonths} bln"
                  } else {
                    user.email.ifBlank { user.uid }
                  },
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val stColor =
                  when (user.accountStatus) {
                    UserAccountStatus.ACTIVE -> c.success
                    UserAccountStatus.RESTRICTED -> c.warning
                    UserAccountStatus.SUSPENDED -> c.danger
                  }
                DevStatusPill(user.accountStatus.label, stColor)
                if (canViewCoins || canViewDetail) {
                  DevStatusPill("${user.coinBalance} Koin", c.info)
                }
                if ((canViewBuyers || canViewDetail) && user.donorStatus.isDonor) {
                  DevStatusPill("LV.${user.donorStatus.level}", c.warning)
                }
              }
            }
            if (canOpenUserDialog) {
              OutlinedButton(
                onClick = { selectedUser = user },
                border = BorderStroke(1.dp, c.borderStrong),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 44.dp).testTag("user_detail_button_${user.uid}"),
              ) {
                Text("Detail", color = c.primary, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DonationsCoinsSection(
  state: DeveloperCenterUiState,
  onSendAppreciation: (RegisteredUserRecord, String, String, () -> Unit) -> Unit,
) {
  val c = devColors()
  val canViewBuyers = DeveloperRbacPolicy.canViewCoinBuyers(state.access)
  val canViewCoinStatus = DeveloperRbacPolicy.canViewUserCoinStatus(state.access)
  val donors =
    if (canViewBuyers) state.registeredUsers.filter { it.donationCount > 0 || it.donationCoinsEarned > 0 }
    else emptyList()
  var targetDonor by remember { mutableStateOf<RegisteredUserRecord?>(null) }

  targetDonor?.let { donor ->
    var title by remember(donor.uid) { mutableStateOf("Terima Kasih, ${donor.donorStatus.label}!") }
    var body by remember(donor.uid) {
      mutableStateOf("Terima kasih atas dukungan Anda untuk pengembangan SuperShift.")
    }
    AlertDialog(
      onDismissRequest = { targetDonor = null },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Kirim Apresiasi", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("${donor.effectiveName} (${donor.email})", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(80) },
            label = { Text("Judul") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("appreciation_title_input"),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it.take(400) },
            label = { Text("Pesan") },
            minLines = 3,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("appreciation_body_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSendAppreciation(donor, title, body) { targetDonor = null }
          },
          enabled = title.isNotBlank() && body.isNotBlank(),
          colors =
            LocalThemeTokens.current.let { tokens ->
              ButtonDefaults.buttonColors(
                containerColor = tokens.successSolidBg,
                contentColor = tokens.onSuccessSolid,
              )
            },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 44.dp).testTag("confirm_send_appreciation"),
        ) {
          Text("Kirim", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { targetDonor = null },
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Batal", color = c.textSecondary)
        }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_donations_coins_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Donasi & Koin",
        subtitle = "Ringkasan donatur & saldo koin",
      )
    }

    if (canViewBuyers || canViewCoinStatus) {
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          if (canViewBuyers) {
            DevMetricCard(
              icon = Icons.Default.Favorite,
              label = "Total Donatur",
              value = donors.size.toString(),
              subtitle = "${donors.sumOf { it.donationCount }}x donasi",
              accent = c.warning,
              modifier = Modifier.weight(1f).testTag("donations_total_donors_card"),
            )
          }
          if (canViewCoinStatus) {
            DevMetricCard(
              icon = Icons.Default.MonetizationOn,
              label = "Koin Beredar",
              value = state.registeredUsers.sumOf { it.coinBalance }.toString(),
              subtitle = "Total pengguna",
              accent = c.success,
              modifier = Modifier.weight(1f).testTag("donations_circulating_coins_card"),
            )
          }
        }
      }
    }

    if (canViewBuyers) {
      item {
        DevCenterCard {
          Text(
            text = "Level Donatur",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DonorStatus.ALL_DONOR_LEVELS.forEach { level ->
              val count = donors.count { it.donorStatus == level }
              DevStatusPill("${level.label}: $count", c.info)
            }
          }
        }
      }

      if (donors.isEmpty()) {
        item {
          DevEmptyStateCard(
            icon = Icons.Default.Favorite,
            title = "Belum ada donatur",
          )
        }
      } else {
        items(donors, key = { it.uid }) { donor ->
          DevCenterCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = donor.effectiveName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = c.textPrimary,
                )
                Text(
                  text = donor.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = c.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  DevStatusPill("LV.${donor.donorStatus.level} • ${donor.donorStatus.label}", c.warning)
                  if (canViewCoinStatus || canViewBuyers) {
                    DevStatusPill("${donor.donationCoinsEarned} Koin", c.success)
                  }
                }
              }
              Button(
                onClick = { targetDonor = donor },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 44.dp).testTag("send_appreciation_${donor.uid}"),
              ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Apresiasi")
              }
            }
          }
        }
      }
    } else if (canViewCoinStatus) {
      if (state.registeredUsers.isEmpty()) {
        item {
          DevEmptyStateCard(
            icon = Icons.Default.MonetizationOn,
            title = "Belum ada data koin pengguna",
          )
        }
      } else {
        items(state.registeredUsers, key = { it.uid }) { user ->
          DevCenterCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user.effectiveName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
              }
              DevStatusPill("${user.coinBalance} Koin", c.success)
            }
          }
        }
      }
    }
  }
}

@Composable
fun FinanceSection(
  state: DeveloperCenterUiState,
  onExportReport: (String) -> Unit = {},
) {
  val c = devColors()
  val context = LocalContext.current
  val canViewRevenue = DeveloperRbacPolicy.canViewRevenue(state.access)
  val canViewReports = DeveloperRbacPolicy.canViewFinancialReports(state.access)
  val canViewTxList = DeveloperRbacPolicy.canViewTransactionList(state.access)
  val canDownloadReports = DeveloperRbacPolicy.canDownloadReports(state.access)

  var statusFilter by remember { mutableStateOf<TransactionStatus?>(null) }

  val txs = if (canViewTxList || canViewRevenue || canViewReports) state.transactions else emptyList()
  val filteredTxs = if (statusFilter == null) txs else txs.filter { it.status == statusFilter }
  val successTotal = txs.filter { it.status == TransactionStatus.SUCCESS }.sumOf { it.amountIdr }
  val pendingTotal = txs.filter { it.status == TransactionStatus.PENDING }.sumOf { it.amountIdr }
  val refundedTotal = txs.filter { it.status == TransactionStatus.REFUNDED }.sumOf { it.amountIdr }
  val tierBreakdown =
    filteredTxs.groupBy { it.tierTitle.ifBlank { "Donasi Umum" } }
      .entries
      .sortedByDescending { entry -> entry.value.sumOf { it.amountIdr } }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_finance_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Keuangan",
        subtitle = "Riwayat transaksi donasi (${txs.size} tercatat)",
        trailing =
          if (canDownloadReports) {
            {
              OutlinedButton(
                onClick = {
                  val csv =
                    buildString {
                      appendLine("ID,Email,Tier,AmountIDR,Coins,Status,Method,Timestamp")
                      filteredTxs.forEach { tx ->
                        appendLine(
                          "${tx.id},${tx.userEmail},${tx.tierTitle.replace(",", " ")},${tx.amountIdr},${tx.coinsGranted},${tx.status.name},${tx.paymentMethod},${formatDevTimestamp(tx.createdAtMillis)}"
                        )
                      }
                    }
                  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  clipboard?.setPrimaryClip(ClipData.newPlainText("SuperShift Finance Report", csv))
                  onExportReport(
                    "Laporan keuangan (${filteredTxs.size} transaksi, total ${formatRupiah(filteredTxs.sumOf { it.amountIdr })}) berhasil disalin."
                  )
                },
                border = BorderStroke(1.dp, c.borderStrong),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("finance_export_report_button"),
              ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Unduh Laporan", color = c.primary, fontWeight = FontWeight.SemiBold)
              }
            }
          } else null,
      )
    }

    if (canViewRevenue || canViewReports) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (canViewRevenue) {
              DevMetricCard(
                icon = Icons.Default.Payments,
                label = "Pendapatan",
                value = formatRupiah(successTotal),
                subtitle = "${txs.count { it.status == TransactionStatus.SUCCESS }} berhasil",
                accent = c.success,
                modifier = Modifier.weight(1f).testTag("finance_revenue_card"),
              )
            }
            if (canViewReports) {
              DevMetricCard(
                icon = Icons.Default.MonetizationOn,
                label = "Refund",
                value = formatRupiah(refundedTotal),
                subtitle = "${txs.count { it.status == TransactionStatus.REFUNDED }} refund",
                accent = c.danger,
                modifier = Modifier.weight(1f).testTag("finance_refund_card"),
              )
            }
          }
          if (canViewReports) {
            DevMetricCard(
              icon = Icons.Default.Schedule,
              label = "Tertunda (Pending)",
              value = formatRupiah(pendingTotal),
              subtitle = "${txs.count { it.status == TransactionStatus.PENDING }} menunggu verifikasi",
              accent = c.warning,
              modifier = Modifier.fillMaxWidth().testTag("finance_pending_card"),
            )
          }
        }
      }
    }

    if (canViewTxList || canViewReports) {
      item {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = { Text("Semua (${txs.size})") },
            colors = devFilterChipColors(),
            border = devFilterChipBorder(statusFilter == null),
            modifier = Modifier.testTag("finance_filter_all"),
          )
          TransactionStatus.entries.forEach { st ->
            val selected = statusFilter == st
            val count = txs.count { it.status == st }
            FilterChip(
              selected = selected,
              onClick = { statusFilter = st },
              label = { Text("${st.label} ($count)") },
              colors = devFilterChipColors(),
              border = devFilterChipBorder(selected),
              modifier = Modifier.testTag("finance_filter_${st.name.lowercase()}"),
            )
          }
        }
      }
    }

    if (canViewReports && tierBreakdown.isNotEmpty()) {
      item {
        DevCenterCard(modifier = Modifier.testTag("finance_tier_breakdown_card")) {
          Text(
            text = "Ringkasan per Tier",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          tierBreakdown.forEach { (tierTitle, items) ->
            DevKeyValueRow(
              label = "$tierTitle (${items.size}x)",
              value = formatRupiah(items.sumOf { it.amountIdr }),
            )
          }
        }
      }
    }

    if (canViewTxList) {
      if (filteredTxs.isEmpty()) {
        item {
          DevEmptyStateCard(
            icon = Icons.Default.Payments,
            title = "Belum ada transaksi",
          )
        }
      } else {
        items(filteredTxs, key = { it.id }) { tx ->
          DevCenterCard {
            Row(
              modifier = Modifier.fillMaxWidth().testTag("finance_tx_card_${tx.id}"),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "${tx.tierTitle} (+${tx.coinsGranted} Koin)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = c.textPrimary,
                )
                Text(
                  text = "${tx.userEmail} • ${formatDevTimestamp(tx.createdAtMillis)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = c.textSecondary,
                )
              }
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = formatRupiah(tx.amountIdr),
                  style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = c.success,
                )
                DevStatusPill(
                  text = tx.status.label,
                  color =
                    when (tx.status) {
                      TransactionStatus.SUCCESS -> c.success
                      TransactionStatus.PENDING -> c.warning
                      TransactionStatus.REFUNDED -> c.danger
                    },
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
fun PromoVouchersSection(
  state: DeveloperCenterUiState,
  onSaveVoucher: (PromoVoucher, () -> Unit) -> Unit,
) {
  val c = devColors()
  val canCreate = DeveloperRbacPolicy.canCreateVoucher(state.access)
  val canEdit = DeveloperRbacPolicy.canEditVoucher(state.access)
  val canDisable = DeveloperRbacPolicy.canDisableVoucher(state.access)
  var showCreate by remember { mutableStateOf(false) }

  if (showCreate && canCreate) {
    var code by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var coinsText by remember { mutableStateOf("5") }
    var limitText by remember { mutableStateOf("50") }
    AlertDialog(
      onDismissRequest = { showCreate = false },
      containerColor = c.bgShell,
      titleContentColor = c.textPrimary,
      textContentColor = c.textSecondary,
      title = { Text("Buat Voucher", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = code,
            onValueChange = { code = it.uppercase(Locale.US).filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24) },
            label = { Text("Kode Voucher") },
            placeholder = { Text("SHIFT2026") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = desc,
            onValueChange = { desc = it.take(120) },
            label = { Text("Deskripsi") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = coinsText,
              onValueChange = { coinsText = it.filter { ch -> ch.isDigit() }.take(3) },
              label = { Text("Bonus Koin") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = devTextFieldColors(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = limitText,
              onValueChange = { limitText = it.filter { ch -> ch.isDigit() }.take(4) },
              label = { Text("Kuota") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = devTextFieldColors(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveVoucher(
              PromoVoucher(
                code = code,
                title = desc.ifBlank { "Voucher Koin SuperShift" },
                bonusCoins = coinsText.toIntOrNull()?.coerceAtLeast(1) ?: 5,
                maxRedemptions = limitText.toIntOrNull()?.coerceAtLeast(1) ?: 50,
                isActive = true,
              )
            ) { showCreate = false }
          },
          enabled = code.length >= 3,
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text("Simpan", fontWeight = FontWeight.SemiBold)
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
    modifier = Modifier.fillMaxSize().testTag("dev_promo_vouchers_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Promo & Voucher",
        subtitle = "Kelola kode bonus koin",
        trailing =
          if (canCreate) {
            {
              Button(
                onClick = { showCreate = true },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 44.dp).testTag("create_voucher_button"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Voucher", fontWeight = FontWeight.SemiBold)
              }
            }
          } else null,
      )
    }

    if (state.promoVouchers.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.ConfirmationNumber,
          title = "Belum ada voucher",
        )
      }
    } else {
      items(state.promoVouchers, key = { it.code }) { voucher ->
        val canToggleThisVoucher = if (voucher.isActive) canDisable else canEdit
        DevCenterCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = voucher.code,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = c.primary,
              )
              Text(
                text = voucher.title.ifBlank { "Voucher Koin" },
                style = MaterialTheme.typography.bodySmall,
                color = c.textPrimary,
              )
              Text(
                text = "+${voucher.bonusCoins} Koin • ${voucher.usedCount}/${voucher.maxRedemptions} klaim",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
              )
            }
            if (canEdit || canDisable) {
              Switch(
                checked = voucher.isActive,
                enabled = canToggleThisVoucher,
                colors = devSwitchColors(),
                onCheckedChange = { enabled ->
                  if (DeveloperRbacPolicy.canSaveVoucher(state.access, voucher.copy(isActive = enabled))) {
                    onSaveVoucher(voucher.copy(isActive = enabled)) {}
                  }
                },
                modifier = Modifier.testTag("voucher_switch_${voucher.code}"),
              )
            } else {
              DevStatusPill(
                text = if (voucher.isActive) "Aktif" else "Nonaktif",
                color = if (voucher.isActive) c.success else c.textMuted,
              )
            }
          }
        }
      }
    }
  }
}
