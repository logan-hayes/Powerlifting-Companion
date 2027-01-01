package com.example.powerlifter_companion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.ui.Components.TrendLineColor
import com.example.powerlifter_companion.ui.Components.prettyEnumName
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.util.WeekVolume

/**
 * Sets per muscle group for one week. Sets, not weight: by weight, legs and back
 * would always dwarf arms and shoulders, whatever the training looked like.
 */
@Composable
fun MuscleVolumeScreen(weeks: List<WeekVolume>, onBackClick: () -> Unit) {
    // Counted back from the newest week, so it still points at a week after a deletion.
    var weeksBack by rememberSaveable { mutableStateOf(0) }
    val index = weeks.lastIndex - weeksBack.coerceIn(0, maxOf(0, weeks.lastIndex))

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
                text = "Sets by Muscle Group",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        val week = weeks.getOrNull(index)
        if (week == null) {
            Text(text = "No sets yet. Log a workout to see them here.", color = Color.White)
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WeekButton("Earlier", enabled = index > 0) { weeksBack = weeks.lastIndex - index + 1 }
            Text(
                text = "${week.blockName}, week ${week.weekNumber}",
                modifier = Modifier.weight(1f),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            WeekButton("Later", enabled = index < weeks.lastIndex) {
                weeksBack = weeks.lastIndex - index - 1
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val previous = weeks.getOrNull(index - 1)
        val mostSets = week.setsByMuscle.values.maxOrNull() ?: 1

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                week.setsByMuscle.entries.sortedByDescending { it.value }.forEach { (muscle, sets) ->
                    MuscleRow(
                        name = muscle?.name?.prettyEnumName() ?: "Other",
                        sets = sets,
                        previousSets = previous?.let { it.setsByMuscle[muscle] ?: 0 },
                        fraction = sets.toFloat() / mostSets
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "The number in brackets is the change from the week before. " +
                "Each exercise counts toward its main muscle group only.",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun WeekButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.3f)
        )
    ) {
        Text(text)
    }
}

@Composable
private fun MuscleRow(name: String, sets: Int, previousSets: Int?, fraction: Float) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = name, color = Color.White)
            Text(text = setsText(sets, previousSets), color = Color.White)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(TrendLineColor, shape = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
        )
    }
}

/** "12 sets (+2)"; no brackets in the first week. */
internal fun setsText(sets: Int, previousSets: Int?): String {
    val count = if (sets == 1) "1 set" else "$sets sets"
    val change = when {
        previousSets == null -> return count
        sets > previousSets -> "+${sets - previousSets}"
        sets < previousSets -> "-${previousSets - sets}"
        else -> "same"
    }
    return "$count ($change)"
}
