package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.DonorStatus
import com.example.data.model.OtLegalBasis
import com.example.data.model.OtWageComponentMode
import com.example.data.model.ScheduleHorizon
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.WorkTimePattern
import com.example.data.model.formatDurationMinutes

@Immutable
data class DailyQuote(
  val textId: String,
  val textEn: String,
) {
  fun resolve(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) textEn else textId
}

object DailyWisdomProvider {
  private val QUOTES =
    listOf(
      DailyQuote(
        textId = "Disiplin di setiap shift hari ini adalah fondasi ketenangan di hari esok.",
        textEn = "Discipline in every shift today builds peace of mind for tomorrow.",
      ),
      DailyQuote(
        textId = "Pekerjaan yang dikerjakan dengan hati selalu meninggalkan jejak keberkahan.",
        textEn = "Work done with sincerity always leaves a lasting blessing.",
      ),
      DailyQuote(
        textId = "Jaga keselamatan sebelum kecepatan; pulang dengan selamat adalah pencapaian utama.",
        textEn = "Put safety before speed; returning home safely is the real victory.",
      ),
      DailyQuote(
        textId = "Istirahat yang cukup sama pentingnya dengan kerja keras yang konsisten.",
        textEn = "Quality rest is just as vital as consistent hard work.",
      ),
      DailyQuote(
        textId = "Langkah kecil yang rapi setiap hari akan mengalahkan niat besar yang tertunda.",
        textEn = "Small, steady steps every day outpace grand plans delayed.",
      ),
      DailyQuote(
        textId = "Jadwal boleh padat, namun pikiran tetap tenang saat semuanya tercatat rapi.",
        textEn = "Schedules may be busy, yet the mind stays calm when everything is organized.",
      ),
      DailyQuote(
        textId = "Rekan kerja yang saling mendukung membuat shift berat terasa jauh lebih ringan.",
        textEn = "Supportive teammates make even the toughest shift feel lighter.",
      ),
      DailyQuote(
        textId = "Bersyukur atas tenaga hari ini, dan percayalah setiap lelah ada nilainya.",
        textEn = "Be grateful for today's strength; every honest effort carries true worth.",
      ),
      DailyQuote(
        textId = "Fokus pada hal yang bisa dikendalikan: sikap, persiapan, dan ketelitian.",
        textEn = "Focus on what you can control: attitude, preparation, and precision.",
      ),
      DailyQuote(
        textId = "Kualitas hidup tidak hanya diukur dari sibuknya jam kerja, tetapi juga tenangnya waktu luang.",
        textEn = "Quality of life isn't measured only by busy hours, but also by peaceful rest.",
      ),
      DailyQuote(
        textId = "Setiap pergantian shift adalah kesempatan baru untuk memberi hasil terbaik.",
        textEn = "Every shift handover is a fresh opportunity to deliver your best.",
      ),
      DailyQuote(
        textId = "Jangan remehkan tidur yang berkualitas; tubuh yang bugar adalah aset terbesar pekerja.",
        textEn = "Never underestimate good sleep; a healthy body is a worker's greatest asset.",
      ),
      DailyQuote(
        textId = "Ketekunan di balik layar sering kali menjadi penopang utama berjalannya banyak hal.",
        textEn = "Quiet dedication behind the scenes keeps the biggest wheels turning.",
      ),
      DailyQuote(
        textId = "Catat waktu dengan jujur, kelola hasil kerja dengan bijak.",
        textEn = "Track your hours honestly, and manage your earnings wisely.",
      ),
      DailyQuote(
        textId = "Hari ini mungkin menantang, tetapi ketangguhanmu selalu lebih besar dari lelahmu.",
        textEn = "Today may be demanding, yet your resilience is stronger than your fatigue.",
      ),
      DailyQuote(
        textId = "Minum air yang cukup, tarik napas sejenak, dan lanjutkan tugas dengan tenang.",
        textEn = "Stay hydrated, take a steady breath, and carry on with calm focus.",
      ),
      DailyQuote(
        textId = "Keluarga di rumah menanti senyummu; utamakan fokus dan prosedur kerja aman.",
        textEn = "Loved ones await your smile at home; prioritize focus and safe procedures.",
      ),
      DailyQuote(
        textId = "Rencana yang jelas menghemat energi dan menjauhkan panik di tengah jam sibuk.",
        textEn = "A clear plan saves energy and keeps panic away during peak hours.",
      ),
      DailyQuote(
        textId = "Hormati waktu kerjamu, dan hargai pula waktu istirahatmu.",
        textEn = "Respect your working hours, and honor your rest hours just as much.",
      ),
      DailyQuote(
        textId = "Orang hebat bukan yang tidak pernah lelah, melainkan yang tahu cara menjaga ritme.",
        textEn = "Great workers aren't tireless; they simply master how to pace themselves.",
      ),
      DailyQuote(
        textId = "Setiap jam kerja yang ikhlas ikut menyalakan harapan untuk orang-orang tercinta.",
        textEn = "Every sincere hour on duty keeps hope shining for the people you love.",
      ),
      DailyQuote(
        textId = "Mulailah dengan niat baik, jalani dengan teliti, akhiri dengan rasa syukur.",
        textEn = "Begin with good intention, work with care, and finish with gratitude.",
      ),
      DailyQuote(
        textId = "Kesehatan tidak ternilai harganya; jaga pola makan meski jadwal shift berganti.",
        textEn = "Health is priceless; keep nourishing habits even when shift hours rotate.",
      ),
      DailyQuote(
        textId = "Keberhasilan jangka panjang lahir dari kebiasaan kecil yang dijaga setiap hari.",
        textEn = "Long-term success is born from small habits guarded day after day.",
      ),
      DailyQuote(
        textId = "Saat rasa jenuh datang, ingat kembali tujuan baik yang sedang kamu perjuangkan.",
        textEn = "When weariness knocks, remember the worthy goals you are working toward.",
      ),
      DailyQuote(
        textId = "Tenang menghadapi masalah adalah separuh dari penyelesaiannya.",
        textEn = "Meeting a challenge with composure is already half the solution.",
      ),
      DailyQuote(
        textId = "Kerja cerdas dan kerja tulus selalu menemukan jalannya menuju hasil terbaik.",
        textEn = "Smart effort paired with sincere heart always finds its way to excellence.",
      ),
      DailyQuote(
        textId = "Jadilah rekan yang menenangkan suasana, bukan yang menambah beban.",
        textEn = "Be the teammate who brings calm to the room, not extra pressure.",
      ),
      DailyQuote(
        textId = "Hari Off adalah hadiah untuk memulihkan raga dan menyegarkan pikiran.",
        textEn = "An Off day is a gift to restore your body and refresh your mind.",
      ),
      DailyQuote(
        textId = "Konsistensi mengalahkan bakat ketika bakat lupa untuk menjaga komitmen.",
        textEn = "Consistency outlasts talent whenever talent forgets commitment.",
      ),
      DailyQuote(
        textId = "Semoga shift hari ini berjalan lancar, aman, dan membawa banyak kebaikan.",
        textEn = "May today's shift run smoothly, safely, and bring abundant good.",
      ),
    )

  fun timeGreeting(hourOfDay: Int, language: AppLanguage): String =
    when (hourOfDay) {
      in 4..10 -> if (language == AppLanguage.ENGLISH) "Good Morning" else "Selamat Pagi"
      in 11..14 -> if (language == AppLanguage.ENGLISH) "Good Afternoon" else "Selamat Siang"
      in 15..17 -> if (language == AppLanguage.ENGLISH) "Good Evening" else "Selamat Sore"
      else -> if (language == AppLanguage.ENGLISH) "Good Night" else "Selamat Malam"
    }

  fun quoteForDate(date: ShiftDate, language: AppLanguage): String {
    val base = ShiftDate(2026, 1, 1)
    val index = Math.floorMod(base.daysUntil(date), QUOTES.size)
    return QUOTES[index].resolve(language)
  }
}

