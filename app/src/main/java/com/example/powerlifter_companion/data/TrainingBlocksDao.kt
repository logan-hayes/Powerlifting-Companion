package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.powerlifter_companion.entities.TrainingBlocks
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingBlocksDao {

    @Insert
    suspend fun insertTrainingBlock(trainingBlock: TrainingBlocks)

    @Query(
        """
        UPDATE training_block SET blockName = :name, start_date = :startDate, updated_at = :now
        WHERE block_id = :blockId
        """
    )
    suspend fun setNameAndStart(blockId: String, name: String, startDate: Long, now: Long)

    // Use TrainingRepository.deleteTrainingBlock, which also marks what's inside it.
    @Query("UPDATE training_block SET deleted_at = :now, updated_at = :now WHERE block_id = :blockId")
    suspend fun markDeleted(blockId: String, now: Long)

    @Query(
        """
        SELECT * FROM training_block
        WHERE user_id = :userId AND deleted_at IS NULL
        ORDER BY start_date DESC
        """
    )
    fun getAllBlocks(userId: String): Flow<List<TrainingBlocks>>
}
