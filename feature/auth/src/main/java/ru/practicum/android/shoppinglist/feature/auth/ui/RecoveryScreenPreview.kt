package ru.practicum.android.shoppinglist.feature.auth.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.presentation.RecoveryUiState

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
private fun RecoveryScreenPreview() {
    ShoppingListTheme {
        RecoveryContent(uiState = RecoveryUiState(), onIntent = {})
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
private fun RecoveryScreenErrorPreview() {
    ShoppingListTheme {
        RecoveryContent(
            uiState = RecoveryUiState(
                email = "user@",
                emailError = AuthFieldError.INVALID_EMAIL,
                isEmailTouched = true,
                snackbarError = AuthError.NETWORK,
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
private fun RecoveryScreenLoadingPreview() {
    ShoppingListTheme {
        RecoveryContent(
            uiState = RecoveryUiState(
                email = "user@mail.ru",
                isEmailTouched = true,
                isLoading = true,
            ),
            onIntent = {},
        )
    }
}

@Preview(name = "Light sent", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Dark sent",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RecoveryScreenSentPreview() {
    ShoppingListTheme {
        RecoveryContent(
            uiState = RecoveryUiState(
                email = "user@mail.ru",
                isEmailTouched = true,
                isEmailSent = true,
            ),
            onIntent = {},
        )
    }
}
