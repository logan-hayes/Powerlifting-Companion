package com.example.powerlifter_companion.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.powerlifter_companion.util.newId

@Entity(tableName = "workout",
    foreignKeys = [
        ForeignKey(
            entity = TrainingWeek::class,
            parentColumns = ["training_week_id"],
            childColumns = ["training_week_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["training_week_id"])
    ]
)
data class Workout(
    @PrimaryKey
    @ColumnInfo(name = "workout_id")
    val workoutId: String = newId(),
    @ColumnInfo(name = "training_week_id")
    val trainingWeekId: String,
    @ColumnInfo(name = "workout_name")
    val workoutName: String,
    val notes: String,
    @ColumnInfo(name = "day_number")
    val dayNumber: Int,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    // Set instead of removing the row; null means not deleted.
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null
)
