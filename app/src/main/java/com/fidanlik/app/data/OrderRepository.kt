package com.fidanlik.app.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

const val STATUS_PENDING = "beklemede"
const val STATUS_APPROVED = "onaylandı"

data class OrderItem(
    val productId: String,
    val name: String,
    val price: Double,
    val quantity: Long
)

data class Order(
    val id: String,
    val userId: String,
    val userName: String,
    val total: Double,
    val status: String,
    val createdAt: Date?,
    val items: List<OrderItem>
)

// İş kuralı hataları (stok yetersiz, sepet boş gibi): mesaj olduğu gibi kullanıcıya gösterilir
class OrderException(message: String) : Exception(message)

// Transaction içinde okunan bir sepet satırı
private class PendingLine(
    val productRef: DocumentReference,
    val cartRef: DocumentReference,
    val product: DocumentSnapshot,
    val quantity: Long
)

private fun DocumentSnapshot.toOrder(): Order {
    val items = (get("items") as? List<*>).orEmpty().mapNotNull { raw ->
        val m = raw as? Map<*, *> ?: return@mapNotNull null
        OrderItem(
            productId = m["productId"] as? String ?: "",
            name = m["name"] as? String ?: "",
            price = (m["price"] as? Number)?.toDouble() ?: 0.0,
            quantity = (m["quantity"] as? Number)?.toLong() ?: 0L
        )
    }
    return Order(
        id = id,
        userId = getString("userId") ?: "",
        userName = getString("userName") ?: "",
        total = getDouble("total") ?: 0.0,
        status = getString("status") ?: STATUS_PENDING,
        createdAt = getTimestamp("createdAt")?.toDate(),
        items = items
    )
}

class OrderRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val orders = db.collection("orders")

    private fun currentUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Giriş yapılmamış")

    // Giriş yapan kullanıcının siparişleri (gerçek zamanlı)
    fun observeMyOrders(): Flow<List<Order>> = callbackFlow {
        val uid = auth.currentUser?.uid
        val registration = if (uid == null) null else
            orders.whereEqualTo("userId", uid).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.map { it.toOrder() }.orEmpty())
            }
        if (registration == null) close(IllegalStateException("Giriş yapılmamış"))
        awaitClose { registration?.remove() }
    }

    // Tüm siparişler (sadece admin okuyabilir, kurallar zaten engeller)
    fun observeAllOrders(): Flow<List<Order>> = callbackFlow {
        val registration = orders.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.toOrder() }.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    // Sepeti siparişe çevirir. Hepsi TEK transaction içinde yapılır:
    // stok kontrolü, stok düşme, sepeti boşaltma ve siparişi yazma ya birlikte başarılı olur ya hiçbiri olmaz.
    suspend fun placeOrder(): String {
        val uid = currentUid()
        val cartDocs = db.collection("carts").document(uid).collection("items").get().await().documents
        if (cartDocs.isEmpty()) throw OrderException("Sepetin boş.")

        val userName = db.collection("users").document(uid).get().await().getString("fullName") ?: ""
        val orderRef = orders.document() // kimlik önceden üretilir

        db.runTransaction { tx ->
            // Firestore kuralı: transaction içinde ÖNCE tüm okumalar, SONRA yazmalar yapılır
            val lines = cartDocs.map { cartDoc ->
                val productRef = db.collection("products").document(cartDoc.id)
                val quantity = tx.get(cartDoc.reference).getLong("quantity") ?: 0L
                PendingLine(productRef, cartDoc.reference, tx.get(productRef), quantity)
            }

            var total = 0.0
            val items = ArrayList<Map<String, Any>>()
            for (line in lines) {
                val p = line.product
                val name = p.getString("name") ?: "Ürün"
                val stock = p.getLong("stock") ?: 0L
                val price = p.getDouble("price") ?: 0.0
                val onSale = p.getBoolean("isOnSale") ?: false

                if (!p.exists() || !onSale) {
                    throw OrderException("\"$name\" artık satışta değil, sepetinden çıkar.")
                }
                if (line.quantity <= 0 || line.quantity > stock) {
                    throw OrderException("\"$name\" için yeterli stok yok (kalan: $stock).")
                }
                total += price * line.quantity
                items.add(
                    hashMapOf<String, Any>(
                        "productId" to p.id,
                        "name" to name,      // sipariş anındaki ad ve fiyat KOPYALANIR,
                        "price" to price,    // admin sonradan fiyatı değiştirse de sipariş değişmez
                        "quantity" to line.quantity
                    )
                )
            }

            // Yazmalar
            for (line in lines) {
                val newStock = (line.product.getLong("stock") ?: 0L) - line.quantity
                if (newStock == 0L) {
                    tx.update(line.productRef, "stock", 0L, "isOnSale", false)
                } else {
                    tx.update(line.productRef, "stock", newStock)
                }
                tx.delete(line.cartRef)
            }
            tx.set(
                orderRef,
                hashMapOf<String, Any>(
                    "userId" to uid,
                    "userName" to userName,
                    "total" to total,
                    "status" to STATUS_PENDING,
                    "createdAt" to Timestamp.now(),
                    "items" to items
                )
            )
            null
        }.await()

        return orderRef.id
    }

    suspend fun approve(orderId: String) {
        orders.document(orderId)
            .update("status", STATUS_APPROVED, "approvedAt", Timestamp.now())
            .await()
    }
}