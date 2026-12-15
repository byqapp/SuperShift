package com.example.data.repository

import com.example.data.local.AllowanceDao
import com.example.data.local.AllowanceEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomShiftTypeDao
import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.DeveloperCenterDao
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtDao
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.ShiftDao
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserCustomShiftPatternDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AbsenceReason
import com.example.data.model.AllowanceItemBreakdown
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemePreset
import com.example.data.model.CustomShiftLimits
import com.example.data.model.CustomShiftScheduleSlot
import com.example.data.model.DailyReportRow
import com.example.data.model.DayScheduleInfo
import com.example.data.model.DeveloperStatsSummary
import com.example.data.model.GlobalCustomShiftPatternCodec
import com.example.data.model.HomeHeroCardStyle
import com.example.data.model.HorizonSummary
import com.example.data.model.LeaveReasonCodec
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.OtApprovalStatus
import com.example.data.model.OtCategory
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtValidationResult
import com.example.data.model.OvertimeRuleType
import com.example.data.model.ScheduleHorizon
import com.example.data.model.Shift62StartPhase
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftHoursMode
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.ShiftYearMonth
import com.example.data.model.SpecialLeaveType
import com.example.data.model.TextScaleOption
import com.example.data.model.ThemePreferenceMode
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.UserCustomShiftSlotResolved
import com.example.data.model.effectiveCycleSlots
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.formattedTimeRange
import com.example.data.model.hasMultiDayCycle
import com.example.data.model.netDurationMinutes
import com.example.data.model.toDomain
import com.example.data.remote.HolidayApiClient
import com.example.data.remote.IndonesiaHolidayFallback
import com.example.domain.LeaveCalculator
import com.example.domain.LeaveValidationResult
import com.example.domain.OtCalculator
import com.example.domain.ShiftScheduleTimeValidator
import java.text.SimpleDateFormat
import java.util.Date
import com.example.data.remote.CloudSyncStatus
import com.example.data.remote.FirestoreSyncRepository
import java.util.Locale
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow

