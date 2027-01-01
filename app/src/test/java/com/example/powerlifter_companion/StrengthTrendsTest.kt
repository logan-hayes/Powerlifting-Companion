package com.example.powerlifter_companion

import com.example.powerlifter_companion.data.LoggedSet
import com.example.powerlifter_companion.util.ChartPoint
import com.example.powerlifter_companion.util.StrengthTrends
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class StrengthTrendsTest {

    private fun set(day: Int, weight: Float, reps: Int, rpe: Float) = LoggedSet(
        definitionId = "squat",
        completedAt = Calendar.getInstance().run {
            clear()
            set(2026, Calendar.DECEMBER, day, 18, 0)
            timeInMillis
        },
        reps = reps,
        weightKg = weight,
        rpe = rpe
    )

    @Test
    fun keepsTheBestSetOfEachMondayToSundayWeek() {
        // December 7 2026 is a Monday and December 13 is that week's Sunday.
        val points = StrengthTrends.weeklyBests(
            listOf(
                set(14, 100f, 5, 9f),
                set(7, 100f, 5, 8f),
                set(13, 95f, 8, 9f),
                set(10, 140f, 12, 9f)
            )
        )
        // 95 x 8 @ 9 beats 100 x 5 @ 8; the set of 12 is outside the chart.
        assertEquals(listOf(95f, 100f), points.map { it.set.weightKg })
    }

    @Test
    fun totalCarriesForwardLiftsNotTrainedThatWeek() {
        val monday = set(7, 1f, 1, 10f).completedAt
        val week = 7 * 24 * 60 * 60 * 1000L
        val total = StrengthTrends.runningTotal(
            listOf(
                listOf(ChartPoint(monday, 200f), ChartPoint(monday + 2 * week, 210f)),
                // Same week as the first squat, so they make one total.
                listOf(ChartPoint(monday + 1000, 100f)),
                // No total before the first deadlift.
                listOf(ChartPoint(monday + week, 250f))
            )
        )
        assertEquals(
            listOf(ChartPoint(monday + week, 550f), ChartPoint(monday + 2 * week, 560f)),
            total
        )
    }

    @Test
    fun axisUsesRoundNumbersAroundTheData() {
        assertEquals(listOf(380f, 400f, 420f), StrengthTrends.axisTicks(386f, 417f))
        assertEquals(listOf(195f, 200f, 205f), StrengthTrends.axisTicks(200f, 200f))
    }
}
