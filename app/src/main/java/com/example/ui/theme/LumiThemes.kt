package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class GlobalThemePalette(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val lightSurfaceVariant: Color
)

data class ChatThemeSpec(
    val id: String,
    val name: String,
    val bgStart: Color,
    val bgMid: Color,
    val bgEnd: Color,
    val outgoingStart: Color,
    val outgoingEnd: Color,
    val incomingBg: Color,
    val incomingText: Color,
    val outgoingText: Color,
    val accent: Color,
    val headerBg: Color,
    val headerText: Color,
    val isDark: Boolean,
    val patternStyle: String
)

val GlobalThemes: List<GlobalThemePalette> = listOf(
    GlobalThemePalette(
        id = "ocean_blue",
        name = "Ocean Blue",
        primary = Color(0xFF2563EB),
        secondary = Color(0xFF06B6D4),
        tertiary = Color(0xFF6366F1),
        darkBackground = Color(0xFF071120),
        darkSurface = Color(0xFF0F1D33),
        darkSurfaceVariant = Color(0xFF172844),
        lightBackground = Color(0xFFF3F7FE),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFE5EEF9)
    ),
    GlobalThemePalette(
        id = "midnight_black",
        name = "Midnight Black",
        primary = Color(0xFF60A5FA),
        secondary = Color(0xFF94A3B8),
        tertiary = Color(0xFFA78BFA),
        darkBackground = Color(0xFF050608),
        darkSurface = Color(0xFF111318),
        darkSurfaceVariant = Color(0xFF1B1F27),
        lightBackground = Color(0xFFF5F6F8),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFE8EBF0)
    ),
    GlobalThemePalette(
        id = "arctic_white",
        name = "Arctic White",
        primary = Color(0xFF0EA5E9),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFF818CF8),
        darkBackground = Color(0xFF0B131E),
        darkSurface = Color(0xFF142030),
        darkSurfaceVariant = Color(0xFF1E2D42),
        lightBackground = Color(0xFFFAFCFF),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFEDF3FA)
    ),
    GlobalThemePalette(
        id = "lavender_dreams",
        name = "Lavender Dreams",
        primary = Color(0xFF7C3AED),
        secondary = Color(0xFFA78BFA),
        tertiary = Color(0xFFEC4899),
        darkBackground = Color(0xFF110A21),
        darkSurface = Color(0xFF1C1333),
        darkSurfaceVariant = Color(0xFF281C47),
        lightBackground = Color(0xFFF7F4FE),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFECE5FC)
    ),
    GlobalThemePalette(
        id = "sunset_orange",
        name = "Sunset Orange",
        primary = Color(0xFFEA580C),
        secondary = Color(0xFFF59E0B),
        tertiary = Color(0xFFEC4899),
        darkBackground = Color(0xFF1A0E0A),
        darkSurface = Color(0xFF281711),
        darkSurfaceVariant = Color(0xFF362119),
        lightBackground = Color(0xFFFFF7F2),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFFDECE1)
    ),
    GlobalThemePalette(
        id = "emerald_green",
        name = "Emerald Green",
        primary = Color(0xFF059669),
        secondary = Color(0xFF14B8A6),
        tertiary = Color(0xFF3B82F6),
        darkBackground = Color(0xFF061611),
        darkSurface = Color(0xFF0E241C),
        darkSurfaceVariant = Color(0xFF163329),
        lightBackground = Color(0xFFF1FBF7),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFDCF3EA)
    ),
    GlobalThemePalette(
        id = "rose_pink",
        name = "Rose Pink",
        primary = Color(0xFFDB2777),
        secondary = Color(0xFFF472B6),
        tertiary = Color(0xFF8B5CF6),
        darkBackground = Color(0xFF1A0A14),
        darkSurface = Color(0xFF291321),
        darkSurfaceVariant = Color(0xFF381C2E),
        lightBackground = Color(0xFFFFF3F8),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFFCE3EE)
    ),
    GlobalThemePalette(
        id = "cyber_neon",
        name = "Cyber Neon",
        primary = Color(0xFF00D4FF),
        secondary = Color(0xFFB845FF),
        tertiary = Color(0xFF00F5A0),
        darkBackground = Color(0xFF060613),
        darkSurface = Color(0xFF101028),
        darkSurfaceVariant = Color(0xFF1B1B3F),
        lightBackground = Color(0xFFF2F5FF),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFE3E8FC)
    )
)

fun findGlobalTheme(id: String): GlobalThemePalette =
    GlobalThemes.firstOrNull { it.id == id } ?: GlobalThemes.first()

