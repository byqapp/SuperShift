package com.example.domain

import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.ShiftOverrideEntity
import com.example.data.local.UserSettings
import com.example.data.model.DailyOtSummary
import com.example.data.model.DayScheduleInfo
import com.example.data.model.GlobalCustomShiftCycleSlot
import com.example.data.model.GlobalCustomShiftPatternCodec
import com.example.data.model.ManualOtComputedItem
import com.example.data.model.OtApprovalStatus
import com.example.data.model.OtCategory
import com.example.data.model.OtCategoryTotal
import com.example.data.model.OtLegalBasis
import com.example.data.model.OtPolicyConfig
import com.example.data.model.OtValidationResult
import com.example.data.model.OtWageComponentMode
import com.example.data.model.ShiftColorCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftHoursMode
import com.example.data.model.ShiftOverrideCodec
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.UserCustomShiftPattern
import com.example.data.model.WorkTimePattern
import com.example.data.model.effectiveCycleSlots
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.formatRupiah
import com.example.data.model.hasMultiDayCycle
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToLong

data class OtDefaultSuggestion(
  val workDate: ShiftDate,
  val otStartDate: ShiftDate,
  val startTimeMinutes: Int,
  val endDate: ShiftDate,
  val endTimeMinutes: Int,
  val breakMinutes: Int,
  val category: OtCategory,
)

object OtCalculator {
  const val DEFAULT_42_PAGI_START = 7 * 60   // 07:00
  const val DEFAULT_42_PAGI_END = 19 * 60    // 19:00
  const val DEFAULT_42_MALAM_START = 19 * 60 // 19:00
  const val DEFAULT_42_MALAM_END = 7 * 60    // 07:00 (+1 hari)
  const val DEFAULT_62_PAGI_START = 7 * 60   // 07:00
  const val DEFAULT_62_PAGI_END = 15 * 60    // 15:00
  const val DEFAULT_62_SORE_START = 15 * 60  // 15:00
  const val DEFAULT_62_SORE_END = 23 * 60    // 23:00
  const val DEFAULT_62_MALAM_START = 23 * 60 // 23:00
  const val DEFAULT_62_MALAM_END = 7 * 60    // 07:00 (+1 hari)
  const val DEFAULT_52_WORK_START = 8 * 60   // 08:00
  const val DEFAULT_52_WORK_END = 17 * 60    // 17:00
  const val DEFAULT_52_WORK_BREAK = 60       // 60 menit istirahat (8j reguler bersih)

  private val ROTATION_4_2 =
    listOf(
      ShiftType.PAGI,
      ShiftType.PAGI,
      ShiftType.MALAM,
      ShiftType.MALAM,
      ShiftType.OFF,
      ShiftType.OFF,
    )

  private val ROTATION_6_2 =
    listOf(
      ShiftType.PAGI,
      ShiftType.PAGI,
      ShiftType.SORE,
      ShiftType.SORE,
      ShiftType.MALAM,
      ShiftType.MALAM,
      ShiftType.OFF,
      ShiftType.OFF,
    )

  private val EPOCH_BASE = ShiftDate(1970, 1, 1)

  fun toEpochMinutes(date: ShiftDate, minuteOfDay: Int): Long {
    val days = EPOCH_BASE.daysUntil(date).toLong()
    return days * 1440L + minuteOfDay.toLong()
  }

  fun calculatePatternShift(settings: UserSettings, targetDate: ShiftDate): ShiftType {
    val diff = settings.rotationStartDate.daysUntil(targetDate)
    return when (settings.shiftPatternSystem) {
      ShiftPatternSystem.SHIFT_4_2 -> {
        val index = Math.floorMod(diff, ROTATION_4_2.size)
        ROTATION_4_2[index]
      }
      ShiftPatternSystem.SHIFT_6_2 -> {
        val index = Math.floorMod(diff, ROTATION_6_2.size)
        ROTATION_6_2[index]
      }
      ShiftPatternSystem.SHIFT_5_2 -> {
        if (targetDate.dayOfWeekMondayFirst() in 1..5) ShiftType.PAGI else ShiftType.OFF
      }
    }
  }

  fun resolveEffectiveShift(
    patternShift: ShiftType,
    override: ShiftOverrideEntity?,
    customShiftMap: Map<String, CustomShiftTypeEntity>,
  ): Pair<ShiftType, CustomShiftTypeEntity?> {
    val customId = ShiftOverrideCodec.extractCustomId(override?.shiftType)
    val customShift = customId?.let { customShiftMap[it] }
    if (customShift != null) {
      val mappedType =
        when (ShiftColorCategory.fromNameOrDefault(customShift.colorCategory)) {
          ShiftColorCategory.PAGI -> ShiftType.PAGI
          ShiftColorCategory.SORE -> ShiftType.SORE
          ShiftColorCategory.MALAM -> ShiftType.MALAM
          ShiftColorCategory.OFF -> ShiftType.OFF
          ShiftColorCategory.HOLIDAY -> ShiftType.PAGI
        }
      return mappedType to customShift
    }
    val stdShift = if (override != null) ShiftType.fromNameOrDefault(override.shiftType) else patternShift
    return stdShift to null
  }

  fun shiftStartEndMinutesFor42(shiftType: ShiftType, settings: UserSettings): Pair<Int, Int>? =
    when (shiftType) {
      ShiftType.PAGI -> settings.shift42PagiStartMinutes to settings.shift42PagiEndMinutes
      ShiftType.MALAM -> settings.shift42MalamStartMinutes to settings.shift42MalamEndMinutes
      ShiftType.SORE -> settings.shift62SoreStartMinutes to settings.shift62SoreEndMinutes
      ShiftType.OFF -> null
    }

