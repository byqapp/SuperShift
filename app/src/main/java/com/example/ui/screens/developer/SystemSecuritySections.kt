package com.example.ui.screens.developer

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AdminPermission
import com.example.data.model.DeveloperCenterUiState
import com.example.data.model.DeveloperConfig
import com.example.data.model.ReleaseVersionRecord
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SecurityOwnerIdentitySection(
  state: DeveloperCenterUiState,
  onReauthenticateOwner: () -> Unit,
  onRefreshClaims: () -> Unit,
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

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_security_owner_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Keamanan Owner",
        subtitle = "Identitas tunggal terkunci & verifikasi perangkat",
      )
    }

    item {
      DevCenterCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = c.primary)
          Text(
            text = "Identitas Owner Tunggal",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        DevKeyValueRow("Email Owner Terkunci", DeveloperConfig.DEVELOPER_EMAIL)
        DevKeyValueRow("UID Firebase Auth", state.access.uid.ifBlank { "-" })
        DevKeyValueRow("Role", state.access.role.label)
        DevKeyValueRow("Metode Autentikasi", "Verifikasi Google Email (byqapp@gmail.com)")
        DevKeyValueRow(
          "Verifikasi Terakhir",
          if (state.access.authTimeSec > 0L) formatDevTimestamp(state.access.authTimeSec * 1000L) else "-",
        )

        HorizontalDivider(color = c.border)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onReauthenticateOwner,
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_reauth_button"),
          ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Autentikasi Ulang Google", maxLines = 1, fontWeight = FontWeight.SemiBold)
          }
          OutlinedButton(
            onClick = onRefreshClaims,
            border = BorderStroke(1.dp, c.borderStrong),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(0.9f).heightIn(min = 48.dp).testTag("owner_refresh_claims_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Segarkan Sesi", color = c.primary, maxLines = 1, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    item {
      DevCenterCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Lock, contentDescription = null, tint = c.success)
          Text(
            text = "Proteksi Akses Permanen",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        DevKeyValueRow("Pengubahan Email Owner", "Terkunci Permanen (Hanya Kode AI Studio)")
        DevKeyValueRow("Deteksi Peran Otomatis", "Google Sign-In Terverifikasi -> Owner / Admin / User")
        DevKeyValueRow("Akses Admin", "Email Terdaftar di Cloud Firestore (/admin_accounts)")
        DevKeyValueRow("Log Audit", "Append-Only Cloud Firestore")
      }
    }
  }
}

@Composable
fun ActivityLogsSection(state: DeveloperCenterUiState) {
  val c = devColors()
  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_activity_logs_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Log Aktivitas",
        subtitle = "Riwayat perubahan Developer Center",
      )
    }

    if (state.activityLogs.isEmpty()) {
      item {
        DevEmptyStateCard(
          icon = Icons.Default.History,
          title = "Belum ada log aktivitas",
        )
      }
    } else {
      items(state.activityLogs, key = { it.id }) { log ->
        DevCenterCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DevStatusPill(log.actionType.ifBlank { "LOG" }, c.info)
            Text(
              text = formatDevTimestamp(log.timestampMillis),
              style = MaterialTheme.typography.labelSmall,
              color = c.textMuted,
            )
          }
          Text(
            text = log.targetLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          if (log.details.isNotBlank()) {
            Text(log.details, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
          }
          Text(
            text = "${log.actorEmail} • ${log.actorRole.label}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = c.success,
          )
        }
      }
    }
  }
}

@Composable
fun DatabaseBackupSection(
  state: DeveloperCenterUiState,
  onCreateBackup: (String) -> Unit,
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
  var backupTitle by remember { mutableStateOf("Snapshot Developer Center") }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_database_backup_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Database & Backup",
        subtitle = "Snapshot data Cloud Firestore",
      )
    }

    item {
      DevCenterCard {
        Text(
          text = "Buat Snapshot Baru",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
        )
        OutlinedTextField(
          value = backupTitle,
          onValueChange = { backupTitle = it.take(100) },
          label = { Text("Label Snapshot") },
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { onCreateBackup(backupTitle.ifBlank { "Snapshot Manual" }) },
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_backup_button"),
        ) {
          Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Buat Snapshot", fontWeight = FontWeight.Bold)
        }
      }
    }

    items(state.backups, key = { it.id }) { backup ->
      DevCenterCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(backup.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Text(
              text = backup.snapshotSummary.ifBlank { "${backup.totalDocs} dokumen tersimpan" },
              style = MaterialTheme.typography.bodySmall,
              color = c.info,
            )
            Text(
              text = "${backup.createdByEmail} • ${formatDevTimestamp(backup.createdAtMillis)}",
              style = MaterialTheme.typography.labelSmall,
              color = c.textMuted,
            )
          }
          DevStatusPill("${backup.totalDocs} Docs", c.success)
        }
      }
    }
  }
}

