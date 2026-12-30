package com.hearingvault.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hearingvault.app.data.model.FrequencyThresholdDto
import com.hearingvault.app.ui.theme.LeftEarBlue
import com.hearingvault.app.ui.theme.RightEarRed
import com.hearingvault.app.util.AudiogramUtils

/**
 * Pure Jetpack Compose Canvas clinical audiogram chart.
 * Follows audiology standard: inverted Y-axis (-10 dB HL top to 120 dB HL bottom),
 * logarithmic frequency spacing (125–8000 Hz), blue X for Left ear, red O for Right ear.
 */
@Composable
fun AudiogramChart(
    thresholds: List<FrequencyThresholdDto>,
    modifier: Modifier = Modifier,
    height: Dp = 270.dp,
    showLeft: Boolean = true,
    showRight: Boolean = true,
    showBone: Boolean = true,
    showLegend: Boolean = true,
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val frequencies = AudiogramUtils.standardFrequencies

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val leftPad = 42.dp.toPx()
            val rightPad = 16.dp.toPx()
            val topPad = 24.dp.toPx()
            val bottomPad = 16.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val minDb = -10f
            val maxDb = 120f

            fun xForIndex(index: Int): Float =
                leftPad + (index.toFloat() / (frequencies.size - 1)) * chartW

            fun yForDb(db: Int): Float =
                topPad + ((db.coerceIn(-10, 120) - minDb) / (maxDb - minDb)) * chartH

            // WHO hearing-loss zone shading bands
            val bands = listOf(
                Triple(-10, 25, Color(0xFF15803D).copy(alpha = 0.08f)),
                Triple(25, 40, Color(0xFFF59E0B).copy(alpha = 0.09f)),
                Triple(40, 55, Color(0xFFEA580C).copy(alpha = 0.09f)),
                Triple(55, 70, Color(0xFFE11D48).copy(alpha = 0.08f)),
                Triple(70, 90, Color(0xFF991B1B).copy(alpha = 0.09f)),
                Triple(90, 120, Color(0xFF6B21A8).copy(alpha = 0.09f)),
            )
            bands.forEach { (startDb, endDb, color) ->
                val yTop = yForDb(startDb)
                val yBot = yForDb(endDb)
                drawRect(
                    color = color,
                    topLeft = Offset(leftPad, yTop),
                    size = Size(chartW, yBot - yTop),
                )
            }

            // Prepare native text paint
            val textPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 10.dp.toPx()
                color = labelColor.toArgb()
            }

            // Horizontal dB HL gridlines
            for (db in -10..120 step 10) {
                val y = yForDb(db)
                drawLine(
                    color = if (db == 25) Color(0xFF15803D).copy(alpha = 0.45f) else gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + chartW, y),
                    strokeWidth = if (db == 0 || db == 20) 1.4.dp.toPx() else 0.8.dp.toPx(),
                )
                if (db % 20 == 0 || db == -10 || db == 120) {
                    textPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    drawContext.canvas.nativeCanvas.drawText(
                        "$db",
                        leftPad - 6.dp.toPx(),
                        y + 3.5.dp.toPx(),
                        textPaint,
                    )
                }
            }

            // Vertical frequency gridlines + top axis labels
            frequencies.forEachIndexed { idx, freq ->
                val x = xForIndex(idx)
                drawLine(
                    color = gridColor,
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartH),
                    strokeWidth = 0.8.dp.toPx(),
                )
                textPaint.textAlign = android.graphics.Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    AudiogramUtils.formatFrequency(freq),
                    x,
                    topPad - 7.dp.toPx(),
                    textPaint,
                )
            }

            // Border frame
            drawRect(
                color = gridColor,
                topLeft = Offset(leftPad, topPad),
                size = Size(chartW, chartH),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Draw lines + clinical markers
            fun plotSeries(ear: String, conduction: String, color: Color, dashed: Boolean) {
                val points = thresholds
                    .filter { it.ear == ear && it.conduction == conduction }
                    .sortedBy { it.frequencyHz }
                    .mapNotNull { t ->
                        val idx = frequencies.indexOf(t.frequencyHz)
                        if (idx >= 0) Offset(xForIndex(idx), yForDb(t.thresholdDb)) else null
                    }
                if (points.isEmpty()) return

                if (points.size >= 2) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = if (dashed) 1.6.dp.toPx() else 2.2.dp.toPx(),
                            pathEffect = if (dashed) {
                                PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            } else null,
                        ),
                    )
                }

                val r = 5.5.dp.toPx()
                val strokeW = 2.dp.toPx()
                points.forEach { pt ->
                    if (ear == "left") {
                        drawLeftMarker(pt, r, color, strokeW, isBone = dashed)
                    } else {
                        drawRightMarker(pt, r, color, strokeW, isBone = dashed)
                    }
                }
            }

            if (showRight && showBone) plotSeries("right", "bone", RightEarRed, dashed = true)
            if (showLeft && showBone) plotSeries("left", "bone", LeftEarBlue, dashed = true)
            if (showRight) plotSeries("right", "air", RightEarRed, dashed = false)
            if (showLeft) plotSeries("left", "air", LeftEarBlue, dashed = false)
        }

        if (showLegend) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendMarker(color = RightEarRed, symbol = "O", label = "Right Ear (dB HL)")
                LegendMarker(color = LeftEarBlue, symbol = "X", label = "Left Ear (dB HL)")
            }
        }
    }
}

private fun DrawScope.drawLeftMarker(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
    isBone: Boolean,
) {
    if (isBone) {
        // Right-pointing chevron '>' for left bone conduction
        val path = Path().apply {
            moveTo(center.x - radius * 0.5f, center.y - radius)
            lineTo(center.x + radius * 0.6f, center.y)
            lineTo(center.x - radius * 0.5f, center.y + radius)
        }
        drawPath(path, color = color, style = Stroke(width = strokeWidth))
    } else {
        drawLine(
            color = color,
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
            strokeWidth = strokeWidth,
        )
        drawLine(
            color = color,
            start = Offset(center.x + radius, center.y - radius),
            end = Offset(center.x - radius, center.y + radius),
            strokeWidth = strokeWidth,
        )
    }
}

private fun DrawScope.drawRightMarker(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
    isBone: Boolean,
) {
    if (isBone) {
        // Left-pointing chevron '<' for right bone conduction
        val path = Path().apply {
            moveTo(center.x + radius * 0.5f, center.y - radius)
            lineTo(center.x - radius * 0.6f, center.y)
            lineTo(center.x + radius * 0.5f, center.y + radius)
        }
        drawPath(path, color = color, style = Stroke(width = strokeWidth))
    } else {
        drawCircle(
            color = Color.White,
            radius = radius,
            center = center,
        )
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth),
        )
    }
}

@Composable
private fun LegendMarker(color: Color, symbol: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = symbol,
            color = color,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
