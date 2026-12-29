package ru.practicum.android.shoppinglist.feature.auth.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.core.designsystem.component.AppSnackbarHost
import ru.practicum.android.shoppinglist.core.designsystem.component.snackbarAtFabLevel
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError

@Composable
internal fun AuthFormScaffold(
    snackbarError: AuthError?,
    onSnackbarDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage = snackbarError?.let { stringResource(authErrorTextRes(it)) }

    AuthSnackbarEffect(
        snackbarError = snackbarError,
        snackbarMessage = snackbarMessage,
        hostState = snackbarHostState,
        onSnackbarDismiss = onSnackbarDismiss,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = topBar,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            content()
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
private fun AuthSnackbarEffect(
    snackbarError: AuthError?,
    snackbarMessage: String?,
    hostState: SnackbarHostState,
    onSnackbarDismiss: () -> Unit,
) {
    val currentOnSnackbarDismiss by rememberUpdatedState(onSnackbarDismiss)
    var shownSnackbarError by rememberSaveable { mutableStateOf<AuthError?>(null) }

    LaunchedEffect(snackbarError) {
        when {
            snackbarError == null -> shownSnackbarError = null

            snackbarError == shownSnackbarError -> {
                // Ошибка уже показана до пересоздания экрана: не показываем снекбар повторно.
                currentOnSnackbarDismiss()
            }

            else -> {
                shownSnackbarError = snackbarError
                hostState.currentSnackbarData?.dismiss()
                snackbarMessage?.let { message ->
                    hostState.showSnackbar(message)
                }
                currentOnSnackbarDismiss()
            }
        }
    }
}
