package ru.practicum.android.shoppinglist.core.model

import kotlin.math.round

object QuantityRules {

    private const val DEFAULT_STEP = 1.0
    private const val PRECISION = 1000.0

    fun step(unit: MeasureUnit?): Double = unit?.step ?: DEFAULT_STEP

    fun min(unit: MeasureUnit?): Double = step(unit)

    fun increase(quantity: Double, unit: MeasureUnit?): Double = normalize(quantity + step(unit))

    fun decrease(quantity: Double, unit: MeasureUnit?): Double {
        val min = min(unit)
        return if (quantity <= min) quantity else normalize(maxOf(min, quantity - step(unit)))
    }

    private fun normalize(value: Double): Double = round(value * PRECISION) / PRECISION
}
