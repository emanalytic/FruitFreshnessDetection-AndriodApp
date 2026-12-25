package com.eman.fruitfreshness.logic.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.data.model.AppUser
import com.eman.fruitfreshness.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = true,
    val user: AppUser? = null,
    val message: String? = null,
    val busy: Boolean = false
)

/** Auth logic: validates input, calls AuthRepository, exposes state to Compose. */
class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.authState().collect { user ->
                _uiState.value = _uiState.value.copy(loading = false, user = user, busy = false)
            }
        }
    }

    fun register(name: String, email: String, password: String) {
        val error = validate(name, email, password, requireName = true)
        if (error != null) {
            _uiState.value = _uiState.value.copy(message = error)
            return
        }
        submit { repository.register(name, email, password) }
    }

    fun login(email: String, password: String) {
        val error = validate(name = "", email, password, requireName = false)
        if (error != null) {
            _uiState.value = _uiState.value.copy(message = error)
            return
        }
        submit { repository.login(email, password) }
    }

    fun signOut() = repository.signOut()

    fun refreshUser() {
        viewModelScope.launch {
            try {
                repository.refreshProfile()?.let { user ->
                    _uiState.value = _uiState.value.copy(user = user)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(message = e.message)
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun submit(action: suspend () -> Result<AppUser>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true, message = null)
            val result = action()
            result.onSuccess { user ->
                _uiState.value = _uiState.value.copy(busy = false, user = user, message = null)
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(busy = false, message = error.message)
            }
        }
    }

    private fun validate(name: String, email: String, password: String, requireName: Boolean): String? =
        when {
            requireName && name.isBlank() -> "Please enter your name."
            email.isBlank() -> "Please enter your email."
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Please enter a valid email."
            password.length < 6 -> "Password must be at least 6 characters."
            else -> null
        }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                "Unknown ViewModel class: $modelClass"
            }
            return AuthViewModel(repository) as T
        }
    }
}
