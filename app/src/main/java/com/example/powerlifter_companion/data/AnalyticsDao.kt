package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Query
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
}
