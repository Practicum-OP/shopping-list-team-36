package ru.practicum.android.shoppinglist.feature.auth.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.feature.auth.R
import ru.practicum.android.shoppinglist.feature.auth.presentation.RecoveryEvent
import ru.practicum.android.shoppinglist.feature.auth.presentation.RecoveryIntent
import ru.practicum.android.shoppinglist.feature.auth.presentation.RecoveryUiState
import ru.practicum.android.shoppinglist.feature.auth.presentation.RecoveryViewModel
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthEmailField
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthFormColumn
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthFormScaffold
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthSubmitButton
import ru.practicum.android.shoppinglist.feature.auth.ui.components.AuthTopBar
import ru.practicum.android.shoppinglist.feature.auth.ui.components.authFieldErrorTextRes

@Composable
internal fun RecoveryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecoveryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val focusManager = LocalFocusManager.current

    // После успешной отправки прячем клавиатуру, чтобы нейтральное сообщение было видно
    // в альбомной ориентации и на маленьких экранах.
    LaunchedEffect(uiState.isEmailSent) {
        if (uiState.isEmailSent) {
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    RecoveryEvent.OpenAuth -> currentOnBack()
                }
            }
        }
    }

    RecoveryContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@Composable
internal fun RecoveryContent(
    uiState: RecoveryUiState,
    onIntent: (RecoveryIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthFormScaffold(
        snackbarError = uiState.snackbarError,
        onSnackbarDismiss = { onIntent(RecoveryIntent.SnackbarShown) },
        modifier = modifier,
        topBar = {
            AuthTopBar(
                title = stringResource(R.string.auth_recovery_title),
                onBackClick = { onIntent(RecoveryIntent.BackClicked) },
            )
        },
    ) {
        AuthFormColumn {
            RecoveryFields(uiState = uiState, onIntent = onIntent)
            AuthSubmitButton(
                text = stringResource(R.string.auth_send_recovery_email),
                isLoading = uiState.isLoading,
                enabled = uiState.isSendEnabled,
                onClick = { onIntent(RecoveryIntent.SendClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
            RecoverySuccessMessage(uiState = uiState)
        }
    }
}

@Composable
private fun RecoveryFields(
    uiState: RecoveryUiState,
    onIntent: (RecoveryIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val emailErrorText = uiState.emailError
        ?.takeIf { uiState.isEmailTouched }
        ?.let { stringResource(authFieldErrorTextRes(it)) }

    AuthEmailField(
        value = uiState.email,
        errorText = emailErrorText,
        enabled = !uiState.isLoading,
        onValueChange = { onIntent(RecoveryIntent.EmailChanged(it)) },
        imeAction = ImeAction.Done,
        onDone = { onIntent(RecoveryIntent.SendClicked) },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun RecoverySuccessMessage(
    uiState: RecoveryUiState,
    modifier: Modifier = Modifier,
) {
    if (!uiState.isEmailSent) return

    Text(
        text = stringResource(R.string.auth_recovery_email_sent),
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}
