package com.example.powerlifter_companion.ui

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.ui.Components.ChartSeries
import com.example.powerlifter_companion.ui.Components.ChoiceChips
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.Components.TrendChart
import com.example.powerlifter_companion.ui.Components.TrendLineColor
import com.example.powerlifter_companion.util.ChartPoint
import com.example.powerlifter_companion.util.TrendRange
import com.example.powerlifter_companion.util.VolumeTrends
import com.example.powerlifter_companion.util.WeekVolume
import com.example.powerlifter_companion.util.WeightUnit
import java.text.NumberFormat
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Sets x reps x weight for every exercise, one point per block week. */
@Composable
fun VolumeCard(weeks: List<WeekVolume>, onOpenMuscleGroups: () -> Unit) {
    val unit = LocalWeightUnit.current
    val now = remember { System.currentTimeMillis() }
    var range by rememberSaveable { mutableStateOf(TrendRange.FOUR_MONTHS) }
    var selectedTime by remember(range) { mutableStateOf<Long?>(null) }

    val finished = VolumeTrends.finished(weeks)
    val current = weeks.lastOrNull()?.takeIf { !it.isFullyLogged }
    val rangeStart = range.startFrom(now)
    val shown = finished.filter { rangeStart == null || it.weekOf >= rangeStart }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Training Volume",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (weeks.isEmpty()) {
                BodyText("No volume yet. Log a workout to start tracking it.")
                return@Column
            }

            finished.lastOrNull()?.let { latest ->
                Text(
                    text = formatVolume(latest.volumeKg, unit),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                BodyText(
                    listOfNotNull("Week ${latest.weekNumber}", VolumeTrends.changeText(finished))
                        .joinToString("  •  ")
                )
            }
            current?.let {
                BodyText(
                    "Week ${it.weekNumber} so far: ${formatVolume(it.volumeKg, unit)}, " +
                        "${it.loggedWorkouts} of ${it.plannedWorkouts} workouts logged"
                )
            }

            ChoiceChips(
                options = TrendRange.entries,
                selected = range,
                label = { it.label },
                onSelect = { range = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (shown.size < 2) {
                BodyText("The graph starts once two full weeks are logged in this range.")
            } else {
                val endTime = maxOf(now, shown.last().weekOf)
                TrendChart(
                    series = listOf(
                        ChartSeries(
                            name = "Volume",
                            points = shown.map { ChartPoint(it.weekOf, unit.fromKg(it.volumeKg)) },
                            color = TrendLineColor
                        )
                    ),
                    startTime = minOf(shown.first().weekOf, endTime - TimeUnit.DAYS.toMillis(7)),
                    endTime = endTime,
                    selectedTime = selectedTime,
                    onSelect = { selectedTime = it },
                    description = "Weekly training volume, latest " +
                        formatVolume(shown.last().volumeKg, unit),
                    tickLabel = ::formatVolumeTick
                )

                Spacer(modifier = Modifier.height(8.dp))

                BodyText(
                    shown.firstOrNull { it.weekOf == selectedTime }?.let {
                        "${it.blockName}, week ${it.weekNumber}: ${formatVolume(it.volumeKg, unit)}"
                    } ?: "Sets x reps x weight, all exercises. Tap to see a week."
                )
            }

            TextButton(
                onClick = onOpenMuscleGroups,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Text("See muscle groups")
            }
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.8f),
        style = MaterialTheme.typography.bodyMedium
    )
}

/** "30,250 lb" */
internal fun formatVolume(kg: Float, unit: WeightUnit): String =
    "${NumberFormat.getIntegerInstance().format(unit.fromKg(kg).roundToInt())} ${unit.label}"

/** "30k" or "7.5k"; plain below a thousand. */
internal fun formatVolumeTick(value: Float): String =
    if (value < 1000f) value.roundToInt().toString()
    else "${(value / 1000f).toString().removeSuffix(".0")}k"
