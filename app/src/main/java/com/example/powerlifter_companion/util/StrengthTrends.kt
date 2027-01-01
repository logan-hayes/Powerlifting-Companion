package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.data.LoggedSet
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** A value at a moment in time. */
data class ChartPoint(val time: Long, val value: Float)

/** The best set of one week, with the 1RM it points to. */
data class TrendPoint(val set: LoggedSet, val estimateKg: Float)

enum class TrendRange(val label: String, private val months: Int?) {
    MONTH("Month", 1),
    FOUR_MONTHS("4 months", 4),
    ALL("All time", null);

    /** Where the range starts, or null for no limit. */
    fun startFrom(now: Long): Long? = months?.let {
        Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.MONTH, -it)
        }.timeInMillis
    }
}

object StrengthTrends {

    /**
     * One point per week (Monday to Sunday), oldest first: the set with the
     * highest estimated 1RM. Sets the RPE chart doesn't cover are left out.
     */
    fun weeklyBests(sets: List<LoggedSet>): List<TrendPoint> =
        sets.mapNotNull { set ->
            StrengthMath.estimateOneRepMax(set.weightKg, set.reps, set.rpe)
                ?.let { TrendPoint(set, it) }
        }
            .groupBy { weekStart(it.set.completedAt) }
            .map { (_, week) -> week.maxBy { it.estimateKg } }
            .sortedBy { it.set.completedAt }

    /**
     * The sum of every lift's latest value, each week any of them changed. A lift
     * not trained that week keeps its last value. Starts once all lifts have one.
     */
    fun runningTotal(lifts: List<List<ChartPoint>>): List<ChartPoint> =
        lifts.flatten()
            .groupBy { weekStart(it.time) }
            .map { (_, week) -> week.maxOf { it.time } }
            .sorted()
            .mapNotNull { time ->
                val latest = lifts.mapNotNull { points -> points.lastOrNull { it.time <= time } }
                if (latest.size < lifts.size) null
                else ChartPoint(time, latest.map { it.value }.sum())
            }

    /** About three round-numbered axis values that enclose min..max. */
    fun axisTicks(min: Float, max: Float): List<Float> {
        // Nearly flat data still gets a range of 10, so tiny changes don't look huge.
        val padding = ((10f - (max - min)) / 2f).coerceAtLeast(0f)
        val low = min - padding
        val high = max + padding
        val rough = (high - low) / 2.0
        val magnitude = 10.0.pow(floor(log10(rough)))
        val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0)
            .map { it * magnitude }
            .first { it >= rough * 0.999 }
        val first = floor(low / step).toInt()
        val last = ceil(high / step).toInt().coerceAtLeast(first + 1)
        return (first..last).map { (it * step).toFloat() }
    }

    private fun weekStart(time: Long): Long = Calendar.getInstance().run {
        timeInMillis = time
        val daysSinceMonday = (get(Calendar.DAY_OF_WEEK) + 5) % 7
        add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }
}
