package com.example.proyectoricarte.presentation.screen.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoricarte.data.repository.AuthRepositorySimple
import kotlinx.coroutines.launch

class AuthViewModelSimple : ViewModel() {
    private val authRepo = AuthRepositorySimple()

    fun testLogin(email: String, password: String, onResult: (String) -> Unit) {
        onResult("🔄 Conectando con Firebase...")
        viewModelScope.launch {
            val result = authRepo.loginSimple(email, password)
            onResult(result)
        }
    }

    fun testRegister(email: String, password: String, onResult: (String) -> Unit) {
        onResult("🔄 Conectando con Firebase...")
        viewModelScope.launch {
            val result = authRepo.registerSimple(email, password)
            onResult(result)
        }
    }
}