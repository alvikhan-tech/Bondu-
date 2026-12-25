package com.example.ui.theme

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

enum class AppThemeMode(val id: String, val label: String) {
    DARK("dark", "Liquid Dark"),
    AMOLED("amoled", "AMOLED"),
    GREEN("green", "Emerald"),
    ;

    companion object {
        fun fromId(id: String?): AppThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

@Immutable
data class StreamXExtendedColors(
    val isLight: Boolean,
    val showAurora: Boolean,
    val glassFill: Color,
    val glassBorder: Color,
    val subtleLine: Color,
    val mutedText: Color,
    val mutedText2: Color,
    val crimson: Color,
    val crimsonHi: Color,
    val crimsonDeep: Color,
    val accentSoft: Color,
    val liveGreen: Color,
    val liveGreenSoft: Color,
    val ratingGold: Color,
    val ratingGoldSoft: Color,
    val infoBlue: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
    val navBarBg: Color,
    val auroraA: Color,
    val auroraB: Color,
    val auroraC: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val surfaceElev: Color = DarkSurface,
) {
    val gold: Color get() = ratingGold
    val dimText: Color get() = mutedText2
}

private val DarkExtended = StreamXExtendedColors(
    isLight = false,
    showAurora = true,
    glassFill = Color(0x1CFFFFFF),
    glassBorder = Color(0x36FFFFFF),
    subtleLine = Color(0x19FFFFFF),
    mutedText = DarkMuted,
    mutedText2 = DarkMuted2,
    crimson = CrimsonAccent,
    crimsonHi = CrimsonHi,
    crimsonDeep = CrimsonDeep,
    accentSoft = Color(0x2E7C5CFF),
    liveGreen = LiveGreen,
    liveGreenSoft = LiveGreenSoft,
    ratingGold = RatingGold,
    ratingGoldSoft = RatingGoldSoft,
    infoBlue = InfoBlue,
    scrimTop = Color(0xC005050C),
    scrimBottom = DarkBg,
    navBarBg = Color(0xCC161626),
    auroraA = Color(0x487C5CFF),
    auroraB = Color(0x3000BEFF),
    auroraC = Color(0x2CFF4096),
    shimmerBase = Color(0xFF141422),
    shimmerHighlight = Color(0xFF282842),
    surfaceElev = DarkSurface,
)

private val AmoledExtended = DarkExtended.copy(
    showAurora = false,
    glassFill = Color(0xFF121216),
    glassBorder = Color(0x28FFFFFF),
    accentSoft = Color(0x2AE50914),
    crimson = AmoledCrimson,
    crimsonHi = AmoledCrimsonHi,
    crimsonDeep = AmoledCrimsonDeep,
    scrimTop = Color(0xC0000000),
    scrimBottom = AmoledBg,
    navBarBg = Color(0xE80C0C10),
    shimmerBase = Color(0xFF121216),
    shimmerHighlight = Color(0xFF24242C),
    surfaceElev = AmoledSurface,
)

private val GreenExtended = StreamXExtendedColors(
    isLight = true,
    showAurora = true,
    glassFill = GreenGlassFill,
    glassBorder = GreenGlassBorder,
    subtleLine = GreenLine,
    mutedText = GreenMuted,
    mutedText2 = Color(0xFF8D9C94),
    crimson = GreenPrimary,
    crimsonHi = GreenPrimaryHi,
    crimsonDeep = GreenPrimaryDeep,
    accentSoft = Color(0x1F0F9D58),
    liveGreen = GreenPrimary,
    liveGreenSoft = Color(0x1F0F9D58),
    ratingGold = GreenWarn,
    ratingGoldSoft = Color(0x22B7791F),
    infoBlue = Color(0xFF0A6FE8),
    scrimTop = Color(0x99F6FAF7),
    scrimBottom = GreenBg,
    navBarBg = Color(0xE6FFFFFF),
    auroraA = Color(0x1A0F9D58),
    auroraB = Color(0x1012B765),
    auroraC = Color(0x0D0A7A43),
    shimmerBase = Color(0xFFE4EDE7),
    shimmerHighlight = Color(0xFFF3F8F5),
    surfaceElev = GreenSurface,
)

val LocalStreamXColors = staticCompositionLocalOf { DarkExtended }

private val DarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = VioletDeep,
    onPrimaryContainer = Color.White,
    secondary = CrimsonAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0x33FF2E3F),
    onSecondaryContainer = CrimsonHi,
    tertiary = AuroraCyan,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = Color(0x2EFFFFFF),
    error = ErrorRed,
    onError = Color.White,
)

private val AmoledColorScheme = darkColorScheme(
    primary = AmoledCrimson,
    onPrimary = Color.White,
    primaryContainer = AmoledCrimsonDeep,
    onPrimaryContainer = Color.White,
    secondary = AmoledCrimsonHi,
    onSecondary = Color.White,
    secondaryContainer = Color(0x2AE50914),
    onSecondaryContainer = AmoledCrimsonHi,
    background = AmoledBg,
    onBackground = DarkText,
    surface = AmoledSurface,
    onSurface = DarkText,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = Color(0x24FFFFFF),
    error = ErrorRed,
    onError = Color.White,
)

private val GreenColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5E3),
    onPrimaryContainer = GreenPrimaryDeep,
    secondary = GreenPrimaryHi,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EDE7),
    onSecondaryContainer = GreenText,
    background = GreenBg,
    onBackground = GreenText,
    surface = GreenSurface,
    onSurface = GreenText,
    surfaceVariant = GreenSurfaceVariant,
    onSurfaceVariant = GreenMuted,
    outline = Color(0x2E062818),
    error = GreenError,
    onError = Color.White,
)

val StreamXShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StreamXTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.AMOLED -> AmoledColorScheme
        AppThemeMode.GREEN -> GreenColorScheme
    }
    val extended = when (themeMode) {
        AppThemeMode.DARK -> DarkExtended
        AppThemeMode.AMOLED -> AmoledExtended
        AppThemeMode.GREEN -> GreenExtended
    }

    CompositionLocalProvider(LocalStreamXColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StreamXTypography,
            shapes = StreamXShapes,
            content = content,
        )
    }
}

object StreamXTheme {
    val colors: StreamXExtendedColors
        @Composable get() = LocalStreamXColors.current
}
