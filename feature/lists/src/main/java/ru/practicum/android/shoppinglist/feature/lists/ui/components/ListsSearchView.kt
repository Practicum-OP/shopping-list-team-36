package ru.practicum.android.shoppinglist.feature.lists.ui.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.component.ErrorMessage
import ru.practicum.android.shoppinglist.core.designsystem.component.LoadingIndicator
import ru.practicum.android.shoppinglist.core.designsystem.component.PlaceholderMessage
import ru.practicum.android.shoppinglist.core.designsystem.icon.drawableRes
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsIntent
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsUiState
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

private const val SEARCH_SCRIM_ALPHA = 0.32f
private val searchHeaderHeight = 72.dp
private val searchHeaderHorizontalPadding = 4.dp
private val resultItemHeight = 72.dp

// В макете у строки отступ 16 и ведущий элемент 24 dp, а круг 40 dp выступает за него на 8 dp
// с каждой стороны. Итог тот же: круг с 8 dp, текст с 56 dp.
private val resultItemStartPadding = 8.dp
private val resultItemEndPadding = 16.dp
private val resultIconCircleSize = 40.dp
private val horizontalSafeInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

/**
 * Верхняя панель в режиме поиска по макету «Search view»: под статус-баром шапка с «назад»,
 * полем запроса и крестиком, ниже разделитель.
 *
 * @param query текущий запрос из ViewModel.
 * @param onIntent ввод, очистка и закрытие поиска.
 * @param modifier внешний модификатор.
 */
@Composable
internal fun ListsSearchTopBar(
    query: String,
    onIntent: (ListsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column {
                Box(modifier = Modifier.windowInsetsPadding(horizontalSafeInsets)) {
                    SearchHeader(
                        query = query,
                        onQueryChange = { onIntent(ListsIntent.ChangeSearchQuery(it)) },
                        onBack = { onIntent(ListsIntent.CloseSearch) },
                        onClear = { onIntent(ListsIntent.ClearSearch) },
                    )
                }
                // Разделитель по макету на всю ширину, в том числе под вырезом камеры
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

/**
 * Слой под шапкой поиска. Пока запрос пустой, экран со списками остаётся виден под затемнением,
 * тап по нему закрывает поиск. После ввода слой раскрывается в панель: найденные списки строками
 * или заглушка «ничего не найдено» по центру между шапкой и клавиатурой. Там же загрузка и ошибка
 * с «Повторить»; ошибка раскрывает панель и при пустом запросе, иначе кнопка была бы под затемнением.
 *
 * @param query текущий запрос из ViewModel; от него зависит вид слоя без задержки поиска.
 * @param uiState результаты поиска.
 * @param onIntent закрытие поиска, открытие списка и повтор загрузки.
 * @param topPadding высота шапки поиска.
 */
@Composable
internal fun ListsSearchOverlay(
    query: String,
    uiState: ListsUiState,
    onIntent: (ListsIntent) -> Unit,
    topPadding: Dp,
) {
    if (!isSearchPanelOpen(query, uiState)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding)
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = SEARCH_SCRIM_ALPHA))
                .pointerInput(Unit) { detectTapGestures { onIntent(ListsIntent.CloseSearch) } },
        )
    } else {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Box(modifier = Modifier.windowInsetsPadding(horizontalSafeInsets)) {
                SearchContent(
                    uiState = uiState,
                    onListClick = { onIntent(ListsIntent.OpenList(it)) },
                    onRetry = { onIntent(ListsIntent.Retry) },
                )
            }
        }
    }
}

/** Закрывает ли слой поиска экран непрозрачной панелью, а не затемнением. */
internal fun isSearchPanelOpen(query: String, uiState: ListsUiState): Boolean =
    query.isNotBlank() || uiState == ListsUiState.Error

