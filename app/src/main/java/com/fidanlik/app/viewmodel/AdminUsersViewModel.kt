package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.AppUser
import com.fidanlik.app.data.UserAdminRepository
import com.fidanlik.app.data.friendlyMessage
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class UserListState(
    val isLoading: Boolean = true,
    val users: List<AppUser> = emptyList(),
    val error: String? = null
)

class AdminUsersViewModel(
    private val repo: UserAdminRepository = UserAdminRepository(),
    auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    // Giriş yapmış adminin kimliği: kendi hesabını korumak için kullanılır
    val myUid: String = auth.currentUser?.uid ?: ""

    var state by mutableStateOf(UserListState())
        private set

    var actionError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            repo.observeUsers()
                .catch { e ->
                    state = UserListState(isLoading = false, error = "Kullanıcılar yüklenemedi: ${e.localizedMessage}")
                }
                .collect { list ->
                    state = UserListState(
                        isLoading = false,
                        users = list.sortedBy { it.fullName.lowercase() }
                    )
                }
        }
    }

    fun setActive(user: AppUser, active: Boolean) {
        if (user.uid == myUid) {
            actionError = "Kendi hesabını pasifleştiremezsin."
            return
        }
        runAction { repo.setActive(user.uid, active) }
    }

    fun update(user: AppUser, fullName: String, role: String) {
        when {
            fullName.isBlank() -> actionError = "Ad soyad boş olamaz."
            role != "user" && role != "admin" -> actionError = "Geçersiz rol."
            user.uid == myUid && role != user.role -> actionError = "Kendi rolünü değiştiremezsin."
            else -> runAction { repo.updateUser(user.uid, fullName.trim(), role) }
        }
    }

    fun delete(user: AppUser) {
        if (user.uid == myUid) {
            actionError = "Kendi hesabını silemezsin."
            return
        }
        runAction { repo.deleteUser(user.uid) }
    }

    fun clearActionError() {
        actionError = null
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                actionError = friendlyMessage(e)
            }
        }
    }
}