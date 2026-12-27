package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.Event
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState.Content
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState.Empty
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState.Error
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState.Loading

private const val LIST_ID = 10L
private const val ROUTE_LIST_ID_KEY = "listId"

private val overlayRestoreCases: List<Pair<(ProductsViewModel) -> Unit, (ProductsUiState) -> Unit>> =
    listOf(
        { viewModel: ProductsViewModel ->
            viewModel.onIntent(
                ProductsIntent.Overlay.DeleteItem(productId = 5L, productName = "Колбаса"),
            )
        } to { state: ProductsUiState ->
            assertEquals(DeleteDialogState.DeleteItem(5L, "Колбаса"), state.dialog)
        },
        { viewModel: ProductsViewModel ->
            viewModel.onIntent(ProductsIntent.Overlay.DeleteBought)
        } to { state: ProductsUiState ->
            assertEquals(DeleteDialogState.DeleteBought, state.dialog)
        },
        { viewModel: ProductsViewModel ->
            viewModel.onIntent(ProductsIntent.Form.AddClick)
            viewModel.onIntent(
                ProductsIntent.Form.ChangeDraft(
                    ProductDraft(name = "Хлеб", quantity = "2", unit = MeasureUnit.PIECE),
                ),
            )
        } to { state: ProductsUiState ->
            assertEquals(
                ProductFormState.Add(
                    ProductDraft(name = "Хлеб", quantity = "2", unit = MeasureUnit.PIECE),
                ),
                state.form,
            )
        },
        { viewModel: ProductsViewModel ->
            viewModel.onIntent(ProductsIntent.Form.EditItem(productId = 5L))
        } to { state: ProductsUiState ->
            assertEquals(
                ProductFormState.Edit(
                    itemId = 5L,
                    draft = ProductDraft(
                        name = "Колбаса",
                        quantity = "250",
                        unit = MeasureUnit.GRAM,
                    ),
                ),
                state.form,
            )
        },
        { viewModel: ProductsViewModel ->
            viewModel.onIntent(ProductsIntent.Overlay.MenuClick)
        } to { state: ProductsUiState ->
            assertTrue(state.isMenuOpen)
        },
    )

@OptIn(ExperimentalCoroutinesApi::class)
abstract class ProductsViewModelTestBase {
    protected val dispatcher = UnconfinedTestDispatcher()
    protected lateinit var interactor: FakeProductsInteractor

