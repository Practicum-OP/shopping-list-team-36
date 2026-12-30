package ru.practicum.android.shoppinglist.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import ru.practicum.android.shoppinglist.feature.auth.navigation.AuthRoute
import ru.practicum.android.shoppinglist.feature.auth.navigation.RecoveryRoute
import ru.practicum.android.shoppinglist.feature.auth.navigation.RegistrationRoute
import ru.practicum.android.shoppinglist.feature.auth.navigation.authScreen
import ru.practicum.android.shoppinglist.feature.auth.navigation.recoveryScreen
import ru.practicum.android.shoppinglist.feature.auth.navigation.registrationScreen
import ru.practicum.android.shoppinglist.feature.lists.navigation.ListsRoute

/**
 * Вход, регистрация и восстановление пароля. Успешный вход убирает их из back stack.
 *
 * @param onLeave вызывается перед уходом в списки: без снятия фокуса клавиатура может остаться поверх них.
 */
internal fun NavGraphBuilder.authScreens(navController: NavController, onLeave: () -> Unit) {
    val openLists = {
        if (navController.isResumed()) {
            onLeave()
            navController.openListsAfterAuth()
        }
    }
    authScreen(
        onLoginSuccess = openLists,
        onRegisterClick = {
            if (navController.isResumed()) navController.navigate(RegistrationRoute)
        },
        onRecoveryClick = {
            if (navController.isResumed()) navController.navigate(RecoveryRoute)
        },
    )
    registrationScreen(
        onRegisterSuccess = openLists,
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
    navigate(ListsRoute) {
        popUpTo<AuthRoute> { inclusive = true }
    }
}

/** Открывает вход и убирает из back stack все остальные экраны. */
internal fun NavController.openAuth() {
    navigate(AuthRoute) {
        popUpTo(graph.id) { inclusive = true }
    }
}
