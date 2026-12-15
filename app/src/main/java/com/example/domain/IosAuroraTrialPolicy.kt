package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.data.local.UserSettings
import com.example.data.model.AppThemePreset
import com.example.data.model.CoinCosts
import com.example.ui.theme.AppThemeId
import java.util.Locale

@Immutable
data class IosAuroraAccessState(
  val isEnabled: Boolean = false,
  val isOwnerUnlimited: Boolean = false,
  val isPermanentlyUnlocked: Boolean = false,
  val trialStartedAtMillis: Long = 0L,
  val isTrialActive: Boolean = false,
  val isLocked: Boolean = false,
  val remainingTrialMillis: Long = 0L,
  val isEffectivelyActive: Boolean = false,
  val unlockCostCoins: Int = CoinCosts.UNLOCK_IOS_AURORA,
) {
  val hasNeverStartedTrial: Boolean
    get() = trialStartedAtMillis <= 0L && !isPermanentlyUnlocked && !isOwnerUnlimited
}

object IosAuroraTrialPolicy {

  fun evaluateRaw(
    enabledFlag: Boolean,
    trialStartedAtMillis: Long,
    unlocked: Boolean,
    isVerifiedOwnerDeveloper: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): IosAuroraAccessState {
    if (isVerifiedOwnerDeveloper) {
      return IosAuroraAccessState(
        isEnabled = enabledFlag,
        isOwnerUnlimited = true,
        isPermanentlyUnlocked = true,
        trialStartedAtMillis = trialStartedAtMillis,
        isTrialActive = false,
        isLocked = false,
        remainingTrialMillis = 0L,
        isEffectivelyActive = enabledFlag,
        unlockCostCoins = 0,
      )
    }

    if (unlocked) {
      return IosAuroraAccessState(
        isEnabled = enabledFlag,
        isOwnerUnlimited = false,
        isPermanentlyUnlocked = true,
        trialStartedAtMillis = trialStartedAtMillis,
        isTrialActive = false,
        isLocked = false,
        remainingTrialMillis = 0L,
        isEffectivelyActive = enabledFlag,
        unlockCostCoins = CoinCosts.UNLOCK_IOS_AURORA,
      )
    }

    val startedAt = trialStartedAtMillis
    if (startedAt <= 0L) {
      return IosAuroraAccessState(
        isEnabled = false,
        isOwnerUnlimited = false,
        isPermanentlyUnlocked = false,
        trialStartedAtMillis = 0L,
        isTrialActive = false,
        isLocked = false,
        remainingTrialMillis = CoinCosts.IOS_AURORA_TRIAL_MILLIS,
        isEffectivelyActive = false,
        unlockCostCoins = CoinCosts.UNLOCK_IOS_AURORA,
      )
    }

    val elapsed = (nowMillis - startedAt).coerceAtLeast(0L)
    val remaining = (CoinCosts.IOS_AURORA_TRIAL_MILLIS - elapsed).coerceAtLeast(0L)
    val trialActive = remaining > 0L
    val locked = !trialActive

    return IosAuroraAccessState(
      isEnabled = enabledFlag && trialActive,
      isOwnerUnlimited = false,
      isPermanentlyUnlocked = false,
      trialStartedAtMillis = startedAt,
      isTrialActive = trialActive,
      isLocked = locked,
      remainingTrialMillis = remaining,
      isEffectivelyActive = enabledFlag && trialActive,
      unlockCostCoins = CoinCosts.UNLOCK_IOS_AURORA,
    )
  }

  fun evaluate(
    settings: UserSettings,
    isVerifiedOwnerDeveloper: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): IosAuroraAccessState =
    evaluateRaw(
      enabledFlag = settings.iosAuroraEnabled,
      trialStartedAtMillis = settings.iosAuroraTrialStartedAtMillis,
      unlocked = settings.iosAuroraUnlocked,
      isVerifiedOwnerDeveloper = isVerifiedOwnerDeveloper,
      nowMillis = nowMillis,
    )

  fun formatRemaining(remainingMillis: Long, isEnglish: Boolean): String {
    val safeMillis = remainingMillis.coerceAtLeast(0L)
    val totalMinutes = ((safeMillis + 59_999L) / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (isEnglish) {
      String.format(Locale.US, "%dh %02dm left", hours, minutes)
    } else {
      String.format(Locale.US, "%dj %02dm tersisa", hours, minutes)
    }
  }
}

object PremiumThemeTrialPolicy {

  val LIMITED_THEME_IDS: List<AppThemeId> =
    listOf(
      AppThemeId.IOS_AURORA,
      AppThemeId.INDUSTRIAL_COMMAND,
      AppThemeId.PASTEL_DREAM,
      AppThemeId.OBSIDIAN_YELLOW_GLASS,
    )

