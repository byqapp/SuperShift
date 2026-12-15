package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.blur
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemePreset
import com.example.data.model.LiquidGlassTransparencyLevels
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class ShiftPalette(
  val pagiBg: Color,
  val pagiOnBg: Color,
  val pagiAccent: Color,
  val soreBg: Color,
  val soreOnBg: Color,
  val soreAccent: Color,
  val malamBg: Color,
  val malamOnBg: Color,
  val malamAccent: Color,
  val offBg: Color,
  val offOnBg: Color,
  val offAccent: Color,
  val holidayGradStart: Color,
  val holidayGradEnd: Color,
  val holidayBorder: Color,
  val holidayText: Color,
  val holidayFlame: Color,
  val heroGradStart: Color,
  val heroGradEnd: Color,
  val onHero: Color = Color.White,
)

val LocalShiftColors = staticCompositionLocalOf { buildThemeTokens(AppThemeId.DEFAULT, isDark = false).toShiftPalette() }
val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

fun AppThemeTokens.toShiftPalette(): ShiftPalette =
  ShiftPalette(
    pagiBg = shiftPagiBg,
    pagiOnBg = shiftPagiOnBg,
    pagiAccent = shiftPagiAccent,
    soreBg = shiftSoreBg,
    soreOnBg = shiftSoreOnBg,
    soreAccent = shiftSoreAccent,
    malamBg = shiftMalamBg,
    malamOnBg = shiftMalamOnBg,
    malamAccent = shiftMalamAccent,
    offBg = shiftOffBg,
    offOnBg = shiftOffOnBg,
    offAccent = shiftOffAccent,
    holidayGradStart = holidayAccent.copy(alpha = if (isDark) 0.24f else 0.12f),
    holidayGradEnd = dangerBg,
    holidayBorder = holidayAccent,
    holidayText = dangerFg,
    holidayFlame = warningFg,
    heroGradStart = heroGradient.first(),
    heroGradEnd = heroGradient.last(),
    onHero = onHeroPrimary,
  )

fun AppThemeTokens.toAuroraPalette(): AuroraPalette =
  AuroraPalette(
    isDark = isDark,
    glassSurface = glassSurfaceBg,
    glassElevated = glassElevatedBg,
    glassInner = cardInnerBg,
    glassBorderTop = glassBorderTop,
    glassBorderBottom = glassBorderBottom,
    specularHighlight = specularHighlight,
    shadowColor = shadowColor,
    textPrimary = textPrimary,
    textSecondary = textSecondary,
    textMuted = textMuted,
    accentPrimary = accentPrimary,
    accentSecondary = accentSecondary,
    accentViolet = chartTertiary,
    accentPeach = chartAlert,
    accentGradient = listOf(accentPrimary, accentSecondary, chartTertiary),
    heroGradient = heroGradient,
    pagi = shiftPagiAccent,
    sore = shiftSoreAccent,
    malam = shiftMalamAccent,
    off = shiftOffAccent,
    hadir = successFg,
    lembur = warningFg,
    absen = dangerFg,
  )

fun AppThemeTokens.toColorScheme(): ColorScheme =
  if (isDark) {
    darkColorScheme(
      primary = accentPrimary,
      onPrimary = buttonPrimaryFg,
      primaryContainer = accentHighlightBg,
      onPrimaryContainer = onAccentHighlight,
      secondary = accentSecondary,
      onSecondary = onInfoSolid,
      secondaryContainer = shiftPagiBg,
      onSecondaryContainer = shiftPagiOnBg,
      tertiary = warningFg,
      onTertiary = onWarningSolid,
      tertiaryContainer = warningBg,
      onTertiaryContainer = warningFg,
      background = mainCanvasBg,
      onBackground = textPrimary,
      surface = cardBg,
      onSurface = textPrimary,
      surfaceVariant = cardInnerBg,
      onSurfaceVariant = textSecondary,
      outline = borderSubtle,
      outlineVariant = dividerColor,
      error = dangerFg,
      onError = onDangerSolid,
      errorContainer = dangerBg,
      onErrorContainer = dangerFg,
    )
  } else {
    lightColorScheme(
      primary = accentPrimary,
      onPrimary = buttonPrimaryFg,
      primaryContainer = accentHighlightBg,
      onPrimaryContainer = onAccentHighlight,
      secondary = accentSecondary,
      onSecondary = onInfoSolid,
      secondaryContainer = shiftPagiBg,
      onSecondaryContainer = shiftPagiOnBg,
      tertiary = warningFg,
      onTertiary = onWarningSolid,
      tertiaryContainer = warningBg,
      onTertiaryContainer = warningFg,
      background = mainCanvasBg,
      onBackground = textPrimary,
      surface = cardBg,
      onSurface = textPrimary,
      surfaceVariant = cardInnerBg,
      onSurfaceVariant = textSecondary,
      outline = borderSubtle,
      outlineVariant = dividerColor,
      error = dangerFg,
      onError = onDangerSolid,
      errorContainer = dangerBg,
      onErrorContainer = dangerFg,
    )
  }

private fun defaultGlassLevelFor(themeId: AppThemeId): Float =
  when (themeId) {
    AppThemeId.IOS_AURORA -> LiquidGlassTransparencyLevels.DEFAULT_IOS_AURORA
    AppThemeId.INDUSTRIAL_COMMAND -> LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL
    AppThemeId.PASTEL_DREAM -> LiquidGlassTransparencyLevels.DEFAULT_PASTEL_DREAM
    AppThemeId.OBSIDIAN_YELLOW_GLASS -> LiquidGlassTransparencyLevels.DEFAULT_OBSIDIAN_YELLOW
    AppThemeId.DEFAULT -> LiquidGlassTransparencyLevels.DEFAULT_STANDARD
  }

private fun lerpAlpha(start: Float, end: Float, fraction: Float): Float =
  (start + (end - start) * fraction.coerceIn(0f, 1f)).coerceIn(0f, 1f)

private fun applyLiquidGlassTransparency(
  raw: AppThemeTokens,
  liquidGlassEnabled: Boolean,
  transparencyLevel: Float,
): AppThemeTokens {
  val t = transparencyLevel.coerceIn(0f, 1f)
  val glassActive = liquidGlassEnabled || raw.prefersGlassSurface
  if (!glassActive) {
    return raw.copy(glassTransparency = t)
  }

  val isDark = raw.isDark
  val surfaceAlpha: Float
  val elevatedAlpha: Float
  if (raw.themeId == AppThemeId.PASTEL_DREAM) {
    if (t <= 0.10f) {
      val local = t / 0.10f
      surfaceAlpha = lerpAlpha(0.88f, 0.80f, local)
      elevatedAlpha = lerpAlpha(0.92f, 0.86f, local)
    } else {
      val local = (t - 0.10f) / 0.90f
      surfaceAlpha = lerpAlpha(0.80f, if (isDark) 0.36f else 0.40f, local)
      elevatedAlpha = lerpAlpha(0.86f, if (isDark) 0.44f else 0.48f, local)
    }
  } else {
    val surfaceMin = if (isDark) 0.32f else 0.36f
    val elevatedMin = if (isDark) 0.42f else 0.46f
    surfaceAlpha = lerpAlpha(0.88f, surfaceMin, t)
    elevatedAlpha = lerpAlpha(0.92f, elevatedMin, t)
  }

  val innerAlpha = (surfaceAlpha - 0.06f).coerceAtLeast(if (isDark) 0.28f else 0.30f)
  val highlightAlpha = (surfaceAlpha + 0.06f).coerceIn(0.36f, 0.84f)
  val navAlpha = (elevatedAlpha + 0.06f).coerceAtMost(0.94f)
  val glassBase = raw.glassSurfaceBg.copy(alpha = surfaceAlpha)
  val glassElevated = raw.glassElevatedBg.copy(alpha = elevatedAlpha)
  val glassInner = raw.cardInnerBg.copy(alpha = innerAlpha)
  val scaledHeroGradient =
    if (!isDark && (raw.heroGradient.firstOrNull()?.let { it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f } ?: 0f) > 0.65f) {
      val heroAlpha = (surfaceAlpha + 0.12f).coerceIn(0.46f, 0.88f)
      raw.heroGradient.map { it.copy(alpha = heroAlpha) }
    } else {
      raw.heroGradient
    }

  return raw.copy(
    prefersGlassSurface = true,
    glassTransparency = t,
    cardBg = glassBase,
    cardElevatedBg = glassElevated,
    cardInnerBg = glassInner,
    accentCardBg = raw.accentCardBg.copy(alpha = highlightAlpha),
    accentHighlightBg = raw.accentHighlightBg.copy(alpha = highlightAlpha),
    heroGradient = scaledHeroGradient,
    glassSurfaceBg = glassBase,
    glassElevatedBg = glassElevated,
    navBarBg = raw.navBarBg.copy(alpha = navAlpha),
    specularHighlight =
      Color.White.copy(
        alpha =
          if (isDark) lerpAlpha(0.08f, 0.20f, t)
          else lerpAlpha(0.42f, 0.72f, t)
      ),
    glassBorderTop =
      if (isDark) Color.White.copy(alpha = lerpAlpha(0.18f, 0.38f, t))
      else Color.White.copy(alpha = lerpAlpha(0.75f, 0.96f, t)),
    glassBorderBottom =
      if (raw.themeId == AppThemeId.OBSIDIAN_YELLOW_GLASS) {
        raw.accentPrimary.copy(
          alpha = if (isDark) lerpAlpha(0.24f, 0.48f, t) else lerpAlpha(0.28f, 0.52f, t)
        )
      } else {
        raw.accentSecondary.copy(
          alpha = if (isDark) lerpAlpha(0.20f, 0.42f, t) else lerpAlpha(0.28f, 0.52f, t)
        )
      },
  )
}

fun buildThemeTokens(
  themeId: AppThemeId,
  isDark: Boolean,
  liquidGlassEnabled: Boolean = false,
  glassTransparencyLevel: Float? = null,
): AppThemeTokens {
  val resolvedLevel = (glassTransparencyLevel ?: defaultGlassLevelFor(themeId)).coerceIn(0f, 1f)
  val base =
    when (themeId) {
      AppThemeId.DEFAULT ->
        if (isDark) buildDefaultDarkTokens(liquidGlassEnabled) else buildDefaultLightTokens(liquidGlassEnabled)
      AppThemeId.IOS_AURORA ->
        if (isDark) buildAuroraDarkTokens() else buildAuroraLightTokens()
      AppThemeId.INDUSTRIAL_COMMAND ->
        if (isDark) buildIndustrialDarkTokens() else buildIndustrialLightTokens()
      AppThemeId.PASTEL_DREAM ->
        if (isDark) buildPastelDarkTokens() else buildPastelLightTokens()
      AppThemeId.OBSIDIAN_YELLOW_GLASS ->
        if (isDark) buildObsidianDarkTokens() else buildObsidianLightTokens()
    }
  val withGlass = applyLiquidGlassTransparency(base, liquidGlassEnabled, resolvedLevel)
  return validateAndProtectTokens(withGlass)
}

