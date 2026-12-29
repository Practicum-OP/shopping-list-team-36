package ru.practicum.android.shoppinglist.core.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.rules.ExternalResource
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.auth.di.AuthQualifiers
import ru.practicum.android.shoppinglist.core.auth.di.authCoreModule
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.core.database.cleaner.UserDataCleaner
import ru.practicum.android.shoppinglist.core.network.di.baseUrlQualifier
import ru.practicum.android.shoppinglist.core.network.di.networkModule
import java.util.concurrent.CopyOnWriteArrayList

/** Настоящий граф Koin и локальный сервер. Подменены только адрес, хранилище и очистка базы. */
internal class TestNetwork : ExternalResource() {

    data class Sent(val method: String, val path: String, val headers: Map<String, String>, val body: String)

    val sent = CopyOnWriteArrayList<Sent>()
    var respond: (Sent) -> MockResponse = { MockResponse().setBody("{}") }

    private val server = MockWebServer()
    lateinit var koin: Koin
        private set

    val session: AuthSessionInteractor get() = koin.get()

    override fun before() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val item = Sent(
                    method = request.method.orEmpty(),
                    path = request.path.orEmpty(),
                    headers = request.headers.toMap(),
                    body = request.body.readUtf8(),
                )
                sent += item
                return respond(item)
            }
        }
        server.start()
        koin = koinApplication {
            allowOverride(true)
            modules(
                authCoreModule,
                networkModule,
                module {
                    single(baseUrlQualifier) { server.url("/functions/v1/").toString() }
                    single<DataStore<Preferences>>(AuthQualifiers.authDataStore) { InMemoryPreferences() }
                    single { UserDataCleaner { } }
                },
            )
        }.koin
    }

    override fun after() {
        koin.close()
        server.shutdown()
    }

    fun logIn(accessToken: String = "access1") =
        runBlocking { session.onLoginSuccess(AuthTokens(accessToken, "refresh1"), userId = 42L) }

    fun currentSession(): SessionState = runBlocking { session.observeSession().first() }

    fun sentTo(path: String) = sent.filter { it.path == "/functions/v1/$path" }
}

private class InMemoryPreferences : DataStore<Preferences> {
    override val data = MutableStateFlow(emptyPreferences())

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        transform(data.value).also { data.value = it }
}
