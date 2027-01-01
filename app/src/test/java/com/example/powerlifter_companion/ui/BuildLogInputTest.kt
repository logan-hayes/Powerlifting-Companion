package com.example.powerlifter_companion.ui

import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.ExerciseLogInput
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseLog
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildLogInputTest {

    private val planned = Exercise(
        exerciseID = "ex",
        workoutId = "w",
        exerciseDefinition = "def",
        sets = 5,
        reps = 3,
        weight = 100f,
        rpe = 8f,
        notes = null,
        targetWeight = null,
        maxPercentage = null
    )

    private fun log(entry: ExerciseEntryState) = buildLogInput(planned, entry, WeightUnit.KG)

    @Test
    fun skippedSavesNoNumbersEvenIfSomeWereTyped() {
        val status = ExerciseLogStatus.SKIPPED
        assertEquals(
            ExerciseLogInput("ex", status, null, null, null, null),
            log(ExerciseEntryState(status = status, actualSets = "3", actualWeight = "90"))
        )
    }

    @Test
    fun modifiedSavesTypedSetsAndKeepsPlanForBlanks() {
        val status = ExerciseLogStatus.MODIFIED
        assertEquals(
            ExerciseLogInput("ex", status, 3, 3, 100f, 8f),
            log(ExerciseEntryState(status = status, actualSets = "3"))
        )
    }

    @Test
    fun modifiedSavesEveryTypedField() {
        val status = ExerciseLogStatus.MODIFIED
        assertEquals(
            ExerciseLogInput("ex", status, 4, 2, 97.5f, 9.5f),
            log(ExerciseEntryState(status, "4", "2", "97.5", "9.5"))
        )
    }

    @Test
    fun asPlannedSavesThePlan() {
        val status = ExerciseLogStatus.COMPLETED_AS_PLANNED
        assertEquals(ExerciseLogInput("ex", status, 5, 3, 100f, 8f), log(ExerciseEntryState()))
    }

    private fun savedLog(status: ExerciseLogStatus, sets: Int?, reps: Int?, weight: Float?, rpe: Float?) =
        ExerciseLog("log", "post", "ex", status, sets, reps, weight, rpe)

    @Test
    fun editingWithoutChangesSavesTheSameLogInEitherUnit() {
        val logs = listOf(
            savedLog(ExerciseLogStatus.COMPLETED_AS_PLANNED, 5, 3, 100f, 8f),
            savedLog(ExerciseLogStatus.MODIFIED, 3, 2, 102.5f, 9.5f),
            savedLog(ExerciseLogStatus.MODIFIED, 3, 2, WeightUnit.LB.toKg(137.5f), 7f),
            savedLog(ExerciseLogStatus.SKIPPED, null, null, null, null)
        )
        for (unit in WeightUnit.entries) for (log in logs) {
            assertEquals(
                ExerciseLogInput(
                    "ex", log.status, log.actualSets, log.actualReps, log.actualWeight, log.actualRpe
                ),
                buildLogInput(planned, log.toEntryState(planned, unit), unit)
            )
        }
    }

    @Test
    fun changingThePlanLaterDoesNotRewriteWhatWasLogged() {
        val entry = savedLog(ExerciseLogStatus.COMPLETED_AS_PLANNED, 5, 3, 90f, 8f)
            .toEntryState(planned, WeightUnit.LB)
        assertEquals(
            ExerciseLogInput("ex", ExerciseLogStatus.MODIFIED, 5, 3, 90f, 8f),
            buildLogInput(planned, entry, WeightUnit.LB)
        )
    }

    @Test
    fun mainLiftsCanBeAsPlannedWithADifferentRpe() {
        val asPlanned = ExerciseLogStatus.COMPLETED_AS_PLANNED
        val squat = planned.copy(exerciseDefinition = CompetitionLift.SQUAT.definitionId)
        val harder = ExerciseLogInput("ex", asPlanned, 5, 3, 100f, 9.5f)

        assertEquals(
            harder,
            buildLogInput(squat, ExerciseEntryState(actualRpe = "9.5"), WeightUnit.KG)
        )
        // Reopening and saving the log keeps it.
        val reopened = savedLog(asPlanned, 5, 3, 100f, 9.5f).toEntryState(squat, WeightUnit.KG)
        assertEquals(harder, buildLogInput(squat, reopened, WeightUnit.KG))
        // Other lifts aren't asked, so an RPE left over in the form is ignored.
        assertEquals(8f, log(ExerciseEntryState(actualRpe = "9.5")).actualRpe)
    }

    @Test
    fun editingTheWeightReplacesTheLoggedOne() {
        val entry = savedLog(ExerciseLogStatus.MODIFIED, 3, 2, 102.5f, 9f)
            .toEntryState(planned, WeightUnit.KG)
            .copy(actualWeight = "105")
        assertEquals(105f, log(entry).actualWeight)
    }
}
