package com.example.powerlifter_companion.ui.Components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerlifter_companion.util.ChartPoint
import com.example.powerlifter_companion.util.StrengthTrends
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class ChartSeries(
    val name: String,
    val points: List<ChartPoint>,
    val color: Color,
    val widthDp: Float = 2f
)

val TrendLineColor = Color(0xFF338CED)
val TrendMarkerColor = Color(0xFFE6E6E6)
private val ChartSurface = Color(0xFF151515)
private val GridColor = Color(0xFF333333)
private val LabelColor = Color(0xFFB5B5B5)

fun shortDate(time: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(time))

fun fullDate(time: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(time))

/**
 * One or more lines over time, with optional diamond markers. Tap or drag
 * sideways to pick the nearest date. Draw it on a dark card (0xFF151515).
 * Every line must have at least one point.
 */
@Composable
fun TrendChart(
    series: List<ChartSeries>,
    startTime: Long,
    endTime: Long,
    selectedTime: Long?,
    onSelect: (Long) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    markers: List<ChartPoint> = emptyList(),
    tickLabel: (Float) -> String = { it.toString().removeSuffix(".0") }
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = LabelColor, fontSize = 11.sp)

    val allPoints = series.flatMap { it.points }
    val values = (allPoints + markers).map { it.value }
    val ticks = StrengthTrends.axisTicks(values.min(), values.max())
    val tickLabels = ticks.map {
        textMeasurer.measure(tickLabel(it), labelStyle)
    }
    val timeSpan = (endTime - startTime).coerceAtLeast(1L).toFloat()

    val labelWidth = tickLabels.maxOf { it.size.width }.toFloat()
    val gap = with(LocalDensity.current) { 8.dp.toPx() }
    var chartWidth by remember { mutableStateOf(0) }

    // The gesture blocks outlive a recomposition, so they call the latest version.
    val selectNearest by rememberUpdatedState { x: Float ->
        val left = labelWidth + gap
        val time = startTime + ((x - left) / (chartWidth - left - gap) * timeSpan).toLong()
        allPoints.minByOrNull { abs(it.time - time) }?.let { onSelect(it.time) }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .onSizeChanged { chartWidth = it.width }
            .semantics { contentDescription = description }
            .pointerInput(Unit) { detectTapGestures { selectNearest(it.x) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ -> selectNearest(change.position.x) }
            }
    ) {
        val left = labelWidth + gap
        val right = size.width - gap
        val top = 8.dp.toPx()
        val startLabel = textMeasurer.measure(shortDate(startTime), labelStyle)
        val endLabel = textMeasurer.measure(shortDate(endTime), labelStyle)
        val bottom = size.height - startLabel.size.height - 6.dp.toPx()

        fun at(point: ChartPoint) = Offset(
            x = left + (point.time - startTime) / timeSpan * (right - left),
            y = bottom - (point.value - ticks.first()) / (ticks.last() - ticks.first()) * (bottom - top)
        )

        ticks.forEachIndexed { index, tick ->
            val y = at(ChartPoint(startTime, tick)).y
            drawLine(GridColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
            val label = tickLabels[index]
            drawText(
                label,
                topLeft = Offset(labelWidth - label.size.width, y - label.size.height / 2f)
            )
        }
        drawText(startLabel, topLeft = Offset(left, size.height - startLabel.size.height))
        drawText(
            endLabel,
            topLeft = Offset(right - endLabel.size.width, size.height - endLabel.size.height)
        )

        selectedTime?.let { time ->
            val x = at(ChartPoint(time, ticks.first())).x
            drawLine(LabelColor, Offset(x, top), Offset(x, bottom), strokeWidth = 1.dp.toPx())
        }

        series.forEach { line ->
            val path = Path()
            line.points.forEachIndexed { index, point ->
                val position = at(point)
                if (index == 0) path.moveTo(position.x, position.y)
                else path.lineTo(position.x, position.y)
            }
            drawPath(
                path = path,
                color = line.color,
                style = Stroke(
                    width = line.widthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Dots only where they help: each line's latest point and the selected date.
        series.forEach { line ->
            line.points.forEachIndexed { index, point ->
                if (index == line.points.lastIndex || point.time == selectedTime) {
                    drawCircle(ChartSurface, radius = 6.dp.toPx(), center = at(point))
                    drawCircle(line.color, radius = 4.dp.toPx(), center = at(point))
                }
            }
        }
        markers.forEach { drawDiamond(at(it)) }
    }
}

private fun DrawScope.drawDiamond(center: Offset) {
    val r = 5.dp.toPx()
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r, center.y)
        close()
    }
    drawPath(path, ChartSurface)
    drawPath(path, TrendMarkerColor, style = Stroke(width = 2.dp.toPx()))
}
