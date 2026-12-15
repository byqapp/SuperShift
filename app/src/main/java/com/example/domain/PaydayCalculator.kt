package com.example.domain

import com.example.data.local.HolidayEntity
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftYearMonth

data class PaydayResolution(
  val configuredDay: Int, // 1..31 (31 = end of month)
  val scheduledDate: ShiftDate,
  val effectiveDate: ShiftDate,
  val daysRemaining: Int,
  val wasAdjustedForNonBankDay: Boolean,
  val isToday: Boolean,
  val isEndOfMonth: Boolean,
)

/**
 * Calculates the next payday and adjusts backwards to the last preceding bank business day
 * whenever the nominal payday falls on a weekend (Saturday/Sunday) or a registered holiday.
 */
object PaydayCalculator {

  fun isBankBusinessDay(
    date: ShiftDate,
    holidayMap: Map<String, HolidayEntity>,
  ): Boolean {
    val dow = date.dayOfWeekMondayFirst()
    if (dow !in 1..5) return false // Saturday (6) or Sunday (7)
    val holiday = holidayMap[date.toIsoString()]
    return holiday == null || holiday.isDeleted
  }

  fun resolveForMonth(
    yearMonth: ShiftYearMonth,
    paydayDayOfMonth: Int,
    holidayMap: Map<String, HolidayEntity>,
  ): Pair<ShiftDate, ShiftDate> {
    val safeDay = paydayDayOfMonth.coerceIn(1, 31)
    val targetDay = safeDay.coerceAtMost(yearMonth.lengthOfMonth())
    val scheduled = yearMonth.atDay(targetDay)
    var effective = scheduled
    var guard = 0
    while (!isBankBusinessDay(effective, holidayMap) && guard < 31) {
      effective = effective.plusDays(-1)
      guard++
    }
    return scheduled to effective
  }

  fun resolveNextPayday(
    paydayDayOfMonth: Int,
    holidayMap: Map<String, HolidayEntity>,
    today: ShiftDate = ShiftDate.today(),
  ): PaydayResolution? {
    if (paydayDayOfMonth <= 0) return null
    val safeConfigured = paydayDayOfMonth.coerceIn(1, 31)
    val baseYm = today.toYearMonth()

    for (monthOffset in 0..2) {
      val ym = baseYm.plusMonths(monthOffset)
      val (scheduled, effective) = resolveForMonth(ym, safeConfigured, holidayMap)
      if (effective >= today) {
        val remaining = today.daysUntil(effective).coerceAtLeast(0)
        return PaydayResolution(
          configuredDay = safeConfigured,
          scheduledDate = scheduled,
          effectiveDate = effective,
          daysRemaining = remaining,
          wasAdjustedForNonBankDay = effective != scheduled,
          isToday = effective == today,
          isEndOfMonth = safeConfigured >= 31,
        )
      }
    }

    val fallbackYm = baseYm.plusMonths(1)
    val (scheduled, effective) = resolveForMonth(fallbackYm, safeConfigured, holidayMap)
    val remaining = today.daysUntil(effective).coerceAtLeast(0)
    return PaydayResolution(
      configuredDay = safeConfigured,
      scheduledDate = scheduled,
      effectiveDate = effective,
      daysRemaining = remaining,
      wasAdjustedForNonBankDay = effective != scheduled,
      isToday = effective == today,
      isEndOfMonth = safeConfigured >= 31,
    )
  }
}