@Composable
private fun SearchContent(uiState: ListsUiState, onListClick: (Long) -> Unit, onRetry: () -> Unit) {
    val placeholderModifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding()
        .imePadding()
    when (uiState) {
        is ListsUiState.EmptySearch -> PlaceholderMessage(
            imageRes = MaterialTheme.shoppingListImages.emptySearch,
            title = stringResource(R.string.lists_search_empty),
            description = stringResource(R.string.lists_search_empty_description),
            contentMaxWidth = Dimens.searchPlaceholderImageWidth,
            textTopPadding = Dimens.searchPlaceholderTextTopPadding,
            modifier = placeholderModifier,
        )
        ListsUiState.Loading -> LoadingIndicator(modifier = placeholderModifier)
        ListsUiState.Error -> ErrorMessage(
            title = stringResource(R.string.lists_error_title),
            onRetry = onRetry,
            modifier = placeholderModifier,
        )
        // Пока результаты пустого запроса не сменились ответом поиска, панель пустая, без мигания всех списков
        is ListsUiState.Search -> if (uiState.query.isNotBlank()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = WindowInsets.navigationBars.asPaddingValues(),
            ) {
                items(items = uiState.results, key = { it.id }) { list ->
                    SearchResultItem(list = list, onClick = { onListClick(list.id) })
                }
            }
        }
        // Полный список до ответа поиска
        is ListsUiState.Content, ListsUiState.Empty -> Unit
    }
}

@Composable
private fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    // Текст поля хранится здесь и сразу уходит во ViewModel: если брать значение из ViewModel,
    // при быстром наборе прыгает курсор. Сброс запроса крестиком подхватываем из query.
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(query, TextRange(query.length)))
    }
    if (query.isEmpty() && value.text.isNotEmpty()) {
        value = TextFieldValue()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(searchHeaderHeight)
            .padding(horizontal = searchHeaderHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4),
    ) {
        HeaderIcon(
            iconRes = DesignSystemR.drawable.ic_arrow_back_24,
            contentDescription = stringResource(R.string.lists_cd_close_search),
            onClick = onBack,
        )
        SearchField(
            value = value,
            onValueChange = {
                value = it
                onQueryChange(it.text)
            },
            modifier = Modifier.weight(1f),
        )
        Box(modifier = Modifier.size(Dimens.iconButtonSize)) {
            if (value.text.isNotEmpty()) {
                HeaderIcon(
                    iconRes = DesignSystemR.drawable.ic_close_24,
                    contentDescription = stringResource(R.string.lists_cd_clear_search),
                    onClick = onClear,
                )
            }
        }
    }
}

/** Поле запроса: получает фокус и открывает клавиатуру при показе, «Поиск» на клавиатуре её прячет. */
@Composable
private fun SearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.focusRequester(focusRequester),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        singleLine = true,
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.lists_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun HeaderIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Строка результата: иконка списка в круге и название. Нажатие открывает список. */
@Composable
private fun SearchResultItem(list: ShoppingList, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(resultItemHeight)
            .clickable(onClick = onClick)
            .padding(start = resultItemStartPadding, end = resultItemEndPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(resultItemStartPadding),
    ) {
        Box(
            modifier = Modifier
                .size(resultIconCircleSize)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(list.icon.drawableRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(Dimens.iconSize),
            )
        }
        Text(
            text = list.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListsSearchTopBarPreview() {
    ShoppingListTheme {
        ListsSearchTopBar(query = "Прод", onIntent = {})
    }
}

@Preview(name = "Found Light", showBackground = true, widthDp = 412, heightDp = 400)
@Preview(
    name = "Found Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 400,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ListsSearchOverlayFoundPreview() {
    ShoppingListTheme {
        ListsSearchOverlay(
            query = "Прод",
            uiState = ListsUiState.Search(
                query = "Прод",
                results = listOf(
                    ShoppingList(
                        id = 1L,
                        title = "Продукты",
                        icon = ListIcon.SHOPPING_CART,
                        sortMode = SortMode.MANUAL,
                    ),
                ),
            ),
            onIntent = {},
            topPadding = 0.dp,
        )
    }
}
