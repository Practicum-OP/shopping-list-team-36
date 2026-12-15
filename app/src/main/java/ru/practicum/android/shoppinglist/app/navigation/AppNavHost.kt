package ru.practicum.android.shoppinglist.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import ru.practicum.android.shoppinglist.feature.lists.navigation.ListsRoute
import ru.practicum.android.shoppinglist.feature.lists.navigation.listsScreen
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.OnboardingRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.onboardingScreen
import ru.practicum.android.shoppinglist.feature.products.navigation.ProductsRoute
import ru.practicum.android.shoppinglist.feature.products.navigation.productsScreen

@Composable
fun AppNavHost(
    showOnboarding: Boolean,
    onOnboardingFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = if (showOnboarding) OnboardingRoute else ListsRoute,
        modifier = modifier,
    ) {
        onboardingScreen(
            onFinish = {
                if (navController.isResumed()) {
                    onOnboardingFinish()
                    navController.navigate(ListsRoute) {
                        popUpTo<OnboardingRoute> { inclusive = true }
                    }
                }
            },
        )
        listsScreen(
            onListClick = { listId ->
                if (navController.isResumed()) navController.navigate(ProductsRoute(listId))
            },
        )
        productsScreen(
            onBack = {
                if (navController.isResumed()) navController.popBackStack()
            },
        )
    }
}

private fun NavController.isResumed(): Boolean =
    currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
