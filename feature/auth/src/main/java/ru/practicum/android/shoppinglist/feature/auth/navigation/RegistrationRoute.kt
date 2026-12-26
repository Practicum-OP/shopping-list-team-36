package ru.practicum.android.shoppinglist.feature.auth.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.auth.ui.RegistrationScreen

@Serializable
data object RegistrationRoute

fun NavGraphBuilder.registrationScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
) {
    composable<RegistrationRoute> {
        RegistrationScreen(
            onRegisterSuccess = onRegisterSuccess,
            onBack = onBack,
        )
    }
}
