package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val InterFontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

fun shiftTypography(
  scaleFactor: Float = 1.0f,
  fontFamily: FontFamily = PlusJakartaSansFamily,
): Typography =
  Typography(
    displaySmall =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (32f * scaleFactor).sp,
        lineHeight = (40f * scaleFactor).sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
      ),
    headlineLarge =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scaleFactor).sp,
        lineHeight = (36f * scaleFactor).sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
      ),
    headlineMedium =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (24f * scaleFactor).sp,
        lineHeight = (32f * scaleFactor).sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum",
      ),
    headlineSmall =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (22f * scaleFactor).sp,
        lineHeight = (28f * scaleFactor).sp,
        fontFeatureSettings = "tnum",
      ),
    titleLarge =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (20f * scaleFactor).sp,
        lineHeight = (26f * scaleFactor).sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (16f * scaleFactor).sp,
        lineHeight = (22f * scaleFactor).sp,
        letterSpacing = 0.1.sp,
      ),
    titleSmall =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scaleFactor).sp,
        lineHeight = (20f * scaleFactor).sp,
        letterSpacing = 0.1.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scaleFactor).sp,
        lineHeight = (24f * scaleFactor).sp,
        letterSpacing = 0.15.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scaleFactor).sp,
        lineHeight = (20f * scaleFactor).sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = "tnum",
      ),
    bodySmall =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scaleFactor).sp,
        lineHeight = (18f * scaleFactor).sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
      ),
    labelLarge =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scaleFactor).sp,
        lineHeight = (20f * scaleFactor).sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
      ),
    labelMedium =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scaleFactor).sp,
        lineHeight = (16f * scaleFactor).sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum",
      ),
    labelSmall =
      TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11.5f * scaleFactor).sp,
        lineHeight = (16f * scaleFactor).sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum",
      ),
  )

val ShiftTypography = shiftTypography(1.0f)