    private val quantityFormatter = ProductsQuantityFormatter { unit ->
        when (unit) {
            MeasureUnit.PIECE -> "шт"
            MeasureUnit.KILOGRAM -> "кг"
            MeasureUnit.LITER -> "л"
            MeasureUnit.MILLILITER -> "мл"
            MeasureUnit.GRAM -> "г"
            MeasureUnit.PACK -> "уп"
            MeasureUnit.PACKET -> "пач"
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        interactor = FakeProductsInteractor()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    protected fun viewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): ProductsViewModel {
        if (!savedStateHandle.contains(ROUTE_LIST_ID_KEY)) {
            savedStateHandle[ROUTE_LIST_ID_KEY] = LIST_ID
        }
        return ProductsViewModel(interactor, savedStateHandle, quantityFormatter)
    }

    /** Новый SavedStateHandle с теми же значениями: так ViewModel видит состояние после смерти процесса. */
    protected fun SavedStateHandle.copy(): SavedStateHandle =
        SavedStateHandle(keys().associateWith { get<Any?>(it) })

    protected fun shoppingList(sortMode: SortMode = SortMode.MANUAL): ShoppingList = ShoppingList(
        id = LIST_ID,
        title = "Продукты",
        icon = ListIcon.DEFAULT,
        sortMode = sortMode,
    )

    protected fun product(
        id: Long,
        name: String,
        position: Int,
        isBought: Boolean = false,
    ): Product = Product(
        id = id,
        listId = LIST_ID,
        name = name,
        quantity = 1.0,
        unit = null,
        isBought = isBought,
        position = position,
    )

    protected class FakeProductsInteractor : ProductsInteractor {

        val list = MutableStateFlow<ShoppingList?>(
            ShoppingList(
                id = LIST_ID,
                title = "Продукты",
                icon = ListIcon.DEFAULT,
                sortMode = SortMode.MANUAL,
            ),
        )
        val products = MutableStateFlow(emptyList<Product>())

        var listSource: Flow<ShoppingList?>? = null
        var productsSource: Flow<List<Product>>? = null

        val addRequests = mutableListOf<AddRequest>()
        val updatedProducts = mutableListOf<Product>()
        val boughtCalls = mutableListOf<Pair<Long, Boolean>>()
        val sortModeCalls = mutableListOf<Pair<Long, SortMode>>()
        val orderCalls = mutableListOf<Pair<Long, List<Long>>>()
        val deleteAllCalls = mutableListOf<Long>()
        val deleteBoughtCalls = mutableListOf<Long>()

        var setBoughtGate: CompletableDeferred<Unit>? = null
        var setSortModeGate: CompletableDeferred<Unit>? = null
        val sortModeGates = ArrayDeque<CompletableDeferred<Unit>>()
        var updateOrderGate: CompletableDeferred<Unit>? = null
        var addGate: CompletableDeferred<Unit>? = null
        var failure: Exception? = null

        private var nextId = 1L

        fun seed(vararg items: Product) {
            products.value = items.toList()
            nextId = (items.maxOfOrNull { it.id } ?: 0L) + 1
        }

        override fun observeList(listId: Long): Flow<ShoppingList?> = listSource ?: list

        override fun observeProducts(listId: Long): Flow<List<Product>> = productsSource ?: products

        override suspend fun addProduct(
            listId: Long,
            name: String,
            quantity: Double,
            unit: MeasureUnit?,
        ): Long? {
            addRequests += AddRequest(name, quantity, unit)
            failIfNeeded()
            val trimmedName = name.trim()
            val isValid = trimmedName.isNotEmpty() && quantity.isFinite() && quantity > 0.0
            if (!isValid || list.value == null) return null
            addGate?.await()

            val product = Product(
                id = nextId++,
                listId = listId,
                name = trimmedName,
                quantity = quantity,
                unit = unit,
                isBought = false,
                position = (products.value.maxOfOrNull { it.position } ?: -1) + 1,
            )
            products.value = products.value + product
            return product.id
        }

        override suspend fun updateProduct(product: Product): Boolean {
            updatedProducts += product
            failIfNeeded()
            val trimmedName = product.name.trim()
            val index = products.value.indexOfFirst { it.id == product.id }
            val isValid = trimmedName.isNotEmpty() && product.quantity.isFinite() && product.quantity > 0.0
            if (!isValid || index == -1) return false

            products.value = products.value.toMutableList().apply {
                set(index, product.copy(name = trimmedName))
            }
            return true
        }

        override suspend fun setBought(productId: Long, isBought: Boolean) {
            boughtCalls += productId to isBought
            failIfNeeded()
            setBoughtGate?.await()
            products.value = products.value.map { product ->
                if (product.id == productId) product.copy(isBought = isBought) else product
            }
        }

        override suspend fun deleteProduct(productId: Long) {
            failIfNeeded()
            products.value = products.value.filterNot { it.id == productId }
        }

        override suspend fun deleteAllProducts(listId: Long) {
            deleteAllCalls += listId
            failIfNeeded()
            products.value = emptyList()
        }

        override suspend fun deleteBoughtProducts(listId: Long) {
            deleteBoughtCalls += listId
            failIfNeeded()
            products.value = products.value.filterNot { it.isBought }
        }

        override suspend fun setSortMode(listId: Long, sortMode: SortMode) {
            sortModeCalls += listId to sortMode
            failIfNeeded()
            val gate = if (sortModeGates.isNotEmpty()) sortModeGates.removeFirst() else setSortModeGate
            gate?.await()
            list.value = list.value?.copy(sortMode = sortMode)
        }

        override suspend fun updateOrder(listId: Long, productIds: List<Long>) {
            orderCalls += listId to productIds
            failIfNeeded()
            updateOrderGate?.await()

            val byId = products.value.associateBy { it.id }
            val reordered = productIds
                .mapNotNull { id -> byId[id] }
                .mapIndexed { index, product -> product.copy(position = index) }
            val remaining = products.value.filterNot { it.id in productIds }
            products.value = reordered + remaining
        }

        private fun failIfNeeded() {
            failure?.let { throw it }
        }

        data class AddRequest(
            val name: String,
            val quantity: Double,
            val unit: MeasureUnit?,
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelTest : ProductsViewModelTestBase() {
    @Test
    fun doesNotShowEmptyBeforeBothListAndProductsEmit() = runTest(dispatcher) {
        val lists = MutableSharedFlow<ShoppingList?>()
        val products = MutableSharedFlow<List<Product>>()
        interactor.listSource = lists
        interactor.productsSource = products
        val viewModel = viewModel()

        assertEquals(Loading, viewModel.uiState.value.listState)

        products.emit(emptyList())
        assertEquals(Loading, viewModel.uiState.value.listState)

        lists.emit(shoppingList())
        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)
    }

    @Test
    fun missingListShowsError() = runTest(dispatcher) {
        interactor.list.value = null
        interactor.seed(product(id = 1L, name = "Молоко", position = 0))

        val viewModel = viewModel()

        assertEquals(Error, viewModel.uiState.value.listState)
    }

    @Test
    fun flowErrorRetriesThenShowsErrorAndSendsShowError() = runTest(dispatcher) {
        val setups: List<(FakeProductsInteractor) -> Unit> = listOf(
            { it.listSource = flow<ShoppingList?> { error("db") } },
            { it.productsSource = flow<List<Product>> { error("db") } },
        )
        setups.forEach { setup ->
            interactor = FakeProductsInteractor()
            setup(interactor)
            val viewModel = viewModel()
            assertEquals(Loading, viewModel.uiState.value.listState)

            advanceTimeBy(5_000)

            assertEquals(Error, viewModel.uiState.value.listState)
            viewModel.onIntent(ProductsIntent.Form.AddClick)
            assertEquals(ProductFormState.Closed, viewModel.uiState.value.form)
            viewModel.events.test {
                assertEquals(ProductsEvent.ShowError, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun productsLoadErrorKeepsListTitle() = runTest(dispatcher) {
        interactor.productsSource = flow<List<Product>> { error("db") }

        val viewModel = viewModel()
        advanceTimeBy(5_000)

        assertEquals(Error, viewModel.uiState.value.listState)
        assertEquals("Продукты", viewModel.uiState.value.listTitle)
    }

    @Test
    fun deletingLoadedListDoesNotShowError() = runTest(dispatcher) {
        interactor.seed(product(id = 1L, name = "Молоко", position = 0))
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.listState is Content)

        viewModel.uiState.test {
            skipItems(1)
            // Room сообщает об удалении списка и его товаров отдельными обновлениями
            interactor.list.value = null
            interactor.products.value = emptyList()

            assertTrue(cancelAndConsumeRemainingEvents().none { it is Event.Item && it.value.listState == Error })
        }
        assertEquals(Loading, viewModel.uiState.value.listState)
    }

    @Test
    fun transientFlowErrorRecoversAutomatically() = runTest(dispatcher) {
        val setups: List<(FakeProductsInteractor) -> Unit> = listOf(
            { fake ->
                var attempts = 0
                fake.listSource = flow<ShoppingList?> {
                    attempts++
                    if (attempts == 1) error("db")
                    emit(shoppingList())
                }
            },
            { fake ->
                var attempts = 0
                fake.productsSource = flow<List<Product>> {
                    attempts++
                    if (attempts == 1) error("db")
                    emit(emptyList())
                }
            },
        )
        setups.forEach { setup ->
            interactor = FakeProductsInteractor()
            setup(interactor)
            val viewModel = viewModel()
            assertEquals(Loading, viewModel.uiState.value.listState)

            advanceTimeBy(5_000)

            assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)
        }
    }

    @Test
    fun retryAfterListLoadErrorResubscribesAndRecovers() = runTest(dispatcher) {
        var shouldFail = true
        interactor.listSource = flow<ShoppingList?> {
            if (shouldFail) error("db")
            emit(shoppingList())
        }
        val viewModel = viewModel()
        advanceTimeBy(5_000)
        assertEquals(Error, viewModel.uiState.value.listState)

        shouldFail = false
        viewModel.onIntent(ProductsIntent.Retry)
        advanceTimeBy(1)

        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)
    }

    @Test
    fun retryAfterProductsLoadErrorResubscribesAndRecovers() = runTest(dispatcher) {
        var shouldFail = true
        interactor.productsSource = flow<List<Product>> {
            if (shouldFail) error("db")
            emit(emptyList())
        }
        val viewModel = viewModel()
        advanceTimeBy(5_000)
        assertEquals(Error, viewModel.uiState.value.listState)

        shouldFail = false
        viewModel.onIntent(ProductsIntent.Retry)
        advanceTimeBy(1)

        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)
    }

    @Test
    fun menuCanOpenInEmptyAndChangeSortMode() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)

        viewModel.onIntent(ProductsIntent.Overlay.MenuClick)
        assertTrue(viewModel.uiState.value.isMenuOpen)

        viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.ALPHABET))