private fun buildDefaultDarkTokens(liquidGlassEnabled: Boolean): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.DEFAULT,
    isDark = true,
    prefersGlassSurface = liquidGlassEnabled,
    cardCornerDp = 18,
    smallCornerDp = 12,
    mainCanvasBg = DarkBackground,
    secondaryCanvasBg = DarkBackgroundBottom,
    canvasGradient = listOf(DarkBackground, DarkBackgroundBottom),
    cardBg = if (liquidGlassEnabled) DarkSurface.copy(alpha = 0.88f) else DarkSurface,
    cardElevatedBg = Color(0xFF17202B),
    cardInnerBg = if (liquidGlassEnabled) Color(0xE00D1D2C) else DarkSurfaceVariant,
    accentCardBg = Color(0xFF102A23),
    glassSurfaceBg = DarkSurface.copy(alpha = 0.88f),
    glassElevatedBg = Color(0xEB17202B),
    glassBorderTop = Color.White.copy(alpha = 0.16f),
    glassBorderBottom = DarkSecondary.copy(alpha = 0.22f),
    borderSubtle = DarkOutline,
    borderStrong = Color(0xFF334354),
    focusRing = DarkPrimary,
    dividerColor = Color(0xFF1C2632),
    specularHighlight = Color.White.copy(alpha = 0.08f),
    shadowColor = Color.Black.copy(alpha = 0.45f),
    heroGradient = listOf(DarkHeroGradStart, DarkHeroGradEnd),
    onHeroPrimary = Color.White,
    onHeroSecondary = Color(0xFFD1FAE5),
    heroBadgeBg = Color(0xFF0A2E24),
    heroBadgeFg = Color(0xFF6EE7B7),
    textPrimary = DarkOnSurface,
    textSecondary = Color(0xFFCBD5E1),
    textMuted = DarkOnSurfaceVariant,
    accentPrimary = DarkPrimary,
    accentSecondary = DarkSecondary,
    accentHighlightBg = Color(0xFF0B382A),
    onAccentHighlight = Color(0xFFD1FAE5),
    inputBg = Color(0xFF0B0F14),
    inputBorder = DarkOutline,
    inputFocusedBorder = DarkPrimary,
    inputText = DarkOnSurface,
    inputLabel = Color(0xFFCBD5E1),
    inputPlaceholder = DarkOnSurfaceVariant,
    inputCursor = DarkPrimary,
    buttonPrimaryBg = Color(0xFF059669),
    buttonPrimaryFg = Color.White,
    buttonSecondaryBg = Color(0xFF1A232E),
    buttonSecondaryFg = DarkOnSurface,
    buttonSecondaryBorder = DarkOutline,
    buttonDisabledBg = Color(0xFF1A222C),
    buttonDisabledFg = Color(0xFF8B9AB0),
    chipBg = Color(0xFF161E28),
    chipFg = Color(0xFFCBD5E1),
    chipBorder = DarkOutline,
    chipSelectedBg = Color(0xFF0E3D2F),
    chipSelectedFg = Color(0xFFA7F3D0),
    chipSelectedBorder = DarkPrimary,
    switchCheckedThumb = Color(0xFF052E1E),
    switchCheckedTrack = DarkPrimary,
    switchUncheckedThumb = Color(0xFF94A3B8),
    switchUncheckedTrack = Color(0xFF1E293B),
    switchUncheckedBorder = Color(0xFF475569),
    infoBg = Color(0xFF0F2942),
    infoBorder = Color(0xFF1D4ED8),
    infoFg = Color(0xFF93C5FD),
    infoSolidBg = Color(0xFF2563EB),
    onInfoSolid = Color.White,
    successBg = Color(0xFF0B3526),
    successBorder = Color(0xFF10B981),
    successFg = Color(0xFF6EE7B7),
    successSolidBg = Color(0xFF059669),
    onSuccessSolid = Color.White,
    warningBg = Color(0xFF3A250A),
    warningBorder = Color(0xFFF59E0B),
    warningFg = Color(0xFFFCD34D),
    warningSolidBg = Color(0xFFF59E0B),
    onWarningSolid = Color(0xFF10151B),
    dangerBg = Color(0xFF3D1418),
    dangerBorder = Color(0xFFEF4444),
    dangerFg = Color(0xFFFCA5A5),
    dangerSolidBg = Color(0xFFDC2626),
    onDangerSolid = Color.White,
    toastBg = Color(0xFF0C2B22),
    toastBorder = DarkPrimary,
    toastFg = Color(0xFFECFDF5),
    toastAccent = Color(0xFF34D399),
    modalBg = Color(0xFF121820),
    sheetBg = Color(0xFF121820),
    navBarBg = Color(0xFF0C1219),
    navBarBorder = Color(0xFF24303C),
    navActiveFg = Color(0xFF34D399),
    navActiveIndicator = Color(0xFF0E3D2F),
    navInactiveFg = Color(0xFF94A3B8),
    chartAxisColor = Color(0xFF64748B),
    chartGridColor = Color(0xFF1F2A36),
    chartLabelColor = Color(0xFFCBD5E1),
    chartPrimary = Color(0xFF10B981),
    chartSecondary = Color(0xFF06B6D4),
    chartTertiary = Color(0xFF60A5FA),
    chartQuaternary = Color(0xFFA78BFA),
    chartAlert = Color(0xFFF59E0B),
    chartNeutral = Color(0xFF94A3B8),
    shiftPagiBg = DarkPagiBg,
    shiftPagiOnBg = DarkPagiOnBg,
    shiftPagiAccent = DarkPagiAccent,
    shiftSoreBg = DarkSoreBg,
    shiftSoreOnBg = DarkSoreOnBg,
    shiftSoreAccent = DarkSoreAccent,
    shiftMalamBg = DarkMalamBg,
    shiftMalamOnBg = DarkMalamOnBg,
    shiftMalamAccent = DarkMalamAccent,
    shiftOffBg = DarkOffBg,
    shiftOffOnBg = DarkOffOnBg,
    shiftOffAccent = DarkOffAccent,
    shiftOutsideBg = Color(0xFF0F151D),
    shiftOutsideOnBg = Color(0xFF94A3B8),
    shiftOutsideSundayFg = Color(0xFFFCA5A5),
    shiftOutsideHolidayFg = Color(0xFFFCA5A5),
    holidayAccent = Color(0xFFF87171),
    otSolidBg = Color(0xFFD97706),
    onOtSolid = Color.White,
    goldAccent = Color(0xFFFBBF24),
    goldTextOnCard = Color(0xFFFCD34D),
    goldTextOnPill = Color(0xFF111827),
    goldPillBg = Color(0xFFFBBF24),
    headerGradientStart = Color(0xFF0F172A),
    headerGradientEnd = Color(0xFF0D3B2E),
  )

private fun buildDefaultLightTokens(liquidGlassEnabled: Boolean): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.DEFAULT,
    isDark = false,
    prefersGlassSurface = liquidGlassEnabled,
    cardCornerDp = 18,
    smallCornerDp = 12,
    mainCanvasBg = Color(0xFFF8FAFC),
    secondaryCanvasBg = Color(0xFFF1F5F9),
    canvasGradient = listOf(Color.White, Color(0xFFF8FAFC)),
    cardBg = if (liquidGlassEnabled) Color.White.copy(alpha = 0.90f) else LightSurface,
    cardElevatedBg = Color.White,
    cardInnerBg = Color(0xFFF1F5F9),
    accentCardBg = Color(0xFFECFDF5),
    glassSurfaceBg = Color.White.copy(alpha = 0.90f),
    glassElevatedBg = Color.White.copy(alpha = 0.95f),
    glassBorderTop = Color.White,
    glassBorderBottom = Color(0xFFCBD5E1),
    borderSubtle = LightOutline,
    borderStrong = Color(0xFFCBD5E1),
    focusRing = SlateNavyPrimary,
    dividerColor = Color(0xFFE2E8F0),
    specularHighlight = Color.White.copy(alpha = 0.65f),
    shadowColor = Color(0xFF0F172A).copy(alpha = 0.08f),
    heroGradient = listOf(SlateNavyPrimary, Color(0xFF065F46)),
    onHeroPrimary = Color.White,
    onHeroSecondary = Color(0xFFD1FAE5),
    heroBadgeBg = Color(0xFF064E3B),
    heroBadgeFg = Color(0xFFECFDF5),
    textPrimary = LightOnSurface,
    textSecondary = LightOnSurfaceVariant,
    textMuted = Color(0xFF64748B),
    accentPrimary = Color(0xFF047857),
    accentSecondary = Color(0xFF0E7490),
    accentHighlightBg = Color(0xFFD1FAE5),
    onAccentHighlight = Color(0xFF064E3B),
    inputBg = Color(0xFFF8FAFC),
    inputBorder = Color(0xFFCBD5E1),
    inputFocusedBorder = SlateNavyPrimary,
    inputText = LightOnSurface,
    inputLabel = LightOnSurfaceVariant,
    inputPlaceholder = Color(0xFF64748B),
    inputCursor = SlateNavyPrimary,
    buttonPrimaryBg = SlateNavyPrimary,
    buttonPrimaryFg = Color.White,
    buttonSecondaryBg = Color(0xFFF1F5F9),
    buttonSecondaryFg = SlateNavyPrimary,
    buttonSecondaryBorder = Color(0xFFCBD5E1),
    buttonDisabledBg = Color(0xFFE2E8F0),
    buttonDisabledFg = Color(0xFF64748B),
    chipBg = Color(0xFFF1F5F9),
    chipFg = LightOnSurface,
    chipBorder = Color(0xFFCBD5E1),
    chipSelectedBg = Color(0xFF0F172A),
    chipSelectedFg = Color.White,
    chipSelectedBorder = Color(0xFF0F172A),
    switchCheckedThumb = Color.White,
    switchCheckedTrack = Color(0xFF047857),
    switchUncheckedThumb = Color(0xFF475569),
    switchUncheckedTrack = Color(0xFFE2E8F0),
    switchUncheckedBorder = Color(0xFF94A3B8),
    infoBg = Color(0xFFEFF6FF),
    infoBorder = Color(0xFF93C5FD),
    infoFg = Color(0xFF1D4ED8),
    infoSolidBg = Color(0xFF1D4ED8),
    onInfoSolid = Color.White,
    successBg = Color(0xFFECFDF5),
    successBorder = Color(0xFF6EE7B7),
    successFg = Color(0xFF047857),
    successSolidBg = Color(0xFF047857),
    onSuccessSolid = Color.White,
    warningBg = Color(0xFFFFFBEB),
    warningBorder = Color(0xFFFCD34D),
    warningFg = Color(0xFF92400E),
    warningSolidBg = Color(0xFFD97706),
    onWarningSolid = Color.White,
    dangerBg = Color(0xFFFEF2F2),
    dangerBorder = Color(0xFFFCA5A5),
    dangerFg = Color(0xFFB91C1C),
    dangerSolidBg = Color(0xFFDC2626),
    onDangerSolid = Color.White,
    toastBg = Color(0xFF0F172A),
    toastBorder = Color(0xFF10B981),
    toastFg = Color.White,
    toastAccent = Color(0xFF34D399),
    modalBg = Color.White,
    sheetBg = Color.White,
    navBarBg = Color(0xFFF8FAFC),
    navBarBorder = Color(0xFFE2E8F0),
    navActiveFg = Color(0xFF047857),
    navActiveIndicator = Color(0xFFD1FAE5),
    navInactiveFg = Color(0xFF475569),
    chartAxisColor = Color(0xFF64748B),
    chartGridColor = Color(0xFFE2E8F0),
    chartLabelColor = LightOnSurfaceVariant,
    chartPrimary = Color(0xFF047857),
    chartSecondary = Color(0xFF0E7490),
    chartTertiary = Color(0xFF1D4ED8),
    chartQuaternary = Color(0xFF6D28D9),
    chartAlert = Color(0xFFB45309),
    chartNeutral = Color(0xFF64748B),
    shiftPagiBg = LightPagiBg,
    shiftPagiOnBg = LightPagiOnBg,
    shiftPagiAccent = LightPagiAccent,
    shiftSoreBg = LightSoreBg,
    shiftSoreOnBg = LightSoreOnBg,
    shiftSoreAccent = LightSoreAccent,
    shiftMalamBg = LightMalamBg,
    shiftMalamOnBg = LightMalamOnBg,
    shiftMalamAccent = LightMalamAccent,
    shiftOffBg = LightOffBg,
    shiftOffOnBg = LightOffOnBg,
    shiftOffAccent = LightOffAccent,
    shiftOutsideBg = Color(0xFFF8FAFC),
    shiftOutsideOnBg = Color(0xFF475569),
    shiftOutsideSundayFg = Color(0xFFB91C1C),
    shiftOutsideHolidayFg = Color(0xFFB91C1C),
    holidayAccent = Color(0xFFDC2626),
    otSolidBg = Color(0xFFB45309),
    onOtSolid = Color.White,
    goldAccent = Color(0xFFB45309),
    goldTextOnCard = Color(0xFF92400E),
    goldTextOnPill = Color(0xFF111827),
    goldPillBg = Color(0xFFFCD34D),
    headerGradientStart = SlateNavyPrimary,
    headerGradientEnd = Color(0xFF065F46),
  )

