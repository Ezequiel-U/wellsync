package com.example.proyectoricarte.presentation.screen.heartrate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.random.Random

@Composable
fun HeartRateScreen(navController: NavController) {
    var pulso by remember { mutableStateOf("— lpm") }
    var mensaje by remember { mutableStateOf("Presiona el botón para medir el pulso") }

    AppScreenTemplate(
        navController = navController,
        title = "Pulso"
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AppDimens.ScreenPadding)
        ) {
            Spacer(modifier = Modifier.height(AppDimens.CardPadding))

            DataCard(
                cardColor = AppColors.Pulso,
                onCardClick = null
            ) {
                Text(
                    text = pulso,
                    style = AppTypography.titleLarge.copy(
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AppColors.White
                )
                Text(
                    text = mensaje,
                    style = AppTypography.bodyMedium,
                    color = AppColors.White.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(AppDimens.CardPadding))

            DataCard(
                cardColor = AppColors.CardLight,
                onCardClick = null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gráfica de Ritmo Cardíaco",
                        style = AppTypography.titleMedium,
                        color = AppColors.TextDark
                    )
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = "Información",
                        tint = AppColors.TextGray
                    )
                }

                Spacer(modifier = Modifier.height(AppDimens.CardPadding))
                SimulatedLineChartCanvas()
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    try {
                        val simulatedPulse = Random.nextInt(60, 100)
                        pulso = "$simulatedPulse lpm"
                        mensaje = "Pulso medido correctamente"
                    } catch (e: Exception) {
                        pulso = "Error"
                        mensaje = "No se pudo ejecutar la medición"
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimens.ButtonHeight),
                shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Pulso)
            ) {
                Icon(
                    Icons.Filled.FavoriteBorder,
                    contentDescription = "Medir Pulso",
                    tint = AppColors.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Medir Pulso Ahora", style = AppTypography.titleMedium)
            }

            Spacer(modifier = Modifier.height(AppDimens.ScreenPadding))
        }
    }
}

@Composable
fun SimulatedLineChartCanvas() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
    ) {
        val width = size.width
        val height = size.height
        val points = listOf(
            Offset(0f, height * 0.5f),
            Offset(width * 0.1f, height * 0.4f),
            Offset(width * 0.2f, height * 0.6f),
            Offset(width * 0.3f, height * 0.3f),
            Offset(width * 0.4f, height * 0.7f),
            Offset(width * 0.5f, height * 0.5f),
            Offset(width * 0.6f, height * 0.4f),
            Offset(width * 0.7f, height * 0.2f),
            Offset(width * 0.8f, height * 0.3f),
            Offset(width * 0.9f, height * 0.1f),
            Offset(width, height * 0.2f)
        )

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }

        drawPath(
            path = path,
            color = AppColors.Pulso,
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

// ⬇️ EL PREVIEW DEBE IR AL FINAL DEL ARCHIVO ⬇️
@Preview(showBackground = true)
@Composable
fun HeartRatePreview() {
    TuAplicacionTheme {
        HeartRateScreen(navController = rememberNavController())
    }
}