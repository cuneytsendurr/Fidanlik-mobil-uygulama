package com.fidanlik.app.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await
import java.io.IOException
import java.net.UnknownHostException

class AccountInactiveException : Exception()
class ProfileMissingException : Exception()

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val users = db.collection("users")

    // Kayıt: önce Auth'ta hesap açılır, sonra profil bilgileri Firestore'a yazılır
    suspend fun register(fullName: String, email: String, password: String) {
        val authResult = auth.createUserWithEmailAndPassword(email, password).await()
        val firebaseUser = authResult.user
            ?: throw IllegalStateException("Kullanıcı oluşturulamadı")

        val profile = hashMapOf(
            "uid" to firebaseUser.uid,
            "fullName" to fullName,
            "email" to email,
            "role" to "user",
            "isActive" to true,
            "createdAt" to Timestamp.now()
        )
        try {
            users.document(firebaseUser.uid).set(profile).await()
        } catch (e: Exception) {
            // Profil yazılamazsa Auth'ta yetim hesap kalmasın
            firebaseUser.delete().await()
            throw e
        }
        // Kayıttan sonra otomatik açılan oturumu kapatıyoruz, kullanıcı girişe dönsün
        auth.signOut()
    }

    // Giriş: şifre doğrulanır, sonra Firestore'daki profil okunur (rol ve aktiflik kontrolü)
    suspend fun login(email: String, password: String): String {
        val authResult = auth.signInWithEmailAndPassword(email, password).await()
        val uid = authResult.user?.uid ?: throw IllegalStateException("Giriş başarısız")

        val doc = users.document(uid).get().await()
        if (!doc.exists()) {
            auth.signOut()
            throw ProfileMissingException()
        }
        if (doc.getBoolean("isActive") == false) {
            auth.signOut()
            throw AccountInactiveException()
        }
        val role = doc.getString("role") ?: "user"
        // E-posta Auth'ta değiştiyse (doğrulama bağlantısı tıklandıysa) profildeki kopyayı da güncelle
        val authEmail = authResult.user?.email
        if (authEmail != null && doc.getString("email") != authEmail) {
            users.document(uid).update("email", authEmail).await()
        }
        return role
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun logout() = auth.signOut()
}

// Firebase'in teknik hatalarını kullanıcıya anlaşılır Türkçe mesaja çevirir
fun friendlyMessage(e: Exception): String = when (e) {
    is FirebaseAuthUserCollisionException -> "Bu e-posta ile zaten bir hesap var."
    is FirebaseAuthWeakPasswordException -> "Şifre çok zayıf, en az 6 karakter kullan."
    is FirebaseAuthInvalidUserException,
    is FirebaseAuthInvalidCredentialsException -> "E-posta veya şifre hatalı."
    is FirebaseNetworkException,
    is UnknownHostException,
    is IOException -> "İnternet bağlantısı yok."
    is FirebaseFirestoreException -> when (e.code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> "İnternet bağlantısı yok ya da sunucuya ulaşılamıyor."
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Bu işlem için yetkin yok."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Bağlantı zaman aşımına uğradı."
        else -> "Veritabanı hatası: ${e.localizedMessage ?: "bilinmeyen hata"}"
    }
    is AccountInactiveException -> "Hesabın pasif durumda. Yönetici ile iletişime geç."
    is ProfileMissingException -> "Bu hesap silinmiş ya da bulunamıyor."
    else -> "Bir hata oluştu: ${e.localizedMessage ?: "bilinmeyen hata"}"
}