@Immutable
interface AppStrings {
  val language: AppLanguage
  // Navigation
  val navCalendar: String
  val navReport: String
  val navHolidays: String
  val navCoins: String
  val navReminders: String
  val navSettings: String
  // Top bar
  val topSyncGuestDesc: String
  val topSyncGoogleDesc: String
  val topDeveloperDesc: String
  val topDonateDesc: String
  val guestModeBanner: String
  val permissionNotificationGranted: String
  val permissionNotificationDenied: String
  // Auth Screen
  val authTagline: String
  val authFeatureSchedule: String
  val authFeatureAttendance: String
  val authFeatureReminder: String
  val authCheckingSession: String
  val authConnectingGoogle: String
  val authSignInGoogle: String
  val authSignInGuestTitle: String
  val authSignInGuestSubtitle: String
  val authGuestFooter: String
  val authWorkerNameLabel: String
  val authWorkerNamePlaceholder: String
  val authSignInWorkerBtn: String
  val authStaffPanelTitle: String
  val authStaffPanelSubtitle: String
  val authLocalPrivacyFooter: String
  // Calendar Screen
  val defaultGuestName: String
  val defaultMemberName: String
  val badgeDeveloper: String
  val badgeGuestLocal: String
  val dailyWisdomLabel: String
  val subtitleOffDay: String
  val subtitleOutOfHorizon: String
  val todayLabel: String
  val todayOffOtPrefix: String
  val startDateButton: String
  val quickGenerateTitle: String
  val prevMonthDesc: String
  val nextMonthDesc: String
  val jumpTodayDesc: String
  val tapDateHintPrefix: String
  val tapDateHintSuffix: String
  val outOfHorizonHint: String
  val weekdaysShort: List<String>
  val legendPagi: String
  val legendSore: String
  val legendMalam: String
  val legendOff: String
  val legendManualOt: String
  val legendHolidayOt: String
  val monthHolidaysTitle: String
  val syncLabel: String
  val syncingLabel: String
  val noHolidaysMonth: String
  val holidayOutOfHorizon: String
  val holidayAutoOt: String
  val holidayAddManualOtHint: String
  val holidayNotAttended: String
  val outsideHorizonHolidayLabel: String
  val dashScheduleTodayLabel: String
  val dashStatusLabel: String
  val dashDurationLabel: String
  val dashWorkingStatus: String
  val dashOffStatus: String
  val dashOffOtStatus: String
  val dashNotSetTitle: String
  val dashNotSetDesc: String
  val dashSetupScheduleBtn: String
  val dashCalendarTitle: String
  val dashHolidaysTitle: String
  val dashNoHolidaysAvailable: String
  val dashEntryTimeLabel: String
  val dashExitTimeLabel: String
  // Settings Screen (in exact user-requested order!)
  val settingsSignOutDialogTitle: String
  val settingsSignOutDialogBody: String
  val confirmSignOut: String
  val cancel: String
  val save: String
  // 1. Login
  val settingsLoginTitle: String
  val settingsGuestTitle: String
  val settingsGuestSubtitle: String
  val settingsGuestHint: String
  val settingsSignInGoogleBtn: String
  val settingsAuthScreenBtn: String
  val settingsGoogleConnectedTitle: String
  val settingsSyncActive: String
  val settingsSyncingDefault: String
  val settingsSyncNowBtn: String
  val settingsSignOutBtn: String
  // 2. Donasi
  val settingsDonationTitle: String
  val settingsDonationSubtitle: String
  val settingsDonateAgainBtn: String
  val settingsDonateNowBtn: String
  // 3. Pilihan Sistem Pola Shift
  val settingsShiftPatternTitle: String
  val settingsStartDateBtn: String
  val settings62PhaseTitle: String
  val settings62HoursTitle: String
  val settings62SaveHoursBtn: String
  val settings62ResetHoursBtn: String
  val settings62HoursSavedMsg: String
  val settings62HoursResetMsg: String
  val settingsStartTimeBtn: String
  val settingsEndTimeBtn: String
  val settingsDurationPrefix: String
  // 4. Tampilkan Estimasi & Pengaturan Penggajian
  val settingsPayrollMasterTitle: String
  val settingsPayrollEnabledDesc: String
  val settingsPayrollHiddenDesc: String
  val settingsPayrollEnabledToast: String
  val settingsPayrollHiddenToast: String
  val settingsBasicAllowanceTitle: String
  val settingsBasicSalaryLabel: String
  val settingsSaveBasicSalaryBtn: String
  val settingsBasicSalarySavedMsg: String
  val settingsAllowancesTitle: String
  val settingsAllowancesSubtitle: String
  val settingsAddAllowanceBtn: String
  val settingsNoAllowancesText: String
  val settingsOtHourlyPreview: String
  val settingsCutoffTitle: String
  val settingsCutoffFullMonth: String
  val settingsCutoffFullChip: String
  val settingsDeductionsTitle: String
  val settingsDeductionsSubtitle: String
  val settingsBpjsKesTitle: String
  val settingsBpjsKesSub: String
  val settingsBpjsJhtTitle: String
  val settingsBpjsJhtSub: String
  val settingsBpjsJpTitle: String
  val settingsBpjsJpSub: String
  val settingsPph21Title: String
  val settingsPph21Sub: String
  val settingsOtPolicyTitle: String
  val settingsOtPolicySubtitle: String
  val settingsOtLegalBasisLabel: String
  val settingsOtWorkPatternLabel: String
  val settingsOtWageCompLabel: String
  val settingsOtDivisorLabel: String
  val settingsOtSpecialMultLabel: String
  val settingsOtFirstMultLabel: String
  val settingsOtNextMultLabel: String
  val settingsOtIncludePendingTitle: String
  val settingsOtIncludePendingSub: String
  val settingsOtPolicyNoteLabel: String
  val settingsOtSavePolicyBtn: String
  val settingsOtPolicySavedMsg: String
  // 5. Tema Terang/Gelap beserta Tema Warna
  val settingsAppearanceTitle: String
  val settingsAppearanceSubtitle: String
  val settingsThemeModeSubheading: String
  val settingsThemeColorSubheading: String
  // 6. Ukuran Teks
  val settingsTextScaleTitle: String
  val settingsTextScaleSubtitle: String
  // 7. Bahasa
  val settingsLanguageTitle: String
  val settingsLanguageSubtitle: String
  val settingsLanguageChangedPrefix: String
  // 8. Developer & 9. About
  val settingsDevTitle: String
  val settingsDevSubtitlePrefix: String
  val settingsDevOpenBtn: String
  val settingsAboutBadge: String
  val settingsAboutDescription: String
  val settingsAboutSlogan: String
  // Settings Dashboard
  val settingsHeaderTitle: String
  val settingsHeaderSubtitle: String
  val settingsSectionMain: String
  val settingsSectionPersonalization: String
  val settingsSectionOther: String
  val settingsConnectGoogleBtn: String
  val settingsCloudStorageLabel: String
  val settingsLocalStorageLabel: String
  val settingsBackToDashboardDesc: String
  val settingsMenuShiftTitle: String
  val settingsMenuShiftDesc: String
  val settingsMenuSalaryTitle: String
  val settingsMenuSalaryDesc: String
  val settingsMenuOvertimeTitle: String
  val settingsMenuOvertimeDesc: String
  val settingsMenuDeductionTitle: String
  val settingsMenuDeductionDesc: String
  val settingsMenuLeaveTitle: String
  val settingsMenuLeaveDesc: String
  val settingsMenuAppearanceTitle: String
  val settingsMenuAppearanceDesc: String
  val settingsMenuLanguageTitle: String
  val settingsMenuLanguageDesc: String
  val settingsMenuBackupTitle: String
  val settingsMenuBackupDesc: String
  val settingsMenuRemindersTitle: String
  val settingsMenuRemindersDesc: String
  val settingsMenuAboutTitle: String
  val settingsMenuAboutDesc: String
  val settingsMenuInboxTitle: String
  val settingsMenuInboxDesc: String
  val settingsMenuFeedbackTitle: String
  val settingsMenuFeedbackDesc: String
  val settingsLiquidGlassTitle: String
  val settingsLiquidGlassSub: String
  val settingsLiquidGlassActiveLabel: String
  val settingsGlassTransparencyTitle: String
  val settingsGlassTransparencySub: String
  val settingsGlassPresetFrosted: String
  val settingsGlassPresetBalanced: String
  val settingsGlassPresetCrystal: String
  val settingsGlassResetBtn: String
  val settingsIosAuroraTitle: String
  val settingsIosAuroraSub: String
  val settingsIosAuroraTrialBadge: String
  val settingsIosAuroraUnlockedBadge: String
  val settingsIosAuroraOwnerBadge: String
  val settingsIosAuroraLockedBadge: String
  val settingsIosAuroraUnlockBtn: String
  val settingsIosAuroraTrialHint: String
  val settingsIosAuroraExpiredHint: String
  val settingsIosAuroraOwnerHint: String
  val settingsIndustrialCommandTitle: String
  val settingsIndustrialCommandSub: String
  val settingsPastelDreamTitle: String
  val settingsPastelDreamSub: String
  val settingsObsidianYellowTitle: String
  val settingsObsidianYellowSub: String
  val settingsResetDefaultThemeBtn: String
  val settingsThemePreviewStudioBtn: String
  val settingsThemePreviewStudioTitle: String
  val settingsThemePreviewApplyBtn: String
  val settingsThemePreviewCancelBtn: String
  val settingsContrastProtectedBadge: String
  val settingsRefreshRate120HzNote: String
  val settingsAboutDevByQ: String
  val settingsAboutVersionLabel: String
  // Coins Screen
  val coinsTitle: String
  val coinsSubtitle: String
  val coinsCurrentBalanceLabel: String
  val coinsTotalAccumulatedLabel: String
  val coinsTotalSpentLabel: String
  val coinsUsageTitle: String
  val coinsUsageSubtitle: String
  val coinsDonorLevelsTitle: String
  val coinsDonorLevelsSubtitle: String
  val coinsTopUpTitle: String
  val coinsInsufficientTitle: String
  val coinsInsufficientBodyPrefix: String
  val coinsGoToCoinsBtn: String
  val coinsConfirmTitle: String
  val coinsConfirmMessagePrefix: String
  val coinsConfirmYes: String
  val coinsConfirmCancel: String
  // Report, Holidays, Reminders, Sheet
  val reportTitlePrefix: String
  val reportPeriodPrefix: String
  val reportUnavailableTitle: String
  val reportBackToCurrentBtn: String
  val reportExportSalaryTitle: String
  val reportExportScheduleTitle: String
  val reportSavePdfBtn: String
  val reportPrintPreviewBtn: String
  val reportExportExcelBtn: String
  val reportAttendanceTitle: String
  val reportAbsencesTitle: String
  val holidaysScreenTitlePrefix: String
  val holidaysSyncOnlineBtn: String
  val holidaysAddManualBtn: String
  val remindersTitle: String
  val remindersGenerateMonthBtn: String
  val remindersTestBtn: String
  val sheetDonationTitle: String
  val sheetDonationHeroBadge: String
  val sheetDonationHeroTitle: String
  val sheetDonationHeroBody: String
  val sheetDonationChooseTitle: String
  val sheetDonationChooseSub: String
  val sheetRestorePlayBtn: String
  val settingsSavedSuccess: String
  val settingsSyncedGoogleAccount: String
  val settingsEditDisplayNameTitle: String
  val settingsEditDisplayNameLabel: String
  val settingsEditDisplayNameDesc: String
  val ownerUnlimitedCoinsLabel: String
  // Custom Shift & Manual OT Pay
  val customShiftTitle: String
  val customShiftSubtitle: String
  val customShiftCreateBtn: String
  val customShiftOpenBtn: String
  val customShiftPatternNameLabel: String
  val customShiftTimeLabel: String
  val customShiftWorkHoursLabel: String
  val customShiftStartHourLabel: String
  val customShiftEndHourLabel: String
  val customShiftColorLabel: String
  val customShiftDeleteSlotBtn: String
  val customShiftAddSlotPrefix: String
  val customShiftCycleLabel: String
  val customShiftStartDateLabel: String
  val customShiftSaveBtn: String
  val customShiftApplyBtn: String
  val customShiftEditBtn: String
  val customShiftDuplicateBtn: String
  val customShiftDeleteBtn: String
  val customShiftDeactivateBtn: String
  val customShiftBackRegularBtn: String
  val customShiftManageBtn: String
  val otManualPayOptionalLabel: String
  fun shiftTypeLabel(type: ShiftType): String =
    when (type) {
      ShiftType.PAGI -> if (language == AppLanguage.ENGLISH) "Morning Shift" else "Shift Pagi"
      ShiftType.SORE -> if (language == AppLanguage.ENGLISH) "Afternoon Shift" else "Shift Sore"
      ShiftType.MALAM -> if (language == AppLanguage.ENGLISH) "Night Shift" else "Shift Malam"
      ShiftType.OFF -> if (language == AppLanguage.ENGLISH) "Off / Rest Day" else "Off / Libur"
    }

