package ru.practicum.android.shoppinglist.feature.onboarding.ui

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        Column(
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingIllustrations()
            OnboardingMessage()
        }
    }
}

@Composable
private fun OnboardingIllustrations(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            modifier = Modifier
                .padding(top = 16.dp)
                .padding(horizontal = 37.dp),
            painter = painterResource(MaterialTheme.shoppingListImages.onboardingTitle),
            contentDescription = null,
        )

        Image(
            modifier = Modifier
                .padding(top = 94.dp)
                .padding(horizontal = 44.dp),
            painter = painterResource(MaterialTheme.shoppingListImages.onboardingWelcome),
            contentDescription = null,
        )
    }
}

@Composable
private fun OnboardingMessage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            modifier = Modifier
                .padding(top = 48.dp)
                .padding(horizontal = 44.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            text = stringResource(R.string.onboarding_welcome),
        )

        Text(
            modifier = Modifier
                .padding(top = 8.dp)
                .padding(horizontal = 44.dp),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            text = stringResource(R.string.onboarding_description),
        )
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingScreenPreview() {
    ShoppingListTheme {
        OnboardingContent(uiState = OnboardingUiState(), onIntent = {})
    }
}
