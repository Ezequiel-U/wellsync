package com.example.proyectoricarte.presentation.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.example.proyectoricarte.ui.theme.AppColors

@Composable
fun AppScreenTemplate(
    navController: NavController,
    title: String = "Vista",
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = { AppHeader(navController, title) },
        bottomBar = { TabBar(navController) },
        containerColor = AppColors.Background,
        content = content
    )
}