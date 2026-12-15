package ru.practicum.android.shoppinglist.feature.onboarding.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.onboarding.presentation.OnboardingScreen

@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingScreen(onFinish: () -> Unit) {
    composable<OnboardingRoute> {
        OnboardingScreen(onFinish = onFinish)
    }
}
