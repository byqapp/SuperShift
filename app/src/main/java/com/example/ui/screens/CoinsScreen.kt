package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.BillingProductIds
import com.example.data.model.CoinCosts
import com.example.data.model.DEFAULT_DONATION_TIERS
import com.example.data.model.DonorStatus
import com.example.ui.components.DonorLevelBadgePill
import com.example.ui.components.DonorTierEmblem
import com.example.ui.components.LucideIcons
import com.example.ui.components.donorPaletteFor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.rememberAuroraBorderStroke
import com.example.ui.viewmodel.CalendarUiState

private val CoinGold = Color(0xFFFBBF24)
private val CoinAmber = Color(0xFFF59E0B)

@Composable
fun CoinsScreen(
  uiState: CalendarUiState,
  onPurchaseDonation: (Activity, String) -> Unit,
  onRestorePurchases: () -> Unit,
  onShowFeedback: (String) -> Unit,
  onMarkInboxRead: (String) -> Unit = {},
  onRedeemVoucher: (String, (Result<Int>) -> Unit) -> Unit = { _, _ -> },
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current
  val isDark = tokens.isDark
  val coinGoldInk = tokens.goldTextOnCard
  val context = LocalContext.current
  val activity = context as? Activity

  val settings = uiState.settings
  val isUnlimitedOwner = uiState.hasUnlimitedCoins
  val donorStatus = uiState.effectiveDonorStatus
  val nextLevel = DonorStatus.nextLevelFor(donorStatus)
  val effectiveDonationScore =
    if (isUnlimitedOwner) DonorStatus.LEGENDA_SUPERSHIFT.minDonationCoins
    else maxOf(settings.donationCoinsEarned, settings.donationCount * 5)

  Box(
    modifier = Modifier.fillMaxSize(),
  ) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("coins_screen_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1. Header
      item {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = strings.coinsTitle,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = SettingsTextPrimary,
            modifier = Modifier.testTag("coins_header_title"),
          )
          Text(
            text = strings.coinsSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SettingsTextSecondary,
          )
        }
      }

      // 2. Hero Coin Balance & Accumulated Stats Card
      item {
        val heroShape = RoundedCornerShape(tokens.cardCornerDp.dp)
        val heroColors = tokens.heroGradient
        val heroPrimaryInk = tokens.onHeroPrimary
        val heroSecondaryInk = tokens.onHeroSecondary
        val heroGoldInk =
          ContrastProtection.ensureOnGradientContrast(
            preferred = tokens.goldAccent,
            gradientStops = heroColors,
            canvasBg = tokens.mainCanvasBg,
          )
        val heroBorder =
          if (tokens.prefersGlassSurface) {
            rememberAuroraBorderStroke(accent = tokens.accentPrimary)
          } else {
            BorderStroke(
              width = 1.dp,
              brush =
                Brush.linearGradient(
                  listOf(
                    tokens.goldAccent.copy(alpha = 0.65f),
                    tokens.borderStrong,
                    tokens.accentPrimary.copy(alpha = 0.55f),
                  )
                ),
            )
          }
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(heroShape)
              .background(Brush.linearGradient(heroColors))
              .border(heroBorder, heroShape)
              .padding(18.dp)
              .testTag("coins_hero_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier =
                    Modifier.size(52.dp)
                      .clip(CircleShape)
                      .background(Brush.linearGradient(listOf(CoinGold, CoinAmber)))
                      .border(1.5.dp, tokens.borderStrong, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = LucideIcons.Coins,
                    contentDescription = null,
                    tint = Color(0xFF1E1403),
                    modifier = Modifier.size(26.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = strings.coinsCurrentBalanceLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = heroSecondaryInk,
                  )
                  Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = if (isUnlimitedOwner) "∞" else "${settings.coinBalance}",
                      style =
                        MaterialTheme.typography.headlineLarge.copy(
                          fontFamily = JetBrainsMonoFamily,
                          fontSize = 34.sp,
                          fontWeight = FontWeight.ExtraBold,
                        ),
                      color = heroGoldInk,
                      modifier = Modifier.testTag("coins_balance_value"),
                    )
                    Text(
                      text =
                        if (isUnlimitedOwner) strings.ownerUnlimitedCoinsLabel
                        else if (isEn) "Coins" else "Koin",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = heroPrimaryInk,
                      modifier = Modifier.padding(bottom = 5.dp),
                    )
                  }
                }
              }

              if (donorStatus.isDonor) {
                DonorLevelBadgePill(
                  donorStatus = donorStatus,
                  isEnglish = isEn,
                  modifier = Modifier.testTag("coins_active_donor_badge"),
                )
              }
            }

            HorizontalDivider(
              color =
                ContrastProtection.ensureLargeOrUiContrast(
                  preferred = tokens.dividerColor,
                  background = heroColors.first(),
                  canvasBg = tokens.mainCanvasBg,
                ).copy(alpha = 0.45f)
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CoinStatPill(
                label = strings.coinsTotalAccumulatedLabel,
                value = if (isUnlimitedOwner) "∞" else "${settings.totalCoinsEarned}",
                accent = ContrastProtection.ensureTextContrast(tokens.accentPrimary, tokens.cardInnerBg, canvasBg = tokens.cardBg),
                valueTag = "coins_total_accumulated_value",
                modifier = Modifier.weight(1f),
              )
              CoinStatPill(
                label = strings.coinsTotalSpentLabel,
                value = "${settings.totalCoinsSpent}",
                accent = ContrastProtection.ensureTextContrast(tokens.accentSecondary, tokens.cardInnerBg, canvasBg = tokens.cardBg),
                valueTag = "coins_total_spent_value",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // 2.5 Session Status Gate Banner (when donations/coins are restricted or offline)
      if (!uiState.sessionAccess.canPurchaseDonations) {
        item {
          SettingsSurfaceCard(
            modifier = Modifier.testTag("coins_session_blocked_banner"),
            borderColor = tokens.warningBorder,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = tokens.warningFg,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = uiState.sessionAccess.donationBlockReason(),
                style = MaterialTheme.typography.bodySmall,
                color = SettingsTextPrimary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // 3. Top-Up Coins via Donation Tiers
      item {
        val donationFeatureEnabled = uiState.developerCenterState.featureFlags.enableDonations
        val donationsEnabled = uiState.sessionAccess.canPurchaseDonations && donationFeatureEnabled
        SettingsSurfaceCard(
          modifier = Modifier.testTag("coins_topup_section"),
          borderColor = tokens.borderStrong,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = LucideIcons.Heart,
                contentDescription = null,
                tint = tokens.dangerFg,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.coinsTopUpTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = SettingsTextPrimary,
                )
                Text(
                  text =
                    if (isEn) "Bonus coins never expire"
                    else "Koin bonus berlaku selamanya",
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                )
              }
            }

            if (!donationFeatureEnabled) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.warningBg,
                border = BorderStroke(1.dp, tokens.warningBorder),
                modifier = Modifier.fillMaxWidth().testTag("coins_donations_disabled_notice"),
              ) {
                Text(
                  text =
                    if (isEn) "Donations & coin top-ups are currently paused by developer."
                    else "Donasi & top-up koin sedang dinonaktifkan sementara oleh pengembang.",
                  style = MaterialTheme.typography.bodySmall,
                  color = tokens.warningFg,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            DEFAULT_DONATION_TIERS.forEach { tier ->
              val playPrice =
                uiState.billingState.donationPrices[tier.productId] ?: tier.suggestedPriceLabel
              val localizedTitle =
                if (isEn) {
                  when (tier.productId) {
                    BillingProductIds.DONATE_COFFEE -> "Buy Me a Coffee"
                    BillingProductIds.DONATE_MEAL -> "Support Server Costs"
                    else -> "Special Supporter"
                  }
                } else tier.title
              val localizedSubtitle =
                if (isEn) {
                  when (tier.productId) {
                    BillingProductIds.DONATE_COFFEE -> "Buy the developer a cup of coffee to keep working late"
                    BillingProductIds.DONATE_MEAL -> "Support sync servers & maintenance (+${tier.coinsReward} Coins)"
                    else -> "Full support to keep SuperShift growing (+${tier.coinsReward} Coins)"
                  }
                } else tier.subtitle

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = SettingsInnerBg,
                border = BorderStroke(1.dp, SettingsBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.warningBg)
                        .border(1.dp, tokens.warningBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector =
                        when (tier.productId) {
                          BillingProductIds.DONATE_CHAMPION -> LucideIcons.Crown
                          BillingProductIds.DONATE_MEAL -> LucideIcons.Award
                          else -> Icons.Default.Coffee
                        },
                      contentDescription = null,
                      tint = tokens.warningFg,
                      modifier = Modifier.size(20.dp),
                    )
                  }

                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = localizedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SettingsTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = tokens.successBg,
                        border = BorderStroke(1.dp, tokens.successBorder),
                      ) {
                        Text(
                          text = "+${tier.coinsReward} ${if (isEn) "Coins" else "Koin"}",
                          style =
                            MaterialTheme.typography.labelSmall.copy(
                              fontFamily = JetBrainsMonoFamily,
                              fontWeight = FontWeight.Bold,
                            ),
                          color = tokens.successFg,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    Text(
                      text = localizedSubtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = SettingsTextSecondary,
                    )
                  }

                  Button(
                    onClick = {
                      if (!donationsEnabled) {
                        onShowFeedback(uiState.sessionAccess.donationBlockReason())
                      } else if (activity != null) {
                        onPurchaseDonation(activity, tier.productId)
                      } else {
                        onShowFeedback(
                          if (isEn) "Donations require an Android device with Google Play."
                          else "Donasi hanya tersedia di perangkat Android dengan Play Store."
                        )
                      }
                    },
                    enabled = donationsEnabled,
                    colors = darkPrimaryButtonColors(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("coins_donate_btn_${tier.productId}"),
                  ) {
                    Text(
                      text = playPrice,
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            TextButton(
              onClick = {
                if (!donationFeatureEnabled) {
                  onShowFeedback(
                    if (isEn) "Donations are currently disabled by developer."
                    else "Fitur donasi sedang dinonaktifkan sementara."
                  )
                } else if (!uiState.sessionAccess.canPurchaseDonations) {
                  onShowFeedback(uiState.sessionAccess.donationBlockReason())
                } else {
                  onRestorePurchases()
                }
              },
              enabled = donationsEnabled,
              modifier = Modifier.align(Alignment.CenterHorizontally).testTag("coins_restore_purchases_btn"),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = if (donationsEnabled) SettingsAccentCyan else SettingsTextSecondary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                strings.sheetRestorePlayBtn,
                color = if (donationsEnabled) SettingsAccentCyan else SettingsTextSecondary,
              )
            }
          }
        }
      }

      // 3b. Redeem Promo Voucher Card
      if (uiState.developerCenterState.featureFlags.enablePromoVouchers) {
        item {
          var voucherCodeInput by remember { mutableStateOf("") }
          var isRedeeming by remember { mutableStateOf(false) }
          var voucherStatusError by remember { mutableStateOf<String?>(null) }

          SettingsSurfaceCard(
            modifier = Modifier.testTag("coins_voucher_redeem_card"),
            borderColor = CoinGold.copy(alpha = 0.35f),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = LucideIcons.Sparkles,
                  contentDescription = null,
                  tint = coinGoldInk,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isEn) "Redeem Promo Voucher" else "Tukar Kode Voucher Promo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SettingsTextPrimary,
                  )
                  Text(
                    text =
                      if (isEn) "Enter a valid promo code to claim bonus coins"
                      else "Masukkan kode promo resmi untuk mendapatkan bonus koin",
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsTextSecondary,
                  )
                }
              }

              OutlinedTextField(
                value = voucherCodeInput,
                onValueChange = {
                  voucherCodeInput = it.uppercase().take(24)
                  voucherStatusError = null
                },
                label = { Text(if (isEn) "Voucher Code" else "Kode Voucher") },
                placeholder = { Text("SUPERSHIFT10") },
                singleLine = true,
                colors = darkOutlinedFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("voucher_code_input"),
              )

              if (!voucherStatusError.isNullOrBlank()) {
                Text(
                  text = voucherStatusError!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsDangerRed,
                  modifier = Modifier.testTag("voucher_redeem_error"),
                )
              }

              Button(
                onClick = {
                  isRedeeming = true
                  voucherStatusError = null
                  onRedeemVoucher(voucherCodeInput) { res ->
                    isRedeeming = false
                    res.onSuccess {
                      voucherCodeInput = ""
                    }.onFailure { err ->
                      voucherStatusError = err.localizedMessage
                    }
                  }
                },
                enabled = !isRedeeming && voucherCodeInput.trim().length >= 3 && uiState.sessionAccess.canSpendCoins,
                colors = darkPrimaryButtonColors(),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("redeem_voucher_button"),
              ) {
                Text(
                  text =
                    if (isRedeeming) (if (isEn) "Redeeming..." else "Memproses...")
                    else (if (isEn) "Claim Voucher" else "Klaim Voucher"),
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // 4. 4 Level Badge Donatur Showcase
      item {
        SettingsSurfaceCard(
          modifier = Modifier.testTag("donor_levels_showcase_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = LucideIcons.Crown,
                contentDescription = null,
                tint = coinGoldInk,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.coinsDonorLevelsTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = SettingsTextPrimary,
                )
                Text(
                  text = strings.coinsDonorLevelsSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                )
              }
            }

            // Progress bar to next donor rank
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SettingsInnerBg,
              border = BorderStroke(1.dp, SettingsBorderSubtle),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text =
                      if (donorStatus.isDonor) {
                        if (isEn) "Current Rank: ${donorStatus.localizedLabel(true)}"
                        else "Reward Saat Ini: ${donorStatus.localizedLabel(false)}"
                      } else if (effectiveDonationScore > 0 || settings.donationCount > 0) {
                        if (isEn) "Progress: $effectiveDonationScore/${DonorStatus.SAHABAT_KOPI.minDonationCoins} Coins (${settings.donationCount}x)"
                        else "Progres: $effectiveDonationScore/${DonorStatus.SAHABAT_KOPI.minDonationCoins} Koin (${settings.donationCount}x)"
                      } else {
                        if (isEn) "Status: Free Supporter (0x)"
                        else "Status: Belum Donasi (0x)"
                      },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SettingsTextPrimary,
                  )
                  Text(
                    text =
                      if (nextLevel != null) {
                        val remaining = (nextLevel.minDonationCoins - effectiveDonationScore).coerceAtLeast(1)
                        if (isEn) "+$remaining coins to ${nextLevel.localizedLabel(true)}"
                        else "Kurang $remaining koin ke ${nextLevel.localizedLabel(false)}"
                      } else {
                        if (isEn) "TOP REWARD!" else "REWARD TERTINGGI!"
                      },
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                      color = coinGoldInk,
                    )
                  }

                  val targetMax = (nextLevel?.minDonationCoins ?: DonorStatus.LEGENDA_SUPERSHIFT.minDonationCoins).toFloat()
                  val progress = (effectiveDonationScore / targetMax).coerceIn(0f, 1f)
                  val progressPalette = donorPaletteFor(if (donorStatus.isDonor) donorStatus else DonorStatus.SAHABAT_KOPI, isDark)
                  LinearProgressIndicator(
                    progress = { progress },
                    color = ContrastProtection.ensureLargeOrUiContrast(progressPalette.primary, SettingsInnerBg, canvasBg = tokens.cardBg),
                    trackColor = tokens.borderSubtle,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                  )
                }
              }

              // 4 Badge Cards
              DonorStatus.ALL_DONOR_LEVELS.forEach { levelStatus ->
                val unlocked = donorStatus.level >= levelStatus.level
                val isCurrent = donorStatus == levelStatus
                val palette = donorPaletteFor(levelStatus, isDark)
                val cardSurfaceBg =
                  if (isCurrent) palette.containerBg
                  else SettingsInnerBg
                val safeCardTitleColor =
                  if (unlocked) ContrastProtection.ensureTextContrast(palette.textColor, cardSurfaceBg, canvasBg = tokens.cardBg)
                  else SettingsTextPrimary
                val safeThresholdColor =
                  if (unlocked) ContrastProtection.ensureTextContrast(palette.textColor, cardSurfaceBg, canvasBg = tokens.cardBg)
                  else SettingsTextSecondary

                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = cardSurfaceBg,
                  border =
                    BorderStroke(
                      width = if (isCurrent) 1.4.dp else 1.dp,
                      color = if (unlocked) palette.border else SettingsBorderSubtle,
                    ),
                modifier = Modifier.fillMaxWidth().testTag("donor_level_card_${levelStatus.level}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  DonorTierEmblem(
                    donorStatus = levelStatus,
                    unlocked = unlocked,
                  )
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = levelStatus.localizedLabel(isEn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = safeCardTitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (isCurrent) {
                        val activePillBg = palette.primary.copy(alpha = if (isDark) 0.28f else 0.18f)
                        Surface(
                          shape = RoundedCornerShape(6.dp),
                          color = activePillBg,
                        ) {
                          Text(
                            text = if (isEn) "ACTIVE" else "AKTIF",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.ExtraBold,
                            color = ContrastProtection.ensureTextContrast(palette.textColor, activePillBg, canvasBg = cardSurfaceBg),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                          )
                        }
                      }
                    }
                    Text(
                      text = levelStatus.localizedSubtitle(isEn),
                      style = MaterialTheme.typography.bodySmall,
                      color = SettingsTextSecondary,
                    )
                    Text(
                      text =
                        if (isEn) "Unlock threshold: ${levelStatus.minDonationCoins}+ donation coins"
                        else "Syarat: ${levelStatus.minDonationCoins}+ koin donasi",
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                      color = safeThresholdColor,
                    )
                  }
                  Icon(
                    imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                    contentDescription = null,
                    tint = safeThresholdColor,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }

      // 4b. Kotak Masuk Ucapan Apresiasi dari Developer Center
      if (uiState.userInboxMessages.isNotEmpty()) {
        item {
          SettingsSurfaceCard(
            modifier = Modifier.testTag("coins_inbox_card"),
            borderColor = SettingsAccentEmerald.copy(alpha = 0.35f),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = if (isEn) "Appreciation Inbox (${uiState.userInboxMessages.size})" else "Kotak Masuk & Apresiasi (${uiState.userInboxMessages.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SettingsTextPrimary,
              )
              uiState.userInboxMessages.forEach { msg ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = SettingsInnerBg,
                  border =
                    BorderStroke(
                      1.dp,
                      if (msg.isRead) SettingsBorderSubtle else SettingsAccentEmerald.copy(alpha = 0.55f),
                    ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = msg.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SettingsTextPrimary,
                        modifier = Modifier.weight(1f),
                      )
                      if (!msg.isRead) {
                        TextButton(onClick = { onMarkInboxRead(msg.id) }) {
                          Text(if (isEn) "Mark Read" else "Tandai Dibaca", color = SettingsAccentEmerald)
                        }
                      }
                    }
                    Text(
                      text = msg.body,
                      style = MaterialTheme.typography.bodySmall,
                      color = SettingsTextSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 5. Coin Usage Breakdown Card
      item {
        SettingsSurfaceCard(
          modifier = Modifier.testTag("coins_usage_guide_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = LucideIcons.Coins,
                contentDescription = null,
                tint = coinGoldInk,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = strings.coinsUsageTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = SettingsTextPrimary,
                )
                Text(
                  text = strings.coinsUsageSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = SettingsTextSecondary,
                )
              }
            }

            CoinUsageRuleRow(
              icon = LucideIcons.CalendarClock,
              title = if (isEn) "Switch Shift Pattern (4-2, 6-2 & Steady-Day 8j)" else "Mengganti Pola Jadwal Shift (4-2, 6-2 & Steady-Day 8j)",
              cost = CoinCosts.CHANGE_SHIFT_PATTERN,
              isEn = isEn,
              coinInk = coinGoldInk,
            )
            CoinUsageRuleRow(
              icon = LucideIcons.Wallet,
              title = if (isEn) "Edit Salary / Add Allowances" else "Mengganti Gaji Pokok & Tambah/Ubah Tunjangan",
              cost = CoinCosts.MODIFY_SALARY_OR_ALLOWANCE,
              isEn = isEn,
              coinInk = coinGoldInk,
            )
            CoinUsageRuleRow(
              icon = LucideIcons.FileText,
              title = if (isEn) "Save PDF, Print & Export Excel" else "Simpan PDF, Cetak / Preview & Ekspor Excel",
              cost = CoinCosts.EXPORT_OR_PRINT_REPORT,
              isEn = isEn,
              coinInk = coinGoldInk,
            )
            CoinUsageRuleRow(
              icon = LucideIcons.Sparkles,
              title = if (isEn) "Generate Schedule (1, 3, 6, 12 Mo)" else "Generate Jadwal 1, 3, 6, 12 Bulan",
              cost = CoinCosts.GENERATE_SCHEDULE,
              isEn = isEn,
              coinInk = coinGoldInk,
            )
            CoinUsageRuleRow(
              icon = LucideIcons.Palette,
              title =
                if (isEn) "Unlock Premium Themes (iOS Aurora, Industrial Command, Pastel Dream & Obsidian Yellow Glass) Permanently (per theme after 12h trial)"
                else "Buka Tema Premium (iOS Aurora, Industrial Command, Pastel Dream & Obsidian Yellow Glass) Permanen (per tema setelah 12 jam trial)",
              cost = CoinCosts.UNLOCK_PREMIUM_THEME,
              isEn = isEn,
              coinInk = coinGoldInk,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CoinStatPill(
  label: String,
  value: String,
  accent: Color,
  valueTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SettingsInnerBg,
    border = BorderStroke(1.dp, SettingsBorderSubtle),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = SettingsTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.ExtraBold,
          ),
        color = accent,
        modifier = Modifier.testTag(valueTag),
      )
    }
  }
}

@Composable
private fun CoinUsageRuleRow(
  icon: ImageVector,
  title: String,
  cost: Int,
  isEn: Boolean,
  coinInk: Color,
) {
  val tokens = LocalThemeTokens.current
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = SettingsInnerBg,
    border = BorderStroke(1.dp, SettingsBorderSubtle),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = SettingsAccentCyan,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = SettingsTextPrimary,
        modifier = Modifier.weight(1f),
      )
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = tokens.goldPillBg,
        border = BorderStroke(1.dp, tokens.goldTextOnPill.copy(alpha = 0.25f)),
      ) {
        Text(
          text = "$cost ${if (isEn) "Coin" else "Koin"}",
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
          fontWeight = FontWeight.Bold,
          color = tokens.goldTextOnPill,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
  }
}
