package com.example.powerlifter_companion.util

import java.math.BigDecimal
import java.math.RoundingMode

private const val KG_PER_LB = 0.45359237

/**
 * Every weight in the database (exercise weights, logged weights, bodyweight,
 * 1RMs) is stored in KILOGRAMS. This is the only place that converts: call
 * [fromKg] / [format] to show a weight and [toKg] to save one.
 */
enum class WeightUnit(
    val label: String,
    // kg keeps two decimals so 1.25 kg micro-plates show correctly; lb keeps one.
    private val decimals: Int
) {
    LB("lb", 1),
    KG("kg", 2);

    fun toKg(value: Float): Float =
        if (this == KG) value else (value * KG_PER_LB).toFloat()

    fun fromKg(kg: Float): Float =
        if (this == KG) kg else (kg / KG_PER_LB).toFloat()

    /** "225", "102.5" — converted, rounded, no trailing zeros, no unit. */
    fun format(kg: Float): String {
        val rounded = BigDecimal(fromKg(kg).toString()).setScale(decimals, RoundingMode.HALF_UP)
        // stripTrailingZeros() leaves "0.0" alone on old Android versions.
        return if (rounded.signum() == 0) "0" else rounded.stripTrailingZeros().toPlainString()
    }

    /** "225 lb" */
    fun formatWithLabel(kg: Float): String = "${format(kg)} $label"

    /** Parses text typed in this unit and returns kg, or null if it isn't a number. */
    fun parseToKg(text: String): Float? =
        text.trim().replace(',', '.').toFloatOrNull()
            ?.takeIf { it.isFinite() && it >= 0f }
            ?.let(::toKg)

    companion object {
        fun fromLbsView(lbsView: Boolean): WeightUnit = if (lbsView) LB else KG
    }
}
