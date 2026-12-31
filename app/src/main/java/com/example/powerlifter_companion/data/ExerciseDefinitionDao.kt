package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Delete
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseDefinition(exerciseDefinition: ExerciseDefinition)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseDefinitionList(exerciseDefinitionList: List<ExerciseDefinition>)

    @Delete
    suspend fun deleteExerciseDefinition(exerciseDefinition: ExerciseDefinition)

    @Query("SELECT * FROM exercise_definition WHERE category = :category ORDER BY name ASC")
    fun getExerciseDefinitionsByCategory(category: ExerciseCategory): Flow<List<ExerciseDefinition>>

    @Query("SELECT * FROM exercise_definition WHERE muscleGroup = :muscleGroup ORDER BY name ASC")
    fun getExerciseDefinitionsByMuscleGroup(muscleGroup: MuscleGroup): Flow<List<ExerciseDefinition>>

    @Query("SELECT * FROM exercise_definition ORDER BY name ASC")
    fun getAllExerciseDefinitions(): Flow<List<ExerciseDefinition>>

    // Seeded ids are auto-generated, so built-in lifts are looked up by name.
    @Query("SELECT exerciseDefinitionID FROM exercise_definition WHERE name = :name AND isCustom = 0 LIMIT 1")
    suspend fun getBuiltInDefinitionId(name: String): Int?

    @Query("SELECT COUNT(*) FROM exercise_definition")
    suspend fun getExerciseDefinitionCount(): Int
}
