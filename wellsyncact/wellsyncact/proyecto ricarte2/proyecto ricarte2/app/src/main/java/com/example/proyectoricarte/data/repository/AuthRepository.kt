package com.example.proyectoricarte.data.repository

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Singleton

@Singleton
class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    init {
        Log.d("AuthRepository", "Firebase Auth initialized: $auth")
        Log.d("AuthRepository", "Firestore initialized: $db")
    }

    suspend fun loginWithEmail(email: String, password: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Attempting login for: $email")
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val success = result.user != null
            Log.d("AuthRepository", "Login result: $success")
            Result.success(success)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Login error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun registerUser(
        email: String,
        password: String,
        nombre: String,
        edad: Int,
        peso: Int,
        altura: Int,
        genero: String
    ): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Attempting registration for: $email")

            // 1. Crear usuario en Authentication
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            Log.d("AuthRepository", "Auth creation result: ${authResult.user != null}")

            if (authResult.user != null) {
                val userId = authResult.user!!.uid
                Log.d("AuthRepository", "User ID: $userId")

                // 2. Actualizar perfil con nombre
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(nombre)
                    .build()

                authResult.user!!.updateProfile(profileUpdates).await()
                Log.d("AuthRepository", "Profile updated")

                // 3. Guardar datos en Firestore
                val userData = hashMapOf(
                    "nombre" to nombre,
                    "correo" to email,
                    "edad" to edad,
                    "peso_kg" to peso,
                    "altura_cm" to altura,
                    "genero" to genero,
                    "fecha_registro" to Timestamp.now()
                )

                db.collection("usuarios")
                    .document(userId)
                    .set(userData)
                    .await()

                Log.d("AuthRepository", "Firestore data saved")
                Result.success(true)
            } else {
                Log.e("AuthRepository", "Auth result user is null")
                Result.success(false)
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Registration error: ${e.message}", e)
            Result.failure(e)
        }
    }

    // ✅ AGREGA ESTOS MÉTODOS FALTANTES:

    // Verificar si el usuario está autenticado
    fun isUserAuthenticated(): Boolean {
        return auth.currentUser != null
    }

    // Cerrar sesión
    fun logout() {
        auth.signOut()
        Log.d("AuthRepository", "User logged out")
    }

    // Obtener usuario actual
    fun getCurrentUser() = auth.currentUser

    // Obtener datos del usuario desde Firestore
    suspend fun getUserData(userId: String): Map<String, Any>? {
        return try {
            val document = db.collection("usuarios").document(userId).get().await()
            if (document.exists()) {
                document.data
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    // Validar email
    fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
}