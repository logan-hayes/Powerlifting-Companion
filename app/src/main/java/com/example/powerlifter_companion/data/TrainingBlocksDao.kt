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
        SELECT * FROM training_block
        WHERE user_id = :userId AND deleted_at IS NULL
        ORDER BY start_date DESC
        """
    )
    fun getAllBlocks(userId: String): Flow<List<TrainingBlocks>>
}
