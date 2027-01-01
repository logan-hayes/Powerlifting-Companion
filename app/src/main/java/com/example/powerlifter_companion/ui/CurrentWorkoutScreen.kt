package com.example.powerlifter_companion.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.ExerciseLogInput
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseDefinition
import com.example.powerlifter_companion.entities.ExerciseLog
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.entities.PostWorkout
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.Components.RpeChips
import com.example.powerlifter_companion.ui.Components.WorkoutDateField
import com.example.powerlifter_companion.ui.Components.formatRpe
import com.example.powerlifter_companion.ui.Components.fullDate
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.util.WeightUnit
import com.example.powerlifter_companion.viewmodel.TrainingViewModel

internal data class ExerciseEntryState(
    val status: ExerciseLogStatus = ExerciseLogStatus.COMPLETED_AS_PLANNED,
    val actualSets: String = "",
    val actualReps: String = "",
    val actualWeight: String = "",
    val actualRpe: String = "",
    // Set when editing a saved log. If the weight text is left alone, this exact
    // value is saved again instead of the rounded one on screen.
    val loggedWeightKg: Float? = null
)

/**
 * Turns a saved log back into the form it came from, so it can be edited.
 *
 * If the plan was changed after an "As Planned" log, the log opens as Modified
 * with the numbers that were really done. Leaving it on As Planned would
 * silently replace them with the new plan.
 */
internal fun ExerciseLog.toEntryState(planned: Exercise, unit: WeightUnit): ExerciseEntryState {
    // A main lift can be As Planned with a different RPE, so there the logged RPE
    // is kept in the form instead of being compared.
    val asksForRpe = CompetitionLift.isMainLift(planned.exerciseDefinition)
    val rpeIsKept = if (asksForRpe) actualRpe != null || planned.rpe == null
        else actualRpe == planned.rpe
    val matchesPlan = actualSets == planned.sets && actualReps == planned.reps &&
        actualWeight == planned.weight && rpeIsKept

    return if (status == ExerciseLogStatus.MODIFIED ||
        (status == ExerciseLogStatus.COMPLETED_AS_PLANNED && !matchesPlan)
    ) {
        ExerciseEntryState(
            status = ExerciseLogStatus.MODIFIED,
            actualSets = actualSets?.toString() ?: "",
            actualReps = actualReps?.toString() ?: "",
            actualWeight = actualWeight?.let(unit::format) ?: "",
            actualRpe = actualRpe?.let(::formatRpe) ?: "",
            loggedWeightKg = actualWeight
        )
    } else {
        ExerciseEntryState(
            status = status,
            actualRpe = if (asksForRpe) actualRpe?.let(::formatRpe) ?: "" else ""
        )
    }
}

/**
 * What gets saved for one exercise. A field left blank on a modified exercise
 * means "same as planned". A skipped exercise saves no numbers at all, so work
 * that never happened can't be counted in volume or 1RM estimates.
 */
internal fun buildLogInput(
    exercise: Exercise,
    entry: ExerciseEntryState,
    unit: WeightUnit
): ExerciseLogInput = when (entry.status) {
    ExerciseLogStatus.SKIPPED -> ExerciseLogInput(
        exerciseId = exercise.exerciseID,
        status = entry.status,
        actualSets = null,
        actualReps = null,
        actualWeight = null,
        actualRpe = null
    )

    ExerciseLogStatus.COMPLETED_AS_PLANNED -> ExerciseLogInput(
        exerciseId = exercise.exerciseID,
        status = entry.status,
        actualSets = exercise.sets,
        actualReps = exercise.reps,
        actualWeight = exercise.weight,
        // Main lifts ask how hard it really was, because their 1RM estimates
        // depend on it. Other lifts just keep the planned RPE.
        actualRpe = entry.actualRpe.toFloatOrNull()
            ?.takeIf { CompetitionLift.isMainLift(exercise.exerciseDefinition) }
            ?: exercise.rpe
    )

    ExerciseLogStatus.MODIFIED -> ExerciseLogInput(
        exerciseId = exercise.exerciseID,
        status = entry.status,
        actualSets = entry.actualSets.toIntOrNull() ?: exercise.sets,
        actualReps = entry.actualReps.toIntOrNull() ?: exercise.reps,
        actualWeight = entry.loggedWeightKg?.takeIf { unit.format(it) == entry.actualWeight }
            ?: unit.parseToKg(entry.actualWeight)
            ?: exercise.weight,
        actualRpe = entry.actualRpe.toFloatOrNull() ?: exercise.rpe
    )
}

