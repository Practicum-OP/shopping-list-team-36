package ru.practicum.android.shoppinglist.core.auth.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ErrorDto(
    @SerialName("code")
    val code: String,
    @SerialName("message")
    val message: String,
)
