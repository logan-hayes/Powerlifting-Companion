package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.data.LoggedWork
import com.example.powerlifter_companion.data.WeekProgress
import com.example.powerlifter_companion.entities.MuscleGroup
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything done in one block week. A null muscle group means the exercise has none set. */
data class WeekVolume(
    val blockName: String,
    val weekNumber: Int,
    val weekOf: Long,
    val volumeKg: Float,
    val setsByMuscle: Map<MuscleGroup?, Int>,
    val plannedWorkouts: Int,
    val loggedWorkouts: Int
) {
    val isFullyLogged: Boolean get() = loggedWorkouts >= plannedWorkouts
}

object VolumeTrends {

    /** Oldest first. Volume is sets x reps x weight; sets count even without a weight. */
    fun weekly(work: List<LoggedWork>, progress: List<WeekProgress>): List<WeekVolume> {
        val progressByWeek = progress.associateBy { it.weekOf }
        return work.groupBy { it.weekOf }
            .map { (weekOf, week) ->
                WeekVolume(
                    blockName = week.first().blockName,
                    weekNumber = week.first().weekNumber,
                    weekOf = weekOf,
                    volumeKg = week.map { it.sets * it.reps * (it.weightKg ?: 0f) }.sum(),
                    setsByMuscle = week.groupBy { it.muscleGroup }
                        .mapValues { (_, done) -> done.sumOf { it.sets } },
                    plannedWorkouts = progressByWeek[weekOf]?.planned ?: 0,
                    loggedWorkouts = progressByWeek[weekOf]?.logged ?: 0
                )
            }
            .sortedBy { it.weekOf }
    }

    /**
     * Weeks that are fair to compare. The newest week is left out until all of its
     * workouts are logged; otherwise every Monday would look like a huge drop.
     */
    fun finished(weeks: List<WeekVolume>): List<WeekVolume> =
        if (weeks.isNotEmpty() && !weeks.last().isFullyLogged) weeks.dropLast(1) else weeks

    /** "Up 10% vs week 2", or null when there is no earlier week with any volume. */
    fun changeText(finishedWeeks: List<WeekVolume>): String? {
        if (finishedWeeks.size < 2) return null
        val (previous, latest) = finishedWeeks.takeLast(2)
        if (previous.volumeKg <= 0f) return null
        val percent = ((latest.volumeKg / previous.volumeKg - 1f) * 100f).roundToInt()
        val versus = if (previous.blockName == latest.blockName) "week ${previous.weekNumber}"
            else "${previous.blockName}, week ${previous.weekNumber}"
        return when {
            percent > 0 -> "Up $percent% vs $versus"
            percent < 0 -> "Down ${abs(percent)}% vs $versus"
            else -> "Same as $versus"
        }
    }
}
