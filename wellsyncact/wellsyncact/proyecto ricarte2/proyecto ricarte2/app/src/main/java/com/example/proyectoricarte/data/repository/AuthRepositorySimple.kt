package com.example.proyectoricarte.data.repository

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import javax.inject.Singleton

@Singleton
class AuthRepositorySimple {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    suspend fun loginSimple(email: String, password: String): String {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            if (result.user != null) {
                "✅ LOGIN EXITOSO - Usuario: ${result.user?.email}"
            } else {
                "❌ Error: No se pudo iniciar sesión"
            }
        } catch (e: Exception) {
            "❌ Error login: ${e.message}"
        }
    }

    suspend fun registerSimple(email: String, password: String): String {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            if (result.user != null) {
                "✅ REGISTRO EXITOSO - ID: ${result.user?.uid}"
            } else {
                "❌ Error: No se pudo crear usuario"
            }
        } catch (e: Exception) {
            "❌ Error registro: ${e.message}"
        }
    }
}