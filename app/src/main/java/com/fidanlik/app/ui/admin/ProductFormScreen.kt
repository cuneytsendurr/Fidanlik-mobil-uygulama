package com.fidanlik.app.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.fidanlik.app.data.Product
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.ProductFormViewModel

@Composable
fun ProductFormScreen(
    productId: String?,              // null ise yeni ürün, doluysa düzenleme
    onDone: () -> Unit,
    viewModel: ProductFormViewModel = viewModel()
) {
    // Düzenleme modunda ürünü bir kez yükle
    LaunchedEffect(productId) { viewModel.load(productId) }
    val existing = viewModel.product
    val context = LocalContext.current

    // remember(existing): ürün yüklenince alanlar onun değerleriyle yeniden başlar
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var priceText by remember(existing) { mutableStateOf(existing?.price?.toString() ?: "") }
    var stockText by remember(existing) { mutableStateOf(existing?.stock?.toString() ?: "") }
    var imageUrl by remember(existing) { mutableStateOf(existing?.imageUrl ?: "") }
    var onSale by remember(existing) { mutableStateOf(existing?.isOnSale ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Sistemin fotoğraf seçicisi (izin istemeden çalışır)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadImage(context.applicationContext, uri) { url -> imageUrl = url }
        }
    }

    DashboardPageScaffold(
        title = if (productId == null) "Yeni ürün" else "Ürünü düzenle",
        onBackClick = onDone
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DashboardCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Fotoğraf alanı
                    if (imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Ürün fotoğrafı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !viewModel.isUploading,
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text(
                                when {
                                    viewModel.isUploading -> "Yükleniyor..."
                                    imageUrl.isBlank() -> "Fotoğraf seç"
                                    else -> "Fotoğrafı değiştir"
                                }
                            )
                        }
                        if (imageUrl.isNotBlank()) {
                            TextButton(
                                enabled = !viewModel.isUploading,
                                onClick = { imageUrl = "" }
                            ) { Text("Fotoğrafı kaldır") }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Ürün adı") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Açıklama") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Fiyat (₺)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Adet (stok)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                }
            }

            Button(
                enabled = !viewModel.isLoading && !viewModel.isUploading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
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
                                imageUrl = imageUrl,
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
