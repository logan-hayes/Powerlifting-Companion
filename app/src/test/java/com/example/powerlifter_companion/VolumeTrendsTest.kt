package com.example.powerlifter_companion

import com.example.powerlifter_companion.data.LoggedWork
import com.example.powerlifter_companion.data.WeekProgress
import com.example.powerlifter_companion.entities.MuscleGroup
import com.example.powerlifter_companion.ui.formatVolumeTick
import com.example.powerlifter_companion.ui.setsText
import com.example.powerlifter_companion.util.VolumeTrends
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeTrendsTest {

    private fun work(week: Int, sets: Int, reps: Int, weight: Float?, muscle: MuscleGroup? = MuscleGroup.QUADS) =
        LoggedWork("any", muscle, "Block", week, week * 1000L, sets, reps, weight, rpe = null)

    private fun progress(week: Int, planned: Int, logged: Int) =
        WeekProgress(week * 1000L, planned, logged)

    @Test
    fun addsUpVolumeAndSets() {
        val week = VolumeTrends.weekly(
            listOf(
                work(1, 5, 5, 100f),
                work(1, 3, 10, 40f, MuscleGroup.BACK),
                // No weight entered: counts as sets, adds no volume.
                work(1, 3, 12, null, MuscleGroup.BACK)
            ),
            listOf(progress(1, 1, 1))
        ).single()

        assertEquals(3700f, week.volumeKg)
        assertEquals(mapOf(MuscleGroup.QUADS to 5, MuscleGroup.BACK to 6), week.setsByMuscle)
    }

    @Test
    fun unfinishedNewestWeekIsNotCompared() {
        val weeks = VolumeTrends.weekly(
            listOf(work(3, 1, 5, 100f), work(1, 4, 5, 100f), work(2, 4, 5, 110f)),
            // Week 1 has a workout that was never logged, but it's over.
            listOf(progress(1, 3, 2), progress(2, 3, 3), progress(3, 3, 1))
        )
        val finished = VolumeTrends.finished(weeks)

        assertEquals(listOf(1, 2), finished.map { it.weekNumber })
        assertEquals("Up 10% vs week 1", VolumeTrends.changeText(finished))
        assertNull(VolumeTrends.changeText(finished.take(1)))
    }

    @Test
    fun labels() {
        assertEquals("7.5k", formatVolumeTick(7500f))
        assertEquals("30k", formatVolumeTick(30000f))
        assertEquals("500", formatVolumeTick(500f))
        assertEquals("12 sets (+2)", setsText(12, 10))
        assertEquals("1 set (same)", setsText(1, 1))
        assertEquals("12 sets", setsText(12, null))
    }
}
