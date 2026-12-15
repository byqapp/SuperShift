package com.example.data.model

import com.example.data.local.CustomShiftTypeEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.ManualOtLogEntity
import com.example.data.local.UserCustomShiftPatternEntity
import java.util.Locale
import kotlin.math.min
import org.json.JSONArray
import org.json.JSONObject

object DeveloperConfig {
  const val DEVELOPER_EMAIL = "byqapp@gmail.com"
  const val OWNER_DISPLAY_NAME = "Owner Developer (byQ)"

  fun isOwnerEmail(email: String?): Boolean =
    email?.trim()?.equals(DEVELOPER_EMAIL, ignoreCase = true) == true
}

object ShiftOverrideCodec {
  const val CUSTOM_PREFIX = "CUSTOM:"

  fun encodeCustom(cloudId: String): String = "$CUSTOM_PREFIX$cloudId"

  fun extractCustomId(raw: String?): String? =
    if (raw != null && raw.startsWith(CUSTOM_PREFIX)) {
      raw.removePrefix(CUSTOM_PREFIX).takeIf { it.isNotBlank() }
    } else {
      null
    }
}

enum class ShiftPatternSystem(
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  SHIFT_4_2(
    label = "Shift 4-2 (12 Jam)",
    shortLabel = "4-2 (12j)",
    description = "2 Pagi (07–19) • 2 Malam (19–07) • 2 Off (termasuk 4j OT/hari)",
  ),
  SHIFT_6_2(
    label = "Shift 6-2 (8 Jam)",
    shortLabel = "6-2 (8j)",
    description = "2 Pagi • 2 Sore • 2 Malam • 2 Off (Mulai Pagi Ke-1)",
  ),
  SHIFT_5_2(
    label = "Steady-Day (8j)",
    shortLabel = "Steady-Day (8j)",
    description = "Senin–Jumat 08:00–17:00 (8j) • Sabtu–Minggu Off • Auto OT",
  );

  companion object {
    fun fromNameOrDefault(name: String?): ShiftPatternSystem =
      entries.firstOrNull { it.name == name } ?: SHIFT_4_2
  }
}

enum class Shift62StartPhase(
  val indexInCycle: Int,
  val shiftType: ShiftType,
  val shortCode: String,
  val label: String,
) {
  PAGI_1(0, ShiftType.PAGI, "P1", "Pagi Hari ke-1"),
  PAGI_2(1, ShiftType.PAGI, "P2", "Pagi Hari ke-2"),
  SORE_1(2, ShiftType.SORE, "S1", "Sore Hari ke-1"),
  SORE_2(3, ShiftType.SORE, "S2", "Sore Hari ke-2"),
  MALAM_1(4, ShiftType.MALAM, "M1", "Malam Hari ke-1"),
  MALAM_2(5, ShiftType.MALAM, "M2", "Malam Hari ke-2"),
  OFF_1(6, ShiftType.OFF, "L1", "Off Hari ke-1"),
  OFF_2(7, ShiftType.OFF, "L2", "Off Hari ke-2");

  companion object {
    fun fromNameOrDefault(name: String?): Shift62StartPhase =
      entries.firstOrNull { it.name == name } ?: PAGI_1
  }
}

enum class OtCategory(
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  WORKDAY(
    label = "OT Hari Kerja Biasa",
    shortLabel = "Hari Kerja",
    description = "Lembur pada hari kerja reguler (Pagi / Sore / Malam)",
  ),
  REST_DAY(
    label = "OT Hari Istirahat (OFF)",
    shortLabel = "Hari OFF",
    description = "Lembur pada hari istirahat mingguan sesuai pola kerja",
  ),
  PUBLIC_HOLIDAY(
    label = "OT Hari Libur Resmi",
    shortLabel = "Libur Resmi",
    description = "Lembur pada hari libur nasional / tanggal merah resmi",
  ),
  COMPANY_SPECIAL(
    label = "OT Ketentuan Khusus",
    shortLabel = "Khusus PKB",
    description = "Kategori khusus kebijakan perusahaan / PKB / on-call",
  );

  companion object {
    fun fromNameOrDefault(name: String?): OtCategory =
      entries.firstOrNull { it.name == name } ?: WORKDAY
  }
}

enum class OtApprovalStatus(
  val label: String,
  val shortLabel: String,
) {
  APPROVED("Disetujui", "Disetujui"),
  PENDING("Menunggu Persetujuan", "Pending"),
  REJECTED("Ditolak", "Ditolak");

  companion object {
    fun fromNameOrDefault(name: String?): OtApprovalStatus =
      entries.firstOrNull { it.name == name } ?: APPROVED
  }
}

enum class OtLegalBasis(
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  PP_35_2021(
    label = "PP No. 35 Tahun 2021",
    shortLabel = "PP 35/2021",
    description = "Standar Kemnaker RI (1,5x/2x hari kerja; 2x-4x hari istirahat/libur)",
  ),
  PKB_PERUSAHAAN(
    label = "PKB / Peraturan Perusahaan",
    shortLabel = "PKB",
    description = "Mengikuti perjanjian kerja bersama dengan tarif khusus perusahaan yang diatur pengguna",
  ),
  CUSTOM(
    label = "Kustom / Perjanjian Kerja",
    shortLabel = "Kustom",
    description = "Tarif dan pembagi disesuaikan manual oleh pengguna",
  );

  companion object {
    fun fromNameOrDefault(name: String?): OtLegalBasis =
      entries.firstOrNull { it.name == name } ?: PP_35_2021
  }
}

enum class WorkTimePattern(
  val label: String,
  val shortLabel: String,
  val restTier1Hours: Double,
  val description: String,
) {
  FIVE_DAYS_40H(
    label = "5 Hari Kerja (40 Jam/Mgg)",
    shortLabel = "5 Hari (40j)",
    restTier1Hours = 8.0,
    description = "Istirahat/Libur: Jam 1–8 = 2x, Jam 9 = 3x, Jam 10+ = 4x",
  ),
  SIX_DAYS_40H(
    label = "6 Hari Kerja (40 Jam/Mgg)",
    shortLabel = "6 Hari (40j)",
    restTier1Hours = 7.0,
    description = "Istirahat/Libur: Jam 1–7 = 2x, Jam 8 = 3x, Jam 9+ = 4x",
  );

  companion object {
    fun fromNameOrDefault(name: String?): WorkTimePattern =
      entries.firstOrNull { it.name == name } ?: FIVE_DAYS_40H
  }
}

enum class OtWageComponentMode(
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  BASIC_PLUS_FIXED_ALLOWANCES(
    label = "Gaji Pokok + Tunjangan Tetap",
    shortLabel = "GP + Tunj. Tetap",
    description = "Sesuai komponen upah tetap bulanan menurut ketentuan",
  ),
  BASIC_SALARY_ONLY(
    label = "Gaji Pokok Saja",
    shortLabel = "Gaji Pokok",
    description = "Hanya menggunakan Gaji Pokok sebagai dasar pembagi",
  );

  companion object {
    fun fromNameOrDefault(name: String?): OtWageComponentMode =
      entries.firstOrNull { it.name == name } ?: BASIC_PLUS_FIXED_ALLOWANCES
  }
}

data class OtPolicyConfig(
  val legalBasis: OtLegalBasis = OtLegalBasis.PP_35_2021,
  val workTimePattern: WorkTimePattern = WorkTimePattern.FIVE_DAYS_40H,
  val hourlyDivisor: Int = 173,
  val wageComponentMode: OtWageComponentMode = OtWageComponentMode.BASIC_PLUS_FIXED_ALLOWANCES,
  val includePendingOtInCalculation: Boolean = true,
  val workdayFirstHourMultiplier: Double = 1.5,
  val workdayNextHoursMultiplier: Double = 2.0,
  val companySpecialMultiplier: Double = 2.0,
  val companyPolicyNote: String = "",
)

