package ru.practicum.android.shoppinglist.feature.products.ui.components

import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens

/** Ниже этой высоты над листом нет места для FAB: поле ввода ушло бы под клавиатуру. */
private val compactMaxHeight = 240.dp

/**
 * Раскладка снекбара, FAB и листа, дети в этом порядке. Обычно FAB стоит над листом,
 * а при малой высоте - справа от него.
 *
 * @param isEditorOpen открыт лист или нет.
 * @param dockInset отступ под FAB, когда лист закрыт.
 */
internal fun fabWithSheetMeasurePolicy(isEditorOpen: Boolean, dockInset: Dp) =
    MeasurePolicy { (snackbar, fab, sheet), constraints ->
        val slots = FabWithSheetSlots(snackbar, fab, sheet)
        if (isEditorOpen && constraints.maxHeight < compactMaxHeight.roundToPx()) {
            placeFabBesideSheet(slots, constraints)
        } else {
            placeFabAboveSheet(slots, constraints, dockInset)
        }
    }

private class FabWithSheetSlots(
    val snackbar: Measurable,
    val fab: Measurable,
    val sheet: Measurable,
)

/** Обычная раскладка: снекбар и FAB в ряд, под ними лист. */
private fun MeasureScope.placeFabAboveSheet(
    slots: FabWithSheetSlots,
    constraints: Constraints,
    dockInset: Dp,
): MeasureResult {
    val width = constraints.maxWidth
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val endMargin = Dimens.fabMarginHorizontal.roundToPx()
    val fab = slots.fab.measure(loose)
    val snackbar = slots.snackbar.measure(
        loose.copy(maxWidth = (width - fab.width - endMargin).coerceAtLeast(0)),
    )
    val rowHeight = maxOf(fab.height, snackbar.height)
    val sheetTop = rowHeight + Dimens.fabMarginBottom.roundToPx()
    val dock = dockInset.roundToPx()
    val sheet = slots.sheet.measure(
        loose.copy(maxHeight = (constraints.maxHeight - sheetTop - dock).coerceAtLeast(0)),
    )
    return layout(width, sheetTop + sheet.height + dock) {
        snackbar.placeRelative(0, (rowHeight - snackbar.height) / 2)
        fab.placeRelative(width - endMargin - fab.width, (rowHeight - fab.height) / 2)
        sheet.placeRelative(0, sheetTop)
    }
}

/** Раскладка для малой высоты: лист и FAB рядом, снекбар поверх листа. */
private fun MeasureScope.placeFabBesideSheet(
    slots: FabWithSheetSlots,
    constraints: Constraints,
): MeasureResult {
    val width = constraints.maxWidth
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val margin = Dimens.fabMarginHorizontal.roundToPx()
    val fab = slots.fab.measure(loose)
    val sheetConstraints = loose.copy(maxWidth = (width - fab.width - margin * 2).coerceAtLeast(0))
    val sheet = slots.sheet.measure(sheetConstraints)
    val snackbar = slots.snackbar.measure(sheetConstraints)
    val height = maxOf(fab.height, sheet.height)
    return layout(width, height) {
        sheet.placeRelative(0, height - sheet.height)
        fab.placeRelative(width - margin - fab.width, (height - fab.height) / 2)
        snackbar.placeRelative(0, height - snackbar.height, zIndex = 1f)
    }
}
