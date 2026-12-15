package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserSettings
import com.example.data.model.AllowancePaymentType
import com.example.data.model.AppLanguage
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.OtCategory
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatRupiah
import com.example.export.ExcelReportGenerator
import com.example.pdf.ReportPdfGenerator
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassCard
import com.example.ui.theme.AuroraMotion
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalShiftColors
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.rememberAuroraBorderStroke
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportScreen(
  report: MonthlyReportSummary?,
  settings: UserSettings,
  onChangeReportMonth: (Int) -> Unit,
  onJumpToCurrentMonth: () -> Unit,
  onOpenCalendarForMonth: () -> Unit,
  onShowFeedback: (String) -> Unit,
  onCheckCanExport: (String) -> Boolean = { true },
  onConsumeExportCoin: suspend (String) -> Boolean = { true },
  onRequestCoinConfirmation: (actionLabel: String, cost: Int, onConfirm: () -> Unit) -> Unit = { _, _, onConfirm ->
    onConfirm()
  },
  canUseCoinExport: Boolean = true,
  coinExportBlockedReason: String = "",
  onOpenSalarySettings: () -> Unit = {},
  onOpenShiftSettings: () -> Unit = {},
) {
  if (report == null) return
  val shiftColors = LocalShiftColors.current
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val periodText =
    "${report.periodStartDate.formatShort(strings.language)} – ${report.periodEndDate.formatShort(strings.language)}"

  val createPdfLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
      if (uri != null) {
        scope.launch {
          if (!onConsumeExportCoin(strings.reportSavePdfBtn)) return@launch
          val errorMsg =
            withContext(Dispatchers.IO) {
              try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  ReportPdfGenerator.writeReportPdf(report, settings, out)
                } ?: return@withContext if (isEn) "Failed to open destination PDF file" else "Gagal membuka file tujuan PDF"
                null
              } catch (e: Exception) {
                e.message ?: if (isEn) "Failed to save PDF report" else "Gagal menyimpan laporan PDF"
              }
            }
          if (errorMsg == null) {
            onShowFeedback(if (isEn) "PDF report saved (-1 Coin)" else "Laporan PDF disimpan (-1 Koin)")
          } else {
            onShowFeedback(errorMsg)
          }
        }
      }
    }

  val createExcelLauncher =
    rememberLauncherForActivityResult(
      contract =
        ActivityResultContracts.CreateDocument(
          "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
      if (uri != null) {
        scope.launch {
          if (!onConsumeExportCoin(strings.reportExportExcelBtn)) return@launch
          val errorMsg =
            withContext(Dispatchers.IO) {
              try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  ExcelReportGenerator.writeReportXlsx(report, settings, out)
                } ?: return@withContext "Gagal membuka file tujuan Excel"
                null
              } catch (e: Exception) {
                e.message ?: "Gagal menyimpan laporan Excel"
              }
            }
          if (errorMsg == null) {
            onShowFeedback(if (isEn) "Excel report (.xlsx) saved (-1 Coin)" else "Laporan Excel (.xlsx) disimpan (-1 Koin)")
          } else {
            onShowFeedback(errorMsg)
          }
        }
      }
    }

  val isShift62 = report.shiftPatternSystem == ShiftPatternSystem.SHIFT_6_2
  val isShift52 = report.shiftPatternSystem == ShiftPatternSystem.SHIFT_5_2
  val tokens = LocalThemeTokens.current
  val cardBorder =
    if (tokens.prefersGlassSurface) rememberAuroraBorderStroke()
    else BorderStroke(1.dp, tokens.borderSubtle)

  Box(modifier = Modifier.fillMaxSize()) {
    ModernDarkBackdrop(modifier = Modifier.matchParentSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Month & Payroll Cut-Off Header
      item {
        ReportSurfaceCard(
          shape = RoundedCornerShape(tokens.cardCornerDp.dp),
          cardBorder = cardBorder,
        ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onChangeReportMonth(-1) },
            modifier = Modifier.testTag("report_prev_month_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = strings.prevMonthDesc, tint = tokens.textPrimary)
          }
          Column(
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = report.yearMonth.format(strings.language),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = tokens.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("report_month_title"),
            )
            Text(
              text = periodText,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = tokens.accentSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onJumpToCurrentMonth,
            modifier = Modifier.testTag("report_jump_current_button"),
          ) {
            Icon(Icons.Default.Today, contentDescription = strings.jumpTodayDesc, tint = tokens.textPrimary)
          }
          IconButton(
            onClick = { onChangeReportMonth(1) },
            modifier = Modifier.testTag("report_next_month_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = strings.nextMonthDesc, tint = tokens.textPrimary)
          }
        }
        }
      }

    // Future Period Guard
    if (report.isFutureMonth) {
      item {
        ReportSurfaceCard(
          shape = RoundedCornerShape(22.dp),
          cardBorder = cardBorder,
          modifier = Modifier.fillMaxWidth().testTag("report_unavailable_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(32.dp),
              )
            }
            Text(
              text = strings.reportUnavailableTitle,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Text(
              text =
                if (isEn) {
                  "Available only for current and past periods ($periodText)."
                } else {
                  "Tersedia untuk periode berjalan dan sebelumnya ($periodText)."
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = onJumpToCurrentMonth,
              modifier = Modifier.testTag("back_to_current_report_button"),
            ) {
              Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(strings.reportBackToCurrentBtn)
            }
          }
        }
      }
      return@LazyColumn
    }

    // Unconfigured Shift Schedule Guard Banner
    if (!settings.isShiftScheduleConfigured && !settings.useCustomShiftMode) {
      item {
        Surface(
          shape = RoundedCornerShape(tokens.cardCornerDp.dp),
          color = tokens.infoBg,
          border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("report_unconfigured_schedule_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = null,
              tint = tokens.accentPrimary,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text =
                  if (isEn) "Shift Schedule Not Set"
                  else "Jadwal Shift Belum Diatur",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
              )
              Text(
                text =
                  if (isEn) "Configure your shift pattern & working hours so attendance and reports can be tracked."
                  else "Atur pola shift & jam kerja Anda terlebih dahulu agar rekap kerja mulai tercatat.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
              )
            }
            OutlinedButton(
              onClick = onOpenShiftSettings,
              modifier = Modifier.heightIn(min = 48.dp).testTag("report_setup_shift_button"),
            ) {
              Text(if (isEn) "Set Shift" else "Atur Shift")
            }
          }
        }
      }
    }

    // Estimated Take-Home Salary Hero Card
    if (settings.showSalaryFeatures) {
      item {
      val heroShape = RoundedCornerShape(tokens.cardCornerDp.dp)
      val heroColors = tokens.heroGradient
      val heroPrimary = tokens.onHeroPrimary
      val heroSecondary = tokens.onHeroSecondary
      val heroDivider =
        ContrastProtection.ensureLargeOrUiContrast(
          preferred = tokens.dividerColor,
          background = heroColors.first(),
          canvasBg = tokens.mainCanvasBg,
        ).copy(alpha = 0.45f)
      val heroEmerald =
        ContrastProtection.ensureOnGradientContrast(
          preferred = tokens.successFg,
          gradientStops = heroColors,
          canvasBg = tokens.mainCanvasBg,
        )
      val heroCyan =
        ContrastProtection.ensureOnGradientContrast(
          preferred = tokens.infoFg,
          gradientStops = heroColors,
          canvasBg = tokens.mainCanvasBg,
        )
      val heroAmber =
        ContrastProtection.ensureOnGradientContrast(
          preferred = tokens.warningFg,
          gradientStops = heroColors,
          canvasBg = tokens.mainCanvasBg,
        )
      val heroPurple =
        ContrastProtection.ensureOnGradientContrast(
          preferred = tokens.chartQuaternary,
          gradientStops = heroColors,
          canvasBg = tokens.mainCanvasBg,
        )
      val heroDanger =
        ContrastProtection.ensureOnGradientContrast(
          preferred = tokens.dangerFg,
          gradientStops = heroColors,
          canvasBg = tokens.mainCanvasBg,
        )

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(heroShape)
            .background(Brush.linearGradient(heroColors))
            .then(
              if (tokens.prefersGlassSurface) Modifier.border(rememberAuroraBorderStroke(tokens.accentPrimary), heroShape)
              else Modifier.border(1.2.dp, tokens.borderStrong, heroShape)
            )
            .padding(20.dp)
            .testTag("salary_estimate_card")
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Default.AccountBalanceWallet,
              contentDescription = null,
              tint = heroPrimary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text =
                if (isEn) {
                  if (report.totalTaxAndBpjsDeduction > 0L) "Estimated Take-Home Pay"
                  else "Salary Estimate (Kemnaker PP 35/2021)"
                } else {
                  if (report.totalTaxAndBpjsDeduction > 0L) "Estimasi Gaji Bersih (Take-Home Pay)"
                  else "Estimasi Gaji (Kemnaker PP 35/2021)"
                },
              style = MaterialTheme.typography.labelLarge,
              color = heroSecondary,
            )
          }

          Text(
            text = formatRupiah(report.estimatedTakeHomePay),
            style =
              MaterialTheme.typography.headlineLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
              ),
            color = heroPrimary,
          )

          HorizontalDivider(color = heroDivider)

          SalaryBreakdownRow(
            "Gaji Pokok",
            if (report.basicSalary > 0L) formatRupiah(report.basicSalary)
            else if (isEn) "Not configured" else "Belum diatur",
            heroPrimary,
            heroSecondary,
          )
          if (report.basicSalary <= 0L) {
            OutlinedButton(
              onClick = onOpenSalarySettings,
              border = BorderStroke(1.dp, heroPrimary.copy(alpha = 0.45f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = heroPrimary),
              modifier = Modifier.heightIn(min = 48.dp).testTag("report_setup_salary_button"),
            ) {
              Text(
                text = if (isEn) "Set Basic Salary" else "Atur Gaji Pokok",
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          if (report.allowanceBreakdown.isEmpty()) {
            SalaryBreakdownRow("Tunjangan", formatRupiah(0L), heroSecondary, heroSecondary)
          } else {
            report.allowanceBreakdown.forEach { item ->
              val unitDetail =
                when (item.paymentType) {
                  AllowancePaymentType.MONTHLY_FIXED -> strings.allowanceTypeShort(item.paymentType)
                  AllowancePaymentType.PER_ATTENDANCE_DAY ->
                    "${strings.allowanceTypeShort(item.paymentType)} • ${report.confirmedPresentDays}×"
                  AllowancePaymentType.SHIFT_PREMIUM ->
                    "${strings.allowanceTypeShort(item.paymentType)} • ${report.confirmedShiftPremiumDays}×"
                }
              SalaryBreakdownRow(
                "${item.name} ($unitDetail)",
                "+ ${formatRupiah(item.totalAmount)}",
                heroPrimary,
                heroSecondary,
              )
            }
          }

          if (report.otCategoryBreakdown.isNotEmpty() || isShift62 || isShift52) {
            for (cat in OtCategory.entries) {
              val tot = report.otCategoryBreakdown[cat] ?: continue
              val catColor =
                when (cat) {
                  OtCategory.WORKDAY -> heroEmerald
                  OtCategory.REST_DAY -> heroCyan
                  OtCategory.PUBLIC_HOLIDAY -> heroAmber
                  OtCategory.COMPANY_SPECIAL -> heroPurple
                }
              SalaryBreakdownRow(
                "${cat.label} (${tot.entryCount}x • ${formatDurationMinutes(tot.totalMinutes)})",
                "+ ${formatRupiah(tot.totalPay)}",
                catColor,
                heroSecondary,
              )
            }
            if (report.otCategoryBreakdown.isEmpty()) {
              SalaryBreakdownRow(
                "Estimasi Upah Lembur (OT)",
                "+ ${formatRupiah(report.totalOvertimePay)}",
                heroEmerald,
                heroSecondary,
              )
            }
          } else {
            SalaryBreakdownRow(
              "Lembur Harian (${report.confirmedNormalWorkDays} hari)",
              "+ ${formatRupiah(report.normalOvertimePay)}",
              heroEmerald,
              heroSecondary,
            )
            SalaryBreakdownRow(
              "Lembur Tgl Merah (${report.confirmedHolidayWorkDays} hari)",
              "+ ${formatRupiah(report.holidayOvertimePay)}",
              heroAmber,
              heroSecondary,
            )
            SalaryBreakdownRow(
              "Lembur Hari Off (${report.confirmedOffOvertimeDays} hari • ${formatDurationMinutes(report.offOvertimeMinutes)})",
              "+ ${formatRupiah(report.offOvertimePay)}",
              heroCyan,
              heroSecondary,
            )
          }
          if (report.unpaidDeduction > 0L) {
            SalaryBreakdownRow(
              "Potongan Unpaid (${report.unpaidDays} hari)",
              "- ${formatRupiah(report.unpaidDeduction)}",
              heroDanger,
              heroSecondary,
            )
          }

          if (report.totalTaxAndBpjsDeduction > 0L) {
            HorizontalDivider(color = heroDivider)
            SalaryBreakdownRow("Total Bruto", formatRupiah(report.grossPay), heroPrimary, heroSecondary)
            if (report.bpjsKesehatanDeduction > 0L) {
              SalaryBreakdownRow(
                "BPJS Kesehatan (1%)",
                "- ${formatRupiah(report.bpjsKesehatanDeduction)}",
                heroDanger,
                heroSecondary,
              )
            }
            if (report.bpjsJhtDeduction > 0L) {
              SalaryBreakdownRow(
                "BPJS JHT (2%)",
                "- ${formatRupiah(report.bpjsJhtDeduction)}",
                heroDanger,
                heroSecondary,
              )
            }
            if (report.bpjsJpDeduction > 0L) {
              SalaryBreakdownRow(
                "BPJS JP (1%)",
                "- ${formatRupiah(report.bpjsJpDeduction)}",
                heroDanger,
                heroSecondary,
              )
            }
            if (report.pph21Deduction > 0L) {
              SalaryBreakdownRow(
                "Estimasi PPh 21 (TER)",
                "- ${formatRupiah(report.pph21Deduction)}",
                heroDanger,
                heroSecondary,
              )
            }
          }
        }
      }
      }
    }

    // Compact 3-button Export Row (PDF, Print, Excel) — no title/description when allowed
    item {
      ReportSurfaceCard(
        shape = RoundedCornerShape(tokens.cardCornerDp.dp),
        cardBorder = cardBorder,
        modifier = Modifier.fillMaxWidth().testTag("report_export_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          if (!canUseCoinExport && coinExportBlockedReason.isNotBlank()) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 12.dp, end = 12.dp, top = 12.dp)
                  .testTag("report_export_blocked_notice"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = tokens.warningFg,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = coinExportBlockedReason,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                modifier = Modifier.weight(1f),
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = {
                if (!canUseCoinExport) {
                  onShowFeedback(coinExportBlockedReason)
                } else if (onCheckCanExport(strings.reportSavePdfBtn)) {
                  onRequestCoinConfirmation(
                    strings.reportSavePdfBtn,
                    com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT,
                  ) {
                    createPdfLauncher.launch(
                      ReportPdfGenerator.defaultFileName(report, settings.showSalaryFeatures)
                    )
                  }
                }
              },
              enabled = canUseCoinExport,
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              colors = darkPrimaryButtonColors(),
              contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .semantics { contentDescription = strings.reportSavePdfBtn }
                  .testTag("export_pdf_save_button"),
            ) {
              Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = "PDF",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
              )
            }
            OutlinedButton(
              onClick = {
                if (!canUseCoinExport) {
                  onShowFeedback(coinExportBlockedReason)
                } else if (context is Activity) {
                  if (onCheckCanExport(strings.reportPrintPreviewBtn)) {
                    onRequestCoinConfirmation(
                      strings.reportPrintPreviewBtn,
                      com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT,
                    ) {
                      scope.launch {
                        if (onConsumeExportCoin(strings.reportPrintPreviewBtn)) {
                          ReportPdfGenerator.printReportPdf(context, report, settings)
                        }
                      }
                    }
                  }
                } else {
                  onShowFeedback(
                    if (isEn) "Use PDF button to store your report"
                    else "Gunakan tombol PDF untuk menyimpan laporan"
                  )
                }
              },
              enabled = canUseCoinExport,
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              border = BorderStroke(1.dp, tokens.buttonSecondaryBorder),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = tokens.buttonSecondaryBg,
                  contentColor = tokens.buttonSecondaryFg,
                ),
              contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .semantics { contentDescription = strings.reportPrintPreviewBtn }
                  .testTag("export_pdf_print_button"),
            ) {
              Icon(
                Icons.Default.Print,
                contentDescription = null,
                tint = tokens.accentSecondary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (isEn) "Print" else "Cetak",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
              )
            }
            OutlinedButton(
              onClick = {
                if (!canUseCoinExport) {
                  onShowFeedback(coinExportBlockedReason)
                } else if (onCheckCanExport(strings.reportExportExcelBtn)) {
                  onRequestCoinConfirmation(
                    strings.reportExportExcelBtn,
                    com.example.data.model.CoinCosts.EXPORT_OR_PRINT_REPORT,
                  ) {
                    createExcelLauncher.launch(
                      ExcelReportGenerator.defaultFileName(report, settings.showSalaryFeatures)
                    )
                  }
                }
              },
              enabled = canUseCoinExport,
              shape = RoundedCornerShape(tokens.smallCornerDp.dp),
              border = BorderStroke(1.dp, tokens.buttonSecondaryBorder),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = tokens.buttonSecondaryBg,
                  contentColor = tokens.buttonSecondaryFg,
                ),
              contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .semantics { contentDescription = strings.reportExportExcelBtn }
                  .testTag("export_excel_save_button"),
            ) {
              Icon(
                Icons.Default.TableChart,
                contentDescription = null,
                tint = tokens.accentPrimary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "Excel",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }

    // Unconfirmed Days & Unconfirmed OT Alert
    if (report.unconfirmedWorkDays > 0 || report.unconfirmedManualOtCount > 0) {
      item {
        Surface(
          shape = RoundedCornerShape(tokens.cardCornerDp.dp),
          color = tokens.warningBg,
          border = BorderStroke(1.dp, tokens.warningBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              Icons.Default.Warning,
              contentDescription = null,
              tint = tokens.warningFg,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  when {
                    report.unconfirmedWorkDays > 0 && report.unconfirmedManualOtCount > 0 ->
                      if (isEn) "${report.unconfirmedWorkDays} Unconfirmed Days • ${report.unconfirmedManualOtCount} Unconfirmed OT"
                      else "${report.unconfirmedWorkDays} Hari & ${report.unconfirmedManualOtCount} OT Belum Konfirmasi"
                    report.unconfirmedWorkDays > 0 ->
                      if (isEn) "${report.unconfirmedWorkDays} Unconfirmed Work Days"
                      else "${report.unconfirmedWorkDays} Hari Kerja Belum Konfirmasi"
                    else ->
                      if (isEn) "${report.unconfirmedManualOtCount} Unconfirmed OT Entries"
                      else "${report.unconfirmedManualOtCount} Catatan OT Belum Konfirmasi"
                  },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.warningFg,
              )
              Text(
                text =
                  if (isEn) "Confirm dates in Calendar to include in report."
                  else "Konfirmasi tanggal di Kalender agar masuk laporan.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.warningFg,
              )
            }
            OutlinedButton(
              onClick = onOpenCalendarForMonth,
              border = BorderStroke(1.dp, tokens.warningBorder),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.warningFg),
            ) {
              Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.navCalendar, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }

    // Visual Analytics Card (Donut, Bar, Daily Trend — 100% real MonthlyReportSummary data)
    item {
      ReportChartsCard(
        report = report,
        isEn = isEn,
        cardBorder = cardBorder,
      )
    }

    // Work Days & Hours Breakdown
    item {
      ReportSurfaceCard(
        shape = RoundedCornerShape(tokens.cardCornerDp.dp),
        cardBorder = cardBorder,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Default.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.reportAttendanceTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            val hadirParts =
              buildList {
                add("${report.confirmedPagiDays} ${strings.shiftTypeShort(com.example.data.model.ShiftType.PAGI)}")
                if (isShift62 || report.confirmedSoreDays > 0) {
                  add("${report.confirmedSoreDays} ${strings.shiftTypeShort(com.example.data.model.ShiftType.SORE)}")
                }
                if (!isShift52 || report.confirmedMalamDays > 0) {
                  add("${report.confirmedMalamDays} ${strings.shiftTypeShort(com.example.data.model.ShiftType.MALAM)}")
                }
                if (report.scheduledOffDays > 0) add("${report.scheduledOffDays} OFF")
                if (report.confirmedCustomShiftDays > 0) {
                  add("${report.confirmedCustomShiftDays} ${if (isEn) "Custom" else "Kustom"}")
                }
                if (report.confirmedOffOvertimeDays > 0 && !isShift62) add("${report.confirmedOffOvertimeDays} Off OT")
              }
            MetricTile(
              title = if (isEn) "Days Worked" else "Hari Hadir",
              value = "${report.confirmedPresentDays}",
              subtitle = hadirParts.joinToString(" • "),
              bg = shiftColors.pagiBg,
              fg = shiftColors.pagiOnBg,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title = if (isEn) "Total Hours" else "Total Jam",
              value = formatDurationMinutes(report.totalWorkedMinutes),
              subtitle = if (isEn) "of ${report.totalScheduledWorkDays} scheduled" else "dari ${report.totalScheduledWorkDays} jadwal",
              bg = shiftColors.malamBg,
              fg = shiftColors.malamOnBg,
              modifier = Modifier.weight(1f),
            )
          }

          if (isShift62) {
            val dayUnit = if (isEn) "days" else "hari"
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MetricTile(
                title = strings.shiftTypeShort(com.example.data.model.ShiftType.PAGI),
                value = "${report.confirmedPagiDays}",
                subtitle = dayUnit,
                bg = shiftColors.pagiBg,
                fg = shiftColors.pagiOnBg,
                modifier = Modifier.weight(1f),
              )
              MetricTile(
                title = strings.shiftTypeShort(com.example.data.model.ShiftType.SORE),
                value = "${report.confirmedSoreDays}",
                subtitle = dayUnit,
                bg = shiftColors.soreBg,
                fg = shiftColors.soreOnBg,
                modifier = Modifier.weight(1f),
              )
              MetricTile(
                title = strings.shiftTypeShort(com.example.data.model.ShiftType.MALAM),
                value = "${report.confirmedMalamDays}",
                subtitle = dayUnit,
                bg = shiftColors.malamBg,
                fg = shiftColors.malamOnBg,
                modifier = Modifier.weight(1f),
              )
              MetricTile(
                title = "OFF",
                value = "${report.scheduledOffDays}",
                subtitle = dayUnit,
                bg = shiftColors.offBg,
                fg = shiftColors.offOnBg,
                modifier = Modifier.weight(1f),
              )
            }
          }

          HorizontalDivider()

          ReportKeyValueRow(
            if (isEn) "Regular Hours" else "Jam Reguler",
            "${report.regularHours} ${if (isEn) "hrs" else "jam"}",
          )
          ReportKeyValueRow(
            if (isEn) "Total Overtime (OT) Hours" else "Total Jam Overtime (OT)",
            formatDurationMinutes(report.totalOvertimeMinutes),
          )
          if (report.otCategoryBreakdown.isNotEmpty() || isShift62 || isShift52) {
            for (cat in OtCategory.entries) {
              val tot = report.otCategoryBreakdown[cat]
              val mins = tot?.totalMinutes ?: 0
              val cnt = tot?.entryCount ?: 0
              val valText =
                if (settings.showSalaryFeatures && (tot?.totalPay ?: 0L) > 0L) {
                  "${formatDurationMinutes(mins)} ($cnt×) • ${formatRupiah(tot?.totalPay ?: 0L)}"
                } else {
                  "${formatDurationMinutes(mins)} ($cnt ${if (isEn) "entries" else "catatan"})"
                }
              ReportKeyValueRow(cat.label, valText)
            }
          } else {
            ReportKeyValueRow(
              if (isEn) "Off-Day Overtime" else "Overtime di Hari Off",
              "${report.confirmedOffOvertimeDays} ${if (isEn) "days" else "hari"} (${formatDurationMinutes(report.offOvertimeMinutes)})",
            )
            ReportKeyValueRow(
              if (isEn) "Public Holiday Worked" else "Masuk di Tanggal Merah",
              "${report.confirmedHolidayWorkDays} ${if (isEn) "days" else "hari"} (${report.holidayOvertimeHours} ${if (isEn) "hrs holiday rate" else "jam tarif libur"})",
            )
          }
        }
      }
    }

    val offOvertimeRows = report.dailyRows.filter { it.shiftLabel == "Lembur Hari Off" }
    if (offOvertimeRows.isNotEmpty()) {
      item {
        ReportSurfaceCard(
          shape = RoundedCornerShape(tokens.cardCornerDp.dp),
          cardBorder = cardBorder,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text =
                if (isEn) "Off-Day Overtime Details (${offOvertimeRows.size} days)"
                else "Rincian Overtime di Hari Off (${offOvertimeRows.size} hari)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = tokens.textPrimary,
            )
            offOvertimeRows.forEach { row ->
              ReportKeyValueRow(
                label = "${row.date.formatShort(strings.language)} • ${row.timeDetail}",
                value = formatDurationMinutes((row.overtimeHours * 60).toInt()),
              )
            }
          }
        }
      }
    }

    // Absence Breakdown Card
    item {
      ReportSurfaceCard(
        shape = RoundedCornerShape(tokens.cardCornerDp.dp),
        cardBorder = cardBorder,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.reportAbsencesTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val paidSub = if (isEn) "Paid leave" else "Dibayar penuh"
            val cutiSubtitle =
              if (report.specialLeaveDays > 0) {
                if (isEn) "${report.annualLeaveDays} Annual • ${report.specialLeaveDays} Special"
                else "${report.annualLeaveDays} Tahunan • ${report.specialLeaveDays} Khusus"
              } else {
                paidSub
              }
            MetricTile(
              title = if (isEn) "Leave" else "Cuti",
              value = "${report.cutiDays}",
              subtitle = cutiSubtitle,
              bg = MaterialTheme.colorScheme.surfaceVariant,
              fg = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title = if (isEn) "Sick" else "Sakit",
              value = "${report.sakitDays}",
              subtitle = paidSub,
              bg = MaterialTheme.colorScheme.surfaceVariant,
              fg = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title = "Unpaid",
              value = "${report.unpaidDays}",
              subtitle =
                if (settings.showSalaryFeatures) {
                  if (isEn) "Pro-rated cut" else "Potong proporsional"
                } else {
                  if (isEn) "Absent" else "Tidak masuk"
                },
              bg = shiftColors.offBg,
              fg = shiftColors.offOnBg,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    if (report.dailyOtSummaries.isNotEmpty()) {
      item {
        ReportSurfaceCard(
          shape = RoundedCornerShape(tokens.cardCornerDp.dp),
          cardBorder = cardBorder,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Rincian OT Manual & Rumus Per Tanggal (${report.manualOtItems.size} catatan)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = tokens.textPrimary,
            )
            report.dailyOtSummaries.forEach { daily ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.cardInnerBg,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${daily.workDate.formatIndonesianShort()} (${daily.entryCount} catatan)",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = tokens.textPrimary,
                    )
                    Text(
                      text =
                        if (settings.showSalaryFeatures) {
                          "${formatDurationMinutes(daily.totalNetMinutes)} • ${formatRupiah(daily.totalEstimatedPay)}"
                        } else {
                          formatDurationMinutes(daily.totalNetMinutes)
                        },
                      style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  if (settings.showSalaryFeatures && daily.formulaSummary.isNotBlank()) {
                    Text(
                      text = daily.formulaSummary,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
    }
  }
}

@Composable
private fun SalaryBreakdownRow(
  label: String,
  value: String,
  valueColor: Color,
  labelColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = labelColor,
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
      fontWeight = FontWeight.SemiBold,
      color = valueColor,
    )
  }
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  subtitle: String,
  bg: Color,
  fg: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalThemeTokens.current
  val safeFg =
    ContrastProtection.ensureTextContrast(
      preferred = fg,
      background = bg,
      canvasBg = tokens.cardBg,
    )
  Surface(
    shape = RoundedCornerShape(tokens.smallCornerDp.dp),
    color = bg,
    border = BorderStroke(1.dp, safeFg.copy(alpha = 0.22f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = safeFg,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
        fontWeight = FontWeight.Bold,
        color = safeFg,
      )
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = safeFg.copy(alpha = 0.90f))
    }
  }
}

@Composable
private fun ReportKeyValueRow(label: String, value: String) {
  val tokens = LocalThemeTokens.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = tokens.textSecondary,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
      fontWeight = FontWeight.SemiBold,
      color = tokens.textPrimary,
    )
  }
}

