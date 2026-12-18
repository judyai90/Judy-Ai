package com.judy.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Purple = Color(0xFF7C3AED)
val Pink = Color(0xFFEC4899)
val JudyGradient = Brush.linearGradient(listOf(Purple, Pink))

private val Light = lightColorScheme(
    primary = Purple, secondary = Pink, background = Color(0xFFF6F0FF),
    surface = Color.White, onPrimary = Color.White, surfaceVariant = Color(0xFFEDE3FF)
)
private val Dark = darkColorScheme(
    primary = Color(0xFFB794F6), secondary = Color(0xFFF472B6), background = Color(0xFF1B1030),
    surface = Color(0xFF2A1B47), surfaceVariant = Color(0xFF3A2863)
)

@Composable
fun JudyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
