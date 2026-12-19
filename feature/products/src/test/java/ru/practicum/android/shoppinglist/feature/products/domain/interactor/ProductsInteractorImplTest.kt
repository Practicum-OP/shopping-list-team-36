package ru.practicum.android.shoppinglist.feature.products.domain.interactor

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.domain.repository.ProductsRepository

class ProductsInteractorImplTest {

    private val repository = FakeProductsRepository()
    private val interactor = ProductsInteractorImpl(repository)

    @Test
    fun addProductTrimsNameAndReturnsRepositoryId() = runTest {
        val id = requireNotNull(interactor.addProduct(10L, "  Молоко  ", 2.0, MeasureUnit.LITER))

        assertEquals(1L, id)
        val request = repository.addRequests.single()
        assertEquals(10L, request.listId)
        assertEquals("Молоко", request.name)
        assertEquals(2.0, request.quantity, 0.0)
        assertEquals(MeasureUnit.LITER, request.unit)
    }

    @Test
    fun addProductWithBlankNameIsNotSaved() = runTest {
        assertNull(interactor.addProduct(10L, "   ", 1.0, null))
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun addProductWithInvalidQuantityIsNotSaved() = runTest {
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { quantity ->
            assertNull(interactor.addProduct(10L, "Молоко", quantity, null))
        }
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun addProductAllowsMissingUnit() = runTest {
        interactor.addProduct(10L, "Соль", 1.0, null)

        assertNull(repository.addRequests.single().unit)
    }

    @Test
    fun addProductReturnsNullWhenRepositoryRejectsProduct() = runTest {
        repository.addProductResult = null

        assertNull(interactor.addProduct(10L, "Молоко", 1.0, null))
        assertEquals(1, repository.addRequests.size)
    }

    @Test
    fun updateProductTrimsNameAndPassesOnlyEditableFields() = runTest {
        val product = Product(
            id = 5L,
            listId = 10L,
            name = "  Кефир  ",
            quantity = 1.5,
            unit = MeasureUnit.LITER,
            isBought = true,
            position = 3,
        )

        assertTrue(interactor.updateProduct(product))

        assertEquals(
            UpdateRequest(5L, "Кефир", 1.5, MeasureUnit.LITER),
            repository.updateRequests.single(),
        )
    }

    @Test
    fun updateProductWithBlankNameIsNotSaved() = runTest {
        val product = Product(5L, 10L, "   ", 1.0, null, false, 0)

        assertFalse(interactor.updateProduct(product))
        assertTrue(repository.updateRequests.isEmpty())
    }

    @Test
    fun updateProductWithInvalidQuantityIsNotSaved() = runTest {
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { quantity ->
            val product = Product(5L, 10L, "Молоко", quantity, null, false, 0)
            assertFalse(interactor.updateProduct(product))
        }
        assertTrue(repository.updateRequests.isEmpty())
    }

    @Test
    fun updateProductReturnsRepositoryResult() = runTest {
        repository.updateResult = false
        val product = Product(5L, 10L, "Молоко", 1.0, null, false, 0)

        assertFalse(interactor.updateProduct(product))
        assertEquals(
            UpdateRequest(5L, "Молоко", 1.0, null),
            repository.updateRequests.single(),
        )
    }

    @Test
    fun setBoughtDelegatesToRepository() = runTest {
        interactor.setBought(5L, true)

        assertEquals(listOf(5L to true), repository.boughtUpdates)
    }

    @Test
    fun deleteProductDelegatesToRepository() = runTest {
        interactor.deleteProduct(5L)

        assertEquals(listOf(5L), repository.deletedProductIds)
    }

    @Test
    fun deleteAllProductsDelegatesToRepository() = runTest {
        interactor.deleteAllProducts(10L)

        assertEquals(listOf(10L), repository.deletedAllListIds)
    }

    @Test
    fun deleteBoughtProductsDelegatesToRepository() = runTest {
        interactor.deleteBoughtProducts(10L)

        assertEquals(listOf(10L), repository.deletedBoughtListIds)
    }

    @Test
    fun setSortModeDelegatesToRepository() = runTest {
        interactor.setSortMode(10L, SortMode.ALPHABET)

        assertEquals(listOf(10L to SortMode.ALPHABET), repository.sortModes)
    }

    @Test
    fun updateOrderDelegatesToRepository() = runTest {
        interactor.updateOrder(10L, listOf(3L, 1L, 2L))

        assertEquals(listOf(10L to listOf(3L, 1L, 2L)), repository.orderUpdates)
    }

    @Test
    fun observeListEmitsRepositoryData() = runTest {
        val list = ShoppingList(
            id = 10L,
            title = "Продукты",
            icon = ListIcon.DEFAULT,
            sortMode = SortMode.MANUAL,
        )

        interactor.observeList(10L).test {
            assertNull(awaitItem())

            repository.list.value = list
            assertEquals(list, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeProductsEmitsRepositoryData() = runTest {
        val product = Product(1L, 10L, "Молоко", 1.0, MeasureUnit.PIECE, false, 0)

        interactor.observeProducts(10L).test {
            assertEquals(emptyList<Product>(), awaitItem())

            repository.products.value = listOf(product)
            assertEquals(listOf(product), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    private class FakeProductsRepository : ProductsRepository {
        val list = MutableStateFlow<ShoppingList?>(null)
        val products = MutableStateFlow(emptyList<Product>())
        val addRequests = mutableListOf<AddRequest>()
        val updateRequests = mutableListOf<UpdateRequest>()
        val boughtUpdates = mutableListOf<Pair<Long, Boolean>>()
        val deletedProductIds = mutableListOf<Long>()
        val deletedAllListIds = mutableListOf<Long>()
        val deletedBoughtListIds = mutableListOf<Long>()
        val sortModes = mutableListOf<Pair<Long, SortMode>>()
        val orderUpdates = mutableListOf<Pair<Long, List<Long>>>()
        var updateResult = true
        var addProductResult: Long? = 1L

        override fun observeList(listId: Long): Flow<ShoppingList?> = list

        override fun observeProducts(listId: Long): Flow<List<Product>> = products

        override suspend fun addProduct(
            listId: Long,
            name: String,
            quantity: Double,
            unit: MeasureUnit?,
        ): Long? {
            addRequests += AddRequest(listId, name, quantity, unit)
            return addProductResult
        }

        override suspend fun updateProduct(
            id: Long,
            name: String,
            quantity: Double,
            unit: MeasureUnit?,
        ): Boolean {
            updateRequests += UpdateRequest(id, name, quantity, unit)
            return updateResult
        }

        override suspend fun setBought(productId: Long, isBought: Boolean) {
            boughtUpdates += productId to isBought
        }

        override suspend fun deleteProduct(productId: Long) {
            deletedProductIds += productId
        }

        override suspend fun deleteAllProducts(listId: Long) {
            deletedAllListIds += listId
        }

        override suspend fun deleteBoughtProducts(listId: Long) {
            deletedBoughtListIds += listId
        }

        override suspend fun setSortMode(listId: Long, sortMode: SortMode) {
            sortModes += listId to sortMode
        }

        override suspend fun updateOrder(listId: Long, productIds: List<Long>) {
            orderUpdates += listId to productIds
        }
    }

    private data class AddRequest(
        val listId: Long,
        val name: String,
        val quantity: Double,
        val unit: MeasureUnit?,
    )

    private data class UpdateRequest(
        val id: Long,
        val name: String,
        val quantity: Double,
        val unit: MeasureUnit?,
    )
}
