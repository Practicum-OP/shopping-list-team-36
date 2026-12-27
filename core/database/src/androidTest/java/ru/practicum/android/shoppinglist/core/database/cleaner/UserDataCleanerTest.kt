package ru.practicum.android.shoppinglist.core.database.cleaner

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.entity.ItemNameEntity
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.SortMode
import java.io.File

@RunWith(AndroidJUnit4::class)
class UserDataCleanerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var cleaner: UserDataCleaner

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        cleaner = UserDataCleanerImpl(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun clearRemovesListsProductsAndItemNames() = runTest {
        fillDatabase()

        cleaner.clearUserData()

        assertDatabaseEmpty()
    }

    @Test
    fun clearOnEmptyDatabaseDoesNothing() = runTest {
        cleaner.clearUserData()

        assertDatabaseEmpty()
    }

    @Test
    fun repeatedClearIsSafe() = runTest {
        fillDatabase()

        cleaner.clearUserData()
        cleaner.clearUserData()

        assertDatabaseEmpty()
    }

    @Test
    fun newDataIsSavedAfterClear() = runTest {
        fillDatabase()
        cleaner.clearUserData()

        val listId = db.listDao().insert(list("Дача"))
        db.productDao().insert(product(listId, "Семена"))

        assertEquals(listOf("Дача"), db.listDao().observeAll().first().map { it.title })
        assertEquals(listOf("Семена"), db.productDao().observeByList(listId).first().map { it.name })
    }

    @Test
    fun clearKeepsSettings() = runTest {
        val file = File(context.filesDir, "datastore/user_data_cleaner_test.preferences_pb")
        file.delete()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val settings = PreferenceDataStoreFactory.create(scope = scope) { file }
        try {
            settings.edit {
                it[THEME_KEY] = "dark"
                it[ONBOARDING_KEY] = true
            }
            fillDatabase()

            cleaner.clearUserData()

            val preferences = settings.data.first()
            assertEquals("dark", preferences[THEME_KEY])
            assertEquals(true, preferences[ONBOARDING_KEY])
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    private suspend fun fillDatabase() {
        val groceries = db.listDao().insert(list("Продукты"))
        val gifts = db.listDao().insert(list("Подарки"))
        db.productDao().insert(product(groceries, "Молоко"))
        db.productDao().insert(product(groceries, "Хлеб"))
        db.productDao().insert(product(gifts, "Книга"))
        db.itemNameDao().insert(ItemNameEntity("Молоко"))
        db.itemNameDao().insert(ItemNameEntity("Хлеб"))
    }

    private fun assertDatabaseEmpty() {
        TABLES.forEach { table ->
            assertTrue("$table не пустая", count(table) == 0)
        }
    }

    private fun count(table: String): Int =
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private fun list(title: String) =
        ListEntity(title = title, icon = ListIcon.DEFAULT, sortMode = SortMode.MANUAL, createdAt = 0)

    private fun product(listId: Long, name: String) =
        ProductEntity(listId = listId, name = name, quantity = 1.0, unit = null, isBought = false, position = 0)

    private companion object {
        val TABLES = listOf("lists", "products", "item_names")
        val THEME_KEY = stringPreferencesKey("theme_mode")
        val ONBOARDING_KEY = booleanPreferencesKey("onboarding_shown")
    }
}
