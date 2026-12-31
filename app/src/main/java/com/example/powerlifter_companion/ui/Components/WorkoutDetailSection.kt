package com.example.powerlifter_companion.ui.Components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseCategory
import com.example.powerlifter_companion.entities.ExerciseDefinition
import com.example.powerlifter_companion.entities.MuscleGroup
import com.example.powerlifter_companion.ui.BlockTableHeader
import com.example.powerlifter_companion.ui.BlockTableRow
import com.example.powerlifter_companion.ui.Components.ExerciseDropdownSelector
import com.example.powerlifter_companion.ui.theme.PrimaryRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailSection(
    workoutName: String,
    exercises: List<Exercise>,
    exerciseDefinitions: List<ExerciseDefinition>,
    selectedExerciseId: String?,
    sets: Int?,
    reps: Int?,
    weight: Float?, // kilograms
    rpe: Float?,
    notes: String,
    isAddingExercise: Boolean,
    onBackClick: () -> Unit,
    onExerciseSelected: (String) -> Unit,
    onSetsChange: (Int?) -> Unit,
    onRepsChange: (Int?) -> Unit,
    onWeightChange: (Float?) -> Unit,
    onRpeChange: (Float?) -> Unit,
    onNotesChange: (String) -> Unit,
    onStartAddExercise: () -> Unit,
    onCancelAddExercise: () -> Unit,
    onAddExercise: () -> Unit,
    onMoveExercise: (exercise: Exercise, up: Boolean) -> Unit,
    onDuplicateExercise: (Exercise) -> Unit,
    onDeleteExercise: (Exercise) -> Unit
) {
    val unit = LocalWeightUnit.current
    var exerciseToDelete by remember { mutableStateOf<Exercise?>(null) }
    var selectedCategories by remember { mutableStateOf(setOf<ExerciseCategory>()) }
    var selectedMuscleGroups by remember { mutableStateOf(setOf<MuscleGroup>()) }

    val fieldColors = darkFieldColors()

    // Scrolls (so long workouts are reachable) and has side padding (the
    // parent adds none on this screen).
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = workoutName,
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Edit workout",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Outlined (not red) so it stands out from the red gradient.
        OutlinedButton(
            onClick = onStartAddExercise,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) {
            Text("+ Add Exercise")
        }

        Spacer(modifier = Modifier.height(16.dp))

        BlockTableHeader()

        Spacer(modifier = Modifier.height(8.dp))

        if (exercises.isEmpty()) {
            Text(
                text = "No exercises yet. Tap + Add Exercise.",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        exercises.forEachIndexed { index, exercise ->
            val name = exerciseDefinitions
                .firstOrNull { it.exerciseDefinitionID == exercise.exerciseDefinition }
                ?.name ?: "Unknown"

            BlockTableRow(
                exercise = name,
                sets = exercise.sets?.toString() ?: "",
                reps = exercise.reps.toString(),
                weight = exercise.weight?.let(unit::format) ?: "",
                rpe = exercise.rpe?.toString() ?: "",
                notes = exercise.notes ?: ""
            )
            // On their own line: four buttons beside the row would squash the table.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ExerciseAction(
                    icon = Icons.Default.KeyboardArrowUp,
                    description = "Move $name up",
                    enabled = index > 0,
                    onClick = { onMoveExercise(exercise, true) }
                )
                ExerciseAction(
                    icon = Icons.Default.KeyboardArrowDown,
                    description = "Move $name down",
                    enabled = index < exercises.lastIndex,
                    onClick = { onMoveExercise(exercise, false) }
                )
                ExerciseAction(
                    icon = Icons.Default.ContentCopy,
                    description = "Duplicate $name",
                    onClick = { onDuplicateExercise(exercise) }
                )
                ExerciseAction(
                    icon = Icons.Default.Delete,
                    description = "Delete $name",
                    onClick = { exerciseToDelete = exercise }
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (isAddingExercise) {
        ModalBottomSheet(
            onDismissRequest = onCancelAddExercise,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF1E1E1E)
        ) {
            // navigationBarsPadding + imePadding sit outside the scroll area so
            // the keyboard shrinks the visible form instead of covering it.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Add Exercise to $workoutName",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                ExerciseDropdownSelector(
                    exerciseDefinitions = exerciseDefinitions,
                    selectedExerciseId = selectedExerciseId,
                    selectedCategories = selectedCategories,
                    selectedMuscleGroups = selectedMuscleGroups,
                    onCategoriesChange = { selectedCategories = it },
                    onMuscleGroupsChange = { selectedMuscleGroups = it },
                    onExerciseSelected = onExerciseSelected
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Tap + / - or type; the typed field accepts digits only, so
                // negative or garbage values can't be entered.
                NumberStepper(
                    label = "Sets",
                    value = sets,
                    onValueChange = onSetsChange,
                    step = 1,
                    min = 1,
                    startValue = 3,
                    fieldColors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                NumberStepper(
                    label = "Reps",
                    value = reps,
                    onValueChange = onRepsChange,
                    step = 1,
                    min = 1,
                    startValue = 5,
                    fieldColors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                WeightStepper(
                    label = "Weight",
                    valueKg = weight,
                    onValueChange = onWeightChange,
                    startLb = 45f,
                    startKg = 20f,
                    fieldColors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                // RPE is picked from chips: a typed Float field re-formatted every
                // keystroke ("8" became "8.0"), so values like 7.5 or 10 could
                // not be entered. Tap a selected chip again to clear it.
                Text(
                    text = "RPE",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(6f, 6.5f, 7f, 7.5f, 8f, 8.5f, 9f, 9.5f, 10f).forEach { value ->
                        FilterChip(
                            selected = rpe == value,
                            onClick = { onRpeChange(if (rpe == value) null else value) },
                            label = {
                                Text(
                                    if (value % 1f == 0f) value.toInt().toString()
                                    else value.toString()
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = Color.White,
                                selectedContainerColor = PrimaryRed,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notes") },
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onAddExercise,
                    enabled = selectedExerciseId != null && (sets ?: 0) > 0 && (reps ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Exercise")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onCancelAddExercise,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.DarkGray,
                        contentColor = Color.White
                    )
                ) {
                    Text("Cancel")
                }
            }
        }
    }

    exerciseToDelete?.let { exercise ->
        val exerciseName = exerciseDefinitions
            .firstOrNull { it.exerciseDefinitionID == exercise.exerciseDefinition }
            ?.name ?: "this exercise"

        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = { Text("Delete Exercise?") },
            text = { Text("Remove $exerciseName from $workoutName?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExercise(exercise)
                        exerciseToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(onClick = { exerciseToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ExerciseAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.3f)
        )
    ) {
        Icon(imageVector = icon, contentDescription = description)
    }
}

/**
 * "-" / typed value / "+" control. Pressing "+" on an empty field starts at
 * [startValue]; "-" never goes below [min].
 */
@Composable
internal fun NumberStepper(
    label: String,
    value: Int?,
    onValueChange: (Int?) -> Unit,
    step: Int,
    min: Int,
    startValue: Int,
    fieldColors: TextFieldColors
) {
    Column {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = {
                    onValueChange(if (value == null) null else (value - step).coerceAtLeast(min))
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.DarkGray,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }

            OutlinedTextField(
                value = value?.toString() ?: "",
                onValueChange = { onValueChange(it.filter(Char::isDigit).toIntOrNull()) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors
            )

            FilledIconButton(
                onClick = { onValueChange(if (value == null) startValue else value + step) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.DarkGray,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}
