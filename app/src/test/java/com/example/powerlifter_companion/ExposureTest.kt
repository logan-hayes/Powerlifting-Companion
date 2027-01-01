package com.example.powerlifter_companion

import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.CompetitionLift.BENCH
import com.example.powerlifter_companion.data.CompetitionLift.DEADLIFT
import com.example.powerlifter_companion.data.CompetitionLift.SQUAT
import com.example.powerlifter_companion.data.LiftTrend
import com.example.powerlifter_companion.data.LoggedSet
import com.example.powerlifter_companion.data.LoggedWork
import com.example.powerlifter_companion.util.Exposure
import com.example.powerlifter_companion.util.ExposureLevel
import com.example.powerlifter_companion.util.StrengthTrends
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExposureTest {

    private fun work(week: Int, lift: CompetitionLift, sets: Int, weight: Float?, rpe: Float?) =
        LoggedWork(lift.definitionId, null, "Block", week, week * 1000L, sets, 5, weight, rpe)

    /** A projected 1RM of [max] as of [week]. */
    private fun trend(week: Int, max: Float) = LiftTrend(
        StrengthTrends.weeklyBests(listOf(LoggedSet("any", "Block", week, week * 1000L, 1, max, 10f))),
        emptyList()
    )

    @Test
    fun countsSetsThatFeltHardOrWereHeavy() {
        val result = Exposure.forNewestWeek(
            listOf(
                work(1, SQUAT, 20, 190f, 9f),
                work(2, SQUAT, 4, 100f, 8f),
                work(2, SQUAT, 3, 160f, 6f),
                work(2, SQUAT, 5, 150f, 7.5f),
                work(2, BENCH, 3, 80f, null),
                work(2, DEADLIFT, 5, null, null)
            ),
            emptyList(),
            // Bench only gets a projected max later on, so its 80 kg has nothing to go by.
            mapOf(SQUAT to trend(1, 200f), BENCH to trend(3, 100f))
        )!!

        assertEquals(2, result.week.weekNumber)
        // 4 at RPE 8, plus 3 at exactly 80%. The RPE 7.5 sets are 75%.
        assertEquals(mapOf(SQUAT to 7, BENCH to 0, DEADLIFT to 0), result.hardSets)
    }

    @Test
    fun cutoffs() {
        assertEquals(
            listOf("Low", "Low", "Medium", "Medium", "High"),
            listOf(0, 3, 4, 8, 9).map { ExposureLevel.forHardSets(it).label }
        )
    }

    @Test
    fun nothingLogged() {
        assertNull(Exposure.forNewestWeek(emptyList(), emptyList(), emptyMap()))
    }
}
