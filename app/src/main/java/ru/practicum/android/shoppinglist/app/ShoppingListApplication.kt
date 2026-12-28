package ru.practicum.android.shoppinglist.app

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import ru.practicum.android.shoppinglist.app.di.appModule
import ru.practicum.android.shoppinglist.core.auth.di.authCoreModule
import ru.practicum.android.shoppinglist.core.database.di.databaseModule
import ru.practicum.android.shoppinglist.core.datastore.di.datastoreModule
import ru.practicum.android.shoppinglist.core.network.di.networkModule
import ru.practicum.android.shoppinglist.feature.auth.di.authModule
import ru.practicum.android.shoppinglist.feature.lists.di.listsModule
import ru.practicum.android.shoppinglist.feature.onboarding.di.onboardingModule
import ru.practicum.android.shoppinglist.feature.products.di.productsModule

class ShoppingListApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@ShoppingListApplication)
            modules(
                appModule,
                databaseModule,
                datastoreModule,
                authCoreModule,
                networkModule,
                onboardingModule,
                authModule,
                listsModule,
                productsModule,
            )
        }
    }
}
