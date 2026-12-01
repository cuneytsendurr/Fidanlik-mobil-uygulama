package com.fidanlik.app.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.data.AppUser
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardMessageCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.AdminUsersViewModel

@Composable
fun AdminUsersScreen(
    onBackClick: () -> Unit,
    viewModel: AdminUsersViewModel = viewModel()
) {
    val state = viewModel.state
    val errorText = state.error
    var userToEdit by remember { mutableStateOf<AppUser?>(null) }
    var userToDelete by remember { mutableStateOf<AppUser?>(null) }

    DashboardPageScaffold(
        title = "Kullanıcı Yönetimi",
        onBackClick = onBackClick
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                errorText != null -> DashboardMessageCard(
                    icon = Icons.Filled.ErrorOutline,
                    message = errorText,
                    isError = true,
                    modifier = Modifier.align(Alignment.Center)
                )

                state.users.isEmpty() -> DashboardMessageCard(
                    icon = Icons.Filled.Group,
                    message = "Kullanıcı bulunamadı.",
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.users, key = { it.uid }) { user ->
                        UserCard(
                            user = user,
                            isMe = user.uid == viewModel.myUid,
                            onToggleActive = { viewModel.setActive(user, it) },
                            onEdit = { userToEdit = user },
                            onDelete = { userToDelete = user }
                        )
                    }
                }
            }
        }
    }

    userToEdit?.let { user ->
        EditUserDialog(
            user = user,
            isMe = user.uid == viewModel.myUid,
            onDismiss = { userToEdit = null },
            onSave = { name, role ->
                viewModel.update(user, name, role)
                userToEdit = null
            }
        )
    }

    userToDelete?.let { user ->
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Kullanıcıyı sil") },
            text = { Text("\"${user.fullName}\" silinsin mi? Bu kullanıcı bir daha giriş yapamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(user)
                    userToDelete = null
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) { Text("Vazgeç") }
            }
        )
    }

    viewModel.actionError?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearActionError() },
            title = { Text("Uyarı") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearActionError() }) { Text("Tamam") }
            }
        )
    }
}

@Composable
private fun UserCard(
    user: AppUser,
    isMe: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    DashboardCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isMe) "${user.fullName} (sen)" else user.fullName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                user.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Rol: ${if (user.role == "admin") "Yönetici" else "Kullanıcı"}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = user.isActive,
                    onCheckedChange = onToggleActive,
                    enabled = !isMe
                )
                Spacer(Modifier.width(8.dp))
                Text(if (user.isActive) "Aktif" else "Pasif (dondurulmuş)")
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Düzenle")
                }
                IconButton(onClick = onDelete, enabled = !isMe) {
                    Icon(Icons.Filled.Delete, contentDescription = "Sil")
                }
            }
        }
    }
}

@Composable
private fun EditUserDialog(
    user: AppUser,
    isMe: Boolean,
    onDismiss: () -> Unit,
    onSave: (fullName: String, role: String) -> Unit
) {
    var name by remember(user.uid) { mutableStateOf(user.fullName) }
    var role by remember(user.uid) { mutableStateOf(user.role) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kullanıcıyı düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(user.email, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Rol", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == "user",
                        onClick = { role = "user" },
                        enabled = !isMe,
                        label = { Text("Kullanıcı") }
                    )
                    FilterChip(
                        selected = role == "admin",
                        onClick = { role = "admin" },
                        enabled = !isMe,
                        label = { Text("Yönetici") }
                    )
                }
                if (isMe) {
                    Text("Kendi rolünü değiştiremezsin.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, role) }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}