  fun formattedShift42TimeRange(shiftType: ShiftType, settings: UserSettings): String {
    val pair = shiftStartEndMinutesFor42(shiftType, settings) ?: return ShiftType.OFF.timeRange
    val (startMin, endMin) = pair
    val suffix = if (endMin <= startMin) " (+1 hari)" else ""
    return "${formatMinutesAsClock(startMin)} – ${formatMinutesAsClock(endMin)}$suffix"
  }

  fun rawShiftDurationMinutesFor42(shiftType: ShiftType, settings: UserSettings): Int {
    val (startMin, endMin) = shiftStartEndMinutesFor42(shiftType, settings) ?: return 0
    return if (endMin > startMin) endMin - startMin else (endMin + 1440) - startMin
  }

  fun regularShiftDurationHoursFor42(shiftType: ShiftType, settings: UserSettings): Double {
    val rawHrs = rawShiftDurationMinutesFor42(shiftType, settings) / 60.0
    return min(rawHrs, 8.0).coerceAtLeast(0.0)
  }

  fun overtimeDurationHoursFor42(shiftType: ShiftType, settings: UserSettings): Double {
    val rawHrs = rawShiftDurationMinutesFor42(shiftType, settings) / 60.0
    return (rawHrs - 8.0).coerceAtLeast(0.0)
  }

  fun shiftStartEndMinutesFor62(shiftType: ShiftType, settings: UserSettings): Pair<Int, Int>? =
    when (shiftType) {
      ShiftType.PAGI -> settings.shift62PagiStartMinutes to settings.shift62PagiEndMinutes
      ShiftType.SORE -> settings.shift62SoreStartMinutes to settings.shift62SoreEndMinutes
      ShiftType.MALAM -> settings.shift62MalamStartMinutes to settings.shift62MalamEndMinutes
      ShiftType.OFF -> null
    }

  fun formattedShift62TimeRange(shiftType: ShiftType, settings: UserSettings): String {
    val pair = shiftStartEndMinutesFor62(shiftType, settings) ?: return ShiftType.OFF.timeRange
    val (startMin, endMin) = pair
    val suffix = if (endMin <= startMin) " (+1 hari)" else ""
    return "${formatMinutesAsClock(startMin)} – ${formatMinutesAsClock(endMin)}$suffix"
  }

  fun regularShiftDurationHoursFor62(shiftType: ShiftType, settings: UserSettings): Double {
    val (startMin, endMin) = shiftStartEndMinutesFor62(shiftType, settings) ?: return 0.0
    val raw = if (endMin > startMin) endMin - startMin else (endMin + 1440) - startMin
    return (raw / 60.0).coerceAtLeast(0.0)
  }

  fun shiftStartEndMinutesFor52(
    shiftType: ShiftType,
    settings: UserSettings? = null,
  ): Pair<Int, Int>? =
    if (shiftType == ShiftType.PAGI) {
      (settings?.shift52WorkStartMinutes ?: DEFAULT_52_WORK_START) to
        (settings?.shift52WorkEndMinutes ?: DEFAULT_52_WORK_END)
    } else {
      null
    }

  fun formattedShift52TimeRange(
    shiftType: ShiftType,
    settings: UserSettings? = null,
  ): String {
    val (s, e) = shiftStartEndMinutesFor52(shiftType, settings) ?: return ShiftType.OFF.timeRange
    val suffix = if (e <= s) " (+1 hari)" else ""
    return "${formatMinutesAsClock(s)} – ${formatMinutesAsClock(e)}$suffix"
  }

  fun netWorkMinutesFor52(settings: UserSettings): Int {
    val s = settings.shift52WorkStartMinutes
    val e = settings.shift52WorkEndMinutes
    val b = settings.shift52WorkBreakMinutes.coerceAtLeast(0)
    val raw = if (e > s) e - s else (e + 1440) - s
    return (raw - b).coerceAtLeast(0)
  }

  fun regularShiftDurationHoursFor52(
    shiftType: ShiftType,
    settings: UserSettings? = null,
  ): Double {
    if (shiftType != ShiftType.PAGI) return 0.0
    if (settings == null) return 8.0
    return min(netWorkMinutesFor52(settings) / 60.0, 8.0).coerceAtLeast(0.0)
  }

  fun colorCategoryToShiftType(cat: ShiftColorCategory): ShiftType =
    when (cat) {
      ShiftColorCategory.PAGI -> ShiftType.PAGI
      ShiftColorCategory.SORE -> ShiftType.SORE
      ShiftColorCategory.MALAM -> ShiftType.MALAM
      ShiftColorCategory.OFF -> ShiftType.OFF
      ShiftColorCategory.HOLIDAY -> ShiftType.PAGI
    }

  fun resolveActiveGlobalCustomShift(
    settings: UserSettings,
    customShiftMap: Map<String, CustomShiftTypeEntity>,
  ): CustomShiftTypeEntity? {
    if (settings.useCustomShiftMode || settings.selectedGlobalCustomShiftId.isBlank()) return null
    return customShiftMap[settings.selectedGlobalCustomShiftId]?.takeIf {
      it.isEnabled && it.showInPatternPicker
    }
  }

