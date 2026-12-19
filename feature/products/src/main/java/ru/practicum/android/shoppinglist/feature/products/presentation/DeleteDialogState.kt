package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Открытый диалог удаления. Хранится в SavedStateHandle как JSON-строка. */
@Serializable
sealed interface DeleteDialogState {
    @Serializable
    data object None : DeleteDialogState

    @Serializable
    data object DeleteAll : DeleteDialogState

    @Serializable
    data class DeleteItem(val productId: Long) : DeleteDialogState

    @Serializable
    data object DeleteBought : DeleteDialogState
}

internal fun DeleteDialogState.toJson(): String = Json.encodeToString<DeleteDialogState>(this)

/** null, если сохранённое значение не удалось прочитать. */
internal fun deleteDialogStateFromJson(json: String): DeleteDialogState? =
    runCatching { Json.decodeFromString<DeleteDialogState>(json) }.getOrNull()
