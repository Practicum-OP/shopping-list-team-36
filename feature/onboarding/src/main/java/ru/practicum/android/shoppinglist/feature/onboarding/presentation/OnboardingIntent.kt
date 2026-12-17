package ru.practicum.android.shoppinglist.feature.onboarding.presentation

sealed interface OnboardingIntent {
    data object Start : OnboardingIntent
}
