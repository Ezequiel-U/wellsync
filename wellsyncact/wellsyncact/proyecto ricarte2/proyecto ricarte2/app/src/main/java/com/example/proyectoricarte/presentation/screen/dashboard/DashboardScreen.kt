package com.example.proyectoricarte.presentation.screen.dashboard

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.proyectoricarte.presentation.component.DataCard // Reutilizamos DataCard
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.example.proyectoricarte.ui.theme.AppTypography
import com.example.proyectoricarte.ui.theme.TuAplicacionTheme
// IMPORTACIONES DE FIREBASE
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.concurrent.TimeUnit

// ----------------------------------------------------
// 1. ESTRUCTURAS DE DATOS Y UTILIDADES
// ----------------------------------------------------

// Data class para mapear documentos de Firestore (similar a ReportsScreen)
data class SleepSession(
    val tiempo: Long = 0, // Duración en milisegundos
    val inicio: String = "",
    val calidad: String = "",
    val timestamp: Long = 0
)

/**
 * Convierte milisegundos a un formato acumulado (días y horas).
 * Ej: 120,000,000 ms -> 1d 9h
 */
fun formatMillisToTotalAccumulatedTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val days = TimeUnit.SECONDS.toDays(totalSeconds)
    val hours = TimeUnit.SECONDS.toHours(totalSeconds) - TimeUnit.DAYS.toHours(days)
    val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) - TimeUnit.DAYS.toMinutes(days) - TimeUnit.HOURS.toMinutes(hours)

    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}

/**
 * Convierte milisegundos a un formato de duración corto (horas y minutos).
 * Ej: 27,000,000 ms -> 7h 30m
 */
fun formatMillisToShortTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = TimeUnit.SECONDS.toHours(totalSeconds)
    val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) - TimeUnit.HOURS.toMinutes(hours)
    return String.format("%dh %02dm", hours, minutes)
}

/**
 * Obtiene la inicial del usuario.
 * Prioriza el displayName, si no, usa el email.
 */
fun getUserInitial(auth: com.google.firebase.auth.FirebaseAuth): String {
    val user = auth.currentUser
    val name = user?.displayName ?: user?.email?.split("@")?.firstOrNull() ?: "U"

    // Devolvemos la primera letra en mayúscula.
    // Kotlin maneja correctamente la Ñ al usar uppercase()
    return if (name.isNotEmpty()) {
        name.first().uppercaseChar().toString()
    } else {
        "U"
    }
}


