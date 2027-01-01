package com.example.powerlifter_companion.ui.Components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.entities.Sex
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.util.StrengthMath
import com.example.powerlifter_companion.util.WeightUnit
import com.example.powerlifter_companion.viewmodel.ProfileViewModel
import kotlin.math.abs

/** The unit weights are shown and typed in. Provided by AppRoot. */
val LocalWeightUnit = staticCompositionLocalOf { WeightUnit.LB }

/** White-on-dark fields; the theme's default red focus colour vanishes on the red gradient. */
@Composable
fun darkFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color.White,
    unfocusedBorderColor = Color.Gray,
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.LightGray,
    cursorColor = Color.White
)

@Composable
fun UnitSelector(selected: WeightUnit, onSelect: (WeightUnit) -> Unit) {
    ChoiceRow(
        options = listOf("Pounds (lb)" to WeightUnit.LB, "Kilograms (kg)" to WeightUnit.KG),
        selected = selected,
        onSelect = onSelect
    )
}

@Composable
fun SexSelector(selected: Sex?, onSelect: (Sex) -> Unit) {
    ChoiceRow(
        options = listOf("Male" to Sex.MALE, "Female" to Sex.FEMALE),
        selected = selected,
        onSelect = onSelect
    )
}

@Composable
private fun <T> ChoiceRow(
    options: List<Pair<String, T>>,
    selected: T?,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, value) ->
            Button(
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (value == selected) PrimaryRed else Color.DarkGray,
                    contentColor = Color.White
                )
            ) {
                // The check mark means selection isn't signalled by colour alone.
                Text(if (value == selected) "✓ $label" else label)
            }
        }
    }
}

/**
 * "-" / typed value / "+" for a weight. Shows and accepts [LocalWeightUnit];
 * [valueKg] and [onValueChange] are always kilograms.
 *
 * [startLb] / [startKg] is where "+" begins on an empty field.
 */
@Composable
fun WeightStepper(
    label: String,
    valueKg: Float?,
    onValueChange: (Float?) -> Unit,
    startLb: Float,
    startKg: Float,
    stepLb: Float = 5f,
    stepKg: Float = 2.5f,
    fieldColors: TextFieldColors = darkFieldColors()
) {
    val unit = LocalWeightUnit.current
    val step = if (unit == WeightUnit.LB) stepLb else stepKg
    val start = if (unit == WeightUnit.LB) startLb else startKg

    // Keep exactly what was typed ("102." on the way to "102.5") for as long as
    // it still means valueKg. If valueKg or the unit changed from outside, show
    // the stored value instead.
    var typed by remember { mutableStateOf("") }
    val typedKg = unit.parseToKg(typed)
    val typedIsCurrent = when {
        valueKg == null || typedKg == null -> valueKg == null && typedKg == null
        else -> abs(typedKg - valueKg) < 0.001f
    }
    val shown = when {
        typedIsCurrent -> typed
        valueKg == null -> ""
        else -> unit.format(valueKg)
    }

    fun stepBy(delta: Float) {
        // Step from the number on screen so 225 goes to exactly 230.
        val current = shown.replace(',', '.').toFloatOrNull()
        val next = when {
            current != null -> (current + delta).coerceAtLeast(0f)
            delta > 0f -> start
            else -> return
        }
        onValueChange(unit.toKg(next))
    }

    Column {
        Text(
            text = "$label (${unit.label})",
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val buttonColors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.DarkGray,
                contentColor = Color.White
            )

            FilledIconButton(onClick = { stepBy(-step) }, colors = buttonColors) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }

            OutlinedTextField(
                value = shown,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' || it == ',' }.take(7)
                    typed = cleaned
                    onValueChange(unit.parseToKg(cleaned))
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors
            )

            FilledIconButton(onClick = { stepBy(step) }, colors = buttonColors) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
fun BodyweightField(valueKg: Float?, onValueChange: (Float?) -> Unit) {
    WeightStepper(
        label = "Bodyweight",
        valueKg = valueKg,
        onValueChange = onValueChange,
        startLb = 180f,
        startKg = 80f,
        stepLb = 1f,
        stepKg = 0.5f
    )
    if (valueKg != null && !ProfileViewModel.isValidBodyweight(valueKg)) {
        FieldHint("Check this number and the unit.")
    }
}

/**
 * A lifter either types a known max, or enters a recent hard set and gets an
 * estimate. Either way the caller only sees the resulting 1RM in kilograms.
 */
@Composable
fun OneRepMaxField(
    label: String,
    valueKg: Float?,
    onValueChange: (Float?) -> Unit
) {
    var estimating by rememberSaveable { mutableStateOf(false) }
    var setWeightKg by rememberSaveable { mutableStateOf<Float?>(null) }
    var setReps by rememberSaveable { mutableStateOf<Int?>(null) }
    var setRpe by rememberSaveable { mutableStateOf<Float?>(null) }

    Column {
        if (!estimating) {
            WeightStepper(
                label = "$label 1RM",
                valueKg = valueKg,
                onValueChange = onValueChange,
                startLb = 135f,
                startKg = 60f
            )
        } else {
            WeightStepper(
                label = "$label: weight of a recent hard set",
                valueKg = setWeightKg,
                onValueChange = {
                    setWeightKg = it
                    onValueChange(StrengthMath.estimateOneRepMax(it, setReps, setRpe))
                },
                startLb = 135f,
                startKg = 60f
            )

            Spacer(modifier = Modifier.height(8.dp))

            NumberStepper(
                label = "Reps",
                value = setReps,
                onValueChange = {
                    setReps = it
                    onValueChange(StrengthMath.estimateOneRepMax(setWeightKg, it, setRpe))
                },
                step = 1,
                min = 1,
                startValue = 5,
                fieldColors = darkFieldColors()
            )

            Spacer(modifier = Modifier.height(8.dp))

            FieldHint("How hard was it? RPE 10 is no reps left, 8 is two left.")
            RpeChips(
                selected = setRpe,
                onSelect = {
                    setRpe = it
                    onValueChange(StrengthMath.estimateOneRepMax(setWeightKg, setReps, it))
                }
            )

            val reps = setReps
            if (reps != null && reps > StrengthMath.MAX_ESTIMATE_REPS) {
                FieldHint("Use a set of ${StrengthMath.MAX_ESTIMATE_REPS} reps or fewer.")
            } else if (reps == StrengthMath.MAX_ESTIMATE_REPS && setRpe == 6f) {
                FieldHint("That set was too easy to estimate from. Use a harder one.")
            } else if (valueKg != null) {
                FieldHint("Estimated 1RM: ${LocalWeightUnit.current.formatWithLabel(valueKg)}")
            }
        }

        if (valueKg != null && !ProfileViewModel.isValidOneRepMax(valueKg)) {
            FieldHint("Check this number and the unit.")
        }

        TextButton(
            onClick = {
                estimating = !estimating
                // Going into estimate mode, the old typed max no longer applies.
                if (estimating) {
                    onValueChange(StrengthMath.estimateOneRepMax(setWeightKg, setReps, setRpe))
                }
            },
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
        ) {
            Text(if (estimating) "Enter my max instead" else "I don't know my max")
        }
    }
}

@Composable
fun FieldHint(text: String) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.bodyMedium
    )
}
