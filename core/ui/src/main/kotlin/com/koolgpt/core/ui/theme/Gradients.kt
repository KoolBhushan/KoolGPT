package com.koolgpt.core.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object KoolGptGradients {
    val BrandPrimary = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0EA5E9), // Sky Blue
            Color(0xFF6366F1), // Indigo
            Color(0xFF14B8A6)  // Teal
        )
    )

    val UserBubbleDark = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1D4ED8),
            Color(0xFF0E7490)
        )
    )

    val UserBubbleLight = Brush.linearGradient(
        colors = listOf(
            Color(0xFF2563EB),
            Color(0xFF0891B2)
        )
    )

    val HeroCardDark = Brush.linearGradient(
        colors = listOf(
            Color(0xFF132238),
            Color(0xFF162A36),
            Color(0xFF1B1F3B)
        )
    )

    val HeroCardLight = Brush.linearGradient(
        colors = listOf(
            Color(0xFFE0F2FE),
            Color(0xFFE0E7FF),
            Color(0xFFCCFBF1)
        )
    )

    val ScreenBackdropDark = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0B101B),
            Color(0xFF0F172A),
            Color(0xFF0B111A)
        )
    )

    val ScreenBackdropLight = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF8FAFC),
            Color(0xFFF1F5F9),
            Color(0xFFEFF6FF)
        )
    )
}
