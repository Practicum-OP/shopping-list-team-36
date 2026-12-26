package ru.practicum.android.shoppinglist.core.auth.data.api

import retrofit2.http.GET
import ru.practicum.android.shoppinglist.core.auth.data.dto.CheckResponseDto

interface AuthCheckApiService {
    // Authorization добавляет AuthInterceptor
    @GET("auth/check")
    suspend fun check(): CheckResponseDto
}
