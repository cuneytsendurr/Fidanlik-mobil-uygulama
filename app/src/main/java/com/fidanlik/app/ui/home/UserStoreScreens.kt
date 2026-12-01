package com.fidanlik.app.ui.home

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.fidanlik.app.data.Product
import com.fidanlik.app.ui.theme.DashboardActionPill
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardMessageCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.CartViewModel
import com.fidanlik.app.viewmodel.ProductViewModel

@Composable
fun UserHomeScreen(
    onProductClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onCartClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogoutClick: () -> Unit,
    viewModel: ProductViewModel = viewModel()
) {
    val state = viewModel.state
    // Müşteriler yalnızca satışta olan ürünleri görür
    val activeProducts = state.products.filter { it.isOnSale }
    val errorText = state.error

    DashboardPageScaffold(
        title = "Fidanlık Mağaza",
        subtitle = "Satıştaki ürünler",
        onBackClick = onBackClick,
        actions = {
            DashboardActionPill {
                IconButton(onClick = onProfileClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.Person, contentDescription = "Profilim")
                }
                IconButton(onClick = onOrdersClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.Receipt, contentDescription = "Siparişlerim")
                }
                IconButton(onClick = onCartClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Sepetim")
                }
                IconButton(onClick = onLogoutClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Çıkış yap")
                }
            }
        }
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

                activeProducts.isEmpty() -> DashboardMessageCard(
                    icon = Icons.Filled.LocalFlorist,
                    message = "Şu an satışta ürün bulunmuyor.",
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeProducts, key = { it.id }) { product ->
                        UserProductCard(
                            product = product,
                            onClick = { onProductClick(product.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserProductCard(
    product: Product,
    onClick: () -> Unit
) {
    DashboardCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (product.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(80.dp)
                ) {
                    Icon(
                        Icons.Filled.LocalFlorist,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (product.description.isNotBlank()) {
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "₺%.2f".format(product.price),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = if (product.stock > 0) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (product.stock > 0) "Stok: ${product.stock}" else "Tükendi",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (product.stock > 0) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    productId: String,
    onBackClick: () -> Unit,
    viewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel()
) {
    val product = viewModel.state.products.find { it.id == productId }
    val context = LocalContext.current

    // Sepet işleminden gelen mesajı (eklendi / stok yetersiz) bir kez göster
    LaunchedEffect(cartViewModel.message) {
        cartViewModel.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            cartViewModel.clearMessage()
        }
    }

    DashboardPageScaffold(
        title = product?.name ?: "Ürün Detayı",
        onBackClick = onBackClick
    ) { padding ->
        if (product == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (viewModel.state.isLoading) CircularProgressIndicator()
                else Text("Ürün bulunamadı.")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (product.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }

                        Text(
                            product.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "₺%.2f".format(product.price),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AssistChip(
                                onClick = {},
                                label = { Text(if (product.stock > 0) "Stokta: ${product.stock} adet" else "Stokta yok") }
                            )
                        }

                        HorizontalDivider()

                        Text(
                            "Ürün Açıklaması",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = product.description.ifBlank { "Açıklama girilmemiş." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = { cartViewModel.add(product.id) },
                    enabled = product.stock > 0 && product.isOnSale,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(if (product.stock > 0) "Sepete Ekle" else "Stokta Yok")
                }
            }
        }
    }
}