@Composable
private fun ReportSurfaceCard(
  shape: RoundedCornerShape,
  cardBorder: BorderStroke,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalThemeTokens.current
  if (tokens.prefersGlassSurface) {
    AuroraGlassCard(
      shape = shape,
      contentPadding = 0.dp,
      modifier = modifier,
      content = content,
    )
  } else {
    Card(
      shape = shape,
      colors = CardDefaults.cardColors(containerColor = tokens.cardBg),
      border = cardBorder,
      modifier = modifier,
      content = content,
    )
  }
}

private data class ChartSlice(
  val label: String,
  val count: Int,
  val color: Color,
)

private data class HourBarEntry(
  val label: String,
  val hours: Float,
  val color: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportChartsCard(
  report: MonthlyReportSummary,
  isEn: Boolean,
  cardBorder: BorderStroke,
) {
  val tokens = LocalThemeTokens.current
  var animReady by remember(report.yearMonth) { mutableStateOf(false) }
  LaunchedEffect(report.yearMonth) { animReady = true }
  val progress by
    animateFloatAsState(
      targetValue = if (animReady) 1f else 0f,
      animationSpec = if (tokens.themeId != AppThemeId.DEFAULT) AuroraMotion.cardSpring() else tween(520),
      label = "report_charts_progress",
    )

  val slices =
    remember(report, isEn, tokens) {
      buildList {
        if (report.confirmedPagiDays > 0) {
          add(ChartSlice(if (isEn) "Morning" else "Pagi", report.confirmedPagiDays, tokens.chartPrimary))
        }
        if (report.confirmedSoreDays > 0) {
          add(ChartSlice(if (isEn) "Afternoon" else "Sore", report.confirmedSoreDays, tokens.chartAlert))
        }
        if (report.confirmedMalamDays > 0) {
          add(ChartSlice(if (isEn) "Night" else "Malam", report.confirmedMalamDays, tokens.chartTertiary))
        }
        if (report.confirmedCustomShiftDays > 0) {
          add(ChartSlice(if (isEn) "Custom" else "Kustom", report.confirmedCustomShiftDays, tokens.chartQuaternary))
        }
        val leaveSick = report.cutiDays + report.sakitDays
        if (leaveSick > 0) {
          add(ChartSlice(if (isEn) "Leave/Sick" else "Cuti/Sakit", leaveSick, tokens.chartSecondary))
        }
        if (report.unpaidDays > 0) {
          add(ChartSlice(if (isEn) "Unpaid" else "Absen", report.unpaidDays, tokens.dangerFg))
        }
        if (report.scheduledOffDays > 0) {
          add(ChartSlice("Off", report.scheduledOffDays, tokens.chartNeutral))
        }
      }
    }

  val hourBars =
    remember(report, isEn, tokens) {
      listOf(
        HourBarEntry(
          label = if (isEn) "Regular" else "Reguler",
          hours = report.regularHours.toFloat(),
          color = tokens.chartPrimary,
        ),
        HourBarEntry(
          label = if (isEn) "Work OT" else "OT Kerja",
          hours = report.normalOvertimeHours.toFloat(),
          color = tokens.chartSecondary,
        ),
        HourBarEntry(
          label = if (isEn) "Hol. OT" else "OT Libur",
          hours = report.holidayOvertimeHours.toFloat(),
          color = tokens.chartAlert,
        ),
        HourBarEntry(
          label = if (isEn) "Off OT" else "OT Off",
          hours = report.offOvertimeMinutes / 60f,
          color = tokens.chartQuaternary,
        ),
      )
    }

  val sortedDaily = remember(report.dailyRows) { report.dailyRows.sortedBy { it.date.toIsoString() } }

  ReportSurfaceCard(
    shape = RoundedCornerShape(tokens.cardCornerDp.dp),
    cardBorder = cardBorder,
    modifier = Modifier.fillMaxWidth().testTag("report_charts_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (isEn) "Work & Overtime Visual Summary" else "Visualisasi Data Kerja & Lembur",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = tokens.textPrimary,
      )

      // 1. Donut Chart — Real Shift & Attendance Distribution
      val totalSliceDays = slices.sumOf { it.count }
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isEn) "Shift & Leave Distribution" else "Distribusi Shift & Kehadiran",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = tokens.chartLabelColor,
        )
        if (totalSliceDays <= 0) {
          Text(
            text =
              if (isEn) "No confirmed shift or leave data in this period yet."
              else "Belum ada data kehadiran terkonfirmasi pada periode ini.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
          )
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier = Modifier.size(116.dp),
              contentAlignment = Alignment.Center,
            ) {
              Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val strokeWidth = 16.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)
                var startAngle = -90f
                val gapDegrees = if (slices.size > 1) 3f else 0f
                slices.forEach { slice ->
                  val rawSweep = (slice.count.toFloat() / totalSliceDays.toFloat()) * 360f
                  val drawSweep = ((rawSweep - gapDegrees).coerceAtLeast(1f)) * progress
                  drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = drawSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                  )
                  startAngle += rawSweep
                }
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "${report.confirmedPresentDays}",
                  style =
                    MaterialTheme.typography.titleLarge.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.ExtraBold,
                    ),
                  color = tokens.textPrimary,
                )
                Text(
                  text = if (isEn) "Worked" else "Hadir",
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.chartLabelColor,
                )
              }
            }

            FlowRow(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              slices.forEach { slice ->
                val pct = ((slice.count * 100f) / totalSliceDays).toInt()
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(8.dp)
                        .clip(CircleShape)
                        .background(slice.color),
                  )
                  Text(
                    text = "${slice.label} ${slice.count} (${pct}%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = tokens.textPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = tokens.dividerColor)

      // 2. Bar Chart — Regular vs Overtime Hours
      val maxBarHours = hourBars.maxOfOrNull { it.hours }?.coerceAtLeast(1f) ?: 1f
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = if (isEn) "Regular vs Overtime Hours" else "Perbandingan Jam Kerja & Lembur",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = tokens.chartLabelColor,
        )
        hourBars.forEach { entry ->
          val ratio = (entry.hours / maxBarHours).coerceIn(0f, 1f) * progress
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = entry.label,
              style = MaterialTheme.typography.labelSmall,
              color = tokens.chartLabelColor,
              modifier = Modifier.width(68.dp),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(10.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(tokens.cardInnerBg),
            ) {
              if (ratio > 0f) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(fraction = ratio.coerceAtLeast(0.03f))
                      .height(10.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .background(
                        Brush.horizontalGradient(
                          listOf(entry.color, entry.color.copy(alpha = 0.80f))
                        )
                      ),
                )
              }
            }
            val hrsFormatted =
              if (entry.hours % 1f == 0f) "${entry.hours.toInt()}j"
              else String.format(Locale.US, "%.1fj", entry.hours)
            Text(
              text = hrsFormatted,
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
              color = tokens.textPrimary,
              textAlign = TextAlign.End,
              modifier = Modifier.width(42.dp),
            )
          }
        }
      }

      HorizontalDivider(color = tokens.dividerColor)

      // 3. Trend Chart — Daily Total & OT Hours
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isEn) "Daily Hours Trend" else "Tren Jam Harian",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = tokens.chartLabelColor,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(tokens.chartPrimary))
              Text(
                text = if (isEn) "Total" else "Total",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.chartLabelColor,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(tokens.chartAlert))
              Text(
                text = "OT",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.chartLabelColor,
              )
            }
          }
        }

        if (sortedDaily.isEmpty()) {
          Text(
            text =
              if (isEn) "No confirmed daily records in this period yet."
              else "Belum ada catatan harian terkonfirmasi di periode ini.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
          )
        } else {
          val maxDayHours =
            sortedDaily
              .maxOfOrNull { (it.regularHours + it.overtimeHours).toFloat() }
              ?.coerceAtLeast(1f) ?: 1f
          val gridColor = tokens.chartGridColor
          val primaryLine = tokens.chartPrimary
          val otLine = tokens.chartAlert

          Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
            val w = size.width
            val h = size.height
            val padTop = 8.dp.toPx()
            val padBottom = 8.dp.toPx()
            val usableH = (h - padTop - padBottom).coerceAtLeast(10f)

            // Subtle horizontal reference grid lines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
              val y = h - padBottom - usableH * frac
              drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
              )
            }

            val count = sortedDaily.size
            val totalPoints =
              sortedDaily.mapIndexed { idx, row ->
                val x = if (count <= 1) w / 2f else (idx.toFloat() / (count - 1)) * w
                val v = ((row.regularHours + row.overtimeHours).toFloat() / maxDayHours).coerceIn(0f, 1f) * progress
                Offset(x, h - padBottom - v * usableH)
              }
            val otPoints =
              sortedDaily.mapIndexed { idx, row ->
                val x = if (count <= 1) w / 2f else (idx.toFloat() / (count - 1)) * w
                val v = (row.overtimeHours.toFloat() / maxDayHours).coerceIn(0f, 1f) * progress
                Offset(x, h - padBottom - v * usableH)
              }

            if (totalPoints.size >= 2) {
              val linePath = Path().apply {
                moveTo(totalPoints.first().x, totalPoints.first().y)
                for (i in 1 until totalPoints.size) {
                  lineTo(totalPoints[i].x, totalPoints[i].y)
                }
              }
              val areaPath = Path().apply {
                addPath(linePath)
                lineTo(totalPoints.last().x, h - padBottom)
                lineTo(totalPoints.first().x, h - padBottom)
                close()
              }
              drawPath(
                path = areaPath,
                brush =
                  Brush.verticalGradient(
                    listOf(primaryLine.copy(alpha = 0.28f), Color.Transparent)
                  ),
              )
              drawPath(
                path = linePath,
                color = primaryLine,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
              )

              val otPath = Path().apply {
                moveTo(otPoints.first().x, otPoints.first().y)
                for (i in 1 until otPoints.size) {
                  lineTo(otPoints[i].x, otPoints[i].y)
                }
              }
              drawPath(
                path = otPath,
                color = otLine,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
              )
            }

            totalPoints.forEach { pt ->
              drawCircle(color = primaryLine, radius = 3.2.dp.toPx(), center = pt)
            }
            otPoints.forEach { pt ->
              if (pt.y < h - padBottom - 1f) {
                drawCircle(color = otLine, radius = 2.8.dp.toPx(), center = pt)
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = sortedDaily.first().date.formatIndonesianShort(),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
              color = tokens.chartLabelColor,
            )
            if (sortedDaily.size > 1) {
              Text(
                text = sortedDaily.last().date.formatIndonesianShort(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = tokens.chartLabelColor,
              )
            }
          }
        }
      }
    }
  }
}
