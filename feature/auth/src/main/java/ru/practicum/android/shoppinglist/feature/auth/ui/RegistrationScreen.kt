package ru.practicum.android.shoppinglist.feature.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.feature.auth.R
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationEvent
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationIntent
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationUiState
import ru.practicum.android.shoppinglist.feature.auth.presentation.RegistrationViewModel
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthEmailField
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthFormColumn
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthFormScaffold
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthPasswordField
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthSubmitButton
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthTopBar

@Composable
internal fun RegistrationScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegistrationViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnRegisterSuccess by rememberUpdatedState(onRegisterSuccess)
    val currentOnBack by rememberUpdatedState(onBack)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    RegistrationEvent.OpenMain -> currentOnRegisterSuccess()
                    RegistrationEvent.OpenAuth -> currentOnBack()
                }
            }
        }
    }

    RegistrationContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@Composable
internal fun RegistrationContent(
    uiState: RegistrationUiState,
    onIntent: (RegistrationIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthFormScaffold(
        snackbarError = uiState.snackbarError,
        onSnackbarDismiss = { onIntent(RegistrationIntent.SnackbarShown) },
        modifier = modifier,
        topBar = {
            AuthTopBar(
                title = stringResource(R.string.auth_registration_title),
                onBackClick = { onIntent(RegistrationIntent.BackClicked) },
            )
        },
    ) {
        AuthFormColumn {
            RegistrationFields(uiState = uiState, onIntent = onIntent)
            AuthSubmitButton(
                text = stringResource(R.string.auth_register),
                isLoading = uiState.isLoading,
                enabled = uiState.isRegisterEnabled,
                onClick = { onIntent(RegistrationIntent.RegisterClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RegistrationFields(
    uiState: RegistrationUiState,
    onIntent: (RegistrationIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        AuthEmailField(
            value = uiState.email,
            errorText = registrationEmailErrorText(uiState),
            enabled = !uiState.isLoading,
            onValueChange = { onIntent(RegistrationIntent.EmailChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        RegistrationPasswordFields(uiState = uiState, onIntent = onIntent)
    }
}

@Composable
private fun RegistrationPasswordFields(
    uiState: RegistrationUiState,
    onIntent: (RegistrationIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !uiState.isLoading
    val repeatedPasswordFocusRequester = remember { FocusRequester() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        AuthPasswordField(
            value = uiState.password,
            label = stringResource(R.string.auth_password_label),
            placeholder = stringResource(R.string.auth_password_placeholder),
            errorText = registrationPasswordErrorText(uiState.passwordError, uiState.isPasswordTouched),
            isVisible = uiState.isPasswordVisible,
            enabled = enabled,
            imeAction = ImeAction.Next,
            onValueChange = { onIntent(RegistrationIntent.PasswordChanged(it)) },
            onToggleVisibility = { onIntent(RegistrationIntent.TogglePasswordVisibility) },
            onDone = { onIntent(RegistrationIntent.RegisterClicked) },
            onNext = { repeatedPasswordFocusRequester.requestFocus() },
            modifier = Modifier.fillMaxWidth(),
        )
        AuthPasswordField(
            value = uiState.repeatedPassword,
            label = stringResource(R.string.auth_repeated_password_label),
            placeholder = stringResource(R.string.auth_repeated_password_placeholder),
            errorText = registrationPasswordErrorText(
                error = uiState.repeatedPasswordError,
                isTouched = uiState.isRepeatedPasswordTouched,
            ),
            isVisible = uiState.isRepeatedPasswordVisible,
            enabled = enabled,
            imeAction = ImeAction.Done,
            onValueChange = { onIntent(RegistrationIntent.RepeatedPasswordChanged(it)) },
            onToggleVisibility = { onIntent(RegistrationIntent.ToggleRepeatedPasswordVisibility) },
            onDone = { onIntent(RegistrationIntent.RegisterClicked) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(repeatedPasswordFocusRequester),
        )
    }
}
