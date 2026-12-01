package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.Order
import com.fidanlik.app.data.OrderRepository
import com.fidanlik.app.data.Product
import com.fidanlik.app.data.ProductRepository
import com.fidanlik.app.data.STATUS_APPROVED
import com.fidanlik.app.data.STATUS_PENDING
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayRevenue(val label: String, val total: Double)

data class ProductSales(val name: String, val quantity: Long, val revenue: Double)

data class AdminStats(
    val totalOrders: Int,
    val pendingOrders: Int,
    val approvedOrders: Int,
    val approvedRevenue: Double,   // onaylanan siparişlerin toplamı
    val pendingAmount: Double,     // onay bekleyen siparişlerin toplamı
    val averageOrder: Double,
    val topProducts: List<ProductSales>,
    val last7Days: List<DayRevenue>,
    val lowStock: List<Product>
)

data class StatsState(
    val isLoading: Boolean = true,
    val stats: AdminStats? = null,
    val error: String? = null
)

class AdminStatsViewModel(
    orderRepo: OrderRepository = OrderRepository(),
    productRepo: ProductRepository = ProductRepository()
) : ViewModel() {

    var state by mutableStateOf(StatsState())
        private set

    init {
        viewModelScope.launch {
            // Siparişler ya da ürünler değişince istatistikler yeniden hesaplanır
            combine(orderRepo.observeAllOrders(), productRepo.observeProducts()) { orders, products ->
                computeStats(orders, products)
            }
                .catch { e ->
                    state = StatsState(isLoading = false, error = "İstatistikler yüklenemedi: ${e.localizedMessage}")
                }
                .collect { stats ->
                    state = StatsState(isLoading = false, stats = stats)
                }
        }
    }
}

internal fun computeStats(orders: List<Order>, products: List<Product>): AdminStats {
    val approved = orders.filter { it.status == STATUS_APPROVED }
    val pending = orders.filter { it.status == STATUS_PENDING }

    // En çok sipariş edilen ürünler: tüm sipariş kalemlerini ürüne göre grupla ve topla
    val topProducts = orders
        .flatMap { it.items }
        .groupBy { it.productId }
        .map { (_, items) ->
            ProductSales(
                name = items.first().name,
                quantity = items.sumOf { it.quantity },
                revenue = items.sumOf { it.price * it.quantity }
            )
        }
        .sortedByDescending { it.quantity }
        .take(5)

    // Son 7 gün: her günün sipariş tutarı toplamı
    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFormat = SimpleDateFormat("dd.MM", Locale.US)
    val totalsByDay = orders
        .mapNotNull { order -> order.createdAt?.let { keyFormat.format(it) to order.total } }
        .groupBy({ it.first }, { it.second })
        .mapValues { it.value.sum() }

    val last7Days = (6 downTo 0).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
        DayRevenue(
            label = labelFormat.format(cal.time),
            total = totalsByDay[keyFormat.format(cal.time)] ?: 0.0
        )
    }

    return AdminStats(
        totalOrders = orders.size,
        pendingOrders = pending.size,
        approvedOrders = approved.size,
        approvedRevenue = approved.sumOf { it.total },
        pendingAmount = pending.sumOf { it.total },
        averageOrder = if (orders.isEmpty()) 0.0 else orders.sumOf { it.total } / orders.size,
        topProducts = topProducts,
        last7Days = last7Days,
        lowStock = products.filter { it.stock <= 5 }.sortedBy { it.stock }.take(5)
    )
}