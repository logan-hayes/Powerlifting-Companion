package com.example.powerlifter_companion.ui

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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.OnboardingInput
import com.example.powerlifter_companion.entities.Sex
import com.example.powerlifter_companion.ui.Components.BodyweightField
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.Components.OneRepMaxField
import com.example.powerlifter_companion.ui.Components.SexSelector
import com.example.powerlifter_companion.ui.Components.UnitSelector
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.util.StrengthMath
import com.example.powerlifter_companion.util.WeightUnit
import com.example.powerlifter_companion.viewmodel.ProfileViewModel
import java.util.Locale

private const val LAST_STEP = 3

/**
 * First-launch setup: unit -> sex and bodyweight -> three maxes -> results.
 * Every answer is required. Nothing is saved until [onFinish], so quitting
 * halfway simply starts setup again next time.
 */
@Composable
fun OnboardingScreen(onFinish: (OnboardingInput) -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    var unit by rememberSaveable { mutableStateOf(WeightUnit.LB) }
    var sex by rememberSaveable { mutableStateOf<Sex?>(null) }
    var bodyweightKg by rememberSaveable { mutableStateOf<Float?>(null) }
    var squatKg by rememberSaveable { mutableStateOf<Float?>(null) }
    var benchKg by rememberSaveable { mutableStateOf<Float?>(null) }
    var deadliftKg by rememberSaveable { mutableStateOf<Float?>(null) }

    val canContinue = when (step) {
        1 -> sex != null && ProfileViewModel.isValidBodyweight(bodyweightKg)
        2 -> listOf(squatKg, benchKg, deadliftKg).all(ProfileViewModel::isValidOneRepMax)
        else -> true
    }

    BackHandler(enabled = step > 0) { step-- }

    // The unit isn't saved yet, so override the app-wide one while in here.
    CompositionLocalProvider(LocalWeightUnit provides unit) {
        // A fresh scroll position for each step.
        key(step) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(BackgroundGray, PrimaryRed)))
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Text(
                    text = "Step ${step + 1} of ${LAST_STEP + 1}",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                when (step) {
                    0 -> {
                        StepHeading(
                            "Which unit do you train in?",
                            "You can switch at any time in Profile."
                        )
                        UnitSelector(selected = unit, onSelect = { unit = it })
                    }

                    1 -> {
                        StepHeading(
                            "About you",
                            "DOTS compares lifters of different sizes. It needs your sex and bodyweight."
                        )
                        SexSelector(selected = sex, onSelect = { sex = it })
                        Spacer(modifier = Modifier.height(20.dp))
                        BodyweightField(
                            valueKg = bodyweightKg,
                            onValueChange = { bodyweightKg = it }
                        )
                    }

                    2 -> {
                        StepHeading(
                            "Your best lifts",
                            "These set your total, DOTS and starting point for progress."
                        )
                        OneRepMaxField(
                            label = CompetitionLift.SQUAT.label,
                            valueKg = squatKg,
                            onValueChange = { squatKg = it }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OneRepMaxField(
                            label = CompetitionLift.BENCH.label,
                            valueKg = benchKg,
                            onValueChange = { benchKg = it }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OneRepMaxField(
                            label = CompetitionLift.DEADLIFT.label,
                            valueKg = deadliftKg,
                            onValueChange = { deadliftKg = it }
                        )
                    }

                    else -> {
                        val totalKg = (squatKg ?: 0f) + (benchKg ?: 0f) + (deadliftKg ?: 0f)
                        val dots = sex?.let { StrengthMath.dots(it, bodyweightKg ?: 0f, totalKg) }

                        StepHeading(
                            "Your starting point",
                            "Update your bodyweight and maxes in Profile as they change."
                        )
                        StrengthSummaryCard(
                            modifier = Modifier.fillMaxWidth(),
                            title = "Total",
                            value = unit.formatWithLabel(totalKg)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        StrengthSummaryCard(
                            modifier = Modifier.fillMaxWidth(),
                            title = "DOTS Score",
                            value = formatDots(dots)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (step > 0) {
                        Button(
                            onClick = { step-- },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.DarkGray,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Back")
                        }
                    }
                    Button(
                        onClick = {
                            if (step < LAST_STEP) {
                                step++
                            } else {
                                onFinish(
                                    OnboardingInput(
                                        unit = unit,
                                        sex = checkNotNull(sex),
                                        bodyweightKg = checkNotNull(bodyweightKg),
                                        oneRepMaxKg = mapOf(
                                            CompetitionLift.SQUAT to checkNotNull(squatKg),
                                            CompetitionLift.BENCH to checkNotNull(benchKg),
                                            CompetitionLift.DEADLIFT to checkNotNull(deadliftKg)
                                        )
                                    )
                                )
                            }
                        },
                        enabled = canContinue,
                        modifier = Modifier.weight(1f),
                        // White, because a red button disappears at the red end
                        // of the gradient.
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.DarkGray,
                            disabledContentColor = Color.LightGray
                        )
                    ) {
                        Text(if (step < LAST_STEP) "Continue" else "Get started")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeading(title: String, explanation: String) {
    Text(
        text = title,
        color = Color.White,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = explanation,
        color = Color.White.copy(alpha = 0.8f),
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(modifier = Modifier.height(20.dp))
}

/** "412.3", or a dash when an input is missing. */
fun formatDots(dots: Double?): String =
    dots?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "–"
