package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DayUsageSummary
import com.example.data.UsageMetric
import com.example.ui.theme.DwBarSelected
import com.example.ui.theme.DwBarUnselected
import com.example.ui.theme.DwChartGrid
import com.example.ui.theme.DwTextPrimary
import com.example.ui.theme.DwTextSecondary
import kotlin.math.ceil

/**
 * 7-day Sunday–Saturday Digital Wellbeing bar chart with crisp horizontal grid lines,
 * right-aligned Y-axis ticks (0h..8h+), baseline tick marks, and interactive day selection.
 */
@Composable
fun WeeklyBarChart(
    days: List<DayUsageSummary>,
    selectedDayIndex: Int,
    metric: UsageMetric,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val axisLabelStyle = MaterialTheme.typography.bodySmall.copy(
        color = DwTextSecondary,
        fontSize = 12.sp
    )
    val selectedAxisLabelStyle = MaterialTheme.typography.bodySmall.copy(
        color = DwTextPrimary,
        fontSize = 12.sp
    )

    val values = remember(days, metric) {
        days.map { day ->
            when (metric) {
                UsageMetric.SCREEN_TIME -> day.displayedTotalScreenTimeMs.toFloat() / 3_600_000f
                UsageMetric.NOTIFICATIONS -> day.displayedNotifications.toFloat()
                UsageMetric.TIMES_OPENED -> day.displayedTotalTimesOpened.toFloat()
            }
        }
    }

    val (maxScale, stepValue, unitSuffix) = remember(values, metric) {
        val rawMax = values.maxOrNull() ?: 0f
        when (metric) {
            UsageMetric.SCREEN_TIME -> {
                val step = when {
                    rawMax <= 4f -> 1f
                    rawMax <= 8f -> 2f
                    rawMax <= 12f -> 3f
                    rawMax <= 16f -> 4f
                    else -> ceil(rawMax / 4f)
                }
                Triple(step * 4f, step, "h")
            }

            UsageMetric.NOTIFICATIONS,
            UsageMetric.TIMES_OPENED -> {
                val step = when {
                    rawMax <= 20f -> 5f
                    rawMax <= 40f -> 10f
                    rawMax <= 100f -> 25f
                    rawMax <= 200f -> 50f
                    rawMax <= 400f -> 100f
                    else -> ceil(rawMax / 400f) * 100f
                }
                Triple(step * 4f, step, "")
            }
        }
    }

    val barProgress = remember { Animatable(0f) }
    LaunchedEffect(days, metric) {
        barProgress.snapTo(0.25f)
        barProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .pointerInput(days) {
                detectTapGestures { offset ->
                    if (days.isEmpty()) return@detectTapGestures
                    val yAxisWidthPx = 38.dp.toPx()
                    val chartWidth = (size.width - yAxisWidthPx).coerceAtLeast(1f)
                    if (offset.x <= chartWidth) {
                        val slotWidth = chartWidth / days.size.coerceAtLeast(1)
                        val tappedIndex = (offset.x / slotWidth).toInt().coerceIn(0, days.lastIndex)
                        if (!days[tappedIndex].isFuture) {
                            onSelectDay(tappedIndex)
                        }
                    }
                }
            }
            .testTag("weekly_bar_chart")
    ) {
        val topPadding = 12.dp.toPx()
        val bottomLabelSpace = 30.dp.toPx()
        val yAxisWidth = 36.dp.toPx()
        val chartLeft = 0f
        val chartRight = (size.width - yAxisWidth).coerceAtLeast(1f)
        val chartBottom = size.height - bottomLabelSpace
        val chartHeight = (chartBottom - topPadding).coerceAtLeast(1f)
        val chartWidth = chartRight - chartLeft

        // Draw 5 horizontal grid lines + right-aligned Y-axis labels (0h, 2h, 4h, 6h, 8h)
        for (i in 0..4) {
            val fraction = i / 4f
            val y = chartBottom - fraction * chartHeight
            drawLine(
                color = DwChartGrid,
                start = Offset(chartLeft, y),
                end = Offset(chartRight, y),
                strokeWidth = 0.85.dp.toPx()
            )

            val labelValue = (i * stepValue).toInt()
            val labelText = "$labelValue$unitSuffix"
            val measured = textMeasurer.measure(
                text = AnnotatedString(labelText),
                style = axisLabelStyle
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = chartRight + 8.dp.toPx(),
                    y = y - measured.size.height / 2f
                )
            )
        }

        if (days.isEmpty()) return@Canvas

        val slotWidth = chartWidth / days.size
        val barWidth = (slotWidth * 0.64f).coerceAtMost(38.dp.toPx())
        val topCornerRadius = 3.dp.toPx()

        days.forEachIndexed { index, day ->
            val centerX = chartLeft + slotWidth * index + slotWidth / 2f
            val value = values.getOrElse(index) { 0f }
            val normalized = if (maxScale > 0f) (value / maxScale).coerceIn(0f, 1f) else 0f
            val animatedBarHeight = normalized * chartHeight * barProgress.value

            // Draw bar if > 0
            if (animatedBarHeight > 1.dp.toPx() && !day.isFuture) {
                val barLeft = centerX - barWidth / 2f
                val barTop = chartBottom - animatedBarHeight
                val barColor = if (index == selectedDayIndex) DwBarSelected else DwBarUnselected

                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(
                                offset = Offset(barLeft, barTop),
                                size = Size(barWidth, animatedBarHeight)
                            ),
                            topLeft = CornerRadius(topCornerRadius, topCornerRadius),
                            topRight = CornerRadius(topCornerRadius, topCornerRadius),
                            bottomLeft = CornerRadius.Zero,
                            bottomRight = CornerRadius.Zero
                        )
                    )
                }
                drawPath(path = path, color = barColor)
            }

            // Small vertical tick mark under baseline
            drawLine(
                color = DwChartGrid,
                start = Offset(centerX, chartBottom),
                end = Offset(centerX, chartBottom + 4.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // X-axis day label (Sun..Sat)
            val measuredDay = textMeasurer.measure(
                text = AnnotatedString(day.dayOfWeekLabel),
                style = if (index == selectedDayIndex) selectedAxisLabelStyle else axisLabelStyle
            )
            drawText(
                textLayoutResult = measuredDay,
                topLeft = Offset(
                    x = centerX - measuredDay.size.width / 2f,
                    y = chartBottom + 8.dp.toPx()
                )
            )
        }
    }
}
