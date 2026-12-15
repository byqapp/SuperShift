package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.LiquidGlassTransparencyLevels
import com.example.data.model.MembershipTier
import com.example.data.model.OtLegalBasis
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtWageComponentMode
import com.example.data.model.ScheduleHorizon
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.SuperShiftReminderSound
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.WorkTimePattern
import com.example.domain.OtCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shiftkarya_prefs")

data class UserSettings(
  val rotationStartDate: ShiftDate,
  val scheduleHorizon: ScheduleHorizon,
  val basicSalary: Long,
  val payrollCutoffDay: Int, // 0 or 1 = 1..akhir bulan; 2..28 = (prev cutoff+1)..cutoff
  val enableBpjsKesehatan: Boolean,
  val enableBpjsJht: Boolean,
  val enableBpjsJp: Boolean,
  val enablePph21: Boolean,
  val themeMode: ThemePreferenceMode,
  val userName: String,
  val userAge: String,
  val customGreeting: String,
  val defaultReminderMinutesBefore: Int,
  val lastSyncStatus: String,
  val membershipTier: MembershipTier = MembershipTier.FREE,
  val donationCount: Int = 0,
  val themePreset: AppThemePreset = AppThemePreset.DEFAULT,
  val textScale: TextScaleOption = TextScaleOption.MEDIUM,
  val showSalaryFeatures: Boolean = true,
  val shiftPatternSystem: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
  val shift62StartPhase: Shift62StartPhase = Shift62StartPhase.PAGI_1,
  val shift62PagiStartMinutes: Int = OtCalculator.DEFAULT_62_PAGI_START,
  val shift62PagiEndMinutes: Int = OtCalculator.DEFAULT_62_PAGI_END,
  val shift62SoreStartMinutes: Int = OtCalculator.DEFAULT_62_SORE_START,
  val shift62SoreEndMinutes: Int = OtCalculator.DEFAULT_62_SORE_END,
  val shift62MalamStartMinutes: Int = OtCalculator.DEFAULT_62_MALAM_START,
  val shift62MalamEndMinutes: Int = OtCalculator.DEFAULT_62_MALAM_END,
  val otPolicy: OtPolicyConfig = OtPolicyConfig(),
  val appLanguage: AppLanguage = AppLanguage.INDONESIAN,
  val liquidGlassEnabled: Boolean = false,
  val liquidGlassTransparencyLevels: LiquidGlassTransparencyLevels = LiquidGlassTransparencyLevels(),
  val coinBalance: Int = com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS,
  val totalCoinsEarned: Int = com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS,
  val totalCoinsSpent: Int = 0,
  val donationCoinsEarned: Int = 0,
  val annualLeaveBaseQuota: Int = 12,
  val monthlyLeaveAccrualEnabled: Boolean = false,
  val monthlyLeaveAccrualDay: Int = 1,
  val monthlyLeaveAccrualAmount: Int = 1,
  val monthlyLeaveAccrualStartDate: ShiftDate = ShiftDate.today().toYearMonth().atDay(1),
  val useCustomShiftMode: Boolean = false,
  val iosAuroraEnabled: Boolean = false,
  val iosAuroraTrialStartedAtMillis: Long = 0L,
  val iosAuroraUnlocked: Boolean = false,
  val industrialTrialStartedAtMillis: Long = 0L,
  val industrialUnlocked: Boolean = false,
  val pastelTrialStartedAtMillis: Long = 0L,
  val pastelUnlocked: Boolean = false,
  val obsidianTrialStartedAtMillis: Long = 0L,
  val obsidianUnlocked: Boolean = false,
  val shift42PagiStartMinutes: Int = OtCalculator.DEFAULT_42_PAGI_START,
  val shift42PagiEndMinutes: Int = OtCalculator.DEFAULT_42_PAGI_END,
  val shift42MalamStartMinutes: Int = OtCalculator.DEFAULT_42_MALAM_START,
  val shift42MalamEndMinutes: Int = OtCalculator.DEFAULT_42_MALAM_END,
  val shift52WorkStartMinutes: Int = OtCalculator.DEFAULT_52_WORK_START,
  val shift52WorkEndMinutes: Int = OtCalculator.DEFAULT_52_WORK_END,
  val shift52WorkBreakMinutes: Int = OtCalculator.DEFAULT_52_WORK_BREAK,
  val selectedGlobalCustomShiftId: String = "",
  val reminderSoundId: String = SuperShiftReminderSound.AURORA_CHIME.id,
  val isShiftScheduleConfigured: Boolean = true,
  val isSalaryConfigured: Boolean = true,
  val setupTutorialCompleted: Boolean = true,
  val homeHeroCardStyle: HomeHeroCardStyle = HomeHeroCardStyle.STANDARD,
  val paydayDayOfMonth: Int = 0, // 0 = not configured, 1..30 = day of month, 31 = end of month
)

class UserPreferencesRepository(private val context: Context) {

  companion object {
    const val REMINDER_PREFS_NAME = "supershift_reminder_prefs"
    const val PREF_KEY_REMINDER_SOUND_ID = "reminder_sound_id"
  }

