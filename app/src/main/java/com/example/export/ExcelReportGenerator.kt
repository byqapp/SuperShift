package com.example.export

import com.example.data.local.UserSettings
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.OtCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.formatRupiah
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Menghasilkan file Excel (.xlsx / OOXML SpreadsheetML) murni di Android tanpa pustaka eksternal berat.
 * Berisi 3 worksheet: Ringkasan, Rincian OT & Rumus, dan Rekap Harian.
 */
object ExcelReportGenerator {

  fun defaultFileName(
    report: MonthlyReportSummary,
    showSalaryFeatures: Boolean = true,
  ): String {
    val monthStr = report.yearMonth.month.toString().padStart(2, '0')
    val prefix = if (showSalaryFeatures) "LaporanOT_Gaji" else "RekapShift_OT"
    return "${prefix}_SuperShift_${report.yearMonth.year}_$monthStr.xlsx"
  }

  fun writeReportXlsx(
    report: MonthlyReportSummary,
    settings: UserSettings,
    outputStream: OutputStream,
  ) {
    val sheet1Rows = buildSummarySheetRows(report, settings)
    val sheet2Rows = buildOtBreakdownSheetRows(report, settings)
    val sheet3Rows = buildDailyRecapSheetRows(report, settings)

    ZipOutputStream(outputStream, StandardCharsets.UTF_8).use { zip ->
      writeEntry(zip, "[Content_Types].xml", contentTypesXml())
      writeEntry(zip, "_rels/.rels", rootRelsXml())
      writeEntry(zip, "xl/workbook.xml", workbookXml())
      writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
      writeEntry(zip, "xl/styles.xml", stylesXml())
      writeEntry(zip, "xl/worksheets/sheet1.xml", buildWorksheetXml(sheet1Rows))
      writeEntry(zip, "xl/worksheets/sheet2.xml", buildWorksheetXml(sheet2Rows))
      writeEntry(zip, "xl/worksheets/sheet3.xml", buildWorksheetXml(sheet3Rows))
      zip.finish()
    }
    outputStream.flush()
  }

  private sealed interface CellVal {
    data class Str(val value: String, val bold: Boolean = false) : CellVal
    data class Num(val value: Number, val bold: Boolean = false) : CellVal
  }

