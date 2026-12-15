package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.BillingProductIds
import com.example.data.model.BillingUiState
import com.example.data.model.MembershipTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlayBillingManager(
  context: Context,
  private val prefsRepository: UserPreferencesRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _billingState = MutableStateFlow(BillingUiState())
  val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val events: SharedFlow<String> = _events.asSharedFlow()

  private var productDetailsMap: MutableMap<String, ProductDetails> = mutableMapOf()
  private var subsQuerySucceeded = false
  private var inAppQuerySucceeded = false
  private var hasActiveMonthlySub = false
  private var hasActiveLifetimeInApp = false
  private val processedDonationTokens = mutableSetOf<String>()

  @Volatile var onLocalBillingUpdated: (() -> Unit)? = null
  @Volatile var onDonationConsumed: ((productId: String, coinsGranted: Int) -> Unit)? = null

  private val billingClient: BillingClient =
    BillingClient.newBuilder(context.applicationContext)
      .setListener { billingResult, purchases ->
        handlePurchasesUpdate(billingResult, purchases)
      }
      .enablePendingPurchases(
        PendingPurchasesParams.newBuilder()
          .enableOneTimeProducts()
          .enablePrepaidPlans()
          .build()
      )
      .enableAutoServiceReconnection()
      .build()

  fun startConnection() {
    if (billingClient.isReady) {
      queryAvailableProducts()
      refreshPurchases()
      return
    }
    _billingState.update { it.copy(isLoadingProducts = true) }
    billingClient.startConnection(
      object : BillingClientStateListener {
        override fun onBillingSetupFinished(billingResult: BillingResult) {
          if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _billingState.update {
              it.copy(
                isBillingConnected = true,
                isLoadingProducts = false,
                statusMessage = null,
              )
            }
            queryAvailableProducts()
            refreshPurchases()
          } else {
            _billingState.update {
              it.copy(
                isBillingConnected = false,
                isLoadingProducts = false,
                statusMessage = "Layanan Google Play Billing belum tersedia (${billingResult.debugMessage})",
              )
            }
          }
        }

        override fun onBillingServiceDisconnected() {
          _billingState.update {
            it.copy(
              isBillingConnected = false,
              statusMessage = "Koneksi Google Play Billing terputus sementara",
            )
          }
        }
      }
    )
  }

  fun queryAvailableProducts() {
    if (!billingClient.isReady) return
    _billingState.update { it.copy(isLoadingProducts = true) }

    val subsProducts =
      listOf(
        QueryProductDetailsParams.Product.newBuilder()
          .setProductId(BillingProductIds.PREMIUM_MONTHLY)
          .setProductType(BillingClient.ProductType.SUBS)
          .build()
      )
    val inAppProducts =
      (listOf(BillingProductIds.PREMIUM_LIFETIME) + BillingProductIds.ALL_DONATION_IDS).map { id ->
        QueryProductDetailsParams.Product.newBuilder()
          .setProductId(id)
          .setProductType(BillingClient.ProductType.INAPP)
          .build()
      }

    billingClient.queryProductDetailsAsync(
      QueryProductDetailsParams.newBuilder().setProductList(subsProducts).build()
    ) { billingResult, result ->
      if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
        result.productDetailsList.forEach { details ->
          productDetailsMap[details.productId] = details
        }
        val monthlyPrice =
          productDetailsMap[BillingProductIds.PREMIUM_MONTHLY]
            ?.subscriptionOfferDetails
            ?.firstOrNull()
            ?.pricingPhases
            ?.pricingPhaseList
            ?.firstOrNull()
            ?.formattedPrice
        _billingState.update {
          it.copy(isLoadingProducts = false, monthlyPriceText = monthlyPrice)
        }
      } else {
        _billingState.update { it.copy(isLoadingProducts = false) }
      }
    }

    billingClient.queryProductDetailsAsync(
      QueryProductDetailsParams.newBuilder().setProductList(inAppProducts).build()
    ) { billingResult, result ->
      if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
        result.productDetailsList.forEach { details ->
          productDetailsMap[details.productId] = details
        }
        val lifetimePrice =
          productDetailsMap[BillingProductIds.PREMIUM_LIFETIME]
            ?.oneTimePurchaseOfferDetails
            ?.formattedPrice
        val donationPrices =
          BillingProductIds.ALL_DONATION_IDS.mapNotNull { id ->
            productDetailsMap[id]?.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
              id to price
            }
          }.toMap()
        _billingState.update {
          it.copy(
            isLoadingProducts = false,
            lifetimePriceText = lifetimePrice,
            donationPrices = donationPrices,
          )
        }
      } else {
        _billingState.update { it.copy(isLoadingProducts = false) }
      }
    }
  }

  fun refreshPurchases(notifyUser: Boolean = false) {
    if (!billingClient.isReady) {
      if (notifyUser) {
        _events.tryEmit("Google Play Billing belum terhubung di perangkat ini.")
      }
      startConnection()
      return
    }

    subsQuerySucceeded = false
    inAppQuerySucceeded = false
    hasActiveMonthlySub = false
    hasActiveLifetimeInApp = false

    billingClient.queryPurchasesAsync(
      QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
    ) { result, purchases ->
      if (result.responseCode == BillingClient.BillingResponseCode.OK) {
        subsQuerySucceeded = true
        processPurchaseList(purchases, isSub = true)
      }
      syncVerifiedEntitlement(notifyUser)
    }

    billingClient.queryPurchasesAsync(
      QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
    ) { result, purchases ->
      if (result.responseCode == BillingClient.BillingResponseCode.OK) {
        inAppQuerySucceeded = true
        processPurchaseList(purchases, isSub = false)
      }
      syncVerifiedEntitlement(notifyUser)
    }
  }

  fun launchPurchase(activity: Activity, productId: String) {
    if (!billingClient.isReady) {
      startConnection()
      _events.tryEmit(
        "Menghubungkan ke Google Play Billing. Pastikan aplikasi terpasang dari Play Store (Internal Testing) dan akun masuk Google."
      )
      return
    }

    val details = productDetailsMap[productId]
    if (details == null) {
      queryAvailableProducts()
      _events.tryEmit(
        "Produk \"$productId\" belum tersedia dari Google Play Console. Daftarkan ID produk di Play Console & uji melalui Internal Testing."
      )
      return
    }

    val productParamsBuilder =
      BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)

    if (details.productType == BillingClient.ProductType.SUBS) {
      val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
      if (offerToken.isNullOrBlank()) {
        _events.tryEmit("Penawaran langganan bulanan belum dikonfigurasi di Play Console.")
        return
      }
      productParamsBuilder.setOfferToken(offerToken)
    }

    val flowParams =
      BillingFlowParams.newBuilder()
        .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
        .build()

    val result = billingClient.launchBillingFlow(activity, flowParams)
    if (result.responseCode != BillingClient.BillingResponseCode.OK) {
      _events.tryEmit("Gagal membuka pembayaran Google Play: ${result.debugMessage}")
    }
  }

  private fun handlePurchasesUpdate(
    billingResult: BillingResult,
    purchases: List<Purchase>?,
  ) {
    when (billingResult.responseCode) {
      BillingClient.BillingResponseCode.OK -> {
        if (!purchases.isNullOrEmpty()) {
          processPurchaseList(purchases, isSub = false)
          // Re-query both SUBS and INAPP for authoritative entitlement state
          refreshPurchases(notifyUser = false)
        }
      }
      BillingClient.BillingResponseCode.USER_CANCELED -> {
        _events.tryEmit("Pembayaran dibatalkan.")
      }
      BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
        refreshPurchases(notifyUser = true)
      }
      else -> {
        _events.tryEmit("Status pembayaran Google Play: ${billingResult.debugMessage}")
      }
    }
  }

  private fun processPurchaseList(purchases: List<Purchase>, isSub: Boolean) {
    var hasPending = false
    purchases.forEach { purchase ->
      when (purchase.purchaseState) {
        Purchase.PurchaseState.PENDING -> {
          hasPending = true
        }
        Purchase.PurchaseState.PURCHASED -> {
          val products = purchase.products
          if (products.contains(BillingProductIds.PREMIUM_LIFETIME)) {
            hasActiveLifetimeInApp = true
            acknowledgeIfNeeded(purchase, "Terima kasih! Premium Sekali Bayar aktif.")
          } else if (products.contains(BillingProductIds.PREMIUM_MONTHLY) || isSub) {
            hasActiveMonthlySub = true
            acknowledgeIfNeeded(purchase, "Terima kasih! Langganan Premium Bulanan aktif.")
          } else if (products.any { it in BillingProductIds.ALL_DONATION_IDS }) {
            consumeDonationPurchase(purchase)
          }
        }
        else -> {}
      }
    }
    _billingState.update { it.copy(hasPendingPurchase = hasPending) }
  }

  private fun acknowledgeIfNeeded(purchase: Purchase, successMsg: String) {
    if (purchase.isAcknowledged) return
    val params =
      AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
    billingClient.acknowledgePurchase(params) { result ->
      if (result.responseCode == BillingClient.BillingResponseCode.OK) {
        _events.tryEmit(successMsg)
      }
    }
  }

  private fun consumeDonationPurchase(purchase: Purchase) {
    val token = purchase.purchaseToken
    if (!processedDonationTokens.add(token)) return
    val earnedCoins =
      BillingProductIds.coinsForProducts(purchase.products).takeIf { it > 0 }
        ?: com.example.data.model.CoinCosts.REWARD_COFFEE
    val params = ConsumeParams.newBuilder().setPurchaseToken(token).build()
    billingClient.consumeAsync(params) { result, _ ->
      if (result.responseCode == BillingClient.BillingResponseCode.OK) {
        val primaryProductId =
          purchase.products.firstOrNull { it in BillingProductIds.ALL_DONATION_IDS }
            ?: BillingProductIds.DONATE_COFFEE
        scope.launch {
          prefsRepository.grantDonationCoins(earnedCoins)
          onLocalBillingUpdated?.invoke()
          onDonationConsumed?.invoke(primaryProductId, earnedCoins)
        }
        _events.tryEmit(
          "Terima kasih banyak atas donasi Anda! +$earnedCoins Koin ditambahkan ke akun SuperShift."
        )
      } else {
        processedDonationTokens.remove(token)
      }
    }
  }

  private fun syncVerifiedEntitlement(notifyUser: Boolean) {
    if (!subsQuerySucceeded || !inAppQuerySucceeded) return
    val resolvedTier =
      when {
        hasActiveLifetimeInApp -> MembershipTier.PREMIUM_LIFETIME
        hasActiveMonthlySub -> MembershipTier.PREMIUM_MONTHLY
        else -> MembershipTier.FREE
      }
    scope.launch {
      prefsRepository.updateMembershipTier(resolvedTier)
      onLocalBillingUpdated?.invoke()
      if (notifyUser) {
        _events.tryEmit(
          if (resolvedTier.isPremium) "Status dipulihkan: ${resolvedTier.label} aktif!"
          else "Tidak ditemukan paket Premium aktif pada akun Google Play ini."
        )
      }
    }
  }
}
