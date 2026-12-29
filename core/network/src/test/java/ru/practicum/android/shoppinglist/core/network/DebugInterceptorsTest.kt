package ru.practicum.android.shoppinglist.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.practicum.android.shoppinglist.core.network.client.baseClient
import ru.practicum.android.shoppinglist.core.network.client.debugInterceptors
import ru.practicum.android.shoppinglist.core.network.interceptor.DebugAccessTtlInterceptor

class DebugInterceptorsTest {

    @Test
    fun logsHaveNoSecrets() {
        val log = StringBuilder()
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"access_token":"secret-response"}"""))
            val request = Request.Builder()
                .url(server.url("/auth/login"))
                .header("Authorization", "Bearer secret-token")
                .header("email", "secret@example.com")
                .post("""{"password":"secret-password"}""".toRequestBody("application/json".toMediaType()))
                .build()

            baseClient(debugInterceptors(isDebug = true) { log.appendLine(it) }).newCall(request).execute().close()
        }

        assertTrue(log.contains("/auth/login"))
        assertFalse(log.toString(), log.contains("secret"))
    }

    @Test
    fun releaseHasNoDebugInterceptors() = assertTrue(debugInterceptors(isDebug = false).isEmpty())

    @Test
    fun ttlOutsideStandLimitsIsRejected() {
        listOf(4, 901).forEach { ttl ->
            assertThrows(IllegalArgumentException::class.java) { DebugAccessTtlInterceptor(ttl) }
        }
    }
}
