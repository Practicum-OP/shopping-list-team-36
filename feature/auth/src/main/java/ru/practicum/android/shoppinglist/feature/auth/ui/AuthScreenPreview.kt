package ru.practicum.android.shoppinglist.feature.auth.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthUiState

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
private fun AuthScreenPreview() {
    ShoppingListTheme {
        AuthContent(uiState = AuthUiState(), onIntent = {})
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
private fun AuthScreenErrorPreview() {
    ShoppingListTheme {
        AuthContent(
            uiState = AuthUiState(
                email = "user@",
                password = "12345",
                emailError = AuthFieldError.INVALID_EMAIL,
                passwordError = AuthFieldError.PASSWORD_TOO_SHORT,
                isEmailTouched = true,
                isPasswordTouched = true,
                snackbarError = AuthError.INVALID_CREDENTIALS,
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
private fun AuthScreenLoadingPreview() {
    ShoppingListTheme {
        AuthContent(
            uiState = AuthUiState(
                email = "user@mail.ru",
                password = "1234567",
                isEmailTouched = true,
                isPasswordTouched = true,
                isLoading = true,
            ),
            onIntent = {},
        )
    }
}
