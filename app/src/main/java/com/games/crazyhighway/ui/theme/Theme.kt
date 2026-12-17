package com.games.crazyhighway.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Red500,
    onPrimary = Paper,
    primaryContainer = Amber100,
    onPrimaryContainer = Red700,
    secondary = Amber400,
    onSecondary = Ink,
    tertiary = Blue600,
    background = PaperDim,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
)

private val DarkColors = darkColorScheme(
    primary = Red200,
    onPrimary = Ink,
    secondary = Amber400,
    onSecondary = Ink,
    tertiary = Sky,
    background = Night,
    onBackground = Ink80,
    surface = NightSurface,
    onSurface = Ink80,
)

/** Tema claro por padrão (o escuro só quando pedido). */
@Composable
fun CrazyhighwayTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
