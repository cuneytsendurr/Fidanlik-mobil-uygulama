package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.Product
import com.fidanlik.app.data.ProductRepository
import com.fidanlik.app.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ProductListState(
    val isLoading: Boolean = true,
    val products: List<Product> = emptyList(),
    val error: String? = null
)

class ProductViewModel(
    private val repo: ProductRepository = ProductRepository()
) : ViewModel() {

    var state by mutableStateOf(ProductListState())
        private set

    var actionError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            repo.observeProducts()
                .catch { e ->
                    state = ProductListState(
                        isLoading = false,
                        error = "Ürünler yüklenemedi: ${e.localizedMessage}"
                    )
                }
                .collect { list ->
                    state = ProductListState(
                        isLoading = false,
                        products = list.sortedBy { it.name.lowercase() }
                    )
                }
        }
    }

    fun setOnSale(product: Product, onSale: Boolean) = runAction { repo.setOnSale(product, onSale) }

    fun delete(product: Product) = runAction { repo.delete(product.id) }

    fun clearActionError() {
        actionError = null
    }
    fun seedSampleProducts() = runAction { repo.seedSampleProducts() }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                actionError = friendlyMessage(e)
            }
        }
    }
}