        assertFalse(viewModel.uiState.value.isMenuOpen)
        assertEquals(Empty(SortMode.ALPHABET), viewModel.uiState.value.listState)
        assertEquals(listOf(LIST_ID to SortMode.ALPHABET), interactor.sortModeCalls)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelListTest : ProductsViewModelTestBase() {
    @Test
    fun manualSortOrdersProductsByPosition() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Сыр", position = 2),
            product(id = 2L, name = "Яблоки", position = 0, isBought = true),
            product(id = 3L, name = "Молоко", position = 1),
        )

        val content = viewModel().uiState.value.listState as Content

        assertEquals(SortMode.MANUAL, content.sortMode)
        assertEquals(listOf("Яблоки", "Молоко", "Сыр"), content.items.map { it.name })
    }

    @Test
    fun alphabeticalSortIgnoresBoughtStatusAndLetterCase() = runTest(dispatcher) {
        interactor.list.value = shoppingList(SortMode.ALPHABET)
        interactor.seed(
            product(id = 1L, name = "яблоки", position = 0, isBought = true),
            product(id = 2L, name = "Яйца", position = 1),
            product(id = 3L, name = "молоко", position = 2),
            product(id = 4L, name = "Сыр", position = 3),
        )

        val content = viewModel().uiState.value.listState as Content

        assertEquals(SortMode.ALPHABET, content.sortMode)
        assertEquals(
            listOf("молоко", "Сыр", "яблоки", "Яйца"),
            content.items.map { it.name },
        )
        assertTrue(content.items.first { it.name == "яблоки" }.isBought)
    }

    @Test
    fun toggleBoughtUpdatesRowImmediatelyWithoutReordering() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
        )
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.setBoughtGate = gate

        viewModel.onIntent(ProductsIntent.ListAction.ToggleBought(productId = 1L))

        val changed = viewModel.uiState.value.listState as Content
        assertTrue(changed.items.first { it.id == 1L }.isBought)
        assertEquals(listOf(1L, 2L), changed.items.map { it.id })
        assertEquals(listOf(1L to true), interactor.boughtCalls)

        gate.complete(Unit)

        val saved = viewModel.uiState.value.listState as Content
        assertTrue(saved.items.first { it.id == 1L }.isBought)
    }

    @Test
    fun roomEmissionDuringToggleKeepsOptimisticValue() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
        )
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.setBoughtGate = gate

        viewModel.onIntent(ProductsIntent.ListAction.ToggleBought(productId = 1L))
        assertTrue((viewModel.uiState.value.listState as Content).items.first { it.id == 1L }.isBought)

        interactor.products.value = interactor.products.value.map { product ->
            if (product.id == 2L) product.copy(name = "Молоко свежее") else product
        }

        val duringSave = viewModel.uiState.value.listState as Content
        assertTrue(duringSave.items.first { it.id == 1L }.isBought)
        gate.complete(Unit)

        val saved = viewModel.uiState.value.listState as Content
        assertTrue(saved.items.first { it.id == 1L }.isBought)
    }

    @Test
    fun sortModeChangeRebuildsListImmediatelyAndPersistsMode() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0, isBought = true),
            product(id = 2L, name = "Яйца", position = 1),
            product(id = 3L, name = "Молоко", position = 2),
            product(id = 4L, name = "Сыр", position = 3),
        )
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.setSortModeGate = gate

        viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.ALPHABET))

        val content = viewModel.uiState.value.listState as Content
        assertEquals(SortMode.ALPHABET, content.sortMode)
        assertEquals(
            listOf("Молоко", "Сыр", "Яблоки", "Яйца"),
            content.items.map { it.name },
        )
        assertEquals(listOf(LIST_ID to SortMode.ALPHABET), interactor.sortModeCalls)

        gate.complete(Unit)

        assertEquals(SortMode.ALPHABET, (viewModel.uiState.value.listState as Content).sortMode)

        viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.ALPHABET))

        assertEquals(listOf(LIST_ID to SortMode.ALPHABET), interactor.sortModeCalls)
    }

    @Test
    fun failedConcurrentSortModeChangesDoNotRestoreFailedMode() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
        )
        val viewModel = viewModel()
        val firstGate = CompletableDeferred<Unit>()
        val secondGate = CompletableDeferred<Unit>()
        interactor.sortModeGates.addLast(firstGate)
        interactor.sortModeGates.addLast(secondGate)

        viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.ALPHABET))
        viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.MANUAL))

        firstGate.completeExceptionally(IllegalStateException("first"))
        secondGate.completeExceptionally(IllegalStateException("second"))

        val content = viewModel.uiState.value.listState as Content
        assertEquals(SortMode.MANUAL, content.sortMode)
        assertEquals(listOf("Яблоки", "Молоко"), content.items.map { it.name })
    }

    @Test
    fun sortModeIsRestoredFromListForNewViewModel() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0, isBought = true),
            product(id = 2L, name = "Яйца", position = 1),
            product(id = 3L, name = "Молоко", position = 2),
            product(id = 4L, name = "Сыр", position = 3),
        )
        val first = viewModel()
        first.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.ALPHABET))

        val restored = viewModel().uiState.value.listState as Content

        assertEquals(SortMode.ALPHABET, restored.sortMode)
        assertEquals(
            listOf("Молоко", "Сыр", "Яблоки", "Яйца"),
            restored.items.map { it.name },
        )
    }

    @Test
    fun moveReordersImmediatelyAndPersistsOrder() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Яйца", position = 1),
            product(id = 3L, name = "Молоко", position = 2),
            product(id = 4L, name = "Сыр", position = 3),
        )
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.updateOrderGate = gate

        viewModel.onIntent(ProductsIntent.ListAction.Move(from = 3, to = 0))

        val content = viewModel.uiState.value.listState as Content
        assertEquals(
            listOf("Сыр", "Яблоки", "Яйца", "Молоко"),
            content.items.map { it.name },
        )
        assertEquals(listOf(LIST_ID to listOf(4L, 1L, 2L, 3L)), interactor.orderCalls)

        gate.complete(Unit)

        val saved = viewModel.uiState.value.listState as Content
        assertEquals(
            listOf("Сыр", "Яблоки", "Яйца", "Молоко"),
            saved.items.map { it.name },
        )
    }

    @Test
    fun roomEmissionDuringMoveKeepsOptimisticOrder() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Яйца", position = 1),
            product(id = 3L, name = "Молоко", position = 2),
            product(id = 4L, name = "Сыр", position = 3),
        )
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.updateOrderGate = gate

        viewModel.onIntent(ProductsIntent.ListAction.Move(from = 3, to = 0))
        interactor.products.value = interactor.products.value.map { product ->
            if (product.id == 1L) product.copy(name = "Яблоки зелёные") else product
        }

        val duringSave = viewModel.uiState.value.listState as Content
        assertEquals(
            listOf("Сыр", "Яблоки зелёные", "Яйца", "Молоко"),
            duringSave.items.map { it.name },
        )
        gate.complete(Unit)

        val saved = viewModel.uiState.value.listState as Content
        assertEquals(
            listOf("Сыр", "Яблоки зелёные", "Яйца", "Молоко"),
            saved.items.map { it.name },
        )
    }

    @Test
    fun moveFinishesWhenProductIsDeletedDuringSave() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Яйца", position = 1),
            product(id = 3L, name = "Молоко", position = 2),
            product(id = 4L, name = "Сыр", position = 3),
        )
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.updateOrderGate = gate

        viewModel.onIntent(ProductsIntent.ListAction.Move(from = 3, to = 0))
        interactor.products.value = interactor.products.value.filterNot { it.id == 2L }

        val duringSave = viewModel.uiState.value.listState as Content
        assertEquals(
            listOf("Сыр", "Яблоки", "Молоко"),
            duringSave.items.map { it.name },
        )
        gate.complete(Unit)

        interactor.products.value = listOf(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 3L, name = "Молоко", position = 1),
            product(id = 4L, name = "Сыр", position = 2),
        )

        val saved = viewModel.uiState.value.listState as Content
        assertEquals(listOf("Яблоки", "Молоко", "Сыр"), saved.items.map { it.name })
    }

    @Test
    fun moveIsIgnoredInAlphabeticalModeAndForInvalidIndices() = runTest(dispatcher) {
        interactor.list.value = shoppingList(SortMode.ALPHABET)
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
            product(id = 3L, name = "Сыр", position = 2),
        )
        val viewModel = viewModel()

        viewModel.onIntent(ProductsIntent.ListAction.Move(from = 0, to = 2))

        assertTrue(interactor.orderCalls.isEmpty())
        assertEquals(
            listOf("Молоко", "Сыр", "Яблоки"),
            (viewModel.uiState.value.listState as Content).items.map { it.name },
        )

        viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.MANUAL))
        val before = (viewModel.uiState.value.listState as Content).items.map { it.name }

        viewModel.onIntent(ProductsIntent.ListAction.Move(from = 0, to = 0))
        viewModel.onIntent(ProductsIntent.ListAction.Move(from = -1, to = 1))
        viewModel.onIntent(ProductsIntent.ListAction.Move(from = 0, to = 99))

        assertTrue(interactor.orderCalls.isEmpty())
        assertEquals(before, (viewModel.uiState.value.listState as Content).items.map { it.name })
    }

    @Test
    fun failedToggleBoughtRollsBackAndSendsShowError() = runTest(dispatcher) {
        interactor.seed(product(id = 1L, name = "Яблоки", position = 0))
        interactor.failure = IllegalStateException("db")
        val viewModel = viewModel()

        viewModel.events.test {
            viewModel.onIntent(ProductsIntent.ListAction.ToggleBought(productId = 1L))
            assertEquals(ProductsEvent.ShowError, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val item = (viewModel.uiState.value.listState as Content).items.single()
        assertFalse(item.isBought)
    }

    @Test
    fun failedSortModeChangeRollsBackAndSendsShowError() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
        )
        interactor.failure = IllegalStateException("db")
        val viewModel = viewModel()

        viewModel.events.test {
            viewModel.onIntent(ProductsIntent.ListAction.SortModeChange(sortMode = SortMode.ALPHABET))
            assertEquals(ProductsEvent.ShowError, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val content = viewModel.uiState.value.listState as Content
        assertEquals(SortMode.MANUAL, content.sortMode)
        assertEquals(listOf("Яблоки", "Молоко"), content.items.map { it.name })
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelFormTest : ProductsViewModelTestBase() {
    @Test
    fun addClickFromEmptyOpensFormAndSaveAddsProduct() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.listState is Empty)

        viewModel.onIntent(ProductsIntent.Form.AddClick)

        val form = viewModel.uiState.value.form as ProductFormState.Add
        assertEquals(ProductDraft(), form.draft)

        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "  Хлеб  ", quantity = "2,5", unit = MeasureUnit.KILOGRAM),
            ),
        )
        viewModel.onIntent(ProductsIntent.Form.Save)

        assertEquals(ProductFormState.Closed, viewModel.uiState.value.form)
        val content = viewModel.uiState.value.listState as Content
        val added = content.items.single()
        assertEquals("Хлеб", added.name)
        assertEquals("2,5 кг", added.quantity)
        assertFalse(added.isBought)
    }

    @Test
    fun blankQuantityDefaultsToOne() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(ProductsIntent.Form.AddClick)
        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "Соль", quantity = "   "),
            ),
        )

        viewModel.onIntent(ProductsIntent.Form.Save)

        val content = viewModel.uiState.value.listState as Content
        assertEquals("1", content.items.single().quantity)
        assertEquals(ProductFormState.Closed, viewModel.uiState.value.form)
    }

    @Test
    fun invalidDraftKeepsFormOpen() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(ProductsIntent.Form.AddClick)

        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "Хлеб", quantity = "abc"),
            ),
        )
        viewModel.onIntent(ProductsIntent.Form.Save)

        assertTrue(viewModel.uiState.value.form is ProductFormState.Add)
        assertTrue(interactor.addRequests.isEmpty())
        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)

        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "   ", quantity = "1"),
            ),
        )
        viewModel.onIntent(ProductsIntent.Form.Save)

        assertTrue(viewModel.uiState.value.form is ProductFormState.Add)
        assertEquals(1, interactor.addRequests.size)
        assertTrue(interactor.products.value.isEmpty())
        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)
    }

    @Test
    fun saveEditUpdatesProductAndKeepsIdentityFields() = runTest(dispatcher) {
        interactor.seed(
            product(
                id = 5L,
                name = "Колбаса",
                position = 2,
                isBought = true,
            ).copy(quantity = 250.0, unit = MeasureUnit.GRAM),
            product(id = 6L, name = "Сыр", position = 3),
        )
        val viewModel = viewModel()
        viewModel.onIntent(ProductsIntent.Form.EditItem(productId = 5L))

        val prefilled = viewModel.uiState.value.form as ProductFormState.Edit
        assertEquals(5L, prefilled.itemId)
        assertEquals(
            ProductDraft(name = "Колбаса", quantity = "250", unit = MeasureUnit.GRAM),
            prefilled.draft,
        )

        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "  Салями ", quantity = "0,5", unit = MeasureUnit.KILOGRAM),
            ),
        )

        viewModel.onIntent(ProductsIntent.Form.Save)

        val request = interactor.updatedProducts.single()
        assertEquals(5L, request.id)
        assertEquals(LIST_ID, request.listId)
        assertEquals("  Салями ", request.name)
        assertEquals(0.5, request.quantity, 0.0)
        assertEquals(MeasureUnit.KILOGRAM, request.unit)
        assertTrue(request.isBought)
        assertEquals(2, request.position)
        assertEquals(ProductFormState.Closed, viewModel.uiState.value.form)

        val stored = (viewModel.uiState.value.listState as Content).items.first { it.id == 5L }
        assertEquals("Салями", stored.name)
        assertEquals("0,5 кг", stored.quantity)
        assertTrue(stored.isBought)
    }

    @Test
    fun repeatedSaveAndDraftChangeWhileAddInProgressAddOneProduct() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(ProductsIntent.Form.AddClick)
        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "Хлеб", quantity = "1"),
            ),
        )
        val gate = CompletableDeferred<Unit>()
        interactor.addGate = gate

        viewModel.onIntent(ProductsIntent.Form.Save)
        viewModel.onIntent(ProductsIntent.Form.Save)
        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "Хлеб с изюмом", quantity = "1"),
            ),
        )

        assertEquals(1, interactor.addRequests.size)
        assertTrue(viewModel.uiState.value.form is ProductFormState.Add)

        gate.complete(Unit)

        assertEquals(ProductFormState.Closed, viewModel.uiState.value.form)
        val content = viewModel.uiState.value.listState as Content
        assertEquals(listOf("Хлеб"), content.items.map { it.name })
    }

    @Test
    fun dismissedAddCompletionDoesNotCloseNewForm() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(ProductsIntent.Form.AddClick)
        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "Хлеб", quantity = "1"),
            ),
        )
        val gate = CompletableDeferred<Unit>()
        interactor.addGate = gate

        viewModel.onIntent(ProductsIntent.Form.Save)
        viewModel.onIntent(ProductsIntent.Form.DismissForm)
        viewModel.onIntent(ProductsIntent.Form.AddClick)
        viewModel.onIntent(
            ProductsIntent.Form.ChangeDraft(
                ProductDraft(name = "Молоко", quantity = "1"),
            ),
        )
        gate.complete(Unit)

        val form = viewModel.uiState.value.form as ProductFormState.Add
        assertEquals("Молоко", form.draft.name)
        assertEquals(1, interactor.addRequests.size)
        val content = viewModel.uiState.value.listState as Content
        assertEquals(listOf("Хлеб"), content.items.map { it.name })
    }

}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelOverlayTest : ProductsViewModelTestBase() {
    @Test
    fun menuTogglesAndClosesWhenFormOpens() = runTest(dispatcher) {
        interactor.seed(product(id = 1L, name = "Молоко", position = 0))
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.isMenuOpen)

        viewModel.onIntent(ProductsIntent.Overlay.MenuClick)
        assertTrue(viewModel.uiState.value.isMenuOpen)

        viewModel.onIntent(ProductsIntent.Overlay.DismissMenu)
        assertFalse(viewModel.uiState.value.isMenuOpen)

        viewModel.onIntent(ProductsIntent.Overlay.MenuClick)
        viewModel.onIntent(ProductsIntent.Form.AddClick)

        assertFalse(viewModel.uiState.value.isMenuOpen)
        assertTrue(viewModel.uiState.value.form is ProductFormState.Add)

        viewModel.onIntent(ProductsIntent.Overlay.MenuClick)
        assertFalse(viewModel.uiState.value.isMenuOpen)

        viewModel.onIntent(ProductsIntent.Form.DismissForm)
        assertEquals(ProductFormState.Closed, viewModel.uiState.value.form)
    }

    @Test
    fun deleteAllOpensDialogAndDeletesOnlyAfterConfirm() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Молоко", position = 0),
            product(id = 2L, name = "Сыр", position = 1),
        )
        val viewModel = viewModel()

        viewModel.onIntent(ProductsIntent.Overlay.DeleteAll)
        assertEquals(DeleteDialogState.DeleteAll, viewModel.uiState.value.dialog)
        assertFalse(viewModel.uiState.value.isMenuOpen)
        assertEquals(2, interactor.products.value.size)

        viewModel.onIntent(ProductsIntent.Overlay.DismissDialog)
        assertEquals(DeleteDialogState.None, viewModel.uiState.value.dialog)
        viewModel.onIntent(ProductsIntent.Overlay.ConfirmDelete)
        assertTrue(interactor.deleteAllCalls.isEmpty())
        assertEquals(2, (viewModel.uiState.value.listState as Content).items.size)

        viewModel.onIntent(ProductsIntent.Overlay.DeleteAll)
        viewModel.onIntent(ProductsIntent.Overlay.ConfirmDelete)

        assertEquals(DeleteDialogState.None, viewModel.uiState.value.dialog)
        assertEquals(listOf(LIST_ID), interactor.deleteAllCalls)
        assertEquals(Empty(SortMode.MANUAL), viewModel.uiState.value.listState)
    }

    @Test
    fun deleteBoughtOpensDialogAndDeletesOnlyBought() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0, isBought = true),
            product(id = 2L, name = "Молоко", position = 1),
        )
        val viewModel = viewModel()

        viewModel.onIntent(ProductsIntent.Overlay.DeleteBought)
        assertEquals(DeleteDialogState.DeleteBought, viewModel.uiState.value.dialog)
        assertEquals(2, interactor.products.value.size)

        viewModel.onIntent(ProductsIntent.Overlay.ConfirmDelete)

        assertEquals(DeleteDialogState.None, viewModel.uiState.value.dialog)
        assertEquals(listOf(LIST_ID), interactor.deleteBoughtCalls)
        val content = viewModel.uiState.value.listState as Content
        assertEquals(listOf("Молоко"), content.items.map { it.name })
    }

    @Test
    fun deleteBoughtDoesNotOpenDialogWhenNothingIsBought() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
        )
        val viewModel = viewModel()

        viewModel.onIntent(ProductsIntent.Overlay.DeleteBought)

        assertEquals(DeleteDialogState.None, viewModel.uiState.value.dialog)
        assertTrue(interactor.deleteBoughtCalls.isEmpty())
    }

    @Test
    fun deleteItemOpensDialogAndDeletesOnlyAfterConfirm() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0),
            product(id = 2L, name = "Молоко", position = 1),
        )
        val viewModel = viewModel()

        viewModel.onIntent(
            ProductsIntent.Overlay.DeleteItem(productId = 1L, productName = "Яблоки"),
        )
        assertEquals(
            DeleteDialogState.DeleteItem(1L, "Яблоки"),
            viewModel.uiState.value.dialog,
        )
        assertEquals(2, interactor.products.value.size)

        viewModel.onIntent(ProductsIntent.Overlay.DismissDialog)
        assertEquals(DeleteDialogState.None, viewModel.uiState.value.dialog)
        assertEquals(2, interactor.products.value.size)

        viewModel.onIntent(
            ProductsIntent.Overlay.DeleteItem(productId = 1L, productName = "Яблоки"),
        )
        viewModel.onIntent(ProductsIntent.Overlay.ConfirmDelete)

        assertEquals(DeleteDialogState.None, viewModel.uiState.value.dialog)
        val content = viewModel.uiState.value.listState as Content
        assertEquals(listOf("Молоко"), content.items.map { it.name })
    }

    @Test
    fun overlaysAreRestoredAfterProcessDeath() = runTest(dispatcher) {
        interactor.seed(
            product(id = 1L, name = "Яблоки", position = 0, isBought = true),
            product(id = 5L, name = "Колбаса", position = 1, isBought = true)
                .copy(quantity = 250.0, unit = MeasureUnit.GRAM),
        )
        overlayRestoreCases.forEach { (action, assertRestored) ->
            val handle = SavedStateHandle()
            val first = viewModel(handle)
            action(first)

            val restored = viewModel(handle.copy())

            assertRestored(restored.uiState.value)
        }
    }

    @Test
    fun listTitleIsRestoredAfterProcessDeathWhileLoading() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val first = viewModel(handle)
        assertEquals("Продукты", first.uiState.value.listTitle)

        interactor.listSource = flow { awaitCancellation() }
        interactor.productsSource = flow { awaitCancellation() }
        val restored = viewModel(handle.copy())

        assertEquals(Loading, restored.uiState.value.listState)
        assertEquals("Продукты", restored.uiState.value.listTitle)
    }

    @Test
    fun closedOverlaysAreNotRestoredAfterProcessDeath() = runTest(dispatcher) {
        interactor.seed(product(id = 1L, name = "Молоко", position = 0))

        val dialogHandle = SavedStateHandle()
        val dialogViewModel = viewModel(dialogHandle)
        dialogViewModel.onIntent(ProductsIntent.Overlay.DeleteAll)
        dialogViewModel.onIntent(ProductsIntent.Overlay.DismissDialog)
        val restoredDialog = viewModel(dialogHandle.copy())
        assertEquals(DeleteDialogState.None, restoredDialog.uiState.value.dialog)

        val menuHandle = SavedStateHandle()
        val menuViewModel = viewModel(menuHandle)
        menuViewModel.onIntent(ProductsIntent.Overlay.MenuClick)
        menuViewModel.onIntent(ProductsIntent.Overlay.DismissMenu)
        val restoredMenu = viewModel(menuHandle.copy())
        assertFalse(restoredMenu.uiState.value.isMenuOpen)

        val formHandle = SavedStateHandle()
        val formViewModel = viewModel(formHandle)
        formViewModel.onIntent(ProductsIntent.Form.AddClick)
        formViewModel.onIntent(ProductsIntent.Form.DismissForm)
        val restoredForm = viewModel(formHandle.copy())
        assertEquals(ProductFormState.Closed, restoredForm.uiState.value.form)
    }

    @Test
    fun invalidSavedOverlaysFallBackToDefault() = runTest(dispatcher) {
        interactor.seed(product(id = 1L, name = "Молоко", position = 0))

        val dialogHandle = SavedStateHandle(mapOf("dialog" to "not a json"))
        val formHandle = SavedStateHandle(mapOf("form" to "not a json"))

        assertEquals(DeleteDialogState.None, viewModel(dialogHandle).uiState.value.dialog)
        assertEquals(ProductFormState.Closed, viewModel(formHandle).uiState.value.form)
    }
}
