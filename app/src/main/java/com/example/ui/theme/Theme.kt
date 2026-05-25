package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = LedgerGreenDarkPrimary,
    secondary = LedgerGreenDarkSecondary,
    tertiary = LedgerGreenDarkTertiary,
    background = LedgerBackgroundDark,
    surface = LedgerSurfaceDark,
    onPrimary = LedgerBackgroundDark,
    onSecondary = LedgerBackgroundDark,
    onBackground = LedgerTextDarkPrimary,
    onSurface = LedgerTextDarkPrimary,
    surfaceVariant = LedgerSurfaceDark,
    onSurfaceVariant = LedgerTextDarkPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = LedgerGreenPrimary,
    secondary = LedgerGreenSecondary,
    tertiary = LedgerGreenTertiary,
    background = LedgerBackgroundLight,
    surface = LedgerSurfaceCard,
    onPrimary = LedgerSurfaceCard,
    onSecondary = LedgerSurfaceCard,
    onBackground = LedgerTextPrimary,
    onSurface = LedgerTextPrimary,
    surfaceVariant = LedgerBackgroundLight,
    onSurfaceVariant = LedgerTextPrimary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Enforce our Accounting branding, but allow toggles
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
