package ru.practicum.android.shoppinglist.feature.onboarding.presentation

sealed interface OnboardingEvent {
    data object Finished : OnboardingEvent
}
