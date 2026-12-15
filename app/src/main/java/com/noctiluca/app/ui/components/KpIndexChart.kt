package com.noctiluca.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noctiluca.app.domain.model.HourlySkySlot
import com.noctiluca.app.domain.model.KpReading
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.NebulaViolet
import com.noctiluca.app.ui.theme.SolarAmber
import com.noctiluca.app.ui.theme.StormCoral
import java.util.Locale

fun kpColor(kp: Double): Color {
    return when {
        kp >= 6.0 -> StormCoral
        kp >= 5.0 -> Color(0xFFFB923C)
        kp >= 4.0 -> SolarAmber
        kp >= 2.5 -> AuroraTeal
        else -> NebulaViolet
    }
}

@Composable
fun KpIndexChart(
    readings: List<KpReading>,
    alertThreshold: Double,
    modifier: Modifier = Modifier
) {
    val visibleReadings = readings.takeLast(16)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val thresholdColor = SolarAmber

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            val maxKp = 9f
            val chartHeight = size.height
            val chartWidth = size.width

            listOf(3f, 6f, 9f).forEach { level ->
                val y = chartHeight - (level / maxKp) * chartHeight
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (visibleReadings.isNotEmpty()) {
                val gap = 5.dp.toPx()
                val barWidth = ((chartWidth - gap * (visibleReadings.size - 1)) / visibleReadings.size)
                    .coerceAtLeast(4.dp.toPx())

                visibleReadings.forEachIndexed { index, reading ->
                    val fraction = (reading.kpValue.toFloat() / maxKp).coerceIn(0.05f, 1f)
                    val barHeight = fraction * chartHeight
                    val left = index * (barWidth + gap)
                    val top = chartHeight - barHeight
                    drawRoundRect(
                        color = kpColor(reading.kpValue),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            val thresholdY = chartHeight - ((alertThreshold.toFloat() / maxKp).coerceIn(0f, 1f) * chartHeight)
            drawLine(
                color = thresholdColor,
                start = Offset(0f, thresholdY),
                end = Offset(chartWidth, thresholdY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val firstLabel = visibleReadings.firstOrNull()?.timeTag?.substringAfter("T")?.take(5) ?: "--"
            val lastLabel = visibleReadings.lastOrNull()?.timeTag?.substringAfter("T")?.take(5) ?: "--"
            Text(
                text = "$firstLabel UTC",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Alert threshold: Kp ${String.format(Locale.US, "%.1f", alertThreshold)}",
                style = MaterialTheme.typography.labelMedium,
                color = SolarAmber,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$lastLabel UTC",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HourlyCloudStrip(
    slots: List<HourlySkySlot>,
    modifier: Modifier = Modifier
) {
    val visibleSlots = slots.take(10)
    if (visibleSlots.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            val gap = 6.dp.toPx()
            val barWidth = ((size.width - gap * (visibleSlots.size - 1)) / visibleSlots.size)
                .coerceAtLeast(8.dp.toPx())
            visibleSlots.forEachIndexed { index, slot ->
                val clarityFraction = ((100 - slot.cloudCoverPercent) / 100f).coerceIn(0.08f, 1f)
                val barHeight = clarityFraction * size.height
                val left = index * (barWidth + gap)
                val top = size.height - barHeight
                val barColor = when {
                    slot.cloudCoverPercent <= 25 -> AuroraTeal
                    slot.cloudCoverPercent <= 60 -> SolarAmber
                    else -> StormCoral
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            visibleSlots.filterIndexed { index, _ -> index % 2 == 0 }.forEach { slot ->
                Text(
                    text = slot.timeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
