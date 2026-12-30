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
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ru.practicum.android.shoppinglist.app.presentation.RootSection
import ru.practicum.android.shoppinglist.feature.auth.navigation.AuthRoute
import ru.practicum.android.shoppinglist.feature.auth.navigation.RecoveryRoute
import ru.practicum.android.shoppinglist.feature.auth.navigation.RegistrationRoute
import ru.practicum.android.shoppinglist.feature.auth.navigation.authScreen
import ru.practicum.android.shoppinglist.feature.auth.navigation.recoveryScreen
import ru.practicum.android.shoppinglist.feature.auth.navigation.registrationScreen
import ru.practicum.android.shoppinglist.feature.lists.navigation.ListsRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.OnboardingRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.onboardingScreen
import ru.practicum.android.shoppinglist.feature.products.navigation.ProductsRoute
import ru.practicum.android.shoppinglist.feature.products.navigation.productsScreen

@Composable
fun AppNavHost(
    startSection: RootSection,
    onSectionOpen: (RootSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val isTwoPane = isTwoPaneLayout()
    // Список в правой панели. На телефоне всегда null: открытый список там задаёт ProductsRoute
    var selectedListId by rememberSaveable { mutableStateOf<Long?>(null) }

    SectionEffect(navController = navController, onSectionOpen = onSectionOpen)
    PaneLayoutSync(
        navController = navController,
        isTwoPane = isTwoPane,
        selectedListId = selectedListId,
        onSelectedListChange = { selectedListId = it },
    )

    NavHost(
        navController = navController,
        startDestination = startSection.startRoute(),
        modifier = modifier,
    ) {
        onboardingScreen(
            onFinish = {
                if (navController.isResumed()) {
                    navController.navigate(AuthRoute) {
                        popUpTo<OnboardingRoute> { inclusive = true }
                    }
                }
            },
        )
        authScreens(navController)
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

/** Вход, регистрация и восстановление пароля. Успешный вход убирает их из back stack. */
private fun NavGraphBuilder.authScreens(navController: NavController) {
    authScreen(
        onLoginSuccess = navController::openListsAfterAuth,
        onRegisterClick = {
            if (navController.isResumed()) navController.navigate(RegistrationRoute)
        },
        onRecoveryClick = {
            if (navController.isResumed()) navController.navigate(RecoveryRoute)
        },
    )
    registrationScreen(
        onRegisterSuccess = navController::openListsAfterAuth,
        onBack = {
            if (navController.isResumed()) navController.popBackStack()
        },
    )
    recoveryScreen(
        onBack = {
            if (navController.isResumed()) navController.popBackStack()
        },
    )
}

private fun NavController.openListsAfterAuth() {
    if (!isResumed()) return
    navigate(ListsRoute) {
        popUpTo<AuthRoute> { inclusive = true }
    }
}

/** Сообщает, какой раздел открыт сейчас. */
@Composable
private fun SectionEffect(
    navController: NavController,
    onSectionOpen: (RootSection) -> Unit,
) {
    val entry by navController.currentBackStackEntryAsState()
    val section = entry?.destination?.section()
    val currentOnSectionOpen by rememberUpdatedState(onSectionOpen)

    LaunchedEffect(section) {
        if (section != null) currentOnSectionOpen(section)
    }
}

private fun RootSection.startRoute(): Any = when (this) {
    RootSection.ONBOARDING -> OnboardingRoute
    RootSection.AUTH -> AuthRoute
    RootSection.LISTS -> ListsRoute
}

private fun NavDestination.section(): RootSection = when {
    hasRoute<OnboardingRoute>() -> RootSection.ONBOARDING
    hasRoute<ListsRoute>() || hasRoute<ProductsRoute>() -> RootSection.LISTS
    else -> RootSection.AUTH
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
