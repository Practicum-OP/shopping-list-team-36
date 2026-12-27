package ru.practicum.android.shoppinglist.feature.products.di

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.designsystem.format.labelRes
import ru.practicum.android.shoppinglist.feature.products.data.repository.ProductsRepositoryImpl
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractorImpl
import ru.practicum.android.shoppinglist.feature.products.domain.repository.ProductsRepository
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsViewModel
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsQuantityFormatter

val productsModule = module {
    single<ProductsRepository> {
        ProductsRepositoryImpl(
            database = get(),
            productDao = get(),
            listDao = get(),
            itemNameDao = get(),
        )
    }
    single<ProductsInteractor> { ProductsInteractorImpl(get()) }
    single {
        val context = androidContext()
        ProductsQuantityFormatter { unit -> context.getString(unit.labelRes) }
    }
    viewModel { params -> ProductsViewModel(get(), get(), get(), params.getOrNull<Long>()) }
}
