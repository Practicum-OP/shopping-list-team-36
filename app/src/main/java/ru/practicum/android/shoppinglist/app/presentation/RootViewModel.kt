package ru.practicum.android.shoppinglist.app.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.SessionChecker
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor

class RootViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val settingsInteractor: SettingsInteractor,
    private val sessionInteractor: AuthSessionInteractor,
    private val sessionChecker: SessionChecker,
) : ViewModel() {

    val uiState: StateFlow<RootUiState> = flow {
        val startSection = resolveStartSection()
        val backStackId = resolveBackStackId(startSection)
        emitAll(
            settingsInteractor.observeThemeMode().map { themeMode ->
                RootUiState.Ready(startSection = startSection, backStackId = backStackId, themeMode = themeMode)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RootUiState.Loading)

    private val _events = Channel<RootEvent>(Channel.BUFFERED)
    val events: Flow<RootEvent> = _events.receiveAsFlow()

    /** Отличает выход от истечения сессии: в обоих случаях она просто заканчивается. */
    private var isLogoutRequested = false
    private var sessionCheck: Job? = null

    private val logoutErrorHandler = CoroutineExceptionHandler { _, _ ->
        isLogoutRequested = false
        _events.trySend(RootEvent.ShowLogoutError)
    }

    init {
        viewModelScope.launch { observeSessionEnd() }
    }

    /** Вход откроется сам, когда сессия закончится: см. [observeSessionEnd]. */
    fun onLogout() {
        isLogoutRequested = true
        viewModelScope.launch(logoutErrorHandler) { sessionInteractor.logout() }
    }

    /** Проверяет токен в фоне. Если сессия истекла, вход откроется сам: см. [observeSessionEnd]. */
    fun onListsVisible() {
        if (sessionCheck?.isActive == true) return
        sessionCheck = viewModelScope.launch { sessionChecker.checkSession() }
    }

    /** Запоминает открытый раздел, чтобы после process death сверить его с сессией. */
    fun onSectionOpened(section: RootSection) {
        savedStateHandle[KEY_SECTION] = section.name
    }

    private suspend fun observeSessionEnd() {
        var wasAuthorized = false
        sessionInteractor.observeSession().collect { session ->
            val isAuthorized = session is SessionState.Authorized
            if (wasAuthorized != isAuthorized) {
                if (wasAuthorized) _events.send(RootEvent.OpenAuth(isSessionExpired = !isLogoutRequested))
                isLogoutRequested = false
            }
            wasAuthorized = isAuthorized
        }
    }

    private suspend fun resolveStartSection(): RootSection = when {
        !settingsInteractor.observeOnboardingShown().first() -> RootSection.ONBOARDING
        sessionInteractor.observeSession().first() is SessionState.Authorized -> RootSection.LISTS
        else -> RootSection.AUTH
    }

    /**
     * После process death back stack восстанавливается сам, но может не совпасть с сессией: например,
     * вход завершился в фоне, а сохранён был экран входа. Новый номер отбрасывает такой стек.
     */
    private fun resolveBackStackId(startSection: RootSection): Int {
        val savedId = savedStateHandle.get<Int>(KEY_BACK_STACK_ID) ?: 0
        val savedSection = savedStateHandle.get<String>(KEY_SECTION)
        if (savedSection == null || savedSection == startSection.name) return savedId

        return (savedId + 1).also { savedStateHandle[KEY_BACK_STACK_ID] = it }
    }

    private companion object {
        const val KEY_SECTION = "root_section"
        const val KEY_BACK_STACK_ID = "root_back_stack_id"
    }
}
