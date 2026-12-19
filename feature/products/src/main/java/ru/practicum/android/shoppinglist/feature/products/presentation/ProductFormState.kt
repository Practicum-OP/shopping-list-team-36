package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Открытая форма товара. Хранится в SavedStateHandle как JSON-строка. */
@Serializable
sealed interface ProductFormState {
    @Serializable
    data object Closed : ProductFormState

    @Serializable
    data class Add(val draft: ProductDraft) : ProductFormState

    @Serializable
    data class Edit(val itemId: Long, val draft: ProductDraft) : ProductFormState
}

internal fun ProductFormState.toJson(): String =
    Json.encodeToString<ProductFormState>(this)

/** null, если сохранённое значение не удалось прочитать. */
internal fun productFormStateFromJson(json: String): ProductFormState? =
    runCatching { Json.decodeFromString<ProductFormState>(json) }.getOrNull()
