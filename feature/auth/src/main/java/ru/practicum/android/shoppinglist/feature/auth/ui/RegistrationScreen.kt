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
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignR

// Заглушка, экран реализуется в #126
@Composable
internal fun RegistrationScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = onRegisterSuccess) {
            Text(text = stringResource(R.string.auth_register))
        }
        TextButton(onClick = onBack) {
            Text(text = stringResource(DesignR.string.back))
        }
    }
}
