package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Запускает операцию, откатывает ошибку и уведомляет о ней через onFailure. */
internal fun CoroutineScope.launchWithErrorHandling(
    onFailure: (Throwable) -> Unit,
    onError: () -> Unit = {},
    block: suspend () -> Unit,
): Job = launch {
    runCatching { block() }
        .onFailure { error ->
            if (error is CancellationException) throw error
            onError()
            onFailure(error)
        }
}
