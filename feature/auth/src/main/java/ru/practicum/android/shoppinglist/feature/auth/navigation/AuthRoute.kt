package ru.practicum.android.shoppinglist.feature.auth.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.auth.ui.AuthScreen

@Serializable
data object AuthRoute

fun NavGraphBuilder.authScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onRecoveryClick: () -> Unit,
) {
    composable<AuthRoute> {
        AuthScreen(
            onLoginSuccess = onLoginSuccess,
            onRegisterClick = onRegisterClick,
            onRecoveryClick = onRecoveryClick,
        )
    }
}