  private fun buildSummarySheetRows(
    report: MonthlyReportSummary,
    settings: UserSettings,
  ): List<List<CellVal>> {
    val rows = mutableListOf<List<CellVal>>()
    val patternLabel = report.shiftPatternSystem.label
    val employeeName = settings.userName.ifBlank { "Karyawan Shift" }

    rows += listOf(CellVal.Str("SuperShift — Laporan Bulanan & Rekap Lembur", bold = true))
    rows += listOf(CellVal.Str("Nama Karyawan"), CellVal.Str(employeeName))
    rows += listOf(CellVal.Str("Pola Shift"), CellVal.Str(patternLabel))
    rows += listOf(
      CellVal.Str("Periode Laporan"),
      CellVal.Str("${report.periodStartDate.formatIndonesianShort()} – ${report.periodEndDate.formatIndonesianShort()} (Cut-off tgl ${report.cutoffDay})"),
    )
    rows += listOf(CellVal.Str("Dicetak"), CellVal.Str(ShiftDate.today().formatIndonesianShort()))
    if (report.appliedPolicyDescription.isNotBlank()) {
      rows += listOf(CellVal.Str("Kebijakan OT"), CellVal.Str(report.appliedPolicyDescription))
    }
    rows.add(emptyList())

    rows += listOf(CellVal.Str("RINGKASAN HARI SHIFT", bold = true), CellVal.Str("Jumlah Hari", bold = true))
    rows += listOf(CellVal.Str("Shift Pagi"), CellVal.Num(report.confirmedPagiDays))
    if (report.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 || report.confirmedSoreDays > 0) {
      rows += listOf(CellVal.Str("Shift Sore"), CellVal.Num(report.confirmedSoreDays))
    }
    rows += listOf(CellVal.Str("Shift Malam"), CellVal.Num(report.confirmedMalamDays))
    rows += listOf(CellVal.Str("Hari OFF / Libur Pola"), CellVal.Num(report.scheduledOffDays))
    if (report.confirmedCustomShiftDays > 0) {
      rows += listOf(CellVal.Str("Shift Kustom"), CellVal.Num(report.confirmedCustomShiftDays))
    }
    rows += listOf(CellVal.Str("Cuti / Sakit / Unpaid"), CellVal.Str("${report.cutiDays} / ${report.sakitDays} / ${report.unpaidDays}"))
    rows.add(emptyList())

    rows += listOf(
      CellVal.Str("REKAP LEMBUR (OT) PER KATEGORI", bold = true),
      CellVal.Str("Catatan", bold = true),
      CellVal.Str("Durasi (Menit)", bold = true),
      CellVal.Str("Durasi (Jam)", bold = true),
      CellVal.Str("Estimasi Upah OT (Rp)", bold = true),
    )

    if (report.otCategoryBreakdown.isNotEmpty()) {
      for (cat in OtCategory.entries) {
        val tot = report.otCategoryBreakdown[cat]
        val cnt = tot?.entryCount ?: 0
        val mins = tot?.totalMinutes ?: 0
        val pay = tot?.totalPay ?: 0L
        rows += listOf(
          CellVal.Str(cat.label),
          CellVal.Num(cnt),
          CellVal.Num(mins),
          CellVal.Num(round2(mins / 60.0)),
          CellVal.Num(if (settings.showSalaryFeatures) pay else 0L),
        )
      }
    } else {
      rows += listOf(
        CellVal.Str("OT Hari Kerja Biasa"),
        CellVal.Num(report.confirmedNormalWorkDays),
        CellVal.Num(report.normalOvertimeHours * 60),
        CellVal.Num(report.normalOvertimeHours),
        CellVal.Num(if (settings.showSalaryFeatures) report.normalOvertimePay else 0L),
      )
      rows += listOf(
        CellVal.Str("OT Hari Libur Resmi"),
        CellVal.Num(report.confirmedHolidayWorkDays),
        CellVal.Num(report.holidayOvertimeHours * 60),
        CellVal.Num(report.holidayOvertimeHours),
        CellVal.Num(if (settings.showSalaryFeatures) report.holidayOvertimePay else 0L),
      )
      rows += listOf(
        CellVal.Str("OT Hari Istirahat (OFF)"),
        CellVal.Num(report.confirmedOffOvertimeDays),
        CellVal.Num(report.offOvertimeMinutes),
        CellVal.Num(round2(report.offOvertimeMinutes / 60.0)),
        CellVal.Num(if (settings.showSalaryFeatures) report.offOvertimePay else 0L),
      )
    }

    rows += listOf(
      CellVal.Str("TOTAL LEMBUR (OT)", bold = true),
      CellVal.Str(formatDurationMinutes(report.totalOvertimeMinutes), bold = true),
      CellVal.Num(report.totalOvertimeMinutes, bold = true),
      CellVal.Num(round2(report.totalOvertimeMinutes / 60.0), bold = true),
      CellVal.Num(if (settings.showSalaryFeatures) report.totalOvertimePay else 0L, bold = true),
    )

    if (settings.showSalaryFeatures) {
      rows.add(emptyList())
      rows += listOf(CellVal.Str("RINGKASAN GAJI & POTONGAN", bold = true), CellVal.Str("Nominal (Rp)", bold = true))
      rows += listOf(CellVal.Str("Gaji Pokok"), CellVal.Num(report.basicSalary))
      rows += listOf(CellVal.Str("Upah Sejam Dasar OT"), CellVal.Num(round2(report.hourlyWage)))
      rows += listOf(CellVal.Str("Total Tunjangan"), CellVal.Num(report.totalAllowance))
      rows += listOf(CellVal.Str("Total Upah Lembur (OT)"), CellVal.Num(report.totalOvertimePay))
      if (report.unpaidDeduction > 0L) {
        rows += listOf(CellVal.Str("Potongan Unpaid Leave"), CellVal.Num(-report.unpaidDeduction))
      }
      rows += listOf(CellVal.Str("Penghasilan Bruto"), CellVal.Num(report.grossPay, bold = true))
      if (report.bpjsKesehatanDeduction > 0L) rows += listOf(CellVal.Str("BPJS Kesehatan (1%)"), CellVal.Num(-report.bpjsKesehatanDeduction))
      if (report.bpjsJhtDeduction > 0L) rows += listOf(CellVal.Str("BPJS JHT (2%)"), CellVal.Num(-report.bpjsJhtDeduction))
      if (report.bpjsJpDeduction > 0L) rows += listOf(CellVal.Str("BPJS JP (1%)"), CellVal.Num(-report.bpjsJpDeduction))
      if (report.pph21Deduction > 0L) rows += listOf(CellVal.Str("PPh 21"), CellVal.Num(-report.pph21Deduction))
      rows += listOf(CellVal.Str("Estimasi Take-Home Pay", bold = true), CellVal.Num(report.estimatedTakeHomePay, bold = true))
    }
    return rows
  }

