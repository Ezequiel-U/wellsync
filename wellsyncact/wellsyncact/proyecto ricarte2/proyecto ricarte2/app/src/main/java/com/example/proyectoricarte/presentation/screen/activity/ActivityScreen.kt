package com.example.proyectoricarte.presentation.screen.activity

import android.util.Log
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
// Importaciones de AppScreenTemplate ya no necesarias
import com.example.proyectoricarte.presentation.component.DataCard // DataCard se asume disponible por import
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.example.proyectoricarte.ui.theme.AppTypography
import com.example.proyectoricarte.ui.theme.TuAplicacionTheme
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// =================================================================
// 1. DATA CLASSES
// =================================================================

data class Actividad(
    val id: String = "",
    val usuario_id: String = "",
    val tipo_actividad: String = "",
    val duracion_minutos: Int = 0,
    val distancia_km: Double = 0.0,
    val calorias_quemadas: Int = 0,
    val fecha_actividad: Date = Date(),
    val creado_en: Date = Date()
)

data class EstadisticasActividad(
    val actividadesTotales: Int = 0,
    val minutosTotales: Int = 0,
    val caloriasTotales: Int = 0,
    val distanciaTotal: Int = 0,
    val minutosHoy: Int = 0,
    val caloriasHoy: Int = 0,
    val actividadHoy: String = ""
)

// =================================================================
// 2. FUNCIONES AUXILIARES (INICIAL DE USUARIO INCLUIDA)
// =================================================================

/**
 * Obtiene la inicial del usuario.
 * Prioriza el displayName, si no, usa el email.
 * Maneja la Ñ correctamente.
 */
fun getUserInitial(auth: com.google.firebase.auth.FirebaseAuth): String {
    val user = auth.currentUser
    // Intenta usar displayName, si no, usa la parte inicial del email
    val name = user?.displayName ?: user?.email?.split("@")?.firstOrNull() ?: "U"

    // Devolvemos la primera letra en mayúscula.
    // Kotlin maneja correctamente la Ñ al usar uppercaseChar()
    return if (name.isNotEmpty()) {
        name.first().uppercaseChar().toString()
    } else {
        "U"
    }
}

// Función para cargar actividades SOLAMENTE del usuario autenticado de la RUTA SEGURA
private fun cargarActividades(
    db: FirebaseFirestore,
    userId: String, // Recibimos el ID real del usuario
    onResult: (List<Actividad>, String?) -> Unit
) {
    // CAMBIO CLAVE: Utilizamos la ruta segura /users/{userId}/activity_sessions
    val activityCollectionRef = db.collection("users").document(userId).collection("activity_sessions")

    Log.d("ActivityScreen", "🔍 Buscando actividades en ruta segura: users/$userId/activity_sessions")

    activityCollectionRef
        .get()
        .addOnSuccessListener { querySnapshot ->
            Log.d("ActivityScreen", "✅ Encontrados ${querySnapshot.documents.size} documentos para usuario '$userId'")

            val actividades = mutableListOf<Actividad>()
            for (document in querySnapshot) {
                try {
                    val fechaActividadTimestamp = document.getTimestamp("fecha_actividad")
                    val creadoEnTimestamp = document.getTimestamp("creado_en")

                    val actividad = Actividad(
                        id = document.id,
                        usuario_id = document.getString("usuario_id") ?: userId,
                        tipo_actividad = document.getString("tipo_actividad") ?: "desconocido",
                        duracion_minutos = document.getLong("duracion_minutos")?.toInt() ?: 0,
                        distancia_km = document.getDouble("distancia_km") ?: 0.0,
                        calorias_quemadas = document.getLong("calorias_quemadas")?.toInt() ?: 0,
                        fecha_actividad = fechaActividadTimestamp?.toDate() ?: Date(),
                        creado_en = creadoEnTimestamp?.toDate() ?: Date()
                    )
                    actividades.add(actividad)
                } catch (e: Exception) {
                    Log.e("ActivityScreen", "❌ Error procesando documento ${document.id}: ${e.message}", e)
                }
            }

            actividades.sortByDescending { it.fecha_actividad }
            onResult(actividades, null)
        }
        .addOnFailureListener { exception ->
            // El error de Permiso Denegado (PERMISSION_DENIED) ocurre aquí si las reglas no son correctas
            Log.e("ActivityScreen", "❌ Error Firestore: Acceso denegado o ruta incorrecta: ${exception.message}", exception)
            onResult(emptyList(), "Error al cargar (Permiso denegado/Ruta: users/$userId/activity_sessions)")
        }
}

