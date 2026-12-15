package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DonorStatus
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeTokens

data class DonorBadgePalette(
  val primary: Color,
  val secondary: Color,
  val containerBg: Color,
  val border: Color,
  val textColor: Color,
  val icon: ImageVector,
  val rankStars: String,
)

fun donorPaletteFor(status: DonorStatus, isDark: Boolean = true): DonorBadgePalette =
  when (status) {
    DonorStatus.NONE ->
      DonorBadgePalette(
        primary = if (isDark) Color(0xFF64748B) else Color(0xFF64748B),
        secondary = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8),
        containerBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color(0xFFF1F5F9),
        border = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFCBD5E1),
        textColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
        icon = LucideIcons.Heart,
        rankStars = "",
      )
    DonorStatus.SAHABAT_KOPI ->
      DonorBadgePalette(
        primary = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706),
        secondary = if (isDark) Color(0xFFEA580C) else Color(0xFFEA580C),
        containerBg = if (isDark) Color(0xFF3E260A) else Color(0xFFFEF3C7),
        border = if (isDark) Color(0xFFF59E0B).copy(alpha = 0.68f) else Color(0xFFD97706).copy(alpha = 0.75f),
        textColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F),
        icon = LucideIcons.Sparkles,
        rankStars = "★",
      )
    DonorStatus.MITRA_SETIA ->
      DonorBadgePalette(
        primary = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
        secondary = if (isDark) Color(0xFF059669) else Color(0xFF0D9488),
        containerBg = if (isDark) Color(0xFF0D3328) else Color(0xFFD1FAE5),
        border = if (isDark) Color(0xFF10B981).copy(alpha = 0.68f) else Color(0xFF059669).copy(alpha = 0.75f),
        textColor = if (isDark) Color(0xFFA7F3D0) else Color(0xFF064E3B),
        icon = LucideIcons.Shield,
        rankStars = "★★",
      )
    DonorStatus.PATRON_UTAMA ->
      DonorBadgePalette(
        primary = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
        secondary = if (isDark) Color(0xFF6366F1) else Color(0xFF4F46E5),
        containerBg = if (isDark) Color(0xFF132D49) else Color(0xFFE0F2FE),
        border = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.68f) else Color(0xFF0284C7).copy(alpha = 0.65f),
        textColor = if (isDark) Color(0xFFBAE6FD) else Color(0xFF0C4A6E),
        icon = LucideIcons.Award,
        rankStars = "★★★",
      )
    DonorStatus.LEGENDA_SUPERSHIFT ->
      DonorBadgePalette(
        primary = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        secondary = if (isDark) Color(0xFFF43F5E) else Color(0xFFE11D48),
        containerBg = if (isDark) Color(0xFF421723) else Color(0xFFFFE4E6),
        border = if (isDark) Color(0xFFFBBF24).copy(alpha = 0.78f) else Color(0xFFE11D48).copy(alpha = 0.70f),
        textColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF881337),
        icon = LucideIcons.Crown,
        rankStars = "★★★★",
      )
  }

@Composable
fun DonorLevelBadgePill(
  donorStatus: DonorStatus,
  isEnglish: Boolean,
  modifier: Modifier = Modifier,
  donationCount: Int? = null,
) {
  if (!donorStatus.isDonor) return
  val tokens = LocalThemeTokens.current
  val isDark = LocalIsDarkTheme.current
  val palette = donorPaletteFor(donorStatus, isDark = isDark)
  val countSuffix = if (donationCount != null && donationCount > 0) " • ${donationCount}x" else ""
  val badgeLabel = "${donorStatus.localizedShortBadge(isEnglish)}$countSuffix"
  val safeIconInk =
    ContrastProtection.bestOnGradient(
      gradientStops = listOf(palette.primary, palette.secondary),
      darkCandidate = Color(0xFF10151B),
      lightCandidate = Color.White,
      minRatio = ContrastProtection.WCAG_LARGE_OR_UI,
      canvasBg = palette.containerBg,
    )
  val safeTextColor =
    ContrastProtection.ensureTextContrast(
      preferred = palette.textColor,
      background = palette.containerBg,
      canvasBg = tokens.cardBg,
    )

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.containerBg,
    border =
      BorderStroke(
        width = 1.dp,
        brush = Brush.horizontalGradient(listOf(palette.primary, palette.secondary)),
      ),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier =
          Modifier.size(18.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(palette.primary, palette.secondary))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = palette.icon,
          contentDescription = null,
          tint = safeIconInk,
          modifier = Modifier.size(11.dp),
        )
      }
      Text(
        text = badgeLabel,
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = safeTextColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun DonorTierEmblem(
  donorStatus: DonorStatus,
  unlocked: Boolean,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalThemeTokens.current
  val isDark = LocalIsDarkTheme.current
  val palette = donorPaletteFor(donorStatus, isDark = isDark)
  val bgBrush =
    if (unlocked) {
      Brush.linearGradient(listOf(palette.primary, palette.secondary))
    } else {
      Brush.linearGradient(listOf(tokens.cardInnerBg, tokens.cardBg))
    }
  val iconTint =
    if (unlocked) {
      ContrastProtection.bestOnGradient(
        gradientStops = listOf(palette.primary, palette.secondary),
        darkCandidate = Color(0xFF10151B),
        lightCandidate = Color.White,
        minRatio = ContrastProtection.WCAG_LARGE_OR_UI,
        canvasBg = tokens.cardBg,
      )
    } else {
      tokens.textMuted
    }
  Box(
    modifier =
      modifier
        .size(46.dp)
        .clip(CircleShape)
        .background(bgBrush)
        .border(
          width = 1.5.dp,
          color =
            when {
              unlocked -> palette.primary.copy(alpha = 0.72f)
              else -> tokens.borderStrong
            },
          shape = CircleShape,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = palette.icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(22.dp),
    )
  }
}