private fun buildAuroraDarkTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.IOS_AURORA,
    isDark = true,
    prefersGlassSurface = true,
    cardCornerDp = 22,
    smallCornerDp = 14,
    mainCanvasBg = AuroraDarkBgMid,
    secondaryCanvasBg = AuroraDarkBgBottom,
    canvasGradient = listOf(AuroraDarkBgTop, AuroraDarkBgMid, AuroraDarkBgBottom),
    cardBg = Color(0xE0111C34),
    cardElevatedBg = Color(0xEB162442),
    cardInnerBg = Color(0xD919294B),
    accentCardBg = Color(0xE0162749),
    glassSurfaceBg = Color(0xDB111C34),
    glassElevatedBg = Color(0xEB162442),
    glassBorderTop = Color.White.copy(alpha = 0.24f),
    glassBorderBottom = AuroraSkyBlue.copy(alpha = 0.22f),
    borderSubtle = AuroraDarkOutline,
    borderStrong = Color(0x5293C5FD),
    focusRing = AuroraSkyBlue,
    dividerColor = Color(0x2BFFFFFF),
    specularHighlight = Color.White.copy(alpha = 0.11f),
    shadowColor = Color(0xFF020617).copy(alpha = 0.55f),
    heroGradient = listOf(Color(0xE80E2346), Color(0xE8171F45), Color(0xE81F1B42)),
    onHeroPrimary = Color.White,
    onHeroSecondary = Color(0xFFCBD5E1),
    heroBadgeBg = Color(0xFF18345E),
    heroBadgeFg = Color(0xFFBAE6FD),
    textPrimary = AuroraDarkOnSurface,
    textSecondary = AuroraDarkOnSurfaceVariant,
    textMuted = Color(0xFFA3B3C9),
    accentPrimary = AuroraSkyBlue,
    accentSecondary = AuroraSoftViolet,
    accentHighlightBg = Color(0xFF172B4D),
    onAccentHighlight = Color(0xFFE0F2FE),
    inputBg = Color(0xE013203B),
    inputBorder = Color(0x47E2E8F0),
    inputFocusedBorder = AuroraSkyBlue,
    inputText = AuroraDarkOnSurface,
    inputLabel = AuroraDarkOnSurfaceVariant,
    inputPlaceholder = Color(0xFF9FB0C7),
    inputCursor = AuroraSkyBlue,
    buttonPrimaryBg = AuroraSkyBlue,
    buttonPrimaryFg = Color(0xFF061326),
    buttonSecondaryBg = Color(0xE01B2B4B),
    buttonSecondaryFg = AuroraDarkOnSurface,
    buttonSecondaryBorder = Color(0x47E2E8F0),
    buttonDisabledBg = Color(0xFF192642),
    buttonDisabledFg = Color(0xFF94A3B8),
    chipBg = Color(0xE0162544),
    chipFg = AuroraDarkOnSurface,
    chipBorder = Color(0x40CBD5E1),
    chipSelectedBg = Color(0xFF1D4ED8),
    chipSelectedFg = Color.White,
    chipSelectedBorder = AuroraSkyBlue,
    switchCheckedThumb = Color(0xFF041326),
    switchCheckedTrack = AuroraSkyBlue,
    switchUncheckedThumb = Color(0xFFCBD5E1),
    switchUncheckedTrack = Color(0xFF19294B),
    switchUncheckedBorder = Color(0xFF4B628F),
    infoBg = Color(0xFF142B52),
    infoBorder = AuroraSkyBlue,
    infoFg = Color(0xFFBAE6FD),
    infoSolidBg = AuroraSkyBlue,
    onInfoSolid = Color(0xFF041326),
    successBg = Color(0xFF0D362D),
    successBorder = AuroraStatusHadir,
    successFg = Color(0xFF6EE7B7),
    successSolidBg = AuroraStatusHadir,
    onSuccessSolid = Color(0xFF042219),
    warningBg = Color(0xFF3E260C),
    warningBorder = AuroraWarmAmber,
    warningFg = Color(0xFFFDE68A),
    warningSolidBg = AuroraWarmAmber,
    onWarningSolid = Color(0xFF181004),
    dangerBg = Color(0xFF45141C),
    dangerBorder = AuroraStatusAbsen,
    dangerFg = Color(0xFFFECACA),
    dangerSolidBg = Color(0xFFDC2626),
    onDangerSolid = Color.White,
    toastBg = Color(0xF0122242),
    toastBorder = AuroraSkyBlue,
    toastFg = Color(0xFFF8FAFC),
    toastAccent = AuroraCyan,
    modalBg = Color(0xF5111C34),
    sheetBg = Color(0xF5111C34),
    navBarBg = Color(0xEC0D172D),
    navBarBorder = Color(0x3893C5FD),
    navActiveFg = AuroraSkyBlue,
    navActiveIndicator = Color(0xFF18315A),
    navInactiveFg = Color(0xFFCBD5E1),
    chartAxisColor = Color(0xFF94A3B8),
    chartGridColor = Color(0x28E2E8F0),
    chartLabelColor = AuroraDarkOnSurfaceVariant,
    chartPrimary = AuroraSkyBlue,
    chartSecondary = AuroraStatusHadir,
    chartTertiary = AuroraLavender,
    chartQuaternary = AuroraCyan,
    chartAlert = AuroraWarmAmber,
    chartNeutral = Color(0xFF94A3B8),
    shiftPagiBg = Color(0xFF123059),
    shiftPagiOnBg = Color(0xFFBAE6FD),
    shiftPagiAccent = AuroraSkyBlue,
    shiftSoreBg = Color(0xFF4B280D),
    shiftSoreOnBg = Color(0xFFFED7AA),
    shiftSoreAccent = AuroraStatusSore,
    shiftMalamBg = Color(0xFF2B1F5C),
    shiftMalamOnBg = Color(0xFFDDD6FE),
    shiftMalamAccent = AuroraLavender,
    shiftOffBg = Color(0xFF283449),
    shiftOffOnBg = Color(0xFFE2E8F0),
    shiftOffAccent = AuroraStatusOff,
    shiftOutsideBg = Color(0xFF121C33),
    shiftOutsideOnBg = Color(0xFFA5B4CC),
    shiftOutsideSundayFg = Color(0xFFFCA5A5),
    shiftOutsideHolidayFg = Color(0xFFFCA5A5),
    holidayAccent = Color(0xFFF87171),
    otSolidBg = Color(0xFFF59E0B),
    onOtSolid = Color(0xFF10151B),
    goldAccent = AuroraWarmAmber,
    goldTextOnCard = Color(0xFFFDE68A),
    goldTextOnPill = Color(0xFF111827),
    goldPillBg = Color(0xFFFCD34D),
    headerGradientStart = Color(0xFF0B1326),
    headerGradientEnd = Color(0xFF19244D),
  )

private fun buildAuroraLightTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.IOS_AURORA,
    isDark = false,
    prefersGlassSurface = true,
    cardCornerDp = 22,
    smallCornerDp = 14,
    mainCanvasBg = AuroraLightBgMid,
    secondaryCanvasBg = AuroraLightBgBottom,
    canvasGradient = listOf(AuroraLightBgTop, AuroraLightBgMid, AuroraLightBgBottom),
    cardBg = Color(0xEBFFFFFF),
    cardElevatedBg = Color(0xF5FFFFFF),
    cardInnerBg = Color(0xF0EDF4FF),
    accentCardBg = Color(0xF0E6F2FF),
    glassSurfaceBg = Color(0xEBFFFFFF),
    glassElevatedBg = Color(0xF5FFFFFF),
    glassBorderTop = Color.White.copy(alpha = 0.96f),
    glassBorderBottom = Color(0xFF93C5FD).copy(alpha = 0.45f),
    borderSubtle = Color(0xFFD0DCEB),
    borderStrong = Color(0xFF93B8E8),
    focusRing = Color(0xFF0369A1),
    dividerColor = Color(0xFFDCE6F2),
    specularHighlight = Color.White.copy(alpha = 0.72f),
    shadowColor = Color(0xFF3B82F6).copy(alpha = 0.14f),
    heroGradient = listOf(Color(0xF5FFFFFF), Color(0xF2EBF5FF), Color(0xF2F3EEFF)),
    onHeroPrimary = AuroraLightOnSurface,
    onHeroSecondary = AuroraLightOnSurfaceVariant,
    heroBadgeBg = Color(0xFFDCEEFF),
    heroBadgeFg = Color(0xFF0C4A6E),
    textPrimary = AuroraLightOnSurface,
    textSecondary = AuroraLightOnSurfaceVariant,
    textMuted = Color(0xFF526277),
    accentPrimary = Color(0xFF0369A1),
    accentSecondary = Color(0xFF5B21B6),
    accentHighlightBg = Color(0xFFE0F2FE),
    onAccentHighlight = Color(0xFF0C4A6E),
    inputBg = Color(0xF5FFFFFF),
    inputBorder = Color(0xFFCBD5E1),
    inputFocusedBorder = Color(0xFF0369A1),
    inputText = AuroraLightOnSurface,
    inputLabel = AuroraLightOnSurfaceVariant,
    inputPlaceholder = Color(0xFF526277),
    inputCursor = Color(0xFF0369A1),
    buttonPrimaryBg = Color(0xFF0369A1),
    buttonPrimaryFg = Color.White,
    buttonSecondaryBg = Color(0xFFEAF2FC),
    buttonSecondaryFg = Color(0xFF0F172A),
    buttonSecondaryBorder = Color(0xFFBFD3EC),
    buttonDisabledBg = Color(0xFFE2E8F0),
    buttonDisabledFg = Color(0xFF475569),
    chipBg = Color(0xFFEFF5FC),
    chipFg = Color(0xFF1E293B),
    chipBorder = Color(0xFFCBD5E1),
    chipSelectedBg = Color(0xFF0369A1),
    chipSelectedFg = Color.White,
    chipSelectedBorder = Color(0xFF0369A1),
    switchCheckedThumb = Color.White,
    switchCheckedTrack = Color(0xFF0369A1),
    switchUncheckedThumb = Color(0xFF475569),
    switchUncheckedTrack = Color(0xFFE2E8F0),
    switchUncheckedBorder = Color(0xFF94A3B8),
    infoBg = Color(0xFFE0F2FE),
    infoBorder = Color(0xFF7DD3FC),
    infoFg = Color(0xFF075985),
    infoSolidBg = Color(0xFF0369A1),
    onInfoSolid = Color.White,
    successBg = Color(0xFFD1FAE5),
    successBorder = Color(0xFF6EE7B7),
    successFg = Color(0xFF065F46),
    successSolidBg = Color(0xFF047857),
    onSuccessSolid = Color.White,
    warningBg = Color(0xFFFEF3C7),
    warningBorder = Color(0xFFFCD34D),
    warningFg = Color(0xFF92400E),
    warningSolidBg = Color(0xFFB45309),
    onWarningSolid = Color.White,
    dangerBg = Color(0xFFFEE2E2),
    dangerBorder = Color(0xFFFCA5A5),
    dangerFg = Color(0xFF991B1B),
    dangerSolidBg = Color(0xFFDC2626),
    onDangerSolid = Color.White,
    toastBg = Color(0xFF0F172A),
    toastBorder = Color(0xFF38BDF8),
    toastFg = Color.White,
    toastAccent = Color(0xFF38BDF8),
    modalBg = Color(0xFAFFFFFF),
    sheetBg = Color(0xFAFFFFFF),
    navBarBg = Color(0xF5FFFFFF),
    navBarBorder = Color(0xFFD0DCEB),
    navActiveFg = Color(0xFF0369A1),
    navActiveIndicator = Color(0xFFE0F2FE),
    navInactiveFg = Color(0xFF475569),
    chartAxisColor = Color(0xFF64748B),
    chartGridColor = Color(0xFFDCE6F2),
    chartLabelColor = AuroraLightOnSurfaceVariant,
    chartPrimary = Color(0xFF0369A1),
    chartSecondary = Color(0xFF047857),
    chartTertiary = Color(0xFF6D28D9),
    chartQuaternary = Color(0xFF0E7490),
    chartAlert = Color(0xFFB45309),
    chartNeutral = Color(0xFF64748B),
    shiftPagiBg = Color(0xFFE0F2FE),
    shiftPagiOnBg = Color(0xFF075985),
    shiftPagiAccent = Color(0xFF0369A1),
    shiftSoreBg = Color(0xFFFFEDD5),
    shiftSoreOnBg = Color(0xFF9A3412),
    shiftSoreAccent = Color(0xFFC2410C),
    shiftMalamBg = Color(0xFFEDE9FE),
    shiftMalamOnBg = Color(0xFF4C1D95),
    shiftMalamAccent = Color(0xFF6D28D9),
    shiftOffBg = Color(0xFFF1F5F9),
    shiftOffOnBg = Color(0xFF334155),
    shiftOffAccent = Color(0xFF475569),
    shiftOutsideBg = Color(0xFFF5F8FD),
    shiftOutsideOnBg = Color(0xFF475569),
    shiftOutsideSundayFg = Color(0xFF991B1B),
    shiftOutsideHolidayFg = Color(0xFF991B1B),
    holidayAccent = Color(0xFFDC2626),
    otSolidBg = Color(0xFFB45309),
    onOtSolid = Color.White,
    goldAccent = Color(0xFFB45309),
    goldTextOnCard = Color(0xFF92400E),
    goldTextOnPill = Color(0xFF111827),
    goldPillBg = Color(0xFFFCD34D),
    headerGradientStart = Color(0xFFE0F2FE),
    headerGradientEnd = Color(0xFFEDE9FE),
  )

