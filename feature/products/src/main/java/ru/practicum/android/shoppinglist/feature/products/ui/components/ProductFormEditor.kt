package ru.practicum.android.shoppinglist.feature.products.ui.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.component.OutlinedFormField
import ru.practicum.android.shoppinglist.core.designsystem.format.labelRes
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.QuantityRules
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductDraft
import ru.practicum.android.shoppinglist.feature.products.presentation.decreaseQuantity
import ru.practicum.android.shoppinglist.feature.products.presentation.increaseQuantity
import ru.practicum.android.shoppinglist.feature.products.presentation.parseQuantity
import ru.practicum.android.shoppinglist.feature.products.presentation.sanitizeQuantityInput
import ru.practicum.android.shoppinglist.feature.products.presentation.selectUnit
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

private const val DRAG_HANDLE_RADIUS_PERCENT = 50
private const val BUTTON_ON_SURFACE_ALPHA = 0.12f
private const val DISABLED_ICON_ALPHA = 0.38f
private const val FIELDS_IN_NARROW_ROW = 2

/** Ниже этой ширины поля рядом с кнопками обрезают подписи и единицы. Для обычного размера шрифта. */
private val singleRowMinWidth = 280.dp

/**
 * Содержимое нижнего листа товара.
 *
 * Фон, скругление, отступ под системную навигацию и подъём над клавиатурой
 * уже задаёт ProductEditorFabHost, поэтому здесь нет собственного Surface.
 *
 * Количество, которое не разбирается как число или не больше нуля, подсвечивает
 * поле и показывает сообщение под строкой полей. Кнопка «−» неактивна, пока
 * количество не больше минимума для выбранной единицы измерения.
 *
 * @param draft текущий черновик товара.
 * @param onDraftChange вызывается с изменённым черновиком.
 * @param autoFocus запрашивать ли фокус и показывать клавиатуру при показе листа.
 */
@Composable
internal fun ProductFormEditor(
    draft: ProductDraft,
    onDraftChange: (ProductDraft) -> Unit,
    autoFocus: Boolean = true,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val nameFocusRequester = remember { FocusRequester() }
    val quantityFocusRequester = remember { FocusRequester() }
    var isUnitMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val quantity = draft.parseQuantity()

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            nameFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacing16),
    ) {
        SheetDragHandle()
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
        ) {
            FormSheetNameField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                focusRequester = nameFocusRequester,
                onNext = { quantityFocusRequester.requestFocus() },
            )
            Spacer(modifier = Modifier.height(Dimens.spacing16))
            FormFieldsRow(
                draft = draft,
                quantity = quantity,
                onDraftChange = onDraftChange,
                quantityFocusRequester = quantityFocusRequester,
                isUnitMenuExpanded = isUnitMenuExpanded,
                onUnitMenuExpandedChange = { isUnitMenuExpanded = it },
            )
            if (quantity == null) {
                QuantityError()
            }
            Spacer(modifier = Modifier.height(Dimens.spacing16))
        }

    }
}

/**
 * Строка количества, единиц и кнопок шага. На узком экране и при крупном шрифте
 * кнопки переносятся под поля.
 *
 * «Плюс» активен всегда, «минус» — только пока количество больше минимума
 * для выбранной единицы. Неверное количество подсвечивает поле и делает
 * «минус» неактивным.
 *
 * @param draft черновик товара.
 * @param quantity разобранное количество или `null`, если оно неверное.
 * @param onDraftChange вызывается с изменённым черновиком.
 * @param quantityFocusRequester фокус для поля количества.
 * @param isUnitMenuExpanded открыт ли список единиц.
 * @param onUnitMenuExpandedChange запрос на открытие или закрытие списка единиц.
 */
@Composable
private fun FormFieldsRow(
    draft: ProductDraft,
    quantity: Double?,
    onDraftChange: (ProductDraft) -> Unit,
    quantityFocusRequester: FocusRequester,
    isUnitMenuExpanded: Boolean,
    onUnitMenuExpandedChange: (Boolean) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isNarrow = maxWidth < singleRowMinWidth * LocalDensity.current.fontScale
        // Меняется только расположение, а не дерево, поэтому поле не теряет фокус
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = fieldLabelTopPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacing16, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(fieldLabelTopPadding),
            itemVerticalAlignment = Alignment.CenterVertically,
            maxItemsInEachRow = if (isNarrow) FIELDS_IN_NARROW_ROW else Int.MAX_VALUE,
        ) {
            QuantityField(
                value = draft.quantity,
                isError = quantity == null,
                onValueChange = { onDraftChange(draft.copy(quantity = sanitizeQuantityInput(it))) },
                focusRequester = quantityFocusRequester,
                modifier = Modifier.weight(1f),
            )
            UnitDropdown(
                selectedUnit = draft.unit,
                expanded = isUnitMenuExpanded,
                onExpandedChange = onUnitMenuExpandedChange,
                onUnitSelect = { unit -> onDraftChange(draft.selectUnit(unit)) },
                modifier = Modifier.weight(1f),
            )
            QuantityButtons(draft = draft, quantity = quantity, onDraftChange = onDraftChange)
        }
    }
}

