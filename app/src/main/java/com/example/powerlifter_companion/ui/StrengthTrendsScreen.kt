package com.example.powerlifter_companion.ui

import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LiftTrend
import com.example.powerlifter_companion.ui.Components.ChartSeries
import com.example.powerlifter_companion.ui.Components.ChoiceChips
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.Components.TrendChart
import com.example.powerlifter_companion.ui.Components.TrendLineColor
import com.example.powerlifter_companion.ui.Components.formatRpe
import com.example.powerlifter_companion.ui.Components.fullDate
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.util.ChartPoint
import com.example.powerlifter_companion.util.TrendPoint
import com.example.powerlifter_companion.util.TrendRange
import com.example.powerlifter_companion.util.WeightUnit
import java.util.concurrent.TimeUnit

/** One chart per lift, so a big deadlift doesn't flatten the bench line. */
@Composable
fun StrengthTrendsScreen(
    trends: Map<CompetitionLift, LiftTrend>,
    onBackClick: () -> Unit,
    onAddSampleTraining: () -> Unit
) {
    var range by rememberSaveable { mutableStateOf(TrendRange.FOUR_MONTHS) }
    val now = remember { System.currentTimeMillis() }
    val isDebugBuild = LocalContext.current.applicationInfo.flags and
        ApplicationInfo.FLAG_DEBUGGABLE != 0

    BackHandler(onBack = onBackClick)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BackgroundGray, PrimaryRed)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = "Strength Trends",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        ChoiceChips(
            options = TrendRange.entries,
            selected = range,
            label = { it.label },
            onSelect = { range = it }
        )

        Spacer(modifier = Modifier.height(8.dp))

        CompetitionLift.entries.forEach { lift ->
            LiftTrendCard(
                lift = lift,
                trend = trends[lift] ?: LiftTrend(emptyList(), emptyList()),
                range = range,
                now = now
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = "Estimated from your best set each week, using its reps and RPE, then averaged " +
                "over 3 weeks so one off day or RPE doesn't swing it. " +
                "Counts sets of 10 reps or fewer at RPE 6 or higher.",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodySmall
        )

        if (isDebugBuild) {
            TextButton(
                onClick = onAddSampleTraining,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Text("Add sample training (debug only)")
            }
        }
    }
}

@Composable
private fun LiftTrendCard(
    lift: CompetitionLift,
    trend: LiftTrend,
    range: TrendRange,
    now: Long
) {
    val unit = LocalWeightUnit.current
    val rangeStart = range.startFrom(now)
    val points = trend.weeklyBests.filter { rangeStart == null || it.set.weekOf >= rangeStart }
    val maxes = trend.enteredMaxes.filter { rangeStart == null || it.recordedAt >= rangeStart }
    var selectedTime by remember(points) { mutableStateOf<Long?>(null) }
    var showList by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = lift.label,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val latest = points.lastOrNull()
            if (latest == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No sets to show here yet. Log a ${lift.label.lowercase()} " +
                        "with a weight and an RPE to start your trend.",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )
                return@Column
            }

            Text(
                text = "About ${formatEstimate(unit.roundEstimate(latest.trendKg), unit)}",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Estimated 1RM" + (changeText(points, unit)?.let { "  •  $it" } ?: ""),
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            val firstTime = minOf(
                points.first().set.weekOf,
                maxes.firstOrNull()?.recordedAt ?: Long.MAX_VALUE
            )
            // Weeks logged ahead of the calendar are later than "now".
            val endTime = maxOf(
                now,
                points.last().set.weekOf,
                maxes.lastOrNull()?.recordedAt ?: 0L
            )
            TrendChart(
                series = listOf(
                    ChartSeries(
                        name = "Estimated",
                        points = points.map {
                            ChartPoint(it.set.weekOf, unit.fromKg(it.trendKg))
                        },
                        color = TrendLineColor
                    )
                ),
                markers = maxes.map { ChartPoint(it.recordedAt, unit.fromKg(it.value)) },
                // From the first data in the range, and never less than a week.
                startTime = minOf(firstTime, endTime - TimeUnit.DAYS.toMillis(7)),
                endTime = endTime,
                selectedTime = selectedTime,
                onSelect = { selectedTime = it },
                description = "${lift.label} estimated one rep max, now about " +
                    formatEstimate(unit.roundEstimate(latest.trendKg), unit)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = points.firstOrNull { it.set.weekOf == selectedTime }?.let { describe(it, unit) }
                    ?: "Tap the graph to see the set behind a point.",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )

            if (maxes.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LegendItem("—", TrendLineColor, "Estimated")
                    LegendItem("◇", Color.White, "Max saved in Profile")
                }
            }

            TextButton(
                onClick = { showList = !showList },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Text(if (showList) "Hide sets" else "Show sets")
            }
            if (showList) {
                points.asReversed().forEach { point ->
                    Text(
                        text = describe(point, unit),
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendItem(symbol: String, color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = symbol, color = color, fontWeight = FontWeight.Bold)
        Text(
            text = " $label",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** "Winter Strength, week 3: 225 lb x 5 at RPE 8, about 275 lb by itself" */
private fun describe(point: TrendPoint, unit: WeightUnit): String {
    val set = point.set
    return "${set.blockName}, week ${set.weekNumber}: ${unit.formatWithLabel(set.weightKg)} x ${set.reps} " +
        "at RPE ${formatRpe(set.rpe)}, " +
        "about ${formatEstimate(unit.roundEstimate(point.estimateKg), unit)} by itself"
}

/** "+15 lb since Sep 3, 2026", or null when there's nothing to compare. */
internal fun changeText(points: List<TrendPoint>, unit: WeightUnit): String? {
    if (points.size < 2) return null
    val first = points.first()
    val change = unit.roundEstimate(points.last().trendKg) - unit.roundEstimate(first.trendKg)
    val since = "since ${fullDate(first.set.weekOf)}"
    if (change == 0f) return "No change $since"
    val sign = if (change < 0) "-" else "+"
    return "$sign${formatEstimate(kotlin.math.abs(change), unit)} $since"
}