  fun shiftTypeShort(type: ShiftType): String =
    when (type) {
      ShiftType.PAGI -> if (language == AppLanguage.ENGLISH) "Morning" else "Pagi"
      ShiftType.SORE -> if (language == AppLanguage.ENGLISH) "Afternoon" else "Sore"
      ShiftType.MALAM -> if (language == AppLanguage.ENGLISH) "Night" else "Malam"
      ShiftType.OFF -> "Off"
    }

  fun shiftPatternLabel(system: ShiftPatternSystem): String =
    when (system) {
      ShiftPatternSystem.SHIFT_4_2 ->
        if (language == AppLanguage.ENGLISH) "Shift 4-2 (12 Hours)" else system.label
      ShiftPatternSystem.SHIFT_6_2 ->
        if (language == AppLanguage.ENGLISH) "Shift 6-2 (8 Hours)" else system.label
      ShiftPatternSystem.SHIFT_5_2 -> "Steady-Day (8j)"
    }

  fun shiftPatternShort(system: ShiftPatternSystem): String =
    when (system) {
      ShiftPatternSystem.SHIFT_4_2 -> if (language == AppLanguage.ENGLISH) "4-2 (12h)" else system.shortLabel
      ShiftPatternSystem.SHIFT_6_2 -> if (language == AppLanguage.ENGLISH) "6-2 (8h)" else system.shortLabel
      ShiftPatternSystem.SHIFT_5_2 -> "Steady-Day (8j)"
    }

  fun shiftPatternDesc(system: ShiftPatternSystem): String =
    when (system) {
      ShiftPatternSystem.SHIFT_4_2 ->
        if (language == AppLanguage.ENGLISH)
          "6-day cycle: 2 Morning (07-19), 2 Night (19-07), 2 Off. Includes 4h automatic daily OT."
        else system.description
      ShiftPatternSystem.SHIFT_6_2 ->
        if (language == AppLanguage.ENGLISH)
          "8-day cycle: 2 Morning, 2 Afternoon, 2 Night, 2 Off. No auto OT; use Manual OT."
        else system.description
      ShiftPatternSystem.SHIFT_5_2 ->
        if (language == AppLanguage.ENGLISH)
          "Steady-Day (8j) Mon–Fri (08:00–17:00, 1h break = 8h reg), Sat–Sun Off. Excess hours, Off-day work & public holidays automatically count as overtime."
        else system.description
    }

  fun shift62PhaseLabel(phase: Shift62StartPhase): String =
    if (language == AppLanguage.INDONESIAN) {
      phase.label
    } else {
      when (phase) {
        Shift62StartPhase.PAGI_1 -> "Morning Day 1"
        Shift62StartPhase.PAGI_2 -> "Morning Day 2"
        Shift62StartPhase.SORE_1 -> "Afternoon Day 1"
        Shift62StartPhase.SORE_2 -> "Afternoon Day 2"
        Shift62StartPhase.MALAM_1 -> "Night Day 1"
        Shift62StartPhase.MALAM_2 -> "Night Day 2"
        Shift62StartPhase.OFF_1 -> "Off Day 1"
        Shift62StartPhase.OFF_2 -> "Off Day 2"
      }
    }

  fun horizonLabel(horizon: ScheduleHorizon): String =
    if (language == AppLanguage.INDONESIAN) horizon.label
    else "${horizon.months} ${if (horizon.months == 1) "Month" else "Months"}"

  fun horizonShort(horizon: ScheduleHorizon): String =
    if (language == AppLanguage.INDONESIAN) horizon.shortLabel
    else "${horizon.months} Mo"

  fun themeModeLabel(mode: ThemePreferenceMode): String =
    if (language == AppLanguage.INDONESIAN) mode.label
    else when (mode) {
      ThemePreferenceMode.AUTO_SYSTEM -> "Follow System"
      ThemePreferenceMode.AUTO_TIME -> "Auto Day / Night"
      ThemePreferenceMode.LIGHT -> "Light Mode"
      ThemePreferenceMode.DARK -> "Dark Mode"
    }

  fun themeModeDesc(mode: ThemePreferenceMode): String =
    if (language == AppLanguage.INDONESIAN) mode.description
    else when (mode) {
      ThemePreferenceMode.AUTO_SYSTEM -> "Matches your device system light/dark appearance automatically"
      ThemePreferenceMode.AUTO_TIME -> "Switches between Light and Dark automatically by time"
      ThemePreferenceMode.LIGHT -> "Clean bright appearance with crisp contrast"
      ThemePreferenceMode.DARK -> "Deep dark appearance for comfortable day and night viewing"
    }

  fun themePresetSubtitle(preset: AppThemePreset): String =
    if (language == AppLanguage.INDONESIAN) preset.subtitle
    else when (preset) {
      AppThemePreset.DEFAULT -> "Professional Slate & Emerald"
      AppThemePreset.PASTEL -> "Soft & calming pastels"
      AppThemePreset.PINK -> "Elegant sakura & rose"
      AppThemePreset.GENZ -> "Electric violet & modern"
      AppThemePreset.MILLENIAL -> "Sage green & terracotta"
      AppThemePreset.FORREST -> "Natural pine & forest green"
      AppThemePreset.SMELTER -> "Industrial steel & copper"
      AppThemePreset.WORKSHOP -> "Mechanic blue & tool amber"
      AppThemePreset.PLANT -> "Fresh botanical leaf"
      AppThemePreset.SILVER -> "Metallic silver & monochrome"
      AppThemePreset.INDUSTRIAL_COMMAND -> "Modern industrial steel & precision amber"
      AppThemePreset.PASTEL_DREAM -> "Soft pastel glassmorphism & high clarity"
      AppThemePreset.OBSIDIAN_YELLOW_GLASS -> "Deep obsidian black, electric yellow & frosted glass"
    }

  fun settingsPremiumTrialHint(themeName: String): String =
    if (language == AppLanguage.ENGLISH) {
      "Activate to try $themeName free for 12 hours. Unlock permanently afterward for 10 Coins."
    } else {
      "Aktifkan untuk mencoba $themeName gratis selama 12 jam. Setelah itu dapat dibuka permanen dengan 10 Koin."
    }

  fun settingsPremiumExpiredHint(themeName: String): String =
    if (language == AppLanguage.ENGLISH) {
      "Your 12-hour free trial for $themeName has ended. Redeem 10 Coins to unlock permanently."
    } else {
      "Masa percobaan 12 jam $themeName telah berakhir. Tukar 10 Koin untuk membuka tema selamanya."
    }

  fun textScaleDisplay(scale: TextScaleOption): String =
    if (language == AppLanguage.ENGLISH) {
      val desc =
        when (scale) {
          TextScaleOption.SMALL -> "Compact & fits more on screen"
          TextScaleOption.MEDIUM -> "Balanced standard size"
          TextScaleOption.BIG -> "Bold & easier to read"
        }
      "${scale.label}: $desc"
    } else {
      "${scale.label} (${scale.indonesianLabel}): ${scale.description}"
    }

  fun allowanceTypeLabel(type: AllowancePaymentType): String =
    if (language == AppLanguage.INDONESIAN) type.label
    else when (type) {
      AllowancePaymentType.MONTHLY_FIXED -> "Fixed Monthly"
      AllowancePaymentType.PER_ATTENDANCE_DAY -> "Per Attendance Day"
      AllowancePaymentType.SHIFT_PREMIUM -> "Shift Premium (Afternoon & Night)"
    }

  fun allowanceTypeShort(type: AllowancePaymentType): String =
    if (language == AppLanguage.INDONESIAN) type.shortLabel
    else when (type) {
      AllowancePaymentType.MONTHLY_FIXED -> "Monthly"
      AllowancePaymentType.PER_ATTENDANCE_DAY -> "Per Day"
      AllowancePaymentType.SHIFT_PREMIUM -> "Sore/Malam"
    }

  fun otLegalBasisShort(basis: OtLegalBasis): String =
    if (language == AppLanguage.INDONESIAN) basis.shortLabel
    else when (basis) {
      OtLegalBasis.PP_35_2021 -> "Gov Reg 35/2021"
      OtLegalBasis.PKB_PERUSAHAAN -> "Company CBA"
      OtLegalBasis.CUSTOM -> "Custom"
    }

  fun otLegalBasisDesc(basis: OtLegalBasis): String =
    if (language == AppLanguage.INDONESIAN) basis.description
    else when (basis) {
      OtLegalBasis.PP_35_2021 -> "Indonesia Kemnaker standard (1.5x/2x workday; 2x–4x rest/holiday)"
      OtLegalBasis.PKB_PERUSAHAAN -> "Follows Collective Bargaining Agreement rates configured by user"
      OtLegalBasis.CUSTOM -> "Multipliers and hourly divisor configured manually by user"
    }

  fun workTimePatternShort(pattern: WorkTimePattern): String =
    if (language == AppLanguage.INDONESIAN) pattern.shortLabel
    else when (pattern) {
      WorkTimePattern.FIVE_DAYS_40H -> "5 Days (40h)"
      WorkTimePattern.SIX_DAYS_40H -> "6 Days (40h)"
    }

