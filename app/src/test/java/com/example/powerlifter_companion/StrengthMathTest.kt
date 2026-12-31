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
    fun parsesTypedWeights() {
        assertEquals(102.5f, WeightUnit.KG.parseToKg("102.5"))
        assertEquals(102.5f, WeightUnit.KG.parseToKg("102,5"))
        assertEquals(100f, WeightUnit.LB.parseToKg("220.462")!!, 0.001f)
        assertNull(WeightUnit.LB.parseToKg(""))
        assertNull(WeightUnit.LB.parseToKg("1.2.3"))
        assertNull(WeightUnit.LB.parseToKg("-5"))
    }

    @Test
    fun epleyEstimate() {
        assertEquals(262.5f, StrengthMath.estimateOneRepMax(225f, 5)!!, 0.01f)
        assertEquals(225f, StrengthMath.estimateOneRepMax(225f, 1)!!, 0f)
        assertNull(StrengthMath.estimateOneRepMax(225f, 11))
        assertNull(StrengthMath.estimateOneRepMax(null, 5))
    }

    @Test
    fun dotsMatchesPolynomialWorkedByHand() {
        // 100 kg male: denominator 812.32; 60 kg female: denominator 451.04
        assertEquals(369.3, StrengthMath.dots(Sex.MALE, 100f, 600f), 0.1)
        assertEquals(443.4, StrengthMath.dots(Sex.FEMALE, 60f, 400f), 0.1)
    }
}