@Composable
fun AppHealthSection(
  state: DeveloperCenterUiState,
  onRefresh: () -> Unit,
) {
  val c = devColors()
  val health = state.appHealth
  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_app_health_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "App Health",
        subtitle = "Status Cloud Firestore & otorisasi sesi server",
        trailing = {
          OutlinedButton(
            onClick = onRefresh,
            border = BorderStroke(1.dp, c.borderStrong),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 44.dp),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Cek", color = c.primary, fontWeight = FontWeight.SemiBold)
          }
        },
      )
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DevMetricCard(
          icon = Icons.Default.HealthAndSafety,
          label = "Database Cloud",
          value = if (health.firestoreConnected) "Terhubung" else "Perlu Cek",
          subtitle = health.diagnosticMessage.ifBlank { "Cloud Firestore Siap" },
          accent = if (health.firestoreConnected) c.success else c.warning,
          modifier = Modifier.weight(1f),
        )
        DevMetricCard(
          icon = Icons.Default.CheckCircle,
          label = "Respon",
          value = "${health.latencyMs} ms",
          subtitle = "Latensi Cloud",
          accent = c.info,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      val effectiveVersionName = state.versionRecord.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }
      DevCenterCard {
        DevKeyValueRow("Otorisasi Sesi", if (health.claimsVerified) "Valid" else "Mode Standar")
        DevKeyValueRow("Maintenance", if (state.maintenanceConfig.isEnabled) "Aktif" else "Nonaktif")
        DevKeyValueRow("Versi Rilis Aktif", "v$effectiveVersionName (code ${state.versionRecord.latestVersionCode})")
        DevKeyValueRow("Versi Build", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        DevKeyValueRow("Terakhir Dicek", health.lastCheckedLabel.ifBlank { "-" })
      }
    }
  }
}

@Composable
fun VersionControlSection(
  state: DeveloperCenterUiState,
  onSaveVersion: (ReleaseVersionRecord) -> Unit,
) {
  val c = devColors()
  val canUpdate = DeveloperRbacPolicy.canManageVersionControl(state.access)
  val current = state.versionRecord
  var latestName by remember(current) { mutableStateOf(current.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }) }
  var latestCodeText by remember(current) { mutableStateOf(current.latestVersionCode.toString()) }
  var minCodeText by remember(current) { mutableStateOf(current.minSupportedVersionCode.toString()) }
  var notes by remember(current) { mutableStateOf(current.releaseNotes) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_version_control_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Kontrol Versi",
        subtitle = "Atur versi minimum & catatan rilis",
      )
    }

    item {
      DevCenterCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = c.primary)
          Text(
            text = "Konfigurasi Rilis",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        OutlinedTextField(
          value = latestName,
          onValueChange = { latestName = it.take(30) },
          enabled = canUpdate,
          label = { Text("Versi Terbaru (mis. 1.4.0)") },
          singleLine = true,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = latestCodeText,
            onValueChange = { latestCodeText = it.filter { ch -> ch.isDigit() }.take(6) },
            enabled = canUpdate,
            label = { Text("Latest Code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = minCodeText,
            onValueChange = { minCodeText = it.filter { ch -> ch.isDigit() }.take(6) },
            enabled = canUpdate,
            label = { Text("Min Code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it.take(400) },
          enabled = canUpdate,
          label = { Text("Catatan Rilis") },
          minLines = 3,
          colors = devTextFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        if (canUpdate) {
          Button(
            onClick = {
              onSaveVersion(
                current.copy(
                  latestVersionName = latestName.ifBlank { BuildConfig.VERSION_NAME },
                  latestVersionCode = latestCodeText.toIntOrNull()?.coerceAtLeast(1) ?: BuildConfig.VERSION_CODE,
                  minSupportedVersionCode = minCodeText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                  releaseNotes = notes,
                )
              )
            },
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Simpan Versi", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun DeveloperSettingsSection(
  state: DeveloperCenterUiState,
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

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dev_settings_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevSectionHeader(
        title = "Pengaturan Developer",
        subtitle = "Ringkasan sistem & otorisasi",
      )
    }

    item {
      DevCenterCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Settings, contentDescription = null, tint = c.primary)
          Text(
            text = "Konfigurasi Sistem",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
        }
        DevKeyValueRow("Owner Developer", DeveloperConfig.DEVELOPER_EMAIL)
        DevKeyValueRow("Menu Aktif", "4 Kategori / 17 Submenu")
        DevKeyValueRow("Hak Akses", "${AdminPermission.entries.size} Izin (8 Kelompok)")
        DevKeyValueRow("Keamanan Owner", "Login Google Otomatis (${DeveloperConfig.DEVELOPER_EMAIL})")
        DevKeyValueRow("Audit Trail", "Append-Only Cloud Firestore")
      }
    }
  }
}
