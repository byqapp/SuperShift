package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.SessionAccessPhase
import com.example.domain.SessionAccessSnapshot
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop

@Composable
fun SessionStatusBannerCard(
  sessionAccess: SessionAccessSnapshot,
  onRetryValidation: () -> Unit,
  onReauthenticate: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shouldShow =
    when (sessionAccess.phase) {
      SessionAccessPhase.RESTRICTED,
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED,
      SessionAccessPhase.NETWORK_ERROR,
      SessionAccessPhase.BACKEND_ERROR, -> true
      SessionAccessPhase.LOADING,
      SessionAccessPhase.ACTIVE,
      SessionAccessPhase.SUSPENDED, -> false
    }
  if (!shouldShow) return

  val tokens = LocalThemeTokens.current
  val (containerBg, borderColor, accentColor, solidBg, onSolidFg) =
    when (sessionAccess.phase) {
      SessionAccessPhase.RESTRICTED ->
        listOf(tokens.warningBg, tokens.warningBorder, tokens.warningFg, tokens.warningSolidBg, tokens.onWarningSolid)
      SessionAccessPhase.NETWORK_ERROR ->
        listOf(tokens.infoBg, tokens.infoBorder, tokens.infoFg, tokens.infoSolidBg, tokens.onInfoSolid)
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED,
      SessionAccessPhase.BACKEND_ERROR, ->
        listOf(tokens.dangerBg, tokens.dangerBorder, tokens.dangerFg, tokens.dangerSolidBg, tokens.onDangerSolid)
      else ->
        listOf(tokens.cardBg, tokens.borderStrong, tokens.textSecondary, tokens.buttonPrimaryBg, tokens.buttonPrimaryFg)
    }
  val effectiveCardBg = if (tokens.prefersGlassSurface) tokens.glassSurfaceBg else containerBg
  val safeAccentFg =
    ContrastProtection.ensureTextContrast(
      preferred = accentColor,
      background = effectiveCardBg,
      canvasBg = tokens.mainCanvasBg,
    )
  val icon =
    when (sessionAccess.phase) {
      SessionAccessPhase.RESTRICTED -> Icons.Default.WarningAmber
      SessionAccessPhase.NETWORK_ERROR -> Icons.Default.WarningAmber
      SessionAccessPhase.SESSION_REVOKED,
      SessionAccessPhase.UNAUTHORIZED, -> Icons.Default.GppBad
      else -> Icons.Default.WarningAmber
    }

  val cardShape = RoundedCornerShape(tokens.cardCornerDp.dp)
  val bannerBody: @Composable () -> Unit = {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(CircleShape)
              .background(safeAccentFg.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = sessionAccess.statusTitle,
            tint = safeAccentFg,
            modifier = Modifier.size(18.dp),
          )
        }
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = sessionAccess.statusTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
            modifier = Modifier.testTag("session_status_title"),
          )
          Text(
            text = sessionAccess.statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            modifier = Modifier.testTag("session_status_message"),
          )
        }
      }

      if (sessionAccess.canRetryValidation || sessionAccess.requiresReauthentication) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (sessionAccess.requiresReauthentication) {
            TextButton(
              onClick = onSignOut,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("session_sign_out_button"),
            ) {
              Text(
                text = "Keluar",
                color = ContrastProtection.ensureTextContrast(tokens.dangerFg, effectiveCardBg, canvasBg = tokens.mainCanvasBg),
                fontWeight = FontWeight.SemiBold,
              )
            }
            Button(
              onClick = onReauthenticate,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = solidBg,
                  contentColor = onSolidFg,
                ),
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("session_reauth_button"),
            ) {
              Text(
                text = "Autentikasi Ulang",
                fontWeight = FontWeight.Bold,
              )
            }
          } else if (sessionAccess.canRetryValidation) {
            OutlinedButton(
              onClick = onRetryValidation,
              border = BorderStroke(1.dp, borderColor),
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("session_retry_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = safeAccentFg,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Coba Lagi",
                color = safeAccentFg,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
  if (tokens.prefersGlassSurface) {
    AuroraGlassSurface(
      shape = cardShape,
      accentTint = borderColor,
      shadowElevation = 6.dp,
      modifier = modifier.fillMaxWidth().testTag("session_status_banner"),
    ) {
      bannerBody()
    }
  } else {
    Surface(
      shape = cardShape,
      color = containerBg,
      border = BorderStroke(1.dp, borderColor),
      modifier = modifier.fillMaxWidth().testTag("session_status_banner"),
    ) {
      bannerBody()
    }
  }
}

@Composable
fun AccountSuspendedBlockingScreen(
  reason: String,
  userEmail: String,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalThemeTokens.current
  val dangerFg = tokens.dangerFg
  val infoFg = tokens.infoFg

  Box(
    modifier = modifier.fillMaxSize().testTag("account_suspended_screen"),
    contentAlignment = Alignment.Center,
  ) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    val suspendedContent: @Composable () -> Unit = {
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(CircleShape)
              .background(tokens.dangerBg)
              .border(1.5.dp, tokens.dangerBorder, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Block,
            contentDescription = "Akun Ditangguhkan",
            tint = dangerFg,
            modifier = Modifier.size(32.dp),
          )
        }

        Text(
          text = "Akun Ditangguhkan (SUSPENDED)",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = tokens.textPrimary,
          textAlign = TextAlign.Center,
        )

        if (userEmail.isNotBlank()) {
          Text(
            text = userEmail,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textSecondary,
          )
        }

        Text(
          text =
            reason.ifBlank {
              "Akses akun ini sedang ditangguhkan oleh Owner Developer. Fitur pengajuan dukungan dan perubahan sesi dinonaktifkan sementara."
            },
          style = MaterialTheme.typography.bodyMedium,
          color = tokens.textSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("suspended_reason_text"),
        )

        Surface(
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          color = tokens.infoBg,
          border = BorderStroke(1.dp, tokens.infoBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Shield,
              contentDescription = null,
              tint = infoFg,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Data jadwal yang sudah tersinkronisasi di Cloud Firestore tetap aman dan tidak dihapus.",
              style = MaterialTheme.typography.labelMedium,
              color = tokens.infoFg,
            )
          }
        }

        Spacer(Modifier.height(4.dp))

        Button(
          onClick = onSignOut,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.dangerSolidBg,
              contentColor = tokens.onDangerSolid,
            ),
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("suspended_sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Keluar dari Akun Ini", fontWeight = FontWeight.Bold)
        }
      }
    }
    if (tokens.prefersGlassSurface) {
      AuroraGlassSurface(
        shape = RoundedCornerShape(tokens.cardCornerDp.dp),
        elevated = true,
        accentTint = tokens.dangerBorder,
        modifier = Modifier.padding(24.dp).widthIn(max = 520.dp).fillMaxWidth(),
      ) {
        suspendedContent()
      }
    } else {
      Surface(
        shape = RoundedCornerShape(tokens.cardCornerDp.dp),
        color = tokens.modalBg,
        border = BorderStroke(1.dp, tokens.dangerBorder),
        tonalElevation = 4.dp,
        modifier = Modifier.padding(24.dp).widthIn(max = 520.dp).fillMaxWidth(),
      ) {
        suspendedContent()
      }
    }
  }
}
