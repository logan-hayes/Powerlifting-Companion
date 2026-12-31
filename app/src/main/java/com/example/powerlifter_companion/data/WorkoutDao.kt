package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.powerlifter_companion.entities.Workout
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insertWorkout(workout: Workout)

    @Query(
        """
        UPDATE workout SET workout_name = :name, notes = :notes, updated_at = :now
        WHERE workout_id = :workoutId
        """
    )
    suspend fun setNameAndNotes(workoutId: String, name: String, notes: String, now: Long)

    // Use TrainingRepository.deleteWorkout, which also marks what's inside it.
    @Query("UPDATE workout SET deleted_at = :now, updated_at = :now WHERE workout_id = :workoutId")
    suspend fun markDeleted(workoutId: String, now: Long)

    @Query(
        """
        UPDATE workout SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND training_week_id IN
            (SELECT training_week_id FROM training_week WHERE block_id = :blockId)
        """
    )
    suspend fun markDeletedInBlock(blockId: String, now: Long)

    // One-time read for use inside a transaction.
    @Query(
        """
        SELECT * FROM workout
        WHERE training_week_id = :trainingWeekId AND deleted_at IS NULL
        ORDER BY day_number ASC
        """
    )
    suspend fun getWorkoutsInWeekOnce(trainingWeekId: String): List<Workout>

    @Query("SELECT * FROM workout WHERE workout_id = :workoutId AND deleted_at IS NULL")
    fun getWorkoutById(workoutId: String): Flow<Workout?>

    // Added for the block overview redesign: every workout in a block, joined
    // through training_week since Workout only stores training_week_id.
    @Query(
        """
        SELECT workout.* FROM workout
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        WHERE training_week.block_id = :blockId AND workout.deleted_at IS NULL
        ORDER BY training_week.week_number ASC, workout.day_number ASC
        """
    )
    fun getAllWorkoutsInBlock(blockId: String): Flow<List<Workout>>
}
