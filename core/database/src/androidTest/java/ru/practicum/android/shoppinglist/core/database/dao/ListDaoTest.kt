package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.SortMode

@RunWith(AndroidJUnit4::class)
class ListDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ListDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .build()
        dao = db.listDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun newListIsObservedLast() = runTest {
        val first = dao.insert(list(title = "Продукты", createdAt = 1))
        val second = dao.insert(list(title = "Подарки", createdAt = 2))

        val lists = dao.observeAll().first()

        assertEquals(listOf(first, second), lists.map { it.id })
        assertEquals("Подарки", lists.last().title)
    }

    @Test
    fun observeAllEmitsOnChanges() = runTest {
        dao.observeAll().test {
            assertEquals(emptyList<ListEntity>(), awaitItem())

            val id = dao.insert(list(title = "Продукты"))
            assertEquals(listOf("Продукты"), awaitItem().map { it.title })

            dao.updateTitle(id, "Дача")
            assertEquals(listOf("Дача"), awaitItem().map { it.title })

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateIconChangesOnlyThatList() = runTest {
        val target = dao.insert(list(title = "Питомцы", createdAt = 1))
        val other = dao.insert(list(title = "Продукты", createdAt = 2))

        dao.updateIcon(target, ListIcon.PETS)

        val icons = dao.observeAll().first().associate { it.id to it.icon }
        assertEquals(ListIcon.PETS, icons[target])
        assertEquals(ListIcon.SHOPPING_CART, icons[other])
    }

    @Test
    fun updateSortModeChangesOnlyThatList() = runTest {
        val target = dao.insert(list(title = "Продукты", createdAt = 1))
        val other = dao.insert(list(title = "Подарки", createdAt = 2))

        dao.updateSortMode(target, SortMode.ALPHABET)

        val modes = dao.observeAll().first().associate { it.id to it.sortMode }
        assertEquals(SortMode.ALPHABET, modes[target])
        assertEquals(SortMode.MANUAL, modes[other])
    }

    @Test
    fun deleteRemovesListAndItsProducts() = runTest {
        val removed = dao.insert(list(title = "Продукты", createdAt = 1))
        val kept = dao.insert(list(title = "Подарки", createdAt = 2))
        insertProduct(removed)
        insertProduct(kept)

        dao.delete(removed)

        assertEquals(listOf(kept), dao.observeAll().first().map { it.id })
        assertEquals(0, productCount(removed))
        assertEquals(1, productCount(kept))
    }

    @Test
    fun deleteAllRemovesEverything() = runTest {
        val id = dao.insert(list(title = "Продукты"))
        dao.insert(list(title = "Подарки"))
        insertProduct(id)

        dao.deleteAll()

        assertTrue(dao.observeAll().first().isEmpty())
        assertEquals(0, productCount(id))
    }

    @Test
    fun searchIgnoresCaseForCyrillicAndLatin() = runTest {
        dao.insert(list(title = "Продукты на неделю", createdAt = 1))
        dao.insert(list(title = "IKEA", createdAt = 2))
        dao.insert(list(title = "Подарки", createdAt = 3))

        assertEquals(listOf("Продукты на неделю"), dao.search("продукты").first().map { it.title })
        assertEquals(listOf("Продукты на неделю"), dao.search("НЕДЕЛ").first().map { it.title })
        assertEquals(listOf("IKEA"), dao.search("ikea").first().map { it.title })
    }

    @Test
    fun searchTreatsWildcardsAsText() = runTest {
        dao.insert(list(title = "Скидки 50%", createdAt = 1))
        dao.insert(list(title = "Продукты", createdAt = 2))

        assertEquals(listOf("Скидки 50%"), dao.search("%").first().map { it.title })
        assertTrue(dao.search("_").first().isEmpty())
    }

    @Test
    fun copyCreatesListWithSameIconAndProducts() = runTest {
        val source = dao.insert(list(title = "Продукты", createdAt = 1))
        dao.updateIcon(source, ListIcon.CAKE)
        insertProduct(source)
        insertProduct(source)

        val copyId = dao.copy(source, title = "Продукты (Копия)", createdAt = 2)

        val copy = requireNotNull(dao.getById(requireNotNull(copyId)))
        assertEquals("Продукты (Копия)", copy.title)
        assertEquals(ListIcon.CAKE, copy.icon)
        assertEquals(2L, copy.createdAt)
        assertEquals(2, productCount(copyId))
        assertEquals(2, productCount(source))
    }

    @Test
    fun copyOfMissingListReturnsNull() = runTest {
        assertNull(dao.copy(sourceId = 42, title = "Копия", createdAt = 0))
        assertTrue(dao.observeAll().first().isEmpty())
    }

    private fun list(title: String, createdAt: Long = 0) = ListEntity(
        title = title,
        icon = ListIcon.SHOPPING_CART,
        sortMode = SortMode.entries.first(),
        createdAt = createdAt,
    )

    private fun insertProduct(listId: Long) {
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO products (list_id, name, quantity, unit, is_bought, position) VALUES (?, 'Молоко', 1, NULL, 0, 0)",
            arrayOf(listId),
        )
    }

    private fun productCount(listId: Long): Int =
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM products WHERE list_id = ?", arrayOf(listId))
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
}
