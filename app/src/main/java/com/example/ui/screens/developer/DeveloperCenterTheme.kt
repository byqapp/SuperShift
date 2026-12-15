package com.example.ui.screens.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminAccountStatus
import com.example.data.model.DevRole
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class DevThemeColors(
  val isDark: Boolean,
  val bgCanvas: Color,
  val bgShell: Color,
  val card: Color,
  val cardSubtle: Color,
  val border: Color,
  val borderStrong: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val primary: Color,
  val onPrimary: Color,
  val info: Color,
  val success: Color,
  val warning: Color,
  val danger: Color,
  val dangerContainer: Color,
  val onDangerContainer: Color,
  val selectedNavBg: Color,
  val selectedNavBorder: Color,
  val bannerBg: Color,
  val bannerBorder: Color,
)

@Composable
@ReadOnlyComposable
fun devColors(): DevThemeColors {
  val tokens = LocalThemeTokens.current
  val cardColor = if (tokens.prefersGlassSurface) tokens.glassSurfaceBg else tokens.cardBg
  val selectedBg = tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.22f else 0.12f)
  val safePrimaryOnCard =
    ContrastProtection.ensureTextContrast(
      preferred = tokens.accentPrimary,
      background = cardColor,
      secondaryBg = selectedBg,
      canvasBg = tokens.mainCanvasBg,
    )
  val safeOnPrimary =
    ContrastProtection.pickBestForeground(
      surface = safePrimaryOnCard,
      darkCandidate = Color(0xFF10151B),
      lightCandidate = Color.White,
      canvasBg = cardColor,
    )
  return DevThemeColors(
    isDark = tokens.isDark,
    bgCanvas = tokens.mainCanvasBg,
    bgShell = tokens.modalBg,
    card = cardColor,
    cardSubtle = tokens.cardInnerBg,
    border = tokens.borderSubtle,
    borderStrong = tokens.borderStrong,
    textPrimary = tokens.textPrimary,
    textSecondary = tokens.textSecondary,
    textMuted = tokens.textMuted,
    primary = safePrimaryOnCard,
    onPrimary = safeOnPrimary,
    info = tokens.infoFg,
    success = tokens.successFg,
    warning = tokens.warningFg,
    danger = tokens.dangerFg,
    dangerContainer = tokens.dangerBg,
    onDangerContainer = tokens.dangerFg,
    selectedNavBg = selectedBg,
    selectedNavBorder = safePrimaryOnCard.copy(alpha = 0.65f),
    bannerBg = tokens.infoBg,
    bannerBorder = tokens.infoBorder,
  )
}

@Composable
fun devTextFieldColors(): TextFieldColors {
  val tokens = LocalThemeTokens.current
  val c = devColors()
  return OutlinedTextFieldDefaults.colors(
    focusedTextColor = tokens.inputText,
    unfocusedTextColor = tokens.inputText,
    disabledTextColor = c.textMuted,
    focusedContainerColor = tokens.inputBg,
    unfocusedContainerColor = tokens.inputBg,
    disabledContainerColor = c.cardSubtle,
    focusedBorderColor = tokens.inputFocusedBorder,
    unfocusedBorderColor = tokens.inputBorder,
    disabledBorderColor = c.border,
    focusedLabelColor = tokens.inputFocusedBorder,
    unfocusedLabelColor = tokens.inputLabel,
    disabledLabelColor = c.textMuted,
    focusedPlaceholderColor = tokens.inputPlaceholder,
    unfocusedPlaceholderColor = tokens.inputPlaceholder,
    cursorColor = tokens.inputCursor,
  )
}

@Composable
fun devFilterChipColors(): SelectableChipColors {
  val tokens = LocalThemeTokens.current
  val c = devColors()
  val safeSelectedFg =
    ContrastProtection.ensureTextContrast(
      preferred = c.primary,
      background = c.selectedNavBg,
      canvasBg = c.card,
    )
  return FilterChipDefaults.filterChipColors(
    containerColor = tokens.chipBg,
    labelColor = tokens.chipFg,
    iconColor = tokens.chipFg,
    selectedContainerColor = c.selectedNavBg,
    selectedLabelColor = safeSelectedFg,
    selectedLeadingIconColor = safeSelectedFg,
  )
}

@Composable
fun devFilterChipBorder(selected: Boolean): BorderStroke {
  val c = devColors()
  return FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = c.borderStrong,
    selectedBorderColor = c.primary,
    borderWidth = 1.dp,
    selectedBorderWidth = 1.3.dp,
  )
}

@Composable
fun devSwitchColors(): SwitchColors {
  val tokens = LocalThemeTokens.current
  return SwitchDefaults.colors(
    checkedThumbColor = tokens.switchCheckedThumb,
    checkedTrackColor = tokens.switchCheckedTrack,
    uncheckedThumbColor = tokens.switchUncheckedThumb,
    uncheckedTrackColor = tokens.switchUncheckedTrack,
    uncheckedBorderColor = tokens.switchUncheckedBorder,
  )
}

@Composable
fun DevCenterBackdrop(modifier: Modifier = Modifier) {
  ModernDarkBackdrop(modifier = modifier)
}

@Composable
fun DevCenterCard(
  modifier: Modifier = Modifier,
  borderColor: Color? = null,
  containerColor: Color? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val c = devColors()
  val corner = tokens.cardCornerDp.dp
  if ((tokens.prefersGlassSurface || tokens.themeId != AppThemeId.DEFAULT) && containerColor == null) {
    AuroraGlassSurface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(corner),
      accentTint = borderColor,
      shadowElevation = if (c.isDark) 4.dp else 6.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
      )
    }
  } else {
    Surface(
      shape = RoundedCornerShape(corner),
      color = containerColor ?: c.card,
      border = BorderStroke(1.dp, borderColor ?: c.border),
      tonalElevation = if (c.isDark) 0.dp else 1.dp,
      modifier = modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
      )
    }
  }
}

