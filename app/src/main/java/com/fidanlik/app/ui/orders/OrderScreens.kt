package com.fidanlik.app.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.data.Order
import com.fidanlik.app.data.STATUS_APPROVED
import com.fidanlik.app.data.STATUS_PENDING
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardMessageCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.AdminOrdersViewModel
import com.fidanlik.app.viewmodel.MyOrdersViewModel
import com.fidanlik.app.viewmodel.OrderListState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MyOrdersScreen(
    onBackClick: () -> Unit,
    viewModel: MyOrdersViewModel = viewModel()
) {
    DashboardPageScaffold(
        title = "Siparişlerim",
        onBackClick = onBackClick
    ) { padding ->
        OrderList(
            state = viewModel.state,
            showCustomer = false,
            onApprove = null,
            emptyText = "Henüz siparişin yok.",
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
fun AdminOrdersScreen(
    onBackClick: () -> Unit,
    viewModel: AdminOrdersViewModel = viewModel()
) {
    DashboardPageScaffold(
        title = "Sipariş Yönetimi",
        onBackClick = onBackClick
    ) { padding ->
        OrderList(
            state = viewModel.state,
            showCustomer = true,
            onApprove = { viewModel.approve(it) },
            emptyText = "Henüz sipariş yok.",
            modifier = Modifier.padding(padding)
        )
    }

    viewModel.actionError?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearActionError() },
            title = { Text("Hata") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearActionError() }) { Text("Tamam") }
            }
        )
    }
}

@Composable
private fun OrderList(
    state: OrderListState,
    showCustomer: Boolean,
    onApprove: ((Order) -> Unit)?,
    emptyText: String,
    modifier: Modifier = Modifier
) {
    val errorText = state.error
    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

            errorText != null -> DashboardMessageCard(
                icon = Icons.Filled.ErrorOutline,
                message = errorText,
                isError = true,
                modifier = Modifier.align(Alignment.Center)
            )

            state.orders.isEmpty() -> DashboardMessageCard(
                icon = Icons.Filled.Receipt,
                message = emptyText,
                modifier = Modifier.align(Alignment.Center)
            )

            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.orders, key = { it.id }) { order ->
                    OrderCard(order = order, showCustomer = showCustomer, onApprove = onApprove)
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: Order,
    showCustomer: Boolean,
    onApprove: ((Order) -> Unit)?
) {
    val approved = order.status == STATUS_APPROVED
    val dateText = order.createdAt?.let {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR")).format(it)
    } ?: ""

    DashboardCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sipariş #${order.id.take(6).uppercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    color = if (approved) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (approved) "Onaylandı" else "Beklemede",
                        color = if (approved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                dateText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (showCustomer) {
                Text("Müşteri: ${order.userName}", style = MaterialTheme.typography.bodyMedium)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            order.items.forEach { item ->
                Text(
                    text = "• %s × %d — ₺%.2f".format(item.name, item.quantity, item.price * item.quantity),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Toplam: ₺%.2f".format(order.total),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (onApprove != null && order.status == STATUS_PENDING) {
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onApprove(order) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Siparişi onayla")
                }
            }
        }
    }
}
