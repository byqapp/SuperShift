package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.model.AppThemePreset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class AppThemeId {
  DEFAULT,
  IOS_AURORA,
  INDUSTRIAL_COMMAND,
  PASTEL_DREAM,
  OBSIDIAN_YELLOW_GLASS;

  companion object {
    fun resolve(preset: AppThemePreset, iosAuroraEnabled: Boolean): AppThemeId =
      when {
        iosAuroraEnabled -> IOS_AURORA
        preset == AppThemePreset.INDUSTRIAL_COMMAND -> INDUSTRIAL_COMMAND
        preset == AppThemePreset.PASTEL_DREAM -> PASTEL_DREAM
        preset == AppThemePreset.OBSIDIAN_YELLOW_GLASS -> OBSIDIAN_YELLOW_GLASS
        else -> DEFAULT
      }
  }
}

@Immutable
data class ContrastAuditEntry(
  val name: String,
  val foreground: Color,
  val background: Color,
  val ratio: Double,
  val requiredRatio: Double,
) {
  val passed: Boolean
    get() = ratio + 1e-6 >= requiredRatio
}

@Immutable
data class ThemeContrastAuditReport(
  val themeId: AppThemeId,
  val isDark: Boolean,
  val entries: List<ContrastAuditEntry>,
) {
  val failures: List<ContrastAuditEntry>
    get() = entries.filter { !it.passed }

  val allPassed: Boolean
    get() = failures.isEmpty()

  val minimumRatio: Double
    get() = entries.minOfOrNull { it.ratio } ?: 0.0
}

object ContrastProtection {
  const val WCAG_NORMAL_TEXT = 4.5
  const val WCAG_LARGE_OR_UI = 3.0

  private fun srgbToLinear(channel: Float): Double {
    val c = channel.coerceIn(0f, 1f).toDouble()
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
  }

  fun relativeLuminance(color: Color): Double {
    val r = srgbToLinear(color.red)
    val g = srgbToLinear(color.green)
    val b = srgbToLinear(color.blue)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
  }

