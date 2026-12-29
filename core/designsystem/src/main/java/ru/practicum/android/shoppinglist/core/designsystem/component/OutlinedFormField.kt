package ru.practicum.android.shoppinglist.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val labelBackgroundPadding = 4.dp
private val fieldFocusedBorderThickness = 3.dp
private val fieldCornerRadius = 4.dp

/**
 * Поле формы в рамке по макету: подпись, плейсхолдер и необязательная иконка справа.
 *
 * Собрано на `BasicTextField`, потому что у `OutlinedTextField` рамка в фокусе
 * всегда 2 dp, а в макете 3 dp. Подпись поднимается при фокусе или непустом
 * значении и закрывает линию рамки плашкой цвета поверхности.
 *
 * Курсор сначала стоит в конце текста, его положение переживает поворот экрана.
 *
 * @param value текущий текст поля.
 * @param onValueChange вызывается при каждом изменении текста.
 * @param label подпись поля; видна и у пустого поля.
 * @param placeholder подсказка, пока поле пустое.
 * @param modifier внешний модификатор: вес, отступы, `focusRequester`.
 * @param readOnly запрещает ввод, но оставляет поле фокусируемым.
 * @param isError подсвечивать ли поле как ошибочное, даже если [errorText] не задан.
 * @param keyboardOptions тип клавиатуры и действие IME.
 * @param keyboardActions обработчики действий IME.
 * @param trailingIcon необязательная иконка справа, например стрелка списка.
 * @param visualTransformation преобразование отображаемого текста, например скрытие пароля.
 * @param errorText текст ошибки под полем; `null` или пустая строка - ошибки нет.
 * @param reserveErrorSpace резервировать место под ошибку, чтобы поле не меняло высоту.
 */
@Composable
fun OutlinedFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    errorText: String? = null,
    reserveErrorSpace: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val visibleErrorText = errorText?.takeIf { it.isNotBlank() }
    val fieldModifier = if (visibleErrorText != null) {
        modifier.semantics { error(visibleErrorText) }
    } else {
        modifier
    }
    // Текст задаёт вызывающий код, здесь хранится только положение курсора:
    // BasicTextField со строкой после поворота ставил бы его в начало
    var fieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(value, TextRange(value.length)))
    }
    BasicTextField(
        value = if (fieldValue.text == value) fieldValue else fieldValue.copy(text = value),
        onValueChange = { newValue ->
            fieldValue = newValue
            if (newValue.text != value) onValueChange(newValue.text)
        },
        modifier = fieldModifier,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        readOnly = readOnly,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
    ) { innerTextField ->
        OutlinedFormFieldDecoration(
            text = value,
            label = label,
            placeholder = placeholder,
            innerTextField = innerTextField,
            interactionSource = interactionSource,
            isError = isError || visibleErrorText != null,
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            errorText = visibleErrorText,
            reserveErrorSpace = reserveErrorSpace,
        )
    }
}

@Composable
private fun OutlinedFormFieldDecoration(
    text: String,
    label: String,
    placeholder: String,
    innerTextField: @Composable () -> Unit,
    interactionSource: MutableInteractionSource,
    isError: Boolean,
    trailingIcon: @Composable (() -> Unit)?,
    visualTransformation: VisualTransformation,
    errorText: String?,
    reserveErrorSpace: Boolean,
) {
    val colors = formFieldColors(isFilled = text.isNotEmpty())
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isLabelFloating = isFocused || text.isNotEmpty()
    val labelBackground = MaterialTheme.colorScheme.surface

    OutlinedTextFieldDefaults.DecorationBox(
        value = text,
        innerTextField = innerTextField,
        enabled = true,
        singleLine = true,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.labelBackground(visible = isLabelFloating, color = labelBackground),
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = trailingIcon,
        supportingText = if (errorText != null || reserveErrorSpace) {
            {
                Text(text = errorText ?: " ", color = MaterialTheme.colorScheme.error)
            }
        } else {
            null
        },
        colors = colors,
        contentPadding = formFieldContentPadding(hasTrailingIcon = trailingIcon != null),
        container = {
            OutlinedTextFieldDefaults.Container(
                enabled = true,
                isError = isError,
                interactionSource = interactionSource,
                colors = colors,
                shape = RoundedCornerShape(fieldCornerRadius),
                focusedBorderThickness = fieldFocusedBorderThickness,
            )
        },
    )
}

private fun formFieldContentPadding(hasTrailingIcon: Boolean) = if (hasTrailingIcon) {
    OutlinedTextFieldDefaults.contentPadding(end = 0.dp)
} else {
    OutlinedTextFieldDefaults.contentPadding()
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

/** Цвета поля формы: текст, курсор, рамка, подпись и плейсхолдер. */
@Composable
private fun formFieldColors(isFilled: Boolean): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        cursorColor = scheme.secondary,
        focusedBorderColor = scheme.secondary,
        unfocusedBorderColor = if (isFilled) scheme.primary else scheme.outline,
        focusedLabelColor = scheme.secondary,
        unfocusedLabelColor = if (isFilled) scheme.primary else scheme.onSurfaceVariant,
        focusedPlaceholderColor = scheme.onSurfaceVariant,
        unfocusedPlaceholderColor = scheme.onSurfaceVariant,
    )
}
