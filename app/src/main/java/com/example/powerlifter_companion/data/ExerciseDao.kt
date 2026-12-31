package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.powerlifter_companion.entities.Exercise
import kotlinx.coroutines.flow.Flow

/**
 * @author Logan Hayes
 *
 *Class for holding database operations for Exercise objects.
 * */

@Dao
interface ExerciseDao {

    @Insert
    suspend fun insertExercise(exercise: Exercise)

    @Update
    suspend fun updateExercise(exercise: Exercise)

    @Query("UPDATE exercise SET deleted_at = :now, updated_at = :now WHERE exerciseID = :exerciseId")
    suspend fun markDeleted(exerciseId: String, now: Long)

    @Query(
        """
        UPDATE exercise SET deleted_at = :now, updated_at = :now
        WHERE workout_id = :workoutId AND deleted_at IS NULL
        """
    )
    suspend fun markDeletedInWorkout(workoutId: String, now: Long)

    @Query(
        """
        SELECT * FROM exercise
        WHERE workout_id = :workoutId AND deleted_at IS NULL
        ORDER BY position ASC
        """
    )
    fun getAllExercisesInWorkout(workoutId: String): Flow<List<Exercise>>

    @Query(
        """
        UPDATE exercise SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND workout_id IN (
            SELECT workout.workout_id FROM workout
            INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
            WHERE training_week.block_id = :blockId
        )
        """
    )
    suspend fun markDeletedInBlock(blockId: String, now: Long)

    @Query("UPDATE exercise SET position = :position, updated_at = :now WHERE exerciseID = :exerciseId")
    suspend fun setPosition(exerciseId: String, position: Int, now: Long)

    // One-time read for use inside a transaction.
    @Query(
        """
        SELECT * FROM exercise
        WHERE workout_id = :workoutId AND deleted_at IS NULL
        ORDER BY position ASC
        """
    )
    suspend fun getExercisesInWorkoutOnce(workoutId: String): List<Exercise>

    // Added for the block overview redesign: every exercise in a block, joined
    // through workout -> training_week since Exercise only stores workout_id.
    @Query(
        """
        SELECT exercise.* FROM exercise
        INNER JOIN workout ON exercise.workout_id = workout.workout_id
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        WHERE training_week.block_id = :blockId AND exercise.deleted_at IS NULL
        ORDER BY exercise.position ASC
        """
    )
    fun getAllExercisesInBlock(blockId: String): Flow<List<Exercise>>
}
