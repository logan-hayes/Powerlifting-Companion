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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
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
    isEditingExercise: Boolean,
    onBackClick: () -> Unit,
    onExerciseSelected: (String) -> Unit,
    onSetsChange: (Int?) -> Unit,
    onRepsChange: (Int?) -> Unit,
    onWeightChange: (Float?) -> Unit,
    onRpeChange: (Float?) -> Unit,
    onNotesChange: (String) -> Unit,
    onStartAddExercise: () -> Unit,
    onCancelAddExercise: () -> Unit,
    onSaveExercise: () -> Unit,
    onEditExercise: (Exercise) -> Unit,
    onMoveExercise: (exercise: Exercise, up: Boolean) -> Unit,
    onDuplicateExercise: (Exercise) -> Unit,
    onDeleteExercise: (Exercise) -> Unit
) {
    val unit = LocalWeightUnit.current
    var lastMovedId by remember { mutableStateOf<String?>(null) }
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

        // The menu column is 48.dp wide; the header gets a matching spacer so
        // the columns stay lined up.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) { BlockTableHeader(showNotes = false) }
            Spacer(modifier = Modifier.width(48.dp))
        }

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

            // The moved exercise stays tinted so it's easy to follow while
            // tapping an arrow several times.
            Column(
                modifier = Modifier.background(
                    if (exercise.exerciseID == lastMovedId) Color.White.copy(alpha = 0.12f)
                    else Color.Transparent
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        BlockTableRow(
                            exercise = name,
                            sets = exercise.sets?.toString() ?: "",
                            reps = exercise.reps.toString(),
                            weight = exercise.weight?.let(unit::format) ?: "",
                            rpe = exercise.rpe?.toString() ?: "",
                            notes = null
                        )
                    }
                    ExerciseMenu(
                        exerciseName = name,
                        onEdit = { onEditExercise(exercise) },
                        onDuplicate = { onDuplicateExercise(exercise) },
                        onDelete = { exerciseToDelete = exercise }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = exercise.notes.orEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    MoveButton(
                        icon = Icons.Default.KeyboardArrowUp,
                        description = "Move $name up",
                        enabled = index > 0,
                        onClick = {
                            lastMovedId = exercise.exerciseID
                            onMoveExercise(exercise, true)
                        }
                    )
                    MoveButton(
                        icon = Icons.Default.KeyboardArrowDown,
                        description = "Move $name down",
                        enabled = index < exercises.lastIndex,
                        onClick = {
                            lastMovedId = exercise.exerciseID
                            onMoveExercise(exercise, false)
                        }
                    )
                }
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
                    text = if (isEditingExercise) "Edit Exercise" else "Add Exercise to $workoutName",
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
                    onClick = onSaveExercise,
                    enabled = selectedExerciseId != null && (sets ?: 0) > 0 && (reps ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryRed,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isEditingExercise) "Save Changes" else "Save Exercise")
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
private fun MoveButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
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

@Composable
private fun ExerciseMenu(
    exerciseName: String,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(text: String, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(text) },
            onClick = {
                expanded = false
                onClick()
            }
        )
    }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "$exerciseName options",
                tint = Color.White
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            Item("Edit Exercise", onClick = onEdit)
            Item("Duplicate Exercise", onClick = onDuplicate)
            Item("Delete Exercise", onClick = onDelete)
        }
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
