package ru.practicum.android.shoppinglist.feature.products.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.products.ui.ProductsScreen

@Serializable
data class ProductsRoute(val listId: Long)

fun NavGraphBuilder.productsScreen(onBack: () -> Unit) {
    composable<ProductsRoute> {
        ProductsScreen(
            onBack = onBack,
        )
    }
}
