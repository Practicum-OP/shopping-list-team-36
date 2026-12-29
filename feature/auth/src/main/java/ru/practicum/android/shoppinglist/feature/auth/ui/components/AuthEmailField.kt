package ru.practicum.android.shoppinglist.feature.auth.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import ru.practicum.android.shoppinglist.core.designsystem.component.OutlinedFormField
import ru.practicum.android.shoppinglist.feature.auth.R

@Composable
internal fun AuthEmailField(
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
