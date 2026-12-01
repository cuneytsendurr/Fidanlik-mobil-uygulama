package com.fidanlik.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardMessageCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.AdminStats
import com.fidanlik.app.viewmodel.AdminStatsViewModel
import com.fidanlik.app.viewmodel.DayRevenue

@Composable
fun AdminStatsScreen(
    onBackClick: () -> Unit,
    viewModel: AdminStatsViewModel = viewModel()
) {
    val state = viewModel.state
    val stats = state.stats
    val errorText = state.error

    DashboardPageScaffold(
        title = "Satış İstatistikleri",
        onBackClick = onBackClick
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                errorText != null -> DashboardMessageCard(
                    icon = Icons.Filled.ErrorOutline,
                    message = errorText,
                    isError = true,
                    modifier = Modifier.align(Alignment.Center)
                )

                stats != null -> StatsContent(stats)
            }
        }
    }
}

@Composable
private fun StatsContent(stats: AdminStats) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Özet kartları
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Toplam sipariş", "${stats.totalOrders}")
            StatCard("Onaylı ciro", "₺%.2f".format(stats.approvedRevenue))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Bekleyen tutar", "₺%.2f".format(stats.pendingAmount))
            StatCard("Ortalama sipariş", "₺%.2f".format(stats.averageOrder))
        }
        Text(
            text = "Onaylı: ${stats.approvedOrders} · Beklemede: ${stats.pendingOrders}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Son 7 gün grafiği
        SectionCard(title = "Son 7 gün (sipariş tutarı, ₺)") {
            BarChart(stats.last7Days)
        }

        // En çok sipariş edilenler
        SectionCard(title = "En çok sipariş edilen ürünler") {
            if (stats.topProducts.isEmpty()) {
                Text("Henüz sipariş yok.")
            } else {
                val maxQuantity = stats.topProducts.maxOf { it.quantity }.coerceAtLeast(1L)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    stats.topProducts.forEach { product ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${product.quantity} adet · ₺%.2f".format(product.revenue),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            LinearProgressIndicator(
                                progress = { product.quantity.toFloat() / maxQuantity },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Kritik stok
        SectionCard(title = "Kritik stok (5 ve altı)") {
            if (stats.lowStock.isEmpty()) {
                Text("Kritik stokta ürün yok.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    stats.lowStock.forEach { product ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(product.name, modifier = Modifier.weight(1f))
                            Text(
                                text = if (product.stock == 0L) "Tükendi" else "${product.stock} adet",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.StatCard(title: String, value: String) {
    DashboardCard(modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    DashboardCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

// Kütüphane kullanmadan, Box yükseklikleriyle çizilen basit çubuk grafik
@Composable
private fun BarChart(days: List<DayRevenue>) {
    val maxValue = days.maxOfOrNull { it.total }?.takeIf { it > 0 } ?: 1.0
    val barColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { day ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (day.total > 0) "%.0f".format(day.total) else "",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((110 * (day.total / maxValue)).dp + 2.dp)
                        .background(barColor, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                )
                Text(day.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
