package ru.practicum.android.shoppinglist.feature.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.feature.auth.R

// Заглушка, экран реализуется в #125
@Composable
internal fun AuthScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onRecoveryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = onLoginSuccess) {
            Text(text = stringResource(R.string.auth_login))
        }
        TextButton(onClick = onRegisterClick) {
            Text(text = stringResource(R.string.auth_register))
        }
        TextButton(onClick = onRecoveryClick) {
            Text(text = stringResource(R.string.auth_recover_password))
        }
    }
}
