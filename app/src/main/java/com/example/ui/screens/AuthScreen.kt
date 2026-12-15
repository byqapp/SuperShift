package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.BuildConfig
import com.example.R
import com.example.auth.GoogleAuthManager
import com.example.auth.GoogleSignInResult
import com.example.data.model.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AuroraGlassSurface
import com.example.ui.theme.AuroraMotion
import com.example.ui.theme.AuroraPeriwinkle
import com.example.ui.theme.AuroraSkyBlue
import com.example.ui.theme.AuroraSoftViolet
import com.example.ui.theme.AuroraStatusPagi
import com.example.ui.theme.ContrastProtection
import com.example.ui.theme.IndustrialDarkInk
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ModernDarkBackdrop
import com.example.ui.theme.ObsidianInkOnYellow
import com.example.ui.theme.ObsidianYellowHighlight
import com.example.ui.theme.ObsidianYellowPrimary
import com.example.ui.theme.ObsidianYellowSecondary
import com.example.ui.theme.PastelBabyBlue
import com.example.ui.theme.PastelLightTextPrimary
import com.example.ui.theme.PastelSoftLavender
import com.example.ui.theme.PastelSoftPink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val PitchBlackBg = Color(0xFF050505)
private val EmeraldGlow = Color(0xFF14F178)
private val EmeraldButtonEnd = Color(0xFF0CC872)
private val CyanGlow = Color(0xFF00D4FF)
private val CyanButtonStart = Color(0xFF00AFE8)
private val OrangeReminder = Color(0xFFFF9224)
private val DarkCardSurface = Color(0xFF0B0E11)
private val MutedTextGray = Color(0xFF9CA3AF)
private val TaglineTextSilver = Color(0xFFD1D5DB)