  fun computeGlobalSlotRegAndOtHours(
    entity: CustomShiftTypeEntity,
    slot: GlobalCustomShiftCycleSlot,
  ): Pair<Double, Double> {
    if (!slot.isWorkDay) return 0.0 to 0.0
    val netHrs = slot.netDurationMinutes() / 60.0
    return when (ShiftHoursMode.fromNameOrDefault(entity.hoursMode)) {
      ShiftHoursMode.AUTO_SPLIT -> min(netHrs, 8.0) to (netHrs - 8.0).coerceAtLeast(0.0)
      ShiftHoursMode.MANUAL ->
        if (!entity.hasMultiDayCycle()) {
          entity.regularHours.coerceIn(0.0, 24.0) to entity.overtimeHours.coerceIn(0.0, 24.0)
        } else {
          min(netHrs, 8.0) to (netHrs - 8.0).coerceAtLeast(0.0)
        }
      ShiftHoursMode.FULL_OVERTIME -> 0.0 to netHrs
    }
  }

  fun regularShiftWindowEpochMinutes(
    workDate: ShiftDate,
    shiftType: ShiftType,
    pattern: ShiftPatternSystem,
    customShift: CustomShiftTypeEntity?,
    settings: UserSettings,
    globalCustomShift: CustomShiftTypeEntity? = null,
  ): Pair<Long, Long>? {
    if (customShift != null) {
      if (!customShift.isWorkDay) return null
      val startMin = customShift.startHour * 60 + customShift.startMinute
      val endMin = customShift.endHour * 60 + customShift.endMinute
      val startEpoch = toEpochMinutes(workDate, startMin)
      val endDate = if (endMin > startMin) workDate else workDate.plusDays(1)
      val endEpoch = toEpochMinutes(endDate, endMin)
      return startEpoch to endEpoch
    }

    if (globalCustomShift != null) {
      val slot =
        GlobalCustomShiftPatternCodec.resolveSlotForDate(
          entity = globalCustomShift,
          rotationStartDate = settings.rotationStartDate,
          targetDate = workDate,
        )
      if (!slot.isWorkDay) return null
      val startEpoch = toEpochMinutes(workDate, slot.startMinutes)
      val endDate = if (slot.endMinutes > slot.startMinutes) workDate else workDate.plusDays(1)
      val endEpoch = toEpochMinutes(endDate, slot.endMinutes)
      return startEpoch to endEpoch
    }

    if (shiftType == ShiftType.OFF) return null

    val (startMin, endMin) =
      when (pattern) {
        ShiftPatternSystem.SHIFT_6_2 -> shiftStartEndMinutesFor62(shiftType, settings) ?: return null
        ShiftPatternSystem.SHIFT_5_2 -> shiftStartEndMinutesFor52(shiftType, settings) ?: return null
        ShiftPatternSystem.SHIFT_4_2 -> shiftStartEndMinutesFor42(shiftType, settings) ?: return null
      }
    val startEpoch = toEpochMinutes(workDate, startMin)
    val endDate = if (endMin > startMin) workDate else workDate.plusDays(1)
    val endEpoch = toEpochMinutes(endDate, endMin)
    return startEpoch to endEpoch
  }

