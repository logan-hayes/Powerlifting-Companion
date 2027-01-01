package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.entities.Sex

/** Strength formulas. All weights in and out are kilograms. */
object StrengthMath {

    // Rep-max estimates drift badly on high-rep sets.
    const val MAX_ESTIMATE_REPS = 10

    /**
     * The RPE chart popularized by Mike Tuchscherer, as percent of 1RM. Each step
     * is half a rep further from a true max: [0] is 1 rep at RPE 10, [1] is 1 at
     * 9.5, [2] is 1 at 9 or 2 at 10, and so on to 10 reps at RPE 6.5.
     */
    private val rpeChart = floatArrayOf(
        100f, 97.8f, 95.5f, 93.9f, 92.2f, 90.7f, 89.2f, 87.8f, 86.3f,
        85.0f, 83.7f, 82.4f, 81.1f, 79.9f, 78.6f, 77.4f, 76.2f, 75.1f,
        73.9f, 72.3f, 70.7f, 69.4f, 68.0f, 66.7f, 65.3f, 64.0f
    )

    /** What share of a 1RM (0 to 1) this set is, or null if the chart doesn't cover it. */
    fun percentOfMax(reps: Int, rpe: Float): Float? {
        if (reps !in 1..MAX_ESTIMATE_REPS || rpe < 6f || rpe > 10f) return null
        val step = ((reps - 1) + (10f - rpe)) * 2f
        val below = step.toInt()
        if (step > rpeChart.lastIndex) return null
        // RPE typed between half steps (8.3) falls between two chart values.
        val above = rpeChart.getOrElse(below + 1) { rpeChart[below] }
        return (rpeChart[below] + (above - rpeChart[below]) * (step - below)) / 100f
    }

    /** Null when something is missing or the set is outside the RPE chart. */
    fun estimateOneRepMax(weightKg: Float?, reps: Int?, rpe: Float?): Float? {
        if (weightKg == null || weightKg <= 0f || reps == null || rpe == null) return null
        return percentOfMax(reps, rpe)?.let { weightKg / it }
    }

    /**
     * DOTS = total x 500 / (A*bw^4 + B*bw^3 + C*bw^2 + D*bw + E).
     * Bodyweight is clamped to the range the formula was fitted on.
     */
    fun dots(sex: Sex, bodyweightKg: Float, totalKg: Float): Double {
        val c = when (sex) {
            Sex.MALE -> doubleArrayOf(
                -0.0000010930, 0.0007391293, -0.1918759221, 24.0900756, -307.75076
            )
            Sex.FEMALE -> doubleArrayOf(
                -0.0000010706, 0.0005158568, -0.1126655495, 13.6175032, -57.96288
            )
        }
        val maxBodyweight = if (sex == Sex.MALE) 210.0 else 150.0
        val bw = bodyweightKg.toDouble().coerceIn(40.0, maxBodyweight)
        val denominator = c.fold(0.0) { acc, coefficient -> acc * bw + coefficient }
        return totalKg * 500.0 / denominator
    }
}