// Función para calcular estadísticas
private fun calcularEstadisticas(actividades: List<Actividad>): EstadisticasActividad {
    val hoy = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    val actividadesHoy = actividades.filter {
        val actividadFecha = Calendar.getInstance().apply { time = it.fecha_actividad }
        val hoyCalendar = Calendar.getInstance().apply { time = hoy }
        actividadFecha.get(Calendar.YEAR) == hoyCalendar.get(Calendar.YEAR) &&
                actividadFecha.get(Calendar.MONTH) == hoyCalendar.get(Calendar.MONTH) &&
                actividadFecha.get(Calendar.DAY_OF_MONTH) == hoyCalendar.get(Calendar.DAY_OF_MONTH)
    }

    // Usar el tipo de actividad de la actividad más reciente de hoy
    val actividadHoy = actividadesHoy.maxByOrNull { it.fecha_actividad }?.tipo_actividad ?: ""

    return EstadisticasActividad(
        actividadesTotales = actividades.size,
        minutosTotales = actividades.sumOf { it.duracion_minutos },
        caloriasTotales = actividades.sumOf { it.calorias_quemadas },
        distanciaTotal = actividades.sumOf { it.distancia_km }.roundToInt(),
        minutosHoy = actividadesHoy.sumOf { it.duracion_minutos },
        caloriasHoy = actividadesHoy.sumOf { it.calorias_quemadas },
        actividadHoy = actividadHoy
    )
}

// Función para formatear fecha para mostrar
private fun formatFecha(fecha: Date): String {
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return formatter.format(fecha)
}

