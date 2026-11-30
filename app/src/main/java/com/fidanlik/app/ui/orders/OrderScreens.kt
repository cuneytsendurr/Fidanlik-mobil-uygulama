package com.fidanlik.app.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.fidanlik.app.viewmodel.AdminOrdersViewModel
import com.fidanlik.app.viewmodel.MyOrdersViewModel
import com.fidanlik.app.viewmodel.OrderListState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyOrdersScreen(
    onBackClick: () -> Unit,
    viewModel: MyOrdersViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Siparişlerim") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersScreen(
    onBackClick: () -> Unit,
    viewModel: AdminOrdersViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sipariş Yönetimi") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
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

            errorText != null -> Text(
                text = errorText,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
            )

            state.orders.isEmpty() -> Text(
                text = emptyText,
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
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
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(it)
    } ?: ""

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sipariş #${order.id.take(6).uppercase()}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (approved) "Onaylandı" else "Beklemede",
                    color = if (approved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(dateText, style = MaterialTheme.typography.bodySmall)
            if (showCustomer) {
                Text("Müşteri: ${order.userName}", style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(4.dp))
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
                color = MaterialTheme.colorScheme.primary
            )

            if (onApprove != null && order.status == STATUS_PENDING) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onApprove(order) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Siparişi onayla")
                }
            }
        }
    }
}