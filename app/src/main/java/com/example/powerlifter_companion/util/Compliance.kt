package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.data.PlannedExercise
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import kotlin.math.abs
import kotlin.math.roundToInt

/** How closely one block has been followed so far. */
data class BlockCompliance(
    val blockName: String,
    val workoutsDue: Int,
    val workoutsAsWritten: Int,
    val liftsAdjusted: Int,
    val liftsMissed: Int
) {
    val percent: Int get() = (workoutsAsWritten * 100f / workoutsDue).roundToInt()
}

object Compliance {

    /**
     * Looks at the block with the newest logged week, or null if nothing is logged.
     *
     * A workout is due once it's logged, or once a later week has been started.
     * That way the rest of the current week doesn't count as missed yet.
     */
    fun forCurrentBlock(plan: List<PlannedExercise>): BlockCompliance? {
        val newest = plan.filter { it.isLogged }.maxByOrNull { it.weekOf } ?: return null
        val due = plan.filter {
            it.blockId == newest.blockId && (it.isLogged || it.weekNumber < newest.weekNumber)
        }
        val workouts = due.groupBy { it.workoutId }.values

        return BlockCompliance(
            blockName = newest.blockName,
            workoutsDue = workouts.size,
            workoutsAsWritten = workouts.count(::isAsWritten),
            liftsAdjusted = due.count { it.status != null && !wasSkipped(it) && !matchesPlan(it) },
            liftsMissed = due.count {
                it.exerciseId != null && (wasSkipped(it) || !it.isLogged)
            }
        )
    }

    private fun isAsWritten(workout: List<PlannedExercise>): Boolean {
        if (!workout.first().isLogged) return false
        // No status means the exercise was added to the plan after logging.
        val logged = workout.filter { it.status != null }
        return if (logged.isEmpty()) workout.first().completedAsPlanned == true
        else logged.none(::wasSkipped) && logged.all(::matchesPlan)
    }

    private fun wasSkipped(exercise: PlannedExercise) =
        exercise.status == ExerciseLogStatus.SKIPPED

    /**
     * RPE doesn't count: it's a guide, so the same sets, reps and weight are as
     * written however hard they felt, even if logged as Modified.
     */
    private fun matchesPlan(exercise: PlannedExercise): Boolean =
        exercise.status == ExerciseLogStatus.COMPLETED_AS_PLANNED ||
            (exercise.actualSets == exercise.plannedSets &&
                exercise.actualReps == exercise.plannedReps &&
                sameWeight(exercise.actualWeight, exercise.plannedWeight))

    private fun sameWeight(a: Float?, b: Float?): Boolean =
        if (a == null || b == null) a == b else abs(a - b) < 0.05f
}
