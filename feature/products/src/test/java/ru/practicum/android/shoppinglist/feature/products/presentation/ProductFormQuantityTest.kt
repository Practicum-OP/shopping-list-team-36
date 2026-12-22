package ru.practicum.android.shoppinglist.feature.products.presentation

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.MeasureUnit

class ProductFormQuantityTest {

    @Test
    fun sanitizeReplacesDotWithComma() {
        assertEquals("1,5", sanitizeQuantityInput("1.5"))
    }

    @Test
    fun sanitizeKeepsOnlyFirstSeparator() {
        assertEquals("1,56", sanitizeQuantityInput("1,5,6"))
        assertEquals("0,5", sanitizeQuantityInput(".5"))
    }

    @Test
    fun sanitizeStripsLeadingZerosButKeepsZero() {
        assertEquals("12", sanitizeQuantityInput("00012"))
        assertEquals("0", sanitizeQuantityInput("000"))
        assertEquals("0,5", sanitizeQuantityInput("000,5"))
    }

    @Test
    fun sanitizeLimitsIntegerAndFractionDigits() {
        assertEquals("123456", sanitizeQuantityInput("1234567"))
        assertEquals("1,234", sanitizeQuantityInput("1,23456"))
        assertEquals("1,234", sanitizeQuantityInput("1.23456"))
    }

    @Test
    fun sanitizeDropsNonDigitCharacters() {
        assertEquals("123,45", sanitizeQuantityInput("12a3,4b5"))
        assertEquals("", sanitizeQuantityInput("abc"))
    }

    @Test
    fun sanitizeAllowsEmptyValueAndSeparatorOnly() {
        assertEquals("", sanitizeQuantityInput(""))
        assertEquals("0,", sanitizeQuantityInput(","))
        assertEquals("0,", sanitizeQuantityInput("."))
    }

    @Test
    fun increaseUsesUnitStep() {
        assertEquals("2", ProductDraft(quantity = "1").increaseQuantity().quantity)
        assertEquals("1,5", ProductDraft(quantity = "1", unit = MeasureUnit.KILOGRAM).increaseQuantity().quantity)
        assertEquals("300", ProductDraft(quantity = "250", unit = MeasureUnit.GRAM).increaseQuantity().quantity)
    }

    @Test
    fun increaseSetsMinimumWhenQuantityInvalid() {
        assertEquals("1", ProductDraft(quantity = "0", unit = MeasureUnit.PIECE).increaseQuantity().quantity)
        assertEquals("50", ProductDraft(quantity = "0", unit = MeasureUnit.GRAM).increaseQuantity().quantity)
        assertEquals("0,5", ProductDraft(quantity = "abc", unit = MeasureUnit.LITER).increaseQuantity().quantity)
        assertEquals("1", ProductDraft(quantity = "0").increaseQuantity().quantity)
    }

    @Test
    fun decreaseUsesUnitStep() {
        assertEquals("2", ProductDraft(quantity = "3").decreaseQuantity().quantity)
        assertEquals("250", ProductDraft(quantity = "300", unit = MeasureUnit.GRAM).decreaseQuantity().quantity)
        assertEquals("1", ProductDraft(quantity = "1,5", unit = MeasureUnit.KILOGRAM).decreaseQuantity().quantity)
    }

    @Test
    fun decreaseStopsAtMinimumAndKeepsValueBelowMinimum() {
        assertEquals("1", ProductDraft(quantity = "1", unit = MeasureUnit.PIECE).decreaseQuantity().quantity)
        assertEquals("50", ProductDraft(quantity = "50", unit = MeasureUnit.GRAM).decreaseQuantity().quantity)
        assertEquals("0,5", ProductDraft(quantity = "0,5", unit = MeasureUnit.LITER).decreaseQuantity().quantity)
        assertEquals("0,3", ProductDraft(quantity = "0,3", unit = MeasureUnit.KILOGRAM).decreaseQuantity().quantity)
    }

    @Test
    fun decreaseSetsMinimumWhenQuantityInvalid() {
        assertEquals("1", ProductDraft(quantity = "0", unit = MeasureUnit.PIECE).decreaseQuantity().quantity)
        assertEquals("50", ProductDraft(quantity = "0", unit = MeasureUnit.MILLILITER).decreaseQuantity().quantity)
    }

    @Test
    fun selectUnitKeepsQuantityAboveNewMinimum() {
        val draft = ProductDraft(quantity = "50", unit = MeasureUnit.GRAM).selectUnit(MeasureUnit.PIECE)

        assertEquals(MeasureUnit.PIECE, draft.unit)
        assertEquals("50", draft.quantity)
    }

    @Test
    fun selectUnitRaisesQuantityToNewMinimum() {
        val draft = ProductDraft(quantity = "1", unit = MeasureUnit.PIECE).selectUnit(MeasureUnit.GRAM)

        assertEquals(MeasureUnit.GRAM, draft.unit)
        assertEquals("50", draft.quantity)
    }

    @Test
    fun selectUnitUsesMinimumWhenQuantityInvalid() {
        val draft = ProductDraft(quantity = "0", unit = MeasureUnit.PIECE).selectUnit(MeasureUnit.MILLILITER)

        assertEquals(MeasureUnit.MILLILITER, draft.unit)
        assertEquals("50", draft.quantity)
    }

    @Test
    fun selectUnitKeepsCommaDecimalSeparator() {
        val draft = ProductDraft(quantity = "0,3", unit = MeasureUnit.KILOGRAM).selectUnit(MeasureUnit.LITER)

        assertEquals(MeasureUnit.LITER, draft.unit)
        assertEquals("0,5", draft.quantity)
    }
}
