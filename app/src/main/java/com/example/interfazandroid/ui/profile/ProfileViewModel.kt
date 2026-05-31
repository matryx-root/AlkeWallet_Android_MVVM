package com.example.interfazandroid.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.interfazandroid.AppContainer
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.data.repository.ProfileRepositoryContract
import com.example.interfazandroid.ui.state.orDefaultError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val session: UserSession? = null,
    val avatarUrl: String? = null,
    val loading: Boolean = false,
    val message: String? = null,
    val loggedOut: Boolean = false,
    val isOnline: Boolean = true
)

class ProfileViewModel(
    private val repository: ProfileRepositoryContract
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        checkConnectionStatus()
    }

    fun loadProfile() {
        val session = repository.currentSession()
        _state.value = ProfileUiState(
            session = session,
            avatarUrl = session?.let { repository.avatarUrl(it) }
        )
    }

    private fun checkConnectionStatus() {
        viewModelScope.launch {
            try {
                val isOnline = repository.isWalletOnline()
                _state.update { it.copy(isOnline = isOnline) }
            } catch (e: Exception) {
                _state.update { it.copy(isOnline = false) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching {
                repository.logout()
            }.onSuccess {
                _state.value = ProfileUiState(loggedOut = true)
            }.onFailure { error ->
                _state.update {
                    it.copy(loading = false, message = error.message.orDefaultError())
                }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ProfileViewModel(AppContainer.profileRepository(context)) as T
                }
            }
        }
    }
}