  fun isLimitedTheme(themeId: AppThemeId): Boolean = themeId in LIMITED_THEME_IDS

  fun presetFor(themeId: AppThemeId): AppThemePreset =
    when (themeId) {
      AppThemeId.INDUSTRIAL_COMMAND -> AppThemePreset.INDUSTRIAL_COMMAND
      AppThemeId.PASTEL_DREAM -> AppThemePreset.PASTEL_DREAM
      AppThemeId.OBSIDIAN_YELLOW_GLASS -> AppThemePreset.OBSIDIAN_YELLOW_GLASS
      AppThemeId.IOS_AURORA, AppThemeId.DEFAULT -> AppThemePreset.DEFAULT
    }

  fun themeIdFor(preset: AppThemePreset, iosAuroraEnabled: Boolean): AppThemeId =
    AppThemeId.resolve(preset, iosAuroraEnabled)

  fun evaluateTheme(
    themeId: AppThemeId,
    settings: UserSettings,
    isVerifiedOwnerDeveloper: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): IosAuroraAccessState =
    when (themeId) {
      AppThemeId.IOS_AURORA ->
        IosAuroraTrialPolicy.evaluate(settings, isVerifiedOwnerDeveloper, nowMillis)
      AppThemeId.INDUSTRIAL_COMMAND ->
        IosAuroraTrialPolicy.evaluateRaw(
          enabledFlag = !settings.iosAuroraEnabled && settings.themePreset == AppThemePreset.INDUSTRIAL_COMMAND,
          trialStartedAtMillis = settings.industrialTrialStartedAtMillis,
          unlocked = settings.industrialUnlocked,
          isVerifiedOwnerDeveloper = isVerifiedOwnerDeveloper,
          nowMillis = nowMillis,
        )
      AppThemeId.PASTEL_DREAM ->
        IosAuroraTrialPolicy.evaluateRaw(
          enabledFlag = !settings.iosAuroraEnabled && settings.themePreset == AppThemePreset.PASTEL_DREAM,
          trialStartedAtMillis = settings.pastelTrialStartedAtMillis,
          unlocked = settings.pastelUnlocked,
          isVerifiedOwnerDeveloper = isVerifiedOwnerDeveloper,
          nowMillis = nowMillis,
        )
      AppThemeId.OBSIDIAN_YELLOW_GLASS ->
        IosAuroraTrialPolicy.evaluateRaw(
          enabledFlag = !settings.iosAuroraEnabled && settings.themePreset == AppThemePreset.OBSIDIAN_YELLOW_GLASS,
          trialStartedAtMillis = settings.obsidianTrialStartedAtMillis,
          unlocked = settings.obsidianUnlocked,
          isVerifiedOwnerDeveloper = isVerifiedOwnerDeveloper,
          nowMillis = nowMillis,
        )
      AppThemeId.DEFAULT ->
        IosAuroraAccessState(
          isEnabled = !settings.iosAuroraEnabled && settings.themePreset == AppThemePreset.DEFAULT,
          isOwnerUnlimited = isVerifiedOwnerDeveloper,
          isPermanentlyUnlocked = true,
          isEffectivelyActive = !settings.iosAuroraEnabled && settings.themePreset == AppThemePreset.DEFAULT,
          unlockCostCoins = 0,
        )
    }

  fun evaluateAll(
    settings: UserSettings,
    isVerifiedOwnerDeveloper: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): Map<AppThemeId, IosAuroraAccessState> =
    LIMITED_THEME_IDS.associateWith { themeId ->
      evaluateTheme(themeId, settings, isVerifiedOwnerDeveloper, nowMillis)
    }

  /**
   * Resolves the effective (themePreset, iosAuroraEnabled) pair after enforcing 12h trials & locks.
   * Never alters the user's display mode (Dark/Light).
   */
  fun resolveEffectiveTheme(
    settings: UserSettings,
    isVerifiedOwnerDeveloper: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): Pair<AppThemePreset, Boolean> {
    if (settings.iosAuroraEnabled) {
      val auroraState = evaluateTheme(AppThemeId.IOS_AURORA, settings, isVerifiedOwnerDeveloper, nowMillis)
      return if (auroraState.isEffectivelyActive) AppThemePreset.DEFAULT to true else AppThemePreset.DEFAULT to false
    }
    if (settings.themePreset.isLimitedPremiumTheme()) {
      val themeId = AppThemeId.resolve(settings.themePreset, iosAuroraEnabled = false)
      val state = evaluateTheme(themeId, settings, isVerifiedOwnerDeveloper, nowMillis)
      return if (state.isEffectivelyActive) settings.themePreset to false else AppThemePreset.DEFAULT to false
    }
    return settings.themePreset to false
  }
}
