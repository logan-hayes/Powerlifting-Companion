package com.example.powerlifter_companion

import com.example.powerlifter_companion.data.PlannedExercise
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.util.BlockCompliance
import com.example.powerlifter_companion.util.Compliance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComplianceTest {

    private val asPlanned = ExerciseLogStatus.COMPLETED_AS_PLANNED
    private val modified = ExerciseLogStatus.MODIFIED

    /** Planned 5 x 5 at 100 kg. A null status means not logged. */
    private fun row(
        week: Int,
        workout: String,
        status: ExerciseLogStatus?,
        sets: Int? = 5,
        block: String = "A",
        isLogged: Boolean = status != null
    ) = PlannedExercise(
        blockId = block,
        blockName = "Block $block",
        weekNumber = week,
        weekOf = week * 1000L,
        workoutId = "$block$week$workout",
        isLogged = isLogged,
        completedAsPlanned = if (isLogged) true else null,
        exerciseId = "exercise",
        plannedSets = 5,
        plannedReps = 5,
        plannedWeight = 100f,
        status = status,
        actualSets = if (status == null || status == ExerciseLogStatus.SKIPPED) null else sets,
        actualReps = if (status == null || status == ExerciseLogStatus.SKIPPED) null else 5,
        actualWeight = if (status == null || status == ExerciseLogStatus.SKIPPED) null else 100f
    )

    @Test
    fun countsWorkoutsAndLifts() {
        val result = Compliance.forCurrentBlock(
            listOf(
                // As written, though one lift was logged as Modified for its RPE.
                row(1, "mon", asPlanned), row(1, "mon", modified),
                // One lift cut to 3 sets, one skipped.
                row(1, "wed", modified, sets = 3), row(1, "wed", ExerciseLogStatus.SKIPPED),
                // Never logged, and week 2 has started: missed.
                row(1, "fri", null),
                row(2, "mon", asPlanned),
                // Later this week and next week: not due yet.
                row(2, "wed", null),
                row(3, "mon", null)
            )
        )
        assertEquals(BlockCompliance("Block A", 4, 2, liftsAdjusted = 1, liftsMissed = 2), result)
        assertEquals(50, result!!.percent)
    }

    @Test
    fun usesTheBlockLoggedMostRecently() {
        val result = Compliance.forCurrentBlock(
            listOf(row(1, "mon", ExerciseLogStatus.SKIPPED), row(5, "mon", asPlanned, block = "B"))
        )
        assertEquals("Block B", result!!.blockName)
        assertEquals(100, result.percent)
    }

    @Test
    fun exerciseAddedAfterLoggingIsIgnored() {
        val result = Compliance.forCurrentBlock(
            listOf(row(1, "mon", asPlanned), row(1, "mon", null, isLogged = true))
        )
        assertEquals(BlockCompliance("Block A", 1, 1, liftsAdjusted = 0, liftsMissed = 0), result)
    }

    @Test
    fun nothingLoggedYet() {
        assertNull(Compliance.forCurrentBlock(listOf(row(1, "mon", null))))
    }
}
