package com.shivam.aegis.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimal Apple SF-Symbol-weight hairline vector icons (24.dp viewport, 1.6.dp rounded stroke, zero fills).
 */
object AegisIcons {
    private fun sfStrokeIcon(name: String, builder: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(builder).build()
    }

    val Shield: ImageVector by lazy {
        sfStrokeIcon("AegisShield") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 16f, 19.6f, 12f, 21f)
                curveTo(8f, 19.6f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9.2f, 12.2f)
                lineTo(11.2f, 14.2f)
                lineTo(15f, 10.2f)
            }
        }
    }

    // 1. Mic Shield: minimal condenser capsule + diagonal slash
    val MicOff: ImageVector by lazy {
        sfStrokeIcon("AegisMicOff") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.2f, 5.8f)
                arcTo(2.8f, 2.8f, 0f, false, true, 14.8f, 5.8f)
                verticalLineTo(11f)
                arcTo(2.8f, 2.8f, 0f, false, true, 9.2f, 11f)
                close()
                moveTo(6f, 11f)
                arcTo(6f, 6f, 0f, false, false, 18f, 11f)
                moveTo(12f, 17f)
                verticalLineTo(20.5f)
                moveTo(9f, 20.5f)
                horizontalLineTo(15f)
                moveTo(4.2f, 4.2f)
                lineTo(19.8f, 19.8f)
            }
        }
    }

    // 2. Telemetry Radar: concentric signal arcs + diagonal slash
    val RadarBlock: ImageVector by lazy {
        sfStrokeIcon("AegisTelemetry") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 15.5f)
                arcTo(5f, 5f, 0f, false, true, 15.5f, 8.5f)
                moveTo(5.6f, 18.4f)
                arcTo(9f, 9f, 0f, false, true, 18.4f, 5.6f)
                moveTo(13.5f, 12f)
                arcTo(1.5f, 1.5f, 0f, true, true, 10.5f, 12f)
                arcTo(1.5f, 1.5f, 0f, true, true, 13.5f, 12f)
                moveTo(4.2f, 4.2f)
                lineTo(19.8f, 19.8f)
            }
        }
    }

    // 3. Encrypted DNS: minimal padlock + rounded shackle + single keyhole dot
    val LockDns: ImageVector by lazy {
        sfStrokeIcon("AegisDns") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 11f)
                horizontalLineTo(17.5f)
                arcTo(2f, 2f, 0f, false, true, 19.5f, 13f)
                verticalLineTo(18.5f)
                arcTo(2f, 2f, 0f, false, true, 17.5f, 20.5f)
                horizontalLineTo(6.5f)
                arcTo(2f, 2f, 0f, false, true, 4.5f, 18.5f)
                verticalLineTo(13f)
                arcTo(2f, 2f, 0f, false, true, 6.5f, 11f)
                close()
                moveTo(8.5f, 11f)
                verticalLineTo(7.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 7.5f)
                verticalLineTo(11f)
                moveTo(12f, 15.5f)
                lineTo(12.01f, 15.5f)
            }
        }
    }

    // 4. Speed Bolt: sharp balanced geometric lightning bolt
    val BoltSpeed: ImageVector by lazy {
        sfStrokeIcon("AegisSpeed") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.2f, 2.8f)
                lineTo(5.8f, 13.2f)
                horizontalLineTo(11.6f)
                lineTo(10.8f, 21.2f)
                lineTo(18.2f, 10.8f)
                horizontalLineTo(12.4f)
                close()
            }
        }
    }

    // 5. Sensor Audit: precision magnifying glass + subtle inner lens reflection arc
    val ScanSearch: ImageVector by lazy {
        sfStrokeIcon("AegisScanner") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.2f, 10.5f)
                arcTo(5.7f, 5.7f, 0f, true, true, 4.8f, 10.5f)
                arcTo(5.7f, 5.7f, 0f, true, true, 16.2f, 10.5f)
                moveTo(7.8f, 7.8f)
                arcTo(3.4f, 3.4f, 0f, false, true, 11.4f, 7.2f)
                moveTo(15f, 15f)
                lineTo(19.8f, 19.8f)
            }
        }
    }

    val Checkmark: ImageVector by lazy {
        sfStrokeIcon("AegisCheck") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 12.5f)
                lineTo(10f, 17f)
                lineTo(18.5f, 7.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        sfStrokeIcon("AegisChevronRight") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }
    }

    val DevicePhone: ImageVector by lazy {
        sfStrokeIcon("AegisDevice") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 3f)
                horizontalLineTo(16.5f)
                arcTo(2f, 2f, 0f, false, true, 18.5f, 5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 16.5f, 21f)
                horizontalLineTo(7.5f)
                arcTo(2f, 2f, 0f, false, true, 5.5f, 19f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 7.5f, 3f)
                close()
                moveTo(10.5f, 18.2f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val RestoreUndo: ImageVector by lazy {
        sfStrokeIcon("AegisRestore") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 8.5f)
                verticalLineTo(4.5f)
                moveTo(4.5f, 8.5f)
                horizontalLineTo(8.5f)
                moveTo(5f, 8.2f)
                arcTo(7.8f, 7.8f, 0f, true, true, 6.2f, 17.5f)
            }
        }
    }
}
