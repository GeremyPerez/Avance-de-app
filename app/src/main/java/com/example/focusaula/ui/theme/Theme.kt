package com.example.focusaula.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.focusaula.ThemeMode

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.LIGHT }

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

private val PastelColorScheme = lightColorScheme(
    primary = PastelPinkPrimary,
    onPrimary = PastelPinkOnPrimary,
    secondary = PastelPinkSecondary,
    onSecondary = PastelPinkOnSecondary,
    tertiary = PastelPinkTertiary,
    onTertiary = PastelPinkOnTertiary,
    background = PastelPinkBackground,
    onBackground = PastelPinkOnBackground,
    surface = PastelPinkSurface,
    onSurface = PastelPinkOnSurface,
    surfaceVariant = PastelPinkSurfaceVariant,
    onSurfaceVariant = PastelPinkOnSurfaceVariant
)

@Composable
fun FocusAulaTheme(
    themeMode: ThemeMode = if (isSystemInDarkTheme()) ThemeMode.DARK else ThemeMode.LIGHT,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = when (themeMode) {
        ThemeMode.PASTEL -> PastelColorScheme
        ThemeMode.DARK -> if (useDynamic) {
            dynamicDarkColorScheme(context)
        } else {
            DarkColorScheme
        }

        ThemeMode.LIGHT -> if (useDynamic) {
            dynamicLightColorScheme(context)
        } else {
            LightColorScheme
        }
    }

    CompositionLocalProvider(LocalThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
