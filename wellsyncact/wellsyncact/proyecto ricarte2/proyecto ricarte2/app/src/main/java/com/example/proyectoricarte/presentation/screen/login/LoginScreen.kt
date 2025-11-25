package com.example.proyectoricarte.presentation.screen.login

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavHostController) {

    val context = LocalContext.current
    val auth = Firebase.auth

    var emailState by remember { mutableStateOf(TextFieldValue("")) }
    var passwordState by remember { mutableStateOf(TextFieldValue("")) }
    var isLoading by remember { mutableStateOf(false) }
    var resendLoading by remember { mutableStateOf(false) }

    // --- Valores Derivados para Espaciado ---
    val PaddingSmall = AppDimens.CardPadding / 2
    val PaddingLarge = AppDimens.CardPadding * 1.5f
    // Radio medio para los botones, derivado de CardCornerRadius
    val RadiusMedium = AppDimens.CardCornerRadius * 0.66f

    // ----------------------------------------------------------------------------------
    // 1. ESTRUCTURA PRINCIPAL: Barra Superior (Usando AppColors.Login) y Fondo
    // ----------------------------------------------------------------------------------
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Vista", // Texto del header
                        color = AppColors.White,
                        fontWeight = FontWeight.Bold,
                        // Centra el texto en la barra
                        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Login // Fondo de la Barra: LOGIN
                )
            )
        },
        containerColor = AppColors.Background // Fondo Gris Claro
    ) { paddingValues ->

        // ----------------------------------------------------------------------------------
        // 2. CONTENIDO PRINCIPAL: Tarjeta Centrada (Fondo Blanco)
        // ----------------------------------------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(AppDimens.CardPadding),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .align(Alignment.Center),
                shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardLight),
                elevation = CardDefaults.cardElevation(defaultElevation = AppDimens.CardPadding)
            ) {
                Column(
                    modifier = Modifier
                        .padding(AppDimens.CardPadding * 2),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        "Inicio de sesión",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextDark
                    )

                    Spacer(modifier = Modifier.height(PaddingLarge))

                    // Campo de Email
                    OutlinedTextField(
                        value = emailState,
                        onValueChange = { emailState = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(AppDimens.CardPadding))

                    // Campo de Contraseña
                    OutlinedTextField(
                        value = passwordState,
                        onValueChange = { passwordState = it },
                        label = { Text("Contraseña") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Spacer(modifier = Modifier.height(PaddingLarge))

                    // ----------------------------------------------------------------------
                    // BOTÓN PRINCIPAL 1: "Continuar" (AppColors.Login)
                    // ----------------------------------------------------------------------
                    Button(
                        onClick = {
                            val email = emailState.text.trim()
                            val password = passwordState.text.trim()

                            if (email.isEmpty() || password.isEmpty()) {
                                Toast.makeText(context, "❌ Email y contraseña requeridos", Toast.LENGTH_SHORT)
                                    .show()
                                return@Button
                            }

                            isLoading = true

                            auth.signInWithEmailAndPassword(email, password)
                                .addOnCompleteListener { task ->
                                    isLoading = false

                                    if (task.isSuccessful) {
                                        val user = auth.currentUser

                                        user?.reload()?.addOnCompleteListener {

                                            if (user != null && user.isEmailVerified) {
                                                Toast.makeText(context, "✅ Bienvenido", Toast.LENGTH_SHORT)
                                                    .show()
                                                navController.navigate("dashboard") {
                                                    popUpTo(navController.graph.id) { inclusive = true }
                                                }

                                            } else {
                                                auth.signOut()
                                                Toast.makeText(
                                                    context,
                                                    "⚠️ Debes verificar tu correo",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }

                                    } else {
                                        Toast.makeText(
                                            context,
                                            "❌ Error: ${task.exception?.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AppDimens.ButtonHeight),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(RadiusMedium),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Login, // LOGIN color
                            contentColor = AppColors.White
                        )
                    ) {

                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AppColors.White
                            )
                            Spacer(modifier = Modifier.width(PaddingSmall))
                            Text("Iniciando...")
                        } else {
                            Text("Continuar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal))
                        }
                    }

                    Spacer(modifier = Modifier.height(AppDimens.CardPadding))

                    // ----------------------------------------------------------------------
                    // BOTÓN PRINCIPAL 2: "Reenviar correo de verificación" (Mismo diseño: AppColors.Login)
                    // ----------------------------------------------------------------------
                    Button(
                        onClick = {
                            val email = emailState.text.trim()
                            val password = passwordState.text.trim()

                            if (email.isEmpty() || password.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    "Escribe tu email y contraseña para reenviar",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }

                            resendLoading = true

                            auth.signInWithEmailAndPassword(email, password)
                                .addOnCompleteListener { task ->
                                    resendLoading = false

                                    if (task.isSuccessful) {
                                        val user = auth.currentUser
                                        user?.sendEmailVerification()

                                        Toast.makeText(
                                            context,
                                            "📩 Correo de verificación enviado",
                                            Toast.LENGTH_LONG
                                        ).show()

                                        auth.signOut()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "❌ Error: ${task.exception?.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AppDimens.ButtonHeight), // Misma altura
                        enabled = !resendLoading,
                        shape = RoundedCornerShape(RadiusMedium), // Mismo radio
                        colors = ButtonDefaults.buttonColors(
                            // Color principal Login, ligeramente más oscuro/claro para sutil diferenciación de UX
                            containerColor = AppColors.Login.copy(alpha = 0.8f),
                            contentColor = AppColors.White
                        )
                    ) {
                        if (resendLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AppColors.White
                            )
                            Spacer(modifier = Modifier.width(PaddingSmall))
                            Text("Reenviando...")
                        } else {
                            Text("📨 Reenviar verificación", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal))
                        }
                    }

                    Spacer(modifier = Modifier.height(AppDimens.CardPadding))

                    // ----------------------------------------------------------------------
                    // ENLACE DE REGISTRO
                    // ----------------------------------------------------------------------
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "¿No tienes cuenta? ",
                            color = AppColors.TextGray
                        )
                        Text(
                            text = "Regístrate aquí",
                            color = AppColors.Registro, // REGISTRO color
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { navController.navigate("register") }
                        )
                    }

                    Spacer(modifier = Modifier.height(PaddingSmall)) // Espacio pequeño

                    // ----------------------------------------------------------------------
                    // BOTÓN CREAR CUENTA (Texto)
                    // ----------------------------------------------------------------------
                    TextButton(
                        onClick = { navController.navigate("register") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📝 Crear nueva cuenta", color = AppColors.Registro) // REGISTRO color
                    }
                }
            }
        }
    }
}