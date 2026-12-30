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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.hearingvault.app.data.model.TrendPointDto
import com.hearingvault.app.ui.theme.LeftEarBlue
import com.hearingvault.app.ui.theme.RightEarRed

/**
 * Pure Compose Canvas trend chart plotting Left/Right Pure-Tone Averages over time.
 */
@Composable
fun PtaTrendChart(
    points: List<TrendPointDto>,
    modifier: Modifier = Modifier,
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    if (points.isEmpty()) {
        Text(
            text = "Add audiograms to see your PTA trend over time.",
            style = MaterialTheme.typography.bodyMedium,
            color = labelColor,
        )
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val leftPad = 36.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 14.dp.toPx()
            val bottomPad = 24.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val allValues = points.flatMap { listOfNotNull(it.leftPtaDb, it.rightPtaDb) }
            val minVal = ((allValues.minOrNull() ?: 0.0) - 10.0).coerceAtLeast(-10.0).toFloat()
            val maxVal = ((allValues.maxOrNull() ?: 40.0) + 10.0).coerceAtMost(120.0).toFloat()
            val span = (maxVal - minVal).coerceAtLeast(20f)

            fun xFor(i: Int): Float =
                if (points.size == 1) leftPad + chartW / 2f
                else leftPad + (i.toFloat() / (points.size - 1)) * chartW

            fun yFor(v: Double): Float =
                topPad + ((v.toFloat() - minVal) / span) * chartH

            val textPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 9.5.dp.toPx()
                color = labelColor.toArgb()
            }

            // 3 horizontal guides
            listOf(minVal, minVal + span / 2f, maxVal).forEach { level ->
                val y = yFor(level.toDouble())
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + chartW, y),
                    strokeWidth = 0.8.dp.toPx(),
                )
                textPaint.textAlign = android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    "${level.toInt()}",
                    leftPad - 6.dp.toPx(),
                    y + 3.dp.toPx(),
                    textPaint,
                )
            }

            // Date labels (first and last, plus middle if >= 3)
            val labelIndices = when {
                points.size == 1 -> listOf(0)
                points.size == 2 -> listOf(0, 1)
                else -> listOf(0, points.size / 2, points.lastIndex)
            }
            textPaint.textAlign = android.graphics.Paint.Align.CENTER
            labelIndices.forEach { idx ->
                val shortDate = points[idx].testDate.take(7)
                drawContext.canvas.nativeCanvas.drawText(
                    shortDate,
                    xFor(idx),
                    size.height - 4.dp.toPx(),
                    textPaint,
                )
            }

            fun drawLineSeries(selector: (TrendPointDto) -> Double?, color: Color) {
                val coords = points.mapIndexedNotNull { idx, pt ->
                    selector(pt)?.let { Offset(xFor(idx), yFor(it)) }
                }
                if (coords.size >= 2) {
                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
                    }
                    drawPath(path, color = color, style = Stroke(width = 2.4.dp.toPx()))
                }
                coords.forEach { pt ->
                    drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(color = color, radius = 4.5.dp.toPx(), center = pt, style = Stroke(2.dp.toPx()))
                }
            }

            drawLineSeries({ it.rightPtaDb }, RightEarRed)
            drawLineSeries({ it.leftPtaDb }, LeftEarBlue)
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        ) {
            SmallDotLegend(RightEarRed, "Right PTA")
            SmallDotLegend(LeftEarBlue, "Left PTA")
        }
    }
}

@Composable
private fun SmallDotLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(8.dp)) {
            drawCircle(color = color)
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
