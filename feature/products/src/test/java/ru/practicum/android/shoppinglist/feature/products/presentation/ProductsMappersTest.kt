package ru.practicum.android.shoppinglist.feature.products.presentation

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode

class ProductsMappersTest {

    @Test
    fun alphabetSortPlacesYoNextToE() {
        val products = listOf(
            product(id = 1, name = "Яблоки", position = 0),
            product(id = 2, name = "ёлка", position = 1),
            product(id = 3, name = "Ежевика", position = 2),
            product(id = 4, name = "бананы", position = 3),
            product(id = 5, name = "Апельсины", position = 4),
        )

        val sorted = products.sortedFor(SortMode.ALPHABET).map { it.name }

        assertEquals(
            listOf("Апельсины", "бананы", "Ежевика", "ёлка", "Яблоки"),
            sorted,
        )
    }

    @Test
    fun alphabetSortIgnoresCaseAndFallsBackToPosition() {
        val products = listOf(
            product(id = 1, name = "яблоки", position = 1),
            product(id = 2, name = "Яблоки", position = 0),
        )

        val sorted = products.sortedFor(SortMode.ALPHABET).map { it.name }

        assertEquals(listOf("Яблоки", "яблоки"), sorted)
    }

    private fun product(id: Long, name: String, position: Int) = Product(
        id = id,
        listId = LIST_ID,
        name = name,
        quantity = 1.0,
        unit = null,
        isBought = false,
        position = position,
    )

    private companion object {
        const val LIST_ID = 1L
    }
}
