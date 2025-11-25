package com.example.proyectoricarte.presentation.screen.reports

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.proyectoricarte.presentation.component.AppScreenTemplate
import com.example.proyectoricarte.presentation.component.DataCard
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.example.proyectoricarte.ui.theme.AppTypography
import com.example.proyectoricarte.ui.theme.TuAplicacionTheme
// IMPORTACIONES NECESARIAS DE FIREBASE
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.concurrent.TimeUnit

// ----------------------------------------------------
// 1. ESTRUCTURAS DE DATOS
// ----------------------------------------------------

// Representa un registro de sueño tal como se guarda en Firestore
data class SleepSession(
    val tiempo: Long = 0, // Duración en milisegundos
    val inicio: String = "",
    val calidad: String = "",
    val timestamp: Long = 0 // Usado para ordenar
)

// Representa los datos calculados para el reporte
data class SleepReport(
    val totalSessions: Int = 0,
    val avgDurationSeconds: Long = 0,
    val avgQuality: String = "N/A",
    val longestSleepSeconds: Long = 0,
)

// ----------------------------------------------------
// 2. LÓGICA DE ANÁLISIS Y CÁLCULO
// ----------------------------------------------------

/**
 * Convierte segundos a formato H:MM:SS.
 */
fun formatSecondsToTime(seconds: Long): String {
    val hours = TimeUnit.SECONDS.toHours(seconds)
    val minutes = TimeUnit.SECONDS.toMinutes(seconds) - TimeUnit.HOURS.toMinutes(hours)
    val remainingSeconds = seconds - TimeUnit.HOURS.toSeconds(hours) - TimeUnit.MINUTES.toSeconds(minutes)
    return String.format("%d:%02d:%02d", hours, minutes, remainingSeconds)
}


// ----------------------------------------------------
// 3. PANTALLA DE REPORTES
// ----------------------------------------------------