private fun buildIndustrialDarkTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.INDUSTRIAL_COMMAND,
    isDark = true,
    prefersGlassSurface = false,
    cardCornerDp = 12,
    smallCornerDp = 8,
    mainCanvasBg = IndustrialDarkBgPrimary,
    secondaryCanvasBg = IndustrialDarkBgSecondary,
    canvasGradient = listOf(IndustrialDarkBgPrimary, IndustrialDarkBgSecondary),
    cardBg = IndustrialDarkCard,
    cardElevatedBg = IndustrialDarkElevated,
    cardInnerBg = IndustrialDarkElevated,
    accentCardBg = IndustrialDarkHighlight,
    glassSurfaceBg = IndustrialDarkCard,
    glassElevatedBg = IndustrialDarkElevated,
    glassBorderTop = IndustrialDarkBorderStrong,
    glassBorderBottom = IndustrialDarkBorder,
    borderSubtle = IndustrialDarkBorder,
    borderStrong = IndustrialDarkBorderStrong,
    focusRing = IndustrialCommandOrange,
    dividerColor = IndustrialDarkBorder,
    specularHighlight = Color(0x18FFFFFF),
    shadowColor = Color.Black.copy(alpha = 0.50f),
    heroGradient = listOf(IndustrialDarkCard, IndustrialDarkElevated, IndustrialDarkHighlight),
    onHeroPrimary = IndustrialDarkTextPrimary,
    onHeroSecondary = IndustrialDarkTextSecondary,
    heroBadgeBg = IndustrialCommandOrange,
    heroBadgeFg = IndustrialDarkInk,
    textPrimary = IndustrialDarkTextPrimary,
    textSecondary = IndustrialDarkTextSecondary,
    textMuted = IndustrialDarkTextMuted,
    accentPrimary = IndustrialCommandOrange,
    accentSecondary = IndustrialSafetyAmber,
    accentHighlightBg = IndustrialDarkHighlight,
    onAccentHighlight = IndustrialSafetyAmber,
    inputBg = IndustrialDarkBgSecondary,
    inputBorder = IndustrialDarkBorder,
    inputFocusedBorder = IndustrialCommandOrange,
    inputText = IndustrialDarkTextPrimary,
    inputLabel = IndustrialDarkTextSecondary,
    inputPlaceholder = IndustrialDarkTextMuted,
    inputCursor = IndustrialCommandOrange,
    buttonPrimaryBg = IndustrialCommandOrange,
    buttonPrimaryFg = IndustrialDarkInk,
    buttonSecondaryBg = IndustrialDarkHighlight,
    buttonSecondaryFg = IndustrialDarkTextPrimary,
    buttonSecondaryBorder = IndustrialDarkBorderStrong,
    buttonDisabledBg = Color(0xFF202934),
    buttonDisabledFg = Color(0xFF8B98A5),
    chipBg = IndustrialDarkElevated,
    chipFg = IndustrialDarkTextSecondary,
    chipBorder = IndustrialDarkBorder,
    chipSelectedBg = IndustrialCommandOrange,
    chipSelectedFg = IndustrialDarkInk,
    chipSelectedBorder = IndustrialSafetyAmber,
    switchCheckedThumb = IndustrialDarkInk,
    switchCheckedTrack = IndustrialCommandOrange,
    switchUncheckedThumb = IndustrialDarkTextSecondary,
    switchUncheckedTrack = IndustrialDarkBgSecondary,
    switchUncheckedBorder = IndustrialDarkBorderStrong,
    infoBg = Color(0xFF14273E),
    infoBorder = IndustrialStatusInfo,
    infoFg = Color(0xFF93C5FD),
    infoSolidBg = IndustrialStatusInfo,
    onInfoSolid = Color.White,
    successBg = Color(0xFF112D24),
    successBorder = IndustrialStatusActive,
    successFg = Color(0xFF6EE7B7),
    successSolidBg = IndustrialStatusActive,
    onSuccessSolid = IndustrialDarkInk,
    warningBg = Color(0xFF332610),
    warningBorder = IndustrialSafetyAmber,
    warningFg = IndustrialSafetyAmber,
    warningSolidBg = IndustrialSafetyAmber,
    onWarningSolid = IndustrialDarkInk,
    dangerBg = Color(0xFF3B1A1E),
    dangerBorder = IndustrialStatusAlert,
    dangerFg = Color(0xFFFCA5A5),
    dangerSolidBg = IndustrialStatusAlert,
    onDangerSolid = IndustrialDarkInk,
    toastBg = IndustrialDarkElevated,
    toastBorder = IndustrialCommandOrange,
    toastFg = IndustrialDarkTextPrimary,
    toastAccent = IndustrialSafetyAmber,
    modalBg = IndustrialDarkCard,
    sheetBg = IndustrialDarkCard,
    navBarBg = IndustrialDarkBgSecondary,
    navBarBorder = IndustrialDarkBorder,
    navActiveFg = IndustrialCommandOrange,
    navActiveIndicator = IndustrialDarkHighlight,
    navInactiveFg = IndustrialDarkTextSecondary,
    chartAxisColor = Color(0xFF6F7E8D),
    chartGridColor = Color(0xFF222D38),
    chartLabelColor = IndustrialDarkTextSecondary,
    chartPrimary = IndustrialCommandOrange,
    chartSecondary = IndustrialStatusActive,
    chartTertiary = IndustrialStatusInfo,
    chartQuaternary = IndustrialSafetyAmber,
    chartAlert = IndustrialStatusAlert,
    chartNeutral = Color(0xFF8FA0B0),
    shiftPagiBg = Color(0xFF114B38),
    shiftPagiOnBg = Color(0xFFA7F3D0),
    shiftPagiAccent = IndustrialStatusActive,
    shiftSoreBg = Color(0xFF5E3412),
    shiftSoreOnBg = Color(0xFFFED7AA),
    shiftSoreAccent = IndustrialCommandOrange,
    shiftMalamBg = Color(0xFF183D6E),
    shiftMalamOnBg = Color(0xFFBAE6FD),
    shiftMalamAccent = IndustrialStatusInfo,
    shiftOffBg = Color(0xFF2D3744),
    shiftOffOnBg = Color(0xFFE2E8F0),
    shiftOffAccent = Color(0xFF7C8B9B),
    shiftOutsideBg = Color(0xFF131A22),
    shiftOutsideOnBg = IndustrialDarkTextSecondary,
    shiftOutsideSundayFg = Color(0xFFFCA5A5),
    shiftOutsideHolidayFg = Color(0xFFFCA5A5),
    holidayAccent = IndustrialStatusAlert,
    otSolidBg = IndustrialSafetyAmber,
    onOtSolid = IndustrialDarkInk,
    goldAccent = IndustrialSafetyAmber,
    goldTextOnCard = IndustrialSafetyAmber,
    goldTextOnPill = IndustrialDarkInk,
    goldPillBg = IndustrialSafetyAmber,
    headerGradientStart = IndustrialDarkBgPrimary,
    headerGradientEnd = IndustrialDarkElevated,
  )

private fun buildIndustrialLightTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.INDUSTRIAL_COMMAND,
    isDark = false,
    prefersGlassSurface = false,
    cardCornerDp = 12,
    smallCornerDp = 8,
    mainCanvasBg = IndustrialLightBgPrimary,
    secondaryCanvasBg = IndustrialLightBgSecondary,
    canvasGradient = listOf(IndustrialLightBgPrimary, IndustrialLightBgSecondary),
    cardBg = IndustrialLightCard,
    cardElevatedBg = IndustrialLightCard,
    cardInnerBg = IndustrialLightElevated,
    accentCardBg = Color(0xFFFFF4E8),
    glassSurfaceBg = IndustrialLightCard,
    glassElevatedBg = IndustrialLightCard,
    glassBorderTop = Color.White,
    glassBorderBottom = IndustrialLightBorder,
    borderSubtle = IndustrialLightBorder,
    borderStrong = IndustrialLightBorderStrong,
    focusRing = Color(0xFFB45309),
    dividerColor = IndustrialLightBorder,
    specularHighlight = Color.White.copy(alpha = 0.65f),
    shadowColor = Color(0xFF10151B).copy(alpha = 0.08f),
    heroGradient = listOf(Color(0xFF16202B), Color(0xFF233140)),
    onHeroPrimary = IndustrialDarkTextPrimary,
    onHeroSecondary = IndustrialDarkTextSecondary,
    heroBadgeBg = IndustrialCommandOrange,
    heroBadgeFg = IndustrialDarkInk,
    textPrimary = IndustrialLightTextPrimary,
    textSecondary = IndustrialLightTextSecondary,
    textMuted = IndustrialLightTextMuted,
    accentPrimary = Color(0xFFC2410C),
    accentSecondary = Color(0xFF0F766E),
    accentHighlightBg = Color(0xFFFFEDD5),
    onAccentHighlight = Color(0xFF7C2D12),
    inputBg = Color(0xFFF8FAFC),
    inputBorder = IndustrialLightBorder,
    inputFocusedBorder = Color(0xFFC2410C),
    inputText = IndustrialLightTextPrimary,
    inputLabel = IndustrialLightTextSecondary,
    inputPlaceholder = IndustrialLightTextMuted,
    inputCursor = Color(0xFFC2410C),
    buttonPrimaryBg = IndustrialCommandOrange,
    buttonPrimaryFg = IndustrialDarkInk,
    buttonSecondaryBg = IndustrialLightHighlight,
    buttonSecondaryFg = IndustrialLightTextPrimary,
    buttonSecondaryBorder = IndustrialLightBorderStrong,
    buttonDisabledBg = Color(0xFFD8E0E8),
    buttonDisabledFg = Color(0xFF4B5B6B),
    chipBg = IndustrialLightElevated,
    chipFg = IndustrialLightTextPrimary,
    chipBorder = IndustrialLightBorder,
    chipSelectedBg = IndustrialCommandOrange,
    chipSelectedFg = IndustrialDarkInk,
    chipSelectedBorder = Color(0xFFC2410C),
    switchCheckedThumb = IndustrialDarkInk,
    switchCheckedTrack = IndustrialCommandOrange,
    switchUncheckedThumb = Color(0xFF475569),
    switchUncheckedTrack = Color(0xFFD8E0E8),
    switchUncheckedBorder = IndustrialLightBorderStrong,
    infoBg = Color(0xFFE0F2FE),
    infoBorder = Color(0xFF3985E8),
    infoFg = Color(0xFF1E40AF),
    infoSolidBg = Color(0xFF1D4ED8),
    onInfoSolid = Color.White,
    successBg = Color(0xFFD1FAE5),
    successBorder = Color(0xFF22A06B),
    successFg = Color(0xFF065F46),
    successSolidBg = Color(0xFF047857),
    onSuccessSolid = Color.White,
    warningBg = Color(0xFFFEF3C7),
    warningBorder = Color(0xFFD97706),
    warningFg = Color(0xFF92400E),
    warningSolidBg = IndustrialSafetyAmber,
    onWarningSolid = IndustrialDarkInk,
    dangerBg = Color(0xFFFEE2E2),
    dangerBorder = Color(0xFFE05252),
    dangerFg = Color(0xFF991B1B),
    dangerSolidBg = Color(0xFFDC2626),
    onDangerSolid = Color.White,
    toastBg = Color(0xFF16202B),
    toastBorder = IndustrialCommandOrange,
    toastFg = IndustrialDarkTextPrimary,
    toastAccent = IndustrialCommandOrange,
    modalBg = IndustrialLightCard,
    sheetBg = IndustrialLightCard,
    navBarBg = IndustrialLightCard,
    navBarBorder = IndustrialLightBorder,
    navActiveFg = Color(0xFFC2410C),
    navActiveIndicator = Color(0xFFFFEDD5),
    navInactiveFg = IndustrialLightTextSecondary,
    chartAxisColor = Color(0xFF526273),
    chartGridColor = IndustrialLightBorder,
    chartLabelColor = IndustrialLightTextSecondary,
    chartPrimary = Color(0xFFC2410C),
    chartSecondary = Color(0xFF0F766E),
    chartTertiary = Color(0xFF1D4ED8),
    chartQuaternary = Color(0xFFB45309),
    chartAlert = Color(0xFFB91C1C),
    chartNeutral = Color(0xFF526273),
    shiftPagiBg = Color(0xFFD1FAE5),
    shiftPagiOnBg = Color(0xFF065F46),
    shiftPagiAccent = Color(0xFF059669),
    shiftSoreBg = Color(0xFFFFEDD5),
    shiftSoreOnBg = Color(0xFF9A3412),
    shiftSoreAccent = Color(0xFFD97706),
    shiftMalamBg = Color(0xFFDBEAFE),
    shiftMalamOnBg = Color(0xFF1E3A8A),
    shiftMalamAccent = Color(0xFF2563EB),
    shiftOffBg = Color(0xFFE2E8F0),
    shiftOffOnBg = Color(0xFF334155),
    shiftOffAccent = Color(0xFF475569),
    shiftOutsideBg = Color(0xFFE7EDF3),
    shiftOutsideOnBg = Color(0xFF475569),
    shiftOutsideSundayFg = Color(0xFF991B1B),
    shiftOutsideHolidayFg = Color(0xFF991B1B),
    holidayAccent = Color(0xFFDC2626),
    otSolidBg = IndustrialSafetyAmber,
    onOtSolid = IndustrialDarkInk,
    goldAccent = Color(0xFFB45309),
    goldTextOnCard = Color(0xFF92400E),
    goldTextOnPill = IndustrialDarkInk,
    goldPillBg = IndustrialSafetyAmber,
    headerGradientStart = Color(0xFF19212A),
    headerGradientEnd = Color(0xFF293542),
  )

