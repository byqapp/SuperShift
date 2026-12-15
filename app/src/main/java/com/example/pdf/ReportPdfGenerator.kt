package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.local.UserSettings
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.OtCategory
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.data.model.formatRupiah
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale

object ReportPdfGenerator {
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_X = 36f
  private const val MARGIN_TOP = 36f
  private const val MARGIN_BOTTOM = 42f
  private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

  fun defaultFileName(
    report: MonthlyReportSummary,
    showSalaryFeatures: Boolean = true,
  ): String {
    val monthStr = report.yearMonth.month.toString().padStart(2, '0')
    val prefix = if (showSalaryFeatures) "SlipGaji" else "RekapShift"
    return "${prefix}_SuperShift_${report.yearMonth.year}_$monthStr.pdf"
  }

  fun writeReportPdf(
    report: MonthlyReportSummary,
    settings: UserSettings,
    outputStream: OutputStream,
  ) {
    val document = buildPdfDocument(report, settings)
    try {
      document.writeTo(outputStream)
      outputStream.flush()
    } finally {
      document.close()
    }
  }

  fun printReportPdf(
    context: Context,
    report: MonthlyReportSummary,
    settings: UserSettings,
  ) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val showSalary = settings.showSalaryFeatures
    val jobName =
      if (showSalary) "SuperShift Slip Gaji ${report.yearMonth.formatIndonesian()}"
      else "SuperShift Rekap Jadwal ${report.yearMonth.formatIndonesian()}"
    val adapter =
      object : PrintDocumentAdapter() {
        private var pdfDocument: PdfDocument? = null

        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes?,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback?,
          extras: Bundle?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
          }
          pdfDocument?.close()
          pdfDocument = buildPdfDocument(report, settings)
          val pageCount = pdfDocument?.pages?.size ?: 1
          val info =
            PrintDocumentInfo.Builder(defaultFileName(report, showSalary))
              .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
              .setPageCount(pageCount)
              .build()
          callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>?,
          destination: ParcelFileDescriptor?,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback?.onWriteCancelled()
            pdfDocument?.close()
            pdfDocument = null
            return
          }
          val doc = pdfDocument ?: buildPdfDocument(report, settings)
          try {
            if (destination != null) {
              FileOutputStream(destination.fileDescriptor).use { out ->
                doc.writeTo(out)
                out.flush()
              }
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback?.onWriteFailed(e.message ?: "Gagal menulis PDF")
          } finally {
            doc.close()
            pdfDocument = null
          }
        }

        override fun onFinish() {
          pdfDocument?.close()
          pdfDocument = null
        }
      }

    printManager.print(
      jobName,
      adapter,
      PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
        .build(),
    )
  }

  fun buildPdfDocument(
    report: MonthlyReportSummary,
    settings: UserSettings,
  ): PdfDocument {
    val document = PdfDocument()
    var pageNumber = 1
    var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas = page.canvas
    var y = MARGIN_TOP

    val paintTitle =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintSubHeader =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintSection =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintBody =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintBodyBold =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintMuted =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintLine =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2E8F0")
        strokeWidth = 1f
      }
    val paintAccentFill =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
      }

    val showSalary = settings.showSalaryFeatures

    fun startNewPage(): Canvas {
      drawFooter(canvas, pageNumber, paintMuted, paintLine, showSalary)
      document.finishPage(page)
      pageNumber++
      page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      y = MARGIN_TOP
      return page.canvas
    }

    fun ensureSpace(neededHeight: Float) {
      if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
        canvas = startNewPage()
      }
    }

    // 1. Header Banner
    paintAccentFill.color = Color.parseColor("#0F172A")
    val headerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 74f)
    canvas.drawRoundRect(headerRect, 10f, 10f, paintAccentFill)

    val bannerTitle =
      if (showSalary) "SuperShift — Slip Gaji & Rekap Kehadiran"
      else "SuperShift — Rekap Jadwal & Kehadiran"
    canvas.drawText(bannerTitle, MARGIN_X + 16f, y + 26f, paintTitle)
    val periodText =
      "Periode: ${report.periodStartDate.formatIndonesianShort()} – ${report.periodEndDate.formatIndonesianShort()} (Cut-off ${report.cutoffDay} • ${report.shiftPatternSystem.shortLabel})"
    canvas.drawText(periodText, MARGIN_X + 16f, y + 44f, paintSubHeader)
    val employeeName = settings.userName.ifBlank { "Karyawan Shift" }
    val ageInfo = settings.userAge.takeIf { it.isNotBlank() }?.let { " ($it thn)" }.orEmpty()
    val printedDate = ShiftDate.today().formatIndonesianShort()
    canvas.drawText("Nama: $employeeName$ageInfo   •   Dicetak: $printedDate", MARGIN_X + 16f, y + 60f, paintSubHeader)
    y += 88f

    if (showSalary) {
      // 2. Take-Home Pay Hero Summary Box
      paintAccentFill.color = Color.parseColor("#ECFDF5")
      val heroRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 54f)
      canvas.drawRoundRect(heroRect, 8f, 8f, paintAccentFill)
      val paintEmeraldBorder =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#059669")
          style = Paint.Style.STROKE
          strokeWidth = 1.2f
        }
      canvas.drawRoundRect(heroRect, 8f, 8f, paintEmeraldBorder)

      val paintEmeraldLabel =
        Paint(paintBodyBold).apply {
          color = Color.parseColor("#065F46")
          textSize = 9.5f
        }
      val paintEmeraldValue =
        Paint(paintTitle).apply {
          color = Color.parseColor("#047857")
          textSize = 18f
          textAlign = Paint.Align.RIGHT
        }
      canvas.drawText(
        if (report.totalTaxAndBpjsDeduction > 0L) "ESTIMASI TAKE-HOME PAY" else "ESTIMASI TOTAL GAJI",
        MARGIN_X + 14f,
        y + 22f,
        paintEmeraldLabel,
      )
      canvas.drawText(
        "Upah Sejam OT: ${formatRupiah(report.hourlyWage)}/jam (÷${settings.otPolicy.hourlyDivisor})",
        MARGIN_X + 14f,
        y + 39f,
        paintMuted,
      )
      canvas.drawText(
        formatRupiah(report.estimatedTakeHomePay),
        PAGE_WIDTH - MARGIN_X - 14f,
        y + 34f,
        paintEmeraldValue,
      )
      y += 68f
    }

    // 3. Rekap Kehadiran & Jam Kerja
    canvas.drawText("A. Ringkasan Kehadiran & Jam Kerja", MARGIN_X, y, paintSection)
    y += 14f

    val colLeftX = MARGIN_X + 8f
    val colMidX = MARGIN_X + CONTENT_WIDTH * 0.52f
    val shiftSummaryVal =
      if (report.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2 || report.confirmedSoreDays > 0) {
        "${report.confirmedPagiDays} P / ${report.confirmedSoreDays} S / ${report.confirmedMalamDays} M / ${report.scheduledOffDays} L"
      } else {
        "${report.confirmedPagiDays} P / ${report.confirmedMalamDays} M / ${report.scheduledOffDays} L"
      }
    drawKeyValPair(canvas, colLeftX, colMidX - 18f, y, "Hari Hadir / Aktif", "${report.confirmedPresentDays} hari", paintBody, paintBodyBold)
    drawKeyValPair(canvas, colMidX, PAGE_WIDTH - MARGIN_X - 8f, y, "Distribusi Shift", shiftSummaryVal, paintBody, paintBodyBold)
    y += 15f
    drawKeyValPair(canvas, colLeftX, colMidX - 18f, y, "Total Jam Kerja", formatDurationMinutes(report.totalWorkedMinutes), paintBody, paintBodyBold)
    drawKeyValPair(canvas, colMidX, PAGE_WIDTH - MARGIN_X - 8f, y, "Jam Reguler", "${report.regularHours} jam", paintBody, paintBodyBold)
    y += 15f
    drawKeyValPair(canvas, colLeftX, colMidX - 18f, y, "Total Jam Overtime", formatDurationMinutes(report.totalOvertimeMinutes), paintBody, paintBodyBold)
    drawKeyValPair(canvas, colMidX, PAGE_WIDTH - MARGIN_X - 8f, y, "OT Hari Kerja / Tgl Merah", "${report.confirmedNormalWorkDays} / ${report.confirmedHolidayWorkDays} hr", paintBody, paintBodyBold)
    y += 15f
    drawKeyValPair(
      canvas,
      colLeftX,
      colMidX - 18f,
      y,
      "Overtime di Hari Off",
      "${report.confirmedOffOvertimeDays} hari (${formatDurationMinutes(report.offOvertimeMinutes)})",
      paintBody,
      paintBodyBold,
    )
    drawKeyValPair(
      canvas,
      colMidX,
      PAGE_WIDTH - MARGIN_X - 8f,
      y,
      "Cuti / Sakit / Unpaid",
      "${report.cutiDays} / ${report.sakitDays} / ${report.unpaidDays} hr",
      paintBody,
      paintBodyBold,
    )
    y += 12f
    canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paintLine)
    y += 18f

    if (showSalary) {
      // 4. Rincian Penghasilan & Potongan
      ensureSpace(160f)
      canvas.drawText("B. Rincian Penghasilan & Potongan", MARGIN_X, y, paintSection)
      y += 14f

      val salaryLines = mutableListOf<Triple<String, String, Boolean>>()
      salaryLines.add(Triple("Gaji Pokok", formatRupiah(report.basicSalary), false))
      report.allowanceBreakdown.forEach { item ->
        val unitDetail =
          when (item.paymentType) {
            com.example.data.model.AllowancePaymentType.MONTHLY_FIXED -> item.paymentType.shortLabel
            com.example.data.model.AllowancePaymentType.PER_ATTENDANCE_DAY ->
              "${item.paymentType.shortLabel} • ${report.confirmedPresentDays}×"
            com.example.data.model.AllowancePaymentType.SHIFT_PREMIUM ->
              "${item.paymentType.shortLabel} • ${report.confirmedShiftPremiumDays}×"
          }
        salaryLines.add(
          Triple(
            "${item.name} ($unitDetail)",
            "+ ${formatRupiah(item.totalAmount)}",
            false,
          )
        )
      }
      if (report.otCategoryBreakdown.isNotEmpty()) {
        for (cat in OtCategory.entries) {
          val tot = report.otCategoryBreakdown[cat] ?: continue
          salaryLines.add(
            Triple(
              "${cat.label} (${tot.entryCount}x • ${formatDurationMinutes(tot.totalMinutes)})",
              "+ ${formatRupiah(tot.totalPay)}",
              false,
            )
          )
        }
      } else {
        salaryLines.add(
          Triple(
            "Lembur Hari Kerja (${report.confirmedNormalWorkDays} hari • ${report.normalOvertimeHours} jam)",
            "+ ${formatRupiah(report.normalOvertimePay)}",
            false,
          )
        )
        salaryLines.add(
          Triple(
            "Lembur Tanggal Merah (${report.confirmedHolidayWorkDays} hari)",
            "+ ${formatRupiah(report.holidayOvertimePay)}",
            false,
          )
        )
        if (report.confirmedOffOvertimeDays > 0 || report.offOvertimePay > 0L) {
          salaryLines.add(
            Triple(
              "Overtime di Hari Off (${report.confirmedOffOvertimeDays} hari • ${formatDurationMinutes(report.offOvertimeMinutes)})",
              "+ ${formatRupiah(report.offOvertimePay)}",
              false,
            )
          )
        }
      }
      if (report.unpaidDeduction > 0L) {
        salaryLines.add(Triple("Potongan Unpaid Leave (${report.unpaidDays} hari)", "- ${formatRupiah(report.unpaidDeduction)}", false))
      }
      salaryLines.add(Triple("Penghasilan Bruto", formatRupiah(report.grossPay), true))
      if (report.bpjsKesehatanDeduction > 0L) {
        salaryLines.add(Triple("Potongan BPJS Kesehatan (1%)", "- ${formatRupiah(report.bpjsKesehatanDeduction)}", false))
      }
      if (report.bpjsJhtDeduction > 0L) {
        salaryLines.add(Triple("Potongan BPJS JHT (2%)", "- ${formatRupiah(report.bpjsJhtDeduction)}", false))
      }
      if (report.bpjsJpDeduction > 0L) {
        salaryLines.add(Triple("Potongan BPJS JP (1%)", "- ${formatRupiah(report.bpjsJpDeduction)}", false))
      }
      if (report.pph21Deduction > 0L) {
        salaryLines.add(Triple("Potongan PPh 21 (TER Kategori A)", "- ${formatRupiah(report.pph21Deduction)}", false))
      }
      salaryLines.add(Triple("Estimasi Gaji Bersih (Take-Home Pay)", formatRupiah(report.estimatedTakeHomePay), true))

      salaryLines.forEach { (label, amount, bold) ->
        ensureSpace(16f)
        if (bold) {
          paintAccentFill.color = Color.parseColor("#F1F5F9")
          canvas.drawRect(MARGIN_X, y - 10f, PAGE_WIDTH - MARGIN_X, y + 4f, paintAccentFill)
        }
        drawKeyValPair(
          canvas,
          MARGIN_X + 8f,
          PAGE_WIDTH - MARGIN_X - 8f,
          y,
          label,
          amount,
          if (bold) paintBodyBold else paintBody,
          paintBodyBold,
        )
        y += 15f
      }

      y += 8f
      canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paintLine)
      y += 18f
    }

    // 4b. Rincian Catatan OT Manual & Rumus (bila ada)
    if (report.manualOtItems.isNotEmpty()) {
      val otSectionPrefix = if (showSalary) "C." else "B."
      ensureSpace(46f)
      canvas.drawText("$otSectionPrefix Rincian Catatan OT Manual & Rumus", MARGIN_X, y, paintSection)
      y += 14f
      report.manualOtItems.forEach { item ->
        ensureSpace(24f)
        val e = item.entity
        val header =
          "${e.workDateIso} (${formatMinutesAsClock(e.startTimeMinutes)}–${formatMinutesAsClock(e.endTimeMinutes)}) • ${item.category.shortLabel} • ${formatDurationMinutes(e.netMinutes)}"
        val rightVal = if (showSalary) formatRupiah(item.estimatedPay) else item.approvalStatus.shortLabel
        drawKeyValPair(canvas, MARGIN_X + 6f, PAGE_WIDTH - MARGIN_X - 6f, y, ellipsize(header, 54), rightVal, paintBodyBold, paintBodyBold)
        y += 11f
        val sub = listOfNotNull(item.formulaDetail, e.reason.takeIf { it.isNotBlank() }).joinToString(" • ")
        canvas.drawText(ellipsize(sub, 92), MARGIN_X + 10f, y, paintMuted)
        y += 13f
      }
      y += 6f
      canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paintLine)
      y += 18f
    }

    // 5. Tabel Rekap Harian
    val tableSectionPrefix =
      when {
        showSalary && report.manualOtItems.isNotEmpty() -> "D."
        showSalary || report.manualOtItems.isNotEmpty() -> "C."
        else -> "B."
      }
    if (report.dailyRows.isNotEmpty()) {
      ensureSpace(44f)
      canvas.drawText("$tableSectionPrefix Rekap Kehadiran & Jam Kerja Harian", MARGIN_X, y, paintSection)
      y += 12f
      drawDailyTableHeader(canvas, y, paintAccentFill, paintBodyBold)
      y += 18f

      report.dailyRows.forEachIndexed { idx, row ->
        if (y + 16f > PAGE_HEIGHT - MARGIN_BOTTOM) {
          canvas = startNewPage()
          canvas.drawText("$tableSectionPrefix Rekap Kehadiran & Jam Kerja Harian (Lanjutan)", MARGIN_X, y, paintSection)
          y += 12f
          drawDailyTableHeader(canvas, y, paintAccentFill, paintBodyBold)
          y += 18f
        }
        if (idx % 2 == 1) {
          paintAccentFill.color = Color.parseColor("#F8FAFC")
          canvas.drawRect(MARGIN_X, y - 10f, PAGE_WIDTH - MARGIN_X, y + 4f, paintAccentFill)
        }
        val dateStr = String.format(Locale.US, "%02d/%02d", row.date.day, row.date.month)
        val hoursStr =
          String.format(Locale.US, "%.1fj / %.1fj", row.regularHours, row.overtimeHours)
        val statusAndNote =
          if (row.note.isNotBlank()) "${row.statusLabel} (${row.note})" else row.statusLabel

        canvas.drawText(dateStr, MARGIN_X + 4f, y, paintBody)
        canvas.drawText(ellipsize(row.shiftLabel, 14), MARGIN_X + 48f, y, paintBody)
        canvas.drawText(ellipsize(row.timeDetail, 26), MARGIN_X + 132f, y, paintMuted)
        canvas.drawText(hoursStr, MARGIN_X + 278f, y, paintBodyBold)
        canvas.drawText(ellipsize(statusAndNote, 32), MARGIN_X + 354f, y, paintBody)
        y += 14f
      }
    }

    drawFooter(canvas, pageNumber, paintMuted, paintLine, showSalary)
    document.finishPage(page)
    return document
  }

  private fun drawDailyTableHeader(
    canvas: Canvas,
    y: Float,
    bgPaint: Paint,
    textPaint: Paint,
  ) {
    bgPaint.color = Color.parseColor("#E2E8F0")
    canvas.drawRect(MARGIN_X, y - 10f, PAGE_WIDTH - MARGIN_X, y + 6f, bgPaint)
    canvas.drawText("Tgl", MARGIN_X + 4f, y + 1f, textPaint)
    canvas.drawText("Shift", MARGIN_X + 48f, y + 1f, textPaint)
    canvas.drawText("Jam Kerja", MARGIN_X + 132f, y + 1f, textPaint)
    canvas.drawText("Reg / OT", MARGIN_X + 278f, y + 1f, textPaint)
    canvas.drawText("Status & Catatan", MARGIN_X + 354f, y + 1f, textPaint)
  }

  private fun drawKeyValPair(
    canvas: Canvas,
    leftX: Float,
    rightX: Float,
    y: Float,
    label: String,
    value: String,
    labelPaint: Paint,
    valuePaint: Paint,
  ) {
    canvas.drawText(label, leftX, y, labelPaint)
    val rightAligned =
      Paint(valuePaint).apply {
        textAlign = Paint.Align.RIGHT
      }
    canvas.drawText(value, rightX, y, rightAligned)
  }

  private fun drawFooter(
    canvas: Canvas,
    pageNumber: Int,
    mutedPaint: Paint,
    linePaint: Paint,
    showSalaryFeatures: Boolean = true,
  ) {
    val footerY = PAGE_HEIGHT - 24f
    canvas.drawLine(MARGIN_X, footerY - 12f, PAGE_WIDTH - MARGIN_X, footerY - 12f, linePaint)
    val footerText =
      if (showSalaryFeatures) {
        "Dokumen otomatis SuperShift (ByQ) • Perhitungan lembur mengikuti konfigurasi kebijakan OT"
      } else {
        "Dokumen otomatis SuperShift (ByQ) • Rekap Jadwal Shift & Kehadiran"
      }
    canvas.drawText(
      footerText,
      MARGIN_X,
      footerY,
      mutedPaint,
    )
    val pagePaint = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
    canvas.drawText("Hal. $pageNumber", PAGE_WIDTH - MARGIN_X, footerY, pagePaint)
  }

  private fun ellipsize(text: String, maxChars: Int): String {
    return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
  }
}
