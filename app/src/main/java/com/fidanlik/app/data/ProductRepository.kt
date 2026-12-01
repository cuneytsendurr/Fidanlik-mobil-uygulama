package com.fidanlik.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ProductRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val products = db.collection("products")

    // Gerçek zamanlı dinleme: Firestore'da bir şey değişince liste kendiliğinden güncellenir
    fun observeProducts(): Flow<List<Product>> = callbackFlow {
        val registration = products.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.toProduct() }.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    suspend fun getProduct(id: String): Product? =
        products.document(id).get().await().takeIf { it.exists() }?.toProduct()

    // id boşsa yeni ürün ekler, doluysa mevcut ürünü günceller
    suspend fun save(product: Product) {
        val data = hashMapOf<String, Any>(
            "name" to product.name,
            "description" to product.description,
            "stock" to product.stock,
            "price" to product.price,
            "imageUrl" to product.imageUrl,
            // Stok kontrolü: stoğu 0 olan ürün satışa açılamaz
            "isOnSale" to (product.isOnSale && product.stock > 0)
        )
        if (product.id.isEmpty()) {
            data["createdAt"] = Timestamp.now()
            products.add(data).await()
        } else {
            products.document(product.id).update(data).await()
        }
    }

    suspend fun setOnSale(product: Product, onSale: Boolean) {
        products.document(product.id)
            .update("isOnSale", onSale && product.stock > 0)
            .await()
    }

    suspend fun delete(id: String) {
        products.document(id).delete().await()
    }
}