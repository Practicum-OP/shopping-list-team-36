package ru.practicum.android.shoppinglist.feature.products.ui.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.component.IconCircle
import ru.practicum.android.shoppinglist.core.designsystem.icon.drawableRes
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductDraft
import ru.practicum.android.shoppinglist.feature.products.presentation.decreaseQuantity
import ru.practicum.android.shoppinglist.feature.products.presentation.increaseQuantity
import ru.practicum.android.shoppinglist.feature.products.presentation.sanitizeQuantityInput
import ru.practicum.android.shoppinglist.feature.products.presentation.selectUnit
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

private val labelBackgroundPadding = 4.dp
private val fieldFocusedBorderThickness = 3.dp
private val fieldCornerRadius = 4.dp

private const val DRAG_HANDLE_RADIUS_PERCENT = 50
private const val BUTTON_ON_SURFACE_ALPHA = 0.12f

private val formUnits = listOf(
    MeasureUnit.PIECE,
    MeasureUnit.KILOGRAM,
    MeasureUnit.GRAM,
    MeasureUnit.LITER,
    MeasureUnit.MILLILITER,
    MeasureUnit.PACK,
    MeasureUnit.PACKET,
)

/**
 * Содержимое нижнего листа товара.
 *
 * Фон, скругление, отступ под системную навигацию и подъём над клавиатурой
 * уже задаёт ProductEditorFabHost, поэтому здесь нет собственного Surface.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProductFormEditor(
    draft: ProductDraft,
    onDraftChange: (ProductDraft) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = true,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val nameFocusRequester = remember { FocusRequester() }
    val quantityFocusRequester = remember { FocusRequester() }
    var isUnitMenuExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            nameFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spacing16),
    ) {
        SheetDragHandle()
        FormSheetNameField(
            value = draft.name,
            onValueChange = { onDraftChange(draft.copy(name = it)) },
            focusRequester = nameFocusRequester,
            onNext = { quantityFocusRequester.requestFocus() },
        )
        Spacer(modifier = Modifier.height(Dimens.spacing16))
        FormFieldsRow(
            draft = draft,
            onDraftChange = onDraftChange,
            quantityFocusRequester = quantityFocusRequester,
            isUnitMenuExpanded = isUnitMenuExpanded,
            onUnitMenuExpandedChange = { isUnitMenuExpanded = it },
        )
        Spacer(modifier = Modifier.height(Dimens.spacing16))
    }

}

@Composable
private fun FormFieldsRow(
    draft: ProductDraft,
    onDraftChange: (ProductDraft) -> Unit,
    quantityFocusRequester: FocusRequester,
    isUnitMenuExpanded: Boolean,
    onUnitMenuExpandedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacing16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuantityField(
            value = draft.quantity,
            onValueChange = { onDraftChange(draft.copy(quantity = sanitizeQuantityInput(it))) },
            focusRequester = quantityFocusRequester,
            modifier = Modifier.weight(1f),
        )
        UnitDropdown(
            selectedUnit = draft.unit,
            expanded = isUnitMenuExpanded,
            onExpandedChange = onUnitMenuExpandedChange,
            onUnitSelected = { unit -> onDraftChange(draft.selectUnit(unit)) },
            modifier = Modifier.weight(1f),
        )
        Row(

        ) {
            QuantityButton(
                iconRes = DesignSystemR.drawable.ic_minus_24,
                description = stringResource(R.string.products_cd_minus),
                enable = false,
                modifier = Modifier,
                onClick = { onDraftChange(draft.decreaseQuantity()) },
            )
            QuantityButton(
                iconRes = DesignSystemR.drawable.ic_plus_24,
                description = stringResource(R.string.products_cd_plus),
                enable = true,
                modifier = Modifier,
                onClick = { onDraftChange(draft.increaseQuantity()) },
            )
        }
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
 * Outlined-поле по макету. Собрано на `BasicTextField`, потому что у `OutlinedTextField`
 * рамка в фокусе всегда 2 dp, а в макете 3 dp.
 */
@Composable
private fun FormSheetNameField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        singleLine = true,
        interactionSource = interactionSource,

        ) { innerTextField ->
        ListTitleFieldDecoration(
            text = value,
            labelRes = R.string.products_product,
            placeholderTextRes = R.string.products_add_new_product,
            innerTextField = innerTextField,
            interactionSource = interactionSource,
        )
    }
}

@Composable
private fun QuantityField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val interactionSource = remember { MutableInteractionSource() }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .focusRequester(focusRequester),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
        ),
        singleLine = true,
        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
        interactionSource = interactionSource,
    ) { innerTextField ->
        ListTitleFieldDecoration(
            text = value,
            labelRes = R.string.products_quantity,
            placeholderTextRes = R.string.products_quantity,
            innerTextField = innerTextField,
            interactionSource = interactionSource,
        )
    }
}


