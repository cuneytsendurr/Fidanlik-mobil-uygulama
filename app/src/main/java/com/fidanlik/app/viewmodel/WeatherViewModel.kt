package com.fidanlik.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidanlik.app.data.remote.ApiClient
import com.fidanlik.app.data.remote.apiErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class City(val name: String, val latitude: Double, val longitude: Double)

val CITIES = listOf(
    City("Kocaeli", 40.77, 29.94),
    City("İstanbul", 41.01, 28.98),
    City("Ankara", 39.93, 32.86),
    City("İzmir", 38.42, 27.14),
    City("Antalya", 36.90, 30.70)
)

data class WeatherUi(
    val temperature: Double,
    val humidity: Double?,
    val windSpeed: Double?,
    val description: String,
    val todayMin: Double?,
    val todayMax: Double?,
    val rainChance: Double?,
    val tips: List<String>
)

data class WeatherState(
    val isLoading: Boolean = true,
    val data: WeatherUi? = null,
    val error: String? = null
)

class WeatherViewModel : ViewModel() {

    private val api = ApiClient.weather
    private var job: Job? = null

    var selectedCity by mutableStateOf(CITIES.first())
        private set

    var state by mutableStateOf(WeatherState())
        private set

    init {
        load()
    }

    fun selectCity(city: City) {
        selectedCity = city
        load()
    }

    fun load() {
        job?.cancel() // şehir hızlı değiştirilirse eski istek iptal edilir
        job = viewModelScope.launch {
            state = WeatherState(isLoading = true)
            try {
                val response = api.forecast(selectedCity.latitude, selectedCity.longitude)
                val current = response.current ?: throw IllegalStateException("Hava durumu verisi alınamadı")
                val temperature = current.temperature ?: throw IllegalStateException("Sıcaklık verisi yok")

                val min = response.daily?.minTemps?.firstOrNull()
                val max = response.daily?.maxTemps?.firstOrNull()
                val rain = response.daily?.rainChances?.firstOrNull()

                state = WeatherState(
                    isLoading = false,
                    data = WeatherUi(
                        temperature = temperature,
                        humidity = current.humidity,
                        windSpeed = current.windSpeed,
                        description = describeWeatherCode(current.weatherCode),
                        todayMin = min,
                        todayMax = max,
                        rainChance = rain,
                        tips = careTips(min, max, rain, current.windSpeed)
                    )
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                state = WeatherState(isLoading = false, error = apiErrorMessage(e))
            }
        }
    }
}

// Hava koşullarına göre bitki bakım önerileri (iş kuralları)
internal fun careTips(min: Double?, max: Double?, rain: Double?, wind: Double?): List<String> {
    val tips = mutableListOf<String>()
    if (min != null && min <= 3) {
        tips += "Don riski var: hassas bitkileri ve saksıları içeri al, fidanları örtüyle koru."
    }
    if (max != null && max >= 32) {
        tips += "Hava çok sıcak: sulamayı sabah erken ya da akşam yap, bitkileri öğle güneşinden koru."
    }
    if (rain != null && rain >= 60) {
        tips += "Yağmur ihtimali yüksek: bugün dışarıdaki bitkileri sulama."
    }
    if (wind != null && wind >= 40) {
        tips += "Rüzgâr kuvvetli: uzun fidanları destekle, hafif saksıları korunaklı bir yere al."
    }
    if (tips.isEmpty()) {
        tips += "Koşullar uygun: dış mekân bitkileri için normal sulama ve bakım yeterli."
    }
    return tips
}

// WMO hava durumu kodlarını Türkçe açıklamaya çevirir
internal fun describeWeatherCode(code: Int?): String = when (code) {
    0 -> "Açık"
    1, 2, 3 -> "Parçalı bulutlu"
    45, 48 -> "Sisli"
    in 51..57 -> "Çisenti"
    in 61..67 -> "Yağmurlu"
    in 71..77 -> "Karlı"
    in 80..82 -> "Sağanak yağış"
    85, 86 -> "Kar sağanağı"
    95, 96, 99 -> "Gök gürültülü fırtına"
    else -> "Bilinmiyor"
}