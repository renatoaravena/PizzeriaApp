package com.pizzeria.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaClaro = lightColorScheme(
    primary = AzulMarino,
    onPrimary = Color.White,
    primaryContainer = AzulClaro,
    onPrimaryContainer = AzulOscuro,
    secondary = RojoLadrillo,
    onSecondary = Color.White,
    secondaryContainer = RojoClaro,
    onSecondaryContainer = RojoOscuro,
    tertiary = RojoLadrillo,
    error = RojoLadrillo,
    errorContainer = RojoClaro,
    background = GrisFondo,
    onBackground = GrisTexto,
    surface = GrisFondo,
    onSurface = GrisTexto,
    surfaceVariant = GrisSuperficie,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHighest = GrisSuperficie,
    outline = GrisBorde
)

private val EsquemaOscuro = darkColorScheme(
    primary = AzulSuave,
    onPrimary = AzulOscuro,
    primaryContainer = AzulMarino,
    onPrimaryContainer = AzulClaro,
    secondary = RojoSuave,
    onSecondary = RojoOscuro,
    secondaryContainer = RojoLadrillo,
    onSecondaryContainer = RojoClaro,
    tertiary = RojoSuave,
    error = RojoSuave,
    background = FondoOscuro,
    surface = FondoOscuro,
    surfaceContainer = SuperficieOscura,
    surfaceContainerLow = SuperficieOscura
)

// sin colores dinámicos para que la app mantenga su paleta en cualquier teléfono
@Composable
fun PizzeriaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        content = content
    )
}
