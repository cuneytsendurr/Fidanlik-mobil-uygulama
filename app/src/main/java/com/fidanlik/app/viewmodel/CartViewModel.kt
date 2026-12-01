package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.CartLimitException
import com.fidanlik.app.data.CartRepository
import com.fidanlik.app.data.OrderException
import com.fidanlik.app.data.OrderRepository
import com.fidanlik.app.data.Product
import com.fidanlik.app.data.ProductRepository
import com.fidanlik.app.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

// Sepetteki bir satır: ürün bilgisi + adet
data class CartLine(val product: Product, val quantity: Long) {
    val lineTotal: Double get() = product.price * quantity
}

data class CartState(
    val isLoading: Boolean = true,
    val lines: List<CartLine> = emptyList(),
    val error: String? = null
) {
    val total: Double get() = lines.sumOf { it.lineTotal }
}

class CartViewModel(
    private val cartRepo: CartRepository = CartRepository(),
    private val productRepo: ProductRepository = ProductRepository(),
    private val orderRepo: OrderRepository = OrderRepository()
) : ViewModel() {

    var state by mutableStateOf(CartState())
        private set

    // Kullanıcıya kısa süre gösterilen bilgi mesajı (Toast)
    var message by mutableStateOf<String?>(null)
        private set

    var isPlacingOrder by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            // Sepet (productId + adet) ile ürün listesini birleştirip ad ve fiyatı ürünlerden alırız.
            // Silinmiş bir ürün sepette kalsa bile listede görünmez.
            combine(cartRepo.observeCart(), productRepo.observeProducts()) { items, products ->
                val byId = products.associateBy { it.id }
                items.mapNotNull { item ->
                    byId[item.productId]?.let { CartLine(it, item.quantity) }
                }
            }
                .catch { e ->
                    state = CartState(isLoading = false, error = "Sepet yüklenemedi: ${e.localizedMessage}")
                }
                .collect { lines ->
                    state = CartState(
                        isLoading = false,
                        lines = lines.sortedBy { it.product.name.lowercase() }
                    )
                }
        }
    }

    fun add(productId: String, count: Long = 1L) =
        runCartAction("Sepete eklendi.") { cartRepo.addToCart(productId, count) }

    fun decrease(productId: String) = runCartAction(null) { cartRepo.decrease(productId) }

    fun remove(productId: String) = runCartAction(null) { cartRepo.remove(productId) }

    // Sepeti siparişe çevirir. Başarılı olursa onSuccess çağrılır.
    fun checkout(onSuccess: () -> Unit) {
        if (isPlacingOrder) return
        viewModelScope.launch {
            isPlacingOrder = true
            try {
                orderRepo.placeOrder()
                onSuccess()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                message = businessMessage(e) ?: friendlyMessage(e)
            }
            isPlacingOrder = false
        }
    }

    fun clearMessage() {
        message = null
    }

    private fun runCartAction(successMessage: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (successMessage != null) message = successMessage
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                message = businessMessage(e) ?: friendlyMessage(e)
            }
        }
    }

    // Transaction içinden fırlatılan hata sarmalanmış olabilir, hata zincirinde iş kuralı hatasını ararız
    private fun businessMessage(e: Throwable): String? =
        generateSequence<Throwable>(e) { it.cause }
            .firstNotNullOfOrNull { (it as? CartLimitException)?.message ?: (it as? OrderException)?.message }
}