/** Кнопки шага количества: «минус» и «плюс». */
@Composable
private fun QuantityButtons(
    draft: ProductDraft,
    quantity: Double?,
    onDraftChange: (ProductDraft) -> Unit,
) {
    Row {
        QuantityButton(
            iconRes = DesignSystemR.drawable.ic_minus_24,
            description = stringResource(R.string.products_cd_minus),
            enabled = quantity != null && quantity > QuantityRules.min(draft.unit),
            onClick = { onDraftChange(draft.decreaseQuantity()) },
        )
        QuantityButton(
            iconRes = DesignSystemR.drawable.ic_plus_24,
            description = stringResource(R.string.products_cd_plus),
            enabled = true,
            onClick = { onDraftChange(draft.increaseQuantity()) },
        )
    }
}

@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.spacing16),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = Dimens.sheetDragHandleWidth,
                    height = Dimens.sheetDragHandleHeight,
                )
                .background(
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(percent = DRAG_HANDLE_RADIUS_PERCENT),
                ),
        )
    }
}

/**
 * Выпадающий список единиц измерения.
 *
 * Открытие списка скрывает клавиатуру, выбор единицы сразу обновляет черновик.
 *
 * @param selectedUnit текущая единица или `null`.
 * @param expanded открыт ли список.
 * @param onExpandedChange запрос на открытие или закрытие списка.
 * @param onUnitSelect выбранная единица.
 * @param modifier внешний модификатор.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    selectedUnit: MeasureUnit?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onUnitSelect: (MeasureUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { isExpanded ->
            onExpandedChange(isExpanded)
            if (isExpanded) keyboardController?.hide()
        },
        modifier = modifier,
    ) {
        UnitDropdownField(
            selectedUnit = selectedUnit,
            expanded = expanded,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            MeasureUnit.entries.forEach { unit ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(unit.labelRes)) },
                    onClick = {
                        onExpandedChange(false)
                        onUnitSelect(unit)
                    },
                )
            }
        }
    }
}

/**
 * Закрытое поле единиц: показывает выбранную единицу и стрелку списка.
 *
 * Поле только для чтения: нажатие открывает список, ввод в нём запрещён.
 *
 * @param selectedUnit текущая единица или `null`.
 * @param expanded открыт ли список; от этого зависит поворот стрелки.
 * @param modifier внешний модификатор.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdownField(
    selectedUnit: MeasureUnit?,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val text = selectedUnit?.let { stringResource(it.labelRes) } ?: ""
    OutlinedFormField(
        value = text,
        onValueChange = {},
        label = stringResource(R.string.products_units),
        placeholder = stringResource(R.string.products_units),
        modifier = modifier,
        readOnly = true,
        trailingIcon = {
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        },
    )
}

/**
 * Круглая кнопка шага количества.
 *
 * В неактивном состоянии не принимает нажатия и рисует приглушённую подложку.
 * Размеры и цвета совпадают с `IconCircle`, но доступность кнопки управляется
 * состоянием `enabled`.
 *
 * @param iconRes иконка кнопки.
 * @param description описание для TalkBack.
 * @param enabled активна ли кнопка.
 * @param modifier внешний модификатор.
 * @param onClick действие по нажатию.
 */
@Composable
private fun QuantityButton(
    @DrawableRes iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = DISABLED_ICON_ALPHA)
    }
    val circleColor = if (enabled) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = BUTTON_ON_SURFACE_ALPHA)
    }
    Box(
        modifier = modifier
            .size(Dimens.iconButtonSize)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = tint),
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.iconCircleSize)
                .background(circleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(Dimens.iconSize),
            )
        }
    }
}

/** Сообщение под строкой полей, если количество неверное. */
@Composable
private fun QuantityError() {
    Text(
        text = stringResource(R.string.products_quantity_error),
        modifier = Modifier.padding(top = Dimens.spacing4),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 412,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductFormEditorPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ProductFormEditor(
                draft = ProductDraft(name = "Молоко", quantity = "2", unit = MeasureUnit.LITER),
                onDraftChange = {},
                autoFocus = false,
            )
        }
    }
}
