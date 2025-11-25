package com.example.proyectoricarte.presentation.screen.login

// IMPORTACIONES NECESARIAS DE FIRESTORE
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.Date

/**
 * Clase de datos simple para representar el perfil inicial del usuario.
 * Se usará para guardar en la colección 'users' de Firestore.
 */
data class UserProfile(
    val uid: String,
    val correo: String,
    val fecha_registro: Date = Date(),
    val nombre: String = "Usuario Nuevo", // Valor por defecto si no se pide el nombre en el formulario
    // Puedes añadir más campos iniciales aquí si lo necesitas
)


/**
 * Función que realiza la escritura del perfil inicial del usuario en Firestore.
 * Utiliza el UID del usuario como ID del documento en la colección 'users'.
 */
private fun saveUserProfileToFirestore(
    userProfile: UserProfile,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit
) {
    val db = Firebase.firestore
    // Referencia al documento: colección 'users' / ID del documento = UID del usuario
    val userDocRef = db.collection("users").document(userProfile.uid)

    // Crear un Map con los datos a guardar (Firestore prefiere Maps)
    val userMap = hashMapOf(
        "correo" to userProfile.correo,
        "fecha_registro" to userProfile.fecha_registro,
        "nombre" to userProfile.nombre
        // Añade aquí más campos si los incluyes en la data class
    )

    userDocRef.set(userMap)
        .addOnSuccessListener {
            Log.d("Firestore", "✅ Documento de usuario creado con ID: ${userProfile.uid}")
            onSuccess()
        }
        .addOnFailureListener { e ->
            Log.e("Firestore", "❌ Error al escribir el documento de usuario: ${e.message}", e)
            onFailure(e)
        }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(navController: NavHostController) {

    val context = LocalContext.current
    val auth = Firebase.auth
    val db = Firebase.firestore // Inicialización de Firestore

    var emailState by remember { mutableStateOf(TextFieldValue("")) }
    var passwordState by remember { mutableStateOf(TextFieldValue("")) }
    var isLoading by remember { mutableStateOf(false) }

    // --- Valores Derivados para Espaciado ---
    val PaddingSmall = AppDimens.CardPadding / 2
    val PaddingMedium = AppDimens.CardPadding // 16.dp
    val PaddingLarge = AppDimens.CardPadding * 1.5f // 24.dp
    val RadiusMedium = AppDimens.CardCornerRadius * 0.66f // Radio para botones

    // ----------------------------------------------------------------------------------
    // 1. ESTRUCTURA PRINCIPAL: Barra Superior (Usando AppColors.Registro) y Fondo
    // ----------------------------------------------------------------------------------
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Crear Cuenta", // Texto del header
                        color = AppColors.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Registro // Fondo de la Barra: REGISTRO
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
                        .padding(AppDimens.CardPadding * 2), // Doble padding dentro de la tarjeta
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        "Registro de Usuario",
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

                    Spacer(modifier = Modifier.height(PaddingMedium)) // 16.dp

                    // Campo de Contraseña
                    OutlinedTextField(
                        value = passwordState,
                        onValueChange = { passwordState = it },
                        label = { Text("Contraseña") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Spacer(modifier = Modifier.height(PaddingMedium * 2)) // 32.dp

                    // ----------------------------------------------------------------------
                    // BOTÓN PRINCIPAL 1: "REGISTRARME" (AppColors.Registro)
                    // ----------------------------------------------------------------------
                    Button(
                        onClick = {
                            val email = emailState.text.trim()
                            val password = passwordState.text.trim()

                            if (email.isEmpty() || password.isEmpty()) {
                                Toast.makeText(context, "❌ Datos incompletos", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            auth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        val user = auth.currentUser

                                        if (user != null) {
                                            // 1. GUARDAR PERFIL EN FIRESTORE
                                            val newUserProfile = UserProfile(
                                                uid = user.uid,
                                                correo = email,
                                                // El nombre por defecto es "Usuario Nuevo"
                                            )

                                            saveUserProfileToFirestore(
                                                userProfile = newUserProfile,
                                                onSuccess = {
                                                    // 2. ENVIAR VERIFICACIÓN DESPUÉS DE GUARDAR EL PERFIL
                                                    user.sendEmailVerification()
                                                    isLoading = false
                                                    Toast.makeText(
                                                        context,
                                                        "✅ Registro exitoso. Verifica tu correo antes de iniciar sesión.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    // 3. NAVEGAR AL LOGIN
                                                    navController.navigate("login") {
                                                        popUpTo("register") { inclusive = true }
                                                    }
                                                },
                                                onFailure = { error ->
                                                    // Manejar el error de Firestore
                                                    isLoading = false
                                                    Toast.makeText(
                                                        context,
                                                        "❌ Error al guardar perfil. Inténtalo de nuevo.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    Log.e("Registro", "Error Firestore: ${error.message}")
                                                    // Nota: El usuario ya está creado en Auth, pero no en Firestore.
                                                }
                                            )

                                        } else {
                                            isLoading = false
                                            Toast.makeText(context, "❌ Error: No se pudo obtener el UID del usuario.", Toast.LENGTH_LONG).show()
                                        }

                                    } else {
                                        isLoading = false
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
                            .height(AppDimens.ButtonHeight), // 50.dp
                        enabled = !isLoading,
                        shape = RoundedCornerShape(RadiusMedium), // Radio consistente
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Registro, // REGISTRO color
                            contentColor = AppColors.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AppColors.White
                            )
                            Spacer(modifier = Modifier.width(PaddingSmall)) // 8.dp
                            Text("Creando...")
                        } else {
                            Text("✅ REGISTRARME", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal))
                        }
                    }

                    Spacer(modifier = Modifier.height(PaddingMedium)) // 16.dp

                    // ----------------------------------------------------------------------
                    // BOTÓN SECUNDARIO: "Ya tengo cuenta" (TextButton, usando AppColors.Login)
                    // ----------------------------------------------------------------------
                    TextButton(
                        onClick = { navController.navigate("login") },
                        modifier = Modifier.fillMaxWidth().height(AppDimens.ButtonHeight * 0.8f)
                    ) {
                        Text(
                            "⬅️ Ya tengo cuenta",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.Login // LOGIN color para navegación
                        )
                    }
                }
            }
        }
    }
}