package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.LiquidGlassTransparencyLevels
import com.example.data.model.ThemePreferenceMode
import com.example.ui.theme.ContrastProtection
import com.example.domain.IosAuroraAccessState
import com.example.ui.components.LucideIcons
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.theme.auditThemeTokens
import com.example.ui.theme.themeIdSwatches
import java.util.Locale
import kotlin.math.roundToInt

private enum class PreviewStudioPage(
  val tagKey: String,
  val labelId: String,
  val labelEn: String,
) {
  HOME("beranda", "Beranda", "Home"),
  CALENDAR("kalender", "Kalender", "Calendar"),
  REPORT("laporan", "Laporan", "Report"),
  STATS("statistik", "Statistik", "Stats"),
  SETTINGS("pengaturan", "Pengaturan", "Settings"),
  PROFILE("profil", "Profil", "Profile"),
}

@Composable
internal fun ThemePreviewStudioDialog(
  initialThemeId: AppThemeId,
  initialDarkMode: Boolean,
  iosAuroraLocked: Boolean,
  onDismiss: () -> Unit,
  onApply: (AppThemeId, ThemePreferenceMode) -> Unit,
  initialLiquidGlassEnabled: Boolean = false,
  initialGlassLevels: LiquidGlassTransparencyLevels = LiquidGlassTransparencyLevels(),
  onApplyGlassSettings: ((Boolean, LiquidGlassTransparencyLevels) -> Unit)? = null,
  premiumThemeAccessMap: Map<AppThemeId, IosAuroraAccessState> = emptyMap(),
  onUnlockPremiumTheme: ((AppThemeId, ThemePreferenceMode) -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val hostTokens = LocalThemeTokens.current

  var previewThemeId by remember(initialThemeId) { mutableStateOf(initialThemeId) }
  var previewDark by remember(initialDarkMode) { mutableStateOf(initialDarkMode) }
  var previewLiquidGlass by remember(initialLiquidGlassEnabled) { mutableStateOf(initialLiquidGlassEnabled) }
  var previewGlassLevels by remember(initialGlassLevels) { mutableStateOf(initialGlassLevels) }
  var selectedTabIdx by remember { mutableIntStateOf(0) }

  val previewPreset =
    when (previewThemeId) {
      AppThemeId.INDUSTRIAL_COMMAND -> AppThemePreset.INDUSTRIAL_COMMAND
      AppThemeId.PASTEL_DREAM -> AppThemePreset.PASTEL_DREAM
      AppThemeId.OBSIDIAN_YELLOW_GLASS -> AppThemePreset.OBSIDIAN_YELLOW_GLASS
      else -> AppThemePreset.DEFAULT
    }
  val previewGlassKey =
    LiquidGlassTransparencyLevels.keyFor(
      preset = previewPreset,
      iosAuroraEnabled = previewThemeId == AppThemeId.IOS_AURORA,
    )
  val currentPreviewGlassLevel = previewGlassLevels.levelForKey(previewGlassKey)
  val previewMode = if (previewDark) ThemePreferenceMode.DARK else ThemePreferenceMode.LIGHT

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(hostTokens.cardCornerDp.dp),
      color = hostTokens.modalBg,
      border = BorderStroke(1.dp, hostTokens.borderStrong),
      shadowElevation = 14.dp,
      modifier =
        Modifier.fillMaxWidth(0.95f)
          .widthIn(max = 560.dp)
          .heightIn(max = 760.dp)
          .testTag("theme_preview_studio_dialog"),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = LucideIcons.Palette,
            contentDescription = null,
            tint = hostTokens.accentPrimary,
            modifier = Modifier.size(22.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.settingsThemePreviewStudioTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = hostTokens.textPrimary,
            )
            Text(
              text = strings.settingsRefreshRate120HzNote,
              style = MaterialTheme.typography.bodySmall,
              color = hostTokens.textSecondary,
            )
          }
        }

        // Theme Selector Chips
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            AppThemeId.DEFAULT to "Default",
            AppThemeId.IOS_AURORA to "iOS Aurora",
            AppThemeId.INDUSTRIAL_COMMAND to "Industrial Command",
            AppThemeId.PASTEL_DREAM to "Pastel Dream",
            AppThemeId.OBSIDIAN_YELLOW_GLASS to "Obsidian Yellow",
          ).forEach { (id, label) ->
            val selected = previewThemeId == id
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (selected) hostTokens.chipSelectedBg else hostTokens.chipBg,
              border =
                BorderStroke(
                  1.dp,
                  if (selected) hostTokens.chipSelectedBorder else hostTokens.chipBorder,
                ),
              modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                  .clickable {
                    previewThemeId = id
                  }
                  .testTag("preview_select_${id.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(10.dp)
                      .clip(CircleShape)
                      .background(Brush.linearGradient(themeIdSwatches(id))),
                )
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) hostTokens.chipSelectedFg else hostTokens.chipFg,
                  maxLines = 1,
                )
              }
            }
          }
        }

        // Mode Switcher (Dark / Light)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            true to (if (isEn) "Dark Mode" else "Mode Gelap"),
            false to (if (isEn) "Light Mode" else "Mode Terang"),
          ).forEach { (isDarkChoice, label) ->
            val selected = previewDark == isDarkChoice
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (selected) hostTokens.chipSelectedBg else hostTokens.chipBg,
              border =
                BorderStroke(
                  1.dp,
                  if (selected) hostTokens.chipSelectedBorder else hostTokens.chipBorder,
                ),
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { previewDark = isDarkChoice }
                  .testTag(if (isDarkChoice) "preview_mode_dark" else "preview_mode_light"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = if (isDarkChoice) Icons.Default.DarkMode else Icons.Default.LightMode,
                  contentDescription = null,
                  tint = if (selected) hostTokens.chipSelectedFg else hostTokens.chipFg,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) hostTokens.chipSelectedFg else hostTokens.chipFg,
                  maxLines = 1,
                )
              }
            }
          }
        }

        // Liquid Glass & Transparency Controls for Currently Previewed Theme
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = hostTokens.cardInnerBg,
          border = BorderStroke(1.dp, hostTokens.borderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = LucideIcons.Sparkles,
                  contentDescription = null,
                  tint = hostTokens.accentPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "${strings.settingsLiquidGlassActiveLabel} • ${(currentPreviewGlassLevel * 100f).roundToInt()}%",
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                  fontWeight = FontWeight.Bold,
                  color = hostTokens.textPrimary,
                )
              }
              Switch(
                checked = previewLiquidGlass,
                onCheckedChange = { previewLiquidGlass = it },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = hostTokens.buttonPrimaryFg,
                    checkedTrackColor = hostTokens.accentPrimary,
                    uncheckedThumbColor = hostTokens.textSecondary,
                    uncheckedTrackColor = hostTokens.cardBg,
                  ),
                modifier = Modifier.testTag("preview_toggle_liquid_glass"),
              )
            }
            Slider(
              value = currentPreviewGlassLevel,
              onValueChange = { value ->
                previewLiquidGlass = true
                previewGlassLevels = previewGlassLevels.withLevelForKey(previewGlassKey, value)
              },
              valueRange = 0f..1f,
              colors =
                SliderDefaults.colors(
                  thumbColor = hostTokens.accentPrimary,
                  activeTrackColor = hostTokens.accentPrimary,
                  inactiveTrackColor = hostTokens.borderStrong,
                ),
              modifier = Modifier.fillMaxWidth().testTag("preview_glass_transparency_slider"),
            )
          }
        }

        // Page Selector Tabs
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PreviewStudioPage.entries.forEachIndexed { idx, page ->
            val active = selectedTabIdx == idx
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (active) hostTokens.accentHighlightBg else hostTokens.cardInnerBg,
              border = BorderStroke(1.dp, if (active) hostTokens.accentPrimary else hostTokens.borderSubtle),
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable { selectedTabIdx = idx }
                  .testTag("preview_tab_${page.tagKey}"),
            ) {
              Text(
                text = if (isEn) page.labelEn else page.labelId,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) hostTokens.onAccentHighlight else hostTokens.textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        // Live Sandboxed Preview Viewport
        ShiftKaryaTheme(
          themeMode = previewMode,
          themePreset = previewPreset,
          iosAuroraEnabled = previewThemeId == AppThemeId.IOS_AURORA,
          liquidGlassEnabled =
            previewLiquidGlass ||
              previewThemeId == AppThemeId.PASTEL_DREAM ||
              previewThemeId == AppThemeId.IOS_AURORA ||
              previewThemeId == AppThemeId.OBSIDIAN_YELLOW_GLASS,
          liquidGlassTransparencyLevels = previewGlassLevels,
        ) {
          val pTokens = LocalThemeTokens.current
          val audit = remember(pTokens) { auditThemeTokens(pTokens) }
          val minRatioStr = String.format(Locale.US, "%.2f", audit.minimumRatio)
          val selectedPage = PreviewStudioPage.entries[selectedTabIdx]

          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(pTokens.cardCornerDp.dp))
                .border(1.2.dp, pTokens.borderStrong, RoundedCornerShape(pTokens.cardCornerDp.dp))
                .testTag("theme_preview_live_viewport"),
          ) {
            ModernDarkBackdrop(modifier = Modifier.matchParentSize())

            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              // WCAG Contrast Audit Status Strip
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = pTokens.successBg,
                border = BorderStroke(1.dp, pTokens.successBorder),
                modifier = Modifier.testTag("preview_contrast_audit_badge"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = pTokens.successFg,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "${strings.settingsContrastProtectedBadge} • ${audit.entries.size - audit.failures.size}/${audit.entries.size} (Min ${minRatioStr}:1)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = pTokens.successFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              // Screen-Specific Live Preview Card
              when (selectedPage) {
                PreviewStudioPage.HOME -> {
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(pTokens.smallCornerDp.dp))
                        .background(Brush.linearGradient(pTokens.heroGradient))
                        .border(1.dp, pTokens.borderSubtle, RoundedCornerShape(pTokens.smallCornerDp.dp))
                        .padding(12.dp),
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pTokens.heroBadgeBg,
                      ) {
                        Text(
                          text = "SHIFT PAGI • 07:00 – 15:00",
                          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                          fontWeight = FontWeight.Bold,
                          color = pTokens.heroBadgeFg,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                      }
                      Text(
                        text = if (isEn) "Good Morning, Shift Team" else "Selamat Pagi, Rekan Shift",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = pTokens.onHeroPrimary,
                      )
                      Text(
                        text = if (isEn) "Synced cleanly • Zero readability conflicts" else "Tersinkronisasi • Kontras teks terjaga penuh",
                        style = MaterialTheme.typography.bodySmall,
                        color = pTokens.onHeroSecondary,
                      )
                    }
                  }
                }

                PreviewStudioPage.CALENDAR -> {
                  AuroraGlassSurface(elevated = false) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = if (isEn) "Shift Calendar Grid" else "Pratinjau Sel Kalender",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = pTokens.textPrimary,
                      )
                      val previewTinted =
                        pTokens.themeId == AppThemeId.INDUSTRIAL_COMMAND ||
                          pTokens.themeId == AppThemeId.PASTEL_DREAM ||
                          pTokens.themeId == AppThemeId.OBSIDIAN_YELLOW_GLASS
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        listOf(
                          Triple("P", if (previewTinted) pTokens.shiftPagiBg else pTokens.shiftPagiAccent, pTokens.shiftPagiAccent),
                          Triple("S", if (previewTinted) pTokens.shiftSoreBg else pTokens.shiftSoreAccent, pTokens.shiftSoreAccent),
                          Triple("M", if (previewTinted) pTokens.shiftMalamBg else pTokens.shiftMalamAccent, pTokens.shiftMalamAccent),
                          Triple("L", if (previewTinted) pTokens.shiftOffBg else pTokens.shiftOffAccent, pTokens.shiftOffAccent),
                        ).forEachIndexed { idx, (code, bg, accent) ->
                          val fg =
                            if (previewTinted) {
                              when (idx) {
                                0 -> pTokens.shiftPagiOnBg
                                1 -> pTokens.shiftSoreOnBg
                                2 -> pTokens.shiftMalamOnBg
                                else -> pTokens.shiftOffOnBg
                              }
                            } else {
                              ContrastProtection.pickBestForeground(
                                surface = bg,
                                darkCandidate = Color(0xFF10151B),
                                lightCandidate = Color.White,
                                canvasBg = pTokens.cardBg,
                              )
                            }
                          Surface(
                            shape = RoundedCornerShape(pTokens.smallCornerDp.dp),
                            color = bg,
                            border = BorderStroke(1.dp, if (previewTinted) accent.copy(alpha = 0.65f) else pTokens.borderSubtle),
                            modifier = Modifier.weight(1f),
                          ) {
                            Column(
                              modifier = Modifier.padding(vertical = 8.dp),
                              horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                              Text(
                                text = code,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = fg,
                              )
                              Text(
                                text = "12",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }

                PreviewStudioPage.REPORT -> {
                  AuroraGlassSurface(elevated = true) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = if (isEn) "Take-Home Pay Estimate" else "Estimasi Gaji Bersih",
                        style = MaterialTheme.typography.labelMedium,
                        color = pTokens.textSecondary,
                      )
                      Text(
                        text = "Rp 6.850.000",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.ExtraBold,
                        color = pTokens.textPrimary,
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                          shape = RoundedCornerShape(pTokens.smallCornerDp.dp),
                          color = pTokens.buttonPrimaryBg,
                        ) {
                          Text(
                            text = if (isEn) "Export PDF" else "Simpan PDF",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = pTokens.buttonPrimaryFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                          )
                        }
                        Surface(
                          shape = RoundedCornerShape(pTokens.smallCornerDp.dp),
                          color = pTokens.warningBg,
                          border = BorderStroke(1.dp, pTokens.warningBorder),
                        ) {
                          Text(
                            text = "OT 14.5 Jam",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold,
                            color = pTokens.warningFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          )
                        }
                      }
                    }
                  }
                }

                PreviewStudioPage.STATS -> {
                  AuroraGlassSurface {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = if (isEn) "Operational Analytics" else "Grafik Analitik Kerja",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = pTokens.textPrimary,
                      )
                      Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                      ) {
                        listOf(
                          pTokens.chartPrimary to 0.90f,
                          pTokens.chartSecondary to 0.68f,
                          pTokens.chartTertiary to 0.82f,
                          pTokens.chartAlert to 0.54f,
                        ).forEach { (barColor, pct) ->
                          Box(
                            modifier =
                              Modifier.weight(1f)
                                .height((44f * pct).dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(barColor),
                          )
                        }
                      }
                      Text(
                        text = "Hadir • Reguler • Shift Malam • Lembur",
                        style = MaterialTheme.typography.labelSmall,
                        color = pTokens.chartLabelColor,
                      )
                    }
                  }
                }

                PreviewStudioPage.SETTINGS -> {
                  AuroraGlassSurface {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = if (isEn) "Interactive Controls" else "Kontrol Pengaturan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = pTokens.textPrimary,
                      )
                      Surface(
                        shape = RoundedCornerShape(pTokens.smallCornerDp.dp),
                        color = pTokens.inputBg,
                        border = BorderStroke(1.dp, pTokens.inputFocusedBorder),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Text(
                          text = "Gaji Pokok: Rp 5.000.000",
                          style = MaterialTheme.typography.bodySmall,
                          color = pTokens.inputText,
                          modifier = Modifier.padding(10.dp),
                        )
                      }
                    }
                  }
                }

                PreviewStudioPage.PROFILE -> {
                  AuroraGlassSurface {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier.size(38.dp)
                            .clip(CircleShape)
                            .background(pTokens.accentHighlightBg),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = "SS",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.ExtraBold,
                          color = pTokens.onAccentHighlight,
                        )
                      }
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = "Rekan SuperShift",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = pTokens.textPrimary,
                        )
                        Text(
                          text = strings.settingsSyncedGoogleAccount,
                          style = MaterialTheme.typography.bodySmall,
                          color = pTokens.textSecondary,
                        )
                      }
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pTokens.goldPillBg,
                      ) {
                        Text(
                          text = "10 Koin",
                          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                          fontWeight = FontWeight.Bold,
                          color = pTokens.goldTextOnPill,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                  }
                }
              }

              // Mini Nav Strip preview
              Surface(
                shape = RoundedCornerShape(pTokens.cardCornerDp.dp),
                color = pTokens.navBarBg,
                border = BorderStroke(1.dp, pTokens.navBarBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pTokens.navActiveIndicator,
                  ) {
                    Text(
                      text = strings.navCalendar,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = pTokens.navActiveFg,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                  }
                  Text(
                    text = strings.navReport,
                    style = MaterialTheme.typography.labelSmall,
                    color = pTokens.navInactiveFg,
                  )
                  Text(
                    text = strings.navSettings,
                    style = MaterialTheme.typography.labelSmall,
                    color = pTokens.navInactiveFg,
                  )
                }
              }
            }
          }
        }

        val previewAccess = premiumThemeAccessMap[previewThemeId]
        val isPreviewThemeLocked =
          when {
            previewAccess != null -> previewAccess.isLocked && !previewAccess.isOwnerUnlimited
            previewThemeId == AppThemeId.IOS_AURORA -> iosAuroraLocked
            else -> false
          }
        val previewThemeLabel =
          when (previewThemeId) {
            AppThemeId.IOS_AURORA -> strings.settingsIosAuroraTitle
            AppThemeId.INDUSTRIAL_COMMAND -> strings.settingsIndustrialCommandTitle
            AppThemeId.PASTEL_DREAM -> strings.settingsPastelDreamTitle
            AppThemeId.OBSIDIAN_YELLOW_GLASS -> strings.settingsObsidianYellowTitle
            AppThemeId.DEFAULT -> "Default"
          }

        if (isPreviewThemeLocked) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = hostTokens.warningBg,
            border = BorderStroke(1.dp, hostTokens.warningBorder),
            modifier = Modifier.fillMaxWidth().testTag("preview_locked_warning_banner"),
          ) {
            Text(
              text =
                if (previewThemeId == AppThemeId.IOS_AURORA) strings.settingsIosAuroraExpiredHint
                else strings.settingsPremiumExpiredHint(previewThemeLabel),
              style = MaterialTheme.typography.bodySmall,
              color = hostTokens.warningFg,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        HorizontalDivider(color = hostTokens.dividerColor)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = hostTokens.buttonSecondaryFg),
            border = BorderStroke(1.dp, hostTokens.buttonSecondaryBorder),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preview_cancel_theme_button"),
          ) {
            Text(strings.settingsThemePreviewCancelBtn, fontWeight = FontWeight.SemiBold)
          }
          Button(
            onClick = {
              onApplyGlassSettings?.invoke(previewLiquidGlass, previewGlassLevels)
              if (isPreviewThemeLocked && onUnlockPremiumTheme != null) {
                onUnlockPremiumTheme(previewThemeId, previewMode)
              } else {
                onApply(previewThemeId, previewMode)
              }
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = hostTokens.buttonPrimaryBg,
                contentColor = hostTokens.buttonPrimaryFg,
              ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preview_apply_theme_button"),
          ) {
            Text(strings.settingsThemePreviewApplyBtn, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
