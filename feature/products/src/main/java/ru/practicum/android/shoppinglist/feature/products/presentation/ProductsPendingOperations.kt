package ru.practicum.android.shoppinglist.feature.products.presentation

import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode

/** Незавершённые оптимистичные операции, которые накладываются на последний снимок из Room. */
internal class ProductsPendingOperations {

    private val bought = mutableMapOf<Long, PendingBought>()
    private var move: PendingMove? = null
    private var nextOperationId = 0L

    fun toggleBought(productId: Long, value: Boolean): Long {
        val operationId = ++nextOperationId
        bought[productId] = PendingBought(value = value, operationId = operationId)
        return operationId
    }

    fun clearBought(productId: Long, operationId: Long): Boolean {
        if (bought[productId]?.operationId != operationId) return false
        bought.remove(productId)
        return true
    }

    fun move(productIds: List<Long>): Long {
        val operationId = ++nextOperationId
        move = PendingMove(productIds = productIds, operationId = operationId)
        return operationId
    }

    fun clearMove(operationId: Long): Boolean {
        if (move?.operationId != operationId) return false
        move = null
        return true
    }

    fun clear() {
        bought.clear()
        move = null
    }

    fun reconcile(loaded: List<Product>) {
        val byId = loaded.associateBy { it.id }
        bought.entries.removeAll { (productId, pending) ->
            val product = byId[productId]
            product == null || product.isBought == pending.value
        }

        move?.let { pending ->
            val existingIds = loaded.map { it.id }.toSet()
            val pendingIds = pending.productIds.filter { it in existingIds }
            if (pendingIds.isEmpty()) {
                move = null
            } else {
                move = pending.copy(productIds = pendingIds)
                val appliedIds = loaded.sortedFor(SortMode.MANUAL)
                    .map { it.id }
                    .filter { it in pendingIds }
                if (appliedIds == pendingIds) move = null
            }
        }
    }

    fun apply(loaded: List<Product>): List<Product> {
        val withBought = loaded.map { product ->
            bought[product.id]?.let { pending ->
                product.copy(isBought = pending.value)
            } ?: product
        }

        val order = move?.productIds ?: return withBought
        val byId = withBought.associateBy { it.id }
        val orderedIds = order.toSet()
        val reordered = order.mapNotNull { id -> byId[id] }
            .mapIndexed { index, product -> product.copy(position = index) }
        val remaining = withBought.filterNot { it.id in orderedIds }
        return reordered + remaining
    }

    private data class PendingBought(
        val value: Boolean,
        val operationId: Long,
    )

    private data class PendingMove(
        val productIds: List<Long>,
        val operationId: Long,
    )
}
