package com.example.proyectoricarte.presentation.screen.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.example.proyectoricarte.ui.theme.AppTypography
import com.example.proyectoricarte.ui.theme.TuAplicacionTheme
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController) {
    // La variable 'context' fue eliminada ya que no era utilizada (corrigiendo una advertencia).
    val auth = Firebase.auth
    val user = auth.currentUser

    // 1. OBTENER DATOS DEL USUARIO
    val email = user?.email ?: "usuario.anonimo@app.com"

    // Derivar nombre: toma la parte antes de '@', reemplaza '.' con ' ' y capitaliza.
    val displayName = email
        .substringBefore('@')
        .replace('.', ' ')
        .split(' ')
        .joinToString(" ") { it.replaceFirstChar(Char::titlecase) }
        .trim()
        .ifEmpty { "Usuario" } // En caso de que el email sea muy corto o extraño

    // 2. ESTADO PARA LA IMAGEN DE PERFIL
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }

    // 3. LAUNCHER PARA SELECCIONAR IMAGEN (Resuelve 'Unresolved reference: ActivityResultContracts')
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        profileImageUri = uri
    }

    // --- Valores Derivados para Espaciado (Corregidos a minúsculas) ---
    val paddingSmall = AppDimens.CardPadding / 2 // 8.dp
    val paddingMedium = AppDimens.CardPadding // 16.dp

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Configuración",
                        color = AppColors.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Login // Púrpura para Configuración
                )
            )
        },
        modifier = Modifier.fillMaxSize(),
        containerColor = AppColors.Background // Fondo consistente
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AppDimens.ScreenPadding) // 20.dp
        ) {
            Spacer(modifier = Modifier.height(paddingMedium)) // 16.dp

            // --------------------------------------------------------------------------
            // SECCIÓN DE PERFIL (AVATAR Y NOMBRES)
            // --------------------------------------------------------------------------
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = paddingMedium),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // Avatar de Usuario (Clickable para seleccionar imagen)
                Box(
                    modifier = Modifier
                        .size(90.dp) // Tamaño de avatar más grande
                        .clickable { imagePickerLauncher.launch("image/*") } // Abre el selector de imágenes
                        .background(AppColors.Reportes, shape = CircleShape), // Color de placeholder y forma circular
                    contentAlignment = Alignment.Center
                ) {
                    if (profileImageUri != null) {
                        // Muestra la imagen seleccionada con Coil (Resuelve 'Unresolved reference: AsyncImage' / 'coil')
                        AsyncImage(
                            model = profileImageUri,
                            contentDescription = "Foto de perfil del usuario",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        // Placeholder si no hay imagen
                        Text(
                            text = displayName.firstOrNull()?.uppercase()?.toString() ?: "?",
                            color = AppColors.White,
                            fontWeight = FontWeight.Bold,
                            // Se eliminó la llamada redundante a .copy() y se usó directamente 32.sp
                            style = AppTypography.titleLarge.copy(fontSize = 32.sp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(paddingSmall)) // 8.dp

                Text(text = displayName, style = AppTypography.titleLarge, color = AppColors.TextDark)
                Text(text = email, color = AppColors.TextGray, style = AppTypography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(30.dp))

            // --------------------------------------------------------------------------
            // OPCIONES DE CONFIGURACIÓN
            // --------------------------------------------------------------------------
            Text(
                text = "Datos Generales",
                fontWeight = FontWeight.Bold,
                color = AppColors.TextGray,
                modifier = Modifier.padding(bottom = 5.dp)
            )

            // Fila de ID de Dispositivo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.CardLight, RoundedCornerShape(AppDimens.CardCornerRadius))
                    .padding(paddingMedium)
                    .clip(RoundedCornerShape(AppDimens.CardCornerRadius)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "ID de Dispositivo", fontWeight = FontWeight.Bold, color = AppColors.TextDark)
                Text(text = "#4fB3D5E", color = AppColors.TextGray)
            }

            Spacer(modifier = Modifier.height(paddingSmall)) // 8.dp

            // Acerca de la App
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.CardLight, RoundedCornerShape(AppDimens.CardCornerRadius))
                    .padding(paddingMedium)
                    .clip(RoundedCornerShape(AppDimens.CardCornerRadius))
            ) {
                Text(text = "Acerca de la App", style = AppTypography.titleMedium, color = AppColors.TextDark)
                Text(text = "Versión: 1.0.0 (Beta)", color = AppColors.TextGray, style = AppTypography.bodyMedium)
            }

            Spacer(modifier = Modifier.weight(1f))

            // --------------------------------------------------------------------------
            // BOTÓN DE CERRAR SESIÓN (Logout)
            // --------------------------------------------------------------------------
            Button(
                onClick = {
                    auth.signOut()
                    // Navegar a la pantalla de login y limpiar la pila de navegación
                    navController.navigate("login") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimens.ButtonHeight),
                shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Pulso) // Rojo (Pulso) para Cerrar Sesión
            ) {
                Text("Cerrar Sesión")
            }
            Spacer(modifier = Modifier.height(AppDimens.ScreenPadding))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsPreview() {
    TuAplicacionTheme {
        SettingsScreen(navController = rememberNavController())
    }
}