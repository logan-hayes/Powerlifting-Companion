package com.example.powerlifter_companion.util

import com.example.powerlifter_companion.data.LoggedSet
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** A value at a moment in time. */
data class ChartPoint(val time: Long, val value: Float)

/**
 * One week of one lift. [estimateKg] is what its best set points to on its own;
 * [trendKg] averages that with the weeks before it, and is the number to show.
 */
data class TrendPoint(val set: LoggedSet, val estimateKg: Float, val trendKg: Float)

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

    // RPE is a feel, not a measurement, and one point is worth about 3%. Averaging
    // three weeks keeps a single odd RPE from looking like a gain or a loss.
    private const val AVERAGED_WEEKS = 3

    // Older estimates say little about today, so a break restarts the average.
    private val AVERAGE_WINDOW_MILLIS = TimeUnit.DAYS.toMillis(28)

    /**
     * One point per block week, oldest first, from the set with the highest
     * estimated 1RM. Sets the RPE chart doesn't cover are left out.
     */
    fun weeklyBests(sets: List<LoggedSet>): List<TrendPoint> =
        sets.mapNotNull { set ->
            StrengthMath.estimateOneRepMax(set.weightKg, set.reps, set.rpe)
                ?.let { TrendPoint(set, estimateKg = it, trendKg = it) }
        }
            .groupBy { it.set.weekOf }
            .map { (_, week) -> week.maxBy { it.estimateKg } }
            .sortedBy { it.set.weekOf }
            .let(::averaged)

    private fun averaged(points: List<TrendPoint>): List<TrendPoint> =
        points.mapIndexed { index, point ->
            val recent = points.subList(maxOf(0, index - AVERAGED_WEEKS + 1), index + 1)
                .filter { point.set.weekOf - it.set.weekOf <= AVERAGE_WINDOW_MILLIS }
            point.copy(trendKg = recent.map { it.estimateKg }.average().toFloat())
        }

    /**
     * The sum of every lift's latest value, each week any of them changed. A lift
     * not trained that week keeps its last value. Starts once all lifts have one.
     */
    fun runningTotal(lifts: List<List<ChartPoint>>): List<ChartPoint> =
        lifts.flatten()
            .map { it.time }
            .distinct()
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
}
