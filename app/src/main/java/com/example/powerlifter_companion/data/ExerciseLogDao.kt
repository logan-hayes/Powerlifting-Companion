package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.powerlifter_companion.entities.ExerciseLog
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseLogDao {

    @Upsert
    suspend fun saveExerciseLogs(exerciseLogs: List<ExerciseLog>)

    @Query(
        """
        UPDATE exercise_log SET deleted_at = :now, updated_at = :now
        WHERE exercise_id = :exerciseId AND deleted_at IS NULL
        """
    )
    suspend fun markDeletedForExercise(exerciseId: String, now: Long)

    @Query(
        """
        UPDATE exercise_log SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND post_workout_id IN
            (SELECT post_workout_id FROM post_workout WHERE workout_id = :workoutId)
        """
    )
    suspend fun markDeletedForWorkout(workoutId: String, now: Long)

    @Query(
        """
        UPDATE exercise_log SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND post_workout_id IN (
            SELECT post_workout.post_workout_id FROM post_workout
            INNER JOIN workout ON post_workout.workout_id = workout.workout_id
            INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
            WHERE training_week.block_id = :blockId
        )
        """
    )
    suspend fun markDeletedInBlock(blockId: String, now: Long)

    @Query("SELECT * FROM exercise_log WHERE post_workout_id = :postWorkoutId AND deleted_at IS NULL")
    fun getExerciseLogsForPostWorkout(postWorkoutId: String): Flow<List<ExerciseLog>>

    // One-time read for use inside a transaction.
    @Query("SELECT * FROM exercise_log WHERE post_workout_id = :postWorkoutId AND deleted_at IS NULL")
    suspend fun getExerciseLogsOnce(postWorkoutId: String): List<ExerciseLog>
}
