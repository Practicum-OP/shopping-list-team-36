package ru.practicum.android.shoppinglist.core.auth.data.api

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import ru.practicum.android.shoppinglist.core.auth.data.dto.AuthResponseDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.CredentialsDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.RefreshRequestDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.TokenPairDto

// Пути без ведущего слеша: иначе Retrofit отбросит /functions/v1/ из базового URL
interface AuthApiService {
    @POST("auth/registration")
    suspend fun register(@Body body: CredentialsDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: CredentialsDto): AuthResponseDto

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): TokenPairDto

    @POST("auth/recovery")
    suspend fun recoverPassword(@Header("email") email: String)
}