private fun buildPastelLightTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.PASTEL_DREAM,
    isDark = false,
    prefersGlassSurface = true,
    cardCornerDp = 22,
    smallCornerDp = 14,
    mainCanvasBg = PastelLightBgPrimary,
    secondaryCanvasBg = PastelLightBgSecondary,
    canvasGradient = listOf(PastelLightBgPrimary, PastelLightBgSecondary),
    cardBg = PastelLightSurface,
    cardElevatedBg = PastelLightSurface,
    cardInnerBg = PastelLightCard,
    accentCardBg = Color(0xFFF3EEFD),
    glassSurfaceBg = Color(0xEBFFFFFF),
    glassElevatedBg = Color(0xF5FFFFFF),
    glassBorderTop = Color.White,
    glassBorderBottom = Color(0xFFD8CDF0),
    borderSubtle = PastelLightBorder,
    borderStrong = PastelLightBorderStrong,
    focusRing = Color(0xFF5B48B8),
    dividerColor = PastelLightBorder,
    specularHighlight = Color.White.copy(alpha = 0.78f),
    shadowColor = PastelSoftLavender.copy(alpha = 0.22f),
    heroGradient = listOf(Color(0xF7FFFFFF), Color(0xF5F3EEFF), Color(0xF5EBF5FD)),
    onHeroPrimary = PastelLightTextPrimary,
    onHeroSecondary = PastelLightTextSecondary,
    heroBadgeBg = PastelSoftLavender,
    heroBadgeFg = PastelLightTextPrimary,
    textPrimary = PastelLightTextPrimary,
    textSecondary = PastelLightTextSecondary,
    textMuted = PastelLightTextMuted,
    accentPrimary = Color(0xFF5B48B8),
    accentSecondary = Color(0xFF2875A6),
    accentHighlightBg = PastelSoftLavender,
    onAccentHighlight = PastelLightTextPrimary,
    inputBg = Color(0xFFFCF9FF),
    inputBorder = Color(0xFFD9CFE9),
    inputFocusedBorder = Color(0xFF5B48B8),
    inputText = PastelLightTextPrimary,
    inputLabel = PastelLightTextSecondary,
    inputPlaceholder = PastelLightTextMuted,
    inputCursor = Color(0xFF5B48B8),
    buttonPrimaryBg = PastelSoftLavender,
    buttonPrimaryFg = PastelLightTextPrimary,
    buttonSecondaryBg = PastelLightCard,
    buttonSecondaryFg = PastelLightTextPrimary,
    buttonSecondaryBorder = PastelLightBorderStrong,
    buttonDisabledBg = Color(0xFFEBE5F5),
    buttonDisabledFg = Color(0xFF665D7D),
    chipBg = PastelLightCard,
    chipFg = PastelLightTextPrimary,
    chipBorder = PastelLightBorder,
    chipSelectedBg = PastelBabyBlue,
    chipSelectedFg = PastelLightTextPrimary,
    chipSelectedBorder = Color(0xFF5997D2),
    switchCheckedThumb = PastelLightTextPrimary,
    switchCheckedTrack = PastelSoftLavender,
    switchUncheckedThumb = PastelLightTextSecondary,
    switchUncheckedTrack = PastelLightCard,
    switchUncheckedBorder = PastelLightBorderStrong,
    infoBg = Color(0xFFEBF5FD),
    infoBorder = PastelBabyBlue,
    infoFg = Color(0xFF1E4E79),
    infoSolidBg = PastelBabyBlue,
    onInfoSolid = PastelLightTextPrimary,
    successBg = Color(0xFFE8F7F0),
    successBorder = PastelSoftMint,
    successFg = Color(0xFF145E44),
    successSolidBg = PastelSoftMint,
    onSuccessSolid = PastelLightTextPrimary,
    warningBg = Color(0xFFFFF3E6),
    warningBorder = PastelWarmPeach,
    warningFg = Color(0xFF7A4414),
    warningSolidBg = PastelWarmPeach,
    onWarningSolid = PastelLightTextPrimary,
    dangerBg = Color(0xFFFDEBF1),
    dangerBorder = PastelSoftPink,
    dangerFg = Color(0xFF88223C),
    dangerSolidBg = PastelSoftPink,
    onDangerSolid = PastelLightTextPrimary,
    toastBg = Color(0xFFF5F1FC),
    toastBorder = PastelSoftLavender,
    toastFg = PastelLightTextPrimary,
    toastAccent = Color(0xFF5B48B8),
    modalBg = PastelLightSurface,
    sheetBg = PastelLightSurface,
    navBarBg = Color(0xF7FFFFFF),
    navBarBorder = PastelLightBorderStrong,
    navActiveFg = Color(0xFF4C3A9E),
    navActiveIndicator = Color(0xFFEDE6FD),
    navInactiveFg = PastelLightTextSecondary,
    chartAxisColor = Color(0xFF73698C),
    chartGridColor = PastelLightBorder,
    chartLabelColor = PastelLightTextSecondary,
    chartPrimary = Color(0xFF5B48B8),
    chartSecondary = PastelStatusPositive,
    chartTertiary = PastelStatusInfo,
    chartQuaternary = Color(0xFFB44C77),
    chartAlert = PastelStatusWarning,
    chartNeutral = Color(0xFF73698C),
    shiftPagiBg = Color(0xFFE3F6EE),
    shiftPagiOnBg = Color(0xFF145E44),
    shiftPagiAccent = PastelStatusPositive,
    shiftSoreBg = Color(0xFFFFEFE0),
    shiftSoreOnBg = Color(0xFF7A4414),
    shiftSoreAccent = PastelStatusWarning,
    shiftMalamBg = Color(0xFFEDE7FE),
    shiftMalamOnBg = Color(0xFF3E2D8C),
    shiftMalamAccent = Color(0xFF6B57C9),
    shiftOffBg = Color(0xFFECE9F4),
    shiftOffOnBg = Color(0xFF3E3852),
    shiftOffAccent = Color(0xFF7A7294),
    shiftOutsideBg = Color(0xFFF4EFFB),
    shiftOutsideOnBg = PastelLightTextSecondary,
    shiftOutsideSundayFg = Color(0xFF88223C),
    shiftOutsideHolidayFg = Color(0xFF88223C),
    holidayAccent = PastelStatusAlert,
    otSolidBg = PastelWarmPeach,
    onOtSolid = PastelLightTextPrimary,
    goldAccent = Color(0xFF9A5B13),
    goldTextOnCard = Color(0xFF7A4414),
    goldTextOnPill = PastelLightTextPrimary,
    goldPillBg = PastelWarmPeach,
    headerGradientStart = Color(0xFFF3EEFD),
    headerGradientEnd = Color(0xFFEAF5FC),
  )

private fun buildPastelDarkTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.PASTEL_DREAM,
    isDark = true,
    prefersGlassSurface = true,
    cardCornerDp = 22,
    smallCornerDp = 14,
    mainCanvasBg = PastelDarkBgPrimary,
    secondaryCanvasBg = PastelDarkBgSecondary,
    canvasGradient = listOf(PastelDarkBgPrimary, PastelDarkBgSecondary),
    cardBg = PastelDarkCard,
    cardElevatedBg = PastelDarkElevated,
    cardInnerBg = PastelDarkElevated,
    accentCardBg = Color(0xFF2D254A),
    glassSurfaceBg = Color(0xEB221C35),
    glassElevatedBg = Color(0xF52B2443),
    glassBorderTop = PastelSoftLavender.copy(alpha = 0.42f),
    glassBorderBottom = PastelBabyBlue.copy(alpha = 0.25f),
    borderSubtle = PastelDarkBorder,
    borderStrong = PastelDarkBorderStrong,
    focusRing = PastelSoftLavender,
    dividerColor = PastelDarkBorder,
    specularHighlight = Color.White.copy(alpha = 0.10f),
    shadowColor = Color.Black.copy(alpha = 0.50f),
    heroGradient = listOf(Color(0xF5221C35), Color(0xF52B2443), Color(0xF5342A54)),
    onHeroPrimary = PastelDarkTextPrimary,
    onHeroSecondary = PastelDarkTextSecondary,
    heroBadgeBg = PastelSoftLavender,
    heroBadgeFg = PastelLightTextPrimary,
    textPrimary = PastelDarkTextPrimary,
    textSecondary = PastelDarkTextSecondary,
    textMuted = PastelDarkTextMuted,
    accentPrimary = PastelSoftLavender,
    accentSecondary = PastelBabyBlue,
    accentHighlightBg = Color(0xFF392F5C),
    onAccentHighlight = PastelDarkTextPrimary,
    inputBg = PastelDarkBgSecondary,
    inputBorder = PastelDarkBorder,
    inputFocusedBorder = PastelSoftLavender,
    inputText = PastelDarkTextPrimary,
    inputLabel = PastelDarkTextSecondary,
    inputPlaceholder = PastelDarkTextMuted,
    inputCursor = PastelSoftLavender,
    buttonPrimaryBg = PastelSoftLavender,
    buttonPrimaryFg = PastelLightTextPrimary,
    buttonSecondaryBg = PastelDarkElevated,
    buttonSecondaryFg = PastelDarkTextPrimary,
    buttonSecondaryBorder = PastelDarkBorderStrong,
    buttonDisabledBg = Color(0xFF27203B),
    buttonDisabledFg = Color(0xFF9F94C2),
    chipBg = PastelDarkElevated,
    chipFg = PastelDarkTextSecondary,
    chipBorder = PastelDarkBorder,
    chipSelectedBg = PastelBabyBlue,
    chipSelectedFg = PastelLightTextPrimary,
    chipSelectedBorder = PastelBabyBlue,
    switchCheckedThumb = PastelLightTextPrimary,
    switchCheckedTrack = PastelSoftLavender,
    switchUncheckedThumb = PastelDarkTextSecondary,
    switchUncheckedTrack = PastelDarkBgSecondary,
    switchUncheckedBorder = PastelDarkBorderStrong,
    infoBg = Color(0xFF1A2A46),
    infoBorder = PastelBabyBlue,
    infoFg = Color(0xFFD6EEFC),
    infoSolidBg = PastelBabyBlue,
    onInfoSolid = PastelLightTextPrimary,
    successBg = Color(0xFF143129),
    successBorder = PastelSoftMint,
    successFg = Color(0xFFC5F4E2),
    successSolidBg = PastelSoftMint,
    onSuccessSolid = PastelLightTextPrimary,
    warningBg = Color(0xFF3A291C),
    warningBorder = PastelWarmPeach,
    warningFg = Color(0xFFFFE5D6),
    warningSolidBg = PastelWarmPeach,
    onWarningSolid = PastelLightTextPrimary,
    dangerBg = Color(0xFF3C1E2B),
    dangerBorder = PastelSoftPink,
    dangerFg = Color(0xFFFCD9E7),
    dangerSolidBg = PastelSoftPink,
    onDangerSolid = PastelLightTextPrimary,
    toastBg = Color(0xF52B2443),
    toastBorder = PastelSoftLavender,
    toastFg = PastelDarkTextPrimary,
    toastAccent = PastelBabyBlue,
    modalBg = PastelDarkCard,
    sheetBg = PastelDarkCard,
    navBarBg = Color(0xF51B162B),
    navBarBorder = PastelDarkBorderStrong,
    navActiveFg = PastelSoftLavender,
    navActiveIndicator = Color(0xFF372D57),
    navInactiveFg = PastelDarkTextSecondary,
    chartAxisColor = Color(0xFF8C81B0),
    chartGridColor = Color(0xFF342B50),
    chartLabelColor = PastelDarkTextSecondary,
    chartPrimary = PastelSoftLavender,
    chartSecondary = PastelSoftMint,
    chartTertiary = PastelBabyBlue,
    chartQuaternary = PastelSoftPink,
    chartAlert = PastelWarmPeach,
    chartNeutral = Color(0xFFAFA4D1),
    shiftPagiBg = Color(0xFF154436),
    shiftPagiOnBg = Color(0xFFC5F4E2),
    shiftPagiAccent = PastelSoftMint,
    shiftSoreBg = Color(0xFF593518),
    shiftSoreOnBg = Color(0xFFFFE5D6),
    shiftSoreAccent = PastelWarmPeach,
    shiftMalamBg = Color(0xFF2E2363),
    shiftMalamOnBg = Color(0xFFEAE3FF),
    shiftMalamAccent = PastelSoftLavender,
    shiftOffBg = Color(0xFF333A4F),
    shiftOffOnBg = Color(0xFFE2E8F0),
    shiftOffAccent = Color(0xFF94A3B8),
    shiftOutsideBg = Color(0xFF191428),
    shiftOutsideOnBg = PastelDarkTextMuted,
    shiftOutsideSundayFg = PastelSoftPink,
    shiftOutsideHolidayFg = PastelSoftPink,
    holidayAccent = PastelSoftPink,
    otSolidBg = PastelWarmPeach,
    onOtSolid = PastelLightTextPrimary,
    goldAccent = PastelWarmPeach,
    goldTextOnCard = PastelWarmPeach,
    goldTextOnPill = PastelLightTextPrimary,
    goldPillBg = PastelWarmPeach,
    headerGradientStart = Color(0xFF221C35),
    headerGradientEnd = Color(0xFF2E264B),
  )

