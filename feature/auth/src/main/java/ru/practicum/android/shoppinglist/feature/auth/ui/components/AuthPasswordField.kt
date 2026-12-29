package ru.practicum.android.shoppinglist.feature.auth.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR
import ru.practicum.android.shoppinglist.core.designsystem.component.OutlinedFormField
import ru.practicum.android.shoppinglist.feature.auth.R

@Composable
internal fun AuthPasswordField(
    value: String,
    label: String,
    placeholder: String,
    errorText: String?,
    isVisible: Boolean,
    enabled: Boolean,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: () -> Unit = {},
) {
    val visibilityDescription = stringResource(
        if (isVisible) R.string.auth_hide_password else R.string.auth_show_password,
    )

    OutlinedFormField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        modifier = modifier,
        readOnly = !enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { if (enabled) onNext() },
            onDone = { if (enabled) onDone() },
        ),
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
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        errorText = errorText,
        reserveErrorSpace = true,
    )
}
