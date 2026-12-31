package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.entities.Sex

/** Strength formulas. All weights in and out are kilograms. */
object StrengthMath {

    // Rep-max formulas drift badly on high-rep sets.
    const val MAX_ESTIMATE_REPS = 10

    /** Epley: weight x (1 + reps / 30). A single is its own max. */
    fun estimateOneRepMax(weightKg: Float?, reps: Int?): Float? {
        if (weightKg == null || weightKg <= 0f) return null
        if (reps == null || reps !in 1..MAX_ESTIMATE_REPS) return null
        return if (reps == 1) weightKg else weightKg * (1f + reps / 30f)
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
