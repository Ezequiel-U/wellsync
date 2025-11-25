package com.example.proyectoricarte.presentation.screen.login

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

@Composable
fun TestScreen() {
    val context = LocalContext.current
    val auth = Firebase.auth

    // Estados para los campos de texto
    var emailState by remember { mutableStateOf(TextFieldValue("ezequielu162003@gmail.com")) }
    var passwordState by remember { mutableStateOf(TextFieldValue("123456")) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("REGISTRO Y LOGIN", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(32.dp))

        // CAMPO EMAIL
        OutlinedTextField(
            value = emailState,
            onValueChange = { emailState = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // CAMPO CONTRASEÑA
        OutlinedTextField(
            value = passwordState,
            onValueChange = { passwordState = it },
            label = { Text("Contraseña") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(24.dp))

        // BOTÓN REGISTRARSE
        Button(
            onClick = {
                val email = emailState.text.trim()
                val password = passwordState.text.trim()

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(context, "❌ Email y contraseña requeridos", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                isLoading = true
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        isLoading = false
                        if (task.isSuccessful) {
                            Toast.makeText(context, "✅ ¡Usuario registrado exitosamente!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "❌ Error registro: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Registrando...")
            } else {
                Text("📝 Registrarse")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // BOTÓN INICIAR SESIÓN
        Button(
            onClick = {
                val email = emailState.text.trim()
                val password = passwordState.text.trim()

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(context, "❌ Email y contraseña requeridos", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                isLoading = true
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        isLoading = false
                        if (task.isSuccessful) {
                            Toast.makeText(context, "✅ ¡Login exitoso!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "❌ Error login: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Iniciando...")
            } else {
                Text("🔑 Iniciar Sesión")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // BOTÓN CERRAR SESIÓN
        Button(
            onClick = {
                auth.signOut()
                Toast.makeText(context, "🚪 Sesión cerrada", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        ) {
            Text("🚪 Cerrar Sesión")
        }

        Spacer(modifier = Modifier.height(32.dp))

        // INFO DEL USUARIO ACTUAL
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("✅ USUARIO LOGUEADO:", fontWeight = FontWeight.Bold)
                    Text("Email: ${currentUser.email}")
                    Text("UID: ${currentUser.uid}")
                    Text("Verificado: ${if (currentUser.isEmailVerified) "Sí" else "No"}")
                    Text("Creado: ${currentUser.metadata?.creationTimestamp}")
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = "❌ No hay usuario logueado",
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // INSTRUCCIONES
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("📋 INSTRUCCIONES:", fontWeight = FontWeight.Bold)
                Text("1. Usa: ezequielu162003@gmail.com / 123456")
                Text("2. Toca 'Registrarse' para crear la cuenta")
                Text("3. Luego usa 'Iniciar Sesión'")
                Text("4. 'Cerrar Sesión' para salir")
            }
        }
    }
}