// =================================================================
// 3. COMPOSABLE PRINCIPAL
// =================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(navController: NavController) {
    val context = LocalContext.current
    val db = Firebase.firestore
    val auth = Firebase.auth
    // CRÍTICO: Obtener el UID real del usuario autenticado
    val userId = auth.currentUser?.uid

    // Estado para la inicial del usuario
    var userInitial by remember { mutableStateOf(getUserInitial(auth)) }

    // Escuchar cambios de autenticación para actualizar la inicial
    LaunchedEffect(auth) {
        auth.addAuthStateListener { firebaseAuth ->
            userInitial = getUserInitial(firebaseAuth)
        }
    }

    // Si no hay usuario autenticado, no podemos cargar datos privados
    if (userId == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Error: Usuario no autenticado.", color = Color.Red, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Inicia sesión para ver tu actividad.")
        }
        return
    }

    // Estados para los datos
    var actividades by remember { mutableStateOf<List<Actividad>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Etiqueta para el usuario
    val displayUserId = userId.substring(0, 8) // Mostrar solo los primeros 8 caracteres

    // Cargar datos al iniciar - FILTRANDO POR EL UID REAL Y RUTA SEGURA
    LaunchedEffect(userId) {
        Log.d("ActivityScreen", "🔍 Cargando actividades para usuario: $userId")
        cargarActividades(db, userId) { actividadesCargadas, error ->
            Log.d("ActivityScreen", "🎯 Resultado carga: ${actividadesCargadas.size} actividades, error: $error")
            actividades = actividadesCargadas
            isLoading = false
            errorMessage = error
            if (error != null) {
                // Notificación de error si falla la carga (probablemente por las reglas)
                Toast.makeText(context, "Error al cargar datos. Verifica las reglas de Firestore.", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Calcular estadísticas
    val estadisticas = calcularEstadisticas(actividades)
    // Meta: 30 min diarios, 1.0f si se alcanza o supera.
    val progresoMeta = (estadisticas.minutosHoy / 30f).coerceIn(0f, 1f)

    // REEMPLAZO DE AppScreenTemplate POR SCAFFOLD CON TOPAPPBAR PERSONALIZADO
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Mi Actividad",
                        color = AppColors.White,
                        fontWeight = FontWeight.Bold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Actividad // Usamos el color de actividad para la barra
                ),
                actions = {
                    // Avatar de Perfil con Inicial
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
                                // Muestra la inicial en mayúscula (maneja la Ñ)
                                text = userInitial,
                                color = AppColors.Actividad, // Color del texto dentro del avatar
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp)) // Espacio al final de la barra
                }
            )
        },
        containerColor = AppColors.Background
    ) { padding ->
        if (isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = AppColors.Actividad, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Cargando actividades...", color = AppColors.TextDark)
            }
        } else if (errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("❌ Error de carga: $errorMessage", color = Color.Red)
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        // Reintentar con el UID real y la ruta segura
                        cargarActividades(db, userId) { actividadesCargadas, error ->
                            actividades = actividadesCargadas
                            isLoading = false
                            errorMessage = error
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Actividad)
                ) {
                    Text("Reintentar")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = AppDimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(AppDimens.CardPadding)
            ) {
                item {
                    Spacer(modifier = Modifier.height(AppDimens.CardPadding / 2))
                }

                // TARJETA DE ACTIVIDAD ACTUAL
                item {
                    DataCard(
                        cardColor = AppColors.Actividad,
                        onCardClick = { /* No hay acción de clic */ }
                    ) {
                        Text(
                            text = "Actividad del Día",
                            style = AppTypography.labelMedium,
                            color = AppColors.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = if (estadisticas.actividadHoy.isNotEmpty()) {
                                // Mostrar el tipo de actividad si existe
                                "${estadisticas.actividadHoy.replaceFirstChar { it.uppercase() }} (${estadisticas.minutosHoy} mins)"
                            } else {
                                "Sin actividad hoy"
                            },
                            style = AppTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.White
                        )
                        Text(
                            text = "${estadisticas.caloriasHoy} calorías quemadas",
                            style = AppTypography.bodySmall,
                            color = AppColors.White.copy(alpha = 0.9f)
                        )
                    }
                }

                // TARJETA DE PROGRESO DIARIO
                item {
                    DataCard(
                        cardColor = AppColors.CardLight,
                        onCardClick = { /* No hay acción de clic */ }
                    ) {
                        Text(
                            text = "Progreso Diario (Meta: 30 mins)",
                            style = AppTypography.titleMedium,
                            color = AppColors.TextDark,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(AppDimens.CardPadding))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = progresoMeta,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp),
                                color = AppColors.Actividad,
                                trackColor = AppColors.Background,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${estadisticas.minutosHoy} mins",
                                color = AppColors.Actividad,
                                style = AppTypography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(progresoMeta * 100).roundToInt()}% completado",
                            style = AppTypography.bodySmall,
                            color = AppColors.TextDark.copy(alpha = 0.7f)
                        )
                    }
                }

                // TARJETA DE ESTADÍSTICAS SEMANALES
                item {
                    DataCard(
                        cardColor = AppColors.Reportes,
                        onCardClick = { navController.navigate("reports") }
                    ) {
                        Text(
                            text = "Resumen Semanal",
                            style = AppTypography.labelMedium,
                            color = AppColors.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${estadisticas.actividadesTotales} actividades",
                            style = AppTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${estadisticas.minutosTotales}",
                                    style = AppTypography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.White
                                )
                                Text(
                                    text = "minutos",
                                    style = AppTypography.bodySmall,
                                    color = AppColors.White.copy(alpha = 0.8f)
                                )
                            }
                            Column {
                                Text(
                                    text = "${estadisticas.caloriasTotales}",
                                    style = AppTypography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.White
                                )
                                Text(
                                    text = "calorías",
                                    style = AppTypography.bodySmall,
                                    color = AppColors.White.copy(alpha = 0.8f)
                                )
                            }
                            Column {
                                Text(
                                    text = "${estadisticas.distanciaTotal}",
                                    style = AppTypography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.White
                                )
                                Text(
                                    text = "km",
                                    style = AppTypography.bodySmall,
                                    color = AppColors.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // LISTA DE ACTIVIDADES RECIENTES
                item {
                    Text(
                        text = "Actividades Recientes",
                        style = AppTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextDark,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                if (actividades.isEmpty()) {
                    item {
                        DataCard(
                            cardColor = AppColors.CardLight,
                            onCardClick = { /* No hay acción de clic */ }
                        ) {
                            Text(
                                text = "📝 Aún no tienes actividades registradas",
                                style = AppTypography.bodyMedium,
                                color = AppColors.TextDark.copy(alpha = 0.7f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(actividades.take(5)) { actividad ->
                        DataCard(
                            cardColor = AppColors.CardLight,
                            onCardClick = { /* No hay acción de clic */ }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = actividad.tipo_actividad.replaceFirstChar { it.uppercase() },
                                        style = AppTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextDark
                                    )
                                    Text(
                                        text = "${actividad.duracion_minutos} min • ${actividad.distancia_km} km",
                                        style = AppTypography.bodySmall,
                                        color = AppColors.TextDark.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = formatFecha(actividad.fecha_actividad),
                                        style = AppTypography.bodySmall,
                                        color = AppColors.TextDark.copy(alpha = 0.5f)
                                    )
                                }
                                Text(
                                    text = "${actividad.calorias_quemadas} cal",
                                    style = AppTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.Actividad
                                )
                            }
                        }
                    }
                }

                // Mensaje de depuración mostrando el UID para confirmar el filtro
                item {
                    DataCard(
                        cardColor = AppColors.CardLight.copy(alpha = 0.5f),
                        onCardClick = { /* No hay acción de clic */ }
                    ) {
                        Text(
                            text = "Mostrando actividades para UID: $displayUserId...",
                            style = AppTypography.bodySmall,
                            color = AppColors.TextDark.copy(alpha = 0.5f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ActivityPreview() {
    TuAplicacionTheme {
        ActivityScreen(navController = rememberNavController())
    }
}