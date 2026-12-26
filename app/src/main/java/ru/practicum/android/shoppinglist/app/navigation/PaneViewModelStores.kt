package ru.practicum.android.shoppinglist.app.navigation

import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/**
 * Хранит ViewModel правой панели отдельно от экрана списков.
 *
 * Без этого ViewModel каждого открытого списка жила бы до закрытия экрана списков
 * и продолжала слушать базу. Сам держатель - ViewModel, поэтому переживает поворот.
 */
internal class PaneViewModelStores : ViewModel() {

    private val stores = mutableMapOf<Long, ViewModelStore>()

    /** Владелец ViewModel для списка [listId]. Фабрика и сохранение состояния берутся у [parent]. */
    fun ownerFor(listId: Long, parent: ViewModelStoreOwner): ViewModelStoreOwner {
        val store = stores.getOrPut(listId) { ViewModelStore() }
        return if (parent is HasDefaultViewModelProviderFactory) {
            object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory by parent {
                override val viewModelStore = store
            }
        } else {
            object : ViewModelStoreOwner {
                override val viewModelStore = store
            }
        }
    }

    /** Очищает ViewModel всех списков, кроме [listId]. */
    fun retainOnly(listId: Long?) {
        val iterator = stores.iterator()
        while (iterator.hasNext()) {
            val (id, store) = iterator.next()
            if (id != listId) {
                iterator.remove()
                store.clear()
            }
        }
    }

    override fun onCleared() = retainOnly(null)
}
