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

data class CurrencyState(
    val isLoading: Boolean = true,
    val usdPerTry: Double? = null,   // 1 TL kaç dolar
    val eurPerTry: Double? = null,   // 1 TL kaç euro
    val date: String? = null,
    val error: String? = null
)

class CurrencyViewModel : ViewModel() {

    private var job: Job? = null

    var state by mutableStateOf(CurrencyState())
        private set

    init {
        load()
    }

    fun load() {
        job?.cancel() // art arda yenileme basılırsa önceki isteği iptal et
        job = viewModelScope.launch {
            state = CurrencyState(isLoading = true)
            try {
                val rates = ApiClient.currency.rates(base = "TRY", quotes = "USD,EUR")
                val usd = rates.firstOrNull { it.quote == "USD" }
                val eur = rates.firstOrNull { it.quote == "EUR" }
                if (usd?.rate == null || eur?.rate == null) {
                    throw IllegalStateException("Kur verisi eksik geldi")
                }
                state = CurrencyState(
                    isLoading = false,
                    usdPerTry = usd.rate,
                    eurPerTry = eur.rate,
                    date = usd.date
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                state = CurrencyState(isLoading = false, error = apiErrorMessage(e))
            }
        }
    }
}