  private fun mirrorReminderSoundPref(soundId: String) {
    runCatching {
      context
        .getSharedPreferences(REMINDER_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(PREF_KEY_REMINDER_SOUND_ID, SuperShiftReminderSound.fromIdOrDefault(soundId).id)
        .apply()
    }
  }

  private object Keys {
    val ROTATION_START_DATE = stringPreferencesKey("rotation_start_date")
    val SCHEDULE_HORIZON_MONTHS = intPreferencesKey("schedule_horizon_months")
    val BASIC_SALARY = longPreferencesKey("basic_salary")
    val PAYROLL_CUTOFF_DAY = intPreferencesKey("payroll_cutoff_day")
    val ENABLE_BPJS_KESEHATAN = booleanPreferencesKey("enable_bpjs_kesehatan")
    val ENABLE_BPJS_JHT = booleanPreferencesKey("enable_bpjs_jht")
    val ENABLE_BPJS_JP = booleanPreferencesKey("enable_bpjs_jp")
    val ENABLE_PPH21 = booleanPreferencesKey("enable_pph21")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val APP_THEME_PRESET = stringPreferencesKey("app_theme_preset")
    val TEXT_SIZE_SCALE = stringPreferencesKey("text_size_scale")
    val USER_NAME = stringPreferencesKey("user_name")
    val USER_AGE = stringPreferencesKey("user_age")
    val CUSTOM_GREETING = stringPreferencesKey("custom_greeting")
    val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
    val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
    val MEMBERSHIP_TIER = stringPreferencesKey("membership_tier")
    val DONATION_COUNT = intPreferencesKey("donation_count")
    val SHOW_SALARY_FEATURES = booleanPreferencesKey("show_salary_features")
    val SYNCED_OWNER_UID = stringPreferencesKey("synced_owner_uid")

    // Shift 6-2 & OT Policy Keys
    val SHIFT_PATTERN_SYSTEM = stringPreferencesKey("shift_pattern_system")
    val SHIFT_62_START_PHASE = stringPreferencesKey("shift_62_start_phase")
    val SHIFT_62_PAGI_START = intPreferencesKey("shift_62_pagi_start")
    val SHIFT_62_PAGI_END = intPreferencesKey("shift_62_pagi_end")
    val SHIFT_62_SORE_START = intPreferencesKey("shift_62_sore_start")
    val SHIFT_62_SORE_END = intPreferencesKey("shift_62_sore_end")
    val SHIFT_62_MALAM_START = intPreferencesKey("shift_62_malam_start")
    val SHIFT_62_MALAM_END = intPreferencesKey("shift_62_malam_end")

    val OT_LEGAL_BASIS = stringPreferencesKey("ot_legal_basis")
    val OT_WORK_TIME_PATTERN = stringPreferencesKey("ot_work_time_pattern")
    val OT_HOURLY_DIVISOR = intPreferencesKey("ot_hourly_divisor")
    val OT_WAGE_COMPONENT_MODE = stringPreferencesKey("ot_wage_component_mode")
    val OT_INCLUDE_PENDING = booleanPreferencesKey("ot_include_pending")
    val OT_WORKDAY_FIRST_MULT = doublePreferencesKey("ot_workday_first_mult")
    val OT_WORKDAY_NEXT_MULT = doublePreferencesKey("ot_workday_next_mult")
    val OT_SPECIAL_MULT = doublePreferencesKey("ot_special_mult")
    val OT_COMPANY_POLICY_NOTE = stringPreferencesKey("ot_company_policy_note")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
    val GLASS_LEVEL_DEFAULT = floatPreferencesKey("glass_level_default")
    val GLASS_LEVEL_IOS_AURORA = floatPreferencesKey("glass_level_ios_aurora")
    val GLASS_LEVEL_INDUSTRIAL = floatPreferencesKey("glass_level_industrial")
    val GLASS_LEVEL_PASTEL = floatPreferencesKey("glass_level_pastel")
    val GLASS_LEVEL_OBSIDIAN = floatPreferencesKey("glass_level_obsidian")
    val COIN_BALANCE = intPreferencesKey("coin_balance")
    val TOTAL_COINS_EARNED = intPreferencesKey("total_coins_earned")
    val TOTAL_COINS_SPENT = intPreferencesKey("total_coins_spent")
    val DONATION_COINS_EARNED = intPreferencesKey("donation_coins_earned")
    val ANNUAL_LEAVE_BASE_QUOTA = intPreferencesKey("annual_leave_base_quota")
    val MONTHLY_LEAVE_ACCRUAL_ENABLED = booleanPreferencesKey("monthly_leave_accrual_enabled")
    val MONTHLY_LEAVE_ACCRUAL_DAY = intPreferencesKey("monthly_leave_accrual_day")
    val MONTHLY_LEAVE_ACCRUAL_AMOUNT = intPreferencesKey("monthly_leave_accrual_amount")
    val MONTHLY_LEAVE_ACCRUAL_START_DATE = stringPreferencesKey("monthly_leave_accrual_start_date")
    val USE_CUSTOM_SHIFT_MODE = booleanPreferencesKey("use_custom_shift_mode")
    val APP_VERSION_NAME = stringPreferencesKey("app_version_name")
    val APP_VERSION_CODE = intPreferencesKey("app_version_code")
    val IOS_AURORA_ENABLED = booleanPreferencesKey("ios_aurora_enabled")
    val IOS_AURORA_TRIAL_STARTED_AT = longPreferencesKey("ios_aurora_trial_started_at")
    val IOS_AURORA_UNLOCKED = booleanPreferencesKey("ios_aurora_unlocked")
    val INDUSTRIAL_TRIAL_STARTED_AT = longPreferencesKey("industrial_trial_started_at")
    val INDUSTRIAL_UNLOCKED = booleanPreferencesKey("industrial_unlocked")
    val PASTEL_TRIAL_STARTED_AT = longPreferencesKey("pastel_trial_started_at")
    val PASTEL_UNLOCKED = booleanPreferencesKey("pastel_unlocked")
    val OBSIDIAN_TRIAL_STARTED_AT = longPreferencesKey("obsidian_trial_started_at")
    val OBSIDIAN_UNLOCKED = booleanPreferencesKey("obsidian_unlocked")
    val SHIFT_42_PAGI_START = intPreferencesKey("shift_42_pagi_start")
    val SHIFT_42_PAGI_END = intPreferencesKey("shift_42_pagi_end")
    val SHIFT_42_MALAM_START = intPreferencesKey("shift_42_malam_start")
    val SHIFT_42_MALAM_END = intPreferencesKey("shift_42_malam_end")
    val SHIFT_52_WORK_START = intPreferencesKey("shift_52_work_start")
    val SHIFT_52_WORK_END = intPreferencesKey("shift_52_work_end")
    val SHIFT_52_WORK_BREAK = intPreferencesKey("shift_52_work_break")
    val SELECTED_GLOBAL_CUSTOM_SHIFT_ID = stringPreferencesKey("selected_global_custom_shift_id")
    val REMINDER_SOUND_ID = stringPreferencesKey("reminder_sound_id")
    val SHIFT_SCHEDULE_CONFIGURED = booleanPreferencesKey("shift_schedule_configured")
    val SALARY_CONFIGURED = booleanPreferencesKey("salary_configured")
    val SETUP_TUTORIAL_COMPLETED = booleanPreferencesKey("setup_tutorial_completed")
    val HOME_HERO_CARD_STYLE = stringPreferencesKey("home_hero_card_style")
    val PAYDAY_DAY_OF_MONTH = intPreferencesKey("payday_day_of_month")
  }

  val appVersionName: Flow<String> =
    context.dataStore.data.map { prefs ->
      prefs[Keys.APP_VERSION_NAME]?.takeIf { it.isNotBlank() }
        ?: com.example.BuildConfig.VERSION_NAME
    }

  val appVersionCode: Flow<Int> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.APP_VERSION_CODE] ?: com.example.BuildConfig.VERSION_CODE).coerceAtLeast(1)
    }

  val userSettings: Flow<UserSettings> =
    context.dataStore.data.map { prefs -> mapPrefsToSettings(prefs) }

  private fun mapPrefsToSettings(prefs: Preferences): UserSettings {
    val defaultStart = ShiftDate.today().toYearMonth().atDay(1)
    val startDate =
      prefs[Keys.ROTATION_START_DATE]?.let { ShiftDate.parseIso(it) } ?: defaultStart
    val otPolicy =
      OtPolicyConfig(
        legalBasis = OtLegalBasis.fromNameOrDefault(prefs[Keys.OT_LEGAL_BASIS]),
        workTimePattern = WorkTimePattern.fromNameOrDefault(prefs[Keys.OT_WORK_TIME_PATTERN]),
        hourlyDivisor = (prefs[Keys.OT_HOURLY_DIVISOR] ?: 173).coerceIn(1, 500),
        wageComponentMode = OtWageComponentMode.fromNameOrDefault(prefs[Keys.OT_WAGE_COMPONENT_MODE]),
        includePendingOtInCalculation = prefs[Keys.OT_INCLUDE_PENDING] ?: true,
        workdayFirstHourMultiplier = (prefs[Keys.OT_WORKDAY_FIRST_MULT] ?: 1.5).coerceAtLeast(0.0),
        workdayNextHoursMultiplier = (prefs[Keys.OT_WORKDAY_NEXT_MULT] ?: 2.0).coerceAtLeast(0.0),
        companySpecialMultiplier = (prefs[Keys.OT_SPECIAL_MULT] ?: 2.0).coerceAtLeast(0.0),
        companyPolicyNote = prefs[Keys.OT_COMPANY_POLICY_NOTE] ?: "",
      )
    val legacyHasSchedule =
      prefs[Keys.ROTATION_START_DATE] != null ||
        prefs[Keys.SHIFT_PATTERN_SYSTEM] != null ||
        prefs[Keys.USE_CUSTOM_SHIFT_MODE] == true ||
        !prefs[Keys.SELECTED_GLOBAL_CUSTOM_SHIFT_ID].isNullOrBlank()
    val resolvedBasicSalary = (prefs[Keys.BASIC_SALARY] ?: 0L).coerceAtLeast(0L)
    val resolvedShowSalary = prefs[Keys.SHOW_SALARY_FEATURES] ?: true
    val isScheduleConfigured = prefs[Keys.SHIFT_SCHEDULE_CONFIGURED] ?: legacyHasSchedule
    val isSalaryConfigured =
      prefs[Keys.SALARY_CONFIGURED] ?: (resolvedBasicSalary > 0L || !resolvedShowSalary)
    val setupTutorialDone = prefs[Keys.SETUP_TUTORIAL_COMPLETED] ?: isScheduleConfigured
    return UserSettings(
      rotationStartDate = startDate,
      scheduleHorizon = ScheduleHorizon.fromMonths(prefs[Keys.SCHEDULE_HORIZON_MONTHS] ?: 3),
      basicSalary = resolvedBasicSalary,
      payrollCutoffDay = prefs[Keys.PAYROLL_CUTOFF_DAY] ?: 1,
      enableBpjsKesehatan = prefs[Keys.ENABLE_BPJS_KESEHATAN] ?: false,
      enableBpjsJht = prefs[Keys.ENABLE_BPJS_JHT] ?: false,
      enableBpjsJp = prefs[Keys.ENABLE_BPJS_JP] ?: false,
      enablePph21 = prefs[Keys.ENABLE_PPH21] ?: false,
      themeMode =
        prefs[Keys.THEME_MODE]?.let { ThemePreferenceMode.fromNameOrDefault(it) }
          ?: ThemePreferenceMode.AUTO_SYSTEM,
      userName = prefs[Keys.USER_NAME] ?: "",
      userAge = prefs[Keys.USER_AGE] ?: "",
      customGreeting = prefs[Keys.CUSTOM_GREETING] ?: "",
      defaultReminderMinutesBefore = prefs[Keys.DEFAULT_REMINDER_MINUTES] ?: 60,
      lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "Cache offline siap digunakan",
      membershipTier = MembershipTier.fromNameOrDefault(prefs[Keys.MEMBERSHIP_TIER]),
      donationCount = prefs[Keys.DONATION_COUNT] ?: 0,
      themePreset = AppThemePreset.fromNameOrDefault(prefs[Keys.APP_THEME_PRESET]),
      textScale = TextScaleOption.fromNameOrDefault(prefs[Keys.TEXT_SIZE_SCALE]),
      showSalaryFeatures = resolvedShowSalary,
      shiftPatternSystem = ShiftPatternSystem.fromNameOrDefault(prefs[Keys.SHIFT_PATTERN_SYSTEM]),
      shift62StartPhase = Shift62StartPhase.fromNameOrDefault(prefs[Keys.SHIFT_62_START_PHASE]),
      shift62PagiStartMinutes =
        (prefs[Keys.SHIFT_62_PAGI_START] ?: OtCalculator.DEFAULT_62_PAGI_START).coerceIn(0, 1439),
      shift62PagiEndMinutes =
        (prefs[Keys.SHIFT_62_PAGI_END] ?: OtCalculator.DEFAULT_62_PAGI_END).coerceIn(0, 1439),
      shift62SoreStartMinutes =
        (prefs[Keys.SHIFT_62_SORE_START] ?: OtCalculator.DEFAULT_62_SORE_START).coerceIn(0, 1439),
      shift62SoreEndMinutes =
        (prefs[Keys.SHIFT_62_SORE_END] ?: OtCalculator.DEFAULT_62_SORE_END).coerceIn(0, 1439),
      shift62MalamStartMinutes =
        (prefs[Keys.SHIFT_62_MALAM_START] ?: OtCalculator.DEFAULT_62_MALAM_START).coerceIn(0, 1439),
      shift62MalamEndMinutes =
        (prefs[Keys.SHIFT_62_MALAM_END] ?: OtCalculator.DEFAULT_62_MALAM_END).coerceIn(0, 1439),
      otPolicy = otPolicy,
      appLanguage = AppLanguage.fromNameOrDefault(prefs[Keys.APP_LANGUAGE]),
      liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: false,
      liquidGlassTransparencyLevels =
        LiquidGlassTransparencyLevels(
          defaultLevel =
            (prefs[Keys.GLASS_LEVEL_DEFAULT] ?: LiquidGlassTransparencyLevels.DEFAULT_STANDARD)
              .coerceIn(0f, 1f),
          iosAuroraLevel =
            (prefs[Keys.GLASS_LEVEL_IOS_AURORA] ?: LiquidGlassTransparencyLevels.DEFAULT_IOS_AURORA)
              .coerceIn(0f, 1f),
          industrialCommandLevel =
            (prefs[Keys.GLASS_LEVEL_INDUSTRIAL] ?: LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL)
              .coerceIn(0f, 1f),
          pastelDreamLevel =
            (prefs[Keys.GLASS_LEVEL_PASTEL] ?: LiquidGlassTransparencyLevels.DEFAULT_PASTEL_DREAM)
              .coerceIn(0f, 1f),
          obsidianYellowLevel =
            (prefs[Keys.GLASS_LEVEL_OBSIDIAN] ?: LiquidGlassTransparencyLevels.DEFAULT_OBSIDIAN_YELLOW)
              .coerceIn(0f, 1f),
        ),
      coinBalance = (prefs[Keys.COIN_BALANCE] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS).coerceAtLeast(0),
      totalCoinsEarned = (prefs[Keys.TOTAL_COINS_EARNED] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS).coerceAtLeast(0),
      totalCoinsSpent = (prefs[Keys.TOTAL_COINS_SPENT] ?: 0).coerceAtLeast(0),
      donationCoinsEarned = (prefs[Keys.DONATION_COINS_EARNED] ?: 0).coerceAtLeast(0),
      annualLeaveBaseQuota = (prefs[Keys.ANNUAL_LEAVE_BASE_QUOTA] ?: 12).coerceIn(0, 365),
      monthlyLeaveAccrualEnabled = prefs[Keys.MONTHLY_LEAVE_ACCRUAL_ENABLED] ?: false,
      monthlyLeaveAccrualDay = (prefs[Keys.MONTHLY_LEAVE_ACCRUAL_DAY] ?: 1).coerceIn(1, 31),
      monthlyLeaveAccrualAmount = (prefs[Keys.MONTHLY_LEAVE_ACCRUAL_AMOUNT] ?: 1).coerceIn(1, 30),
      monthlyLeaveAccrualStartDate =
        prefs[Keys.MONTHLY_LEAVE_ACCRUAL_START_DATE]?.let { ShiftDate.parseIso(it) } ?: defaultStart,
      useCustomShiftMode = prefs[Keys.USE_CUSTOM_SHIFT_MODE] ?: false,
      iosAuroraEnabled = prefs[Keys.IOS_AURORA_ENABLED] ?: false,
      iosAuroraTrialStartedAtMillis = (prefs[Keys.IOS_AURORA_TRIAL_STARTED_AT] ?: 0L).coerceAtLeast(0L),
      iosAuroraUnlocked = prefs[Keys.IOS_AURORA_UNLOCKED] ?: false,
      industrialTrialStartedAtMillis = (prefs[Keys.INDUSTRIAL_TRIAL_STARTED_AT] ?: 0L).coerceAtLeast(0L),
      industrialUnlocked = prefs[Keys.INDUSTRIAL_UNLOCKED] ?: false,
      pastelTrialStartedAtMillis = (prefs[Keys.PASTEL_TRIAL_STARTED_AT] ?: 0L).coerceAtLeast(0L),
      pastelUnlocked = prefs[Keys.PASTEL_UNLOCKED] ?: false,
      obsidianTrialStartedAtMillis = (prefs[Keys.OBSIDIAN_TRIAL_STARTED_AT] ?: 0L).coerceAtLeast(0L),
      obsidianUnlocked = prefs[Keys.OBSIDIAN_UNLOCKED] ?: false,
      shift42PagiStartMinutes =
        (prefs[Keys.SHIFT_42_PAGI_START] ?: OtCalculator.DEFAULT_42_PAGI_START).coerceIn(0, 1439),
      shift42PagiEndMinutes =
        (prefs[Keys.SHIFT_42_PAGI_END] ?: OtCalculator.DEFAULT_42_PAGI_END).coerceIn(0, 1439),
      shift42MalamStartMinutes =
        (prefs[Keys.SHIFT_42_MALAM_START] ?: OtCalculator.DEFAULT_42_MALAM_START).coerceIn(0, 1439),
      shift42MalamEndMinutes =
        (prefs[Keys.SHIFT_42_MALAM_END] ?: OtCalculator.DEFAULT_42_MALAM_END).coerceIn(0, 1439),
      shift52WorkStartMinutes =
        (prefs[Keys.SHIFT_52_WORK_START] ?: OtCalculator.DEFAULT_52_WORK_START).coerceIn(0, 1439),
      shift52WorkEndMinutes =
        (prefs[Keys.SHIFT_52_WORK_END] ?: OtCalculator.DEFAULT_52_WORK_END).coerceIn(0, 1439),
      shift52WorkBreakMinutes =
        (prefs[Keys.SHIFT_52_WORK_BREAK] ?: OtCalculator.DEFAULT_52_WORK_BREAK).coerceIn(0, 720),
      selectedGlobalCustomShiftId = prefs[Keys.SELECTED_GLOBAL_CUSTOM_SHIFT_ID] ?: "",
      reminderSoundId = SuperShiftReminderSound.fromIdOrDefault(prefs[Keys.REMINDER_SOUND_ID]).id,
      isShiftScheduleConfigured = isScheduleConfigured,
      isSalaryConfigured = isSalaryConfigured,
      setupTutorialCompleted = setupTutorialDone,
      homeHeroCardStyle = HomeHeroCardStyle.fromNameOrDefault(prefs[Keys.HOME_HERO_CARD_STYLE]),
      paydayDayOfMonth = (prefs[Keys.PAYDAY_DAY_OF_MONTH] ?: 0).coerceIn(0, 31),
    )
  }

  suspend fun getCurrentSettingsOnce(): UserSettings = userSettings.first()

  suspend fun getSyncedOwnerUid(): String =
    context.dataStore.data.first()[Keys.SYNCED_OWNER_UID].orEmpty()

  suspend fun setSyncedOwnerUid(uid: String) {
    context.dataStore.edit { it[Keys.SYNCED_OWNER_UID] = uid }
  }

  suspend fun clearAllPreferencesForDeletion() {
    context.dataStore.edit { it.clear() }
    mirrorReminderSoundPref(SuperShiftReminderSound.AURORA_CHIME.id)
  }

  suspend fun applyRemoteSettings(settings: UserSettings, ownerUid: String) {
    context.dataStore.edit {
      it[Keys.ROTATION_START_DATE] = settings.rotationStartDate.toIsoString()
      it[Keys.SCHEDULE_HORIZON_MONTHS] = settings.scheduleHorizon.months
      it[Keys.BASIC_SALARY] = settings.basicSalary.coerceAtLeast(0L)
      it[Keys.PAYROLL_CUTOFF_DAY] = settings.payrollCutoffDay.coerceIn(1, 28)
      it[Keys.ENABLE_BPJS_KESEHATAN] = settings.enableBpjsKesehatan
      it[Keys.ENABLE_BPJS_JHT] = settings.enableBpjsJht
      it[Keys.ENABLE_BPJS_JP] = settings.enableBpjsJp
      it[Keys.ENABLE_PPH21] = settings.enablePph21
      it[Keys.THEME_MODE] = settings.themeMode.name
      it[Keys.APP_THEME_PRESET] = settings.themePreset.name
      it[Keys.TEXT_SIZE_SCALE] = settings.textScale.name
      it[Keys.USER_NAME] = settings.userName
      it[Keys.USER_AGE] = settings.userAge
      it[Keys.CUSTOM_GREETING] = settings.customGreeting
      it[Keys.DEFAULT_REMINDER_MINUTES] = settings.defaultReminderMinutesBefore.coerceIn(0, 1440)
      it[Keys.MEMBERSHIP_TIER] = settings.membershipTier.name
      it[Keys.DONATION_COUNT] = settings.donationCount.coerceAtLeast(0)
      it[Keys.SHOW_SALARY_FEATURES] = settings.showSalaryFeatures
      it[Keys.SHIFT_PATTERN_SYSTEM] = settings.shiftPatternSystem.name
      it[Keys.SHIFT_62_START_PHASE] = settings.shift62StartPhase.name
      it[Keys.SHIFT_62_PAGI_START] = settings.shift62PagiStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_PAGI_END] = settings.shift62PagiEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_SORE_START] = settings.shift62SoreStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_SORE_END] = settings.shift62SoreEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_MALAM_START] = settings.shift62MalamStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_MALAM_END] = settings.shift62MalamEndMinutes.coerceIn(0, 1439)
      it[Keys.OT_LEGAL_BASIS] = settings.otPolicy.legalBasis.name
      it[Keys.OT_WORK_TIME_PATTERN] = settings.otPolicy.workTimePattern.name
      it[Keys.OT_HOURLY_DIVISOR] = settings.otPolicy.hourlyDivisor.coerceIn(1, 500)
      it[Keys.OT_WAGE_COMPONENT_MODE] = settings.otPolicy.wageComponentMode.name
      it[Keys.OT_INCLUDE_PENDING] = settings.otPolicy.includePendingOtInCalculation
      it[Keys.OT_WORKDAY_FIRST_MULT] = settings.otPolicy.workdayFirstHourMultiplier.coerceAtLeast(0.0)
      it[Keys.OT_WORKDAY_NEXT_MULT] = settings.otPolicy.workdayNextHoursMultiplier.coerceAtLeast(0.0)
      it[Keys.OT_SPECIAL_MULT] = settings.otPolicy.companySpecialMultiplier.coerceAtLeast(0.0)
      it[Keys.OT_COMPANY_POLICY_NOTE] = settings.otPolicy.companyPolicyNote
      it[Keys.APP_LANGUAGE] = settings.appLanguage.name
      it[Keys.LIQUID_GLASS_ENABLED] = settings.liquidGlassEnabled
      it[Keys.GLASS_LEVEL_DEFAULT] = settings.liquidGlassTransparencyLevels.defaultLevel.coerceIn(0f, 1f)
      it[Keys.GLASS_LEVEL_IOS_AURORA] = settings.liquidGlassTransparencyLevels.iosAuroraLevel.coerceIn(0f, 1f)
      it[Keys.GLASS_LEVEL_INDUSTRIAL] = settings.liquidGlassTransparencyLevels.industrialCommandLevel.coerceIn(0f, 1f)
      it[Keys.GLASS_LEVEL_PASTEL] = settings.liquidGlassTransparencyLevels.pastelDreamLevel.coerceIn(0f, 1f)
      it[Keys.GLASS_LEVEL_OBSIDIAN] = settings.liquidGlassTransparencyLevels.obsidianYellowLevel.coerceIn(0f, 1f)
      it[Keys.COIN_BALANCE] = settings.coinBalance.coerceAtLeast(0)
      it[Keys.TOTAL_COINS_EARNED] = settings.totalCoinsEarned.coerceAtLeast(0)
      it[Keys.TOTAL_COINS_SPENT] = settings.totalCoinsSpent.coerceAtLeast(0)
      it[Keys.DONATION_COINS_EARNED] = settings.donationCoinsEarned.coerceAtLeast(0)
      it[Keys.ANNUAL_LEAVE_BASE_QUOTA] = settings.annualLeaveBaseQuota.coerceIn(0, 365)
      it[Keys.MONTHLY_LEAVE_ACCRUAL_ENABLED] = settings.monthlyLeaveAccrualEnabled
      it[Keys.MONTHLY_LEAVE_ACCRUAL_DAY] = settings.monthlyLeaveAccrualDay.coerceIn(1, 31)
      it[Keys.MONTHLY_LEAVE_ACCRUAL_AMOUNT] = settings.monthlyLeaveAccrualAmount.coerceIn(1, 30)
      it[Keys.MONTHLY_LEAVE_ACCRUAL_START_DATE] = settings.monthlyLeaveAccrualStartDate.toIsoString()
      it[Keys.USE_CUSTOM_SHIFT_MODE] = settings.useCustomShiftMode
      val existingOwner = it[Keys.SYNCED_OWNER_UID].orEmpty()
      val isSameOwner = existingOwner == ownerUid
      fun mergeTrialStart(localKey: Preferences.Key<Long>, remoteVal: Long): Long {
        val localStart = if (isSameOwner) (it[localKey] ?: 0L).coerceAtLeast(0L) else 0L
        val remoteStart = remoteVal.coerceAtLeast(0L)
        return when {
          localStart > 0L && remoteStart > 0L -> minOf(localStart, remoteStart)
          localStart > 0L -> localStart
          else -> remoteStart
        }
      }
      fun mergeUnlocked(localKey: Preferences.Key<Boolean>, remoteVal: Boolean): Boolean =
        (if (isSameOwner) (it[localKey] ?: false) else false) || remoteVal

      it[Keys.IOS_AURORA_ENABLED] = settings.iosAuroraEnabled
      it[Keys.IOS_AURORA_TRIAL_STARTED_AT] =
        mergeTrialStart(Keys.IOS_AURORA_TRIAL_STARTED_AT, settings.iosAuroraTrialStartedAtMillis)
      it[Keys.IOS_AURORA_UNLOCKED] = mergeUnlocked(Keys.IOS_AURORA_UNLOCKED, settings.iosAuroraUnlocked)

      it[Keys.INDUSTRIAL_TRIAL_STARTED_AT] =
        mergeTrialStart(Keys.INDUSTRIAL_TRIAL_STARTED_AT, settings.industrialTrialStartedAtMillis)
      it[Keys.INDUSTRIAL_UNLOCKED] = mergeUnlocked(Keys.INDUSTRIAL_UNLOCKED, settings.industrialUnlocked)

      it[Keys.PASTEL_TRIAL_STARTED_AT] =
        mergeTrialStart(Keys.PASTEL_TRIAL_STARTED_AT, settings.pastelTrialStartedAtMillis)
      it[Keys.PASTEL_UNLOCKED] = mergeUnlocked(Keys.PASTEL_UNLOCKED, settings.pastelUnlocked)

      it[Keys.OBSIDIAN_TRIAL_STARTED_AT] =
        mergeTrialStart(Keys.OBSIDIAN_TRIAL_STARTED_AT, settings.obsidianTrialStartedAtMillis)
      it[Keys.OBSIDIAN_UNLOCKED] = mergeUnlocked(Keys.OBSIDIAN_UNLOCKED, settings.obsidianUnlocked)

      it[Keys.SHIFT_42_PAGI_START] = settings.shift42PagiStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_42_PAGI_END] = settings.shift42PagiEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_42_MALAM_START] = settings.shift42MalamStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_42_MALAM_END] = settings.shift42MalamEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_52_WORK_START] = settings.shift52WorkStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_52_WORK_END] = settings.shift52WorkEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_52_WORK_BREAK] = settings.shift52WorkBreakMinutes.coerceIn(0, 720)
      it[Keys.SELECTED_GLOBAL_CUSTOM_SHIFT_ID] = settings.selectedGlobalCustomShiftId
      val resolvedSoundId = SuperShiftReminderSound.fromIdOrDefault(settings.reminderSoundId).id
      it[Keys.REMINDER_SOUND_ID] = resolvedSoundId
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = settings.isShiftScheduleConfigured
      it[Keys.SALARY_CONFIGURED] = settings.isSalaryConfigured
      it[Keys.SETUP_TUTORIAL_COMPLETED] = settings.setupTutorialCompleted
      it[Keys.HOME_HERO_CARD_STYLE] = settings.homeHeroCardStyle.name
      it[Keys.PAYDAY_DAY_OF_MONTH] = settings.paydayDayOfMonth.coerceIn(0, 31)
      it[Keys.SYNCED_OWNER_UID] = ownerUid
    }
    mirrorReminderSoundPref(settings.reminderSoundId)
  }

  suspend fun resetPreferencesForAccountSwitch(newOwnerUid: String) {
    val defaultStart = ShiftDate.today().toYearMonth().atDay(1)
    context.dataStore.edit {
      val preservedThemeMode = it[Keys.THEME_MODE]
      it[Keys.ROTATION_START_DATE] = defaultStart.toIsoString()
      it[Keys.SCHEDULE_HORIZON_MONTHS] = 3
      it[Keys.BASIC_SALARY] = 0L
      it[Keys.PAYROLL_CUTOFF_DAY] = 1
      it[Keys.ENABLE_BPJS_KESEHATAN] = false
      it[Keys.ENABLE_BPJS_JHT] = false
      it[Keys.ENABLE_BPJS_JP] = false
      it[Keys.ENABLE_PPH21] = false
      if (preservedThemeMode != null) {
        it[Keys.THEME_MODE] = preservedThemeMode
      } else {
        it[Keys.THEME_MODE] = ThemePreferenceMode.AUTO_SYSTEM.name
      }
      it[Keys.APP_THEME_PRESET] = AppThemePreset.DEFAULT.name
      it[Keys.TEXT_SIZE_SCALE] = TextScaleOption.MEDIUM.name
      it[Keys.USER_NAME] = ""
      it[Keys.USER_AGE] = ""
      it[Keys.CUSTOM_GREETING] = ""
      it[Keys.DEFAULT_REMINDER_MINUTES] = 60
      it[Keys.LAST_SYNC_STATUS] = "Sinkronisasi Cloud Firestore aktif"
      it[Keys.MEMBERSHIP_TIER] = MembershipTier.FREE.name
      it[Keys.DONATION_COUNT] = 0
      it[Keys.SHOW_SALARY_FEATURES] = true
      it[Keys.SHIFT_PATTERN_SYSTEM] = ShiftPatternSystem.SHIFT_4_2.name
      it[Keys.SHIFT_62_START_PHASE] = Shift62StartPhase.PAGI_1.name
      it[Keys.SHIFT_62_PAGI_START] = OtCalculator.DEFAULT_62_PAGI_START
      it[Keys.SHIFT_62_PAGI_END] = OtCalculator.DEFAULT_62_PAGI_END
      it[Keys.SHIFT_62_SORE_START] = OtCalculator.DEFAULT_62_SORE_START
      it[Keys.SHIFT_62_SORE_END] = OtCalculator.DEFAULT_62_SORE_END
      it[Keys.SHIFT_62_MALAM_START] = OtCalculator.DEFAULT_62_MALAM_START
      it[Keys.SHIFT_62_MALAM_END] = OtCalculator.DEFAULT_62_MALAM_END
      it[Keys.OT_LEGAL_BASIS] = OtLegalBasis.PP_35_2021.name
      it[Keys.OT_WORK_TIME_PATTERN] = WorkTimePattern.FIVE_DAYS_40H.name
      it[Keys.OT_HOURLY_DIVISOR] = 173
      it[Keys.OT_WAGE_COMPONENT_MODE] = OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES.name
      it[Keys.OT_INCLUDE_PENDING] = true
      it[Keys.OT_WORKDAY_FIRST_MULT] = 1.5
      it[Keys.OT_WORKDAY_NEXT_MULT] = 2.0
      it[Keys.OT_SPECIAL_MULT] = 2.0
      it[Keys.OT_COMPANY_POLICY_NOTE] = ""
      it[Keys.APP_LANGUAGE] = AppLanguage.INDONESIAN.name
      it[Keys.LIQUID_GLASS_ENABLED] = false
      it[Keys.GLASS_LEVEL_DEFAULT] = LiquidGlassTransparencyLevels.DEFAULT_STANDARD
      it[Keys.GLASS_LEVEL_IOS_AURORA] = LiquidGlassTransparencyLevels.DEFAULT_IOS_AURORA
      it[Keys.GLASS_LEVEL_INDUSTRIAL] = LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL
      it[Keys.GLASS_LEVEL_PASTEL] = LiquidGlassTransparencyLevels.DEFAULT_PASTEL_DREAM
      it[Keys.GLASS_LEVEL_OBSIDIAN] = LiquidGlassTransparencyLevels.DEFAULT_OBSIDIAN_YELLOW
      it[Keys.COIN_BALANCE] = com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      it[Keys.TOTAL_COINS_EARNED] = com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      it[Keys.TOTAL_COINS_SPENT] = 0
      it[Keys.DONATION_COINS_EARNED] = 0
      it[Keys.ANNUAL_LEAVE_BASE_QUOTA] = 12
      it[Keys.MONTHLY_LEAVE_ACCRUAL_ENABLED] = false
      it[Keys.MONTHLY_LEAVE_ACCRUAL_DAY] = 1
      it[Keys.MONTHLY_LEAVE_ACCRUAL_AMOUNT] = 1
      it[Keys.MONTHLY_LEAVE_ACCRUAL_START_DATE] = defaultStart.toIsoString()
      it[Keys.USE_CUSTOM_SHIFT_MODE] = false
      it[Keys.IOS_AURORA_ENABLED] = false
      it[Keys.IOS_AURORA_TRIAL_STARTED_AT] = 0L
      it[Keys.IOS_AURORA_UNLOCKED] = false
      it[Keys.INDUSTRIAL_TRIAL_STARTED_AT] = 0L
      it[Keys.INDUSTRIAL_UNLOCKED] = false
      it[Keys.PASTEL_TRIAL_STARTED_AT] = 0L
      it[Keys.PASTEL_UNLOCKED] = false
      it[Keys.OBSIDIAN_TRIAL_STARTED_AT] = 0L
      it[Keys.OBSIDIAN_UNLOCKED] = false
      it[Keys.SHIFT_42_PAGI_START] = OtCalculator.DEFAULT_42_PAGI_START
      it[Keys.SHIFT_42_PAGI_END] = OtCalculator.DEFAULT_42_PAGI_END
      it[Keys.SHIFT_42_MALAM_START] = OtCalculator.DEFAULT_42_MALAM_START
      it[Keys.SHIFT_42_MALAM_END] = OtCalculator.DEFAULT_42_MALAM_END
      it[Keys.SHIFT_52_WORK_START] = OtCalculator.DEFAULT_52_WORK_START
      it[Keys.SHIFT_52_WORK_END] = OtCalculator.DEFAULT_52_WORK_END
      it[Keys.SHIFT_52_WORK_BREAK] = OtCalculator.DEFAULT_52_WORK_BREAK
      it[Keys.SELECTED_GLOBAL_CUSTOM_SHIFT_ID] = ""
      it[Keys.REMINDER_SOUND_ID] = SuperShiftReminderSound.AURORA_CHIME.id
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = false
      it[Keys.SALARY_CONFIGURED] = false
      it[Keys.SETUP_TUTORIAL_COMPLETED] = false
      it[Keys.HOME_HERO_CARD_STYLE] = HomeHeroCardStyle.STANDARD.name
      it[Keys.PAYDAY_DAY_OF_MONTH] = 0
      it[Keys.SYNCED_OWNER_UID] = newOwnerUid
    }
    mirrorReminderSoundPref(SuperShiftReminderSound.AURORA_CHIME.id)
  }

  suspend fun updateRotationStartDate(date: ShiftDate) {
    context.dataStore.edit {
      it[Keys.ROTATION_START_DATE] = date.toIsoString()
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateScheduleHorizon(horizon: ScheduleHorizon) {
    context.dataStore.edit {
      it[Keys.SCHEDULE_HORIZON_MONTHS] = horizon.months
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateBasicSalary(basicSalary: Long) {
    val safeSalary = basicSalary.coerceAtLeast(0L)
    context.dataStore.edit {
      it[Keys.BASIC_SALARY] = safeSalary
      it[Keys.SALARY_CONFIGURED] = safeSalary > 0L
    }
  }

  suspend fun updatePayrollCutoffDay(cutoffDay: Int) {
    context.dataStore.edit { it[Keys.PAYROLL_CUTOFF_DAY] = cutoffDay.coerceIn(1, 28) }
  }

  suspend fun updatePaydayDayOfMonth(dayOfMonth: Int) {
    val safeDay = if (dayOfMonth <= 0) 0 else dayOfMonth.coerceIn(1, 31)
    context.dataStore.edit { it[Keys.PAYDAY_DAY_OF_MONTH] = safeDay }
  }

  suspend fun updateHomeHeroCardStyle(style: HomeHeroCardStyle) {
    context.dataStore.edit { it[Keys.HOME_HERO_CARD_STYLE] = style.name }
  }

  suspend fun updateDeductionToggles(
    bpjsKesehatan: Boolean,
    bpjsJht: Boolean,
    bpjsJp: Boolean,
    pph21: Boolean,
  ) {
    context.dataStore.edit {
      it[Keys.ENABLE_BPJS_KESEHATAN] = bpjsKesehatan
      it[Keys.ENABLE_BPJS_JHT] = bpjsJht
      it[Keys.ENABLE_BPJS_JP] = bpjsJp
      it[Keys.ENABLE_PPH21] = pph21
    }
  }

  suspend fun updateThemeMode(mode: ThemePreferenceMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateThemePreset(preset: AppThemePreset) {
    context.dataStore.edit {
      it[Keys.APP_THEME_PRESET] = preset.name
      it[Keys.IOS_AURORA_ENABLED] = false
    }
  }

  suspend fun selectThemePresetWithMode(
    preset: AppThemePreset,
    mode: ThemePreferenceMode?,
  ) {
    context.dataStore.edit {
      it[Keys.APP_THEME_PRESET] = preset.name
      it[Keys.IOS_AURORA_ENABLED] = false
      if (mode != null) {
        it[Keys.THEME_MODE] = mode.name
      }
    }
  }

  suspend fun updateTextScale(scale: TextScaleOption) {
    context.dataStore.edit { it[Keys.TEXT_SIZE_SCALE] = scale.name }
  }

  suspend fun updateAppLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
  }

  suspend fun updateLiquidGlassEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.LIQUID_GLASS_ENABLED] = enabled }
  }

  suspend fun updateGlassTransparencyForTheme(themeKey: String, level: Float) {
    val clamped = level.coerceIn(0f, 1f)
    context.dataStore.edit {
      when (themeKey) {
        LiquidGlassTransparencyLevels.KEY_IOS_AURORA -> it[Keys.GLASS_LEVEL_IOS_AURORA] = clamped
        LiquidGlassTransparencyLevels.KEY_INDUSTRIAL_COMMAND -> it[Keys.GLASS_LEVEL_INDUSTRIAL] = clamped
        LiquidGlassTransparencyLevels.KEY_PASTEL_DREAM -> it[Keys.GLASS_LEVEL_PASTEL] = clamped
        LiquidGlassTransparencyLevels.KEY_OBSIDIAN_YELLOW_GLASS -> it[Keys.GLASS_LEVEL_OBSIDIAN] = clamped
        else -> it[Keys.GLASS_LEVEL_DEFAULT] = clamped
      }
    }
  }

  suspend fun resetGlassTransparencyLevels() {
    context.dataStore.edit {
      it[Keys.GLASS_LEVEL_DEFAULT] = LiquidGlassTransparencyLevels.DEFAULT_STANDARD
      it[Keys.GLASS_LEVEL_IOS_AURORA] = LiquidGlassTransparencyLevels.DEFAULT_IOS_AURORA
      it[Keys.GLASS_LEVEL_INDUSTRIAL] = LiquidGlassTransparencyLevels.DEFAULT_INDUSTRIAL
      it[Keys.GLASS_LEVEL_PASTEL] = LiquidGlassTransparencyLevels.DEFAULT_PASTEL_DREAM
      it[Keys.GLASS_LEVEL_OBSIDIAN] = LiquidGlassTransparencyLevels.DEFAULT_OBSIDIAN_YELLOW
    }
  }

  suspend fun updateIosAuroraEnabled(enabled: Boolean) {
    context.dataStore.edit {
      it[Keys.IOS_AURORA_ENABLED] = enabled
      if (enabled) {
        it[Keys.APP_THEME_PRESET] = AppThemePreset.DEFAULT.name
      }
    }
  }

  suspend fun startIosAuroraTrialAndEnable(nowMillis: Long) {
    val safeNow = nowMillis.coerceAtLeast(1L)
    context.dataStore.edit { prefs ->
      val currentStart = (prefs[Keys.IOS_AURORA_TRIAL_STARTED_AT] ?: 0L).coerceAtLeast(0L)
      if (currentStart == 0L) {
        prefs[Keys.IOS_AURORA_TRIAL_STARTED_AT] = safeNow
      }
      prefs[Keys.IOS_AURORA_ENABLED] = true
      prefs[Keys.APP_THEME_PRESET] = AppThemePreset.DEFAULT.name
    }
  }

  suspend fun unlockIosAuroraPermanently(enableNow: Boolean = true) {
    context.dataStore.edit { prefs ->
      prefs[Keys.IOS_AURORA_UNLOCKED] = true
      if (enableNow) {
        prefs[Keys.IOS_AURORA_ENABLED] = true
        prefs[Keys.APP_THEME_PRESET] = AppThemePreset.DEFAULT.name
      }
    }
  }

  suspend fun startPremiumThemeTrialAndEnable(
    preset: AppThemePreset,
    nowMillis: Long,
    mode: ThemePreferenceMode? = null,
  ) {
    val safeNow = nowMillis.coerceAtLeast(1L)
    context.dataStore.edit { prefs ->
      val trialKey =
        when (preset) {
          AppThemePreset.INDUSTRIAL_COMMAND -> Keys.INDUSTRIAL_TRIAL_STARTED_AT
          AppThemePreset.PASTEL_DREAM -> Keys.PASTEL_TRIAL_STARTED_AT
          AppThemePreset.OBSIDIAN_YELLOW_GLASS -> Keys.OBSIDIAN_TRIAL_STARTED_AT
          else -> null
        }
      if (trialKey != null) {
        val currentStart = (prefs[trialKey] ?: 0L).coerceAtLeast(0L)
        if (currentStart == 0L) {
          prefs[trialKey] = safeNow
        }
      }
      prefs[Keys.APP_THEME_PRESET] = preset.name
      prefs[Keys.IOS_AURORA_ENABLED] = false
      if (mode != null) {
        prefs[Keys.THEME_MODE] = mode.name
      }
    }
  }

  suspend fun unlockPremiumThemePermanently(
    preset: AppThemePreset,
    enableNow: Boolean = true,
    mode: ThemePreferenceMode? = null,
  ) {
    context.dataStore.edit { prefs ->
      when (preset) {
        AppThemePreset.INDUSTRIAL_COMMAND -> prefs[Keys.INDUSTRIAL_UNLOCKED] = true
        AppThemePreset.PASTEL_DREAM -> prefs[Keys.PASTEL_UNLOCKED] = true
        AppThemePreset.OBSIDIAN_YELLOW_GLASS -> prefs[Keys.OBSIDIAN_UNLOCKED] = true
        else -> Unit
      }
      if (enableNow) {
        prefs[Keys.APP_THEME_PRESET] = preset.name
        prefs[Keys.IOS_AURORA_ENABLED] = false
        if (mode != null) {
          prefs[Keys.THEME_MODE] = mode.name
        }
      }
    }
  }

  suspend fun updateProfile(name: String, age: String, greeting: String) {
    context.dataStore.edit {
      it[Keys.USER_NAME] = name.trim()
      it[Keys.USER_AGE] = age.filter { ch -> ch.isDigit() }.take(3)
      it[Keys.CUSTOM_GREETING] = greeting.trim()
    }
  }

  suspend fun updateShowSalaryFeatures(show: Boolean) {
    context.dataStore.edit {
      it[Keys.SHOW_SALARY_FEATURES] = show
      if (!show) {
        it[Keys.SALARY_CONFIGURED] = true
      } else if ((it[Keys.BASIC_SALARY] ?: 0L) <= 0L) {
        it[Keys.SALARY_CONFIGURED] = false
      }
    }
  }

  suspend fun updateReminderSound(soundId: String) {
    val resolved = SuperShiftReminderSound.fromIdOrDefault(soundId).id
    context.dataStore.edit { it[Keys.REMINDER_SOUND_ID] = resolved }
    mirrorReminderSoundPref(resolved)
  }

  suspend fun updateDefaultReminderMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.DEFAULT_REMINDER_MINUTES] = minutes.coerceIn(5, 1440) }
  }

  suspend fun updateShiftPatternSystem(system: ShiftPatternSystem) {
    context.dataStore.edit {
      it[Keys.SHIFT_PATTERN_SYSTEM] = system.name
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateUseCustomShiftMode(enabled: Boolean) {
    context.dataStore.edit {
      it[Keys.USE_CUSTOM_SHIFT_MODE] = enabled
      if (enabled) {
        it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
      }
    }
  }

  suspend fun updateShift62StartPhase(phase: Shift62StartPhase) {
    context.dataStore.edit {
      it[Keys.SHIFT_62_START_PHASE] = phase.name
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateShift62Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    soreStartMinutes: Int,
    soreEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ) {
    context.dataStore.edit {
      it[Keys.SHIFT_62_PAGI_START] = pagiStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_PAGI_END] = pagiEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_SORE_START] = soreStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_SORE_END] = soreEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_MALAM_START] = malamStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_62_MALAM_END] = malamEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateShift42Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ) {
    context.dataStore.edit {
      it[Keys.SHIFT_42_PAGI_START] = pagiStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_42_PAGI_END] = pagiEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_42_MALAM_START] = malamStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_42_MALAM_END] = malamEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateShift52Times(
    workStartMinutes: Int,
    workEndMinutes: Int,
    breakMinutes: Int,
  ) {
    context.dataStore.edit {
      it[Keys.SHIFT_52_WORK_START] = workStartMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_52_WORK_END] = workEndMinutes.coerceIn(0, 1439)
      it[Keys.SHIFT_52_WORK_BREAK] = breakMinutes.coerceIn(0, 720)
      it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
    }
  }

  suspend fun updateSelectedGlobalCustomShiftId(cloudId: String) {
    val clean = cloudId.trim()
    context.dataStore.edit {
      it[Keys.SELECTED_GLOBAL_CUSTOM_SHIFT_ID] = clean
      if (clean.isNotBlank()) {
        it[Keys.SHIFT_SCHEDULE_CONFIGURED] = true
      }
    }
  }

  suspend fun updateShiftScheduleConfigured(configured: Boolean) {
    context.dataStore.edit { it[Keys.SHIFT_SCHEDULE_CONFIGURED] = configured }
  }

  suspend fun updateSetupTutorialCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.SETUP_TUTORIAL_COMPLETED] = completed }
  }

  suspend fun updateOtPolicy(policy: OtPolicyConfig) {
    context.dataStore.edit {
      it[Keys.OT_LEGAL_BASIS] = policy.legalBasis.name
      it[Keys.OT_WORK_TIME_PATTERN] = policy.workTimePattern.name
      it[Keys.OT_HOURLY_DIVISOR] = policy.hourlyDivisor.coerceIn(1, 500)
      it[Keys.OT_WAGE_COMPONENT_MODE] = policy.wageComponentMode.name
      it[Keys.OT_INCLUDE_PENDING] = policy.includePendingOtInCalculation
      it[Keys.OT_WORKDAY_FIRST_MULT] = policy.workdayFirstHourMultiplier.coerceAtLeast(0.0)
      it[Keys.OT_WORKDAY_NEXT_MULT] = policy.workdayNextHoursMultiplier.coerceAtLeast(0.0)
      it[Keys.OT_SPECIAL_MULT] = policy.companySpecialMultiplier.coerceAtLeast(0.0)
      it[Keys.OT_COMPANY_POLICY_NOTE] = policy.companyPolicyNote.trim().take(200)
    }
  }

  suspend fun updateLastSyncStatus(status: String) {
    context.dataStore.edit { it[Keys.LAST_SYNC_STATUS] = status }
  }

  suspend fun updateMembershipTier(tier: MembershipTier) {
    context.dataStore.edit { it[Keys.MEMBERSHIP_TIER] = tier.name }
  }

  suspend fun incrementDonationCount() {
    grantDonationCoins(com.example.data.model.CoinCosts.REWARD_COFFEE)
  }

  suspend fun grantDonationCoins(coins: Int) {
    val safeCoins = coins.coerceAtLeast(0)
    context.dataStore.edit { prefs ->
      val currentDonations = prefs[Keys.DONATION_COUNT] ?: 0
      val currentBalance =
        prefs[Keys.COIN_BALANCE] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      val currentEarned =
        prefs[Keys.TOTAL_COINS_EARNED] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      val currentDonationCoins = prefs[Keys.DONATION_COINS_EARNED] ?: 0
      prefs[Keys.DONATION_COUNT] = currentDonations + 1
      prefs[Keys.COIN_BALANCE] = currentBalance + safeCoins
      prefs[Keys.TOTAL_COINS_EARNED] = currentEarned + safeCoins
      prefs[Keys.DONATION_COINS_EARNED] = currentDonationCoins + safeCoins
    }
  }

  suspend fun grantPromoCoins(coins: Int) {
    val safeCoins = coins.coerceAtLeast(0)
    if (safeCoins == 0) return
    context.dataStore.edit { prefs ->
      val currentBalance =
        prefs[Keys.COIN_BALANCE] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      val currentEarned =
        prefs[Keys.TOTAL_COINS_EARNED] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      prefs[Keys.COIN_BALANCE] = currentBalance + safeCoins
      prefs[Keys.TOTAL_COINS_EARNED] = currentEarned + safeCoins
    }
  }

  suspend fun updateAppReleaseVersion(versionName: String, versionCode: Int) {
    val cleanName = versionName.trim()
    if (cleanName.isBlank()) return
    context.dataStore.edit { prefs ->
      prefs[Keys.APP_VERSION_NAME] = cleanName
      prefs[Keys.APP_VERSION_CODE] = versionCode.coerceAtLeast(1)
    }
  }

  suspend fun spendCoins(amount: Int = 1): Boolean {
    val cost = amount.coerceAtLeast(1)
    var success = false
    context.dataStore.edit { prefs ->
      val currentBalance =
        prefs[Keys.COIN_BALANCE] ?: com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
      if (currentBalance >= cost) {
        val currentSpent = prefs[Keys.TOTAL_COINS_SPENT] ?: 0
        if (prefs[Keys.TOTAL_COINS_EARNED] == null) {
          prefs[Keys.TOTAL_COINS_EARNED] = com.example.data.model.CoinCosts.INITIAL_INSTALL_COINS
        }
        prefs[Keys.COIN_BALANCE] = currentBalance - cost
        prefs[Keys.TOTAL_COINS_SPENT] = currentSpent + cost
        success = true
      }
    }
    return success
  }

  suspend fun updateAnnualLeaveSettings(
    baseQuota: Int,
    autoAccrualEnabled: Boolean,
    accrualDay: Int,
    accrualAmount: Int,
    accrualStartDate: ShiftDate,
  ) {
    context.dataStore.edit {
      it[Keys.ANNUAL_LEAVE_BASE_QUOTA] = baseQuota.coerceIn(0, 365)
      it[Keys.MONTHLY_LEAVE_ACCRUAL_ENABLED] = autoAccrualEnabled
      it[Keys.MONTHLY_LEAVE_ACCRUAL_DAY] = accrualDay.coerceIn(1, 31)
      it[Keys.MONTHLY_LEAVE_ACCRUAL_AMOUNT] = accrualAmount.coerceIn(1, 30)
      it[Keys.MONTHLY_LEAVE_ACCRUAL_START_DATE] = accrualStartDate.toIsoString()
    }
  }

  suspend fun addAnnualLeaveQuota(deltaDays: Int): Int {
    var updated = 12
    context.dataStore.edit { prefs ->
      val current = (prefs[Keys.ANNUAL_LEAVE_BASE_QUOTA] ?: 12).coerceIn(0, 365)
      updated = (current + deltaDays).coerceIn(0, 365)
      prefs[Keys.ANNUAL_LEAVE_BASE_QUOTA] = updated
    }
    return updated
  }
}
