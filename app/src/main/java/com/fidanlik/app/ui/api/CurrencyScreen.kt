package com.fidanlik.app.ui.api

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.viewmodel.CurrencyViewModel
import com.fidanlik.app.viewmodel.ProductViewModel

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Döviz Karşılıkları") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.load() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Yenile")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Güncel kurlar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when {
                        state.isLoading -> CircularProgressIndicator()

                        errorText != null -> {
                            Text(errorText, color = MaterialTheme.colorScheme.error)
                            Button(onClick = { viewModel.load() }) { Text("Tekrar dene") }
                        }

                        usd != null && eur != null -> {
                            Text("Güncel kurlar", style = MaterialTheme.typography.titleMedium)
                            Text("1 USD = ₺%.2f".format(1 / usd))
                            Text("1 EUR = ₺%.2f".format(1 / eur))
                            Text(
                                text = "Tarih: ${state.date ?: "-"} · Kaynak: Frankfurter (merkez bankası verileri)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Ürün fiyatlarının üç para biriminde gösterimi
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("₺%.2f".format(product.price), color = MaterialTheme.colorScheme.primary)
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