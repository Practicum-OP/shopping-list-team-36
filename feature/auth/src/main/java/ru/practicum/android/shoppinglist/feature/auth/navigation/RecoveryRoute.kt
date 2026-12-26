package ru.practicum.android.shoppinglist.feature.auth.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.auth.ui.RecoveryScreen

@Serializable
data object RecoveryRoute

fun NavGraphBuilder.recoveryScreen(
    onBack: () -> Unit,
) {
    composable<RecoveryRoute> {
        RecoveryScreen(
            onBack = onBack,
        )
    }
}
