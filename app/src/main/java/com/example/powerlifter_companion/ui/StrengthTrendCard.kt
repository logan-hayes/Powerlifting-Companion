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
import java.util.concurrent.TimeUnit

private const val TOTAL_NAME = "Total"
private val TotalColor = Color.White

private val CompetitionLift.lineColor: Color
    get() = when (this) {
        CompetitionLift.SQUAT -> Color(0xFF338CED)
        CompetitionLift.BENCH -> Color(0xFFE76624)
        CompetitionLift.DEADLIFT -> Color(0xFF00A888)
    }

/**
 * Squat, bench, deadlift and projected total on one graph.
 *
 * Lines show percent change, because in weight a total near 1,200 squashes the
 * lifts until real progress looks flat. Tapping shows the actual weights.
 */
@Composable
fun StrengthTrendCard(
    trends: Map<CompetitionLift, LiftTrend>,
    onOpenDetails: () -> Unit
) {
    val unit = LocalWeightUnit.current
    val now = remember { System.currentTimeMillis() }
    var range by rememberSaveable { mutableStateOf(TrendRange.FOUR_MONTHS) }
    var selectedTime by remember(range) { mutableStateOf<Long?>(null) }

    val lines = combinedLines(trends, range.startFrom(now))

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

            Spacer(modifier = Modifier.height(8.dp))

            if (lines.isNotEmpty() && lines.all { it.points.size == 1 }) {
                Text(
                    text = "One week logged in this range. The graph starts with your " +
                        "second week.",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (lines.isEmpty()) {
                Text(
                    text = "No sets to show here yet. Log a squat, bench press or deadlift " +
                        "with a weight and an RPE to start your trend.",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                val times = lines.flatMap { line -> line.points.map { it.time } }
                val endTime = maxOf(now, times.max())
                TrendChart(
                    series = lines.map(::asPercentChange),
                    // From the first week with data, so a new lifter's few weeks
                    // aren't squeezed into the edge of an empty graph.
                    startTime = minOf(times.min(), endTime - TimeUnit.DAYS.toMillis(7)),
                    endTime = endTime,
                    selectedTime = selectedTime,
                    onSelect = { selectedTime = it },
                    description = "Change in estimated one rep max over time for " +
                        lines.joinToString { it.name },
                    tickLabel = { "${it.toString().removeSuffix(".0")}%" }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = selectedTime?.let { "Week of ${fullDate(it)}" }
                        ?: "Change in estimated 1RM, averaged over 3 weeks. Tap to see the weights.",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall
                )
                lines.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { line ->
                            LegendEntry(
                                line = line,
                                value = selectedTime
                                    ?.let { time -> estimateAt(line, lines, time, unit) }
                                    ?.let { formatEstimate(it, unit) },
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
        trends[lift]?.weeklyBests?.lastOrNull()?.let { unit.roundEstimate(it.trendKg) }
    }
    // Adds the rounded lifts, so the column adds up.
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
                text = "Estimated from your last 3 weeks of logged sets",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            latest.forEach { (lift, max) -> MaxRow(lift.label, max, unit, isTotal = false) }
            MaxRow("Projected total", total, unit, isTotal = true)
        }
    }
}

@Composable
private fun MaxRow(label: String, estimate: Float?, unit: WeightUnit, isTotal: Boolean) {
    val weight = if (isTotal) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.White, fontWeight = weight)
        Text(
            text = estimate?.let { "about ${formatEstimate(it, unit)}" } ?: "–",
            color = Color.White,
            fontWeight = weight
        )
    }
}

/**
 * A line's rounded value on a date, in [unit]. The total adds the rounded lifts,
 * to match the Projected 1RM card.
 */
private fun estimateAt(
    line: ChartSeries,
    lines: List<ChartSeries>,
    time: Long,
    unit: WeightUnit
): Float? {
    fun rounded(series: ChartSeries): Float? =
        series.points.lastOrNull { it.time <= time }?.let { unit.roundEstimate(it.value) }

    if (line.name != TOTAL_NAME) return rounded(line)
    val lifts = lines.filter { it.name != TOTAL_NAME }.mapNotNull(::rounded)
    return if (lifts.size == CompetitionLift.entries.size) lifts.sum() else rounded(line)
}

internal fun formatEstimate(value: Float, unit: WeightUnit): String =
    "${value.toString().removeSuffix(".0")} ${unit.label}"

/** In kilograms: one line per lift with data in the range, plus the total once all three have some. */
internal fun combinedLines(
    trends: Map<CompetitionLift, LiftTrend>,
    rangeStart: Long?
): List<ChartSeries> {
    val lifts = CompetitionLift.entries.map { lift ->
        ChartSeries(
            name = lift.label,
            points = trends[lift]?.weeklyBests.orEmpty()
                .map { ChartPoint(it.set.weekOf, it.trendKg) },
            color = lift.lineColor
        )
    }
    val total = ChartSeries(
        name = TOTAL_NAME,
        points = StrengthTrends.runningTotal(lifts.map { it.points }),
        color = TotalColor,
        widthDp = 3f
    )
    return (lifts + total)
        .map { line ->
            line.copy(points = line.points.filter { rangeStart == null || it.time >= rangeStart })
        }
        .filter { it.points.isNotEmpty() }
}

/** The same line as percent change from its first point. */
internal fun asPercentChange(line: ChartSeries): ChartSeries {
    val first = line.points.first().value
    return line.copy(points = line.points.map { it.copy(value = (it.value / first - 1f) * 100f) })
}
