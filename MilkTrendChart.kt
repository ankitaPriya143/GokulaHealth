package com.gokula.health.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gokula.health.ui.theme.Danger
import com.gokula.health.ui.theme.Forest
import com.gokula.health.ui.theme.Muted
import com.gokula.health.util.DateUtils
import com.gokula.health.util.MilkPoint
import java.util.Locale

/**
 * 30-day milk yield line graph drawn with Compose Canvas (no extra library needed).
 * Red dots = yield dropped by more than 15% (early warning for health / feed problems).
 */
@Composable
fun MilkTrendChart(points: List<MilkPoint>, modifier: Modifier = Modifier) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Add milk entries for at least 2 days to see the trend graph.",
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val density = LocalDensity.current
    val labelPx = with(density) { 10.sp.toPx() }
    val labelPaint = remember(labelPx) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#6B7A72")
            textSize = labelPx
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            val left = 34.dp.toPx()
            val right = 10.dp.toPx()
            val top = 10.dp.toPx()
            val bottom = 26.dp.toPx()
            val chartW = size.width - left - right
            val chartH = size.height - top - bottom

            val minDay = points.first().day
            val maxDay = points.last().day
            val span = (maxDay - minDay).coerceAtLeast(1L).toFloat()
            val maxY = (points.maxOf { it.total } * 1.15).coerceAtLeast(1.0)

            fun xOf(day: Long): Float = left + chartW * ((day - minDay).toFloat() / span)
            fun yOf(value: Double): Float = top + chartH * (1f - (value / maxY).toFloat())

            // Horizontal grid lines with litre labels
            labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
            for (i in 0..4) {
                val v = maxY * i / 4
                val y = yOf(v)
                drawLine(
                    color = Color(0xFFDDE5DD),
                    start = Offset(left, y),
                    end = Offset(size.width - right, y),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    String.format(Locale.US, "%.0f", v),
                    left - 6.dp.toPx(),
                    y + labelPx / 3f,
                    labelPaint
                )
            }

            // Date labels (first and last day)
            labelPaint.textAlign = android.graphics.Paint.Align.LEFT
            drawContext.canvas.nativeCanvas.drawText(
                DateUtils.formatShort(minDay), left, size.height - 6.dp.toPx(), labelPaint
            )
            labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
            drawContext.canvas.nativeCanvas.drawText(
                DateUtils.formatShort(maxDay), size.width - right, size.height - 6.dp.toPx(), labelPaint
            )

            // The yield line
            val path = Path()
            points.forEachIndexed { index, p ->
                val px = xOf(p.day)
                val py = yOf(p.total)
                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(
                path = path,
                color = Forest,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Dots (red = drop alert)
            points.forEach { p ->
                drawCircle(
                    color = if (p.isDrop) Danger else Forest,
                    radius = if (p.isDrop) 6.dp.toPx() else 3.5.dp.toPx(),
                    center = Offset(xOf(p.day), yOf(p.total))
                )
            }
        }
        Text("Litres per day  •  red dot = drop of more than 15%", fontSize = 11.sp, color = Muted)
    }
}
