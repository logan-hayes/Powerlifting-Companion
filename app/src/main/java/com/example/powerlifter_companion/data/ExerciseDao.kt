package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: Exercise)

    @Update
    suspend fun updateExercise(exercise: Exercise)

    @Delete
    suspend fun deleteExercise(exercise: Exercise)

    @Query("SELECT * FROM exercise ORDER BY exerciseID ASC")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercise WHERE exercise_definition = :definitionId")
    fun getExerciseByDefinitionId(definitionId: Int): Flow<List<Exercise>>

    @Query("SELECT * FROM exercise WHERE workout_id = :workoutId")
    fun getAllExercisesInWorkout(workoutId: Long): Flow<List<Exercise>>

    // One-time read for use inside a transaction.
    @Query("SELECT * FROM exercise WHERE workout_id = :workoutId ORDER BY exerciseID ASC")
    suspend fun getExercisesInWorkoutOnce(workoutId: Long): List<Exercise>

    @Query("SELECT * FROM exercise WHERE exerciseId = :exerciseId")
    fun getExerciseById(exerciseId: Long): Flow<Exercise?>

    // Added for the block overview redesign: every exercise in a block, joined
    // through workout -> training_week since Exercise only stores workout_id.
    @Query(
        """
        SELECT exercise.* FROM exercise
        INNER JOIN workout ON exercise.workout_id = workout.workout_id
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        WHERE training_week.block_id = :blockId
        """
    )
    fun getAllExercisesInBlock(blockId: Long): Flow<List<Exercise>>
}
