package ru.practicum.android.shoppinglist.feature.products.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.products.ui.model.ProductCardUi

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 412,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductCardPreview() {
    ShoppingListTheme {
        ProductCardPreviewColumn {
            previewProducts.forEach { product ->
                ProductCard(
                    product = product,
                    isSortMode = false,
                    onBoughtChange = {},
                    canMoveUp = false,
                    canMoveDown = false,
                    onMoveUp = {},
                    onMoveDown = {},
                )
            }
        }
    }
}

@Preview(name = "Sort mode Light", showBackground = true, widthDp = 412)
@Preview(
    name = "Sort mode Dark",
    showBackground = true,
    widthDp = 412,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductCardSortModePreview() {
    ShoppingListTheme {
        ProductCardPreviewColumn {
            previewProducts.forEachIndexed { index, product ->
                ProductCard(
                    product = product,
                    isSortMode = true,
                    onBoughtChange = {},
                    canMoveUp = index > 0,
                    canMoveDown = index < previewProducts.lastIndex,
                    onMoveUp = {},
                    onMoveDown = {},
                    isDragging = product.id == DRAGGING_PREVIEW_ID,
                )
            }
        }
    }
}

@Composable
private fun ProductCardPreviewColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
        content = { content() },
    )
}

private const val DRAGGING_PREVIEW_ID = 4L

private val previewProducts = listOf(
    ProductCardUi(id = 1L, name = "Яблоки", quantity = "1 кг", isBought = true),
    ProductCardUi(id = 2L, name = "Яйца", quantity = "10 шт", isBought = false),
    ProductCardUi(id = 3L, name = "Молоко", quantity = "1 л", isBought = false),
    ProductCardUi(id = 4L, name = "Сыр", quantity = "1 уп", isBought = false),
    ProductCardUi(
        id = 5L,
        name = "Очень длинное название товара, которое не помещается " +
            "в одну строку карточки",
        quantity = "999 г",
        isBought = false,
    ),
)
