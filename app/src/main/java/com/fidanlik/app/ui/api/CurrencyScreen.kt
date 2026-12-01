package com.fidanlik.app.ui.api

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.ui.theme.DashboardActionPill
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardMessageCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.CurrencyViewModel
import com.fidanlik.app.viewmodel.ProductViewModel

@Composable
fun CurrencyScreen(
    onBackClick: () -> Unit,
    viewModel: CurrencyViewModel = viewModel(),
    productViewModel: ProductViewModel = viewModel()
) {
    val state = viewModel.state
    val usd = state.usdPerTry
    val eur = state.eurPerTry
    val errorText = state.error
    // Sadece satıştaki ürünler gösterilir
    val products = productViewModel.state.products.filter { it.isOnSale }

    DashboardPageScaffold(
        title = "Döviz Karşılıkları",
        onBackClick = onBackClick,
        actions = {
            DashboardActionPill {
                IconButton(onClick = { viewModel.load() }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Yenile")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Güncel kurlar
            DashboardCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when {
                        state.isLoading -> CircularProgressIndicator()

                        errorText != null -> {
                            Text(errorText, color = MaterialTheme.colorScheme.error)
                            Button(
                                onClick = { viewModel.load() },
                                shape = RoundedCornerShape(14.dp)
                            ) { Text("Tekrar dene") }
                        }

                        usd != null && eur != null -> {
                            Text(
                                "Güncel kurlar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("1 USD = ₺%.2f".format(1 / usd))
                            Text("1 EUR = ₺%.2f".format(1 / eur))
                            Text(
                                text = "Tarih: ${state.date ?: "-"} · Kaynak: Frankfurter (merkez bankası verileri)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Ürün fiyatlarının üç para biriminde gösterimi
            if (products.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    DashboardMessageCard(
                        icon = Icons.Filled.LocalFlorist,
                        message = "Şu an satışta ürün bulunmuyor."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(products, key = { it.id }) { product ->
                        DashboardCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "₺%.2f".format(product.price),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (usd != null && eur != null) {
                                        Text("\$%.2f".format(product.price * usd))
                                        Text("€%.2f".format(product.price * eur))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
