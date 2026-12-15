package com.example.ui.components

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BillingUiState
import com.example.data.model.DEFAULT_DONATION_TIERS
import com.example.data.model.DonorStatus
import com.example.data.model.MembershipTier
import com.example.domain.SessionAccessSnapshot
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.rememberAuroraBorderStroke

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembershipAndDonationSheet(
  @Suppress("UNUSED_PARAMETER") currentTier: MembershipTier,
  donationCount: Int,
  billingState: BillingUiState,
  @Suppress("UNUSED_PARAMETER") promptReason: String?,
  onDismiss: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onPurchaseMonthly: (Activity) -> Unit,
  @Suppress("UNUSED_PARAMETER") onPurchaseLifetime: (Activity) -> Unit,
  onPurchaseDonation: (Activity, String) -> Unit,
  onRestorePurchases: () -> Unit,
  onUnavailableNotice: (String) -> Unit,
  donationCoinsEarned: Int = 0,
  coinBalance: Int = com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS,
  sessionAccess: SessionAccessSnapshot = SessionAccessSnapshot(),
  isUnlimitedOwner: Boolean = false,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val tokens = LocalThemeTokens.current
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val context = LocalContext.current
  val activity = context as? Activity
  val donorStatus =
    if (isUnlimitedOwner) DonorStatus.LEGENDA_SUPERSHIFT
    else DonorStatus.fromDonation(donationCount, donationCoinsEarned)
  val donationsEnabled = sessionAccess.canPurchaseDonations

  val sheetCorner = tokens.cardCornerDp.dp
  val heroShape = RoundedCornerShape(sheetCorner)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.sheetBg,
    contentColor = tokens.textPrimary,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top Title Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            Icons.Default.Favorite,
            contentDescription = null,
            tint = tokens.dangerFg,
            modifier = Modifier.size(26.dp),
          )
          Text(
            text = strings.sheetDonationTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_membership_sheet")) {
          Icon(Icons.Default.Close, contentDescription = if (isEn) "Close" else "Tutup", tint = tokens.textPrimary)
        }
      }

      // Hero Banner (All features unlocked free + Donor status)
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(heroShape)
            .background(Brush.linearGradient(tokens.heroGradient))
            .then(
              if (tokens.prefersGlassSurface) Modifier.border(rememberAuroraBorderStroke(tokens.accentPrimary), heroShape)
              else Modifier.border(1.dp, tokens.borderStrong, heroShape)
            )
            .padding(16.dp)
            .testTag("donation_hero_banner")
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.sheetDonationHeroBadge,
              style = MaterialTheme.typography.labelMedium,
              color = tokens.onHeroSecondary,
            )
            if (donorStatus.isDonor) {
              DonorLevelBadgePill(
                donorStatus = donorStatus,
                isEnglish = isEn,
              )
            }
          }
          Text(
            text = strings.sheetDonationHeroTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.onHeroPrimary,
          )
          Text(
            text = strings.sheetDonationHeroBody,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onHeroSecondary,
          )
          Text(
            text =
              if (isUnlimitedOwner) {
                if (isEn) "Owner Balance: ∞ Unlimited" else "Saldo Koin Owner: ∞ Unlimited"
              } else {
                if (isEn) "Current Balance: $coinBalance Coins"
                else "Saldo Koin Anda Saat Ini: $coinBalance Koin"
              },
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = FontWeight.Bold,
            color =
              ContrastProtection.ensureOnGradientContrast(
                preferred = tokens.goldAccent,
                gradientStops = tokens.heroGradient,
                canvasBg = tokens.sheetBg,
              ),
          )
        }
      }

      // Donor Status Appreciation Card
      if (donorStatus.isDonor) {
        Surface(
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          color = tokens.infoBg,
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, tokens.infoBorder, RoundedCornerShape(tokens.smallCornerDp.dp))
              .testTag("donor_status_card"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Default.VolunteerActivism,
              contentDescription = null,
              tint = tokens.infoFg,
              modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text =
                  if (isEn) "Donor Status: ${strings.donorStatusLabel(donorStatus)} (${donationCount}x)"
                  else "Status Donatur: ${donorStatus.label} (${donationCount}x Donasi)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.infoFg,
              )
              Text(
                text = strings.donorThankYou(donorStatus),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.infoFg,
              )
            }
          }
        }
      }

      if (!donationsEnabled) {
        Surface(
          shape = RoundedCornerShape(tokens.smallCornerDp.dp),
          color = tokens.warningBg,
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, tokens.warningBorder, RoundedCornerShape(tokens.smallCornerDp.dp))
              .testTag("membership_session_blocked_banner"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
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
              text = sessionAccess.donationBlockReason(),
              style = MaterialTheme.typography.bodySmall,
              color = tokens.warningFg,
            )
          }
        }
      }

      // Donation Section (Google Play In-App Consumable Tips)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.sheetDonationChooseTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = tokens.textPrimary,
        )
        Text(
          text = strings.sheetDonationChooseSub,
          style = MaterialTheme.typography.bodySmall,
          color = tokens.textSecondary,
        )

        DEFAULT_DONATION_TIERS.forEach { tier ->
          val playPrice = billingState.donationPrices[tier.productId] ?: tier.suggestedPriceLabel
          Surface(
            shape = RoundedCornerShape(tokens.smallCornerDp.dp),
            color = tokens.cardInnerBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, tokens.borderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Default.Coffee,
                contentDescription = null,
                tint = tokens.accentPrimary,
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = tier.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tokens.successBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, tokens.successBorder),
                  ) {
                    Text(
                      text = "+${tier.coinsReward} ${if (isEn) "Coins" else "Koin"}",
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      color = tokens.successFg,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = tier.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.textSecondary,
                )
              }
              OutlinedButton(
                onClick = {
                  if (!donationsEnabled) onUnavailableNotice(sessionAccess.donationBlockReason())
                  else if (activity != null) onPurchaseDonation(activity, tier.productId)
                  else onUnavailableNotice(
                    if (isEn) "Donations require an Android device with Google Play."
                    else "Donasi hanya tersedia di perangkat Android dengan Play Store."
                  )
                },
                enabled = donationsEnabled,
                border = androidx.compose.foundation.BorderStroke(1.dp, tokens.buttonSecondaryBorder),
                colors =
                  androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = tokens.buttonSecondaryBg,
                    contentColor = tokens.buttonSecondaryFg,
                  ),
                modifier = Modifier.testTag("donate_button_${tier.productId}"),
              ) {
                Text(playPrice, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily))
              }
            }
          }
        }
      }

      TextButton(
        onClick = {
          if (!donationsEnabled) onUnavailableNotice(sessionAccess.donationBlockReason())
          else onRestorePurchases()
        },
        enabled = donationsEnabled,
        modifier = Modifier.align(Alignment.CenterHorizontally).testTag("restore_purchases_button"),
      ) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.accentPrimary)
        Spacer(Modifier.width(6.dp))
        Text(strings.sheetRestorePlayBtn, color = tokens.accentPrimary)
      }

      billingState.statusMessage?.let { status ->
        Text(
          text = status,
          style = MaterialTheme.typography.labelSmall,
          color = tokens.textSecondary,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}
