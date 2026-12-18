package ru.practicum.android.shoppinglist.feature.onboarding.ui

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.semantics.Role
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
                .padding(innerPadding)
                .clickable(
                    enabled = !uiState.isFinishing,
                    onClickLabel = stringResource(R.string.onboarding_continue),
                    role = Role.Button,
                ) {
                    onIntent(OnboardingIntent.Start)
                },
        ) {
            OnboardingMessage(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = Dimens.placeholderImageVerticalPadding),
            )
            Image(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = Dimens.spacing16,
                        start = Dimens.titleHorizontalPadding,
                        end = Dimens.titleHorizontalPadding,
                    )
                    .widthIn(max = 338.dp)
                    .fillMaxWidth(),
                painter = painterResource(MaterialTheme.shoppingListImages.onboardingTitle),
                contentDescription = null,
                contentScale = ContentScale.Fit,
            )
        }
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
                .fillMaxWidth(),
            painter = painterResource(MaterialTheme.shoppingListImages.onboardingWelcome),
            contentDescription = null,
            contentScale = ContentScale.Fit,
        )

        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Dimens.placeholderTextTopPadding),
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
