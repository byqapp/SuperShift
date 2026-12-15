package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Crisp 24x24 Lucide-style outline vector icons (2dp stroke, round caps & joins).
 */
object LucideIcons {

  private fun lucideIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
  ): ImageVector =
    ImageVector.Builder(
      name = name,
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply(block).build()

  private fun ImageVector.Builder.strokePath(
    pathData: PathBuilder.() -> Unit,
  ) {
    path(
      fill = null,
      stroke = SolidColor(Color.Black),
      strokeLineWidth = 2f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round,
      pathFillType = PathFillType.NonZero,
      pathBuilder = pathData,
    )
  }

  val ArrowLeft: ImageVector by lazy {
    lucideIcon("LucideArrowLeft") {
      strokePath {
        moveTo(19f, 12f)
        lineTo(5f, 12f)
      }
      strokePath {
        moveTo(12f, 19f)
        lineTo(5f, 12f)
        lineTo(12f, 5f)
      }
    }
  }

  val ChevronRight: ImageVector by lazy {
    lucideIcon("LucideChevronRight") {
      strokePath {
        moveTo(9f, 18f)
        lineTo(15f, 12f)
        lineTo(9f, 6f)
      }
    }
  }

  val User: ImageVector by lazy {
    lucideIcon("LucideUser") {
      strokePath {
        moveTo(19f, 21f)
        verticalLineToRelative(-2f)
        arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
        horizontalLineTo(9f)
        arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
        verticalLineToRelative(2f)
      }
      strokePath {
        moveTo(12f, 3f)
        arcToRelative(4f, 4f, 0f, true, false, 0f, 8f)
        arcToRelative(4f, 4f, 0f, true, false, 0f, -8f)
      }
    }
  }

  val Cloud: ImageVector by lazy {
    lucideIcon("LucideCloud") {
      strokePath {
        moveTo(17.5f, 19f)
        horizontalLineTo(9f)
        arcToRelative(7f, 7f, 0f, true, true, 6.71f, -9f)
        horizontalLineToRelative(1.79f)
        arcToRelative(4.5f, 4.5f, 0f, true, true, 0f, 9f)
        close()
      }
    }
  }

  val CloudOff: ImageVector by lazy {
    lucideIcon("LucideCloudOff") {
      strokePath {
        moveTo(2f, 2f)
        lineTo(22f, 22f)
      }
      strokePath {
        moveTo(5.782f, 5.782f)
        arcTo(7f, 7f, 0f, false, false, 9f, 19f)
        horizontalLineToRelative(8.5f)
        arcToRelative(4.5f, 4.5f, 0f, false, false, 1.307f, -0.193f)
      }
      strokePath {
        moveTo(21.532f, 16.5f)
        arcTo(4.5f, 4.5f, 0f, false, false, 17.5f, 10f)
        horizontalLineToRelative(-1.79f)
        arcTo(7.008f, 7.008f, 0f, false, false, 10f, 5.07f)
      }
    }
  }

  val CalendarClock: ImageVector by lazy {
    lucideIcon("LucideCalendarClock") {
      strokePath {
        moveTo(21f, 7.5f)
        verticalLineTo(6f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
        horizontalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
        verticalLineToRelative(14f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
        horizontalLineToRelative(3.5f)
      }
      strokePath {
        moveTo(16f, 2f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(8f, 2f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(3f, 10f)
        horizontalLineToRelative(5f)
      }
      strokePath {
        moveTo(17.5f, 17.5f)
        lineTo(16f, 16.3f)
        verticalLineTo(14f)
      }
      strokePath {
        moveTo(16f, 10f)
        arcToRelative(6f, 6f, 0f, true, false, 0f, 12f)
        arcToRelative(6f, 6f, 0f, true, false, 0f, -12f)
      }
    }
  }

  val Wallet: ImageVector by lazy {
    lucideIcon("LucideWallet") {
      strokePath {
        moveTo(19f, 7f)
        verticalLineTo(4f)
        arcToRelative(1f, 1f, 0f, false, false, -1f, -1f)
        horizontalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, false, 0f, 4f)
        horizontalLineToRelative(15f)
        arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
        verticalLineToRelative(4f)
        horizontalLineToRelative(-3f)
        arcToRelative(2f, 2f, 0f, false, false, 0f, 4f)
        horizontalLineToRelative(3f)
        arcToRelative(1f, 1f, 0f, false, false, 1f, -1f)
        verticalLineToRelative(-2f)
        arcToRelative(1f, 1f, 0f, false, false, -1f, -1f)
      }
      strokePath {
        moveTo(3f, 5f)
        verticalLineToRelative(14f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
        horizontalLineToRelative(15f)
        arcToRelative(1f, 1f, 0f, false, false, 1f, -1f)
        verticalLineToRelative(-4f)
      }
    }
  }

  val Clock: ImageVector by lazy {
    lucideIcon("LucideClock") {
      strokePath {
        moveTo(12f, 2f)
        arcToRelative(10f, 10f, 0f, true, false, 0f, 20f)
        arcToRelative(10f, 10f, 0f, true, false, 0f, -20f)
      }
      strokePath {
        moveTo(12f, 6f)
        verticalLineToRelative(6f)
        lineToRelative(4f, 2f)
      }
    }
  }

  val Percent: ImageVector by lazy {
    lucideIcon("LucidePercent") {
      strokePath {
        moveTo(19f, 5f)
        lineTo(5f, 19f)
      }
      strokePath {
        moveTo(6.5f, 4f)
        arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, 5f)
        arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, -5f)
      }
      strokePath {
        moveTo(17.5f, 15f)
        arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, 5f)
        arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, -5f)
      }
    }
  }

  val Palette: ImageVector by lazy {
    lucideIcon("LucidePalette") {
      strokePath {
        moveTo(12f, 2f)
        arcToRelative(10f, 10f, 0f, false, false, 0f, 20f)
        arcToRelative(1.7f, 1.7f, 0f, false, false, 1.7f, -1.7f)
        curveToRelative(0f, -0.45f, -0.17f, -0.87f, -0.46f, -1.19f)
        arcToRelative(1.7f, 1.7f, 0f, false, true, 1.26f, -2.84f)
        horizontalLineTo(16.5f)
        arcTo(5.5f, 5.5f, 0f, false, false, 22f, 10.77f)
        curveTo(22f, 5.93f, 17.52f, 2f, 12f, 2f)
        close()
      }
      strokePath {
        moveTo(13.5f, 6f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, 1f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, -1f)
      }
      strokePath {
        moveTo(17.5f, 10f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, 1f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, -1f)
      }
      strokePath {
        moveTo(8.5f, 7f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, 1f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, -1f)
      }
      strokePath {
        moveTo(6.5f, 12f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, 1f)
        arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, -1f)
      }
    }
  }

  val Languages: ImageVector by lazy {
    lucideIcon("LucideLanguages") {
      strokePath {
        moveTo(5f, 8f)
        lineToRelative(6f, 6f)
      }
      strokePath {
        moveTo(4f, 14f)
        lineToRelative(6f, -6f)
        lineToRelative(2f, -3f)
      }
      strokePath {
        moveTo(2f, 5f)
        horizontalLineToRelative(12f)
      }
      strokePath {
        moveTo(7f, 2f)
        horizontalLineToRelative(1f)
      }
      strokePath {
        moveTo(22f, 22f)
        lineToRelative(-5f, -10f)
        lineToRelative(-5f, 10f)
      }
      strokePath {
        moveTo(14f, 18f)
        horizontalLineToRelative(6f)
      }
    }
  }

  val DatabaseBackup: ImageVector by lazy {
    lucideIcon("LucideDatabaseBackup") {
      strokePath {
        moveTo(3f, 5f)
        arcToRelative(9f, 3f, 0f, true, false, 18f, 0f)
        arcToRelative(9f, 3f, 0f, true, false, -18f, 0f)
      }
      strokePath {
        moveTo(3f, 12f)
        arcToRelative(9f, 3f, 0f, false, false, 5f, 2.69f)
      }
      strokePath {
        moveTo(21f, 9.3f)
        verticalLineTo(5f)
      }
      strokePath {
        moveTo(3f, 5f)
        verticalLineToRelative(14f)
        arcToRelative(9f, 3f, 0f, false, false, 6.47f, 2.88f)
      }
      strokePath {
        moveTo(12f, 12f)
        verticalLineToRelative(4f)
        horizontalLineToRelative(4f)
      }
      strokePath {
        moveTo(13f, 20f)
        arcToRelative(5f, 5f, 0f, false, false, 9f, -3f)
        arcToRelative(4.5f, 4.5f, 0f, false, false, -4.5f, -4.5f)
        curveToRelative(-1.33f, 0f, -2.54f, 0.54f, -3.41f, 1.41f)
        lineTo(12f, 16f)
      }
    }
  }

  val Info: ImageVector by lazy {
    lucideIcon("LucideInfo") {
      strokePath {
        moveTo(12f, 2f)
        arcToRelative(10f, 10f, 0f, true, false, 0f, 20f)
        arcToRelative(10f, 10f, 0f, true, false, 0f, -20f)
      }
      strokePath {
        moveTo(12f, 16f)
        verticalLineToRelative(-4f)
      }
      strokePath {
        moveTo(12f, 8f)
        horizontalLineToRelative(0.01f)
      }
    }
  }

  val RefreshCw: ImageVector by lazy {
    lucideIcon("LucideRefreshCw") {
      strokePath {
        moveTo(3f, 12f)
        arcToRelative(9f, 9f, 0f, false, true, 9f, -9f)
        arcToRelative(9.75f, 9.75f, 0f, false, true, 6.74f, 2.74f)
        lineTo(21f, 8f)
      }
      strokePath {
        moveTo(21f, 3f)
        verticalLineToRelative(5f)
        horizontalLineToRelative(-5f)
      }
      strokePath {
        moveTo(21f, 12f)
        arcToRelative(9f, 9f, 0f, false, true, -9f, 9f)
        arcToRelative(9.75f, 9.75f, 0f, false, true, -6.74f, -2.74f)
        lineTo(3f, 16f)
      }
      strokePath {
        moveTo(8f, 16f)
        horizontalLineTo(3f)
        verticalLineToRelative(5f)
      }
    }
  }

  val LogIn: ImageVector by lazy {
    lucideIcon("LucideLogIn") {
      strokePath {
        moveTo(15f, 3f)
        horizontalLineToRelative(4f)
        arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
        verticalLineToRelative(14f)
        arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
        horizontalLineToRelative(-4f)
      }
      strokePath {
        moveTo(10f, 17f)
        lineToRelative(5f, -5f)
        lineToRelative(-5f, -5f)
      }
      strokePath {
        moveTo(15f, 12f)
        horizontalLineTo(3f)
      }
    }
  }

  val LogOut: ImageVector by lazy {
    lucideIcon("LucideLogOut") {
      strokePath {
        moveTo(9f, 21f)
        horizontalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
        verticalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
        horizontalLineToRelative(4f)
      }
      strokePath {
        moveTo(16f, 17f)
        lineToRelative(5f, -5f)
        lineToRelative(-5f, -5f)
      }
      strokePath {
        moveTo(21f, 12f)
        horizontalLineTo(9f)
      }
    }
  }

  val Sparkles: ImageVector by lazy {
    lucideIcon("LucideSparkles") {
      strokePath {
        moveTo(9.937f, 15.5f)
        arcTo(2f, 2f, 0f, false, false, 8.5f, 14.063f)
        lineToRelative(-6.135f, -1.582f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, 0f, -0.962f)
        lineTo(8.5f, 9.936f)
        arcTo(2f, 2f, 0f, false, false, 9.937f, 8.5f)
        lineToRelative(1.582f, -6.135f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, 0.963f, 0f)
        lineTo(14.063f, 8.5f)
        arcTo(2f, 2f, 0f, false, false, 15.5f, 9.937f)
        lineToRelative(6.135f, 1.581f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, 0f, 0.964f)
        lineTo(15.5f, 14.063f)
        arcToRelative(2f, 2f, 0f, false, false, -1.437f, 1.437f)
        lineToRelative(-1.582f, 6.135f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, -0.963f, 0f)
        close()
      }
      strokePath {
        moveTo(20f, 3f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(22f, 5f)
        horizontalLineToRelative(-4f)
      }
    }
  }

  val Shield: ImageVector by lazy {
    lucideIcon("LucideShield") {
      strokePath {
        moveTo(20f, 13f)
        curveToRelative(0f, 5f, -3.5f, 7.5f, -7.66f, 8.95f)
        arcToRelative(1f, 1f, 0f, false, true, -0.67f, -0.01f)
        curveTo(7.5f, 20.5f, 4f, 18f, 4f, 13f)
        verticalLineTo(6f)
        arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
        curveToRelative(2f, 0f, 4.5f, -1.2f, 6.24f, -2.72f)
        arcToRelative(1.17f, 1.17f, 0f, false, true, 1.52f, 0f)
        curveTo(14.51f, 3.81f, 17f, 5f, 19f, 5f)
        arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
        close()
      }
    }
  }

  val Heart: ImageVector by lazy {
    lucideIcon("LucideHeart") {
      strokePath {
        moveTo(19f, 14f)
        curveToRelative(1.49f, -1.46f, 3f, -3.21f, 3f, -5.5f)
        arcTo(5.5f, 5.5f, 0f, false, false, 16.5f, 3f)
        curveToRelative(-1.76f, 0f, -3f, 0.5f, -4.5f, 2f)
        curveToRelative(-1.5f, -1.5f, -2.74f, -2f, -4.5f, -2f)
        arcTo(5.5f, 5.5f, 0f, false, false, 2f, 8.5f)
        curveToRelative(0f, 2.3f, 1.5f, 4.05f, 3f, 5.5f)
        lineToRelative(7f, 7f)
        close()
      }
    }
  }

  val Coins: ImageVector by lazy {
    lucideIcon("LucideCoins") {
      strokePath {
        moveTo(8f, 14f)
        arcToRelative(6f, 6f, 0f, true, false, 0f, -12f)
        arcToRelative(6f, 6f, 0f, false, false, 0f, 12f)
        close()
      }
      strokePath {
        moveTo(18.09f, 10.37f)
        arcTo(6f, 6f, 0f, true, true, 10.34f, 18f)
      }
      strokePath {
        moveTo(7f, 6f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(16.71f, 13.88f)
        lineToRelative(0.7f, 0.71f)
        lineToRelative(-2.82f, 2.82f)
      }
    }
  }

  val Bell: ImageVector by lazy {
    lucideIcon("LucideBell") {
      strokePath {
        moveTo(6f, 8f)
        arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
        curveToRelative(0f, 7f, 3f, 9f, 3f, 9f)
        horizontalLineTo(3f)
        reflectiveCurveToRelative(3f, -2f, 3f, -9f)
      }
      strokePath {
        moveTo(10.3f, 21f)
        arcToRelative(1.94f, 1.94f, 0f, false, false, 3.4f, 0f)
      }
    }
  }

  val Award: ImageVector by lazy {
    lucideIcon("LucideAward") {
      strokePath {
        moveTo(12f, 14f)
        arcToRelative(6f, 6f, 0f, true, false, 0f, -12f)
        arcToRelative(6f, 6f, 0f, false, false, 0f, 12f)
        close()
      }
      strokePath {
        moveTo(15.477f, 12.89f)
        lineTo(17f, 22f)
        lineToRelative(-5f, -3f)
        lineToRelative(-5f, 3f)
        lineToRelative(1.523f, -9.11f)
      }
    }
  }

  val Crown: ImageVector by lazy {
    lucideIcon("LucideCrown") {
      strokePath {
        moveTo(11.562f, 3.266f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, 0.876f, 0f)
        lineTo(15.39f, 8.87f)
        arcToRelative(1f, 1f, 0f, false, false, 1.516f, 0.294f)
        lineTo(21.183f, 5.5f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, 0.798f, 0.519f)
        lineToRelative(-2.834f, 10.246f)
        arcToRelative(1f, 1f, 0f, false, true, -0.956f, 0.734f)
        horizontalLineTo(5.81f)
        arcToRelative(1f, 1f, 0f, false, true, -0.957f, -0.734f)
        lineTo(2.02f, 6.02f)
        arcToRelative(0.5f, 0.5f, 0f, false, true, 0.798f, -0.519f)
        lineToRelative(4.276f, 3.664f)
        arcToRelative(1f, 1f, 0f, false, false, 1.516f, -0.294f)
        close()
      }
      strokePath {
        moveTo(5f, 21f)
        horizontalLineToRelative(14f)
      }
    }
  }

  val FileText: ImageVector by lazy {
    lucideIcon("LucideFileText") {
      strokePath {
        moveTo(15f, 2f)
        horizontalLineTo(6f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
        verticalLineToRelative(16f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
        horizontalLineToRelative(12f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
        verticalLineTo(7f)
        close()
      }
      strokePath {
        moveTo(14f, 2f)
        verticalLineToRelative(4f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
        horizontalLineToRelative(4f)
      }
      strokePath {
        moveTo(10f, 9f)
        horizontalLineTo(8f)
      }
      strokePath {
        moveTo(16f, 13f)
        horizontalLineTo(8f)
      }
      strokePath {
        moveTo(16f, 17f)
        horizontalLineTo(8f)
      }
    }
  }

  val CalendarCheck: ImageVector by lazy {
    lucideIcon("LucideCalendarCheck") {
      strokePath {
        moveTo(8f, 2f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(16f, 2f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(21f, 14f)
        verticalLineTo(6f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
        horizontalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
        verticalLineToRelative(14f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
        horizontalLineToRelative(8f)
      }
      strokePath {
        moveTo(3f, 10f)
        horizontalLineToRelative(18f)
      }
      strokePath {
        moveTo(16f, 19f)
        lineToRelative(2f, 2f)
        lineToRelative(4f, -4f)
      }
    }
  }

  val CalendarPlus: ImageVector by lazy {
    lucideIcon("LucideCalendarPlus") {
      strokePath {
        moveTo(8f, 2f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(16f, 2f)
        verticalLineToRelative(4f)
      }
      strokePath {
        moveTo(21f, 13f)
        verticalLineTo(6f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
        horizontalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
        verticalLineToRelative(14f)
        arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
        horizontalLineToRelative(8f)
      }
      strokePath {
        moveTo(3f, 10f)
        horizontalLineToRelative(18f)
      }
      strokePath {
        moveTo(19f, 16f)
        verticalLineToRelative(6f)
      }
      strokePath {
        moveTo(16f, 19f)
        horizontalLineToRelative(6f)
      }
    }
  }

  val Mail: ImageVector by lazy {
    lucideIcon("LucideMail") {
      strokePath {
        moveTo(4f, 4f)
        horizontalLineTo(20f)
        arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
        verticalLineTo(18f)
        arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
        horizontalLineTo(4f)
        arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
        verticalLineTo(6f)
        arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
        close()
      }
      strokePath {
        moveTo(22f, 7f)
        lineToRelative(-8.97f, 5.7f)
        arcToRelative(1.94f, 1.94f, 0f, false, true, -2.06f, 0f)
        lineTo(2f, 7f)
      }
    }
  }

  val MessageSquare: ImageVector by lazy {
    lucideIcon("LucideMessageSquare") {
      strokePath {
        moveTo(21f, 15f)
        arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
        horizontalLineTo(7f)
        lineToRelative(-4f, 4f)
        verticalLineTo(5f)
        arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
        horizontalLineToRelative(14f)
        arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
        close()
      }
    }
  }
}
