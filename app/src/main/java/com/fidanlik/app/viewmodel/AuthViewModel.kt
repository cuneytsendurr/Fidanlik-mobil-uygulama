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
        if (email.isBlank() || password.isBlank()) {
            uiState = AuthUiState(error = "E-posta ve şifre boş olamaz.")
            return
        }
        viewModelScope.launch {
            uiState = AuthUiState(isLoading = true)
            try {
                val role = repo.login(email, password)
                uiState = AuthUiState()
                onSuccess(role)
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