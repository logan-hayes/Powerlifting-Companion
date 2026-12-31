package com.example.powerlifter_companion.entities

/**
 * @author Logan Hayes
 *
 *
 *
 * */

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.powerlifter_companion.util.newId

@Entity(tableName = "exercise_definition")
data class ExerciseDefinition(

    // Built-in exercises have fixed ids (see ExerciseSeedData), so Squat is the
    // same exercise on every device.
    @PrimaryKey
    val exerciseDefinitionID: String = newId(),

    val name: String,
    val category: ExerciseCategory? = null,
    val muscleGroup: MuscleGroup? = null,
    val isCustom: Boolean = false,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    // Set instead of removing the row; null means not deleted.
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null
)