  fun compositeOver(foreground: Color, background: Color): Color {
    val fgA = foreground.alpha.coerceIn(0f, 1f)
    val bgA = background.alpha.coerceIn(0f, 1f)
    if (fgA >= 0.999f && bgA >= 0.999f) {
      return Color(foreground.red, foreground.green, foreground.blue, 1f)
    }
    val outA = fgA + bgA * (1f - fgA)
    if (outA <= 0.0001f) return Color.Transparent
    val r = (foreground.red * fgA + background.red * bgA * (1f - fgA)) / outA
    val g = (foreground.green * fgA + background.green * bgA * (1f - fgA)) / outA
    val b = (foreground.blue * fgA + background.blue * bgA * (1f - fgA)) / outA
    return Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f), outA.coerceIn(0f, 1f))
  }

  fun resolveEffectiveBackground(background: Color, canvasBg: Color?): Color {
    if (background.alpha >= 0.999f || canvasBg == null) {
      return if (background.alpha >= 0.999f) background else compositeOver(background, Color(0xFF10151B))
    }
    val opaqueCanvas =
      if (canvasBg.alpha >= 0.999f) canvasBg else compositeOver(canvasBg, Color(0xFF10151B))
    return compositeOver(background, opaqueCanvas)
  }

  fun contrastRatio(
    foreground: Color,
    background: Color,
    canvasBg: Color? = null,
  ): Double {
    val effBg = resolveEffectiveBackground(background, canvasBg)
    val effFg = compositeOver(foreground, effBg)
    val l1 = relativeLuminance(effFg)
    val l2 = relativeLuminance(effBg)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
  }

  fun worstCaseContrastRatio(
    foreground: Color,
    gradientStops: List<Color>,
    canvasBg: Color? = null,
  ): Double {
    if (gradientStops.isEmpty()) return 21.0
    val samples = buildList {
      gradientStops.forEachIndexed { idx, stop ->
        add(stop)
        if (idx + 1 < gradientStops.size) {
          add(lerp(stop, gradientStops[idx + 1], 0.5f))
        }
      }
    }
    return samples.minOf { stop -> contrastRatio(foreground, stop, canvasBg) }
  }

  fun pickBestForeground(
    surface: Color,
    darkCandidate: Color = Color(0xFF0F172A),
    lightCandidate: Color = Color.White,
    minRatio: Double = WCAG_NORMAL_TEXT,
    canvasBg: Color? = null,
  ): Color {
    val darkRatio = contrastRatio(darkCandidate, surface, canvasBg)
    val lightRatio = contrastRatio(lightCandidate, surface, canvasBg)
    val chosen = if (lightRatio > darkRatio) lightCandidate else darkCandidate
    val chosenRatio = max(darkRatio, lightRatio)
    if (chosenRatio >= minRatio) return chosen
    val fallback = if (lightRatio > darkRatio) Color.White else Color(0xFF05070A)
    return if (contrastRatio(fallback, surface, canvasBg) > chosenRatio) fallback else chosen
  }

  fun bestOnGradient(
    gradientStops: List<Color>,
    darkCandidate: Color = Color(0xFF0F172A),
    lightCandidate: Color = Color.White,
    minRatio: Double = WCAG_NORMAL_TEXT,
    canvasBg: Color? = null,
  ): Color {
    if (gradientStops.isEmpty()) return lightCandidate
    val darkWorst = worstCaseContrastRatio(darkCandidate, gradientStops, canvasBg)
    val lightWorst = worstCaseContrastRatio(lightCandidate, gradientStops, canvasBg)
    val chosen = if (lightWorst >= darkWorst) lightCandidate else darkCandidate
    val chosenWorst = max(darkWorst, lightWorst)
    if (chosenWorst >= minRatio) return chosen
    val fallback = if (lightWorst >= darkWorst) Color.White else Color(0xFF05070A)
    return if (worstCaseContrastRatio(fallback, gradientStops, canvasBg) > chosenWorst) fallback else chosen
  }

  /**
   * Adjusts [preferred] toward light or dark ink while preserving original hue as much as possible
   * until [minRatio] is strictly met over [background] (and [secondaryBg] if supplied).
   */
  fun ensureTextContrast(
    preferred: Color,
    background: Color,
    minRatio: Double = WCAG_NORMAL_TEXT,
    canvasBg: Color? = null,
    secondaryBg: Color? = null,
    fallbackDark: Color = Color(0xFF0B0F14),
    fallbackLight: Color = Color(0xFFF8FAFC),
  ): Color {
    fun currentMinRatio(candidate: Color): Double {
      val r1 = contrastRatio(candidate, background, canvasBg)
      return if (secondaryBg == null) r1 else min(r1, contrastRatio(candidate, secondaryBg, canvasBg))
    }

    val opaquePreferred = if (preferred.alpha < 0.99f) preferred.copy(alpha = 1f) else preferred
    if (currentMinRatio(opaquePreferred) >= minRatio) return opaquePreferred

    val effBg = resolveEffectiveBackground(background, canvasBg)
    val bgLum = relativeLuminance(effBg)
    val lightTarget =
      if (currentMinRatio(fallbackLight) >= minRatio) fallbackLight else Color.White
    val darkTarget =
      if (currentMinRatio(fallbackDark) >= minRatio) fallbackDark else Color(0xFF05070A)

    val primaryTarget =
      if (currentMinRatio(lightTarget) >= currentMinRatio(darkTarget) && bgLum < 0.35) lightTarget
      else if (bgLum >= 0.35 && currentMinRatio(darkTarget) >= minRatio) darkTarget
      else if (currentMinRatio(lightTarget) >= currentMinRatio(darkTarget)) lightTarget
      else darkTarget

    var lo = 0f
    var hi = 1f
    var best = primaryTarget
    repeat(20) {
      val mid = (lo + hi) * 0.5f
      val candidate = lerp(opaquePreferred, primaryTarget, mid)
      if (currentMinRatio(candidate) >= minRatio) {
        best = candidate
        hi = mid
      } else {
        lo = mid
      }
    }
    return if (currentMinRatio(best) >= minRatio) best else primaryTarget
  }

  fun ensureLargeOrUiContrast(
    preferred: Color,
    background: Color,
    minRatio: Double = WCAG_LARGE_OR_UI,
    canvasBg: Color? = null,
    secondaryBg: Color? = null,
  ): Color =
    ensureTextContrast(
      preferred = preferred,
      background = background,
      minRatio = minRatio,
      canvasBg = canvasBg,
      secondaryBg = secondaryBg,
    )

  fun ensureOnGradientContrast(
    preferred: Color,
    gradientStops: List<Color>,
    minRatio: Double = WCAG_NORMAL_TEXT,
    canvasBg: Color? = null,
  ): Color {
    if (gradientStops.isEmpty()) return preferred
    val opaquePreferred = if (preferred.alpha < 0.99f) preferred.copy(alpha = 1f) else preferred
    if (worstCaseContrastRatio(opaquePreferred, gradientStops, canvasBg) >= minRatio) {
      return opaquePreferred
    }
    val bestInk = bestOnGradient(gradientStops, minRatio = minRatio, canvasBg = canvasBg)
    var lo = 0f
    var hi = 1f
    var best = bestInk
    repeat(20) {
      val mid = (lo + hi) * 0.5f
      val candidate = lerp(opaquePreferred, bestInk, mid)
      if (worstCaseContrastRatio(candidate, gradientStops, canvasBg) >= minRatio) {
        best = candidate
        hi = mid
      } else {
        lo = mid
      }
    }
    return best
  }

  fun ensureGlassMinOpacity(surface: Color, minAlpha: Float = 0.90f): Color {
    if (surface.alpha >= minAlpha) return surface
    val quantizedMin = kotlin.math.ceil(minAlpha.coerceIn(0f, 1f) * 255f) / 255f
    return surface.copy(alpha = quantizedMin.coerceIn(0f, 1f))
  }
}

