package com.example.proyectoricarte.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MagicLinkViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow<MagicLinkState>(MagicLinkState.Idle)
    val uiState: StateFlow<MagicLinkState> = _uiState

    fun sendMagicLink(email: String) {
        _uiState.value = MagicLinkState.Loading

        val actionCodeSettings = ActionCodeSettings.newBuilder()
            .setUrl("https://yourapp.page.link/magiclink")
            .setHandleCodeInApp(true)
            .setAndroidPackageName(
                "com.example.proyectoricarte",
                true,
                "1"
            )
            .build()

        auth.sendSignInLinkToEmail(email, actionCodeSettings)
            .addOnCompleteListener { task ->
                viewModelScope.launch {
                    if (task.isSuccessful) {
                        _uiState.value = MagicLinkState.Success("Enlace enviado a $email")
                        saveEmailForVerification(email)
                    } else {
                        _uiState.value = MagicLinkState.Error(task.exception?.message ?: "Error desconocido")
                    }
                }
            }
    }

    fun signInWithMagicLink(email: String, emailLink: String) {
        _uiState.value = MagicLinkState.Loading

        auth.signInWithEmailLink(email, emailLink)
            .addOnCompleteListener { task ->
                viewModelScope.launch {
                    if (task.isSuccessful) {
                        _uiState.value = MagicLinkState.SignInSuccess
                    } else {
                        _uiState.value = MagicLinkState.Error(task.exception?.message ?: "Error en login")
                    }
                }
            }
    }

    private fun saveEmailForVerification(email: String) {
        // Guardar en SharedPreferences o DataStore
        val sharedPref = android.preference.PreferenceManager.getDefaultSharedPreferences(
            android.app.Application().applicationContext
        )
        sharedPref.edit().putString("magic_link_email", email).apply()
    }

    fun getSavedEmail(): String? {
        val sharedPref = android.preference.PreferenceManager.getDefaultSharedPreferences(
            android.app.Application().applicationContext
        )
        return sharedPref.getString("magic_link_email", null)
    }
}

sealed class MagicLinkState {
    object Idle : MagicLinkState()
    object Loading : MagicLinkState()
    data class Success(val message: String) : MagicLinkState()
    object SignInSuccess : MagicLinkState()
    data class Error(val message: String) : MagicLinkState()
}