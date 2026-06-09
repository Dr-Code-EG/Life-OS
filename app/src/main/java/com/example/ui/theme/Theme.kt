package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SophisticatedDarkPrimary,
    secondary = SophisticatedDarkSecondary,
    tertiary = SophisticatedDarkAccent,
    background = SophisticatedDarkBg,
    surface = SophisticatedDarkSurface,
    onPrimary = SophisticatedDarkAccentDark,
    onSecondary = SophisticatedDarkBorder,
    onTertiary = Color.White,
    onBackground = SophisticatedDarkPrimary,
    onSurface = SophisticatedDarkPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = SophisticatedLightPrimary,
    secondary = SophisticatedLightSecondary,
    tertiary = SophisticatedLightAccent,
    background = SophisticatedLightBg,
    surface = SophisticatedLightSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = SophisticatedLightPrimary,
    onSurface = SophisticatedLightPrimary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
