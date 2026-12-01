package com.fidanlik.app.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class CartItem(val productId: String, val quantity: Long)

// Stok sınırı gibi, kullanıcıya olduğu gibi gösterilecek iş kuralı hataları
class CartLimitException(message: String) : Exception(message)

class CartRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun itemsOf(uid: String): CollectionReference =
        db.collection("carts").document(uid).collection("items")

    private fun currentUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Giriş yapılmamış")

    // Sepeti gerçek zamanlı dinler
    fun observeCart(): Flow<List<CartItem>> = callbackFlow {
        val uid = auth.currentUser?.uid
        val registration = uid?.let {
            itemsOf(it).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(
                    snapshot?.documents?.map { doc ->
                        CartItem(productId = doc.id, quantity = doc.getLong("quantity") ?: 0L)
                    }.orEmpty()
                )
            }
        }
        if (registration == null) close(IllegalStateException("Giriş yapılmamış"))
        awaitClose { registration?.remove() }
    }

    // Sepete belirtilen adette ürün ekler. Stok ve satış durumu transaction içinde kontrol edilir.
    suspend fun addToCart(productId: String, count: Long = 1L) {
        if (count <= 0L) return
        val item = itemsOf(currentUid()).document(productId)
        val product = db.collection("products").document(productId)

        db.runTransaction { tx ->
            val p = tx.get(product)
            val stock = p.getLong("stock") ?: 0L
            val onSale = p.getBoolean("isOnSale") ?: false
            if (!p.exists() || !onSale || stock <= 0) {
                throw CartLimitException("Bu ürün şu an satışta değil.")
            }
            val current = tx.get(item).getLong("quantity") ?: 0L
            if (current + count > stock) {
                throw CartLimitException("Stokta bu üründen en fazla $stock adet var.")
            }
            tx.set(
                item,
                hashMapOf<String, Any>(
                    "productId" to productId,
                    "quantity" to current + count,
                    "addedAt" to Timestamp.now()
                )
            )
            null
        }.await()
    }

    // Adedi 1 azaltır, 1 ise ürünü sepetten çıkarır
    suspend fun decrease(productId: String) {
        val item = itemsOf(currentUid()).document(productId)
        db.runTransaction { tx ->
            val current = tx.get(item).getLong("quantity") ?: 0L
            if (current <= 1) {
                tx.delete(item)
            } else {
                tx.update(item, "quantity", current - 1)
            }
            null
        }.await()
    }

    suspend fun remove(productId: String) {
        itemsOf(currentUid()).document(productId).delete().await()
    }
}