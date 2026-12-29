package ru.practicum.android.shoppinglist.feature.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.feature.auth.R
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthEvent
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthIntent
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthUiState
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthViewModel
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthEmailField
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthFormColumn
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthFormScaffold
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthPasswordField
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthSubmitButton
import ru.practicum.android.shoppinglist.feature.auth.ui.components.authFieldErrorTextRes

@Composable
internal fun AuthScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onRecoveryClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnLoginSuccess by rememberUpdatedState(onLoginSuccess)
    val currentOnRegisterClick by rememberUpdatedState(onRegisterClick)
    val currentOnRecoveryClick by rememberUpdatedState(onRecoveryClick)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    AuthEvent.OpenMain -> currentOnLoginSuccess()
                    AuthEvent.OpenRegistration -> currentOnRegisterClick()
                    AuthEvent.OpenRecovery -> currentOnRecoveryClick()
                }
            }
        }
    }

    AuthContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@Composable
internal fun AuthContent(
    uiState: AuthUiState,
    onIntent: (AuthIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthFormScaffold(
        snackbarError = uiState.snackbarError,
        onSnackbarDismiss = { onIntent(AuthIntent.SnackbarShown) },
        modifier = modifier,
    ) {
        AuthForm(uiState = uiState, onIntent = onIntent)
    }
}

@Composable
private fun AuthForm(
    uiState: AuthUiState,
    onIntent: (AuthIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthFormColumn(modifier = modifier) {
        AuthFields(uiState = uiState, onIntent = onIntent)
        AuthSubmitButton(
            text = stringResource(R.string.auth_login),
            isLoading = uiState.isLoading,
            enabled = uiState.isLoginEnabled,
            onClick = { onIntent(AuthIntent.LoginClicked) },
            modifier = Modifier.fillMaxWidth(),
        )
        AuthSecondaryActions(
            enabled = !uiState.isLoading,
            onRegisterClick = { onIntent(AuthIntent.OpenRegistration) },
            onRecoveryClick = { onIntent(AuthIntent.OpenRecovery) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AuthFields(
    uiState: AuthUiState,
    onIntent: (AuthIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val emailErrorText = uiState.emailError
        ?.takeIf { uiState.isEmailTouched }
        ?.let { stringResource(authFieldErrorTextRes(it)) }
    val passwordErrorText = uiState.passwordError
        ?.takeIf { uiState.isPasswordTouched }
        ?.let { stringResource(authFieldErrorTextRes(it)) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        AuthEmailField(
            value = uiState.email,
            errorText = emailErrorText,
            enabled = !uiState.isLoading,
            onValueChange = { onIntent(AuthIntent.EmailChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        AuthPasswordField(
            value = uiState.password,
            label = stringResource(R.string.auth_password_label),
            placeholder = stringResource(R.string.auth_password_placeholder),
            errorText = passwordErrorText,
            isVisible = uiState.isPasswordVisible,
            enabled = !uiState.isLoading,
            imeAction = ImeAction.Done,
            onValueChange = { onIntent(AuthIntent.PasswordChanged(it)) },
            onToggleVisibility = { onIntent(AuthIntent.TogglePasswordVisibility) },
            onDone = { onIntent(AuthIntent.LoginClicked) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AuthSecondaryActions(
    enabled: Boolean,
    onRegisterClick: () -> Unit,
    onRecoveryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing4),
    ) {
        TextButton(
            onClick = onRegisterClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.auth_register),
                textAlign = TextAlign.Center,
            )
        }
        TextButton(
            onClick = onRecoveryClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.auth_recover_password),
                textAlign = TextAlign.Center,
            )
        }
    }
}
