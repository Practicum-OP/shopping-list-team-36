package ru.practicum.android.shoppinglist.feature.onboarding.ui

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages
import ru.practicum.android.shoppinglist.feature.onboarding.R
import ru.practicum.android.shoppinglist.feature.onboarding.presentation.OnboardingEvent
import ru.practicum.android.shoppinglist.feature.onboarding.presentation.OnboardingIntent
import ru.practicum.android.shoppinglist.feature.onboarding.presentation.OnboardingUiState
import ru.practicum.android.shoppinglist.feature.onboarding.presentation.OnboardingViewModel

private val titleImageMaxWidth = 338.dp
private val startButtonMaxWidth = 380.dp

@Composable
internal fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnFinish by rememberUpdatedState(onFinish)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    OnboardingEvent.Finished -> currentOnFinish()
                }
            }
        }
    }

    OnboardingContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@Composable
private fun OnboardingContent(
    uiState: OnboardingUiState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OnboardingMessage(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = Dimens.placeholderImageVerticalPadding),
            )
            OnboardingTitle(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = Dimens.spacing16,
                        start = Dimens.titleHorizontalPadding,
                        end = Dimens.titleHorizontalPadding,
                    ),
            )
            OnboardingStartButton(
                enabled = !uiState.isFinishing,
                onClick = { onIntent(OnboardingIntent.Start) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = Dimens.screenHorizontalPadding,
                        end = Dimens.screenHorizontalPadding,
                        bottom = Dimens.spacing24,
                    ),
            )
        }
    }
}

@Composable
private fun OnboardingTitle(modifier: Modifier = Modifier) {
    Image(
        modifier = modifier
            .widthIn(max = titleImageMaxWidth)
            .fillMaxWidth(),
        painter = painterResource(MaterialTheme.shoppingListImages.onboardingTitle),
        contentDescription = null,
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun OnboardingStartButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .widthIn(max = startButtonMaxWidth)
            .fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.fabCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = Dimens.spacing24),
    ) {
        Text(
            text = stringResource(R.string.onboarding_start),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingMessage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = Dimens.placeholderImageHorizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = Dimens.placeholderImageWidth)
                .fillMaxWidth()
                .padding(bottom = Dimens.placeholderTextTopPadding),
            painter = painterResource(MaterialTheme.shoppingListImages.onboardingWelcome),
            contentDescription = null,
            contentScale = ContentScale.Fit,
        )
        OnboardingText()
    }
}

/** Приветствие и описание. Прокручиваются, если при крупном шрифте не помещаются по высоте. */
@Composable
private fun OnboardingText() {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            text = stringResource(R.string.onboarding_welcome),
        )

        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Dimens.spacing8),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            text = stringResource(R.string.onboarding_description),
        )
    }
}

@Preview(name = "Light 320x568", showBackground = true, widthDp = 320, heightDp = 568)
@Preview(name = "Light 360x640", showBackground = true, widthDp = 360, heightDp = 640)
@Preview(name = "Light 412x892", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(name = "Light 800x1280", showBackground = true, widthDp = 800, heightDp = 1280)
@Preview(name = "Light 568x320", showBackground = true, widthDp = 568, heightDp = 320)
@Preview(name = "Light 892x412", showBackground = true, widthDp = 892, heightDp = 412)
@Preview(name = "Light 1280x800", showBackground = true, widthDp = 1280, heightDp = 800)
@Preview(
    name = "Dark 412x892",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun OnboardingScreenPreview() {
    ShoppingListTheme {
        OnboardingContent(uiState = OnboardingUiState(), onIntent = {})
    }
}
