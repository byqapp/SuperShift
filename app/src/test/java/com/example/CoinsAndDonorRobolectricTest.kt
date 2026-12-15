package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.BillingProductIds
import com.example.data.model.CoinCosts
import com.example.data.model.DonorStatus
import com.example.data.model.ScheduleHorizon
import com.example.data.model.ShiftDate
import com.example.data.model.ThemePreferenceMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.CoinsScreen
import com.example.ui.theme.ShiftKaryaTheme
import com.example.ui.viewmodel.CalendarUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class CoinsAndDonorRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun preferencesRepository_initializes10Coins_grantsDonationCoins_andSpendsSafely() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UserPreferencesRepository(context)
    prefs.resetPreferencesForAccountSwitch("coin_test_uid")

    val initial = prefs.userSettings.first()
    assertEquals(10, CoinCosts.INITIAL_INSTALL_COINS)
    assertEquals(CoinCosts.INITIAL_INSTALL_COINS, initial.coinBalance)
    assertEquals(CoinCosts.INITIAL_INSTALL_COINS, initial.totalCoinsEarned)
    assertEquals(0, initial.totalCoinsSpent)
    assertEquals(0, initial.donationCoinsEarned)
    assertEquals(DonorStatus.NONE, DonorStatus.fromDonation(initial.donationCount, initial.donationCoinsEarned))

    // Traktir Kopi (+5) -> total donasi 5 (belum mencapai Teman Ngopi 15+)
    prefs.grantDonationCoins(BillingProductIds.coinsForProduct(BillingProductIds.DONATE_COFFEE))
    val afterCoffee = prefs.userSettings.first()
    assertEquals(15, afterCoffee.coinBalance)
    assertEquals(15, afterCoffee.totalCoinsEarned)
    assertEquals(5, afterCoffee.donationCoinsEarned)
    assertEquals(
      DonorStatus.NONE,
      DonorStatus.fromDonation(afterCoffee.donationCount, afterCoffee.donationCoinsEarned),
    )

    // Bantu Biaya Server (+12 -> total donasi 17) -> Teman Ngopi (15+)
    prefs.grantDonationCoins(BillingProductIds.coinsForProduct(BillingProductIds.DONATE_MEAL))
    val afterMeal = prefs.userSettings.first()
    assertEquals(27, afterMeal.coinBalance)
    assertEquals(17, afterMeal.donationCoinsEarned)
    assertEquals(
      DonorStatus.SAHABAT_KOPI,
      DonorStatus.fromDonation(afterMeal.donationCount, afterMeal.donationCoinsEarned),
    )
    assertEquals("Teman Ngopi", DonorStatus.SAHABAT_KOPI.label)

    // Supporter Spesial + Bantu Biaya Server (+28 + +12 = 57) -> Mitra Setia (55+)
    prefs.grantDonationCoins(BillingProductIds.coinsForProduct(BillingProductIds.DONATE_CHAMPION))
    prefs.grantDonationCoins(BillingProductIds.coinsForProduct(BillingProductIds.DONATE_MEAL))
    val afterMitra = prefs.userSettings.first()
    assertEquals(67, afterMitra.coinBalance)
    assertEquals(57, afterMitra.donationCoinsEarned)
    assertEquals(
      DonorStatus.MITRA_SETIA,
      DonorStatus.fromDonation(afterMitra.donationCount, afterMitra.donationCoinsEarned),
    )

    // +56 lagi -> total donasi 113 -> Si Paling Loyal (100+)
    prefs.grantDonationCoins(56)
    val afterPatron = prefs.userSettings.first()
    assertEquals(113, afterPatron.donationCoinsEarned)
    assertEquals(
      DonorStatus.PATRON_UTAMA,
      DonorStatus.fromDonation(afterPatron.donationCount, afterPatron.donationCoinsEarned),
    )
    assertEquals("Si Paling Loyal", DonorStatus.PATRON_UTAMA.label)

    // +40 lagi -> total donasi 153 -> Yang Terbaik (150+)
    prefs.grantDonationCoins(40)
    val afterLegend = prefs.userSettings.first()
    assertEquals(153, afterLegend.donationCoinsEarned)
    assertEquals(
      DonorStatus.LEGENDA_SUPERSHIFT,
      DonorStatus.fromDonation(afterLegend.donationCount, afterLegend.donationCoinsEarned),
    )
    assertEquals("Yang Terbaik", DonorStatus.LEGENDA_SUPERSHIFT.label)
    assertEquals("The Best", DonorStatus.LEGENDA_SUPERSHIFT.labelEn)

    // Spend 1 coin succeeds (total coins now 67 + 56 + 40 = 163)
    assertTrue(prefs.spendCoins(1))
    val afterSpendOne = prefs.userSettings.first()
    assertEquals(162, afterSpendOne.coinBalance)
    assertEquals(1, afterSpendOne.totalCoinsSpent)
    assertEquals(163, afterSpendOne.totalCoinsEarned)

    // Trying to spend more than remaining fails cleanly without mutating balance
    assertFalse(prefs.spendCoins(200))
    assertEquals(162, prefs.userSettings.first().coinBalance)
  }

  @Test
  fun coinsScreen_displaysBalanceStats_donationRewards_andAll4DonorBadgeLevels() {
    val settings =
      UserSettings(
        rotationStartDate = ShiftDate(2026, 11, 1),
        scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
        basicSalary = 5_000_000L,
        payrollCutoffDay = 1,
        enableBpjsKesehatan = false,
        enableBpjsJht = false,
        enableBpjsJp = false,
        enablePph21 = false,
        themeMode = ThemePreferenceMode.LIGHT,
        userName = "Rezki",
        userAge = "",
        customGreeting = "",
        defaultReminderMinutesBefore = 60,
        lastSyncStatus = "Tersinkronisasi",
        donationCount = 2,
        coinBalance = 14,
        totalCoinsEarned = 27,
        totalCoinsSpent = 13,
        donationCoinsEarned = 17,
        appLanguage = AppLanguage.INDONESIAN,
      )
    val uiState = CalendarUiState(settings = settings)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.LIGHT) {
          CoinsScreen(
            uiState = uiState,
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onShowFeedback = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("coins_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_balance_value").assertIsDisplayed()
    composeTestRule.onNodeWithText("14").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_total_accumulated_value").assertIsDisplayed()
    composeTestRule.onNodeWithText("27").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_active_donor_badge").assertIsDisplayed()

    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_donate_btn_${BillingProductIds.DONATE_CHAMPION}"))
    composeTestRule.onNodeWithText("Traktir Developer Secangkir Kopi agar Kuat Begadang").assertIsDisplayed()
    composeTestRule.onNodeWithText("Bantu Biaya Server").assertIsDisplayed()
    composeTestRule.onNodeWithText("+5 Koin").assertIsDisplayed()
    composeTestRule.onNodeWithText("+12 Koin").assertIsDisplayed()
    composeTestRule.onNodeWithText("+28 Koin").assertIsDisplayed()

    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("donor_level_card_4"))
    composeTestRule.onNodeWithText("Reward For Donatur").assertIsDisplayed()
    composeTestRule.onNode(
      hasTestTag("donor_level_card_1") and hasAnyDescendant(hasText("Teman Ngopi", substring = true))
    ).assertIsDisplayed()
    composeTestRule.onNode(
      hasTestTag("donor_level_card_2") and hasAnyDescendant(hasText("Mitra Setia", substring = true))
    ).assertIsDisplayed()
    composeTestRule.onNode(
      hasTestTag("donor_level_card_3") and hasAnyDescendant(hasText("Si Paling Loyal", substring = true))
    ).assertIsDisplayed()
    composeTestRule.onNode(
      hasTestTag("donor_level_card_4") and hasAnyDescendant(hasText("Yang Terbaik", substring = true))
    ).assertIsDisplayed()
    composeTestRule.onNodeWithText("Lv. 1", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("LV.4", substring = true).assertDoesNotExist()

    composeTestRule.onNodeWithTag("coins_screen_list")
      .performScrollToNode(hasTestTag("coins_usage_guide_card"))
    composeTestRule.onNodeWithTag("coins_usage_guide_card").assertIsDisplayed()
  }

  @Test
  fun coinsScreen_verifiedOwnerGetsUnlimitedCoinsAndTopDonorBadge() {
    val ownerEmail = com.example.data.model.DeveloperConfig.DEVELOPER_EMAIL
    val ownerSession =
      com.example.data.model.StaffSessionResponse(
        authorized = true,
        uid = "owner-uid",
        email = ownerEmail,
        emailVerified = true,
        accountStatus = com.example.data.model.UserAccountStatus.ACTIVE,
        role = com.example.data.model.DevRole.OWNER_DEVELOPER,
        adminStatus = com.example.data.model.StaffAdminStatus.ACTIVE,
        permissions = com.example.data.model.AdminPermission.entries.toSet(),
        isOwner = true,
        canAccessDeveloperCenter = true,
        isRestricted = false,
        restrictions = com.example.data.model.SessionAccountRestrictions.normalActive(canAccessDeveloperCenter = true),
      )
    val sessionValidation = com.example.data.model.StaffSessionValidationState.Authorized(ownerSession)
    val uiState =
      CalendarUiState(
        isDeveloperAccount = true,
        userEmail = ownerEmail,
        sessionState = sessionValidation,
        sessionAccess =
          com.example.domain.SessionAccessSnapshot(
            phase = com.example.domain.SessionAccessPhase.ACTIVE,
            isSessionVerified = true,
            canAccessDeveloperCenter = true,
            canSyncCloud = true,
          ),
        developerCenterState =
          com.example.data.model.DeveloperCenterUiState(
            access =
              com.example.data.model.DeveloperCenterAccess.fromStaffSession(
                validationState = sessionValidation,
                activeUid = "owner-uid",
                emailFallback = ownerEmail,
              )
          ),
        settings =
          UserSettings(
            rotationStartDate = ShiftDate(2026, 11, 1),
            scheduleHorizon = ScheduleHorizon.THREE_MONTHS,
            basicSalary = 5_000_000L,
            payrollCutoffDay = 1,
            enableBpjsKesehatan = false,
            enableBpjsJht = false,
            enableBpjsJp = false,
            enablePph21 = false,
            themeMode = ThemePreferenceMode.DARK,
            userName = "Owner",
            userAge = "",
            customGreeting = "",
            defaultReminderMinutesBefore = 60,
            lastSyncStatus = "Tersinkronisasi",
            coinBalance = 10,
            donationCount = 0,
            donationCoinsEarned = 0,
          ),
      )
    assertTrue(uiState.isVerifiedOwnerDeveloper)
    assertTrue(uiState.hasUnlimitedCoins)
    assertEquals(DonorStatus.LEGENDA_SUPERSHIFT, uiState.effectiveDonorStatus)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.INDONESIAN)) {
        ShiftKaryaTheme(themeMode = ThemePreferenceMode.DARK) {
          CoinsScreen(
            uiState = uiState,
            onPurchaseDonation = { _, _ -> },
            onRestorePurchases = {},
            onShowFeedback = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("coins_balance_value").assertIsDisplayed().assertTextContains("∞")
    composeTestRule.onNodeWithTag("coins_total_accumulated_value").assertIsDisplayed().assertTextContains("∞")
    composeTestRule.onNodeWithText("Unlimited (Owner)").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coins_active_donor_badge").assertIsDisplayed()
  }
}
