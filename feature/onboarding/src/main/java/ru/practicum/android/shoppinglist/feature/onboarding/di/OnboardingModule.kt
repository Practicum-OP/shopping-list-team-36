package ru.practicum.android.shoppinglist.feature.onboarding.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.feature.onboarding.presentation.OnboardingViewModel

val onboardingModule = module {
    viewModel { OnboardingViewModel(get()) }
}
