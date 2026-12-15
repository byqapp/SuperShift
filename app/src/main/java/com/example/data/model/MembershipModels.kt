package com.example.data.model

enum class MembershipTier(
  val label: String,
  val badgeText: String,
  val isPremium: Boolean,
) {
  FREE(label = "Free Member", badgeText = "FREE", isPremium = false),
  PREMIUM_MONTHLY(label = "Premium Bulanan", badgeText = "PRO BULANAN", isPremium = true),
  PREMIUM_LIFETIME(label = "Premium Sekali Bayar", badgeText = "PRO LIFETIME", isPremium = true);

  companion object {
    fun fromNameOrDefault(name: String?): MembershipTier =
      entries.firstOrNull { it.name == name } ?: FREE
  }
}

enum class DonorStatus(
  val level: Int,
  val label: String,
  val labelEn: String,
  val shortBadge: String,
  val shortBadgeEn: String,
  val subtitleId: String,
  val subtitleEn: String,
  val thankYouMessage: String,
  val minDonationCoins: Int,
) {
  NONE(
    level = 0,
    label = "Belum Donasi",
    labelEn = "Not a Donor Yet",
    shortBadge = "",
    shortBadgeEn = "",
    subtitleId = "Mulai dukung SuperShift untuk membuka lencana donatur eksklusif",
    subtitleEn = "Support SuperShift to unlock exclusive donor badges",
    thankYouMessage = "",
    minDonationCoins = 0,
  ),
  SAHABAT_KOPI(
    level = 1,
    label = "Teman Ngopi",
    labelEn = "Coffee Ally",
    shortBadge = "TEMAN NGOPI",
    shortBadgeEn = "COFFEE ALLY",
    subtitleId = "Langkah awal kebaikan untuk pengembangan fitur SuperShift",
    subtitleEn = "First step fueling new SuperShift features",
    thankYouMessage =
      "Terima kasih atas status Teman Ngopi! Kebaikan Anda memberi semangat baru bagi pengembangan SuperShift.",
    minDonationCoins = 15,
  ),
  MITRA_SETIA(
    level = 2,
    label = "Mitra Setia",
    labelEn = "Loyal Partner",
    shortBadge = "MITRA SETIA",
    shortBadgeEn = "LOYAL PARTNER",
    subtitleId = "Penggerak utama pemeliharaan server & pembaruan rutin aplikasi",
    subtitleEn = "Core partner powering sync servers & regular updates",
    thankYouMessage =
      "Bangga menyambut Anda sebagai Mitra Setia! Dukungan Anda menjaga SuperShift tetap handal.",
    minDonationCoins = 55,
  ),
  PATRON_UTAMA(
    level = 3,
    label = "Si Paling Loyal",
    labelEn = "Loyal Supporter",
    shortBadge = "SI PALING LOYAL",
    shortBadgeEn = "LOYAL SUPPORTER",
    subtitleId = "Kehormatan istimewa pelindung dan penyokong besar SuperShift",
    subtitleEn = "Distinguished guardian of the SuperShift ecosystem",
    thankYouMessage =
      "Penghargaan istimewa sebagai Si Paling Loyal! Kontribusi Anda membawa dampak besar bagi seluruh pengguna.",
    minDonationCoins = 100,
  ),
  LEGENDA_SUPERSHIFT(
    level = 4,
    label = "Yang Terbaik",
    labelEn = "The Best",
    shortBadge = "YANG TERBAIK",
    shortBadgeEn = "THE BEST",
    subtitleId = "Takhta kehormatan tertinggi! Mitra terbaik sepanjang masa di SuperShift",
    subtitleEn = "Highest crown of honor! Ultimate SuperShift partner",
    thankYouMessage =
      "Kehormatan tertinggi Yang Terbaik! Terima kasih tak terhingga atas dukungan luar biasa Anda.",
    minDonationCoins = 150,
  );

  val isDonor: Boolean
    get() = this != NONE

  fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else label

  fun localizedShortBadge(isEnglish: Boolean): String = if (isEnglish) shortBadgeEn else shortBadge

  fun localizedSubtitle(isEnglish: Boolean): String = if (isEnglish) subtitleEn else subtitleId

  companion object {
    val ALL_DONOR_LEVELS: List<DonorStatus> =
      listOf(SAHABAT_KOPI, MITRA_SETIA, PATRON_UTAMA, LEGENDA_SUPERSHIFT)

    fun fromDonation(donationCount: Int, donationCoinsEarned: Int): DonorStatus {
      val countScore =
        when {
          donationCount <= 0 -> 0
          donationCount <= 2 -> donationCount * 5
          donationCount <= 5 -> 15
          donationCount <= 10 -> 55
          donationCount <= 15 -> 100
          else -> 150
        }
      val effectiveScore = maxOf(donationCoinsEarned, countScore)
      return when {
        effectiveScore < SAHABAT_KOPI.minDonationCoins -> NONE
        effectiveScore < MITRA_SETIA.minDonationCoins -> SAHABAT_KOPI
        effectiveScore < PATRON_UTAMA.minDonationCoins -> MITRA_SETIA
        effectiveScore < LEGENDA_SUPERSHIFT.minDonationCoins -> PATRON_UTAMA
        else -> LEGENDA_SUPERSHIFT
      }
    }

    fun fromDonationCount(count: Int): DonorStatus = fromDonation(count, 0)

    fun nextLevelFor(current: DonorStatus): DonorStatus? =
      when (current) {
        NONE -> SAHABAT_KOPI
        SAHABAT_KOPI -> MITRA_SETIA
        MITRA_SETIA -> PATRON_UTAMA
        PATRON_UTAMA -> LEGENDA_SUPERSHIFT
        LEGENDA_SUPERSHIFT -> null
      }
  }
}

