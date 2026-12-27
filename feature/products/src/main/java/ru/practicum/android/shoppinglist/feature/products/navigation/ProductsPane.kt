package ru.practicum.android.shoppinglist.feature.products.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsViewModel
import ru.practicum.android.shoppinglist.feature.products.ui.ProductsScreen

/**
 * Экран товаров как правая панель планшетной вёрстки: без кнопки «назад»
 * и со своей ViewModel для каждого списка, чтобы при переключении списков
 * состояние формы и меню не переходило из одного в другой.
 *
 * @param listId id списка, товары которого показать.
 * @param modifier внешний модификатор.
 */
@Composable
fun ProductsPane(
    listId: Long,
    modifier: Modifier = Modifier,
) {
    ProductsScreen(
        onBack = null,
        modifier = modifier,
        viewModel = koinViewModel<ProductsViewModel>(
            key = "products_$listId",
            parameters = { parametersOf(listId) },
        ),
    )
}
