package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.SupportTicketStatus
import com.example.data.model.UserInboxMessage
import com.example.ui.components.LucideIcons
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.viewmodel.CalendarUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun InboxSubmenuContent(
  uiState: CalendarUiState,
  onMarkInboxRead: (String) -> Unit,
  onOpenFeedbackSubmenu: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isDark = LocalIsDarkTheme.current
  val messages = remember(uiState.userInboxMessages) {
    uiState.userInboxMessages.sortedWith(
      compareBy<UserInboxMessage> { it.isRead }.thenByDescending { it.createdAtMillis }
    )
  }
  val unreadCount = messages.count { !it.isRead }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("settings_inbox_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SettingsSurfaceCard(
        borderColor =
          if (unreadCount > 0) SettingsAccentEmerald.copy(alpha = 0.45f)
          else SettingsAccentCyan.copy(alpha = 0.30f),
        modifier = Modifier.testTag("inbox_summary_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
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
                  .background(SettingsAccentCyan.copy(alpha = 0.14f))
                  .border(1.dp, SettingsAccentCyan.copy(alpha = 0.35f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = LucideIcons.Mail,
                contentDescription = null,
                tint = SettingsAccentCyan,
                modifier = Modifier.size(21.dp),
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = if (isEn) "Owner & Admin Inbox" else "Kotak Masuk Owner & Admin",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              Text(
                text =
                  if (unreadCount > 0) {
                    if (isEn) "$unreadCount unread message(s) • ${messages.size} total"
                    else "$unreadCount pesan belum dibaca • ${messages.size} total pesan"
                  } else {
                    if (uiState.developerCenterState.featureFlags.enableInAppAnnouncements) {
                      if (isEn) "${messages.size} personal message(s) • ${uiState.userAnnouncements.size} active announcement(s)"
                      else "${messages.size} pesan pribadi • ${uiState.userAnnouncements.size} pengumuman aktif"
                    } else {
                      if (isEn) "${messages.size} personal message(s)"
                      else "${messages.size} pesan pribadi"
                    }
                  },
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
              )
            }
          }

          OutlinedButton(
            onClick = onOpenFeedbackSubmenu,
            border = BorderStroke(1.dp, SettingsAccentCyan.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("inbox_open_feedback_btn"),
          ) {
            Icon(LucideIcons.MessageSquare, contentDescription = null, tint = SettingsAccentCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isEn) "Need help? Send Feedback & Support" else "Butuh bantuan? Kirim Feedback & Support",
              color = SettingsAccentCyan,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    if (uiState.developerCenterState.featureFlags.enableInAppAnnouncements &&
      uiState.userAnnouncements.isNotEmpty()
    ) {
      item {
        Text(
          text = if (isEn) "APP ANNOUNCEMENTS" else "PENGUMUMAN APLIKASI",
          style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
          fontWeight = FontWeight.Bold,
          color = SettingsTextSecondary,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
      items(uiState.userAnnouncements, key = { "ann_${it.id}" }) { ann ->
        SettingsSurfaceCard(
          borderColor = SettingsAccentCyan.copy(alpha = 0.35f),
          modifier = Modifier.testTag("inbox_announcement_${ann.id}"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.Campaign, contentDescription = null, tint = SettingsAccentCyan, modifier = Modifier.size(18.dp))
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = SettingsAccentCyan.copy(alpha = 0.14f),
              ) {
                Text(
                  text = ann.category,
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = SettingsAccentCyan,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = ann.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
            Text(
              text = ann.body,
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )
          }
        }
      }
    }

    item {
      Text(
        text = if (isEn) "DIRECT MESSAGES & REPLIES" else "PESAN & BALASAN DARI OWNER / ADMIN",
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
        fontWeight = FontWeight.Bold,
        color = SettingsTextSecondary,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
    }

    if (messages.isEmpty()) {
      item {
        SettingsSurfaceCard(modifier = Modifier.testTag("inbox_empty_state")) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.MarkEmailRead,
              contentDescription = null,
              tint = SettingsTextSecondary,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = if (isEn) "Your inbox is empty" else "Kotak Masuk Masih Kosong",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
            Text(
              text =
                if (isEn) "Ticket replies and official messages will appear here."
                else "Balasan tiket dan pesan resmi akan muncul di sini.",
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )
          }
        }
      }
    } else {
      items(messages, key = { it.id }) { msg ->
        val categoryLabel =
          when (msg.category) {
            "SUPPORT_REPLY" -> if (isEn) "Support Reply" else "Balasan Support"
            "DONOR_APPRECIATION" -> if (isEn) "Donor Appreciation" else "Apresiasi Donatur"
            "INFO" -> if (isEn) "Info" else "Informasi"
            else -> if (isEn) "Direct Message" else "Pesan Khusus"
          }
        val senderLabel =
          when (msg.senderRole) {
            "OWNER_DEVELOPER" -> "Owner Developer"
            "ADMIN" -> "Admin"
            "ADMIN_OPERATIONAL" -> "Admin Support"
            else -> if (isEn) "SuperShift Team" else "Tim SuperShift"
          }
        val tokens = LocalThemeTokens.current
        val categoryTint =
          when (msg.category) {
            "SUPPORT_REPLY" -> SettingsAccentCyan
            "DONOR_APPRECIATION" -> tokens.warningFg
            else -> SettingsAccentEmerald
          }

        SettingsSurfaceCard(
          borderColor = if (!msg.isRead) SettingsAccentEmerald.copy(alpha = 0.58f) else SettingsBorderSubtle,
          modifier =
            Modifier.clip(RoundedCornerShape(18.dp))
              .clickable {
                if (!msg.isRead) onMarkInboxRead(msg.id)
              }
              .testTag("inbox_message_${msg.id}"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = if (msg.isRead) Icons.Default.MarkEmailRead else Icons.Default.MarkEmailUnread,
                  contentDescription = null,
                  tint = if (msg.isRead) SettingsTextSecondary else SettingsAccentEmerald,
                  modifier = Modifier.size(18.dp),
                )
                val catPillBg = categoryTint.copy(alpha = 0.14f)
                val safeCatText =
                  ContrastProtection.ensureTextContrast(
                    preferred = categoryTint,
                    background = catPillBg,
                    canvasBg = SettingsCardBg,
                  )
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = catPillBg,
                ) {
                  Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = safeCatText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                if (!msg.isRead) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SettingsAccentEmerald.copy(alpha = 0.18f),
                  ) {
                    Text(
                      text = if (isEn) "NEW" else "BARU",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.ExtraBold,
                      color = SettingsAccentEmerald,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              if (!msg.isRead) {
                TextButton(
                  onClick = { onMarkInboxRead(msg.id) },
                  modifier = Modifier.testTag("inbox_mark_read_${msg.id}"),
                ) {
                  Text(
                    text = if (isEn) "Mark read" else "Tandai dibaca",
                    color = SettingsAccentEmerald,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Text(
              text = msg.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
            Text(
              text = msg.body,
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )
            HorizontalDivider(color = SettingsBorderSubtle)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  if (msg.senderEmail.isNotBlank()) "$senderLabel • ${msg.senderEmail}"
                  else senderLabel,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (msg.createdAtMillis > 0L) {
                Text(
                  text = formatUserInboxTimestamp(msg.createdAtMillis),
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                  color = SettingsTextSecondary,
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
internal fun FeedbackSupportSubmenuContent(
  uiState: CalendarUiState,
  onSubmitSupportTicket: (title: String, description: String, category: String, onSuccess: () -> Unit) -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalThemeTokens.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val isDark = LocalIsDarkTheme.current

  var category by remember { mutableStateOf("Saran") }
  var titleText by remember { mutableStateOf("") }
  var bodyText by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("settings_feedback_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SettingsSurfaceCard(
        borderColor = SettingsAccentCyan.copy(alpha = 0.35f),
        modifier = Modifier.testTag("feedback_support_form_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(SettingsAccentCyan.copy(alpha = 0.14f))
                  .border(1.dp, SettingsAccentCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(LucideIcons.MessageSquare, contentDescription = null, tint = SettingsAccentCyan, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isEn) "Send Feedback & Support Report" else "Kirim Masukan & Laporan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
            }
          }

          Text(
            text = if (isEn) "Category" else "Kategori Laporan",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = SettingsTextPrimary,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf("Saran", "Bug", "Pertanyaan", "Lainnya").forEach { cat ->
              val selected = category == cat
              FilterChip(
                selected = selected,
                onClick = { category = cat },
                label = { Text(cat) },
                colors = darkFilterChipColors(),
                border = darkFilterChipBorder(selected),
                modifier = Modifier.testTag("feedback_category_${cat.lowercase()}"),
              )
            }
          }

          OutlinedTextField(
            value = titleText,
            onValueChange = { titleText = it.take(120) },
            label = { Text(if (isEn) "Subject / Summary" else "Judul / Ringkasan Masalah") },
            placeholder = {
              Text(
                if (isEn) "Example: Overtime calculation question"
                else "Contoh: Kendala hitung lembur atau ide fitur baru"
              )
            },
            singleLine = true,
            colors = darkOutlinedFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("feedback_title_input"),
          )

          OutlinedTextField(
            value = bodyText,
            onValueChange = { bodyText = it.take(1500) },
            label = { Text(if (isEn) "Details / Description" else "Isi Masukan, Laporan Bug, atau Pertanyaan") },
            minLines = 4,
            colors = darkOutlinedFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("feedback_body_input"),
          )

          val supportFeatureEnabled = uiState.developerCenterState.featureFlags.enableSupportTickets
          val supportAllowed = uiState.sessionAccess.canUseSupportAndInbox && supportFeatureEnabled
          if (!supportFeatureEnabled) {
            Text(
              text =
                if (isEn) "Feedback & Support ticket submission is currently disabled by developer."
                else "Pengiriman tiket Feedback & Support sedang dinonaktifkan sementara oleh pengembang.",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.warningFg,
              modifier = Modifier.testTag("feedback_feature_disabled_notice"),
            )
          } else if (!uiState.sessionAccess.canUseSupportAndInbox) {
            Text(
              text = uiState.sessionAccess.supportBlockReason(),
              style = MaterialTheme.typography.bodySmall,
              color = tokens.warningFg,
              modifier = Modifier.testTag("feedback_session_blocked_notice"),
            )
          }

          Button(
            onClick = {
              isSubmitting = true
              onSubmitSupportTicket(titleText.trim(), bodyText.trim(), category) {
                titleText = ""
                bodyText = ""
                isSubmitting = false
              }
            },
            enabled = supportAllowed && !isSubmitting && titleText.isNotBlank() && bodyText.isNotBlank(),
            colors = darkPrimaryButtonColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("feedback_submit_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isEn) "Send to Developer Center" else "Kirim ke Owner Developer & Admin",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    item {
      Text(
        text =
          if (isEn) "MY SUBMITTED TICKETS (${uiState.userSupportTickets.size})"
          else "RIWAYAT LAPORAN & TANGGAPAN (${uiState.userSupportTickets.size})",
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
        fontWeight = FontWeight.Bold,
        color = SettingsTextSecondary,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
    }

    if (uiState.userSupportTickets.isEmpty()) {
      item {
        SettingsSurfaceCard(modifier = Modifier.testTag("feedback_tickets_empty")) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SettingsTextSecondary)
            Text(
              text =
                if (isEn) "You haven't sent any feedback or bug reports yet."
                else "Anda belum memiliki riwayat feedback atau laporan support.",
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )
          }
        }
      }
    } else {
      items(uiState.userSupportTickets, key = { it.id }) { ticket ->
        val statusTint =
          when (ticket.status) {
            SupportTicketStatus.OPEN -> tokens.warningFg
            SupportTicketStatus.IN_PROGRESS -> SettingsAccentCyan
            SupportTicketStatus.RESOLVED -> SettingsAccentEmerald
            SupportTicketStatus.CLOSED -> SettingsTextSecondary
          }

        SettingsSurfaceCard(
          borderColor =
            if (ticket.adminResponse.isNotBlank()) SettingsAccentEmerald.copy(alpha = 0.42f)
            else SettingsBorderSubtle,
          modifier = Modifier.testTag("feedback_ticket_card_${ticket.id}"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val catBg = SettingsAccentCyan.copy(alpha = 0.14f)
                val safeCatFg = ContrastProtection.ensureTextContrast(SettingsAccentCyan, catBg, canvasBg = SettingsCardBg)
                val statusBg = statusTint.copy(alpha = 0.16f)
                val safeStatusFg = ContrastProtection.ensureTextContrast(statusTint, statusBg, canvasBg = SettingsCardBg)
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = catBg,
                ) {
                  Text(
                    text = ticket.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = safeCatFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = statusBg,
                ) {
                  Text(
                    text = ticket.status.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = safeStatusFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              if (ticket.createdAtMillis > 0L) {
                Text(
                  text = formatUserInboxTimestamp(ticket.createdAtMillis),
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                  color = SettingsTextSecondary,
                )
              }
            }

            Text(
              text = ticket.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SettingsTextPrimary,
            )
            Text(
              text = ticket.description,
              style = MaterialTheme.typography.bodySmall,
              color = SettingsTextSecondary,
            )

            if (ticket.adminResponse.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsAccentEmerald.copy(alpha = 0.40f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text =
                      if (ticket.respondedByEmail.isNotBlank()) "Balasan Owner / Admin (${ticket.respondedByEmail})"
                      else "Balasan Owner / Admin",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SettingsAccentEmerald,
                  )
                  Text(
                    text = ticket.adminResponse,
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsTextPrimary,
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

private fun formatUserInboxTimestamp(millis: Long): String {
  if (millis <= 0L) return ""
  val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID"))
  return fmt.format(Date(millis))
}
