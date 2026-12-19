package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlin.time.Duration.Companion.milliseconds

internal const val PRODUCTS_LOAD_MAX_RETRIES = 2L
internal const val PRODUCTS_LOAD_RETRY_DELAY_MS = 1_000L

/** Повторяет чтение при ошибке, прежде чем отдать исключение в catch. */
internal fun <T> Flow<T>.retryProductsLoad(): Flow<T> = retryWhen { _, attempt ->
    if (attempt <= PRODUCTS_LOAD_MAX_RETRIES) {
        delay(PRODUCTS_LOAD_RETRY_DELAY_MS.milliseconds)
        true
    } else {
        false
    }
}
