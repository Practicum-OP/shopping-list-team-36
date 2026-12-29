package ru.practicum.android.shoppinglist.feature.auth.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationUiState
import ru.practicum.android.shoppinglist.feature.auth.ui.components.authErrorTextRes
import ru.practicum.android.shoppinglist.feature.auth.ui.components.authFieldErrorTextRes

@Composable
internal fun registrationEmailErrorText(uiState: RegistrationUiState): String? {
    val serverError = uiState.emailServerError
    return when {
        serverError != null -> stringResource(authErrorTextRes(serverError))
        uiState.isEmailTouched -> uiState.emailError?.let { stringResource(authFieldErrorTextRes(it)) }
        else -> null
    }
}

@Composable
internal fun registrationPasswordErrorText(error: AuthFieldError?, isTouched: Boolean): String? =
    error?.takeIf { isTouched }?.let { stringResource(authFieldErrorTextRes(it)) }