  fun workTimePatternDesc(pattern: WorkTimePattern): String =
    if (language == AppLanguage.INDONESIAN) pattern.description
    else when (pattern) {
      WorkTimePattern.FIVE_DAYS_40H -> "Rest/Holiday: Hrs 1–8 = 2x, Hr 9 = 3x, Hr 10+ = 4x"
      WorkTimePattern.SIX_DAYS_40H -> "Rest/Holiday: Hrs 1–7 = 2x, Hr 8 = 3x, Hr 9+ = 4x"
    }

  fun wageCompLabel(mode: OtWageComponentMode): String =
    if (language == AppLanguage.INDONESIAN) mode.label
    else when (mode) {
      OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES -> "Basic Salary + Fixed Allowances"
      OtWageComponentMode.BASIC_SALARY_ONLY -> "Basic Salary Only"
    }

  fun wageCompDesc(mode: OtWageComponentMode): String =
    if (language == AppLanguage.INDONESIAN) mode.description
    else when (mode) {
      OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES -> "Monthly fixed wage components per regulation"
      OtWageComponentMode.BASIC_SALARY_ONLY -> "Uses only Basic Salary as hourly base"
    }

  fun donorStatusLabel(status: DonorStatus): String =
    status.localizedLabel(isEnglish = language == AppLanguage.ENGLISH)

  fun donorThankYou(status: DonorStatus): String =
    if (language == AppLanguage.INDONESIAN) status.thankYouMessage
    else when (status) {
      DonorStatus.NONE -> ""
      DonorStatus.SAHABAT_KOPI -> "Thank you for becoming Coffee Ally! Your kindness energizes SuperShift."
      DonorStatus.MITRA_SETIA -> "Proud to honor you as Loyal Partner! Thank you for keeping SuperShift reliable."
      DonorStatus.PATRON_UTAMA -> "Special honor as Loyal Supporter! Your support makes a huge impact."
      DonorStatus.LEGENDA_SUPERSHIFT -> "Highest honor as The Best! Forever grateful for your incredible support."
    }

  fun todayShiftSubtitle(shift: ShiftType?, customName: String?, timeRange: String, inHorizon: Boolean): String {
    if (!inHorizon || shift == null) return subtitleOutOfHorizon
    if (customName != null) {
      return if (language == AppLanguage.ENGLISH) {
        "Today's shift: $customName ($timeRange)."
      } else {
        "Hari ini terjadwal $customName ($timeRange)."
      }
    }
    return when (shift) {
      ShiftType.PAGI ->
        if (language == AppLanguage.ENGLISH) "Today is Morning Shift ($timeRange)."
        else "Hari ini Anda masuk Shift Pagi ($timeRange)."
      ShiftType.SORE ->
        if (language == AppLanguage.ENGLISH) "Today is Afternoon Shift ($timeRange)."
        else "Hari ini Anda masuk Shift Sore ($timeRange)."
      ShiftType.MALAM ->
        if (language == AppLanguage.ENGLISH) "Today is Night Shift ($timeRange)."
        else "Hari ini Anda masuk Shift Malam ($timeRange)."
      ShiftType.OFF -> subtitleOffDay
    }
  }

  fun formatTodayBadge(shiftLabel: String, timeRange: String, isOffOt: Boolean, offNetMinutes: Int, manualOtCount: Int, manualOtMinutes: Int): String {
    val otSuffix =
      if (manualOtCount > 0) {
        val dur = formatDurationMinutes(manualOtMinutes)
        if (language == AppLanguage.ENGLISH) " • $manualOtCount OT ($dur)" else " • $manualOtCount OT ($dur)"
      } else ""
    return if (isOffOt) {
      "$todayOffOtPrefix (${formatDurationMinutes(offNetMinutes)})$otSuffix"
    } else {
      "$todayLabel: $shiftLabel ($timeRange)$otSuffix"
    }
  }
}

