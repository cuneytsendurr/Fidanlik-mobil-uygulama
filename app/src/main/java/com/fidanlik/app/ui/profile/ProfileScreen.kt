package com.fidanlik.app.ui.profile

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    onDeactivated: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state = viewModel.state
    val profile = state.profile
    val context = LocalContext.current

    // ViewModel'den gelen mesajı bir kez göster
    LaunchedEffect(viewModel.message) {
        viewModel.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearMessage()
        }
    }

    // remember(profile): profil yüklenince / güncellenince alan yeni değerle başlar
    var fullName by remember(profile) { mutableStateOf(profile?.fullName ?: "") }
    var newEmail by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var showDeactivateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profilim") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                profile == null -> Text(
                    text = state.error ?: "Profil yüklenemedi.",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Hesap bilgileri", style = MaterialTheme.typography.titleMedium)
                    Text("E-posta: ${profile.email}")
                    Text("Rol: ${if (profile.role == "admin") "Yönetici" else "Kullanıcı"}")

                    HorizontalDivider()

                    Text("Ad soyad", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Ad Soyad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.updateName(fullName) },
                        enabled = !viewModel.isWorking,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Adı kaydet") }

                    HorizontalDivider()

                    Text("E-posta değiştir", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Yeni adrese bir doğrulama bağlantısı göndeririz. Bağlantıya tıklayınca e-posta adresin değişir.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("Yeni e-posta") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Mevcut şifre (doğrulama için)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.requestEmailChange(currentPassword, newEmail) {
                                newEmail = ""
                                currentPassword = ""
                            }
                        },
                        enabled = !viewModel.isWorking,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Doğrulama bağlantısı gönder") }

                    HorizontalDivider()

                    Text("Şifre", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { viewModel.sendPasswordReset() },
                        enabled = !viewModel.isWorking,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Şifre sıfırlama e-postası gönder") }

                    HorizontalDivider()

                    Text("Hesabı pasifleştir", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Hesabın geçici olarak devre dışı kalır ve giriş yapamazsın. Yeniden açtırmak için yönetici ile iletişime geçmen gerekir.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { showDeactivateDialog = true },
                        enabled = !viewModel.isWorking,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Hesabımı pasifleştir") }
                }
            }
        }
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text("Hesabı pasifleştir") },
            text = { Text("Hesabın devre dışı kalacak ve oturumun kapanacak. Emin misin?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeactivateDialog = false
                    viewModel.deactivate(onDeactivated)
                }) { Text("Evet, pasifleştir") }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text("Vazgeç") }
            }
        )
    }
}