@Composable
private fun ListTitleFieldDecoration(
    text: String,
    @StringRes labelRes: Int,
    @StringRes placeholderTextRes: Int,
    innerTextField: @Composable () -> Unit,
    interactionSource: MutableInteractionSource,
) {
    val colors = listTitleFieldColors()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isLabelFloating = isFocused || text.isNotEmpty()
    val labelBackground = MaterialTheme.colorScheme.surface

    OutlinedTextFieldDefaults.DecorationBox(
        value = text,
        innerTextField = innerTextField,
        enabled = true,
        singleLine = true,
        visualTransformation = VisualTransformation.None,
        interactionSource = interactionSource,
        label = {
            Text(
                text = stringResource(labelRes),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.labelBackground(visible = isLabelFloating, color = labelBackground),
            )
        },
        placeholder = {
            Text(
                text = stringResource(placeholderTextRes),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        colors = colors,
        container = {
            OutlinedTextFieldDefaults.Container(
                enabled = true,
                isError = false,
                interactionSource = interactionSource,
                colors = colors,
                shape = RoundedCornerShape(fieldCornerRadius),
                focusedBorderThickness = fieldFocusedBorderThickness,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    selectedUnit: MeasureUnit?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onUnitSelected: (MeasureUnit) -> Unit,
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
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            formUnits.forEach { unit ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(unit.labelRes())) },
                    onClick = {
                        onExpandedChange(false)
                        onUnitSelected(unit)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdownField(
    selectedUnit: MeasureUnit?,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val text = selectedUnit?.let { stringResource(it.labelRes()) } ?: ""
    BasicTextField(
        value = text,
        onValueChange = {},
        modifier = modifier,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        readOnly = true,
        singleLine = true,
        interactionSource = interactionSource,
    ) { innerTextField ->
        ListTitleFieldDecoration(
            text = text,
            labelRes = R.string.products_units,
            placeholderTextRes = R.string.products_units,
            innerTextField = innerTextField,
            interactionSource = interactionSource,
        )
    }
}

@Composable
private fun QuantityButton(
    @DrawableRes iconRes: Int,
    description: String,
    enable: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (enable) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val circleColor = if (enable){
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = BUTTON_ON_SURFACE_ALPHA)
    }
    Box(
        modifier = modifier
            .size(Dimens.iconButtonSize)
            .clip(CircleShape)
            .toggleable(
                value = enable,
                interactionSource = interactionSource,
                indication = ripple(color = tint),
                role = Role.Button,
                onValueChange = { },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        IconCircle(
            iconRes = iconRes,
            onClick = onClick,
            circleColor = circleColor,
            iconTint = tint,
        )
    }
}

@Composable
private fun QuantityError() {
    Text(
        text = stringResource(R.string.products_quantity_error),
        modifier = Modifier.padding(start = Dimens.spacing16, top = Dimens.spacing4),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}

/**
 * Плашка под поднятым лейблом, как в макете. Рисуется шире текста на 4 dp с каждой стороны,
 * не меняя размер лейбла, чтобы вырез в рамке остался прежним.
 */
private fun Modifier.labelBackground(visible: Boolean, color: Color): Modifier = drawBehind {
    if (visible) {
        val horizontalPadding = labelBackgroundPadding.toPx()
        drawRect(
            color = color,
            topLeft = Offset(-horizontalPadding, 0f),
            size = Size(size.width + horizontalPadding * 2, size.height),
        )
    }
}

private fun MeasureUnit.labelRes(): Int = when (this) {
    MeasureUnit.PIECE -> DesignSystemR.string.unit_piece
    MeasureUnit.KILOGRAM -> DesignSystemR.string.unit_kilogram
    MeasureUnit.GRAM -> DesignSystemR.string.unit_gram
    MeasureUnit.LITER -> DesignSystemR.string.unit_liter
    MeasureUnit.MILLILITER -> DesignSystemR.string.unit_milliliter
    MeasureUnit.PACK -> DesignSystemR.string.unit_pack
    MeasureUnit.PACKET -> DesignSystemR.string.unit_packet
}

@Composable
private fun listTitleFieldColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        cursorColor = scheme.secondary,
        focusedBorderColor = scheme.secondary,
        unfocusedBorderColor = scheme.outline,
        focusedLabelColor = scheme.secondary,
        unfocusedLabelColor = scheme.onSurfaceVariant,
        focusedPlaceholderColor = scheme.onSurfaceVariant,
        unfocusedPlaceholderColor = scheme.onSurfaceVariant,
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
private fun ProductFormSheetPreview() {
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
