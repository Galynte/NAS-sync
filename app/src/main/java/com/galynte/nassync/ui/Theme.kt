package com.galynte.nassync.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF1C2421)
private val Copper = Color(0xFFB8863A)
private val Paper = Color(0xFFF4F1EA)
private val Card = Color(0xFFFFFCF7)
private val Moss = Color(0xFF2F6F5E)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    secondary = Copper,
    onSecondary = Ink,
    tertiary = Moss,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7E1D6),
    onSurfaceVariant = Color(0xFF4E5854),
    error = Color(0xFF8C3A32),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE7C27D),
    onPrimary = Ink,
    secondary = Color(0xFFD7CBB8),
    onSecondary = Ink,
    tertiary = Color(0xFF8FCBB8),
    background = Color(0xFF141A18),
    onBackground = Color(0xFFF4F1EA),
    surface = Color(0xFF1C2421),
    onSurface = Color(0xFFF4F1EA),
    surfaceVariant = Color(0xFF2A3330),
    onSurfaceVariant = Color(0xFFC9C2B6),
    error = Color(0xFFE0A099),
)

@Composable
fun NasSyncTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
