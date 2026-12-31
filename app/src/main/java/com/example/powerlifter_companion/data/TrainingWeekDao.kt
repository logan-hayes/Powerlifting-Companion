package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.powerlifter_companion.entities.TrainingWeek
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingWeekDao {

    @Insert
    suspend fun insertTrainingWeek(trainingWeek: TrainingWeek)

    @Query(
        """
        SELECT * FROM training_week
        WHERE block_id = :trainingBlockId AND deleted_at IS NULL
        ORDER BY week_number ASC
        """
    )
    fun getAllTrainingWeeksInBlock(trainingBlockId: String): Flow<List<TrainingWeek>>

    @Query(
        """
        UPDATE training_week SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND block_id = :blockId
        """
    )
    suspend fun markDeletedInBlock(blockId: String, now: Long)

    // One-time read for use inside a transaction.
    @Query(
        """
        SELECT * FROM training_week
        WHERE block_id = :trainingBlockId AND deleted_at IS NULL
        ORDER BY week_number ASC
        """
    )
    suspend fun getWeeksInBlockOnce(trainingBlockId: String): List<TrainingWeek>
}
