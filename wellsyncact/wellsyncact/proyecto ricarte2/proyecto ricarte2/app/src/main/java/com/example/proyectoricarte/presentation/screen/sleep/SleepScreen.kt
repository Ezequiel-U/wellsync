package com.example.proyectoricarte.presentation.screen.sleep

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.proyectoricarte.presentation.component.AppScreenTemplate
import com.example.proyectoricarte.presentation.component.DataCard
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.example.proyectoricarte.ui.theme.AppTypography
import com.example.proyectoricarte.ui.theme.TuAplicacionTheme
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// Constante: 8 horas en segundos (28800 segundos) - Mínimo recomendado
private const val MIN_SLEEP_SECONDS = 28800L
private const val TAG = "SleepScreen" // Etiqueta para los logs

// --- MODELO DE DATOS ---
data class SleepSession(
    val id: String = "",
    val tiempo: Long = 0L,        // Duración en segundos
    val inicio: String = "",      // Fecha/Hora formateada
    val calidad: String = "",     // "Mala" o "Buena"
    val timestamp: Long = 0L,     // Para ordenar
)

// --- UTILIDADES DE FORMATO ---

/** Formatea los segundos a formato HH:mm:ss. */
private fun formatTime(seconds: Long): String {
    val hours = TimeUnit.SECONDS.toHours(seconds)
    val minutes = TimeUnit.SECONDS.toMinutes(seconds) % 60
    val secs = seconds % 60
    return String.format("%02d:%02d:%02d", hours, minutes, secs)
}

/** Formateador para guardar la fecha y hora de inicio de la sesión en la BD como String. */
private val dbDateFormatter = SimpleDateFormat("dd 'de' MMMM 'de' yyyy, h:mm:ss a", Locale("es", "ES"))

// --- FIREBASE HELPERS ---

/** Obtiene la instancia de Firestore usando remember. */
@Composable
private fun rememberFirebaseDb(): FirebaseFirestore = remember { Firebase.firestore }

/** * Obtiene la referencia de la colección de sesiones de sueño del USUARIO ACTUAL.
 * RUTA SEGURA: users/{userId}/sleep_sessions
 */
private fun getSleepCollectionRef(db: FirebaseFirestore, userId: String) =
    db.collection("users").document(userId).collection("sleep_sessions")

/** Función simplificada para obtener el ID de usuario. */
private fun getCurrentUserId(): String? {
    val userId = Firebase.auth.currentUser?.uid
    // Añadimos un log para ver si la autenticación es exitosa
    Log.d(TAG, "ID de Usuario Actual (UID): $userId")
    return userId
}