private fun buildObsidianDarkTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.OBSIDIAN_YELLOW_GLASS,
    isDark = true,
    prefersGlassSurface = true,
    cardCornerDp = 20,
    smallCornerDp = 14,
    mainCanvasBg = ObsidianBgPrimary,
    secondaryCanvasBg = ObsidianBgSecondary,
    canvasGradient = listOf(ObsidianBgPrimary, ObsidianBgSecondary, Color(0xFF0A0A0A)),
    cardBg = Color(0xC2141414),
    cardElevatedBg = Color(0xD41B1B1B),
    cardInnerBg = Color(0xB81E1E1E),
    accentCardBg = Color(0xCC1E1A0C),
    glassSurfaceBg = Color(0xBA141414),
    glassElevatedBg = Color(0xD11B1B1B),
    glassBorderTop = Color.White.copy(alpha = 0.24f),
    glassBorderBottom = ObsidianYellowPrimary.copy(alpha = 0.28f),
    borderSubtle = Color(0x28FFFFFF),
    borderStrong = ObsidianYellowPrimary.copy(alpha = 0.42f),
    focusRing = ObsidianYellowPrimary,
    dividerColor = Color(0x24FFFFFF),
    specularHighlight = Color.White.copy(alpha = 0.11f),
    shadowColor = Color.Black.copy(alpha = 0.72f),
    heroGradient = listOf(Color(0xEB101010), Color(0xEB1A170A), Color(0xEB161616)),
    onHeroPrimary = ObsidianTextPrimary,
    onHeroSecondary = ObsidianTextSecondary,
    heroBadgeBg = ObsidianYellowPrimary,
    heroBadgeFg = ObsidianInkOnYellow,
    textPrimary = ObsidianTextPrimary,
    textSecondary = ObsidianTextSecondary,
    textMuted = ObsidianTextMuted,
    accentPrimary = ObsidianYellowPrimary,
    accentSecondary = ObsidianYellowHighlight,
    accentHighlightBg = Color(0xFF2B2408),
    onAccentHighlight = ObsidianYellowHighlight,
    inputBg = Color(0xE0141414),
    inputBorder = Color(0x38FFFFFF),
    inputFocusedBorder = ObsidianYellowPrimary,
    inputText = ObsidianTextPrimary,
    inputLabel = ObsidianTextSecondary,
    inputPlaceholder = ObsidianTextMuted,
    inputCursor = ObsidianYellowPrimary,
    buttonPrimaryBg = ObsidianYellowPrimary,
    buttonPrimaryFg = ObsidianInkOnYellow,
    buttonSecondaryBg = Color(0xFF1F1F1F),
    buttonSecondaryFg = ObsidianTextPrimary,
    buttonSecondaryBorder = Color(0x3DFFFFFF),
    buttonDisabledBg = Color(0xFF1A1A1A),
    buttonDisabledFg = ObsidianTextDisabled,
    chipBg = Color(0xD91A1A1A),
    chipFg = ObsidianTextSecondary,
    chipBorder = Color(0x2FFFFFFF),
    chipSelectedBg = ObsidianYellowPrimary,
    chipSelectedFg = ObsidianInkOnYellow,
    chipSelectedBorder = ObsidianYellowHighlight,
    switchCheckedThumb = ObsidianInkOnYellow,
    switchCheckedTrack = ObsidianYellowPrimary,
    switchUncheckedThumb = ObsidianTextSecondary,
    switchUncheckedTrack = ObsidianBgSurface,
    switchUncheckedBorder = Color(0x52FFFFFF),
    infoBg = Color(0xFF0E2333),
    infoBorder = ObsidianStatusInfo,
    infoFg = Color(0xFF8CE0FF),
    infoSolidBg = ObsidianStatusInfo,
    onInfoSolid = ObsidianInkOnYellow,
    successBg = Color(0xFF0C2A1B),
    successBorder = ObsidianStatusSuccess,
    successFg = Color(0xFF69F0AE),
    successSolidBg = ObsidianStatusSuccess,
    onSuccessSolid = ObsidianInkOnYellow,
    warningBg = Color(0xFF2D2207),
    warningBorder = ObsidianStatusWarning,
    warningFg = Color(0xFFFFE57F),
    warningSolidBg = ObsidianStatusWarning,
    onWarningSolid = ObsidianInkOnYellow,
    dangerBg = Color(0xFF330F17),
    dangerBorder = ObsidianStatusError,
    dangerFg = Color(0xFFFF8A9D),
    dangerSolidBg = ObsidianStatusError,
    onDangerSolid = Color.White,
    toastBg = Color(0xF5161616),
    toastBorder = ObsidianYellowPrimary,
    toastFg = ObsidianTextPrimary,
    toastAccent = ObsidianYellowPrimary,
    modalBg = Color(0xF5141414),
    sheetBg = Color(0xF5141414),
    navBarBg = Color(0xEB101010),
    navBarBorder = Color(0x33FFD700),
    navActiveFg = ObsidianYellowPrimary,
    navActiveIndicator = Color(0x30FFD700),
    navInactiveFg = ObsidianTextSecondary,
    chartAxisColor = ObsidianTextMuted,
    chartGridColor = Color(0x22FFFFFF),
    chartLabelColor = ObsidianTextSecondary,
    chartPrimary = ObsidianYellowPrimary,
    chartSecondary = ObsidianStatusSuccess,
    chartTertiary = ObsidianStatusInfo,
    chartQuaternary = ObsidianYellowHighlight,
    chartAlert = ObsidianStatusError,
    chartNeutral = ObsidianTextMuted,
    shiftPagiBg = Color(0xFF0F3D29),
    shiftPagiOnBg = Color(0xFF86F9C0),
    shiftPagiAccent = ObsidianStatusSuccess,
    shiftSoreBg = Color(0xFF4A3706),
    shiftSoreOnBg = Color(0xFFFFEB8A),
    shiftSoreAccent = ObsidianYellowPrimary,
    shiftMalamBg = Color(0xFF113554),
    shiftMalamOnBg = Color(0xFF9BE3FF),
    shiftMalamAccent = ObsidianStatusInfo,
    shiftOffBg = Color(0xFF2B2F36),
    shiftOffOnBg = Color(0xFFE2E8F0),
    shiftOffAccent = Color(0xFF8A97A6),
    shiftOutsideBg = Color(0xFF101010),
    shiftOutsideOnBg = ObsidianTextMuted,
    shiftOutsideSundayFg = Color(0xFFFF8A9D),
    shiftOutsideHolidayFg = Color(0xFFFF8A9D),
    holidayAccent = ObsidianStatusError,
    otSolidBg = ObsidianYellowSecondary,
    onOtSolid = ObsidianInkOnYellow,
    goldAccent = ObsidianYellowPrimary,
    goldTextOnCard = ObsidianYellowHighlight,
    goldTextOnPill = ObsidianInkOnYellow,
    goldPillBg = ObsidianYellowPrimary,
    headerGradientStart = ObsidianBgPrimary,
    headerGradientEnd = Color(0xFF1D1808),
  )

private fun buildObsidianLightTokens(): AppThemeTokens =
  AppThemeTokens(
    themeId = AppThemeId.OBSIDIAN_YELLOW_GLASS,
    isDark = false,
    prefersGlassSurface = true,
    cardCornerDp = 20,
    smallCornerDp = 14,
    mainCanvasBg = ObsidianLightBgPrimary,
    secondaryCanvasBg = ObsidianLightBgSecondary,
    canvasGradient = listOf(ObsidianLightBgPrimary, ObsidianLightBgSecondary, Color(0xFFFAF3DC)),
    cardBg = Color(0xEBFFFFFF),
    cardElevatedBg = Color(0xF5FFFFFF),
    cardInnerBg = ObsidianLightElevated,
    accentCardBg = Color(0xFFFFF8DF),
    glassSurfaceBg = Color(0xEBFFFFFF),
    glassElevatedBg = Color(0xF5FFFFFF),
    glassBorderTop = Color.White,
    glassBorderBottom = ObsidianLightBorderStrong,
    borderSubtle = ObsidianLightBorder,
    borderStrong = ObsidianLightBorderStrong,
    focusRing = ObsidianLightAccentPrimary,
    dividerColor = ObsidianLightBorder,
    specularHighlight = Color.White.copy(alpha = 0.72f),
    shadowColor = ObsidianInkOnYellow.copy(alpha = 0.12f),
    heroGradient = listOf(Color(0xFF141414), Color(0xFF211C0A)),
    onHeroPrimary = Color.White,
    onHeroSecondary = Color(0xFFE2E8F0),
    heroBadgeBg = ObsidianYellowPrimary,
    heroBadgeFg = ObsidianInkOnYellow,
    textPrimary = ObsidianLightTextPrimary,
    textSecondary = ObsidianLightTextSecondary,
    textMuted = ObsidianLightTextMuted,
    accentPrimary = ObsidianLightAccentPrimary,
    accentSecondary = Color(0xFF0E7490),
    accentHighlightBg = Color(0xFFFFF3C4),
    onAccentHighlight = ObsidianLightTextPrimary,
    inputBg = Color(0xFAFFFFFF),
    inputBorder = ObsidianLightBorderStrong,
    inputFocusedBorder = ObsidianLightAccentPrimary,
    inputText = ObsidianLightTextPrimary,
    inputLabel = ObsidianLightTextSecondary,
    inputPlaceholder = ObsidianLightTextMuted,
    inputCursor = ObsidianLightAccentPrimary,
    buttonPrimaryBg = ObsidianYellowPrimary,
    buttonPrimaryFg = ObsidianInkOnYellow,
    buttonSecondaryBg = ObsidianLightBgSecondary,
    buttonSecondaryFg = ObsidianLightTextPrimary,
    buttonSecondaryBorder = ObsidianLightBorderStrong,
    buttonDisabledBg = Color(0xFFE7E2D3),
    buttonDisabledFg = Color(0xFF5D5A50),
    chipBg = ObsidianLightBgSecondary,
    chipFg = ObsidianLightTextPrimary,
    chipBorder = ObsidianLightBorder,
    chipSelectedBg = ObsidianYellowPrimary,
    chipSelectedFg = ObsidianInkOnYellow,
    chipSelectedBorder = ObsidianLightAccentPrimary,
    switchCheckedThumb = ObsidianInkOnYellow,
    switchCheckedTrack = ObsidianYellowPrimary,
    switchUncheckedThumb = ObsidianLightTextSecondary,
    switchUncheckedTrack = ObsidianLightBgSecondary,
    switchUncheckedBorder = ObsidianLightBorderStrong,
    infoBg = Color(0xFFE0F4FE),
    infoBorder = Color(0xFF38BDF8),
    infoFg = Color(0xFF075985),
    infoSolidBg = Color(0xFF0284C7),
    onInfoSolid = Color.White,
    successBg = Color(0xFFDCFCE7),
    successBorder = Color(0xFF4ADE80),
    successFg = Color(0xFF166534),
    successSolidBg = Color(0xFF15803D),
    onSuccessSolid = Color.White,
    warningBg = Color(0xFFFEF3C7),
    warningBorder = ObsidianLightAccentGold,
    warningFg = Color(0xFF78350F),
    warningSolidBg = ObsidianYellowSecondary,
    onWarningSolid = ObsidianInkOnYellow,
    dangerBg = Color(0xFFFEE2E2),
    dangerBorder = Color(0xFFF87171),
    dangerFg = Color(0xFF991B1B),
    dangerSolidBg = Color(0xFFDC2626),
    onDangerSolid = Color.White,
    toastBg = Color(0xFF141414),
    toastBorder = ObsidianYellowPrimary,
    toastFg = Color.White,
    toastAccent = ObsidianYellowPrimary,
    modalBg = ObsidianLightCard,
    sheetBg = ObsidianLightCard,
    navBarBg = Color(0xF7FFFFFF),
    navBarBorder = ObsidianLightBorderStrong,
    navActiveFg = ObsidianLightAccentPrimary,
    navActiveIndicator = Color(0xFFFFF3C4),
    navInactiveFg = ObsidianLightTextSecondary,
    chartAxisColor = ObsidianLightTextMuted,
    chartGridColor = ObsidianLightBorder,
    chartLabelColor = ObsidianLightTextSecondary,
    chartPrimary = ObsidianLightAccentPrimary,
    chartSecondary = Color(0xFF15803D),
    chartTertiary = Color(0xFF0284C7),
    chartQuaternary = ObsidianLightAccentGold,
    chartAlert = Color(0xFFDC2626),
    chartNeutral = ObsidianLightTextMuted,
    shiftPagiBg = Color(0xFFDCFCE7),
    shiftPagiOnBg = Color(0xFF166534),
    shiftPagiAccent = Color(0xFF15803D),
    shiftSoreBg = Color(0xFFFEF3C7),
    shiftSoreOnBg = Color(0xFF78350F),
    shiftSoreAccent = ObsidianLightAccentPrimary,
    shiftMalamBg = Color(0xFFE0F2FE),
    shiftMalamOnBg = Color(0xFF075985),
    shiftMalamAccent = Color(0xFF0284C7),
    shiftOffBg = Color(0xFFEDE9DC),
    shiftOffOnBg = ObsidianLightTextPrimary,
    shiftOffAccent = ObsidianLightTextMuted,
    shiftOutsideBg = ObsidianLightBgSecondary,
    shiftOutsideOnBg = ObsidianLightTextSecondary,
    shiftOutsideSundayFg = Color(0xFF991B1B),
    shiftOutsideHolidayFg = Color(0xFF991B1B),
    holidayAccent = Color(0xFFDC2626),
    otSolidBg = ObsidianYellowSecondary,
    onOtSolid = ObsidianInkOnYellow,
    goldAccent = ObsidianLightAccentPrimary,
    goldTextOnCard = ObsidianLightAccentPrimary,
    goldTextOnPill = ObsidianInkOnYellow,
    goldPillBg = ObsidianYellowPrimary,
    headerGradientStart = Color(0xFF141414),
    headerGradientEnd = Color(0xFF28220D),
  )