@Immutable
private object IndonesianStrings : AppStrings {
  override val language = AppLanguage.INDONESIAN
  override val navCalendar = "Kalender"
  override val navReport = "Laporan"
  override val navHolidays = "Libur"
  override val navCoins = "Koin"
  override val navReminders = "Pengingat"
  override val navSettings = "Atur"
  override val topSyncGuestDesc = "Cloud Sync Offline"
  override val topSyncGoogleDesc = "Sinkronisasi Cloud Aktif"
  override val topDeveloperDesc = "Buka Developer Center"
  override val topDonateDesc = "Donasi dukung pengembang"
  override val guestModeBanner = "Terhubung dengan akun Google & Cloud Firestore untuk sinkronisasi otomatis."
  override val permissionNotificationGranted = "Izin notifikasi diaktifkan"
  override val permissionNotificationDenied = "Izin notifikasi ditolak"
  override val authTagline = "Kelola Shift, Kendalikan Waktu."
  override val authFeatureSchedule = "Kelola\nJadwal Shift"
  override val authFeatureAttendance = "Pantau\nKehadiran"
  override val authFeatureReminder = "Dapatkan\nPengingat"
  override val authCheckingSession = "Memeriksa sesi Google..."
  override val authConnectingGoogle = "Menghubungkan akun Google..."
  override val authSignInGoogle = "Masuk dengan Google"
  override val authSignInGuestTitle = "Masuk dengan Google"
  override val authSignInGuestSubtitle = "Sinkronisasi Cloud Firestore"
  override val authGuestFooter = "Masuk menggunakan akun Google untuk sinkronisasi jadwal shift, absensi, dan penggajian di Cloud Firestore."
  override val authWorkerNameLabel = "Email Google"
  override val authWorkerNamePlaceholder = "Otomatis melalui akun Google perangkat"
  override val authSignInWorkerBtn = "Masuk dengan Google"
  override val authStaffPanelTitle = "Deteksi Peran Otomatis"
  override val authStaffPanelSubtitle = "Owner & Admin terdeteksi otomatis saat masuk dengan email Google terdaftar"
  override val authLocalPrivacyFooter = "Jadwal shift, lembur, dan pengaturan Anda tersinkronisasi aman di Cloud Firestore dengan akun Google Anda. Akses Owner & Admin terdeteksi otomatis."
  override val defaultGuestName = "Rekan Shift"
  override val defaultMemberName = "Rekan Shift"
  override val badgeDeveloper = "DEVELOPER"
  override val badgeGuestLocal = "CLOUD SYNC"
  override val dailyWisdomLabel = "Kalimat Bijak Hari Ini"
  override val subtitleOffDay = "Hari ini Anda Off / Libur. Selamat beristirahat!"
  override val subtitleOutOfHorizon = "Jadwal belum digenerate untuk hari ini. Pilih durasi kalender di bawah."
  override val todayLabel = "Hari Ini"
  override val todayOffOtPrefix = "Hari Ini: Lembur Hari Off"
  override val startDateButton = "Atur Mulai"
  override val quickGenerateTitle = "Generate Jadwal Cepat"
  override val prevMonthDesc = "Bulan sebelumnya"
  override val nextMonthDesc = "Bulan berikutnya"
  override val jumpTodayDesc = "Ke bulan ini"
  override val tapDateHintPrefix = "Jadwal"
  override val tapDateHintSuffix = "bulan • Tap tanggal untuk detail"
  override val outOfHorizonHint = "Kalender biasa (di luar jadwal)"
  override val weekdaysShort = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
  override val legendPagi = "Pagi (P)"
  override val legendSore = "Sore (S)"
  override val legendMalam = "Malam (M)"
  override val legendOff = "Off (L)"
  override val legendManualOt = "Penanda OT Manual"
  override val legendHolidayOt = "OT Tgl Merah"
  override val monthHolidaysTitle = "Tanggal Merah Bulan Ini"
  override val syncLabel = "Sinkron"
  override val syncingLabel = "Sinkron..."
  override val noHolidaysMonth = "Tidak ada tanggal merah pada bulan"
  override val holidayOutOfHorizon = "Libur Nasional (di luar rentang jadwal)"
  override val holidayAutoOt = "Overtime Tanggal Merah"
  override val holidayAddManualOtHint = "Klik untuk tambah OT Libur Resmi"
  override val holidayNotAttended = "Tidak masuk kerja"
  override val outsideHorizonHolidayLabel = "Libur"
  override val dashScheduleTodayLabel = "Jadwal kerja hari ini"
  override val dashStatusLabel = "Status"
  override val dashDurationLabel = "Durasi"
  override val dashWorkingStatus = "Masuk Kerja"
  override val dashOffStatus = "Libur / Istirahat"
  override val dashOffOtStatus = "Lembur Hari Off"
  override val dashNotSetTitle = "Jadwal Shift Belum Diatur"
  override val dashNotSetDesc = "Atur tanggal mulai siklus dan durasi jadwal untuk melihat jadwal shift Anda."
  override val dashSetupScheduleBtn = "Atur Jadwal"
  override val dashCalendarTitle = "Kalender Shift"
  override val dashHolidaysTitle = "Tanggal Merah Bulan Ini"
  override val dashNoHolidaysAvailable = "Belum ada data tanggal merah pada bulan ini."
  override val dashEntryTimeLabel = "Masuk"
  override val dashExitTimeLabel = "Pulang"
  override val settingsSignOutDialogTitle = "Keluar dari Akun Google?"
  override val settingsSignOutDialogBody = "Data jadwal shift, absensi, tunjangan, dan pengaturan gaji Anda tetap tersinkronisasi aman di Cloud Firestore."
  override val confirmSignOut = "Keluar"
  override val cancel = "Batal"
  override val save = "Simpan"
  override val settingsLoginTitle = "Akun Google & Cloud Sync"
  override val settingsGuestTitle = "Akun Google Belum Terhubung"
  override val settingsGuestSubtitle = "Masuk dengan Google untuk menyinkronkan data ke Cloud Firestore"
  override val settingsGuestHint = "Akses Owner & Admin terdeteksi otomatis sesuai email Google yang terdaftar."
  override val settingsSignInGoogleBtn = "Masuk dengan Google"
  override val settingsAuthScreenBtn = "Layar Masuk"
  override val settingsGoogleConnectedTitle = "Akun Google Terhubung"
  override val settingsSyncActive = "Sinkronisasi Cloud Firestore aktif"
  override val settingsSyncingDefault = "Menyinkronkan data ke Cloud Firestore..."
  override val settingsSyncNowBtn = "Sinkronkan Sekarang"
  override val settingsSignOutBtn = "Keluar Akun"
  override val settingsDonationTitle = "Donasi & Dukungan"
  override val settingsDonationSubtitle = "Seluruh fitur SuperShift gratis untuk semua pengguna"
  override val settingsDonateAgainBtn = "Donasi Lagi & Lihat Apresiasi"
  override val settingsDonateNowBtn = "Donasi Sekarang"
  override val settingsShiftPatternTitle = "Pilihan Sistem Pola Shift"
  override val settingsStartDateBtn = "Tanggal Mulai"
  override val settings62PhaseTitle = "Mulai dari Pagi Ke-1"
  override val settings62HoursTitle = "Jam Kerja Shift 6-2:"
  override val settings62SaveHoursBtn = "Simpan Jam 6-2"
  override val settings62ResetHoursBtn = "Reset Default"
  override val settings62HoursSavedMsg = "Jam kerja Shift 6-2 disimpan"
  override val settings62HoursResetMsg = "Jam kerja Shift 6-2 dikembalikan ke default (07:00 / 15:00 / 23:00)"
  override val settingsStartTimeBtn = "Mulai"
  override val settingsEndTimeBtn = "Selesai"
  override val settingsDurationPrefix = "Durasi"
  override val settingsPayrollMasterTitle = "Tampilkan Estimasi Gaji & Penggajian"
  override val settingsPayrollEnabledDesc = "Aktif — Gaji, tunjangan, OT & potongan ditampilkan"
  override val settingsPayrollHiddenDesc = "Nonaktif — Fokus pada jadwal shift & kehadiran"
  override val settingsPayrollEnabledToast = "Fitur estimasi gaji & penggajian diaktifkan"
  override val settingsPayrollHiddenToast = "Fitur gaji disembunyikan (Mode Jadwal Shift saja)"
  override val settingsBasicAllowanceTitle = "Gaji Pokok & Tunjangan"
  override val settingsBasicSalaryLabel = "Gaji Pokok (Rp / bulan)"
  override val settingsSaveBasicSalaryBtn = "Simpan Gaji Pokok"
  override val settingsBasicSalarySavedMsg = "Gaji pokok disimpan"
  override val settingsAllowancesTitle = "Daftar Tunjangan Lainnya"
  override val settingsAllowancesSubtitle = "Tetap bulanan, per hari hadir, atau Premi Shift"
  override val settingsAddAllowanceBtn = "Tambah"
  override val settingsNoAllowancesText = "Belum ada tunjangan. Tekan \"Tambah\" untuk menambahkan."
  override val settingsOtHourlyPreview = "Upah Sejam Dasar OT"
  override val settingsCutoffTitle = "Cut-Off Periode Penggajian"
  override val settingsCutoffFullMonth = "Periode: Tgl 1 s/d akhir bulan."
  override val settingsCutoffFullChip = "1 – Akhir Bulan"
  override val settingsDeductionsTitle = "Potongan BPJS & PPh 21 (Opsional)"
  override val settingsDeductionsSubtitle = "Hitung estimasi gaji bersih (Take-Home Pay) di Laporan."
  override val settingsBpjsKesTitle = "BPJS Kesehatan (1%)"
  override val settingsBpjsKesSub = "Maks. dasar upah Rp 12.000.000"
  override val settingsBpjsJhtTitle = "BPJS Ketenagakerjaan JHT (2%)"
  override val settingsBpjsJhtSub = "2% Gaji Pokok + Tunjangan Tetap"
  override val settingsBpjsJpTitle = "BPJS Jaminan Pensiun / JP (1%)"
  override val settingsBpjsJpSub = "Maks. dasar upah Rp 10.547.400"
  override val settingsPph21Title = "Estimasi PPh 21 (TER Kategori A)"
  override val settingsPph21Sub = "Tarif Efektif Rata-Rata PMK 168/2023"
  override val settingsOtPolicyTitle = "Kebijakan & Rumus Lembur (OT)"
  override val settingsOtPolicySubtitle = "Atur dasar hukum, pola kerja, pembagi & pengali OT"
  override val settingsOtLegalBasisLabel = "Dasar Hukum / Perjanjian:"
  override val settingsOtWorkPatternLabel = "Pola Waktu Kerja (Hari OFF & Libur):"
  override val settingsOtWageCompLabel = "Komponen Upah Dasar OT:"
  override val settingsOtDivisorLabel = "Pembagi Upah/Jam"
  override val settingsOtSpecialMultLabel = "Tarif Khusus PKB (×)"
  override val settingsOtFirstMultLabel = "Hari Kerja Jam 1 (×)"
  override val settingsOtNextMultLabel = "Jam ke-2 dst (×)"
  override val settingsOtIncludePendingTitle = "Hitung OT Pending dalam Estimasi"
  override val settingsOtIncludePendingSub = "Nonaktifkan untuk hanya menghitung OT Disetujui"
  override val settingsOtPolicyNoteLabel = "Catatan Kebijakan / PKB (opsional)"
  override val settingsOtSavePolicyBtn = "Simpan Kebijakan OT"
  override val settingsOtPolicySavedMsg = "Kebijakan & rumus OT disimpan"
  override val settingsAppearanceTitle = "Tema & Mode Tampilan"
  override val settingsAppearanceSubtitle = "Pilih Mode Gelap, Mode Terang, dan Liquid Glass"
  override val settingsThemeModeSubheading = "Mode Tampilan:"
  override val settingsThemeColorSubheading = "Tema Warna:"
  override val settingsTextScaleTitle = "Ukuran Teks"
  override val settingsTextScaleSubtitle = "Atur ukuran teks seluruh layar aplikasi"
  override val settingsLanguageTitle = "Bahasa / Language"
  override val settingsLanguageSubtitle = "Pilih bahasa tampilan aplikasi"
  override val settingsLanguageChangedPrefix = "Bahasa diubah ke"
  override val settingsDevTitle = "Developer Center"
  override val settingsDevSubtitlePrefix = "Terautentikasi sebagai"
  override val settingsDevOpenBtn = "Buka Developer Center"
  override val settingsAboutBadge = "Developer: byQ"
  override val settingsAboutDescription = "SuperShift adalah aplikasi manajemen jadwal kerja yang dirancang untuk membantu pengguna mengatur pola shift Reguler, mengelola lembur (overtime), memantau kalender kerja, serta menghitung hak lembur secara praktis dan akurat. Dilengkapi fitur kustomisasi jadwal, pengingat aktivitas, laporan Upah dan sinkronisasi data berbasis cloud, SuperShift menghadirkan pengelolaan waktu kerja yang lebih terstruktur, fleksibel, dan efisien dalam satu platform."
  override val settingsAboutSlogan = "SuperShift — Smart Shift Management, Simplify Your Work."
  override val settingsHeaderTitle = "Pengaturan"
  override val settingsHeaderSubtitle = "Kelola dan sesuaikan SuperShift"
  override val settingsSectionMain = "Pengaturan Utama"
  override val settingsSectionPersonalization = "Personalisasi"
  override val settingsSectionOther = "Lainnya"
  override val settingsConnectGoogleBtn = "Masuk dengan Google"
  override val settingsCloudStorageLabel = "Cloud Firestore Aktif"
  override val settingsLocalStorageLabel = "Cloud Sync"
  override val settingsBackToDashboardDesc = "Kembali ke Pengaturan"
  override val settingsMenuShiftTitle = "Pola & Jadwal Shift"
  override val settingsMenuShiftDesc = "Pola 4–2, 6–2 & Steady-Day (8j), tanggal mulai"
  override val settingsMenuSalaryTitle = "Gaji & Tunjangan"
  override val settingsMenuSalaryDesc = "Gaji pokok, tunjangan & cut-off"
  override val settingsMenuOvertimeTitle = "Lembur (Overtime)"
  override val settingsMenuOvertimeDesc = "Dasar hukum, pola waktu & rumus OT"
  override val settingsMenuDeductionTitle = "Potongan & Pajak"
  override val settingsMenuDeductionDesc = "BPJS Kesehatan, JHT, JP & PPh 21"
  override val settingsMenuLeaveTitle = "Cuti & Hak Libur"
  override val settingsMenuLeaveDesc = "Kuota tahunan, tambah bulanan & cuti khusus"
  override val settingsMenuAppearanceTitle = "Tema & Tampilan"
  override val settingsMenuAppearanceDesc = "Mode Gelap / Terang, Liquid Glass & teks"
  override val settingsMenuLanguageTitle = "Bahasa"
  override val settingsMenuLanguageDesc = "Bahasa Indonesia & English"
  override val settingsMenuBackupTitle = "Akun Google & Cloud Sync"
  override val settingsMenuBackupDesc = "Sinkronisasi Cloud Firestore & hapus akun"
  override val settingsMenuRemindersTitle = "Notifikasi dan Pengingat"
  override val settingsMenuRemindersDesc = "Alarm pengingat shift & tes notifikasi"
  override val settingsMenuAboutTitle = "Tentang SuperShift"
  override val settingsMenuAboutDesc = "Versi aplikasi & developer byQ"
  override val settingsMenuInboxTitle = "Kotak Masuk"
  override val settingsMenuInboxDesc = "Pesan & balasan dari Owner Developer / Admin"
  override val settingsMenuFeedbackTitle = "Feedback & Support"
  override val settingsMenuFeedbackDesc = "Kirim masukan & pantau balasan tiket"
  override val settingsLiquidGlassTitle = "Liquid Glass Modern"
  override val settingsLiquidGlassSub = "Efek gelas kaca transparan 120Hz dengan pantulan cahaya"
  override val settingsLiquidGlassActiveLabel = "Liquid Glass"
  override val settingsGlassTransparencyTitle = "Level Transparansi Per Tema"
  override val settingsGlassTransparencySub = "Atur tingkat bening kaca tiap tema sambil menjaga keterbacaan WCAG"
  override val settingsGlassPresetFrosted = "Buram"
  override val settingsGlassPresetBalanced = "Seimbang"
  override val settingsGlassPresetCrystal = "Bening"
  override val settingsGlassResetBtn = "Reset Level"
  override val settingsIosAuroraTitle = "Tema Premium iOS Aurora"
  override val settingsIosAuroraSub = "Liquid Glass, gradasi Aurora, soft depth & animasi spring iOS"
  override val settingsIosAuroraTrialBadge = "Percobaan Gratis 12 Jam"
  override val settingsIosAuroraUnlockedBadge = "Terbuka Permanen"
  override val settingsIosAuroraOwnerBadge = "Owner Unlimited"
  override val settingsIosAuroraLockedBadge = "Terkunci (10 Koin)"
  override val settingsIosAuroraUnlockBtn = "Buka Permanen (10 Koin)"
  override val settingsIosAuroraTrialHint = "Aktifkan untuk mencoba gratis selama 12 jam. Setelah itu dapat dibuka permanen dengan 10 Koin."
  override val settingsIosAuroraExpiredHint = "Masa percobaan 12 jam telah berakhir. Tukar 10 Koin untuk membuka tema iOS Aurora selamanya."
  override val settingsIosAuroraOwnerHint = "Khusus Owner: Akses penuh tanpa batas & gratis selamanya (koin unlimited)."
  override val settingsIndustrialCommandTitle = "Industrial Command"
  override val settingsIndustrialCommandSub = "Dasbor teknologi industri modern, permukaan baja presisi & aksen command amber"
  override val settingsPastelDreamTitle = "Pastel Dream"
  override val settingsPastelDreamSub = "Pastel glassmorphism premium lembut dengan lapisan buram berkapasitas kontras tinggi"
  override val settingsObsidianYellowTitle = "Obsidian Yellow Glass"
  override val settingsObsidianYellowSub = "Dark Glassmorphism hitam pekat, kuning elektrik, panel kaca bening & kedalaman ambient"
  override val settingsResetDefaultThemeBtn = "Reset ke Tema Default"
  override val settingsThemePreviewStudioBtn = "Theme Preview Studio"
  override val settingsThemePreviewStudioTitle = "Theme Preview Studio"
  override val settingsThemePreviewApplyBtn = "Terapkan Tema"
  override val settingsThemePreviewCancelBtn = "Batal"
  override val settingsContrastProtectedBadge = "WCAG 2.2 AA Terjaga"
  override val settingsRefreshRate120HzNote = "Dioptimalkan untuk animasi mulus hingga 120Hz"
  override val settingsAboutDevByQ = "byQ"
  override val settingsAboutVersionLabel = "Versi Aplikasi"
  override val coinsTitle = "Koin & Apresiasi"
  override val coinsSubtitle = "Saldo koin, donasi & lencana donatur"
  override val coinsCurrentBalanceLabel = "Saldo Koin Aktif"
  override val coinsTotalAccumulatedLabel = "Total Akumulasi Koin"
  override val coinsTotalSpentLabel = "Koin Terpakai"
  override val coinsUsageTitle = "Penggunaan Koin (1 Koin / Aksi)"
  override val coinsUsageSubtitle = "Bonus 10 koin awal saat install pertama"
  override val coinsDonorLevelsTitle = "Reward For Donatur"
  override val coinsDonorLevelsSubtitle = "Raih lencana donatur eksklusif"
  override val coinsTopUpTitle = "Tambah Koin via Donasi"
  override val coinsInsufficientTitle = "Saldo Koin Habis"
  override val coinsInsufficientBodyPrefix = "Aksi berikut memerlukan 1 koin:"
  override val coinsGoToCoinsBtn = "Lihat Koin & Donasi"
  override val coinsConfirmTitle = "Konfirmasi Penggunaan Koin"
  override val coinsConfirmMessagePrefix = "Apakah Anda yakin menggunakan 1 koin untuk"
  override val coinsConfirmYes = "Ya"
  override val coinsConfirmCancel = "Cancel"
  override val reportTitlePrefix = "Laporan"
  override val reportPeriodPrefix = "Periode"
  override val reportUnavailableTitle = "Laporan Belum Tersedia"
  override val reportBackToCurrentBtn = "Kembali ke Periode Berjalan"
  override val reportExportSalaryTitle = "Ekspor Slip Gaji & Rekap OT (PDF / Excel)"
  override val reportExportScheduleTitle = "Ekspor Rekap Jadwal & OT (PDF / Excel)"
  override val reportSavePdfBtn = "Simpan PDF"
  override val reportPrintPreviewBtn = "Cetak / Preview"
  override val reportExportExcelBtn = "Ekspor Excel (.xlsx)"
  override val reportAttendanceTitle = "Rekap Kehadiran & Jam Kerja"
  override val reportAbsencesTitle = "Rincian Tidak Masuk"
  override val holidaysScreenTitlePrefix = "Libur Nasional"
  override val holidaysSyncOnlineBtn = "Sinkronkan Online"
  override val holidaysAddManualBtn = "Tambah Manual"
  override val remindersTitle = "Pengingat Jadwal Shift"
  override val remindersGenerateMonthBtn = "Jadwalkan Bulan Ini"
  override val remindersTestBtn = "Tes"
  override val sheetDonationTitle = "Donasi & Dukungan"
  override val sheetDonationHeroBadge = "Semua Fitur SuperShift Gratis"
  override val sheetDonationHeroTitle = "Dukung Pengembangan SuperShift"
  override val sheetDonationHeroBody = "Seluruh fitur kalender, tema warna, ekspor PDF, BPJS/PPh 21, dan pengingat dapat digunakan gratis sepenuhnya. Jika aplikasi ini membantu kerja Anda, Anda dapat mendukung pengembang lewat donasi sukarela."
  override val sheetDonationChooseTitle = "Pilih Dukungan Donasi (Google Play)"
  override val sheetDonationChooseSub = "Setiap donasi sukarela akan otomatis menyematkan lencana Status Donatur pada beranda dan profil Anda."
  override val sheetRestorePlayBtn = "Pulihkan Riwayat Google Play"
  override val settingsSavedSuccess = "Pengaturan berhasil"
  override val settingsSyncedGoogleAccount = "Tersinkronisasi Akun Google"
  override val settingsEditDisplayNameTitle = "Ubah Nama Tampilan"
  override val settingsEditDisplayNameLabel = "Nama Tampilan"
  override val settingsEditDisplayNameDesc = "Ubah nama tampilan"
  override val ownerUnlimitedCoinsLabel = "Unlimited (Owner)"
  override val customShiftTitle = "Custom Shift"
  override val customShiftSubtitle = "Atur pola shift fleksibel 2–6 jadwal dengan siklus dan warna gradasi sendiri"
  override val customShiftCreateBtn = "Buat Pola Custom Shift"
  override val customShiftOpenBtn = "Custom Shift"
  override val customShiftPatternNameLabel = "Nama Pola Shift"
  override val customShiftTimeLabel = "Waktu"
  override val customShiftWorkHoursLabel = "Jam Kerja"
  override val customShiftStartHourLabel = "Jam Masuk"
  override val customShiftEndHourLabel = "Jam Selesai"
  override val customShiftColorLabel = "Warna"
  override val customShiftDeleteSlotBtn = "Hapus Jadwal"
  override val customShiftAddSlotPrefix = "Tambah Jadwal"
  override val customShiftCycleLabel = "Siklus"
  override val customShiftStartDateLabel = "Mulai Tanggal"
  override val customShiftSaveBtn = "Simpan"
  override val customShiftApplyBtn = "Terapkan (Apply)"
  override val customShiftEditBtn = "Edit"
  override val customShiftDuplicateBtn = "Duplikat"
  override val customShiftDeleteBtn = "Hapus"
  override val customShiftDeactivateBtn = "Nonaktifkan"
  override val customShiftBackRegularBtn = "Kembali ke Shift Reguler"
  override val customShiftManageBtn = "Atur Custom Shift"
  override val otManualPayOptionalLabel = "Masukkan Jumlah Bayar Overtime (Rp, Opsional)"
}

