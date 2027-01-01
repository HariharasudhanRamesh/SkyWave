package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.model.AccentPreset
import com.example.model.AppFontOption
import com.example.model.AppLanguage
import com.example.model.ThemeMode

@Immutable
data class SkyWaveGlassTokens(
    val isDark: Boolean,
    val accent: Color,
    val accentBright: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val glowColor: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val glassIntensity: Float,
    val gpuBlurEnabled: Boolean
)

val LocalSkyWaveGlass = staticCompositionLocalOf {
    SkyWaveGlassTokens(
        isDark = true,
        accent = SkyBluePrimary,
        accentBright = SkyBlueBright,
        glassSurface = MidnightSurfaceElevated.copy(alpha = 0.62f),
        glassSurfaceStrong = MidnightSurfaceElevated.copy(alpha = 0.85f),
        glassBorder = SkyBluePrimary.copy(alpha = 0.22f),
        glowColor = SkyBluePrimary.copy(alpha = 0.30f),
        backdropTop = Color(0xFF0A1B30),
        backdropBottom = MidnightBg,
        glassIntensity = 0.72f,
        gpuBlurEnabled = true
    )
}

private val SkyWaveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SkyWaveTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.SKY_BLUE,
    fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA_SANS,
    glassIntensity: Float = 0.72f,
    dynamicArtColor: Color? = null,
    gpuBlurEnabled: Boolean = true,
    appLanguage: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK, ThemeMode.OLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val isOled = themeMode == ThemeMode.OLED

    // Blend sampled artwork hue subtly into the signature Sky Blue theme when enabled
    val basePrimary = Color(accentPreset.primaryHex)
    val baseSecondary = Color(accentPreset.secondaryHex)
    val blendedPrimaryTarget = if (dynamicArtColor != null) {
        lerp(basePrimary, dynamicArtColor, 0.36f)
    } else {
        basePrimary
    }
    val primary by animateColorAsState(blendedPrimaryTarget, animationSpec = tween(650), label = "primary_tint")
    val secondaryTarget = if (dynamicArtColor != null) {
        lerp(baseSecondary, dynamicArtColor, 0.24f)
    } else {
        baseSecondary
    }
    val secondary by animateColorAsState(secondaryTarget, animationSpec = tween(650), label = "secondary_tint")
    val container = Color(accentPreset.containerHex)

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF031926),
            primaryContainer = container,
            onPrimaryContainer = SkyBlueSoft,
            secondary = secondary,
            onSecondary = Color(0xFF042233),
            secondaryContainer = MidnightSurfaceVariant,
            onSecondaryContainer = MidnightTextPrimary,
            tertiary = SkyBlueDeep,
            onTertiary = Color.White,
            background = if (isOled) OledBg else MidnightBg,
            onBackground = MidnightTextPrimary,
            surface = if (isOled) OledSurface else MidnightSurface,
            onSurface = MidnightTextPrimary,
            surfaceVariant = if (isOled) OledSurfaceElevated else MidnightSurfaceVariant,
            onSurfaceVariant = MidnightTextSecondary,
            outline = primary.copy(alpha = 0.25f),
            outlineVariant = Color.White.copy(alpha = 0.10f),
            error = DangerCoral,
            onError = Color(0xFF28060D)
        )
    } else {
        lightColorScheme(
            primary = SkyBlueDeep,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFBAE6FD),
            onPrimaryContainer = Color(0xFF082F49),
            secondary = primary,
            onSecondary = Color(0xFF062033),
            secondaryContainer = LightSkySurfaceVariant,
            onSecondaryContainer = LightSkyTextPrimary,
            tertiary = Color(0xFF0369A1),
            onTertiary = Color.White,
            background = LightSkyBg,
            onBackground = LightSkyTextPrimary,
            surface = LightSkySurface,
            onSurface = LightSkyTextPrimary,
            surfaceVariant = LightSkySurfaceVariant,
            onSurfaceVariant = LightSkyTextSecondary,
            outline = SkyBlueDeep.copy(alpha = 0.24f),
            outlineVariant = Color(0xFF0C4A6E).copy(alpha = 0.12f),
            error = Color(0xFFE11D48),
            onError = Color.White
        )
    }

    val clampedGlass = glassIntensity.coerceIn(0.32f, 1.0f)
    val backdropTopBase = if (isOled) Color(0xFF04101F) else if (useDark) Color(0xFF09223E) else Color(0xFFD5EEFD)
    val backdropTopBlended = if (dynamicArtColor != null) {
        lerp(backdropTopBase, dynamicArtColor, if (useDark) 0.20f else 0.14f)
    } else backdropTopBase
    val backdropTop by animateColorAsState(backdropTopBlended, animationSpec = tween(550), label = "backdrop_top")

    val glassTokens = SkyWaveGlassTokens(
        isDark = useDark,
        accent = if (useDark) primary else SkyBlueDeep,
        accentBright = secondary,
        glassSurface = if (useDark) {
            (if (isOled) Color(0xFF081220) else Color(0xFF0B1C31)).copy(alpha = 0.56f + clampedGlass * 0.28f)
        } else {
            Color.White.copy(alpha = 0.68f + clampedGlass * 0.24f)
        },
        glassSurfaceStrong = if (useDark) {
            (if (isOled) Color(0xFF081322) else Color(0xFF0A1D33)).copy(alpha = 0.80f + clampedGlass * 0.15f)
        } else {
            Color.White.copy(alpha = 0.88f + clampedGlass * 0.10f)
        },
        glassBorder = if (useDark) {
            Color(0xFFBAE6FD).copy(alpha = 0.18f + clampedGlass * 0.22f)
        } else {
            SkyBlueDeep.copy(alpha = 0.16f + clampedGlass * 0.18f)
        },
        glowColor = primary.copy(alpha = if (useDark) 0.34f else 0.22f),
        backdropTop = backdropTop,
        backdropBottom = if (isOled) OledBg else if (useDark) Color(0xFF030914) else LightSkyBg,
        glassIntensity = clampedGlass,
        gpuBlurEnabled = gpuBlurEnabled
    )

    CompositionLocalProvider(
        LocalSkyWaveGlass provides glassTokens,
        LocalSkyWaveStrings provides stringsFor(appLanguage),
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildSkyWaveTypography(fontOption),
            shapes = SkyWaveShapes,
            content = content
        )
    }
}
