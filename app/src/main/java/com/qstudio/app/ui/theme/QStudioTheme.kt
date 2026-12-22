package com.qstudio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val QStudioBg = Color(0xFF0D0F14)
val QStudioSurface = Color(0xFF151923)
val QStudioCyan = Color(0xFF22D3EE)
val QStudioRose = Color(0xFFF43F5E)
val QStudioViolet = Color(0xFFA78BFA)

private val DarkColors = darkColorScheme(
    primary = QStudioCyan,
    secondary = QStudioViolet,
    background = QStudioBg,
    surface = QStudioSurface,
    onPrimary = Color(0xFF020617),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9)
)

@Composable
fun QStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
