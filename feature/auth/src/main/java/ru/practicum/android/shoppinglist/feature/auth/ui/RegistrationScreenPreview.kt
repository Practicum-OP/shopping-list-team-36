package ru.practicum.android.shoppinglist.feature.auth.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationUiState

@Preview(name = "Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Light landscape", showBackground = true, widthDp = 892, heightDp = 412)
@Composable
private fun RegistrationScreenPreview() {
    ShoppingListTheme {
        RegistrationContent(uiState = RegistrationUiState(), onIntent = {})
    }
}

@Preview(name = "Light error", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Dark error",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RegistrationScreenErrorPreview() {
    ShoppingListTheme {
        RegistrationContent(
            uiState = RegistrationUiState(
                email = "user@mail.ru",
                password = "123456",
                repeatedPassword = "1234567",
                emailServerError = AuthError.USER_EXISTS,
                passwordError = AuthFieldError.PASSWORD_TOO_SHORT,
                repeatedPasswordError = AuthFieldError.PASSWORDS_MISMATCH,
                isEmailTouched = true,
                isPasswordTouched = true,
                isRepeatedPasswordTouched = true,
                snackbarError = AuthError.SERVER,
            ),
            onIntent = {},
        )
    }
}

@Preview(name = "Light loading", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Dark loading",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RegistrationScreenLoadingPreview() {
    ShoppingListTheme {
        RegistrationContent(
            uiState = RegistrationUiState(
                email = "user@mail.ru",
                password = "1234567",
                repeatedPassword = "1234567",
                isEmailTouched = true,
                isPasswordTouched = true,
                isRepeatedPasswordTouched = true,
                isLoading = true,
            ),
            onIntent = {},
        )
    }
}
