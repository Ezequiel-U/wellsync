package com.example.proyectoricarte.presentation.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.proyectoricarte.ui.theme.AppColors
import com.example.proyectoricarte.ui.theme.AppDimens

@Composable
fun DataCard(
    modifier: Modifier = Modifier,
    cardColor: Color,
    onCardClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onCardClick != null) {
        modifier.clickable { onCardClick() }
    } else {
        modifier
    }

    Card(
        modifier = cardModifier
            .fillMaxWidth()
            .padding(vertical = AppDimens.CardPadding / 3),
        shape = RoundedCornerShape(AppDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = cardColor,
            contentColor = if (cardColor == AppColors.CardLight) AppColors.TextDark else AppColors.White
        )
    ) {
        Column(
            modifier = Modifier.padding(AppDimens.CardPadding)
        ) {
            content()
        }
    }
}