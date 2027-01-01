package com.example.powerlifter_companion.data

import com.example.powerlifter_companion.entities.BodyMetricLog
import com.example.powerlifter_companion.entities.BodyMetricType
import com.example.powerlifter_companion.util.BlockCompliance
import com.example.powerlifter_companion.util.Compliance
import com.example.powerlifter_companion.util.Exposure
import com.example.powerlifter_companion.util.LOCAL_USER_ID
import com.example.powerlifter_companion.util.StrengthTrends
import com.example.powerlifter_companion.util.TrendPoint
import com.example.powerlifter_companion.util.VolumeTrends
import com.example.powerlifter_companion.util.WeekExposure
import com.example.powerlifter_companion.util.WeekVolume
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Everything the strength trend shows for one lift, oldest first. */
data class LiftTrend(
    val weeklyBests: List<TrendPoint>,
    val enteredMaxes: List<BodyMetricLog>
)

class AnalyticsRepository(private val db: AppDatabase) {

    // Single local user until real accounts exist.
    private val userId = LOCAL_USER_ID

    fun observeStrengthTrends(): Flow<Map<CompetitionLift, LiftTrend>> = combine(
        db.analyticsDao().getLoggedSets(userId, CompetitionLift.entries.map { it.definitionId }),
        db.bodyMetricLogDao().getMetricHistory(userId, BodyMetricType.ESTIMATED_ONE_REP_MAX)
    ) { sets, maxes ->
        CompetitionLift.entries.associateWith { lift ->
            LiftTrend(
                weeklyBests = StrengthTrends.weeklyBests(
                    sets.filter { it.definitionId == lift.definitionId }
                ),
                enteredMaxes = maxes.filter { it.exerciseDefinitionId == lift.definitionId }
            )
        }
    }

    fun observeWeeklyVolume(): Flow<List<WeekVolume>> = combine(
        db.analyticsDao().getLoggedWork(userId),
        db.analyticsDao().getWeekProgress(userId)
    ) { work, progress -> VolumeTrends.weekly(work, progress) }

    fun observeCompliance(): Flow<BlockCompliance?> =
        db.analyticsDao().getPlannedExercises(userId).map(Compliance::forCurrentBlock)

    fun observeExposure(): Flow<WeekExposure?> = combine(
        db.analyticsDao().getLoggedWork(userId),
        db.analyticsDao().getWeekProgress(userId),
        observeStrengthTrends(),
        Exposure::forNewestWeek
    )

    suspend fun addSampleTraining() = SampleTraining.add(db, userId)
}
