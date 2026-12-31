package com.example.powerlifter_companion.entities

/**
 * @author Logan Hayes
 *
 *
 *
 * */


import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.powerlifter_companion.util.newId



@Entity(tableName = "exercise",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class,
            parentColumns = ["workout_id"],
            childColumns = ["workout_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["workout_id"])
    ]
)data class Exercise(

    @PrimaryKey
    val exerciseID: String = newId(),
    @ColumnInfo(name = "workout_id")
    val workoutId: String,
    @ColumnInfo(name = "exercise_definition")
    val exerciseDefinition: String,
    // Order within the workout, lowest first. Set by TrainingRepository.
    val position: Int = 0,
    val sets: Int?,
    val reps: Int,
    // Kilograms; see util/WeightUnit.
    val weight: Float?,
    val rpe: Float?,
    val notes: String?,
    val targetWeight: Float?,
    val maxPercentage: Float?,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    // Set instead of removing the row; null means not deleted.
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null
)


