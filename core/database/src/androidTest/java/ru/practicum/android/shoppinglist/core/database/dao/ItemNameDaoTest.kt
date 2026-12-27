package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.entity.ItemNameEntity
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.SortMode

@RunWith(AndroidJUnit4::class)
class ItemNameDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ItemNameDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .build()
        dao = db.itemNameDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun namesAccumulateWithoutDuplicates() = runTest {
        insert("Молоко")
        insert("Молоко")
        insert("Масло")

        assertEquals(listOf("Масло", "Молоко"), dao.search("м", LIMIT).first())
    }

    @Test
    fun namesStayAfterProductDeletion() = runTest {
        val listId = db.listDao().insert(
            ListEntity(title = "Продукты", icon = ListIcon.DEFAULT, sortMode = SortMode.MANUAL, createdAt = 0),
        )
        val productId = db.productDao().insert(
            ProductEntity(listId = listId, name = "Молоко", quantity = 1.0, unit = null, isBought = false, position = 0),
        )
        insert("Молоко")

        db.productDao().delete(productId)

        assertEquals(listOf("Молоко"), dao.search("мол", LIMIT).first())
    }

    @Test
    fun searchPutsPrefixMatchesFirst() = runTest {
        insert("Кокосовое молоко")
        insert("Молоко")
        insert("Хлеб")

        assertEquals(listOf("Молоко", "Кокосовое молоко"), dao.search("МОЛ", LIMIT).first())
        assertEquals(listOf("Молоко"), dao.search("мол", limit = 1).first())
    }

    @Test
    fun searchEmitsOnNewName() = runTest {
        dao.search("хл", LIMIT).test {
            assertEquals(emptyList<String>(), awaitItem())

            insert("Хлеб")
            assertEquals(listOf("Хлеб"), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteAllRemovesNames() = runTest {
        insert("Молоко")
        insert("Хлеб")

        dao.deleteAll()

        assertEquals(emptyList<String>(), dao.search("", LIMIT).first())
    }

    private suspend fun insert(name: String) = dao.insert(ItemNameEntity(name))

    private companion object {
        const val LIMIT = 10
    }
}