@Immutable
private object EnglishStrings : AppStrings {
  override val language = AppLanguage.ENGLISH
  override val navCalendar = "Calendar"
  override val navReport = "Report"
  override val navHolidays = "Holidays"
  override val navCoins = "Coins"
  override val navReminders = "Reminders"
  override val navSettings = "Settings"
  override val topSyncGuestDesc = "Cloud Sync Offline"
  override val topSyncGoogleDesc = "Cloud Sync Active"
  override val topDeveloperDesc = "Open Developer Center"
  override val topDonateDesc = "Donate to support developer"
  override val guestModeBanner = "Connected with Google Account & Cloud Firestore for automatic synchronization."
  override val permissionNotificationGranted = "Notification permission enabled"
  override val permissionNotificationDenied = "Notification permission denied"
  override val authTagline = "Manage Shifts, Master Your Time."
  override val authFeatureSchedule = "Manage\nShift Schedule"
  override val authFeatureAttendance = "Track\nAttendance"
  override val authFeatureReminder = "Get\nReminders"
  override val authCheckingSession = "Checking Google session..."
  override val authConnectingGoogle = "Connecting Google account..."
  override val authSignInGoogle = "Sign in with Google"
  override val authSignInGuestTitle = "Sign in with Google"
  override val authSignInGuestSubtitle = "Cloud Firestore Sync"
  override val authGuestFooter = "Sign in with your Google account to sync shift schedules, attendance logs, and payroll across Cloud Firestore."
  override val authWorkerNameLabel = "Google Email"
  override val authWorkerNamePlaceholder = "Handled automatically by your device Google account"
  override val authSignInWorkerBtn = "Sign in with Google"
  override val authStaffPanelTitle = "Automatic Role Detection"
  override val authStaffPanelSubtitle = "Owner & Admin roles are automatically detected from your verified Google email"
  override val authLocalPrivacyFooter = "Your shift schedules, overtime, and payroll settings sync securely via Cloud Firestore. Owner & Admin access is detected automatically."
  override val defaultGuestName = "Shift Mate"
  override val defaultMemberName = "Shift Mate"
  override val badgeDeveloper = "DEVELOPER"
  override val badgeGuestLocal = "CLOUD SYNC"
  override val dailyWisdomLabel = "Daily Quote"
  override val subtitleOffDay = "You are Off today. Have a restful day!"
  override val subtitleOutOfHorizon = "No shift generated for today yet. Pick a schedule horizon below."
  override val todayLabel = "Today"
  override val todayOffOtPrefix = "Today: Off-Day Overtime"
  override val startDateButton = "Start Date"
  override val quickGenerateTitle = "Quick Schedule Horizon"
  override val prevMonthDesc = "Previous month"
  override val nextMonthDesc = "Next month"
  override val jumpTodayDesc = "Jump to this month"
  override val tapDateHintPrefix = "Month"
  override val tapDateHintSuffix = "in schedule • Tap any date for details"
  override val outOfHorizonHint = "Regular calendar (outside generated schedule)"
  override val weekdaysShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
  override val legendPagi = "Morning (P)"
  override val legendSore = "Afternoon (S)"
  override val legendMalam = "Night (M)"
  override val legendOff = "Off (L)"
  override val legendManualOt = "Manual OT Badge"
  override val legendHolidayOt = "Holiday OT"
  override val monthHolidaysTitle = "Holidays This Month"
  override val syncLabel = "Sync"
  override val syncingLabel = "Syncing..."
  override val noHolidaysMonth = "No holidays in"
  override val holidayOutOfHorizon = "Public Holiday (outside schedule range)"
  override val holidayAutoOt = "Holiday Overtime"
  override val holidayAddManualOtHint = "Tap to add Public Holiday OT"
  override val holidayNotAttended = "Did not work"
  override val outsideHorizonHolidayLabel = "Holiday"
  override val dashScheduleTodayLabel = "Today's work schedule"
  override val dashStatusLabel = "Status"
  override val dashDurationLabel = "Duration"
  override val dashWorkingStatus = "On Duty"
  override val dashOffStatus = "Off / Rest Day"
  override val dashOffOtStatus = "Off-Day Overtime"
  override val dashNotSetTitle = "Shift Schedule Not Configured"
  override val dashNotSetDesc = "Set your cycle start date and schedule horizon to view your shifts."
  override val dashSetupScheduleBtn = "Configure"
  override val dashCalendarTitle = "Shift Calendar"
  override val dashHolidaysTitle = "Holidays This Month"
  override val dashNoHolidaysAvailable = "No holiday data available for this month yet."
  override val dashEntryTimeLabel = "In"
  override val dashExitTimeLabel = "Out"
  override val settingsSignOutDialogTitle = "Sign out of Google account?"
  override val settingsSignOutDialogBody = "All your shift schedules, attendance logs, allowances, and payroll settings remain safely synced in Cloud Firestore."
  override val confirmSignOut = "Sign Out"
  override val cancel = "Cancel"
  override val save = "Save"
  override val settingsLoginTitle = "Google Account & Cloud Sync"
  override val settingsGuestTitle = "Google Account Not Connected"
  override val settingsGuestSubtitle = "Sign in with Google to sync your data to Cloud Firestore"
  override val settingsGuestHint = "Owner & Admin roles are detected automatically from your verified Google email."
  override val settingsSignInGoogleBtn = "Sign in with Google"
  override val settingsAuthScreenBtn = "Sign-In Screen"
  override val settingsGoogleConnectedTitle = "Google Account Connected"
  override val settingsSyncActive = "Cloud Firestore sync active"
  override val settingsSyncingDefault = "Syncing data with Cloud Firestore..."
  override val settingsSyncNowBtn = "Sync Now"
  override val settingsSignOutBtn = "Sign Out"
  override val settingsDonationTitle = "Donation & Support"
  override val settingsDonationSubtitle = "All SuperShift features are free for every user"
  override val settingsDonateAgainBtn = "Donate Again & View Appreciation"
  override val settingsDonateNowBtn = "Donate Now"
  override val settingsShiftPatternTitle = "Shift Pattern System"
  override val settingsStartDateBtn = "Start Date"
  override val settings62PhaseTitle = "Starts on Morning Day 1"
  override val settings62HoursTitle = "Shift 6-2 Working Hours:"
  override val settings62SaveHoursBtn = "Save 6-2 Hours"
  override val settings62ResetHoursBtn = "Reset Default"
  override val settings62HoursSavedMsg = "Shift 6-2 working hours saved"
  override val settings62HoursResetMsg = "Shift 6-2 working hours reset to default (07:00 / 15:00 / 23:00)"
  override val settingsStartTimeBtn = "Start"
  override val settingsEndTimeBtn = "End"
  override val settingsDurationPrefix = "Duration"
  override val settingsPayrollMasterTitle = "Salary Estimate & Payroll Settings"
  override val settingsPayrollEnabledDesc = "Enabled — Salary, allowances, OT & deductions shown"
  override val settingsPayrollHiddenDesc = "Hidden — Focuses on shift schedule & attendance"
  override val settingsPayrollEnabledToast = "Salary estimation & payroll settings enabled"
  override val settingsPayrollHiddenToast = "Payroll features hidden (Shift Schedule mode only)"
  override val settingsBasicAllowanceTitle = "Basic Salary & Allowances"
  override val settingsBasicSalaryLabel = "Basic Salary (Rp / month)"
  override val settingsSaveBasicSalaryBtn = "Save Basic Salary"
  override val settingsBasicSalarySavedMsg = "Basic salary saved"
  override val settingsAllowancesTitle = "Other Allowances"
  override val settingsAllowancesSubtitle = "Fixed monthly, daily attendance, or Shift Premium"
  override val settingsAddAllowanceBtn = "Add"
  override val settingsNoAllowancesText = "No allowances yet. Tap \"Add\" to create one."
  override val settingsOtHourlyPreview = "OT Base Hourly Rate"
  override val settingsCutoffTitle = "Payroll Cut-Off Period"
  override val settingsCutoffFullMonth = "Active period: Day 1 to end of month."
  override val settingsCutoffFullChip = "1 – End of Month"
  override val settingsDeductionsTitle = "BPJS & PPh 21 Deductions (Optional)"
  override val settingsDeductionsSubtitle = "Show estimated Take-Home Pay in Reports."
  override val settingsBpjsKesTitle = "BPJS Health Insurance (1%)"
  override val settingsBpjsKesSub = "Max wage base Rp 12,000,000"
  override val settingsBpjsJhtTitle = "BPJS Employment JHT (2%)"
  override val settingsBpjsJhtSub = "2% of Basic Salary + Fixed Allowances"
  override val settingsBpjsJpTitle = "BPJS Pension Plan / JP (1%)"
  override val settingsBpjsJpSub = "Max wage base Rp 10,547,400"
  override val settingsPph21Title = "PPh 21 Estimate (TER Category A)"
  override val settingsPph21Sub = "Effective Average Tax Rate PMK 168/2023"
  override val settingsOtPolicyTitle = "Overtime (OT) Policy & Formula"
  override val settingsOtPolicySubtitle = "Legal basis, weekly pattern, divisor & multipliers"
  override val settingsOtLegalBasisLabel = "Legal Basis / Agreement:"
  override val settingsOtWorkPatternLabel = "Weekly Work Pattern (Rest & Holiday Rates):"
  override val settingsOtWageCompLabel = "Base Wage Components for OT:"
  override val settingsOtDivisorLabel = "Hourly Divisor"
  override val settingsOtSpecialMultLabel = "Special PKB Rate (×)"
  override val settingsOtFirstMultLabel = "Workday 1st Hr (×)"
  override val settingsOtNextMultLabel = "2nd Hr Onward (×)"
  override val settingsOtIncludePendingTitle = "Include Pending OT in Calculation"
  override val settingsOtIncludePendingSub = "When off, only Approved OT counts toward pay"
  override val settingsOtPolicyNoteLabel = "Company / CBA Policy Note (optional)"
  override val settingsOtSavePolicyBtn = "Save OT Policy"
  override val settingsOtPolicySavedMsg = "Overtime policy & formula saved"
  override val settingsAppearanceTitle = "Theme & Display Mode"
  override val settingsAppearanceSubtitle = "Dark Mode, Light Mode, Themes & Liquid Glass"
  override val settingsThemeModeSubheading = "Display Mode:"
  override val settingsThemeColorSubheading = "Color Theme:"
  override val settingsTextScaleTitle = "Text Size"
  override val settingsTextScaleSubtitle = "Adjust text size across the app"
  override val settingsLanguageTitle = "Language / Bahasa"
  override val settingsLanguageSubtitle = "Choose the app display language"
  override val settingsLanguageChangedPrefix = "Language changed to"
  override val settingsDevTitle = "Developer Center"
  override val settingsDevSubtitlePrefix = "Authenticated as"
  override val settingsDevOpenBtn = "Open Developer Center"
  override val settingsAboutBadge = "Developer: byQ"
  override val settingsAboutDescription = "SuperShift is a work schedule management application designed to help users configure regular shift patterns, manage overtime, monitor work calendars, and calculate overtime entitlements practically and accurately. Equipped with schedule customization, activity reminders, wage reports, and cloud-based data synchronization, SuperShift delivers more structured, flexible, and efficient work time management in a single platform."
  override val settingsAboutSlogan = "SuperShift — Smart Shift Management, Simplify Your Work."
  override val settingsHeaderTitle = "Settings"
  override val settingsHeaderSubtitle = "Manage and customize SuperShift"
  override val settingsSectionMain = "Main Settings"
  override val settingsSectionPersonalization = "Personalization"
  override val settingsSectionOther = "Other"
  override val settingsConnectGoogleBtn = "Sign in with Google"
  override val settingsCloudStorageLabel = "Cloud Firestore Active"
  override val settingsLocalStorageLabel = "Cloud Sync"
  override val settingsBackToDashboardDesc = "Back to Settings"
  override val settingsMenuShiftTitle = "Shift Pattern & Schedule"
  override val settingsMenuShiftDesc = "4–2, 6–2 & Steady-Day (8j), start date"
  override val settingsMenuSalaryTitle = "Salary & Allowances"
  override val settingsMenuSalaryDesc = "Basic salary, allowances & cut-off"
  override val settingsMenuOvertimeTitle = "Overtime"
  override val settingsMenuOvertimeDesc = "Legal basis, work pattern & OT formula"
  override val settingsMenuDeductionTitle = "Deductions & Tax"
  override val settingsMenuDeductionDesc = "BPJS Health, JHT, JP & PPh 21"
  override val settingsMenuLeaveTitle = "Leave & Time Off"
  override val settingsMenuLeaveDesc = "Annual quota, monthly accrual & special leave"
  override val settingsMenuAppearanceTitle = "Theme & Appearance"
  override val settingsMenuAppearanceDesc = "Dark / Light mode, Liquid Glass & text"
  override val settingsMenuLanguageTitle = "Language"
  override val settingsMenuLanguageDesc = "Bahasa Indonesia & English"
  override val settingsMenuBackupTitle = "Google Account & Cloud Sync"
  override val settingsMenuBackupDesc = "Cloud Firestore sync & account management"
  override val settingsMenuRemindersTitle = "Notifications & Reminders"
  override val settingsMenuRemindersDesc = "Shift reminder alarms & test alert"
  override val settingsMenuAboutTitle = "About SuperShift"
  override val settingsMenuAboutDesc = "App version & developer byQ"
  override val settingsMenuInboxTitle = "Inbox"
  override val settingsMenuInboxDesc = "Messages & replies from Owner Developer / Admin"
  override val settingsMenuFeedbackTitle = "Feedback & Support"
  override val settingsMenuFeedbackDesc = "Send feedback & track ticket replies"
  override val settingsLiquidGlassTitle = "Modern Liquid Glass"
  override val settingsLiquidGlassSub = "120Hz translucent glass surfaces with specular light refraction"
  override val settingsLiquidGlassActiveLabel = "Liquid Glass"
  override val settingsGlassTransparencyTitle = "Transparency Level Per Theme"
  override val settingsGlassTransparencySub = "Fine-tune glass clarity for each theme with WCAG readability protection"
  override val settingsGlassPresetFrosted = "Frosted"
  override val settingsGlassPresetBalanced = "Balanced"
  override val settingsGlassPresetCrystal = "Crystal"
  override val settingsGlassResetBtn = "Reset Level"
  override val settingsIosAuroraTitle = "iOS Aurora Premium Theme"
  override val settingsIosAuroraSub = "Liquid Glass, Aurora gradients, soft depth & iOS spring motion"
  override val settingsIosAuroraTrialBadge = "12h Free Trial"
  override val settingsIosAuroraUnlockedBadge = "Unlocked Forever"
  override val settingsIosAuroraOwnerBadge = "Owner Unlimited"
  override val settingsIosAuroraLockedBadge = "Locked (10 Coins)"
  override val settingsIosAuroraUnlockBtn = "Unlock Permanently (10 Coins)"
  override val settingsIosAuroraTrialHint = "Activate to try free for 12 hours. Unlock permanently afterward for 10 Coins."
  override val settingsIosAuroraExpiredHint = "Your 12-hour free trial has ended. Redeem 10 Coins to unlock iOS Aurora permanently."
  override val settingsIosAuroraOwnerHint = "Owner Exclusive: Unrestricted lifetime access at zero coin cost."
  override val settingsIndustrialCommandTitle = "Industrial Command"
  override val settingsIndustrialCommandSub = "Modern industrial tech dashboard with machined steel surfaces & precision amber accents"
  override val settingsPastelDreamTitle = "Pastel Dream"
  override val settingsPastelDreamSub = "Premium soft pastel glassmorphism with high-opacity layers & guaranteed contrast"
  override val settingsObsidianYellowTitle = "Obsidian Yellow Glass"
  override val settingsObsidianYellowSub = "Dark glassmorphism with deep obsidian black, electric gold & ambient glass depth"
  override val settingsResetDefaultThemeBtn = "Reset to Default Theme"
  override val settingsThemePreviewStudioBtn = "Theme Preview Studio"
  override val settingsThemePreviewStudioTitle = "Theme Preview Studio"
  override val settingsThemePreviewApplyBtn = "Apply Theme"
  override val settingsThemePreviewCancelBtn = "Cancel"
  override val settingsContrastProtectedBadge = "WCAG 2.2 AA Protected"
  override val settingsRefreshRate120HzNote = "Optimized for smooth motion up to 120Hz"
  override val settingsAboutDevByQ = "byQ"
  override val settingsAboutVersionLabel = "App Version"
  override val coinsTitle = "Coins & Patronage"
  override val coinsSubtitle = "Coin balance, donations & donor badges"
  override val coinsCurrentBalanceLabel = "Active Coin Balance"
  override val coinsTotalAccumulatedLabel = "Total Coins Accumulated"
  override val coinsTotalSpentLabel = "Coins Used"
  override val coinsUsageTitle = "Coin Usage (1 Coin / Action)"
  override val coinsUsageSubtitle = "Starts with 10 welcome coins on install"
  override val coinsDonorLevelsTitle = "Reward For Donatur"
  override val coinsDonorLevelsSubtitle = "Unlock prestigious donor rank badges"
  override val coinsTopUpTitle = "Add Coins via Donation"
  override val coinsInsufficientTitle = "Out of Coins"
  override val coinsInsufficientBodyPrefix = "This action requires 1 coin:"
  override val coinsGoToCoinsBtn = "Open Coins & Donate"
  override val coinsConfirmTitle = "Confirm Coin Usage"
  override val coinsConfirmMessagePrefix = "Are you sure you want to use 1 coin for"
  override val coinsConfirmYes = "Yes"
  override val coinsConfirmCancel = "Cancel"
  override val reportTitlePrefix = "Report"
  override val reportPeriodPrefix = "Period"
  override val reportUnavailableTitle = "Report Not Yet Available"
  override val reportBackToCurrentBtn = "Back to Current Period"
  override val reportExportSalaryTitle = "Export Payslip & OT Summary (PDF / Excel)"
  override val reportExportScheduleTitle = "Export Shift & OT Summary (PDF / Excel)"
  override val reportSavePdfBtn = "Save PDF"
  override val reportPrintPreviewBtn = "Print / Preview"
  override val reportExportExcelBtn = "Export Excel (.xlsx)"
  override val reportAttendanceTitle = "Attendance & Hours Summary"
  override val reportAbsencesTitle = "Absence Breakdown"
  override val holidaysScreenTitlePrefix = "National Holidays"
  override val holidaysSyncOnlineBtn = "Sync Online"
  override val holidaysAddManualBtn = "Add Manual"
  override val remindersTitle = "Shift Schedule Reminders"
  override val remindersGenerateMonthBtn = "Schedule This Month"
  override val remindersTestBtn = "Test"
  override val sheetDonationTitle = "Donation & Support"
  override val sheetDonationHeroBadge = "All SuperShift Features Are Free"
  override val sheetDonationHeroTitle = "Support SuperShift Development"
  override val sheetDonationHeroBody = "All calendar, color themes, PDF/Excel export, BPJS/PPh 21, and reminder features are completely free. If this app helps your work, you can support the developer with a voluntary donation."
  override val sheetDonationChooseTitle = "Choose Donation Tier (Google Play)"
  override val sheetDonationChooseSub = "Any voluntary donation automatically adds a Donor badge on your home banner and profile."
  override val sheetRestorePlayBtn = "Restore Google Play History"
  override val settingsSavedSuccess = "Settings saved"
  override val settingsSyncedGoogleAccount = "Synced with Google Account"
  override val settingsEditDisplayNameTitle = "Edit Display Name"
  override val settingsEditDisplayNameLabel = "Display Name"
  override val settingsEditDisplayNameDesc = "Edit display name"
  override val ownerUnlimitedCoinsLabel = "Unlimited (Owner)"
  override val customShiftTitle = "Custom Shift"
  override val customShiftSubtitle = "Configure flexible 2–6 slot shift patterns with custom cycles and gradient colors"
  override val customShiftCreateBtn = "Create Custom Shift"
  override val customShiftOpenBtn = "Custom Shift"
  override val customShiftPatternNameLabel = "Shift Pattern Name"
  override val customShiftTimeLabel = "Time"
  override val customShiftWorkHoursLabel = "Work Hours"
  override val customShiftStartHourLabel = "Start Time"
  override val customShiftEndHourLabel = "End Time"
  override val customShiftColorLabel = "Color"
  override val customShiftDeleteSlotBtn = "Remove Schedule"
  override val customShiftAddSlotPrefix = "Add Schedule"
  override val customShiftCycleLabel = "Cycle"
  override val customShiftStartDateLabel = "Start Date"
  override val customShiftSaveBtn = "Save"
  override val customShiftApplyBtn = "Apply"
  override val customShiftEditBtn = "Edit"
  override val customShiftDuplicateBtn = "Duplicate"
  override val customShiftDeleteBtn = "Delete"
  override val customShiftDeactivateBtn = "Deactivate"
  override val customShiftBackRegularBtn = "Back to Regular Shift"
  override val customShiftManageBtn = "Manage Custom Shift"
  override val otManualPayOptionalLabel = "Enter Overtime Pay Amount (Rp, Optional)"
}

fun appStringsFor(language: AppLanguage): AppStrings =
  if (language == AppLanguage.ENGLISH) EnglishStrings else IndonesianStrings

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { IndonesianStrings }