class ShiftRepository(
  private val shiftDao: ShiftDao,
  private val holidayDao: HolidayDao,
  private val reminderDao: ReminderDao,
  private val allowanceDao: AllowanceDao,
  private val prefsRepository: UserPreferencesRepository,
  private val customShiftTypeDao: CustomShiftTypeDao? = null,
  private val manualOtDao: ManualOtDao? = null,
  private val developerCenterDao: DeveloperCenterDao? = null,
  private val cloudSyncRepository: FirestoreSyncRepository? = null,
  private val userCustomShiftPatternDao: UserCustomShiftPatternDao? = null,
) {
  val cloudSyncStatus: StateFlow<CloudSyncStatus> =
    cloudSyncRepository?.syncStatus ?: MutableStateFlow(CloudSyncStatus.SYNCED)
  val userSettings: Flow<UserSettings> = prefsRepository.userSettings
  val overrides: Flow<List<ShiftOverrideEntity>> = shiftDao.observeAllOverrides()
  val attendanceLogs: Flow<List<AttendanceEntity>> = shiftDao.observeAllAttendance()
  val holidays: Flow<List<HolidayEntity>> = holidayDao.observeActiveHolidays()
  val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
  val allowances: Flow<List<AllowanceEntity>> = allowanceDao.observeAllAllowances()
  val customShiftTypes: Flow<List<CustomShiftTypeEntity>> =
    customShiftTypeDao?.observeAllCustomShiftTypes() ?: emptyFlow()
  val manualOtLogs: Flow<List<ManualOtLogEntity>> =
    manualOtDao?.observeAllManualOts() ?: emptyFlow()
  val userCustomShiftPatterns: Flow<List<UserCustomShiftPattern>> =
    userCustomShiftPatternDao?.observeAll()?.map { list -> list.map { it.toDomain() } } ?: emptyFlow()

  companion object {
    private val DEFAULT_ROTATION_CYCLE =
      listOf(
        ShiftType.PAGI,
        ShiftType.PAGI,
        ShiftType.MALAM,
        ShiftType.MALAM,
        ShiftType.OFF,
        ShiftType.OFF,
      )

    private const val BPJS_KESEHATAN_CAP = 12_000_000L
    private const val BPJS_JP_CAP = 10_547_400L

    fun calculatePatternShift(startDate: ShiftDate, targetDate: ShiftDate): ShiftType {
      val diff = startDate.daysUntil(targetDate)
      val index = Math.floorMod(diff, DEFAULT_ROTATION_CYCLE.size)
      return DEFAULT_ROTATION_CYCLE[index]
    }

    fun calculatePatternShift(settings: UserSettings, targetDate: ShiftDate): ShiftType =
      OtCalculator.calculatePatternShift(settings, targetDate)

    fun isScheduledWorkingDay(
      date: ShiftDate,
      settings: UserSettings,
      overrideMap: Map<String, ShiftOverrideEntity> = emptyMap(),
      customShiftMap: Map<String, CustomShiftTypeEntity> = emptyMap(),
      userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
    ): Boolean {
      val override = overrideMap[date.toIsoString()]
      if (settings.useCustomShiftMode) {
        val appliedPatterns = userCustomPatterns.filter { it.isApplied }.sortedBy { it.startDate }
        val matchedPair = appliedPatterns.firstNotNullOfOrNull { p -> p.slotForDate(date)?.let { p to it } }
        val matchedSlot = matchedPair?.second?.second
        val patternShift = matchedSlot?.timeCategory?.toShiftType() ?: ShiftType.OFF
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
        return customShift?.isWorkDay
          ?: if (override != null) (effectiveShift != ShiftType.OFF)
          else (matchedSlot?.isWorkDay ?: false)
      }
      if (!settings.isShiftScheduleConfigured) {
        return true
      }
      val activeGlobal = OtCalculator.resolveActiveGlobalCustomShift(settings, customShiftMap)
      val globalSlot =
        activeGlobal?.let {
          GlobalCustomShiftPatternCodec.resolveSlotForDate(it, settings.rotationStartDate, date)
        }
      val patternShift =
        if (globalSlot != null) OtCalculator.colorCategoryToShiftType(globalSlot.colorCategory)
        else OtCalculator.calculatePatternShift(settings, date)
      val (effectiveShift, customShift) =
        OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
      return customShift?.isWorkDay
        ?: if (override == null && globalSlot != null) globalSlot.isWorkDay
        else (effectiveShift != ShiftType.OFF)
    }

    /**
     * Pengali lembur Kemnaker PP No. 35/2021 Pasal 31 untuk hari kerja biasa:
     * - Jam ke-1: 1,5x upah sejam
     * - Jam ke-2 dst: 2x upah sejam
     */
    fun calculateKemnakerWorkdayMultiplier(hours: Double): Double {
      val h = hours.coerceAtLeast(0.0)
      val firstHour = min(h, 1.0) * 1.5
      val remainingHours = (h - 1.0).coerceAtLeast(0.0) * 2.0
      return firstHour + remainingHours
    }

    /**
     * Pengali lembur Kemnaker PP No. 35/2021 Pasal 31 untuk hari istirahat mingguan / hari libur resmi:
     * - Jam ke-1 s.d. ke-8: 2x upah sejam
     * - Jam ke-9: 3x upah sejam
     * - Jam ke-10 dst: 4x upah sejam
     */
    fun calculateKemnakerRestDayMultiplier(hours: Double): Double {
      val h = hours.coerceAtLeast(0.0)
      val tier1 = min(h, 8.0) * 2.0
      val tier2 = (h - 8.0).coerceIn(0.0, 1.0) * 3.0
      val tier3 = (h - 9.0).coerceAtLeast(0.0) * 4.0
      return tier1 + tier2 + tier3
    }

    /** Tarif Efektif Rata-Rata (TER) PPh 21 Kategori A (PP 58/2023 & PMK 168/2023). */
    fun calculatePph21TerKategoriA(grossMonthly: Long): Long {
      val rate =
        when {
          grossMonthly <= 5_400_000L -> 0.0
          grossMonthly <= 5_650_000L -> 0.0025
          grossMonthly <= 5_950_000L -> 0.0050
          grossMonthly <= 6_300_000L -> 0.0075
          grossMonthly <= 6_750_000L -> 0.0100
          grossMonthly <= 7_500_000L -> 0.0125
          grossMonthly <= 8_550_000L -> 0.0150
          grossMonthly <= 9_650_000L -> 0.0175
          grossMonthly <= 10_050_000L -> 0.0200
          grossMonthly <= 10_350_000L -> 0.0225
          grossMonthly <= 10_700_000L -> 0.0250
          grossMonthly <= 11_050_000L -> 0.0300
          grossMonthly <= 11_600_000L -> 0.0350
          grossMonthly <= 12_500_000L -> 0.0400
          grossMonthly <= 13_750_000L -> 0.0500
          grossMonthly <= 15_100_000L -> 0.0600
          grossMonthly <= 16_950_000L -> 0.0700
          grossMonthly <= 19_750_000L -> 0.0800
          grossMonthly <= 24_150_000L -> 0.0900
          grossMonthly <= 26_450_000L -> 0.1000
          grossMonthly <= 28_000_000L -> 0.1100
          grossMonthly <= 30_050_000L -> 0.1200
          grossMonthly <= 32_400_000L -> 0.1300
          grossMonthly <= 35_400_000L -> 0.1400
          grossMonthly <= 39_100_000L -> 0.1500
          grossMonthly <= 43_850_000L -> 0.1600
          grossMonthly <= 47_800_000L -> 0.1700
          grossMonthly <= 51_400_000L -> 0.1800
          grossMonthly <= 56_300_000L -> 0.1900
          grossMonthly <= 62_200_000L -> 0.2000
          else -> 0.2100
        }
      return (grossMonthly * rate).roundToLong()
    }
  }

  suspend fun ensureHolidaysForYear(year: Int, forceRefresh: Boolean = false): String {
    val existing = holidayDao.getHolidaysForYearIncludingDeleted(year)
    if (!forceRefresh && existing.isNotEmpty()) {
      val activeCount = existing.count { !it.isDeleted }
      return "Cache offline ($activeCount hari libur $year)"
    }

    return try {
      val remoteList = HolidayApiClient.api.getHolidaysByYear(year)
      val existingByDate = existing.associateBy { it.dateIso }
      val fetchedEntities =
        remoteList
          .filter { it.isNationalHoliday != false && !it.holidayName.isNullOrBlank() }
          .mapNotNull { dto ->
            val normalized = HolidayApiClient.normalizeDateIso(dto.holidayDate) ?: return@mapNotNull null
            if (normalized.year != year) return@mapNotNull null
            val iso = normalized.toIsoString()
            val prior = existingByDate[iso]
            if (prior != null && (prior.isManual || prior.isDeleted)) {
              prior
            } else {
              HolidayEntity(
                dateIso = iso,
                year = year,
                name = dto.holidayName!!.trim(),
                isNational = true,
                isManual = false,
                isDeleted = false,
              )
            }
          }

      if (fetchedEntities.isNotEmpty()) {
        holidayDao.upsertHolidays(fetchedEntities)
        val status = "Tersinkronisasi online (${fetchedEntities.size} hari libur $year)"
        prefsRepository.updateLastSyncStatus(status)
        status
      } else {
        seedFallbackIfNeeded(year, existing)
      }
    } catch (_: Exception) {
      seedFallbackIfNeeded(year, existing)
    }
  }

  private suspend fun seedFallbackIfNeeded(year: Int, existing: List<HolidayEntity>): String {
    if (existing.isEmpty()) {
      val fallback = IndonesiaHolidayFallback.getDefaultHolidaysForYear(year)
      holidayDao.upsertHolidays(fallback)
      val status = "Mode offline: ${fallback.size} hari libur nasional $year dimuat"
      prefsRepository.updateLastSyncStatus(status)
      return status
    }
    val activeCount = existing.count { !it.isDeleted }
    val status = "Gagal online, memakai cache offline ($activeCount hari libur $year)"
    prefsRepository.updateLastSyncStatus(status)
    return status
  }

  suspend fun saveManualHoliday(date: ShiftDate, name: String, isNational: Boolean) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    val entity =
      HolidayEntity(
        dateIso = date.toIsoString(),
        year = date.year,
        name = cleanName,
        isNational = isNational,
        isManual = true,
        isDeleted = false,
      )
    holidayDao.upsertHoliday(entity)
    cloudSyncRepository?.pushHoliday(entity)
  }

  suspend fun deleteHoliday(holiday: HolidayEntity) {
    if (holiday.isManual) {
      holidayDao.hardDeleteManualHoliday(holiday.dateIso)
      cloudSyncRepository?.deleteHoliday(holiday.dateIso)
    } else {
      holidayDao.softDeleteHoliday(holiday.dateIso)
      cloudSyncRepository?.pushHoliday(holiday.copy(isDeleted = true))
    }
  }

  suspend fun setShiftOverride(date: ShiftDate, shiftType: ShiftType, note: String) {
    setShiftOverrideRaw(date, shiftType.name, note)
  }

  suspend fun setShiftOverrideRaw(date: ShiftDate, shiftTypeRaw: String, note: String) {
    val entity =
      ShiftOverrideEntity(
        dateIso = date.toIsoString(),
        shiftType = shiftTypeRaw,
        note = note.trim(),
      )
    shiftDao.upsertOverride(entity)
    cloudSyncRepository?.pushShiftOverride(entity)
  }

  suspend fun clearShiftOverride(date: ShiftDate) {
    val iso = date.toIsoString()
    shiftDao.deleteOverride(iso)
    cloudSyncRepository?.deleteShiftOverride(iso)
  }

  suspend fun confirmAttendance(
    date: ShiftDate,
    attended: Boolean,
    absenceReason: AbsenceReason? = null,
    startTimeMinutes: Int? = null,
    endTimeMinutes: Int? = null,
    breakMinutes: Int? = null,
    specialLeaveType: SpecialLeaveType? = null,
  ) {
    val encodedReason =
      if (attended) null
      else LeaveReasonCodec.encode(absenceReason ?: AbsenceReason.CUTI, specialLeaveType)
    val entity =
      AttendanceEntity(
        dateIso = date.toIsoString(),
        attended = attended,
        absenceReason = encodedReason,
        startTimeMinutes = if (attended) startTimeMinutes else null,
        endTimeMinutes = if (attended) endTimeMinutes else null,
        breakMinutes = if (attended) breakMinutes else null,
        updatedAt = System.currentTimeMillis(),
      )
    shiftDao.upsertAttendance(entity)
    cloudSyncRepository?.pushAttendance(entity)
  }

  suspend fun applyLeaveRange(
    startDate: ShiftDate,
    daysCount: Int,
    specialLeaveType: SpecialLeaveType?,
    allowOverwriteStartDate: Boolean = false,
  ): Result<List<ShiftDate>> {
    val settings = prefsRepository.getCurrentSettingsOnce()
    val attendanceMap = shiftDao.getAllAttendanceOnce().associateBy { it.dateIso }
    val overrideMap = shiftDao.getAllOverridesOnce().associateBy { it.dateIso }
    val holidayMap = holidayDao.getActiveHolidaysOnce().associateBy { it.dateIso }
    val customShiftMap =
      customShiftTypeDao?.getAllCustomShiftTypesOnce()?.associateBy { it.cloudId }.orEmpty()
    val userCustomPatterns = userCustomShiftPatternDao?.getAllOnce()?.map { it.toDomain() }.orEmpty()
    val summary = LeaveCalculator.calculate(settings = settings, attendanceMap = attendanceMap)
    val isEnglish = settings.appLanguage == AppLanguage.ENGLISH
    val isWorkingDay: (ShiftDate) -> Boolean = { candidate ->
      isScheduledWorkingDay(
        date = candidate,
        settings = settings,
        overrideMap = overrideMap,
        customShiftMap = customShiftMap,
        userCustomPatterns = userCustomPatterns,
      )
    }
    val validation =
      LeaveCalculator.validateLeaveApplication(
        startDate = startDate,
        daysCount = daysCount,
        specialLeaveType = specialLeaveType,
        summary = summary,
        attendanceMap = attendanceMap,
        isEnglish = isEnglish,
        isWorkingDay = isWorkingDay,
        allowOverwriteStartDate = allowOverwriteStartDate,
      )
    if (validation is LeaveValidationResult.Invalid) {
      return Result.failure(IllegalArgumentException(validation.reason))
    }

    val safeDays = daysCount.coerceIn(1, 90)
    val encodedReason = LeaveReasonCodec.encode(AbsenceReason.CUTI, specialLeaveType)
    val dates =
      LeaveCalculator.resolveWorkdayLeaveDates(
        startDate = startDate,
        daysCount = safeDays,
        isWorkingDay = isWorkingDay,
      )
    if (dates.size < safeDays) {
      return Result.failure(
        IllegalArgumentException(
          if (isEnglish) "Not enough active working days found to apply leave."
          else "Hari kerja aktif tidak mencukupi untuk menandai cuti."
        )
      )
    }
    val entities =
      dates.map { d ->
        AttendanceEntity(
          dateIso = d.toIsoString(),
          attended = false,
          absenceReason = encodedReason,
          startTimeMinutes = null,
          endTimeMinutes = null,
          breakMinutes = null,
          updatedAt = System.currentTimeMillis(),
        )
      }
    shiftDao.upsertAttendances(entities)
    entities.forEach { cloudSyncRepository?.pushAttendance(it) }
    return Result.success(dates)
  }

  suspend fun clearAttendance(date: ShiftDate) {
    val iso = date.toIsoString()
    shiftDao.deleteAttendance(iso)
    cloudSyncRepository?.deleteAttendance(iso)
  }

  suspend fun saveManualOtLog(
    id: Long = 0L,
    workDate: ShiftDate,
    otStartDate: ShiftDate,
    startTimeMinutes: Int,
    endDate: ShiftDate,
    endTimeMinutes: Int,
    breakMinutes: Int,
    reason: String,
    category: OtCategory,
    approvalStatus: OtApprovalStatus,
    manualPayAmount: Long? = null,
  ): Result<ManualOtLogEntity> {
    val dao = manualOtDao
      ?: return Result.failure(IllegalStateException("Penyimpanan OT manual belum tersedia."))

    val settings = prefsRepository.getCurrentSettingsOnce()
    val overrideMap = shiftDao.getAllOverridesOnce().associateBy { it.dateIso }
    val customShiftMap = customShiftTypeDao?.getAllCustomShiftTypesOnce()?.associateBy { it.cloudId }.orEmpty()
    val holidayMap = holidayDao.getActiveHolidaysOnce().associateBy { it.dateIso }
    val existingLogs = dao.getAllManualOtsOnce()
    val userCustomPatterns = userCustomShiftPatternDao?.getAllOnce()?.map { it.toDomain() }.orEmpty()

    val validation =
      OtCalculator.validateManualOt(
        otStartDate = otStartDate,
        startTimeMinutes = startTimeMinutes,
        endDate = endDate,
        endTimeMinutes = endTimeMinutes,
        breakMinutes = breakMinutes,
        workDate = workDate,
        editingId = id,
        settings = settings,
        overrideMap = overrideMap,
        customShiftMap = customShiftMap,
        existingLogs = existingLogs,
        holidayMap = holidayMap,
        userCustomPatterns = userCustomPatterns,
      )
    if (validation is OtValidationResult.Invalid) {
      return Result.failure(IllegalArgumentException(validation.reason))
    }
    val netMinutes = (validation as OtValidationResult.Valid).netMinutes
    val existing = if (id > 0L) dao.getById(id) else null
    val cid = existing?.cloudId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
    val entity =
      ManualOtLogEntity(
        id = id,
        cloudId = cid,
        workDateIso = workDate.toIsoString(),
        otStartDateIso = otStartDate.toIsoString(),
        startTimeMinutes = startTimeMinutes,
        endDateIso = endDate.toIsoString(),
        endTimeMinutes = endTimeMinutes,
        breakMinutes = breakMinutes,
        netMinutes = netMinutes,
        reason = reason.trim().take(300),
        category = category.name,
        approvalStatus = approvalStatus.name,
        manualPayAmount = manualPayAmount?.takeIf { it >= 0L },
        updatedAt = System.currentTimeMillis(),
      )
    val savedId = dao.upsertManualOt(entity)
    val saved = entity.copy(id = if (id > 0L) id else savedId)
    cloudSyncRepository?.pushManualOt(saved)
    return Result.success(saved)
  }

  suspend fun deleteManualOtLog(id: Long) {
    val dao = manualOtDao ?: return
    val existing = dao.getById(id)
    dao.deleteById(id)
    existing?.cloudId?.takeIf { it.isNotBlank() }?.let { cid ->
      cloudSyncRepository?.deleteManualOt(cid)
    }
  }

  suspend fun upsertAllowance(id: Long = 0L, name: String, amount: Long, type: AllowancePaymentType) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    val existing = if (id > 0L) allowanceDao.getAllowanceById(id) else null
    val cid = existing?.cloudId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
    val entity =
      AllowanceEntity(
        id = id,
        cloudId = cid,
        name = cleanName,
        amount = amount.coerceAtLeast(0L),
        paymentType = type.name,
      )
    val rowId = allowanceDao.upsertAllowance(entity)
    cloudSyncRepository?.pushAllowance(entity.copy(id = if (id > 0L) id else rowId))
  }

  suspend fun deleteAllowance(id: Long) {
    val existing = allowanceDao.getAllowanceById(id)
    allowanceDao.deleteAllowance(id)
    existing?.cloudId?.takeIf { it.isNotBlank() }?.let { cid ->
      cloudSyncRepository?.deleteAllowance(cid)
    }
  }

  suspend fun updateRotationStartDate(date: ShiftDate) {
    prefsRepository.updateRotationStartDate(date)
    syncSettingsToCloud()
  }

  suspend fun updateScheduleHorizon(horizon: ScheduleHorizon) {
    prefsRepository.updateScheduleHorizon(horizon)
    syncSettingsToCloud()
  }

  suspend fun updateBasicSalary(basicSalary: Long) {
    prefsRepository.updateBasicSalary(basicSalary)
    syncSettingsToCloud()
  }

  suspend fun updatePayrollCutoffDay(cutoffDay: Int) {
    prefsRepository.updatePayrollCutoffDay(cutoffDay)
    syncSettingsToCloud()
  }

  suspend fun updatePaydayDayOfMonth(dayOfMonth: Int) {
    prefsRepository.updatePaydayDayOfMonth(dayOfMonth)
    syncSettingsToCloud()
  }

  suspend fun updateHomeHeroCardStyle(style: HomeHeroCardStyle) {
    prefsRepository.updateHomeHeroCardStyle(style)
    syncSettingsToCloud()
  }

  suspend fun updateDeductionToggles(
    bpjsKesehatan: Boolean,
    bpjsJht: Boolean,
    bpjsJp: Boolean,
    pph21: Boolean,
  ) {
    prefsRepository.updateDeductionToggles(bpjsKesehatan, bpjsJht, bpjsJp, pph21)
    syncSettingsToCloud()
  }

  suspend fun updateThemeMode(mode: ThemePreferenceMode) {
    prefsRepository.updateThemeMode(mode)
    syncSettingsToCloud()
  }

  suspend fun updateThemePreset(preset: AppThemePreset) {
    prefsRepository.updateThemePreset(preset)
    syncSettingsToCloud()
  }

  suspend fun selectThemePresetWithMode(
    preset: AppThemePreset,
    mode: ThemePreferenceMode?,
  ) {
    prefsRepository.selectThemePresetWithMode(preset, mode)
    syncSettingsToCloud()
  }

  suspend fun updateTextScale(scale: TextScaleOption) {
    prefsRepository.updateTextScale(scale)
    syncSettingsToCloud()
  }

  suspend fun updateAppLanguage(language: AppLanguage) {
    prefsRepository.updateAppLanguage(language)
    syncSettingsToCloud()
  }

  suspend fun updateLiquidGlassEnabled(enabled: Boolean) {
    prefsRepository.updateLiquidGlassEnabled(enabled)
    syncSettingsToCloud()
  }

  suspend fun updateGlassTransparencyForTheme(themeKey: String, level: Float) {
    prefsRepository.updateGlassTransparencyForTheme(themeKey, level)
    syncSettingsToCloud()
  }

  suspend fun resetGlassTransparencyLevels() {
    prefsRepository.resetGlassTransparencyLevels()
    syncSettingsToCloud()
  }

  suspend fun updateIosAuroraEnabled(enabled: Boolean) {
    prefsRepository.updateIosAuroraEnabled(enabled)
    syncSettingsToCloud()
  }

  suspend fun startIosAuroraTrialAndEnable(nowMillis: Long) {
    prefsRepository.startIosAuroraTrialAndEnable(nowMillis)
    syncSettingsToCloud()
  }

  suspend fun unlockIosAuroraPermanently(enableNow: Boolean = true) {
    prefsRepository.unlockIosAuroraPermanently(enableNow)
    syncSettingsToCloud()
  }

  suspend fun startPremiumThemeTrialAndEnable(
    preset: AppThemePreset,
    nowMillis: Long,
    mode: ThemePreferenceMode? = null,
  ) {
    prefsRepository.startPremiumThemeTrialAndEnable(preset, nowMillis, mode)
    syncSettingsToCloud()
  }

  suspend fun unlockPremiumThemePermanently(
    preset: AppThemePreset,
    enableNow: Boolean = true,
    mode: ThemePreferenceMode? = null,
  ) {
    prefsRepository.unlockPremiumThemePermanently(preset, enableNow, mode)
    syncSettingsToCloud()
  }

  suspend fun updateProfile(name: String, age: String, greeting: String) {
    prefsRepository.updateProfile(name, age, greeting)
    syncSettingsToCloud()
  }

  suspend fun updateShowSalaryFeatures(show: Boolean) {
    prefsRepository.updateShowSalaryFeatures(show)
    syncSettingsToCloud()
  }

  suspend fun updateReminderSound(soundId: String) {
    prefsRepository.updateReminderSound(soundId)
    syncSettingsToCloud()
  }

  suspend fun updateDefaultReminderMinutes(minutes: Int) {
    prefsRepository.updateDefaultReminderMinutes(minutes)
    syncSettingsToCloud()
  }

  suspend fun updateShiftPatternSystem(system: ShiftPatternSystem) {
    prefsRepository.updateShiftPatternSystem(system)
    syncSettingsToCloud()
  }

  suspend fun updateShift62StartPhase(phase: Shift62StartPhase) {
    prefsRepository.updateShift62StartPhase(phase)
    syncSettingsToCloud()
  }

  suspend fun updateShift62Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    soreStartMinutes: Int,
    soreEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ) {
    prefsRepository.updateShift62Times(
      pagiStartMinutes = pagiStartMinutes,
      pagiEndMinutes = pagiEndMinutes,
      soreStartMinutes = soreStartMinutes,
      soreEndMinutes = soreEndMinutes,
      malamStartMinutes = malamStartMinutes,
      malamEndMinutes = malamEndMinutes,
    )
    syncSettingsToCloud()
  }

  suspend fun updateShift42Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ) {
    prefsRepository.updateShift42Times(
      pagiStartMinutes = pagiStartMinutes,
      pagiEndMinutes = pagiEndMinutes,
      malamStartMinutes = malamStartMinutes,
      malamEndMinutes = malamEndMinutes,
    )
    syncSettingsToCloud()
  }

  suspend fun updateShift52Times(
    workStartMinutes: Int,
    workEndMinutes: Int,
    breakMinutes: Int,
  ) {
    prefsRepository.updateShift52Times(
      workStartMinutes = workStartMinutes,
      workEndMinutes = workEndMinutes,
      breakMinutes = breakMinutes,
    )
    syncSettingsToCloud()
  }

  suspend fun updateSelectedGlobalCustomShiftId(cloudId: String) {
    prefsRepository.updateSelectedGlobalCustomShiftId(cloudId)
    syncSettingsToCloud()
  }

  suspend fun updateShiftScheduleConfigured(configured: Boolean) {
    prefsRepository.updateShiftScheduleConfigured(configured)
    syncSettingsToCloud()
  }

  suspend fun updateSetupTutorialCompleted(completed: Boolean) {
    prefsRepository.updateSetupTutorialCompleted(completed)
    syncSettingsToCloud()
  }

  suspend fun updateOtPolicy(policy: OtPolicyConfig) {
    prefsRepository.updateOtPolicy(policy)
    syncSettingsToCloud()
  }

  suspend fun updateAnnualLeaveSettings(
    baseQuota: Int,
    autoAccrualEnabled: Boolean,
    accrualDay: Int,
    accrualAmount: Int,
    accrualStartDate: ShiftDate,
  ) {
    prefsRepository.updateAnnualLeaveSettings(
      baseQuota = baseQuota,
      autoAccrualEnabled = autoAccrualEnabled,
      accrualDay = accrualDay,
      accrualAmount = accrualAmount,
      accrualStartDate = accrualStartDate,
    )
    syncSettingsToCloud()
  }

  suspend fun addAnnualLeaveQuota(deltaDays: Int): Int {
    val updated = prefsRepository.addAnnualLeaveQuota(deltaDays)
    syncSettingsToCloud()
    return updated
  }

  suspend fun trySpendCoins(amount: Int = 1): Boolean {
    val deducted = prefsRepository.spendCoins(amount)
    if (deducted) {
      syncSettingsToCloud()
    }
    return deducted
  }

  suspend fun grantPromoCoins(coins: Int) {
    prefsRepository.grantPromoCoins(coins)
    syncSettingsToCloud()
  }

  suspend fun saveCustomShiftType(entity: CustomShiftTypeEntity): Result<CustomShiftTypeEntity> {
    ShiftScheduleTimeValidator.validateGlobalCustomShiftEntity(entity)?.let { err ->
      return Result.failure(IllegalArgumentException(err))
    }

    val cleanId =
      entity.cloudId
        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        .take(64)
        .ifBlank { "shift_${UUID.randomUUID().toString().replace("-", "").take(12)}" }

    val hasCycle = entity.hasMultiDayCycle()
    val cycleSlots = if (hasCycle) entity.effectiveCycleSlots() else emptyList()
    val encodedCycleJson =
      if (cycleSlots.isNotEmpty()) GlobalCustomShiftPatternCodec.encodeCycle(cycleSlots) else "[]"

    val repSlot = cycleSlots.firstOrNull { it.isWorkDay } ?: cycleSlots.firstOrNull()
    val effectiveStartHour = repSlot?.let { if (it.isWorkDay) it.startMinutes / 60 else 0 } ?: entity.startHour.coerceIn(0, 23)
    val effectiveStartMin = repSlot?.let { if (it.isWorkDay) it.startMinutes % 60 else 0 } ?: entity.startMinute.coerceIn(0, 59)
    val effectiveEndHour = repSlot?.let { if (it.isWorkDay) it.endMinutes / 60 else 0 } ?: entity.endHour.coerceIn(0, 23)
    val effectiveEndMin = repSlot?.let { if (it.isWorkDay) it.endMinutes % 60 else 0 } ?: entity.endMinute.coerceIn(0, 59)
    val effectiveBreak = repSlot?.breakMinutes ?: entity.breakMinutes.coerceIn(0, 720)
    val effectiveIsWork = repSlot?.isWorkDay ?: entity.isWorkDay
    val effectiveColorCat = repSlot?.colorCategory?.name ?: entity.colorCategory

    val netHrs =
      if (repSlot != null) repSlot.netDurationMinutes() / 60.0
      else entity.netDurationMinutes() / 60.0
    val (computedReg, computedOt) =
      when (ShiftHoursMode.fromNameOrDefault(entity.hoursMode)) {
        ShiftHoursMode.AUTO_SPLIT -> {
          if (!effectiveIsWork) 0.0 to 0.0
          else min(netHrs, 8.0) to (netHrs - 8.0).coerceAtLeast(0.0)
        }
        ShiftHoursMode.MANUAL -> {
          if (cycleSlots.size <= 1) {
            entity.regularHours.coerceIn(0.0, 24.0) to entity.overtimeHours.coerceIn(0.0, 24.0)
          } else if (!effectiveIsWork) {
            0.0 to 0.0
          } else {
            min(netHrs, 8.0) to (netHrs - 8.0).coerceAtLeast(0.0)
          }
        }
        ShiftHoursMode.FULL_OVERTIME -> {
          if (!effectiveIsWork) 0.0 to 0.0 else 0.0 to netHrs
        }
      }

    val creatorEmail = entity.createdByEmail.trim()
    val normalized =
      entity.copy(
        cloudId = cleanId,
        name = entity.name.trim().take(60).ifBlank { "Shift Kustom" },
        code = entity.code.trim().uppercase(Locale.US).take(2).ifBlank { "K" },
        colorCategory = effectiveColorCat,
        startHour = effectiveStartHour,
        startMinute = effectiveStartMin,
        endHour = effectiveEndHour,
        endMinute = effectiveEndMin,
        breakMinutes = effectiveBreak,
        regularHours = computedReg,
        overtimeHours = computedOt,
        isWorkDay = effectiveIsWork,
        patternCycleJson = encodedCycleJson,
        createdByEmail = creatorEmail,
        updatedAt = System.currentTimeMillis(),
      )
    customShiftTypeDao?.upsertCustomShiftType(normalized)
    cloudSyncRepository?.pushCustomShift(normalized)
    return Result.success(normalized)
  }

  suspend fun deleteCustomShiftType(cloudId: String): Result<Unit> {
    customShiftTypeDao?.deleteByCloudId(cloudId)
    cloudSyncRepository?.deleteCustomShift(cloudId)
    return Result.success(Unit)
  }

  // --- User Custom Shift Patterns ---

  suspend fun saveUserCustomShiftPattern(
    id: String? = null,
    ownerUid: String,
    name: String,
    schedules: List<CustomShiftScheduleSlot>,
    cycleCount: Int,
    startDate: ShiftDate,
    applyToCalendar: Boolean,
  ): Result<UserCustomShiftPattern> {
    val dao =
      userCustomShiftPatternDao
        ?: return Result.failure(IllegalStateException("Penyimpanan Custom Shift belum tersedia."))
    val cleanName = name.trim().take(60)
    if (cleanName.isBlank()) {
      return Result.failure(IllegalArgumentException("Nama Pola Shift wajib diisi."))
    }
    if (schedules.size !in CustomShiftLimits.MIN_SLOTS..CustomShiftLimits.MAX_SLOTS) {
      return Result.failure(
        IllegalArgumentException("Pola Custom Shift minimal 2 jadwal dan maksimal 6 jadwal.")
      )
    }
    if (cycleCount !in CustomShiftLimits.VALID_CYCLES) {
      return Result.failure(
        IllegalArgumentException("Jumlah siklus harus dipilih antara 1 hingga 5 kali.")
      )
    }

    val normalizedSlots =
      schedules.mapIndexed { idx, slot ->
        slot.copy(
          orderIndex = idx + 1,
          startMinutes = if (slot.isWorkDay) slot.startMinutes.coerceIn(0, 1439) else 0,
          endMinutes = if (slot.isWorkDay) slot.endMinutes.coerceIn(0, 1439) else 0,
        )
      }

    val now = System.currentTimeMillis()
    val existing = id?.takeIf { it.isNotBlank() }?.let { dao.getById(it) }?.toDomain()
    if (existing != null &&
      existing.ownerUid.isNotBlank() &&
      ownerUid.isNotBlank() &&
      existing.ownerUid != ownerUid
    ) {
      return Result.failure(
        SecurityException("Anda tidak memiliki izin mengubah pola Custom Shift pengguna lain.")
      )
    }

    val resolvedId = existing?.id ?: UUID.randomUUID().toString()
    val resolvedOwnerUid = existing?.ownerUid?.ifBlank { ownerUid } ?: ownerUid
    val targetApplied = applyToCalendar || (existing?.isApplied == true)
    val candidate =
      UserCustomShiftPattern(
        id = resolvedId,
        ownerUid = resolvedOwnerUid,
        version = if (existing != null) existing.version + 1 else 1,
        name = cleanName,
        schedules = normalizedSlots,
        cycleCount = cycleCount,
        startDate = startDate,
        isApplied = targetApplied,
        createdAtMillis = existing?.createdAtMillis ?: now,
        updatedAtMillis = now,
      )

    if (targetApplied) {
      val ownerPatterns =
        if (resolvedOwnerUid.isBlank()) dao.getAllOnce().map { it.toDomain() }
        else dao.getByOwnerOnce(resolvedOwnerUid).map { it.toDomain() }
      val activeOthers = ownerPatterns.filter { it.isApplied && it.id != resolvedId }
      if (activeOthers.size >= CustomShiftLimits.MAX_ACTIVE_PATTERNS) {
        return Result.failure(
          IllegalStateException(
            "Maksimal ${CustomShiftLimits.MAX_ACTIVE_PATTERNS} Custom Shift aktif dapat diterapkan sekaligus. Nonaktifkan salah satu pola aktif terlebih dahulu."
          )
        )
      }
      val conflict = activeOthers.firstOrNull { candidate.overlaps(it) }
      if (conflict != null) {
        return Result.failure(
          IllegalArgumentException(
            "Rentang tanggal (${candidate.startDate.formatIndonesianShort()} – ${candidate.endDate.formatIndonesianShort()}) bertabrakan dengan pola aktif \"${conflict.name}\" (${conflict.startDate.formatIndonesianShort()} – ${conflict.endDate.formatIndonesianShort()})."
          )
        )
      }
    }

    val entity = candidate.toEntity()
    dao.upsert(entity)
    cloudSyncRepository?.pushUserCustomShiftPattern(entity)

    if (applyToCalendar) {
      prefsRepository.updateUseCustomShiftMode(true)
      syncSettingsToCloud()
    }
    return Result.success(candidate)
  }

  suspend fun applyUserCustomShiftPattern(
    patternId: String,
    ownerUid: String,
  ): Result<UserCustomShiftPattern> {
    val dao =
      userCustomShiftPatternDao
        ?: return Result.failure(IllegalStateException("Penyimpanan Custom Shift belum tersedia."))
    val existing =
      dao.getById(patternId)?.toDomain()
        ?: return Result.failure(IllegalArgumentException("Pola Custom Shift tidak ditemukan."))
    if (existing.ownerUid.isNotBlank() && ownerUid.isNotBlank() && existing.ownerUid != ownerUid) {
      return Result.failure(SecurityException("Akses ditolak."))
    }

    val resolvedOwnerUid = existing.ownerUid.ifBlank { ownerUid }
    val ownerPatterns =
      if (resolvedOwnerUid.isBlank()) dao.getAllOnce().map { it.toDomain() }
      else dao.getByOwnerOnce(resolvedOwnerUid).map { it.toDomain() }
    val activeOthers = ownerPatterns.filter { it.isApplied && it.id != existing.id }

    if (!existing.isApplied && activeOthers.size >= CustomShiftLimits.MAX_ACTIVE_PATTERNS) {
      return Result.failure(
        IllegalStateException(
          "Maksimal ${CustomShiftLimits.MAX_ACTIVE_PATTERNS} Custom Shift aktif dapat diterapkan sekaligus."
        )
      )
    }
    val conflict = activeOthers.firstOrNull { existing.overlaps(it) }
    if (conflict != null) {
      return Result.failure(
        IllegalArgumentException(
          "Rentang tanggal (${existing.startDate.formatIndonesianShort()} – ${existing.endDate.formatIndonesianShort()}) bertabrakan dengan pola aktif \"${conflict.name}\" (${conflict.startDate.formatIndonesianShort()} – ${conflict.endDate.formatIndonesianShort()})."
        )
      )
    }

    val updated =
      existing.copy(
        ownerUid = resolvedOwnerUid,
        isApplied = true,
        updatedAtMillis = System.currentTimeMillis(),
      )
    val entity = updated.toEntity()
    dao.upsert(entity)
    cloudSyncRepository?.pushUserCustomShiftPattern(entity)
    prefsRepository.updateUseCustomShiftMode(true)
    syncSettingsToCloud()
    return Result.success(updated)
  }

  suspend fun deactivateUserCustomShiftPattern(
    patternId: String,
    ownerUid: String,
  ): Result<Unit> {
    val dao =
      userCustomShiftPatternDao
        ?: return Result.failure(IllegalStateException("Penyimpanan Custom Shift belum tersedia."))
    val existing =
      dao.getById(patternId)?.toDomain()
        ?: return Result.failure(IllegalArgumentException("Pola Custom Shift tidak ditemukan."))
    if (existing.ownerUid.isNotBlank() && ownerUid.isNotBlank() && existing.ownerUid != ownerUid) {
      return Result.failure(SecurityException("Akses ditolak."))
    }

    val updated = existing.copy(isApplied = false, updatedAtMillis = System.currentTimeMillis())
    val entity = updated.toEntity()
    dao.upsert(entity)
    cloudSyncRepository?.pushUserCustomShiftPattern(entity)

    val resolvedOwnerUid = existing.ownerUid.ifBlank { ownerUid }
    val remainingApplied =
      (if (resolvedOwnerUid.isBlank()) dao.getAllOnce() else dao.getByOwnerOnce(resolvedOwnerUid))
        .any { it.isApplied }
    if (!remainingApplied) {
      prefsRepository.updateUseCustomShiftMode(false)
      syncSettingsToCloud()
    }
    return Result.success(Unit)
  }

  suspend fun duplicateUserCustomShiftPattern(
    patternId: String,
    ownerUid: String,
  ): Result<UserCustomShiftPattern> {
    val dao =
      userCustomShiftPatternDao
        ?: return Result.failure(IllegalStateException("Penyimpanan Custom Shift belum tersedia."))
    val source =
      dao.getById(patternId)?.toDomain()
        ?: return Result.failure(IllegalArgumentException("Pola Custom Shift tidak ditemukan."))
    if (source.ownerUid.isNotBlank() && ownerUid.isNotBlank() && source.ownerUid != ownerUid) {
      return Result.failure(SecurityException("Akses ditolak."))
    }

    val now = System.currentTimeMillis()
    val copyName = "${source.name} (Salinan)".take(60)
    val duplicated =
      source.copy(
        id = UUID.randomUUID().toString(),
        ownerUid = source.ownerUid.ifBlank { ownerUid },
        version = 1,
        name = copyName,
        isApplied = false,
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    val entity = duplicated.toEntity()
    dao.upsert(entity)
    cloudSyncRepository?.pushUserCustomShiftPattern(entity)
    return Result.success(duplicated)
  }

  suspend fun deleteUserCustomShiftPattern(
    patternId: String,
    ownerUid: String,
  ): Result<Unit> {
    val dao =
      userCustomShiftPatternDao
        ?: return Result.failure(IllegalStateException("Penyimpanan Custom Shift belum tersedia."))
    val existing =
      dao.getById(patternId)?.toDomain()
        ?: return Result.success(Unit)
    if (existing.ownerUid.isNotBlank() && ownerUid.isNotBlank() && existing.ownerUid != ownerUid) {
      return Result.failure(SecurityException("Akses ditolak."))
    }

    dao.deleteById(patternId)
    cloudSyncRepository?.deleteUserCustomShiftPattern(patternId)

    val resolvedOwnerUid = existing.ownerUid.ifBlank { ownerUid }
    val remainingApplied =
      (if (resolvedOwnerUid.isBlank()) dao.getAllOnce() else dao.getByOwnerOnce(resolvedOwnerUid))
        .any { it.isApplied }
    if (!remainingApplied) {
      prefsRepository.updateUseCustomShiftMode(false)
      syncSettingsToCloud()
    }
    return Result.success(Unit)
  }

  suspend fun setCustomShiftModeEnabled(enabled: Boolean) {
    prefsRepository.updateUseCustomShiftMode(enabled)
    syncSettingsToCloud()
  }

  suspend fun fetchDeveloperStatistics(): Result<DeveloperStatsSummary> {
    val localCount = customShiftTypeDao?.getAllCustomShiftTypesOnce()?.size ?: 0
    cloudSyncRepository?.fetchCloudDeveloperStats(localCount)?.getOrNull()?.let { remote ->
      return Result.success(remote)
    }
    val users = developerCenterDao?.getRegisteredUsersOnce().orEmpty()
    val txCount = developerCenterDao?.getTransactionsOnce()?.size ?: 0
    val now = System.currentTimeMillis()
    val sevenDaysAgo = now - 7L * 24L * 3600L * 1000L
    val currentSettings = prefsRepository.getCurrentSettingsOnce()
    val timeLabel = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date(now))
    return Result.success(
      DeveloperStatsSummary(
        totalRegisteredUsers = users.size.coerceAtLeast(1),
        activeLast7Days = users.count { it.updatedAtMillis >= sevenDaysAgo }.coerceAtLeast(1),
        totalDonors = users.count { it.donationCount > 0 },
        totalDonationTransactions = txCount,
        salaryFeatureEnabledUsers = users.count { it.showSalaryFeatures }.let { if (users.isEmpty() && currentSettings.showSalaryFeatures) 1 else it },
        scheduleOnlyUsers = users.count { !it.showSalaryFeatures }.let { if (users.isEmpty() && !currentSettings.showSalaryFeatures) 1 else it },
        bpjsOrPphUsers =
          if (currentSettings.enableBpjsKesehatan || currentSettings.enableBpjsJht || currentSettings.enableBpjsJp || currentSettings.enablePph21) 1 else 0,
        customShiftTypesCount = localCount,
        horizonDistribution =
          if (users.isEmpty()) mapOf(currentSettings.scheduleHorizon.months to 1)
          else users.groupingBy { it.scheduleHorizonMonths }.eachCount(),
        themeDistribution = mapOf(currentSettings.themeMode.name to 1),
        fetchedAtLabel = timeLabel,
        isCloudBacked = false,
        statusMessage = "Statistik dari cache lokal perangkat (offline).",
      )
    )
  }

  suspend fun syncSettingsToCloud() {
    val settings = prefsRepository.getCurrentSettingsOnce()
    cloudSyncRepository?.pushSettings(settings = settings)
  }

  suspend fun deleteAccountCloudAndLocal(uid: String): Result<Unit> {
    val cloudResult = cloudSyncRepository?.deleteUserCloudData(uid) ?: Result.success(Unit)
    clearAllLocalUserData()
    return cloudResult
  }

  suspend fun clearAllLocalUserData() {
    shiftDao.clearAllOverrides()
    shiftDao.clearAllAttendance()
    allowanceDao.clearAllAllowances()
    reminderDao.clearAllReminders()
    holidayDao.clearAllHolidays()
    manualOtDao?.clearAll()
    customShiftTypeDao?.clearAll()
    userCustomShiftPatternDao?.clearAll()
    prefsRepository.clearAllPreferencesForDeletion()
  }

  suspend fun saveReminder(reminder: ReminderEntity): ReminderEntity {
    val existing =
      if (reminder.id > 0L) reminderDao.getReminderById(reminder.id)
      else reminderDao.getReminderByDate(reminder.dateIso)
    val resolvedId = existing?.id ?: reminder.id
    val cid =
      reminder.cloudId.ifBlank {
        existing?.cloudId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
      }
    val prepared = reminder.copy(id = resolvedId, cloudId = cid)
    val rowId = reminderDao.insertReminder(prepared)
    val saved = prepared.copy(id = if (resolvedId > 0L) resolvedId else rowId)
    cloudSyncRepository?.pushReminder(saved)
    return saved
  }

  suspend fun setReminderEnabled(id: Long, enabled: Boolean) {
    reminderDao.setReminderEnabled(id, enabled)
    reminderDao.getReminderById(id)?.let { updated ->
      cloudSyncRepository?.pushReminder(updated)
    }
  }

  suspend fun deleteReminder(id: Long) {
    val existing = reminderDao.getReminderById(id)
    reminderDao.deleteReminder(id)
    existing?.cloudId?.takeIf { it.isNotBlank() }?.let { cid ->
      cloudSyncRepository?.deleteReminder(cid)
    }
  }

  suspend fun getEnabledRemindersOnce(): List<ReminderEntity> =
    reminderDao.getEnabledRemindersOnce()

  suspend fun getAllRemindersOnce(): List<ReminderEntity> =
    reminderDao.getAllRemindersOnce()

  fun buildDayScheduleInfo(
    date: ShiftDate,
    settings: UserSettings,
    overrideMap: Map<String, ShiftOverrideEntity>,
    attendanceMap: Map<String, AttendanceEntity>,
    holidayMap: Map<String, HolidayEntity>,
    reminderDateSet: Set<String>,
    today: ShiftDate = ShiftDate.today(),
    customShiftMap: Map<String, CustomShiftTypeEntity> = emptyMap(),
    manualOtLogsForDay: List<ManualOtLogEntity> = emptyList(),
    fixedMonthlyAllowance: Long = 0L,
    userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  ): DayScheduleInfo {
    val iso = date.toIsoString()
    val attendance = attendanceMap[iso]
    val holiday = holidayMap[iso]
    val override = overrideMap[iso]

    if (settings.useCustomShiftMode) {
      val appliedPatterns = userCustomPatterns.filter { it.isApplied }.sortedBy { it.startDate }
      val matchedPair = appliedPatterns.firstNotNullOfOrNull { p -> p.slotForDate(date)?.let { p to it } }
      val resolvedSlot =
        matchedPair?.let { (patternObj, pair) ->
          val (cycleIdx, slot) = pair
          val rawHrs = slot.rawDurationMinutes() / 60.0
          UserCustomShiftSlotResolved(
            patternId = patternObj.id,
            patternName = patternObj.name,
            slotIndex = slot.orderIndex,
            cycleIndex = cycleIdx,
            timeCategory = slot.timeCategory,
            startMinutes = slot.startMinutes,
            endMinutes = slot.endMinutes,
            gradientStartHex = slot.gradientPreset.startHex,
            gradientEndHex = slot.gradientPreset.endHex,
            timeRangeFormatted = slot.formattedTimeRange(),
            isWorkDay = slot.isWorkDay,
            regularHours = if (slot.isWorkDay) min(rawHrs, 8.0) else 0.0,
            overtimeHours = if (slot.isWorkDay) (rawHrs - 8.0).coerceAtLeast(0.0) else 0.0,
          )
        }
      val patternShift = resolvedSlot?.timeCategory?.toShiftType() ?: ShiftType.OFF
      val (effectiveShift, customShift) =
        OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)

      val minStart = appliedPatterns.minOfOrNull { it.startDate }
      val maxEnd = appliedPatterns.maxOfOrNull { it.endDate }
      val inHorizon =
        (minStart != null && maxEnd != null && date >= minStart && date <= maxEnd) ||
          override != null ||
          manualOtLogsForDay.isNotEmpty()

      val slotForDay = if (override == null && customShift == null) resolvedSlot else null
      val isWorkDayEffective =
        customShift?.isWorkDay
          ?: if (override != null) (effectiveShift != ShiftType.OFF)
          else (slotForDay?.isWorkDay ?: false)

      val initialBuckets =
        if (customShift == null && attendance?.attended == true) {
          when {
            holiday != null -> {
              val defStart = slotForDay?.takeIf { it.isWorkDay }?.startMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES
              val defEnd = slotForDay?.takeIf { it.isWorkDay }?.endMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES
              val defBreak = if (slotForDay?.isWorkDay == true) 0 else DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES
              val sMin = attendance.startTimeMinutes ?: defStart
              val eMin = attendance.endTimeMinutes ?: defEnd
              val bMin = (attendance.breakMinutes ?: defBreak).coerceAtLeast(0)
              val raw = if (eMin > sMin) eMin - sMin else (eMin + 1440) - sMin
              val net = (raw - bMin).coerceAtLeast(0)
              if (net > 0) mapOf((iso to OtCategory.PUBLIC_HOLIDAY) to (net / 60.0)) else emptyMap()
            }
            !isWorkDayEffective -> {
              val sMin = attendance.startTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES
              val eMin = attendance.endTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES
              val bMin = (attendance.breakMinutes ?: DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES).coerceAtLeast(0)
              val raw = if (eMin > sMin) eMin - sMin else (eMin + 1440) - sMin
              val net = (raw - bMin).coerceAtLeast(0)
              if (net > 0) mapOf((iso to OtCategory.REST_DAY) to (net / 60.0)) else emptyMap()
            }
            else -> emptyMap()
          }
        } else {
          emptyMap()
        }

      val hourlyWage =
        OtCalculator.computeHourlyWage(settings.basicSalary, fixedMonthlyAllowance, settings.otPolicy)
      val computedManualOts =
        if (manualOtLogsForDay.isEmpty()) {
          emptyList()
        } else {
          OtCalculator.computeManualOtBreakdown(
            entries = manualOtLogsForDay,
            hourlyWage = hourlyWage,
            policy = settings.otPolicy,
            initialBucketHours = initialBuckets,
          )
        }

      return DayScheduleInfo(
        date = date,
        patternShift = patternShift,
        effectiveShift = effectiveShift,
        customShift = customShift,
        isOverridden = override != null,
        overrideNote = override?.note.orEmpty(),
        holiday = holiday,
        attended = attendance?.attended,
        absenceReason = AbsenceReason.fromNameOrNull(attendance?.absenceReason),
        specialLeaveType = LeaveReasonCodec.parseSpecialLeaveType(attendance?.absenceReason),
        startTimeMinutes = attendance?.startTimeMinutes,
        endTimeMinutes = attendance?.endTimeMinutes,
        breakMinutes = attendance?.breakMinutes,
        hasReminder = reminderDateSet.contains(iso),
        isWithinHorizon = inHorizon,
        isToday = date == today,
        shiftPatternSystem = settings.shiftPatternSystem,
        manualOtEntries = computedManualOts,
        isCustomShiftMode = true,
        userCustomPatternSlot = slotForDay,
      )
    }

    if (!settings.isShiftScheduleConfigured) {
      return DayScheduleInfo(
        date = date,
        patternShift = ShiftType.OFF,
        effectiveShift = ShiftType.OFF,
        customShift = null,
        isOverridden = false,
        overrideNote = "",
        holiday = holiday,
        attended = attendance?.attended,
        absenceReason = AbsenceReason.fromNameOrNull(attendance?.absenceReason),
        specialLeaveType = LeaveReasonCodec.parseSpecialLeaveType(attendance?.absenceReason),
        startTimeMinutes = attendance?.startTimeMinutes,
        endTimeMinutes = attendance?.endTimeMinutes,
        breakMinutes = attendance?.breakMinutes,
        hasReminder = reminderDateSet.contains(iso),
        isWithinHorizon = false,
        isToday = date == today,
        shiftPatternSystem = settings.shiftPatternSystem,
        effectiveTimeRangeOverride = "-",
        effectiveStartMinuteOverride = 0,
        effectiveRegularHoursOverride = 0.0,
        effectiveOvertimeHoursOverride = 0.0,
        manualOtEntries = emptyList(),
      )
    }

    val activeGlobalPatternShift = OtCalculator.resolveActiveGlobalCustomShift(settings, customShiftMap)
    val globalSlot =
      activeGlobalPatternShift?.let {
        GlobalCustomShiftPatternCodec.resolveSlotForDate(it, settings.rotationStartDate, date)
      }
    val patternShift =
      if (globalSlot != null) OtCalculator.colorCategoryToShiftType(globalSlot.colorCategory)
      else OtCalculator.calculatePatternShift(settings, date)
    val (effectiveShift, customShift) =
      OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)

    val horizonEndMonth =
      settings.rotationStartDate.toYearMonth().plusMonths(settings.scheduleHorizon.months - 1)
    val horizonEndDate = horizonEndMonth.atDay(horizonEndMonth.lengthOfMonth())
    val inHorizon = date >= settings.rotationStartDate && date <= horizonEndDate

    val isGlobalStandard = activeGlobalPatternShift != null && globalSlot != null && customShift == null && override == null
    val is42Standard = !isGlobalStandard && customShift == null && settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_4_2
    val is62Standard = !isGlobalStandard && customShift == null && settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2
    val is52Standard = !isGlobalStandard && customShift == null && settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2

    val net52Min =
      if (is52Standard && attendance?.attended == true) {
        val sMin = attendance.startTimeMinutes ?: settings.shift52WorkStartMinutes
        val eMin = attendance.endTimeMinutes ?: settings.shift52WorkEndMinutes
        val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
        val raw = if (eMin > sMin) eMin - sMin else (eMin + 24 * 60) - sMin
        (raw - bMin).coerceAtLeast(0)
      } else {
        0
      }

    val globalRegAndOt =
      if (isGlobalStandard && activeGlobalPatternShift != null && globalSlot != null) {
        OtCalculator.computeGlobalSlotRegAndOtHours(activeGlobalPatternShift, globalSlot)
      } else {
        null
      }

    val timeRangeOverride =
      when {
        isGlobalStandard && globalSlot != null -> globalSlot.formattedTimeRange()
        is42Standard -> OtCalculator.formattedShift42TimeRange(effectiveShift, settings)
        is62Standard -> OtCalculator.formattedShift62TimeRange(effectiveShift, settings)
        is52Standard -> OtCalculator.formattedShift52TimeRange(effectiveShift, settings)
        else -> null
      }
    val startMinOverride =
      when {
        isGlobalStandard && globalSlot != null -> if (globalSlot.isWorkDay) globalSlot.startMinutes else 0
        is42Standard -> OtCalculator.shiftStartEndMinutesFor42(effectiveShift, settings)?.first
        is62Standard -> OtCalculator.shiftStartEndMinutesFor62(effectiveShift, settings)?.first
        is52Standard -> OtCalculator.shiftStartEndMinutesFor52(effectiveShift, settings)?.first
        else -> null
      }
    val regHoursOverride =
      when {
        isGlobalStandard && globalRegAndOt != null ->
          if (holiday != null || globalSlot?.isWorkDay != true) 0.0 else globalRegAndOt.first
        is42Standard -> OtCalculator.regularShiftDurationHoursFor42(effectiveShift, settings)
        is62Standard -> OtCalculator.regularShiftDurationHoursFor62(effectiveShift, settings)
        is52Standard ->
          if (holiday != null || effectiveShift == ShiftType.OFF) 0.0
          else OtCalculator.regularShiftDurationHoursFor52(effectiveShift, settings)
        else -> null
      }
    val otHoursOverride =
      when {
        isGlobalStandard && activeGlobalPatternShift != null && globalSlot != null && globalRegAndOt != null -> {
          val rule = OvertimeRuleType.fromNameOrDefault(activeGlobalPatternShift.overtimeRule)
          when {
            attendance?.attended != true -> if (globalSlot.isWorkDay && rule != OvertimeRuleType.NONE) globalRegAndOt.second else 0.0
            holiday != null || !globalSlot.isWorkDay -> {
              val defStart = if (globalSlot.isWorkDay) globalSlot.startMinutes else DayScheduleInfo.DEFAULT_OFF_START_MINUTES
              val defEnd = if (globalSlot.isWorkDay) globalSlot.endMinutes else DayScheduleInfo.DEFAULT_OFF_END_MINUTES
              val defBreak = if (globalSlot.isWorkDay) globalSlot.breakMinutes else DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES
              val sMin = attendance.startTimeMinutes ?: defStart
              val eMin = attendance.endTimeMinutes ?: defEnd
              val bMin = (attendance.breakMinutes ?: defBreak).coerceAtLeast(0)
              val raw = if (eMin > sMin) eMin - sMin else (eMin + 1440) - sMin
              (raw - bMin).coerceAtLeast(0) / 60.0
            }
            rule == OvertimeRuleType.NONE -> 0.0
            else -> globalRegAndOt.second
          }
        }
        is42Standard -> OtCalculator.overtimeDurationHoursFor42(effectiveShift, settings)
        is62Standard -> 0.0
        is52Standard ->
          when {
            attendance?.attended != true -> 0.0
            holiday != null || effectiveShift == ShiftType.OFF -> net52Min / 60.0
            else -> (net52Min - 8 * 60).coerceAtLeast(0) / 60.0
          }
        else -> null
      }

    val initialBuckets =
      when {
        isGlobalStandard && activeGlobalPatternShift != null && globalSlot != null && attendance?.attended == true -> {
          val rule = OvertimeRuleType.fromNameOrDefault(activeGlobalPatternShift.overtimeRule)
          when {
            holiday != null -> {
              val defStart = if (globalSlot.isWorkDay) globalSlot.startMinutes else DayScheduleInfo.DEFAULT_OFF_START_MINUTES
              val defEnd = if (globalSlot.isWorkDay) globalSlot.endMinutes else DayScheduleInfo.DEFAULT_OFF_END_MINUTES
              val defBreak = if (globalSlot.isWorkDay) globalSlot.breakMinutes else DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES
              val sMin = attendance.startTimeMinutes ?: defStart
              val eMin = attendance.endTimeMinutes ?: defEnd
              val bMin = (attendance.breakMinutes ?: defBreak).coerceAtLeast(0)
              val raw = if (eMin > sMin) eMin - sMin else (eMin + 1440) - sMin
              val net = (raw - bMin).coerceAtLeast(0)
              if (net > 0) mapOf((iso to OtCategory.PUBLIC_HOLIDAY) to (net / 60.0)) else emptyMap()
            }
            !globalSlot.isWorkDay -> {
              val sMin = attendance.startTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES
              val eMin = attendance.endTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES
              val bMin = (attendance.breakMinutes ?: DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES).coerceAtLeast(0)
              val raw = if (eMin > sMin) eMin - sMin else (eMin + 1440) - sMin
              val net = (raw - bMin).coerceAtLeast(0)
              if (net > 0) mapOf((iso to OtCategory.REST_DAY) to (net / 60.0)) else emptyMap()
            }
            (globalRegAndOt?.second ?: 0.0) > 0.0 && rule != OvertimeRuleType.NONE -> {
              val cat =
                if (rule == OvertimeRuleType.REST_OR_HOLIDAY_KEMNAKER) OtCategory.REST_DAY
                else OtCategory.WORKDAY
              mapOf((iso to cat) to (globalRegAndOt?.second ?: 0.0))
            }
            else -> emptyMap()
          }
        }
        is52Standard && attendance?.attended == true -> {
          when {
            holiday != null -> mapOf((iso to OtCategory.PUBLIC_HOLIDAY) to (net52Min / 60.0))
            effectiveShift == ShiftType.OFF -> mapOf((iso to OtCategory.REST_DAY) to (net52Min / 60.0))
            else -> {
              val excessMin = (net52Min - 8 * 60).coerceAtLeast(0)
              if (excessMin > 0) mapOf((iso to OtCategory.WORKDAY) to (excessMin / 60.0)) else emptyMap()
            }
          }
        }
        else -> emptyMap()
      }

    val hourlyWage =
      OtCalculator.computeHourlyWage(settings.basicSalary, fixedMonthlyAllowance, settings.otPolicy)
    val computedManualOts =
      if (manualOtLogsForDay.isEmpty()) {
        emptyList()
      } else {
        OtCalculator.computeManualOtBreakdown(
          entries = manualOtLogsForDay,
          hourlyWage = hourlyWage,
          policy = settings.otPolicy,
          initialBucketHours = initialBuckets,
        )
      }

    return DayScheduleInfo(
      date = date,
      patternShift = patternShift,
      effectiveShift = effectiveShift,
      customShift = customShift,
      isOverridden = override != null,
      overrideNote = override?.note.orEmpty(),
      holiday = holiday,
      attended = attendance?.attended,
      absenceReason = AbsenceReason.fromNameOrNull(attendance?.absenceReason),
      specialLeaveType = LeaveReasonCodec.parseSpecialLeaveType(attendance?.absenceReason),
      startTimeMinutes = attendance?.startTimeMinutes,
      endTimeMinutes = attendance?.endTimeMinutes,
      breakMinutes = attendance?.breakMinutes,
      hasReminder = reminderDateSet.contains(iso),
      isWithinHorizon = inHorizon,
      isToday = date == today,
      shiftPatternSystem = settings.shiftPatternSystem,
      effectiveTimeRangeOverride = timeRangeOverride,
      effectiveStartMinuteOverride = startMinOverride,
      effectiveRegularHoursOverride = regHoursOverride,
      effectiveOvertimeHoursOverride = otHoursOverride,
      manualOtEntries = computedManualOts,
      configured52StartMinutes = settings.shift52WorkStartMinutes,
      configured52EndMinutes = settings.shift52WorkEndMinutes,
      configured52BreakMinutes = settings.shift52WorkBreakMinutes,
      globalCustomShiftName =
        if (isGlobalStandard && activeGlobalPatternShift != null && globalSlot != null) {
          if (globalSlot.isWorkDay) "${activeGlobalPatternShift.name} (${globalSlot.label})"
          else "${activeGlobalPatternShift.name} (Off)"
        } else null,
      globalCustomShiftCode = if (isGlobalStandard) globalSlot?.code else null,
      globalCustomColorCategory = if (isGlobalStandard) globalSlot?.colorCategory else null,
      globalCustomSlotStartMinutes = if (isGlobalStandard && globalSlot?.isWorkDay == true) globalSlot.startMinutes else null,
      globalCustomSlotEndMinutes = if (isGlobalStandard && globalSlot?.isWorkDay == true) globalSlot.endMinutes else null,
    )
  }

  fun calculateHorizonSummary(
    settings: UserSettings,
    overrideMap: Map<String, ShiftOverrideEntity>,
    holidayMap: Map<String, HolidayEntity>,
    customShiftMap: Map<String, CustomShiftTypeEntity> = emptyMap(),
    userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  ): HorizonSummary {
    if (settings.useCustomShiftMode) {
      val applied = userCustomPatterns.filter { it.isApplied }.sortedBy { it.startDate }
      if (applied.isEmpty()) {
        val today = ShiftDate.today()
        return HorizonSummary(
          horizon = settings.scheduleHorizon,
          startDate = today,
          endDate = today,
          totalDays = 0,
          pagiCount = 0,
          soreCount = 0,
          malamCount = 0,
          offCount = 0,
          customShiftCount = 0,
          holidayWorkCount = 0,
        )
      }
      val start = applied.minOf { it.startDate }
      val end = applied.maxOf { it.endDate }
      val totalDays = start.daysUntil(end) + 1
      var pagi = 0
      var sore = 0
      var malam = 0
      var off = 0
      var customCount = 0
      var holidayWork = 0

      for (offset in 0 until totalDays) {
        val date = start.plusDays(offset)
        val iso = date.toIsoString()
        val override = overrideMap[iso]
        val slot = applied.firstNotNullOfOrNull { it.slotForDate(date) }?.second
        val patternShift = slot?.timeCategory?.toShiftType() ?: ShiftType.OFF
        val (shift, custom) = OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
        val isWork = custom?.isWorkDay ?: (shift != ShiftType.OFF)
        if (custom != null) {
          customCount++
        } else {
          when (shift) {
            ShiftType.PAGI -> pagi++
            ShiftType.SORE -> sore++
            ShiftType.MALAM -> malam++
            ShiftType.OFF -> off++
          }
        }
        if (isWork && holidayMap.containsKey(iso)) {
          holidayWork++
        }
      }

      return HorizonSummary(
        horizon = settings.scheduleHorizon,
        startDate = start,
        endDate = end,
        totalDays = totalDays,
        pagiCount = pagi,
        soreCount = sore,
        malamCount = malam,
        offCount = off,
        customShiftCount = customCount,
        holidayWorkCount = holidayWork,
      )
    }

    if (!settings.isShiftScheduleConfigured) {
      val start = settings.rotationStartDate
      val endMonth = start.toYearMonth().plusMonths(settings.scheduleHorizon.months - 1)
      val end = endMonth.atDay(endMonth.lengthOfMonth())
      return HorizonSummary(
        horizon = settings.scheduleHorizon,
        startDate = start,
        endDate = end,
        totalDays = 0,
        pagiCount = 0,
        soreCount = 0,
        malamCount = 0,
        offCount = 0,
        customShiftCount = 0,
        holidayWorkCount = 0,
      )
    }

    val activeGlobalPatternShift = OtCalculator.resolveActiveGlobalCustomShift(settings, customShiftMap)
    val start = settings.rotationStartDate
    val endMonth = start.toYearMonth().plusMonths(settings.scheduleHorizon.months - 1)
    val end = endMonth.atDay(endMonth.lengthOfMonth())
    val totalDays = start.daysUntil(end) + 1
    var pagi = 0
    var sore = 0
    var malam = 0
    var off = 0
    var customCount = 0
    var holidayWork = 0

    for (offset in 0 until totalDays) {
      val date = start.plusDays(offset)
      val iso = date.toIsoString()
      val override = overrideMap[iso]
      val globalSlot =
        activeGlobalPatternShift?.let {
          GlobalCustomShiftPatternCodec.resolveSlotForDate(it, settings.rotationStartDate, date)
        }
      val pattern =
        if (globalSlot != null) OtCalculator.colorCategoryToShiftType(globalSlot.colorCategory)
        else OtCalculator.calculatePatternShift(settings, date)
      val (shift, custom) = OtCalculator.resolveEffectiveShift(pattern, override, customShiftMap)
      val isWork = custom?.isWorkDay ?: (shift != ShiftType.OFF)
      if (custom != null) {
        customCount++
      } else {
        when (shift) {
          ShiftType.PAGI -> pagi++
          ShiftType.SORE -> sore++
          ShiftType.MALAM -> malam++
          ShiftType.OFF -> off++
        }
      }
      if (isWork && holidayMap.containsKey(iso)) {
        holidayWork++
      }
    }

    return HorizonSummary(
      horizon = settings.scheduleHorizon,
      startDate = start,
      endDate = end,
      totalDays = totalDays,
      pagiCount = pagi,
      soreCount = sore,
      malamCount = malam,
      offCount = off,
      customShiftCount = customCount,
      holidayWorkCount = holidayWork,
    )
  }

  fun calculateMonthlyReport(
    yearMonth: ShiftYearMonth,
    settings: UserSettings,
    allowancesList: List<AllowanceEntity>,
    overrideMap: Map<String, ShiftOverrideEntity>,
    attendanceMap: Map<String, AttendanceEntity>,
    holidayMap: Map<String, HolidayEntity>,
    today: ShiftDate = ShiftDate.today(),
    customShiftMap: Map<String, CustomShiftTypeEntity> = emptyMap(),
    manualOtLogsList: List<ManualOtLogEntity> = emptyList(),
    userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  ): MonthlyReportSummary {
    val (periodStart, periodEnd) = yearMonth.computePayrollPeriod(settings.payrollCutoffDay)
    val isFuture = periodStart > today

    val fixedAllowances =
      allowancesList.filter {
        AllowancePaymentType.fromNameOrDefault(it.paymentType) == AllowancePaymentType.MONTHLY_FIXED
      }
    val fixedMonthlyTotal = fixedAllowances.sumOf { it.amount }
    val hourlyWage =
      OtCalculator.computeHourlyWage(settings.basicSalary, fixedMonthlyTotal, settings.otPolicy)
    val policyDescription = OtCalculator.formatPolicyDescription(settings.otPolicy)

    if (isFuture) {
      return MonthlyReportSummary(
        yearMonth = yearMonth,
        periodStartDate = periodStart,
        periodEndDate = periodEnd,
        cutoffDay = settings.payrollCutoffDay,
        isFutureMonth = true,
        totalScheduledWorkDays = 0,
        confirmedPresentDays = 0,
        confirmedPagiDays = 0,
        confirmedSoreDays = 0,
        confirmedMalamDays = 0,
        scheduledOffDays = 0,
        confirmedCustomShiftDays = 0,
        confirmedNormalWorkDays = 0,
        confirmedHolidayWorkDays = 0,
        confirmedOffOvertimeDays = 0,
        unconfirmedWorkDays = 0,
        regularHours = 0,
        normalOvertimeHours = 0,
        holidayOvertimeHours = 0,
        offOvertimeMinutes = 0,
        totalOvertimeMinutes = 0,
        totalWorkedMinutes = 0,
        cutiDays = 0,
        annualLeaveDays = 0,
        specialLeaveDays = 0,
        sakitDays = 0,
        unpaidDays = 0,
        basicSalary = settings.basicSalary,
        fixedMonthlyAllowance = fixedMonthlyTotal,
        attendanceAllowanceTotal = 0L,
        totalAllowance = fixedMonthlyTotal,
        allowanceBreakdown = emptyList(),
        hourlyWage = hourlyWage,
        normalOvertimePay = 0L,
        holidayOvertimePay = 0L,
        offOvertimePay = 0L,
        totalOvertimePay = 0L,
        unpaidDeduction = 0L,
        grossPay = settings.basicSalary + fixedMonthlyTotal,
        bpjsKesehatanDeduction = 0L,
        bpjsJhtDeduction = 0L,
        bpjsJpDeduction = 0L,
        pph21Deduction = 0L,
        totalTaxAndBpjsDeduction = 0L,
        estimatedTakeHomePay = settings.basicSalary + fixedMonthlyTotal,
        dailyRows = emptyList(),
        shiftPatternSystem = settings.shiftPatternSystem,
        appliedPolicyDescription = policyDescription,
      )
    }

    val horizonEndMonth =
      settings.rotationStartDate.toYearMonth().plusMonths(settings.scheduleHorizon.months - 1)
    val horizonEndDate = horizonEndMonth.atDay(horizonEndMonth.lengthOfMonth())

    // Filter manual OTs belonging to workDate inside [periodStart, periodEnd]
    val periodManualOts =
      manualOtLogsList.filter { log ->
        val wd = ShiftDate.parseIso(log.workDateIso) ?: return@filter false
        wd >= periodStart && wd <= periodEnd
      }
    val activeGlobalPatternShift = OtCalculator.resolveActiveGlobalCustomShift(settings, customShiftMap)
    val requiresConfirmationGate =
      !settings.useCustomShiftMode &&
        (activeGlobalPatternShift != null ||
          settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 ||
          settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2)
    val unconfirmedManualOtCount =
      if (requiresConfirmationGate) {
        periodManualOts.count { log ->
          OtApprovalStatus.fromNameOrDefault(log.approvalStatus) != OtApprovalStatus.REJECTED &&
            attendanceMap[log.workDateIso]?.attended != true
        }
      } else {
        0
      }
    val countedPeriodManualOts =
      if (requiresConfirmationGate) {
        periodManualOts.filter { log ->
          attendanceMap[log.workDateIso]?.attended == true
        }
      } else {
        periodManualOts
      }
    var computedManualOts =
      if (settings.useCustomShiftMode ||
        activeGlobalPatternShift != null ||
        settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2
      ) {
        emptyList()
      } else {
        OtCalculator.computeManualOtBreakdown(countedPeriodManualOts, hourlyWage, settings.otPolicy)
      }
    var manualByWorkDate = computedManualOts.groupBy { it.entity.workDateIso }
    var manualCategoryBreakdown = OtCalculator.aggregateCategoryTotals(computedManualOts)
    var dailyOtSummaries = OtCalculator.aggregateDailyOtSummaries(computedManualOts)

    val totalPeriodDays = periodStart.daysUntil(periodEnd) + 1
    var scheduledWorkDays = 0
    var presentDays = 0
    var pagiDays = 0
    var soreDays = 0
    var malamDays = 0
    var scheduledOffDays = 0
    var customShiftDays = 0
    var shiftPremiumDays = 0
    var normalWorkDays = 0
    var holidayWorkDays = 0
    var offOvertimeDays = 0
    var offOvertimeMinutes = 0
    var offOvertimePayAccum = 0.0
    var unconfirmedWorkDays = 0
    var cutiDays = 0
    var annualLeaveDays = 0
    var specialLeaveDays = 0
    var sakitDays = 0
    var unpaidDays = 0

    var regularMinutesAccum = 0
    var normalOvertimeMinutesAccum = 0
    var holidayWorkMinutesAccum = 0
    var totalOvertimeMinutesAccum = 0
    var workedMinutesAccum = 0
    var normalOvertimePayAccum = 0.0
    var holidayOvertimePayAccum = 0.0

    val dailyRows = mutableListOf<DailyReportRow>()

    if (settings.useCustomShiftMode) {
      val appliedPatterns = userCustomPatterns.filter { it.isApplied }.sortedBy { it.startDate }
      val minStart = appliedPatterns.minOfOrNull { it.startDate }
      val maxEnd = appliedPatterns.maxOfOrNull { it.endDate }

      val autoBucketHours = mutableMapOf<Pair<String, OtCategory>, Double>()
      val autoOtMinutesByDate = mutableMapOf<String, Int>()
      val autoOtCategoryByDate = mutableMapOf<String, OtCategory>()
      val autoOtFormulaByDate = mutableMapOf<String, String>()
      val autoCategoryCounts = mutableMapOf<OtCategory, Int>()
      val autoCategoryMinutes = mutableMapOf<OtCategory, Int>()
      val autoCategoryPay = mutableMapOf<OtCategory, Long>()

      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val override = overrideMap[iso]
        val hasManualOt = countedPeriodManualOts.any { it.workDateIso == iso }
        val inHorizon =
          (minStart != null && maxEnd != null && date >= minStart && date <= maxEnd) ||
            override != null ||
            hasManualOt
        if (!inHorizon) continue

        val slot = appliedPatterns.firstNotNullOfOrNull { it.slotForDate(date) }?.second
        val patternShift = slot?.timeCategory?.toShiftType() ?: ShiftType.OFF
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]

        if (attendance?.attended == true) {
          if (holiday != null || !isWorkShift) {
            val defStart =
              if (override == null && customShift == null && slot?.isWorkDay == true) slot.startMinutes
              else DayScheduleInfo.DEFAULT_OFF_START_MINUTES
            val defEnd =
              if (override == null && customShift == null && slot?.isWorkDay == true) slot.endMinutes
              else DayScheduleInfo.DEFAULT_OFF_END_MINUTES
            val defBreak =
              if (override == null && customShift == null && slot?.isWorkDay == true) 0
              else DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES
            val sMin = attendance.startTimeMinutes ?: defStart
            val eMin = attendance.endTimeMinutes ?: defEnd
            val bMin = (attendance.breakMinutes ?: defBreak).coerceAtLeast(0)
            val rawMin = if (eMin > sMin) eMin - sMin else (eMin + 24 * 60) - sMin
            val netMin = (rawMin - bMin).coerceAtLeast(0)
            if (netMin > 0) {
              val cat = if (holiday != null) OtCategory.PUBLIC_HOLIDAY else OtCategory.REST_DAY
              val hrs = netMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = netMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${cat.shortLabel} (Otomatis): ${formatDurationMinutes(netMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + netMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          } else if (customShift != null) {
            val otMin = (customShift.overtimeHours.coerceAtLeast(0.0) * 60.0).roundToInt()
            if (otMin > 0) {
              val cat = OtCategory.WORKDAY
              val hrs = otMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = otMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${customShift.name}: ${formatDurationMinutes(otMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + otMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          } else if (override == null && slot != null && slot.isWorkDay) {
            val rawMin = slot.rawDurationMinutes()
            val excessMin = (rawMin - 8 * 60).coerceAtLeast(0)
            if (excessMin > 0) {
              val cat = OtCategory.WORKDAY
              val hrs = excessMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = excessMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "Kelebihan Jam Shift: ${formatDurationMinutes(excessMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + excessMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          }
        }
      }

      computedManualOts =
        OtCalculator.computeManualOtBreakdown(
          entries = countedPeriodManualOts,
          hourlyWage = hourlyWage,
          policy = settings.otPolicy,
          initialBucketHours = autoBucketHours,
        )
      manualByWorkDate = computedManualOts.groupBy { it.entity.workDateIso }
      val pureManualBreakdown = OtCalculator.aggregateCategoryTotals(computedManualOts)
      dailyOtSummaries = OtCalculator.aggregateDailyOtSummaries(computedManualOts)

      val mergedBreakdown = linkedMapOf<OtCategory, com.example.data.model.OtCategoryTotal>()
      for (category in OtCategory.entries) {
        val autoCnt = autoCategoryCounts[category] ?: 0
        val autoMin = autoCategoryMinutes[category] ?: 0
        val autoPay = autoCategoryPay[category] ?: 0L
        val man = pureManualBreakdown[category]
        val totCnt = autoCnt + (man?.entryCount ?: 0)
        val totMin = autoMin + (man?.totalMinutes ?: 0)
        val totPay = autoPay + (man?.totalPay ?: 0L)
        if (totMin > 0 || totCnt > 0) {
          mergedBreakdown[category] =
            com.example.data.model.OtCategoryTotal(
              category = category,
              entryCount = totCnt,
              totalMinutes = totMin,
              totalPay = totPay,
            )
        }
      }
      manualCategoryBreakdown = mergedBreakdown

      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val override = overrideMap[iso]
        val dayManualOts = manualByWorkDate[iso].orEmpty()
        val inHorizon =
          (minStart != null && maxEnd != null && date >= minStart && date <= maxEnd) ||
            override != null ||
            dayManualOts.isNotEmpty()
        if (!inHorizon) continue

        val slot = appliedPatterns.firstNotNullOfOrNull { it.slotForDate(date) }?.second
        val patternShift = slot?.timeCategory?.toShiftType() ?: ShiftType.OFF
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]
        val countedManualOtMin = dayManualOts.filter { it.countedInPay }.sumOf { it.entity.netMinutes }
        val dayAutoOtMin = autoOtMinutesByDate[iso] ?: 0
        val totalDayOtMin = dayAutoOtMin + countedManualOtMin

        val categoryParts =
          (listOfNotNull(autoOtCategoryByDate[iso]?.shortLabel) +
            dayManualOts.map { it.category.shortLabel }).distinct()
        val formulaParts =
          listOfNotNull(autoOtFormulaByDate[iso]) + dayManualOts.map { it.formulaDetail }
        val dayOtCategoryText = categoryParts.joinToString(", ")
        val dayOtFormulaText = formulaParts.joinToString("; ")

        val noteParts =
          listOfNotNull(
            override?.note?.takeIf { it.isNotBlank() },
            holiday?.name,
            dayManualOts.mapNotNull { it.entity.reason.takeIf(String::isNotBlank) }
              .distinct()
              .takeIf { it.isNotEmpty() }
              ?.joinToString(", "),
          )
        val rowNote = noteParts.joinToString(" • ")
        val shiftLabelShort =
          customShift?.name
            ?: if (override == null && slot != null) slot.timeCategory.labelId else effectiveShift.shortLabel
        val shiftTimeRange =
          customShift?.formattedTimeRange()
            ?: if (override == null && slot != null) slot.formattedTimeRange() else effectiveShift.timeRange

        if (isWorkShift) {
          if (holiday == null) scheduledWorkDays++ else scheduledOffDays++
          when {
            attendance == null -> {
              if (holiday == null) unconfirmedWorkDays++
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = if (holiday != null) "Libur / Tgl Merah" else "Belum Konfirmasi",
                  timeDetail = if (holiday != null) "-" else shiftTimeRange,
                  regularHours = 0.0,
                  overtimeHours = countedManualOtMin / 60.0,
                  note = rowNote,
                  otCategoryLabel = dayOtCategoryText,
                  otFormula = dayOtFormulaText,
                )
              )
            }
            attendance.attended -> {
              presentDays++
              if (customShift != null) {
                customShiftDays++
              } else {
                when (effectiveShift) {
                  ShiftType.PAGI -> pagiDays++
                  ShiftType.SORE -> soreDays++
                  ShiftType.MALAM -> malamDays++
                  ShiftType.OFF -> scheduledOffDays++
                }
              }
              if (effectiveShift == ShiftType.SORE || effectiveShift == ShiftType.MALAM) {
                shiftPremiumDays++
              }
              val regMin =
                if (holiday != null) {
                  0
                } else if (customShift != null) {
                  (customShift.regularHours.coerceAtLeast(0.0) * 60.0).roundToInt()
                } else if (override == null && slot != null) {
                  min(slot.rawDurationMinutes(), 8 * 60)
                } else {
                  effectiveShift.regularHours * 60
                }
              regularMinutesAccum += regMin
              workedMinutesAccum += regMin

              val statusLabel =
                when {
                  holiday != null -> "Overtime Tgl Merah"
                  dayAutoOtMin > 0 && dayManualOts.isNotEmpty() -> "Hadir + OT Auto & Manual"
                  dayAutoOtMin > 0 -> "Hadir + OT Otomatis"
                  dayManualOts.isNotEmpty() -> "Hadir + OT (${dayManualOts.size})"
                  else -> "Hadir"
                }
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = statusLabel,
                  timeDetail = shiftTimeRange,
                  regularHours = regMin / 60.0,
                  overtimeHours = totalDayOtMin / 60.0,
                  note = rowNote,
                  otCategoryLabel = dayOtCategoryText,
                  otFormula = dayOtFormulaText,
                )
              )
            }
            else -> {
              val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason) ?: AbsenceReason.CUTI
              when (reason) {
                AbsenceReason.CUTI -> {
                  cutiDays++
                  if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                    specialLeaveDays++
                  } else {
                    annualLeaveDays++
                  }
                }
                AbsenceReason.SAKIT -> sakitDays++
                AbsenceReason.UNPAID -> unpaidDays++
              }
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason) ?: reason.shortLabel,
                  timeDetail = "-",
                  regularHours = 0.0,
                  overtimeHours = countedManualOtMin / 60.0,
                  note = rowNote,
                  otCategoryLabel = dayOtCategoryText,
                  otFormula = dayOtFormulaText,
                )
              )
            }
          }
        } else {
          scheduledOffDays++
          if (attendance?.attended == true) {
            presentDays++
            val sMin = attendance.startTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES
            val eMin = attendance.endTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES
            val bMin = (attendance.breakMinutes ?: DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES).coerceAtLeast(0)
            val crossDaySuffix = if (eMin <= sMin) " (+1h)" else ""
            val timeText =
              "${formatMinutesAsClock(sMin)}–${formatMinutesAsClock(eMin)}$crossDaySuffix (Ist. ${bMin}m)"
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: if (holiday != null) "Lembur Tgl Merah" else "Lembur Hari Off",
                statusLabel = if (holiday != null) "Overtime Tgl Merah" else "Overtime Off",
                timeDetail = timeText,
                regularHours = 0.0,
                overtimeHours = totalDayOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          } else if (attendance != null && !attendance.attended) {
            val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason)
            when (reason) {
              AbsenceReason.CUTI -> {
                cutiDays++
                if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                  specialLeaveDays++
                } else {
                  annualLeaveDays++
                }
              }
              AbsenceReason.SAKIT -> sakitDays++
              AbsenceReason.UNPAID -> unpaidDays++
              null -> {}
            }
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: "Off",
                statusLabel =
                  LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason)
                    ?: reason?.shortLabel
                    ?: if (holiday != null) "Libur / Tgl Merah" else "OFF",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = countedManualOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          } else {
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: "Off",
                statusLabel = if (holiday != null) "Libur / Tgl Merah" else "OFF",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = countedManualOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          }
        }
      }

      val workdayTot = mergedBreakdown[OtCategory.WORKDAY]
      val restTot = mergedBreakdown[OtCategory.REST_DAY]
      val holidayTot = mergedBreakdown[OtCategory.PUBLIC_HOLIDAY]
      val specialTot = mergedBreakdown[OtCategory.COMPANY_SPECIAL]

      normalWorkDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.WORKDAY }.keys +
          computedManualOts
            .filter { it.countedInPay && it.category == OtCategory.WORKDAY }
            .map { it.entity.workDateIso })
          .distinct()
          .size
      holidayWorkDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.PUBLIC_HOLIDAY }.keys +
          computedManualOts
            .filter { it.countedInPay && it.category == OtCategory.PUBLIC_HOLIDAY }
            .map { it.entity.workDateIso })
          .distinct()
          .size
      offOvertimeDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.REST_DAY }.keys +
          computedManualOts
            .filter {
              it.countedInPay &&
                (it.category == OtCategory.REST_DAY || it.category == OtCategory.COMPANY_SPECIAL)
            }
            .map { it.entity.workDateIso })
          .distinct()
          .size

      normalOvertimeMinutesAccum = workdayTot?.totalMinutes ?: 0
      holidayWorkMinutesAccum = holidayTot?.totalMinutes ?: 0
      offOvertimeMinutes = (restTot?.totalMinutes ?: 0) + (specialTot?.totalMinutes ?: 0)
      totalOvertimeMinutesAccum =
        normalOvertimeMinutesAccum + holidayWorkMinutesAccum + offOvertimeMinutes

      normalOvertimePayAccum = (workdayTot?.totalPay ?: 0L).toDouble()
      holidayOvertimePayAccum = (holidayTot?.totalPay ?: 0L).toDouble()
      offOvertimePayAccum = ((restTot?.totalPay ?: 0L) + (specialTot?.totalPay ?: 0L)).toDouble()
    } else if (activeGlobalPatternShift != null) {
      // --- POLA SHIFT KUSTOM GLOBAL PUBLIKASI OWNER (TERINTEGRASI PENUH DENGAN KALENDER, OT & REPORT) ---
      val autoBucketHours = mutableMapOf<Pair<String, OtCategory>, Double>()
      val autoOtMinutesByDate = mutableMapOf<String, Int>()
      val autoOtCategoryByDate = mutableMapOf<String, OtCategory>()
      val autoOtFormulaByDate = mutableMapOf<String, String>()
      val autoCategoryCounts = mutableMapOf<OtCategory, Int>()
      val autoCategoryMinutes = mutableMapOf<OtCategory, Int>()
      val autoCategoryPay = mutableMapOf<OtCategory, Long>()
      val globalRule = OvertimeRuleType.fromNameOrDefault(activeGlobalPatternShift.overtimeRule)

      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val inHorizon = settings.isShiftScheduleConfigured && date >= settings.rotationStartDate && date <= horizonEndDate
        if (!inHorizon) continue

        val override = overrideMap[iso]
        val slot =
          GlobalCustomShiftPatternCodec.resolveSlotForDate(
            activeGlobalPatternShift,
            settings.rotationStartDate,
            date,
          )
        val patternShift = OtCalculator.colorCategoryToShiftType(slot.colorCategory)
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]

        if (attendance?.attended == true) {
          if (holiday != null || !isWorkShift) {
            val defStart =
              if (override == null && customShift == null && slot.isWorkDay) slot.startMinutes
              else DayScheduleInfo.DEFAULT_OFF_START_MINUTES
            val defEnd =
              if (override == null && customShift == null && slot.isWorkDay) slot.endMinutes
              else DayScheduleInfo.DEFAULT_OFF_END_MINUTES
            val defBreak =
              if (override == null && customShift == null && slot.isWorkDay) slot.breakMinutes
              else DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES
            val sMin = attendance.startTimeMinutes ?: defStart
            val eMin = attendance.endTimeMinutes ?: defEnd
            val bMin = (attendance.breakMinutes ?: defBreak).coerceAtLeast(0)
            val rawMin = if (eMin > sMin) eMin - sMin else (eMin + 24 * 60) - sMin
            val netMin = (rawMin - bMin).coerceAtLeast(0)
            if (netMin > 0) {
              val cat = if (holiday != null) OtCategory.PUBLIC_HOLIDAY else OtCategory.REST_DAY
              val hrs = netMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = netMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${cat.shortLabel} (Otomatis): ${formatDurationMinutes(netMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + netMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          } else if (customShift != null) {
            val otMin = (customShift.overtimeHours.coerceAtLeast(0.0) * 60.0).roundToInt()
            val cRule = OvertimeRuleType.fromNameOrDefault(customShift.overtimeRule)
            if (otMin > 0 && cRule != OvertimeRuleType.NONE) {
              val cat =
                if (cRule == OvertimeRuleType.REST_OR_HOLIDAY_KEMNAKER) OtCategory.REST_DAY
                else OtCategory.WORKDAY
              val hrs = otMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = otMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${customShift.name}: ${formatDurationMinutes(otMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + otMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          } else if (override == null && slot.isWorkDay && globalRule != OvertimeRuleType.NONE) {
            val (_, otHrs) = OtCalculator.computeGlobalSlotRegAndOtHours(activeGlobalPatternShift, slot)
            val otMin = (otHrs * 60.0).roundToInt()
            if (otMin > 0) {
              val cat =
                if (globalRule == OvertimeRuleType.REST_OR_HOLIDAY_KEMNAKER) OtCategory.REST_DAY
                else OtCategory.WORKDAY
              val (pts, seg) = OtCalculator.cumulativePoints(otHrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = otHrs
              autoOtMinutesByDate[iso] = otMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${activeGlobalPatternShift.name} (${slot.label}): ${formatDurationMinutes(otMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + otMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          }
        }
      }

      computedManualOts =
        OtCalculator.computeManualOtBreakdown(
          entries = countedPeriodManualOts,
          hourlyWage = hourlyWage,
          policy = settings.otPolicy,
          initialBucketHours = autoBucketHours,
        )
      manualByWorkDate = computedManualOts.groupBy { it.entity.workDateIso }
      val pureManualBreakdown = OtCalculator.aggregateCategoryTotals(computedManualOts)
      dailyOtSummaries = OtCalculator.aggregateDailyOtSummaries(computedManualOts)

      val mergedBreakdown = linkedMapOf<OtCategory, com.example.data.model.OtCategoryTotal>()
      for (category in OtCategory.entries) {
        val autoCnt = autoCategoryCounts[category] ?: 0
        val autoMin = autoCategoryMinutes[category] ?: 0
        val autoPay = autoCategoryPay[category] ?: 0L
        val man = pureManualBreakdown[category]
        val totCnt = autoCnt + (man?.entryCount ?: 0)
        val totMin = autoMin + (man?.totalMinutes ?: 0)
        val totPay = autoPay + (man?.totalPay ?: 0L)
        if (totMin > 0 || totCnt > 0) {
          mergedBreakdown[category] =
            com.example.data.model.OtCategoryTotal(
              category = category,
              entryCount = totCnt,
              totalMinutes = totMin,
              totalPay = totPay,
            )
        }
      }
      manualCategoryBreakdown = mergedBreakdown

      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val inHorizon = settings.isShiftScheduleConfigured && date >= settings.rotationStartDate && date <= horizonEndDate
        if (!inHorizon) continue

        val override = overrideMap[iso]
        val slot =
          GlobalCustomShiftPatternCodec.resolveSlotForDate(
            activeGlobalPatternShift,
            settings.rotationStartDate,
            date,
          )
        val patternShift = OtCalculator.colorCategoryToShiftType(slot.colorCategory)
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(patternShift, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]
        val dayManualOts = manualByWorkDate[iso].orEmpty()
        val countedManualOtMin = dayManualOts.filter { it.countedInPay }.sumOf { it.entity.netMinutes }
        val dayAutoOtMin = autoOtMinutesByDate[iso] ?: 0
        val totalDayOtMin = dayAutoOtMin + countedManualOtMin

        val categoryParts =
          (listOfNotNull(autoOtCategoryByDate[iso]?.shortLabel) +
            dayManualOts.map { it.category.shortLabel }).distinct()
        val formulaParts =
          listOfNotNull(autoOtFormulaByDate[iso]) + dayManualOts.map { it.formulaDetail }
        val dayOtCategoryText = categoryParts.joinToString(", ")
        val dayOtFormulaText = formulaParts.joinToString("; ")

        val noteParts =
          listOfNotNull(
            override?.note?.takeIf { it.isNotBlank() },
            holiday?.name,
            dayManualOts.mapNotNull { it.entity.reason.takeIf(String::isNotBlank) }
              .distinct()
              .takeIf { it.isNotEmpty() }
              ?.joinToString(", "),
          )
        val rowNote = noteParts.joinToString(" • ")
        val shiftLabelShort =
          customShift?.name
            ?: if (override == null) {
              if (slot.isWorkDay) "${activeGlobalPatternShift.name} (${slot.label})"
              else "${activeGlobalPatternShift.name} (Off)"
            } else {
              effectiveShift.shortLabel
            }
        val shiftTimeRange =
          customShift?.formattedTimeRange()
            ?: if (override == null) slot.formattedTimeRange() else effectiveShift.timeRange

        if (isWorkShift) {
          if (holiday == null) scheduledWorkDays++ else scheduledOffDays++
          when {
            attendance == null -> {
              if (holiday == null) unconfirmedWorkDays++
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = if (holiday != null) "Libur / Tgl Merah" else "Belum Konfirmasi",
                  timeDetail = if (holiday != null) "-" else shiftTimeRange,
                  regularHours = 0.0,
                  overtimeHours = countedManualOtMin / 60.0,
                  note = rowNote,
                  otCategoryLabel = dayOtCategoryText,
                  otFormula = dayOtFormulaText,
                )
              )
            }
            attendance.attended -> {
              presentDays++
              if (customShift != null) {
                customShiftDays++
              } else {
                when (effectiveShift) {
                  ShiftType.PAGI -> pagiDays++
                  ShiftType.SORE -> soreDays++
                  ShiftType.MALAM -> malamDays++
                  ShiftType.OFF -> scheduledOffDays++
                }
              }
              if ((override == null && activeGlobalPatternShift.applyShiftPremium) ||
                effectiveShift == ShiftType.SORE ||
                effectiveShift == ShiftType.MALAM
              ) {
                shiftPremiumDays++
              }
              val regMin =
                if (holiday != null) {
                  0
                } else if (customShift != null) {
                  (customShift.regularHours.coerceAtLeast(0.0) * 60.0).roundToInt()
                } else if (override == null) {
                  val (rHrs, _) = OtCalculator.computeGlobalSlotRegAndOtHours(activeGlobalPatternShift, slot)
                  (rHrs * 60.0).roundToInt()
                } else {
                  effectiveShift.regularHours * 60
                }
              regularMinutesAccum += regMin
              workedMinutesAccum += regMin

              val statusLabel =
                when {
                  holiday != null -> "Overtime Tgl Merah"
                  dayAutoOtMin > 0 && dayManualOts.isNotEmpty() -> "Hadir + OT Auto & Manual"
                  dayAutoOtMin > 0 -> "Hadir + OT Otomatis"
                  dayManualOts.isNotEmpty() -> "Hadir + OT (${dayManualOts.size})"
                  else -> "Hadir"
                }
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = statusLabel,
                  timeDetail = shiftTimeRange,
                  regularHours = regMin / 60.0,
                  overtimeHours = totalDayOtMin / 60.0,
                  note = rowNote,
                  otCategoryLabel = dayOtCategoryText,
                  otFormula = dayOtFormulaText,
                )
              )
            }
            else -> {
              val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason) ?: AbsenceReason.CUTI
              when (reason) {
                AbsenceReason.CUTI -> {
                  cutiDays++
                  if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) specialLeaveDays++
                  else annualLeaveDays++
                }
                AbsenceReason.SAKIT -> sakitDays++
                AbsenceReason.UNPAID -> unpaidDays++
              }
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason) ?: reason.shortLabel,
                  timeDetail = "-",
                  regularHours = 0.0,
                  overtimeHours = countedManualOtMin / 60.0,
                  note = rowNote,
                  otCategoryLabel = dayOtCategoryText,
                  otFormula = dayOtFormulaText,
                )
              )
            }
          }
        } else {
          scheduledOffDays++
          if (attendance?.attended == true) {
            presentDays++
            val sMin = attendance.startTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES
            val eMin = attendance.endTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES
            val bMin = (attendance.breakMinutes ?: DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES).coerceAtLeast(0)
            val crossDaySuffix = if (eMin <= sMin) " (+1h)" else ""
            val timeText =
              "${formatMinutesAsClock(sMin)}–${formatMinutesAsClock(eMin)}$crossDaySuffix (Ist. ${bMin}m)"
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: if (holiday != null) "Lembur Tgl Merah" else "Lembur Hari Off",
                statusLabel = if (holiday != null) "Overtime Tgl Merah" else "Overtime Off",
                timeDetail = timeText,
                regularHours = 0.0,
                overtimeHours = totalDayOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          } else if (attendance != null && !attendance.attended) {
            val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason)
            when (reason) {
              AbsenceReason.CUTI -> {
                cutiDays++
                if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) specialLeaveDays++
                else annualLeaveDays++
              }
              AbsenceReason.SAKIT -> sakitDays++
              AbsenceReason.UNPAID -> unpaidDays++
              null -> {}
            }
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: "${activeGlobalPatternShift.name} (Off)",
                statusLabel =
                  LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason)
                    ?: reason?.shortLabel
                    ?: if (holiday != null) "Libur / Tgl Merah" else "OFF",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = countedManualOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          } else {
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: "${activeGlobalPatternShift.name} (Off)",
                statusLabel = if (holiday != null) "Libur / Tgl Merah" else "OFF",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = countedManualOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          }
        }
      }

      val workdayTot = mergedBreakdown[OtCategory.WORKDAY]
      val restTot = mergedBreakdown[OtCategory.REST_DAY]
      val holidayTot = mergedBreakdown[OtCategory.PUBLIC_HOLIDAY]
      val specialTot = mergedBreakdown[OtCategory.COMPANY_SPECIAL]

      normalWorkDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.WORKDAY }.keys +
          computedManualOts
            .filter { it.countedInPay && it.category == OtCategory.WORKDAY }
            .map { it.entity.workDateIso })
          .distinct()
          .size
      holidayWorkDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.PUBLIC_HOLIDAY }.keys +
          computedManualOts
            .filter { it.countedInPay && it.category == OtCategory.PUBLIC_HOLIDAY }
            .map { it.entity.workDateIso })
          .distinct()
          .size
      offOvertimeDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.REST_DAY }.keys +
          computedManualOts
            .filter {
              it.countedInPay &&
                (it.category == OtCategory.REST_DAY || it.category == OtCategory.COMPANY_SPECIAL)
            }
            .map { it.entity.workDateIso })
          .distinct()
          .size

      normalOvertimeMinutesAccum = workdayTot?.totalMinutes ?: 0
      holidayWorkMinutesAccum = holidayTot?.totalMinutes ?: 0
      offOvertimeMinutes = (restTot?.totalMinutes ?: 0) + (specialTot?.totalMinutes ?: 0)
      totalOvertimeMinutesAccum =
        normalOvertimeMinutesAccum + holidayWorkMinutesAccum + offOvertimeMinutes

      normalOvertimePayAccum = (workdayTot?.totalPay ?: 0L).toDouble()
      holidayOvertimePayAccum = (holidayTot?.totalPay ?: 0L).toDouble()
      offOvertimePayAccum = ((restTot?.totalPay ?: 0L) + (specialTot?.totalPay ?: 0L)).toDouble()
    } else if (settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2) {
      // --- POLA SHIFT 6-2: TANPA OT OTOMATIS; KEHADIRAN & OT DIHITUNG HANYA BILA SUDAH KONFIRMASI HADIR ---
      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val inHorizon = settings.isShiftScheduleConfigured && date >= settings.rotationStartDate && date <= horizonEndDate
        val override = overrideMap[iso]
        val pattern = OtCalculator.calculatePatternShift(settings, date)
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(pattern, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val shiftLabelShort = customShift?.name ?: effectiveShift.shortLabel
        val shiftTimeRange =
          customShift?.formattedTimeRange()
            ?: OtCalculator.formattedShift62TimeRange(effectiveShift, settings)

        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]
        val dayManualOts = manualByWorkDate[iso].orEmpty()
        val countedDayOts = dayManualOts.filter { it.countedInPay }
        val dayOtMinutes = countedDayOts.sumOf { it.entity.netMinutes }
        val dayOtCategoryText =
          dayManualOts.map { it.category.shortLabel }.distinct().joinToString(", ")
        val dayOtFormulaText = dayManualOts.joinToString("; ") { it.formulaDetail }

        val noteParts =
          listOfNotNull(
            override?.note?.takeIf { it.isNotBlank() },
            holiday?.name,
            dayManualOts.mapNotNull { it.entity.reason.takeIf(String::isNotBlank) }
              .distinct()
              .takeIf { it.isNotEmpty() }
              ?.joinToString(", "),
          )
        val rowNote = noteParts.joinToString(" • ")

        if (inHorizon) {
          if (isWorkShift) {
            scheduledWorkDays++
            when {
              attendance == null -> {
                unconfirmedWorkDays++
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = "Belum Konfirmasi",
                    timeDetail = shiftTimeRange,
                    regularHours = 0.0,
                    overtimeHours = 0.0,
                    note = rowNote,
                  )
                )
              }
              attendance.attended -> {
                presentDays++
                if (customShift != null) {
                  customShiftDays++
                } else {
                  when (effectiveShift) {
                    ShiftType.PAGI -> pagiDays++
                    ShiftType.SORE -> soreDays++
                    ShiftType.MALAM -> malamDays++
                    ShiftType.OFF -> scheduledOffDays++
                  }
                }
                if (effectiveShift == ShiftType.SORE || effectiveShift == ShiftType.MALAM) {
                  shiftPremiumDays++
                }
                val regHrs =
                  if (customShift != null) {
                    customShift.regularHours.coerceAtLeast(0.0)
                  } else {
                    OtCalculator.regularShiftDurationHoursFor62(effectiveShift, settings)
                  }
                regularMinutesAccum += (regHrs * 60.0).roundToInt()
                workedMinutesAccum += (regHrs * 60.0).roundToInt()

                val statusLabel =
                  when {
                    dayManualOts.isNotEmpty() && holiday != null -> "Hadir • Tgl Merah + OT"
                    dayManualOts.isNotEmpty() -> "Hadir + OT (${dayManualOts.size})"
                    holiday != null -> "Hadir (Tgl Merah)"
                    else -> "Hadir"
                  }
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = statusLabel,
                    timeDetail = shiftTimeRange,
                    regularHours = regHrs,
                    overtimeHours = dayOtMinutes / 60.0,
                    note = rowNote,
                    otCategoryLabel = dayOtCategoryText,
                    otFormula = dayOtFormulaText,
                  )
                )
              }
              else -> {
                val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason) ?: AbsenceReason.CUTI
                when (reason) {
                  AbsenceReason.CUTI -> {
                    cutiDays++
                    if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                      specialLeaveDays++
                    } else {
                      annualLeaveDays++
                    }
                  }
                  AbsenceReason.SAKIT -> sakitDays++
                  AbsenceReason.UNPAID -> unpaidDays++
                }
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason) ?: reason.shortLabel,
                    timeDetail = "-",
                    regularHours = 0.0,
                    overtimeHours = 0.0,
                    note = rowNote,
                  )
                )
              }
            }
          } else {
            scheduledOffDays++
            when {
              attendance?.attended == true -> {
                presentDays++
                val offTimeText =
                  if (dayManualOts.isNotEmpty()) {
                    dayManualOts.joinToString("; ") { OtCalculator.formatManualOtTimeSummary(it.entity) }
                  } else "Hadir di Hari OFF"
                val statusLabel =
                  when {
                    dayManualOts.isNotEmpty() -> "Hadir OFF + OT (${dayManualOts.size})"
                    holiday != null -> "Hadir (Tgl Merah)"
                    else -> "Hadir (Hari OFF)"
                  }
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = customShift?.name ?: "Off",
                    statusLabel = statusLabel,
                    timeDetail = offTimeText,
                    regularHours = 0.0,
                    overtimeHours = dayOtMinutes / 60.0,
                    note = rowNote,
                    otCategoryLabel = dayOtCategoryText,
                    otFormula = dayOtFormulaText,
                  )
                )
              }
              attendance != null && !attendance.attended -> {
                val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason)
                when (reason) {
                  AbsenceReason.CUTI -> {
                    cutiDays++
                    if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                      specialLeaveDays++
                    } else {
                      annualLeaveDays++
                    }
                  }
                  AbsenceReason.SAKIT -> sakitDays++
                  AbsenceReason.UNPAID -> unpaidDays++
                  null -> {}
                }
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = customShift?.name ?: "Off",
                    statusLabel =
                      LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason)
                        ?: reason?.shortLabel
                        ?: if (holiday != null) "Libur / Tgl Merah" else "OFF",
                    timeDetail = "-",
                    regularHours = 0.0,
                    overtimeHours = 0.0,
                    note = rowNote,
                  )
                )
              }
              else -> {
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = customShift?.name ?: "Off",
                    statusLabel = if (holiday != null) "Libur / Tgl Merah" else "OFF",
                    timeDetail = "-",
                    regularHours = 0.0,
                    overtimeHours = 0.0,
                    note = rowNote,
                  )
                )
              }
            }
          }
        }
      }

      // Seluruh angka OT Shift 6-2 diambil tunggal dari manualCategoryBreakdown (tidak ada duplikasi)
      val workdayTot = manualCategoryBreakdown[OtCategory.WORKDAY]
      val restTot = manualCategoryBreakdown[OtCategory.REST_DAY]
      val holidayTot = manualCategoryBreakdown[OtCategory.PUBLIC_HOLIDAY]
      val specialTot = manualCategoryBreakdown[OtCategory.COMPANY_SPECIAL]

      normalWorkDays =
        computedManualOts
          .filter { it.countedInPay && it.category == OtCategory.WORKDAY }
          .map { it.entity.workDateIso }
          .distinct()
          .size
      holidayWorkDays =
        computedManualOts
          .filter { it.countedInPay && it.category == OtCategory.PUBLIC_HOLIDAY }
          .map { it.entity.workDateIso }
          .distinct()
          .size
      offOvertimeDays =
        computedManualOts
          .filter {
            it.countedInPay &&
              (it.category == OtCategory.REST_DAY || it.category == OtCategory.COMPANY_SPECIAL)
          }
          .map { it.entity.workDateIso }
          .distinct()
          .size

      normalOvertimeMinutesAccum = workdayTot?.totalMinutes ?: 0
      holidayWorkMinutesAccum = holidayTot?.totalMinutes ?: 0
      offOvertimeMinutes = (restTot?.totalMinutes ?: 0) + (specialTot?.totalMinutes ?: 0)
      totalOvertimeMinutesAccum = computedManualOts.filter { it.countedInPay }.sumOf { it.entity.netMinutes }

      normalOvertimePayAccum = (workdayTot?.totalPay ?: 0L).toDouble()
      holidayOvertimePayAccum = (holidayTot?.totalPay ?: 0L).toDouble()
      offOvertimePayAccum = ((restTot?.totalPay ?: 0L) + (specialTot?.totalPay ?: 0L)).toDouble()
    } else if (settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2) {
      // --- POLA SHIFT 5-2 (STEADY-DAY 08:00-17:00): EXCESS JAM KERJA, HARI OFF & TANGGAL MERAH OTOMATIS LEMBUR ---
      val autoBucketHours = mutableMapOf<Pair<String, OtCategory>, Double>()
      val autoOtMinutesByDate = mutableMapOf<String, Int>()
      val autoOtCategoryByDate = mutableMapOf<String, OtCategory>()
      val autoOtFormulaByDate = mutableMapOf<String, String>()
      val autoCategoryCounts = mutableMapOf<OtCategory, Int>()
      val autoCategoryMinutes = mutableMapOf<OtCategory, Int>()
      val autoCategoryPay = mutableMapOf<OtCategory, Long>()

      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val inHorizon = settings.isShiftScheduleConfigured && date >= settings.rotationStartDate && date <= horizonEndDate
        if (!inHorizon) continue
        val override = overrideMap[iso]
        val pattern = OtCalculator.calculatePatternShift(settings, date)
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(pattern, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]

        if (attendance?.attended == true) {
          if (holiday != null || !isWorkShift) {
            val sMin = attendance.startTimeMinutes ?: settings.shift52WorkStartMinutes
            val eMin = attendance.endTimeMinutes ?: settings.shift52WorkEndMinutes
            val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
            val rawMin = if (eMin > sMin) eMin - sMin else (eMin + 24 * 60) - sMin
            val netMin = (rawMin - bMin).coerceAtLeast(0)
            if (netMin > 0) {
              val cat = if (holiday != null) OtCategory.PUBLIC_HOLIDAY else OtCategory.REST_DAY
              val hrs = netMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = netMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${cat.shortLabel} (Otomatis): ${formatDurationMinutes(netMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + netMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          } else if (customShift == null) {
            val sMin = attendance.startTimeMinutes ?: settings.shift52WorkStartMinutes
            val eMin = attendance.endTimeMinutes ?: settings.shift52WorkEndMinutes
            val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
            val rawMin = if (eMin > sMin) eMin - sMin else (eMin + 24 * 60) - sMin
            val netMin = (rawMin - bMin).coerceAtLeast(0)
            val excessMin = (netMin - 8 * 60).coerceAtLeast(0)
            if (excessMin > 0) {
              val cat = OtCategory.WORKDAY
              val hrs = excessMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = excessMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "Kelebihan Jam Kerja: ${formatDurationMinutes(excessMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + excessMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          } else {
            val otMin = (customShift.overtimeHours.coerceAtLeast(0.0) * 60.0).roundToInt()
            if (otMin > 0) {
              val cat = OtCategory.WORKDAY
              val hrs = otMin / 60.0
              val (pts, seg) = OtCalculator.cumulativePoints(hrs, cat, settings.otPolicy)
              val pay = (pts * hourlyWage).roundToLong()
              autoBucketHours[iso to cat] = hrs
              autoOtMinutesByDate[iso] = otMin
              autoOtCategoryByDate[iso] = cat
              autoOtFormulaByDate[iso] = "${customShift.name}: ${formatDurationMinutes(otMin)} [$seg]"
              autoCategoryCounts[cat] = (autoCategoryCounts[cat] ?: 0) + 1
              autoCategoryMinutes[cat] = (autoCategoryMinutes[cat] ?: 0) + otMin
              autoCategoryPay[cat] = (autoCategoryPay[cat] ?: 0L) + pay
            }
          }
        }
      }

      // Hitung OT Manual dengan melanjutkan bucket jam progresif dari OT Otomatis di tanggal yang sama
      computedManualOts =
        OtCalculator.computeManualOtBreakdown(
          entries = countedPeriodManualOts,
          hourlyWage = hourlyWage,
          policy = settings.otPolicy,
          initialBucketHours = autoBucketHours,
        )
      manualByWorkDate = computedManualOts.groupBy { it.entity.workDateIso }
      val pureManualBreakdown = OtCalculator.aggregateCategoryTotals(computedManualOts)
      dailyOtSummaries = OtCalculator.aggregateDailyOtSummaries(computedManualOts)

      // Gabungkan auto OT + manual OT ke category breakdown terpadu
      val mergedBreakdown = linkedMapOf<OtCategory, com.example.data.model.OtCategoryTotal>()
      for (category in OtCategory.entries) {
        val autoCnt = autoCategoryCounts[category] ?: 0
        val autoMin = autoCategoryMinutes[category] ?: 0
        val autoPay = autoCategoryPay[category] ?: 0L
        val man = pureManualBreakdown[category]
        val totCnt = autoCnt + (man?.entryCount ?: 0)
        val totMin = autoMin + (man?.totalMinutes ?: 0)
        val totPay = autoPay + (man?.totalPay ?: 0L)
        if (totMin > 0 || totCnt > 0) {
          mergedBreakdown[category] =
            com.example.data.model.OtCategoryTotal(
              category = category,
              entryCount = totCnt,
              totalMinutes = totMin,
              totalPay = totPay,
            )
        }
      }
      manualCategoryBreakdown = mergedBreakdown

      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val inHorizon = settings.isShiftScheduleConfigured && date >= settings.rotationStartDate && date <= horizonEndDate
        if (!inHorizon) continue

        val override = overrideMap[iso]
        val pattern = OtCalculator.calculatePatternShift(settings, date)
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(pattern, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]
        val dayManualOts = manualByWorkDate[iso].orEmpty()
        val countedManualOtMin = dayManualOts.filter { it.countedInPay }.sumOf { it.entity.netMinutes }
        val dayAutoOtMin = autoOtMinutesByDate[iso] ?: 0
        val totalDayOtMin = dayAutoOtMin + countedManualOtMin

        val categoryParts =
          (listOfNotNull(autoOtCategoryByDate[iso]?.shortLabel) +
            dayManualOts.map { it.category.shortLabel }).distinct()
        val formulaParts =
          listOfNotNull(autoOtFormulaByDate[iso]) + dayManualOts.map { it.formulaDetail }
        val dayOtCategoryText = categoryParts.joinToString(", ")
        val dayOtFormulaText = formulaParts.joinToString("; ")

        val noteParts =
          listOfNotNull(
            override?.note?.takeIf { it.isNotBlank() },
            holiday?.name,
            dayManualOts.mapNotNull { it.entity.reason.takeIf(String::isNotBlank) }
              .distinct()
              .takeIf { it.isNotEmpty() }
              ?.joinToString(", "),
          )
        val rowNote = noteParts.joinToString(" • ")
        val shiftLabelShort = customShift?.name ?: effectiveShift.shortLabel
        val shiftTimeRange =
          customShift?.formattedTimeRange() ?: OtCalculator.formattedShift52TimeRange(effectiveShift, settings)

        if (isWorkShift) {
          if (holiday == null) {
            scheduledWorkDays++
          } else {
            scheduledOffDays++
          }
          when {
            attendance == null -> {
              if (holiday == null) {
                unconfirmedWorkDays++
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = "Belum Konfirmasi",
                    timeDetail = shiftTimeRange,
                    regularHours = 0.0,
                    overtimeHours = 0.0,
                    note = rowNote,
                  )
                )
              } else {
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = "Libur / Tgl Merah",
                    timeDetail = "-",
                    regularHours = 0.0,
                    overtimeHours = 0.0,
                    note = rowNote,
                  )
                )
              }
            }
            attendance.attended -> {
              presentDays++
              if (customShift != null) {
                customShiftDays++
              } else {
                when (effectiveShift) {
                  ShiftType.PAGI -> pagiDays++
                  ShiftType.SORE -> soreDays++
                  ShiftType.MALAM -> malamDays++
                  ShiftType.OFF -> scheduledOffDays++
                }
              }
              if (effectiveShift == ShiftType.SORE || effectiveShift == ShiftType.MALAM) {
                shiftPremiumDays++
              }

              if (holiday != null) {
                val sMin = attendance.startTimeMinutes ?: settings.shift52WorkStartMinutes
                val eMin = attendance.endTimeMinutes ?: settings.shift52WorkEndMinutes
                val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
                val crossDaySuffix = if (eMin <= sMin) " (+1h)" else ""
                val timeText =
                  "${formatMinutesAsClock(sMin)}–${formatMinutesAsClock(eMin)}$crossDaySuffix (Ist. ${bMin}m)"
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = customShift?.name ?: "Lembur Tgl Merah",
                    statusLabel = "Overtime Tgl Merah",
                    timeDetail = timeText,
                    regularHours = 0.0,
                    overtimeHours = totalDayOtMin / 60.0,
                    note = rowNote,
                    otCategoryLabel = dayOtCategoryText,
                    otFormula = dayOtFormulaText,
                  )
                )
              } else {
                val regMin =
                  if (customShift != null) {
                    (customShift.regularHours.coerceAtLeast(0.0) * 60.0).roundToInt()
                  } else {
                    val sMin = attendance.startTimeMinutes ?: settings.shift52WorkStartMinutes
                    val eMin = attendance.endTimeMinutes ?: settings.shift52WorkEndMinutes
                    val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
                    val rawMin = if (eMin > sMin) eMin - sMin else (eMin + 24 * 60) - sMin
                    min((rawMin - bMin).coerceAtLeast(0), 8 * 60)
                  }
                regularMinutesAccum += regMin
                workedMinutesAccum += regMin

                val actualRangeText =
                  if (attendance.startTimeMinutes != null && attendance.endTimeMinutes != null) {
                    val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
                    val cross = if (attendance.endTimeMinutes <= attendance.startTimeMinutes) " (+1h)" else ""
                    "${formatMinutesAsClock(attendance.startTimeMinutes)}–${formatMinutesAsClock(attendance.endTimeMinutes)}$cross (Ist. ${bMin}m)"
                  } else {
                    shiftTimeRange
                  }
                val statusLabel =
                  when {
                    dayAutoOtMin > 0 && dayManualOts.isNotEmpty() -> "Hadir + OT Auto & Manual"
                    dayAutoOtMin > 0 -> "Hadir + OT Otomatis"
                    dayManualOts.isNotEmpty() -> "Hadir + OT (${dayManualOts.size})"
                    else -> "Hadir"
                  }
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = statusLabel,
                    timeDetail = actualRangeText,
                    regularHours = regMin / 60.0,
                    overtimeHours = totalDayOtMin / 60.0,
                    note = rowNote,
                    otCategoryLabel = dayOtCategoryText,
                    otFormula = dayOtFormulaText,
                  )
                )
              }
            }
            else -> {
              val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason) ?: AbsenceReason.CUTI
              when (reason) {
                AbsenceReason.CUTI -> {
                  cutiDays++
                  if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                    specialLeaveDays++
                  } else {
                    annualLeaveDays++
                  }
                }
                AbsenceReason.SAKIT -> sakitDays++
                AbsenceReason.UNPAID -> unpaidDays++
              }
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason) ?: reason.shortLabel,
                  timeDetail = "-",
                  regularHours = 0.0,
                  overtimeHours = 0.0,
                  note = rowNote,
                )
              )
            }
          }
        } else {
          scheduledOffDays++
          if (attendance?.attended == true) {
            presentDays++
            val sMin = attendance.startTimeMinutes ?: settings.shift52WorkStartMinutes
            val eMin = attendance.endTimeMinutes ?: settings.shift52WorkEndMinutes
            val bMin = (attendance.breakMinutes ?: settings.shift52WorkBreakMinutes).coerceAtLeast(0)
            val crossDaySuffix = if (eMin <= sMin) " (+1h)" else ""
            val timeText =
              "${formatMinutesAsClock(sMin)}–${formatMinutesAsClock(eMin)}$crossDaySuffix (Ist. ${bMin}m)"
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: if (holiday != null) "Lembur Tgl Merah" else "Lembur Hari Off",
                statusLabel = if (holiday != null) "Overtime Tgl Merah" else "Overtime Off",
                timeDetail = timeText,
                regularHours = 0.0,
                overtimeHours = totalDayOtMin / 60.0,
                note = rowNote,
                otCategoryLabel = dayOtCategoryText,
                otFormula = dayOtFormulaText,
              )
            )
          } else if (attendance != null && !attendance.attended) {
            val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason)
            when (reason) {
              AbsenceReason.CUTI -> {
                cutiDays++
                if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                  specialLeaveDays++
                } else {
                  annualLeaveDays++
                }
              }
              AbsenceReason.SAKIT -> sakitDays++
              AbsenceReason.UNPAID -> unpaidDays++
              null -> {}
            }
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: "Off",
                statusLabel =
                  LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason)
                    ?: reason?.shortLabel
                    ?: if (holiday != null) "Libur / Tgl Merah" else "OFF",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = 0.0,
                note = rowNote,
              )
            )
          } else {
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = customShift?.name ?: "Off",
                statusLabel = if (holiday != null) "Libur / Tgl Merah" else "OFF",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = 0.0,
                note = rowNote,
              )
            )
          }
        }
      }

      val workdayTot = mergedBreakdown[OtCategory.WORKDAY]
      val restTot = mergedBreakdown[OtCategory.REST_DAY]
      val holidayTot = mergedBreakdown[OtCategory.PUBLIC_HOLIDAY]
      val specialTot = mergedBreakdown[OtCategory.COMPANY_SPECIAL]

      normalWorkDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.WORKDAY }.keys +
          computedManualOts
            .filter { it.countedInPay && it.category == OtCategory.WORKDAY }
            .map { it.entity.workDateIso })
          .distinct()
          .size
      holidayWorkDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.PUBLIC_HOLIDAY }.keys +
          computedManualOts
            .filter { it.countedInPay && it.category == OtCategory.PUBLIC_HOLIDAY }
            .map { it.entity.workDateIso })
          .distinct()
          .size
      offOvertimeDays =
        (autoOtCategoryByDate.filterValues { it == OtCategory.REST_DAY }.keys +
          computedManualOts
            .filter {
              it.countedInPay &&
                (it.category == OtCategory.REST_DAY || it.category == OtCategory.COMPANY_SPECIAL)
            }
            .map { it.entity.workDateIso })
          .distinct()
          .size

      normalOvertimeMinutesAccum = workdayTot?.totalMinutes ?: 0
      holidayWorkMinutesAccum = holidayTot?.totalMinutes ?: 0
      offOvertimeMinutes = (restTot?.totalMinutes ?: 0) + (specialTot?.totalMinutes ?: 0)
      totalOvertimeMinutesAccum =
        normalOvertimeMinutesAccum + holidayWorkMinutesAccum + offOvertimeMinutes

      normalOvertimePayAccum = (workdayTot?.totalPay ?: 0L).toDouble()
      holidayOvertimePayAccum = (holidayTot?.totalPay ?: 0L).toDouble()
      offOvertimePayAccum = ((restTot?.totalPay ?: 0L) + (specialTot?.totalPay ?: 0L)).toDouble()
    } else {
      // --- POLA SHIFT 4-2 (PERTAHANKAN 100% FUNGSI LAMA + OPSIONAL OT MANUAL) ---
      for (offset in 0 until totalPeriodDays) {
        val date = periodStart.plusDays(offset)
        val iso = date.toIsoString()
        val inHorizon = settings.isShiftScheduleConfigured && date >= settings.rotationStartDate && date <= horizonEndDate
        val override = overrideMap[iso]
        val pattern = OtCalculator.calculatePatternShift(settings, date)
        val (effectiveShift, customShift) =
          OtCalculator.resolveEffectiveShift(pattern, override, customShiftMap)
        val isWorkShift = customShift?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        val shiftLabelShort = customShift?.name ?: effectiveShift.shortLabel
        val shiftTimeRange =
          customShift?.formattedTimeRange()
            ?: OtCalculator.formattedShift42TimeRange(effectiveShift, settings)

        val attendance = attendanceMap[iso]
        val holiday = holidayMap[iso]
        val isHoliday = holiday != null
        val dayManualOts = manualByWorkDate[iso].orEmpty()
        val countedManualOtMin = dayManualOts.filter { it.countedInPay }.sumOf { it.entity.netMinutes }

        val noteParts =
          listOfNotNull(
            override?.note?.takeIf { it.isNotBlank() },
            holiday?.name,
          )
        val rowNote = noteParts.joinToString(" • ")

        if (inHorizon && isWorkShift) {
          scheduledWorkDays++
          when {
            attendance == null -> {
              unconfirmedWorkDays++
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = "Belum Konfirmasi",
                  timeDetail = shiftTimeRange,
                  regularHours = 0.0,
                  overtimeHours = countedManualOtMin / 60.0,
                  note = rowNote,
                )
              )
            }
            attendance.attended -> {
              presentDays++
              if (customShift != null) {
                customShiftDays++
              } else {
                when (effectiveShift) {
                  ShiftType.PAGI -> pagiDays++
                  ShiftType.SORE -> soreDays++
                  ShiftType.MALAM -> malamDays++
                  ShiftType.OFF -> scheduledOffDays++
                }
              }
              if (effectiveShift == ShiftType.SORE || effectiveShift == ShiftType.MALAM) {
                shiftPremiumDays++
              }

              if (customShift != null) {
                val regHrs = customShift.regularHours.coerceAtLeast(0.0)
                val otHrs = customShift.overtimeHours.coerceAtLeast(0.0)
                val totalHrs = regHrs + otHrs
                val rule = OvertimeRuleType.fromNameOrDefault(customShift.overtimeRule)

                regularMinutesAccum += (regHrs * 60.0).roundToInt()
                workedMinutesAccum += (totalHrs * 60.0).roundToInt()
                totalOvertimeMinutesAccum += (otHrs * 60.0).roundToInt()

                val otPay =
                  when {
                    rule == OvertimeRuleType.NONE || (otHrs <= 0.0 && !isHoliday) -> 0.0
                    isHoliday || rule == OvertimeRuleType.REST_OR_HOLIDAY_KEMNAKER ->
                      calculateKemnakerRestDayMultiplier(totalHrs) * hourlyWage
                    else -> calculateKemnakerWorkdayMultiplier(otHrs) * hourlyWage
                  }

                if (isHoliday || rule == OvertimeRuleType.REST_OR_HOLIDAY_KEMNAKER) {
                  if (isHoliday) holidayWorkDays++ else normalWorkDays++
                  holidayWorkMinutesAccum += (totalHrs * 60.0).roundToInt()
                  holidayOvertimePayAccum += otPay
                } else {
                  normalWorkDays++
                  normalOvertimeMinutesAccum += (otHrs * 60.0).roundToInt()
                  normalOvertimePayAccum += otPay
                }

                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = shiftLabelShort,
                    statusLabel = if (isHoliday) "Hadir (Tgl Merah)" else "Hadir",
                    timeDetail = shiftTimeRange,
                    regularHours = regHrs,
                    overtimeHours = otHrs + (countedManualOtMin / 60.0),
                    note = rowNote,
                  )
                )
              } else {
                val rawMin = OtCalculator.rawShiftDurationMinutesFor42(effectiveShift, settings)
                val regMin = min(rawMin, 8 * 60)
                val otMin = (rawMin - 8 * 60).coerceAtLeast(0)
                regularMinutesAccum += regMin
                workedMinutesAccum += regMin + otMin
                totalOvertimeMinutesAccum += otMin
                if (isHoliday) {
                  holidayWorkDays++
                  holidayWorkMinutesAccum += rawMin
                  val (pts, _) =
                    OtCalculator.cumulativePoints(rawMin / 60.0, OtCategory.PUBLIC_HOLIDAY, settings.otPolicy)
                  holidayOvertimePayAccum += pts * hourlyWage
                } else {
                  if (otMin > 0) {
                    normalWorkDays++
                    normalOvertimeMinutesAccum += otMin
                    val (pts, _) =
                      OtCalculator.cumulativePoints(otMin / 60.0, OtCategory.WORKDAY, settings.otPolicy)
                    normalOvertimePayAccum += pts * hourlyWage
                  }
                }
                dailyRows.add(
                  DailyReportRow(
                    date = date,
                    shiftLabel = effectiveShift.shortLabel,
                    statusLabel = if (isHoliday) "Hadir (Tgl Merah)" else "Hadir",
                    timeDetail = shiftTimeRange,
                    regularHours = regMin / 60.0,
                    overtimeHours = (otMin + countedManualOtMin) / 60.0,
                    note = rowNote,
                  )
                )
              }
            }
            else -> {
              val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason) ?: AbsenceReason.CUTI
              when (reason) {
                AbsenceReason.CUTI -> {
                  cutiDays++
                  if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                    specialLeaveDays++
                  } else {
                    annualLeaveDays++
                  }
                }
                AbsenceReason.SAKIT -> sakitDays++
                AbsenceReason.UNPAID -> unpaidDays++
              }
              dailyRows.add(
                DailyReportRow(
                  date = date,
                  shiftLabel = shiftLabelShort,
                  statusLabel = LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason) ?: reason.shortLabel,
                  timeDetail = "-",
                  regularHours = 0.0,
                  overtimeHours = countedManualOtMin / 60.0,
                  note = rowNote,
                )
              )
            }
          }
        } else if (inHorizon && !isWorkShift && attendance?.attended == true) {
          // Hadir di Hari Off -> otomatis Overtime Hari Off (tarif hari istirahat Kemnaker)
          scheduledOffDays++
          offOvertimeDays++
          presentDays++
          val startMin = attendance.startTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_START_MINUTES
          val endMin = attendance.endTimeMinutes ?: DayScheduleInfo.DEFAULT_OFF_END_MINUTES
          val breakMin = (attendance.breakMinutes ?: DayScheduleInfo.DEFAULT_OFF_BREAK_MINUTES).coerceAtLeast(0)
          val rawMin = if (endMin > startMin) endMin - startMin else (endMin + 24 * 60) - startMin
          val netMin = (rawMin - breakMin).coerceAtLeast(0)
          offOvertimeMinutes += netMin
          offOvertimePayAccum += calculateKemnakerRestDayMultiplier(netMin / 60.0) * hourlyWage

          val crossDaySuffix = if (endMin <= startMin) " (+1h)" else ""
          val timeText =
            "${formatMinutesAsClock(startMin)}–${formatMinutesAsClock(endMin)}$crossDaySuffix (Ist. ${breakMin}m)"
          dailyRows.add(
            DailyReportRow(
              date = date,
              shiftLabel = customShift?.name ?: "Lembur Hari Off",
              statusLabel = "Overtime Off",
              timeDetail = timeText,
              regularHours = 0.0,
              overtimeHours = (netMin + countedManualOtMin) / 60.0,
              note = rowNote,
            )
          )
        } else if (attendance != null && !attendance.attended) {
          if (inHorizon && !isWorkShift) scheduledOffDays++
          val reason = AbsenceReason.fromNameOrNull(attendance.absenceReason)
          when (reason) {
            AbsenceReason.CUTI -> {
              cutiDays++
              if (LeaveReasonCodec.isSpecialLeave(attendance.absenceReason)) {
                specialLeaveDays++
              } else {
                annualLeaveDays++
              }
            }
            AbsenceReason.SAKIT -> sakitDays++
            AbsenceReason.UNPAID -> unpaidDays++
            null -> {}
          }
          if (inHorizon) {
            dailyRows.add(
              DailyReportRow(
                date = date,
                shiftLabel = shiftLabelShort,
                statusLabel =
                  LeaveReasonCodec.shortDisplayLabel(attendance.absenceReason)
                    ?: reason?.shortLabel
                    ?: "Tidak Hadir",
                timeDetail = "-",
                regularHours = 0.0,
                overtimeHours = countedManualOtMin / 60.0,
                note = rowNote,
              )
            )
          }
        } else if (inHorizon) {
          scheduledOffDays++
          dailyRows.add(
            DailyReportRow(
              date = date,
              shiftLabel = customShift?.name ?: "Off",
              statusLabel = "Libur",
              timeDetail = "-",
              regularHours = 0.0,
              overtimeHours = countedManualOtMin / 60.0,
              note = rowNote,
            )
          )
        }
      }

      // Tambahkan manual OT jika user di Shift 4-2 juga mencatat OT manual
      if (computedManualOts.isNotEmpty()) {
        val wdTot = manualCategoryBreakdown[OtCategory.WORKDAY]
        val holTot = manualCategoryBreakdown[OtCategory.PUBLIC_HOLIDAY]
        val restTot = manualCategoryBreakdown[OtCategory.REST_DAY]
        val specTot = manualCategoryBreakdown[OtCategory.COMPANY_SPECIAL]
        normalOvertimeMinutesAccum += wdTot?.totalMinutes ?: 0
        holidayWorkMinutesAccum += holTot?.totalMinutes ?: 0
        val extraOffMins = (restTot?.totalMinutes ?: 0) + (specTot?.totalMinutes ?: 0)
        offOvertimeMinutes += extraOffMins
        totalOvertimeMinutesAccum += (wdTot?.totalMinutes ?: 0) + (holTot?.totalMinutes ?: 0)
        normalOvertimePayAccum += (wdTot?.totalPay ?: 0L).toDouble()
        holidayOvertimePayAccum += (holTot?.totalPay ?: 0L).toDouble()
        offOvertimePayAccum += ((restTot?.totalPay ?: 0L) + (specTot?.totalPay ?: 0L)).toDouble()
      }
    }

    // Dynamic allowances breakdown
    val allowanceBreakdown =
      allowancesList.map { entity ->
        val type = AllowancePaymentType.fromNameOrDefault(entity.paymentType)
        val total =
          when (type) {
            AllowancePaymentType.MONTHLY_FIXED -> entity.amount
            AllowancePaymentType.PER_ATTENDANCE_DAY -> entity.amount * presentDays
            AllowancePaymentType.SHIFT_PREMIUM -> entity.amount * shiftPremiumDays
          }
        AllowanceItemBreakdown(
          name = entity.name,
          paymentType = type,
          unitAmount = entity.amount,
          totalAmount = total,
        )
      }
    val attendanceAllowanceTotal =
      allowanceBreakdown
        .filter { it.paymentType != AllowancePaymentType.MONTHLY_FIXED }
        .sumOf { it.totalAmount }
    val totalAllowance = fixedMonthlyTotal + attendanceAllowanceTotal

    val regularHours = (regularMinutesAccum / 60.0).roundToInt()
    val normalOvertimeHours = (normalOvertimeMinutesAccum / 60.0).roundToInt()
    val holidayOvertimeHours = (holidayWorkMinutesAccum / 60.0).roundToInt()
    val totalOvertimeMinutes =
      if (settings.useCustomShiftMode ||
        activeGlobalPatternShift != null ||
        settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 ||
        settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2
      ) {
        totalOvertimeMinutesAccum
      } else {
        totalOvertimeMinutesAccum + offOvertimeMinutes
      }
    val totalWorkedMinutes =
      if (settings.useCustomShiftMode ||
        activeGlobalPatternShift != null ||
        settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 ||
        settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2
      ) {
        regularMinutesAccum + totalOvertimeMinutes
      } else {
        workedMinutesAccum + offOvertimeMinutes
      }

    val normalOvertimePay = normalOvertimePayAccum.roundToLong()
    val holidayOvertimePay = holidayOvertimePayAccum.roundToLong()
    val offOvertimePay = offOvertimePayAccum.roundToLong()
    val totalOvertimePay = normalOvertimePay + holidayOvertimePay + offOvertimePay

    // Potongan Unpaid Leave (proporsional 21 hari kerja/bulan)
    val fixedBaseForDeduction = (settings.basicSalary + fixedMonthlyTotal).toDouble()
    val unpaidDeduction = (unpaidDays * (fixedBaseForDeduction / 21.0)).roundToLong()

    val grossPay =
      (settings.basicSalary + totalAllowance + totalOvertimePay - unpaidDeduction).coerceAtLeast(0L)

    // BPJS & PPh 21 Deductions (Employee Share)
    val bpjsBase = settings.basicSalary + fixedMonthlyTotal
    val bpjsKesehatan =
      if (settings.enableBpjsKesehatan) {
        (min(bpjsBase, BPJS_KESEHATAN_CAP) * 0.01).roundToLong()
      } else 0L
    val bpjsJht =
      if (settings.enableBpjsJht) {
        (bpjsBase * 0.02).roundToLong()
      } else 0L
    val bpjsJp =
      if (settings.enableBpjsJp) {
        (min(bpjsBase, BPJS_JP_CAP) * 0.01).roundToLong()
      } else 0L
    val pph21 =
      if (settings.enablePph21) {
        calculatePph21TerKategoriA(grossPay)
      } else 0L

    val totalTaxAndBpjs = bpjsKesehatan + bpjsJht + bpjsJp + pph21
    val takeHomePay = (grossPay - totalTaxAndBpjs).coerceAtLeast(0L)

    return MonthlyReportSummary(
      yearMonth = yearMonth,
      periodStartDate = periodStart,
      periodEndDate = periodEnd,
      cutoffDay = settings.payrollCutoffDay,
      isFutureMonth = false,
      totalScheduledWorkDays = scheduledWorkDays,
      confirmedPresentDays = presentDays,
      confirmedPagiDays = pagiDays,
      confirmedSoreDays = soreDays,
      confirmedMalamDays = malamDays,
      scheduledOffDays = scheduledOffDays,
      confirmedCustomShiftDays = customShiftDays,
      confirmedShiftPremiumDays = shiftPremiumDays,
      unconfirmedManualOtCount = unconfirmedManualOtCount,
      confirmedNormalWorkDays = normalWorkDays,
      confirmedHolidayWorkDays = holidayWorkDays,
      confirmedOffOvertimeDays = offOvertimeDays,
      unconfirmedWorkDays = unconfirmedWorkDays,
      regularHours = regularHours,
      normalOvertimeHours = normalOvertimeHours,
      holidayOvertimeHours = holidayOvertimeHours,
      offOvertimeMinutes = offOvertimeMinutes,
      totalOvertimeMinutes = totalOvertimeMinutes,
      totalWorkedMinutes = totalWorkedMinutes,
      cutiDays = cutiDays,
      annualLeaveDays = annualLeaveDays,
      specialLeaveDays = specialLeaveDays,
      sakitDays = sakitDays,
      unpaidDays = unpaidDays,
      basicSalary = settings.basicSalary,
      fixedMonthlyAllowance = fixedMonthlyTotal,
      attendanceAllowanceTotal = attendanceAllowanceTotal,
      totalAllowance = totalAllowance,
      allowanceBreakdown = allowanceBreakdown,
      hourlyWage = hourlyWage,
      normalOvertimePay = normalOvertimePay,
      holidayOvertimePay = holidayOvertimePay,
      offOvertimePay = offOvertimePay,
      totalOvertimePay = totalOvertimePay,
      unpaidDeduction = unpaidDeduction,
      grossPay = grossPay,
      bpjsKesehatanDeduction = bpjsKesehatan,
      bpjsJhtDeduction = bpjsJht,
      bpjsJpDeduction = bpjsJp,
      pph21Deduction = pph21,
      totalTaxAndBpjsDeduction = totalTaxAndBpjs,
      estimatedTakeHomePay = takeHomePay,
      dailyRows = dailyRows,
      shiftPatternSystem = settings.shiftPatternSystem,
      otCategoryBreakdown = manualCategoryBreakdown,
      manualOtItems = computedManualOts,
      dailyOtSummaries = dailyOtSummaries,
      appliedPolicyDescription = policyDescription,
    )
  }

  fun observeScheduleBundle(): Flow<ScheduleDataBundle> =
    combine(
      combine(userSettings, overrides, attendanceLogs, holidays, reminders) {
        settings,
        overrideList,
        attendanceList,
        holidayList,
        reminderList ->
        PartialBundle(settings, overrideList, attendanceList, holidayList, reminderList)
      },
      allowances,
      customShiftTypes,
      manualOtLogs,
      userCustomShiftPatterns,
    ) { partial, allowanceList, customShiftList, manualOtList, customPatternsList ->
      ScheduleDataBundle(
        settings = partial.settings,
        overrideMap = partial.overrideList.associateBy { it.dateIso },
        attendanceMap = partial.attendanceList.associateBy { it.dateIso },
        holidayMap = partial.holidayList.associateBy { it.dateIso },
        holidaysList = partial.holidayList,
        remindersList = partial.reminderList,
        allowancesList = allowanceList,
        customShiftTypesList = customShiftList,
        manualOtLogsList = manualOtList,
        userCustomShiftPatternsList = customPatternsList,
      )
    }
}

private data class PartialBundle(
  val settings: UserSettings,
  val overrideList: List<ShiftOverrideEntity>,
  val attendanceList: List<AttendanceEntity>,
  val holidayList: List<HolidayEntity>,
  val reminderList: List<ReminderEntity>,
)

data class ScheduleDataBundle(
  val settings: UserSettings,
  val overrideMap: Map<String, ShiftOverrideEntity>,
  val attendanceMap: Map<String, AttendanceEntity>,
  val holidayMap: Map<String, HolidayEntity>,
  val holidaysList: List<HolidayEntity>,
  val remindersList: List<ReminderEntity>,
  val allowancesList: List<AllowanceEntity>,
  val customShiftTypesList: List<CustomShiftTypeEntity> = emptyList(),
  val manualOtLogsList: List<ManualOtLogEntity> = emptyList(),
  val userCustomShiftPatternsList: List<UserCustomShiftPattern> = emptyList(),
)
