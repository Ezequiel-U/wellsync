package com.example.proyectoricarte

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.proyectoricarte.presentation.screen.main.MainNavigation
import com.example.proyectoricarte.ui.theme.TuAplicacionTheme
import com.example.proyectoricarte.util.FirebaseDebug
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Debuggear Firebase
        FirebaseDebug.checkFirebaseConfiguration()

        // Verificar magic link al iniciar
        checkMagicLink(intent)

        setContent {
            TuAplicacionTheme {
                MainNavigation()
            }
        }
    }

    // ✅ CORREGIDO: Agregar el parámetro con tipo Intent
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        checkMagicLink(intent)
    }

    private fun checkMagicLink(intent: Intent?) {
        val emailLink = intent?.data.toString()
        val auth = FirebaseAuth.getInstance()

        if (auth.isSignInWithEmailLink(emailLink)) {
            Toast.makeText(this, "🔗 Magic Link Detectado!", Toast.LENGTH_LONG).show()

            // Login automático con el email de prueba
            val email = "ezequielu162003@gmail.com"

            auth.signInWithEmailLink(email, emailLink)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "🎉 LOGIN EXITOSO CON MAGIC LINK!", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "❌ Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}