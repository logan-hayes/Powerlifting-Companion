package com.example.powerlifter_companion.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseDefinition
import com.example.powerlifter_companion.entities.TrainingWeek
import com.example.powerlifter_companion.entities.Workout
import com.example.powerlifter_companion.ui.Components.EditNameDialog
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch

/**
 * Continuous-scroll block overview: replaces the block -> week -> workout
 * drill-down with one scrolling view of every week/workout in the block,
 * plus a week-chip strip that jumps the scroll position to a given week.
 */
@Composable
fun BlockOverviewScreen(
    blockName: String,
    overview: List<TrainingViewModel.WeekWithWorkouts>,
    exerciseDefinitions: List<ExerciseDefinition>,
    onBackClick: () -> Unit,
    onStartWorkout: (Workout) -> Unit,
    onEditWorkout: (Workout) -> Unit,
    onEditWorkoutDetails: (workout: Workout, name: String, notes: String) -> Unit,
    onDuplicateWorkout: (Workout) -> Unit,
    onCopyWeek: (source: TrainingWeek, target: TrainingWeek) -> Unit,
    onCopyWeekToEmptyWeeks: (source: TrainingWeek) -> Unit,
    onAddWorkoutClick: (weekId: String) -> Unit,
    onDeleteWorkout: (Workout) -> Unit
) {
    val gradient = Brush.verticalGradient(colors = listOf(BackgroundGray, PrimaryRed))
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = blockName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        if (overview.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.18f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                overview.forEachIndexed { index, weekWithWorkouts ->
                    WeekChip(
                        label = "Week ${weekWithWorkouts.week.weekNumber}",
                        onClick = {
                            scope.launch { listState.animateScrollToItem(index) }
                        }
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(overview, key = { it.week.trainingWeekId }) { weekWithWorkouts ->
                WeekSection(
                    weekWithWorkouts = weekWithWorkouts,
                    otherWeeks = overview.filter { it.week != weekWithWorkouts.week },
                    exerciseDefinitions = exerciseDefinitions,
                    onCopyTo = { target ->
                        onCopyWeek(weekWithWorkouts.week, target)
                        // Jump to the week that just changed.
                        scope.launch {
                            listState.animateScrollToItem(overview.indexOfFirst { it.week == target })
                        }
                    },
                    onCopyToEmptyWeeks = { onCopyWeekToEmptyWeeks(weekWithWorkouts.week) },
                    onStartWorkout = onStartWorkout,
                    onEditWorkout = onEditWorkout,
                    onEditWorkoutDetails = onEditWorkoutDetails,
                    onDuplicateWorkout = onDuplicateWorkout,
                    onAddWorkoutClick = {
                        onAddWorkoutClick(weekWithWorkouts.week.trainingWeekId)
                    },
                    onDeleteWorkout = onDeleteWorkout
                )
            }
        }
    }
}

@Composable
private fun WeekChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun WeekSection(
    weekWithWorkouts: TrainingViewModel.WeekWithWorkouts,
    otherWeeks: List<TrainingViewModel.WeekWithWorkouts>,
    exerciseDefinitions: List<ExerciseDefinition>,
    onCopyTo: (TrainingWeek) -> Unit,
    onCopyToEmptyWeeks: () -> Unit,
    onStartWorkout: (Workout) -> Unit,
    onEditWorkout: (Workout) -> Unit,
    onEditWorkoutDetails: (workout: Workout, name: String, notes: String) -> Unit,
    onDuplicateWorkout: (Workout) -> Unit,
    onAddWorkoutClick: () -> Unit,
    onDeleteWorkout: (Workout) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Week ${weekWithWorkouts.week.weekNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (weekWithWorkouts.workouts.isNotEmpty() && otherWeeks.isNotEmpty()) {
                CopyWeekMenu(
                    weekNumber = weekWithWorkouts.week.weekNumber,
                    otherWeeks = otherWeeks,
                    onCopyTo = onCopyTo,
                    onCopyToEmptyWeeks = onCopyToEmptyWeeks
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onAddWorkoutClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.10f),
                contentColor = Color.White
            )
        ) {
            Text("+ Add Workout to Week ${weekWithWorkouts.week.weekNumber}")
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (weekWithWorkouts.workouts.isEmpty()) {
            Text(
                text = "No workouts yet",
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            weekWithWorkouts.workouts.forEach { workoutWithExercises ->
                WorkoutTableCard(
                    workoutWithExercises = workoutWithExercises,
                    exerciseDefinitions = exerciseDefinitions,
                    onStartClick = { onStartWorkout(workoutWithExercises.workout) },
                    onEditClick = { onEditWorkout(workoutWithExercises.workout) },
                    onEditDetails = { name, notes ->
                        onEditWorkoutDetails(workoutWithExercises.workout, name, notes)
                    },
                    onDuplicateClick = { onDuplicateWorkout(workoutWithExercises.workout) },
                    onDeleteClick = { onDeleteWorkout(workoutWithExercises.workout) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

/** Three-dot menu on a week heading, with the two dialogs it opens. */
@Composable
private fun CopyWeekMenu(
    weekNumber: Int,
    otherWeeks: List<TrainingViewModel.WeekWithWorkouts>,
    onCopyTo: (TrainingWeek) -> Unit,
    onCopyToEmptyWeeks: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showWeekPicker by remember { mutableStateOf(false) }
    var showFillDialog by remember { mutableStateOf(false) }
    val emptyWeeks = otherWeeks.filter { it.workouts.isEmpty() }

    Box {
        IconButton(onClick = { menuExpanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Week $weekNumber options",
                tint = Color.White
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Copy to another week") },
                onClick = {
                    menuExpanded = false
                    showWeekPicker = true
                }
            )
            DropdownMenuItem(
                text = { Text("Copy to all empty weeks") },
                enabled = emptyWeeks.isNotEmpty(),
                onClick = {
                    menuExpanded = false
                    showFillDialog = true
                }
            )
        }
    }

    if (showWeekPicker) {
        AlertDialog(
            onDismissRequest = { showWeekPicker = false },
            title = { Text("Copy week $weekNumber to") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Copies are added after any workouts already there.")
                    Spacer(modifier = Modifier.height(8.dp))
                    otherWeeks.forEach { other ->
                        TextButton(
                            onClick = {
                                showWeekPicker = false
                                onCopyTo(other.week)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            // The default (primary red) is hard to read on the dark dialog.
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            val count = other.workouts.size
                            Text(
                                text = "Week ${other.week.weekNumber}" + when (count) {
                                    0 -> " (empty)"
                                    1 -> " (1 workout)"
                                    else -> " ($count workouts)"
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showWeekPicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showFillDialog) {
        val weekList = emptyWeeks.joinToString { it.week.weekNumber.toString() }
        AlertDialog(
            onDismissRequest = { showFillDialog = false },
            title = { Text("Copy to all empty weeks?") },
            text = {
                Text(
                    "Week $weekNumber will be copied to " +
                        (if (emptyWeeks.size == 1) "week " else "weeks ") + weekList +
                        ". Weeks that already have workouts won't change."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFillDialog = false
                        onCopyToEmptyWeeks()
                    }
                ) { Text("Copy") }
            },
            dismissButton = {
                Button(
                    onClick = { showFillDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.DarkGray,
                        contentColor = Color.White
                    )
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WorkoutTableCard(
    workoutWithExercises: TrainingViewModel.WorkoutWithExercises,
    exerciseDefinitions: List<ExerciseDefinition>,
    onStartClick: () -> Unit,
    onEditClick: () -> Unit,
    onEditDetails: (name: String, notes: String) -> Unit,
    onDuplicateClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val postWorkout = workoutWithExercises.postWorkout
    // Thin left-border accent, color-coded by completion status instead of
    // full-row tinting: red = not logged yet, green = as planned, amber =
    // logged with a modification or skip somewhere in the workout.
    val accentColor = when {
        postWorkout == null -> PrimaryRed
        postWorkout.completedAsPlanned -> Color(0xFF4CAF50)
        else -> Color(0xFFFFA726)
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(
                    accentColor,
                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                )
        )
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(
                topStart = 0.dp,
                bottomStart = 0.dp,
                topEnd = 18.dp,
                bottomEnd = 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = workoutWithExercises.workout.workoutName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (postWorkout != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = if (postWorkout.completedAsPlanned)
                                    "Completed as planned" else "Completed with changes",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Workout Options"
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Exercises") },
                                onClick = {
                                    menuExpanded = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Name & Notes") },
                                onClick = {
                                    menuExpanded = false
                                    showDetailsDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate Workout") },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicateClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Workout") },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                ExerciseTableHeader()
                workoutWithExercises.exercises.forEach { exercise ->
                    val name = exerciseDefinitions
                        .firstOrNull { it.exerciseDefinitionID == exercise.exerciseDefinition }
                        ?.name ?: "Unknown"
                    ExerciseTableRow(exercise = exercise, exerciseName = name)
                }

                if (workoutWithExercises.exercises.isEmpty()) {
                    Text(
                        text = "No exercises added",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onStartClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (postWorkout == null) PrimaryRed
                        else Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White
                    )
                ) {
                    Text(if (postWorkout == null) "Start Workout" else "View Workout")
                }
            }
        }
    }

    if (showDetailsDialog) {
        EditNameDialog(
            title = "Edit Workout",
            initialName = workoutWithExercises.workout.workoutName,
            initialNotes = workoutWithExercises.workout.notes,
            onDismiss = { showDetailsDialog = false },
            onSave = onEditDetails
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Workout?") },
            text = { Text("Are you sure you want to delete ${workoutWithExercises.workout.workoutName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteClick()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryRed,
                        contentColor = Color.White
                    )
                ) { Text("Delete") }
            },
            dismissButton = {
                Button(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ExerciseTableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        TableHeaderCell("Exercise", weight = 2f, align = TextAlign.Start)
        TableHeaderCell("Sets", weight = 1f, align = TextAlign.End)
        TableHeaderCell("Reps", weight = 1f, align = TextAlign.End)
        TableHeaderCell("Wt", weight = 1f, align = TextAlign.End)
        TableHeaderCell("RPE", weight = 1f, align = TextAlign.End)
    }
}

@Composable
private fun RowScope.TableHeaderCell(text: String, weight: Float, align: TextAlign) {
    Text(
        text = text,
        modifier = Modifier.weight(weight),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = align,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    )
}

@Composable
private fun ExerciseTableRow(exercise: Exercise, exerciseName: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        TableCellText(exerciseName, weight = 2f, align = TextAlign.Start)
        TableCellText(exercise.sets?.toString() ?: "-", weight = 1f, align = TextAlign.End)
        TableCellText(exercise.reps.toString(), weight = 1f, align = TextAlign.End)
        TableCellText(
            exercise.weight?.let(LocalWeightUnit.current::format)
                ?: exercise.maxPercentage?.let { "${it.toInt()}%" }
                ?: "-",
            weight = 1f,
            align = TextAlign.End
        )
        TableCellText(exercise.rpe?.toString() ?: "-", weight = 1f, align = TextAlign.End)
    }
}

@Composable
private fun RowScope.TableCellText(text: String, weight: Float, align: TextAlign) {
    Text(
        text = text,
        modifier = Modifier.weight(weight),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = align,
        color = MaterialTheme.colorScheme.onSurface
    )
}
