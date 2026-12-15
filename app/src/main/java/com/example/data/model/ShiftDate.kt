package com.example.data.model

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

data class ShiftDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
) : Comparable<ShiftDate> {

  override fun compareTo(other: ShiftDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  fun toIsoString(): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

  fun toYearMonth(): ShiftYearMonth = ShiftYearMonth(year, month)

  fun plusDays(days: Int): ShiftDate {
    val cal = toUtcCalendar()
    cal.add(Calendar.DAY_OF_MONTH, days)
    return ShiftDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun daysUntil(other: ShiftDate): Int {
    val startMillis = this.toUtcCalendar().timeInMillis
    val endMillis = other.toUtcCalendar().timeInMillis
    val diff = endMillis - startMillis
    return (diff / MILLIS_PER_DAY).toInt()
  }

  /** Returns 1 for Monday .. 7 for Sunday */
  fun dayOfWeekMondayFirst(): Int {
    val cal = toUtcCalendar()
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 1
      Calendar.TUESDAY -> 2
      Calendar.WEDNESDAY -> 3
      Calendar.THURSDAY -> 4
      Calendar.FRIDAY -> 5
      Calendar.SATURDAY -> 6
      Calendar.SUNDAY -> 7
      else -> 1
    }
  }

  fun toEpochMillisAtLocalTime(hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, day)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  fun formatIndonesianLong(): String = formatLong(AppLanguage.INDONESIAN)

  fun formatIndonesianShort(): String = formatShort(AppLanguage.INDONESIAN)

  fun formatLong(language: AppLanguage): String {
    val idx = dayOfWeekMondayFirst() - 1
    val dayName =
      if (language == AppLanguage.ENGLISH) ENGLISH_DAYS[idx] else INDONESIAN_DAYS[idx]
    val monthName =
      if (language == AppLanguage.ENGLISH) ENGLISH_MONTHS[month - 1] else INDONESIAN_MONTHS[month - 1]
    return "$dayName, $day $monthName $year"
  }

  fun formatShort(language: AppLanguage): String {
    val monthName =
      if (language == AppLanguage.ENGLISH) ENGLISH_MONTHS_SHORT[month - 1]
      else INDONESIAN_MONTHS_SHORT[month - 1]
    return "$day $monthName $year"
  }

  private fun toUtcCalendar(): Calendar {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, day)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal
  }

  companion object {
    private const val MILLIS_PER_DAY = 86_400_000L

    private val INDONESIAN_DAYS =
      listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    private val ENGLISH_DAYS =
      listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    val INDONESIAN_MONTHS =
      listOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember",
      )

    val ENGLISH_MONTHS =
      listOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
      )

    val INDONESIAN_MONTHS_SHORT =
      listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    val ENGLISH_MONTHS_SHORT =
      listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    fun today(): ShiftDate {
      val cal = Calendar.getInstance()
      return ShiftDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun fromEpochMillis(millis: Long): ShiftDate {
      val cal = Calendar.getInstance()
      cal.timeInMillis = millis
      return ShiftDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun fromUtcMillis(millis: Long): ShiftDate {
      val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
      cal.timeInMillis = millis
      return ShiftDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun parseIso(iso: String): ShiftDate? {
      val parts = iso.trim().split("-")
      if (parts.size != 3) return null
      val y = parts[0].toIntOrNull() ?: return null
      val m = parts[1].toIntOrNull() ?: return null
      val d = parts[2].toIntOrNull() ?: return null
      if (m !in 1..12 || d !in 1..31) return null
      return ShiftDate(y, m, d)
    }
  }
}

data class ShiftYearMonth(
  val year: Int,
  val month: Int, // 1..12
) : Comparable<ShiftYearMonth> {

  override fun compareTo(other: ShiftYearMonth): Int {
    if (year != other.year) return year.compareTo(other.year)
    return month.compareTo(other.month)
  }

  fun plusMonths(delta: Int): ShiftYearMonth {
    val totalMonths = year * 12 + (month - 1) + delta
    val newYear = Math.floorDiv(totalMonths, 12)
    val newMonth = Math.floorMod(totalMonths, 12) + 1
    return ShiftYearMonth(newYear, newMonth)
  }

  fun lengthOfMonth(): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun atDay(day: Int): ShiftDate = ShiftDate(year, month, day)

  fun formatIndonesian(): String = format(AppLanguage.INDONESIAN)

  fun format(language: AppLanguage): String {
    val monthName =
      if (language == AppLanguage.ENGLISH) ShiftDate.ENGLISH_MONTHS[month - 1]
      else ShiftDate.INDONESIAN_MONTHS[month - 1]
    return "$monthName $year"
  }

  /**
   * Computes [startDate, endDate] for a payroll period.
   * cutoffDay == 0 or >= 29 means full calendar month (1 .. lastDayOfMonth).
   * Example: cutoffDay = 20 for Nov 2026 -> 21 Oct 2026 .. 20 Nov 2026.
   */
  fun computePayrollPeriod(cutoffDay: Int): Pair<ShiftDate, ShiftDate> {
    if (cutoffDay <= 1 || cutoffDay >= 29) {
      return atDay(1) to atDay(lengthOfMonth())
    }
    val prevMonth = plusMonths(-1)
    val startDay = (cutoffDay + 1).coerceAtMost(prevMonth.lengthOfMonth())
    val endDay = cutoffDay.coerceAtMost(lengthOfMonth())
    return prevMonth.atDay(startDay) to atDay(endDay)
  }

  companion object {
    fun now(): ShiftYearMonth = ShiftDate.today().toYearMonth()
  }
}

fun formatRupiah(amount: Long): String {
  val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
  return "Rp ${format.format(amount)}"
}

fun formatRupiah(amount: Double): String = formatRupiah(amount.roundToLong())
