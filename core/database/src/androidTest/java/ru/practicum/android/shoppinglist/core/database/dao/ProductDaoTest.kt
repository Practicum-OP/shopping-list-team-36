package ru.practicum.android.shoppinglist.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.SortMode

@RunWith(AndroidJUnit4::class)
class ProductDaoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var dao: ProductDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.productDao()
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(FILE_DB_NAME)
    }

    @Test
    fun productIsSavedWithQuantityAndUnit() = runTest {
        val listId = insertList()
        dao.insert(listId, name = "Молоко", quantity = 1.5, unit = MeasureUnit.LITER)
        dao.insert(listId, name = "Хлеб", quantity = 1.0, unit = null)

        val (milk, bread) = products(listId)
        assertEquals("Молоко", milk.name)
        assertEquals(1.5, milk.quantity, 0.0)
        assertEquals(MeasureUnit.LITER, milk.unit)
        assertFalse(milk.isBought)
        assertEquals(null, bread.unit)
    }

    @Test
    fun insertAppendsToEndOfList() = runTest {
        val listId = insertList()
        val other = insertList()
        add(other, "Сыр")

        val first = add(listId, "Молоко")
        val second = add(listId, "Хлеб")

        assertEquals(listOf(first to 0, second to 1), products(listId).map { it.id to it.position })
    }

    @Test
    fun insertAfterDeletionKeepsPositionsUnique() = runTest {
        val listId = insertList()
        add(listId, "Молоко")
        val middle = add(listId, "Хлеб")
        add(listId, "Сыр")

        dao.delete(middle)
        add(listId, "Масло")

        assertEquals(listOf(0, 2, 3), products(listId).map { it.position })
    }

    @Test
    fun observeByListReturnsOnlyProductsOfThatList() = runTest {
        val target = insertList()
        add(target, "Молоко")
        add(insertList(), "Хлеб")

        assertEquals(listOf("Молоко"), names(target))
    }

    @Test
    fun manualModeSortsByPosition() = runTest {
        val listId = insertList(SortMode.MANUAL)
        add(listId, "Яблоки")
        val bananas = add(listId, "Бананы")
        val cherries = add(listId, "Вишня")

        dao.updatePosition(listId, bananas, 2)
        dao.updatePosition(listId, cherries, 1)

        assertEquals(listOf("Яблоки", "Вишня", "Бананы"), names(listId))
    }

    @Test
    fun alphabetModeSortsByNameIgnoringCase() = runTest {
        val listId = insertList(SortMode.ALPHABET)
        add(listId, "яблоки")
        add(listId, "Бананы")
        add(listId, "вишня")
        add(listId, "Арбуз")

        assertEquals(listOf("Арбуз", "Бананы", "вишня", "яблоки"), names(listId))
    }

    @Test
    fun observeByListEmitsOnSortModeChange() = runTest {
        val listId = insertList(SortMode.MANUAL)
        add(listId, "Яблоки")
        add(listId, "Бананы")

        dao.observeByList(listId).test {
            assertEquals(listOf("Яблоки", "Бананы"), awaitItem().map { it.name })

            db.listDao().updateSortMode(listId, SortMode.ALPHABET)
            assertEquals(listOf("Бананы", "Яблоки"), awaitItem().map { it.name })

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateChangesProduct() = runTest {
        val listId = insertList()
        add(listId, "Молоко")

        dao.update(products(listId).single().copy(name = "Кефир", quantity = 2.0, unit = MeasureUnit.PACK))

        val updated = products(listId).single()
        assertEquals("Кефир", updated.name)
        assertEquals(2.0, updated.quantity, 0.0)
        assertEquals(MeasureUnit.PACK, updated.unit)
    }

    @Test
    fun updatePositionIgnoresProductOfOtherList() = runTest {
        val listId = insertList()
        add(listId, "Молоко")
        val bread = add(listId, "Хлеб")

        dao.updatePosition(listId = insertList(), itemId = bread, position = 0)

        assertEquals(1, products(listId).single { it.id == bread }.position)
    }

    @Test
    fun positionSurvivesDatabaseReopen() = runTest {
        db.close()
        db = fileDatabase()
        val listId = db.listDao().insert(list(SortMode.MANUAL))
        val apples = db.productDao().insert(listId, "Яблоки", quantity = 1.0, unit = null)
        val bananas = db.productDao().insert(listId, "Бананы", quantity = 1.0, unit = null)
        db.productDao().updatePosition(listId, apples, 1)
        db.productDao().updatePosition(listId, bananas, 0)
        db.close()

        db = fileDatabase()

        assertEquals(listOf("Бананы", "Яблоки"), db.productDao().observeByList(listId).first().map { it.name })
    }

    @Test
    fun toggleBoughtSwitchesFlagAndKeepsPosition() = runTest {
        val listId = insertList()
        add(listId, "Молоко")
        val bread = add(listId, "Хлеб")

        dao.toggleBought(bread)
        val bought = products(listId).single { it.id == bread }
        assertTrue(bought.isBought)
        assertEquals(1, bought.position)

        dao.toggleBought(bread)
        assertFalse(products(listId).single { it.id == bread }.isBought)
    }

    @Test
    fun deleteRemovesOnlyThatProduct() = runTest {
        val listId = insertList()
        val milk = add(listId, "Молоко")
        add(listId, "Хлеб")

        dao.delete(milk)

        assertEquals(listOf("Хлеб"), names(listId))
    }

    @Test
    fun deleteAllClearsOnlyThatList() = runTest {
        val target = insertList()
        val other = insertList()
        add(target, "Молоко")
        add(target, "Хлеб")
        add(other, "Сыр")

        dao.deleteAll(target)

        assertTrue(names(target).isEmpty())
        assertEquals(listOf("Сыр"), names(other))
    }

    @Test
    fun deleteBoughtKeepsNotBoughtProducts() = runTest {
        val target = insertList()
        val other = insertList()
        dao.toggleBought(add(target, "Молоко"))
        add(target, "Хлеб")
        dao.toggleBought(add(other, "Сыр"))

        dao.deleteBought(target)

        assertEquals(listOf("Хлеб"), names(target))
        assertEquals(listOf("Сыр"), names(other))
    }

    @Test
    fun copyProductsDuplicatesAllFieldsIntoTargetList() = runTest {
        val source = insertList()
        val target = insertList()
        dao.insert(source, name = "Молоко", quantity = 1.5, unit = MeasureUnit.LITER)
        dao.toggleBought(add(source, "Хлеб"))

        dao.copyProducts(sourceId = source, targetId = target)

        assertEquals(withoutIds(source), withoutIds(target))
        assertEquals(2, products(source).size)
    }

    @Test
    fun copyProductsIgnoresOtherLists() = runTest {
        val source = insertList()
        val target = insertList()
        add(source, "Молоко")
        add(insertList(), "Сыр")

        dao.copyProducts(sourceId = source, targetId = target)

        assertEquals(listOf("Молоко"), names(target))
    }

    private suspend fun insertList(sortMode: SortMode = SortMode.MANUAL): Long = db.listDao().insert(list(sortMode))

    private fun list(sortMode: SortMode) = ListEntity(
        title = "Продукты",
        icon = ListIcon.DEFAULT,
        sortMode = sortMode,
        createdAt = 0,
    )

    private suspend fun add(listId: Long, name: String): Long =
        dao.insert(listId, name, quantity = 1.0, unit = MeasureUnit.PIECE)

    private suspend fun products(listId: Long): List<ProductEntity> = dao.observeByList(listId).first()

    private suspend fun withoutIds(listId: Long): List<ProductEntity> =
        products(listId).map { it.copy(id = 0, listId = 0) }

    private suspend fun names(listId: Long): List<String> = products(listId).map { it.name }

    private fun fileDatabase(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, FILE_DB_NAME).build()

    private companion object {
        const val FILE_DB_NAME = "product_dao_test.db"
    }
}
