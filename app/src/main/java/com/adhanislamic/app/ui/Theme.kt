package com.adhanislamic.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Couleurs de la Kaaba, identiques de jour et de nuit. */
val KaabaBlack = Color(0xFF1B1B1D)
val KaabaGold = Color(0xFFD9A93A)

private val Light = lightColorScheme(
    primary = Color(0xFF1D5A85),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E6F2),
    onPrimaryContainer = Color(0xFF0D2F49),
    secondary = Color(0xFF1D5A85),
    secondaryContainer = Color(0xFFD5E6F2),
    onSecondaryContainer = Color(0xFF0D2F49),
    background = Color(0xFFF4F5F1),
    onBackground = Color(0xFF17212B),
    surface = Color(0xFFF4F5F1),
    onSurface = Color(0xFF17212B),
    onSurfaceVariant = Color(0xFF55616C),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE8EBE7),
    outline = Color(0xFF7D8892),
    outlineVariant = Color(0xFFDDE1DD),
    errorContainer = Color(0xFFFBE3C8),
    onErrorContainer = Color(0xFF4F2D05),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9CCBEB),
    onPrimary = Color(0xFF0B2B42),
    primaryContainer = Color(0xFF1F435C),
    onPrimaryContainer = Color(0xFFD5E6F2),
    secondary = Color(0xFF9CCBEB),
    secondaryContainer = Color(0xFF1F435C),
    onSecondaryContainer = Color(0xFFD5E6F2),
    background = Color(0xFF101820),
    onBackground = Color(0xFFE6EAED),
    surface = Color(0xFF101820),
    onSurface = Color(0xFFE6EAED),
    onSurfaceVariant = Color(0xFFA6B1BB),
    surfaceContainer = Color(0xFF1A242E),
    surfaceContainerHigh = Color(0xFF1F2A35),
    surfaceContainerHighest = Color(0xFF2A3641),
    outline = Color(0xFF7D8892),
    outlineVariant = Color(0xFF2E3A45),
    errorContainer = Color(0xFF4A3113),
    onErrorContainer = Color(0xFFFBE3C8),
)

@Composable
fun AdhanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
