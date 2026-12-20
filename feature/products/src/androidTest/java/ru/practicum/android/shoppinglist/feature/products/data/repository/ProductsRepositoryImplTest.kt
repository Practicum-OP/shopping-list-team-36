package ru.practicum.android.shoppinglist.feature.products.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode

@RunWith(AndroidJUnit4::class)
class ProductsRepositoryImplTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var repository: ProductsRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = ProductsRepositoryImpl(
            database = db,
            productDao = db.productDao(),
            listDao = db.listDao(),
            itemNameDao = db.itemNameDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addProductAppendsProductWithGivenFields() = runTest {
        val listId = insertList()

        repository.addProduct(listId, "Молоко", 2.0, MeasureUnit.LITER)
        repository.addProduct(listId, "Хлеб", 1.0, null)

        val products = repository.observeProducts(listId).first()
        assertEquals(listOf("Молоко", "Хлеб"), products.map { it.name })
        assertEquals(listOf(0, 1), products.map { it.position })
        val milk = products.first()
        assertEquals(2.0, milk.quantity, 0.0)
        assertEquals(MeasureUnit.LITER, milk.unit)
        assertFalse(milk.isBought)
        assertNull(products.last().unit)
    }

    @Test
    fun addProductSavesNameForSuggestionsWithoutDuplicates() = runTest {
        val listId = insertList()

        repository.addProduct(listId, "Молоко", 1.0, null)
        repository.addProduct(listId, "Молоко", 1.0, null)

        assertEquals(
            listOf("Молоко"),
            db.itemNameDao().search("мол", SUGGESTIONS_LIMIT).first(),
        )
    }

    @Test
    fun addProductToMissingListReturnsNullAndSavesNothing() = runTest {
        val existingList = insertList()
        addProduct(existingList, "Хлеб")

        val result = repository.addProduct(MISSING_ID, "Молоко", 1.0, MeasureUnit.PIECE)

        assertNull(result)
        assertTrue(repository.observeProducts(MISSING_ID).first().isEmpty())
        assertTrue(db.itemNameDao().search("мол", SUGGESTIONS_LIMIT).first().isEmpty())
        assertEquals(
            listOf("Хлеб"),
            repository.observeProducts(existingList).first().map { it.name },
        )
    }

    @Test
    fun updateProductChangesFieldsAndSavesNewNameForSuggestions() = runTest {
        val listId = insertList()
        val product = addProduct(listId, "Молоко")

        val updated = repository.updateProduct(
            id = product.id,
            name = "Кефир",
            quantity = 2.0,
            unit = MeasureUnit.LITER,
        )

        assertTrue(updated)
        val saved = repository.observeProducts(listId).first().single()
        assertEquals(product.id, saved.id)
        assertEquals("Кефир", saved.name)
        assertEquals(2.0, saved.quantity, 0.0)
        assertEquals(MeasureUnit.LITER, saved.unit)
        assertEquals(product.position, saved.position)
        assertFalse(saved.isBought)
        assertEquals(
            listOf("Кефир"),
            db.itemNameDao().search("кеф", SUGGESTIONS_LIMIT).first(),
        )
    }

    @Test
    fun updateMissingProductReturnsFalseAndDoesNotSaveSuggestion() = runTest {
        insertList()

        assertFalse(repository.updateProduct(MISSING_ID, "Призрак", 1.0, null))

        assertTrue(db.itemNameDao().search("призрак", SUGGESTIONS_LIMIT).first().isEmpty())
    }

    @Test
    fun updateProductKeepsListPositionAndBoughtFlag() = runTest {
        val listId = insertList()
        val otherListId = insertList(title = "Дом")
        val milk = addProduct(listId, "Молоко")
        val bread = addProduct(listId, "Хлеб")
        repository.setBought(milk.id, true)
        repository.updateOrder(listId, listOf(bread.id, milk.id))

        assertTrue(repository.updateProduct(milk.id, "Кефир", 2.0, MeasureUnit.LITER))

        val saved = repository.observeProducts(listId).first().single { it.id == milk.id }
        assertEquals("Кефир", saved.name)
        assertEquals(2.0, saved.quantity, 0.0)
        assertEquals(MeasureUnit.LITER, saved.unit)
        assertEquals(listId, saved.listId)
        assertEquals(1, saved.position)
        assertTrue(saved.isBought)
        assertTrue(repository.observeProducts(otherListId).first().isEmpty())
        assertEquals(
            listOf("Хлеб", "Кефир"),
            repository.observeProducts(listId).first().map { it.name },
        )
    }

    @Test
    fun setBoughtSavesFlagWithoutChangingOrder() = runTest {
        val listId = insertList()
        val milk = addProduct(listId, "Молоко")
        addProduct(listId, "Хлеб")

        repository.setBought(milk.id, true)

        val bought = repository.observeProducts(listId).first()
        assertTrue(bought.first { it.id == milk.id }.isBought)
        assertEquals(listOf("Молоко", "Хлеб"), bought.map { it.name })
        assertEquals(listOf(0, 1), bought.map { it.position })

        repository.setBought(milk.id, false)

        assertFalse(repository.observeProducts(listId).first().first { it.id == milk.id }.isBought)
    }

    @Test
    fun deleteProductRemovesOnlyTargetProduct() = runTest {
        val listId = insertList()
        val milk = addProduct(listId, "Молоко")
        addProduct(listId, "Хлеб")

        repository.deleteProduct(milk.id)

        assertEquals(
            listOf("Хлеб"),
            repository.observeProducts(listId).first().map { it.name },
        )
    }

    @Test
    fun deleteAllProductsClearsOnlyThatList() = runTest {
        val target = insertList()
        val other = insertList()
        addProduct(target, "Молоко")
        addProduct(target, "Хлеб")
        addProduct(other, "Сыр")

        repository.deleteAllProducts(target)

        assertTrue(repository.observeProducts(target).first().isEmpty())
        assertEquals(
            listOf("Сыр"),
            repository.observeProducts(other).first().map { it.name },
        )
    }

    @Test
    fun deleteBoughtProductsKeepsNotBoughtProducts() = runTest {
        val target = insertList()
        val other = insertList()
        val milk = addProduct(target, "Молоко")
        addProduct(target, "Хлеб")
        repository.setBought(milk.id, true)
        val cheese = addProduct(other, "Сыр")
        repository.setBought(cheese.id, true)

        repository.deleteBoughtProducts(target)

        assertEquals(
            listOf("Хлеб"),
            repository.observeProducts(target).first().map { it.name },
        )
        assertEquals(
            listOf("Сыр"),
            repository.observeProducts(other).first().map { it.name },
        )
    }

    @Test
    fun setSortModeReordersProductsAndRestoresManualOrder() = runTest {
        val listId = insertList()
        addProduct(listId, "Яблоки")
        addProduct(listId, "Бананы")
        addProduct(listId, "Апельсины")

        repository.setSortMode(listId, SortMode.ALPHABET)

        assertEquals(
            listOf("Апельсины", "Бананы", "Яблоки"),
            repository.observeProducts(listId).first().map { it.name },
        )
        assertEquals(SortMode.ALPHABET, repository.observeList(listId).first()?.sortMode)

        repository.setSortMode(listId, SortMode.MANUAL)

        assertEquals(
            listOf("Яблоки", "Бананы", "Апельсины"),
            repository.observeProducts(listId).first().map { it.name },
        )
    }

    @Test
    fun updateOrderSetsPositionsFromGivenOrder() = runTest {
        val listId = insertList()
        val milk = addProduct(listId, "Молоко")
        val bread = addProduct(listId, "Хлеб")
        val cheese = addProduct(listId, "Сыр")

        repository.updateOrder(listId, listOf(cheese.id, milk.id, bread.id))

        val products = repository.observeProducts(listId).first()
        assertEquals(listOf("Сыр", "Молоко", "Хлеб"), products.map { it.name })
        assertEquals(listOf(0, 1, 2), products.map { it.position })
    }

    @Test
    fun observeListMapsListAndReturnsNullWhenMissing() = runTest {
        val listId = insertList(title = "Продукты")

        assertEquals(
            ShoppingList(
                id = listId,
                title = "Продукты",
                icon = ListIcon.DEFAULT,
                sortMode = SortMode.MANUAL,
            ),
            repository.observeList(listId).first(),
        )
        assertNull(repository.observeList(MISSING_ID).first())
    }

    private suspend fun insertList(
        title: String = "Продукты",
        sortMode: SortMode = SortMode.MANUAL,
    ): Long = db.listDao().insert(
        ListEntity(
            title = title,
            icon = ListIcon.DEFAULT,
            sortMode = sortMode,
            createdAt = 0,
        ),
    )

    private suspend fun addProduct(listId: Long, name: String): Product {
        repository.addProduct(listId, name, 1.0, MeasureUnit.PIECE)
        return repository.observeProducts(listId).first().single { it.name == name }
    }

    private companion object {
        const val MISSING_ID = 999L
        const val SUGGESTIONS_LIMIT = 10
    }
}
