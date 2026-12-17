package com.eugene.lift.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FfmiCalculatorTest {

    @Test
    fun `180cm 80kg 12pct male yields matching raw and normalized FFMI`() {
        val result = FfmiCalculator.calculate(
            weightKg = 80.0,
            heightCm = 180.0,
            bodyFatPercent = 12.0,
            referenceSex = FfmiReferenceSex.MALE
        )
        assertNotNull(result)
        result!!
        assertEquals(70.4, result.leanMassKg, 0.05)
        assertEquals(9.6, result.fatMassKg, 0.05)
        assertEquals(21.7, result.ffmi, 0.05)
        assertEquals(21.7, result.normalizedFfmi, 0.05)
        assertEquals(FfmiCategory.ABOVE_AVERAGE, result.category)
    }

    @Test
    fun `height normalization adjusts up for taller and down for shorter lifters`() {
        val tall = FfmiCalculator.calculate(90.0, 190.0, 12.0, FfmiReferenceSex.MALE)!!
        assertTrue(tall.ffmi > tall.normalizedFfmi)

        val short = FfmiCalculator.calculate(70.0, 170.0, 12.0, FfmiReferenceSex.MALE)!!
        assertTrue(short.normalizedFfmi > short.ffmi)
    }

    @Test
    fun `female reference scale classifies appropriately`() {
        val athleticFemale = FfmiCalculator.calculate(62.0, 168.0, 18.0, FfmiReferenceSex.FEMALE)!!
        assertEquals(FfmiCategory.ATHLETIC, athleticFemale.category)

        val eliteFemale = FfmiCalculator.calculate(72.0, 165.0, 16.0, FfmiReferenceSex.FEMALE)!!
        assertEquals(FfmiCategory.ELITE_NATURAL_LIMIT, eliteFemale.category)
    }

    @Test
    fun `feetInchesToCm converts accurately`() {
        assertEquals(177.8, FfmiCalculator.feetInchesToCm(5, 10.0), 0.05)
    }

    @Test
    fun `invalid inputs return null safely`() {
        assertNull(FfmiCalculator.calculate(10.0, 175.0, 15.0, FfmiReferenceSex.MALE))
        assertNull(FfmiCalculator.calculate(80.0, 80.0, 15.0, FfmiReferenceSex.MALE))
        assertNull(FfmiCalculator.calculate(80.0, 175.0, 1.0, FfmiReferenceSex.MALE))
        assertNull(FfmiCalculator.calculate(80.0, 175.0, 80.0, FfmiReferenceSex.MALE))
        assertNull(FfmiCalculator.calculate(Double.NaN, 175.0, 15.0, FfmiReferenceSex.MALE))
    }
}