/**
 * Today's Workout completion flow: for each planned exercise the user marks
 * it As Planned / Modified / Skipped. Modified reveals editable actual
 * sets/reps/weight/RPE (exercise-level, no per-set logging per the requirements).
 * "Complete Workout" builds one ExerciseLogInput per exercise and hands the
 * whole list back to the caller to persist.
 */
@Composable
fun CurrentWorkoutScreen(
    workoutName: String,
    exercises: List<Exercise>,
    exerciseDefinitions: List<ExerciseDefinition>,
    existingLog: TrainingViewModel.LoggedWorkout?,
    onBackClick: () -> Unit,
    onCompleteWorkout: (
        logs: List<ExerciseLogInput>,
        overallStatus: ExerciseLogStatus,
        completedAt: Long
    ) -> Unit
) {
    val gradient = Brush.verticalGradient(
        colors = listOf(BackgroundGray, PrimaryRed)
    )

    val unit = LocalWeightUnit.current
    val existingPostWorkout = existingLog?.postWorkout

    // Starts in summary mode when a log already exists; "Edit Log" switches
    // to the entry form. Re-keyed on the workout's log so re-entering an
    // already-logged workout shows the summary again by default.
    var isEditing by remember(existingPostWorkout == null) { mutableStateOf(existingPostWorkout == null) }
    val entryStates = remember { mutableStateMapOf<String, ExerciseEntryState>() }
    // When the workout was done: today for a new log, or the date already saved.
    var completedAt by remember(existingPostWorkout?.postWorkoutId) {
        mutableStateOf(existingPostWorkout?.completedTimeStamp ?: System.currentTimeMillis())
    }
    // Used only when the workout has no exercises to log individually —
    // otherwise there'd be nothing to pick from and "Complete Workout" would
    // silently default to As Planned (what it did before this was added).
    var workoutLevelStatus by remember { mutableStateOf(ExerciseLogStatus.COMPLETED_AS_PLANNED) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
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
                text = workoutName,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (existingLog != null && !isEditing) {
            CompletedBanner(
                postWorkout = existingLog.postWorkout,
                onEditClick = {
                    // Start from what was logged; otherwise saving would reset
                    // every untouched exercise to As Planned.
                    existingLog.exerciseLogs.forEach { log ->
                        exercises.firstOrNull { it.exerciseID == log.exerciseId }?.let { planned ->
                            entryStates[log.exerciseId] = log.toEntryState(planned, unit)
                        }
                    }
                    workoutLevelStatus =
                        if (existingLog.postWorkout.completedAsPlanned) ExerciseLogStatus.COMPLETED_AS_PLANNED
                        else ExerciseLogStatus.MODIFIED
                    isEditing = true
                }
            )
            return@Column
        }

        if (existingPostWorkout != null) {
            Text(
                text = "Editing existing log — completing again replaces it",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        WorkoutDateField(time = completedAt, onTimeChange = { completedAt = it })

        Spacer(modifier = Modifier.height(12.dp))

        exercises.forEach { exercise ->
            val exerciseName = exerciseDefinitions
                .firstOrNull { it.exerciseDefinitionID == exercise.exerciseDefinition }
                ?.name ?: "Unknown Exercise"

            val entry = entryStates[exercise.exerciseID] ?: ExerciseEntryState()

            CurrentWorkoutExerciseCard(
                exerciseName = exerciseName,
                plannedSets = exercise.sets?.toString() ?: "-",
                plannedReps = exercise.reps.toString(),
                plannedWeight = exercise.weight?.let(unit::formatWithLabel) ?: "-",
                plannedRpe = exercise.rpe?.let(::formatRpe) ?: "-",
                asksForRpe = CompetitionLift.isMainLift(exercise.exerciseDefinition),
                entry = entry,
                onEntryChange = { updated -> entryStates[exercise.exerciseID] = updated }
            )

            Spacer(modifier = Modifier.height(10.dp))
        }

        if (exercises.isEmpty()) {
            Text(
                text = "No exercises added to this workout. Mark how it went overall:",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip(
                    label = "As Planned",
                    selected = workoutLevelStatus == ExerciseLogStatus.COMPLETED_AS_PLANNED,
                    onClick = { workoutLevelStatus = ExerciseLogStatus.COMPLETED_AS_PLANNED },
                    modifier = Modifier.weight(1f)
                )
                StatusChip(
                    label = "Modified",
                    selected = workoutLevelStatus == ExerciseLogStatus.MODIFIED,
                    onClick = { workoutLevelStatus = ExerciseLogStatus.MODIFIED },
                    modifier = Modifier.weight(1f)
                )
                StatusChip(
                    label = "Skipped",
                    selected = workoutLevelStatus == ExerciseLogStatus.SKIPPED,
                    onClick = { workoutLevelStatus = ExerciseLogStatus.SKIPPED },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                val logs = exercises.map { exercise ->
                    val entry = entryStates[exercise.exerciseID] ?: ExerciseEntryState()
                    buildLogInput(exercise, entry, unit)
                }
                val overallStatus = when {
                    exercises.isEmpty() -> workoutLevelStatus
                    logs.all { it.status == ExerciseLogStatus.COMPLETED_AS_PLANNED } -> ExerciseLogStatus.COMPLETED_AS_PLANNED
                    else -> ExerciseLogStatus.MODIFIED
                }
                onCompleteWorkout(logs, overallStatus, completedAt)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryRed,
                contentColor = Color.White
            )
        ) {
            Text("Complete Workout")
        }
    }
}

@Composable
private fun CompletedBanner(
    postWorkout: PostWorkout,
    onEditClick: () -> Unit
) {
    val accentColor = if (postWorkout.completedAsPlanned) Color(0xFF4CAF50) else Color(0xFFFFA726)
    val label = if (postWorkout.completedAsPlanned) "Completed as Planned" else "Completed (Modified)"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151515).copy(alpha = 0.95f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = fullDate(postWorkout.completedTimeStamp),
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = onEditClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Edit Log")
            }
        }
    }
}

