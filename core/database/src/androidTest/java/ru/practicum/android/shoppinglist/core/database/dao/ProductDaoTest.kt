package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.SortMode

@RunWith(AndroidJUnit4::class)
class ProductDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ProductDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .build()
        dao = db.productDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun copyProductsDuplicatesAllFieldsIntoTargetList() = runTest {
        val source = insertList()
        val target = insertList()
        insertProduct(source, name = "Молоко", quantity = 1.5, unit = "LITER", isBought = true, position = 0)
        insertProduct(source, name = "Хлеб", quantity = 1.0, unit = null, isBought = false, position = 1)

        dao.copyProducts(sourceId = source, targetId = target)

        assertEquals(products(source), products(target))
        assertEquals(2, products(source).size)
    }

    @Test
    fun copyProductsIgnoresOtherLists() = runTest {
        val source = insertList()
        val other = insertList()
        val target = insertList()
        insertProduct(source, name = "Молоко")
        insertProduct(other, name = "Сыр")

        dao.copyProducts(sourceId = source, targetId = target)

        assertEquals(listOf("Молоко"), products(target).map { it.name })
    }

    private suspend fun insertList(): Long = db.listDao().insert(
        ListEntity(title = "Продукты", icon = ListIcon.DEFAULT, sortMode = SortMode.MANUAL, createdAt = 0),
    )

    private fun insertProduct(
        listId: Long,
        name: String,
        quantity: Double = 1.0,
        unit: String? = null,
        isBought: Boolean = false,
        position: Int = 0,
    ) {
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO products (list_id, name, quantity, unit, is_bought, position) VALUES (?, ?, ?, ?, ?, ?)",
            arrayOf<Any?>(listId, name, quantity, unit, if (isBought) 1 else 0, position),
        )
    }

    private fun products(listId: Long): List<ProductRow> =
        db.openHelper.readableDatabase.query(
            "SELECT name, quantity, unit, is_bought, position FROM products WHERE list_id = ? ORDER BY position",
            arrayOf(listId),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ProductRow(
                            name = cursor.getString(0),
                            quantity = cursor.getDouble(1),
                            unit = if (cursor.isNull(2)) null else cursor.getString(2),
                            isBought = cursor.getInt(3) == 1,
                            position = cursor.getInt(4),
                        ),
                    )
                }
            }
        }

    private data class ProductRow(
        val name: String,
        val quantity: Double,
        val unit: String?,
        val isBought: Boolean,
        val position: Int,
    )
}
