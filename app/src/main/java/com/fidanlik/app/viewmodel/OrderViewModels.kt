package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.Order
import com.fidanlik.app.data.OrderRepository
import com.fidanlik.app.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class OrderListState(
    val isLoading: Boolean = true,
    val orders: List<Order> = emptyList(),
    val error: String? = null
)

// Kullanıcının kendi siparişleri
class MyOrdersViewModel(
    repo: OrderRepository = OrderRepository()
) : ViewModel() {

    var state by mutableStateOf(OrderListState())
        private set

    init {
        collectOrders(repo.observeMyOrders())
    }

    private fun collectOrders(flow: Flow<List<Order>>) {
        viewModelScope.launch {
            flow
                .catch { e ->
                    state = OrderListState(isLoading = false, error = "Siparişler yüklenemedi: ${e.localizedMessage}")
                }
                .collect { list ->
                    state = OrderListState(
                        isLoading = false,
                        orders = list.sortedByDescending { it.createdAt?.time ?: 0L } // yeniden eskiye
                    )
                }
        }
    }
}

// Admin: tüm siparişler ve onaylama
class AdminOrdersViewModel(
    private val repo: OrderRepository = OrderRepository()
) : ViewModel() {

    var state by mutableStateOf(OrderListState())
        private set

    var actionError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            repo.observeAllOrders()
                .catch { e ->
                    state = OrderListState(isLoading = false, error = "Siparişler yüklenemedi: ${e.localizedMessage}")
                }
                .collect { list ->
                    state = OrderListState(
                        isLoading = false,
                        orders = list.sortedByDescending { it.createdAt?.time ?: 0L }
                    )
                }
        }
    }

    fun approve(order: Order) {
        viewModelScope.launch {
            try {
                repo.approve(order.id)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                actionError = friendlyMessage(e)
            }
        }
    }

    fun clearActionError() {
        actionError = null
    }
}