package com.example.interfazandroid.ui.wallet

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.interfazandroid.AppContainer
import com.example.interfazandroid.DashboardData
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.data.repository.DashboardSource
import com.example.interfazandroid.data.repository.WalletRepositoryContract
import com.example.interfazandroid.ui.state.orDefaultError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletUiState(
    val loading: Boolean = false,
    val session: UserSession? = null,
    val dashboard: DashboardData? = null,
    val offline: Boolean = false,
    val message: String? = null,
    val completed: Boolean = false
)

class WalletViewModel(
    private val repository: WalletRepositoryContract
) : ViewModel() {
    private val _state = MutableStateFlow(WalletUiState())
    val state: StateFlow<WalletUiState> = _state.asStateFlow()

    fun loadDashboard() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null, completed = false) }
            val cachedResult = runCatching { repository.cachedDashboard() }.getOrNull()
            if (cachedResult != null) {
                _state.value = WalletUiState(
                    session = cachedResult.session,
                    dashboard = cachedResult.dashboard,
                    offline = true,
                    message = "Mostrando datos locales sin conexion"
                )
            }
            runCatching {
                repository.dashboard()
            }.onSuccess { result ->
                _state.value = WalletUiState(
                    session = result.session,
                    dashboard = result.dashboard,
                    offline = result.source == DashboardSource.CACHE,
                    message = if (result.source == DashboardSource.CACHE) {
                        "Mostrando datos locales sin conexion"
                    } else {
                        null
                    }
                )
            }.onFailure { error ->
                _state.update {
                    if (it.dashboard != null) {
                        it.copy(
                            loading = false,
                            offline = true,
                            message = "Mostrando datos locales sin conexion"
                        )
                    } else {
                        it.copy(loading = false, message = error.message.orDefaultError())
                    }
                }
            }
        }
    }

    fun deposit(amountText: String, note: String) {
        val amount = amountText.toClpAmountOrNull()
        if (amount == null || amount <= 0) {
            _state.update { it.copy(message = "Ingresa un monto valido") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null, completed = false) }
            runCatching {
                repository.deposit(amount, note.trim())
            }.onSuccess { result ->
                _state.value = WalletUiState(
                    session = result.session,
                    dashboard = result.dashboard,
                    offline = result.source == DashboardSource.CACHE,
                    message = "Dinero ingresado correctamente",
                    completed = true
                )
            }.onFailure { error ->
                _state.update {
                    it.copy(loading = false, message = error.message.orDefaultError(), completed = false)
                }
            }
        }
    }

    fun transfer(recipientEmail: String, amountText: String, note: String) {
        val cleanEmail = recipientEmail.trim()
        val amount = amountText.toClpAmountOrNull()
        if (cleanEmail.isBlank() || amount == null || amount <= 0) {
            _state.update { it.copy(message = "Ingresa destinatario y monto valido") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null, completed = false) }
            runCatching {
                repository.transfer(cleanEmail, amount, note.trim())
            }.onSuccess { result ->
                _state.value = WalletUiState(
                    session = result.session,
                    dashboard = result.dashboard,
                    offline = result.source == DashboardSource.CACHE,
                    message = "Transferencia realizada",
                    completed = true
                )
            }.onFailure { error ->
                _state.update {
                    it.copy(loading = false, message = error.message.orDefaultError(), completed = false)
                }
            }
        }
    }

    fun clearTransientState() {
        _state.update { it.copy(message = null, completed = false) }
    }

    private fun String.toClpAmountOrNull(): Long? {
        val clean = trim()
            .replace("$", "")
            .replace(".", "")
            .replace(" ", "")
        if (clean.contains(",") || clean.isBlank()) return null
        return clean.toLongOrNull()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WalletViewModel(AppContainer.walletRepository(context)) as T
                }
            }
        }
    }
}
