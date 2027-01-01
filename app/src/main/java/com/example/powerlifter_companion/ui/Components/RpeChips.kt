package com.example.powerlifter_companion.ui.Components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.ui.theme.PrimaryRed

/** "8" or "8.5", without a trailing ".0". */
fun formatRpe(rpe: Float): String = rpe.toString().removeSuffix(".0")

/**
 * RPE 6 to 10 in half steps. Chips instead of a typed field, because typing
 * re-formatted every keystroke ("8" became "8.0") and 7.5 couldn't be entered.
 */
@Composable
fun RpeChips(selected: Float?, onSelect: (Float) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(6f, 6.5f, 7f, 7.5f, 8f, 8.5f, 9f, 9.5f, 10f).forEach { value ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(formatRpe(value)) },
                colors = FilterChipDefaults.filterChipColors(
                    labelColor = Color.White,
                    selectedContainerColor = PrimaryRed,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}
