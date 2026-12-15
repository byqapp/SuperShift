package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AuroraMotion {
  fun <T> cardSpring() = spring<T>(
    dampingRatio = 0.84f,
    stiffness = Spring.StiffnessMediumLow,
  )

  fun <T> pressSpring() = spring<T>(
    dampingRatio = 0.74f,
    stiffness = Spring.StiffnessMedium,
  )

  fun <T> tabSpring() = spring<T>(
    dampingRatio = 0.80f,
    stiffness = Spring.StiffnessMedium,
  )

  fun <T> feedbackSpring() = spring<T>(
    dampingRatio = 0.76f,
    stiffness = Spring.StiffnessMediumLow,
  )
}

@Immutable
data class AuroraPalette(
  val isDark: Boolean,
  val glassSurface: Color,
  val glassElevated: Color,
  val glassInner: Color,
  val glassBorderTop: Color,
  val glassBorderBottom: Color,
  val specularHighlight: Color,
  val shadowColor: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val accentPrimary: Color,
  val accentSecondary: Color,
  val accentViolet: Color,
  val accentPeach: Color,
  val accentGradient: List<Color>,
  val heroGradient: List<Color>,
  val pagi: Color = AuroraStatusPagi,
  val sore: Color = AuroraStatusSore,
  val malam: Color = AuroraStatusMalam,
  val off: Color = AuroraStatusOff,
  val hadir: Color = AuroraStatusHadir,
  val lembur: Color = AuroraStatusLembur,
  val absen: Color = AuroraStatusAbsen,
) {
  companion object {
    val Light =
      AuroraPalette(
        isDark = false,
        glassSurface = AuroraLightGlassSurface,
        glassElevated = AuroraLightGlassElevated,
        glassInner = AuroraLightGlassInner,
        glassBorderTop = Color.White.copy(alpha = 0.94f),
        glassBorderBottom = Color(0xFF93C5FD).copy(alpha = 0.42f),
        specularHighlight = Color.White.copy(alpha = 0.65f),
        shadowColor = Color(0xFF3B82F6).copy(alpha = 0.14f),
        textPrimary = AuroraLightOnSurface,
        textSecondary = AuroraLightOnSurfaceVariant,
        textMuted = Color(0xFF64748B),
        accentPrimary = AuroraStatusPagi,
        accentSecondary = AuroraPeriwinkle,
        accentViolet = AuroraSoftViolet,
        accentPeach = AuroraPeach,
        accentGradient = listOf(AuroraSkyBlue, AuroraStatusPagi, AuroraSoftViolet),
        heroGradient =
          listOf(
            Color(0xF5FFFFFF),
            Color(0xF2EBF5FF),
            Color(0xF2F3EEFF),
          ),
      )

    val Dark =
      AuroraPalette(
        isDark = true,
        glassSurface = AuroraDarkGlassSurface,
        glassElevated = AuroraDarkGlassElevated,
        glassInner = AuroraDarkGlassInner,
        glassBorderTop = Color.White.copy(alpha = 0.24f),
        glassBorderBottom = AuroraSkyBlue.copy(alpha = 0.20f),
        specularHighlight = Color.White.copy(alpha = 0.10f),
        shadowColor = Color(0xFF020617).copy(alpha = 0.55f),
        textPrimary = AuroraDarkOnSurface,
        textSecondary = AuroraDarkOnSurfaceVariant,
        textMuted = Color(0xFF94A3B8),
        accentPrimary = AuroraSkyBlue,
        accentSecondary = AuroraPeriwinkle,
        accentViolet = AuroraLavender,
        accentPeach = AuroraPeach,
        accentGradient = listOf(AuroraCyan, AuroraStatusPagi, AuroraSoftViolet, AuroraPeach),
        heroGradient =
          listOf(
            Color(0xE80E2346),
            Color(0xE8171F45),
            Color(0xE81F1B42),
          ),
      )
  }
}

val LocalIosAuroraEnabled = staticCompositionLocalOf { false }
val LocalAuroraPalette = staticCompositionLocalOf { AuroraPalette.Dark }

