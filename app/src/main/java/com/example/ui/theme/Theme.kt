package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val panelSurface: Color,
    val panelElevated: Color,
    val panelBorder: Color,
    val dockSurface: Color,
    val dockBorder: Color,
    val textOnWallpaper: Color,
    val subTextOnWallpaper: Color,
    val scrimColor: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        isDark = true,
        panelSurface = GlassDarkSurface,
        panelElevated = GlassDarkSurfaceElevated,
        panelBorder = GlassDarkBorder,
        dockSurface = Color(0x52141B29),
        dockBorder = Color(0x47FFFFFF),
        textOnWallpaper = Color.White,
        subTextOnWallpaper = Color(0xCCFFFFFF),
        scrimColor = Color(0x99050811)
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    secondary = IosTeal,
    onSecondary = Color.White,
    tertiary = IosIndigo,
    background = DarkBackground,
    onBackground = Color.White,
    surface = GlassDarkSurface,
    onSurface = Color.White,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB7C2D6),
    error = IosRed,
    outline = GlassDarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = IosBlueLight,
    onPrimary = Color.White,
    secondary = IosTeal,
    onSecondary = Color.White,
    tertiary = IosIndigo,
    background = LightBackground,
    onBackground = Color(0xFF0E1522),
    surface = GlassLightSurface,
    onSurface = Color(0xFF0E1522),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    error = IosRed,
    outline = GlassLightBorder
)

private val BestIosShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun BestIosTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    wallpaperIsDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val glassTokens = if (isDark) {
        GlassTokens(
            isDark = true,
            panelSurface = GlassDarkSurface,
            panelElevated = GlassDarkSurfaceElevated,
            panelBorder = GlassDarkBorder,
            dockSurface = Color(0x5C121926),
            dockBorder = Color(0x45FFFFFF),
            textOnWallpaper = if (wallpaperIsDark) Color.White else Color(0xFF0F172A),
            subTextOnWallpaper = if (wallpaperIsDark) Color(0xD1FFFFFF) else Color(0xB80F172A),
            scrimColor = Color(0x9E050810)
        )
    } else {
        GlassTokens(
            isDark = false,
            panelSurface = GlassLightSurface,
            panelElevated = GlassLightSurfaceElevated,
            panelBorder = GlassLightBorder,
            dockSurface = Color(0x6BEFF4FA),
            dockBorder = Color(0x8FFFFFFF),
            textOnWallpaper = if (wallpaperIsDark) Color.White else Color(0xFF0F172A),
            subTextOnWallpaper = if (wallpaperIsDark) Color(0xD9FFFFFF) else Color(0xB80F172A),
            scrimColor = Color(0x660F172A)
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BestIosShapes,
            content = content
        )
    }
}