object CoinCosts {
  const val INITIAL_INSTALL_COINS = 10
  const val CHANGE_SHIFT_PATTERN = 1
  const val MODIFY_SALARY_OR_ALLOWANCE = 1
  const val EXPORT_OR_PRINT_REPORT = 1
  const val GENERATE_SCHEDULE = 1
  const val UNLOCK_IOS_AURORA = 10
  const val IOS_AURORA_TRIAL_MILLIS = 12L * 3600L * 1000L
  const val UNLOCK_PREMIUM_THEME = UNLOCK_IOS_AURORA
  const val PREMIUM_THEME_TRIAL_MILLIS = IOS_AURORA_TRIAL_MILLIS

  const val REWARD_COFFEE = 5
  const val REWARD_MEAL = 12
  const val REWARD_CHAMPION = 28
}

object MembershipAccess {
  // Saat ini semua fitur SuperShift dibuka gratis untuk seluruh pengguna;
  // hanya tombol Donasi, Koin, & lencana Level Donatur yang ditampilkan.
  const val ALL_FEATURES_FREE = true

  fun canUseHorizon(tier: MembershipTier, horizon: ScheduleHorizon): Boolean = true

  fun canExportPdf(tier: MembershipTier): Boolean = true

  fun canAddMoreAllowances(tier: MembershipTier, currentCount: Int): Boolean = true

  fun canUseCustomCutoff(tier: MembershipTier): Boolean = true

  fun canUseTaxAndBpjs(tier: MembershipTier): Boolean = true

  fun canBulkGenerateReminders(tier: MembershipTier): Boolean = true

  fun canUseThemePreset(tier: MembershipTier, preset: AppThemePreset): Boolean = true

  fun subscriberThankYouMessage(tier: MembershipTier): String? = null
}

object BillingProductIds {
  const val PREMIUM_MONTHLY = "shiftkarya_premium_monthly"
  const val PREMIUM_LIFETIME = "shiftkarya_premium_lifetime"

  const val DONATE_COFFEE = "shiftkarya_donate_coffee"
  const val DONATE_MEAL = "shiftkarya_donate_meal"
  const val DONATE_CHAMPION = "shiftkarya_donate_champion"

  val ALL_DONATION_IDS = listOf(DONATE_COFFEE, DONATE_MEAL, DONATE_CHAMPION)

  fun coinsForProduct(productId: String): Int =
    when (productId) {
      DONATE_COFFEE -> CoinCosts.REWARD_COFFEE
      DONATE_MEAL -> CoinCosts.REWARD_MEAL
      DONATE_CHAMPION -> CoinCosts.REWARD_CHAMPION
      else -> 0
    }

  fun coinsForProducts(productIds: Collection<String>): Int =
    productIds.sumOf { coinsForProduct(it) }.coerceAtLeast(0)
}

data class DonationTierSpec(
  val productId: String,
  val title: String,
  val subtitle: String,
  val suggestedPriceLabel: String,
  val coinsReward: Int,
)

val DEFAULT_DONATION_TIERS =
  listOf(
    DonationTierSpec(
      productId = BillingProductIds.DONATE_COFFEE,
      title = "Traktir Kopi",
      subtitle = "Traktir Developer Secangkir Kopi agar Kuat Begadang",
      suggestedPriceLabel = "Rp 15.000",
      coinsReward = CoinCosts.REWARD_COFFEE,
    ),
    DonationTierSpec(
      productId = BillingProductIds.DONATE_MEAL,
      title = "Bantu Biaya Server",
      subtitle = "Bantu biaya server sinkronisasi & pemeliharaan (+12 Koin)",
      suggestedPriceLabel = "Rp 35.000",
      coinsReward = CoinCosts.REWARD_MEAL,
    ),
    DonationTierSpec(
      productId = BillingProductIds.DONATE_CHAMPION,
      title = "Supporter Spesial",
      subtitle = "Dukungan penuh agar SuperShift terus berkembang (+28 Koin)",
      suggestedPriceLabel = "Rp 75.000",
      coinsReward = CoinCosts.REWARD_CHAMPION,
    ),
  )

data class BillingUiState(
  val isBillingConnected: Boolean = false,
  val isLoadingProducts: Boolean = false,
  val monthlyPriceText: String? = null,
  val lifetimePriceText: String? = null,
  val donationPrices: Map<String, String> = emptyMap(),
  val hasPendingPurchase: Boolean = false,
  val statusMessage: String? = null,
)
