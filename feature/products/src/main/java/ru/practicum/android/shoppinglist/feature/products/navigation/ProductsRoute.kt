package ru.practicum.android.shoppinglist.feature.products.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsScreen

@Serializable
data class ProductsRoute(val listId: Long)

fun NavGraphBuilder.productsScreen(onBack: () -> Unit) {
    composable<ProductsRoute> { entry ->
        ProductsScreen(
            listId = entry.toRoute<ProductsRoute>().listId,
            onBack = onBack,
        )
    }
}