@Composable
fun AuthScreen(
  googleAuthManager: GoogleAuthManager,
  appVersionName: String = BuildConfig.VERSION_NAME,
  onAuthSuccess: () -> Unit = {},
  authScope: CoroutineScope = rememberCoroutineScope(),
) {
  val context = LocalContext.current
  val view = LocalView.current
  val strings = LocalAppStrings.current
  val isEn = strings.language == AppLanguage.ENGLISH
  val tokens = LocalThemeTokens.current
  val themeId = tokens.themeId
  val isDarkTheme = tokens.isDark
  val usePitchDefaultDark = themeId == AppThemeId.DEFAULT && isDarkTheme

  var isCheckingSession by remember { mutableStateOf(true) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var infoMessage by remember { mutableStateOf<String?>(null) }
  var contentVisible by remember { mutableStateOf(false) }

  DisposableEffect(view, themeId, isDarkTheme) {
    val window = context.findAuthActivity()?.window
    if (window != null && !view.isInEditMode) {
      val controller = WindowCompat.getInsetsController(window, view)
      val previousLightStatus = controller.isAppearanceLightStatusBars
      val previousLightNav = controller.isAppearanceLightNavigationBars
      val wantLightBars = !isDarkTheme
      if (controller.isAppearanceLightStatusBars != wantLightBars) {
        controller.isAppearanceLightStatusBars = wantLightBars
      }
      if (controller.isAppearanceLightNavigationBars != wantLightBars) {
        controller.isAppearanceLightNavigationBars = wantLightBars
      }
      onDispose {
        if (controller.isAppearanceLightStatusBars != previousLightStatus) {
          controller.isAppearanceLightStatusBars = previousLightStatus
        }
        if (controller.isAppearanceLightNavigationBars != previousLightNav) {
          controller.isAppearanceLightNavigationBars = previousLightNav
        }
      }
    } else {
      onDispose {}
    }
  }

  LaunchedEffect(Unit) {
    contentVisible = true
    val activityCtx = context.findAuthActivity() ?: context
    when (val res = googleAuthManager.trySilentSignIn(activityCtx)) {
      is GoogleSignInResult.Success -> {
        isCheckingSession = false
        onAuthSuccess()
      }
      else -> {
        isCheckingSession = false
      }
    }
  }

  Box(
    modifier = Modifier.fillMaxSize().background(if (usePitchDefaultDark) PitchBlackBg else Color.Transparent),
  ) {
    if (usePitchDefaultDark) {
      AuthAmbientBackdrop(modifier = Modifier.fillMaxSize())
    } else {
      ModernDarkBackdrop(modifier = Modifier.fillMaxSize())
    }

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentAlignment = Alignment.Center,
    ) {
      val isCompactHeight = maxHeight < 650.dp
      val containerMinHeight = maxHeight
      val scrollState = rememberScrollState()

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 460.dp)
            .heightIn(min = containerMinHeight)
            .verticalScroll(scrollState)
            .padding(
              horizontal = 24.dp,
              vertical = if (isCompactHeight) 14.dp else 20.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(if (isCompactHeight) 6.dp else 12.dp))

        AnimatedVisibility(
          visible = contentVisible,
          enter =
            fadeIn(tween(300, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(300, easing = FastOutSlowInEasing)) { -20 },
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HeroOrbitalLogo(isCompact = isCompactHeight)

            Spacer(Modifier.height(if (isCompactHeight) 14.dp else 18.dp))

            val brandName =
              remember(themeId, isDarkTheme) {
                buildAnnotatedString {
                  withStyle(SpanStyle(color = if (usePitchDefaultDark) Color.White else tokens.textPrimary)) {
                    append("Super")
                  }
                  withStyle(
                    SpanStyle(
                      brush =
                        Brush.horizontalGradient(
                          colors =
                            when {
                              usePitchDefaultDark -> listOf(Color(0xFF39F97C), Color(0xFF00E5A3), CyanGlow)
                              themeId == AppThemeId.IOS_AURORA -> listOf(tokens.accentPrimary, AuroraStatusPagi, tokens.accentSecondary)
                              themeId == AppThemeId.INDUSTRIAL_COMMAND -> listOf(tokens.accentPrimary, tokens.accentSecondary)
                              themeId == AppThemeId.PASTEL_DREAM -> listOf(tokens.accentPrimary, tokens.accentSecondary, tokens.chartQuaternary)
                              themeId == AppThemeId.OBSIDIAN_YELLOW_GLASS -> listOf(ObsidianYellowPrimary, ObsidianYellowHighlight, ObsidianYellowSecondary)
                              else -> listOf(tokens.accentPrimary, tokens.accentSecondary)
                            }
                        )
                    )
                  ) {
                    append("Shift")
                  }
                }
              }

            Text(
              text = brandName,
              style =
                MaterialTheme.typography.displaySmall.copy(
                  fontSize = if (isCompactHeight) 32.sp else 36.sp,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = (-0.8).sp,
                ),
            )

            Spacer(Modifier.height(4.dp))

            Text(
              text = strings.authTagline,
              style =
                MaterialTheme.typography.bodyMedium.copy(
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Medium,
                ),
              color = if (usePitchDefaultDark) TaglineTextSilver else tokens.textSecondary,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("auth_tagline_text"),
            )

            Spacer(Modifier.height(10.dp))

            Canvas(modifier = Modifier.width(170.dp).height(10.dp)) {
              val path =
                Path().apply {
                  moveTo(size.width * 0.04f, size.height * 0.9f)
                  quadraticTo(
                    size.width * 0.45f,
                    size.height * 0.05f,
                    size.width * 0.96f,
                    size.height * 0.45f,
                  )
                }
              drawPath(
                path = path,
                brush =
                  Brush.horizontalGradient(
                    colors =
                      if (usePitchDefaultDark) {
                        listOf(
                          EmeraldGlow.copy(alpha = 0.85f),
                          CyanGlow.copy(alpha = 0.5f),
                          Color.Transparent,
                        )
                      } else {
                        listOf(
                          tokens.accentPrimary.copy(alpha = 0.85f),
                          tokens.accentSecondary.copy(alpha = 0.55f),
                          Color.Transparent,
                        )
                      }
                  ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }
        }

        Spacer(Modifier.height(if (isCompactHeight) 16.dp else 22.dp))

        AnimatedVisibility(
          visible = contentVisible,
          enter =
            fadeIn(tween(320, delayMillis = 70, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(320, delayMillis = 70, easing = FastOutSlowInEasing)) { 18 },
        ) {
          FeatureHighlightsBar(
            scheduleLabel = strings.authFeatureSchedule,
            attendanceLabel = strings.authFeatureAttendance,
            reminderLabel = strings.authFeatureReminder,
          )
        }

        Spacer(Modifier.height(if (isCompactHeight) 18.dp else 26.dp))

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(tokens.cardCornerDp.dp),
            color = tokens.dangerBg,
            border = BorderStroke(1.dp, tokens.dangerBorder),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("auth_error_banner"),
          ) {
            Text(
              text = errorMessage!!,
              style = MaterialTheme.typography.bodySmall,
              color = tokens.dangerFg,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
          }
        }

        if (!infoMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(tokens.cardCornerDp.dp),
            color = tokens.successBg,
            border = BorderStroke(1.dp, tokens.successBorder),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("auth_info_banner"),
          ) {
            Text(
              text = infoMessage!!,
              style = MaterialTheme.typography.bodySmall,
              color = tokens.successFg,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
          }
        }

        AnimatedVisibility(
          visible = contentVisible,
          enter =
            fadeIn(tween(340, delayMillis = 120, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(340, delayMillis = 120, easing = FastOutSlowInEasing)) { 24 },
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (isCheckingSession) {
              val checkingRow: @Composable () -> Unit = {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = if (usePitchDefaultDark) CyanGlow else tokens.accentPrimary,
                    strokeWidth = 2.2.dp,
                  )
                  Spacer(Modifier.width(12.dp))
                  Text(
                    text = strings.authCheckingSession,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (usePitchDefaultDark) TaglineTextSilver else tokens.textSecondary,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
              if (tokens.prefersGlassSurface) {
                AuroraGlassSurface(
                  shape = RoundedCornerShape(tokens.cardCornerDp.dp),
                  elevated = true,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  checkingRow()
                }
              } else {
                Surface(
                  shape = RoundedCornerShape(tokens.cardCornerDp.dp),
                  color = if (usePitchDefaultDark) DarkCardSurface.copy(alpha = 0.92f) else tokens.cardBg,
                  border = BorderStroke(1.dp, if (usePitchDefaultDark) CyanGlow.copy(alpha = 0.30f) else tokens.borderStrong),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  checkingRow()
                }
              }
            } else {
              GoogleSignInGradientButton(
                text = if (isSigningIn) strings.authConnectingGoogle else strings.authSignInGoogle,
                isBusy = isSigningIn,
                enabled = !isSigningIn,
                onClick = {
                  errorMessage = null
                  infoMessage = null
                  isSigningIn = true
                  authScope.launch {
                    val activityCtx = context.findAuthActivity() ?: context
                    when (val res = googleAuthManager.signInWithGoogle(activityCtx)) {
                      is GoogleSignInResult.Success -> {
                        isSigningIn = false
                        onAuthSuccess()
                      }
                      is GoogleSignInResult.Cancelled -> {
                        isSigningIn = false
                        infoMessage =
                          if (isEn) "Google sign-in was cancelled."
                          else "Proses masuk Google dibatalkan."
                      }
                      is GoogleSignInResult.NoCredential -> {
                        isSigningIn = false
                        errorMessage =
                          if (isEn) "No Google account found on this device."
                          else "Tidak ada akun Google aktif ditemukan di perangkat ini."
                      }
                      is GoogleSignInResult.Failure -> {
                        isSigningIn = false
                        errorMessage = res.message
                      }
                    }
                  }
                },
              )
            }
          }
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(16.dp))
        val resolvedVersion = appVersionName.trim().ifBlank { BuildConfig.VERSION_NAME }
        Text(
          text = "SuperShift byQ App • v$resolvedVersion",
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontSize = 11.sp,
              letterSpacing = 0.2.sp,
            ),
          color = if (usePitchDefaultDark) MutedTextGray else tokens.textMuted,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(bottom = 4.dp).testTag("auth_version_footer"),
        )
      }
    }
  }
}

@Composable
private fun AuthAmbientBackdrop(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              EmeraldGlow.copy(alpha = 0.09f),
              CyanGlow.copy(alpha = 0.04f),
              Color.Transparent,
            ),
          center = Offset(w * 0.5f, h * 0.23f),
          radius = w * 0.65f,
        ),
      center = Offset(w * 0.5f, h * 0.23f),
      radius = w * 0.65f,
    )

    val primaryWave =
      Path().apply {
        moveTo(0f, h * 0.90f)
        cubicTo(
          w * 0.24f,
          h * 0.84f,
          w * 0.58f,
          h * 0.96f,
          w,
          h * 0.86f,
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
      }
    drawPath(
      path = primaryWave,
      brush =
        Brush.verticalGradient(
          colors =
            listOf(
              EmeraldGlow.copy(alpha = 0.16f),
              CyanGlow.copy(alpha = 0.08f),
              Color.Transparent,
            ),
          startY = h * 0.84f,
          endY = h,
        ),
    )

    val primaryCrest =
      Path().apply {
        moveTo(0f, h * 0.90f)
        cubicTo(
          w * 0.24f,
          h * 0.84f,
          w * 0.58f,
          h * 0.96f,
          w,
          h * 0.86f,
        )
      }
    drawPath(
      path = primaryCrest,
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              EmeraldGlow.copy(alpha = 0.65f),
              CyanGlow.copy(alpha = 0.55f),
              CyanGlow.copy(alpha = 0.18f),
            )
        ),
      style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )

    val secondaryWave =
      Path().apply {
        moveTo(0f, h * 0.95f)
        cubicTo(
          w * 0.35f,
          h * 0.99f,
          w * 0.68f,
          h * 0.87f,
          w,
          h * 0.92f,
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
      }
    drawPath(
      path = secondaryWave,
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              Color.Transparent,
              CyanGlow.copy(alpha = 0.12f),
              EmeraldGlow.copy(alpha = 0.10f),
            )
        ),
    )
  }
}

