package ru.practicum.android.shoppinglist.core.auth.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import app.cash.turbine.test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import java.io.File
import java.io.IOException

class AuthDataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun preferences(scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.root, FILE_NAME) },
        )

    @Test
    fun emptyWhenNothingSaved() = runTest {
        val storage = AuthDataStore(preferences(backgroundScope))

        assertEquals(StoredSession(), storage.observeSession().first())
    }

    @Test
    fun sessionIsSavedInOneUpdate() = runTest {
        val storage = AuthDataStore(preferences(backgroundScope))

        storage.observeSession().test {
            assertEquals(StoredSession(), awaitItem())
            storage.saveSession(tokens, USER_ID)
            assertEquals(savedSession, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun refreshedTokensKeepUserId() = runTest {
        val storage = AuthDataStore(preferences(backgroundScope))
        storage.saveSession(tokens, USER_ID)

        storage.saveTokens(AuthTokens("access2", "refresh2"))

        assertEquals(
            savedSession.copy(accessToken = "access2", refreshToken = "refresh2"),
            storage.observeSession().first(),
        )
    }

    @Test
    fun clearRemovesEverything() = runTest {
        val preferences = preferences(backgroundScope)
        val storage = AuthDataStore(preferences)
        storage.saveSession(tokens, USER_ID)

        storage.clear()

        assertEquals(StoredSession(), storage.observeSession().first())
        assertTrue(preferences.data.first().asMap().isEmpty())
    }

    @Test
    fun sessionSurvivesRecreation() = runTest {
        val firstJob = Job()
        val firstScope = CoroutineScope(firstJob + StandardTestDispatcher(testScheduler))
        AuthDataStore(preferences(firstScope)).saveSession(tokens, USER_ID)
        firstJob.cancelAndJoin()

        val recreated = AuthDataStore(preferences(backgroundScope))

        assertEquals(savedSession, recreated.observeSession().first())
    }

    @Test
    fun readErrorGivesEmptySession() = runTest {
        val storage = AuthDataStore(
            object : DataStore<Preferences> {
                override val data: Flow<Preferences> = flow { throw IOException("read") }
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences) =
                    error("not used")
            },
        )

        assertEquals(StoredSession(), storage.observeSession().first())
    }

    private companion object {
        const val FILE_NAME = "auth.preferences_pb"
        const val USER_ID = 42L
        val tokens = AuthTokens(accessToken = "access", refreshToken = "refresh")
        val savedSession = StoredSession("access", "refresh", USER_ID, AuthDataStore.STATUS_AUTHORIZED)
    }
}
