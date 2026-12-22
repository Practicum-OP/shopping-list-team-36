package ru.practicum.android.shoppinglist.feature.products.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import ru.practicum.android.shoppinglist.core.designsystem.component.OutlinedFormField
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.feature.products.R

/**
 * Поле с названием товара.
 *
 * «Далее» на клавиатуре переводит фокус в поле количества.
 *
 * @param value текущее название.
 * @param onValueChange вызывается при вводе.
 * @param focusRequester фокус для поля.
 * @param onNext действие «Далее» на клавиатуре.
 * @param modifier внешний модификатор.
 */
@Composable
internal fun FormSheetNameField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedFormField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.products_product),
        placeholder = stringResource(R.string.products_add_new_product),
        modifier = modifier
            .padding(top = Dimens.spacing8)
            .fillMaxWidth()
            .focusRequester(focusRequester),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
    )
}

/**
 * Поле количества.
 *
 * Открывает десятичную клавиатуру; «Готово» скрывает клавиатуру.
 *
 * @param value введённое количество.
 * @param isError подсвечивать ли поле как ошибочное.
 * @param onValueChange вызывается при вводе.
 * @param focusRequester фокус для поля.
 * @param modifier внешний модификатор.
 */
@Composable
internal fun QuantityField(
    value: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedFormField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.products_quantity),
        placeholder = stringResource(R.string.products_quantity),
        modifier = modifier.focusRequester(focusRequester),
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
    )
}
