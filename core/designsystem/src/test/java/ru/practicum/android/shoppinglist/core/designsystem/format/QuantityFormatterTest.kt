package ru.practicum.android.shoppinglist.core.designsystem.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityFormatterTest {

    @Test
    fun wholeNumberWithoutFraction() {
        assertEquals("10 шт", formatQuantity(10.0, "шт"))
        assertEquals("250 г", formatQuantity(250.0, "г"))
        assertEquals("1000 мл", formatQuantity(1000.0, "мл"))
    }

    @Test
    fun fractionUsesComma() {
        assertEquals("1,5 кг", formatQuantity(1.5, "кг"))
        assertEquals("0,25 л", formatQuantity(0.25, "л"))
    }

    @Test
    fun floatingErrorIsHidden() {
        assertEquals("0,3 кг", formatQuantity(0.1 + 0.2, "кг"))
    }

    @Test
    fun withoutUnitOnlyNumber() {
        assertEquals("3", formatQuantity(3.0, null))
        assertEquals("3", formatQuantity(3.0, " "))
    }

    @Test
    fun emptyQuantityGivesNothing() {
        assertNull(formatQuantity(0.0, "шт"))
        assertNull(formatQuantity(-1.0, null))
    }
}
