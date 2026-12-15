package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemePreset
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.IndustrialCommandOrange
import com.example.ui.theme.IndustrialDarkInk
import com.example.ui.theme.IndustrialSafetyAmber
import com.example.ui.theme.ObsidianInkOnYellow
import com.example.ui.theme.ObsidianYellowHighlight
import com.example.ui.theme.ObsidianYellowPrimary
import com.example.ui.theme.ObsidianYellowSecondary
import com.example.ui.theme.PastelBabyBlue
import com.example.ui.theme.PastelLightTextPrimary
import com.example.ui.theme.PastelSoftLavender
import com.example.ui.theme.PastelSoftMint
import com.example.ui.theme.PastelSoftPink
import com.example.ui.theme.PastelWarmPeach
import com.example.ui.theme.auditThemeTokens
import com.example.ui.theme.buildThemeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastProtectionTest {

  @Test
  fun wcagContrastMath_computesExpectedBlackWhiteAndCompositeRatios() {
    assertEquals(0.0, ContrastProtection.relativeLuminance(Color.Black), 1e-4)
    assertEquals(1.0, ContrastProtection.relativeLuminance(Color.White), 1e-4)
    assertEquals(21.0, ContrastProtection.contrastRatio(Color.Black, Color.White), 0.05)
    assertEquals(21.0, ContrastProtection.contrastRatio(Color.White, Color.Black), 0.05)
    assertEquals(1.0, ContrastProtection.contrastRatio(Color.Gray, Color.Gray), 0.01)

    // Semi-transparent white glass over dark canvas composited properly
    val darkGlass = Color.White.copy(alpha = 0.80f)
    val darkCanvas = Color(0xFF10151B)
    val effBg = ContrastProtection.resolveEffectiveBackground(darkGlass, darkCanvas)
    assertTrue(ContrastProtection.relativeLuminance(effBg) > 0.5)
    val chosen = ContrastProtection.pickBestForeground(darkGlass, canvasBg = darkCanvas)
    assertTrue(ContrastProtection.contrastRatio(chosen, darkGlass, darkCanvas) >= 4.5)
  }

  @Test
  fun pastelAndIndustrialSurfaces_rejectWhiteInkAndEnforceDarkInk() {
    val pastelAccents =
      listOf(
        PastelSoftLavender,
        PastelBabyBlue,
        PastelSoftPink,
        PastelWarmPeach,
        PastelSoftMint,
      )
    pastelAccents.forEach { surface ->
      val whiteRatio = ContrastProtection.contrastRatio(Color.White, surface)
      assertTrue("White text should fail WCAG 4.5:1 on pastel $surface (was $whiteRatio)", whiteRatio < 4.5)
      val picked = ContrastProtection.pickBestForeground(surface, darkCandidate = PastelLightTextPrimary)
      val pickedRatio = ContrastProtection.contrastRatio(picked, surface)
      assertTrue("Picked ink $picked on $surface must meet 4.5:1 (was $pickedRatio)", pickedRatio >= 4.5)
      assertTrue("Dark ink expected on pastel $surface", ContrastProtection.relativeLuminance(picked) < 0.15)
    }

    val industrialAccents = listOf(IndustrialCommandOrange, IndustrialSafetyAmber)
    industrialAccents.forEach { surface ->
      val picked = ContrastProtection.pickBestForeground(surface, darkCandidate = IndustrialDarkInk)
      val pickedRatio = ContrastProtection.contrastRatio(picked, surface)
      assertTrue("Picked ink on industrial $surface must meet 4.5:1 (was $pickedRatio)", pickedRatio >= 4.5)
      assertTrue("Dark ink expected on industrial $surface", ContrastProtection.relativeLuminance(picked) < 0.15)
    }

    val obsidianAccents = listOf(ObsidianYellowPrimary, ObsidianYellowSecondary, ObsidianYellowHighlight)
    obsidianAccents.forEach { surface ->
      val picked = ContrastProtection.pickBestForeground(surface, darkCandidate = ObsidianInkOnYellow)
      val pickedRatio = ContrastProtection.contrastRatio(picked, surface)
      assertTrue("Picked ink on obsidian yellow $surface must meet 4.5:1 (was $pickedRatio)", pickedRatio >= 4.5)
      assertTrue("Dark ink expected on obsidian yellow $surface", ContrastProtection.relativeLuminance(picked) < 0.15)
    }
  }

  @Test
  fun pastelDreamGlass_maintainsMinimumOpacityFloors() {
    listOf(false, true).forEach { isDark ->
      listOf(false, true).forEach { liquidGlass ->
        val tokens =
          buildThemeTokens(
            themeId = AppThemeId.PASTEL_DREAM,
            isDark = isDark,
            liquidGlassEnabled = liquidGlass,
          )
        assertTrue(
          "Pastel glassSurfaceBg alpha (${tokens.glassSurfaceBg.alpha}) must maintain contrast floor >= 0.36f",
          tokens.glassSurfaceBg.alpha >= 0.36f,
        )
        assertTrue(
          "Pastel glassElevatedBg alpha (${tokens.glassElevatedBg.alpha}) must maintain contrast floor >= 0.44f",
          tokens.glassElevatedBg.alpha >= 0.44f,
        )
      }
    }
  }

  @Test
  fun allFourThemes_bothDarkAndLight_passFullWcagContrastAudit() {
    val failures = mutableListOf<String>()
    AppThemeId.entries.forEach { themeId ->
      listOf(false, true).forEach { isDark ->
        listOf(false, true).forEach { liquidGlass ->
          val tokens =
            buildThemeTokens(
              themeId = themeId,
              isDark = isDark,
              liquidGlassEnabled = liquidGlass,
            )
          val report = auditThemeTokens(tokens)
          assertTrue(
            "Audit must evaluate at least 40 pairs for $themeId (got ${report.entries.size})",
            report.entries.size >= 40,
          )
          if (!report.allPassed) {
            report.failures.forEach { entry ->
              failures +=
                "$themeId(isDark=$isDark,liquid=$liquidGlass).${entry.name}: " +
                  "ratio=${"%.2f".format(entry.ratio)} < required=${entry.requiredRatio}"
            }
          }
        }
      }
    }
    assertTrue("Contrast audit failures detected:\n${failures.joinToString("\n")}", failures.isEmpty())
  }

  @Test
  fun themePresetMapping_resolvesAllPresetsAndPreservesLegacyFallback() {
    assertEquals(AppThemeId.DEFAULT, AppThemeId.resolve(AppThemePreset.DEFAULT, iosAuroraEnabled = false))
    assertEquals(AppThemeId.IOS_AURORA, AppThemeId.resolve(AppThemePreset.DEFAULT, iosAuroraEnabled = true))
    assertEquals(
      AppThemeId.INDUSTRIAL_COMMAND,
      AppThemeId.resolve(AppThemePreset.INDUSTRIAL_COMMAND, iosAuroraEnabled = false),
    )
    assertEquals(
      AppThemeId.PASTEL_DREAM,
      AppThemeId.resolve(AppThemePreset.PASTEL_DREAM, iosAuroraEnabled = false),
    )
    assertEquals(
      AppThemeId.OBSIDIAN_YELLOW_GLASS,
      AppThemeId.resolve(AppThemePreset.OBSIDIAN_YELLOW_GLASS, iosAuroraEnabled = false),
    )
    assertEquals(AppThemePreset.DEFAULT, AppThemePreset.fromNameOrDefault("SILVER"))
    assertEquals(AppThemePreset.INDUSTRIAL_COMMAND, AppThemePreset.fromNameOrDefault("INDUSTRIAL_COMMAND"))
    assertEquals(AppThemePreset.PASTEL_DREAM, AppThemePreset.fromNameOrDefault("PASTEL_DREAM"))
    assertEquals(AppThemePreset.OBSIDIAN_YELLOW_GLASS, AppThemePreset.fromNameOrDefault("OBSIDIAN_YELLOW_GLASS"))
  }

  @Test
  fun allFourThemes_allTransparencyLevels_passWcagContrastAuditAndScaleOpacity() {
    val failures = mutableListOf<String>()
    val sweepLevels = listOf(0.0f, 0.20f, 0.45f, 0.65f, 0.85f, 1.0f)

    AppThemeId.entries.forEach { themeId ->
      listOf(false, true).forEach { isDark ->
        val frostedTokens =
          buildThemeTokens(
            themeId = themeId,
            isDark = isDark,
            liquidGlassEnabled = true,
            glassTransparencyLevel = 0.0f,
          )
        val crystalTokens =
          buildThemeTokens(
            themeId = themeId,
            isDark = isDark,
            liquidGlassEnabled = true,
            glassTransparencyLevel = 1.0f,
          )
        assertTrue(
          "$themeId(isDark=$isDark) crystal surface alpha (${crystalTokens.glassSurfaceBg.alpha}) must be < frosted (${frostedTokens.glassSurfaceBg.alpha})",
          crystalTokens.glassSurfaceBg.alpha < frostedTokens.glassSurfaceBg.alpha,
        )

        sweepLevels.forEach { level ->
          val tokens =
            buildThemeTokens(
              themeId = themeId,
              isDark = isDark,
              liquidGlassEnabled = true,
              glassTransparencyLevel = level,
            )
          val report = auditThemeTokens(tokens)
          if (!report.allPassed) {
            report.failures.forEach { entry ->
              failures +=
                "$themeId(isDark=$isDark,glassLevel=$level).${entry.name}: " +
                  "ratio=${"%.2f".format(entry.ratio)} < required=${entry.requiredRatio}"
            }
          }
        }
      }
    }
    assertTrue("Contrast failures under glass transparency sweep:\n${failures.joinToString("\n")}", failures.isEmpty())
  }
}
