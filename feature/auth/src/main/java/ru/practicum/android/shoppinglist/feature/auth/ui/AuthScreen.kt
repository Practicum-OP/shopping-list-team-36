package ru.practicum.android.shoppinglist.feature.auth.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR
import ru.practicum.android.shoppinglist.core.designsystem.component.AppSnackbarHost
import ru.practicum.android.shoppinglist.core.designsystem.component.OutlinedFormField
import ru.practicum.android.shoppinglist.core.designsystem.component.snackbarAtFabLevel
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.feature.auth.R
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthEvent
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthIntent
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthUiState
import ru.practicum.android.shoppinglist.feature.auth.presentation.AuthViewModel

private val authFormMaxWidth = 480.dp
private val loginProgressSize = 20.dp
private val loginProgressStrokeWidth = 2.dp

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
    val snackbarHostState = remember { SnackbarHostState() }
    val currentOnIntent by rememberUpdatedState(onIntent)
    val snackbarMessage = uiState.snackbarError?.let { stringResource(authErrorMessageRes(it)) }

    LaunchedEffect(uiState.snackbarError) {
        if (snackbarMessage != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(snackbarMessage)
            currentOnIntent(AuthIntent.SnackbarShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            AuthForm(uiState = uiState, onIntent = onIntent)
            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .snackbarAtFabLevel(isFabVisible = false),
            )
        }
    }
}

@Composable
private fun AuthForm(
    uiState: AuthUiState,
    onIntent: (AuthIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = authFormMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = Dimens.screenHorizontalPadding,
                vertical = Dimens.spacing24,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        AuthFields(uiState = uiState, onIntent = onIntent)
        AuthLoginButton(
            isLoading = uiState.isLoading,
            isEnabled = uiState.isLoginEnabled,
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
        ?.let { stringResource(fieldErrorMessageRes(it)) }
    val passwordErrorText = uiState.passwordError
        ?.takeIf { uiState.isPasswordTouched }
        ?.let { stringResource(fieldErrorMessageRes(it)) }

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
            errorText = passwordErrorText,
            isVisible = uiState.isPasswordVisible,
            enabled = !uiState.isLoading,
            onValueChange = { onIntent(AuthIntent.PasswordChanged(it)) },
            onToggleVisibility = { onIntent(AuthIntent.TogglePasswordVisibility) },
            onDone = { onIntent(AuthIntent.LoginClicked) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AuthEmailField(
    value: String,
    errorText: String?,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedFormField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.auth_email_label),
        placeholder = stringResource(R.string.auth_email_placeholder),
        modifier = modifier,
        readOnly = !enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        errorText = errorText,
        reserveErrorSpace = true,
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    errorText: String?,
    isVisible: Boolean,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibilityDescription = stringResource(
        if (isVisible) R.string.auth_hide_password else R.string.auth_show_password,
    )

    OutlinedFormField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.auth_password_label),
        placeholder = stringResource(R.string.auth_password_placeholder),
        modifier = modifier,
        readOnly = !enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { if (enabled) onDone() }),
        trailingIcon = {
            IconButton(onClick = onToggleVisibility, enabled = enabled) {
                Icon(
                    painter = painterResource(
                        if (isVisible) {
                            DesignSystemR.drawable.ic_visibility_off_24
                        } else {
                            DesignSystemR.drawable.ic_visibility_24
                        },
                    ),
                    contentDescription = visibilityDescription,
                )
            }
        },
        visualTransformation = if (isVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        errorText = errorText,
        reserveErrorSpace = true,
    )
}

@Composable
private fun AuthLoginButton(
    isLoading: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.fabCornerRadius),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(loginProgressSize),
                color = LocalContentColor.current,
                strokeWidth = loginProgressStrokeWidth,
            )
            Spacer(modifier = Modifier.width(Dimens.spacing8))
        }
        Text(text = stringResource(R.string.auth_login))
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

@StringRes
private fun fieldErrorMessageRes(error: AuthFieldError): Int = when (error) {
    AuthFieldError.INVALID_EMAIL -> R.string.auth_error_invalid_email
    AuthFieldError.PASSWORD_TOO_SHORT -> R.string.auth_error_password_too_short
    AuthFieldError.PASSWORD_TOO_LONG -> R.string.auth_error_password_too_long
    AuthFieldError.PASSWORDS_MISMATCH -> R.string.auth_error_passwords_mismatch
}

@StringRes
private fun authErrorMessageRes(error: AuthError): Int = when (error) {
    AuthError.INVALID_EMAIL -> R.string.auth_error_invalid_email
    AuthError.PASSWORD_TOO_SHORT -> R.string.auth_error_password_too_short
    AuthError.PASSWORD_TOO_LONG -> R.string.auth_error_password_too_long
    AuthError.INVALID_CREDENTIALS -> R.string.auth_error_invalid_credentials
    AuthError.NETWORK -> R.string.auth_error_network
    AuthError.SERVER -> R.string.auth_error_server
    AuthError.INVALID_BODY,
    AuthError.INVALID_REFRESH_TOKEN,
    AuthError.USER_EXISTS,
    AuthError.UNKNOWN -> R.string.auth_error_unknown
}