@Composable
private fun HeroOrbitalLogo(isCompact: Boolean) {
  val containerHeight = if (isCompact) 124.dp else 148.dp
  val iconSize = if (isCompact) 88.dp else 104.dp

  Box(
    modifier = Modifier.width(260.dp).height(containerHeight),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)

      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                CyanGlow.copy(alpha = 0.24f),
                EmeraldGlow.copy(alpha = 0.16f),
                Color.Transparent,
              ),
            center = center,
            radius = size.minDimension * 0.65f,
          ),
        center = center,
        radius = size.minDimension * 0.65f,
      )

      rotate(degrees = -18f, pivot = center) {
        val ovalW = size.width * 0.88f
        val ovalH = size.height * 0.52f
        val topLeft = Offset(center.x - ovalW / 2f, center.y - ovalH / 2f)
        drawArc(
          brush =
            Brush.sweepGradient(
              colors =
                listOf(
                  Color.Transparent,
                  EmeraldGlow.copy(alpha = 0.72f),
                  CyanGlow.copy(alpha = 0.82f),
                  Color.Transparent,
                ),
              center = center,
            ),
          startAngle = 15f,
          sweepAngle = 215f,
          useCenter = false,
          topLeft = topLeft,
          size = Size(ovalW, ovalH),
          style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
      }
    }

    Box(
      modifier =
        Modifier.size(iconSize)
          .clip(RoundedCornerShape(26.dp))
          .border(
            width = 1.2.dp,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    EmeraldGlow.copy(alpha = 0.65f),
                    CyanGlow.copy(alpha = 0.65f),
                  )
              ),
            shape = RoundedCornerShape(26.dp),
          ),
    ) {
      Image(
        painter = painterResource(id = R.drawable.supershift_launcher_icon),
        contentDescription = "Logo SuperShift",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun FeatureHighlightsBar(
  scheduleLabel: String,
  attendanceLabel: String,
  reminderLabel: String,
) {
  val tokens = LocalThemeTokens.current
  val usePitchDefaultDark = tokens.themeId == AppThemeId.DEFAULT && tokens.isDark
  val cardShape = RoundedCornerShape(tokens.cardCornerDp.dp)
  val labelColor = if (usePitchDefaultDark) Color(0xFFE5E7EB) else tokens.textPrimary
  val dividerColor = if (usePitchDefaultDark) Color.White.copy(alpha = 0.09f) else tokens.dividerColor
  val pagiTint =
    if (usePitchDefaultDark) EmeraldGlow
    else ContrastProtection.ensureLargeOrUiContrast(tokens.shiftPagiAccent, tokens.shiftPagiBg, canvasBg = tokens.cardBg)
  val statsTint =
    if (usePitchDefaultDark) CyanGlow
    else ContrastProtection.ensureLargeOrUiContrast(tokens.accentSecondary, tokens.infoBg, canvasBg = tokens.cardBg)
  val reminderTint =
    if (usePitchDefaultDark) OrangeReminder
    else ContrastProtection.ensureLargeOrUiContrast(tokens.shiftSoreAccent, tokens.shiftSoreBg, canvasBg = tokens.cardBg)

  val rowContent: @Composable () -> Unit = {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FeatureItem(
        icon = Icons.Outlined.CalendarMonth,
        iconTint = pagiTint,
        badgeColor = if (usePitchDefaultDark) Color(0xFF0B2A1A) else tokens.shiftPagiBg,
        label = scheduleLabel,
        labelColor = labelColor,
        modifier = Modifier.weight(1f),
      )

      FeatureVerticalDivider(dividerColor = dividerColor)

      FeatureItem(
        icon = Icons.Rounded.Assessment,
        iconTint = statsTint,
        badgeColor = if (usePitchDefaultDark) Color(0xFF0A222E) else tokens.infoBg,
        label = attendanceLabel,
        labelColor = labelColor,
        modifier = Modifier.weight(1f),
      )

      FeatureVerticalDivider(dividerColor = dividerColor)

      FeatureItem(
        icon = Icons.Filled.Notifications,
        iconTint = reminderTint,
        badgeColor = if (usePitchDefaultDark) Color(0xFF2D1B09) else tokens.shiftSoreBg,
        label = reminderLabel,
        labelColor = labelColor,
        modifier = Modifier.weight(1f),
      )
    }
  }

  if (tokens.prefersGlassSurface) {
    AuroraGlassSurface(
      shape = cardShape,
      elevated = true,
      modifier = Modifier.fillMaxWidth(),
    ) {
      rowContent()
    }
  } else {
    Surface(
      shape = cardShape,
      color = if (usePitchDefaultDark) DarkCardSurface.copy(alpha = 0.92f) else tokens.cardBg,
      border = BorderStroke(1.dp, if (usePitchDefaultDark) Color.White.copy(alpha = 0.12f) else tokens.borderStrong),
      modifier = Modifier.fillMaxWidth(),
    ) {
      rowContent()
    }
  }
}

@Composable
private fun FeatureVerticalDivider(dividerColor: Color = Color.White.copy(alpha = 0.09f)) {
  Box(
    modifier =
      Modifier.padding(horizontal = 4.dp)
        .width(1.dp)
        .height(28.dp)
        .background(dividerColor),
  )
}

@Composable
private fun FeatureItem(
  icon: ImageVector,
  iconTint: Color,
  badgeColor: Color,
  label: String,
  labelColor: Color = Color(0xFFE5E7EB),
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.size(32.dp)
          .clip(CircleShape)
          .background(badgeColor)
          .border(0.8.dp, iconTint.copy(alpha = 0.28f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(Modifier.width(7.dp))
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.5.sp,
          lineHeight = 13.sp,
          fontWeight = FontWeight.Medium,
        ),
      color = labelColor,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun GoogleSignInGradientButton(
  text: String,
  isBusy: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val themeId = tokens.themeId
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.965f else 1f,
      animationSpec =
        if (themeId != AppThemeId.DEFAULT) AuroraMotion.pressSpring()
        else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
      label = "google_btn_scale",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "google_btn_anim")
  val shimmerOffset by
    infiniteTransition.animateFloat(
      initialValue = -0.55f,
      targetValue = 1.55f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2500, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "google_btn_shimmer",
    )
  val glowAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.24f,
      targetValue = 0.65f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "google_btn_glow",
    )

  val shape = RoundedCornerShape(tokens.cardCornerDp.dp)
  val buttonGradient =
    when (themeId) {
      AppThemeId.IOS_AURORA -> listOf(AuroraStatusPagi, AuroraPeriwinkle, AuroraSoftViolet)
      AppThemeId.INDUSTRIAL_COMMAND -> listOf(tokens.buttonPrimaryBg, tokens.accentSecondary, tokens.buttonPrimaryBg)
      AppThemeId.PASTEL_DREAM -> listOf(PastelSoftLavender, PastelBabyBlue, PastelSoftPink)
      AppThemeId.OBSIDIAN_YELLOW_GLASS -> listOf(ObsidianYellowPrimary, ObsidianYellowHighlight, ObsidianYellowSecondary)
      AppThemeId.DEFAULT ->
        if (tokens.isDark) listOf(CyanButtonStart, Color(0xFF00C298), EmeraldButtonEnd)
        else listOf(tokens.buttonPrimaryBg, tokens.accentPrimary)
    }
  val onButtonInk =
    ContrastProtection.bestOnGradient(
      gradientStops = buttonGradient,
      darkCandidate =
        when (themeId) {
          AppThemeId.PASTEL_DREAM -> PastelLightTextPrimary
          AppThemeId.OBSIDIAN_YELLOW_GLASS -> ObsidianInkOnYellow
          else -> IndustrialDarkInk
        },
      lightCandidate = Color.White,
      canvasBg = tokens.mainCanvasBg,
    )
  val borderColors =
    when (themeId) {
      AppThemeId.IOS_AURORA ->
        listOf(
          Color.White.copy(alpha = glowAlpha + 0.15f),
          AuroraSkyBlue.copy(alpha = glowAlpha + 0.12f),
          AuroraSoftViolet.copy(alpha = glowAlpha + 0.12f),
          Color.White.copy(alpha = glowAlpha + 0.15f),
        )
      AppThemeId.INDUSTRIAL_COMMAND ->
        listOf(
          tokens.accentSecondary.copy(alpha = glowAlpha + 0.20f),
          tokens.borderStrong,
          tokens.accentPrimary.copy(alpha = glowAlpha + 0.20f),
        )
      AppThemeId.PASTEL_DREAM ->
        listOf(
          Color.White.copy(alpha = glowAlpha + 0.25f),
          tokens.borderStrong,
          Color.White.copy(alpha = glowAlpha + 0.25f),
        )
      AppThemeId.OBSIDIAN_YELLOW_GLASS ->
        listOf(
          Color.White.copy(alpha = glowAlpha + 0.22f),
          ObsidianYellowHighlight.copy(alpha = glowAlpha + 0.28f),
          ObsidianYellowPrimary.copy(alpha = glowAlpha + 0.24f),
        )
      AppThemeId.DEFAULT ->
        listOf(
          Color.White.copy(alpha = glowAlpha),
          CyanGlow.copy(alpha = glowAlpha + 0.12f),
          EmeraldGlow.copy(alpha = glowAlpha + 0.12f),
          Color.White.copy(alpha = glowAlpha),
        )
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(60.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .alpha(if (enabled || isBusy) 1f else 0.72f)
        .clip(shape)
        .background(Brush.horizontalGradient(colors = buttonGradient))
        .border(
          width = 1.4.dp,
          brush = Brush.horizontalGradient(colors = borderColors),
          shape = shape,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = onButtonInk),
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        )
        .testTag("google_sign_in_button"),
    contentAlignment = Alignment.Center,
  ) {
    if (!isBusy) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val beamStartX = size.width * shimmerOffset
        val beamWidth = size.width * 0.36f
        drawRect(
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.Transparent,
                  Color.White.copy(alpha = if (themeId == AppThemeId.PASTEL_DREAM) 0.36f else 0.22f),
                  Color.Transparent,
                ),
              start = Offset(beamStartX - beamWidth, 0f),
              end = Offset(beamStartX, size.height),
            )
        )
      }
    }

    if (isBusy) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          color = onButtonInk,
          strokeWidth = 2.2.dp,
        )
        Text(
          text = text,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
          color = onButtonInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Surface(
          shape = CircleShape,
          color = Color.White,
          shadowElevation = 2.dp,
          modifier = Modifier.size(30.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            GoogleEmblemMark(modifier = Modifier.size(18.dp))
          }
        }
        Spacer(Modifier.width(12.dp))
        Text(
          text = text,
          style =
            MaterialTheme.typography.titleMedium.copy(
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.2.sp,
            ),
          color = onButtonInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun GoogleEmblemMark(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val strokeW = size.minDimension * 0.21f
    val inset = strokeW / 2f
    val arcSize = Size(size.width - strokeW, size.height - strokeW)
    val topLeft = Offset(inset, inset)
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = -150f,
      sweepAngle = 115f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeW, cap = StrokeCap.Butt),
    )
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 145f,
      sweepAngle = 68f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeW, cap = StrokeCap.Butt),
    )
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 45f,
      sweepAngle = 104f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeW, cap = StrokeCap.Butt),
    )
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -5f,
      sweepAngle = 55f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeW, cap = StrokeCap.Butt),
    )
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(size.width * 0.50f, size.height * 0.50f),
      end = Offset(size.width * 0.94f, size.height * 0.50f),
      strokeWidth = strokeW,
      cap = StrokeCap.Butt,
    )
  }
}

private tailrec fun Context.findAuthActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAuthActivity()
    else -> null
  }
