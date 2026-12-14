package com.shivam.aegis.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.aegis.ui.theme.AegisColors

@Composable
fun AnimatedScoreRing(
    score: Int,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)

    val animatedProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "ScoreProgress"
    )

    val animatedDigits by animateIntAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "ScoreDigits"
    )

    val primaryTierColor = when {
        clamped < 50 -> AegisColors.AppleAmber
        clamped < 85 -> AegisColors.AppleBlue
        else -> AegisColors.AppleGreen
    }
    val secondaryTierColor = when {
        clamped < 50 -> Color(0xFFFFD60A)
        clamped < 85 -> Color(0xFF30D158)
        else -> Color(0xFF5AC8FA)
    }

    val ringPrimary by animateColorAsState(
        targetValue = primaryTierColor,
        animationSpec = tween(durationMillis = 420),
        label = "RingPrimaryColor"
    )
    val ringSecondary by animateColorAsState(
        targetValue = secondaryTierColor,
        animationSpec = tween(durationMillis = 420),
        label = "RingSecondaryColor"
    )

    Box(
        modifier = modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(168.dp)) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Subtle radial glow behind the ring (0.14f alpha fading to transparent)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringPrimary.copy(alpha = 0.14f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.58f,
                center = center
            )

            // Soft inactive background track
            drawArc(
                color = Color.White.copy(alpha = 0.06f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Sweep-gradient active arc rotated cleanly to start at 12 o'clock (-90°)
            val sweep = (animatedProgress * 360f).coerceAtLeast(if (clamped > 0) 4f else 0f)
            if (sweep > 0f) {
                val sweepBrush = Brush.sweepGradient(
                    0.0f to ringSecondary,
                    0.55f to ringPrimary,
                    1.0f to ringSecondary,
                    center = center
                )
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = sweepBrush,
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = animatedDigits.toString(),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.5).sp,
                color = AegisColors.TextPrimary,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = "SHIELD SCORE",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = AegisColors.TextSecondary
            )
        }
    }
}
