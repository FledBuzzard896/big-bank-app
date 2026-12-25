package com.example.bigbank.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bigbank.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val isRegisterMode: Boolean = false,
    val userId: Long? = null
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state

    fun toggleMode() {
        _state.value = _state.value.copy(
            isRegisterMode = !_state.value.isRegisterMode,
            error = null
        )
    }

    // Вход
    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "Заполните все поля")
            return
        }

        _state.value = _state.value.copy(isLoading = true, error = null)

        viewModelScope.launch {
            val result = repository.login(email, password)
            if (result.isSuccess) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isLoggedIn = true,
                    userId = result.getOrNull()?.id
                )
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = result.exceptionOrNull()?.message
                )
            }
        }
    }

    // Регистрация с телефоном
    fun register(email: String, password: String, name: String, phone: String) {
        if (email.isBlank() || password.isBlank() || name.isBlank() || phone.isBlank()) {
            _state.value = _state.value.copy(error = "Заполните все поля")
            return
        }

        _state.value = _state.value.copy(isLoading = true, error = null)

        viewModelScope.launch {
            val result = repository.register(email, password, name, phone)
            if (result.isSuccess) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isLoggedIn = true,
                    userId = result.getOrNull()?.id
                )
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = result.exceptionOrNull()?.message
                )
            }
        }
    }

    // Сброс пароля
    fun resetPassword(email: String, newPassword: String, onSuccess: () -> Unit) {
        if (email.isBlank() || newPassword.isBlank()) {
            _state.value = _state.value.copy(error = "Заполните все поля для сброса")
            return
        }

        _state.value = _state.value.copy(isLoading = true, error = null)

        viewModelScope.launch {
            val result = repository.resetPassword(email, newPassword)
            if (result.isSuccess) {
                _state.value = _state.value.copy(isLoading = false)
                onSuccess()
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun clearState() {
        _state.value = AuthState()
    }
}