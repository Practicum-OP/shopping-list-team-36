package ru.practicum.android.shoppinglist.feature.lists.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import ru.practicum.android.shoppinglist.core.designsystem.component.AppSnackbarHost
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

private val fieldMinHeight = 56.dp
private val fieldFocusedBorderThickness = 3.dp
private val fieldCornerRadius = 4.dp
private val actionsStartPadding = 16.dp
private val labelBackgroundPadding = 4.dp

// Кнопки M3 занимают 48 dp по высоте ради зоны нажатия, а видимая часть - 40 dp, как в макете.
// Отступ над и под кнопками уменьшен на разницу, чтобы диалог совпал с макетом по высоте.
private val actionsVerticalPadding = Dimens.dialogContentPadding - 4.dp

// Без обрезки межстрочного интервала: иначе однострочный текст ниже макета на 4-5 dp.
private val untrimmedLineHeight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

// Затемнение фона из макета. Окно диалога по умолчанию затемняет сильнее.
private const val SCRIM_ALPHA = 0.32f

/** Начиная с этой высоты окна кнопки диалога закреплены снизу, ниже прокручиваются вместе с полем. */
private const val PINNED_ACTIONS_MIN_WINDOW_HEIGHT_DP = 480

/**
 * Диалог с полем названия списка. Общий для создания и переименования.
 *
 * Поле получает фокус и открывает клавиатуру сразу при показе. Введённый текст
 * переживает поворот экрана. Кнопка подтверждения и «Готово» на клавиатуре
 * срабатывают, только если название не пустое и отличается от начального:
 * при переименовании нельзя сохранить то же название. Диалог закрывается «Отменой»
 * и системной кнопкой «Назад», но не нажатием мимо него, чтобы случайно не
 * потерять введённое. После подтверждения диалог закрывает экран.
 *
 * @param headline заголовок диалога.
 * @param iconRes иконка над заголовком. Без иконки заголовок показывается обычным текстом слева,
 * как в диалоге переименования.
 * @param confirmText текст кнопки подтверждения.
 * @param onConfirm вызывается с введённым названием.
 * @param onDismiss вызывается при «Отмене» и системной кнопке «Назад».
 * @param initialTitle начальный текст поля; курсор ставится в конец.
 * @param snackbarHostState снекбары об ошибках при открытом диалоге. Показываются в его окне
 * над клавиатурой: снекбар экрана остался бы под ними.
 */
@Composable
internal fun ListTitleDialog(
    headline: String,
    @DrawableRes iconRes: Int?,
    confirmText: String,
    onConfirm: (title: String) -> Unit,
    onDismiss: () -> Unit,
    initialTitle: String = "",
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialTitle, TextRange(initialTitle.length)))
    }
    val canConfirm = value.text.isNotBlank() && value.text.trim() != initialTitle.trim()
    val confirm = { if (canConfirm) onConfirm(value.text) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            // Окно на весь экран: отступ под клавиатуру и системные панели считаем сами через insets.
            // Иначе система только сдвигает окно к полю, и кнопки остаются под клавиатурой.
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { dialogWindow?.setDimAmount(SCRIM_ALPHA) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Dimens.spacing16),
            contentAlignment = Alignment.Center,
        ) {
            DialogCard(
                actions = {
                    DialogActions(confirmText, confirmEnabled = canConfirm, onConfirm = confirm, onDismiss = onDismiss)
                },
            ) {
                DialogHeader(headline = headline, iconRes = iconRes)
                ListTitleField(
                    value = value,
                    onValueChange = { value = it },
                    onDone = confirm,
                    modifier = Modifier.padding(horizontal = Dimens.dialogContentPadding),
                )
            }
            DialogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Dimens.spacing16),
            )
        }
    }
}

/** Снекбар закрывается вместе с диалогом, чтобы не появиться снова при следующем открытии. */
@Composable
private fun DialogSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    DisposableEffect(hostState) {
        onDispose { hostState.currentSnackbarData?.dismiss() }
    }
    AppSnackbarHost(hostState = hostState, modifier = modifier)
}

/**
 * Карточка диалога. Если вместе с клавиатурой не помещается по высоте, например при крупном
 * шрифте, [content] прокручивается, а [actions] остаются на виду. Когда места совсем мало,
 * как в горизонтальной ориентации, прокручивается вся карточка, иначе кнопки вытеснили бы поле.
 */
@Composable
private fun DialogCard(
    actions: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Высота окна, а не свободного места: она не меняется, пока выезжает клавиатура
    val isActionsPinned = LocalConfiguration.current.screenHeightDp >= PINNED_ACTIONS_MIN_WINDOW_HEIGHT_DP
    val scroll = Modifier.verticalScroll(rememberScrollState())
    Surface(
        modifier = Modifier
            .widthIn(max = Dimens.dialogMaxWidth)
            .fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.dialogCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = if (isActionsPinned) Modifier else scroll) {
            Column(
                // Внутри прокрутки weight дал бы содержимому нулевую высоту
                modifier = if (isActionsPinned) Modifier.weight(1f, fill = false).then(scroll) else Modifier,
                content = content,
            )
            actions()
        }
    }
}

@Composable
private fun DialogHeader(headline: String, @DrawableRes iconRes: Int?) {
    if (iconRes == null) {
        Text(
            text = headline,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.dialogContentPadding),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeightStyle = untrimmedLineHeight),
            color = MaterialTheme.colorScheme.onSurface,
        )
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.dialogContentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = headline,
            style = MaterialTheme.typography.headlineSmall.copy(lineHeightStyle = untrimmedLineHeight),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Outlined-поле по макету. Собрано на `BasicTextField`, потому что у `OutlinedTextField`
 * рамка в фокусе всегда 2 dp, а в макете 3 dp.
 */
@Composable
private fun ListTitleField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = fieldMinHeight)
            .focusRequester(focusRequester),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        singleLine = true,
        interactionSource = interactionSource,
    ) { innerTextField ->
        ListTitleFieldDecoration(
            text = value.text,
            innerTextField = innerTextField,
            interactionSource = interactionSource,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListTitleFieldDecoration(
    text: String,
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
                text = stringResource(R.string.lists_list_name),
                modifier = Modifier.labelBackground(visible = isLabelFloating, color = labelBackground),
            )
        },
        placeholder = { Text(stringResource(R.string.lists_new_list)) },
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

@Composable
private fun DialogActions(
    confirmText: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val buttonColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
    // На узком экране с крупным шрифтом кнопки не помещаются в ряд, тогда вторая переносится вниз
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = actionsStartPadding,
                top = actionsVerticalPadding,
                end = Dimens.dialogContentPadding,
                bottom = actionsVerticalPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.dialogButtonsSpacing, Alignment.End),
    ) {
        TextButton(onClick = onDismiss, colors = buttonColors) {
            Text(text = stringResource(DesignSystemR.string.cancel))
        }
        TextButton(onClick = onConfirm, enabled = confirmEnabled, colors = buttonColors) {
            Text(text = confirmText)
        }
    }
}
