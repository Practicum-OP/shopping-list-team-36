package ru.practicum.android.shoppinglist.core.designsystem.format

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

@get:StringRes
val MeasureUnit.labelRes: Int
    get() = when (this) {
        MeasureUnit.PIECE -> R.string.unit_piece
        MeasureUnit.KILOGRAM -> R.string.unit_kilogram
        MeasureUnit.LITER -> R.string.unit_liter
        MeasureUnit.MILLILITER -> R.string.unit_milliliter
        MeasureUnit.GRAM -> R.string.unit_gram
        MeasureUnit.PACK -> R.string.unit_pack
        MeasureUnit.PACKET -> R.string.unit_packet
    }

fun formatQuantityNumber(quantity: Double): String = DecimalFormat(
    "0.##",
    DecimalFormatSymbols().apply { decimalSeparator = ',' },
).format(quantity)

fun formatQuantity(quantity: Double, unitLabel: String?): String? {
    if (quantity <= 0.0) return null
    val number = formatQuantityNumber(quantity)
    return if (unitLabel.isNullOrBlank()) number else "$number $unitLabel"
}

@Composable
fun quantityText(quantity: Double, unit: MeasureUnit?): String? =
    formatQuantity(quantity, unit?.let { stringResource(it.labelRes) })
