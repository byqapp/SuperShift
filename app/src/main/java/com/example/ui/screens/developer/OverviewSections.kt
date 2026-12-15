package com.example.ui.screens.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperStatsSummary
import com.example.data.model.DeveloperSubmenu
import com.example.data.model.DonorStatus
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.SupportTicketStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.UserAccountStatus
import com.example.data.model.formatRupiah
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardDeveloperSection(
  state: DeveloperCenterUiState,
  developerStats: DeveloperStatsSummary?,
  customShiftCount: Int,
  onRefresh: () -> Unit,
  onSelectSubmenu: (DeveloperSubmenu) -> Unit = {},
) {
  val c = devColors()
  val canReadUsers = DeveloperRbacPolicy.canReadUsersCatalog(state.access)
  val canViewCoinStatus = DeveloperRbacPolicy.canViewUserCoinStatus(state.access)
  val canViewRevenue = DeveloperRbacPolicy.canViewRevenue(state.access)
  val hasFinanceAccess = DeveloperRbacPolicy.canReadFinance(state.access)
  val canViewHealth = DeveloperRbacPolicy.canViewAppHealth(state.access)
  val canReadTickets = DeveloperRbacPolicy.canReadTickets(state.access)

  val users = if (canReadUsers) state.registeredUsers else emptyList()
  val now = System.currentTimeMillis()
  val active7d =
    if (users.isNotEmpty()) users.count { (now - it.updatedAtMillis) <= 7L * 24 * 60 * 60 * 1000L }
    else if (canReadUsers) developerStats?.activeLast7Days ?: 0
    else 0
  val totalUsers =
    if (users.isNotEmpty()) users.size
    else if (canReadUsers) developerStats?.totalRegisteredUsers ?: 0
    else 0
  val totalDonors =
    if (users.isNotEmpty()) users.count { it.donationCount > 0 || it.donationCoinsEarned > 0 }
    else if (canReadUsers) developerStats?.totalDonors ?: 0
    else 0
  val circulatingCoins = if (canViewCoinStatus) users.sumOf { it.coinBalance.toLong() } else 0L
  val successRev =
    if (canViewRevenue) state.transactions.filter { it.status == TransactionStatus.SUCCESS }.sumOf { it.amountIdr }
    else 0L
  val openTicketsCount =
    if (canReadTickets) {
      state.supportTickets.count {
        it.status == SupportTicketStatus.OPEN || it.status == SupportTicketStatus.IN_PROGRESS
      }
    } else 0
  val activeVersionName = state.versionRecord.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }
  val activeVersionCode = state.versionRecord.latestVersionCode.coerceAtLeast(1)

  val quickActions =
    buildList<Triple<DeveloperSubmenu, String, Pair<String, ImageVector>>> {
      if (DeveloperRbacPolicy.canAccessSubmenu(state.access, DeveloperSubmenu.FEEDBACK_SUPPORT)) {
        add(Triple(DeveloperSubmenu.FEEDBACK_SUPPORT, "dev_quick_tickets", "Tiket Support" to Icons.Default.Feedback))
      }
      if (DeveloperRbacPolicy.canAccessSubmenu(state.access, DeveloperSubmenu.ACCOUNT_DELETION_REPORTS)) {
        add(
          Triple(
            DeveloperSubmenu.ACCOUNT_DELETION_REPORTS,
            "dev_quick_deletion_reports",
            "Laporan Hapus Akun (${state.accountDeletionRequests.size})" to Icons.Default.DeleteForever,
          )
        )
      }
      if (DeveloperRbacPolicy.canAccessSubmenu(state.access, DeveloperSubmenu.USER_MANAGEMENT)) {
        add(Triple(DeveloperSubmenu.USER_MANAGEMENT, "dev_quick_users", "Kelola Pengguna" to Icons.Default.Group))
      }
      if (DeveloperRbacPolicy.canAccessSubmenu(state.access, DeveloperSubmenu.FINANCE)) {
        add(Triple(DeveloperSubmenu.FINANCE, "dev_quick_finance", "Keuangan" to Icons.Default.Payments))
      }
      if (DeveloperRbacPolicy.canAccessSubmenu(state.access, DeveloperSubmenu.VERSION_CONTROL)) {
        add(Triple(DeveloperSubmenu.VERSION_CONTROL, "dev_quick_version", "Versi App" to Icons.Default.SystemUpdate))
      }
      if (DeveloperRbacPolicy.canAccessSubmenu(state.access, DeveloperSubmenu.ADMIN_MANAGEMENT)) {
        add(Triple(DeveloperSubmenu.ADMIN_MANAGEMENT, "dev_quick_admins", "Kelola Admin" to Icons.Default.SupervisorAccount))
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_dashboard_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.bannerBg,
        border = BorderStroke(1.dp, c.bannerBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "Ringkasan Sistem",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
              )
              Text(
                text = state.access.email.ifBlank { "Sesi Terverifikasi" },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (state.isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = c.primary,
              )
            } else {
              IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(48.dp).testTag("dev_dashboard_refresh"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = c.primary)
              }
            }
          }

          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DevRolePill(state.access.role)
            DevStatusPill(
              text = if (state.access.isOwnerDeveloper) "Owner Terkunci" else "Sesi Google Terverifikasi",
              color = if (state.access.customClaimsVerified) c.success else c.warning,
            )
            if (state.maintenanceConfig.isEnabled) {
              DevStatusPill("Maintenance Aktif", c.danger)
            }
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DevMetricCard(
            icon = Icons.Default.Group,
            label = "Pengguna",
            value = totalUsers.toString(),
            subtitle = "Cloud Firestore",
            accent = c.info,
            modifier = Modifier.weight(1f).testTag("dev_kpi_users"),
          )
          DevMetricCard(
            icon = Icons.Default.Schedule,
            label = "Aktif 7 Hari",
            value = active7d.toString(),
            subtitle = "Aktivitas terbaru",
            accent = c.success,
            modifier = Modifier.weight(1f).testTag("dev_kpi_active"),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DevMetricCard(
            icon = Icons.Default.Favorite,
            label = "Donatur",
            value = totalDonors.toString(),
            subtitle = if (canViewCoinStatus) "$circulatingCoins koin beredar" else "Status donatur",
            accent = c.warning,
            modifier = Modifier.weight(1f).testTag("dev_kpi_donors"),
          )
          DevMetricCard(
            icon = Icons.Default.HealthAndSafety,
            label =
              when {
                canViewRevenue -> "Pendapatan"
                hasFinanceAccess -> "Transaksi"
                else -> "Shift Kustom"
              },
            value =
              when {
                canViewRevenue -> formatRupiah(successRev)
                hasFinanceAccess -> state.transactions.size.toString()
                else -> customShiftCount.toString()
              },
            subtitle =
              if (canViewHealth && state.appHealth.firestoreConnected) "Cloud Firestore ${state.appHealth.latencyMs} ms"
              else if (canViewHealth) state.appHealth.diagnosticMessage.ifBlank { "Siap" }
              else "Siap",
            accent = c.primary,
            modifier = Modifier.weight(1f).testTag("dev_kpi_secondary"),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DevMetricCard(
            icon = Icons.Default.ConfirmationNumber,
            label = "Tiket Aktif",
            value = if (canReadTickets) openTicketsCount.toString() else "-",
            subtitle = if (canReadTickets) "${state.supportTickets.size} total tiket" else "Butuh izin tiket",
            accent = if (openTicketsCount > 0) c.warning else c.success,
            modifier = Modifier.weight(1f).testTag("dev_kpi_tickets"),
          )
          DevMetricCard(
            icon = Icons.Default.SystemUpdate,
            label = "Versi Rilis",
            value = "v$activeVersionName",
            subtitle = "Build code $activeVersionCode",
            accent = c.info,
            modifier = Modifier.weight(1f).testTag("dev_kpi_version"),
          )
        }
      }
    }

    if (quickActions.isNotEmpty()) {
      item {
        DevCenterCard {
          Text(
            text = "Koordinasi Cepat",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            quickActions.forEach { (submenu, tag, meta) ->
              OutlinedButton(
                onClick = { onSelectSubmenu(submenu) },
                border = BorderStroke(1.dp, c.borderStrong),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag(tag),
              ) {
                Icon(meta.second, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(meta.first, color = c.textPrimary, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }

    item {
      val totalSafe = totalUsers.coerceAtLeast(1)
      val salaryOn =
        if (users.isNotEmpty()) users.count { it.showSalaryFeatures }
        else if (canReadUsers) developerStats?.salaryFeatureEnabledUsers ?: 0
        else 0
      val bpjsOn = if (canReadUsers) developerStats?.bpjsOrPphUsers ?: 0 else 0

      DevCenterCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Layers, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
          Text(
            text = "Adopsi Fitur",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        DevProgressRow("Slip & Estimasi Gaji", salaryOn, totalSafe, c.success)
        DevProgressRow("BPJS / PPh 21", bpjsOn, totalSafe, c.info)
        DevProgressRow("Donatur", totalDonors, totalSafe, c.warning)
      }
    }

    if (DeveloperRbacPolicy.canViewActivityLogs(state.access)) {
      item {
        DevCenterCard {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = c.success, modifier = Modifier.size(18.dp))
            Text(
              text = "Aktivitas Terbaru",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
          }
          if (state.activityLogs.isEmpty()) {
            Text(
              text = "Belum ada aktivitas tercatat.",
              style = MaterialTheme.typography.bodySmall,
              color = c.textSecondary,
            )
          } else {
            state.activityLogs.take(5).forEach { log ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = c.cardSubtle,
                border = BorderStroke(1.dp, c.border),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "${log.actionType.ifBlank { "LOG" }} • ${log.targetLabel.ifBlank { log.summary }}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                  )
                  Text(
                    text = "${log.actorEmail} (${log.actorRole.label}) • ${formatDevTimestamp(log.timestampMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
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
  }
}

@Composable
fun AnalyticsGrafikSection(
  state: DeveloperCenterUiState,
  developerStats: DeveloperStatsSummary?,
) {
  val c = devColors()
  val users = state.registeredUsers
  val total = users.size.coerceAtLeast(1)
  val now = System.currentTimeMillis()
  val active7d = users.count { (now - it.updatedAtMillis) <= 7L * 24 * 60 * 60 * 1000L }
  val active30d = users.count { (now - it.updatedAtMillis) <= 30L * 24 * 60 * 60 * 1000L }
  val horizonCounts =
    if (users.isNotEmpty()) {
      listOf(1, 3, 6, 12).associateWith { m -> users.count { it.scheduleHorizonMonths == m } }
    } else developerStats?.horizonDistribution.orEmpty()
  val themeCounts = developerStats?.themeDistribution.orEmpty()

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_analytics_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Analitik",
        subtitle = "Statistik pengguna, pola shift, jadwal & level donatur",
      )
    }

    item {
      DevCenterCard(modifier = Modifier.testTag("analytics_engagement_card")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Group, contentDescription = null, tint = c.success, modifier = Modifier.size(18.dp))
          Text(
            text = "Keterlibatan Pengguna",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        DevProgressRow("Aktif 7 Hari Terakhir", active7d, total, c.success)
        DevProgressRow("Aktif 30 Hari Terakhir", active30d, total, c.info)
        DevProgressRow("Total Akun Terdaftar", users.size, total, c.primary)
      }
    }

    item {
      DevCenterCard(modifier = Modifier.testTag("analytics_account_status_card")) {
        Text(
          text = "Status Akun Pengguna",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        UserAccountStatus.entries.forEach { st ->
          val count = users.count { it.accountStatus == st }
          val color =
            when (st) {
              UserAccountStatus.ACTIVE -> c.success
              UserAccountStatus.RESTRICTED -> c.warning
              UserAccountStatus.SUSPENDED -> c.danger
            }
          DevProgressRow(st.label, count, total, color)
        }
      }
    }

    item {
      DevCenterCard(modifier = Modifier.testTag("analytics_shift_pattern_card")) {
        Text(
          text = "Distribusi Pola Shift",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        ShiftPatternSystem.entries.forEach { pattern ->
          val count = users.count { it.shiftPatternSystem == pattern }
          DevProgressRow(pattern.label, count, total, c.primary)
        }
      }
    }

    item {
      DevCenterCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Analytics, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
          Text(
            text = "Durasi Jadwal",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        if (horizonCounts.isEmpty()) {
          Text("Belum ada data.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        } else {
          listOf(1, 3, 6, 12).forEach { months ->
            val count = horizonCounts[months] ?: 0
            DevProgressRow("$months Bulan", count, total, c.primary)
          }
        }
      }
    }

    item {
      DevCenterCard {
        Text(
          text = "Tema Aplikasi",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        if (themeCounts.isEmpty()) {
          Text("Belum ada data.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        } else {
          themeCounts.entries.sortedByDescending { it.value }.forEach { (theme, count) ->
            DevProgressRow(theme, count, total, c.info)
          }
        }
      }
    }

    item {
      DevCenterCard {
        Text(
          text = "Level Donatur",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        DonorStatus.ALL_DONOR_LEVELS.forEach { level ->
          val count = users.count { it.donorStatus == level }
          DevProgressRow(level.label, count, total, c.warning)
        }
      }
    }
  }
}

@Composable
fun DevProgressRow(
  label: String,
  count: Int,
  total: Int,
  accent: Color,
) {
  val c = devColors()
  val fraction = (count.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(text = label, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
      Text(
        text = "$count (${(fraction * 100).toInt()}%)",
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
        fontWeight = FontWeight.SemiBold,
        color = accent,
      )
    }
    LinearProgressIndicator(
      progress = { fraction },
      color = accent,
      trackColor = c.border,
      modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
    )
  }
}
