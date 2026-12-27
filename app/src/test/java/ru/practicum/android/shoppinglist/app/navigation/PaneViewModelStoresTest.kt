package ru.practicum.android.shoppinglist.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class PaneViewModelStoresTest {

    private val parent = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private val stores = PaneViewModelStores()
    private val cleared = mutableListOf<Long>()

    @Test
    fun `store is kept while list stays selected`() {
        open(FIRST_LIST)
        val store = stores.ownerFor(FIRST_LIST, parent).viewModelStore

        stores.retainOnly(FIRST_LIST)

        assertSame(store, stores.ownerFor(FIRST_LIST, parent).viewModelStore)
        assertEquals(emptyList<Long>(), cleared)
    }

    @Test
    fun `view model of previous list is cleared when another list is selected`() {
        open(FIRST_LIST)
        val store = stores.ownerFor(FIRST_LIST, parent).viewModelStore
        open(SECOND_LIST)

        stores.retainOnly(SECOND_LIST)

        assertEquals(listOf(FIRST_LIST), cleared)
        assertNotSame(store, stores.ownerFor(FIRST_LIST, parent).viewModelStore)
    }

    @Test
    fun `view model is cleared when nothing is selected`() {
        open(FIRST_LIST)

        stores.retainOnly(null)

        assertEquals(listOf(FIRST_LIST), cleared)
    }

    @Test
    fun `view model is cleared together with parent screen`() {
        val parentStore = ViewModelStore().apply { put("stores", stores) }
        open(FIRST_LIST)

        parentStore.clear()

        assertEquals(listOf(FIRST_LIST), cleared)
    }

    private fun open(listId: Long) {
        val viewModel = object : ViewModel() {
            override fun onCleared() {
                cleared += listId
            }
        }
        stores.ownerFor(listId, parent).viewModelStore.put("products", viewModel)
    }

    private companion object {
        const val FIRST_LIST = 1L
        const val SECOND_LIST = 2L
    }
}