  fun suggestedOtDefaultsForDay(
    dayInfo: DayScheduleInfo,
    settings: UserSettings,
  ): OtDefaultSuggestion {
    val defaultCategory =
      when {
        dayInfo.holiday != null -> OtCategory.PUBLIC_HOLIDAY
        !dayInfo.isWorkingShift -> OtCategory.REST_DAY
        else -> OtCategory.WORKDAY
      }

    val custom = dayInfo.customShift
    if (custom != null) {
      val sMin = custom.startHour * 60 + custom.startMinute
      val eMin = custom.endHour * 60 + custom.endMinute
      val crossesMidnight = eMin <= sMin
      val otStartDate = if (crossesMidnight) dayInfo.date.plusDays(1) else dayInfo.date
      val endTotalMin = eMin + 120
      val endDate = if (endTotalMin >= 1440) otStartDate.plusDays(1) else otStartDate
      val endMin = endTotalMin % 1440
      return OtDefaultSuggestion(
        workDate = dayInfo.date,
        otStartDate = otStartDate,
        startTimeMinutes = eMin,
        endDate = endDate,
        endTimeMinutes = endMin,
        breakMinutes = 0,
        category = defaultCategory,
      )
    }

    val userSlot = dayInfo.userCustomPatternSlot
    if (userSlot != null && !dayInfo.isOverridden) {
      return if (userSlot.isWorkDay) {
        val sMin = userSlot.startMinutes
        val eMin = userSlot.endMinutes
        val crossesMidnight = eMin <= sMin
        val otStartDate = if (crossesMidnight) dayInfo.date.plusDays(1) else dayInfo.date
        val endTotalMin = eMin + 120
        val endDate = if (endTotalMin >= 1440) otStartDate.plusDays(1) else otStartDate
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = otStartDate,
          startTimeMinutes = eMin,
          endDate = endDate,
          endTimeMinutes = endTotalMin % 1440,
          breakMinutes = 0,
          category = defaultCategory,
        )
      } else {
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = dayInfo.date,
          startTimeMinutes = 7 * 60,
          endDate = dayInfo.date,
          endTimeMinutes = 15 * 60,
          breakMinutes = 60,
          category = defaultCategory,
        )
      }
    }

    if (dayInfo.isCustomShiftMode) {
      return OtDefaultSuggestion(
        workDate = dayInfo.date,
        otStartDate = dayInfo.date,
        startTimeMinutes = 7 * 60,
        endDate = dayInfo.date,
        endTimeMinutes = 15 * 60,
        breakMinutes = 60,
        category = defaultCategory,
      )
    }

    if (dayInfo.globalCustomShiftName != null && !dayInfo.isOverridden) {
      val sMin = dayInfo.globalCustomSlotStartMinutes
      val eMin = dayInfo.globalCustomSlotEndMinutes
      return if (dayInfo.isWorkingShift && sMin != null && eMin != null) {
        val crossesMidnight = eMin <= sMin
        val otStartDate = if (crossesMidnight) dayInfo.date.plusDays(1) else dayInfo.date
        val endTotalMin = eMin + 120
        val endDate = if (endTotalMin >= 1440) otStartDate.plusDays(1) else otStartDate
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = otStartDate,
          startTimeMinutes = eMin,
          endDate = endDate,
          endTimeMinutes = endTotalMin % 1440,
          breakMinutes = 0,
          category = defaultCategory,
        )
      } else {
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = dayInfo.date,
          startTimeMinutes = 7 * 60,
          endDate = dayInfo.date,
          endTimeMinutes = 15 * 60,
          breakMinutes = 60,
          category = defaultCategory,
        )
      }
    }

    if (settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2) {
      return when (dayInfo.effectiveShift) {
        ShiftType.PAGI -> {
          val start = settings.shift62PagiEndMinutes
          val endTotal = start + 120
          val endDate = if (endTotal >= 1440) dayInfo.date.plusDays(1) else dayInfo.date
          OtDefaultSuggestion(
            workDate = dayInfo.date,
            otStartDate = dayInfo.date,
            startTimeMinutes = start,
            endDate = endDate,
            endTimeMinutes = endTotal % 1440,
            breakMinutes = 0,
            category = defaultCategory,
          )
        }
        ShiftType.SORE -> {
          val start = settings.shift62SoreEndMinutes
          val endTotal = start + 120
          val endDate = if (endTotal >= 1440) dayInfo.date.plusDays(1) else dayInfo.date
          OtDefaultSuggestion(
            workDate = dayInfo.date,
            otStartDate = dayInfo.date,
            startTimeMinutes = start,
            endDate = endDate,
            endTimeMinutes = endTotal % 1440,
            breakMinutes = 0,
            category = defaultCategory,
          )
        }
        ShiftType.MALAM -> {
          val startDate =
            if (settings.shift62MalamEndMinutes <= settings.shift62MalamStartMinutes) {
              dayInfo.date.plusDays(1)
            } else {
              dayInfo.date
            }
          val start = settings.shift62MalamEndMinutes
          val endTotal = start + 120
          val endDate = if (endTotal >= 1440) startDate.plusDays(1) else startDate
          OtDefaultSuggestion(
            workDate = dayInfo.date,
            otStartDate = startDate,
            startTimeMinutes = start,
            endDate = endDate,
            endTimeMinutes = endTotal % 1440,
            breakMinutes = 0,
            category = defaultCategory,
          )
        }
        ShiftType.OFF -> {
          OtDefaultSuggestion(
            workDate = dayInfo.date,
            otStartDate = dayInfo.date,
            startTimeMinutes = 7 * 60,
            endDate = dayInfo.date,
            endTimeMinutes = 15 * 60,
            breakMinutes = 60,
            category = defaultCategory,
          )
        }
      }
    } else if (settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2) {
      val s52 = settings.shift52WorkStartMinutes
      val e52 = settings.shift52WorkEndMinutes
      val b52 = settings.shift52WorkBreakMinutes
      return if (dayInfo.holiday != null || !dayInfo.isWorkingShift) {
        val offEndDate = if (e52 <= s52) dayInfo.date.plusDays(1) else dayInfo.date
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = dayInfo.date,
          startTimeMinutes = s52,
          endDate = offEndDate,
          endTimeMinutes = e52,
          breakMinutes = b52,
          category = defaultCategory,
        )
      } else {
        val otStartDate = if (e52 <= s52) dayInfo.date.plusDays(1) else dayInfo.date
        val endTotal = e52 + 120
        val endDate = if (endTotal >= 1440) otStartDate.plusDays(1) else otStartDate
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = otStartDate,
          startTimeMinutes = e52,
          endDate = endDate,
          endTimeMinutes = endTotal % 1440,
          breakMinutes = 0,
          category = defaultCategory,
        )
      }
    } else {
      val pair42 = shiftStartEndMinutesFor42(dayInfo.effectiveShift, settings)
      return if (pair42 == null) {
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = dayInfo.date,
          startTimeMinutes = 7 * 60,
          endDate = dayInfo.date,
          endTimeMinutes = 15 * 60,
          breakMinutes = 60,
          category = defaultCategory,
        )
      } else {
        val (s42, e42) = pair42
        val otStartDate = if (e42 <= s42) dayInfo.date.plusDays(1) else dayInfo.date
        val endTotal = e42 + 120
        val endDate = if (endTotal >= 1440) otStartDate.plusDays(1) else otStartDate
        OtDefaultSuggestion(
          workDate = dayInfo.date,
          otStartDate = otStartDate,
          startTimeMinutes = e42,
          endDate = endDate,
          endTimeMinutes = endTotal % 1440,
          breakMinutes = 0,
          category = defaultCategory,
        )
      }
    }
  }

  fun validateManualOt(
    otStartDate: ShiftDate,
    startTimeMinutes: Int,
    endDate: ShiftDate,
    endTimeMinutes: Int,
    breakMinutes: Int,
    workDate: ShiftDate,
    editingId: Long,
    settings: UserSettings,
    overrideMap: Map<String, ShiftOverrideEntity>,
    customShiftMap: Map<String, CustomShiftTypeEntity>,
    existingLogs: List<ManualOtLogEntity>,
    holidayMap: Map<String, HolidayEntity> = emptyMap(),
    userCustomPatterns: List<UserCustomShiftPattern> = emptyList(),
  ): OtValidationResult {
    if (startTimeMinutes !in 0 until 1440 || endTimeMinutes !in 0 until 1440) {
      return OtValidationResult.Invalid("Jam mulai dan selesai harus valid (00:00 – 23:59).")
    }
    if (breakMinutes < 0) {
      return OtValidationResult.Invalid("Waktu istirahat tidak boleh negatif.")
    }

    val startEpoch = toEpochMinutes(otStartDate, startTimeMinutes)
    val endEpoch = toEpochMinutes(endDate, endTimeMinutes)
    if (endEpoch <= startEpoch) {
      return OtValidationResult.Invalid("Waktu selesai OT harus setelah waktu mulai (cek tanggal selesai bila melewati tengah malam).")
    }

    val rawMinutes = (endEpoch - startEpoch).toInt()
    if (rawMinutes > 24 * 60) {
      return OtValidationResult.Invalid("Durasi OT dalam 1 catatan maksimal 24 jam.")
    }
    if (breakMinutes >= rawMinutes) {
      return OtValidationResult.Invalid("Durasi istirahat ($breakMinutes mnt) harus lebih kecil dari durasi OT ($rawMinutes mnt).")
    }
    val netMinutes = rawMinutes - breakMinutes
    if (netMinutes <= 0) {
      return OtValidationResult.Invalid("Durasi OT bersih harus lebih dari 0 menit.")
    }

    // Cek bentrokan dengan jadwal shift reguler / custom shift aktif sekitar tanggal terkait
    val appliedPatterns =
      if (settings.useCustomShiftMode) userCustomPatterns.filter { it.isApplied } else emptyList()
    val activeGlobalShift = resolveActiveGlobalCustomShift(settings, customShiftMap)
    val candidateDates = linkedSetOf(
      workDate.plusDays(-1),
      workDate,
      workDate.plusDays(1),
      otStartDate.plusDays(-1),
      otStartDate,
      endDate,
    )
    for (candidate in candidateDates) {
      val iso = candidate.toIsoString()
      val is52PublicHoliday =
        !settings.useCustomShiftMode &&
          activeGlobalShift == null &&
          settings.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 &&
          holidayMap.containsKey(iso)
      if (is52PublicHoliday) continue

      val override = overrideMap[iso]
      if (settings.useCustomShiftMode && override == null) {
        val matched = appliedPatterns.firstNotNullOfOrNull { it.slotForDate(candidate) }
        val slot = matched?.second
        if (slot != null && slot.isWorkDay) {
          val regStart = toEpochMinutes(candidate, slot.startMinutes)
          val regEndDate = if (slot.endMinutes > slot.startMinutes) candidate else candidate.plusDays(1)
          val regEnd = toEpochMinutes(regEndDate, slot.endMinutes)
          if (startEpoch < regEnd && endEpoch > regStart) {
            return OtValidationResult.Invalid(
              "Bentrok dengan jam kerja Custom Shift ${slot.timeCategory.labelId} tgl ${candidate.formatIndonesianShort()} (${formatMinutesAsClock(slot.startMinutes)}–${formatMinutesAsClock(slot.endMinutes)})."
            )
          }
        }
        continue
      }

      if (!settings.useCustomShiftMode && activeGlobalShift != null && override == null) {
        val slot =
          GlobalCustomShiftPatternCodec.resolveSlotForDate(
            entity = activeGlobalShift,
            rotationStartDate = settings.rotationStartDate,
            targetDate = candidate,
          )
        val regWindow =
          regularShiftWindowEpochMinutes(
            workDate = candidate,
            shiftType = colorCategoryToShiftType(slot.colorCategory),
            pattern = settings.shiftPatternSystem,
            customShift = null,
            settings = settings,
            globalCustomShift = activeGlobalShift,
          )
        if (regWindow != null) {
          val (regStart, regEnd) = regWindow
          if (startEpoch < regEnd && endEpoch > regStart) {
            return OtValidationResult.Invalid(
              "Bentrok dengan jam kerja ${activeGlobalShift.name} (${slot.label}) tgl ${candidate.formatIndonesianShort()} (${formatMinutesAsClock(slot.startMinutes)}–${formatMinutesAsClock(slot.endMinutes)})."
            )
          }
        }
        continue
      }

      val patternShift =
        if (settings.useCustomShiftMode) ShiftType.OFF
        else calculatePatternShift(settings, candidate)
      val (effShift, customShift) = resolveEffectiveShift(patternShift, override, customShiftMap)
      val regWindow =
        regularShiftWindowEpochMinutes(
          workDate = candidate,
          shiftType = effShift,
          pattern = settings.shiftPatternSystem,
          customShift = customShift,
          settings = settings,
        )
      if (regWindow != null) {
        val (regStart, regEnd) = regWindow
        // Strict open-interval overlap check (boundary touch e.g. 15:00..15:00 allowed)
        if (startEpoch < regEnd && endEpoch > regStart) {
          val label = customShift?.name ?: effShift.shortLabel
          return OtValidationResult.Invalid(
            "Bentrok dengan jam kerja reguler $label tgl ${candidate.formatIndonesianShort()} (${formatMinutesAsClock((regStart % 1440).toInt())}–${formatMinutesAsClock((regEnd % 1440).toInt())})."
          )
        }
      }
    }

    // Cek bentrokan dengan catatan OT manual lain yang aktif (tidak ditolak)
    for (other in existingLogs) {
      if (editingId > 0L && other.id == editingId) continue
      if (OtApprovalStatus.fromNameOrDefault(other.approvalStatus) == OtApprovalStatus.REJECTED) continue
      val otherStartDate = ShiftDate.parseIso(other.otStartDateIso) ?: continue
      val otherEndDate = ShiftDate.parseIso(other.endDateIso) ?: continue
      val otherStart = toEpochMinutes(otherStartDate, other.startTimeMinutes)
      val otherEnd = toEpochMinutes(otherEndDate, other.endTimeMinutes)
      if (startEpoch < otherEnd && endEpoch > otherStart) {
        return OtValidationResult.Invalid(
          "Bentrok dengan catatan OT lain pada ${otherStartDate.formatIndonesianShort()} ${formatMinutesAsClock(other.startTimeMinutes)}–${formatMinutesAsClock(other.endTimeMinutes)}."
        )
      }
    }

    return OtValidationResult.Valid(netMinutes)
  }

  fun computeHourlyWage(
    basicSalary: Long,
    fixedMonthlyAllowance: Long,
    policy: OtPolicyConfig,
  ): Double {
    val baseWage =
      when (policy.wageComponentMode) {
        OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES -> basicSalary + fixedMonthlyAllowance
        OtWageComponentMode.BASIC_SALARY_ONLY -> basicSalary
      }
    val divisor = policy.hourlyDivisor.coerceIn(1, 500)
    return baseWage.toDouble() / divisor.toDouble()
  }

  fun computeManualOtBreakdown(
    entries: List<ManualOtLogEntity>,
    hourlyWage: Double,
    policy: OtPolicyConfig,
    initialBucketHours: Map<Pair<String, OtCategory>, Double> = emptyMap(),
  ): List<ManualOtComputedItem> {
    if (entries.isEmpty()) return emptyList()

    val sorted =
      entries.sortedWith(
        compareBy<ManualOtLogEntity>(
          { it.workDateIso },
          { it.otStartDateIso },
          { it.startTimeMinutes },
          { it.id },
        )
      )

    // Akumulasi jam progresif per (workDateIso, OtCategory) agar jam ke-1 tidak pernah terhitung ganda
    val cumulativeHoursByBucket = initialBucketHours.toMutableMap()
    val resultByIdentity = IdentityMapWrapper(entries.size)

    for (entry in sorted) {
      val category = OtCategory.fromNameOrDefault(entry.category)
      val status = OtApprovalStatus.fromNameOrDefault(entry.approvalStatus)
      val counted =
        when (status) {
          OtApprovalStatus.APPROVED -> true
          OtApprovalStatus.PENDING -> policy.includePendingOtInCalculation
          OtApprovalStatus.REJECTED -> false
        }

      if (!counted || entry.netMinutes <= 0) {
        val reasonText =
          when (status) {
            OtApprovalStatus.REJECTED -> "Ditolak — tidak masuk perhitungan upah OT"
            OtApprovalStatus.PENDING -> "Pending — belum masuk perhitungan upah OT"
            OtApprovalStatus.APPROVED -> "Durasi 0 jam"
          }
        resultByIdentity.put(
          entry,
          ManualOtComputedItem(
            entity = entry,
            category = category,
            approvalStatus = status,
            countedInPay = false,
            multiplierPoints = 0.0,
            estimatedPay = 0L,
            formulaDetail = reasonText,
          ),
        )
        continue
      }

      val bucketKey = entry.workDateIso to category
      val prevHours = cumulativeHoursByBucket[bucketKey] ?: 0.0
      val entryHours = entry.netMinutes / 60.0
      val newTotalHours = prevHours + entryHours
      cumulativeHoursByBucket[bucketKey] = newTotalHours

      val deltaPoints: Double
      val pay: Long
      val detail: String
      val statusTag = if (status == OtApprovalStatus.PENDING) " [Pending dihitung]" else ""
      val hrsStr = formatHoursCompact(entryHours)

      val manualOverridePay = entry.manualPayAmount
      if (manualOverridePay != null && manualOverridePay >= 0L) {
        pay = manualOverridePay
        deltaPoints = if (hourlyWage > 0.0) pay.toDouble() / hourlyWage else 0.0
        detail = "${category.shortLabel}: Nominal Manual (${formatRupiah(pay)}) [Durasi ${hrsStr}j]$statusTag"
      } else {
        val (prevPoints, _) = cumulativePoints(prevHours, category, policy)
        val (nextPoints, breakdownSegments) = cumulativePoints(newTotalHours, category, policy)
        deltaPoints = (nextPoints - prevPoints).coerceAtLeast(0.0)
        pay = (deltaPoints * hourlyWage).roundToLong()
        val ptsStr = formatPointsCompact(deltaPoints)
        detail =
          buildString {
            append(category.shortLabel)
            append(": ")
            append(hrsStr)
            append("j → ")
            append(ptsStr)
            append("× upah/jam")
            if (prevHours > 0.0) {
              append(" (lanjutan dari ${formatHoursCompact(prevHours)}j)")
            } else if (breakdownSegments.isNotBlank()) {
              append(" [$breakdownSegments]")
            }
            append(statusTag)
          }
      }

      resultByIdentity.put(
        entry,
        ManualOtComputedItem(
          entity = entry,
          category = category,
          approvalStatus = status,
          countedInPay = true,
          multiplierPoints = deltaPoints,
          estimatedPay = pay,
          formulaDetail = detail,
        ),
      )
    }

    return entries.mapNotNull { resultByIdentity.get(it) }
  }

  fun cumulativePoints(
    totalHours: Double,
    category: OtCategory,
    policy: OtPolicyConfig,
  ): Pair<Double, String> {
    val h = totalHours.coerceAtLeast(0.0)
    if (h <= 0.0) return 0.0 to ""

    return when (category) {
      OtCategory.WORKDAY -> {
        val m1 = policy.workdayFirstHourMultiplier.coerceAtLeast(0.0)
        val m2 = policy.workdayNextHoursMultiplier.coerceAtLeast(0.0)
        val tier1 = min(h, 1.0)
        val tier2 = (h - 1.0).coerceAtLeast(0.0)
        val pts = tier1 * m1 + tier2 * m2
        val seg =
          buildString {
            append("${formatHoursCompact(tier1)}×${formatPointsCompact(m1)}")
            if (tier2 > 0.0) append(" + ${formatHoursCompact(tier2)}×${formatPointsCompact(m2)}")
          }
        pts to seg
      }

      OtCategory.REST_DAY,
      OtCategory.PUBLIC_HOLIDAY -> {
        val t1Cap = policy.workTimePattern.restTier1Hours // 8.0 for 5-day, 7.0 for 6-day
        val tier1 = min(h, t1Cap)
        val tier2 = (h - t1Cap).coerceIn(0.0, 1.0)
        val tier3 = (h - (t1Cap + 1.0)).coerceAtLeast(0.0)
        val pts = tier1 * 2.0 + tier2 * 3.0 + tier3 * 4.0
        val seg =
          buildString {
            append("${formatHoursCompact(tier1)}×2")
            if (tier2 > 0.0) append(" + ${formatHoursCompact(tier2)}×3")
            if (tier3 > 0.0) append(" + ${formatHoursCompact(tier3)}×4")
          }
        pts to seg
      }

      OtCategory.COMPANY_SPECIAL -> {
        val mult = policy.companySpecialMultiplier.coerceAtLeast(0.0)
        val pts = h * mult
        val seg = "${formatHoursCompact(h)}×${formatPointsCompact(mult)}"
        pts to seg
      }
    }
  }

  fun aggregateDailyOtSummaries(items: List<ManualOtComputedItem>): List<DailyOtSummary> {
    if (items.isEmpty()) return emptyList()
    return items
      .groupBy { it.entity.workDateIso }
      .entries
      .sortedBy { it.key }
      .mapNotNull { (iso, list) ->
        val date = ShiftDate.parseIso(iso) ?: return@mapNotNull null
        val breakdown = aggregateCategoryTotals(list)
        val counted = list.filter { it.countedInPay }
        val totalMinutes = counted.sumOf { it.entity.netMinutes }
        val totalPay = counted.sumOf { it.estimatedPay }
        val summaryFormula = list.joinToString("; ") { it.formulaDetail }
        DailyOtSummary(
          workDate = date,
          entryCount = list.size,
          countedEntryCount = counted.size,
          totalNetMinutes = totalMinutes,
          totalEstimatedPay = totalPay,
          categoryBreakdown = breakdown,
          items = list,
          formulaSummary = summaryFormula,
        )
      }
  }

  fun aggregateCategoryTotals(items: List<ManualOtComputedItem>): Map<OtCategory, OtCategoryTotal> {
    val map = linkedMapOf<OtCategory, OtCategoryTotal>()
    for (category in OtCategory.entries) {
      val matching = items.filter { it.category == category && it.countedInPay }
      if (matching.isNotEmpty()) {
        map[category] =
          OtCategoryTotal(
            category = category,
            entryCount = matching.size,
            totalMinutes = matching.sumOf { it.entity.netMinutes },
            totalPay = matching.sumOf { it.estimatedPay },
          )
      }
    }
    return map
  }

  fun formatPolicyDescription(policy: OtPolicyConfig): String {
    val baseText =
      "${policy.legalBasis.shortLabel} • ${policy.workTimePattern.shortLabel} • Pembagi ${policy.hourlyDivisor} • ${policy.wageComponentMode.shortLabel}"
    return if (policy.companyPolicyNote.isNotBlank()) {
      "$baseText (${policy.companyPolicyNote})"
    } else {
      baseText
    }
  }

  fun formatManualOtTimeSummary(entry: ManualOtLogEntity): String {
    val crossSuffix = if (entry.endDateIso != entry.otStartDateIso) " (+1h)" else ""
    val brk = if (entry.breakMinutes > 0) " (Ist. ${entry.breakMinutes}m)" else ""
    return "${formatMinutesAsClock(entry.startTimeMinutes)}–${formatMinutesAsClock(entry.endTimeMinutes)}$crossSuffix$brk = ${formatDurationMinutes(entry.netMinutes)}"
  }

  private fun formatHoursCompact(hours: Double): String {
    val rounded = kotlin.math.round(hours * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
      rounded.toInt().toString()
    } else {
      String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
  }

  private fun formatPointsCompact(points: Double): String {
    val rounded = kotlin.math.round(points * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
      rounded.toInt().toString()
    } else {
      String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
  }

  private class IdentityMapWrapper(capacity: Int) {
    private val map = java.util.IdentityHashMap<ManualOtLogEntity, ManualOtComputedItem>(capacity)
    fun put(k: ManualOtLogEntity, v: ManualOtComputedItem) { map[k] = v }
    fun get(k: ManualOtLogEntity): ManualOtComputedItem? = map[k]
  }
}

object ShiftScheduleTimeValidator {
  private fun rawDurationMinutes(startMinutes: Int, endMinutes: Int): Int {
    val s = startMinutes.coerceIn(0, 1439)
    val e = endMinutes.coerceIn(0, 1439)
    return if (e > s) e - s else (e + 1440) - s
  }

  fun validateShift42Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ): String? {
    if (pagiStartMinutes == pagiEndMinutes) {
      return "Jam masuk & pulang Shift Pagi tidak boleh sama."
    }
    if (malamStartMinutes == malamEndMinutes) {
      return "Jam masuk & pulang Shift Malam tidak boleh sama."
    }
    val pagiRaw = rawDurationMinutes(pagiStartMinutes, pagiEndMinutes)
    if (pagiRaw !in 60..(23 * 60)) {
      return "Durasi Shift Pagi harus antara 1 hingga 23 jam."
    }
    val malamRaw = rawDurationMinutes(malamStartMinutes, malamEndMinutes)
    if (malamRaw !in 60..(23 * 60)) {
      return "Durasi Shift Malam harus antara 1 hingga 23 jam."
    }
    if (pagiStartMinutes + pagiRaw > 1440 + malamStartMinutes) {
      return "Shift Pagi (${formatMinutesAsClock(pagiStartMinutes)}–${formatMinutesAsClock(pagiEndMinutes)}) bertabrakan dengan Shift Malam (${formatMinutesAsClock(malamStartMinutes)})."
    }
    return null
  }

  fun validateShift62Times(
    pagiStartMinutes: Int,
    pagiEndMinutes: Int,
    soreStartMinutes: Int,
    soreEndMinutes: Int,
    malamStartMinutes: Int,
    malamEndMinutes: Int,
  ): String? {
    if (pagiStartMinutes == pagiEndMinutes) return "Jam masuk & pulang Shift Pagi tidak boleh sama."
    if (soreStartMinutes == soreEndMinutes) return "Jam masuk & pulang Shift Sore tidak boleh sama."
    if (malamStartMinutes == malamEndMinutes) return "Jam masuk & pulang Shift Malam tidak boleh sama."

    val pagiRaw = rawDurationMinutes(pagiStartMinutes, pagiEndMinutes)
    if (pagiRaw !in 60..(23 * 60)) return "Durasi Shift Pagi harus antara 1 hingga 23 jam."
    val soreRaw = rawDurationMinutes(soreStartMinutes, soreEndMinutes)
    if (soreRaw !in 60..(23 * 60)) return "Durasi Shift Sore harus antara 1 hingga 23 jam."
    val malamRaw = rawDurationMinutes(malamStartMinutes, malamEndMinutes)
    if (malamRaw !in 60..(23 * 60)) return "Durasi Shift Malam harus antara 1 hingga 23 jam."

    if (pagiStartMinutes + pagiRaw > 1440 + soreStartMinutes) {
      return "Transisi Shift Pagi -> Shift Sore berikutnya saling bertabrakan."
    }
    if (soreStartMinutes + soreRaw > 1440 + malamStartMinutes) {
      return "Transisi Shift Sore -> Shift Malam berikutnya saling bertabrakan."
    }
    return null
  }

  fun validateShift52Times(
    workStartMinutes: Int,
    workEndMinutes: Int,
    breakMinutes: Int,
  ): String? {
    if (workStartMinutes == workEndMinutes) {
      return "Jam masuk & pulang Steady-Day tidak boleh sama."
    }
    val raw = rawDurationMinutes(workStartMinutes, workEndMinutes)
    if (raw !in 60..(23 * 60)) {
      return "Durasi kerja Steady-Day harus antara 1 hingga 23 jam."
    }
    if (breakMinutes < 0 || breakMinutes >= raw) {
      return "Durasi istirahat harus lebih kecil dari durasi kerja (${formatDurationMinutes(raw)})."
    }
    if (raw - breakMinutes < 60) {
      return "Durasi kerja bersih minimal 1 jam setelah dikurangi istirahat."
    }
    return null
  }

  fun validateGlobalCustomShiftEntity(entity: CustomShiftTypeEntity): String? {
    if (entity.name.trim().isBlank()) return "Nama shift kustom wajib diisi."
    if (entity.code.trim().isBlank()) return "Kode shift kustom wajib diisi."
    val slots = entity.effectiveCycleSlots()
    if (slots.isEmpty() || slots.size > GlobalCustomShiftPatternCodec.MAX_CYCLE_DAYS) {
      return "Siklus shift harus antara 1 hingga ${GlobalCustomShiftPatternCodec.MAX_CYCLE_DAYS} hari."
    }
    slots.forEachIndexed { idx, slot ->
      if (slot.isWorkDay) {
        if (slot.startMinutes == slot.endMinutes) {
          return "Hari ${idx + 1} (${slot.label}): Jam masuk & pulang tidak boleh sama."
        }
        val raw = slot.rawDurationMinutes()
        if (raw !in 60..(23 * 60)) {
          return "Hari ${idx + 1} (${slot.label}): Durasi kerja harus antara 1 hingga 23 jam."
        }
        if (slot.breakMinutes < 0 || slot.breakMinutes >= raw) {
          return "Hari ${idx + 1} (${slot.label}): Istirahat harus lebih kecil dari total durasi."
        }
        if (slot.netDurationMinutes() < 60) {
          return "Hari ${idx + 1} (${slot.label}): Jam kerja bersih minimal 1 jam."
        }
      }
    }
    if (slots.size > 1) {
      for (i in slots.indices) {
        val cur = slots[i]
        val next = slots[(i + 1) % slots.size]
        if (cur.isWorkDay && next.isWorkDay) {
          if (cur.startMinutes + cur.rawDurationMinutes() > 1440 + next.startMinutes) {
            return "Hari ${i + 1} (${cur.label}) bertabrakan dengan Hari ${((i + 1) % slots.size) + 1} (${next.label})."
          }
        }
      }
    } else if (ShiftHoursMode.fromNameOrDefault(entity.hoursMode) == ShiftHoursMode.MANUAL) {
      if (entity.regularHours < 0.0 || entity.overtimeHours < 0.0) {
        return "Jam reguler dan overtime tidak boleh negatif."
      }
    }
    return null
  }
}
