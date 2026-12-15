package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HolidayEntity
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.DayScheduleInfo
import com.example.data.model.ShiftDate
import com.example.data.model.ShiftPatternSystem
import com.example.data.model.ShiftType
import com.example.data.model.formatDurationMinutes
import com.example.data.model.formatMinutesAsClock
import com.example.domain.PaydayCalculator
import com.example.domain.PaydayResolution
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class ShiftLivePhase {
  UNCONFIGURED,
  LEAVE,
  OFF,
  UPCOMING,
  IN_PROGRESS,
  COMPLETED,
}

data class ShiftLiveProgress(
  val phase: ShiftLivePhase,
  val displayInfo: DayScheduleInfo?,
  val startLabel: String,
  val endLabel: String,
  val isOvernight: Boolean,
  val isCarryOverFromYesterday: Boolean,
  val totalShiftMinutes: Int,
  val elapsedMinutes: Int,
  val remainingMinutes: Int,
  val progressFraction: Float,
  val progressPercent: Int,
  val currentMinutesOfDay: Int,
)

/**
 * Computes real-time shift progress from wall-clock time (`nowMillis`), supporting same-day,
 * overnight (+1 day), pre-shift, completed, OFF, leave/absence, and unconfigured states.
 */
fun computeShiftLiveProgress(
  todayInfo: DayScheduleInfo?,
  yesterdayInfo: DayScheduleInfo? = null,
  isScheduleConfigured: Boolean,
  nowMillis: Long = System.currentTimeMillis(),
): ShiftLiveProgress {
  val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
  val nowMinOfDay = (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).coerceIn(0, 1439)

  if (!isScheduleConfigured || todayInfo == null || !todayInfo.isWithinHorizon) {
    return ShiftLiveProgress(
      phase = ShiftLivePhase.UNCONFIGURED,
      displayInfo = todayInfo,
      startLabel = "--:--",
      endLabel = "--:--",
      isOvernight = false,
      isCarryOverFromYesterday = false,
      totalShiftMinutes = 0,
      elapsedMinutes = 0,
      remainingMinutes = 0,
      progressFraction = 0f,
      progressPercent = 0,
      currentMinutesOfDay = nowMinOfDay,
    )
  }

  // Check if yesterday's overnight working shift is still ongoing right now (post-midnight 00:00..endMin)
  if (yesterdayInfo != null &&
    yesterdayInfo.isWithinHorizon &&
    yesterdayInfo.isWorkingShift &&
    yesterdayInfo.attended != false
  ) {
    val yRange = resolveShiftStartEndMinutes(yesterdayInfo)
    if (yRange != null) {
      val (yStart, yEnd) = yRange
      if (yEnd <= yStart && nowMinOfDay < yEnd) {
        val total = (1440 - yStart) + yEnd
        val elapsed = ((1440 - yStart) + nowMinOfDay).coerceIn(0, total)
        val remaining = (total - elapsed).coerceAtLeast(0)
        val frac = if (total > 0) (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        return ShiftLiveProgress(
          phase = ShiftLivePhase.IN_PROGRESS,
          displayInfo = yesterdayInfo,
          startLabel = formatMinutesAsClock(yStart),
          endLabel = formatMinutesAsClock(yEnd),
          isOvernight = true,
          isCarryOverFromYesterday = true,
          totalShiftMinutes = total,
          elapsedMinutes = elapsed,
          remainingMinutes = remaining,
          progressFraction = frac,
          progressPercent = (frac * 100f).roundToInt().coerceIn(0, 100),
          currentMinutesOfDay = nowMinOfDay,
        )
      }
    }
  }

  if (todayInfo.attended == false && (todayInfo.absenceReason != null || todayInfo.specialLeaveType != null)) {
    val range = resolveShiftStartEndMinutes(todayInfo)
    val startStr = range?.let { formatMinutesAsClock(it.first) } ?: "--:--"
    val endStr = range?.let { formatMinutesAsClock(it.second) } ?: "--:--"
    return ShiftLiveProgress(
      phase = ShiftLivePhase.LEAVE,
      displayInfo = todayInfo,
      startLabel = startStr,
      endLabel = endStr,
      isOvernight = range != null && range.second <= range.first,
      isCarryOverFromYesterday = false,
      totalShiftMinutes = 0,
      elapsedMinutes = 0,
      remainingMinutes = 0,
      progressFraction = 0f,
      progressPercent = 0,
      currentMinutesOfDay = nowMinOfDay,
    )
  }

  if (!todayInfo.isWorkingShift) {
    val otMin =
      if (todayInfo.isOffOvertimeConfirmed) todayInfo.netOffWorkedMinutes
      else todayInfo.manualOtTotalMinutes
    return ShiftLiveProgress(
      phase = ShiftLivePhase.OFF,
      displayInfo = todayInfo,
      startLabel = "OFF",
      endLabel = "DAY",
      isOvernight = false,
      isCarryOverFromYesterday = false,
      totalShiftMinutes = otMin,
      elapsedMinutes = 0,
      remainingMinutes = 0,
      progressFraction = 0f,
      progressPercent = 0,
      currentMinutesOfDay = nowMinOfDay,
    )
  }

  val range = resolveShiftStartEndMinutes(todayInfo)
  if (range == null) {
    return ShiftLiveProgress(
      phase = ShiftLivePhase.UPCOMING,
      displayInfo = todayInfo,
      startLabel = "--:--",
      endLabel = "--:--",
      isOvernight = false,
      isCarryOverFromYesterday = false,
      totalShiftMinutes = 0,
      elapsedMinutes = 0,
      remainingMinutes = 0,
      progressFraction = 0f,
      progressPercent = 0,
      currentMinutesOfDay = nowMinOfDay,
    )
  }

  val (startMin, endMin) = range
  val isOvernight = endMin <= startMin
  val total = if (isOvernight) (1440 - startMin) + endMin else (endMin - startMin).coerceAtLeast(1)

  val phase: ShiftLivePhase
  val elapsed: Int
  if (isOvernight) {
    if (nowMinOfDay >= startMin) {
      phase = ShiftLivePhase.IN_PROGRESS
      elapsed = (nowMinOfDay - startMin).coerceIn(0, total)
    } else {
      phase = ShiftLivePhase.UPCOMING
      elapsed = 0
    }
  } else {
    when {
      nowMinOfDay < startMin -> {
        phase = ShiftLivePhase.UPCOMING
        elapsed = 0
      }
      nowMinOfDay >= endMin -> {
        phase = ShiftLivePhase.COMPLETED
        elapsed = total
      }
      else -> {
        phase = ShiftLivePhase.IN_PROGRESS
        elapsed = (nowMinOfDay - startMin).coerceIn(0, total)
      }
    }
  }

  val remaining = (total - elapsed).coerceAtLeast(0)
  val frac = if (total > 0) (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
  return ShiftLiveProgress(
    phase = phase,
    displayInfo = todayInfo,
    startLabel = formatMinutesAsClock(startMin),
    endLabel = formatMinutesAsClock(endMin),
    isOvernight = isOvernight,
    isCarryOverFromYesterday = false,
    totalShiftMinutes = total,
    elapsedMinutes = elapsed,
    remainingMinutes = remaining,
    progressFraction = frac,
    progressPercent = (frac * 100f).roundToInt().coerceIn(0, 100),
    currentMinutesOfDay = nowMinOfDay,
  )
}

private fun resolveShiftStartEndMinutes(info: DayScheduleInfo): Pair<Int, Int>? {
  if (!info.isWorkingShift) return null
  val custom = info.customShift
  if (custom != null) {
    return (custom.startHour * 60 + custom.startMinute) to (custom.endHour * 60 + custom.endMinute)
  }
  val userSlot = info.userCustomPatternSlot
  if (!info.isOverridden && userSlot != null && userSlot.isWorkDay) {
    return userSlot.startMinutes to userSlot.endMinutes
  }
  if (!info.isOverridden && info.globalCustomSlotStartMinutes != null && info.globalCustomSlotEndMinutes != null) {
    return info.globalCustomSlotStartMinutes to info.globalCustomSlotEndMinutes
  }
  val startMin = info.startTimeMinutes
  val endMin = info.endTimeMinutes
  if (startMin != null && endMin != null) {
    return startMin to endMin
  }
  val rawRange = info.effectiveShiftTimeRange.replace("(+1 hari)", "").trim()
  val parts = rawRange.split("–", "-").map { it.trim() }
  if (parts.size >= 2) {
    val parsedStart = parseClockMinutes(parts[0])
    val parsedEnd = parseClockMinutes(parts[1])
    if (parsedStart != null && parsedEnd != null) {
      return parsedStart to parsedEnd
    }
  }
  return when (info.effectiveShift) {
    ShiftType.PAGI -> (7 * 60) to (19 * 60)
    ShiftType.SORE -> (15 * 60) to (23 * 60)
    ShiftType.MALAM -> (19 * 60) to (7 * 60)
    ShiftType.OFF -> null
  }
}

private fun parseClockMinutes(clock: String): Int? {
  val clean = clock.trim().split(" ").firstOrNull() ?: return null
  val segs = clean.split(":", ".")
  if (segs.size < 2) return null
  val h = segs[0].toIntOrNull() ?: return null
  val m = segs[1].toIntOrNull() ?: return null
  if (h !in 0..23 || m !in 0..59) return null
  return h * 60 + m
}

// Industrial futuristic palette matching the Smart Shift Control HUD concept
private val HudBgDeep = Color(0xFF041015)
private val HudBgMid = Color(0xFF071B22)
private val HudBgPanel = Color(0xCC0A2129)
private val HudBgPanelInner = Color(0xFF06161C)
private val HudNeonEmerald = Color(0xFF00FFA3)
private val HudEmeraldMid = Color(0xFF10B981)
private val HudLimeGlow = Color(0xFFA3E635)
private val HudCyan = Color(0xFF22D3EE)
private val HudAmber = Color(0xFFF59E0B)
private val HudAmberWarm = Color(0xFFFB923C)
private val HudInkPrimary = Color(0xFFF4FAFC)
private val HudInkSecondary = Color(0xFFA3C2CC)
private val HudInkMuted = Color(0xFF7FA3B0)

@Composable
fun SmartShiftControlCard(
  todayInfo: DayScheduleInfo?,
  yesterdayInfo: DayScheduleInfo? = null,
  settings: UserSettings,
  holidayMap: Map<String, HolidayEntity>,
  isScheduleConfigured: Boolean,
  nowMillisOverride: Long? = null,
  onCardClick: () -> Unit,
  onSetupScheduleClick: () -> Unit,
  onOpenPaydaySettings: () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH

  // Live ticker refreshing every 15s for real-time dynamic clock & progress bar
  val liveNowMillis by
    produceState(initialValue = nowMillisOverride ?: System.currentTimeMillis(), nowMillisOverride) {
      if (nowMillisOverride != null) {
        value = nowMillisOverride
      } else {
        while (true) {
          value = System.currentTimeMillis()
          delay(15_000L)
        }
      }
    }

  val progress =
    remember(todayInfo, yesterdayInfo, isScheduleConfigured, liveNowMillis) {
      computeShiftLiveProgress(
        todayInfo = todayInfo,
        yesterdayInfo = yesterdayInfo,
        isScheduleConfigured = isScheduleConfigured,
        nowMillis = liveNowMillis,
      )
    }

  val todayDate = todayInfo?.date ?: ShiftDate.today()
  val paydayResolution: PaydayResolution? =
    remember(settings.paydayDayOfMonth, holidayMap, todayDate) {
      PaydayCalculator.resolveNextPayday(
        paydayDayOfMonth = settings.paydayDayOfMonth,
        holidayMap = holidayMap,
        today = todayDate,
      )
    }

  val displayInfo = progress.displayInfo ?: todayInfo
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale = if (isPressed) 0.985f else 1f

  val hudTransition = rememberInfiniteTransition(label = "smart_shift_hud_glow")
  val pulse by
    hudTransition.animateFloat(
      initialValue = 0.55f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "hud_pulse",
    )

  val phaseAccent =
    when (progress.phase) {
      ShiftLivePhase.IN_PROGRESS, ShiftLivePhase.COMPLETED -> HudNeonEmerald
      ShiftLivePhase.UPCOMING -> HudCyan
      ShiftLivePhase.LEAVE -> HudAmber
      ShiftLivePhase.OFF, ShiftLivePhase.UNCONFIGURED -> HudCyan
    }

  val cardShape = RoundedCornerShape(22.dp)

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .clip(cardShape)
        .background(
          Brush.linearGradient(
            colors = listOf(HudBgDeep, HudBgMid, Color(0xFF04141B)),
            start = Offset.Zero,
            end = Offset(1000f, 900f),
          )
        )
        .border(
          width = 1.25.dp,
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  HudCyan.copy(alpha = 0.65f),
                  HudNeonEmerald.copy(alpha = 0.35f),
                  HudAmber.copy(alpha = 0.55f),
                )
            ),
          shape = cardShape,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onCardClick,
        )
        .testTag("today_hero_card"),
  ) {
    // Background HUD layers: corner ambient glow, diagonal tech stripes, industrial plant silhouette
    Canvas(modifier = Modifier.matchParentSize()) {
      // Top-left cyan/emerald corner glow & bottom-left emerald edge highlight
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(HudCyan.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.08f, size.height * 0.12f),
            radius = size.width * 0.55f,
          ),
        center = Offset(size.width * 0.08f, size.height * 0.12f),
        radius = size.width * 0.55f,
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(HudNeonEmerald.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.96f),
            radius = size.width * 0.45f,
          ),
        center = Offset(size.width * 0.12f, size.height * 0.96f),
        radius = size.width * 0.45f,
      )

      // Industrial plant silhouette in bottom-right (behind HUD telemetry)
      val baseY = size.height
      val rightEdge = size.width
      val silhouetteColor = Color(0xFF0A242D).copy(alpha = 0.86f)
      val towerGlow = HudAmber.copy(alpha = 0.55f * pulse)
      val beaconGlow = HudNeonEmerald.copy(alpha = 0.50f * pulse)

      val plantPath =
        Path().apply {
          moveTo(rightEdge * 0.48f, baseY)
          lineTo(rightEdge * 0.48f, baseY - size.height * 0.14f)
          lineTo(rightEdge * 0.53f, baseY - size.height * 0.14f)
          lineTo(rightEdge * 0.53f, baseY - size.height * 0.25f)
          lineTo(rightEdge * 0.555f, baseY - size.height * 0.25f)
          lineTo(rightEdge * 0.555f, baseY - size.height * 0.18f)
          lineTo(rightEdge * 0.62f, baseY - size.height * 0.18f)
          lineTo(rightEdge * 0.62f, baseY - size.height * 0.34f)
          lineTo(rightEdge * 0.648f, baseY - size.height * 0.34f)
          lineTo(rightEdge * 0.648f, baseY - size.height * 0.21f)
          lineTo(rightEdge * 0.72f, baseY - size.height * 0.21f)
          lineTo(rightEdge * 0.72f, baseY - size.height * 0.39f)
          lineTo(rightEdge * 0.742f, baseY - size.height * 0.39f)
          lineTo(rightEdge * 0.742f, baseY - size.height * 0.27f)
          lineTo(rightEdge * 0.80f, baseY - size.height * 0.27f)
          lineTo(rightEdge * 0.80f, baseY - size.height * 0.44f)
          lineTo(rightEdge * 0.822f, baseY - size.height * 0.44f)
          lineTo(rightEdge * 0.822f, baseY - size.height * 0.28f)
          lineTo(rightEdge * 0.89f, baseY - size.height * 0.28f)
          lineTo(rightEdge * 0.89f, baseY - size.height * 0.36f)
          lineTo(rightEdge * 0.92f, baseY - size.height * 0.36f)
          lineTo(rightEdge * 0.92f, baseY - size.height * 0.22f)
          lineTo(rightEdge, baseY - size.height * 0.22f)
          lineTo(rightEdge, baseY)
          close()
        }
      drawPath(plantPath, color = silhouetteColor)

      // Subtle warm industrial window & stack beacon lights
      drawCircle(towerGlow, radius = 2.5.dp.toPx(), center = Offset(rightEdge * 0.811f, baseY - size.height * 0.44f))
      drawCircle(beaconGlow, radius = 2.dp.toPx(), center = Offset(rightEdge * 0.731f, baseY - size.height * 0.39f))
      for (i in 0..3) {
        val wx = rightEdge * (0.76f + i * 0.048f)
        val wy = baseY - size.height * 0.14f
        drawRoundRect(
          color = HudAmberWarm.copy(alpha = 0.42f),
          topLeft = Offset(wx, wy),
          size = Size(6.dp.toPx(), 2.5.dp.toPx()),
          cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
        )
      }

      // Top-right 3 diagonal cyan/emerald stripes
      val stripeTopY = 12.dp.toPx()
      val stripeH = 8.dp.toPx()
      val stripeW = 6.dp.toPx()
      val skew = 5.dp.toPx()
      for (i in 0..2) {
        val startX = size.width - (40 - i * 10).dp.toPx()
        val p =
          Path().apply {
            moveTo(startX + skew, stripeTopY)
            lineTo(startX + skew + stripeW, stripeTopY)
            lineTo(startX + stripeW, stripeTopY + stripeH)
            lineTo(startX, stripeTopY + stripeH)
            close()
          }
        drawPath(p, color = if (i == 0) HudNeonEmerald.copy(alpha = 0.75f) else HudCyan.copy(alpha = 0.55f))
      }

      // Bottom-right emerald + amber hazard bar strip
      val bY = size.height - 8.dp.toPx()
      val bH = 5.dp.toPx()
      for (i in 0..2) {
        val sx = size.width - (124 - i * 10).dp.toPx()
        val p =
          Path().apply {
            moveTo(sx + 4.dp.toPx(), bY)
            lineTo(sx + 10.dp.toPx(), bY)
            lineTo(sx + 6.dp.toPx(), bY + bH)
            lineTo(sx, bY + bH)
            close()
          }
        drawPath(p, color = HudNeonEmerald.copy(alpha = 0.85f))
      }
      val amberBar =
        Path().apply {
          moveTo(size.width - 90.dp.toPx(), bY)
          lineTo(size.width - 14.dp.toPx(), bY)
          lineTo(size.width - 18.dp.toPx(), bY + bH)
          lineTo(size.width - 94.dp.toPx(), bY + bH)
          close()
        }
      drawPath(
        amberBar,
        brush = Brush.horizontalGradient(listOf(HudAmber, HudAmberWarm)),
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 1. Top Header Strip: Calendar Icon + Date + Glowing Shift Pill + Pattern Name
      Row(
        modifier = Modifier.fillMaxWidth().padding(end = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(HudNeonEmerald.copy(alpha = 0.14f))
              .border(1.dp, HudNeonEmerald.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = if (isEn) "Today's date" else "Tanggal hari ini",
            tint = HudNeonEmerald,
            modifier = Modifier.size(21.dp),
          )
        }

        Box(
          modifier =
            Modifier.width(1.5.dp)
              .height(34.dp)
              .background(HudNeonEmerald.copy(alpha = 0.5f))
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = todayDate.formatLong(strings.language),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
            fontWeight = FontWeight.Bold,
            color = HudInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val shiftBadgeText =
              when {
                progress.phase == ShiftLivePhase.UNCONFIGURED ->
                  if (isEn) "Not Configured" else "Belum Diatur"
                progress.phase == ShiftLivePhase.LEAVE ->
                  displayInfo?.effectiveAbsenceLabel(isEn) ?: if (isEn) "On Leave" else "Cuti"
                displayInfo != null ->
                  displayInfo.customShift?.name
                    ?: displayInfo.userCustomPatternSlot?.let {
                      if (it.isWorkDay) it.timeCategory.localizedLabel(isEn) else "Off"
                    }
                    ?: strings.shiftTypeLabel(displayInfo.effectiveShift)
                else -> strings.todayLabel
              }

            Surface(
              shape = RoundedCornerShape(50),
              color = phaseAccent.copy(alpha = 0.22f),
              border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.85f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(7.dp)
                      .clip(CircleShape)
                      .background(phaseAccent)
                )
                Text(
                  text = shiftBadgeText,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                  fontWeight = FontWeight.ExtraBold,
                  color = HudInkPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            val patternLabel =
              when {
                !isScheduleConfigured -> if (isEn) "Setup" else "Atur"
                progress.isCarryOverFromYesterday ->
                  if (isEn) "Overnight" else "Semalam"
                settings.useCustomShiftMode ->
                  displayInfo?.userCustomPatternSlot?.patternName ?: "Custom"
                else ->
                  when (settings.shiftPatternSystem) {
                    ShiftPatternSystem.SHIFT_4_2 -> "4-2 (12j)"
                    ShiftPatternSystem.SHIFT_6_2 -> "6-2 (8j)"
                    ShiftPatternSystem.SHIFT_5_2 -> "5-2"
                  }
              }

            Text(
              text = "|  $patternLabel",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
              color = HudInkSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // 2. Centerpiece Row: Responsive Digital Work Hours + Circular Shift Timer Gauge
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactWidth = maxWidth < 340.dp
        val clockSize = if (isCompactWidth) 22.sp else 27.sp
        val dialSize = if (isCompactWidth) 88.dp else 102.dp

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            when (progress.phase) {
              ShiftLivePhase.UNCONFIGURED -> {
                Text(
                  text = if (isEn) "No Active Schedule" else "Jadwal Belum Diatur",
                  style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                  fontWeight = FontWeight.ExtraBold,
                  color = HudInkPrimary,
                )
                Text(
                  text =
                    if (isEn) "Configure your shift pattern & hours to activate live timer."
                    else "Atur pola shift & jam kerja untuk mengaktifkan kontrol real-time.",
                  style = MaterialTheme.typography.bodySmall,
                  color = HudInkSecondary,
                )
                Surface(
                  onClick = onSetupScheduleClick,
                  shape = RoundedCornerShape(10.dp),
                  color = HudNeonEmerald,
                  modifier = Modifier.testTag("hero_setup_schedule_button"),
                ) {
                  Text(
                    text = if (isEn) "Start Setup Guide" else "Mulai Panduan Setup",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = HudBgDeep,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }

              ShiftLivePhase.OFF -> {
                Text(
                  text = if (isEn) "OFF  •  REST" else "OFF  •  LIBUR",
                  style =
                    MaterialTheme.typography.headlineSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontSize = if (isCompactWidth) 20.sp else 23.sp,
                      fontWeight = FontWeight.ExtraBold,
                    ),
                  color = HudInkPrimary,
                  maxLines = 1,
                )
                Text(
                  text =
                    if (displayInfo?.isOffOvertimeConfirmed == true) {
                      "${strings.todayOffOtPrefix}: ${formatDurationMinutes(displayInfo.netOffWorkedMinutes)}"
                    } else if ((displayInfo?.manualOtTotalMinutes ?: 0) > 0) {
                      "OT: ${formatDurationMinutes(displayInfo?.manualOtTotalMinutes ?: 0)}"
                    } else {
                      if (isEn) "Recovery & off-duty standby mode"
                      else "Hari istirahat / tidak ada jam shift aktif"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = HudInkSecondary,
                )
              }

              ShiftLivePhase.LEAVE -> {
                Text(
                  text = displayInfo?.effectiveAbsenceLabel(isEn) ?: if (isEn) "Leave" else "Cuti",
                  style =
                    MaterialTheme.typography.headlineSmall.copy(
                      fontSize = if (isCompactWidth) 19.sp else 22.sp,
                      fontWeight = FontWeight.ExtraBold,
                    ),
                  color = HudAmberWarm,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (isEn) "Shift excused • Leave status active"
                    else "Tidak masuk kerja • Status cuti aktif",
                  style = MaterialTheme.typography.bodySmall,
                  color = HudInkSecondary,
                )
              }

              else -> {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.testTag("smart_hud_clock_range"),
                ) {
                  Column {
                    Text(
                      text = progress.startLabel,
                      style =
                        MaterialTheme.typography.headlineMedium.copy(
                          fontFamily = JetBrainsMonoFamily,
                          fontSize = clockSize,
                          fontWeight = FontWeight.ExtraBold,
                          letterSpacing = (-0.5).sp,
                        ),
                      color = HudInkPrimary,
                      maxLines = 1,
                      softWrap = false,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        tint = HudCyan,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = strings.dashEntryTimeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = HudInkSecondary,
                        maxLines = 1,
                      )
                    }
                  }

                  Text(
                    text = "›",
                    style =
                      MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = clockSize,
                        fontWeight = FontWeight.Bold,
                      ),
                    color = HudCyan,
                    modifier = Modifier.padding(bottom = 14.dp),
                  )

                  Column {
                    Row(verticalAlignment = Alignment.Top) {
                      Text(
                        text = progress.endLabel,
                        style =
                          MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = clockSize,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                          ),
                        color = HudInkPrimary,
                        maxLines = 1,
                        softWrap = false,
                      )
                      if (progress.isOvernight) {
                        Text(
                          text = "+1",
                          style =
                            MaterialTheme.typography.labelSmall.copy(
                              fontFamily = JetBrainsMonoFamily,
                              fontSize = 10.sp,
                              fontWeight = FontWeight.Bold,
                            ),
                          color = HudAmberWarm,
                          modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                        )
                      }
                    }
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = HudCyan,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = strings.dashExitTimeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = HudInkSecondary,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }

          // Circular Shift Timer Gauge
          SmartShiftCircularDial(
            progress = progress,
            pulse = pulse,
            isEn = isEn,
            modifier = Modifier.size(dialSize).testTag("smart_hud_circular_timer"),
          )
        }
      }

      // 3. Progress Bar Strip + Status Badge
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudBgPanel,
        border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.MonitorHeart,
            contentDescription = null,
            tint = HudNeonEmerald,
            modifier = Modifier.size(17.dp),
          )

          Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
              text = if (isEn) "Shift Progress" else "Progres Shift",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = HudInkSecondary,
              maxLines = 1,
            )
            Text(
              text = "${progress.progressPercent}%",
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.ExtraBold,
                ),
              color = HudInkPrimary,
              maxLines = 1,
              modifier = Modifier.testTag("smart_hud_progress_percent"),
            )
          }

          // Glowing Neon Progress Bar
          Box(
            modifier = Modifier.weight(1f).height(20.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
              val barH = 9.dp.toPx()
              val barY = (size.height - barH) / 2f
              val radius = barH / 2f
              // Track
              drawRoundRect(
                color = Color(0xFF06161C),
                topLeft = Offset(0f, barY),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(radius, radius),
              )
              drawRoundRect(
                color = HudCyan.copy(alpha = 0.30f),
                topLeft = Offset(0f, barY),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.dp.toPx()),
              )
              // Active Fill
              val fillFrac = progress.progressFraction.coerceIn(0f, 1f)
              val fillW = (size.width * fillFrac).coerceAtLeast(if (fillFrac > 0f) barH else 0f)
              if (fillW > 0f) {
                drawRoundRect(
                  brush =
                    Brush.horizontalGradient(
                      colors = listOf(HudEmeraldMid, HudNeonEmerald, HudLimeGlow)
                    ),
                  topLeft = Offset(0f, barY),
                  size = Size(fillW, barH),
                  cornerRadius = CornerRadius(radius, radius),
                )
              }
              // Glowing Thumb
              val thumbX = fillW.coerceIn(barH * 0.6f, size.width - barH * 0.6f)
              val thumbR = 7.dp.toPx()
              drawCircle(
                color = HudNeonEmerald.copy(alpha = 0.35f * pulse),
                radius = thumbR + 3.dp.toPx(),
                center = Offset(thumbX, size.height / 2f),
              )
              drawCircle(
                color = if (fillFrac > 0f) HudNeonEmerald else HudCyan.copy(alpha = 0.7f),
                radius = thumbR,
                center = Offset(thumbX, size.height / 2f),
              )
              drawCircle(
                color = HudBgDeep,
                radius = thumbR - 1.5.dp.toPx(),
                center = Offset(thumbX, size.height / 2f),
                style = Stroke(width = 1.2.dp.toPx()),
              )
            }
          }

          val phaseLabel =
            when (progress.phase) {
              ShiftLivePhase.IN_PROGRESS -> if (isEn) "Active" else "Berjalan"
              ShiftLivePhase.COMPLETED -> if (isEn) "Completed" else "Selesai"
              ShiftLivePhase.UPCOMING -> if (isEn) "Upcoming" else "Menunggu"
              ShiftLivePhase.OFF -> if (isEn) "Off Day" else "Hari Off"
              ShiftLivePhase.LEAVE -> if (isEn) "Leave" else "Cuti"
              ShiftLivePhase.UNCONFIGURED -> if (isEn) "Setup" else "Atur"
            }

          Surface(
            shape = RoundedCornerShape(50),
            color = phaseAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.7f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = phaseAccent,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = phaseLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = HudInkPrimary,
                maxLines = 1,
              )
            }
          }
        }
      }

      // 4. Bottom HUD Panel: Status + Duration + Payday Countdown
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = HudBgPanel,
        border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        val statusHeadline =
          when (progress.phase) {
            ShiftLivePhase.IN_PROGRESS -> if (isEn) "On Duty" else "Bertugas"
            ShiftLivePhase.COMPLETED -> if (isEn) "Completed" else "Selesai"
            ShiftLivePhase.UPCOMING -> if (isEn) "Scheduled" else "Terjadwal"
            ShiftLivePhase.OFF -> if (isEn) "Off Duty" else "Libur"
            ShiftLivePhase.LEAVE -> if (isEn) "On Leave" else "Cuti"
            ShiftLivePhase.UNCONFIGURED -> if (isEn) "Pending" else "Belum Atur"
          }
        val statusSub =
          when (progress.phase) {
            ShiftLivePhase.IN_PROGRESS ->
              if (isEn) "Left ${formatDurationMinutes(progress.remainingMinutes)}"
              else "Sisa ${formatDurationMinutes(progress.remainingMinutes)}"
            ShiftLivePhase.COMPLETED ->
              if (isEn) "Shift finished" else "Shift selesai"
            ShiftLivePhase.UPCOMING ->
              if (isEn) "Starts ${progress.startLabel}" else "Mulai ${progress.startLabel}"
            ShiftLivePhase.OFF ->
              if (displayInfo?.isOffOvertimeConfirmed == true) strings.dashOffOtStatus
              else if (isEn) "Rest day" else "Istirahat"
            ShiftLivePhase.LEAVE ->
              displayInfo?.effectiveAbsenceLabel(isEn) ?: "-"
            ShiftLivePhase.UNCONFIGURED ->
              if (isEn) "Tap to setup" else "Ketuk atur"
          }

        val totalMinutesForDuration =
          when {
            progress.totalShiftMinutes > 0 -> progress.totalShiftMinutes
            displayInfo != null && displayInfo.isWorkingShift ->
              ((displayInfo.effectiveRegularHours + displayInfo.effectiveOvertimeHours) * 60.0)
                .roundToInt() + displayInfo.manualOtTotalMinutes
            else -> displayInfo?.manualOtTotalMinutes ?: 0
          }
        val durationMain =
          when {
            totalMinutesForDuration <= 0 -> if (isEn) "0 hrs" else "0 Jam"
            totalMinutesForDuration % 60 == 0 ->
              if (isEn) "${totalMinutesForDuration / 60} Hours" else "${totalMinutesForDuration / 60} Jam"
            else -> formatDurationMinutes(totalMinutesForDuration)
          }

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Status Column
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(RoundedCornerShape(9.dp))
                  .background(phaseAccent.copy(alpha = 0.16f))
                  .border(1.dp, phaseAccent.copy(alpha = 0.65f), RoundedCornerShape(9.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  if (progress.phase == ShiftLivePhase.COMPLETED) Icons.Default.Check
                  else Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = phaseAccent,
                modifier = Modifier.size(16.dp),
              )
            }
            Column {
              Text(
                text = strings.dashStatusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = HudInkSecondary,
                maxLines = 1,
              )
              Text(
                text = statusHeadline,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = phaseAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = statusSub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = HudInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Box(
            modifier = Modifier.width(1.dp).height(34.dp).background(HudCyan.copy(alpha = 0.25f))
          )

          // Duration Column
          Row(
            modifier = Modifier.weight(0.9f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(HudAmber.copy(alpha = 0.16f))
                  .border(1.dp, HudAmber.copy(alpha = 0.7f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = HudAmberWarm,
                modifier = Modifier.size(16.dp),
              )
            }
            Column {
              Text(
                text = strings.dashDurationLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = HudInkSecondary,
                maxLines = 1,
              )
              Text(
                text = durationMain,
                style =
                  MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                  ),
                color = HudInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Box(
            modifier = Modifier.width(1.dp).height(34.dp).background(HudCyan.copy(alpha = 0.25f))
          )

          // Payday Countdown Column
          Row(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenPaydaySettings)
                .padding(vertical = 2.dp)
                .testTag("smart_hud_payday_countdown"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(RoundedCornerShape(9.dp))
                  .background(HudCyan.copy(alpha = 0.14f))
                  .border(1.dp, HudCyan.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = if (isEn) "Payday countdown" else "Hitung mundur gajian",
                tint = HudCyan,
                modifier = Modifier.size(15.dp),
              )
            }
            Column {
              Text(
                text = if (isEn) "Payday" else "Gajian",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = HudInkSecondary,
                maxLines = 1,
              )
              if (paydayResolution == null) {
                Text(
                  text = if (isEn) "Set Date" else "Atur Tgl",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = HudAmberWarm,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              } else {
                val countdownLabel =
                  when {
                    paydayResolution.isToday -> if (isEn) "Today!" else "Hari Ini!"
                    isEn -> "D-${paydayResolution.daysRemaining}"
                    else -> "H-${paydayResolution.daysRemaining}"
                  }
                val dateShort = paydayResolution.effectiveDate.formatShort(strings.language)
                val adjustedTag =
                  if (paydayResolution.wasAdjustedForNonBankDay) {
                    if (isEn) " • Early" else " • Maju"
                  } else {
                    ""
                  }
                Text(
                  text = countdownLabel,
                  style =
                    MaterialTheme.typography.labelLarge.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.ExtraBold,
                    ),
                  color = if (paydayResolution.isToday) HudNeonEmerald else HudAmberWarm,
                  maxLines = 1,
                )
                Text(
                  text = "$dateShort$adjustedTag",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                  color = HudInkMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SmartShiftCircularDial(
  progress: ShiftLiveProgress,
  pulse: Float,
  isEn: Boolean,
  modifier: Modifier = Modifier,
) {
  val totalLabel =
    when {
      progress.phase == ShiftLivePhase.IN_PROGRESS && progress.remainingMinutes > 0 -> {
        val h = progress.remainingMinutes / 60
        val m = progress.remainingMinutes % 60
        if (h > 0 && m > 0) "${h}j ${m}m" else if (h > 0) "${h}j" else "${m}m"
      }
      progress.totalShiftMinutes > 0 -> {
        val h = progress.totalShiftMinutes / 60
        val m = progress.totalShiftMinutes % 60
        val unit = if (isEn) "h" else "j"
        if (m == 0) "$h$unit" else "${h}$unit${m}"
      }
      progress.phase == ShiftLivePhase.OFF -> "OFF"
      progress.phase == ShiftLivePhase.LEAVE -> if (isEn) "LVE" else "CUTI"
      else -> "--"
    }

  val subCaption =
    when (progress.phase) {
      ShiftLivePhase.IN_PROGRESS -> if (isEn) "Remaining" else "Sisa Shift"
      ShiftLivePhase.COMPLETED -> if (isEn) "Total Shift" else "Total Shift"
      ShiftLivePhase.UPCOMING -> if (isEn) "Total Shift" else "Durasi"
      ShiftLivePhase.OFF -> if (isEn) "Rest Day" else "Hari Libur"
      ShiftLivePhase.LEAVE -> if (isEn) "Leave" else "Cuti"
      ShiftLivePhase.UNCONFIGURED -> if (isEn) "Unset" else "Kosong"
    }

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val outerRadius = size.minDimension * 0.46f
      val trackRadius = size.minDimension * 0.39f
      val strokeW = 7.dp.toPx()

      // Outer subtle glow ring
      drawCircle(
        color = HudCyan.copy(alpha = 0.22f),
        radius = outerRadius,
        center = center,
        style = Stroke(width = 1.4.dp.toPx()),
      )

      // Dark radar inner dial fill
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xFF0A242D), HudBgDeep),
            center = center,
            radius = trackRadius,
          ),
        radius = trackRadius,
        center = center,
      )

      // 12 tick marks inside dial
      val tickOuter = trackRadius - 6.dp.toPx()
      val tickInner = tickOuter - 4.5.dp.toPx()
      for (i in 0 until 12) {
        val angleRad = (-90.0 + i * 30.0) * PI / 180.0
        val sx = center.x + (tickInner * cos(angleRad)).toFloat()
        val sy = center.y + (tickInner * sin(angleRad)).toFloat()
        val ex = center.x + (tickOuter * cos(angleRad)).toFloat()
        val ey = center.y + (tickOuter * sin(angleRad)).toFloat()
        drawLine(
          color = if (i % 3 == 0) HudCyan.copy(alpha = 0.7f) else HudInkMuted.copy(alpha = 0.35f),
          start = Offset(sx, sy),
          end = Offset(ex, ey),
          strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      // Base circular progress track
      drawCircle(
        color = Color(0xFF0C2D36),
        radius = trackRadius,
        center = center,
        style = Stroke(width = strokeW),
      )

      // Dynamic sweep progress arc (0..360)
      val sweep = (progress.progressFraction.coerceIn(0f, 1f) * 360f)
      if (sweep > 0.5f) {
        drawArc(
          brush =
            Brush.sweepGradient(
              colors = listOf(HudLimeGlow, HudNeonEmerald, HudCyan, HudNeonEmerald, HudLimeGlow),
              center = center,
            ),
          startAngle = -90f,
          sweepAngle = sweep,
          useCenter = false,
          topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
          size = Size(trackRadius * 2f, trackRadius * 2f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        // Glowing endpoint orb on the arc tip
        val tipAngleRad = (-90.0 + sweep) * PI / 180.0
        val tipX = center.x + (trackRadius * cos(tipAngleRad)).toFloat()
        val tipY = center.y + (trackRadius * sin(tipAngleRad)).toFloat()
        drawCircle(
          color = HudNeonEmerald.copy(alpha = 0.42f * pulse),
          radius = 7.dp.toPx(),
          center = Offset(tipX, tipY),
        )
        drawCircle(
          color = Color.White,
          radius = 3.dp.toPx(),
          center = Offset(tipX, tipY),
        )
      }

      // Dynamic analog hands driven by actual current time of day
      val hourAngleDeg = ((progress.currentMinutesOfDay % 720) / 720.0) * 360.0 - 90.0
      val minuteAngleDeg = ((progress.currentMinutesOfDay % 60) / 60.0) * 360.0 - 90.0
      val handCenter = Offset(center.x, center.y - trackRadius * 0.24f)
      val hourLen = trackRadius * 0.28f
      val minLen = trackRadius * 0.38f

      drawLine(
        color = HudInkPrimary.copy(alpha = 0.9f),
        start = handCenter,
        end =
          Offset(
            handCenter.x + (hourLen * cos(hourAngleDeg * PI / 180.0)).toFloat(),
            handCenter.y + (hourLen * sin(hourAngleDeg * PI / 180.0)).toFloat(),
          ),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = HudCyan,
        start = handCenter,
        end =
          Offset(
            handCenter.x + (minLen * cos(minuteAngleDeg * PI / 180.0)).toFloat(),
            handCenter.y + (minLen * sin(minuteAngleDeg * PI / 180.0)).toFloat(),
          ),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawCircle(
        color = HudNeonEmerald,
        radius = 2.8.dp.toPx(),
        center = handCenter,
      )
    }

    // Center Digital Readout positioned below hands inside dial
    Column(
      modifier = Modifier.padding(top = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = totalLabel,
        style =
          MaterialTheme.typography.titleSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
          ),
        color = HudInkPrimary,
        maxLines = 1,
      )
      Text(
        text = subCaption,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
        color = HudInkSecondary,
        maxLines = 1,
      )
    }
  }
}
