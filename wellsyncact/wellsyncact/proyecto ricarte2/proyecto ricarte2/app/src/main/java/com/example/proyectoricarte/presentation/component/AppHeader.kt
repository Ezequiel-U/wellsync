package com.example.proyectoricarte.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens
import com.example.proyectoricarte.ui.theme.AppTypography

@Composable
fun AppHeader(navController: NavController, title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Primary)
            .height(AppDimens.HeaderHeight)
            .padding(horizontal = AppDimens.ScreenPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = AppTypography.titleLarge,
            color = AppColors.White
        )

        Box(
            modifier = Modifier
                .size(32.dp)
                .background(AppColors.Reportes, shape = RoundedCornerShape(AppDimens.CardCornerRadius))
                .clickable { navController.navigate("settings") },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Ñ", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}