package com.fidanlik.app.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.data.Product
import com.fidanlik.app.viewmodel.ProductFormViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    productId: String?,              // null ise yeni ürün, doluysa düzenleme
    onDone: () -> Unit,
    viewModel: ProductFormViewModel = viewModel()
) {
    // Düzenleme modunda ürünü bir kez yükle
    LaunchedEffect(productId) { viewModel.load(productId) }
    val existing = viewModel.product

    // remember(existing): ürün yüklenince alanlar onun değerleriyle yeniden başlar
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var priceText by remember(existing) { mutableStateOf(existing?.price?.toString() ?: "") }
    var stockText by remember(existing) { mutableStateOf(existing?.stock?.toString() ?: "") }
    var imageUrl by remember(existing) { mutableStateOf(existing?.imageUrl ?: "") }
    var onSale by remember(existing) { mutableStateOf(existing?.isOnSale ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (productId == null) "Yeni ürün" else "Ürünü düzenle") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Ürün adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Açıklama") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Fiyat (₺)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = stockText,
                onValueChange = { stockText = it },
                label = { Text("Adet (stok)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("Görsel bağlantısı (URL, şimdilik opsiyonel)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = onSale, onCheckedChange = { onSale = it })
                Spacer(Modifier.width(8.dp))
                Text("Satışa açık (stok 0 ise otomatik kapanır)")
            }

            (validationError ?: viewModel.error)?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(4.dp))

            Button(
                enabled = !viewModel.isLoading,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val price = priceText.replace(',', '.').toDoubleOrNull()
                    val stock = stockText.toLongOrNull()
                    validationError = when {
                        name.isBlank() -> "Ürün adı boş olamaz."
                        price == null || price < 0 -> "Geçerli bir fiyat gir."
                        stock == null || stock < 0 -> "Adet, sıfır veya daha büyük bir tam sayı olmalı."
                        else -> null
                    }
                    if (validationError == null && price != null && stock != null) {
                        viewModel.save(
                            Product(
                                id = existing?.id ?: "",
                                name = name.trim(),
                                description = description.trim(),
                                stock = stock,
                                price = price,
                                imageUrl = imageUrl.trim(),
                                isOnSale = onSale
                            ),
                            onDone
                        )
                    }
                }
            ) { Text(if (viewModel.isLoading) "Bekleniyor..." else "Kaydet") }
        }
    }
}