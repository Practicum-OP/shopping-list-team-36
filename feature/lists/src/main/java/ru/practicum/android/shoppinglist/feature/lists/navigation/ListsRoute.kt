package ru.practicum.android.shoppinglist.feature.lists.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.feature.lists.ui.ListsScreen

@Serializable
data object ListsRoute

fun NavGraphBuilder.listsScreen(onListClick: (listId: Long) -> Unit, onLogout: () -> Unit) {
    composable<ListsRoute> {
        ListsScreen(onListClick = onListClick, onLogout = onLogout)
    }
}
