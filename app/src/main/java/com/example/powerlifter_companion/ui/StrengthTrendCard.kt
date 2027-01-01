package com.example.powerlifter_companion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LiftTrend
import com.example.powerlifter_companion.ui.Components.ChartSeries
import com.example.powerlifter_companion.ui.Components.ChoiceChips
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.Components.TrendChart
import com.example.powerlifter_companion.ui.Components.fullDate
import com.example.powerlifter_companion.util.ChartPoint
import com.example.powerlifter_companion.util.StrengthTrends
import com.example.powerlifter_companion.util.TrendRange
import com.example.powerlifter_companion.util.WeightUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

/** What the lines on the combined graph measure. */
enum class TrendMeasure(val label: String) {
    // First, and the default: in weight, a total near 1,200 squashes the lifts
    // so much that real progress looks like a flat line.
    CHANGE("% change"),
    WEIGHT("Weight")
}

private val TotalColor = Color.White

private val CompetitionLift.lineColor: Color
    get() = when (this) {
        CompetitionLift.SQUAT -> Color(0xFF338CED)
        CompetitionLift.BENCH -> Color(0xFFE76624)
        CompetitionLift.DEADLIFT -> Color(0xFF00A888)
    }

/** Squat, bench, deadlift and projected total on one graph. */
@Composable
fun StrengthTrendCard(
    trends: Map<CompetitionLift, LiftTrend>,
    onOpenDetails: () -> Unit
) {
    val unit = LocalWeightUnit.current
    val now = remember { System.currentTimeMillis() }
    var range by rememberSaveable { mutableStateOf(TrendRange.FOUR_MONTHS) }
    var measure by rememberSaveable { mutableStateOf(TrendMeasure.CHANGE) }
    var selectedTime by remember(range) { mutableStateOf<Long?>(null) }

    val series = combinedSeries(trends, range.startFrom(now), measure, unit)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Strength Trends",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            ChoiceChips(
                options = TrendRange.entries,
                selected = range,
                label = { it.label },
                onSelect = { range = it }
            )
            ChoiceChips(
                options = TrendMeasure.entries,
                selected = measure,
                label = { it.label },
                onSelect = { measure = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (series.isEmpty()) {
                Text(
                    text = "No sets to show here yet. Log a squat, bench press or deadlift " +
                        "with a weight and an RPE to start your trend.",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                val times = series.flatMap { line -> line.points.map { it.time } }
                val endTime = maxOf(now, times.max())
                TrendChart(
                    series = series,
                    startTime = range.startFrom(now)
                        ?: minOf(times.min(), endTime - TimeUnit.DAYS.toMillis(7)),
                    endTime = endTime,
                    selectedTime = selectedTime,
                    onSelect = { selectedTime = it },
                    description = "Estimated one rep max over time for " +
                        series.joinToString { it.name },
                    tickLabel = { formatTick(it, measure) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = selectedTime?.let(::fullDate) ?: "Tap the graph to see each week.",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall
                )
                series.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { line ->
                            LegendEntry(
                                line = line,
                                value = selectedTime?.let { time ->
                                    line.points.lastOrNull { it.time <= time }
                                }?.let { formatValue(it.value, measure, unit) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            TextButton(
                onClick = onOpenDetails,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Text("See each lift")
            }
        }
    }
}

@Composable
private fun LegendEntry(line: ChartSeries, value: String?, modifier: Modifier) {
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "—", color = line.color, fontWeight = FontWeight.Bold)
        Text(
            text = if (value == null) line.name else "${line.name}  $value",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** The newest estimate for each lift, and their sum. */
@Composable
fun ProjectedMaxCard(trends: Map<CompetitionLift, LiftTrend>) {
    val unit = LocalWeightUnit.current
    val latest = CompetitionLift.entries.associateWith { lift ->
        trends[lift]?.weeklyBests?.lastOrNull()?.estimateKg
    }
    val total = latest.values.filterNotNull()
        .takeIf { it.size == CompetitionLift.entries.size }?.sum()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Projected 1RM",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "From your most recent week of logged sets",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            latest.forEach { (lift, kg) -> MaxRow(lift.label, kg, unit, isTotal = false) }
            MaxRow("Projected total", total, unit, isTotal = true)
        }
    }
}

@Composable
private fun MaxRow(label: String, kg: Float?, unit: WeightUnit, isTotal: Boolean) {
    val weight = if (isTotal) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.White, fontWeight = weight)
        Text(
            text = kg?.let(unit::formatWithLabel) ?: "–",
            color = Color.White,
            fontWeight = weight
        )
    }
}

/** One line per lift that has data in the range, plus the total once all three do. */
internal fun combinedSeries(
    trends: Map<CompetitionLift, LiftTrend>,
    rangeStart: Long?,
    measure: TrendMeasure,
    unit: WeightUnit
): List<ChartSeries> {
    val lifts = CompetitionLift.entries.map { lift ->
        lift to trends[lift]?.weeklyBests.orEmpty().map { ChartPoint(it.set.completedAt, it.estimateKg) }
    }
    val total = StrengthTrends.runningTotal(lifts.map { it.second })

    val lines = lifts.map { (lift, points) -> ChartSeries(lift.label, points, lift.lineColor) } +
        ChartSeries("Total", total, TotalColor, widthDp = 3f)

    return lines.mapNotNull { line ->
        val inRange = line.points.filter { rangeStart == null || it.time >= rangeStart }
        val first = inRange.firstOrNull() ?: return@mapNotNull null
        line.copy(
            points = inRange.map {
                it.copy(
                    value = when (measure) {
                        TrendMeasure.CHANGE -> (it.value / first.value - 1f) * 100f
                        TrendMeasure.WEIGHT -> unit.fromKg(it.value)
                    }
                )
            }
        )
    }
}

private fun formatTick(value: Float, measure: TrendMeasure): String {
    val number = value.toString().removeSuffix(".0")
    return if (measure == TrendMeasure.CHANGE) "$number%" else number
}

private fun formatValue(value: Float, measure: TrendMeasure, unit: WeightUnit): String =
    when (measure) {
        TrendMeasure.CHANGE -> String.format(Locale.getDefault(), "%+.1f%%", value)
        TrendMeasure.WEIGHT -> String.format(Locale.getDefault(), "%.0f %s", value, unit.label)
    }
