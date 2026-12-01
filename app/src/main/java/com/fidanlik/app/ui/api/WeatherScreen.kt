package com.fidanlik.app.ui.api

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fidanlik.app.ui.theme.DashboardActionPill
import com.fidanlik.app.ui.theme.DashboardCard
import com.fidanlik.app.ui.theme.DashboardPageScaffold
import com.fidanlik.app.viewmodel.CITIES
import com.fidanlik.app.viewmodel.WeatherViewModel

@Composable
fun WeatherScreen(
    onBackClick: () -> Unit,
    viewModel: WeatherViewModel = viewModel()
) {
    val state = viewModel.state
    val data = state.data
    val errorText = state.error

    DashboardPageScaffold(
        title = "Hava ve Bakım Önerisi",
        onBackClick = onBackClick,
        actions = {
            DashboardActionPill {
                IconButton(onClick = { viewModel.load() }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Yenile")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Şehir seçimi
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CITIES.forEach { city ->
                    FilterChip(
                        selected = city == viewModel.selectedCity,
                        onClick = { viewModel.selectCity(city) },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(city.name) }
                    )
                }
            }

            when {
                state.isLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                errorText != null -> DashboardCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(errorText, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = { viewModel.load() },
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Tekrar dene") }
                    }
                }

                data != null -> {
                    DashboardCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                viewModel.selectedCity.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "%.1f°C".format(data.temperature),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(data.description, style = MaterialTheme.typography.bodyLarge)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            data.humidity?.let { Text("Nem: %${it.toInt()}") }
                            data.windSpeed?.let { Text("Rüzgâr: %.0f km/sa".format(it)) }
                            if (data.todayMin != null && data.todayMax != null) {
                                Text("Bugün: %.0f° / %.0f°C".format(data.todayMin, data.todayMax))
                            }
                            data.rainChance?.let { Text("Yağış ihtimali: %${it.toInt()}") }
                        }
                    }

                    DashboardCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Bitki bakım önerileri",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            data.tips.forEach { tip -> Text("• $tip") }
                        }
                    }
                }
            }

            Text(
                text = "Hava durumu verisi: Open-Meteo.com (CC BY 4.0)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
