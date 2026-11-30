package com.fidanlik.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp



@Composable
fun AdminHomeScreen(
    onProductsClick: () -> Unit,
    onUsersClick:()-> Unit,
    onStatsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Yönetim Paneli (Admin)", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onProductsClick) { Text("Ürün yönetimi") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onUsersClick() }) { Text("Kullanıcı yönetimi") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onOrdersClick() }) { Text("Sipariş yönetimi") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onStatsClick() }) { Text("Satış istatistikleri") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onProfileClick() }) { Text("Profilim") }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onLogoutClick) { Text("Çıkış yap") }
        }
    }
}