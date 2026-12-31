package com.example.powerlifter_companion.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.powerlifter_companion.util.newId

@Entity(
    tableName = "training_week",
    foreignKeys = [
        ForeignKey(
            entity = TrainingBlocks::class,
            parentColumns = ["block_id"],
            childColumns = ["block_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["block_id"])
    ]
)
data class TrainingWeek(
    @PrimaryKey
    @ColumnInfo(name = "training_week_id")
    val trainingWeekId: String = newId(),
    @ColumnInfo(name = "block_id")
    val blockId: String,
    @ColumnInfo(name = "week_number")
    val weekNumber: Int,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    // Set instead of removing the row; null means not deleted.
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null
)
