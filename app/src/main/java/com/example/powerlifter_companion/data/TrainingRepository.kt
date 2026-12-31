package com.example.powerlifter_companion.data

import androidx.room.withTransaction
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseLog
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.entities.PostWorkout
import com.example.powerlifter_companion.entities.TrainingBlocks
import com.example.powerlifter_companion.entities.TrainingWeek
import com.example.powerlifter_companion.entities.Workout

// Input shape for completing a workout: one entry per exercise, carrying
// what the user actually did (or that they skipped it). Kept in the data
// layer so both the ViewModel and Repository share the same type.
data class ExerciseLogInput(
    val exerciseId: Int,
    val status: ExerciseLogStatus,
    val actualSets: Int?,
    val actualReps: Int?,
    val actualWeight: Float?, // kilograms
    val actualRpe: Float?
)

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

    // Block specific
    fun getAllTrainingBlocks() =
        trainingBlocksDao.getAllTrainingBlocks()

    fun getAllBlocks() =
        trainingBlocksDao.getAllBlocks()

    fun getBlockById(trainingBlockId: Long) =
        trainingBlocksDao.getTrainingBlock(trainingBlockId)

    suspend fun updateTrainingBlock(trainingBlock: TrainingBlocks) =
        trainingBlocksDao.updateTrainingBlock(trainingBlock)

    suspend fun deleteTrainingBlock(trainingBlock: TrainingBlocks) =
        trainingBlocksDao.deleteTrainingBlock(trainingBlock)

    // Creates new trainingBlock and associated Weeks
    suspend fun createTrainingBlock(trainingBlock: TrainingBlocks) {
        val blockId = trainingBlocksDao.insertTrainingBlock(trainingBlock)

        for (weekNumber in 1..trainingBlock.weekLength) {
            trainingWeekDao.insertTrainingWeek(
                TrainingWeek(
                    blockId = blockId,
                    weekNumber = weekNumber
                )
            )
        }
    }

    // Week specific
    fun getWeeksInBlock(blockId: Long) =
        trainingWeekDao.getAllTrainingWeeksInBlock(blockId)

    suspend fun getWeekById(trainingWeekId: Long) =
        trainingWeekDao.getTrainingWeek(trainingWeekId)

    suspend fun updateTrainingWeek(trainingWeek: TrainingWeek) =
        trainingWeekDao.updateTrainingWeek(trainingWeek)

    suspend fun deleteTrainingWeek(trainingWeek: TrainingWeek) =
        trainingWeekDao.deleteTrainingWeek(trainingWeek)

    // Workout specific
    fun getWorkoutsInWeek(trainingWeekId: Long) =
        workoutDao.getAllWorkoutsInTrainingWeek(trainingWeekId)

    fun getWorkoutById(workoutId: Long) =
        workoutDao.getWorkoutById(workoutId)

    suspend fun updateWorkout(workout: Workout) =
        workoutDao.updateWorkout(workout)

    suspend fun deleteWorkout(workout: Workout) =
        workoutDao.deleteWorkout(workout)

    suspend fun createWorkoutInWeek(workout: Workout) =
        workoutDao.insertWorkout(workout)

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
    suspend fun copyWeek(sourceWeekId: Long, targetWeekId: Long) = db.withTransaction {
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
    private suspend fun appendCopies(workouts: List<Workout>, targetWeekId: Long) {
        val lastDay = workoutDao.getWorkoutsInWeekOnce(targetWeekId)
            .maxOfOrNull { it.dayNumber } ?: 0

        workouts.forEachIndexed { index, workout ->
            val newWorkoutId = workoutDao.insertWorkout(
                workout.copy(
                    workoutId = 0L,
                    trainingWeekId = targetWeekId,
                    dayNumber = lastDay + index + 1
                )
            )
            exerciseDao.getExercisesInWorkoutOnce(workout.workoutId).forEach { exercise ->
                exerciseDao.insertExercise(exercise.copy(exerciseID = 0, workoutId = newWorkoutId))
            }
        }
    }

    // Exercise Specific
    suspend fun addExerciseToWorkout(exercise: Exercise) =
        exerciseDao.insertExercise(exercise)

    fun getExercisesInWorkout(workoutId: Long) =
        exerciseDao.getAllExercisesInWorkout(workoutId)

    fun getExerciseById(exerciseId: Long) =
        exerciseDao.getExerciseById(exerciseId)

    suspend fun updateExercise(exercise: Exercise) =
        exerciseDao.updateExercise(exercise)

    suspend fun deleteExercise(exercise: Exercise) =
        exerciseDao.deleteExercise(exercise)

    fun getAllExerciseDefinitions() =
        exerciseDefinitionDao.getAllExerciseDefinitions()

    // Block overview (continuous-scroll redesign): block-scoped reads so the
    // ViewModel can build one nested Week -> Workout -> Exercise structure
    // instead of requiring a week/workout to be selected first.
    fun getWorkoutsInBlock(blockId: Long) =
        workoutDao.getAllWorkoutsInBlock(blockId)

    fun getExercisesInBlock(blockId: Long) =
        exerciseDao.getAllExercisesInBlock(blockId)

    // Today's Workout completion flow: records one PostWorkout (workout-level
    // summary) plus one ExerciseLog per exercise (what actually happened).
    fun getExerciseLogs(postWorkoutId: Int) =
        exerciseLogDao.getExerciseLogsForPostWorkout(postWorkoutId)

    fun getPostWorkoutForWorkout(workoutId: Long) =
        postWorkoutDao.getPostWorkoutByWorkoutId(workoutId)

    fun getPostWorkoutsInBlock(blockId: Long) =
        postWorkoutDao.getPostWorkoutsInBlock(blockId)

    suspend fun recordWorkoutCompletion(
        workoutId: Long,
        userId: Long,
        exerciseLogs: List<ExerciseLogInput>,
        overallStatus: ExerciseLogStatus
    ) {
        // Overwrite any previous log for this workout rather than stacking a
        // duplicate PostWorkout row (its ExerciseLog children cascade-delete).
        postWorkoutDao.deletePostWorkoutForWorkout(workoutId)

        // Passed in explicitly rather than derived from exerciseLogs.all { ... },
        // since that was vacuously true for a workout with zero exercises —
        // every empty-exercise completion silently recorded as "as planned."
        val completedAsPlanned = overallStatus == ExerciseLogStatus.COMPLETED_AS_PLANNED

        val postWorkoutId = postWorkoutDao.insertPostWorkout(
            PostWorkout(
                workoutId = workoutId,
                userId = userId,
                completedTimeStamp = System.currentTimeMillis(),
                completedAsPlanned = completedAsPlanned
            )
        )

        exerciseLogDao.insertExerciseLogs(
            exerciseLogs.map { input ->
                ExerciseLog(
                    postWorkoutId = postWorkoutId.toInt(),
                    exerciseId = input.exerciseId,
                    status = input.status,
                    actualSets = input.actualSets,
                    actualReps = input.actualReps,
                    actualWeight = input.actualWeight,
                    actualRpe = input.actualRpe
                )
            }
        )
    }
}
