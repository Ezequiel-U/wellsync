package com.example.proyectoricarte.presentation.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppTypography

data class TabItem(val route: String, val label: String, val icon: @Composable () -> Unit)

@Composable
fun TabBar(navController: NavController) {
    val items = listOf(
        TabItem("dashboard", "Resumen") { Icon(Icons.Filled.Home, contentDescription = "Resumen") },
        TabItem("heartrate", "Pulso") { Icon(Icons.Filled.Favorite, contentDescription = "Pulso") },
        TabItem("activity", "Actividad") { Icon(Icons.Filled.DirectionsRun, contentDescription = "Actividad") },
        TabItem("sleep", "Sueño") { Icon(Icons.Filled.Bed, contentDescription = "Sueño") },
        TabItem("reports", "Reportes") { Icon(Icons.Filled.BarChart, contentDescription = "Reportes") }
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: items.first().route

    NavigationBar(
        containerColor = Color.White,
        contentColor = AppColors.TextGray
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo("dashboard") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = item.icon,
                label = { Text(item.label, style = AppTypography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AppColors.Pulso,
                    selectedTextColor = AppColors.Pulso,
                    indicatorColor = AppColors.Pulso.copy(alpha = 0.1f)
                )
            )
        }
    }
}