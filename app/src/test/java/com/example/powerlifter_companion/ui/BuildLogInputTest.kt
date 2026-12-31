package com.example.powerlifter_companion.ui

import com.example.powerlifter_companion.data.ExerciseLogInput
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildLogInputTest {

    private val planned = Exercise(
        exerciseID = 7,
        workoutId = 1L,
        exerciseDefinition = 1,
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
            ExerciseLogInput(7, status, null, null, null, null),
            log(ExerciseEntryState(status = status, actualSets = "3", actualWeight = "90"))
        )
    }

    @Test
    fun modifiedSavesTypedSetsAndKeepsPlanForBlanks() {
        val status = ExerciseLogStatus.MODIFIED
        assertEquals(
            ExerciseLogInput(7, status, 3, 3, 100f, 8f),
            log(ExerciseEntryState(status = status, actualSets = "3"))
        )
    }

    @Test
    fun modifiedSavesEveryTypedField() {
        val status = ExerciseLogStatus.MODIFIED
        assertEquals(
            ExerciseLogInput(7, status, 4, 2, 97.5f, 9.5f),
            log(ExerciseEntryState(status, "4", "2", "97.5", "9.5"))
        )
    }

    @Test
    fun asPlannedSavesThePlan() {
        val status = ExerciseLogStatus.COMPLETED_AS_PLANNED
        assertEquals(ExerciseLogInput(7, status, 5, 3, 100f, 8f), log(ExerciseEntryState()))
    }
}
