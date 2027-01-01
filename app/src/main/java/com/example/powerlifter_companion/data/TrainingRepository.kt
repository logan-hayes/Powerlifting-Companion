package com.example.powerlifter_companion.data

import androidx.room.withTransaction
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseLog
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.entities.PostWorkout
import com.example.powerlifter_companion.entities.TrainingBlocks
import com.example.powerlifter_companion.entities.TrainingWeek
import com.example.powerlifter_companion.entities.Workout
import com.example.powerlifter_companion.util.LOCAL_USER_ID
import com.example.powerlifter_companion.util.newId

// Input shape for completing a workout: one entry per exercise, carrying
// what the user actually did (or that they skipped it). Kept in the data
// layer so both the ViewModel and Repository share the same type.
data class ExerciseLogInput(
    val exerciseId: String,
    val status: ExerciseLogStatus,
    val actualSets: Int?,
    val actualReps: Int?,
    val actualWeight: Float?, // kilograms
    val actualRpe: Float?
)

/**
 * Blocks, workouts and logs.
 *
 * Two rules keep these tables ready to sync: every change to a row also sets
 * its updatedAt, and rows are marked with deletedAt instead of being removed
 * (a removed row leaves nothing to tell other devices about).
 */
class TrainingRepository(
    private val db: AppDatabase,
    private val trainingBlocksDao: TrainingBlocksDao,
    private val trainingWeekDao: TrainingWeekDao,
    private val workoutDao: WorkoutDao,
    private val exerciseDao: ExerciseDao,
    private val exerciseDefinitionDao: ExerciseDefinitionDao,
    private val postWorkoutDao: PostWorkoutDao,
    private val exerciseLogDao: ExerciseLogDao
) {

    // Single local user until real accounts exist.
    private val userId = LOCAL_USER_ID

    // Block specific
    fun getAllBlocks() =
        trainingBlocksDao.getAllBlocks(userId)

    // Creates new trainingBlock and associated Weeks
    suspend fun createTrainingBlock(name: String, weekLength: Int, startDate: Long) = db.withTransaction {
        val block = TrainingBlocks(
            userId = userId,
            blockName = name,
            startDate = startDate,
            weekLength = weekLength
        )
        trainingBlocksDao.insertTrainingBlock(block)

        for (weekNumber in 1..weekLength) {
            trainingWeekDao.insertTrainingWeek(
                TrainingWeek(
                    blockId = block.blockId,
                    weekNumber = weekNumber
                )
            )
        }
    }

    // Moving the start date moves all of the block's weeks on the graphs.
    suspend fun editTrainingBlock(blockId: String, name: String, startDate: Long) =
        trainingBlocksDao.setNameAndStart(blockId, name, startDate, System.currentTimeMillis())

    // The database only cascades real deletes, so everything inside the block
    // has to be marked here too.
    suspend fun deleteTrainingBlock(blockId: String) = db.withTransaction {
        val now = System.currentTimeMillis()
        exerciseLogDao.markDeletedInBlock(blockId, now)
        postWorkoutDao.markDeletedInBlock(blockId, now)
        exerciseDao.markDeletedInBlock(blockId, now)
        workoutDao.markDeletedInBlock(blockId, now)
        trainingWeekDao.markDeletedInBlock(blockId, now)
        trainingBlocksDao.markDeleted(blockId, now)
    }

    // Week specific
    fun getWeeksInBlock(blockId: String) =
        trainingWeekDao.getAllTrainingWeeksInBlock(blockId)

    // Workout specific
    fun getWorkoutById(workoutId: String) =
        workoutDao.getWorkoutById(workoutId)

    // Adds an empty workout after the last one in the week.
    suspend fun createWorkoutInWeek(trainingWeekId: String, name: String, notes: String) =
        db.withTransaction {
            workoutDao.insertWorkout(
                Workout(
                    trainingWeekId = trainingWeekId,
                    workoutName = name,
                    notes = notes,
                    dayNumber = lastDayNumber(trainingWeekId) + 1
                )
            )
        }

    suspend fun editWorkout(workoutId: String, name: String, notes: String) =
        workoutDao.setNameAndNotes(workoutId, name, notes, System.currentTimeMillis())

    // The database only cascades real deletes, so everything inside the workout
    // has to be marked here too.
    suspend fun deleteWorkout(workout: Workout) = db.withTransaction {
        val now = System.currentTimeMillis()
        exerciseLogDao.markDeletedForWorkout(workout.workoutId, now)
        postWorkoutDao.markDeletedForWorkout(workout.workoutId, now)
        exerciseDao.markDeletedInWorkout(workout.workoutId, now)
        workoutDao.markDeleted(workout.workoutId, now)
    }

    // Copies a workout and all of its exercises into the same week, appended
    // after the last existing workout day.
    suspend fun duplicateWorkout(workout: Workout) = db.withTransaction {
        appendCopies(
            workouts = listOf(workout.copy(workoutName = "${workout.workoutName} (copy)")),
            targetWeekId = workout.trainingWeekId
        )
    }

    // Adds a copy of every workout in one week after whatever the other week
    // already has. Nothing in the target week is changed or removed.
    suspend fun copyWeek(sourceWeekId: String, targetWeekId: String) = db.withTransaction {
        appendCopies(workoutDao.getWorkoutsInWeekOnce(sourceWeekId), targetWeekId)
    }

    // Copies one week into every week of its block that has no workouts yet.
    suspend fun copyWeekToEmptyWeeks(sourceWeek: TrainingWeek) = db.withTransaction {
        val workouts = workoutDao.getWorkoutsInWeekOnce(sourceWeek.trainingWeekId)
        for (week in trainingWeekDao.getWeeksInBlockOnce(sourceWeek.blockId)) {
            if (workoutDao.getWorkoutsInWeekOnce(week.trainingWeekId).isEmpty()) {
                appendCopies(workouts, week.trainingWeekId)
            }
        }
    }

    // Copies the plan only: logs belong to the original workout and stay there.
    // Call inside a transaction so a failure can't leave half a week behind.
    private suspend fun appendCopies(workouts: List<Workout>, targetWeekId: String) {
        val now = System.currentTimeMillis()
        val lastDay = lastDayNumber(targetWeekId)

        workouts.forEachIndexed { index, workout ->
            val newWorkoutId = newId()
            workoutDao.insertWorkout(
                workout.copy(
                    workoutId = newWorkoutId,
                    trainingWeekId = targetWeekId,
                    dayNumber = lastDay + index + 1,
                    updatedAt = now
                )
            )
            exerciseDao.getExercisesInWorkoutOnce(workout.workoutId).forEach { exercise ->
                exerciseDao.insertExercise(
                    exercise.copy(exerciseID = newId(), workoutId = newWorkoutId, updatedAt = now)
                )
            }
        }
    }

    private suspend fun lastDayNumber(trainingWeekId: String): Int =
        workoutDao.getWorkoutsInWeekOnce(trainingWeekId).maxOfOrNull { it.dayNumber } ?: 0

    // Exercise Specific

    // Adds the exercise at the bottom of its workout; [Exercise.position] is set here.
    suspend fun addExerciseToWorkout(exercise: Exercise) = db.withTransaction {
        val lastPosition = exerciseDao.getExercisesInWorkoutOnce(exercise.workoutId)
            .maxOfOrNull { it.position } ?: 0
        exerciseDao.insertExercise(exercise.copy(position = lastPosition + 1))
    }

    // Changes the plan only. Anything already logged for it keeps its numbers.
    suspend fun updateExercise(exercise: Exercise) =
        exerciseDao.updateExercise(exercise.copy(updatedAt = System.currentTimeMillis()))

    fun getExercisesInWorkout(workoutId: String) =
        exerciseDao.getAllExercisesInWorkout(workoutId)

    suspend fun deleteExercise(exercise: Exercise) = db.withTransaction {
        val now = System.currentTimeMillis()
        exerciseLogDao.markDeletedForExercise(exercise.exerciseID, now)
        exerciseDao.markDeleted(exercise.exerciseID, now)
    }

    // Swaps an exercise with the one above or below it. Does nothing at the ends.
    suspend fun moveExercise(exercise: Exercise, up: Boolean) = db.withTransaction {
        val order = exerciseDao.getExercisesInWorkoutOnce(exercise.workoutId).toMutableList()
        val from = order.indexOfFirst { it.exerciseID == exercise.exerciseID }
        val to = if (up) from - 1 else from + 1
        if (from != -1 && to in order.indices) {
            order.add(to, order.removeAt(from))
            saveOrder(order)
        }
    }

    // Puts a copy directly below the original.
    suspend fun duplicateExercise(exercise: Exercise) = db.withTransaction {
        val order = exerciseDao.getExercisesInWorkoutOnce(exercise.workoutId).toMutableList()
        val index = order.indexOfFirst { it.exerciseID == exercise.exerciseID }
        if (index != -1) {
            val copy = order[index].copy(
                exerciseID = newId(),
                updatedAt = System.currentTimeMillis()
            )
            exerciseDao.insertExercise(copy)
            order.add(index + 1, copy)
            saveOrder(order)
        }
    }

    // Numbers the list 1, 2, 3..., writing only the rows whose position changed.
    private suspend fun saveOrder(exercises: List<Exercise>) {
        val now = System.currentTimeMillis()
        exercises.forEachIndexed { index, exercise ->
            if (exercise.position != index + 1) {
                exerciseDao.setPosition(exercise.exerciseID, index + 1, now)
            }
        }
    }

    fun getAllExerciseDefinitions() =
        exerciseDefinitionDao.getAllExerciseDefinitions()

    // Block overview (continuous-scroll redesign): block-scoped reads so the
    // ViewModel can build one nested Week -> Workout -> Exercise structure
    // instead of requiring a week/workout to be selected first.
    fun getWorkoutsInBlock(blockId: String) =
        workoutDao.getAllWorkoutsInBlock(blockId)

    fun getExercisesInBlock(blockId: String) =
        exerciseDao.getAllExercisesInBlock(blockId)

    // Today's Workout completion flow: records one PostWorkout (workout-level
    // summary) plus one ExerciseLog per exercise (what actually happened).
    fun getExerciseLogs(postWorkoutId: String) =
        exerciseLogDao.getExerciseLogsForPostWorkout(postWorkoutId)

    fun getPostWorkoutForWorkout(workoutId: String) =
        postWorkoutDao.getPostWorkoutByWorkoutId(workoutId)

    fun getPostWorkoutsInBlock(blockId: String) =
        postWorkoutDao.getPostWorkoutsInBlock(blockId)

    // Editing an existing log updates its rows in place, and keeps the date the
    // workout was first completed so trends don't shift when a typo is fixed.
    suspend fun recordWorkoutCompletion(
        workoutId: String,
        exerciseLogs: List<ExerciseLogInput>,
        overallStatus: ExerciseLogStatus
    ) = db.withTransaction {
        val now = System.currentTimeMillis()
        val existing = postWorkoutDao.getPostWorkoutOnce(workoutId)

        // Passed in explicitly rather than derived from exerciseLogs.all { ... },
        // since that was vacuously true for a workout with zero exercises —
        // every empty-exercise completion silently recorded as "as planned."
        val completedAsPlanned = overallStatus == ExerciseLogStatus.COMPLETED_AS_PLANNED

        val postWorkout = existing?.copy(completedAsPlanned = completedAsPlanned, updatedAt = now)
            ?: PostWorkout(
                workoutId = workoutId,
                userId = userId,
                completedTimeStamp = now,
                completedAsPlanned = completedAsPlanned,
                updatedAt = now
            )
        postWorkoutDao.savePostWorkout(postWorkout)

        val existingLogIds = exerciseLogDao.getExerciseLogsOnce(postWorkout.postWorkoutId)
            .associate { it.exerciseId to it.exerciseLogId }
        exerciseLogDao.saveExerciseLogs(
            exerciseLogs.map { input ->
                ExerciseLog(
                    exerciseLogId = existingLogIds[input.exerciseId] ?: newId(),
                    postWorkoutId = postWorkout.postWorkoutId,
                    exerciseId = input.exerciseId,
                    status = input.status,
                    actualSets = input.actualSets,
                    actualReps = input.actualReps,
                    actualWeight = input.actualWeight,
                    actualRpe = input.actualRpe,
                    updatedAt = now
                )
            }
        )
    }
}
