package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.ProfileRepository
import com.fidanlik.app.data.UserProfile
import com.fidanlik.app.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ProfileState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val error: String? = null
)

class ProfileViewModel(
    private val repo: ProfileRepository = ProfileRepository()
) : ViewModel() {

    var state by mutableStateOf(ProfileState())
        private set

    // Bir işlem sürerken düğmeleri kilitlemek için
    var isWorking by mutableStateOf(false)
        private set

    // Kullanıcıya Toast ile gösterilen bilgi / hata mesajı
    var message by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            try {
                state = ProfileState(isLoading = false, profile = repo.loadProfile())
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                state = ProfileState(isLoading = false, error = friendlyMessage(e))
            }
        }
    }

    fun updateName(fullName: String) {
        if (fullName.isBlank()) {
            message = "Ad soyad boş olamaz."
            return
        }
        work("Ad soyad güncellendi.") {
            repo.updateName(fullName.trim())
            state = state.copy(profile = state.profile?.copy(fullName = fullName.trim()))
        }
    }

    fun requestEmailChange(currentPassword: String, newEmail: String, onSuccess: () -> Unit) {
        if (!newEmail.contains("@")) {
            message = "Geçerli bir e-posta gir."
            return
        }
        if (currentPassword.isBlank()) {
            message = "Mevcut şifreni gir."
            return
        }
        work("Doğrulama bağlantısı ${newEmail.trim()} adresine gönderildi. Bağlantıya tıklayınca e-posta değişir.") {
            repo.requestEmailChange(currentPassword, newEmail.trim())
            onSuccess()
        }
    }

    fun sendPasswordReset() =
        work("Şifre sıfırlama bağlantısı e-posta adresine gönderildi.") { repo.sendPasswordReset() }

    fun deactivate(onDone: () -> Unit) = work(null) {
        repo.deactivateAccount()
        onDone()
    }

    fun clearMessage() {
        message = null
    }

    private fun work(successMessage: String?, block: suspend () -> Unit) {
        if (isWorking) return
        viewModelScope.launch {
            isWorking = true
            try {
                block()
                if (successMessage != null) message = successMessage
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                message = friendlyMessage(e)
            }
            isWorking = false
        }
    }
}