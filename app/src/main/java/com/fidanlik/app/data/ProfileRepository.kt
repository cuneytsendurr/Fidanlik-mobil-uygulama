package com.fidanlik.app.data

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class UserProfile(
    val uid: String,
    val fullName: String,
    val email: String,
    val role: String
)

class ProfileRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun user(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Giriş yapılmamış")

    suspend fun loadProfile(): UserProfile {
        val u = user()
        val doc = db.collection("users").document(u.uid).get().await()
        return UserProfile(
            uid = u.uid,
            fullName = doc.getString("fullName") ?: "",
            email = u.email ?: doc.getString("email") ?: "",
            role = doc.getString("role") ?: "user"
        )
    }

    suspend fun updateName(fullName: String) {
        db.collection("users").document(user().uid).update("fullName", fullName).await()
    }

    // Hassas işlem olduğu için önce mevcut şifreyle kimlik yeniden doğrulanır,
    // sonra YENİ adrese doğrulama bağlantısı gönderilir. E-posta, bağlantıya tıklanınca değişir.
    suspend fun requestEmailChange(currentPassword: String, newEmail: String) {
        val u = user()
        val currentEmail = u.email ?: throw IllegalStateException("Mevcut e-posta bulunamadı")
        u.reauthenticate(EmailAuthProvider.getCredential(currentEmail, currentPassword)).await()
        u.verifyBeforeUpdateEmail(newEmail).await()
    }

    suspend fun sendPasswordReset() {
        val email = user().email ?: throw IllegalStateException("Mevcut e-posta bulunamadı")
        auth.sendPasswordResetEmail(email).await()
    }

    // Hesabı geçici olarak devre dışı bırakır ve oturumu kapatır
    suspend fun deactivateAccount() {
        db.collection("users").document(user().uid).update("isActive", false).await()
        auth.signOut()
    }
}