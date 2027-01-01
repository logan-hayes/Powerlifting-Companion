package com.example.powerlifter_companion.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.powerlifter_companion.util.BlockCompliance

/** How much of the current block was done as written. */
@Composable
fun ComplianceCard(compliance: BlockCompliance?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151515))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Training Compliance",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (compliance == null) {
                Detail("Log a workout to see how closely you're following your block.")
            } else {
                Text(
                    text = "${compliance.percent}%",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Detail(
                    "${compliance.blockName}: ${compliance.workoutsAsWritten} of " +
                        "${count(compliance.workoutsDue, "workout")} done as written"
                )
                Detail(
                    "${count(compliance.liftsAdjusted, "lift")} adjusted  •  " +
                        "${compliance.liftsMissed} missed"
                )
            }
        }
    }
}

@Composable
private fun Detail(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.8f),
        style = MaterialTheme.typography.bodyMedium
    )
}

private fun count(number: Int, noun: String): String =
    if (number == 1) "1 $noun" else "$number ${noun}s"
