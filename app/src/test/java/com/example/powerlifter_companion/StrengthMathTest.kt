package com.example.powerlifter_companion

import com.example.powerlifter_companion.entities.Sex
import com.example.powerlifter_companion.util.StrengthMath
import com.example.powerlifter_companion.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StrengthMathTest {

    @Test
    fun everyPlateLoadSurvivesStorageInKg() {
        for (halfPounds in 0..3000) {
            val pounds = halfPounds / 2f
            val expected = if (pounds % 1f == 0f) pounds.toInt().toString() else pounds.toString()
            assertEquals(expected, WeightUnit.LB.format(WeightUnit.LB.toKg(pounds)))
        }
    }

    @Test
    fun roundsEstimatesToLoadableWeights() {
        assertEquals(405f, WeightUnit.LB.roundEstimate(WeightUnit.LB.toKg(407.3f)))
        assertEquals(185f, WeightUnit.KG.roundEstimate(184.2f))
    }

    @Test
    fun parsesTypedWeights() {
        assertEquals(102.5f, WeightUnit.KG.parseToKg("102.5"))
        assertEquals(102.5f, WeightUnit.KG.parseToKg("102,5"))
        assertEquals(100f, WeightUnit.LB.parseToKg("220.462")!!, 0.001f)
        assertNull(WeightUnit.LB.parseToKg(""))
        assertNull(WeightUnit.LB.parseToKg("1.2.3"))
        assertNull(WeightUnit.LB.parseToKg("-5"))
    }

    @Test
    fun estimateFollowsRpeChart() {
        assertEquals(286.3f, StrengthMath.estimateOneRepMax(225f, 5, 7f)!!, 0.1f)
        assertEquals(400f, StrengthMath.estimateOneRepMax(400f, 1, 10f)!!, 0f)
        // The last set the chart covers.
        assertEquals(156.25f, StrengthMath.estimateOneRepMax(100f, 10, 6.5f)!!, 0.01f)
        // Between 8 (81.1%) and 8.5 (82.4%).
        assertEquals(0.8176f, StrengthMath.percentOfMax(5, 8.25f)!!, 0.0002f)
    }

    @Test
    fun noEstimateOutsideTheChart() {
        assertNull(StrengthMath.estimateOneRepMax(225f, 11, 9f))
        assertNull(StrengthMath.estimateOneRepMax(225f, 10, 6f))
        assertNull(StrengthMath.estimateOneRepMax(225f, 5, 5.5f))
        assertNull(StrengthMath.estimateOneRepMax(225f, 5, null))
        assertNull(StrengthMath.estimateOneRepMax(null, 5, 8f))
    }

    @Test
    fun dotsMatchesPolynomialWorkedByHand() {
        // 100 kg male: denominator 812.32; 60 kg female: denominator 451.04
        assertEquals(369.3, StrengthMath.dots(Sex.MALE, 100f, 600f), 0.1)
        assertEquals(443.4, StrengthMath.dots(Sex.FEMALE, 60f, 400f), 0.1)
    }
}