@Immutable
data class AppThemeTokens(
  val themeId: AppThemeId,
  val isDark: Boolean,
  val prefersGlassSurface: Boolean,
  val glassTransparency: Float = 0.45f,
  val cardCornerDp: Int,
  val smallCornerDp: Int,
  val mainCanvasBg: Color,
  val secondaryCanvasBg: Color,
  val canvasGradient: List<Color>,
  val cardBg: Color,
  val cardElevatedBg: Color,
  val cardInnerBg: Color,
  val accentCardBg: Color,
  val glassSurfaceBg: Color,
  val glassElevatedBg: Color,
  val glassBorderTop: Color,
  val glassBorderBottom: Color,
  val borderSubtle: Color,
  val borderStrong: Color,
  val focusRing: Color,
  val dividerColor: Color,
  val specularHighlight: Color,
  val shadowColor: Color,
  val heroGradient: List<Color>,
  val onHeroPrimary: Color,
  val onHeroSecondary: Color,
  val heroBadgeBg: Color,
  val heroBadgeFg: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val accentPrimary: Color,
  val accentSecondary: Color,
  val accentHighlightBg: Color,
  val onAccentHighlight: Color,
  val inputBg: Color,
  val inputBorder: Color,
  val inputFocusedBorder: Color,
  val inputText: Color,
  val inputLabel: Color,
  val inputPlaceholder: Color,
  val inputCursor: Color,
  val buttonPrimaryBg: Color,
  val buttonPrimaryFg: Color,
  val buttonSecondaryBg: Color,
  val buttonSecondaryFg: Color,
  val buttonSecondaryBorder: Color,
  val buttonDisabledBg: Color,
  val buttonDisabledFg: Color,
  val chipBg: Color,
  val chipFg: Color,
  val chipBorder: Color,
  val chipSelectedBg: Color,
  val chipSelectedFg: Color,
  val chipSelectedBorder: Color,
  val switchCheckedThumb: Color,
  val switchCheckedTrack: Color,
  val switchUncheckedThumb: Color,
  val switchUncheckedTrack: Color,
  val switchUncheckedBorder: Color,
  val infoBg: Color,
  val infoBorder: Color,
  val infoFg: Color,
  val infoSolidBg: Color,
  val onInfoSolid: Color,
  val successBg: Color,
  val successBorder: Color,
  val successFg: Color,
  val successSolidBg: Color,
  val onSuccessSolid: Color,
  val warningBg: Color,
  val warningBorder: Color,
  val warningFg: Color,
  val warningSolidBg: Color,
  val onWarningSolid: Color,
  val dangerBg: Color,
  val dangerBorder: Color,
  val dangerFg: Color,
  val dangerSolidBg: Color,
  val onDangerSolid: Color,
  val toastBg: Color,
  val toastBorder: Color,
  val toastFg: Color,
  val toastAccent: Color,
  val modalBg: Color,
  val sheetBg: Color,
  val navBarBg: Color,
  val navBarBorder: Color,
  val navActiveFg: Color,
  val navActiveIndicator: Color,
  val navInactiveFg: Color,
  val chartAxisColor: Color,
  val chartGridColor: Color,
  val chartLabelColor: Color,
  val chartPrimary: Color,
  val chartSecondary: Color,
  val chartTertiary: Color,
  val chartQuaternary: Color,
  val chartAlert: Color,
  val chartNeutral: Color,
  val shiftPagiBg: Color,
  val shiftPagiOnBg: Color,
  val shiftPagiAccent: Color,
  val shiftSoreBg: Color,
  val shiftSoreOnBg: Color,
  val shiftSoreAccent: Color,
  val shiftMalamBg: Color,
  val shiftMalamOnBg: Color,
  val shiftMalamAccent: Color,
  val shiftOffBg: Color,
  val shiftOffOnBg: Color,
  val shiftOffAccent: Color,
  val shiftOutsideBg: Color,
  val shiftOutsideOnBg: Color,
  val shiftOutsideSundayFg: Color,
  val shiftOutsideHolidayFg: Color,
  val holidayAccent: Color,
  val otSolidBg: Color,
  val onOtSolid: Color,
  val goldAccent: Color,
  val goldTextOnCard: Color,
  val goldTextOnPill: Color,
  val goldPillBg: Color,
  val headerGradientStart: Color,
  val headerGradientEnd: Color,
)

