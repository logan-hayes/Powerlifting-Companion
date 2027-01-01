package com.example.powerlifter_companion

import com.example.powerlifter_companion.data.LoggedSet
import com.example.powerlifter_companion.util.ChartPoint
import com.example.powerlifter_companion.util.StrengthTrends
import org.junit.Assert.assertEquals
import org.junit.Test

class StrengthTrendsTest {

    private val week = 7 * 24 * 60 * 60 * 1000L

    private fun set(weekNumber: Int, weight: Float, reps: Int, rpe: Float) = LoggedSet(
        definitionId = "squat",
        blockName = "Block",
        weekNumber = weekNumber,
        weekOf = weekNumber * week,
        reps = reps,
        weightKg = weight,
        rpe = rpe
    )

    @Test
    fun keepsTheBestSetOfEachBlockWeek() {
        val points = StrengthTrends.weeklyBests(
            listOf(
                set(2, 100f, 5, 9f),
                set(1, 100f, 5, 8f),
                set(1, 95f, 8, 9f),
                set(1, 140f, 12, 9f)
            )
        )
        // 95 x 8 @ 9 beats 100 x 5 @ 8; the set of 12 is outside the chart.
        assertEquals(listOf(95f, 100f), points.map { it.set.weightKg })
    }

    @Test
    fun averagesThreeWeeksButNotAcrossABreak() {
        // Singles at RPE 10, so each estimate is the weight itself.
        val points = StrengthTrends.weeklyBests(
            listOf(
                set(1, 100f, 1, 10f),
                set(2, 110f, 1, 10f),
                set(3, 120f, 1, 10f),
                set(4, 100f, 1, 10f),
                set(20, 150f, 1, 10f)
            )
        )
        assertEquals(listOf(100f, 105f, 110f, 110f, 150f), points.map { it.trendKg })
        assertEquals(100f, points[3].estimateKg)
    }

    @Test
    fun totalCarriesForwardLiftsNotTrainedThatWeek() {
        val total = StrengthTrends.runningTotal(
            listOf(
                listOf(ChartPoint(0L, 200f), ChartPoint(2 * week, 210f)),
                listOf(ChartPoint(0L, 100f)),
                // No total before the first deadlift.
                listOf(ChartPoint(week, 250f))
            )
        )
        assertEquals(
            listOf(ChartPoint(week, 550f), ChartPoint(2 * week, 560f)),
            total
        )
    }

    @Test
    fun axisUsesRoundNumbersAroundTheData() {
        assertEquals(listOf(380f, 400f, 420f), StrengthTrends.axisTicks(386f, 417f))
        assertEquals(listOf(195f, 200f, 205f), StrengthTrends.axisTicks(200f, 200f))
    }
}
