package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** One exercise as it was really done. Weight is kilograms. */
data class LoggedSet(
    val definitionId: String,
    val completedAt: Long,
    val reps: Int,
    val weightKg: Float,
    val rpe: Float
)

/** Read-only queries behind the Performance tab. */
@Dao
interface AnalyticsDao {

    // Skipped exercises have no numbers, so the null checks leave them out too.
    @Query(
        """
        SELECT exercise.exercise_definition AS definitionId,
            post_workout.completedTimeStamp AS completedAt,
            exercise_log.actualReps AS reps,
            exercise_log.actualWeight AS weightKg,
            exercise_log.actualRpe AS rpe
        FROM exercise_log
        INNER JOIN post_workout ON exercise_log.post_workout_id = post_workout.post_workout_id
        INNER JOIN exercise ON exercise_log.exercise_id = exercise.exerciseID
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
