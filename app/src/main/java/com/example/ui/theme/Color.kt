package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Shared semantic palette tokens
val LumiWhite = Color(0xFFFFFFFF)
val LumiOffWhite = Color(0xFFF6F8FC)
val LumiObsidian = Color(0xFF0A0F1C)
val LumiCarbon = Color(0xFF121826)
val LumiSlate = Color(0xFF1C2436)
val LumiOnlineGreen = Color(0xFF22C55E)
val LumiWarningAmber = Color(0xFFF59E0B)
val LumiErrorRose = Color(0xFFEF4444)

val AvatarPalette = listOf(
    "#3B82F6", // Ocean Blue
    "#8B5CF6", // Lavender
    "#EC4899", // Rose Pink
    "#10B981", // Emerald
    "#F97316", // Sunset Orange
    "#06B6D4", // Cyan
    "#6366F1", // Indigo
    "#14B8A6"  // Teal
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF3B82F6)): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        when (cleaned.length) {
            6 -> Color(android.graphics.Color.parseColor("#$cleaned"))
            8 -> Color(android.graphics.Color.parseColor("#$cleaned"))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
