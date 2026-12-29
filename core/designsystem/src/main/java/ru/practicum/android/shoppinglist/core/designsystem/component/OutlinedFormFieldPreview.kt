package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OutlinedFormFieldPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.spacing16),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
            ) {
                OutlinedFormField(
                    value = "",
                    onValueChange = {},
                    label = "Email",
                    placeholder = "example@mail.ru",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                OutlinedFormField(
                    value = "user@",
                    onValueChange = {},
                    label = "Email",
                    placeholder = "example@mail.ru",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    errorText = "Введите корректный email",
                )
                PasswordFieldPreview(isPasswordVisible = false)
                PasswordFieldPreview(isPasswordVisible = true)
            }
        }
    }
}

@Composable
private fun PasswordFieldPreview(isPasswordVisible: Boolean) {
    OutlinedFormField(
        value = "password123",
        onValueChange = {},
        label = "Пароль",
        placeholder = "Введите пароль",
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (isPasswordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = {}) {
                Icon(
                    painter = painterResource(
                        if (isPasswordVisible) {
                            R.drawable.ic_visibility_off_24
                        } else {
                            R.drawable.ic_visibility_24
                        },
                    ),
                    contentDescription = if (isPasswordVisible) {
                        "Скрыть пароль"
                    } else {
                        "Показать пароль"
                    },
                )
            }
        },
    )
}
