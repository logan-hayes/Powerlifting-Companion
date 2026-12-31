package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.powerlifter_companion.entities.BodyMetricLog
import com.example.powerlifter_companion.entities.BodyMetricType
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMetricLogDao {

    @Insert
    suspend fun insertBodyMetricLog(log: BodyMetricLog)

    // Bodyweight history for a user, or 1RM history across all lifts.
    @Query(
        """
        SELECT * FROM body_metric_log
        WHERE user_id = :userId AND metric_type = :metricType AND deleted_at IS NULL
        ORDER BY recorded_at ASC
        """
    )
    fun getMetricHistory(userId: String, metricType: BodyMetricType): Flow<List<BodyMetricLog>>

    // Estimated-1RM history for one specific lift.
    @Query(
        """
        SELECT * FROM body_metric_log
        WHERE user_id = :userId
            AND metric_type = 'ESTIMATED_ONE_REP_MAX'
            AND exercise_definition_id = :exerciseDefinitionId
            AND deleted_at IS NULL
        ORDER BY recorded_at ASC
        """
    )
    fun getOneRepMaxHistory(userId: String, exerciseDefinitionId: String): Flow<List<BodyMetricLog>>
}
