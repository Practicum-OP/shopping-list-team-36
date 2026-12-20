package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.coroutines.Job
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor

/** Обрабатывает форму товара: открытие, черновик, сохранение и закрытие. */
internal class ProductsFormController(
    private val listId: Long,
    private val interactor: ProductsInteractor,
    private val store: ProductsStateStore,
) {

    private var saveJob: Job? = null

    fun handle(intent: ProductsIntent.Form) {
        when (intent) {
            ProductsIntent.Form.AddClick -> openAddForm()
            is ProductsIntent.Form.EditItem -> openEditForm(intent.productId)
            ProductsIntent.Form.Save -> save()
            is ProductsIntent.Form.ChangeDraft -> changeDraft(intent.draft)
            ProductsIntent.Form.DismissForm -> close()
        }
    }

    private fun openAddForm() {
        if (store.list == null || store.isLoadFailed) return

        store.formVersion++
        store.update {
            it.copy(
                form = ProductFormState.Add(ProductDraft()),
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            )
        }
    }

    private fun openEditForm(productId: Long) {
        val content = store.state.listState as? ProductsListState.Content ?: return
        val product = content.items
            .firstOrNull { it.id == productId }
            ?.let { item -> store.products?.firstOrNull { it.id == item.id } }
            ?: return

        store.formVersion++
        store.update {
            it.copy(
                form = ProductFormState.Edit(
                    itemId = product.id,
                    draft = ProductDraft.from(product),
                ),
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            )
        }
    }

    private fun changeDraft(draft: ProductDraft) {
        store.update { state ->
            when (val form = state.form) {
                is ProductFormState.Add -> state.copy(form = form.copy(draft = draft))
                is ProductFormState.Edit -> state.copy(form = form.copy(draft = draft))
                ProductFormState.Closed -> state
            }
        }
    }

    private fun save() {
        if (saveJob?.isActive == true) return
        val form = store.state.form
        if (form == ProductFormState.Closed) return

        val version = ++store.formVersion
        when (form) {
            ProductFormState.Closed -> Unit
            is ProductFormState.Add -> saveNew(form, version)
            is ProductFormState.Edit -> saveEdit(form, version)
        }
    }

    private fun saveNew(form: ProductFormState.Add, version: Long) {
        val quantity = form.draft.parseQuantity() ?: return

        saveJob = store.launchSafely {
            val id = interactor.addProduct(
                listId = listId,
                name = form.draft.name,
                quantity = quantity,
                unit = form.draft.unit,
            )
            if (id != null) {
                closeIfCurrent(version)
            }
        }
    }

    private fun saveEdit(form: ProductFormState.Edit, version: Long) {
        val original = store.products?.firstOrNull { it.id == form.itemId }

        if (original == null) {
            close()
            return
        }

        val quantity = form.draft.parseQuantity() ?: return
        val updated = original.copy(
            name = form.draft.name,
            quantity = quantity,
            unit = form.draft.unit,
        )

        saveJob = store.launchSafely {
            if (interactor.updateProduct(updated)) {
                closeIfCurrent(version)
            }
        }
    }

    private fun closeIfCurrent(version: Long) {
        if (version == store.formVersion) {
            close()
        }
    }

    private fun close() {
        store.formVersion++
        store.update { it.copy(form = ProductFormState.Closed) }
    }
}
