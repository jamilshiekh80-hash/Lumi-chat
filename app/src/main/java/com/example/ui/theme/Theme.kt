package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LumiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LumiChatTheme(
    globalThemeId: String = "ocean_blue",
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = findGlobalTheme(globalThemeId)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondary.copy(alpha = 0.18f),
            onSecondaryContainer = Color.White,
            tertiary = palette.tertiary,
            onTertiary = Color.White,
            background = palette.darkBackground,
            onBackground = Color(0xFFF1F5F9),
            surface = palette.darkSurface,
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = palette.darkSurfaceVariant,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF28354C),
            outlineVariant = Color(0xFF1D273A),
            error = LumiErrorRose,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primary.copy(alpha = 0.13f),
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = Color(0xFF0F172A),
            tertiary = palette.tertiary,
            onTertiary = Color.White,
            background = palette.lightBackground,
            onBackground = Color(0xFF0F172A),
            surface = palette.lightSurface,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = palette.lightSurfaceVariant,
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = LumiErrorRose,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LumiTypography,
        shapes = LumiShapes,
        content = content
    )
}
