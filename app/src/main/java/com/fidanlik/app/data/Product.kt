package com.fidanlik.app.data

import com.google.firebase.firestore.DocumentSnapshot

data class Product(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val stock: Long = 0,
    val price: Double = 0.0,
    val imageUrl: String = "",
    val isOnSale: Boolean = false
)

// Firestore belgesini Product nesnesine çevirir. Alanları tek tek, elle okuruz.
fun DocumentSnapshot.toProduct(): Product = Product(
    id = id,
    name = getString("name") ?: "",
    description = getString("description") ?: "",
    stock = getLong("stock") ?: 0L,
    price = getDouble("price") ?: 0.0,
    imageUrl = getString("imageUrl") ?: "",
    isOnSale = getBoolean("isOnSale") ?: false
)