fun Modifier.auroraPressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.975f,
): Modifier = composed {
  val themeId = LocalAppThemeId.current
  val enabled = themeId != AppThemeId.DEFAULT || LocalIosAuroraEnabled.current
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (enabled && pressed) pressedScale else 1f,
      animationSpec = AuroraMotion.pressSpring(),
      label = "aurora_press_scale",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

fun Modifier.themedPressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.975f,
): Modifier = composed {
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (pressed) pressedScale else 1f,
      animationSpec = AuroraMotion.pressSpring(),
      label = "themed_press_scale",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

@Composable
fun AuroraGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape? = null,
  elevated: Boolean = false,
  accentTint: Color? = null,
  shadowElevation: Dp? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalThemeTokens.current
  val themeId = tokens.themeId
  val resolvedShape = shape ?: RoundedCornerShape(tokens.cardCornerDp.dp)
  val resolvedShadow =
    shadowElevation
      ?: when (themeId) {
        AppThemeId.INDUSTRIAL_COMMAND -> if (elevated) 6.dp else 2.dp
        AppThemeId.PASTEL_DREAM -> if (elevated) 10.dp else 6.dp
        AppThemeId.OBSIDIAN_YELLOW_GLASS -> if (elevated) 12.dp else 8.dp
        AppThemeId.IOS_AURORA -> 8.dp
        AppThemeId.DEFAULT -> if (elevated) 6.dp else 2.dp
      }

  val baseColor =
    when {
      tokens.prefersGlassSurface -> if (elevated) tokens.glassElevatedBg else tokens.glassSurfaceBg
      elevated -> tokens.cardElevatedBg
      else -> tokens.cardBg
    }
  val clarity = tokens.glassTransparency.coerceIn(0f, 1f)
  val topRimColor =
    if (tokens.prefersGlassSurface) {
      Color.White.copy(
        alpha =
          if (tokens.isDark) 0.14f + clarity * 0.16f
          else 0.62f + clarity * 0.28f
      )
    } else {
      tokens.glassBorderTop
    }

  val borderBrush =
    Brush.linearGradient(
      colors =
        if (accentTint != null) {
          listOf(
            accentTint.copy(alpha = if (tokens.isDark) 0.62f else 0.64f),
            topRimColor,
            tokens.glassBorderBottom,
          )
        } else {
          listOf(
            tokens.glassBorderTop,
            tokens.accentSecondary.copy(alpha = if (tokens.prefersGlassSurface) (0.14f + clarity * 0.16f) else 0.10f),
            tokens.glassBorderBottom,
          )
        }
    )

  val effectiveShadow =
    if (tokens.prefersGlassSurface || baseColor.alpha < 0.99f) 0.dp else resolvedShadow

  Box(
    modifier =
      modifier
        .then(
          if (effectiveShadow > 0.dp) {
            Modifier.shadow(
              elevation = effectiveShadow,
              shape = resolvedShape,
              ambientColor = tokens.shadowColor,
              spotColor = tokens.shadowColor,
            )
          } else {
            Modifier
          }
        )
        .clip(resolvedShape)
        .background(
          brush =
            Brush.linearGradient(
              colors =
                if (tokens.prefersGlassSurface) {
                  val topTint =
                    if (tokens.isDark) {
                      baseColor.copy(alpha = (baseColor.alpha + 0.04f).coerceAtMost(0.92f))
                    } else {
                      Color.White.copy(alpha = (baseColor.alpha + 0.05f).coerceAtMost(0.90f))
                    }
                  val bottomTint =
                    baseColor.copy(alpha = (baseColor.alpha * 0.90f).coerceAtLeast(0.24f))
                  listOf(topTint, baseColor, bottomTint)
                } else {
                  listOf(baseColor, baseColor)
                }
            )
        )
        .drawBehind {
          if (themeId == AppThemeId.INDUSTRIAL_COMMAND) {
            // Precision industrial top bezel highlight & glass sheen when Liquid Glass active
            if (tokens.prefersGlassSurface) {
              drawRect(
                brush =
                  Brush.verticalGradient(
                    colors = listOf(tokens.specularHighlight, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.30f,
                  )
              )
            }
            drawLine(
              color = (accentTint ?: tokens.accentPrimary).copy(alpha = if (tokens.isDark) 0.56f else 0.38f),
              start = Offset(0f, 1.dp.toPx()),
              end = Offset(size.width, 1.dp.toPx()),
              strokeWidth = 1.5.dp.toPx(),
            )
          } else {
            // Refractive top specular wash + diagonal glass catchlight (never blurs child text)
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors = listOf(tokens.specularHighlight, Color.Transparent),
                  startY = 0f,
                  endY = size.height * (0.32f + clarity * 0.08f),
                )
            )
            if (tokens.prefersGlassSurface) {
              val rimInset = 10.dp.toPx().coerceAtMost(size.width * 0.2f)
              drawLine(
                brush =
                  Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, topRimColor, Color.Transparent)
                  ),
                start = Offset(rimInset, 1.dp.toPx()),
                end = Offset(size.width - rimInset, 1.dp.toPx()),
                strokeWidth = 1.2.dp.toPx(),
              )
            }
            if (accentTint != null) {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        accentTint.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                        Color.Transparent,
                      ),
                    center = Offset(size.width * 0.88f, size.height * 0.14f),
                    radius = size.width * 0.65f,
                  ),
                center = Offset(size.width * 0.88f, size.height * 0.14f),
                radius = size.width * 0.65f,
              )
            }
          }
        }
        .border(BorderStroke(1.dp, borderBrush), resolvedShape),
  ) {
    CompositionLocalProvider(LocalContentColor provides tokens.textPrimary) {
      content()
    }
  }
}

@Composable
fun AuroraGlassCard(
  modifier: Modifier = Modifier,
  shape: Shape? = null,
  elevated: Boolean = false,
  accentTint: Color? = null,
  contentPadding: Dp = 16.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  AuroraGlassSurface(
    modifier = modifier.fillMaxWidth(),
    shape = shape,
    elevated = elevated,
    accentTint = accentTint,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(contentPadding),
      content = content,
    )
  }
}

@Composable
fun ThemedCardSurface(
  modifier: Modifier = Modifier,
  elevated: Boolean = false,
  accentTint: Color? = null,
  contentPadding: Dp = 16.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  AuroraGlassCard(
    modifier = modifier,
    elevated = elevated,
    accentTint = accentTint,
    contentPadding = contentPadding,
    content = content,
  )
}

@Composable
fun rememberAuroraBorderStroke(accent: Color? = null): BorderStroke {
  val tokens = LocalThemeTokens.current
  val topColor = accent?.copy(alpha = if (tokens.isDark) 0.56f else 0.58f) ?: tokens.glassBorderTop
  return remember(tokens, accent) {
    BorderStroke(
      width = 1.dp,
      brush = Brush.verticalGradient(listOf(topColor, tokens.glassBorderBottom)),
    )
  }
}

@Composable
fun AuroraSwatchesPreview(
  modifier: Modifier = Modifier,
  themeId: AppThemeId = AppThemeId.IOS_AURORA,
) {
  val swatches = remember(themeId) { themeIdSwatches(themeId) }
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.Transparent,
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier.background(Brush.horizontalGradient(swatches)),
    )
  }
}