data class ManualOtComputedItem(
  val entity: ManualOtLogEntity,
  val category: OtCategory,
  val approvalStatus: OtApprovalStatus,
  val countedInPay: Boolean,
  val multiplierPoints: Double,
  val estimatedPay: Long,
  val formulaDetail: String,
)

data class DailyOtSummary(
  val workDate: ShiftDate,
  val entryCount: Int,
  val countedEntryCount: Int,
  val totalNetMinutes: Int,
  val totalEstimatedPay: Long,
  val categoryBreakdown: Map<OtCategory, OtCategoryTotal>,
  val items: List<ManualOtComputedItem>,
  val formulaSummary: String,
)

data class OtCategoryTotal(
  val category: OtCategory,
  val entryCount: Int,
  val totalMinutes: Int,
  val totalPay: Long,
)

sealed class OtValidationResult {
  data class Valid(val netMinutes: Int) : OtValidationResult()
  data class Invalid(val reason: String) : OtValidationResult()
}

enum class ShiftColorCategory(val label: String, val description: String) {
  PAGI("Hijau / Pagi", "Nuansa cerah untuk shift siang atau pagi"),
  SORE("Orange / Sore", "Nuansa sore untuk sistem 3 shift"),
  MALAM("Biru Indigo / Malam", "Nuansa malam atau shift larut"),
  OFF("Merah Rose / Libur", "Nuansa istirahat atau libur"),
  HOLIDAY("Amber Emas / Lembur", "Sorotan khusus shift lembur atau on-call");

  companion object {
    fun fromNameOrDefault(name: String?): ShiftColorCategory =
      entries.firstOrNull { it.name == name } ?: PAGI
  }
}

enum class ShiftHoursMode(val label: String, val description: String) {
  AUTO_SPLIT("Otomatis (8j Reguler + OT)", "Jam bersih ≤ 8 jam jadi reguler, sisanya otomatis OT"),
  MANUAL("Atur Manual Jam Reguler & OT", "Tentukan langsung jam reguler dan overtime"),
  FULL_OVERTIME("Full Overtime (100% OT)", "Semua jam kerja bersih dihitung sebagai overtime");

  companion object {
    fun fromNameOrDefault(name: String?): ShiftHoursMode =
      entries.firstOrNull { it.name == name } ?: AUTO_SPLIT
  }
}

enum class OvertimeRuleType(val label: String, val description: String) {
  WORKDAY_KEMNAKER("Hari Kerja (1,5x / 2x)", "Jam ke-1 = 1,5x, jam ke-2 dst = 2x (PP 35/2021)"),
  REST_OR_HOLIDAY_KEMNAKER("Hari Libur / Off (2x–4x)", "Jam 1–8 = 2x, Jam 9 = 3x, Jam 10+ = 4x"),
  NONE("Tanpa Lembur (0x)", "Tidak menghitung tarif lembur tambahan");

  companion object {
    fun fromNameOrDefault(name: String?): OvertimeRuleType =
      entries.firstOrNull { it.name == name } ?: WORKDAY_KEMNAKER
  }
}

fun CustomShiftTypeEntity.formattedTimeRange(): String {
  val startMin = startHour * 60 + startMinute
  val endMin = endHour * 60 + endMinute
  val suffix = if (endMin <= startMin) " (+1 hari)" else ""
  return "${formatMinutesAsClock(startMin)} – ${formatMinutesAsClock(endMin)}$suffix"
}

fun CustomShiftTypeEntity.netDurationMinutes(): Int {
  val startMin = startHour * 60 + startMinute
  val endMin = endHour * 60 + endMinute
  val raw = if (endMin > startMin) endMin - startMin else (endMin + 24 * 60) - startMin
  return (raw - breakMinutes.coerceAtLeast(0)).coerceAtLeast(0)
}

data class GlobalCustomShiftCycleSlot(
  val dayIndex: Int,
  val label: String,
  val code: String,
  val colorCategory: ShiftColorCategory,
  val isWorkDay: Boolean,
  val startMinutes: Int,
  val endMinutes: Int,
  val breakMinutes: Int = 0,
) {
  fun rawDurationMinutes(): Int {
    if (!isWorkDay) return 0
    val s = startMinutes.coerceIn(0, 1439)
    val e = endMinutes.coerceIn(0, 1439)
    return if (e > s) e - s else (e + 1440) - s
  }

  fun netDurationMinutes(): Int =
    if (!isWorkDay) 0 else (rawDurationMinutes() - breakMinutes.coerceAtLeast(0)).coerceAtLeast(0)

  fun formattedTimeRange(): String {
    if (!isWorkDay) return "Libur / Off"
    val s = startMinutes.coerceIn(0, 1439)
    val e = endMinutes.coerceIn(0, 1439)
    val suffix = if (e <= s) " (+1 hari)" else ""
    return "${formatMinutesAsClock(s)} – ${formatMinutesAsClock(e)}$suffix"
  }
}

object GlobalCustomShiftPatternCodec {
  const val MAX_CYCLE_DAYS = 14

  fun encodeCycle(slots: List<GlobalCustomShiftCycleSlot>): String {
    val arr = JSONArray()
    slots.take(MAX_CYCLE_DAYS).forEachIndexed { idx, slot ->
      val obj = JSONObject()
      obj.put("dayIndex", idx + 1)
      obj.put("label", slot.label.trim().take(24).ifBlank { if (slot.isWorkDay) "Kerja" else "Off" })
      obj.put("code", slot.code.trim().uppercase(Locale.US).take(3).ifBlank { if (slot.isWorkDay) "K" else "L" })
      obj.put("colorCategory", slot.colorCategory.name)
      obj.put("isWorkDay", slot.isWorkDay)
      obj.put("startMinutes", if (slot.isWorkDay) slot.startMinutes.coerceIn(0, 1439) else 0)
      obj.put("endMinutes", if (slot.isWorkDay) slot.endMinutes.coerceIn(0, 1439) else 0)
      obj.put("breakMinutes", if (slot.isWorkDay) slot.breakMinutes.coerceIn(0, 720) else 0)
      arr.put(obj)
    }
    return arr.toString()
  }

