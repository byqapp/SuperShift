package com.example.ui.screens.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.model.AdminPermission
import com.example.data.model.AdminPermissionGroup
import com.example.data.model.DevRole
import com.example.data.model.DeveloperConfig
import com.example.data.model.RegisteredUserRecord
import com.example.domain.DeveloperRbacPolicy
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens

@Composable
fun AddAdminDialog(
  isSearching: Boolean,
  lookupResult: RegisteredUserRecord?,
  lookupMessage: String?,
  onLookupEmail: (String) -> Unit,
  onClearLookup: () -> Unit,
  onSaveAdmin: (RegisteredUserRecord, DevRole, Set<AdminPermission>) -> Unit,
  onDismiss: () -> Unit,
) {
  val c = devColors()
  var adminName by remember { mutableStateOf("") }
  var emailQuery by remember { mutableStateOf("") }
  var selectedRole by remember { mutableStateOf(DevRole.ADMIN_OPERATIONAL) }
  var selectedPermissions by remember {
    mutableStateOf(DeveloperRbacPolicy.defaultPermissionsFor(DevRole.ADMIN_OPERATIONAL))
  }
  val cleanEmail = emailQuery.trim().lowercase()
  val isReservedOwnerEmail = cleanEmail == DeveloperConfig.DEVELOPER_EMAIL.lowercase()
  val isFormValid =
    cleanEmail.contains("@") &&
      !isReservedOwnerEmail &&
      selectedPermissions.isNotEmpty()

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
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.primary.copy(alpha = if (c.isDark) 0.22f else 0.12f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Security,
              contentDescription = null,
              tint = c.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Tambah Admin Cloud",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
            Text(
              text = "Admin akan otomatis terdeteksi saat masuk dengan email Google ini",
              style = MaterialTheme.typography.labelSmall,
              color = c.textSecondary,
            )
          }
        }

        HorizontalDivider(color = c.border)

        Column(
          modifier = Modifier.weight(1f, fill = false).heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "1. Identitas & Email Google Admin",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          OutlinedTextField(
            value = adminName,
            onValueChange = { adminName = it.take(60) },
            label = { Text("Nama Admin") },
            placeholder = { Text("Contoh: Admin Operasional Shift") },
            singleLine = true,
            colors = devTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("add_admin_name_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = emailQuery,
              onValueChange = {
                emailQuery = it
                if (lookupResult != null || lookupMessage != null) onClearLookup()
              },
              label = { Text("Email Admin") },
              placeholder = { Text("admin@supershift.app") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              colors = devTextFieldColors(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).testTag("add_admin_email_input"),
            )
            Button(
              onClick = { onLookupEmail(emailQuery) },
              enabled = emailQuery.trim().contains("@") && !isSearching,
              colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 52.dp).testTag("add_admin_lookup_button"),
            ) {
              if (isSearching) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = c.onPrimary,
                )
              } else {
                Icon(Icons.Default.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Cek")
              }
            }
          }
          if (isReservedOwnerEmail) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = c.dangerContainer,
              border = BorderStroke(1.dp, c.danger.copy(alpha = 0.40f)),
              modifier = Modifier.fillMaxWidth().testTag("add_admin_reserved_owner_error"),
            ) {
              Text(
                text = "Email ${DeveloperConfig.DEVELOPER_EMAIL} dikunci permanen untuk Owner Developer tunggal.",
                style = MaterialTheme.typography.bodySmall,
                color = c.onDangerContainer,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          if (!lookupMessage.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = c.dangerContainer,
              border = BorderStroke(1.dp, c.danger.copy(alpha = 0.40f)),
              modifier = Modifier.fillMaxWidth().testTag("add_admin_lookup_error"),
            ) {
              Text(
                text = lookupMessage,
                style = MaterialTheme.typography.bodySmall,
                color = c.onDangerContainer,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          lookupResult?.let { user ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = c.success.copy(alpha = if (c.isDark) 0.14f else 0.08f),
              border = BorderStroke(1.dp, c.success.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("add_admin_verified_user_card"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(CircleShape)
                      .background(c.success.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = user.effectiveName.take(1).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = c.success,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = user.effectiveName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                  )
                  Text(
                    text = "${user.email} • ${user.uid.take(10)}…",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "Terdaftar",
                  tint = c.success,
                )
              }
            }
          }

          Text(
            text = "2. Pilih Role",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(DevRole.ADMIN_OPERATIONAL, DevRole.ADMIN).forEach { roleOption ->
              val selected = selectedRole == roleOption
              FilterChip(
                selected = selected,
                onClick = {
                  selectedRole = roleOption
                  selectedPermissions = DeveloperRbacPolicy.defaultPermissionsFor(roleOption)
                },
                label = { Text(roleOption.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = devFilterChipColors(),
                border = devFilterChipBorder(selected),
                modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("add_admin_role_${roleOption.name.lowercase()}"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "3. Hak Akses (${selectedPermissions.size}/${AdminPermission.entries.size})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = c.textPrimary,
            )
            TextButton(
              onClick = { selectedPermissions = DeveloperRbacPolicy.defaultPermissionsFor(selectedRole) },
            ) {
              Text("Reset", color = c.primary, fontWeight = FontWeight.SemiBold)
            }
          }

          AdminPermissionsChecklistGrid(
            selectedPermissions = selectedPermissions,
            onTogglePermission = { perm ->
              selectedPermissions =
                if (selectedPermissions.contains(perm)) selectedPermissions - perm
                else selectedPermissions + perm
            },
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
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cancel_add_admin_button"),
          ) {
            Text("Batal", color = c.textSecondary, fontWeight = FontWeight.SemiBold)
          }
          Button(
            onClick = {
              val resolvedName =
                adminName.trim().ifBlank {
                  lookupResult?.displayName.orEmpty().ifBlank { cleanEmail.substringBefore("@") }
                }
              val target =
                RegisteredUserRecord(
                  uid = lookupResult?.uid.orEmpty(),
                  email = cleanEmail,
                  displayName = resolvedName,
                )
              onSaveAdmin(target, selectedRole, selectedPermissions)
            },
            enabled = isFormValid,
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("confirm_add_admin_button"),
          ) {
            Text("Simpan Admin", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }
}

@Composable
fun AdminPermissionsChecklistGrid(
  selectedPermissions: Set<AdminPermission>,
  onTogglePermission: (AdminPermission) -> Unit,
  readOnly: Boolean = false,
) {
  val c = devColors()
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    AdminPermissionGroup.entries.forEach { group ->
      val groupPerms = AdminPermission.entries.filter { it.group == group }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = c.cardSubtle,
        border = BorderStroke(1.dp, c.border),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${group.label} (${groupPerms.count { it in selectedPermissions }}/${groupPerms.size})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            modifier = Modifier.padding(bottom = 4.dp),
          )
          groupPerms.forEach { perm ->
            val checked = selectedPermissions.contains(perm)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(min = 44.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(enabled = !readOnly) { onTogglePermission(perm) }
                  .padding(horizontal = 4.dp)
                  .testTag("perm_checkbox_${perm.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = if (readOnly) null else { _ -> onTogglePermission(perm) },
                colors =
                  CheckboxDefaults.colors(
                    checkedColor = c.primary,
                    uncheckedColor = c.textMuted,
                    checkmarkColor = c.onPrimary,
                  ),
              )
              Text(
                text = perm.label,
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) c.textPrimary else c.textSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun DevConfirmActionDialog(
  title: String,
  message: String,
  confirmLabel: String,
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val c = devColors()
  val tokens = LocalThemeTokens.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = c.bgShell,
    titleContentColor = c.textPrimary,
    textContentColor = c.textSecondary,
    title = { Text(text = title, fontWeight = FontWeight.Bold) },
    text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (isDestructive) tokens.dangerSolidBg else tokens.buttonPrimaryBg,
            contentColor = if (isDestructive) tokens.onDangerSolid else tokens.buttonPrimaryFg,
          ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.heightIn(min = 44.dp).testTag("dev_confirm_dialog_yes"),
      ) {
        Text(confirmLabel, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 44.dp).testTag("dev_confirm_dialog_cancel"),
      ) {
        Text("Batal", color = c.textSecondary, fontWeight = FontWeight.Medium)
      }
    },
  )
}
