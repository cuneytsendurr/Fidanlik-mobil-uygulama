package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.AuthRepository
import com.fidanlik.app.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    // Ekran bu değişkeni okur; değer değişince ekran kendini yeniler
    var uiState by mutableStateOf(AuthUiState())
        private set

    fun register(fullName: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            uiState = AuthUiState(isLoading = true)
            try {
                repo.register(fullName, email, password)
                uiState = AuthUiState()
                onSuccess()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                uiState = AuthUiState(error = friendlyMessage(e))
            }
        }
    }

    fun login(email: String, password: String, onSuccess: (role: String) -> Unit) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            uiState = AuthUiState(error = "E-posta ve şifre boş olamaz.")
            return
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            uiState = AuthUiState(error = "Geçerli bir e-posta adresi gir.")
            return
        }
        viewModelScope.launch {
            uiState = AuthUiState(isLoading = true)
            try {
                val role = repo.login(cleanEmail, password)
                uiState = AuthUiState()
                onSuccess(role)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                uiState = AuthUiState(error = friendlyMessage(e))
            }
        }
    }

    fun sendPasswordReset(email: String, onSuccess: () -> Unit) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            uiState = AuthUiState(error = "Geçerli bir e-posta adresi gir.")
            return
        }
        viewModelScope.launch {
            uiState = AuthUiState(isLoading = true)
            try {
                repo.sendPasswordReset(cleanEmail)
                uiState = AuthUiState()
                onSuccess()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                uiState = AuthUiState(error = friendlyMessage(e))
            }
        }
    }

    fun logout() = repo.logout()

    fun clearError() {
        uiState = AuthUiState()
    }
}