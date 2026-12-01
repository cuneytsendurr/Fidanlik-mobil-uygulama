package com.fidanlik.app.ui.home

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.fidanlik.app.ui.theme.PlantBannerBg
import com.fidanlik.app.ui.theme.PlantBottomTab
import com.fidanlik.app.ui.theme.PlantShopBottomBar
import com.fidanlik.app.ui.theme.PlantSoftCardBg
import com.fidanlik.app.viewmodel.CartViewModel
import com.fidanlik.app.viewmodel.ProductViewModel

private enum class StoreFilterTab(val label: String) {
    ALL("Tümü"),
    IN_STOCK("Stokta"),
    SAPLINGS("Fidanlar"),
    INDOOR("Salon & Süs")
}

@Composable
fun UserHomeScreen(
    onProductClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onCartClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogoutClick: () -> Unit,
    viewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel()
) {
    val state = viewModel.state
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(StoreFilterTab.ALL) }

    LaunchedEffect(cartViewModel.message) {
        cartViewModel.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            cartViewModel.clearMessage()
        }
    }

    // Müşteriler yalnızca satışta olan ürünleri görür; arama ve sekme filtresi uygulanır
    val activeProducts = state.products.filter { it.isOnSale }
    val filteredProducts = remember(activeProducts, searchQuery, selectedTab) {
        activeProducts.filter { product ->
            val matchesQuery = searchQuery.isBlank() ||
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.description.contains(searchQuery, ignoreCase = true)
            val text = "${product.name} ${product.description}".lowercase()
            val matchesTab = when (selectedTab) {
                StoreFilterTab.ALL -> true
                StoreFilterTab.IN_STOCK -> product.stock > 0
                StoreFilterTab.SAPLINGS -> listOf("fidan", "zeytin", "limon", "ceviz", "ladin", "gül", "meyve")
                    .any { text.contains(it) }
                StoreFilterTab.INDOOR -> listOf("salon", "iç mekan", "ficus", "monstera", "aloe", "sukulent", "lavanta", "biberiye")
                    .any { text.contains(it) }
            }
            matchesQuery && matchesTab
        }
    }
    val errorText = state.error

    DashboardPageScaffold(
        title = "Fidanlık Mağaza",
        onBackClick = onBackClick,
        actions = {
            DashboardActionPill {
                IconButton(onClick = onCartClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Sepetim")
                }
                IconButton(onClick = onLogoutClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Çıkış yap")
                }
            }
        },
        bottomBar = {
            PlantShopBottomBar(
                selectedTab = PlantBottomTab.STORE,
                onHomeClick = onBackClick,
                onStoreClick = {},
                onCartClick = onCartClick,
                onOrdersClick = onOrdersClick,
                onProfileClick = onProfileClick
            )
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

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Arama çubuğu + sekmeler + öne çıkan banner
                    item(span = { GridItemSpan(2) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            StoreSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it }
                            )

                            StoreFilterRow(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it }
                            )

                            StoreHeroBanner(onCartClick = onCartClick)
                        }
                    }

                    if (filteredProducts.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            DashboardMessageCard(
                                icon = Icons.Filled.Search,
                                message = "Aramana uygun ürün bulunamadı."
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { product ->
                            UserProductGridCard(
                                product = product,
                                onClick = { onProductClick(product.id) },
                                onQuickAdd = { cartViewModel.add(product.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PlantSoftCardBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Bitki veya fidan ara...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Temizle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StoreFilterRow(
    selectedTab: StoreFilterTab,
    onSelectTab: (StoreFilterTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        StoreFilterTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Column(
                modifier = Modifier
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 20.dp else 0.dp)
                        .height(2.5.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun StoreHeroBanner(onCartClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PlantBannerBg.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Evinizi yeşillendirecek bitkiler",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Taze ve sağlıklı fidanlar en iyi fiyatla",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onCartClick,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Sepetime Git", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Color.White.copy(alpha = 0.78f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFlorist,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun UserProductGridCard(
    product: Product,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    DashboardCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₺%.0f".format(product.price),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(enabled = product.stock > 0, onClick = onQuickAdd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Sepete ekle",
                            tint = if (product.stock > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (product.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.LocalFlorist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = if (product.stock > 0) "Stok: ${product.stock}" else "Tükendi",
                style = MaterialTheme.typography.labelSmall,
                color = if (product.stock > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun ProductDetailScreen(
    productId: String,
    onBackClick: () -> Unit,
    onCartClick: () -> Unit = {},
    viewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel()
) {
    val product = viewModel.state.products.find { it.id == productId }
    val context = LocalContext.current
    var quantity by remember(productId) { mutableLongStateOf(1L) }

    // Sepet işleminden gelen mesajı (eklendi / stok yetersiz) bir kez göster
    LaunchedEffect(cartViewModel.message) {
        cartViewModel.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            cartViewModel.clearMessage()
        }
    }

    DashboardPageScaffold(
        title = "Ürün Detayı",
        onBackClick = onBackClick,
        actions = {
            IconButton(onClick = onCartClick) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = "Sepetim")
            }
        },
        bottomBar = {
            if (product != null) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Adet seçici (- 01 +)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PlantSoftCardBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Azalt", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "%02d".format(quantity),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { if (quantity < product.stock) quantity++ },
                                    enabled = quantity < product.stock,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Artır", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Button(
                            onClick = { cartViewModel.add(product.id, quantity) },
                            enabled = product.stock > 0 && product.isOnSale,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(if (product.stock > 0) "Sepete Ekle" else "Stokta Yok")
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (product == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (viewModel.state.isLoading) CircularProgressIndicator()
                else DashboardMessageCard(
                    icon = Icons.Filled.ErrorOutline,
                    message = "Ürün bulunamadı."
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (product.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Surface(
                        color = PlantSoftCardBg,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.LocalFlorist,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(72.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "₺%.2f".format(product.price),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    "Hakkında",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = product.description.ifBlank { "Açıklama girilmemiş." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Bilgi özeti şeridi
                DashboardCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DetailStatColumn("Stok", "${product.stock} adet")
                        DetailStatColumn("Durum", if (product.isOnSale && product.stock > 0) "Satışta" else "Kapalı")
                        DetailStatColumn("Birim Fiyat", "₺%.0f".format(product.price))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