fun themeIdSwatches(themeId: AppThemeId): List<Color> =
  when (themeId) {
    AppThemeId.DEFAULT -> listOf(SlateNavyPrimary, DarkPrimary, DarkSecondary)
    AppThemeId.IOS_AURORA -> listOf(AuroraSkyBlue, AuroraPeriwinkle, AuroraSoftViolet, AuroraPeach)
    AppThemeId.INDUSTRIAL_COMMAND -> listOf(IndustrialDarkBgPrimary, IndustrialDarkElevated, IndustrialCommandOrange, IndustrialSafetyAmber)
    AppThemeId.PASTEL_DREAM -> listOf(PastelSoftLavender, PastelBabyBlue, PastelSoftPink, PastelWarmPeach)
    AppThemeId.OBSIDIAN_YELLOW_GLASS -> listOf(ObsidianBgPrimary, ObsidianBgSurface, ObsidianYellowPrimary, ObsidianYellowHighlight)
  }

fun themeSwatchColors(preset: AppThemePreset): List<Color> =
  when (preset) {
    AppThemePreset.INDUSTRIAL_COMMAND -> themeIdSwatches(AppThemeId.INDUSTRIAL_COMMAND)
    AppThemePreset.PASTEL_DREAM -> themeIdSwatches(AppThemeId.PASTEL_DREAM)
    AppThemePreset.OBSIDIAN_YELLOW_GLASS -> themeIdSwatches(AppThemeId.OBSIDIAN_YELLOW_GLASS)
    else -> themeIdSwatches(AppThemeId.DEFAULT)
  }

@Composable
fun ShiftKaryaTheme(
  themeMode: ThemePreferenceMode = ThemePreferenceMode.AUTO_SYSTEM,
  themePreset: AppThemePreset = AppThemePreset.DEFAULT,
  textScale: TextScaleOption = TextScaleOption.MEDIUM,
  liquidGlassEnabled: Boolean = false,
  iosAuroraEnabled: Boolean = false,
  liquidGlassTransparencyLevels: LiquidGlassTransparencyLevels = LiquidGlassTransparencyLevels(),
  content: @Composable () -> Unit,
) {
  val darkTheme =
    when (themeMode) {
      ThemePreferenceMode.LIGHT -> false
      ThemePreferenceMode.DARK -> true
      ThemePreferenceMode.AUTO_SYSTEM, ThemePreferenceMode.AUTO_TIME ->
        androidx.compose.foundation.isSystemInDarkTheme()
    }
  val themeId = AppThemeId.resolve(themePreset, iosAuroraEnabled)
  val activeGlassLevel = liquidGlassTransparencyLevels.levelFor(themePreset, iosAuroraEnabled)
  val tokens =
    remember(themeId, darkTheme, liquidGlassEnabled, activeGlassLevel) {
      buildThemeTokens(
        themeId = themeId,
        isDark = darkTheme,
        liquidGlassEnabled = liquidGlassEnabled,
        glassTransparencyLevel = activeGlassLevel,
      )
    }
  val colorScheme = remember(tokens) { tokens.toColorScheme() }
  val shiftPalette = remember(tokens) { tokens.toShiftPalette() }
  val auroraPalette = remember(tokens) { tokens.toAuroraPalette() }
  val fontFamily =
    if (themeId == AppThemeId.OBSIDIAN_YELLOW_GLASS) InterFontFamily else PlusJakartaSansFamily
  val scaledTypography = shiftTypography(textScale.scaleFactor, fontFamily)

  CompositionLocalProvider(
    LocalThemeTokens provides tokens,
    LocalAppThemeId provides themeId,
    LocalShiftColors provides shiftPalette,
    LocalLiquidGlassEnabled provides (tokens.prefersGlassSurface || liquidGlassEnabled),
    LocalIsDarkTheme provides darkTheme,
    LocalIosAuroraEnabled provides (themeId == AppThemeId.IOS_AURORA),
    LocalAuroraPalette provides auroraPalette,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = scaledTypography,
      content = content,
    )
  }
}

