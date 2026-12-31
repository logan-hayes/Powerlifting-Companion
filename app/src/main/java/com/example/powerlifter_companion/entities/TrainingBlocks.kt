package com.example.powerlifter_companion.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.powerlifter_companion.util.newId

@Entity(
    tableName = "training_block",
    foreignKeys = [
        ForeignKey(
            entity = Users::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["user_id"])
    ]
)
data class TrainingBlocks(

    @PrimaryKey
    @ColumnInfo(name = "block_id")
    val blockId: String = newId(),
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "blockName")
    val blockName: String,
    @ColumnInfo(name = "start_date")
    val startDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    // Set instead of removing the row; null means not deleted.
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null,
    @ColumnInfo(name = "week_length")
    val weekLength: Int
)