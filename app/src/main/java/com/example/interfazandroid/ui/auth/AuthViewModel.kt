package com.example.interfazandroid.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.interfazandroid.AppContainer
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.data.repository.AuthRepositoryContract
import com.example.interfazandroid.ui.state.orDefaultError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val session: UserSession? = null,
    val message: String? = null
)

class AuthViewModel(
    private val repository: AuthRepositoryContract
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        val normalizedEmail = email.trim()
        if (normalizedEmail.isBlank() || password.isBlank()) {
            _state.update { it.copy(message = "Ingresa correo y contrasena") }
            return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            runCatching {
                repository.login(normalizedEmail, password)
            }.onSuccess { session ->
                _state.value = AuthUiState(session = session, message = "Sesion iniciada")
            }.onFailure { error ->
                _state.value = AuthUiState(message = error.message.orDefaultError())
            }
        }
    }

    fun register(firstName: String, lastName: String, email: String, password: String, confirmPassword: String) {
        val cleanFirstName = firstName.trim()
        val cleanLastName = lastName.trim()
        val cleanEmail = email.trim()
        when {
            cleanFirstName.isBlank() || cleanLastName.isBlank() || cleanEmail.isBlank() || password.isBlank() -> {
                _state.update { it.copy(message = "Completa todos los campos") }
            }
            password != confirmPassword -> {
                _state.update { it.copy(message = "Las contrasenas no coinciden") }
            }
            password.length < 6 -> {
                _state.update { it.copy(message = "La contrasena debe tener al menos 6 caracteres") }
            }
            else -> {
                viewModelScope.launch {
                    _state.value = AuthUiState(loading = true)
                    runCatching {
                        repository.register(cleanFirstName, cleanLastName, cleanEmail, password)
                    }.onSuccess { session ->
                        _state.value = AuthUiState(session = session, message = "Cuenta creada correctamente")
                    }.onFailure { error ->
                        _state.value = AuthUiState(message = error.message.orDefaultError())
                    }
                }
            }
        }
    }

    fun clearTransientState() {
        _state.update { it.copy(message = null, session = null) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(AppContainer.authRepository(context)) as T
                }
            }
        }
    }
}