/** Función para configurar el listener de datos para el historial. */
private fun setupSleepHistoryListener(
    db: FirebaseFirestore,
    userId: String,
    context: android.content.Context,
    setHistory: (List<SleepSession>) -> Unit,
    setLoading: (Boolean) -> Unit
): ListenerRegistration {
    // Usamos la ruta segura del usuario
    val ref = getSleepCollectionRef(db, userId)

    // Escucha en tiempo real de los datos, ordenados por timestamp
    return ref.orderBy("timestamp", Query.Direction.DESCENDING)
        .addSnapshotListener { snapshot, e ->
            setLoading(false)
            if (e != null) {
                Log.w(TAG, "Error al escuchar datos del historial de sueño: ${e.message}", e)
                Toast.makeText(context, "Error al cargar historial: ${e.message}", Toast.LENGTH_LONG).show()
                return@addSnapshotListener
            }

            // Mapea los documentos de Firestore a la lista de SleepSession
            val sessions = snapshot?.documents?.mapNotNull { doc ->
                try {
                    SleepSession(
                        id = doc.id,
                        tiempo = doc.getLong("tiempo") ?: 0L,
                        inicio = doc.getString("inicio") ?: "",
                        calidad = doc.getString("calidad") ?: "Desconocida",
                        timestamp = doc.getLong("timestamp") ?: 0L
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error al mapear documento: ${doc.id}", e)
                    null
                }
            } ?: emptyList()

            setHistory(sessions)
            Log.d(TAG, "Historial de sueño cargado. Sesiones: ${sessions.size}")
        }
}


@Composable
fun SleepScreen(navController: NavController) {
    val context = LocalContext.current
    val db = rememberFirebaseDb()

    // Obtenemos el ID de usuario para autenticación y para la ruta de la BD
    val currentUserId = getCurrentUserId()
    val isAuthenticated = currentUserId != null

    // Estados principales
    var isHistoryLoading by remember { mutableStateOf(isAuthenticated) }
    var sleepHistory by remember { mutableStateOf(listOf<SleepSession>()) }

    // Estado para mantener la referencia al listener de Firestore
    val historyListenerRegistration = remember { mutableStateOf<ListenerRegistration?>(null) }

    // Estados del Cronómetro
    var isTracking by remember { mutableStateOf(false) }
    var sleepDurationSeconds by remember { mutableLongStateOf(0L) }
    var sessionStartTime by remember { mutableStateOf<Date?>(null) } // Almacena el momento de inicio

    // Cronométro en tiempo real
    LaunchedEffect(isTracking) {
        if (isTracking) {
            sessionStartTime = Date() // Establecer el inicio cuando comienza el tracking
            while (true) {
                delay(1000L) // Espera 1 segundo
                sleepDurationSeconds++
            }
        }
    }

    // ----------------------------------------------------------------------
    // 1. CARGA INICIAL (Historial - Lanzado solo una vez si hay usuario)
    // ----------------------------------------------------------------------
    LaunchedEffect(currentUserId) {
        val userId = currentUserId
        if (userId != null) {
            // Setup del Listener de Historial de Sueño
            historyListenerRegistration.value = setupSleepHistoryListener(
                db,
                userId, // Pasamos el ID del usuario
                context,
                { sleepHistory = it },
                { isHistoryLoading = it }
            )
        } else {
            // Limpieza si no hay usuario
            isHistoryLoading = false
            sleepHistory = emptyList()
        }
    }

    // Limpieza del listener cuando el composable se destruye
    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "Limpiando listener de Firestore al salir de la pantalla...")
            historyListenerRegistration.value?.remove()
        }
    }


    // ----------------------------------------------------------------------
    // 2. GUARDADO EN FIREBASE (Usando la ruta users/{userId}/sleep_sessions)
    // ----------------------------------------------------------------------
    val onStopClick: () -> Unit = stopClickLabel@{
        val userIdVal = currentUserId

        if (userIdVal == null) {
            Toast.makeText(context, "Debes iniciar sesión para guardar datos.", Toast.LENGTH_SHORT).show()
            Log.w(TAG, "Intento de guardar sin autenticación.")
            return@stopClickLabel
        }

        if (sleepDurationSeconds > 0) {
            isTracking = false

            // 1. Preparar los datos
            val inicioDate = sessionStartTime ?: Date() // Usar la hora de inicio o la actual si no se registró
            val inicioString = dbDateFormatter.format(inicioDate)
            val calidadString = if (sleepDurationSeconds >= MIN_SLEEP_SECONDS) "Buena" else "Mala"
            val currentTimestamp = System.currentTimeMillis()

            // Crear mapa de datos (compatible con la Regla #1)
            val sleepData = hashMapOf(
                "tiempo" to sleepDurationSeconds,
                "inicio" to inicioString,
                "calidad" to calidadString,
                "timestamp" to currentTimestamp // Para ordenar
            )

            // 2. Obtener la referencia de la colección (RUTA SEGURA)
            val collectionRef = getSleepCollectionRef(db, userIdVal)

            Log.d(TAG, "Guardando datos para UID: $userIdVal en ruta: ${collectionRef.path}")

            // 3. Guardar un nuevo documento con un ID automático
            collectionRef.add(sleepData)
                .addOnSuccessListener {
                    Log.i(TAG, "Guardado exitoso del documento: ${it.id}. Duración: $sleepDurationSeconds s")
                    Toast.makeText(context, "Sesión guardada correctamente", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error CRÍTICO al guardar sesión en Firestore.", e)
                    // Muestra el error de permisos si ocurre
                    val errorMsg = "Error al guardar sesión. Revise logs. Detalle: ${e.message}"
                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                }

            sleepDurationSeconds = 0L
            sessionStartTime = null // Limpiar el tiempo de inicio
        }
    }

    val onStartClick: () -> Unit = startClickLabel@{
        if (!isAuthenticated) {
            Toast.makeText(context, "Debes iniciar sesión para empezar a monitorizar.", Toast.LENGTH_SHORT).show()
            return@startClickLabel
        }
        sleepDurationSeconds = 0L
        isTracking = true
        // El LaunchedEffect manejará la asignación de sessionStartTime
    }

    val timeText = formatTime(sleepDurationSeconds)
    // Muestra solo los primeros 4 caracteres del UID para la UI
    val userStatusText = if (isAuthenticated) "Autenticado (ID: ${currentUserId?.take(4)}...)" else "No Autenticado"
    val mainStatusText = if (isTracking) "Tiempo Transcurrido" else "Inicia Monitorización"


    // ----------------------------------------------------------------------
    // 3. UI - ESTILO LIMPIO SIN BARRA DE PROGRESO EN EL HISTORIAL
    // ----------------------------------------------------------------------
    AppScreenTemplate(
        navController = navController,
        title = "Sueño",
        // Aquí se asume que AppScreenTemplate (o el Scaffold superior) ya no renderiza el BottomBar
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AppDimens.ScreenPadding)
        ) {
            Spacer(modifier = Modifier.height(AppDimens.CardPadding))

            // Tarjeta Principal (Medidor de tiempo grande)
            DataCard(
                cardColor = AppColors.Sueno,
                onCardClick = null,
                modifier = Modifier.height(250.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.Bed, // Icono representativo
                        contentDescription = "Sueño",
                        modifier = Modifier.size(56.dp),
                        tint = AppColors.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        style = AppTypography.titleLarge.copy(fontSize = 64.sp, fontWeight = FontWeight.ExtraBold),
                        color = AppColors.White
                    )
                    Text(
                        text = mainStatusText,
                        style = AppTypography.bodyLarge,
                        color = AppColors.White.copy(alpha = 0.9f)
                    )
                    // Info de inicio solo si está trackeando
                    if (isTracking && sessionStartTime != null) {
                        Text(
                            text = "Inicio: ${SimpleDateFormat("h:mm a", Locale("es", "ES")).format(sessionStartTime!!)}",
                            style = AppTypography.bodySmall,
                            color = AppColors.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppDimens.CardPadding))

            // Botones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.CardPadding)
            ) {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier.weight(1f).height(AppDimens.ButtonHeight),
                    shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Resumen), // Iniciar: Verde
                    enabled = !isTracking && isAuthenticated
                ) {
                    Text("Iniciar", style = AppTypography.titleMedium)
                }

                Button(
                    onClick = onStopClick,
                    modifier = Modifier.weight(1f).height(AppDimens.ButtonHeight),
                    shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Pulso), // Detener: Rojo
                    enabled = isTracking
                ) {
                    Text("Detener", style = AppTypography.titleMedium)
                }
            }

            // Estado de autenticación discreto
            Text(
                text = "Estado: $userStatusText",
                style = AppTypography.bodySmall,
                color = AppColors.TextGray,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(AppDimens.CardPadding * 0.5f))

            Text(
                text = "Historial De Sesiones",
                style = AppTypography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextDark,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Lista de Historial
            if (!isAuthenticated) {
                Text(
                    "Por favor, inicia sesión para ver y guardar tu historial de sueño.",
                    style = AppTypography.bodyMedium,
                    color = AppColors.Pulso
                )
            } else if (isHistoryLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Sueno)
                }
            } else if (sleepHistory.isEmpty()) {
                Text("No hay registros en tu historial de sueño.", style = AppTypography.bodyMedium, color = AppColors.TextGray)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.CardPadding / 2)
                ) {
                    items(sleepHistory) { session ->
                        SleepSessionItem(session = session)
                    }
                }
            }
            Spacer(modifier = Modifier.height(AppDimens.ScreenPadding))
        }
    }
}

