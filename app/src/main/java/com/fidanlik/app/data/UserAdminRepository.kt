package com.fidanlik.app.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AppUser(
    val uid: String,
    val fullName: String,
    val email: String,
    val role: String,
    val isActive: Boolean
)

class UserAdminRepository(
    db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val users = db.collection("users")

    // Tüm kullanıcıları gerçek zamanlı dinler (kurallar gereği sadece admin okuyabilir)
    fun observeUsers(): Flow<List<AppUser>> = callbackFlow {
        val registration = users.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(
                snapshot?.documents?.map { doc ->
                    AppUser(
                        uid = doc.id,
                        fullName = doc.getString("fullName") ?: "",
                        email = doc.getString("email") ?: "",
                        role = doc.getString("role") ?: "user",
                        isActive = doc.getBoolean("isActive") ?: true
                    )
                }.orEmpty()
            )
        }
        awaitClose { registration.remove() }
    }

    suspend fun updateUser(uid: String, fullName: String, role: String) {
        users.document(uid).update("fullName", fullName, "role", role).await()
    }

    // Hesabı dondurur / yeniden açar
    suspend fun setActive(uid: String, active: Boolean) {
        users.document(uid).update("isActive", active).await()
    }

    // Kullanıcının profil belgesini siler. Not: Firebase Authentication hesabı istemciden
    // silinemez (Admin SDK gerekir), bu yüzden silinen kullanıcı artık giriş yapamaz
    // çünkü profili bulunamaz.
    suspend fun deleteUser(uid: String) {
        users.document(uid).delete().await()
    }
}