@Composable
fun ReportsScreen(navController: NavController) {
    // Inicializar Firebase
    val auth = Firebase.auth
    val db = Firebase.firestore
    val userId = auth.currentUser?.uid

    // Estados para datos del usuario
    var userName by remember { mutableStateOf<String?>(null) }
    var isLoadingUser by remember { mutableStateOf(true) }

    // Estados para datos de sueño
    var sleepSessions by remember { mutableStateOf<List<SleepSession>>(emptyList()) }
    var sleepReport by remember { mutableStateOf(SleepReport()) }
    var isLoadingSleep by remember { mutableStateOf(true) }


    // 1. Función para obtener el nombre del usuario desde Firestore
    LaunchedEffect(userId) {
        if (userId != null) {
            val userDocRef = db.collection("users").document(userId)
            userDocRef.get()
                .addOnSuccessListener { document ->
                    val name = document.getString("nombre")?.split(" ")?.firstOrNull() ?: "Atleta"
                    userName = name
                    isLoadingUser = false
                }
                .addOnFailureListener { e ->
                    userName = "Error al cargar datos"
                    isLoadingUser = false
                    Log.e("ReportsScreen", "Error al cargar el perfil: ${e.message}")
                }
        } else {
            userName = "Inicia Sesión"
            isLoadingUser = false
        }
    }

    // 2. Función para escuchar y obtener los datos de sueño en tiempo real
    DisposableEffect(userId) {
        var listener: ListenerRegistration? = null

        if (userId != null) {
            val sleepCollectionRef = db
                .collection("users").document(userId)
                .collection("sleep_sessions")
                .orderBy("timestamp", Query.Direction.DESCENDING)

            // addSnapshotListener escucha los cambios en tiempo real
            listener = sleepCollectionRef.addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("ReportsScreen", "Error al escuchar las sesiones de sueño: ", e)
                    isLoadingSleep = false
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val sessions = snapshot.documents.mapNotNull { document ->
                        try {
                            document.toObject(SleepSession::class.java)
                        } catch (e: Exception) {
                            Log.e("ReportsScreen", "Error al parsear documento de sueño: ${e.message}", e)
                            null
                        }
                    }
                    sleepSessions = sessions

                    // 3. Calcular el Reporte Detallado
                    if (sessions.isNotEmpty()) {
                        val totalSessions = sessions.size
                        val totalDuration = sessions.sumOf { it.tiempo }
                        val avgDuration = if (totalSessions > 0) totalDuration / totalSessions / 1000 else 0L

                        val longestDuration = sessions.maxOfOrNull { it.tiempo } ?: 0L

                        val goodQualityCount = sessions.count { it.calidad == "Buena" }
                        // Define la calidad general en base al porcentaje de sesiones buenas
                        val qualityText = if (goodQualityCount.toDouble() / totalSessions > 0.6) "Alta" else "Media"

                        sleepReport = SleepReport(
                            totalSessions = totalSessions,
                            avgDurationSeconds = avgDuration,
                            avgQuality = qualityText,
                            longestSleepSeconds = longestDuration / 1000,
                        )
                    } else {
                        sleepReport = SleepReport()
                    }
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


    AppScreenTemplate(
        navController = navController,
        title = "Reportes"
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AppDimens.ScreenPadding)
                .verticalScroll(rememberScrollState()), // Permite el scroll
            verticalArrangement = Arrangement.spacedBy(AppDimens.CardPadding)
        ) {
            Spacer(modifier = Modifier.height(AppDimens.CardPadding / 2))

            // Tarjeta de Análisis Detallado (Muestra el resumen de sueño/actividad)
            DataCard(
                cardColor = AppColors.Reportes,
                onCardClick = null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.ListAlt,
                        contentDescription = "Reporte General",
                        modifier = Modifier.size(32.dp),
                        tint = AppColors.White
                    )
                    Spacer(modifier = Modifier.width(AppDimens.CardPadding))
                    Column {
                        Text(
                            text = "Reporte Detallado de Sueño",
                            style = AppTypography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Métricas Clave de tu Descanso",
                            style = AppTypography.bodySmall,
                            color = AppColors.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AppDimens.CardPadding))

                // Indicador de carga
                if (isLoadingSleep || isLoadingUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AppColors.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cargando datos...", color = AppColors.White)
                    }
                } else if (sleepReport.totalSessions == 0) {
                    // Mensaje si no hay datos
                    Text(
                        text = "No se encontraron registros de sueño para ${userName ?: "el usuario"}. ¡Comienza a registrar una sesión!",
                        style = AppTypography.bodyMedium,
                        color = AppColors.White
                    )
                } else {
                    // Mostrar Reporte Detallado de Sueño
                    ReportDetailRow(
                        label = "Sesiones Registradas",
                        value = "${sleepReport.totalSessions} Sesiones"
                    )
                    ReportDetailRow(
                        label = "Duración Promedio",
                        value = formatSecondsToTime(sleepReport.avgDurationSeconds)
                    )
                    ReportDetailRow(
                        label = "Mejor Sueño",
                        value = formatSecondsToTime(sleepReport.longestSleepSeconds)
                    )
                    ReportDetailRow(
                        label = "Calidad General",
                        value = sleepReport.avgQuality
                    )

                    // Fila simulada para actividad (si se requiere)
                    ReportDetailRow(
                        label = "Actividad (Simulado)",
                        value = "3 Entrenamientos"
                    )
                }
            }


            // Tarjeta de Distribución Semanal (Gráfico)
            DataCard(
                cardColor = AppColors.CardLight,
                onCardClick = null
            ) {
                Text(
                    text = "Distribución Semanal (Sueño)",
                    style = AppTypography.titleMedium,
                    color = AppColors.TextDark,
                    modifier = Modifier.padding(bottom = AppDimens.CardPadding)
                )
                SimulatedBarChartCanvas(AppColors.Reportes)
                // Etiquetas de Días
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    listOf("L", "M", "M", "J", "V", "S", "D").forEach { day ->
                        Text(day, style = AppTypography.bodySmall, color = AppColors.TextGray)
                    }
                }
            }


            // Tarjeta de Progreso del Mes (Muestra nombre de usuario)
            DataCard(
                cardColor = AppColors.CardLight,
                onCardClick = null
            ) {
                Text(
                    text = "Estado del Perfil",
                    style = AppTypography.titleMedium,
                    color = AppColors.TextDark,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(AppDimens.CardPadding / 2))

                if (isLoadingUser) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.Reportes)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cargando perfil...", style = AppTypography.bodyMedium, color = AppColors.TextGray)
                    }
                } else {
                    val welcomeMessage = when (userName) {
                        "Inicia Sesión" -> "Inicia sesión para ver tu progreso personalizado."
                        "Error al cargar datos" -> "Hubo un error al cargar tu perfil. Inténtalo más tarde."
                        else -> "¡Bienvenido de nuevo, $userName! Tienes ${sleepReport.totalSessions} registros de sueño."
                    }

                    Text(
                        text = welcomeMessage,
                        style = AppTypography.bodyMedium,
                        color = AppColors.TextGray
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppDimens.CardPadding))
        }
    }
}

// Componente auxiliar para mostrar una fila de detalle
@Composable
fun ReportDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = AppTypography.bodyMedium,
            color = AppColors.White.copy(alpha = 0.8f)
        )
        Text(
            text = value,
            style = AppTypography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.White
        )
    }
}


// Componente para el gráfico de barras simulado
@Composable
fun SimulatedBarChartCanvas(barColor: Color) {
    Canvas(modifier = Modifier
        .fillMaxWidth()
        .height(150.dp)
        .padding(top = 8.dp)) {
        val width = size.width
        val height = size.height

        val data = listOf(0.7f, 0.5f, 0.9f, 0.4f, 0.6f, 0.8f, 0.55f)
        val barCount = data.size.toFloat()
        val totalWidthPerBar = width / barCount
        val barWidth = totalWidthPerBar * 0.7f
        val spacing = totalWidthPerBar * 0.3f


        data.forEachIndexed { index, value ->
            val xOffset = totalWidthPerBar * index + (spacing / 2)
            val barHeight = height * value

            drawRect(
                color = barColor,
                topLeft = Offset(xOffset, height - barHeight),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
            )
        }

        drawLine(
            color = AppColors.TextGray.copy(alpha = 0.5f),
            start = Offset(0f, height),
            end = Offset(width, height),
            strokeWidth = 2f
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReportsPreview() {
    TuAplicacionTheme {
        ReportsScreen(navController = rememberNavController())
    }
}