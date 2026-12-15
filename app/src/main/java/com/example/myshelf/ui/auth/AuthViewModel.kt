package com.example.myshelf.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthFormState(
    val loading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val formError: String? = null,
    val info: String? = null
)

class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthFormState())
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    private fun emailError(email: String): String? = when {
        email.isBlank() -> "Enter your email"
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Enter a valid email"
        else -> null
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        val emailErr = emailError(email)
        val passErr = if (password.isEmpty()) "Enter your password" else null
        if (emailErr != null || passErr != null) {
            _state.value = AuthFormState(emailError = emailErr, passwordError = passErr)
            return
        }
        _state.value = AuthFormState(loading = true)
        viewModelScope.launch {
            auth.signIn(email.trim(), password).fold(
                onSuccess = {
                    _state.value = AuthFormState()
                    onSuccess()
                },
                onFailure = { _state.value = AuthFormState(formError = it.toUserMessage()) }
            )
        }
    }

    fun signUp(name: String, email: String, password: String, confirm: String, onSuccess: () -> Unit) {
        val nameErr = if (name.isBlank()) "Enter your name" else if (name.trim().length > 40) "Name is too long" else null
        val emailErr = emailError(email)
        val passErr = when {
            password.length < 6 -> "Use at least 6 characters"
            password.none { it.isDigit() } -> "Add at least one digit"
            else -> null
        }
        val confirmErr = if (confirm != password) "Passwords do not match" else null
        if (listOf(nameErr, emailErr, passErr, confirmErr).any { it != null }) {
            _state.value = AuthFormState(
                nameError = nameErr, emailError = emailErr, passwordError = passErr, confirmError = confirmErr
            )
            return
        }
        _state.value = AuthFormState(loading = true)
        viewModelScope.launch {
            auth.signUp(name.trim(), email.trim(), password).fold(
                onSuccess = {
                    _state.value = AuthFormState()
                    onSuccess()
                },
                onFailure = { _state.value = AuthFormState(formError = it.toUserMessage()) }
            )
        }
    }

    fun resetPassword(email: String) {
        val err = emailError(email)
        if (err != null) {
            _state.value = AuthFormState(emailError = err)
            return
        }
        viewModelScope.launch {
            auth.resetPassword(email.trim()).fold(
                onSuccess = { _state.value = AuthFormState(info = "Password reset email sent. Check your inbox.") },
                onFailure = { _state.value = AuthFormState(formError = it.toUserMessage()) }
            )
        }
    }

    fun consumeInfo() {
        _state.value = _state.value.copy(info = null)
    }
}
