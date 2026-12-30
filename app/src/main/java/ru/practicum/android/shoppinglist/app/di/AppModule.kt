package ru.practicum.android.shoppinglist.app.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.app.presentation.RootViewModel

val appModule = module {
    viewModel { RootViewModel(get(), get(), get(), get()) }
}