@Composable
fun DevMetricCard(
  icon: ImageVector,
  label: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalThemeTokens.current
  val c = devColors()
  val safeAccent =
    ContrastProtection.ensureTextContrast(
      preferred = accent,
      background = c.card,
      canvasBg = c.bgCanvas,
    )
  val cardBody: @Composable () -> Unit = {
    Column(
      modifier = Modifier.padding(14.dp),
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
              .background(safeAccent.copy(alpha = if (c.isDark) 0.16f else 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = safeAccent,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = c.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style =
          MaterialTheme.typography.headlineSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.ExtraBold,
          ),
        color = c.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = c.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
  val corner = tokens.cardCornerDp.dp
  if (tokens.prefersGlassSurface || tokens.themeId != AppThemeId.DEFAULT) {
    AuroraGlassSurface(
      modifier = modifier,
      shape = RoundedCornerShape(corner),
      accentTint = safeAccent,
      shadowElevation = if (c.isDark) 4.dp else 5.dp,
    ) {
      cardBody()
    }
  } else {
    Surface(
      shape = RoundedCornerShape(corner),
      color = c.card,
      border = BorderStroke(1.dp, c.border),
      tonalElevation = if (c.isDark) 0.dp else 1.dp,
      modifier = modifier,
    ) {
      cardBody()
    }
  }
}

@Composable
fun DevStatusPill(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val c = devColors()
  val pillBg = color.copy(alpha = if (c.isDark) 0.18f else 0.12f)
  val safeText =
    ContrastProtection.ensureTextContrast(
      preferred = color,
      background = pillBg,
      canvasBg = c.card,
    )
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = pillBg,
    border = BorderStroke(1.dp, safeText.copy(alpha = if (c.isDark) 0.40f else 0.30f)),
    modifier = modifier,
  ) {
    Text(
      text = text,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
        ),
      color = safeText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun DevRolePill(role: DevRole, modifier: Modifier = Modifier) {
  val c = devColors()
  val color =
    when (role) {
      DevRole.OWNER_DEVELOPER -> c.info
      DevRole.ADMIN -> c.primary
      DevRole.ADMIN_OPERATIONAL -> c.success
      DevRole.NONE -> c.textMuted
    }
  DevStatusPill(text = role.label, color = color, modifier = modifier)
}

@Composable
fun DevAdminStatusPill(status: AdminAccountStatus, modifier: Modifier = Modifier) {
  val c = devColors()
  val color =
    when (status) {
      AdminAccountStatus.ACTIVE -> c.success
      AdminAccountStatus.DISABLED -> c.danger
      AdminAccountStatus.PENDING_ACTIVATION -> c.warning
    }
  DevStatusPill(text = status.label, color = color, modifier = modifier)
}

@Composable
fun DevSectionHeader(
  title: String,
  subtitle: String,
  trailing: (@Composable () -> Unit)? = null,
) {
  val c = devColors()
  Row(
    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = c.textPrimary,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = c.textSecondary,
        )
      }
    }
    trailing?.invoke()
  }
}

@Composable
fun DevKeyValueRow(label: String, value: String) {
  val c = devColors()
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = c.textSecondary,
      modifier = Modifier.padding(end = 12.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
      fontWeight = FontWeight.SemiBold,
      color = c.textPrimary,
      textAlign = TextAlign.End,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun DevEmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String = "",
) {
  val c = devColors()
  DevCenterCard {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(CircleShape)
            .background(c.cardSubtle),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = c.textMuted,
          modifier = Modifier.size(22.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = c.textPrimary,
        textAlign = TextAlign.Center,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = c.textSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun DevAccessDeniedScreen(
  reason: String,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = devColors()
  Box(
    modifier = modifier.fillMaxSize().testTag("developer_access_denied_screen"),
    contentAlignment = Alignment.Center,
  ) {
    DevCenterBackdrop(modifier = Modifier.matchParentSize())

    DevCenterCard(
      borderColor = c.danger.copy(alpha = 0.45f),
      modifier = Modifier.widthIn(max = 460.dp).padding(24.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(56.dp)
              .clip(CircleShape)
              .background(c.dangerContainer)
              .border(1.dp, c.danger.copy(alpha = 0.45f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Block,
            contentDescription = "Akses Ditolak",
            tint = c.danger,
            modifier = Modifier.size(28.dp),
          )
        }

        Text(
          text = "Akses Ditolak — Developer Center",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = c.textPrimary,
          textAlign = TextAlign.Center,
        )

        Text(
          text = reason.ifBlank { "Hanya tersedia untuk Owner Developer atau Admin aktif." },
          style = MaterialTheme.typography.bodyMedium,
          color = c.textSecondary,
          textAlign = TextAlign.Center,
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = c.cardSubtle,
          border = BorderStroke(1.dp, c.border),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Shield,
              contentDescription = null,
              tint = c.info,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Akses diverifikasi oleh server",
              style = MaterialTheme.typography.labelSmall,
              color = c.textSecondary,
            )
          }
        }

        Button(
          onClick = onNavigateBack,
          colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("access_denied_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Kembali ke Aplikasi", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

fun formatDevTimestamp(millis: Long): String {
  if (millis <= 0L) return "-"
  val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
  return fmt.format(Date(millis))
}
