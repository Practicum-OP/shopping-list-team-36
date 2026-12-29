package ru.practicum.android.shoppinglist.feature.auth.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens

private val submitProgressSize = 20.dp
private val submitProgressStrokeWidth = 2.dp

@Composable
internal fun AuthSubmitButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.fabCornerRadius),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(submitProgressSize),
                color = LocalContentColor.current,
                strokeWidth = submitProgressStrokeWidth,
            )
            Spacer(modifier = Modifier.width(Dimens.spacing8))
        }
        Text(text = text, textAlign = TextAlign.Center)
    }
}