  fun decodeCycle(json: String): List<GlobalCustomShiftCycleSlot> {
    if (json.isBlank() || json.trim() == "[]") return emptyList()
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        val count = arr.length().coerceAtMost(MAX_CYCLE_DAYS)
        for (i in 0 until count) {
          val obj = arr.optJSONObject(i) ?: continue
          val isWork = obj.optBoolean("isWorkDay", true)
          val color =
            ShiftColorCategory.fromNameOrDefault(
              obj.optString("colorCategory", if (isWork) ShiftColorCategory.PAGI.name else ShiftColorCategory.OFF.name)
            )
          val label = obj.optString("label").ifBlank { if (isWork) color.label.substringBefore("/").trim() else "Off" }
          val code = obj.optString("code").ifBlank { if (isWork) "K" else "L" }
          val startMin = if (isWork) obj.optInt("startMinutes", 7 * 60).coerceIn(0, 1439) else 0
          val endMin = if (isWork) obj.optInt("endMinutes", 15 * 60).coerceIn(0, 1439) else 0
          val brkMin = if (isWork) obj.optInt("breakMinutes", 0).coerceIn(0, 720) else 0
          add(
            GlobalCustomShiftCycleSlot(
              dayIndex = obj.optInt("dayIndex", i + 1),
              label = label,
              code = code.uppercase(Locale.US).take(3),
              colorCategory = color,
              isWorkDay = isWork,
              startMinutes = startMin,
              endMinutes = endMin,
              breakMinutes = brkMin,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun resolveSlotForDate(
    entity: CustomShiftTypeEntity,
    rotationStartDate: ShiftDate,
    targetDate: ShiftDate,
  ): GlobalCustomShiftCycleSlot {
    val cycle = entity.effectiveCycleSlots()
    val diff = rotationStartDate.daysUntil(targetDate)
    val idx = Math.floorMod(diff, cycle.size)
    return cycle[idx]
  }

  fun preset42(): List<GlobalCustomShiftCycleSlot> =
    listOf(
      GlobalCustomShiftCycleSlot(1, "Pagi", "P1", ShiftColorCategory.PAGI, true, 7 * 60, 19 * 60, 0),
      GlobalCustomShiftCycleSlot(2, "Pagi", "P2", ShiftColorCategory.PAGI, true, 7 * 60, 19 * 60, 0),
      GlobalCustomShiftCycleSlot(3, "Malam", "M1", ShiftColorCategory.MALAM, true, 19 * 60, 7 * 60, 0),
      GlobalCustomShiftCycleSlot(4, "Malam", "M2", ShiftColorCategory.MALAM, true, 19 * 60, 7 * 60, 0),
      GlobalCustomShiftCycleSlot(5, "Off", "L1", ShiftColorCategory.OFF, false, 0, 0, 0),
      GlobalCustomShiftCycleSlot(6, "Off", "L2", ShiftColorCategory.OFF, false, 0, 0, 0),
    )

  fun preset62(): List<GlobalCustomShiftCycleSlot> =
    listOf(
      GlobalCustomShiftCycleSlot(1, "Pagi", "P1", ShiftColorCategory.PAGI, true, 7 * 60, 15 * 60, 0),
      GlobalCustomShiftCycleSlot(2, "Pagi", "P2", ShiftColorCategory.PAGI, true, 7 * 60, 15 * 60, 0),
      GlobalCustomShiftCycleSlot(3, "Sore", "S1", ShiftColorCategory.SORE, true, 15 * 60, 23 * 60, 0),
      GlobalCustomShiftCycleSlot(4, "Sore", "S2", ShiftColorCategory.SORE, true, 15 * 60, 23 * 60, 0),
      GlobalCustomShiftCycleSlot(5, "Malam", "M1", ShiftColorCategory.MALAM, true, 23 * 60, 7 * 60, 0),
      GlobalCustomShiftCycleSlot(6, "Malam", "M2", ShiftColorCategory.MALAM, true, 23 * 60, 7 * 60, 0),
      GlobalCustomShiftCycleSlot(7, "Off", "L1", ShiftColorCategory.OFF, false, 0, 0, 0),
      GlobalCustomShiftCycleSlot(8, "Off", "L2", ShiftColorCategory.OFF, false, 0, 0, 0),
    )

  fun preset52(): List<GlobalCustomShiftCycleSlot> =
    listOf(
      GlobalCustomShiftCycleSlot(1, "Pagi", "P", ShiftColorCategory.PAGI, true, 8 * 60, 17 * 60, 60),
      GlobalCustomShiftCycleSlot(2, "Pagi", "P", ShiftColorCategory.PAGI, true, 8 * 60, 17 * 60, 60),
      GlobalCustomShiftCycleSlot(3, "Pagi", "P", ShiftColorCategory.PAGI, true, 8 * 60, 17 * 60, 60),
      GlobalCustomShiftCycleSlot(4, "Pagi", "P", ShiftColorCategory.PAGI, true, 8 * 60, 17 * 60, 60),
      GlobalCustomShiftCycleSlot(5, "Pagi", "P", ShiftColorCategory.PAGI, true, 8 * 60, 17 * 60, 60),
      GlobalCustomShiftCycleSlot(6, "Off", "L", ShiftColorCategory.OFF, false, 0, 0, 0),
      GlobalCustomShiftCycleSlot(7, "Off", "L", ShiftColorCategory.OFF, false, 0, 0, 0),
    )

  fun preset31(): List<GlobalCustomShiftCycleSlot> =
    listOf(
      GlobalCustomShiftCycleSlot(1, "Pagi", "P", ShiftColorCategory.PAGI, true, 7 * 60, 15 * 60, 0),
      GlobalCustomShiftCycleSlot(2, "Sore", "S", ShiftColorCategory.SORE, true, 15 * 60, 23 * 60, 0),
      GlobalCustomShiftCycleSlot(3, "Malam", "M", ShiftColorCategory.MALAM, true, 23 * 60, 7 * 60, 0),
      GlobalCustomShiftCycleSlot(4, "Off", "L", ShiftColorCategory.OFF, false, 0, 0, 0),
    )
}

fun CustomShiftTypeEntity.hasMultiDayCycle(): Boolean =
  GlobalCustomShiftPatternCodec.decodeCycle(patternCycleJson).isNotEmpty()

fun CustomShiftTypeEntity.effectiveCycleSlots(): List<GlobalCustomShiftCycleSlot> {
  val decoded = GlobalCustomShiftPatternCodec.decodeCycle(patternCycleJson)
  if (decoded.isNotEmpty()) return decoded
  return listOf(
    GlobalCustomShiftCycleSlot(
      dayIndex = 1,
      label = name.ifBlank { if (isWorkDay) "Kerja" else "Off" },
      code = code.ifBlank { if (isWorkDay) "K" else "L" },
      colorCategory = ShiftColorCategory.fromNameOrDefault(colorCategory),
      isWorkDay = isWorkDay,
      startMinutes = if (isWorkDay) startHour * 60 + startMinute else 0,
      endMinutes = if (isWorkDay) endHour * 60 + endMinute else 0,
      breakMinutes = if (isWorkDay) breakMinutes.coerceAtLeast(0) else 0,
    )
  )
}

fun CustomShiftTypeEntity.summaryCycleText(): String {
  val slots = effectiveCycleSlots()
  return if (slots.size <= 1) {
    "${formattedTimeRange()} • Ist. $breakMinutes mnt"
  } else {
    val workCount = slots.count { it.isWorkDay }
    val offCount = slots.size - workCount
    "Siklus ${slots.size} hari ($workCount kerja, $offCount off)"
  }
}

enum class ShiftType(
  val code: String,
  val label: String,
  val shortLabel: String,
  val timeRange: String,
  val startHour: Int,
  val startMinute: Int,
  val regularHours: Int,
  val overtimeHours: Int,
) {
  PAGI(
    code = "P",
    label = "Shift Pagi",
    shortLabel = "Pagi",
    timeRange = "07:00 – 19:00",
    startHour = 7,
    startMinute = 0,
    regularHours = 8,
    overtimeHours = 4,
  ),
  SORE(
    code = "S",
    label = "Shift Sore",
    shortLabel = "Sore",
    timeRange = "15:00 – 23:00",
    startHour = 15,
    startMinute = 0,
    regularHours = 8,
    overtimeHours = 0,
  ),
  MALAM(
    code = "M",
    label = "Shift Malam",
    shortLabel = "Malam",
    timeRange = "19:00 – 07:00 (+1 hari)",
    startHour = 19,
    startMinute = 0,
    regularHours = 8,
    overtimeHours = 4,
  ),
  OFF(
    code = "L",
    label = "Off / Libur",
    shortLabel = "Off",
    timeRange = "Libur (0 jam)",
    startHour = 0,
    startMinute = 0,
    regularHours = 0,
    overtimeHours = 0,
  );

  val totalHours: Int
    get() = regularHours + overtimeHours

  companion object {
    fun fromNameOrDefault(name: String?): ShiftType =
      entries.firstOrNull { it.name == name } ?: OFF
  }
}

enum class AbsenceReason(val label: String, val shortLabel: String, val isPaid: Boolean) {
  CUTI("Cuti", "Cuti", true),
  SAKIT("Sakit", "Sakit", true),
  UNPAID("Unpaid Leave", "Unpaid", false);

  companion object {
    fun fromNameOrNull(name: String?): AbsenceReason? =
      when {
        name == null -> null
        name.startsWith(LeaveReasonCodec.SPECIAL_PREFIX) -> CUTI
        else -> entries.firstOrNull { it.name == name }
      }
  }
}

enum class SpecialLeaveType(
  val defaultDays: Int,
  val labelId: String,
  val labelEn: String,
  val shortLabelId: String,
  val shortLabelEn: String,
  val legalBasisId: String,
  val legalBasisEn: String,
) {
  MENIKAH(
    defaultDays = 3,
    labelId = "Cuti Menikah",
    labelEn = "Marriage Leave",
    shortLabelId = "Menikah",
    shortLabelEn = "Marriage",
    legalBasisId = "UU 13/2003 Ps. 93(4)(a) • Hak 3 hari",
    legalBasisEn = "Law 13/2003 Art. 93(4)(a) • 3 days",
  ),
  KELUARGA_INTI_MENINGGAL(
    defaultDays = 2,
    labelId = "Cuti Orang Tua / Keluarga Inti Meninggal",
    labelEn = "Bereavement (Parents / Immediate Family)",
    shortLabelId = "Keluarga Meninggal",
    shortLabelEn = "Bereavement",
    legalBasisId = "UU 13/2003 Ps. 93(4)(f) • Ortu/Mertua/Pasangan/Anak (2 hari)",
    legalBasisEn = "Law 13/2003 Art. 93(4)(f) • Parents/In-laws/Spouse/Child (2 days)",
  ),
  KELUARGA_SERUMAH_MENINGGAL(
    defaultDays = 1,
    labelId = "Cuti Anggota Keluarga Serumah Meninggal",
    labelEn = "Bereavement (Household Member)",
    shortLabelId = "Keluarga Serumah",
    shortLabelEn = "Household Loss",
    legalBasisId = "UU 13/2003 Ps. 93(4)(g) • Hak 1 hari",
    legalBasisEn = "Law 13/2003 Art. 93(4)(g) • 1 day",
  ),
  ISTRI_MELAHIRKAN(
    defaultDays = 2,
    labelId = "Cuti Istri Melahirkan / Keguguran",
    labelEn = "Paternity / Miscarriage Leave",
    shortLabelId = "Istri Melahirkan",
    shortLabelEn = "Paternity",
    legalBasisId = "UU 13/2003 Ps. 93(4)(e) • Hak 2 hari",
    legalBasisEn = "Law 13/2003 Art. 93(4)(e) • 2 days",
  ),
  MENIKAHKAN_ANAK(
    defaultDays = 2,
    labelId = "Cuti Menikahkan Anak",
    labelEn = "Child's Marriage Leave",
    shortLabelId = "Nikahkan Anak",
    shortLabelEn = "Child Marriage",
    legalBasisId = "UU 13/2003 Ps. 93(4)(b) • Hak 2 hari",
    legalBasisEn = "Law 13/2003 Art. 93(4)(b) • 2 days",
  ),
  KHITAN_BAPTIS_ANAK(
    defaultDays = 2,
    labelId = "Cuti Mengkhitankan / Membaptis Anak",
    labelEn = "Child Circumcision / Baptism Leave",
    shortLabelId = "Khitan / Baptis",
    shortLabelEn = "Circumcision/Baptism",
    legalBasisId = "UU 13/2003 Ps. 93(4)(c-d) • Hak 2 hari",
    legalBasisEn = "Law 13/2003 Art. 93(4)(c-d) • 2 days",
  ),
  MELAHIRKAN(
    defaultDays = 90,
    labelId = "Cuti Melahirkan / Persalinan",
    labelEn = "Maternity Leave",
    shortLabelId = "Melahirkan",
    shortLabelEn = "Maternity",
    legalBasisId = "UU 13/2003 Ps. 82 • Hak 3 bulan (90 hari)",
    legalBasisEn = "Law 13/2003 Art. 82 • 3 months (90 days)",
  ),
  HAID(
    defaultDays = 2,
    labelId = "Cuti Haid (Hari ke-1 & ke-2)",
    labelEn = "Menstrual Leave (Days 1–2)",
    shortLabelId = "Cuti Haid",
    shortLabelEn = "Menstrual",
    legalBasisId = "UU 13/2003 Ps. 81 • Hak 2 hari",
    legalBasisEn = "Law 13/2003 Art. 81 • 2 days",
  ),
  IBADAH_KEAGAMAAN(
    defaultDays = 1,
    labelId = "Cuti Ibadah Keagamaan / Haji",
    labelEn = "Religious Pilgrimage / Worship Leave",
    shortLabelId = "Ibadah / Haji",
    shortLabelEn = "Religious",
    legalBasisId = "UU 13/2003 Ps. 93(2)(e) • Sesuai ketentuan pelaksanaan",
    legalBasisEn = "Law 13/2003 Art. 93(2)(e) • As scheduled",
  );

  fun label(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

  fun shortLabel(isEnglish: Boolean): String = if (isEnglish) shortLabelEn else shortLabelId

  fun legalBasis(isEnglish: Boolean): String = if (isEnglish) legalBasisEn else legalBasisId

  companion object {
    fun fromNameOrNull(name: String?): SpecialLeaveType? =
      entries.firstOrNull { it.name == name }
  }
}

object LeaveReasonCodec {
  const val SPECIAL_PREFIX = "CUTI_KHUSUS:"

  fun encode(reason: AbsenceReason, specialLeaveType: SpecialLeaveType? = null): String =
    if (specialLeaveType != null) "$SPECIAL_PREFIX${specialLeaveType.name}"
    else reason.name

  fun parseSpecialLeaveType(rawReason: String?): SpecialLeaveType? {
    if (rawReason == null || !rawReason.startsWith(SPECIAL_PREFIX)) return null
    val key = rawReason.removePrefix(SPECIAL_PREFIX)
    return SpecialLeaveType.fromNameOrNull(key)
  }

  fun isAnnualLeave(rawReason: String?): Boolean = rawReason == AbsenceReason.CUTI.name

  fun isSpecialLeave(rawReason: String?): Boolean = parseSpecialLeaveType(rawReason) != null

  fun displayLabel(rawReason: String?, isEnglish: Boolean = false): String? {
    val special = parseSpecialLeaveType(rawReason)
    if (special != null) return special.label(isEnglish)
    return when (AbsenceReason.fromNameOrNull(rawReason)) {
      AbsenceReason.CUTI -> if (isEnglish) "Annual Leave" else "Cuti Tahunan"
      AbsenceReason.SAKIT -> if (isEnglish) "Sick" else "Sakit"
      AbsenceReason.UNPAID -> "Unpaid Leave"
      null -> null
    }
  }

  fun shortDisplayLabel(rawReason: String?, isEnglish: Boolean = false): String? {
    val special = parseSpecialLeaveType(rawReason)
    if (special != null) return special.shortLabel(isEnglish)
    return when (AbsenceReason.fromNameOrNull(rawReason)) {
      AbsenceReason.CUTI -> if (isEnglish) "Annual Leave" else "Cuti"
      AbsenceReason.SAKIT -> if (isEnglish) "Sick" else "Sakit"
      AbsenceReason.UNPAID -> "Unpaid"
      null -> null
    }
  }
}

enum class ScheduleHorizon(val months: Int, val label: String, val shortLabel: String) {
  ONE_MONTH(1, "1 Bulan", "1 Bln"),
  THREE_MONTHS(3, "3 Bulan", "3 Bln"),
  SIX_MONTHS(6, "6 Bulan", "6 Bln"),
  TWELVE_MONTHS(12, "12 Bulan", "12 Bln");

  companion object {
    fun fromMonths(months: Int): ScheduleHorizon =
      entries.firstOrNull { it.months == months } ?: THREE_MONTHS
  }
}

enum class AllowancePaymentType(val label: String, val shortLabel: String) {
  MONTHLY_FIXED("Tetap per Bulan", "Tetap/bln"),
  PER_ATTENDANCE_DAY("Per Hari Kehadiran", "Per hadir"),
  SHIFT_PREMIUM("Premi Shift (Sore & Malam)", "Premi Sore/Malam");

  companion object {
    fun fromNameOrDefault(name: String?): AllowancePaymentType =
      entries.firstOrNull { it.name == name } ?: MONTHLY_FIXED
  }
}

enum class ThemePreferenceMode(val label: String, val description: String) {
  AUTO_SYSTEM("Sesuai Pilihan & Sistem", "Menyesuaikan tema pilihan Anda & mode perangkat secara otomatis"),
  AUTO_TIME("Otomatis (Siang/Malam)", "Terang 06:00–17:59, Gelap 18:00–05:59"),
  DARK("Mode Gelap", "Tampilan gelap elegan menyesuaikan tema pilihan Anda"),
  LIGHT("Mode Terang", "Tampilan terang bersih menyesuaikan tema pilihan Anda");

  companion object {
    fun fromNameOrDefault(name: String?): ThemePreferenceMode =
      if (name == LIGHT.name) LIGHT else DARK
  }
}

enum class AppThemePreset(
  val label: String,
  val subtitle: String,
  val isPremiumOnly: Boolean,
) {
  DEFAULT("Default", "Tema standar pilihan pengguna", false),
  PASTEL("Pastel Color", "Pastel lembut & menenangkan", false),
  PINK("Pink", "Sakura & mawar elegan", false),
  GENZ("GenZ", "Violet elektrik & modern", false),
  MILLENIAL("Millenial", "Sage green & terracotta", false),
  FORREST("Forrest", "Hijau hutan & pinus alami", false),
  SMELTER("Smelter", "Baja industri & tembaga", false),
  WORKSHOP("Workshop", "Biru mekanik & kuning alat", false),
  PLANT("Plant", "Daun botani & segar", false),
  SILVER("Silver", "Perak metalik & monokrom elegan", false),
  INDUSTRIAL_COMMAND("Industrial Command", "Teknologi industri modern, baja gelap & amber presisi", true),
  PASTEL_DREAM("Pastel Dream", "Pastel glassmorphism lembut dengan keterbacaan tinggi", true),
  OBSIDIAN_YELLOW_GLASS("Obsidian Yellow Glass", "Dark glassmorphism hitam obsidian & kuning elektrik 120Hz", true);

  fun isLimitedPremiumTheme(): Boolean =
    this == INDUSTRIAL_COMMAND || this == PASTEL_DREAM || this == OBSIDIAN_YELLOW_GLASS

  companion object {
    fun fromNameOrDefault(name: String?): AppThemePreset =
      when (name?.trim()?.uppercase()) {
        INDUSTRIAL_COMMAND.name -> INDUSTRIAL_COMMAND
        PASTEL_DREAM.name -> PASTEL_DREAM
        OBSIDIAN_YELLOW_GLASS.name -> OBSIDIAN_YELLOW_GLASS
        else -> DEFAULT
      }
  }
}

data class LiquidGlassTransparencyLevels(
  val defaultLevel: Float = DEFAULT_STANDARD,
  val iosAuroraLevel: Float = DEFAULT_IOS_AURORA,
  val industrialCommandLevel: Float = DEFAULT_INDUSTRIAL,
  val pastelDreamLevel: Float = DEFAULT_PASTEL_DREAM,
  val obsidianYellowLevel: Float = DEFAULT_OBSIDIAN_YELLOW,
) {
  fun levelFor(preset: AppThemePreset, iosAuroraEnabled: Boolean): Float =
    when {
      iosAuroraEnabled -> iosAuroraLevel
      preset == AppThemePreset.INDUSTRIAL_COMMAND -> industrialCommandLevel
      preset == AppThemePreset.PASTEL_DREAM -> pastelDreamLevel
      preset == AppThemePreset.OBSIDIAN_YELLOW_GLASS -> obsidianYellowLevel
      else -> defaultLevel
    }.coerceIn(MIN_LEVEL, MAX_LEVEL)

  fun levelForKey(key: String): Float =
    when (key) {
      KEY_IOS_AURORA -> iosAuroraLevel
      KEY_INDUSTRIAL_COMMAND -> industrialCommandLevel
      KEY_PASTEL_DREAM -> pastelDreamLevel
      KEY_OBSIDIAN_YELLOW_GLASS -> obsidianYellowLevel
      else -> defaultLevel
    }.coerceIn(MIN_LEVEL, MAX_LEVEL)

  fun withLevelForKey(key: String, level: Float): LiquidGlassTransparencyLevels {
    val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    return when (key) {
      KEY_IOS_AURORA -> copy(iosAuroraLevel = clamped)
      KEY_INDUSTRIAL_COMMAND -> copy(industrialCommandLevel = clamped)
      KEY_PASTEL_DREAM -> copy(pastelDreamLevel = clamped)
      KEY_OBSIDIAN_YELLOW_GLASS -> copy(obsidianYellowLevel = clamped)
      else -> copy(defaultLevel = clamped)
    }
  }

  companion object {
    const val MIN_LEVEL = 0.0f
    const val MAX_LEVEL = 1.0f
    const val DEFAULT_STANDARD = 0.45f
    const val DEFAULT_IOS_AURORA = 0.42f
    const val DEFAULT_INDUSTRIAL = 0.40f
    const val DEFAULT_PASTEL_DREAM = 0.25f
    const val DEFAULT_OBSIDIAN_YELLOW = 0.42f

    const val KEY_DEFAULT = "DEFAULT"
    const val KEY_IOS_AURORA = "IOS_AURORA"
    const val KEY_INDUSTRIAL_COMMAND = "INDUSTRIAL_COMMAND"
    const val KEY_PASTEL_DREAM = "PASTEL_DREAM"
    const val KEY_OBSIDIAN_YELLOW_GLASS = "OBSIDIAN_YELLOW_GLASS"

    fun keyFor(preset: AppThemePreset, iosAuroraEnabled: Boolean): String =
      when {
        iosAuroraEnabled -> KEY_IOS_AURORA
        preset == AppThemePreset.INDUSTRIAL_COMMAND -> KEY_INDUSTRIAL_COMMAND
        preset == AppThemePreset.PASTEL_DREAM -> KEY_PASTEL_DREAM
        preset == AppThemePreset.OBSIDIAN_YELLOW_GLASS -> KEY_OBSIDIAN_YELLOW_GLASS
        else -> KEY_DEFAULT
      }
  }
}

enum class SuperShiftReminderSound(
  val id: String,
  val rawResName: String?,
  val labelId: String,
  val labelEn: String,
  val descId: String,
  val descEn: String,
) {
  AURORA_CHIME(
    id = "AURORA_CHIME",
    rawResName = "supershift_aurora_chime",
    labelId = "Aurora Chime",
    labelEn = "Aurora Chime",
    descId = "Nada kristal lembut khas SuperShift",
    descEn = "Signature crystal chime of SuperShift",
  ),
  COMMAND_PULSE(
    id = "COMMAND_PULSE",
    rawResName = "supershift_command_pulse",
    labelId = "Command Pulse",
    labelEn = "Command Pulse",
    descId = "Ketukan alarm tegas & modern untuk pengingat kerja",
    descEn = "Crisp tactical pulse for shift alertness",
  ),
  MORNING_BELL(
    id = "MORNING_BELL",
    rawResName = "supershift_morning_bell",
    labelId = "Morning Bell",
    labelEn = "Morning Bell",
    descId = "Lonceng cerah hangat untuk memulai hari kerja",
    descEn = "Bright warm bell to start your workday",
  ),
  DIGITAL_BEACON(
    id = "DIGITAL_BEACON",
    rawResName = "supershift_digital_beacon",
    labelId = "Digital Beacon",
    labelEn = "Digital Beacon",
    descId = "Sinyal alarm ganda berulang agar tidak terlewat",
    descEn = "Double-pulse alarm beacon you won't miss",
  ),
  PASTEL_HARP(
    id = "PASTEL_HARP",
    rawResName = "supershift_pastel_harp",
    labelId = "Pastel Harp",
    labelEn = "Pastel Harp",
    descId = "Arpeggio harpa halus nan menenangkan",
    descEn = "Gentle calming harp arpeggio",
  ),
  SYSTEM_DEFAULT(
    id = "SYSTEM_DEFAULT",
    rawResName = null,
    labelId = "Nada Bawaan Sistem",
    labelEn = "System Default Tone",
    descId = "Mengikuti nada notifikasi standar perangkat",
    descEn = "Uses your device default notification tone",
  );

  fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

  fun localizedDesc(isEnglish: Boolean): String = if (isEnglish) descEn else descId

  companion object {
    fun fromIdOrDefault(id: String?): SuperShiftReminderSound =
      entries.firstOrNull { it.id == id || it.name == id } ?: AURORA_CHIME
  }
}

enum class TextScaleOption(
  val label: String,
  val indonesianLabel: String,
  val scaleFactor: Float,
  val description: String,
) {
  SMALL("Small", "Kecil", 0.90f, "Ringkas & muat lebih banyak"),
  MEDIUM("Medium", "Sedang", 1.00f, "Ukuran standar seimbang"),
  BIG("Big", "Besar", 1.15f, "Tegas & lebih mudah dibaca");

  companion object {
    fun fromNameOrDefault(name: String?): TextScaleOption =
      entries.firstOrNull { it.name == name } ?: MEDIUM
  }
}

enum class AppLanguage(
  val code: String,
  val label: String,
  val nativeLabel: String,
) {
  INDONESIAN("id", "Bahasa Indonesia", "Indonesia"),
  ENGLISH("en", "English", "Inggris / English");

  companion object {
    fun fromNameOrDefault(name: String?): AppLanguage =
      entries.firstOrNull { it.name == name } ?: INDONESIAN
  }
}

enum class HomeHeroCardStyle {
  STANDARD,
  SMART_SHIFT_CONTROL;

  companion object {
    fun fromNameOrDefault(name: String?): HomeHeroCardStyle =
      entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: STANDARD
  }
}

object CustomShiftLimits {
  const val MIN_SLOTS = 2
  const val MAX_SLOTS = 6
  const val MAX_ACTIVE_PATTERNS = 4
  val VALID_CYCLES = listOf(1, 2, 3, 4, 5)
}

enum class CustomShiftTimeCategory(
  val code: String,
  val labelId: String,
  val labelEn: String,
  val isWorkDay: Boolean,
  val defaultStartMinutes: Int,
  val defaultEndMinutes: Int,
) {
  PAGI("P", "Pagi", "Morning", true, 7 * 60, 15 * 60),
  SORE("S", "Sore", "Afternoon", true, 15 * 60, 23 * 60),
  MALAM("M", "Malam", "Night", true, 23 * 60, 7 * 60),
  OFF("L", "Off", "Off", false, 0, 0);

  fun toShiftType(): ShiftType =
    when (this) {
      PAGI -> ShiftType.PAGI
      SORE -> ShiftType.SORE
      MALAM -> ShiftType.MALAM
      OFF -> ShiftType.OFF
    }

  fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

  companion object {
    fun fromNameOrDefault(name: String?): CustomShiftTimeCategory =
      entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: PAGI
  }
}

enum class CustomShiftGradientPreset(
  val id: String,
  val labelId: String,
  val labelEn: String,
  val startHex: Long,
  val endHex: Long,
) {
  EMERALD_DAWN("EMERALD_DAWN", "Zamrud Cerah", "Emerald Dawn", 0xFF059669L, 0xFF0EA5E9L),
  SKY_OCEAN("SKY_OCEAN", "Biru Samudra", "Ocean Blue", 0xFF0284C7L, 0xFF2563EBL),
  AMBER_SUNSET("AMBER_SUNSET", "Jingga Senja", "Amber Sunset", 0xFFD97706L, 0xFFEA580CL),
  INDIGO_NIGHT("INDIGO_NIGHT", "Indigo Malam", "Indigo Night", 0xFF3730A3L, 0xFF6D28D9L),
  VIOLET_PULSE("VIOLET_PULSE", "Ungu Neon", "Violet Pulse", 0xFF7C3AEDL, 0xFFDB2777L),
  CRIMSON_DUSK("CRIMSON_DUSK", "Merah Delima", "Crimson Dusk", 0xFFDC2626L, 0xFFBE185DL),
  TEAL_BREEZE("TEAL_BREEZE", "Toska Segar", "Teal Breeze", 0xFF0D9488L, 0xFF10B981L),
  SLATE_REST("SLATE_REST", "Abu Tenang", "Slate Rest", 0xFF475569L, 0xFF334155L);

  fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

  companion object {
    fun fromIdOrDefault(
      id: String?,
      fallbackCategory: CustomShiftTimeCategory = CustomShiftTimeCategory.PAGI,
    ): CustomShiftGradientPreset =
      entries.firstOrNull { it.id == id || it.name == id } ?: defaultForCategory(fallbackCategory)

    fun defaultForCategory(category: CustomShiftTimeCategory): CustomShiftGradientPreset =
      when (category) {
        CustomShiftTimeCategory.PAGI -> EMERALD_DAWN
        CustomShiftTimeCategory.SORE -> AMBER_SUNSET
        CustomShiftTimeCategory.MALAM -> INDIGO_NIGHT
        CustomShiftTimeCategory.OFF -> SLATE_REST
      }
  }
}

data class CustomShiftScheduleSlot(
  val orderIndex: Int,
  val timeCategory: CustomShiftTimeCategory,
  val startMinutes: Int,
  val endMinutes: Int,
  val gradientPreset: CustomShiftGradientPreset,
) {
  val isWorkDay: Boolean
    get() = timeCategory.isWorkDay

  fun rawDurationMinutes(): Int {
    if (!isWorkDay) return 0
    val s = startMinutes.coerceIn(0, 1439)
    val e = endMinutes.coerceIn(0, 1439)
    return if (e > s) e - s else (e + 1440) - s
  }

  fun formattedTimeRange(): String {
    if (!isWorkDay) return "Libur / Off"
    val s = startMinutes.coerceIn(0, 1439)
    val e = endMinutes.coerceIn(0, 1439)
    val suffix = if (e <= s) " (+1 hari)" else ""
    return "${formatMinutesAsClock(s)} – ${formatMinutesAsClock(e)}$suffix"
  }
}

data class UserCustomShiftSlotResolved(
  val patternId: String,
  val patternName: String,
  val slotIndex: Int, // 1-based within pattern
  val cycleIndex: Int, // 1-based within total cycleCount
  val timeCategory: CustomShiftTimeCategory,
  val startMinutes: Int,
  val endMinutes: Int,
  val gradientStartHex: Long,
  val gradientEndHex: Long,
  val timeRangeFormatted: String,
  val isWorkDay: Boolean,
  val regularHours: Double,
  val overtimeHours: Double,
)

data class UserCustomShiftPattern(
  val id: String,
  val ownerUid: String,
  val version: Int = 1,
  val name: String,
  val schedules: List<CustomShiftScheduleSlot>,
  val cycleCount: Int,
  val startDate: ShiftDate,
  val isApplied: Boolean,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val totalDays: Int
    get() = schedules.size.coerceAtLeast(1) * cycleCount.coerceAtLeast(1)

  val endDate: ShiftDate
    get() = startDate.plusDays(totalDays - 1)

  fun slotForDate(date: ShiftDate): Pair<Int, CustomShiftScheduleSlot>? {
    if (schedules.isEmpty()) return null
    val diff = startDate.daysUntil(date)
    if (diff < 0 || diff >= totalDays) return null
    val cycleIdx = (diff / schedules.size) + 1
    val slot = schedules[diff % schedules.size]
    return cycleIdx to slot
  }

  fun overlaps(other: UserCustomShiftPattern): Boolean {
    if (id == other.id) return false
    return startDate <= other.endDate && other.startDate <= endDate
  }

  fun toEntity(): UserCustomShiftPatternEntity =
    UserCustomShiftPatternEntity(
      id = id,
      ownerUid = ownerUid,
      version = version.coerceAtLeast(1),
      name = name,
      schedulesJson = CustomShiftCodec.encodeSlots(schedules),
      cycleCount = cycleCount,
      startDateIso = startDate.toIsoString(),
      isApplied = isApplied,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )
}

object CustomShiftCodec {
  fun encodeSlots(slots: List<CustomShiftScheduleSlot>): String {
    val arr = JSONArray()
    slots.forEachIndexed { idx, slot ->
      val obj = JSONObject()
      obj.put("orderIndex", idx + 1)
      obj.put("timeCategory", slot.timeCategory.name)
      obj.put("startMinutes", slot.startMinutes.coerceIn(0, 1439))
      obj.put("endMinutes", slot.endMinutes.coerceIn(0, 1439))
      obj.put("gradientPreset", slot.gradientPreset.id)
      arr.put(obj)
    }
    return arr.toString()
  }

  fun decodeSlots(json: String): List<CustomShiftScheduleSlot> {
    if (json.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val category = CustomShiftTimeCategory.fromNameOrDefault(obj.optString("timeCategory"))
          val startMin = obj.optInt("startMinutes", category.defaultStartMinutes).coerceIn(0, 1439)
          val endMin = obj.optInt("endMinutes", category.defaultEndMinutes).coerceIn(0, 1439)
          val gradient =
            CustomShiftGradientPreset.fromIdOrDefault(
              obj.optString("gradientPreset"),
              fallbackCategory = category,
            )
          add(
            CustomShiftScheduleSlot(
              orderIndex = obj.optInt("orderIndex", i + 1),
              timeCategory = category,
              startMinutes = if (category.isWorkDay) startMin else 0,
              endMinutes = if (category.isWorkDay) endMin else 0,
              gradientPreset = gradient,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}

fun UserCustomShiftPatternEntity.toDomain(): UserCustomShiftPattern {
  val parsedSlots = CustomShiftCodec.decodeSlots(schedulesJson)
  val start = ShiftDate.parseIso(startDateIso) ?: ShiftDate.today()
  return UserCustomShiftPattern(
    id = id,
    ownerUid = ownerUid,
    version = version.coerceAtLeast(1),
    name = name,
    schedules = parsedSlots,
    cycleCount = cycleCount.coerceIn(1, 5),
    startDate = start,
    isApplied = isApplied,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
  )
}

data class DayScheduleInfo(
  val date: ShiftDate,
  val patternShift: ShiftType,
  val effectiveShift: ShiftType,
  val customShift: CustomShiftTypeEntity? = null,
  val isOverridden: Boolean,
  val overrideNote: String,
  val holiday: HolidayEntity?,
  val attended: Boolean?,
  val absenceReason: AbsenceReason?,
  val specialLeaveType: SpecialLeaveType? = null,
  val startTimeMinutes: Int?,
  val endTimeMinutes: Int?,
  val breakMinutes: Int?,
  val hasReminder: Boolean,
  val isWithinHorizon: Boolean,
  val isToday: Boolean,
  val shiftPatternSystem: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
  val effectiveTimeRangeOverride: String? = null,
  val effectiveStartMinuteOverride: Int? = null,
  val effectiveRegularHoursOverride: Double? = null,
  val effectiveOvertimeHoursOverride: Double? = null,
  val manualOtEntries: List<ManualOtComputedItem> = emptyList(),
  val isCustomShiftMode: Boolean = false,
  val userCustomPatternSlot: UserCustomShiftSlotResolved? = null,
  val configured52StartMinutes: Int = DEFAULT_52_START_MINUTES,
  val configured52EndMinutes: Int = DEFAULT_52_END_MINUTES,
  val configured52BreakMinutes: Int = DEFAULT_52_BREAK_MINUTES,
  val globalCustomShiftName: String? = null,
  val globalCustomShiftCode: String? = null,
  val globalCustomColorCategory: ShiftColorCategory? = null,
  val globalCustomSlotStartMinutes: Int? = null,
  val globalCustomSlotEndMinutes: Int? = null,
) {
  fun effectiveAbsenceLabel(isEnglish: Boolean = false): String? =
    specialLeaveType?.label(isEnglish)
      ?: absenceReason?.let {
        when (it) {
          AbsenceReason.CUTI -> if (isEnglish) "Annual Leave" else "Cuti Tahunan"
          AbsenceReason.SAKIT -> if (isEnglish) "Sick" else "Sakit"
          AbsenceReason.UNPAID -> "Unpaid Leave"
        }
      }
  val isCustomShift: Boolean
    get() = customShift != null

  val effectiveGradientColors: Pair<Long, Long>?
    get() =
      if (customShift == null && !isOverridden && userCustomPatternSlot != null) {
        userCustomPatternSlot.gradientStartHex to userCustomPatternSlot.gradientEndHex
      } else {
        null
      }

  val isWorkingShift: Boolean
    get() =
      customShift?.isWorkDay
        ?: if (isOverridden) {
          effectiveShift != ShiftType.OFF
        } else {
          userCustomPatternSlot?.isWorkDay ?: (effectiveShift != ShiftType.OFF)
        }

  val effectiveShiftCode: String
    get() =
      customShift?.code?.take(2)?.ifBlank { "K" }
        ?: if (isOverridden) {
          effectiveShift.code
        } else {
          globalCustomShiftCode?.take(3)?.ifBlank { "K" }
            ?: userCustomPatternSlot?.timeCategory?.code
            ?: effectiveShift.code
        }

  val effectiveShiftLabel: String
    get() =
      customShift?.name
        ?: if (isOverridden) {
          effectiveShift.label
        } else {
          globalCustomShiftName
            ?: userCustomPatternSlot?.let { slot ->
              if (slot.isWorkDay) "Shift ${slot.timeCategory.labelId}" else "Off / Libur"
            } ?: effectiveShift.label
        }

  val effectiveShiftShortLabel: String
    get() =
      customShift?.name
        ?: if (isOverridden) {
          effectiveShift.shortLabel
        } else {
          globalCustomShiftName
            ?: userCustomPatternSlot?.timeCategory?.labelId
            ?: effectiveShift.shortLabel
        }

  val effectiveShiftTimeRange: String
    get() =
      customShift?.formattedTimeRange()
        ?: effectiveTimeRangeOverride
        ?: if (!isOverridden) userCustomPatternSlot?.timeRangeFormatted ?: effectiveShift.timeRange
        else effectiveShift.timeRange

  val effectiveStartHour: Int
    get() =
      customShift?.startHour
        ?: effectiveStartMinuteOverride?.div(60)
        ?: if (!isOverridden && userCustomPatternSlot != null) {
          if (userCustomPatternSlot.isWorkDay) userCustomPatternSlot.startMinutes / 60 else 0
        } else {
          effectiveShift.startHour
        }

  val effectiveStartMinute: Int
    get() =
      customShift?.startMinute
        ?: effectiveStartMinuteOverride?.mod(60)
        ?: if (!isOverridden && userCustomPatternSlot != null) {
          if (userCustomPatternSlot.isWorkDay) userCustomPatternSlot.startMinutes % 60 else 0
        } else {
          effectiveShift.startMinute
        }

  val effectiveRegularHours: Double
    get() =
      customShift?.regularHours
        ?: effectiveRegularHoursOverride
        ?: if (!isOverridden && userCustomPatternSlot != null) {
          userCustomPatternSlot.regularHours
        } else {
          effectiveShift.regularHours.toDouble()
        }

  val effectiveOvertimeHours: Double
    get() =
      customShift?.overtimeHours
        ?: effectiveOvertimeHoursOverride
        ?: if (!isOverridden && userCustomPatternSlot != null) {
          userCustomPatternSlot.overtimeHours
        } else {
          effectiveShift.overtimeHours.toDouble()
        }

  val effectiveColorCategory: ShiftColorCategory
    get() =
      customShift?.let { ShiftColorCategory.fromNameOrDefault(it.colorCategory) }
        ?: (if (!isOverridden) globalCustomColorCategory else null)
        ?: when (effectiveShift) {
          ShiftType.PAGI -> ShiftColorCategory.PAGI
          ShiftType.SORE -> ShiftColorCategory.SORE
          ShiftType.MALAM -> ShiftColorCategory.MALAM
          ShiftType.OFF -> ShiftColorCategory.OFF
        }

  val isOffOvertimeConfirmed: Boolean
    get() = isWithinHorizon && !isWorkingShift && attended == true

  val isHolidayWorkOvertime: Boolean
    get() =
      (shiftPatternSystem == ShiftPatternSystem.SHIFT_4_2 &&
        !isCustomShiftMode &&
        globalCustomShiftName == null &&
        isWithinHorizon &&
        holiday != null &&
        isWorkingShift) ||
        ((shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 || isCustomShiftMode || globalCustomShiftName != null) &&
          isWithinHorizon &&
          holiday != null &&
          attended == true)

  val manualOtCount: Int
    get() = manualOtEntries.size

  val manualOtTotalMinutes: Int
    get() = manualOtEntries.sumOf { it.entity.netMinutes }

  val net52WorkedMinutes: Int
    get() {
      val start = startTimeMinutes ?: configured52StartMinutes
      val end = endTimeMinutes ?: configured52EndMinutes
      val brk = (breakMinutes ?: configured52BreakMinutes).coerceAtLeast(0)
      val rawDuration = if (end > start) end - start else (end + 24 * 60) - start
      return (rawDuration - brk).coerceAtLeast(0)
    }

  val excessWorkedMinutesFor52: Int
    get() =
      if (shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 &&
        !isCustomShiftMode &&
        globalCustomShiftName == null &&
        isWithinHorizon &&
        attended == true &&
        holiday == null &&
        isWorkingShift
      ) {
        (net52WorkedMinutes - 8 * 60).coerceAtLeast(0)
      } else {
        0
      }

  val hasAnyOvertimeMarker: Boolean
    get() =
      manualOtEntries.isNotEmpty() ||
        isOffOvertimeConfirmed ||
        excessWorkedMinutesFor52 > 0 ||
        ((shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2 || isCustomShiftMode || globalCustomShiftName != null) &&
          holiday != null &&
          attended == true)

  val netOffWorkedMinutes: Int
    get() {
      val defStart =
        if (shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2) configured52StartMinutes
        else DEFAULT_OFF_START_MINUTES
      val defEnd =
        if (shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2) configured52EndMinutes
        else DEFAULT_OFF_END_MINUTES
      val defBrk =
        if (shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2) configured52BreakMinutes
        else DEFAULT_OFF_BREAK_MINUTES
      val start = startTimeMinutes ?: defStart
      val end = endTimeMinutes ?: defEnd
      val brk = (breakMinutes ?: defBrk).coerceAtLeast(0)
      val rawDuration = if (end > start) end - start else (end + 24 * 60) - start
      return (rawDuration - brk).coerceAtLeast(0)
    }

  companion object {
    const val DEFAULT_OFF_START_MINUTES = 7 * 60 // 07:00
    const val DEFAULT_OFF_END_MINUTES = 19 * 60  // 19:00
    const val DEFAULT_OFF_BREAK_MINUTES = 60     // 1 jam istirahat -> 11 jam OT bersih

    const val DEFAULT_52_START_MINUTES = 8 * 60  // 08:00
    const val DEFAULT_52_END_MINUTES = 17 * 60   // 17:00
    const val DEFAULT_52_BREAK_MINUTES = 60      // 1 jam istirahat -> 8 jam reguler bersih
  }
}

fun formatMinutesAsClock(totalMinutes: Int): String {
  val normalized = Math.floorMod(totalMinutes, 24 * 60)
  val h = normalized / 60
  val m = normalized % 60
  return String.format(Locale.US, "%02d:%02d", h, m)
}

fun formatDurationMinutes(totalMinutes: Int): String {
  val h = totalMinutes / 60
  val m = totalMinutes % 60
  return if (m == 0) "$h jam" else "$h jam $m mnt"
}

data class HorizonSummary(
  val horizon: ScheduleHorizon,
  val startDate: ShiftDate,
  val endDate: ShiftDate,
  val totalDays: Int,
  val pagiCount: Int,
  val soreCount: Int = 0,
  val malamCount: Int,
  val offCount: Int,
  val customShiftCount: Int = 0,
  val holidayWorkCount: Int,
)

data class AllowanceItemBreakdown(
  val name: String,
  val paymentType: AllowancePaymentType,
  val unitAmount: Long,
  val totalAmount: Long,
)

data class DailyReportRow(
  val date: ShiftDate,
  val shiftLabel: String,
  val statusLabel: String,
  val timeDetail: String,
  val regularHours: Double,
  val overtimeHours: Double,
  val note: String,
  val otCategoryLabel: String = "",
  val otFormula: String = "",
)

data class MonthlyReportSummary(
  val yearMonth: ShiftYearMonth,
  val periodStartDate: ShiftDate,
  val periodEndDate: ShiftDate,
  val cutoffDay: Int,
  val isFutureMonth: Boolean,
  val totalScheduledWorkDays: Int,
  val confirmedPresentDays: Int,
  val confirmedPagiDays: Int,
  val confirmedSoreDays: Int = 0,
  val confirmedMalamDays: Int,
  val scheduledOffDays: Int = 0,
  val confirmedCustomShiftDays: Int = 0,
  val confirmedShiftPremiumDays: Int = 0,
  val unconfirmedManualOtCount: Int = 0,
  val confirmedNormalWorkDays: Int,
  val confirmedHolidayWorkDays: Int,
  val confirmedOffOvertimeDays: Int,
  val unconfirmedWorkDays: Int,
  val regularHours: Int,
  val normalOvertimeHours: Int,
  val holidayOvertimeHours: Int,
  val offOvertimeMinutes: Int,
  val totalOvertimeMinutes: Int,
  val totalWorkedMinutes: Int,
  val cutiDays: Int,
  val annualLeaveDays: Int = cutiDays,
  val specialLeaveDays: Int = 0,
  val sakitDays: Int,
  val unpaidDays: Int,
  val basicSalary: Long,
  val fixedMonthlyAllowance: Long,
  val attendanceAllowanceTotal: Long,
  val totalAllowance: Long,
  val allowanceBreakdown: List<AllowanceItemBreakdown>,
  val hourlyWage: Double,
  val normalOvertimePay: Long,
  val holidayOvertimePay: Long,
  val offOvertimePay: Long,
  val totalOvertimePay: Long,
  val unpaidDeduction: Long,
  val grossPay: Long,
  val bpjsKesehatanDeduction: Long,
  val bpjsJhtDeduction: Long,
  val bpjsJpDeduction: Long,
  val pph21Deduction: Long,
  val totalTaxAndBpjsDeduction: Long,
  val estimatedTakeHomePay: Long,
  val dailyRows: List<DailyReportRow>,
  val shiftPatternSystem: ShiftPatternSystem = ShiftPatternSystem.SHIFT_4_2,
  val otCategoryBreakdown: Map<OtCategory, OtCategoryTotal> = emptyMap(),
  val manualOtItems: List<ManualOtComputedItem> = emptyList(),
  val dailyOtSummaries: List<DailyOtSummary> = emptyList(),
  val appliedPolicyDescription: String = "",
)

data class DeveloperStatsSummary(
  val totalRegisteredUsers: Int = 0,
  val activeLast7Days: Int = 0,
  val totalDonors: Int = 0,
  val totalDonationTransactions: Int = 0,
  val salaryFeatureEnabledUsers: Int = 0,
  val scheduleOnlyUsers: Int = 0,
  val bpjsOrPphUsers: Int = 0,
  val customShiftTypesCount: Int = 0,
  val horizonDistribution: Map<Int, Int> = emptyMap(),
  val themeDistribution: Map<String, Int> = emptyMap(),
  val fetchedAtLabel: String = "",
  val isCloudBacked: Boolean = false,
  val statusMessage: String = "",
)
