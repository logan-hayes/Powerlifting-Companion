package com.example.powerlifter_companion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.util.ExposureLevel
import com.example.powerlifter_companion.util.WeekExposure

/** Low, medium or high for each main lift in the newest logged week. */
@Composable
fun ExposureCard(exposure: WeekExposure?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Weekly Exposure",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (exposure == null) {
                SmallText("Log a workout to see how much hard work each lift is getting.")
                return@Column
            }

            val week = exposure.week
            SmallText(
                if (week.isFullyLogged) "${week.blockName}, week ${week.weekNumber}"
                else "${week.blockName}, week ${week.weekNumber} so far  •  " +
                    "${week.loggedWorkouts} of ${week.plannedWorkouts} workouts logged"
            )

            Spacer(modifier = Modifier.height(8.dp))

            exposure.hardSets.forEach { (lift, sets) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = lift.label, color = Color.White)
                    Text(
                        text = "${ExposureLevel.forHardSets(sets).label}  •  " +
                            if (sets == 1) "1 hard set" else "$sets hard sets",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            SmallText("Hard sets are RPE 8 or higher, or at least 80% of your projected 1RM.")
        }
    }
}

@Composable
private fun SmallText(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.8f),
        style = MaterialTheme.typography.bodySmall
    )
}