// ----------------------------------------------------
// 2. PANTALLA PRINCIPAL (DASHBOARD)
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(navController: NavController) {
    // Inicializar Firebase
    val auth = Firebase.auth
    val db = Firebase.firestore
    val userId = auth.currentUser?.uid

    // Estado para la inicial del usuario
    var userInitial by remember { mutableStateOf(getUserInitial(auth)) }

    // Escuchar cambios de autenticación para actualizar la inicial
    LaunchedEffect(auth) {
        auth.addAuthStateListener { firebaseAuth ->
            userInitial = getUserInitial(firebaseAuth)
        }
    }

    // Estados para los datos de sueño
    var totalSleepMillis by remember { mutableStateOf(0L) }
    var lastSleepDuration by remember { mutableStateOf<Long?>(null) }
    var isLoadingSleep by remember { mutableStateOf(true) }


    // Escucha en tiempo real de los datos de sueño
    DisposableEffect(userId) {
        var listener: ListenerRegistration? = null

        if (userId != null) {
            val sleepCollectionRef = db
                .collection("users").document(userId)
                .collection("sleep_sessions")
                .orderBy("timestamp", Query.Direction.DESCENDING)

            listener = sleepCollectionRef.addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e("DashboardScreen", "Error al escuchar sesiones de sueño: ", e)
                    isLoadingSleep = false
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val sessions = snapshot.documents.mapNotNull { document ->
                        try {
                            document.toObject(SleepSession::class.java)
                        } catch (ex: Exception) {
                            Log.e("DashboardScreen", "Error al parsear documento: ${ex.message}")
                            null
                        }
                    }

                    // 1. Calcular la suma total
                    totalSleepMillis = sessions.sumOf { it.tiempo }

                    // 2. Obtener la duración de la ÚLTIMA sesión
                    lastSleepDuration = sessions.firstOrNull()?.tiempo

                    isLoadingSleep = false
                }
            }
        } else {
            isLoadingSleep = false
        }

        // Limpiar el listener cuando el componente se destruye
        onDispose {
            listener?.remove()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Vista General",
                        color = AppColors.White,
                        fontWeight = FontWeight.Bold,
                        // Alineación del título a la izquierda (por defecto en TopAppBar)
                        // A diferencia de SettingsScreen, aquí el título va a la izquierda
                    )
                },
                actions = {
                    // Avatar de Perfil con Inicial (APARTADO DE ARROBA)
                    Card(
                        shape = CircleShape,
                        colors = CardDefaults.cardColors(containerColor = AppColors.Login), // Color de fondo del avatar
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable {
                                // Navegar a la pantalla de Configuración/Perfil
                                navController.navigate("settings")
                            }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(AppColors.White.copy(alpha = 0.8f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                // Muestra la inicial en mayúscula
                                text = userInitial,
                                color = AppColors.Login,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Primary // Color principal de la App Bar
                )
            )
        },
        containerColor = AppColors.Background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = AppDimens.ScreenPadding),
            contentPadding = PaddingValues(top = AppDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimens.CardPadding)
        ) {
            item {
                Text(
                    text = "Resumen de Salud Hoy",
                    style = AppTypography.headlineSmall,
                    color = AppColors.TextDark,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = AppDimens.CardPadding / 2)
                )
            }

            // Pulso/Ritmo Card - Diseño con progreso circular (Simulado)
            item {
                EnhancedDataSummaryCard(
                    title = "Ritmo Cardíaco (Pulso)",
                    mainValue = "75",
                    unit = "lpm",
                    description = "Pulso en reposo. Estable. Última medida hace 5 minutos.",
                    progress = 0.75f,
                    actionText = "Medir Pulso",
                    cardColor = AppColors.Pulso,
                    icon = Icons.Filled.Favorite,
                    targetRoute = "heartrate",
                    navController = navController
                )
            }

            // Descanso/Sueño Card (ACTUALIZADO CON DATOS REALES DE FIREBASE)
            item {
                val lastSleepText = lastSleepDuration?.let { formatMillisToShortTime(it) } ?: "N/A"
                val totalSleepText = formatMillisToTotalAccumulatedTime(totalSleepMillis)
                val descriptionText = when {
                    isLoadingSleep -> "Cargando registros..."
                    lastSleepDuration != null -> "Última sesión: ${lastSleepText}. Acumulado total: $totalSleepText."
                    else -> "No hay registros. Acumulado total: 0h."
                }

                EnhancedDataSummaryCard(
                    title = "Descanso Registrado",
                    mainValue = if (isLoadingSleep) "..." else lastSleepText,
                    unit = if (isLoadingSleep) "Cargando" else "Última Sesión",
                    description = descriptionText,
                    progress = 0f,
                    actionText = "Iniciar Sueño",
                    cardColor = AppColors.Sueno,
                    icon = Icons.Filled.SelfImprovement,
                    targetRoute = "sleep",
                    navController = navController
                )
            }

            // Actividad Card - Diseño con progreso circular (Simulado)
            item {
                EnhancedDataSummaryCard(
                    title = "Actividad (Pasos)",
                    mainValue = "4,500",
                    unit = "Pasos",
                    description = "Progreso hacia tu objetivo diario de 8,000 pasos.",
                    progress = 4500f / 8000f,
                    actionText = "Ver Detalle",
                    cardColor = AppColors.Actividad,
                    icon = Icons.Filled.DirectionsRun,
                    targetRoute = "activity",
                    navController = navController
                )
            }

            // Reportes ML Card - Tarjeta informativa y de navegación
            item {
                EnhancedDataSummaryCard(
                    title = "Reportes y Análisis",
                    mainValue = "Análisis",
                    unit = "Reciente",
                    description = "Verifica tendencias, historial y análisis de rendimiento.",
                    progress = 1f,
                    actionText = "Ver Reportes",
                    cardColor = AppColors.Reportes,
                    icon = Icons.Filled.Assessment,
                    targetRoute = "reports",
                    navController = navController
                )
            }

            // Bienestar Card - Tarjeta informativa (Simulado)
            item {
                EnhancedDataSummaryCard(
                    title = "Estado de Ánimo",
                    mainValue = "Bajo",
                    unit = "Estrés",
                    description = "Tu nivel de estrés se mantiene bajo hoy. ¡Sigue así!",
                    progress = 1f,
                    actionText = "Registrar Ánimo",
                    cardColor = AppColors.Primary,
                    icon = Icons.Filled.Spa,
                    targetRoute = "reports",
                    navController = navController
                )
            }


            item {
                Spacer(modifier = Modifier.height(AppDimens.CardPadding * 2))
            }
        }
    }
}

/**
 * Componente mejorado y más interactivo para el resumen de datos. (Sin cambios en este componente)
 */
@Composable
fun EnhancedDataSummaryCard(
    title: String,
    mainValue: String,
    unit: String,
    description: String,
    progress: Float,
    actionText: String,
    cardColor: Color,
    icon: ImageVector,
    targetRoute: String,
    navController: NavController
) {
    DataCard(
        cardColor = cardColor,
        onCardClick = { navController.navigate(targetRoute) },
        modifier = Modifier.heightIn(min = 140.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // 1. Cabecera (Ícono y Título)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    shape = CircleShape,
                    colors = CardDefaults.cardColors(containerColor = AppColors.White.copy(alpha = 0.2f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = AppColors.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(AppDimens.CardPadding / 2))
                Text(
                    text = title,
                    style = AppTypography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.White
                )
            }

            Spacer(modifier = Modifier.height(AppDimens.CardPadding))

            // 2. Valor Principal (Horizontal para más impacto)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Indicador de valor (ej: 75 lpm)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = mainValue,
                        style = AppTypography.headlineLarge.copy(fontSize = 40.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = AppTypography.bodyLarge,
                        color = AppColors.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Indicador de progreso circular
                if (progress > 0f) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp)) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(50.dp),
                            color = AppColors.White,
                            trackColor = AppColors.White.copy(alpha = 0.3f),
                            strokeWidth = 4.dp,
                            strokeCap = StrokeCap.Round
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowRight,
                            contentDescription = "Ir a $title",
                            tint = AppColors.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    // Si no hay progreso (como en el sueño), solo muestra el icono de navegación
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowRight,
                        contentDescription = "Ir a $title",
                        tint = AppColors.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppDimens.CardPadding))

            // 3. Descripción y Botón de Acción
            Text(
                text = description,
                style = AppTypography.bodySmall,
                color = AppColors.White.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(AppDimens.CardPadding / 2))

            Button(
                onClick = { navController.navigate(targetRoute) },
                shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.White.copy(alpha = 0.2f)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Text(
                    text = actionText,
                    style = AppTypography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.White
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardPreview() {
    TuAplicacionTheme {
        DashboardScreen(navController = rememberNavController())
    }
}