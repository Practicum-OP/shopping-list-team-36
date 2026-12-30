package ru.practicum.android.shoppinglist.feature.lists.presentation

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.practicum.android.shoppinglist.core.model.ListIcon

/** Открытый диалог экрана. Хранится в SavedStateHandle, поэтому содержит только примитивы. */
@Serializable
sealed interface ListsDialog {
    @Serializable
    data object Create : ListsDialog

    @Serializable
    data class Rename(val listId: Long, val title: String) : ListsDialog

    @Serializable
    data class IconSheet(val listId: Long, val icon: ListIcon) : ListsDialog

    @Serializable
    data class Delete(val listId: Long, val title: String) : ListsDialog

    @Serializable
    data object DeleteAll : ListsDialog

    @Serializable
    data object Logout : ListsDialog
}

internal fun ListsDialog.toJson(): String = Json.encodeToString<ListsDialog>(this)

/** null, если сохранённое значение не удалось прочитать. */
internal fun listsDialogFromJson(json: String): ListsDialog? =
    runCatching { Json.decodeFromString<ListsDialog>(json) }.getOrNull()