@Composable
private fun CurrentWorkoutExerciseCard(
    exerciseName: String,
    plannedSets: String,
    plannedReps: String,
    plannedWeight: String,
    plannedRpe: String,
    asksForRpe: Boolean,
    entry: ExerciseEntryState,
    onEntryChange: (ExerciseEntryState) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151515).copy(alpha = 0.95f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = exerciseName,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Planned: $plannedSets sets x $plannedReps reps  •  $plannedWeight  •  RPE $plannedRpe",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip(
                    label = "As Planned",
                    selected = entry.status == ExerciseLogStatus.COMPLETED_AS_PLANNED,
                    onClick = { onEntryChange(entry.copy(status = ExerciseLogStatus.COMPLETED_AS_PLANNED)) },
                    modifier = Modifier.weight(1f)
                )
                StatusChip(
                    label = "Modified",
                    selected = entry.status == ExerciseLogStatus.MODIFIED,
                    onClick = { onEntryChange(entry.copy(status = ExerciseLogStatus.MODIFIED)) },
                    modifier = Modifier.weight(1f)
                )
                StatusChip(
                    label = "Skipped",
                    selected = entry.status == ExerciseLogStatus.SKIPPED,
                    onClick = { onEntryChange(entry.copy(status = ExerciseLogStatus.SKIPPED)) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (entry.status == ExerciseLogStatus.COMPLETED_AS_PLANNED && asksForRpe) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "How hard was it? (RPE)",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                RpeChips(
                    selected = entry.actualRpe.toFloatOrNull() ?: plannedRpe.toFloatOrNull(),
                    onSelect = { onEntryChange(entry.copy(actualRpe = formatRpe(it))) }
                )
            }

            if (entry.status == ExerciseLogStatus.MODIFIED) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = entry.actualSets,
                        onValueChange = { input ->
                            onEntryChange(entry.copy(actualSets = input.filter(Char::isDigit)))
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Sets") },
                        placeholder = { Text(plannedSets) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = entry.actualReps,
                        onValueChange = { onEntryChange(entry.copy(actualReps = it)) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Reps") },
                        placeholder = { Text(plannedReps) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Two rows of two: four fields across are too narrow on a phone.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = entry.actualWeight,
                        onValueChange = { onEntryChange(entry.copy(actualWeight = it)) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Weight") },
                        placeholder = { Text(plannedWeight) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = entry.actualRpe,
                        onValueChange = { onEntryChange(entry.copy(actualRpe = it)) },
                        modifier = Modifier.weight(1f),
                        label = { Text("RPE") },
                        placeholder = { Text(plannedRpe) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PrimaryRed else Color.White.copy(alpha = 0.10f)
    ) {
        Text(
            text = label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
