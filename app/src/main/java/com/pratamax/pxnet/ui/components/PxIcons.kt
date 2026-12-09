package com.pratamax.pxnet.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline vector icons for PX-Net.
 * Avoids material-icons-extended per PX Suite ANDROID-ENGINEERING.md.
 */
object PxIcons {

    val Shield: ImageVector by lazy {
        icon("Shield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(12f)
                curveTo(19f, 16.5f, 16f, 19.8f, 12f, 21f)
                curveTo(8f, 19.8f, 5f, 16.5f, 5f, 12f)
                verticalLineTo(6f)
                close()
            }
        }
    }

    val Firewall: ImageVector by lazy {
        icon("Firewall") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                verticalLineTo(18f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(10f, 6f)
                verticalLineTo(12f)
                moveTo(14f, 12f)
                verticalLineTo(18f)
            }
        }
    }

    val Dns: ImageVector by lazy {
        icon("Dns") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                close()
                moveTo(3.5f, 12f)
                horizontalLineTo(20.5f)
                moveTo(12f, 3f)
                curveTo(14.5f, 5.5f, 15.5f, 8.5f, 15.5f, 12f)
                curveTo(15.5f, 15.5f, 14.5f, 18.5f, 12f, 21f)
                curveTo(9.5f, 18.5f, 8.5f, 15.5f, 8.5f, 12f)
                curveTo(8.5f, 8.5f, 9.5f, 5.5f, 12f, 3f)
            }
        }
    }

    val Logs: ImageVector by lazy {
        icon("Logs") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(16f)
                moveTo(4f, 17f)
                horizontalLineTo(12f)
            }
        }
    }

    val Tools: ImageVector by lazy {
        icon("Tools") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 17f)
                lineTo(10f, 11f)
                lineTo(4f, 5f)
                moveTo(12f, 19f)
                horizontalLineTo(20f)
            }
        }
    }

    val Power: ImageVector by lazy {
        icon("Power") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3f)
                verticalLineTo(11f)
                moveTo(6.8f, 6.8f)
                curveTo(4.2f, 9.4f, 4.2f, 13.8f, 6.8f, 16.5f)
                curveTo(9.7f, 19.4f, 14.3f, 19.4f, 17.2f, 16.5f)
                curveTo(19.8f, 13.8f, 19.8f, 9.4f, 17.2f, 6.8f)
            }
        }
    }

    val Wifi: ImageVector by lazy {
        icon("Wifi") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3f, 9f)
                curveTo(8f, 4.5f, 16f, 4.5f, 21f, 9f)
                moveTo(6.5f, 12.8f)
                curveTo(9.5f, 10f, 14.5f, 10f, 17.5f, 12.8f)
                moveTo(10f, 16.5f)
                curveTo(11.1f, 15.5f, 12.9f, 15.5f, 14f, 16.5f)
                moveTo(12f, 19.5f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val Cellular: ImageVector by lazy {
        icon("Cellular") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5f, 19f)
                verticalLineTo(15f)
                moveTo(10f, 19f)
                verticalLineTo(12f)
                moveTo(15f, 19f)
                verticalLineTo(8f)
                moveTo(20f, 19f)
                verticalLineTo(4f)
            }
        }
    }

    val Sync: ImageVector by lazy {
        icon("Sync") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 11f)
                curveTo(19.5f, 6.8f, 16f, 4f, 12f, 4f)
                curveTo(8.5f, 4f, 5.5f, 6.2f, 4.4f, 9.5f)
                moveTo(4f, 13f)
                curveTo(4.5f, 17.2f, 8f, 20f, 12f, 20f)
                curveTo(15.5f, 20f, 18.5f, 17.8f, 19.6f, 14.5f)
                moveTo(20f, 4f)
                verticalLineTo(11f)
                horizontalLineTo(13f)
                moveTo(4f, 20f)
                verticalLineTo(13f)
                horizontalLineTo(11f)
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                verticalLineTo(15f)
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                moveTo(5f, 19f)
                horizontalLineTo(19f)
            }
        }
    }

    val ScreenOff: ImageVector by lazy {
        icon("ScreenOff") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 14.5f)
                curveTo(18.8f, 15.2f, 17.4f, 15.5f, 16f, 15.5f)
                curveTo(11.6f, 15.5f, 8.5f, 12.4f, 8.5f, 8f)
                curveTo(8.5f, 6.6f, 8.8f, 5.2f, 9.5f, 4f)
                curveTo(6.1f, 5.1f, 4f, 8.2f, 4f, 12f)
                curveTo(4f, 16.4f, 7.6f, 20f, 12f, 20f)
                curveTo(15.8f, 20f, 18.9f, 17.9f, 20f, 14.5f)
                close()
            }
        }
    }

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