  private fun buildOtBreakdownSheetRows(
    report: MonthlyReportSummary,
    settings: UserSettings,
  ): List<List<CellVal>> {
    val rows = mutableListOf<List<CellVal>>()
    rows += listOf(
      CellVal.Str("Tgl Kerja Awal", bold = true),
      CellVal.Str("Tgl Mulai OT", bold = true),
      CellVal.Str("Jam Mulai", bold = true),
      CellVal.Str("Tgl Selesai OT", bold = true),
      CellVal.Str("Jam Selesai", bold = true),
      CellVal.Str("Istirahat (mnt)", bold = true),
      CellVal.Str("Durasi Bersih (mnt)", bold = true),
      CellVal.Str("Durasi Bersih (jam)", bold = true),
      CellVal.Str("Kategori OT", bold = true),
      CellVal.Str("Status", bold = true),
      CellVal.Str("Alasan OT", bold = true),
      CellVal.Str("Poin Pengali", bold = true),
      CellVal.Str("Estimasi Upah (Rp)", bold = true),
      CellVal.Str("Rincian Rumus", bold = true),
    )

    report.manualOtItems.forEach { item ->
      val e = item.entity
      rows += listOf(
        CellVal.Str(e.workDateIso),
        CellVal.Str(e.otStartDateIso),
        CellVal.Str(formatMinutesAsClock(e.startTimeMinutes)),
        CellVal.Str(e.endDateIso),
        CellVal.Str(formatMinutesAsClock(e.endTimeMinutes)),
        CellVal.Num(e.breakMinutes),
        CellVal.Num(e.netMinutes),
        CellVal.Num(round2(e.netMinutes / 60.0)),
        CellVal.Str(item.category.label),
        CellVal.Str(item.approvalStatus.label),
        CellVal.Str(e.reason),
        CellVal.Num(round2(item.multiplierPoints)),
        CellVal.Num(if (settings.showSalaryFeatures) item.estimatedPay else 0L),
        CellVal.Str(item.formulaDetail),
      )
    }

    if (report.manualOtItems.isEmpty()) {
      rows += listOf(CellVal.Str("Belum ada catatan OT manual pada periode ini."))
    }
    return rows
  }

  private fun buildDailyRecapSheetRows(
    report: MonthlyReportSummary,
    settings: UserSettings,
  ): List<List<CellVal>> {
    val rows = mutableListOf<List<CellVal>>()
    rows += listOf(
      CellVal.Str("Tanggal", bold = true),
      CellVal.Str("Shift", bold = true),
      CellVal.Str("Jam Kerja / OT", bold = true),
      CellVal.Str("Jam Reguler", bold = true),
      CellVal.Str("Jam OT", bold = true),
      CellVal.Str("Status", bold = true),
      CellVal.Str("Kategori OT", bold = true),
      CellVal.Str("Rumus / Catatan", bold = true),
    )
    report.dailyRows.forEach { r ->
      val extraNote =
        listOfNotNull(
          r.note.takeIf { it.isNotBlank() },
          r.otFormula.takeIf { it.isNotBlank() && settings.showSalaryFeatures },
        ).joinToString(" | ")
      rows += listOf(
        CellVal.Str(r.date.toIsoString()),
        CellVal.Str(r.shiftLabel),
        CellVal.Str(r.timeDetail),
        CellVal.Num(round2(r.regularHours)),
        CellVal.Num(round2(r.overtimeHours)),
        CellVal.Str(r.statusLabel),
        CellVal.Str(r.otCategoryLabel),
        CellVal.Str(extraNote),
      )
    }
    return rows
  }

  private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0

  private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
    zip.putNextEntry(ZipEntry(name))
    zip.write(content.toByteArray(StandardCharsets.UTF_8))
    zip.closeEntry()
  }

  private fun escapeXml(raw: String): String =
    buildString(raw.length) {
      raw.forEach { ch ->
        when (ch) {
          '&' -> append("&amp;")
          '<' -> append("&lt;")
          '>' -> append("&gt;")
          '"' -> append("&quot;")
          '\'' -> append("&apos;")
          else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') append(ch)
        }
      }
    }

  private fun colRef(colIndex: Int, rowNumber1Based: Int): String {
    var n = colIndex + 1
    val sb = StringBuilder()
    while (n > 0) {
      val rem = (n - 1) % 26
      sb.append(('A'.code + rem).toChar())
      n = (n - 1) / 26
    }
    return sb.reverse().toString() + rowNumber1Based.toString()
  }

  private fun buildWorksheetXml(rows: List<List<CellVal>>): String =
    buildString {
      append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
      append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
      append("<sheetData>")
      rows.forEachIndexed { rIdx, row ->
        val rowNum = rIdx + 1
        append("""<row r="$rowNum">""")
        row.forEachIndexed { cIdx, cell ->
          val ref = colRef(cIdx, rowNum)
          when (cell) {
            is CellVal.Str -> {
              val styleAttr = if (cell.bold) """ s="1"""" else ""
              append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${escapeXml(cell.value)}</t></is></c>""")
            }
            is CellVal.Num -> {
              val styleAttr = if (cell.bold) """ s="1"""" else ""
              val formatted =
                when (val num = cell.value) {
                  is Double -> String.format(Locale.US, "%.2f", num)
                  is Float -> String.format(Locale.US, "%.2f", num)
                  else -> num.toString()
                }
              append("""<c r="$ref"$styleAttr><v>$formatted</v></c>""")
            }
          }
        }
        append("</row>")
      }
      append("</sheetData></worksheet>")
    }

  private fun contentTypesXml(): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>""".trimIndent()

  private fun rootRelsXml(): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".trimIndent()

  private fun workbookXml(): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Ringkasan" sheetId="1" r:id="rId1"/>
    <sheet name="Rincian OT &amp; Rumus" sheetId="2" r:id="rId2"/>
    <sheet name="Rekap Harian" sheetId="3" r:id="rId3"/>
  </sheets>
</workbook>""".trimIndent()

  private fun workbookRelsXml(): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""".trimIndent()

  private fun stylesXml(): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>""".trimIndent()
}
