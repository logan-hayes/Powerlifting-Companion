package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LiftTrend
import com.example.powerlifter_companion.data.LoggedWork
import com.example.powerlifter_companion.data.WeekProgress

/** How much hard work one main lift got in a week. */
enum class ExposureLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        // Hard sets per lift per week. Change these two to move the cutoffs.
        private const val MEDIUM_FROM = 4
        private const val HIGH_FROM = 9

        fun forHardSets(sets: Int): ExposureLevel = when {
            sets >= HIGH_FROM -> HIGH
            sets >= MEDIUM_FROM -> MEDIUM
            else -> LOW
        }
    }
}

/** Hard sets of each main lift in one block week. */
data class WeekExposure(
    val week: WeekVolume,
    val hardSets: Map<CompetitionLift, Int>
)

object Exposure {

    private const val HARD_RPE = 8f
    private const val HARD_SHARE_OF_MAX = 0.8f

    /** The newest week with anything logged, or null if there is none. */
    fun forNewestWeek(
        work: List<LoggedWork>,
        progress: List<WeekProgress>,
        trends: Map<CompetitionLift, LiftTrend>
    ): WeekExposure? {
        val week = VolumeTrends.weekly(work, progress).lastOrNull() ?: return null
        val done = work.filter { it.weekOf == week.weekOf }

        return WeekExposure(
            week = week,
            hardSets = CompetitionLift.entries.associateWith { lift ->
                val max = maxDuring(week.weekOf, trends[lift])
                done.filter { it.definitionId == lift.definitionId && isHard(it, max) }
                    .sumOf { it.sets }
            }
        )
    }

    /** Hard by feel or by weight, so a missing or casual RPE can't hide heavy work. */
    private fun isHard(work: LoggedWork, maxKg: Float?): Boolean {
        val feltHard = work.rpe != null && work.rpe >= HARD_RPE
        val isHeavy = work.weightKg != null && maxKg != null &&
            // The small allowance keeps lb to kg rounding from dropping an exact 80%.
            work.weightKg >= maxKg * HARD_SHARE_OF_MAX - 0.05f
        return feltHard || isHeavy
    }

    /** The projected 1RM as of that week, or the one saved in Profile without enough sets. */
    private fun maxDuring(weekOf: Long, trend: LiftTrend?): Float? =
        trend?.weeklyBests?.lastOrNull { it.set.weekOf <= weekOf }?.trendKg
            ?: trend?.enteredMaxes?.lastOrNull()?.value
}