@Composable
fun ModernDarkBackdrop(
  modifier: Modifier = Modifier,
  showTopWaves: Boolean = true,
) {
  val tokens = LocalThemeTokens.current
  val themeId = LocalAppThemeId.current
  val isDark = tokens.isDark

  // Single 120Hz-smooth GPU-light infinite animation clock per screen backdrop
  val backdropTransition = rememberInfiniteTransition(label = "theme_backdrop_motion")
  val driftPhase by
    backdropTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 12_000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "backdrop_drift",
    )
  val sweepPhase by
    backdropTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 9_000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "backdrop_sweep",
    )
  val shimmerBoost = if (tokens.prefersGlassSurface) 1.12f + (tokens.glassTransparency * 0.22f) else 1f
  val orbBlurModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && tokens.prefersGlassSurface) {
      Modifier.fillMaxSize().blur(26.dp)
    } else {
      Modifier.fillMaxSize()
    }

  when (themeId) {
    AppThemeId.IOS_AURORA -> {
      androidx.compose.foundation.layout.Box(
        modifier = modifier.background(Brush.verticalGradient(tokens.canvasGradient))
      ) {
        Canvas(modifier = orbBlurModifier) {
          val w = size.width
          val h = size.height
          val glowScale = (if (isDark) 1f else 0.78f) * shimmerBoost
          val angle = sweepPhase * (2f * PI.toFloat())
          val dx1 = cos(angle) * w * 0.06f
          val dy1 = sin(angle) * h * 0.03f
          val dx2 = sin(angle) * w * 0.05f
          val dy2 = cos(angle) * h * 0.035f

          val c1 = Offset(w * 0.84f + dx1, h * 0.11f + dy1)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    AuroraSkyBlue.copy(alpha = 0.34f * glowScale),
                    AuroraCyan.copy(alpha = 0.18f * glowScale),
                    Color.Transparent,
                  ),
                center = c1,
                radius = w * (0.76f + driftPhase * 0.06f),
              ),
            center = c1,
            radius = w * (0.76f + driftPhase * 0.06f),
          )
          val c2 = Offset(w * 0.14f - dx2, h * 0.28f + dy2)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    AuroraPeriwinkle.copy(alpha = 0.30f * glowScale),
                    AuroraLavender.copy(alpha = 0.16f * glowScale),
                    Color.Transparent,
                  ),
                center = c2,
                radius = w * (0.74f + (1f - driftPhase) * 0.05f),
              ),
            center = c2,
            radius = w * (0.74f + (1f - driftPhase) * 0.05f),
          )
          val c3 = Offset(w * 0.76f + dx2 * 0.8f, h * 0.54f - dy1)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    AuroraSoftViolet.copy(alpha = 0.28f * glowScale),
                    AuroraPeach.copy(alpha = 0.18f * glowScale),
                    Color.Transparent,
                  ),
                center = c3,
                radius = w * 0.72f,
              ),
            center = c3,
            radius = w * 0.72f,
          )
          val c4 = Offset(w * 0.24f - dx1 * 0.6f, h * 0.82f + dy2)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    AuroraCyan.copy(alpha = 0.24f * glowScale),
                    AuroraSkyBlue.copy(alpha = 0.14f * glowScale),
                    Color.Transparent,
                  ),
                center = c4,
                radius = w * 0.68f,
              ),
            center = c4,
            radius = w * 0.68f,
          )
          if (showTopWaves) {
            val waveH = minOf(h * 0.32f, 250.dp.toPx())
            val waveShift = (driftPhase - 0.5f) * waveH * 0.22f
            val ribbon =
              Path().apply {
                moveTo(-w * 0.05f, waveH * 0.72f + waveShift)
                cubicTo(
                  w * 0.32f,
                  waveH * 0.18f - waveShift,
                  w * 0.68f,
                  waveH * 0.90f + waveShift,
                  w * 1.06f,
                  waveH * 0.28f - waveShift * 0.6f,
                )
                lineTo(w * 1.06f, waveH * 0.52f - waveShift * 0.5f)
                cubicTo(
                  w * 0.66f,
                  waveH * 1.06f + waveShift,
                  w * 0.30f,
                  waveH * 0.44f - waveShift,
                  -w * 0.05f,
                  waveH * 0.94f + waveShift,
                )
                close()
              }
            drawPath(
              path = ribbon,
              brush =
                Brush.horizontalGradient(
                  listOf(
                    AuroraLavender.copy(alpha = 0.18f * glowScale),
                    AuroraSkyBlue.copy(alpha = 0.24f * glowScale),
                    AuroraPeach.copy(alpha = 0.16f * glowScale),
                  )
                ),
            )
            // Soft bokeh star glints
            val glintAlpha = (0.14f + 0.14f * driftPhase) * (if (isDark) 1f else 0.72f)
            drawCircle(Color.White.copy(alpha = glintAlpha), radius = 2.5.dp.toPx(), center = Offset(w * 0.22f, waveH * 0.26f + waveShift * 0.5f))
            drawCircle(AuroraCyan.copy(alpha = glintAlpha), radius = 2.dp.toPx(), center = Offset(w * 0.62f, waveH * 0.42f - waveShift * 0.4f))
            drawCircle(AuroraPeach.copy(alpha = glintAlpha), radius = 2.2.dp.toPx(), center = Offset(w * 0.86f, waveH * 0.20f + waveShift * 0.3f))
          }
        }
      }
    }

    AppThemeId.INDUSTRIAL_COMMAND -> {
      androidx.compose.foundation.layout.Box(
        modifier = modifier.background(Brush.verticalGradient(tokens.canvasGradient))
      ) {
        // Blurred tactical color depth orbs (always active for glass mode so Light & Dark show depth)
        Canvas(modifier = orbBlurModifier) {
          val w = size.width
          val h = size.height
          val pulseScale = 0.88f + 0.26f * driftPhase
          val lightBoost = if (tokens.prefersGlassSurface && !isDark) 2.2f else 1f
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    IndustrialCommandOrange.copy(alpha = (if (isDark) 0.18f else 0.11f * lightBoost) * pulseScale * shimmerBoost),
                    IndustrialSafetyAmber.copy(alpha = (if (isDark) 0.08f else 0.06f * lightBoost) * pulseScale),
                    Color.Transparent,
                  ),
                center = Offset(w * 0.86f, h * 0.12f),
                radius = w * 0.68f,
              ),
            center = Offset(w * 0.86f, h * 0.12f),
            radius = w * 0.68f,
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    IndustrialStatusInfo.copy(alpha = (if (isDark) 0.14f else 0.10f * lightBoost) * shimmerBoost),
                    Color.Transparent,
                  ),
                center = Offset(w * 0.16f, h * 0.52f),
                radius = w * 0.66f,
              ),
            center = Offset(w * 0.16f, h * 0.52f),
            radius = w * 0.66f,
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    IndustrialCommandOrange.copy(alpha = (if (isDark) 0.12f else 0.09f * lightBoost) * shimmerBoost),
                    Color.Transparent,
                  ),
                center = Offset(w * 0.82f, h * 0.84f),
                radius = w * 0.58f,
              ),
            center = Offset(w * 0.82f, h * 0.84f),
            radius = w * 0.58f,
          )
        }
        // Sharp telemetry grid & HUD radar sweep above blurred glow
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val gridStep = 32.dp.toPx()
          val lineColor = if (isDark) Color(0x18FFFFFF) else Color(0x1410151B)

          var x = 0f
          while (x <= w) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += gridStep
          }
          var y = 0f
          while (y <= h * 0.48f) {
            drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += gridStep
          }

          if (showTopWaves) {
            val scanRange = minOf(h * 0.46f, 360.dp.toPx())
            val scanY = sweepPhase * scanRange
            val scanAlpha = if (isDark) 0.12f * shimmerBoost else 0.09f * shimmerBoost
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      IndustrialCommandOrange.copy(alpha = scanAlpha * 0.45f),
                      IndustrialSafetyAmber.copy(alpha = scanAlpha),
                    ),
                  startY = (scanY - 48.dp.toPx()).coerceAtLeast(0f),
                  endY = scanY,
                ),
              topLeft = Offset(0f, (scanY - 48.dp.toPx()).coerceAtLeast(0f)),
              size = androidx.compose.ui.geometry.Size(w, minOf(48.dp.toPx(), scanY)),
            )
            drawLine(
              brush =
                Brush.horizontalGradient(
                  listOf(Color.Transparent, IndustrialCommandOrange.copy(alpha = if (isDark) 0.55f else 0.40f), Color.Transparent)
                ),
              start = Offset(0f, scanY),
              end = Offset(w, scanY),
              strokeWidth = 1.2.dp.toPx(),
            )
            drawLine(
              brush =
                Brush.horizontalGradient(
                  listOf(Color.Transparent, IndustrialCommandOrange.copy(alpha = 0.48f), Color.Transparent)
                ),
              start = Offset(0f, minOf(h * 0.22f, 175.dp.toPx())),
              end = Offset(w, minOf(h * 0.14f, 115.dp.toPx())),
              strokeWidth = 1.4.dp.toPx(),
            )
          }
        }
      }
    }

    AppThemeId.PASTEL_DREAM -> {
      androidx.compose.foundation.layout.Box(
        modifier = modifier.background(Brush.verticalGradient(tokens.canvasGradient))
      ) {
        Canvas(modifier = orbBlurModifier) {
          val w = size.width
          val h = size.height
          val glowScale = (if (isDark) 0.44f else 0.72f) * shimmerBoost
          val angle = sweepPhase * (2f * PI.toFloat())
          val waveX = cos(angle) * w * 0.055f
          val waveY = sin(angle) * h * 0.03f

          val p1 = Offset(w * 0.16f + waveX, h * 0.12f + waveY)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(PastelSoftLavender.copy(alpha = 0.48f * glowScale), Color.Transparent),
                center = p1,
                radius = w * (0.74f + driftPhase * 0.05f),
              ),
            center = p1,
            radius = w * (0.74f + driftPhase * 0.05f),
          )
          val p2 = Offset(w * 0.88f - waveX, h * 0.24f + waveY * 0.8f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(PastelBabyBlue.copy(alpha = 0.46f * glowScale), Color.Transparent),
                center = p2,
                radius = w * 0.70f,
              ),
            center = p2,
            radius = w * 0.70f,
          )
          val pMid = Offset(w * 0.48f - waveY * 0.4f, h * 0.48f + waveX * 0.4f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(PastelSoftMint.copy(alpha = 0.36f * glowScale), Color.Transparent),
                center = pMid,
                radius = w * 0.66f,
              ),
            center = pMid,
            radius = w * 0.66f,
          )
          val p3 = Offset(w * 0.78f + waveY * 0.7f, h * 0.68f - waveX * 0.5f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(PastelSoftPink.copy(alpha = 0.40f * glowScale), Color.Transparent),
                center = p3,
                radius = w * 0.66f,
              ),
            center = p3,
            radius = w * 0.66f,
          )
          val p4 = Offset(w * 0.18f - waveY * 0.6f, h * 0.86f + waveX * 0.4f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(PastelWarmPeach.copy(alpha = 0.38f * glowScale), Color.Transparent),
                center = p4,
                radius = w * 0.64f,
              ),
            center = p4,
            radius = w * 0.64f,
          )
          if (showTopWaves) {
            val waveH = minOf(h * 0.28f, 220.dp.toPx())
            val pearlOffset = (driftPhase - 0.5f) * waveH * 0.18f
            val veil =
              Path().apply {
                moveTo(-w * 0.05f, waveH * 0.58f + pearlOffset)
                cubicTo(w * 0.35f, waveH * 0.18f - pearlOffset, w * 0.65f, waveH * 0.84f + pearlOffset, w * 1.05f, waveH * 0.38f)
                lineTo(w * 1.05f, waveH * 0.64f)
                cubicTo(w * 0.68f, waveH * 1.02f + pearlOffset, w * 0.32f, waveH * 0.38f - pearlOffset, -w * 0.05f, waveH * 0.80f + pearlOffset)
                close()
              }
            drawPath(
              path = veil,
              brush =
                Brush.horizontalGradient(
                  listOf(
                    PastelSoftLavender.copy(alpha = 0.28f * glowScale),
                    PastelBabyBlue.copy(alpha = 0.30f * glowScale),
                    PastelSoftPink.copy(alpha = 0.26f * glowScale),
                    PastelSoftMint.copy(alpha = 0.24f * glowScale),
                  )
                ),
            )
            // Soft twinkling 4-point pastel sparkles
            val starAlpha = (0.30f + 0.35f * driftPhase) * (if (isDark) 0.85f else 0.78f)
            val starCenters = listOf(
              Offset(w * 0.24f, waveH * 0.34f + pearlOffset * 0.4f),
              Offset(w * 0.72f, waveH * 0.24f - pearlOffset * 0.5f),
              Offset(w * 0.50f, waveH * 0.72f + pearlOffset * 0.3f),
            )
            starCenters.forEach { pt ->
              val arm = 5.dp.toPx()
              drawLine(Color.White.copy(alpha = starAlpha), Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
              drawLine(Color.White.copy(alpha = starAlpha), Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            }
          }
        }
      }
    }

    AppThemeId.OBSIDIAN_YELLOW_GLASS -> {
      androidx.compose.foundation.layout.Box(
        modifier = modifier.background(Brush.verticalGradient(tokens.canvasGradient))
      ) {
        Canvas(modifier = orbBlurModifier) {
          val w = size.width
          val h = size.height
          val glowScale = (if (isDark) 1f else 0.78f) * shimmerBoost
          val angle = sweepPhase * (2f * PI.toFloat())
          val dx = cos(angle) * w * 0.045f
          val dy = sin(angle) * h * 0.028f

          // Top-right golden ambient halo
          val g1 = Offset(w * 0.86f + dx, h * 0.11f + dy)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    ObsidianYellowPrimary.copy(alpha = (if (isDark) 0.22f else 0.26f) * glowScale),
                    ObsidianYellowSecondary.copy(alpha = (if (isDark) 0.09f else 0.14f) * glowScale),
                    Color.Transparent,
                  ),
                center = g1,
                radius = w * (0.72f + driftPhase * 0.05f),
              ),
            center = g1,
            radius = w * (0.72f + driftPhase * 0.05f),
          )
          // Mid-left warm obsidian amber glow
          val g2 = Offset(w * 0.16f - dx, h * 0.46f - dy * 0.7f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    ObsidianYellowSecondary.copy(alpha = (if (isDark) 0.16f else 0.22f) * glowScale),
                    ObsidianYellowHighlight.copy(alpha = (if (isDark) 0.06f else 0.10f) * glowScale),
                    Color.Transparent,
                  ),
                center = g2,
                radius = w * 0.68f,
              ),
            center = g2,
            radius = w * 0.68f,
          )
          // Subtle bottom-right golden bloom
          val g3 = Offset(w * 0.78f + dy * 0.5f, h * 0.84f - dx * 0.4f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    ObsidianYellowPrimary.copy(alpha = (if (isDark) 0.14f else 0.20f) * glowScale),
                    Color.Transparent,
                  ),
                center = g3,
                radius = w * 0.60f,
              ),
            center = g3,
            radius = w * 0.60f,
          )

          if (showTopWaves) {
            val waveH = minOf(h * 0.30f, 230.dp.toPx())
            val waveShift = (driftPhase - 0.5f) * waveH * 0.16f
            val goldenRibbon =
              Path().apply {
                moveTo(-w * 0.04f, waveH * 0.66f + waveShift)
                cubicTo(
                  w * 0.34f,
                  waveH * 0.26f - waveShift,
                  w * 0.70f,
                  waveH * 0.76f + waveShift,
                  w * 1.05f,
                  waveH * 0.32f - waveShift * 0.5f,
                )
                lineTo(w * 1.05f, waveH * 0.52f - waveShift * 0.4f)
                cubicTo(
                  w * 0.68f,
                  waveH * 0.94f + waveShift,
                  w * 0.32f,
                  waveH * 0.44f - waveShift,
                  -w * 0.04f,
                  waveH * 0.84f + waveShift,
                )
                close()
              }
            drawPath(
              path = goldenRibbon,
              brush =
                Brush.horizontalGradient(
                  listOf(
                    Color.Transparent,
                    ObsidianYellowPrimary.copy(alpha = 0.20f * glowScale),
                    ObsidianYellowHighlight.copy(alpha = 0.24f * glowScale),
                    Color.Transparent,
                  )
                ),
            )
            val crest =
              Path().apply {
                moveTo(-w * 0.02f, waveH * 0.66f + waveShift)
                cubicTo(
                  w * 0.34f,
                  waveH * 0.26f - waveShift,
                  w * 0.70f,
                  waveH * 0.76f + waveShift,
                  w * 1.02f,
                  waveH * 0.34f - waveShift * 0.5f,
                )
              }
            drawPath(
              path = crest,
              brush =
                Brush.horizontalGradient(
                  listOf(
                    Color.Transparent,
                    ObsidianYellowPrimary.copy(alpha = if (isDark) 0.55f else 0.38f),
                    ObsidianYellowHighlight.copy(alpha = if (isDark) 0.65f else 0.42f),
                    Color.Transparent,
                  )
                ),
              style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
            // Soft golden bokeh sparks
            val sparkAlpha = (0.18f + 0.16f * driftPhase) * (if (isDark) 1f else 0.72f)
            drawCircle(ObsidianYellowHighlight.copy(alpha = sparkAlpha), radius = 2.2.dp.toPx(), center = Offset(w * 0.28f, waveH * 0.30f + waveShift * 0.4f))
            drawCircle(ObsidianYellowPrimary.copy(alpha = sparkAlpha), radius = 2.6.dp.toPx(), center = Offset(w * 0.76f, waveH * 0.22f - waveShift * 0.3f))
          }
        }
      }
    }

    AppThemeId.DEFAULT -> {
      androidx.compose.foundation.layout.Box(
        modifier = modifier.background(Brush.verticalGradient(tokens.canvasGradient))
      ) {
        if (showTopWaves || tokens.prefersGlassSurface) {
          Canvas(modifier = orbBlurModifier) {
            val w = size.width
            val h = size.height
            val waveH = minOf(h * 0.34f, 280.dp.toPx())
            val emerald = if (isDark) DarkPrimary else Color(0xFF10B981)
            val cyan = if (isDark) DarkSecondary else Color(0xFF06B6D4)
            val waveOffset = if (tokens.prefersGlassSurface) (driftPhase - 0.5f) * waveH * 0.14f else 0f
            val glassBoost = if (tokens.prefersGlassSurface) shimmerBoost else 1f
            val lightOrbFactor = if (tokens.prefersGlassSurface && !isDark) 2.2f else 1f

            drawCircle(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      cyan.copy(alpha = (if (isDark) 0.18f else 0.10f * lightOrbFactor) * glassBoost),
                      emerald.copy(alpha = (if (isDark) 0.12f else 0.06f * lightOrbFactor) * glassBoost),
                      Color.Transparent,
                    ),
                  center = Offset(w * 0.86f, waveH * 0.24f + waveOffset * 0.5f),
                  radius = w * (0.68f + (if (tokens.prefersGlassSurface) driftPhase * 0.04f else 0f)),
                ),
              center = Offset(w * 0.86f, waveH * 0.24f + waveOffset * 0.5f),
              radius = w * (0.68f + (if (tokens.prefersGlassSurface) driftPhase * 0.04f else 0f)),
            )

            // Mid & lower ambient orbs when Liquid Glass is active so middle/bottom cards stay visibly frosted in Light & Dark
            if (tokens.prefersGlassSurface) {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        emerald.copy(alpha = (if (isDark) 0.14f else 0.16f) * glassBoost),
                        cyan.copy(alpha = (if (isDark) 0.07f else 0.08f) * glassBoost),
                        Color.Transparent,
                      ),
                    center = Offset(w * 0.16f, h * 0.48f - waveOffset * 0.4f),
                    radius = w * 0.72f,
                  ),
                center = Offset(w * 0.16f, h * 0.48f - waveOffset * 0.4f),
                radius = w * 0.72f,
              )
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        cyan.copy(alpha = (if (isDark) 0.13f else 0.15f) * glassBoost),
                        Color.Transparent,
                      ),
                    center = Offset(w * 0.84f, h * 0.82f + waveOffset * 0.35f),
                    radius = w * 0.66f,
                  ),
                center = Offset(w * 0.84f, h * 0.82f + waveOffset * 0.35f),
                radius = w * 0.66f,
              )
            }

            if (showTopWaves) {
              val ribbonPath =
                Path().apply {
                  moveTo(w * 0.12f, waveH * 0.90f + waveOffset)
                  cubicTo(w * 0.45f, waveH * 0.46f - waveOffset, w * 0.72f, waveH * 0.40f + waveOffset * 0.5f, w * 1.05f, waveH * 0.25f)
                  lineTo(w * 1.05f, waveH * 0.54f)
                  cubicTo(w * 0.74f, waveH * 0.52f + waveOffset * 0.5f, w * 0.50f, waveH * 0.66f - waveOffset, w * 0.22f, waveH * 0.95f + waveOffset)
                  close()
                }
              drawPath(
                path = ribbonPath,
                brush =
                  Brush.horizontalGradient(
                    colors =
                      listOf(
                        Color.Transparent,
                        emerald.copy(alpha = (if (isDark) 0.24f else 0.12f) * glassBoost),
                        cyan.copy(alpha = (if (isDark) 0.30f else 0.16f) * glassBoost),
                      ),
                    startX = w * 0.12f,
                    endX = w,
                  ),
              )

              val crestPath =
                Path().apply {
                  moveTo(w * 0.18f, waveH * 0.90f + waveOffset)
                  cubicTo(w * 0.46f, waveH * 0.48f - waveOffset, w * 0.74f, waveH * 0.41f + waveOffset * 0.5f, w * 1.02f, waveH * 0.28f)
                }
              drawPath(
                path = crestPath,
                brush =
                  Brush.horizontalGradient(
                    colors =
                      listOf(
                        Color.Transparent,
                        emerald.copy(alpha = (if (isDark) 0.65f else 0.30f) * glassBoost),
                        cyan.copy(alpha = (if (isDark) 0.80f else 0.36f) * glassBoost),
                      ),
                    startX = w * 0.18f,
                    endX = w,
                  ),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }
        }
      }
    }
  }
}
