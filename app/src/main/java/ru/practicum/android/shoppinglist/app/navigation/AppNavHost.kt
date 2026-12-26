package ru.practicum.android.shoppinglist.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ru.practicum.android.shoppinglist.feature.lists.navigation.ListsRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.OnboardingRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.onboardingScreen
import ru.practicum.android.shoppinglist.feature.products.navigation.ProductsRoute
import ru.practicum.android.shoppinglist.feature.products.navigation.productsScreen

@Composable
fun AppNavHost(
    showOnboarding: Boolean,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val isTwoPane = isTwoPaneLayout()
    // Список в правой панели. На телефоне всегда null: открытый список там задаёт ProductsRoute
    var selectedListId by rememberSaveable { mutableStateOf<Long?>(null) }

    PaneLayoutSync(
        navController = navController,
        isTwoPane = isTwoPane,
        selectedListId = selectedListId,
        onSelectedListChange = { selectedListId = it },
    )

    NavHost(
        navController = navController,
        startDestination = if (showOnboarding) OnboardingRoute else ListsRoute,
        modifier = modifier,
    ) {
        onboardingScreen(
            onFinish = {
                if (navController.isResumed()) {
                    navController.navigate(ListsRoute) {
                        popUpTo<OnboardingRoute> { inclusive = true }
                    }
                }
            },
        )
        composable<ListsRoute> {
            ListsDestination(
                isTwoPane = isTwoPane,
                selectedListId = selectedListId,
                onListClick = { listId ->
                    if (isTwoPane) {
                        selectedListId = listId
                    } else if (navController.isResumed()) {
                        navController.navigate(ProductsRoute(listId))
                    }
                },
                onSelectedListMissing = { selectedListId = null },
            )
        }
        productsScreen(
            onBack = {
                if (navController.isResumed()) navController.popBackStack()
            },
        )
    }
}

/**
 * Сохраняет открытый список, когда меняется размер окна: при расширении экран товаров
 * становится правой панелью, при сужении правая панель - экраном товаров.
 */
@Composable
private fun PaneLayoutSync(
    navController: NavController,
    isTwoPane: Boolean,
    selectedListId: Long?,
    onSelectedListChange: (Long?) -> Unit,
) {
    val entry by navController.currentBackStackEntryAsState()
    val currentOnSelectedListChange by rememberUpdatedState(onSelectedListChange)

    LaunchedEffect(navController, entry, isTwoPane, selectedListId) {
        val current = entry ?: return@LaunchedEffect
        if (isTwoPane && current.destination.hasRoute<ProductsRoute>()) {
            currentOnSelectedListChange(current.toRoute<ProductsRoute>().listId)
            navController.popBackStack<ListsRoute>(inclusive = false)
        } else if (!isTwoPane && selectedListId != null && current.destination.hasRoute<ListsRoute>()) {
            currentOnSelectedListChange(null)
            navController.navigate(ProductsRoute(selectedListId))
        }
    }
}

private fun NavController.isResumed(): Boolean =
    currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