fun validateAndProtectTokens(raw: AppThemeTokens): AppThemeTokens {
  val canvas = raw.mainCanvasBg
  val minSurfaceFloor =
    when {
      raw.themeId == AppThemeId.PASTEL_DREAM && raw.glassTransparency <= 0.10f -> 0.78f
      raw.themeId == AppThemeId.PASTEL_DREAM -> 0.36f
      raw.prefersGlassSurface -> 0.30f
      else -> 0f
    }
  val minElevatedFloor =
    when {
      raw.themeId == AppThemeId.PASTEL_DREAM && raw.glassTransparency <= 0.10f -> 0.84f
      raw.themeId == AppThemeId.PASTEL_DREAM -> 0.44f
      raw.prefersGlassSurface -> 0.38f
      else -> 0f
    }
  val safeGlassSurface =
    if (minSurfaceFloor > 0f) {
      ContrastProtection.ensureGlassMinOpacity(raw.glassSurfaceBg, minSurfaceFloor)
    } else {
      raw.glassSurfaceBg
    }
  val safeGlassElevated =
    if (minElevatedFloor > 0f) {
      ContrastProtection.ensureGlassMinOpacity(raw.glassElevatedBg, minElevatedFloor)
    } else {
      raw.glassElevatedBg
    }

  val safeTextPrimary =
    ContrastProtection.ensureTextContrast(
      preferred = raw.textPrimary,
      background = raw.cardBg,
      secondaryBg = raw.cardInnerBg,
      canvasBg = canvas,
    )
  val safeTextSecondary =
    ContrastProtection.ensureTextContrast(
      preferred = raw.textSecondary,
      background = raw.cardBg,
      secondaryBg = raw.cardInnerBg,
      canvasBg = canvas,
    )
  val safeTextMuted =
    ContrastProtection.ensureTextContrast(
      preferred = raw.textMuted,
      background = raw.cardBg,
      secondaryBg = raw.cardInnerBg,
      canvasBg = canvas,
    )
  val safeAccentPrimary =
    ContrastProtection.ensureTextContrast(
      preferred = raw.accentPrimary,
      background = raw.cardBg,
      secondaryBg = raw.cardInnerBg,
      canvasBg = canvas,
    )
  val safeAccentSecondary =
    ContrastProtection.ensureTextContrast(
      preferred = raw.accentSecondary,
      background = raw.cardBg,
      secondaryBg = raw.cardInnerBg,
      canvasBg = canvas,
    )
  val safeOnAccentHighlight =
    ContrastProtection.pickBestForeground(
      surface = raw.accentHighlightBg,
      darkCandidate = Color(0xFF10151B),
      lightCandidate = Color.White,
      canvasBg = raw.cardBg,
    )

  val safeOnHeroPrimary =
    ContrastProtection.ensureOnGradientContrast(
      preferred = raw.onHeroPrimary,
      gradientStops = raw.heroGradient,
      canvasBg = canvas,
    )
  val safeOnHeroSecondary =
    ContrastProtection.ensureOnGradientContrast(
      preferred = raw.onHeroSecondary,
      gradientStops = raw.heroGradient,
      canvasBg = canvas,
    )
  val safeHeroBadgeFg =
    ContrastProtection.ensureTextContrast(
      preferred = raw.heroBadgeFg,
      background = raw.heroBadgeBg,
      canvasBg = raw.heroGradient.firstOrNull() ?: canvas,
    )

  val safeInputText =
    ContrastProtection.ensureTextContrast(
      preferred = raw.inputText,
      background = raw.inputBg,
      canvasBg = raw.cardBg,
    )
  val safeInputLabel =
    ContrastProtection.ensureTextContrast(
      preferred = raw.inputLabel,
      background = raw.inputBg,
      canvasBg = raw.cardBg,
    )
  val safeInputPlaceholder =
    ContrastProtection.ensureTextContrast(
      preferred = raw.inputPlaceholder,
      background = raw.inputBg,
      canvasBg = raw.cardBg,
    )
  val safeInputFocusedBorder =
    ContrastProtection.ensureLargeOrUiContrast(
      preferred = raw.inputFocusedBorder,
      background = raw.cardBg,
      canvasBg = canvas,
    )
  val safeFocusRing =
    ContrastProtection.ensureLargeOrUiContrast(
      preferred = raw.focusRing,
      background = raw.cardBg,
      canvasBg = canvas,
    )

  val safeBtnPrimaryFg =
    ContrastProtection.pickBestForeground(
      surface = raw.buttonPrimaryBg,
      darkCandidate = Color(0xFF10151B),
      lightCandidate = Color.White,
      canvasBg = raw.cardBg,
    )
  val safeBtnSecondaryFg =
    ContrastProtection.ensureTextContrast(
      preferred = raw.buttonSecondaryFg,
      background = raw.buttonSecondaryBg,
      canvasBg = raw.cardBg,
    )
  val safeBtnDisabledFg =
    ContrastProtection.ensureLargeOrUiContrast(
      preferred = raw.buttonDisabledFg,
      background = raw.buttonDisabledBg,
      minRatio = ContrastProtection.WCAG_LARGE_OR_UI,
      canvasBg = raw.cardBg,
    )

  val safeChipFg =
    ContrastProtection.ensureTextContrast(
      preferred = raw.chipFg,
      background = raw.chipBg,
      canvasBg = raw.cardBg,
    )
  val safeChipSelectedFg =
    ContrastProtection.ensureTextContrast(
      preferred = raw.chipSelectedFg,
      background = raw.chipSelectedBg,
      canvasBg = raw.cardBg,
    )
  val safeSwitchCheckedThumb =
    ContrastProtection.pickBestForeground(
      surface = raw.switchCheckedTrack,
      darkCandidate = Color(0xFF10151B),
      lightCandidate = Color.White,
      minRatio = ContrastProtection.WCAG_LARGE_OR_UI,
      canvasBg = raw.cardBg,
    )

  val safeInfoFg =
    ContrastProtection.ensureTextContrast(raw.infoFg, raw.infoBg, canvasBg = raw.cardBg)
  val safeSuccessFg =
    ContrastProtection.ensureTextContrast(raw.successFg, raw.successBg, canvasBg = raw.cardBg)
  val safeWarningFg =
    ContrastProtection.ensureTextContrast(raw.warningFg, raw.warningBg, canvasBg = raw.cardBg)
  val safeDangerFg =
    ContrastProtection.ensureTextContrast(raw.dangerFg, raw.dangerBg, canvasBg = raw.cardBg)

  val safeOnInfoSolid =
    ContrastProtection.pickBestForeground(raw.infoSolidBg, Color(0xFF10151B), Color.White, canvasBg = raw.cardBg)
  val safeOnSuccessSolid =
    ContrastProtection.pickBestForeground(raw.successSolidBg, Color(0xFF10151B), Color.White, canvasBg = raw.cardBg)
  val safeOnWarningSolid =
    ContrastProtection.pickBestForeground(raw.warningSolidBg, Color(0xFF10151B), Color.White, canvasBg = raw.cardBg)
  val safeOnDangerSolid =
    ContrastProtection.pickBestForeground(raw.dangerSolidBg, Color(0xFF10151B), Color.White, canvasBg = raw.cardBg)

  val safeToastFg =
    ContrastProtection.ensureTextContrast(raw.toastFg, raw.toastBg, canvasBg = canvas)
  val safeToastAccent =
    ContrastProtection.ensureLargeOrUiContrast(raw.toastAccent, raw.toastBg, canvasBg = canvas)

  val safeNavActive =
    ContrastProtection.ensureTextContrast(raw.navActiveFg, raw.navBarBg, canvasBg = canvas)
  val safeNavInactive =
    ContrastProtection.ensureTextContrast(raw.navInactiveFg, raw.navBarBg, canvasBg = canvas)

  val safeChartLabel =
    ContrastProtection.ensureTextContrast(raw.chartLabelColor, raw.cardBg, canvasBg = canvas)
  val safeChartAxis =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartAxisColor, raw.cardBg, canvasBg = canvas)
  val safeChartPrimary =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartPrimary, raw.cardBg, canvasBg = canvas)
  val safeChartSecondary =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartSecondary, raw.cardBg, canvasBg = canvas)
  val safeChartTertiary =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartTertiary, raw.cardBg, canvasBg = canvas)
  val safeChartQuaternary =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartQuaternary, raw.cardBg, canvasBg = canvas)
  val safeChartAlert =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartAlert, raw.cardBg, canvasBg = canvas)
  val safeChartNeutral =
    ContrastProtection.ensureLargeOrUiContrast(raw.chartNeutral, raw.cardBg, canvasBg = canvas)

  val safePagiOn =
    ContrastProtection.ensureTextContrast(raw.shiftPagiOnBg, raw.shiftPagiBg, canvasBg = raw.cardBg)
  val safeSoreOn =
    ContrastProtection.ensureTextContrast(raw.shiftSoreOnBg, raw.shiftSoreBg, canvasBg = raw.cardBg)
  val safeMalamOn =
    ContrastProtection.ensureTextContrast(raw.shiftMalamOnBg, raw.shiftMalamBg, canvasBg = raw.cardBg)
  val safeOffOn =
    ContrastProtection.ensureTextContrast(raw.shiftOffOnBg, raw.shiftOffBg, canvasBg = raw.cardBg)
  val safeOutsideOn =
    ContrastProtection.ensureTextContrast(raw.shiftOutsideOnBg, raw.shiftOutsideBg, canvasBg = raw.cardBg)
  val safeOutsideSunday =
    ContrastProtection.ensureTextContrast(raw.shiftOutsideSundayFg, raw.shiftOutsideBg, canvasBg = raw.cardBg)
  val safeOutsideHoliday =
    ContrastProtection.ensureTextContrast(raw.shiftOutsideHolidayFg, raw.shiftOutsideBg, canvasBg = raw.cardBg)
  val safeHolidayAccent =
    ContrastProtection.ensureLargeOrUiContrast(raw.holidayAccent, raw.cardBg, canvasBg = canvas)
  val safeOnOtSolid =
    ContrastProtection.pickBestForeground(raw.otSolidBg, Color(0xFF10151B), Color.White, canvasBg = raw.cardBg)

  val safeGoldTextOnCard =
    ContrastProtection.ensureTextContrast(raw.goldTextOnCard, raw.cardBg, secondaryBg = raw.cardInnerBg, canvasBg = canvas)
  val safeGoldTextOnPill =
    ContrastProtection.ensureTextContrast(raw.goldTextOnPill, raw.goldPillBg, canvasBg = raw.cardBg)

  return raw.copy(
    glassSurfaceBg = safeGlassSurface,
    glassElevatedBg = safeGlassElevated,
    textPrimary = safeTextPrimary,
    textSecondary = safeTextSecondary,
    textMuted = safeTextMuted,
    accentPrimary = safeAccentPrimary,
    accentSecondary = safeAccentSecondary,
    onAccentHighlight = safeOnAccentHighlight,
    onHeroPrimary = safeOnHeroPrimary,
    onHeroSecondary = safeOnHeroSecondary,
    heroBadgeFg = safeHeroBadgeFg,
    inputText = safeInputText,
    inputLabel = safeInputLabel,
    inputPlaceholder = safeInputPlaceholder,
    inputFocusedBorder = safeInputFocusedBorder,
    focusRing = safeFocusRing,
    buttonPrimaryFg = safeBtnPrimaryFg,
    buttonSecondaryFg = safeBtnSecondaryFg,
    buttonDisabledFg = safeBtnDisabledFg,
    chipFg = safeChipFg,
    chipSelectedFg = safeChipSelectedFg,
    switchCheckedThumb = safeSwitchCheckedThumb,
    infoFg = safeInfoFg,
    successFg = safeSuccessFg,
    warningFg = safeWarningFg,
    dangerFg = safeDangerFg,
    onInfoSolid = safeOnInfoSolid,
    onSuccessSolid = safeOnSuccessSolid,
    onWarningSolid = safeOnWarningSolid,
    onDangerSolid = safeOnDangerSolid,
    toastFg = safeToastFg,
    toastAccent = safeToastAccent,
    navActiveFg = safeNavActive,
    navInactiveFg = safeNavInactive,
    chartLabelColor = safeChartLabel,
    chartAxisColor = safeChartAxis,
    chartPrimary = safeChartPrimary,
    chartSecondary = safeChartSecondary,
    chartTertiary = safeChartTertiary,
    chartQuaternary = safeChartQuaternary,
    chartAlert = safeChartAlert,
    chartNeutral = safeChartNeutral,
    shiftPagiOnBg = safePagiOn,
    shiftSoreOnBg = safeSoreOn,
    shiftMalamOnBg = safeMalamOn,
    shiftOffOnBg = safeOffOn,
    shiftOutsideOnBg = safeOutsideOn,
    shiftOutsideSundayFg = safeOutsideSunday,
    shiftOutsideHolidayFg = safeOutsideHoliday,
    holidayAccent = safeHolidayAccent,
    onOtSolid = safeOnOtSolid,
    goldTextOnCard = safeGoldTextOnCard,
    goldTextOnPill = safeGoldTextOnPill,
  )
}

