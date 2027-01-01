package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Query
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.entities.MuscleGroup
import kotlinx.coroutines.flow.Flow

/**
 * One exercise as it was really done. Weight is kilograms.
 *
 * [weekOf] places it in time by its week in the block, not by when it was typed
 * in, so workouts logged late or all at once still land in the right week.
 */
data class LoggedSet(
    val definitionId: String,
    val blockName: String,
    val weekNumber: Int,
    val weekOf: Long,
    val reps: Int,
    val weightKg: Float,
    val rpe: Float
)

/** One exercise as it was really done. Weight (kilograms) and RPE are null if not entered. */
data class LoggedWork(
    val definitionId: String,
    val muscleGroup: MuscleGroup?,
    val blockName: String,
    val weekNumber: Int,
    val weekOf: Long,
    val sets: Int,
    val reps: Int,
    val weightKg: Float?,
    val rpe: Float?
)

/** How many of a block week's workouts have been logged. */
data class WeekProgress(
    val weekOf: Long,
    val planned: Int,
    val logged: Int
)

/**
 * One planned exercise and what came of it. A workout without exercises still has
 * one row, with a null [exerciseId]. [status] is null until it's logged.
 */
data class PlannedExercise(
    val blockId: String,
    val blockName: String,
    val weekNumber: Int,
    val weekOf: Long,
    val workoutId: String,
    val isLogged: Boolean,
    val completedAsPlanned: Boolean?,
    val exerciseId: String?,
    val plannedSets: Int?,
    val plannedReps: Int?,
    val plannedWeight: Float?,
    val status: ExerciseLogStatus?,
    val actualSets: Int?,
    val actualReps: Int?,
    val actualWeight: Float?
)

/** Read-only queries behind the Performance tab. */
@Dao
interface AnalyticsDao {

    // 604800000 is one week in milliseconds.
    // Skipped exercises have no numbers, so the null checks leave them out too.
    @Query(
        """
        SELECT exercise.exercise_definition AS definitionId,
            training_block.blockName AS blockName,
            training_week.week_number AS weekNumber,
            training_block.start_date + (training_week.week_number - 1) * 604800000 AS weekOf,
            exercise_log.actualReps AS reps,
            exercise_log.actualWeight AS weightKg,
            exercise_log.actualRpe AS rpe
        FROM exercise_log
        INNER JOIN post_workout ON exercise_log.post_workout_id = post_workout.post_workout_id
        INNER JOIN exercise ON exercise_log.exercise_id = exercise.exerciseID
        INNER JOIN workout ON post_workout.workout_id = workout.workout_id
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        INNER JOIN training_block ON training_week.block_id = training_block.block_id
        WHERE post_workout.user_id = :userId
            AND exercise.exercise_definition IN (:definitionIds)
            AND exercise_log.deleted_at IS NULL
            AND post_workout.deleted_at IS NULL
            AND exercise_log.actualReps IS NOT NULL
            AND exercise_log.actualWeight IS NOT NULL
            AND exercise_log.actualRpe IS NOT NULL
        """
    )
    fun getLoggedSets(userId: String, definitionIds: List<String>): Flow<List<LoggedSet>>

    // Every exercise, not just the main lifts, and no RPE needed.
    @Query(
        """
        SELECT exercise.exercise_definition AS definitionId,
            exercise_definition.muscleGroup AS muscleGroup,
            training_block.blockName AS blockName,
            training_week.week_number AS weekNumber,
            training_block.start_date + (training_week.week_number - 1) * 604800000 AS weekOf,
            exercise_log.actualSets AS sets,
            exercise_log.actualReps AS reps,
            exercise_log.actualWeight AS weightKg,
            exercise_log.actualRpe AS rpe
        FROM exercise_log
        INNER JOIN post_workout ON exercise_log.post_workout_id = post_workout.post_workout_id
        INNER JOIN exercise ON exercise_log.exercise_id = exercise.exerciseID
        LEFT JOIN exercise_definition
            ON exercise.exercise_definition = exercise_definition.exerciseDefinitionID
        INNER JOIN workout ON post_workout.workout_id = workout.workout_id
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        INNER JOIN training_block ON training_week.block_id = training_block.block_id
        WHERE post_workout.user_id = :userId
            AND exercise_log.deleted_at IS NULL
            AND post_workout.deleted_at IS NULL
            AND exercise_log.actualSets IS NOT NULL
            AND exercise_log.actualReps IS NOT NULL
        """
    )
    fun getLoggedWork(userId: String): Flow<List<LoggedWork>>

    @Query(
        """
        SELECT training_block.start_date + (training_week.week_number - 1) * 604800000 AS weekOf,
            COUNT(workout.workout_id) AS planned,
            COUNT(post_workout.post_workout_id) AS logged
        FROM workout
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        INNER JOIN training_block ON training_week.block_id = training_block.block_id
        LEFT JOIN post_workout ON post_workout.workout_id = workout.workout_id
            AND post_workout.deleted_at IS NULL
        WHERE training_block.user_id = :userId AND workout.deleted_at IS NULL
        GROUP BY training_week.training_week_id
        """
    )
    fun getWeekProgress(userId: String): Flow<List<WeekProgress>>

    @Query(
        """
        SELECT training_block.block_id AS blockId,
            training_block.blockName AS blockName,
            training_week.week_number AS weekNumber,
            training_block.start_date + (training_week.week_number - 1) * 604800000 AS weekOf,
            workout.workout_id AS workoutId,
            post_workout.post_workout_id IS NOT NULL AS isLogged,
            post_workout.completedAsPlanned AS completedAsPlanned,
            exercise.exerciseID AS exerciseId,
            exercise.sets AS plannedSets,
            exercise.reps AS plannedReps,
            exercise.weight AS plannedWeight,
            exercise_log.status AS status,
            exercise_log.actualSets AS actualSets,
            exercise_log.actualReps AS actualReps,
            exercise_log.actualWeight AS actualWeight
        FROM workout
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        INNER JOIN training_block ON training_week.block_id = training_block.block_id
        LEFT JOIN post_workout ON post_workout.workout_id = workout.workout_id
            AND post_workout.deleted_at IS NULL
        LEFT JOIN exercise ON exercise.workout_id = workout.workout_id
            AND exercise.deleted_at IS NULL
        LEFT JOIN exercise_log ON exercise_log.exercise_id = exercise.exerciseID
            AND exercise_log.post_workout_id = post_workout.post_workout_id
            AND exercise_log.deleted_at IS NULL
        WHERE training_block.user_id = :userId AND workout.deleted_at IS NULL
        """
    )
    fun getPlannedExercises(userId: String): Flow<List<PlannedExercise>>
}
