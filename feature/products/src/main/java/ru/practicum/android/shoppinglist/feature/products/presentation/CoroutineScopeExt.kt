package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Запускает операцию и при ошибке вызывает [onError] для локального отката,
 * затем [onFailure] для уведомления. Отмену корутины пробрасывает дальше.
 */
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
