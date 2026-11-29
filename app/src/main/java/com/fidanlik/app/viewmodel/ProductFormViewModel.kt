package com.fidanlik.app.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.ImageUploader
import com.fidanlik.app.data.Product
import com.fidanlik.app.data.ProductRepository
import com.fidanlik.app.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.net.UnknownHostException

class ProductFormViewModel(
    private val repo: ProductRepository = ProductRepository(),
    private val uploader: ImageUploader = ImageUploader()
) : ViewModel() {

    // Düzenlenen ürün (yeni ürün ekleniyorsa null kalır)
    var product by mutableStateOf<Product?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    // Fotoğraf yüklenirken true olur
    var isUploading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    fun load(productId: String?) {
        if (productId == null || product != null) return
        viewModelScope.launch {
            isLoading = true
            try {
                val loaded = repo.getProduct(productId)
                if (loaded == null) error = "Ürün bulunamadı." else product = loaded
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error = friendlyMessage(e)
            }
            isLoading = false
        }
    }

    // Seçilen fotoğrafı Cloudinary'ye yükler, bağlantıyı onUploaded ile ekrana verir
    fun uploadImage(context: Context, uri: Uri, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            isUploading = true
            error = null
            try {
                onUploaded(uploader.upload(context, uri))
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error = if (e is UnknownHostException) "İnternet bağlantısı yok." else friendlyMessage(e)
            }
            isUploading = false
        }
    }

    fun save(updated: Product, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                repo.save(updated)
                isLoading = false
                onSuccess()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                isLoading = false
                error = friendlyMessage(e)
            }
        }
    }
}