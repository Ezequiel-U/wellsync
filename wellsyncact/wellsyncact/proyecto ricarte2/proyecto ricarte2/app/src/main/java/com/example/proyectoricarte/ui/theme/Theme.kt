package com.example.proyectoricarte.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Esquema de color para tema claro
private val LightColorScheme = lightColorScheme(
    primary = AppColors.Primary,
    background = AppColors.Background,
    surface = AppColors.CardLight,
    onPrimary = Color.White,
    onSurface = AppColors.TextDark,
    error = AppColors.Pulso
)

private val DarkColorScheme = darkColorScheme(
    primary = AppColors.Primary,
    background = Color.Black,
    surface = AppColors.CardDark,
    onPrimary = Color.White,
    onSurface = Color.White,
    error = AppColors.Pulso
)

@Composable
fun TuAplicacionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}