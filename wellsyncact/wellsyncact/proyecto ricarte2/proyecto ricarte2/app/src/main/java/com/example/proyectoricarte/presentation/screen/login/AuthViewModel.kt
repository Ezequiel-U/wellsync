package com.example.proyectoricarte.presentation.screen.login

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoricarte.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    private val authRepository = AuthRepository()

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState

    private val _registerState = MutableStateFlow<RegisterState>(RegisterState.Idle)
    val registerState: StateFlow<RegisterState> = _registerState
// En tu AuthViewModel.kt existente, agrega:

    fun handleMagicLinkIntent(intent: Intent?) {
        val emailLink = intent?.data.toString()
        val auth = FirebaseAuth.getInstance()

        if (auth.isSignInWithEmailLink(emailLink)) {
            // Recuperar email guardado (necesitarás implementar esta lógica)
            val savedEmail = getSavedMagicLinkEmail()

            savedEmail?.let { email ->
                auth.signInWithEmailLink(email, emailLink)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            // Login exitoso
                            _loginState.value = LoginState.Success
                        } else {
                            _loginState.value = LoginState.Error(
                                task.exception?.message ?: "Error en magic link"
                            )
                        }
                    }
            }
        }
    }

    private fun getSavedMagicLinkEmail(): String? {
        // Implementar según tu almacenamiento preferido
        val sharedPref = android.preference.PreferenceManager.getDefaultSharedPreferences(
            android.app.Application().applicationContext
        )
        return sharedPref.getString("magic_link_email", null)
    }
    fun loginUser(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginState.value = LoginState.Error("Por favor ingresa email y contraseña")
            return
        }

        if (!authRepository.isValidEmail(email)) {
            _loginState.value = LoginState.Error("Por favor ingresa un email válido")
            return
        }

        _loginState.value = LoginState.Loading
        viewModelScope.launch {
            val result = authRepository.loginWithEmail(email, password)
            _loginState.value = if (result.isSuccess) {
                if (result.getOrNull() == true) {
                    LoginState.Success
                } else {
                    LoginState.Error("Error al iniciar sesión")
                }
            } else {
                LoginState.Error(result.exceptionOrNull()?.message ?: "Error desconocido")
            }
        }
    }

    fun registerUser(
        email: String,
        password: String,
        nombre: String,
        edad: Int,
        peso: Int,
        altura: Int,
        genero: String
    ) {
        if (email.isBlank() || password.isBlank() || nombre.isBlank()) {
            _registerState.value = RegisterState.Error("Por favor completa todos los campos")
            return
        }

        if (!authRepository.isValidEmail(email)) {
            _registerState.value = RegisterState.Error("Por favor ingresa un email válido")
            return
        }

        if (password.length < 6) {
            _registerState.value = RegisterState.Error("La contraseña debe tener al menos 6 caracteres")
            return
        }

        _registerState.value = RegisterState.Loading
        viewModelScope.launch {
            val result = authRepository.registerUser(email, password, nombre, edad, peso, altura, genero)
            _registerState.value = if (result.isSuccess) {
                if (result.getOrNull() == true) {
                    RegisterState.Success
                } else {
                    RegisterState.Error("Error al crear la cuenta")
                }
            } else {
                RegisterState.Error(result.exceptionOrNull()?.message ?: "Error desconocido")
            }
        }
    }

    // ✅ AGREGA ESTOS MÉTODOS:

    fun isUserAuthenticated(): Boolean {
        return authRepository.isUserAuthenticated()
    }

    fun logout() {
        authRepository.logout()
    }

    fun getCurrentUser() = authRepository.getCurrentUser()
}

sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    object Success : LoginState()
    data class Error(val message: String) : LoginState()
}

sealed class RegisterState {
    object Idle : RegisterState()
    object Loading : RegisterState()
    object Success : RegisterState()
    data class Error(val message: String) : RegisterState()
}