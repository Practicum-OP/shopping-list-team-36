package ru.practicum.android.shoppinglist.feature.auth.ui.components

import androidx.annotation.StringRes
import ru.practicum.android.shoppinglist.feature.auth.R
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError

@StringRes
internal fun authFieldErrorTextRes(error: AuthFieldError): Int = when (error) {
    AuthFieldError.INVALID_EMAIL -> R.string.auth_error_invalid_email
    AuthFieldError.PASSWORD_TOO_SHORT -> R.string.auth_error_password_too_short
    AuthFieldError.PASSWORD_TOO_LONG -> R.string.auth_error_password_too_long
    AuthFieldError.PASSWORDS_MISMATCH -> R.string.auth_error_passwords_mismatch
}

@StringRes
internal fun authErrorTextRes(error: AuthError): Int = when (error) {
    AuthError.INVALID_EMAIL -> R.string.auth_error_invalid_email
    AuthError.PASSWORD_TOO_SHORT -> R.string.auth_error_password_too_short
    AuthError.PASSWORD_TOO_LONG -> R.string.auth_error_password_too_long
    AuthError.INVALID_CREDENTIALS -> R.string.auth_error_invalid_credentials
    AuthError.USER_EXISTS -> R.string.auth_error_user_exists
    AuthError.NETWORK -> R.string.auth_error_network
    AuthError.SERVER -> R.string.auth_error_server
    AuthError.INVALID_BODY,
    AuthError.INVALID_REFRESH_TOKEN,
    AuthError.UNKNOWN -> R.string.auth_error_unknown
}
