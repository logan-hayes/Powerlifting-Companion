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
