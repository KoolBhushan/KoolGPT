package com.koolgpt.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0E6BA8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E8FF),
    onPrimaryContainer = Color(0xFF001D34),
    secondary = Color(0xFF4E6174),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2E5F9),
    onSecondaryContainer = Color(0xFF0A1E2E),
    tertiary = Color(0xFF006A60),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF101418),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF101418),
    surfaceVariant = Color(0xFFE7EEF5),
    onSurfaceVariant = Color(0xFF424A53),
    outline = Color(0xFF737C87)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CC9FF),
    onPrimary = Color(0xFF003256),
    primaryContainer = Color(0xFF00497A),
    onPrimaryContainer = Color(0xFFD1E8FF),
    secondary = Color(0xFFB6C9DD),
    onSecondary = Color(0xFF203344),
    secondaryContainer = Color(0xFF37495B),
    onSecondaryContainer = Color(0xFFD2E5F9),
    tertiary = Color(0xFF66DBCA),
    onTertiary = Color(0xFF003731),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF0D1117),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF1B232E),
    onSurfaceVariant = Color(0xFFA9B4C0),
    outline = Color(0xFF56606C)
)

@Composable
fun KoolGptTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KoolGptTypography
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                content = content
            )
        }
    }
}
