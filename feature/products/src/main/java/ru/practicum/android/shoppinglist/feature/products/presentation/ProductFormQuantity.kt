package ru.practicum.android.shoppinglist.feature.products.presentation

import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.QuantityRules
import java.math.BigDecimal

private const val MAX_INTEGER_DIGITS = 6
private const val MAX_FRACTION_DIGITS = 3

/**
 * Оставляет в ручном вводе только цифры и один десятичный разделитель.
 * Точка заменяется на запятую, ведущие нули убираются,
 * дробная часть ограничивается тремя знаками.
 *
 * Пустая строка допустима: существующий parseQuantity() превратит её в 1.
 */
internal fun sanitizeQuantityInput(input: String): String {
    val normalized = input.replace('.', ',')
    val separatorIndex = normalized.indexOf(',')
    val hasSeparator = separatorIndex >= 0
    val integerSource = (if (hasSeparator) normalized.substring(0, separatorIndex) else normalized)
        .filter(Char::isDigit)
    val integerPart = integerSource.trimStart('0').ifEmpty { "0" }.take(MAX_INTEGER_DIGITS)

    return when {
        integerSource.isEmpty() && !hasSeparator -> ""
        !hasSeparator -> integerPart
        else -> {
            val fractionPart = normalized.substring(separatorIndex + 1)
                .filter(Char::isDigit)
                .take(MAX_FRACTION_DIGITS)
            "$integerPart,$fractionPart"
        }
    }
}

internal fun ProductDraft.increaseQuantity(): ProductDraft {
    val current = parseQuantity()
    val next = if (current == null) {
        QuantityRules.min(unit)
    } else {
        QuantityRules.increase(current, unit)
    }
    return copy(quantity = formatQuantity(next))
}

internal fun ProductDraft.decreaseQuantity(): ProductDraft {
    val current = parseQuantity() ?: QuantityRules.min(unit)
    return copy(quantity = formatQuantity(QuantityRules.decrease(current, unit)))
}

internal fun ProductDraft.selectUnit(newUnit: MeasureUnit): ProductDraft {
    val current = parseQuantity() ?: QuantityRules.min(newUnit)
    return copy(
        unit = newUnit,
        quantity = formatQuantity(maxOf(current, QuantityRules.min(newUnit))),
    )
}

private fun formatQuantity(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.', ',')
