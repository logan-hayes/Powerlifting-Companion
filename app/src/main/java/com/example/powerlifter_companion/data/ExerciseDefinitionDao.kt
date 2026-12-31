package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.powerlifter_companion.entities.ExerciseCategory
import com.example.powerlifter_companion.entities.ExerciseDefinition
import com.example.powerlifter_companion.entities.MuscleGroup
import kotlinx.coroutines.flow.Flow

/**
 * @author Logan Hayes
 *
 *Class for holding database operations for ExerciseDefinition objects.
 * */

@Dao
interface ExerciseDefinitionDao {

    @Insert
    suspend fun insertExerciseDefinition(exerciseDefinition: ExerciseDefinition)

    // Safe to run on every launch: only adds built-in exercises that are missing.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(exerciseDefinitionList: List<ExerciseDefinition>)

    @Query(
        """
        UPDATE exercise_definition SET deleted_at = :now, updated_at = :now
        WHERE exerciseDefinitionID = :definitionId
        """
    )
    suspend fun markDeleted(definitionId: String, now: Long)

    @Query(
        """
        SELECT * FROM exercise_definition
        WHERE category = :category AND deleted_at IS NULL ORDER BY name ASC
        """
    )
    fun getExerciseDefinitionsByCategory(category: ExerciseCategory): Flow<List<ExerciseDefinition>>

    @Query(
        """
        SELECT * FROM exercise_definition
        WHERE muscleGroup = :muscleGroup AND deleted_at IS NULL ORDER BY name ASC
        """
    )
    fun getExerciseDefinitionsByMuscleGroup(muscleGroup: MuscleGroup): Flow<List<ExerciseDefinition>>

    // Includes deleted ones, because old workouts still need their names. Hide
    // them (deletedAt != null) wherever the user picks an exercise.
    @Query("SELECT * FROM exercise_definition ORDER BY name ASC")
    fun getAllExerciseDefinitions(): Flow<List<ExerciseDefinition>>
}