/** Componente individual para mostrar una sesión de sueño en la lista (Diseño Limpio Sin Barra de Progreso). */
@Composable
fun SleepSessionItem(session: SleepSession) {
    // Determinar color basado en la calidad
    val qualityColor = when (session.calidad) {
        "Buena" -> AppColors.Resumen // Verde
        "Mala" -> AppColors.Pulso    // Rojo
        else -> AppColors.TextGray   // Gris
    }

    val qualityTextColor = when (session.calidad) {
        "Buena" -> AppColors.Resumen
        "Mala" -> AppColors.Pulso
        else -> AppColors.TextDark
    }

    // Calcular el porcentaje de progreso (todavía se puede mostrar en texto)
    val progress = (session.tiempo.toFloat() / MIN_SLEEP_SECONDS.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppDimens.CardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Columna de Duración e Inicio
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = AppColors.Sueno, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatTime(session.tiempo),
                        style = AppTypography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Sueno
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Inicio: ${session.inicio}",
                    style = AppTypography.bodySmall,
                    color = AppColors.TextGray
                )
            }

            // Columna de Calidad y Meta
            Column(horizontalAlignment = Alignment.End) {
                // Calidad como un badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(qualityColor.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = session.calidad,
                        style = AppTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = qualityTextColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Mostrar el porcentaje de la meta de forma limpia
                Text(
                    text = "Meta (8h): ${String.format("%.0f%%", progress * 100)}",
                    style = AppTypography.bodySmall,
                    color = AppColors.TextGray
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SleepPreview() {
    TuAplicacionTheme {
        SleepScreen(navController = rememberNavController())
    }
}