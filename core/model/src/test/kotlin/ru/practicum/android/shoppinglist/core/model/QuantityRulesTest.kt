package ru.practicum.android.shoppinglist.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class QuantityRulesTest {

    @Test
    fun increaseUsesUnitStep() {
        assertEquals(2.0, QuantityRules.increase(1.0, MeasureUnit.PIECE), DELTA)
        assertEquals(300.0, QuantityRules.increase(250.0, MeasureUnit.GRAM), DELTA)
        assertEquals(1.5, QuantityRules.increase(1.0, MeasureUnit.KILOGRAM), DELTA)
    }

    @Test
    fun withoutUnitStepIsOne() {
        assertEquals(4.0, QuantityRules.increase(3.0, null), DELTA)
        assertEquals(2.0, QuantityRules.decrease(3.0, null), DELTA)
    }

    @Test
    fun decreaseStopsAtMinimum() {
        assertEquals(1.0, QuantityRules.decrease(1.0, MeasureUnit.PIECE), DELTA)
        assertEquals(50.0, QuantityRules.decrease(50.0, MeasureUnit.MILLILITER), DELTA)
        assertEquals(0.5, QuantityRules.decrease(0.5, MeasureUnit.LITER), DELTA)
    }

    @Test
    fun decreaseDoesNotGoBelowMinimum() {
        assertEquals(50.0, QuantityRules.decrease(70.0, MeasureUnit.GRAM), DELTA)
    }

    @Test
    fun decreaseKeepsValueAlreadyBelowMinimum() {
        assertEquals(0.3, QuantityRules.decrease(0.3, MeasureUnit.KILOGRAM), DELTA)
    }

    @Test
    fun fractionalStepsDoNotAccumulateError() {
        var quantity = 0.5
        repeat(times = 7) { quantity = QuantityRules.increase(quantity, MeasureUnit.LITER) }

        assertEquals(4.0, quantity, 0.0)
    }

    private companion object {
        const val DELTA = 1e-9
    }
}