val ChatThemes: List<ChatThemeSpec> = listOf(
    ChatThemeSpec("ocean_blue", "Ocean Blue", Color(0xFF071A33), Color(0xFF0D2E54), Color(0xFF0A4A6E), Color(0xFF2563EB), Color(0xFF06B6D4), Color(0xFF16314F), Color(0xFFF1F5F9), Color(0xFFFFFFFF), Color(0xFF38BDF8), Color(0xE60B213E), Color(0xFFFFFFFF), true, "waves"),
    ChatThemeSpec("midnight_galaxy", "Midnight Galaxy", Color(0xFF08071A), Color(0xFF17123B), Color(0xFF2A1454), Color(0xFF7C3AED), Color(0xFF3B82F6), Color(0xFF201A45), Color(0xFFF5F3FF), Color(0xFFFFFFFF), Color(0xFFA78BFA), Color(0xE60F0D26), Color(0xFFFFFFFF), true, "stars"),
    ChatThemeSpec("lavender_dreams", "Lavender Dreams", Color(0xFFF5F0FF), Color(0xFFEDE2FF), Color(0xFFE2D4FC), Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFFFFFFFF), Color(0xFF271B42), Color(0xFFFFFFFF), Color(0xFF7C3AED), Color(0xE6F4ECFF), Color(0xFF271B42), false, "dots"),
    ChatThemeSpec("cherry_blossom", "Cherry Blossom", Color(0xFFFFF0F5), Color(0xFFFDE0EB), Color(0xFFF9D1E1), Color(0xFFEC4899), Color(0xFFF43F5E), Color(0xFFFFFFFF), Color(0xFF431627), Color(0xFFFFFFFF), Color(0xFFDB2777), Color(0xE6FFEBF2), Color(0xFF431627), false, "petals"),
    ChatThemeSpec("sunset_glow", "Sunset Glow", Color(0xFF2B1218), Color(0xFF5A2125), Color(0xFF8C3B22), Color(0xFFF97316), Color(0xFFEC4899), Color(0xFF4A2025), Color(0xFFFFF7ED), Color(0xFFFFFFFF), Color(0xFFFB923C), Color(0xE633161B), Color(0xFFFFFFFF), true, "orbs"),
    ChatThemeSpec("emerald_forest", "Emerald Forest", Color(0xFF061E17), Color(0xFF0C3428), Color(0xFF104936), Color(0xFF10B981), Color(0xFF0D9488), Color(0xFF143C2F), Color(0xFFECFDF5), Color(0xFFFFFFFF), Color(0xFF34D399), Color(0xE609251D), Color(0xFFFFFFFF), true, "leaves"),
    ChatThemeSpec("cyber_neon", "Cyber Neon", Color(0xFF050614), Color(0xFF120C2E), Color(0xFF06253A), Color(0xFF00D4FF), Color(0xFFB845FF), Color(0xFF1A1B3D), Color(0xFFE0F2FE), Color(0xFF04101A), Color(0xFF00F5A0), Color(0xE6090B21), Color(0xFFFFFFFF), true, "grid"),
    ChatThemeSpec("minimal_white", "Minimal White", Color(0xFFFAFBFD), Color(0xFFF5F7FB), Color(0xFFEEF2F7), Color(0xFF111827), Color(0xFF334155), Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFFFFFFFF), Color(0xFF2563EB), Color(0xF0FFFFFF), Color(0xFF0F172A), false, "none"),
    ChatThemeSpec("dark_carbon", "Dark Carbon", Color(0xFF0A0C10), Color(0xFF12151C), Color(0xFF181C26), Color(0xFF3B82F6), Color(0xFF2563EB), Color(0xFF1F2532), Color(0xFFF8FAFC), Color(0xFFFFFFFF), Color(0xFF60A5FA), Color(0xF010131A), Color(0xFFFFFFFF), true, "dots"),
    ChatThemeSpec("rose_gold", "Rose Gold", Color(0xFF24161A), Color(0xFF3D2528), Color(0xFF593836), Color(0xFFE19A8D), Color(0xFFB76E79), Color(0xFF3B2428), Color(0xFFFFF1EE), Color(0xFF231114), Color(0xFFF4B6AA), Color(0xE62A191D), Color(0xFFFFFFFF), true, "dots"),
    ChatThemeSpec("arctic_frost", "Arctic Frost", Color(0xFFEFF8FF), Color(0xFFDEF0FC), Color(0xFFCDE7F8), Color(0xFF0284C7), Color(0xFF06B6D4), Color(0xFFFFFFFF), Color(0xFF0C2A42), Color(0xFFFFFFFF), Color(0xFF0284C7), Color(0xE6ECF6FF), Color(0xFF0C2A42), false, "waves"),
    ChatThemeSpec("tropical_paradise", "Tropical Paradise", Color(0xFF052B2B), Color(0xFF074645), Color(0xFF0F6B5D), Color(0xFF14B8A6), Color(0xFFF59E0B), Color(0xFF0D4E4B), Color(0xFFF0FDFA), Color(0xFFFFFFFF), Color(0xFF2DD4BF), Color(0xE6073333), Color(0xFFFFFFFF), true, "waves"),
    ChatThemeSpec("aurora_lights", "Aurora Lights", Color(0xFF061626), Color(0xFF0B2F3B), Color(0xFF26184C), Color(0xFF10B981), Color(0xFF6366F1), Color(0xFF142E44), Color(0xFFECFDF5), Color(0xFFFFFFFF), Color(0xFF34D399), Color(0xE6081D2F), Color(0xFFFFFFFF), true, "orbs"),
    ChatThemeSpec("candy_pop", "Candy Pop", Color(0xFFFFF2FC), Color(0xFFFFE4F6), Color(0xFFE8EDFF), Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFFFFFFFF), Color(0xFF32163D), Color(0xFFFFFFFF), Color(0xFFD946EF), Color(0xE6FFF0FA), Color(0xFF32163D), false, "orbs"),
    ChatThemeSpec("classic_messenger", "Classic Messenger", Color(0xFFF0F4FF), Color(0xFFE8EEFF), Color(0xFFE1EAFF), Color(0xFF0084FF), Color(0xFF006AFF), Color(0xFFFFFFFF), Color(0xFF111827), Color(0xFFFFFFFF), Color(0xFF0084FF), Color(0xF0FFFFFF), Color(0xFF111827), false, "none")
)

fun findChatTheme(id: String): ChatThemeSpec =
    ChatThemes.firstOrNull { it.id == id } ?: ChatThemes.first()
