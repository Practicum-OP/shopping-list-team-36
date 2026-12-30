package ru.practicum.android.shoppinglist.feature.auth.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.feature.auth.data.repository.AuthRepositoryImpl
import ru.practicum.android.shoppinglist.feature.auth.domain.interactor.AuthInteractor
import ru.practicum.android.shoppinglist.feature.auth.domain.interactor.AuthInteractorImpl
import ru.practicum.android.shoppinglist.feature.auth.domain.repository.AuthRepository
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthViewModel
import ru.practicum.android.shoppinglist.feature.auth.presentation.RecoveryViewModel
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationViewModel

val authModule = module {
    single<AuthRepository> { AuthRepositoryImpl(get()) }
    single<AuthInteractor> { AuthInteractorImpl(get(), get()) }
    viewModel { RecoveryViewModel(get(), get()) }
    viewModel { RegistrationViewModel(get(), get()) }
    viewModel { AuthViewModel(get(), get()) }
}
