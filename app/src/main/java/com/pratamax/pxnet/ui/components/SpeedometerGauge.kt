package com.pratamax.pxnet.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.tools.SpeedTestPhase
import com.pratamax.pxnet.ui.theme.PxColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * AMOLED 120Hz Speedometer Gauge built with pure Compose Canvas.
 */
@Composable
fun SpeedometerGauge(
    mbps: Double,
    phase: SpeedTestPhase,
    modifier: Modifier = Modifier
) {
    val targetFraction = mapMbpsToDialFraction(mbps)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "speedometer_dial"
    )

    val activeColor = when (phase) {
        SpeedTestPhase.UPLOAD -> PxColors.Warning
        SpeedTestPhase.ERROR -> PxColors.Destructive
        SpeedTestPhase.PING -> PxColors.TextSecondary
        else -> PxColors.RunningGreen
    }
    val trackColor = PxColors.SurfaceElevated
    val tickColor = PxColors.Border
    val needleColor = PxColors.TextPrimary

    val phaseText = when (phase) {
        SpeedTestPhase.IDLE -> "SIAP UJI"
        SpeedTestPhase.PING -> "MENGUJI PING..."
        SpeedTestPhase.DOWNLOAD -> "UNDUH (DOWNLOAD)"
        SpeedTestPhase.UPLOAD -> "UNGGAH (UPLOAD)"
        SpeedTestPhase.DONE -> "SELESAI"
        SpeedTestPhase.ERROR -> "GAGAL"
    }

    Box(
        modifier = modifier.size(width = 240.dp, height = 210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val pad = 22.dp.toPx()
            val diameter = minOf(size.width, size.height) - pad * 2f
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f + 10.dp.toPx())
            val arcSize = Size(diameter, diameter)
            val center = Offset(topLeft.x + diameter / 2f, topLeft.y + diameter / 2f)
            val radius = diameter / 2f

            val startAngle = 150f
            val totalSweep = 240f

            // Background track arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active progress arc
            val activeSweep = (totalSweep * animatedFraction).coerceIn(0f, totalSweep)
            if (activeSweep > 0.5f) {
                drawArc(
                    color = activeColor,
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Dial ticks (25 steps)
            val totalTicks = 24
            for (i in 0..totalTicks) {
                val frac = i / totalTicks.toFloat()
                val angleDeg = startAngle + totalSweep * frac
                val angleRad = angleDeg * (PI / 180.0)
                val isMajor = i % 4 == 0
                val innerR = radius - strokeWidth / 2f - (if (isMajor) 14.dp.toPx() else 9.dp.toPx())
                val outerR = radius - strokeWidth / 2f - 4.dp.toPx()
                val startPt = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat()
                )
                val endPt = Offset(
                    x = center.x + (outerR * cos(angleRad)).toFloat(),
                    y = center.y + (outerR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (frac <= animatedFraction && activeSweep > 0.5f) activeColor else tickColor,
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Animated needle
            val needleAngleRad = (startAngle + activeSweep) * (PI / 180.0)
            val needleLen = radius - strokeWidth - 10.dp.toPx()
            val needleTip = Offset(
                x = center.x + (needleLen * cos(needleAngleRad)).toFloat(),
                y = center.y + (needleLen * sin(needleAngleRad)).toFloat()
            )
            drawLine(
                color = needleColor.copy(alpha = 0.85f),
                start = center,
                end = needleTip,
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = activeColor,
                radius = 5.5.dp.toPx(),
                center = center
            )
            drawCircle(
                color = Color.Black,
                radius = 2.5.dp.toPx(),
                center = center
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Text(
                text = String.format("%.1f", mbps.coerceAtLeast(0.0)),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = PxColors.TextPrimary
            )
            Text(
                text = "Mbps",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PxColors.TextMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = phaseText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = activeColor
            )
        }
    }
}

internal fun mapMbpsToDialFraction(mbps: Double): Float {
    val v = mbps.coerceAtLeast(0.0)
    return when {
        v <= 10.0 -> (v / 10.0) * 0.22
        v <= 25.0 -> 0.22 + ((v - 10.0) / 15.0) * 0.18
        v <= 50.0 -> 0.40 + ((v - 25.0) / 25.0) * 0.16
        v <= 100.0 -> 0.56 + ((v - 50.0) / 50.0) * 0.16
        v <= 250.0 -> 0.72 + ((v - 100.0) / 150.0) * 0.16
        else -> (0.88 + ((v - 250.0) / 250.0) * 0.12).coerceAtMost(1.0)
    }.toFloat()
}
