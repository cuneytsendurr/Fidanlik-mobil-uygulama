package com.fidanlik.app.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

// ---------- API 1: Open-Meteo (hava durumu) ----------
interface WeatherApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto"
    ): WeatherResponse
}

data class WeatherResponse(
    val current: CurrentWeather?,
    val daily: DailyWeather?
)

data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("relative_humidity_2m") val humidity: Double?,
    @SerializedName("wind_speed_10m") val windSpeed: Double?,
    @SerializedName("weather_code") val weatherCode: Int?
)

data class DailyWeather(
    @SerializedName("temperature_2m_max") val maxTemps: List<Double?>?,
    @SerializedName("temperature_2m_min") val minTemps: List<Double?>?,
    @SerializedName("precipitation_probability_max") val rainChances: List<Double?>?
)

// ---------- API 2: Frankfurter (döviz kurları) ----------
interface CurrencyApi {
    @GET("v2/rates")
    suspend fun rates(
        @Query("base") base: String,
        @Query("quotes") quotes: String
    ): List<RateDto>
}

data class RateDto(
    val date: String?,
    val base: String?,
    val quote: String?,
    val rate: Double?
)

// İki API için ortak HTTP istemcisi (Retrofit + OkHttp + Gson)
object ApiClient {
    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val weather: WeatherApi by lazy { retrofit("https://api.open-meteo.com/").create(WeatherApi::class.java) }
    val currency: CurrencyApi by lazy { retrofit("https://api.frankfurter.dev/").create(CurrencyApi::class.java) }
}

// Ağ hatalarını kullanıcıya anlaşılır Türkçe mesaja çevirir
fun apiErrorMessage(e: Exception): String = when (e) {
    is IOException -> "İnternet bağlantısı yok ya da servise ulaşılamıyor."
    is HttpException -> "Servis hatası (kod ${e.code()})."
    else -> "Bir hata oluştu: ${e.localizedMessage ?: "bilinmeyen hata"}"
}