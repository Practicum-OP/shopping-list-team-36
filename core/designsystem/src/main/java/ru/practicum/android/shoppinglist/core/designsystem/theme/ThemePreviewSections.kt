package ru.practicum.android.shoppinglist.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
internal fun ProductsSectionPreview(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProductRowPreview(title = "Яблоки", subtitle = "1 кг", checked = true)
        ProductDividerPreview()
        ProductRowPreview(title = "Яйца", subtitle = "10 шт", checked = false)
        ProductDividerPreview()
    }
}

@Composable
internal fun ProductRowPreview(
    title: String,
    subtitle: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = {},
            colors = CheckboxDefaults.colors(
                checkedColor = colors.primary,
                checkmarkColor = colors.onPrimary,
                uncheckedColor = colors.onSurfaceVariant,
            ),
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ProductDividerPreview(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.shoppingListColors.dividerProduct)
    )
}

@Composable
internal fun ContentSectionPreview(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextFieldPreview()
        Text(
            text = "Мои списки",
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        Text(
            text = "У вас пока нет списков",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        Text(
            text = "Нажмите на кнопку + ниже, чтобы создать свой первый список",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        DialogButtonsPreview()
    }
}

@Composable
internal fun TextFieldPreview(modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = "Продукты",
        onValueChange = {},
        label = {
            Text(
                text = "Название списка",
                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
    )
}

@Composable
internal fun DialogButtonsPreview(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = {},
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer,
            ),
        ) {
            Text(text = "Отмена", style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = {},
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
        ) {
            Text(text = "Удалить", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun BottomSheetHandlePreview(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(horizontal = 6.dp),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = colors.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 32.dp, height = 4.dp)
                    .background(colors.outline, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
internal fun FloatingActionButtonPreview(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    FloatingActionButton(
        modifier = modifier,
        onClick = {},
        containerColor = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Text(text = "+")
    }
}