fun auditThemeTokens(tokens: AppThemeTokens): ThemeContrastAuditReport {
  val c = tokens.mainCanvasBg
  val entries = buildList {
    fun addText(name: String, fg: Color, bg: Color, canvas: Color? = c) {
      add(
        ContrastAuditEntry(
          name = name,
          foreground = fg,
          background = bg,
          ratio = ContrastProtection.contrastRatio(fg, bg, canvas),
          requiredRatio = ContrastProtection.WCAG_NORMAL_TEXT,
        )
      )
    }
    fun addUi(name: String, fg: Color, bg: Color, canvas: Color? = c) {
      add(
        ContrastAuditEntry(
          name = name,
          foreground = fg,
          background = bg,
          ratio = ContrastProtection.contrastRatio(fg, bg, canvas),
          requiredRatio = ContrastProtection.WCAG_LARGE_OR_UI,
        )
      )
    }
    fun addHeroText(name: String, fg: Color) {
      add(
        ContrastAuditEntry(
          name = name,
          foreground = fg,
          background = tokens.heroGradient.first(),
          ratio = ContrastProtection.worstCaseContrastRatio(fg, tokens.heroGradient, c),
          requiredRatio = ContrastProtection.WCAG_NORMAL_TEXT,
        )
      )
    }

    addText("textPrimary_on_card", tokens.textPrimary, tokens.cardBg)
    addText("textSecondary_on_card", tokens.textSecondary, tokens.cardBg)
    addText("textMuted_on_card", tokens.textMuted, tokens.cardBg)
    addText("textPrimary_on_inner", tokens.textPrimary, tokens.cardInnerBg)
    addText("textSecondary_on_inner", tokens.textSecondary, tokens.cardInnerBg)
    addText("textMuted_on_inner", tokens.textMuted, tokens.cardInnerBg)
    addText("textPrimary_on_glass", tokens.textPrimary, tokens.glassSurfaceBg)
    addText("textSecondary_on_glass", tokens.textSecondary, tokens.glassSurfaceBg)
    addText("textPrimary_on_modal", tokens.textPrimary, tokens.modalBg)
    addText("accentPrimary_on_card", tokens.accentPrimary, tokens.cardBg)
    addText("accentSecondary_on_card", tokens.accentSecondary, tokens.cardBg)
    addHeroText("onHeroPrimary_on_hero", tokens.onHeroPrimary)
    addHeroText("onHeroSecondary_on_hero", tokens.onHeroSecondary)
    addText("heroBadgeFg_on_badge", tokens.heroBadgeFg, tokens.heroBadgeBg, tokens.heroGradient.first())
    addText("inputText_on_inputBg", tokens.inputText, tokens.inputBg, tokens.cardBg)
    addText("inputLabel_on_inputBg", tokens.inputLabel, tokens.inputBg, tokens.cardBg)
    addText("inputPlaceholder_on_inputBg", tokens.inputPlaceholder, tokens.inputBg, tokens.cardBg)
    addText("buttonPrimaryFg_on_bg", tokens.buttonPrimaryFg, tokens.buttonPrimaryBg, tokens.cardBg)
    addText("buttonSecondaryFg_on_bg", tokens.buttonSecondaryFg, tokens.buttonSecondaryBg, tokens.cardBg)
    addUi("buttonDisabledFg_on_bg", tokens.buttonDisabledFg, tokens.buttonDisabledBg, tokens.cardBg)
    addText("chipFg_on_chipBg", tokens.chipFg, tokens.chipBg, tokens.cardBg)
    addText("chipSelectedFg_on_selectedBg", tokens.chipSelectedFg, tokens.chipSelectedBg, tokens.cardBg)
    addUi("switchThumb_on_track", tokens.switchCheckedThumb, tokens.switchCheckedTrack, tokens.cardBg)
    addText("infoFg_on_infoBg", tokens.infoFg, tokens.infoBg, tokens.cardBg)
    addText("successFg_on_successBg", tokens.successFg, tokens.successBg, tokens.cardBg)
    addText("warningFg_on_warningBg", tokens.warningFg, tokens.warningBg, tokens.cardBg)
    addText("dangerFg_on_dangerBg", tokens.dangerFg, tokens.dangerBg, tokens.cardBg)
    addText("onInfoSolid_on_infoSolid", tokens.onInfoSolid, tokens.infoSolidBg, tokens.cardBg)
    addText("onSuccessSolid_on_successSolid", tokens.onSuccessSolid, tokens.successSolidBg, tokens.cardBg)
    addText("onWarningSolid_on_warningSolid", tokens.onWarningSolid, tokens.warningSolidBg, tokens.cardBg)
    addText("onDangerSolid_on_dangerSolid", tokens.onDangerSolid, tokens.dangerSolidBg, tokens.cardBg)
    addText("toastFg_on_toastBg", tokens.toastFg, tokens.toastBg)
    addUi("toastAccent_on_toastBg", tokens.toastAccent, tokens.toastBg)
    addText("navActiveFg_on_navBar", tokens.navActiveFg, tokens.navBarBg)
    addText("navInactiveFg_on_navBar", tokens.navInactiveFg, tokens.navBarBg)
    addText("chartLabel_on_card", tokens.chartLabelColor, tokens.cardBg)
    addUi("chartAxis_on_card", tokens.chartAxisColor, tokens.cardBg)
    addUi("chartPrimary_on_card", tokens.chartPrimary, tokens.cardBg)
    addUi("chartSecondary_on_card", tokens.chartSecondary, tokens.cardBg)
    addUi("chartTertiary_on_card", tokens.chartTertiary, tokens.cardBg)
    addUi("chartAlert_on_card", tokens.chartAlert, tokens.cardBg)
    addText("shiftPagiOnBg_on_bg", tokens.shiftPagiOnBg, tokens.shiftPagiBg, tokens.cardBg)
    addText("shiftSoreOnBg_on_bg", tokens.shiftSoreOnBg, tokens.shiftSoreBg, tokens.cardBg)
    addText("shiftMalamOnBg_on_bg", tokens.shiftMalamOnBg, tokens.shiftMalamBg, tokens.cardBg)
    addText("shiftOffOnBg_on_bg", tokens.shiftOffOnBg, tokens.shiftOffBg, tokens.cardBg)
    addText("shiftOutsideOnBg_on_bg", tokens.shiftOutsideOnBg, tokens.shiftOutsideBg, tokens.cardBg)
    addText("onOtSolid_on_otSolid", tokens.onOtSolid, tokens.otSolidBg, tokens.cardBg)
    addText("goldTextOnCard_on_card", tokens.goldTextOnCard, tokens.cardBg)
    addText("goldTextOnPill_on_pill", tokens.goldTextOnPill, tokens.goldPillBg, tokens.cardBg)
  }
  return ThemeContrastAuditReport(
    themeId = tokens.themeId,
    isDark = tokens.isDark,
    entries = entries,
  )
}

val LocalAppThemeId = staticCompositionLocalOf { AppThemeId.DEFAULT }
val LocalThemeTokens = staticCompositionLocalOf { buildThemeTokens(AppThemeId.DEFAULT, isDark = true) }
