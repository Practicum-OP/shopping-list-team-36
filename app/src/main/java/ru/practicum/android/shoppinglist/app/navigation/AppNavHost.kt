package ru.practicum.android.shoppinglist.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.R
import ru.practicum.android.shoppinglist.app.presentation.RootEvent
import ru.practicum.android.shoppinglist.app.presentation.RootSection
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR
import ru.practicum.android.shoppinglist.core.designsystem.component.AppSnackbarHost
import ru.practicum.android.shoppinglist.core.designsystem.component.snackbarAtFabLevel
import ru.practicum.android.shoppinglist.feature.auth.navigation.AuthRoute
import ru.practicum.android.shoppinglist.feature.lists.navigation.ListsRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.OnboardingRoute
import ru.practicum.android.shoppinglist.feature.onboarding.navigation.onboardingScreen
import ru.practicum.android.shoppinglist.feature.products.navigation.ProductsRoute
import ru.practicum.android.shoppinglist.feature.products.navigation.productsScreen

@Composable
fun AppNavHost(
    startSection: RootSection,
    events: Flow<RootEvent>,
    onSectionOpen: (RootSection) -> Unit,
    onListsVisible: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val entry by navController.currentBackStackEntryAsState()
    val section = entry?.destination?.section()

    SectionEffect(section = section, onSectionOpen = onSectionOpen, onListsVisible = onListsVisible)
    Box(modifier = modifier) {
        AppNavGraph(navController = navController, startSection = startSection, onLogout = onLogout)
        // На списках снекбар стоит рядом с кнопкой добавления, на экране входа её нет
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .snackbarAtFabLevel(isFabVisible = section == RootSection.LISTS),
        )
    }
    RootEventsEffect(events = events, navController = navController, snackbarHostState = snackbarHostState)
}

@Composable
private fun AppNavGraph(
    navController: NavHostController,
    startSection: RootSection,
    onLogout: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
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
        startDestination = startSection.startRoute(),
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
        authScreens(navController = navController, onLeave = { focusManager.clearFocus() })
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
                onLogout = onLogout,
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
 * Выполняет события [RootEvent]. Вход открывается из любого экрана, даже если тот ещё не RESUMED:
 * без сессии оставаться на списках нельзя.
 */
@Composable
private fun RootEventsEffect(
    events: Flow<RootEvent>,
    navController: NavController,
    snackbarHostState: SnackbarHostState,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val logoutErrorMessage = stringResource(DesignSystemR.string.error_operation)
    val sessionExpiredMessage = stringResource(R.string.session_expired)

    LaunchedEffect(events, navController, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            events.collect { event ->
                snackbarHostState.currentSnackbarData?.dismiss()
                val message = when (event) {
                    is RootEvent.OpenAuth -> {
                        navController.openAuth()
                        sessionExpiredMessage.takeIf { event.isSessionExpired }
                    }
                    RootEvent.ShowLogoutError -> logoutErrorMessage
                }
                // В отдельной корутине, чтобы показ снекбара не задерживал следующие события
                if (message != null) launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }
}

/** Сообщает, какой раздел открыт сейчас, и каждый раз, когда списки появляются на экране: после входа и из фона. */
@Composable
private fun SectionEffect(
    section: RootSection?,
    onSectionOpen: (RootSection) -> Unit,
    onListsVisible: () -> Unit,
) {
    val currentOnSectionOpen by rememberUpdatedState(onSectionOpen)
    val currentOnListsVisible by rememberUpdatedState(onListsVisible)

    LaunchedEffect(section) {
        if (section != null) currentOnSectionOpen(section)
    }
    LifecycleStartEffect(section) {
        if (section == RootSection.LISTS) currentOnListsVisible()
        onStopOrDispose { }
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
        if (current.destination.hasRoute<AuthRoute>()) {
            // После выхода списки удалены, следующий вход начинается без выбранного
            currentOnSelectedListChange(null)
        } else if (isTwoPane && current.destination.hasRoute<ProductsRoute>()) {
            currentOnSelectedListChange(current.toRoute<ProductsRoute>().listId)
            navController.popBackStack<ListsRoute>(inclusive = false)
        } else if (!isTwoPane && selectedListId != null && current.destination.hasRoute<ListsRoute>()) {
            currentOnSelectedListChange(null)
            navController.navigate(ProductsRoute(selectedListId))
        }
    }
}

internal fun NavController.isResumed(): Boolean =
    currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
