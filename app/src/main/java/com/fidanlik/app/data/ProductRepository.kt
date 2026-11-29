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

    // Örnek ürünler (imageUrl şimdilik boş, fotoğrafları Cloudinary adımında ekleyeceğiz)
    private val sampleProducts = listOf(
        Product(name = "Zeytin Fidanı (Gemlik)", description = "Tüplü, 2 yaşında, bahçe ve saksıya uygun verimli zeytin fidanı.", stock = 25, price = 180.0, isOnSale = true),
        Product(name = "Limon Fidanı (Yediveren)", description = "Dört mevsim meyve veren, balkon ve teras yetiştiriciliğine uygun bodur limon fidanı.", stock = 15, price = 240.0, isOnSale = true),
        Product(name = "Monstera Deliciosa (Deve Tabanı)", description = "İç mekan salon bitkisi, yarı gölge ortamları sever.", stock = 12, price = 350.0, isOnSale = true),
        Product(name = "Lavanta Fidesi (İngiliz)", description = "Hoş kokulu, kuraklığa dayanıklı, arı ve kelebek dostu bahçe bitkisi.", stock = 40, price = 65.0, isOnSale = true),
        Product(name = "Biberiye Fidesi", description = "Hem süs bitkisi hem mutfak baharatı olarak kullanılabilen aromatik çalı.", stock = 30, price = 55.0, isOnSale = true),
        Product(name = "Ceviz Fidanı (Chandler)", description = "Aşılı, yüksek verimli, geç çiçeklenen açık kök/tüplü ceviz fidanı.", stock = 18, price = 210.0, isOnSale = true),
        Product(name = "Ficus Lyrata (Keman Yapraklı Kauçuk)", description = "Geniş yapraklı, aydınlık salonlar için dekoratif iç mekan ağacı.", stock = 8, price = 490.0, isOnSale = true),
        Product(name = "Aloe Vera (Sarı Sabır)", description = "Az su isteyen, bakımı kolay sukulent türü.", stock = 35, price = 85.0, isOnSale = true),
        Product(name = "Kırmızı Gül Fidanı (Yediveren)", description = "Kokulu, bol tomurcuklu, bahçe peyzajına uygun aşılı gül fidanı.", stock = 20, price = 110.0, isOnSale = true),
        Product(name = "Mavi Ladin Fidanı", description = "Dört mevsim yeşil-mavi iğne yapraklı, soğuğa tam dayanıklı çam türü.", stock = 10, price = 320.0, isOnSale = true)
    )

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

    // Örnek ürünleri yükler. Sabit belge kimlikleri (seed_01, seed_02, ...) kullandığımız için
    // butona kaç kez basılırsa basılsın kopya oluşmaz, aynı belgelerin üzerine yazılır.
    suspend fun seedSampleProducts() {
        val batch = db.batch()
        sampleProducts.forEachIndexed { index, p ->
            val ref = products.document("seed_%02d".format(index + 1))
            batch.set(
                ref,
                hashMapOf<String, Any>(
                    "name" to p.name,
                    "description" to p.description,
                    "stock" to p.stock,
                    "price" to p.price,
                    "imageUrl" to p.imageUrl,
                    "isOnSale" to (p.isOnSale && p.stock > 0),
                    "createdAt" to Timestamp.now()
                )
            )
        }
        batch.commit().await() // Hepsi tek seferde yazılır: ya hepsi başarılı olur ya hiçbiri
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