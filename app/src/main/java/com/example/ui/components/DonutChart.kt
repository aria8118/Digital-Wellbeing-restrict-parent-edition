package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DonutSegmentData
import com.example.data.formatDigitalWellbeingTotal
import com.example.ui.theme.DwDonutSegments
import com.example.ui.theme.DwSurfaceCard
import com.example.ui.theme.DwTextPrimary
import com.example.ui.theme.DwTextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pixel Digital Wellbeing monochrome donut chart with radial external labels
 * and crisp dark segment separators.
 *
 * Includes a discreet long-press trigger on the center duration text to open
 * the hidden calibration settings without any visible UI affordance.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UsageDonutChart(
    totalDurationMs: Long,
    segments: List<DonutSegmentData>,
    onChartClick: () -> Unit,
    onSecretLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.bodyMedium.copy(
        color = DwTextSecondary,
        fontSize = 14.sp
    )

    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(segments) {
        sweepProgress.snapTo(0.2f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(268.dp)
            .testTag("usage_donut_chart"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val ringDiameter = minOf(size.width * 0.56f, 198.dp.toPx())
            val strokeWidth = 24.dp.toPx()
            val radius = ringDiameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f + 4.dp.toPx())
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(ringDiameter, ringDiameter)

            if (segments.isEmpty() || totalDurationMs <= 0L) {
                // Empty subtle ring track
                drawArc(
                    color = Color(0xFF424242),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                return@Canvas
            }

            val gapDegrees = if (segments.size > 1) 2.2f else 0f
            var currentStartAngle = -90f // Start at 12 o'clock clockwise

            segments.forEachIndexed { index, segment ->
                val rawSweep = (segment.fraction * 360f) * sweepProgress.value
                val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                val segColor = DwDonutSegments[index % DwDonutSegments.size]

                drawArc(
                    color = segColor,
                    startAngle = currentStartAngle + gapDegrees / 2f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )

                // Draw clean dark separator line for razor-sharp edge matching screenshot
                if (segments.size > 1) {
                    val angleRad = currentStartAngle * PI / 180.0
                    val innerR = radius - strokeWidth / 2f - 1.dp.toPx()
                    val outerR = radius + strokeWidth / 2f + 1.dp.toPx()
                    drawLine(
                        color = DwSurfaceCard,
                        start = Offset(
                            center.x + (innerR * cos(angleRad)).toFloat(),
                            center.y + (innerR * sin(angleRad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outerR * cos(angleRad)).toFloat(),
                            center.y + (outerR * sin(angleRad)).toFloat()
                        ),
                        strokeWidth = 2.6.dp.toPx()
                    )
                }

                // Draw external label positioned around the ring outside segment midpoint
                if (sweepProgress.value > 0.6f) {
                    val midAngleDeg = currentStartAngle + rawSweep / 2f
                    val midRad = midAngleDeg * PI / 180.0
                    val measured = textMeasurer.measure(
                        text = AnnotatedString(segment.label),
                        style = labelStyle
                    )

                    val outerEdgeR = radius + strokeWidth / 2f + 16.dp.toPx()
                    val cosA = cos(midRad).toFloat()
                    val sinA = sin(midRad).toFloat()

                    val anchorX = center.x + outerEdgeR * cosA
                    val anchorY = center.y + outerEdgeR * sinA

                    val textX = when {
                        cosA > 0.25f -> anchorX + 2.dp.toPx()
                        cosA < -0.25f -> anchorX - measured.size.width - 2.dp.toPx()
                        else -> anchorX - measured.size.width / 2f
                    }.coerceIn(4.dp.toPx(), size.width - measured.size.width - 4.dp.toPx())

                    val textY = (anchorY - measured.size.height / 2f)
                        .coerceIn(4.dp.toPx(), size.height - measured.size.height - 4.dp.toPx())

                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(textX, textY)
                    )
                }

                currentStartAngle += rawSweep
            }
        }

        // Center text ("Today" + "6 hr, 57 min")
        val interactionSource = remember { MutableInteractionSource() }
        Column(
            modifier = Modifier
                .padding(top = 8.dp)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onChartClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSecretLongPress()
                    }
                )
                .testTag("donut_center_label"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.today_label),
                style = MaterialTheme.typography.bodyLarge,
                color = DwTextSecondary,
                textAlign = TextAlign.Center
            )
            Text(
                text = formatDigitalWellbeingTotal(totalDurationMs),
                style = MaterialTheme.typography.headlineMedium,
                color = DwTextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
