package ru.practicum.android.shoppinglist.feature.lists.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.feature.lists.data.repository.ListsRepositoryImpl
import ru.practicum.android.shoppinglist.feature.lists.domain.interactor.ListsInteractor
import ru.practicum.android.shoppinglist.feature.lists.domain.interactor.ListsInteractorImpl
import ru.practicum.android.shoppinglist.feature.lists.domain.repository.ListsRepository
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsViewModel

val listsModule = module {
    single<ListsRepository> { ListsRepositoryImpl(database = get(), dao = get(), productDao = get()) }
    single<ListsInteractor> { ListsInteractorImpl(get()) }
    viewModel { ListsViewModel(get(), get(), get()) }
}
