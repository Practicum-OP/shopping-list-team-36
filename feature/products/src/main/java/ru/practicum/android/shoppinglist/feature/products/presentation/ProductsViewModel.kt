package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.ArrayDeque
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductOperation
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsAction
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsEffect
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsEvent
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsIntent
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsScreenState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.reducer.reduceProducts

/**
 * MVI-фасад экрана товаров.
 *
 * Поток данных:
 * UI → [ProductsIntent] → [ProductsAction.Ui.Intent] → [reduceProducts]
 * → новый [ProductsState] + [ProductsEffect] → выполнение эффекта →
 * [ProductsAction.Result] → снова [reduceProducts].
 *
 * Состояние меняется только в [dispatch] после чистого reducer’а.
 * Все действия, reducer, обновление состояния и effects выполняются в Main-потоке
 * (`viewModelScope`). Внутренняя очередь действий нужна для реентерабельных вызовов
 * из effects и не является потокобезопасной: вызывать [onIntent] нужно с Main.
 */
class ProductsViewModel(
    private val listId: Long,
    private val interactor: ProductsInteractor,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _events = Channel<ProductsEvent>(Channel.BUFFERED)
    val events: Flow<ProductsEvent> = _events.receiveAsFlow()

    private val _state = MutableStateFlow(
        ProductsState(
            listId = listId,
            screen = restoreProductsScreenState(savedStateHandle),
        ),
    )
    val screenState: StateFlow<ProductsScreenState> = _state
        .map { it.screen }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = _state.value.screen,
        )

    private val pendingActions = ArrayDeque<ProductsAction>()
    private var isDispatching = false

    init {
        viewModelScope.launch {
            interactor.observeList(listId)
                .retryProductsLoad()
                .catch { dispatch(ProductsAction.Data.LoadFailed) }
                .collect { dispatch(ProductsAction.Data.ListLoaded(it)) }
        }
        viewModelScope.launch {
            interactor.observeProducts(listId)
                .retryProductsLoad()
                .catch { dispatch(ProductsAction.Data.LoadFailed) }
                .collect { dispatch(ProductsAction.Data.ProductsLoaded(it)) }
        }
    }

    fun onIntent(intent: ProductsIntent) {
        dispatch(ProductsAction.Ui.Intent(intent))
    }

    private fun dispatch(action: ProductsAction) {
        pendingActions.addLast(action)
        if (isDispatching) return

        isDispatching = true
        try {
            while (pendingActions.isNotEmpty()) {
                processNextAction()
            }
        } finally {
            isDispatching = false
        }
    }

    private fun processNextAction() {
        val previousState = _state.value
        val reduction = reduceProducts(previousState, pendingActions.removeFirst())
        if (reduction.state != previousState) {
            _state.value = reduction.state
            val previousScreen = previousState.screen
            val nextScreen = reduction.state.screen
            val overlaysChanged = previousScreen.form != nextScreen.form ||
                previousScreen.isMenuOpen != nextScreen.isMenuOpen ||
                previousScreen.dialog != nextScreen.dialog
            if (overlaysChanged) {
                persistProductsOverlays(savedStateHandle, nextScreen)
            }
        }
        reduction.effects.forEach(::executeEffect)
    }

    private fun executeEffect(effect: ProductsEffect) {
        when (effect) {
            is ProductsEffect.AddProduct -> executeAddProduct(effect)
            is ProductsEffect.UpdateProduct -> executeUpdateProduct(effect)
            is ProductsEffect.SetBought -> executeSetBought(effect)
            is ProductsEffect.SetSortMode -> executeSetSortMode(effect)
            is ProductsEffect.UpdateOrder -> executeUpdateOrder(effect)
            is ProductsEffect.DeleteProduct -> executeDelete { interactor.deleteProduct(effect.productId) }
            is ProductsEffect.DeleteAllProducts -> executeDelete { interactor.deleteAllProducts(effect.listId) }
            is ProductsEffect.DeleteBoughtProducts -> executeDelete {
                interactor.deleteBoughtProducts(effect.listId)
            }

            ProductsEffect.ShowError -> _events.trySend(ProductsEvent.ShowError)
            ProductsEffect.ShowValidationError -> _events.trySend(ProductsEvent.ShowValidationError)
        }
    }

    private fun executeAddProduct(effect: ProductsEffect.AddProduct) {
        viewModelScope.launchWithErrorHandling(
            onFailure = { dispatch(ProductsAction.Result.OperationFailed(ProductOperation.Save)) },
        ) {
            val id = interactor.addProduct(
                listId = effect.listId,
                name = effect.name,
                quantity = effect.quantity,
                unit = effect.unit,
            )
            dispatch(ProductsAction.Result.SaveFinished(effect.version, id != null))
        }
    }

    private fun executeUpdateProduct(effect: ProductsEffect.UpdateProduct) {
        viewModelScope.launchWithErrorHandling(
            onFailure = { dispatch(ProductsAction.Result.OperationFailed(ProductOperation.Save)) },
        ) {
            val success = interactor.updateProduct(effect.product)
            dispatch(ProductsAction.Result.SaveFinished(effect.version, success))
        }
    }

    private fun executeSetBought(effect: ProductsEffect.SetBought) {
        viewModelScope.launchWithErrorHandling(
            onFailure = {
                dispatch(
                    ProductsAction.Result.OperationFailed(
                        ProductOperation.ToggleBought(
                            productId = effect.productId,
                            previousValue = effect.previousValue,
                            operationId = effect.operationId,
                        ),
                    ),
                )
            },
        ) {
            interactor.setBought(effect.productId, effect.value)
        }
    }

    private fun executeSetSortMode(effect: ProductsEffect.SetSortMode) {
        viewModelScope.launchWithErrorHandling(
            onFailure = {
                dispatch(
                    ProductsAction.Result.OperationFailed(
                        ProductOperation.SortModeChange(
                            previousPendingSortMode = effect.previousPendingSortMode,
                            operationId = effect.operationId,
                        ),
                    ),
                )
            },
        ) {
            interactor.setSortMode(effect.listId, effect.sortMode)
        }
    }

    private fun executeUpdateOrder(effect: ProductsEffect.UpdateOrder) {
        viewModelScope.launchWithErrorHandling(
            onFailure = {
                dispatch(
                    ProductsAction.Result.OperationFailed(
                        ProductOperation.Move(
                            previousProducts = effect.previousProducts,
                            operationId = effect.operationId,
                        ),
                    ),
                )
            },
        ) {
            interactor.updateOrder(effect.listId, effect.productIds)
        }
    }

    private fun executeDelete(block: suspend () -> Unit) {
        viewModelScope.launchWithErrorHandling(
            onFailure = { dispatch(ProductsAction.Result.OperationFailed(ProductOperation.Delete)) },
        ) {
            block()
        }
    }
}
